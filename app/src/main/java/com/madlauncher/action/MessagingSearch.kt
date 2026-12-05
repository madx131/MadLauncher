package com.madlauncher.action

/** Chat and call apps whose search is people and groups, not a web page. */
object MessagingSearch {
    data class App(
        val label: String,
        val packages: List<String>,
        val accountType: String,
        val keywords: List<String>,
    )

    val apps = listOf(
        App("WhatsApp", listOf("com.whatsapp", "com.whatsapp.w4b"), "com.whatsapp", listOf("wa", "wapp", "whatsapp")),
        App(
            "Telegram",
            listOf(
                "org.telegram.messenger",
                "org.telegram.messenger.web",
            ),
            "org.telegram.messenger",
            listOf("tg", "telegram"),
        ),
        App("Signal", listOf("org.thoughtcrime.securesms"), "org.thoughtcrime.securesms", listOf("signal")),
        App("Viber", listOf("com.viber.voip"), "com.viber.voip", listOf("viber")),
        // Facebook Messenger: no reliable chat deep link / a11y search — not a contact-search target.
        App("Discord", listOf("com.discord"), "com.discord", listOf("dc", "discord")),
        App("Slack", listOf("com.Slack"), "com.Slack", listOf("slack")),
        App("Instagram", listOf("com.instagram.android"), "com.instagram.android", listOf("ig")),
    )

    private val dialerPackages = setOf(
        "com.google.android.dialer",
        "com.android.dialer",
        "com.samsung.android.dialer",
        "com.android.phone",
    )

    private val smsPackages = setOf(
        "com.google.android.apps.messaging",
        "com.android.mms",
        "com.samsung.android.messaging",
    )

    fun matchPackage(pkg: String): App? = apps.firstOrNull { pkg in it.packages }

    fun isMessaging(pkg: String): Boolean = matchPackage(pkg) != null

    fun isPhone(pkg: String): Boolean =
        pkg in dialerPackages || ContactReach.isDialerPackage(pkg)

    fun isSms(pkg: String): Boolean = pkg in smsPackages

    /** People search — messaging, dialer/caller-ID, and contacts categories. */
    fun isContactTarget(pkg: String, label: String = ""): Boolean =
        ActionApps.needsContactSearch(pkg, label)

    /** Digits, spaces, and an optional leading +. Returns the digits, or null when the text is a name. */
    fun digitsOnly(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        if (!trimmed.all { it.isDigit() || it == '+' || it == ' ' || it == '-' || it == '(' || it == ')' }) return null
        val digits = trimmed.filter { it.isDigit() }
        return digits.takeIf { it.length >= 3 }
    }

    fun accountType(pkg: String): String? = when (pkg) {
        "com.whatsapp.w4b" -> "com.whatsapp.w4b"
        else -> matchPackage(pkg)?.accountType
    }

    /** Contact rows these apps attach to a person, even when the account type is the phone book. */
    fun contactMimes(pkg: String): List<String> = when {
        pkg == "com.whatsapp.w4b" -> listOf(
            "vnd.android.cursor.item/vnd.com.whatsapp.w4b.profile",
            "vnd.android.cursor.item/vnd.com.whatsapp.w4b.voip.call",
        )
        pkg.contains("whatsapp") -> listOf(
            "vnd.android.cursor.item/vnd.com.whatsapp.profile",
            "vnd.android.cursor.item/vnd.com.whatsapp.voip.call",
            "vnd.android.cursor.item/vnd.com.whatsapp.video.call",
        )
        pkg.contains("telegram") -> listOf("vnd.android.cursor.item/vnd.org.telegram.messenger.android.profile")
        pkg.contains("securesms") -> listOf("vnd.android.cursor.item/vnd.org.thoughtcrime.securesms.contact")
        else -> emptyList()
    }
}
