package com.madlauncher.action

/**
 * In-app search for social apps.
 * X still carries the query. Every other social app, plus its lite app and its
 * separate chat app, opens the search screen with the bar empty.
 */
object SocialSearch {
    private data class EmptyFamily(
        val needles: List<String>,
        val urls: List<String>,
    )

    /** Longer package pieces must come before shorter ones that they contain. */
    private val emptyFamilies = listOf(
        EmptyFamily(listOf("facebook.katana", "facebook.lite"), listOf("fb://search")),
        EmptyFamily(listOf("facebook.orca", "facebook.mlite"), emptyList()),
        EmptyFamily(listOf("instagram.barcelona"), listOf("https://www.threads.net/search")),
        EmptyFamily(
            listOf("instagram"),
            listOf("instagram://search", "https://www.instagram.com/explore/"),
        ),
        EmptyFamily(listOf("truthsocial"), listOf("https://truthsocial.com/search")),
        EmptyFamily(listOf("snapchat"), listOf("snapchat://search", "https://www.snapchat.com/explore")),
        EmptyFamily(listOf("linkedin"), listOf("https://www.linkedin.com/search/results/all/")),
        EmptyFamily(listOf("reddit"), listOf("https://www.reddit.com/search")),
        EmptyFamily(
            listOf("zhiliaoapp", "musically", "ugc.trill"),
            listOf(
                "snssdk1233://search",
                "snssdk1180://search",
                "tiktok://search",
                "musically://search",
            ),
        ),
        EmptyFamily(listOf("blueskyweb", "bsky"), listOf("https://bsky.app/search")),
        EmptyFamily(listOf("pinterest"), listOf("https://www.pinterest.com/search/pins/")),
        EmptyFamily(listOf("tumblr"), listOf("https://www.tumblr.com/search")),
        EmptyFamily(listOf("vkontakte"), listOf("https://vk.com/search")),
        EmptyFamily(listOf("sina.weibo", "weibo"), listOf("https://weibo.com/search")),
        EmptyFamily(listOf("joinmastodon"), emptyList()),
        EmptyFamily(listOf("discord"), emptyList()),
    )

    fun urls(packageName: String, query: String): List<String> {
        if (UnofficialApps.isUnofficial(packageName)) return emptyList()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        val q = java.net.URLEncoder.encode(trimmed, Charsets.UTF_8.name()).replace("+", "%20")
        emptyFamily(packageName)?.let { family ->
            return (queryLinks(packageName, q) + family.urls).filter { it.isNotBlank() }.distinct()
        }
        val pkg = packageName.lowercase()
        return when {
            pkg.contains("twitter") || pkg == "com.x.android" || pkg.startsWith("com.x.android.") ->
                listOf(
                    "https://x.com/search?q=$q",
                    "https://twitter.com/search?q=$q",
                    "twitter://search?query=$q",
                )
            else -> emptyList()
        }
    }

    fun hasSearch(packageName: String): Boolean = urls(packageName, "q").isNotEmpty()

    /** Search screen with no query. In-app links come before any website. */
    fun emptyTargets(packageName: String): List<String> {
        val urls = emptyFamily(packageName)?.urls.orEmpty()
        return urls.sortedBy { if (it.startsWith("http")) 1 else 0 }
    }

    /** Search screen with no query. Null means open the app itself; Messenger has no public search link. */
    fun emptySearch(packageName: String): String? = emptyTargets(packageName).firstOrNull()

    /** Social apps and their lite / chat spin-offs. X keeps the query-carrying search. */
    fun isEmptyBangFamily(packageName: String): Boolean {
        if (FriendlyApps.canSearch(packageName)) return false
        return emptyFamily(packageName) != null
    }

    /** A saved Action Box search still sends the words when the template has a query slot. */
    fun templateCarriesQuery(template: String): Boolean {
        return "{query}" in template || "{q}" in template || "{{{s}}}" in template
    }

    /**
     * Empty bang when the app only opens its search screen.
     * A stored template that still contains the query keeps the normal Action Box search.
     */
    fun usesEmptyBang(packageName: String, storedTemplates: List<String> = emptyList()): Boolean {
        if (!isEmptyBangFamily(packageName)) return false
        return storedTemplates.none { templateCarriesQuery(it) }
    }

    /** Green check: a link that still carries the words. Tried before the empty search screen. */
    private fun queryLinks(packageName: String, q: String): List<String> {
        val pkg = packageName.lowercase()
        if (pkg.contains("facebook.orca") || pkg.contains("facebook.mlite") ||
            pkg.contains("discord") || pkg.contains("joinmastodon")
        ) {
            return emptyList()
        }
        return when {
            pkg.contains("zhiliaoapp") || pkg.contains("musically") || pkg.contains("ugc.trill") ->
                listOf(
                    "snssdk1233://search?keyword=$q",
                    "snssdk1180://search?keyword=$q",
                    "tiktok://search?keyword=$q",
                    "https://www.tiktok.com/search?q=$q",
                )
            pkg.contains("instagram.barcelona") -> listOf("https://www.threads.net/search?q=$q")
            pkg.contains("instagram") ->
                listOf("instagram://search?q=$q", "https://www.instagram.com/explore/search/keyword/?q=$q")
            pkg.contains("facebook") ->
                listOf("fb://search?query=$q", "https://www.facebook.com/search/top/?q=$q")
            pkg.contains("reddit") -> listOf("https://www.reddit.com/search/?q=$q")
            pkg.contains("linkedin") -> listOf("https://www.linkedin.com/search/results/all/?keywords=$q")
            pkg.contains("bluesky") || pkg.contains("bsky") -> listOf("https://bsky.app/search?q=$q")
            pkg.contains("pinterest") -> listOf("https://www.pinterest.com/search/pins/?q=$q")
            pkg.contains("tumblr") -> listOf("https://www.tumblr.com/search/$q")
            pkg.contains("vkontakte") -> listOf("https://vk.com/search?q=$q")
            pkg.contains("weibo") -> listOf("https://s.weibo.com/weibo?q=$q")
            pkg.contains("truthsocial") -> listOf("https://truthsocial.com/search?q=$q")
            pkg.contains("snapchat") -> listOf("https://www.snapchat.com/explore/$q")
            else -> emptyList()
        }
    }

    private fun emptyFamily(packageName: String): EmptyFamily? {
        val pkg = packageName.lowercase()
        if (UnofficialApps.isUnofficial(pkg)) return null
        return emptyFamilies.firstOrNull { family -> family.needles.any { pkg.contains(it) } }
    }
}
