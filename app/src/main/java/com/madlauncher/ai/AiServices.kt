package com.madlauncher.ai

import android.content.Context
import com.madlauncher.tool.UserAi
import com.madlauncher.tool.UserAis
import java.util.UUID

/** An online AI that opens as its own web page inside MAD. */
data class AiService(
    val id: String,
    val name: String,
    val url: String,
    val builtIn: Boolean,
)

object AiServices {
    private const val PREFS = "mad_ai"

    val builtIns = listOf(
        AiService("chatgpt", "ChatGPT", "https://chatgpt.com/", true),
        AiService("gemini", "Gemini", "https://gemini.google.com/app", true),
        AiService("claude", "Claude", "https://claude.ai/new", true),
        AiService("grok", "Grok", "https://grok.com/", true),
        AiService("perplexity", "Perplexity", "https://www.perplexity.ai/", true),
        AiService("duckai", "Duck.ai", "https://duck.ai/", true),
        AiService("copilot", "Copilot", "https://copilot.microsoft.com/", true),
        AiService("lechat", "Le Chat", "https://chat.mistral.ai/chat", true),
    )

    private fun hidden(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet("hidden_services", emptySet()).orEmpty()

    /** Built-ins the user kept, then the ones they added (older "Ask AI" entries included). */
    fun load(context: Context): List<AiService> {
        val hide = hidden(context)
        val users = UserAis.load(context).map { AiService(it.id, it.name, startUrl(it.url), builtIn = false) }
        return builtIns.filterNot { it.id in hide } + users
    }

    fun hiddenBuiltIns(context: Context): List<AiService> {
        val hide = hidden(context)
        return builtIns.filter { it.id in hide }
    }

    fun add(context: Context, name: String, url: String): AiService {
        val created = UserAi(UUID.randomUUID().toString(), name.trim(), UserAis.normalize(url), needsLogin = true)
        UserAis.save(context, UserAis.load(context) + created)
        return AiService(created.id, created.name, startUrl(created.url), builtIn = false)
    }

    fun remove(context: Context, service: AiService) {
        if (service.builtIn) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            prefs.edit().putStringSet("hidden_services", hidden(context) + service.id).apply()
        } else {
            UserAis.save(context, UserAis.load(context).filterNot { it.id == service.id })
        }
    }

    fun restore(context: Context, service: AiService) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit().putStringSet("hidden_services", hidden(context) - service.id).apply()
    }

    fun selected(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("service", null)

    fun select(context: Context, id: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("service", id).apply()
    }

    /**
     * The page to start on. Old entries could carry "{query}"; the site's own box is used now,
     * so that part is dropped.
     */
    fun startUrl(raw: String): String {
        val url = UserAis.normalize(raw)
        if (!url.contains("{query}")) return url
        val q = url.indexOf('?')
        return if (q in 0 until url.indexOf("{query}")) url.substring(0, q) else url.replace("{query}", "")
    }
}
