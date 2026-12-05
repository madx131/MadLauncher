package com.madlauncher.action

import java.net.URLDecoder

/** Turns a shared "search for test" link into a `{query}` template. No Android types, so tests can run on the JVM. */
object SearchLinkTemplate {
    private val genericPkgParts = setOf(
        "com", "org", "net", "io", "app", "apps", "android", "mobile", "free",
        "lite", "pro", "dev", "debug", "release", "client", "official", "ct",
    )

    fun fromTestLink(raw: String): String? {
        val trimmed = raw.trim()
        val scheme = when {
            trimmed.startsWith("https://") -> "https://"
            trimmed.startsWith("http://") -> "http://"
            else -> return null
        }
        val rest = trimmed.removePrefix(scheme)
        val slash = rest.indexOf('/')
        val question = rest.indexOf('?')
        val hostEnd = listOf(slash, question).filter { it >= 0 }.minOrNull() ?: return null
        if (hostEnd <= 0) return null
        val tail = rest.substring(hostEnd)
        val replaced = replaceTest(tail) ?: return null
        return scheme + rest.substring(0, hostEnd) + replaced
    }

    fun apply(template: String, query: String): String {
        val encoded = java.net.URLEncoder.encode(query, Charsets.UTF_8.name())
        return template
            .replace("{query}", encoded)
            .replace("{{{s}}}", encoded)
            .replace("{q}", encoded)
    }

    /** True when the bang is Latin/digits only — good for DuckDuckGo and ! typing. */
    fun isEnglishBang(word: String): Boolean {
        val w = word.trim().removePrefix("!").lowercase()
        return w.isNotEmpty() && w.all { it in 'a'..'z' || it in '0'..'9' }
    }

    /**
     * Default bang is always English ASCII, even when the app label is localized
     * (e.g. "יד 2" → yad2 from the package / yad2.co.il host).
     */
    fun suggestKeyword(
        label: String,
        taken: Set<String>,
        packageName: String = "",
        templateUrl: String = "",
    ): String {
        val asciiLabel = label.lowercase().filter { it in 'a'..'z' || it in '0'..'9' }
        val short = knownShort(asciiLabel)
            ?: fromHost(templateUrl)
            ?: fromPackage(packageName)
            ?: asciiLabel.take(4).takeIf { it.length >= 2 }
            ?: "app"
        if (short !in taken) return short
        var n = 2
        while ("$short$n" in taken) n++
        return "$short$n"
    }

    private fun knownShort(letters: String): String? = when {
        letters.startsWith("instagram") -> "ig"
        letters.startsWith("youtube") -> "yt"
        letters == "x" || letters.startsWith("twitter") -> "x"
        letters.startsWith("whatsapp") -> "wa"
        letters.startsWith("telegram") -> "tg"
        letters.startsWith("facebook") -> "fb"
        letters.startsWith("reddit") -> "rd"
        letters.startsWith("spotify") -> "sp"
        else -> null
    }

    /** `https://www.yad2.co.il/...` → yad2 */
    internal fun fromHost(url: String): String? {
        if (url.isBlank()) return null
        val host = url.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore('/')
            .substringBefore('?')
            .lowercase()
            .removePrefix("www.")
            .removePrefix("m.")
            .removePrefix("mobile.")
        if (host.isBlank()) return null
        val site = host.substringBefore('.')
        return site.takeIf { it.length >= 2 && it.all { ch -> ch in 'a'..'z' || ch in '0'..'9' } }
            ?.take(12)
    }

    /** `com.goldtouch.ct.yad2` → yad2 */
    internal fun fromPackage(packageName: String): String? {
        if (packageName.isBlank()) return null
        val parts = packageName.lowercase().split('.')
            .filter { part ->
                part.length >= 2 &&
                    part !in genericPkgParts &&
                    part.all { it in 'a'..'z' || it in '0'..'9' }
            }
        return parts.lastOrNull()?.take(12)
    }

    private fun replaceTest(tail: String): String? {
        val encoded = Regex("%74%65%73%74", RegexOption.IGNORE_CASE)
        encoded.find(tail)?.let { match ->
            return tail.replaceRange(match.range, "{query}")
        }
        val plain = tail.indexOf("test", ignoreCase = true)
        if (plain >= 0) return tail.replaceRange(plain, plain + 4, "{query}")
        val decoded = runCatching { URLDecoder.decode(tail, Charsets.UTF_8.name()) }.getOrDefault(tail)
        val decodedAt = decoded.indexOf("test", ignoreCase = true)
        if (decodedAt < 0) return null
        return decoded.replaceRange(decodedAt, decodedAt + 4, "{query}")
    }
}
