package com.madlauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderEditTest {
    @Test
    fun renameKeepsShortcutMembersAndTheirIcons() {
        val people = listOf(
            shortcut("wa-mike", "com.whatsapp", "111@s.whatsapp.net", "Mike", "/icons/mike.png"),
            shortcut("wa-sam", "com.whatsapp", "222@s.whatsapp.net", "Sam", "/icons/sam.png"),
        )
        val edited = FolderEdit.apply(
            existing = people,
            title = "  Family  ",
            fallbackTitle = "Folder",
            keptKeys = keys(people),
        )
        assertEquals("Family", edited?.title)
        assertEquals(people, edited?.members)
        assertTrue(edited!!.members.all { it.isShortcut })
    }

    @Test
    fun blankTitleKeepsThePreviousName() {
        val members = listOf(app("com.chrome", "Browser"), app("com.maps", "Maps"))
        val edited = FolderEdit.apply(
            existing = members,
            title = "   ",
            fallbackTitle = "Travel",
            keptKeys = keys(members),
        )
        assertEquals("Travel", edited?.title)
        assertEquals(members, edited?.members)
    }

    @Test
    fun doesNotCollapseAFolderDownToOneShortcut() {
        val members = listOf(
            shortcut("a", "com.whatsapp", "1@s.whatsapp.net", "Ada"),
            shortcut("b", "com.whatsapp", "2@s.whatsapp.net", "Bea"),
        )
        val kept = setOf(FolderEdit.key(0, members[0]))
        assertNull(
            FolderEdit.apply(
                existing = members,
                title = "People",
                fallbackTitle = "People",
                keptKeys = kept,
            ),
        )
        assertEquals(1, FolderEdit.assemble(members, kept).size)
    }

    @Test
    fun keepsTheOriginalActivityWhenTheCatalogHasAnother() {
        val stored = listOf(
            FolderApp("com.android.settings", "com.android.settings.Settings"),
            FolderApp("com.android.settings", "com.android.settings.wifi.WifiSettings"),
            app("com.chrome", "com.android.chrome.Main"),
        )
        val catalogFirst = FolderApp("com.android.settings", "com.android.settings.FallbackActivity")
        val edited = FolderEdit.apply(
            existing = stored,
            title = "Settings",
            fallbackTitle = "Folder",
            keptKeys = keys(stored),
            additions = listOf(catalogFirst),
        )
        assertEquals(stored, edited?.members)
    }

    @Test
    fun uncheckingAnAppLeavesAShortcutOnTheSamePackage() {
        val members = listOf(
            app("com.whatsapp", "com.whatsapp.Main"),
            shortcut("chat", "com.whatsapp", "9@s.whatsapp.net", "Group", "/icons/group.png", "intent:#jid"),
        )
        val kept = setOf(FolderEdit.key(1, members[1]))
        val edited = FolderEdit.apply(
            existing = members,
            title = "Chats",
            fallbackTitle = "Chats",
            keptKeys = kept,
            additions = listOf(app("com.chrome", "Browser")),
        )
        assertEquals(
            listOf(members[1], app("com.chrome", "Browser")),
            edited?.members,
        )
    }

    @Test
    fun addedAppsAppendWithoutDuplicatingAKeptPackage() {
        val members = listOf(app("com.chrome", "Browser"), app("com.maps", "Maps"))
        val edited = FolderEdit.apply(
            existing = members,
            title = "Go",
            fallbackTitle = "Go",
            keptKeys = keys(members),
            additions = listOf(
                FolderApp("com.chrome", "com.android.chrome.Other"),
                app("com.spotify", "Main"),
                app("com.spotify", "MainAgain"),
            ),
        )
        assertEquals(
            members + app("com.spotify", "Main"),
            edited?.members,
        )
    }

    @Test
    fun capsNewAppsButDoesNotDropMembersAlreadyOverTheMax() {
        val existing = (0 until 14).map { app("pkg.$it", "Main") }
        val kept = FolderEdit.assemble(existing, keys(existing), additions = listOf(app("pkg.extra", "Main")), maxMembers = 12)
        assertEquals(existing, kept)
        val small = listOf(app("com.a", "A"), app("com.b", "B"))
        val extra = (0 until 20).map { app("extra.$it", "Main") }
        val capped = FolderEdit.assemble(small, keys(small), extra, maxMembers = 12)
        assertEquals(12, capped.size)
        assertEquals(small, capped.take(2))
    }

    @Test
    fun groupShortcutsOpenTheGroupEditor() {
        assertTrue(FolderEdit.isGroupShortcut("contact-group:12"))
        assertTrue(FolderEdit.isGroupShortcut("123@g.us"))
        assertTrue(FolderEdit.isGroupShortcut("shortcut-id", "intent:#Intent;S.jid=123%40g.us;end"))
        assertTrue(!FolderEdit.isGroupShortcut("contact-open:4"))
        assertTrue(!FolderEdit.isGroupShortcut("com.whatsapp.Main"))
        assertTrue(!FolderEdit.isGroupShortcut("web", "https://example.com"))
    }

    private fun keys(members: List<FolderApp>): Set<String> =
        members.mapIndexed { index, member -> FolderEdit.key(index, member) }.toSet()

    private fun app(packageName: String, activityName: String) = FolderApp(packageName, activityName)

    private fun shortcut(
        id: String,
        packageName: String,
        activityName: String,
        title: String,
        iconPath: String = "",
        intentUri: String = "",
    ) = FolderApp(
        packageName = packageName,
        activityName = activityName,
        title = title,
        intentUri = intentUri,
        iconPath = iconPath,
        kind = "shortcut",
        memberId = id,
    )
}
