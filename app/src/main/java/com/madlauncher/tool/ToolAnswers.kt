package com.madlauncher.tool

import com.madlauncher.action.InstantAnswer
import com.madlauncher.action.InstantAnswerClient
import com.madlauncher.action.LiveRates
import java.util.Locale

/** Short answers for MAD Tools. A missing app falls back to a bang-style instant answer. */
object ToolAnswers {
    fun translate(text: String, from: String, to: String, translatorInstalled: Boolean): InstantAnswer? {
        val body = text.trim()
        if (body.isEmpty()) return null
        LiveRates.translate(body, from, to)?.let { translated ->
            return InstantAnswer(
                heading = body,
                text = translated,
                source = "Translate",
                url = "",
                fromDuckDuckGo = false,
            )
        }
        if (translatorInstalled) return null
        val language = if (to == "en") "English" else Locale.forLanguageTag(to).displayLanguage
        return InstantAnswerClient.fetch("translate $body to $language")
    }

    fun currency(amount: String, from: String, to: String): InstantAnswer? {
        val value = amount.trim().ifBlank { return null }
        LiveRates.useDuckDuckGo = true
        return LiveRates.currency("$value $from to $to")
    }

    fun ask(query: String): InstantAnswer? {
        val q = query.trim()
        if (q.isEmpty()) return null
        return InstantAnswerClient.fetch(q)
    }
}
