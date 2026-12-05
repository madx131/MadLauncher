package com.madlauncher.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.StayPrimaryPortrait
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.madlauncher.R
import com.madlauncher.action.BangCatalog
import com.madlauncher.action.BangEntry
import com.madlauncher.action.BangList
import com.madlauncher.action.CalcParser
import com.madlauncher.action.CalcResult
import com.madlauncher.action.InstantAnswerClient
import com.madlauncher.action.ResolvedSearchApp
import com.madlauncher.action.SearchableApps
import com.madlauncher.data.LauncherViewModel
import com.madlauncher.data.MadLookId
import com.madlauncher.data.LaunchableApp
import com.madlauncher.data.WebSearchEngine
import com.madlauncher.ui.theme.LocalMadTheme
import com.madlauncher.ui.theme.MadColors
import java.util.Locale
import com.madlauncher.ui.theme.lookCorner
import com.madlauncher.ui.theme.plateRivets

private fun appMatch(label: String, query: String): Int {
    val name = label.lowercase()
    val q = query.lowercase()
    return when {
        name == q -> 0
        name.startsWith(q) -> 1
        name.contains(q) -> 2
        else -> 3
    }
}

private data class SearchTool(
    val id: String,
    val label: Int,
    val icon: ImageVector,
    val subtitle: Int? = null,
)

private data class RowChrome(
    val radius: Dp,
    val fill: Color,
    val border: Color,
    val borderWidth: Dp,
    val hairline: Boolean,
    val iconWell: Boolean,
    val rivets: Boolean = false,
)

private fun rowChrome(look: MadLookId?, c: MadColors, metrics: MenuMetrics, selected: Boolean): RowChrome {
    if (look == null) {
        return RowChrome(
            radius = metrics.radius,
            fill = if (selected) c.primary.copy(alpha = 0.14f) else c.bg,
            border = if (selected) c.primary else c.border,
            borderWidth = 1.dp,
            hairline = false,
            iconWell = true,
        )
    }
    val radius = when (look) {
        MadLookId.MAD -> 14.dp
        MadLookId.PAPER -> 16.dp
        MadLookId.GLASS -> 20.dp
        MadLookId.SIGNAL -> 4.dp
        MadLookId.INK -> 0.dp
        MadLookId.SHELF -> 12.dp
        MadLookId.BLOOM -> 28.dp
        MadLookId.BIT_8 -> 0.dp
        MadLookId.BIT_16 -> 2.dp
        MadLookId.BIT_32 -> 4.dp
        MadLookId.BIT_64 -> 16.dp
        MadLookId.ARMOUR -> 0.dp
        MadLookId.EINK -> 2.dp
    }
    val fill = when (look) {
        MadLookId.MAD -> if (selected) c.primary.copy(alpha = 0.18f) else c.card
        MadLookId.PAPER -> if (selected) c.primary.copy(alpha = 0.12f) else c.card
        MadLookId.GLASS -> if (selected) c.fg.copy(alpha = 0.16f) else c.card.copy(alpha = 0.2f)
        MadLookId.SIGNAL -> if (selected) c.primary.copy(alpha = 0.2f) else Color.Transparent
        MadLookId.INK -> Color.Transparent
        MadLookId.SHELF -> if (selected) c.primary.copy(alpha = 0.14f) else c.bg.copy(alpha = 0.28f)
        MadLookId.BLOOM -> if (selected) c.primary.copy(alpha = 0.16f) else c.card.copy(alpha = 0.78f)
        MadLookId.BIT_8, MadLookId.BIT_16 -> if (selected) c.primary.copy(alpha = 0.22f) else c.card
        MadLookId.BIT_32 -> if (selected) c.primary.copy(alpha = 0.16f) else c.card.copy(alpha = 0.92f)
        MadLookId.BIT_64 -> if (selected) c.primary.copy(alpha = 0.16f) else c.card.copy(alpha = 0.82f)
        MadLookId.ARMOUR -> if (selected) c.primary.copy(alpha = 0.2f) else c.card
        MadLookId.EINK -> if (selected) c.primary.copy(alpha = 0.16f) else c.card
    }
    val border = when (look) {
        MadLookId.SIGNAL -> c.primary
        MadLookId.GLASS -> c.fg.copy(alpha = 0.42f)
        MadLookId.INK, MadLookId.PAPER -> Color.Transparent
        MadLookId.BIT_8, MadLookId.BIT_16, MadLookId.ARMOUR -> c.fg
        MadLookId.BIT_64 -> c.fg.copy(alpha = 0.3f)
        else -> if (selected) c.primary else c.border.copy(alpha = 0.45f)
    }
    val width = when (look) {
        MadLookId.SIGNAL -> 1.5.dp
        MadLookId.INK, MadLookId.PAPER -> 0.dp
        MadLookId.BIT_8 -> 3.dp
        MadLookId.BIT_16, MadLookId.ARMOUR -> 2.dp
        else -> 1.dp
    }
    return RowChrome(
        radius = radius,
        fill = fill,
        border = border,
        borderWidth = width,
        hairline = look == MadLookId.INK,
        iconWell = look == MadLookId.PAPER || look == MadLookId.BLOOM || look == MadLookId.SHELF,
        rivets = look == MadLookId.ARMOUR,
    )
}

private fun Modifier.rowSurface(chrome: RowChrome, hairlineColor: Color): Modifier {
    val shape = RoundedCornerShape(chrome.radius)
    val border = if (chrome.borderWidth > 0.dp && chrome.border.alpha > 0.01f) {
        Modifier.border(chrome.borderWidth, chrome.border, shape)
    } else {
        Modifier
    }
    return this
        .clip(shape)
        .background(chrome.fill)
        .then(border)
        .then(if (chrome.rivets) Modifier.plateRivets(chrome.border, inset = 5.dp, radius = 2.2.dp) else Modifier)
        .drawBehind {
            if (!chrome.hairline) return@drawBehind
            drawLine(
                color = hairlineColor,
                start = Offset(0f, size.height - 1f),
                end = Offset(size.width, size.height - 1f),
                strokeWidth = 1f,
            )
        }
}

private class MenuMetrics(scale: Float) {
    val s = scale.coerceIn(1f, 1.6f)
    val toolIcon = (22f * s).dp
    val appIcon = (20f * s).dp
    val appCorner = (5f * s).dp
    val label = (12f * s).sp
    val bangSub = (10f * s).sp
    val padH = (6f * s).dp
    val padV = (4f * s).dp
    val gap = (4f * s).dp
    val sectionGap = (8f * s).dp
    val radius = (10f * s).dp
    val iconInset = (3f * s).dp
}

@Composable
fun ActionBoxMenu(
    vm: LauncherViewModel,
    maxHeight: Dp,
    look: MadLookId? = null,
    modifier: Modifier = Modifier,
) {
    val s = vm.displayAppearance
    val q = vm.actionQuery.trim()
    val ddg = s.webSearchEngine == WebSearchEngine.DUCKDUCKGO
    val tools = listOf(
        SearchTool("calc", R.string.action_box_tool_calc, Icons.Outlined.Calculate),
        SearchTool("temp", R.string.action_box_tool_temp, Icons.Outlined.Thermostat),
        SearchTool("measure", R.string.action_box_tool_measure, Icons.Outlined.Straighten),
        SearchTool("pressure", R.string.action_box_tool_pressure, Icons.Outlined.Speed),
        SearchTool("translate", R.string.action_box_tool_translate, Icons.Outlined.Translate),
        SearchTool("currency", R.string.tool_currency, Icons.Outlined.CurrencyExchange),
        SearchTool("duck", R.string.tool_duck, Icons.Outlined.AutoAwesome, R.string.tool_ask_sub),
        SearchTool("awake", R.string.tool_awake, Icons.Outlined.StayPrimaryPortrait),
    ).filter { tool ->
        when (tool.id) {
            "calc" -> s.actionBoxToolCalc
            "temp" -> s.actionBoxToolTemp
            "measure" -> s.actionBoxToolMeasure
            "pressure" -> s.actionBoxToolPressure
            "translate" -> s.actionBoxToolTranslate
            "currency" -> s.actionBoxToolCurrency
            "duck" -> s.actionBoxToolDuck
            "awake" -> s.actionBoxToolAwake
            else -> false
        }
    }
    val parsed = remember(q) { if (q.isBlank()) null else CalcParser.tryParse(q) }
    val recents = vm.recents.take(6)
    val links = remember(vm.apps, vm.bangCatalogRev) {
        SearchableApps.bangLinks(vm.apps)
    }
    val searchable = remember(q, links, vm.searchEntries) {
        if (q.isNotBlank()) {
            emptyList()
        } else {
            links.apps
        }
    }
    val typedApps = remember(q, vm.apps) {
        if (q.length < 2 || q.startsWith("!")) {
            emptyList()
        } else {
            vm.apps.filter { app ->
                app.packageName != "com.madlauncher" &&
                    app.packageName != "com.madlauncher.actionbox" &&
                    app.label.contains(q, ignoreCase = true)
            }.sortedWith(
                compareBy<LaunchableApp> { appMatch(it.label, q) }
                    .thenBy { it.label.length }
                    .thenBy { it.label.lowercase() },
            ).take(12)
        }
    }
    val country = remember { Locale.getDefault().country }
    val searchTarget = remember(q, ddg, links, typedApps, vm.bangCatalogRev) {
        if (!ddg || q.isBlank()) {
            null
        } else {
            typedApps.firstNotNullOfOrNull { app ->
                links.apps.firstOrNull { it.app.packageName == app.packageName }
            }
        }
    }
    val family = remember(q, ddg, searchTarget, vm.bangCatalogRev) {
        if (!ddg || q.isBlank()) {
            null
        } else {
            val fromApp = searchTarget?.def?.keywords?.mapNotNull { BangCatalog.exact(it) }
                ?.firstOrNull { BangList.subBangs(it).isNotEmpty() }
            val seed = fromApp ?: BangList.search(q, 20).firstOrNull { BangList.subBangs(it).isNotEmpty() }
            seed?.let { BangList.familyParent(it) }
        }
    }
    val bangs = remember(q, ddg, links, country, family, vm.bangCatalogRev, vm.bangMarks) {
        if (!ddg) {
            emptyList()
        } else if (q.isBlank()) {
            val raw = BangList.featured(country)
            if (links.triggers.isEmpty()) raw else raw.filter { it.trigger !in links.triggers }
        } else {
            BangList.search(q).filter { entry ->
                entry.trigger != family?.trigger && entry.trigger !in links.triggers
            }
        }.filter { !vm.isBangDisabled(it.trigger) }
    }
    val searchLocked = vm.searchScope != null || vm.bangScope != null || vm.isTypedSearch(q)
    val messagingLocked = searchLocked && (
        vm.searchScope?.def?.contactSearch == true ||
            vm.searchScope?.app?.packageName?.let { com.madlauncher.action.MessagingSearch.isContactTarget(it) } == true ||
            (q.trim().startsWith("!") && vm.peopleHits.isNotEmpty() && vm.searchScope == null && vm.bangScope == null)
        )
    val ranked = remember(q, ddg, vm.apps, vm.searchEntries, vm.bangCatalogRev, vm.chatEntries) {
        if (!ddg || q.isBlank() || searchLocked) emptyList() else vm.rankedSearches(q)
    }
    val filtering = q.isNotBlank()
    val appRows = (searchable.size + 1) / 2
    val bangRows = (bangs.size + 1) / 2
    val rankedApps = if (!filtering || q.startsWith("!") || q.length < 2) {
        emptyList()
    } else {
        vm.searchApps(q).take(if (look == MadLookId.BLOOM) 5 else 6)
    }
    val topApp = rankedApps.firstOrNull()
    val searchIn = topApp?.let { app ->
        if (q.length <= app.label.length + 1) null
        else links.apps.firstOrNull { it.app.packageName == app.packageName }
    }
    val shownBangs = when {
        searchLocked || ranked.isNotEmpty() -> emptyList()
        !filtering -> emptyList()
        q.startsWith("!") -> bangs.take(12)
        look == MadLookId.SHELF -> bangs.take(5)
        else -> bangs.take(4)
    }
    val shownRanked = if (searchLocked || !filtering) emptyList() else ranked.take(if (q.startsWith("!")) 12 else 8)
    val metrics = MenuMetrics(s.actionBoxMenuScale)
    val settings = if (filtering) vm.matchingSettings(q) else emptyList()
    val listState = rememberLazyListState()
    LaunchedEffect(q) {
        listState.scrollToItem(0)
    }
    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(metrics.gap),
    ) {
        if (vm.contactLookupActive && vm.composeContact != null) {
            item(key = "contact-open-with") {
                ContactOpenWithStep(vm, metrics, look)
            }
        } else if (vm.personSheet != null) {
            item(key = "person-sheet") {
                PersonActionSheet(vm, metrics)
            }
        }
        if (searchLocked && vm.personSheet == null && !(vm.contactLookupActive && vm.composeContact != null)) {
            if (messagingLocked) {
                item(key = "scoped-contacts") {
                    ResultGroup(look, stringResource(R.string.shortcut_kind_contacts), metrics) {
                        when {
                            !vm.contactsReadable() ->
                                EmptyNote(stringResource(R.string.shortcut_contacts_needed), metrics)
                            vm.peopleHits.isEmpty() && q.isBlank() ->
                                EmptyNote(stringResource(R.string.type_name_or_number), metrics)
                            vm.peopleHits.isEmpty() -> {
                                EmptyNote(stringResource(R.string.no_contacts_found), metrics)
                                // Enter still searches in the app when the name isn't a contact.
                                ScopedSearchNote(vm, q, metrics)
                            }
                        }
                    }
                }
                items(vm.peopleHits.size, key = { index -> "person:${vm.peopleHits[index].key}" }) { index ->
                    PeopleHitRow(vm, vm.peopleHits[index], metrics, look)
                }
            } else {
                item(key = "scoped-search") {
                    ScopedSearchNote(vm, q, metrics)
                }
            }
        }
        if (!filtering && !searchLocked) {
            item(key = "tools-recents") {
                val columnCard = if (look == MadLookId.SHELF) {
                    Modifier
                        .clip(lookCorner())
                        .background(LocalMadTheme.current.colors.card.copy(alpha = 0.92f))
                        .padding(8.dp)
                } else {
                    Modifier
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(metrics.sectionGap),
                ) {
                    Column(
                        modifier = Modifier.weight(1f).then(columnCard),
                        verticalArrangement = Arrangement.spacedBy(metrics.gap),
                    ) {
                        SectionLabel(stringResource(R.string.action_box_tools), metrics, look)
                        ToolIconColumn(vm, tools, parsed, metrics, look)
                    }
                    Column(
                        modifier = Modifier.weight(1f).then(columnCard),
                        verticalArrangement = Arrangement.spacedBy(metrics.gap),
                    ) {
                        SectionLabel(stringResource(R.string.search_recent), metrics, look)
                        if (recents.isEmpty()) {
                            EmptyNote(stringResource(R.string.action_box_no_apps), metrics)
                        } else {
                            recents.forEach { app -> MenuAppRow(vm, app, metrics, look) }
                        }
                    }
                }
            }
        }
        if (!searchLocked && filtering && (vm.instantAnswer?.text?.isNotBlank() == true || parsed != null)) {
            item(key = "answer") {
                ResultGroup(look, stringResource(R.string.instant_answer), metrics) {
                    AnswerHero(vm, parsed)
                }
            }
        }
        if (!searchLocked && rankedApps.isNotEmpty()) {
            item(key = "open-apps") {
                ResultGroup(look, stringResource(R.string.apps_section), metrics) {
                    if (look == MadLookId.BLOOM) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            rankedApps.forEach { app ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            vm.launchApp(app)
                                            vm.closeActionBox()
                                        }
                                        .padding(vertical = 6.dp),
                                ) {
                                    AppIcon(app.icon, app.label, 52.dp, 26.dp, packageName = app.packageName)
                                    Text(
                                        app.label,
                                        color = LocalMadTheme.current.colors.fg,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(top = 4.dp),
                                    )
                                }
                            }
                        }
                    } else {
                        rankedApps.forEach { app ->
                            SheetAction(
                                title = app.label,
                                subtitle = stringResource(R.string.menu_open),
                                metrics = metrics,
                                hairline = look == MadLookId.INK,
                                onClick = {
                                    vm.launchApp(app)
                                    vm.closeActionBox()
                                },
                                leading = {
                                    AppIcon(app.icon, app.label, 36.dp, 10.dp, packageName = app.packageName)
                                },
                            )
                        }
                    }
                    if (searchIn != null) {
                        val app = searchIn.app
                        SheetAction(
                            title = stringResource(R.string.action_box_search_in, app.label),
                            subtitle = app.label,
                            metrics = metrics,
                            hairline = look == MadLookId.INK,
                            onClick = { vm.pickSearchScope(searchIn) },
                            leading = {
                                AppIcon(app.icon, app.label, 36.dp, 10.dp, packageName = app.packageName)
                            },
                        )
                    }
                }
            }
        }
        if (!searchLocked && settings.isNotEmpty()) {
            item(key = "settings-group") {
                ResultGroup(look, "", metrics) {
                    settings.forEach { id -> SettingsCommandRow(vm, id, metrics) }
                }
            }
        }
        if (!searchLocked && filtering && vm.peopleHits.isNotEmpty() && !q.startsWith("!") &&
            !(vm.contactLookupActive && vm.composeContact != null)
        ) {
            item(key = "people") {
                ResultGroup(look, stringResource(R.string.shortcut_kind_contacts), metrics) {
                    vm.peopleHits.forEach { hit -> PeopleHitRow(vm, hit, metrics, look) }
                }
            }
        }
        if (!searchLocked && filtering && shownRanked.isNotEmpty()) {
            item(key = "ranked-bangs") {
                ResultGroup(look, stringResource(R.string.action_box_bangs), metrics) {
                    shownRanked.forEach { hit -> RankedSearchRow(vm, hit, metrics, look) }
                }
            }
        }
        if (filtering && shownBangs.isNotEmpty()) {
            item(key = "bangs-label") {
                ResultGroup(look, stringResource(R.string.action_box_bangs), metrics) {
                    shownBangs.forEach { entry -> BangRow(vm, entry, metrics, look) }
                }
            }
        }
        if (!searchLocked && filtering && !q.startsWith("!")) {
            item(key = "web") {
                ResultGroup(look, stringResource(R.string.search_web), metrics) {
                    SheetAction(
                        title = stringResource(R.string.search_web),
                        subtitle = q,
                        metrics = metrics,
                        hairline = look == MadLookId.INK,
                        onClick = { vm.searchWeb(q) },
                        leading = {
                            Icon(
                                Icons.Outlined.Language,
                                contentDescription = null,
                                tint = LocalMadTheme.current.colors.fg,
                                modifier = Modifier.size(28.dp),
                            )
                        },
                    )
                }
            }
        }
        if (appRows > 0 && !filtering && !searchLocked) {
            item(key = "apps-label") {
                SectionLabel(stringResource(R.string.apps_section), metrics)
            }
            items(count = appRows, key = { index -> "apps:$index" }) { index ->
                val left = searchable[index * 2]
                val right = searchable.getOrNull(index * 2 + 1)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(metrics.gap + 2.dp),
                ) {
                    Box(modifier = Modifier.weight(1f)) { SearchableAppRow(vm, left, metrics, look) }
                    Box(modifier = Modifier.weight(1f)) {
                        if (right != null) SearchableAppRow(vm, right, metrics, look)
                    }
                }
            }
        }
        if (bangRows > 0 && !filtering && !searchLocked) {
            item(key = "bangs-label") {
                SectionLabel(stringResource(R.string.action_box_bangs), metrics)
            }
            items(count = bangRows, key = { index -> "bangs:$index" }) { index ->
                val left = bangs[index * 2]
                val right = bangs.getOrNull(index * 2 + 1)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(metrics.gap + 2.dp),
                ) {
                    Box(modifier = Modifier.weight(1f)) { BangRow(vm, left, metrics, look) }
                    Box(modifier = Modifier.weight(1f)) {
                        if (right != null) BangRow(vm, right, metrics, look)
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolIconColumn(
    vm: LauncherViewModel,
    tools: List<SearchTool>,
    parsed: com.madlauncher.action.CalcResult?,
    metrics: MenuMetrics,
    look: MadLookId? = null,
) {
    val c = LocalMadTheme.current.colors
    val padV = if (look == MadLookId.BLOOM) metrics.padV + 6.dp else metrics.padV
    Column(verticalArrangement = Arrangement.spacedBy(if (look == MadLookId.INK) 0.dp else metrics.gap)) {
        tools.forEach { tool ->
            val selected = vm.actionTool == tool.id
            val answer = parsed?.takeIf { it.group == tool.id }
            val chrome = rowChrome(look, c, metrics, selected)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .rowSurface(chrome, c.fg.copy(alpha = 0.22f))
                    .clickable { vm.openTool(tool.id) }
                    .padding(horizontal = metrics.padH, vertical = padV),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        tool.icon,
                        contentDescription = stringResource(tool.label),
                        tint = if (selected) c.primary else c.fg,
                        modifier = Modifier
                            .size(if (look == MadLookId.BLOOM) metrics.toolIcon + 6.dp else metrics.toolIcon)
                            .then(
                                if (chrome.iconWell) {
                                    Modifier.clip(CircleShape).background(c.secondary).padding(metrics.iconInset)
                                } else {
                                    Modifier
                                },
                            ),
                    )
                    Column(modifier = Modifier.padding(start = metrics.padH).weight(1f, fill = false)) {
                        Text(
                            stringResource(tool.label),
                            color = c.fg,
                            fontSize = metrics.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (tool.subtitle != null) {
                            Text(
                                stringResource(tool.subtitle),
                                color = c.muted,
                                fontSize = metrics.bangSub,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (answer != null) {
                    Text(
                        answer.answer,
                        color = c.primary,
                        fontSize = metrics.label,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .clickable { vm.copySearchResult(answer.answer) },
                    )
                }
            }
        }
        val settingsChrome = rowChrome(look, c, metrics, selected = false)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .rowSurface(settingsChrome, c.fg.copy(alpha = 0.22f))
                .clickable { vm.openActionBoxSettings() }
                .padding(horizontal = metrics.padH, vertical = padV),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Outlined.Settings,
                contentDescription = stringResource(R.string.action_box_settings),
                tint = c.fg,
                modifier = Modifier
                    .size(if (look == MadLookId.BLOOM) metrics.toolIcon + 6.dp else metrics.toolIcon)
                    .then(
                        if (settingsChrome.iconWell) {
                            Modifier.clip(CircleShape).background(c.secondary).padding(metrics.iconInset)
                        } else {
                            Modifier
                        },
                    ),
            )
            Text(
                stringResource(R.string.action_box_settings),
                color = c.fg,
                fontSize = metrics.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = metrics.padH),
            )
        }
    }
}

@Composable
private fun SettingsCommandRow(vm: LauncherViewModel, id: String, metrics: MenuMetrics) {
    val c = LocalMadTheme.current.colors
    val title = when (id) {
        "abs" -> stringResource(R.string.action_box_kind_abs)
        "ls" -> stringResource(R.string.action_box_kind_launcher_settings)
        else -> stringResource(R.string.action_box_kind_system_settings)
    }
    val icon = when (id) {
        "abs" -> Icons.Outlined.Tune
        "ls" -> Icons.Outlined.Home
        else -> Icons.Outlined.Settings
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(lookCorner())
            .background(c.bg)
            .border(1.dp, c.border, lookCorner())
            .clickable { vm.openSettingsCommand(id) }
            .padding(horizontal = metrics.padH, vertical = metrics.padV),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = c.fg,
            modifier = Modifier.size(metrics.appIcon),
        )
        Text(
            title,
            color = c.fg,
            fontSize = metrics.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = metrics.padH),
        )
    }
}

@Composable
private fun AnswerHero(vm: LauncherViewModel, parsed: CalcResult?) {
    val answer = vm.instantAnswer
    val text = answer?.text?.takeIf { it.isNotBlank() } ?: parsed?.answer ?: return
    val c = LocalMadTheme.current.colors
    val label = when {
        answer != null && answer.fromDuckDuckGo -> InstantAnswerClient.DDG_ATTRIBUTION
        answer != null -> stringResource(R.string.instant_answer)
        else -> stringResource(R.string.calc_result_label)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !answer?.url.isNullOrBlank()) { vm.openInstantAnswer() }
            .padding(horizontal = 4.dp, vertical = 8.dp),
    ) {
        Text(label, color = c.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Text(
            text,
            color = c.fg,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 32.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun ResultGroup(
    look: MadLookId?,
    title: String,
    metrics: MenuMetrics,
    content: @Composable () -> Unit,
) {
    val c = LocalMadTheme.current.colors
    val shelf = look == MadLookId.SHELF
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = if (shelf) 10.dp else 2.dp)
            .then(
                if (shelf) {
                    Modifier
                        .clip(lookCorner())
                        .background(c.card.copy(alpha = 0.92f))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                } else {
                    Modifier
                },
            ),
    ) {
        if (title.isNotBlank()) SectionLabel(title, metrics, look)
        content()
    }
}

@Composable
private fun SheetAction(
    title: String,
    subtitle: String?,
    metrics: MenuMetrics,
    hairline: Boolean = false,
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "press",
    )
    val c = LocalMadTheme.current.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .drawBehind {
                if (hairline) {
                    drawLine(
                        color = c.border.copy(alpha = 0.45f),
                        start = Offset(0f, size.height),
                        end = Offset(size.width, size.height),
                        strokeWidth = 1f,
                    )
                }
            }
            .padding(horizontal = metrics.padH, vertical = metrics.padV + 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Spacer(Modifier.width(metrics.padH))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                color = c.fg,
                fontSize = (14f * metrics.s).sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    color = c.muted,
                    fontSize = metrics.bangSub,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String, metrics: MenuMetrics, look: MadLookId? = null) {
    val shown = if (look == MadLookId.SIGNAL || look == MadLookId.BIT_8) text.uppercase() else text
    Text(
        shown,
        color = LocalMadTheme.current.colors.muted,
        fontSize = (11f * metrics.s).sp,
        fontWeight = if (look == MadLookId.PAPER) FontWeight.Medium else FontWeight.SemiBold,
        letterSpacing = when (look) {
            MadLookId.SIGNAL -> 2.sp
            MadLookId.BIT_8 -> 1.6.sp
            MadLookId.PAPER -> 0.4.sp
            else -> 1.1.sp
        },
        modifier = Modifier.padding(top = metrics.gap),
    )
}

@Composable
private fun EmptyNote(text: String, metrics: MenuMetrics) {
    Text(text, color = LocalMadTheme.current.colors.muted, fontSize = metrics.label)
}

@Composable
private fun MenuAppRow(vm: LauncherViewModel, app: LaunchableApp, metrics: MenuMetrics, look: MadLookId? = null) {
    val c = LocalMadTheme.current.colors
    val chrome = rowChrome(look, c, metrics, selected = false)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .rowSurface(chrome, c.fg.copy(alpha = 0.22f))
            .clickable {
                vm.launchApp(app)
                vm.closeActionBox()
            }
            .padding(horizontal = metrics.padH, vertical = if (look == MadLookId.BLOOM) metrics.padV + 6.dp else metrics.padV),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(app.icon, app.label, metrics.appIcon, metrics.appCorner, packageName = app.packageName)
        Spacer(Modifier.width(metrics.padH))
        Text(app.label, color = c.fg, fontSize = metrics.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SearchableAppRow(
    vm: LauncherViewModel,
    app: ResolvedSearchApp,
    metrics: MenuMetrics,
    look: MadLookId? = null,
) {
    val c = LocalMadTheme.current.colors
    val chrome = rowChrome(look, c, metrics, selected = false)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .rowSurface(chrome, c.fg.copy(alpha = 0.22f))
            .clickable { vm.pickSearchScope(app) }
            .padding(horizontal = metrics.padH, vertical = if (look == MadLookId.BLOOM) metrics.padV + 4.dp else metrics.padV),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(app.app.icon, app.app.label, metrics.appIcon, metrics.appCorner, packageName = app.app.packageName)
        Spacer(Modifier.width(metrics.padH))
        Text(
            app.app.label,
            color = c.fg,
            fontSize = metrics.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LanguageRow(vm: LauncherViewModel, entry: BangEntry, metrics: MenuMetrics) {
    val selected = vm.searchPick?.trigger == entry.trigger
    PickRow(
        title = BangList.languageName(entry),
        subtitle = "!${entry.trigger}",
        selected = selected,
        metrics = metrics,
        onClick = { vm.pinSearchLanguage(entry) },
        leading = { BangIcon(entry, metrics) },
    )
}

@Composable
private fun SearchInAppRow(vm: LauncherViewModel, app: ResolvedSearchApp, metrics: MenuMetrics) {
    val selected = vm.searchPick == null && vm.searchScope?.app?.packageName == app.app.packageName
    PickRow(
        title = app.app.label,
        subtitle = null,
        selected = selected,
        metrics = metrics,
        onClick = { vm.pickSearchScope(app) },
        leading = {
            AppIcon(app.app.icon, app.app.label, metrics.appIcon, metrics.appCorner, packageName = app.app.packageName)
        },
    )
}

@Composable
private fun RankedSearchRow(
    vm: LauncherViewModel,
    hit: com.madlauncher.action.RankedSearch,
    metrics: MenuMetrics,
    look: MadLookId?,
) {
    val app = hit.packageName?.let { pkg -> vm.apps.firstOrNull { it.packageName == pkg } }
    SheetAction(
        title = hit.title,
        subtitle = when {
            com.madlauncher.action.AiAgents.forPackage(hit.packageName.orEmpty()) != null -> "!${hit.keyword} · ask"
            app != null -> stringResource(R.string.action_box_search_in, app.label)
            else -> "!${hit.keyword}"
        },
        metrics = metrics,
        hairline = look == MadLookId.INK,
        onClick = { vm.pickRankedSearch(hit) },
        leading = {
            if (app != null) {
                AppIcon(app.icon, app.label, metrics.appIcon, metrics.appCorner, packageName = app.packageName)
            } else if (hit.entry != null) {
                BangIcon(hit.entry, metrics)
            }
        },
    )
}

@Composable
private fun PeopleHitRow(
    vm: LauncherViewModel,
    hit: com.madlauncher.action.PeopleHit,
    metrics: MenuMetrics,
    look: MadLookId?,
) {
    val c = LocalMadTheme.current.colors
    val stale = hit.chat?.isStale == true
    val chatApp = hit.chat?.packageName?.let { pkg -> vm.apps.firstOrNull { it.packageName == pkg } }
    var photo by remember(hit.contactId) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(hit.contactId) {
        photo = hit.contactId?.takeIf { it.isNotBlank() }?.let { vm.contactPhoto(it) }
    }
    val sub = when {
        stale -> stringResource(R.string.chats_open_app)
        hit.subtitle.isNotBlank() -> hit.subtitle
        hit.phone != null -> hit.phone
        else -> null
    }
    SheetAction(
        title = hit.title,
        subtitle = sub,
        metrics = metrics,
        hairline = look == MadLookId.INK,
        onClick = { vm.openPeopleHit(hit, forceChooser = false) },
        leading = {
            when {
                photo != null -> {
                    androidx.compose.foundation.Image(
                        bitmap = photo!!.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier
                            .size(metrics.appIcon)
                            .clip(lookCorner()),
                        contentScale = ContentScale.Crop,
                    )
                }
                chatApp != null -> {
                    AppIcon(
                        chatApp.icon,
                        chatApp.label,
                        metrics.appIcon,
                        metrics.appCorner,
                        packageName = chatApp.packageName,
                    )
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .size(metrics.appIcon)
                            .clip(lookCorner())
                            .background(c.primary.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            hit.title.take(1).uppercase(),
                            color = c.primary,
                            fontWeight = FontWeight.Bold,
                            fontSize = metrics.label,
                        )
                    }
                }
            }
        },
    )
}

@Composable
private fun ContactOpenWithStep(vm: LauncherViewModel, metrics: MenuMetrics, look: MadLookId?) {
    val contact = vm.composeContact ?: return
    val c = LocalMadTheme.current.colors
    var photo by remember(contact.id) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(contact.id) {
        photo = contact.id.takeIf { it.isNotBlank() }?.let { vm.contactPhoto(it) }
    }
    val apps = remember(contact.id, contact.phone, contact.email) { vm.contactOpenApps(contact) }
    Column(verticalArrangement = Arrangement.spacedBy(metrics.gap)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (photo != null) {
                androidx.compose.foundation.Image(
                    bitmap = photo!!.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier
                        .size(metrics.appIcon)
                        .clip(lookCorner()),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(metrics.appIcon)
                        .clip(lookCorner())
                        .background(c.primary.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        contact.name.take(1).uppercase(),
                        color = c.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = metrics.label,
                    )
                }
            }
            Spacer(Modifier.width(metrics.padH))
            Column(modifier = Modifier.weight(1f)) {
                Text(contact.name, color = c.fg, fontWeight = FontWeight.SemiBold, fontSize = metrics.label)
                Text(
                    stringResource(R.string.shortcut_open_with),
                    color = c.muted,
                    fontSize = metrics.bangSub,
                )
            }
            Text(
                stringResource(R.string.compose_clear),
                color = c.muted,
                fontSize = metrics.bangSub,
                modifier = Modifier.clickable { vm.clearCompose() },
            )
        }
        if (apps.isEmpty()) {
            Text(stringResource(R.string.shortcut_missing), color = c.muted, fontSize = metrics.label)
        } else {
            apps.forEach { (label, pkg, intent) ->
                val app = vm.apps.firstOrNull { it.packageName == pkg }
                SheetAction(
                    title = label,
                    subtitle = null,
                    metrics = metrics,
                    hairline = look == MadLookId.INK,
                    onClick = { vm.openContactWithApp(pkg, intent) },
                    leading = {
                        if (app != null) {
                            AppIcon(app.icon, app.label, metrics.appIcon, metrics.appCorner, packageName = pkg)
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(metrics.appIcon)
                                    .clip(lookCorner())
                                    .background(c.bg),
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun ScopedSearchNote(vm: LauncherViewModel, query: String, metrics: MenuMetrics) {
    val c = LocalMadTheme.current.colors
    val key = vm.searchScope?.app?.packageName
        ?: vm.bangScope?.trigger
        ?: query.trim().removePrefix("!").substringBefore(' ').substringBefore('\t')
    val history = vm.recentSearches(key).filter { item ->
        val typed = if (query.trim().startsWith("!")) query.trim().substringAfter(' ', "") else query.trim()
        typed.isBlank() || item.contains(typed, ignoreCase = true)
    }
    Column(verticalArrangement = Arrangement.spacedBy(metrics.gap)) {
        Text(
            if (query.isBlank()) stringResource(R.string.action_box_press_enter) else stringResource(R.string.action_box_press_enter_query, query.trim()),
            color = c.muted,
            fontSize = metrics.label,
        )
        history.forEach { item ->
            Text(
                item,
                color = c.fg,
                fontSize = metrics.label,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(lookCorner())
                    .clickable { vm.onQueryChange(item) }
                    .padding(horizontal = metrics.padH, vertical = metrics.padV),
            )
        }
    }
}

@Composable
private fun PersonActionSheet(vm: LauncherViewModel, metrics: MenuMetrics) {
    val sheet = vm.personSheet ?: return
    val c = LocalMadTheme.current.colors
    var always by remember(sheet.contactId, sheet.title) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(metrics.gap)) {
        Text(sheet.title, color = c.fg, fontWeight = FontWeight.SemiBold, fontSize = metrics.label)
        sheet.rows.forEach { action ->
            Text(
                action.label,
                color = c.fg,
                fontSize = metrics.label,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(lookCorner())
                    .background(c.bg)
                    .clickable { vm.runPersonAction(action, always = always) }
                    .padding(horizontal = 12.dp, vertical = 12.dp),
            )
        }
        if (!sheet.contactId.isNullOrBlank() && sheet.rows.isNotEmpty()) {
            Text(
                stringResource(if (always) R.string.action_box_always_on else R.string.action_box_always_action),
                color = c.primary,
                fontSize = metrics.bangSub,
                modifier = Modifier.clickable { always = !always }.padding(8.dp),
            )
        }
    }
}

@Composable
private fun BangRow(vm: LauncherViewModel, entry: BangEntry, metrics: MenuMetrics, look: MadLookId? = null) {
    val selected = vm.searchPick?.trigger == entry.trigger
    PickRow(
        title = entry.name,
        subtitle = "!${entry.trigger}",
        selected = selected,
        metrics = metrics,
        look = look,
        onClick = { vm.pinBang(entry) },
        leading = { BangIcon(entry, metrics) },
    )
}

@Composable
private fun BangIcon(entry: BangEntry, metrics: MenuMetrics) {
    AsyncImage(
        model = "https://www.google.com/s2/favicons?domain=${BangList.host(entry)}&sz=64",
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(metrics.appIcon)
            .clip(RoundedCornerShape(metrics.appCorner)),
    )
}

@Composable
private fun PickRow(
    title: String,
    subtitle: String?,
    selected: Boolean,
    metrics: MenuMetrics,
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
    look: MadLookId? = null,
) {
    val c = LocalMadTheme.current.colors
    val chrome = rowChrome(look, c, metrics, selected)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .rowSurface(chrome, c.fg.copy(alpha = 0.22f))
            .clickable(onClick = onClick)
            .padding(horizontal = metrics.padH, vertical = if (look == MadLookId.BLOOM) metrics.padV + 4.dp else metrics.padV),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Spacer(Modifier.width(metrics.padH))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                color = if (selected) c.primary else c.fg,
                fontSize = metrics.label,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    color = c.muted,
                    fontSize = metrics.bangSub,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (selected) {
            Icon(
                Icons.Outlined.Check,
                contentDescription = null,
                tint = c.primary,
                modifier = Modifier.size(metrics.appIcon),
            )
        }
    }
}

@Composable
fun ActionBoxMenuSizePreview(scale: Float, modifier: Modifier = Modifier) {
    val metrics = MenuMetrics(scale)
    val c = LocalMadTheme.current.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(lookCorner())
            .background(c.card)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(metrics.gap),
    ) {
        Text(
            stringResource(R.string.action_box_menu_size_preview),
            color = c.muted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(metrics.sectionGap),
        ) {
            PreviewTool(metrics, stringResource(R.string.action_box_tool_calc), modifier = Modifier.weight(1f))
            PreviewApp(metrics, stringResource(R.string.search_recent), modifier = Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(metrics.gap + 2.dp),
        ) {
            PreviewApp(metrics, "YouTube", modifier = Modifier.weight(1f))
            PreviewApp(metrics, "Wikipedia", modifier = Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(metrics.gap + 2.dp),
        ) {
            PreviewBang(metrics, "!yt", "YouTube", modifier = Modifier.weight(1f))
            PreviewBang(metrics, "!w", "Wikipedia", modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun PreviewTool(metrics: MenuMetrics, label: String, modifier: Modifier = Modifier) {
    val c = LocalMadTheme.current.colors
    Row(
        modifier = modifier
            .clip(lookCorner())
            .background(c.bg)
            .border(1.dp, c.border, lookCorner())
            .padding(horizontal = metrics.padH, vertical = metrics.padV),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Outlined.Calculate,
            contentDescription = null,
            tint = c.fg,
            modifier = Modifier
                .size(metrics.toolIcon)
                .clip(CircleShape)
                .background(c.secondary)
                .padding(metrics.iconInset),
        )
        Text(
            label,
            color = c.fg,
            fontSize = metrics.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = metrics.padH),
        )
    }
}

@Composable
private fun PreviewApp(metrics: MenuMetrics, label: String, modifier: Modifier = Modifier) {
    val c = LocalMadTheme.current.colors
    Row(
        modifier = modifier
            .clip(lookCorner())
            .background(c.bg)
            .border(1.dp, c.border, lookCorner())
            .padding(horizontal = metrics.padH, vertical = metrics.padV),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(metrics.appIcon)
                .clip(RoundedCornerShape(metrics.appCorner))
                .background(c.secondary),
        )
        Spacer(Modifier.width(metrics.padH))
        Text(label, color = c.fg, fontSize = metrics.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PreviewBang(metrics: MenuMetrics, trigger: String, name: String, modifier: Modifier = Modifier) {
    val c = LocalMadTheme.current.colors
    Column(
        modifier = modifier
            .clip(lookCorner())
            .background(c.bg)
            .border(1.dp, c.border, lookCorner())
            .padding(horizontal = metrics.padH, vertical = metrics.padV),
    ) {
        Text(trigger, color = c.fg, fontSize = metrics.label, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(name, color = c.muted, fontSize = metrics.bangSub, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
