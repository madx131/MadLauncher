// MAD AI Assistant: thin JNI layer over llama.cpp.
// One model + context per handle. The prompt is re-tokenized each turn and only the part that
// differs from what is already in the KV cache is decoded (prefix reuse), so long chats stay fast.

#include <android/log.h>
#include <jni.h>

#include <algorithm>
#include <atomic>
#include <cstring>
#include <string>
#include <vector>
#include <unistd.h>

#include "ggml-backend.h"
#include "llama.h"

#define TAG "MadLlama"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

namespace {

struct Session {
    llama_model *model = nullptr;
    llama_context *ctx = nullptr;
    const llama_vocab *vocab = nullptr;
    llama_batch_ext *batch = nullptr;
    std::vector<llama_token> cached; // tokens currently in the KV cache (seq 0)
    std::string tmpl;                // chat template from the GGUF, may be empty
    int n_batch = 512;
    std::atomic<bool> stop{false};
};

bool g_inited = false;

void log_cb(ggml_log_level level, const char *text, void *) {
    if (level == GGML_LOG_LEVEL_ERROR) __android_log_print(ANDROID_LOG_ERROR, TAG, "%s", text);
    else if (level == GGML_LOG_LEVEL_WARN) __android_log_print(ANDROID_LOG_WARN, TAG, "%s", text);
}

std::string jstr(JNIEnv *env, jstring s) {
    if (!s) return {};
    const char *c = env->GetStringUTFChars(s, nullptr);
    std::string out(c ? c : "");
    if (c) env->ReleaseStringUTFChars(s, c);
    return out;
}

// Java strings come in as modified UTF-8; take the real bytes instead so emoji survive.
std::string jbytes(JNIEnv *env, jbyteArray a) {
    if (!a) return {};
    jsize n = env->GetArrayLength(a);
    std::string out(n, '\0');
    env->GetByteArrayRegion(a, 0, n, reinterpret_cast<jbyte *>(&out[0]));
    return out;
}

// How many bytes at the end of s form an incomplete UTF-8 sequence.
size_t incomplete_utf8_tail(const std::string &s) {
    size_t n = s.size();
    for (size_t i = 1; i <= 4 && i <= n; ++i) {
        unsigned char c = static_cast<unsigned char>(s[n - i]);
        if ((c & 0xC0) == 0x80) continue; // continuation byte
        size_t need = 1;
        if ((c & 0xE0) == 0xC0) need = 2;
        else if ((c & 0xF0) == 0xE0) need = 3;
        else if ((c & 0xF8) == 0xF0) need = 4;
        return need > i ? i : 0;
    }
    return 0;
}

std::vector<llama_token> tokenize(const llama_vocab *vocab, const std::string &text, bool add_special) {
    int n = -llama_tokenize(vocab, text.c_str(), (int32_t) text.size(), nullptr, 0, add_special, true);
    if (n <= 0) return {};
    std::vector<llama_token> out(n);
    int got = llama_tokenize(vocab, text.c_str(), (int32_t) text.size(), out.data(), n, add_special, true);
    if (got < 0) return {};
    out.resize(got);
    return out;
}

std::string piece(const llama_vocab *vocab, llama_token t) {
    char buf[256];
    int n = llama_token_to_piece(vocab, t, buf, sizeof(buf), 0, false);
    if (n < 0) {
        std::string big(-n, '\0');
        n = llama_token_to_piece(vocab, t, &big[0], -n, 0, false);
        return n > 0 ? big.substr(0, n) : std::string();
    }
    return std::string(buf, n);
}

// Decode tokens[from..] at positions from.., asking for logits on the last one.
bool decode_range(Session *s, const std::vector<llama_token> &tokens, size_t from) {
    for (size_t i = from; i < tokens.size(); i += s->n_batch) {
        size_t end = std::min(tokens.size(), i + (size_t) s->n_batch);
        llama_batch_ext_clear(s->batch);
        for (size_t j = i; j < end; ++j) {
            int32_t idx = llama_batch_ext_add_token(s->batch, 0, tokens[j]);
            if (idx < 0) { LOGE("batch add failed %d", idx); return false; }
            llama_pos pos = (llama_pos) j;
            llama_batch_ext_set_pos(s->batch, idx, &pos);
            llama_batch_ext_set_output_logits(s->batch, idx, j + 1 == tokens.size());
        }
        int rc = llama_process(s->ctx, LLAMA_PROCESS_TYPE_DECODE, s->batch);
        if (rc != 0) { LOGE("decode failed %d", rc); return false; }
        if (s->stop.load()) return false;
    }
    return true;
}

std::string apply_template(Session *s, const std::vector<std::string> &roles,
                           const std::vector<std::string> &contents, bool &ok) {
    std::vector<llama_chat_message> msgs;
    msgs.reserve(roles.size());
    size_t total = 0;
    for (size_t i = 0; i < roles.size(); ++i) {
        msgs.push_back({roles[i].c_str(), contents[i].c_str()});
        total += contents[i].size() + 32;
    }
    const char *candidates[] = {s->tmpl.empty() ? nullptr : s->tmpl.c_str(), "chatml"};
    for (const char *t : candidates) {
        if (t == nullptr) continue;
        std::vector<char> buf(total * 2 + 1024);
        int n = llama_chat_apply_template(t, msgs.data(), msgs.size(), true, buf.data(), (int32_t) buf.size());
        if (n > (int) buf.size()) {
            buf.resize(n + 1);
            n = llama_chat_apply_template(t, msgs.data(), msgs.size(), true, buf.data(), (int32_t) buf.size());
        }
        if (n >= 0) { ok = true; return std::string(buf.data(), n); }
    }
    ok = false;
    return {};
}

} // namespace

extern "C" JNIEXPORT jboolean JNICALL
Java_com_madlauncher_ai_LlamaBridge_nativeSupported(JNIEnv *, jclass) { return JNI_TRUE; }

extern "C" JNIEXPORT void JNICALL
Java_com_madlauncher_ai_LlamaBridge_nativeInit(JNIEnv *env, jclass, jstring jlibdir) {
    if (g_inited) return;
    llama_log_set(log_cb, nullptr);
    std::string dir = jstr(env, jlibdir);
    ggml_backend_load_all_from_path(dir.c_str());
    llama_backend_init();
    g_inited = true;
    LOGI("backends: %zu, %s", ggml_backend_reg_count(), llama_print_system_info());
}

extern "C" JNIEXPORT jlong JNICALL
Java_com_madlauncher_ai_LlamaBridge_nativeLoad(JNIEnv *env, jclass, jstring jpath, jint n_ctx, jint n_threads) {
    std::string path = jstr(env, jpath);
    llama_model_params mp = llama_model_default_params();
    mp.n_gpu_layers = 0;
    llama_model *model = llama_model_load_from_file(path.c_str(), mp);
    if (!model) { LOGE("load failed: %s", path.c_str()); return 0; }

    int threads = n_threads > 0 ? n_threads : std::max(2, std::min(4, (int) sysconf(_SC_NPROCESSORS_ONLN) - 2));
    int train = llama_model_n_ctx_train(model);
    int ctx_len = n_ctx > 0 ? n_ctx : 4096;
    if (train > 0 && ctx_len > train) ctx_len = train;

    llama_context_params cp = llama_context_default_params();
    cp.n_ctx = (uint32_t) ctx_len;
    cp.n_batch = 512;
    cp.n_ubatch = 512;
    cp.n_threads = threads;
    cp.n_threads_batch = threads;
    llama_context *ctx = llama_init_from_model(model, cp);
    if (!ctx) { LOGE("context failed"); llama_model_free(model); return 0; }

    auto *s = new Session();
    s->model = model;
    s->ctx = ctx;
    s->vocab = llama_model_get_vocab(model);
    s->batch = llama_batch_ext_init(ctx);
    s->n_batch = (int) cp.n_batch;
    const char *t = llama_model_chat_template(model, nullptr);
    if (t) s->tmpl = t;
    LOGI("loaded %s ctx=%d threads=%d tmpl=%s", path.c_str(), ctx_len, threads, s->tmpl.empty() ? "none" : "yes");
    return reinterpret_cast<jlong>(s);
}

extern "C" JNIEXPORT void JNICALL
Java_com_madlauncher_ai_LlamaBridge_nativeFree(JNIEnv *, jclass, jlong h) {
    auto *s = reinterpret_cast<Session *>(h);
    if (!s) return;
    if (s->batch) llama_batch_ext_free(s->batch);
    if (s->ctx) llama_free(s->ctx);
    if (s->model) llama_model_free(s->model);
    delete s;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_madlauncher_ai_LlamaBridge_nativeContextSize(JNIEnv *, jclass, jlong h) {
    auto *s = reinterpret_cast<Session *>(h);
    return s ? (jint) llama_n_ctx(s->ctx) : 0;
}

extern "C" JNIEXPORT void JNICALL
Java_com_madlauncher_ai_LlamaBridge_nativeStop(JNIEnv *, jclass, jlong h) {
    auto *s = reinterpret_cast<Session *>(h);
    if (s) s->stop.store(true);
}

// Returns >= 0 tokens generated, -1 template failure, -2 prompt too long, -3 decode error.
// callback.onToken(byte[]) returns false to stop.
extern "C" JNIEXPORT jint JNICALL
Java_com_madlauncher_ai_LlamaBridge_nativeGenerate(JNIEnv *env, jclass, jlong h,
                                                   jobjectArray jroles, jobjectArray jcontents,
                                                   jfloat temp, jfloat top_p, jint top_k,
                                                   jfloat repeat_penalty, jint max_tokens,
                                                   jint seed, jobject callback) {
    auto *s = reinterpret_cast<Session *>(h);
    if (!s) return -3;
    s->stop.store(false);

    jsize n = env->GetArrayLength(jroles);
    std::vector<std::string> roles, contents;
    for (jsize i = 0; i < n; ++i) {
        auto r = (jstring) env->GetObjectArrayElement(jroles, i);
        auto c = (jbyteArray) env->GetObjectArrayElement(jcontents, i);
        roles.push_back(jstr(env, r));
        contents.push_back(jbytes(env, c));
        env->DeleteLocalRef(r);
        env->DeleteLocalRef(c);
    }
    bool ok = false;
    std::string prompt = apply_template(s, roles, contents, ok);
    if (!ok) return -1;

    std::vector<llama_token> tokens = tokenize(s->vocab, prompt, true);
    const int n_ctx = (int) llama_n_ctx(s->ctx);
    int budget = std::max(16, (int) max_tokens);
    if ((int) tokens.size() + std::min(budget, n_ctx / 4) >= n_ctx) return -2;

    // Reuse the cached prefix, drop the rest from the KV cache.
    size_t common = 0;
    while (common < s->cached.size() && common < tokens.size() && s->cached[common] == tokens[common]) ++common;
    if (common == tokens.size() && common > 0) --common; // always decode at least one token for fresh logits
    llama_memory_t mem = llama_get_memory(s->ctx);
    if (!llama_memory_seq_rm(mem, 0, (llama_pos) common, -1)) {
        llama_memory_clear(mem, false);
        common = 0;
    }
    s->cached.resize(common);
    if (!decode_range(s, tokens, common)) {
        llama_memory_clear(mem, false);
        s->cached.clear();
        return s->stop.load() ? 0 : -3;
    }
    s->cached = tokens;

    llama_sampler *smpl = llama_sampler_chain_init(llama_sampler_chain_default_params());
    if (repeat_penalty > 1.0f) llama_sampler_chain_add(smpl, llama_sampler_init_penalties(llama_vocab_n_tokens(s->vocab), 64, repeat_penalty, 0.0f, 0.0f));
    if (temp <= 0.0f) {
        llama_sampler_chain_add(smpl, llama_sampler_init_greedy());
    } else {
        if (top_k > 0) llama_sampler_chain_add(smpl, llama_sampler_init_top_k(top_k));
        llama_sampler_chain_add(smpl, llama_sampler_init_top_p(top_p > 0 ? top_p : 0.95f, 1));
        llama_sampler_chain_add(smpl, llama_sampler_init_temp(temp));
        llama_sampler_chain_add(smpl, llama_sampler_init_dist(seed < 0 ? LLAMA_DEFAULT_SEED : (uint32_t) seed));
    }

    jclass cbClass = env->GetObjectClass(callback);
    jmethodID onToken = env->GetMethodID(cbClass, "onToken", "([B)Z");
    std::string pending;
    int produced = 0;
    bool keep = true;
    while (keep && produced < budget && !s->stop.load()) {
        if ((int) s->cached.size() + 1 >= n_ctx) break;
        llama_token tok = llama_sampler_sample(smpl, s->ctx, -1);
        if (llama_vocab_is_eog(s->vocab, tok)) break;
        pending += piece(s->vocab, tok);
        ++produced;
        size_t tail = incomplete_utf8_tail(pending);
        if (pending.size() > tail) {
            std::string out = pending.substr(0, pending.size() - tail);
            pending.erase(0, pending.size() - tail);
            jbyteArray arr = env->NewByteArray((jsize) out.size());
            env->SetByteArrayRegion(arr, 0, (jsize) out.size(), reinterpret_cast<const jbyte *>(out.data()));
            keep = env->CallBooleanMethod(callback, onToken, arr);
            env->DeleteLocalRef(arr);
            if (env->ExceptionCheck()) { env->ExceptionClear(); keep = false; }
        }
        // Feed the sampled token back in.
        llama_batch_ext_clear(s->batch);
        int32_t idx = llama_batch_ext_add_token(s->batch, 0, tok);
        llama_pos pos = (llama_pos) s->cached.size();
        llama_batch_ext_set_pos(s->batch, idx, &pos);
        llama_batch_ext_set_output_logits(s->batch, idx, true);
        if (llama_process(s->ctx, LLAMA_PROCESS_TYPE_DECODE, s->batch) != 0) { produced = produced > 0 ? produced : -3; break; }
        s->cached.push_back(tok);
    }
    llama_sampler_free(smpl);
    env->DeleteLocalRef(cbClass);
    return produced;
}
