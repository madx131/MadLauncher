package com.madlauncher.action

import java.net.URLEncoder

/**
 * One DuckDuckGo bang per agent: ask.
 * Opens a chat in the app when installed, otherwise the ask URL.
 * Copy uses `{{{s}}}` for https://duckduckgo.com/newbang
 *
 * Copilot / Bing is intentionally omitted — their deep links open Bing's
 * in-app browser (AI mode) instead of a real Copilot chat grab.
 */
object AiAgents {
    data class Agent(
        val label: String,
        val packages: List<String>,
        val keywords: List<String>,
        val color: Long,
        val askUrl: String,
    )

    val all = listOf(
        Agent(
            "Grok",
            listOf("ai.x.grok", "com.xai.grok"),
            listOf("grok"),
            0xFF111111,
            askUrl = "https://grok.com/?q={query}",
        ),
        Agent(
            "ChatGPT",
            listOf("com.openai.chatgpt"),
            listOf("gpt", "chatgpt"),
            0xFF10A37F,
            askUrl = "https://chatgpt.com/?q={query}",
        ),
        Agent(
            "Gemini",
            listOf("com.google.android.apps.bard"),
            listOf("gemini", "bard"),
            0xFF4285F4,
            askUrl = "https://gemini.google.com/app?q={query}",
        ),
        Agent(
            "Claude",
            listOf("com.anthropic.claude"),
            listOf("claude"),
            0xFFD97706,
            askUrl = "https://claude.ai/new?q={query}",
        ),
        Agent(
            "Perplexity",
            listOf("ai.perplexity.app.android"),
            listOf("perplexity", "pplx"),
            0xFF20808D,
            askUrl = "https://www.perplexity.ai/?q={query}",
        ),
    )

    fun owns(packageName: String): Boolean = forPackage(packageName) != null

    fun forPackage(packageName: String): Agent? = all.firstOrNull { packageName in it.packages }

    fun trigger(agent: Agent): String = agent.keywords.first()

    fun agentFor(trigger: String): Agent? = all.firstOrNull { agent ->
        agent.keywords.any { it.equals(trigger, ignoreCase = true) }
    }

    fun askUrl(agent: Agent, query: String): String {
        val encoded = URLEncoder.encode(query, Charsets.UTF_8.name())
        return agent.askUrl.replace("{query}", encoded)
    }

    /** DuckDuckGo newbang paste: trigger, title, ask URL with {{{s}}}. */
    fun ddgLines(agent: Agent): String {
        val url = agent.askUrl.replace("{query}", "{{{s}}}")
        return "!${trigger(agent)}\nAsk ${agent.label}\n$url"
    }

    fun allDdgLines(): String = all.joinToString("\n\n---\n\n") { ddgLines(it) }

    fun defs(): List<SearchableAppDef> = all.map { agent ->
        SearchableAppDef(
            appName = agent.label,
            displayName = agent.label,
            keywords = agent.keywords,
            color = agent.color,
            packages = agent.packages,
            searchUrl = { q -> askUrl(agent, q) },
        )
    }
}
