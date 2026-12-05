package com.madlauncher.action

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiAgentsTest {
    @Test
    fun copilotAskIsDropped() {
        assertNull(AiAgents.agentFor("copilot"))
        assertNull(AiAgents.forPackage("com.microsoft.bing"))
        assertNull(AiAgents.forPackage("com.microsoft.copilot"))
        assertTrue(AiAgents.all.none { it.label.equals("Copilot", ignoreCase = true) })
    }

    @Test
    fun grokAskStillWorks() {
        val agent = AiAgents.all.first { it.label == "Grok" }
        assertEquals("grok", AiAgents.trigger(agent))
        assertEquals("https://grok.com/?q=cats", AiAgents.askUrl(agent, "cats"))
        assertEquals(
            "!grok\nAsk Grok\nhttps://grok.com/?q={{{s}}}",
            AiAgents.ddgLines(agent),
        )
    }
}
