package com.madlauncher.action

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Empty in-app search links shared by people.
 * Built-in links stay in [SocialSearch]. This list is the ones someone proved
 * open inside the app, saved on the phone and published in the repo.
 */
object EmptySearchLinks {
    const val REMOTE_PATH = "search/empty.tsv"
    private const val RAW_EMPTY =
        "https://raw.githubusercontent.com/madx131/MadLauncher/main/search/empty.tsv"
    private const val RAW_BANGS =
        "https://raw.githubusercontent.com/madx131/MadLauncher/main/app/src/main/assets/bangs.tsv"
    private const val REFRESH_MS = 20L * 60L * 60L * 1000L

    private var local: Map<String, List<String>> = emptyMap()
    private var shared: Map<String, List<String>> = emptyMap()

    fun urls(packageName: String): List<String> {
        val key = packageName.trim().lowercase()
        if (key.isEmpty()) return emptyList()
        return (local[key].orEmpty() + shared[key].orEmpty()).distinct()
    }

    fun load(context: Context) {
        val dir = dir(context)
        local = parse(read(File(dir, "empty-local.tsv")))
        val cached = parse(read(File(dir, "empty-remote.tsv")))
        val asset = runCatching {
            context.assets.open(REMOTE_PATH).bufferedReader().use { it.readText() }
        }.getOrDefault("")
        shared = merge(parse(asset), cached)
        val bangs = read(File(dir, "bangs.tsv"))
        if (bangs.contains("{{{s}}}")) BangCatalog.load(bangs)
    }

    fun remember(context: Context, packageName: String, url: String): Boolean {
        val key = packageName.trim().lowercase()
        val link = clean(url) ?: return false
        if (key.isBlank()) return false
        val next = local[key].orEmpty().filterNot { it.equals(link, ignoreCase = true) } + link
        local = local + (key to next)
        write(File(dir(context), "empty-local.tsv"), local)
        return true
    }

    /** Download shared empty-search links and the public bang list. */
    fun refresh(context: Context): Boolean {
        val stamp = File(dir(context), "refreshed-at")
        val age = System.currentTimeMillis() - (read(stamp).toLongOrNull() ?: 0L)
        if (stamp.exists() && age in 0 until REFRESH_MS) return false
        var changed = false
        val empty = httpGet(RAW_EMPTY)
        if (empty != null) {
            shared = merge(shared, parse(empty))
            write(File(dir(context), "empty-remote.tsv"), shared)
            changed = true
        }
        val bangs = httpGet(RAW_BANGS)
        if (bangs != null && bangs.contains("{{{s}}}")) {
            File(dir(context), "bangs.tsv").writeText(bangs)
            BangCatalog.load(bangs)
            changed = true
        }
        if (changed) stamp.writeText(System.currentTimeMillis().toString())
        return changed
    }

    fun publish(context: Context, packageName: String, url: String): Boolean {
        val key = packageName.trim().lowercase()
        val link = clean(url) ?: return false
        if (!com.madlauncher.data.RepoContents.hasToken(context)) return false
        val current = httpGet(RAW_EMPTY).orEmpty()
        val merged = merge(parse(current), mapOf(key to listOf(link)))
        val body = format(merged)
        val put = com.madlauncher.data.RepoContents.putText(
            context,
            REMOTE_PATH,
            body,
            "empty search: $key",
        )
        if (!put.ok) return false
        shared = merge(shared, mapOf(key to listOf(link)))
        write(File(dir(context), "empty-remote.tsv"), shared)
        return true
    }

    internal fun parse(text: String): Map<String, List<String>> {
        if (text.isBlank()) return emptyMap()
        val out = LinkedHashMap<String, MutableList<String>>()
        for (line in text.lineSequence()) {
            val raw = line.trim()
            if (raw.isEmpty() || raw.startsWith("#")) continue
            val parts = raw.split('\t', limit = 2)
            if (parts.size < 2) continue
            val pkg = parts[0].trim().lowercase()
            val link = clean(parts[1]) ?: continue
            if (pkg.isBlank() || UnofficialApps.isUnofficial(pkg)) continue
            val list = out.getOrPut(pkg) { ArrayList() }
            if (list.none { it.equals(link, ignoreCase = true) }) list.add(link)
        }
        return out
    }

    internal fun clean(url: String): String? {
        val link = url.trim()
        if (link.length !in 8..300 || link.any { it.isWhitespace() }) return null
        val scheme = link.substringBefore("://", "")
        if (scheme.length < 2 || scheme.any { !it.isLetterOrDigit() && it != '+' && it != '.' && it != '-' }) {
            return null
        }
        if (scheme.equals("file", true) || scheme.equals("content", true) || scheme.equals("javascript", true)) {
            return null
        }
        return link
    }

    private fun merge(base: Map<String, List<String>>, extra: Map<String, List<String>>): Map<String, List<String>> {
        val out = LinkedHashMap<String, List<String>>()
        for ((pkg, links) in base) out[pkg] = links
        for ((pkg, links) in extra) {
            out[pkg] = (out[pkg].orEmpty() + links).distinct()
        }
        return out
    }

    private fun format(map: Map<String, List<String>>): String {
        val lines = ArrayList<String>()
        lines.add("# package\tempty search link")
        map.toSortedMap().forEach { (pkg, links) ->
            links.forEach { lines.add("$pkg\t$it") }
        }
        return lines.joinToString("\n") + "\n"
    }

    private fun dir(context: Context): File =
        File(context.filesDir, "search").apply { mkdirs() }

    private fun read(file: File): String =
        runCatching { if (file.exists()) file.readText() else "" }.getOrDefault("")

    private fun write(file: File, map: Map<String, List<String>>) {
        file.parentFile?.mkdirs()
        file.writeText(format(map))
    }

    private fun httpGet(url: String): String? {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 20_000
            requestMethod = "GET"
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "MAD-Launcher")
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            conn.inputStream.bufferedReader().use { it.readText() }.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }
}
