package com.madlauncher.action

/**
 * Apps whose Search or Post stays inside the app.
 * A green check marks these icons. Every other app opens only.
 */
object FriendlyApps {
    enum class Extra { SEARCH, POST }

    private data class Entry(
        val packages: Set<String>,
        val extras: Set<Extra>,
        val packagePrefix: String? = null,
    )

    private val entries = listOf(
        Entry(
            packages = setOf("com.twitter.android", "com.x.android"),
            extras = setOf(Extra.SEARCH, Extra.POST),
            packagePrefix = "com.x.android.",
        ),
        Entry(
            packages = setOf("com.google.android.youtube"),
            extras = setOf(Extra.SEARCH),
        ),
        Entry(
            packages = setOf("com.google.android.apps.youtube.music"),
            extras = setOf(Extra.SEARCH),
        ),
        Entry(
            packages = setOf("com.github.libretube"),
            extras = setOf(Extra.SEARCH),
        ),
        Entry(
            packages = setOf("org.videolan.vlc"),
            extras = setOf(Extra.SEARCH),
        ),
        Entry(
            packages = setOf("com.spotify.music"),
            extras = setOf(Extra.SEARCH),
        ),
        Entry(
            packages = setOf("com.android.vending"),
            extras = setOf(Extra.SEARCH),
        ),
        Entry(
            packages = setOf("com.google.android.apps.maps"),
            extras = setOf(Extra.SEARCH),
        ),
    )

    fun isFriendly(packageName: String): Boolean = entry(packageName) != null

    fun canSearch(packageName: String): Boolean = Extra.SEARCH in extras(packageName)

    fun canPost(packageName: String): Boolean = Extra.POST in extras(packageName)

    fun extras(packageName: String): Set<Extra> = entry(packageName)?.extras ?: emptySet()

    private fun entry(packageName: String): Entry? {
        val pkg = packageName.lowercase()
        if (UnofficialApps.isUnofficial(pkg)) return null
        return entries.firstOrNull { item ->
            pkg in item.packages || (item.packagePrefix != null && pkg.startsWith(item.packagePrefix))
        }
    }
}
