package com.madlauncher.action

/** Google's own apps outrank the phone maker's copy of the same kind of app. */
object OfficialApps {
    fun rank(packageName: String): Int {
        val pkg = packageName.lowercase()
        if (pkg.isBlank()) return 9
        if (pkg.startsWith("com.google.") ||
            pkg == "com.android.vending" ||
            pkg == "com.android.chrome" ||
            pkg == "com.chrome.android"
        ) {
            return 0
        }
        if (pkg.startsWith("com.android.")) return 2
        if (isOem(pkg)) return 4
        return 3
    }

    fun <T> prefer(items: List<T>, packageName: (T) -> String): T? {
        if (items.isEmpty()) return null
        return items.minWithOrNull(compareBy({ rank(packageName(it)) }, { packageName(it) }))
    }

    private fun isOem(pkg: String): Boolean {
        return pkg.contains("xiaomi") ||
            pkg.contains("miui") ||
            pkg.startsWith("com.mi.") ||
            pkg.contains("hyperos") ||
            pkg.contains("samsung") ||
            pkg.contains("sec.android") ||
            pkg.contains("huawei") ||
            pkg.contains("hihonor") ||
            pkg.contains("oppo") ||
            pkg.contains("coloros") ||
            pkg.contains("oneplus") ||
            pkg.contains("oplus") ||
            pkg.contains("vivo") ||
            pkg.contains("motorola") ||
            pkg.contains("sonyericsson") ||
            pkg.contains("sony") ||
            pkg.contains("lge") ||
            pkg.contains("asus")
    }
}
