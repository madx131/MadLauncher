package com.madlauncher.action

/**
 * Searches that stay inside the installed app and carry the words.
 * A website link is not enough: Calendar claims its site and shows a web page,
 * and its search activity is not exported. Translate only reads `/m/translate?q=`.
 */
object AppSearch {
    enum class Kind { VIEW, SEARCH, WEB_SEARCH, GMS_SEARCH }

    data class Handoff(val kind: Kind, val url: String = "")

    fun carriesQuery(packageName: String): Boolean = green(packageName, "x") != null

    fun opensEmpty(packageName: String): Boolean = blue(packageName) != null

    /** Green: the query is part of the handoff. Blank query is not green. */
    fun green(packageName: String, query: String): Handoff? {
        val q = query.trim()
        if (q.isEmpty()) return null
        return when (packageName.trim().lowercase()) {
            "com.google.android.apps.translate" -> Handoff(Kind.VIEW, translateUrl(q))
            "com.google.android.gm" -> Handoff(Kind.SEARCH)
            "com.google.android.apps.docs" -> Handoff(Kind.GMS_SEARCH)
            "com.google.android.youtube" ->
                Handoff(Kind.VIEW, "https://www.youtube.com/results?search_query=${enc(q)}")
            "com.google.android.apps.youtube.music" ->
                Handoff(Kind.VIEW, "https://music.youtube.com/search?q=${enc(q)}")
            "com.android.vending" -> Handoff(Kind.VIEW, "market://search?q=${enc(q)}")
            "com.google.android.apps.maps" -> Handoff(Kind.VIEW, "geo:0,0?q=${enc(q)}")
            "com.google.android.apps.photos" ->
                Handoff(Kind.VIEW, "https://photos.google.com/search/${enc(q)}")
            "com.google.android.googlequicksearchbox" -> Handoff(Kind.WEB_SEARCH)
            "com.android.chrome", "com.chrome.android" ->
                Handoff(Kind.VIEW, "https://www.google.com/search?q=${enc(q)}")
            "com.amazon.mshop.android.shopping" ->
                Handoff(Kind.VIEW, "https://www.amazon.com/s?k=${enc(q)}")
            "com.twitter.android", "com.x.android" ->
                Handoff(Kind.VIEW, "https://x.com/search?q=${enc(q)}")
            else -> null
        }
    }

    /** Blue: an in-app search screen with the box empty. Launching the app is not this. */
    fun blue(packageName: String): Handoff? = when (packageName.trim().lowercase()) {
        "com.google.android.apps.photos" ->
            Handoff(Kind.VIEW, "https://photos.google.com/search")
        else -> null
    }

    fun translateUrl(text: String, from: String = "auto", to: String = "en"): String {
        return "https://translate.google.com/m/translate?sl=${enc(from)}&tl=${enc(to)}&q=${enc(text)}"
    }

    private fun enc(q: String): String =
        java.net.URLEncoder.encode(q, Charsets.UTF_8.name()).replace("+", "%20")
}
