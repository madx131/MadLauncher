package com.madlauncher.tool

import com.madlauncher.action.InstantAnswerClient
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

data class InstantSense(
    val partOfSpeech: String,
    val text: String,
)

/** The green card: a dictionary instant answer, or a short DuckDuckGo fact. */
data class InstantCard(
    val title: String,
    val senses: List<InstantSense>,
    val source: String,
)

object DuckInstant {
    fun load(query: String): InstantCard? {
        dictionary(query)?.let { return it }
        val fact = InstantAnswerClient.fact(query) ?: return null
        val text = fact.text.trim()
        if (text.isEmpty()) return null
        return InstantCard(
            title = fact.heading.ifBlank { query.trim() },
            senses = listOf(InstantSense("", text)),
            source = fact.source.ifBlank { InstantAnswerClient.DDG_ATTRIBUTION },
        )
    }

    fun dictionary(query: String): InstantCard? {
        val word = dictionaryWord(query) ?: return null
        val encoded = URLEncoder.encode(word, StandardCharsets.UTF_8.name()).replace("+", "%20")
        val url = "https://duckduckgo.com/js/spice/dictionary/definition/$encoded"
        val body = runCatching { httpGet(url) }.getOrNull() ?: return null
        return parseDictionary(body, word)
    }

    fun dictionaryWord(query: String): String? {
        val q = query.trim()
        if (q.length !in 2..48) return null
        if (q.any { it == '?' || it == '!' }) return null
        val words = q.split(Regex("\\s+"))
        if (words.size > 3) return null
        if (words.any { it.length > 24 }) return null
        return q
    }

    fun parseDictionary(body: String, fallbackTitle: String): InstantCard? {
        val senses = ArrayList<InstantSense>()
        var title = fallbackTitle
        var source = ""
        for (obj in topObjects(body)) {
            val part = jsonString(obj, "partOfSpeech")
            val text = plain(jsonString(obj, "text"))
            if (text.isBlank()) continue
            val word = jsonString(obj, "word")
            if (word.isNotBlank()) title = word
            if (source.isBlank()) source = plain(jsonString(obj, "attributionText"))
            senses += InstantSense(part, text)
        }
        if (senses.isEmpty()) return null
        return InstantCard(title = title, senses = senses, source = source)
    }

    internal fun topObjects(raw: String): List<String> {
        val start = raw.indexOf('[')
        val end = raw.lastIndexOf(']')
        if (start < 0 || end <= start) return emptyList()
        val body = raw.substring(start + 1, end)
        val out = ArrayList<String>()
        var depth = 0
        var begin = -1
        var inString = false
        var escape = false
        for (i in body.indices) {
            val c = body[i]
            if (inString) {
                if (escape) {
                    escape = false
                } else if (c == '\\') {
                    escape = true
                } else if (c == '"') {
                    inString = false
                }
                continue
            }
            when (c) {
                '"' -> inString = true
                '{' -> {
                    if (depth == 0) begin = i
                    depth++
                }
                '}' -> {
                    depth--
                    if (depth == 0 && begin >= 0) {
                        out += body.substring(begin, i + 1)
                        begin = -1
                    }
                }
            }
        }
        return out
    }

    private fun jsonString(obj: String, key: String): String {
        val match = Regex("\"${Regex.escape(key)}\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"")
            .find(obj) ?: return ""
        return unescape(match.groupValues[1])
    }

    private fun unescape(raw: String): String = buildString {
        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            if (c != '\\' || i + 1 >= raw.length) {
                append(c)
                i++
                continue
            }
            when (val next = raw[i + 1]) {
                'n' -> append('\n')
                'r' -> append('\r')
                't' -> append('\t')
                else -> append(next)
            }
            i += 2
        }
    }

    private fun plain(raw: String): String =
        raw.replace(Regex("</?(?:ex|xref)>"), "")
            .replace(Regex("<[^>]+>"), "")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun httpGet(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 6000
            readTimeout = 6000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "Mozilla/5.0")
            setRequestProperty("Referer", "https://duckduckgo.com/")
        }
        return try {
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
