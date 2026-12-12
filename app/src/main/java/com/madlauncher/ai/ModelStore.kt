package com.madlauncher.ai

import android.content.Context
import java.io.File
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject

/** A GGUF file in app storage. [id] is the file name. */
data class LocalModel(
    val id: String,
    val repo: String,
    val file: String,
    val size: Long,
    val path: String,
) {
    val displayName: String get() = file.substringAfterLast('/').removeSuffix(".gguf")
}

data class DownloadState(
    val key: String,
    val repo: String,
    val file: String,
    val url: String,
    val bytes: Long,
    val total: Long,
    val running: Boolean,
    val error: String? = null,
) {
    val fraction: Float get() = if (total > 0) (bytes.toFloat() / total).coerceIn(0f, 1f) else 0f
}

/**
 * Downloads live in filesDir/ai/models as NAME.gguf.part with a NAME.gguf.json sidecar,
 * so a stopped download can resume with an HTTP Range request.
 */
object ModelStore {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = java.util.concurrent.ConcurrentHashMap<String, Job>()
    private val _downloads = MutableStateFlow<Map<String, DownloadState>>(emptyMap())
    val downloads: StateFlow<Map<String, DownloadState>> = _downloads
    private val _version = MutableStateFlow(0)
    /** Bumps when the list of finished models changes. */
    val version: StateFlow<Int> = _version

    fun dir(context: Context): File = File(context.filesDir, "ai/models").apply { mkdirs() }

    fun list(context: Context): List<LocalModel> =
        dir(context).listFiles { f -> f.isFile && f.name.endsWith(".gguf") }.orEmpty()
            .sortedBy { it.name.lowercase() }
            .map { f ->
                val meta = runCatching { JSONObject(File(f.path + ".json").readText()) }.getOrNull()
                LocalModel(
                    id = f.name,
                    repo = meta?.optString("repo").orEmpty(),
                    file = meta?.optString("file")?.ifBlank { null } ?: f.name,
                    size = f.length(),
                    path = f.absolutePath,
                )
            }

    fun find(context: Context, id: String?): LocalModel? = id?.let { wanted -> list(context).firstOrNull { it.id == wanted } }

    /** Downloads that stopped part way (app closed or cancelled) and can resume. */
    fun restorePaused(context: Context) {
        val parts = dir(context).listFiles { f -> f.name.endsWith(".gguf.part") }.orEmpty()
        val restored = parts.mapNotNull { part ->
            val target = part.name.removeSuffix(".part")
            val meta = runCatching { JSONObject(File(dir(context), "$target.json").readText()) }.getOrNull() ?: return@mapNotNull null
            val key = target
            if (_downloads.value[key]?.running == true) return@mapNotNull null
            key to DownloadState(key, meta.optString("repo"), meta.optString("file"), meta.optString("url"), part.length(), meta.optLong("total"), running = false)
        }.toMap()
        if (restored.isNotEmpty()) _downloads.update { it + restored }
    }

    fun fileNameFor(file: String): String {
        val base = file.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._-]"), "_")
        return if (base.endsWith(".gguf", ignoreCase = true)) base else "$base.gguf"
    }

    fun start(context: Context, repo: String, file: String, url: String, total: Long, token: String?) {
        val app = context.applicationContext
        val name = fileNameFor(file)
        val key = name
        if (jobs[key]?.isActive == true) return
        val dir = dir(app)
        File(dir, "$name.json").writeText(
            JSONObject().put("repo", repo).put("file", file).put("url", url).put("total", total).toString(),
        )
        _downloads.update { it + (key to DownloadState(key, repo, file, url, File(dir, "$name.part").length(), total, running = true)) }
        jobs[key] = scope.launch {
            val part = File(dir, "$name.part")
            try {
                download(url, part, token, key) { isActive }
                ensureActive()
                val target = File(dir, name)
                if (!part.renameTo(target)) throw IllegalStateException("Couldn't save the file")
                _downloads.update { it - key }
                _version.update { it + 1 }
            } catch (e: kotlinx.coroutines.CancellationException) {
                _downloads.update { m -> m[key]?.let { m + (key to it.copy(running = false)) } ?: m }
                throw e
            } catch (e: Throwable) {
                _downloads.update { m -> m[key]?.let { m + (key to it.copy(running = false, error = e.message ?: "Download failed")) } ?: m }
            }
        }
    }

    private fun download(url: String, part: File, token: String?, key: String, alive: () -> Boolean) {
        var have = if (part.exists()) part.length() else 0L
        var redirects = 0
        var current = url
        while (true) {
            val conn = URL(current).openConnection() as HttpURLConnection
            conn.instanceFollowRedirects = false
            conn.connectTimeout = 20_000
            conn.readTimeout = 30_000
            conn.setRequestProperty("User-Agent", "MADLauncher-AI")
            // Only send the token to Hugging Face itself, never to the CDN it redirects to.
            if (!token.isNullOrBlank() && URL(current).host.endsWith("huggingface.co")) {
                conn.setRequestProperty("Authorization", "Bearer $token")
            }
            if (have > 0) conn.setRequestProperty("Range", "bytes=$have-")
            val code = conn.responseCode
            if (code in 300..399) {
                val loc = conn.getHeaderField("Location") ?: throw IllegalStateException("Bad redirect")
                conn.disconnect()
                current = URL(URL(current), loc).toString()
                if (++redirects > 8) throw IllegalStateException("Too many redirects")
                continue
            }
            if (code == 416) { conn.disconnect(); return } // already complete
            if (code == 401 || code == 403) throw IllegalStateException("This model needs a Hugging Face token or accepted license ($code)")
            if (code !in 200..299) throw IllegalStateException("Server error $code")
            if (code == 200 && have > 0) have = 0L // server ignored Range: start over
            val total = if (code == 206) {
                conn.getHeaderField("Content-Range")?.substringAfter('/')?.toLongOrNull() ?: (have + conn.contentLengthLong)
            } else conn.contentLengthLong
            RandomAccessFile(part, "rw").use { out ->
                out.setLength(have)
                out.seek(have)
                conn.inputStream.use { input ->
                    val buf = ByteArray(256 * 1024)
                    var lastPush = 0L
                    while (true) {
                        if (!alive()) throw kotlinx.coroutines.CancellationException()
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        have += n
                        val now = System.currentTimeMillis()
                        if (now - lastPush > 300) {
                            lastPush = now
                            _downloads.update { m -> m[key]?.let { m + (key to it.copy(bytes = have, total = if (total > 0) total else it.total)) } ?: m }
                        }
                    }
                }
            }
            conn.disconnect()
            if (total > 0 && have < total) throw IllegalStateException("Connection dropped. Tap resume.")
            return
        }
    }

    fun cancel(key: String) {
        jobs.remove(key)?.cancel()
        _downloads.update { m -> m[key]?.let { m + (key to it.copy(running = false)) } ?: m }
    }

    fun resume(context: Context, key: String, token: String?) {
        val d = _downloads.value[key] ?: return
        start(context, d.repo, d.file, d.url, d.total, token)
    }

    fun discard(context: Context, key: String) {
        cancel(key)
        File(dir(context), "$key.part").delete()
        File(dir(context), "$key.json").delete()
        _downloads.update { it - key }
    }

    fun delete(context: Context, model: LocalModel) {
        if (LocalLlm.isLoaded(model)) LocalLlm.unloadNow()
        File(model.path).delete()
        File(model.path + ".json").delete()
        _version.update { it + 1 }
    }

    /** Any direct link to a .gguf file (another source than Hugging Face). */
    fun startFromUrl(context: Context, rawUrl: String, token: String?) {
        val url = rawUrl.trim()
        val path = runCatching { URL(url).path }.getOrDefault(url)
        val file = path.substringAfterLast('/').ifBlank { "model.gguf" }
        val repo = runCatching { URL(url).host }.getOrDefault("")
        start(context, repo, file, url, 0L, if (repo.endsWith("huggingface.co")) token else null)
    }
}
