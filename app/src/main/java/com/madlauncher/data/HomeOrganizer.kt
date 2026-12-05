package com.madlauncher.data

import java.util.concurrent.atomic.AtomicInteger

/** One launchable app plus the Play Store category Android exposes on [android.content.pm.ApplicationInfo]. */
data class StyleApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val category: Int,
) {
    val id: String get() = "$packageName/$activityName"
}

/** Play Store categories. Values match [android.content.pm.ApplicationInfo] on API 26+. */
object PlayCategories {
    const val UNDEFINED = -1
    const val GAME = 0
    const val AUDIO = 1
    const val VIDEO = 2
    const val IMAGE = 3
    const val SOCIAL = 4
    const val NEWS = 5
    const val MAPS = 6
    const val PRODUCTIVITY = 7
    const val ACCESSIBILITY = 8

    val ORDER = listOf(
        GAME,
        SOCIAL,
        PRODUCTIVITY,
        AUDIO,
        VIDEO,
        IMAGE,
        NEWS,
        MAPS,
        ACCESSIBILITY,
        UNDEFINED,
    )
}

data class HomeStyleSync(
    val pages: List<HomePage>,
    val placedIds: Set<String>,
)

/**
 * Builds home pages for the no-drawer styles.
 * Pages style places each app in reading order and adds a page when the grid is full.
 * Smart style puts each Play category in a folder (split after [HomeLayout.FOLDER_MAX]) and does the same.
 */
object HomeOrganizer {
    private val pageIds = AtomicInteger()
    private val folderIdPattern = Regex("""cat-(-?\d+)(?:-(\d+))?""")

    fun fullLayout(
        style: HomeStyleId,
        apps: List<StyleApp>,
        grid: Int,
        kept: List<HomeItem> = emptyList(),
        specialPages: List<HomePage> = emptyList(),
        categoryTitle: (Int) -> String,
    ): List<HomePage> {
        val size = grid.coerceIn(1, HomeLayout.MAX_GRID)
        var pages = emptyList<HomePage>()
        kept.forEach { item -> pages = placeItem(pages, item, size) }
        when (style) {
            HomeStyleId.DRAWER -> Unit
            HomeStyleId.PAGES -> apps.sortedBy { it.label.lowercase() }.forEach { app ->
                pages = placeItem(pages, appItem(app), size)
            }
            HomeStyleId.SMART -> pages = placeFolders(pages, apps, size, categoryTitle)
        }
        if (pages.isEmpty()) {
            pages = listOf(HomePage(id = "p0", items = emptyList(), gridSize = size))
        }
        return pages + specialPages
    }

    /**
     * Adds apps that are not already placed, and drops icons whose package is gone.
     * An id in [placedIds] is left off the home screen if the user removed that icon.
     */
    fun sync(
        style: HomeStyleId,
        pages: List<HomePage>,
        apps: List<StyleApp>,
        grid: Int,
        placedIds: Set<String>,
        categoryTitle: (Int) -> String,
    ): HomeStyleSync {
        if (style == HomeStyleId.DRAWER) return HomeStyleSync(pages, placedIds)
        val size = grid.coerceIn(1, HomeLayout.MAX_GRID)
        val wanted = apps.map { it.id }.toSet()
        var current = removeMissing(pages, wanted)
        val kept = placedIds.filter { it in wanted }.toMutableSet()
        val pending = apps
            .filter { it.id !in kept && !containsApp(current, it.id) }
            .sortedBy { it.label.lowercase() }
        for (app in pending) {
            current = placeAdded(style, current, app, size, categoryTitle)
            kept += app.id
        }
        apps.forEach { if (containsApp(current, it.id)) kept += it.id }
        return HomeStyleSync(trimTrailingEmpty(current), kept)
    }

    fun placeAdded(
        style: HomeStyleId,
        pages: List<HomePage>,
        app: StyleApp,
        grid: Int,
        categoryTitle: (Int) -> String,
    ): List<HomePage> {
        if (containsApp(pages, app.id)) return pages
        val size = grid.coerceIn(1, HomeLayout.MAX_GRID)
        return when (style) {
            HomeStyleId.DRAWER -> pages
            HomeStyleId.PAGES -> placeItem(pages, appItem(app), size)
            HomeStyleId.SMART -> placeInCategory(pages, app, size, categoryTitle)
        }
    }

    fun containsApp(pages: List<HomePage>, appId: String): Boolean {
        return pages.any { page ->
            page.items.any { item ->
                (item.isApp && appKey(item) == appId) ||
                    (item.isFolder && item.folderApps.any { it.id == appId })
            }
        }
    }

    fun removeMissing(pages: List<HomePage>, wanted: Set<String>): List<HomePage> {
        return pages.map { page ->
            if (page.kind != HomePageKind.EMPTY) page
            else page.copy(
                items = page.items.mapNotNull { item ->
                    when {
                        item.isApp -> if (appKey(item) in wanted) item else null
                        item.isFolder -> {
                            val left = item.folderApps.filter { it.isShortcut || it.id in wanted }
                            when {
                                left.isEmpty() -> null
                                left.size == item.folderApps.size -> item
                                else -> item.copy(folderApps = left)
                            }
                        }
                        else -> item
                    }
                },
            )
        }
    }

    private fun placeFolders(
        start: List<HomePage>,
        apps: List<StyleApp>,
        grid: Int,
        categoryTitle: (Int) -> String,
    ): List<HomePage> {
        var pages = start
        val groups = apps.groupBy { normalizeCategory(it.category) }
        for (cat in PlayCategories.ORDER) {
            val group = groups[cat].orEmpty().sortedBy { it.label.lowercase() }
            if (group.isEmpty()) continue
            group.chunked(HomeLayout.FOLDER_MAX).forEachIndexed { part, chunk ->
                pages = placeItem(
                    pages,
                    folderItem(cat, part, splitTitle(categoryTitle(cat), part), chunk),
                    grid,
                )
            }
        }
        return pages
    }

    private fun placeInCategory(
        pages: List<HomePage>,
        app: StyleApp,
        grid: Int,
        categoryTitle: (Int) -> String,
    ): List<HomePage> {
        val cat = normalizeCategory(app.category)
        val open = findOpenFolder(pages, cat)
        if (open != null) {
            val (pageIndex, item) = open
            val updated = item.copy(
                folderApps = (item.folderApps + FolderApp(app.packageName, app.activityName))
                    .distinctBy { it.id }
                    .take(HomeLayout.FOLDER_MAX),
            )
            return pages.mapIndexed { index, page ->
                if (index != pageIndex) page
                else page.copy(items = page.items.map { if (it.id == item.id) updated else it })
            }
        }
        val part = nextPart(pages, cat)
        return placeItem(
            pages,
            folderItem(cat, part, splitTitle(categoryTitle(cat), part), listOf(app)),
            grid,
        )
    }

    private fun findOpenFolder(pages: List<HomePage>, category: Int): Pair<Int, HomeItem>? {
        var best: Pair<Int, HomeItem>? = null
        var bestPart = Int.MAX_VALUE
        pages.forEachIndexed { index, page ->
            page.items.forEach { item ->
                if (!item.isFolder || item.folderApps.size >= HomeLayout.FOLDER_MAX) return@forEach
                val parsed = parseFolder(item.id) ?: return@forEach
                if (parsed.first != category || parsed.second >= bestPart) return@forEach
                bestPart = parsed.second
                best = index to item
            }
        }
        return best
    }

    private fun nextPart(pages: List<HomePage>, category: Int): Int {
        var max = -1
        pages.forEach { page ->
            page.items.forEach { item ->
                val parsed = parseFolder(item.id) ?: return@forEach
                if (parsed.first == category && parsed.second > max) max = parsed.second
            }
        }
        return max + 1
    }

    private fun parseFolder(id: String): Pair<Int, Int>? {
        val match = folderIdPattern.matchEntire(id) ?: return null
        val category = match.groupValues[1].toIntOrNull() ?: return null
        val part = match.groupValues[2].toIntOrNull() ?: 0
        return category to part
    }

    private fun placeItem(pages: List<HomePage>, item: HomeItem, grid: Int): List<HomePage> {
        val spanX = item.spanX.toInt().coerceIn(1, grid)
        val spanY = item.spanY.toInt().coerceIn(1, grid)
        for (index in pages.indices) {
            val page = pages[index]
            if (page.kind != HomePageKind.EMPTY) continue
            val cell = firstFree(page.items, grid, spanX, spanY) ?: continue
            val placed = item.copy(col = cell.first, row = cell.second, spanX = spanX.toFloat(), spanY = spanY.toFloat())
            return pages.mapIndexed { i, existing ->
                if (i == index) existing.copy(items = existing.items + placed) else existing
            }
        }
        val placed = item.copy(col = 0, row = 0, spanX = spanX.toFloat(), spanY = spanY.toFloat())
        return pages + HomePage(
            id = "style-${pageIds.incrementAndGet()}",
            items = listOf(placed),
            kind = HomePageKind.EMPTY,
            gridSize = grid,
        )
    }

    private fun firstFree(items: List<HomeItem>, grid: Int, spanX: Int, spanY: Int): Pair<Int, Int>? {
        for (row in 0..(grid - spanY)) {
            for (col in 0..(grid - spanX)) {
                var free = true
                for (y in row until row + spanY) {
                    for (x in col until col + spanX) {
                        if (items.any { it.occupies(x, y) }) free = false
                    }
                }
                if (free) return col to row
            }
        }
        return null
    }

    private fun trimTrailingEmpty(pages: List<HomePage>): List<HomePage> {
        if (pages.isEmpty()) return listOf(HomePage("p0", emptyList()))
        var end = pages.lastIndex
        while (end > 0 && pages[end].kind == HomePageKind.EMPTY && pages[end].items.isEmpty()) end--
        return pages.take(end + 1)
    }

    private fun appItem(app: StyleApp) = HomeItem(
        id = "app:${app.id}",
        kind = "app",
        packageName = app.packageName,
        activityName = app.activityName,
        col = 0,
        row = 0,
    )

    private fun folderItem(category: Int, part: Int, title: String, apps: List<StyleApp>) = HomeItem(
        id = if (part == 0) "cat-$category" else "cat-$category-$part",
        kind = "folder",
        col = 0,
        row = 0,
        title = title,
        folderApps = apps.map { FolderApp(it.packageName, it.activityName) },
    )

    private fun splitTitle(base: String, part: Int) = if (part == 0) base else "$base ${part + 1}"

    private fun normalizeCategory(category: Int): Int =
        if (category in PlayCategories.ORDER) category else PlayCategories.UNDEFINED

    private fun appKey(item: HomeItem) = "${item.packageName}/${item.activityName}"
}
