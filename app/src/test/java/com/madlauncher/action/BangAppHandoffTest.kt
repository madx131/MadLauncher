package com.madlauncher.action

import com.madlauncher.data.LaunchableApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Bang name equals app label, and the bang URL is what the handoff opens. */
class BangAppHandoffTest {
    @Test
    fun matchingLabelReplacesTheBang() {
        BangCatalog.load(
            """
            w	10	Wikipedia	https://en.wikipedia.org/wiki/Special:Search?search={{{s}}}
            g	9	Google	https://www.google.com/search?q={{{s}}}
            """.trimIndent(),
        )
        val links = SearchableApps.bangLinks(
            listOf(LaunchableApp("Wikipedia", "org.wikipedia", "Main", null)),
        )
        assertEquals(setOf("w"), links.triggers)
        val app = links.apps.single()
        assertEquals("org.wikipedia", app.app.packageName)
        assertTrue(app.def.urlsFor("cat").single().contains("Special:Search"))
    }

    @Test
    fun googlePrefixMatchesTheShorterAppName() {
        BangCatalog.load(
            """
            gm	10	Google Maps	https://google.com/maps?q={{{s}}}
            map	2	Google Maps	http://maps.google.com/maps?q={{{s}}}
            tr	8	Google Translate	http://translate.google.com/#auto/en/{{{s}}}
            """.trimIndent(),
        )
        val links = SearchableApps.bangLinks(
            listOf(
                LaunchableApp("Maps", "com.google.android.apps.maps", "Main", null),
                LaunchableApp("Translate", "com.google.android.apps.translate", "Main", null),
            ),
        )
        assertEquals(setOf("gm", "map", "tr"), links.triggers)
        assertEquals(2, links.apps.size)
    }

    @Test
    fun unmatchedLabelIsNotAHandoff() {
        BangCatalog.load(
            """
            w	10	Wikipedia	https://en.wikipedia.org/wiki/Special:Search?search={{{s}}}
            """.trimIndent(),
        )
        val links = SearchableApps.bangLinks(
            listOf(LaunchableApp("Notes", "com.example.notes", "Main", null)),
        )
        assertTrue(links.apps.isEmpty())
        assertTrue(links.triggers.isEmpty())
    }

    @Test
    fun knownNonSearchBangsKeepTheirRealUrls() {
        BangCatalog.load(
            """
            wapp	57	WhatsApp	https://api.whatsapp.com/send?phone={{{s}}}&text=
            tlgrm	108	Telegram	https://web.telegram.org/#/im?p={{{s}}}
            17t	11	17TRACK	http://www.17track.net/en/track?nums={{{s}}}
            w	80	Wikipedia	https://en.wikipedia.org/wiki/Special:Search?search={{{s}}}
            """.trimIndent(),
        )
        assertTrue(BangCatalog.exact("wapp")!!.url.contains("phone="))
        assertTrue(BangCatalog.exact("tlgrm")!!.url.contains("#/im?p="))
        assertTrue(BangCatalog.exact("17t")!!.url.contains("nums="))
        assertTrue(BangCatalog.exact("w")!!.url.contains("Special:Search"))
    }

    @Test
    fun duplicateSiteKeepsTheHighestRankAndHidesEngines() {
        BangCatalog.load(
            """
            gm	100	Google Maps	https://google.com/maps?q={{{s}}}
            map	2	Google Maps	http://maps.google.com/maps?q={{{s}}}
            s	50	startpage.com	https://startpage.com/?q={{{s}}}
            ai	40	Duck.ai	https://duckduckgo.com/?q={{{s}}}&ia=chat
            """.trimIndent(),
        )
        assertEquals(listOf("grok", "gm", "ai"), BangList.usable().map { it.trigger })
    }

    @Test
    fun spellingAndLanguageAliasesCollapseButLanguagesStay() {
        BangCatalog.load(
            """
            w	100	Wikipedia	https://en.wikipedia.org/wiki/Special:Search?search={{{s}}}
            wen	50	Wikipedia (EN)	http://en.wikipedia.org/wiki/Special:Search?search={{{s}}}
            wikien	10	Wikipedia (English)	https://en.wikipedia.org/w/index.php?search={{{s}}}
            wde	40	Wikipedia (DE)	https://de.wikipedia.org/w/index.php?search={{{s}}}
            aw	30	Arch Linux Wiki	https://wiki.archlinux.org/index.php?search={{{s}}}
            arch	20	ArchLinux Wiki	https://wiki.archlinux.org/index.php?title=Special%3ASearch&search={{{s}}}
            """.trimIndent(),
        )
        assertEquals(listOf("grok", "w", "wde", "aw"), BangList.usable().map { it.trigger })
        assertEquals("Wiki (EN)", BangList.languageCaption(BangCatalog.exact("w")!!))
        assertEquals("Wiki (DE)", BangList.languageCaption(BangCatalog.exact("wde")!!))
        assertEquals(null, BangList.languageCaption(BangCatalog.exact("aw")!!))
    }

    @Test
    fun languageEditionsNestUnderTheBaseBang() {
        BangCatalog.load(
            """
            w	100	Wikipedia	https://en.wikipedia.org/wiki/Special:Search?search={{{s}}}
            wde	40	Wikipedia (DE)	https://de.wikipedia.org/w/index.php?search={{{s}}}
            wfr	30	Wikipedia (FR)	http://fr.wikipedia.org/wiki/Special:Search?search={{{s}}}
            g	200	Google	https://www.google.com/search?q={{{s}}}
            ga	20	Google Australia	https://www.google.com.au/search?q={{{s}}}
            gm	80	Google Maps	https://www.google.com/maps?q={{{s}}}
            gmau	15	Google Maps Australia	https://www.google.com.au/maps?q={{{s}}}
            gt	90	Google Translate	https://translate.google.com/?sl=auto&tl=en&q={{{s}}}
            trans	50	Google Translate to English	https://translate.google.com/#auto/en/{{{s}}}
            gtes	35	Detect language to Spanish	https://translate.google.com/#auto/es/{{{s}}}
            wr	15	WordReference Definition	https://www.wordreference.com/definition/{{{s}}}
            wref	10	Wordreference en->fr	https://www.wordreference.com/enfr/{{{s}}}
            """.trimIndent(),
        )
        val roots = BangList.roots().map { it.trigger }.toSet()
        assertTrue(roots.containsAll(listOf("w", "g", "gm", "gt", "wr")))
        assertTrue(listOf("wde", "wfr", "ga", "trans", "gtes", "wref", "gmau").none { it in roots })
        assertEquals(setOf("wde", "wfr"), BangList.subBangs(BangCatalog.exact("w")!!).map { it.trigger }.toSet())
        assertEquals(setOf("wde", "wfr"), BangList.subBangs(BangCatalog.exact("wde")!!).map { it.trigger }.toSet())
        assertEquals(listOf("ga"), BangList.subBangs(BangCatalog.exact("g")!!).map { it.trigger })
        assertEquals(listOf("gmau"), BangList.subBangs(BangCatalog.exact("gm")!!).map { it.trigger })
        assertEquals(setOf("trans", "gtes"), BangList.subBangs(BangCatalog.exact("gt")!!).map { it.trigger }.toSet())
        assertEquals(listOf("wref"), BangList.subBangs(BangCatalog.exact("wr")!!).map { it.trigger })
        assertEquals("Wiki (DE)", BangList.subLabel(BangCatalog.exact("wde")!!))
        assertEquals("Australia", BangList.subLabel(BangCatalog.exact("ga")!!))
        assertEquals("EN→FR", BangList.subLabel(BangCatalog.exact("wref")!!))
        assertEquals(listOf("w", "wfr", "wde"), BangList.searchLanguages(BangCatalog.exact("w")!!).map { it.trigger })
        assertEquals(listOf("w"), BangList.search("wiki").map { it.trigger })
        val links = SearchableApps.bangLinks(
            listOf(LaunchableApp("Wikipedia", "org.wikipedia", "Main", null)),
        )
        assertTrue(links.triggers.containsAll(listOf("w", "wde", "wfr")))
        assertEquals(1, links.apps.size)
    }

    @Test
    fun fullCatalogWikiSearchStaysOnTheParent() {
        val file = listOf(
            java.io.File("src/main/assets/bangs.tsv"),
            java.io.File("app/src/main/assets/bangs.tsv"),
        ).firstOrNull { it.exists() } ?: return
        BangCatalog.load(file.readText())
        val started = System.nanoTime()
        val hits = BangList.search("wiki", 40).map { it.trigger }
        val elapsedMs = (System.nanoTime() - started) / 1_000_000
        assertTrue(elapsedMs < 1500)
        assertTrue(hits.contains("w"))
        assertTrue("wde" !in hits)
        assertTrue(BangList.subBangs(BangCatalog.exact("w")!!).any { it.trigger == "wde" })
    }
}
