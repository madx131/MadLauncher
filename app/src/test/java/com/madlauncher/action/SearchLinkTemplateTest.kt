package com.madlauncher.action

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SearchLinkTemplateTest {
    @Test
    fun replacesTestInTheQuery() {
        val template = SearchLinkTemplate.fromTestLink("https://www.youtube.com/results?search_query=test")
        assertEquals("https://www.youtube.com/results?search_query={query}", template)
    }

    @Test
    fun replacesEncodedTest() {
        val template = SearchLinkTemplate.fromTestLink("https://example.com/search?q=%54est")
        assertEquals("https://example.com/search?q={query}", template)
    }

    @Test
    fun ignoresTheWordWhenItIsOnlyInTheSiteName() {
        assertNull(SearchLinkTemplate.fromTestLink("https://test.example.com/"))
    }

    @Test
    fun keywordSkipsWordsAlreadyUsed() {
        assertEquals("maps", SearchLinkTemplate.suggestKeyword("Maps", setOf("map")))
        assertEquals("ig2", SearchLinkTemplate.suggestKeyword("Instagram", setOf("ig")))
    }

    @Test
    fun hebrewLabelUsesEnglishFromPackageOrHost() {
        assertEquals(
            "yad2",
            SearchLinkTemplate.suggestKeyword(
                "יד 2",
                emptySet(),
                packageName = "com.goldtouch.ct.yad2",
                templateUrl = "https://www.yad2.co.il/market/search?q={query}",
            ),
        )
        assertEquals("yad2", SearchLinkTemplate.fromHost("https://www.yad2.co.il/market/search?q={query}"))
        assertEquals("yad2", SearchLinkTemplate.fromPackage("com.goldtouch.ct.yad2"))
    }
}
