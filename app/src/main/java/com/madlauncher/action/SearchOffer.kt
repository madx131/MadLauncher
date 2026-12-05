package com.madlauncher.action

/** Which search checks are real for an app. A color with no working search stays hidden. */
object SearchOffer {
    fun blueReady(packageName: String): Boolean {
        val pkg = packageName.trim()
        if (pkg.isEmpty() || UnofficialApps.isUnofficial(pkg)) return false
        return AppSearch.opensEmpty(pkg) ||
            SocialSearch.emptyTargets(pkg).isNotEmpty() ||
            EmptySearchLinks.urls(pkg).isNotEmpty()
    }

    fun greenReady(
        packageName: String,
        label: String = "",
        probeUrl: String = "",
        savedWorks: Boolean = false,
    ): Boolean {
        val pkg = packageName.trim()
        if (pkg.isEmpty() || UnofficialApps.isUnofficial(pkg)) return false
        if (savedWorks) return true
        if (AppSearch.carriesQuery(pkg)) return true
        if (FriendlyApps.canSearch(pkg)) return true
        if (AiAgents.owns(pkg)) return true
        if (ActionApps.needsContactSearch(pkg, label)) return true
        // A website is not an in-app search. Calendar turns those into a web page.
        return probeUrl.isNotBlank() &&
            !probeUrl.startsWith("http://") &&
            !probeUrl.startsWith("https://")
    }
}
