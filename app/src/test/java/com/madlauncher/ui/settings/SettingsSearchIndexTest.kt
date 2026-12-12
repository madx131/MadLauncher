package com.madlauncher.ui.settings

import com.madlauncher.data.EdgeSide
import com.madlauncher.data.GestureId
import com.madlauncher.data.NavShortcutKind
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Search settings finds individual settings, and every one of them is on a page. */
class SettingsSearchIndexTest {
    private val sourceDir = File("src/main/java/com/madlauncher/ui/settings")

    private fun pageSources(): List<File> =
        sourceDir.listFiles { f -> f.extension == "kt" }.orEmpty().sortedBy { it.name }

    @Test
    fun everyRegisteredSettingIsInTheIndex() {
        assertEquals(SettingId.entries.toSet(), SettingsIndex.settings.toSet())
        SettingId.entries.forEach { id ->
            assertTrue("$id is on a page search cannot open", id.route in SettingsIndex.routes)
            assertTrue("$id needs keywords", id.keywords.isNotBlank())
            assertTrue("$id needs a path", id.pathRes().size >= 2)
        }
    }

    @Test
    fun settingsAreToldApartInResults() {
        val seen = HashMap<Triple<SettingsRoute, Int?, Int>, SettingId>()
        SettingId.entries.forEach { id ->
            val key = Triple(id.route, id.group, id.title)
            val other = seen.put(key, id)
            assertTrue("$id and $other look the same in search results", other == null)
        }
    }

    @Test
    fun pathStartsWithTheHubSectionAndSkipsThemes() {
        val look = settingsPagePathRes(SettingsRoute.ICONS)
        assertEquals(listOf(com.madlauncher.R.string.settings_hub_section_look, com.madlauncher.R.string.settings_route_icons), look)
        assertEquals(
            listOf(
                com.madlauncher.R.string.settings_hub_section_phone,
                com.madlauncher.R.string.settings_route_extras,
                com.madlauncher.R.string.settings_route_chats,
            ),
            settingsPagePathRes(SettingsRoute.CHATS),
        )
        assertEquals(
            listOf(
                com.madlauncher.R.string.settings_hub_section_home,
                com.madlauncher.R.string.settings_route_edit_docks,
                com.madlauncher.R.string.dock_left,
            ),
            SettingId.DOCK_LEFT_ENABLED.pathRes(),
        )
    }

    @Test
    fun everySettingIsShownOnAPage() {
        val anchored = HashSet<SettingId>()
        val ref = Regex("SettingId\\.([A-Z][A-Z0-9_]*)")
        pageSources().filter { it.name != "SettingId.kt" && it.name != "SettingsIndexTest.kt" }.forEach { file ->
            ref.findAll(file.readText()).forEach { m ->
                SettingId.entries.firstOrNull { it.name == m.groupValues[1] }?.let(anchored::add)
            }
        }
        GestureId.entries.mapNotNull { SettingId.forGesture(it) }.let(anchored::addAll)
        NavShortcutKind.entries.map { SettingId.forNavKind(it) }.let(anchored::addAll)
        EdgeSide.entries.forEach { side ->
            val ids = side.settingIds()
            anchored += listOf(ids.enabled, ids.matchIcons, ids.size, ids.iconSize, ids.visibility)
            ids.overApps?.let(anchored::add)
        }
        val missing = SettingId.entries.filter { it !in anchored }
        assertTrue("Registered but not on any page: $missing", missing.isEmpty())
    }

    @Test
    fun everyGestureAndNavKindHasItsOwnSetting() {
        val gestures = GestureId.entries.filter { it != GestureId.TAP_HOME }.map { SettingId.forGesture(it) }
        assertTrue(gestures.all { it != null })
        assertEquals(gestures.size, gestures.toSet().size)
        assertEquals(
            NavShortcutKind.entries.size,
            NavShortcutKind.entries.map { SettingId.forNavKind(it) }.toSet().size,
        )
        assertNotNull(EdgeSide.TOP.settingIds())
    }

    /**
     * A new switch or slider on a settings page has to be wrapped in a [SettingTarget] (the row
     * helpers do it themselves), or search cannot scroll to it. Dialogs and per-item editors
     * are not settings and are listed here.
     */
    @Test
    fun switchesAndSlidersAreMarkedAsSettings() {
        val exemptFunctions = setOf(
            "OptionalModulesDialog",
            "SearchCommandEditPage",
            "SearchableAppsCommandEditPage",
            "CommonAppsCommandEditPage",
            "CompatibleAppRow",
            "CatalogBangSection",
            "SavedShortcutEditor",
            // Per-element controls; they are drawn inside the GLANCE_ELEMENTS target.
            "ElementTypeControls",
            "ElementStyleControls",
            "MadSlider",
            "MadSwitch",
        )
        val control = Regex("\\b(MadSlider|MadSwitch|Slider|Switch)\\(")
        val problems = ArrayList<String>()
        listOf("SettingsScreens.kt", "GlanceSettingsPage.kt", "ChatsSettingsPage.kt", "ActionBoxCommandsPage.kt").forEach { name ->
            val lines = File(sourceDir, name).readLines()
            lines.forEachIndexed { i, line ->
                if (!control.containsMatchIn(line) || line.contains("fun ")) return@forEachIndexed
                if (insideSettingTarget(lines, i)) return@forEachIndexed
                val fn = enclosingFunction(lines, i)
                if (fn in exemptFunctions) return@forEachIndexed
                problems += "$name:${i + 1} in $fn"
            }
        }
        assertTrue(
            "Wrap these in SettingTarget(SettingId.X) { } and register X in SettingId:\n" + problems.joinToString("\n"),
            problems.isEmpty(),
        )
    }

    private fun insideSettingTarget(lines: List<String>, at: Int): Boolean {
        var depth = 0
        for (j in at - 1 downTo 0) {
            val line = lines[j]
            for (k in line.length - 1 downTo 0) {
                when (line[k]) {
                    '}' -> depth++
                    '{' -> if (depth > 0) depth-- else if (line.contains("SettingTarget(")) return true
                }
            }
        }
        return false
    }

    private fun enclosingFunction(lines: List<String>, at: Int): String {
        val fn = Regex("^\\s*(?:private |internal )?fun (?:<[^>]+> )?(\\w+)\\(")
        for (j in at downTo 0) fn.find(lines[j])?.let { return it.groupValues[1] }
        return "?"
    }

    @Test
    fun searchMatchesTitleSummaryAndKeywords() {
        assertTrue(settingsQueryMatches("Icon size", "", SettingId.ICON_SIZE.keywords, "icon size"))
        assertTrue(settingsQueryMatches("Icon size", "", SettingId.ICON_SIZE.keywords, "bigger"))
        assertTrue(settingsQueryMatches("Enabled", "Look > Docks > Left dock", SettingId.DOCK_LEFT_ENABLED.keywords, "left dock"))
        assertTrue(settingsQueryMatches("Icon size", "", "", "SIZE icon"))
        assertFalse(settingsQueryMatches("Icon size", "", SettingId.ICON_SIZE.keywords, "zzznomatch"))
        assertFalse(settingsQueryMatches("Icon size", "", SettingId.ICON_SIZE.keywords, "icon zzznomatch"))
        assertFalse(settingsQueryMatches("Icon size", "", "", "  "))
    }
}
