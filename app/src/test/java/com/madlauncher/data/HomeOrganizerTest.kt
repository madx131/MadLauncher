package com.madlauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeOrganizerTest {
    private fun app(name: String, category: Int = PlayCategories.UNDEFINED) = StyleApp(
        packageName = "pkg.$name",
        activityName = "Main",
        label = name,
        category = category,
    )

    @Test
    fun pagesStyleAddsAPageWhenTheGridFills() {
        val apps = (1..5).map { app("App$it") }
        val pages = HomeOrganizer.fullLayout(
            style = HomeStyleId.PAGES,
            apps = apps,
            grid = 2,
            categoryTitle = { "c$it" },
        )
        assertEquals(2, pages.size)
        assertEquals(4, pages[0].items.size)
        assertEquals(1, pages[1].items.size)
        assertEquals("App1", pages[0].items.first { it.col == 0 && it.row == 0 }.packageName.removePrefix("pkg."))
        assertTrue(pages.all { page -> page.items.all { it.isApp } })
    }

    @Test
    fun smartStyleGroupsPlayCategoriesIntoFolders() {
        val apps = listOf(
            app("Chess", PlayCategories.GAME),
            app("Inbox", PlayCategories.SOCIAL),
            app("Chat", PlayCategories.SOCIAL),
            app("Notes", PlayCategories.PRODUCTIVITY),
        )
        val pages = HomeOrganizer.fullLayout(
            style = HomeStyleId.SMART,
            apps = apps,
            grid = 4,
            categoryTitle = { mapOf(PlayCategories.GAME to "Games", PlayCategories.SOCIAL to "Social", PlayCategories.PRODUCTIVITY to "Work")[it] ?: "Other" },
        )
        assertEquals(1, pages.size)
        assertEquals(3, pages[0].items.size)
        val social = pages[0].items.first { it.title == "Social" }
        assertEquals(listOf("Chat", "Inbox"), social.folderApps.map { it.packageName.removePrefix("pkg.") })
        assertEquals("Games", pages[0].items.first { it.id == "cat-${PlayCategories.GAME}" }.title)
    }

    @Test
    fun smartStyleSplitsAFullFolder() {
        val apps = (1..13).map { app("G$it", PlayCategories.GAME) }
        val pages = HomeOrganizer.fullLayout(
            style = HomeStyleId.SMART,
            apps = apps,
            grid = 4,
            categoryTitle = { "Games" },
        )
        val folders = pages.flatMap { it.items }
        assertEquals(2, folders.size)
        assertEquals(12, folders.first { it.id == "cat-${PlayCategories.GAME}" }.folderApps.size)
        assertEquals(1, folders.first { it.title == "Games 2" }.folderApps.size)
    }

    @Test
    fun newPageAppFillsTheNextFreeCell() {
        val first = HomeOrganizer.fullLayout(
            style = HomeStyleId.PAGES,
            apps = listOf(app("A")),
            grid = 2,
            categoryTitle = { "" },
        )
        val next = HomeOrganizer.placeAdded(
            style = HomeStyleId.PAGES,
            pages = first,
            app = app("B"),
            grid = 2,
            categoryTitle = { "" },
        )
        assertEquals(1, next.size)
        assertEquals(2, next[0].items.size)
        assertEquals(1, next[0].items.first { it.packageName == "pkg.B" }.col)
    }

    @Test
    fun newSmartAppJoinsItsCategoryUntilTheFolderIsFull() {
        val start = HomeOrganizer.fullLayout(
            style = HomeStyleId.SMART,
            apps = listOf(app("A", PlayCategories.SOCIAL)),
            grid = 4,
            categoryTitle = { "Social" },
        )
        val added = HomeOrganizer.placeAdded(
            style = HomeStyleId.SMART,
            pages = start,
            app = app("B", PlayCategories.SOCIAL),
            grid = 4,
            categoryTitle = { "Social" },
        )
        assertEquals(1, added[0].items.size)
        assertEquals(2, added[0].items[0].folderApps.size)
    }

    @Test
    fun removedAppsLeaveThePageAndAnEmptyFolderGoesWithThem() {
        val pages = HomeOrganizer.fullLayout(
            style = HomeStyleId.SMART,
            apps = listOf(app("A", PlayCategories.GAME), app("B", PlayCategories.SOCIAL)),
            grid = 4,
            categoryTitle = { "C$it" },
        )
        val left = HomeOrganizer.removeMissing(pages, setOf(app("B", PlayCategories.SOCIAL).id))
        val items = left.flatMap { it.items }
        assertEquals(1, items.size)
        assertEquals("cat-${PlayCategories.SOCIAL}", items[0].id)
    }

    @Test
    fun syncDoesNotPutBackAnIconTheUserRemoved() {
        val a = app("A")
        val pages = HomeOrganizer.fullLayout(
            style = HomeStyleId.PAGES,
            apps = listOf(a),
            grid = 4,
            categoryTitle = { "" },
        )
        val cleared = pages.map { it.copy(items = emptyList()) }
        val synced = HomeOrganizer.sync(
            style = HomeStyleId.PAGES,
            pages = cleared,
            apps = listOf(a, app("B")),
            grid = 4,
            placedIds = setOf(a.id),
            categoryTitle = { "" },
        )
        assertFalse(HomeOrganizer.containsApp(synced.pages, a.id))
        assertTrue(HomeOrganizer.containsApp(synced.pages, app("B").id))
    }

    @Test
    fun fullLayoutKeepsWidgetsAndSpecialPages() {
        val widget = HomeItem(id = "w1", kind = "appwidget", appWidgetId = 3, col = 0, row = 0, spanX = 2f, spanY = 2f)
        val news = HomePage(id = "news", items = emptyList(), kind = HomePageKind.NEWS)
        val pages = HomeOrganizer.fullLayout(
            style = HomeStyleId.PAGES,
            apps = listOf(app("A")),
            grid = 4,
            kept = listOf(widget),
            specialPages = listOf(news),
            categoryTitle = { "" },
        )
        assertEquals(HomePageKind.NEWS, pages.last().kind)
        assertTrue(pages.first().items.any { it.id == "w1" && it.col == 0 && it.row == 0 })
        assertTrue(pages.first().items.any { it.isApp && it.packageName == "pkg.A" })
    }

    @Test
    fun removeMissingKeepsShortcutMembers() {
        val shortcut = FolderApp(
            packageName = "",
            activityName = "mad-tool:calc",
            title = "Calculator",
            kind = "shortcut",
            memberId = "sc1",
        )
        val folder = HomeItem(
            id = "f1",
            kind = "folder",
            col = 0,
            row = 0,
            folderApps = listOf(FolderApp("pkg.A", "Main"), shortcut),
        )
        val left = HomeOrganizer.removeMissing(
            listOf(HomePage("p0", listOf(folder))),
            emptySet(),
        )
        val members = left.flatMap { it.items }.single().folderApps
        assertEquals(listOf("sc1"), members.map { it.id })
        assertTrue(members.single().isShortcut)
    }
}
