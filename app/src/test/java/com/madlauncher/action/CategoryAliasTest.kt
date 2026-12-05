package com.madlauncher.action

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CategoryAliasTest {
    @Test
    fun productWordSkipsTheCompanyAndTheTagline() {
        assertEquals("perplexity", CategoryAlias.word("Perplexity - Ask Anything"))
        assertEquals("copilot", CategoryAlias.word("Microsoft Copilot"))
        assertEquals("truth", CategoryAlias.word("Truth Social"))
        assertEquals("snapchat", CategoryAlias.word("Snapchat"))
        assertNull(CategoryAlias.word("AI"))
    }
}
