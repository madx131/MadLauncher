package com.madlauncher.tool

import org.junit.Assert.assertEquals
import org.junit.Test

class DuckAiTest {
    @Test
    fun askFillsTheUsersQuerySlot() {
        val ai = UserAi("1", "Duck", "https://duck.ai/?q={query}", needsLogin = false)
        assertEquals("https://duck.ai/?q=hello+world", UserAis.askUrl(ai, "hello world"))
    }

    @Test
    fun loginSiteOpensAsTheUserWroteIt() {
        val ai = UserAi("1", "Claude", "claude.ai/new", needsLogin = true)
        assertEquals("https://claude.ai/new", UserAis.askUrl(ai, "hi"))
    }

    @Test
    fun dictionaryCardReadsTheSpicePayload() {
        val body = """
            ddg_spice_dictionary_definition([
              {"partOfSpeech":"preposition","text":"situated directly <ex>below</ex>","word":"underneath","attributionText":"from Oxford"},
              {"partOfSpeech":"adverb","text":"in a lower place","word":"underneath","attributionText":"from Oxford"}
            ]);
        """.trimIndent()
        val card = DuckInstant.parseDictionary(body, "underneath")
        assertEquals("underneath", card?.title)
        assertEquals(2, card?.senses?.size)
        assertEquals("preposition", card?.senses?.get(0)?.partOfSpeech)
        assertEquals("situated directly below", card?.senses?.get(0)?.text)
        assertEquals("from Oxford", card?.source)
    }
}
