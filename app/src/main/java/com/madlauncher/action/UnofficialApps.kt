package com.madlauncher.action

/**
 * Patched and unofficial clients (ReVanced, Instander, Piko, Telegram forks).
 * They stay launchable. They do not get search checkmarks or Action Box search.
 */
object UnofficialApps {
    private val exact = setOf(
        "com.piko.twitter",
        "com.instander.android",
        "org.thunderdog.challegram",
        "nekox.messenger",
        "com.nekohasekai.telegram",
    )

    fun isUnofficial(packageName: String): Boolean {
        val pkg = packageName.trim().lowercase()
        if (pkg.isEmpty()) return false
        if (pkg in exact) return true
        return pkg.contains("revanced") ||
            pkg.contains("revancify") ||
            pkg.contains(".rvx.") ||
            pkg.startsWith("app.rvx.") ||
            pkg.contains("vanced") ||
            pkg.contains("morphe") ||
            pkg.contains("instander") ||
            pkg.contains(".piko.") ||
            pkg.startsWith("com.piko.") ||
            pkg.contains("challegram") ||
            pkg.contains("nekox") ||
            pkg.contains("nekohasekai")
    }
}
