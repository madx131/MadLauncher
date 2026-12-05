package com.madlauncher.action

/**
 * Compatible Apps is the tested set plus the searchable app catalog.
 * Website-only shortcuts (no package) are left out.
 * Action Box Settings lists these with the short name and the choices the box offers.
 */
object CompatibleApps {
    enum class Choice { OPEN, SEARCH, POST, MESSAGE, EMAIL, SCHEDULE, BROWSER }

    data class Entry(
        val name: String,
        val packages: List<String>,
    )

    private val checked = listOf(
        Entry("X", listOf("com.twitter.android", "com.x.android")),
        Entry("YouTube", listOf("com.google.android.youtube")),
        Entry("YouTube Music", listOf("com.google.android.apps.youtube.music")),
        Entry("LibreTube", listOf("com.github.libretube")),
        Entry("VLC", listOf("org.videolan.vlc")),
        Entry("Spotify", listOf("com.spotify.music")),
        Entry("Play Store", listOf("com.android.vending")),
        Entry("Maps", listOf("com.google.android.apps.maps")),
        Entry("NewPipe", listOf("org.schabi.newpipe")),
        Entry("AntennaPod", listOf("de.danoeh.antennapod")),
        Entry("Droid-ify", listOf("com.looker.droidify")),
        Entry("Neo Store", listOf("com.machiav3lli.fdroid")),
        Entry("Aurora Store", listOf("com.aurora.store")),
        Entry("F-Droid", listOf("org.fdroid.fdroid")),
        Entry("Obtainium", listOf("dev.imranr.obtainium")),
        Entry("Organic Maps", listOf("app.organicmaps")),
        Entry("Mastodon", listOf("org.joinmastodon.android")),
        Entry("Element", listOf("im.vector.app")),
        Entry("Drive", listOf("com.google.android.apps.docs")),
        Entry("Gmail", listOf("com.google.android.gm")),
        Entry("Calendar", listOf("com.google.android.calendar")),
        Entry("Photos", listOf("com.google.android.apps.photos")),
        Entry("Google", listOf("com.google.android.googlequicksearchbox")),
        Entry("Chrome", listOf("com.android.chrome", "com.chrome.android")),
        Entry("Messages", listOf("com.google.android.apps.messaging")),
    )

    /** Checked apps, then searchable-catalog apps that have a package. Web-only sites are skipped. */
    val tested: List<Entry> = run {
        val entries = ArrayList<Entry>()
        val byPkg = LinkedHashMap<String, Int>()
        fun add(name: String, packages: List<String>) {
            val pkgs = packages.filter { it.isNotBlank() }.distinct()
            if (pkgs.isEmpty()) return
            val existing = pkgs.firstNotNullOfOrNull { byPkg[it] }
            if (existing == null) {
                val index = entries.size
                entries.add(Entry(name, pkgs))
                pkgs.forEach { byPkg[it] = index }
            } else {
                val prior = entries[existing]
                val merged = (prior.packages + pkgs).distinct()
                entries[existing] = prior.copy(packages = merged)
                merged.forEach { byPkg.putIfAbsent(it, existing) }
            }
        }
        checked.forEach { add(it.name, it.packages) }
        SearchableApps.catalog.forEach { add(it.appName, it.packages) }
        entries
    }

    fun shortNames(entry: Entry): List<String> {
        val names = LinkedHashSet<String>()
        entry.packages.forEach { pkg ->
            CommonAppShortcuts.byPackage(pkg)?.phrases?.let { names.addAll(it) }
        }
        return names.toList()
    }

    fun choices(entry: Entry): List<Choice> {
        val out = LinkedHashSet<Choice>()
        out.add(Choice.OPEN)
        if (entry.packages.any { FriendlyApps.canSearch(it) }) out.add(Choice.SEARCH)
        if (entry.packages.any { FriendlyApps.canPost(it) }) out.add(Choice.POST)
        val addon = entry.packages.firstNotNullOfOrNull { CommonAppShortcuts.byPackage(it)?.addon }
        when (addon) {
            SpaceAddon.CHAT -> out.add(Choice.MESSAGE)
            SpaceAddon.EMAIL -> out.add(Choice.EMAIL)
            SpaceAddon.SCHEDULE, SpaceAddon.REMINDER -> out.add(Choice.SCHEDULE)
            else -> Unit
        }
        if (entry.packages.any { pkg ->
                FriendlyApps.isFriendly(pkg) && SocialBrowserApps.webUrl(pkg) != null
            }
        ) {
            out.add(Choice.BROWSER)
        }
        return out.toList()
    }

    fun hasExtra(entry: Entry): Boolean =
        choices(entry).any { it == Choice.SEARCH || it == Choice.POST }
}
