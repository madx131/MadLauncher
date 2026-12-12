package com.madlauncher.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsIndexTest {
    @Test
    fun searchIndexesEveryPage() {
        val hidden = setOf(
            SettingsRoute.HUB,
            SettingsRoute.ACTION_BOX_COMMAND_EDIT,
            SettingsRoute.SOCIAL_BROWSER_ABSENT,
        )
        assertEquals(SettingsRoute.entries.toSet() - hidden, SettingsIndex.routes)
        SettingsIndex.routes.forEach { route ->
            assertTrue(route.name, SettingsIndex.keywords(route).isNotBlank())
        }
    }

    @Test
    fun oldNamesStillMatch() {
        assertTrue(
            settingsQueryMatches(
                "Themes",
                "Looks, colors, icons, fonts, and motion",
                SettingsIndex.keywords(SettingsRoute.THEMES),
                "visuals",
            ),
        )
        assertTrue(
            settingsQueryMatches(
                "Looks",
                "Everyday, Armour, e-ink, and bit styles",
                SettingsIndex.keywords(SettingsRoute.THEME_STYLE),
                "8-bit",
            ),
        )
        assertTrue(
            settingsQueryMatches(
                "Looks",
                "Everyday",
                SettingsIndex.keywords(SettingsRoute.THEME_STYLE),
                "Styles",
            ),
        )
        assertTrue(
            settingsQueryMatches(
                "Colors",
                "System, Wallpaper, B/W, and your colors",
                SettingsIndex.keywords(SettingsRoute.THEME_COLORS),
                "wallpaper",
            ),
        )
        assertTrue(
            settingsQueryMatches(
                "Presets",
                "Look, colors, icons, and layout together",
                SettingsIndex.keywords(SettingsRoute.THEME_PRESETS),
                "themes",
            ),
        )
    }

    @Test
    fun blankQueryMatchesNothing() {
        assertFalse(
            settingsQueryMatches("Themes", "Looks", SettingsIndex.keywords(SettingsRoute.THEMES), "   "),
        )
        assertFalse(
            settingsQueryMatches("Themes", "Looks", SettingsIndex.keywords(SettingsRoute.THEMES), "zzznomatch"),
        )
    }
}
