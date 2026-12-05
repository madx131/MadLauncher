package com.madlauncher.action

import org.junit.Assert.assertEquals
import org.junit.Test

class BangRankTest {
    @Test
    fun installedAppBeatsCatalogName() {
        val apps = listOf(
            RankedApp("com.instagram.android", "Instagram", listOf("ig", "inst", "instagram"), "instagram.com"),
        )
        val catalog = listOf(
            BangEntry("iec", "Institut d'Estudis Catalans", "https://iec.cat/?q={{{s}}}", rank = 50),
            BangEntry("ig", "Instagram", "https://www.instagram.com/explore/tags/{{{s}}}", rank = 80),
            BangEntry("instant", "Instant Gaming", "https://www.instant-gaming.com/en/search/?q={{{s}}}", rank = 40),
        )
        val ranked = BangRank.rank("inst", apps, catalog, emptyMap())
        assertEquals("com.instagram.android", ranked.first().packageName)
        assertEquals(false, ranked.any { it.entry?.trigger == "ig" })
    }

    @Test
    fun usageSortsAheadOfTheRest() {
        val catalog = listOf(
            BangEntry("wiki", "Wikipedia", "https://en.wikipedia.org/wiki/{{{s}}}", rank = 10),
            BangEntry("w", "Wolfram", "https://www.wolframalpha.com/input?i={{{s}}}", rank = 90),
        )
        val ranked = BangRank.rank("w", emptyList(), catalog, mapOf("wiki" to 4))
        assertEquals("wiki", ranked.first().keyword)
    }
}
