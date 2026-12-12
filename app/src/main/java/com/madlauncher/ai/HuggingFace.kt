package com.madlauncher.ai

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

data class HfRepo(
    val id: String,
    val downloads: Long,
    val likes: Long,
    val gated: Boolean,
)

data class HfFile(
    val repo: String,
    val path: String,
    val size: Long,
) {
    val name: String get() = path.substringAfterLast('/')
    val quant: String get() = HuggingFace.quantOf(name)
}

enum class ModelFit { GOOD, TIGHT, TOO_BIG, UNKNOWN }

/** Public Hugging Face API. No key needed; a token only unlocks gated repos. */
object HuggingFace {
    private const val API = "https://huggingface.co/api"

    /** Small instruct models that run well on phones. Shown before the user searches. */
    val suggested = listOf(
        "Qwen/Qwen2.5-0.5B-Instruct-GGUF",
        "Qwen/Qwen2.5-1.5B-Instruct-GGUF",
        "bartowski/Llama-3.2-1B-Instruct-GGUF",
        "bartowski/Llama-3.2-3B-Instruct-GGUF",
        "HuggingFaceTB/SmolLM2-1.7B-Instruct-GGUF",
        "bartowski/gemma-2-2b-it-GGUF",
        "bartowski/Phi-3.5-mini-instruct-GGUF",
    )

    suspend fun search(query: String, token: String?): List<HfRepo> = withContext(Dispatchers.IO) {
        val q = URLEncoder.encode(query.trim(), "UTF-8")
        val url = "$API/models?search=$q&filter=gguf&sort=downloads&direction=-1&limit=40"
        val arr = JSONArray(get(url, token))
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").ifBlank { o.optString("modelId") }
                if (id.isBlank()) continue
                val gated = when (val g = o.opt("gated")) {
                    is Boolean -> g
                    is String -> g != "false"
                    else -> false
                }
                add(HfRepo(id, o.optLong("downloads"), o.optLong("likes"), gated))
            }
        }
    }

    /** GGUF files in a repo, smallest first. Vision projector files are left out. */
    suspend fun files(repo: String, token: String?): List<HfFile> = withContext(Dispatchers.IO) {
        val arr = JSONArray(get("$API/models/$repo/tree/main?recursive=true", token))
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                if (o.optString("type") != "file") continue
                val path = o.optString("path")
                if (!path.endsWith(".gguf", ignoreCase = true)) continue
                if (path.contains("mmproj", ignoreCase = true)) continue
                val size = o.optJSONObject("lfs")?.optLong("size")?.takeIf { it > 0 } ?: o.optLong("size")
                add(HfFile(repo, path, size))
            }
        }.sortedBy { it.size }
    }

    fun downloadUrl(repo: String, path: String): String {
        val encoded = path.split('/').joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
        return "https://huggingface.co/$repo/resolve/main/$encoded?download=true"
    }

    private val quantRe = Regex("""(?i)(IQ\d_[A-Z0-9]+|Q\d_K_[SMLX]+|Q\d_K|Q\d_\d|Q\d|BF16|F16|F32)""")

    fun quantOf(name: String): String = quantRe.findAll(name.substringBeforeLast('.')).lastOrNull()?.value?.uppercase() ?: "?"

    /**
     * Rough check: the file is mmapped, plus KV cache and app overhead. Android keeps a lot of the
     * RAM for itself, so a model should stay under about half of it.
     */
    fun fit(sizeBytes: Long, totalRamBytes: Long): ModelFit {
        if (sizeBytes <= 0 || totalRamBytes <= 0) return ModelFit.UNKNOWN
        val need = sizeBytes * 1.2 + 400L * 1024 * 1024
        return when {
            need < totalRamBytes * 0.45 -> ModelFit.GOOD
            need < totalRamBytes * 0.65 -> ModelFit.TIGHT
            else -> ModelFit.TOO_BIG
        }
    }

    private fun get(url: String, token: String?): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15_000
        conn.readTimeout = 20_000
        conn.setRequestProperty("User-Agent", "MADLauncher-AI")
        conn.setRequestProperty("Accept", "application/json")
        if (!token.isNullOrBlank()) conn.setRequestProperty("Authorization", "Bearer $token")
        try {
            val code = conn.responseCode
            if (code == 401 || code == 403) throw IllegalStateException("Hugging Face says this needs a token or access ($code).")
            if (code !in 200..299) throw IllegalStateException("Hugging Face error $code")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "?"
    val gb = bytes / (1024.0 * 1024 * 1024)
    if (gb >= 1) return String.format(java.util.Locale.US, "%.2f GB", gb)
    val mb = bytes / (1024.0 * 1024)
    return String.format(java.util.Locale.US, "%.0f MB", mb)
}
