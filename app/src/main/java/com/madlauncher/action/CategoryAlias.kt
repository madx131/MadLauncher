package com.madlauncher.action

/**
 * One typed word for an app Action Box already recognizes.
 * "Perplexity - Ask Anything" becomes perplexity. "Microsoft Copilot" becomes copilot.
 */
object CategoryAlias {
    private val generic = setOf(
        "microsoft", "google", "meta", "amazon", "samsung", "xiaomi",
        "the", "app", "official", "inc", "android", "mobile", "my", "ask",
    )
    private val commands = setOf(
        "msg", "message", "mail", "email", "post", "social", "call", "phone",
        "video", "note", "notes", "trans", "translate", "go", "games", "game",
        "help", "calc", "update", "contact", "sticky", "remind", "schedule",
        "ai", "abs",
    )

    fun word(label: String): String? {
        val words = label.split(Regex("[^A-Za-z0-9]+"))
            .map { it.lowercase().filter { ch -> ch.isLetter() } }
            .filter { it.length >= 3 }
        return words.firstOrNull { it !in generic && it !in commands }
    }
}
