package com.madlauncher.action

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CompatibleAppsTest {
    @Test
    fun testedAppsKeepTheirShortNameAndChoices() {
        val ytm = CompatibleApps.tested.first { it.name == "YouTube Music" }
        assertEquals(listOf("ytm", "ytmusic"), CompatibleApps.shortNames(ytm))
        assertTrue(CompatibleApps.Choice.SEARCH in CompatibleApps.choices(ytm))
        assertFalse(CompatibleApps.Choice.POST in CompatibleApps.choices(ytm))

        val x = CompatibleApps.tested.first { it.name == "X" }
        assertEquals(listOf("x", "twitter"), CompatibleApps.shortNames(x))
        assertTrue(CompatibleApps.Choice.SEARCH in CompatibleApps.choices(x))
        assertTrue(CompatibleApps.Choice.POST in CompatibleApps.choices(x))

        val libre = CompatibleApps.tested.first { it.name == "LibreTube" }
        assertEquals(listOf("lt", "libretube"), CompatibleApps.shortNames(libre))

        val vlc = CompatibleApps.tested.first { it.name == "VLC" }
        assertEquals(listOf("vlc"), CompatibleApps.shortNames(vlc))
        assertTrue(CompatibleApps.Choice.SEARCH in CompatibleApps.choices(vlc))

        val pipe = CompatibleApps.tested.first { it.name == "NewPipe" }
        assertTrue(CompatibleApps.shortNames(pipe).isEmpty())
        assertEquals(listOf(CompatibleApps.Choice.OPEN), CompatibleApps.choices(pipe))

        val mail = CompatibleApps.tested.first { it.name == "Gmail" }
        assertEquals(listOf(CompatibleApps.Choice.OPEN), CompatibleApps.choices(mail))
        assertFalse(CompatibleApps.hasExtra(mail))

        val messages = CompatibleApps.tested.first { it.name == "Messages" }
        assertTrue(CompatibleApps.Choice.MESSAGE in CompatibleApps.choices(messages))

        val calendar = CompatibleApps.tested.first { it.name == "Calendar" }
        assertTrue(CompatibleApps.Choice.SCHEDULE in CompatibleApps.choices(calendar))
    }

    @Test
    fun searchableAppsAreMergedAndWebOnlySitesAreLeftOut() {
        val names = CompatibleApps.tested.map { it.name }
        assertTrue("Netflix" in names)
        assertTrue("Wikipedia" in names)
        assertTrue("SoundCloud" in names)
        assertFalse("Urban Dictionary" in names)
        assertFalse("IMDb" in names)
        assertFalse("Stack Overflow" in names)
        assertTrue(CompatibleApps.tested.none { it.packages.isEmpty() })

        val listed = CompatibleApps.tested.flatMap { it.packages }.toSet()
        SearchableApps.catalog.forEach { def ->
            assertTrue(def.packages.isNotEmpty())
            assertTrue(def.packages.all { it in listed })
        }
        val youtube = CompatibleApps.tested.first { it.name == "YouTube" }
        assertEquals(listOf("com.google.android.youtube"), youtube.packages)
        assertEquals(1, names.count { it == "X" })
        assertEquals(1, names.count { it == "YouTube" })
    }
}
