package com.madlauncher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.verticalScroll
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.app.Activity
import android.content.Intent
import com.madlauncher.data.IconStyleStore
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import com.madlauncher.ui.theme.MadSwitch
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.madlauncher.BuildConfig
import com.madlauncher.data.MadApkShare
import androidx.compose.ui.res.stringResource
import com.madlauncher.data.DockAutoHide
import com.madlauncher.data.EdgeSide
import com.madlauncher.data.ExperimentalGrants
import com.madlauncher.data.LanguagePackEntry
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.madlauncher.R
import kotlinx.coroutines.launch
import com.madlauncher.data.HomeLayout
import com.madlauncher.data.AppearanceSettings
import com.madlauncher.data.GestureActionId
import com.madlauncher.data.ColorSource
import com.madlauncher.data.GlanceElements
import com.madlauncher.data.GlanceSettings
import com.madlauncher.ui.theme.MadColors
import com.madlauncher.ui.theme.applyLauncherColors
import com.madlauncher.ui.theme.sourceColors
import com.madlauncher.data.GestureId
import com.madlauncher.data.DrawerLayoutId
import com.madlauncher.data.DrawerSortId
import com.madlauncher.data.FolderViewId
import com.madlauncher.data.IconBadgeStyle
import com.madlauncher.data.IconFinishId
import com.madlauncher.data.IconShapeId
import com.madlauncher.data.LookBorderId
import com.madlauncher.data.MenuShapeId
import com.madlauncher.ui.theme.activeMenuShape
import com.madlauncher.ui.theme.menuOutline
import com.madlauncher.ui.theme.lookTypeface
import com.madlauncher.ui.theme.surfaceOutline
import com.madlauncher.data.MadShadeWindows
import com.madlauncher.data.NavShortcutKind
import com.madlauncher.data.NavShortcutPlacement
import com.madlauncher.data.NavShortcutPlacements
import com.madlauncher.data.NavShortcutSlot
import com.madlauncher.data.MadFontId
import com.madlauncher.data.MadLookId
import com.madlauncher.data.PageEffectId
import com.madlauncher.data.PaletteId
import com.madlauncher.data.LauncherViewModel
import com.madlauncher.platform.FeatureStatus
import com.madlauncher.ui.HomeStyleChoices
import com.madlauncher.ui.MadLookChoices
import com.madlauncher.ui.hardPixels
import com.madlauncher.ui.previewBitmap
import com.madlauncher.ui.titleRes
import com.madlauncher.ui.AppIcon
import com.madlauncher.ui.BottomDock
import com.madlauncher.ui.edgeIconDp
import com.madlauncher.ui.maxDockIconDp
import com.madlauncher.ui.MadShapePreview
import com.madlauncher.ui.madString
import com.madlauncher.ui.theme.LocalMadTheme
import com.madlauncher.ui.theme.LocalLookChrome
import com.madlauncher.ui.theme.currentLookChrome
import com.madlauncher.ui.theme.lookChrome
import com.madlauncher.ui.theme.lookCorner
import com.madlauncher.ui.theme.lookSurface
import com.madlauncher.ui.theme.MadSurfaceKind
import com.madlauncher.ui.theme.MadTheme
import com.madlauncher.ui.theme.madSurface

@Composable
private fun commandEditTitle(id: CommandEditId?): String = when (id) {
    CommandEditId.AT -> stringResource(R.string.action_box_kind_message)
    CommandEditId.SOCIAL -> stringResource(R.string.action_box_kind_social)
    CommandEditId.CALL -> stringResource(R.string.action_box_kind_call)
    CommandEditId.VIDEO -> stringResource(R.string.action_box_kind_video)
    CommandEditId.SEARCH -> stringResource(R.string.action_box_kind_search)
    CommandEditId.COMMON_APPS -> stringResource(R.string.action_box_kind_common_apps)
    CommandEditId.SEARCHABLE_APPS -> stringResource(R.string.action_box_kind_searchable_apps)
    CommandEditId.COMPATIBLE_APPS -> stringResource(R.string.action_box_compatible_apps)
    CommandEditId.NOTES -> stringResource(R.string.action_box_kind_notes)
    CommandEditId.TRANSLATE -> stringResource(R.string.action_box_kind_translate)
    CommandEditId.NAV -> stringResource(R.string.action_box_kind_go)
    CommandEditId.STICKY -> stringResource(R.string.action_box_kind_sticky)
    CommandEditId.AI -> stringResource(R.string.action_box_kind_ai)
    CommandEditId.GAMES -> stringResource(R.string.action_box_kind_games)
    CommandEditId.CONTACT -> stringResource(R.string.action_box_kind_contact)
    CommandEditId.ADD_CONTACT -> stringResource(R.string.action_box_kind_add_contact)
    CommandEditId.HELP -> stringResource(R.string.action_box_kind_help)
    CommandEditId.UPDATE_APPS -> stringResource(R.string.action_box_kind_update)
    CommandEditId.REMINDER -> stringResource(R.string.action_box_kind_reminder)
    CommandEditId.SYSTEM_SETTINGS -> stringResource(R.string.action_box_kind_system_settings)
    CommandEditId.LAUNCHER_SETTINGS -> stringResource(R.string.action_box_kind_launcher_settings)
    CommandEditId.ACTION_BOX_SETTINGS -> stringResource(R.string.action_box_kind_abs)
    CommandEditId.CUSTOM -> stringResource(R.string.action_box_your_commands)
    null -> stringResource(R.string.action_box_commands_title)
}

@Composable
fun SettingsOverlay(
    vm: LauncherViewModel,
    onPickFont: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val route = vm.settingsRoute ?: return
    val theme = LocalMadTheme.current
    val chrome = vm.displayAppearance.lookChrome(theme.colors)

    BackHandler { vm.settingsBack() }
    DisposableEffect(Unit) { onDispose { SettingsFocus.clear() } }
    LaunchedEffect(route) {
        SettingsFocus.target?.let { if (it.route != route) SettingsFocus.clear() }
    }
    // A setting that is not on its page right now (a dock that is off) must not flash later.
    LaunchedEffect(SettingsFocus.target) {
        val pending = SettingsFocus.target ?: return@LaunchedEffect
        kotlinx.coroutines.delay(6_000)
        SettingsFocus.clear(pending)
    }

    val titleRes = settingsPageTitleRes(route)
    val title = if (titleRes != null) stringResource(titleRes) else commandEditTitle(vm.commandEditId)
    val phoneBody = MaterialTheme.typography.bodyLarge.merge(
        androidx.compose.ui.text.TextStyle(fontFamily = chrome.font),
    )
    CompositionLocalProvider(
        LocalLookChrome provides chrome,
        androidx.compose.material3.LocalTextStyle provides phoneBody,
    ) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(50f)
            .background(theme.colors.bg.copy(alpha = chrome.scrim.coerceAtLeast(0.72f)))
            .clickable(enabled = false) {},
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                // Edge-to-edge (HyperOS / target 35) draws this header in the status bar
                // unless the safe drawing insets are applied. IME is handled on its own.
                .windowInsetsPadding(WindowInsets.safeDrawing.exclude(WindowInsets.ime))
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { vm.settingsBack() }
                        .padding(8.dp),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.settings_back), tint = theme.colors.fg)
                }
                Text(
                    title,
                    color = theme.colors.fg,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp,
                    fontFamily = chrome.font,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .lookSurface(chrome),
            ) {
                when (route) {
                    SettingsRoute.ACTION_BOX_COMMANDS -> ActionBoxCommandsPage(vm)
                    SettingsRoute.ACTION_BOX_COMMAND_EDIT -> ActionBoxCommandEditPage(vm)
                    SettingsRoute.GLANCE -> GlanceSettingsPage(vm)
                    SettingsRoute.ICONS -> IconsPage(vm)
                    SettingsRoute.EDIT_DOCKS -> EditDocksPage(vm)
                    else -> {
                    SliderScrollColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        when (route) {
                            SettingsRoute.HUB -> SettingsHub(vm)
                            SettingsRoute.THEMES -> ThemesPage(vm)
                            SettingsRoute.THEME_PRESETS -> ThemePresetsPage(vm)
                            SettingsRoute.THEME_STYLE -> ThemeStylePage(vm)
                            SettingsRoute.THEME_ACTION_BOX -> ThemeActionBoxPage(vm)
                            SettingsRoute.THEME_COLORS -> ThemeColorsPage(vm)
                            SettingsRoute.THEME_TRANSPARENCY -> ThemeTransparencyPage(vm)
                            SettingsRoute.THEME_MOTION -> ThemeMotionPage(vm)
                            SettingsRoute.THEME_HOME -> ThemeHomePage(vm)
                            SettingsRoute.THEME_DRAWER -> ThemeDrawerPage(vm)
                            SettingsRoute.ICONS -> Unit
                            SettingsRoute.GESTURES -> GesturesPage(vm)
                            SettingsRoute.FONTS -> FontsPage(vm, onPickFont)
                            SettingsRoute.NAV_SHORTCUTS -> NavShortcutsPage(vm)
                            SettingsRoute.PERMISSIONS -> PermissionsPage(vm)
                            SettingsRoute.EDIT_DOCKS -> Unit
                            SettingsRoute.EXTRAS -> ExtrasPage(vm)
                            SettingsRoute.CHATS -> ChatsSettingsPage(vm)
                            SettingsRoute.SOCIAL_BROWSER -> SocialBrowserPage(vm)
                            SettingsRoute.SOCIAL_BROWSER_ABSENT -> SocialBrowserAbsentPage(vm)
                            SettingsRoute.SHARE_APK -> ShareApkPage(vm)
                            SettingsRoute.ABOUT -> AboutPage(
                                onShowTour = {
                                    vm.openTour()
                                    vm.closeSettings()
                                },
                            )
                            SettingsRoute.MULTI -> MultiWidgetSettingsPage(vm)
                            SettingsRoute.ACTION_BOX_COMMANDS,
                            SettingsRoute.ACTION_BOX_COMMAND_EDIT,
                            SettingsRoute.GLANCE -> Unit
                        }
                    }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun DialogButton(
    label: String,
    primary: Boolean,
    onClick: () -> Unit,
    theme: com.madlauncher.ui.theme.MadThemeSpec,
) {
    Text(
        label,
        color = if (primary) theme.colors.bg else theme.colors.fg,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(lookCorner())
            .background(if (primary) theme.colors.primary else theme.colors.secondary)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
    )
}

private data class SettingsHit(val title: String, val subtitle: String, val route: SettingsRoute)

@Composable
private fun settingsSearchHits(): List<SettingsHit> {
    val hits = listOf(
    SettingsHit(stringResource(R.string.settings_route_themes), stringResource(R.string.settings_hub_themes_subtitle), SettingsRoute.THEMES),
    SettingsHit(stringResource(R.string.theme_presets_title), stringResource(R.string.theme_menu_themes_sub), SettingsRoute.THEME_PRESETS),
    SettingsHit(stringResource(R.string.mad_look_title), stringResource(R.string.theme_menu_style_sub), SettingsRoute.THEME_STYLE),
    SettingsHit(stringResource(R.string.theme_menu_action_box), stringResource(R.string.theme_menu_action_box_sub), SettingsRoute.THEME_ACTION_BOX),
    SettingsHit(stringResource(R.string.theme_menu_colors), stringResource(R.string.theme_menu_colors_sub), SettingsRoute.THEME_COLORS),
    SettingsHit(stringResource(R.string.theme_menu_transparency), stringResource(R.string.theme_menu_transparency_sub), SettingsRoute.THEME_TRANSPARENCY),
    SettingsHit(stringResource(R.string.theme_menu_motion), stringResource(R.string.theme_menu_motion_sub), SettingsRoute.THEME_MOTION),
    SettingsHit(stringResource(R.string.theme_menu_home), stringResource(R.string.theme_menu_home_sub), SettingsRoute.THEME_HOME),
    SettingsHit(stringResource(R.string.settings_app_drawer), stringResource(R.string.theme_menu_drawer_sub), SettingsRoute.THEME_DRAWER),
    SettingsHit(stringResource(R.string.settings_route_icons), stringResource(R.string.settings_hub_icons_subtitle), SettingsRoute.ICONS),
    SettingsHit(stringResource(R.string.settings_route_fonts), stringResource(R.string.settings_hub_fonts_subtitle), SettingsRoute.FONTS),
    SettingsHit(
        stringResource(R.string.settings_route_gestures),
        stringResource(R.string.settings_hub_gestures_subtitle) + " · " +
            stringResource(R.string.gesture_swipe_up) + " · " +
            stringResource(R.string.gesture_double_tap) + " · " +
            stringResource(R.string.gesture_pinch_in),
        SettingsRoute.GESTURES,
    ),
    SettingsHit(stringResource(R.string.settings_route_nav_shortcuts), stringResource(R.string.settings_hub_nav_subtitle), SettingsRoute.NAV_SHORTCUTS),
    SettingsHit(stringResource(R.string.settings_route_glance), stringResource(R.string.settings_hub_glance_subtitle), SettingsRoute.GLANCE),
    SettingsHit(stringResource(R.string.settings_route_multi), stringResource(R.string.settings_hub_multi_subtitle), SettingsRoute.MULTI),
    SettingsHit(stringResource(R.string.settings_route_edit_docks), stringResource(R.string.settings_hub_docks_subtitle), SettingsRoute.EDIT_DOCKS),
    SettingsHit(stringResource(R.string.action_box_commands_title), stringResource(R.string.action_box_commands_hub_sub), SettingsRoute.ACTION_BOX_COMMANDS),
    SettingsHit(stringResource(R.string.settings_route_social_browser), stringResource(R.string.settings_social_browser_intro), SettingsRoute.SOCIAL_BROWSER),
    SettingsHit(stringResource(R.string.settings_route_chats), stringResource(R.string.chats_intro), SettingsRoute.CHATS),
    SettingsHit(stringResource(R.string.settings_route_permissions), stringResource(R.string.settings_hub_permissions_subtitle), SettingsRoute.PERMISSIONS),
    SettingsHit(stringResource(R.string.settings_route_extras), stringResource(R.string.extras_hub_subtitle), SettingsRoute.EXTRAS),
    SettingsHit(stringResource(R.string.settings_route_share_apk), stringResource(R.string.settings_hub_share_apk_subtitle), SettingsRoute.SHARE_APK),
    SettingsHit(stringResource(R.string.settings_route_about), stringResource(R.string.about_hub_sub), SettingsRoute.ABOUT),
    )
    val indexed = hits.map { it.route }.toSet()
    check(indexed == SettingsIndex.routes) {
        "Search settings is missing ${SettingsIndex.routes - indexed}"
    }
    return hits
}

@Composable
private fun SettingsSearchField(value: String, onChange: (String) -> Unit) {
    val theme = LocalMadTheme.current
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = TextStyle(color = theme.colors.fg, fontSize = 16.sp),
        cursorBrush = SolidColor(theme.colors.primary),
        modifier = Modifier
            .fillMaxWidth()
            .clip(lookCorner())
            .background(theme.colors.secondary)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) {
                    Text(stringResource(R.string.settings_search), color = theme.colors.muted, fontSize = 16.sp)
                }
                inner()
            }
        },
    )
}

@Composable
private fun SettingsSearchResults(vm: LauncherViewModel, query: String) {
    val context = LocalContext.current
    val muted = LocalMadTheme.current.colors.muted
    val advanced = vm.appearanceSettings.showAdvanced
    val independent = vm.independentActionBox
    val multi = vm.multiOnHome()
    val pageHits = settingsSearchHits().filter { hit ->
        (!independent || hit.route in INDEPENDENT_SEARCH_ROUTES) &&
            settingsQueryMatches(
                hit.title,
                hit.subtitle + " " + settingsPagePathText(context, hit.route),
                SettingsIndex.keywords(hit.route),
                query,
            )
    }
    val settingHits = remember(query, advanced, independent, multi) {
        SettingsIndex.settings
            .filter { id ->
                (!advanced && id.advancedOnly).not() &&
                    (multi || id.route != SettingsRoute.MULTI) &&
                    (!independent || id.availableInActionBoxOnly())
            }
            .map { id ->
                SettingHit(
                    id = id,
                    title = context.getString(id.title),
                    path = id.pathRes().joinToString(" > ") { context.getString(it) },
                    summary = id.summary?.let { context.getString(it) }.orEmpty(),
                )
            }
            .filter { hit -> settingsQueryMatches(hit.title, hit.summary + " " + hit.path, hit.id.keywords, query) }
            .sortedBy { hit -> if (hit.title.contains(query.trim(), ignoreCase = true)) 0 else 1 }
    }
    if (pageHits.isEmpty() && settingHits.isEmpty()) {
        Text(stringResource(R.string.settings_search_empty), color = muted, fontSize = 14.sp)
        return
    }
    pageHits.forEach { hit ->
        HubRow(hit.title, hit.subtitle) {
            if (hit.route == SettingsRoute.ABOUT) vm.openAbout(SettingsRoute.HUB)
            else vm.openSettingsFrom(hit.route, SettingsRoute.HUB)
        }
    }
    settingHits.forEach { hit ->
        HubRow(hit.title, if (hit.summary.isBlank()) hit.path else hit.path + "\n" + hit.summary) {
            SettingsFocus.request(hit.id)
            vm.openSettingsFrom(hit.id.route, SettingsRoute.HUB)
        }
    }
}

private data class SettingHit(val id: SettingId, val title: String, val path: String, val summary: String)

/** Pages that exist in the Action Box settings app. */
private val INDEPENDENT_SEARCH_ROUTES = setOf(
    SettingsRoute.ACTION_BOX_COMMANDS,
    SettingsRoute.PERMISSIONS,
    SettingsRoute.EXTRAS,
    SettingsRoute.ABOUT,
)

private fun SettingId.availableInActionBoxOnly(): Boolean =
    (route == SettingsRoute.ACTION_BOX_COMMANDS || route == SettingsRoute.EXTRAS) &&
        this != SettingId.MAD_RECENTS && this != SettingId.RUN_SETUP

private fun settingsPagePathText(context: android.content.Context, route: SettingsRoute): String =
    settingsPagePathRes(route).joinToString(" > ") { context.getString(it) }


@Composable
private fun SettingsHub(vm: LauncherViewModel) {
    var query by remember { mutableStateOf("") }
    SettingsSearchField(query) { query = it }
    if (query.isNotBlank()) {
        SettingsSearchResults(vm, query)
        return
    }
    if (vm.independentActionBox) {
        HubRow(
            stringResource(R.string.action_box_commands_title),
            stringResource(R.string.action_box_commands_hub_sub),
        ) { vm.openSettingsRoute(SettingsRoute.ACTION_BOX_COMMANDS) }
        HubRow(stringResource(R.string.settings_route_permissions), stringResource(R.string.settings_hub_permissions_subtitle)) {
            vm.openSettingsRoute(SettingsRoute.PERMISSIONS)
        }
        HubRow(stringResource(R.string.settings_route_extras), stringResource(R.string.extras_hub_subtitle)) {
            vm.openSettingsRoute(SettingsRoute.EXTRAS)
        }
        HubRow(stringResource(R.string.settings_route_about), stringResource(R.string.about_actionbox_sub)) {
            vm.openAbout(SettingsRoute.HUB)
        }
        return
    }
    SectionLabel(stringResource(R.string.settings_hub_section_look))
    HubRow(stringResource(R.string.settings_route_themes), stringResource(R.string.settings_hub_themes_subtitle)) {
        vm.openSettingsRoute(SettingsRoute.THEMES)
    }
    SectionLabel(stringResource(R.string.settings_hub_section_home))
    HubRow(stringResource(R.string.theme_menu_home), stringResource(R.string.theme_menu_home_sub)) {
        vm.openSettingsFrom(SettingsRoute.THEME_HOME, SettingsRoute.HUB)
    }
    HubRow(stringResource(R.string.settings_app_drawer), stringResource(R.string.theme_menu_drawer_sub)) {
        vm.openSettingsFrom(SettingsRoute.THEME_DRAWER, SettingsRoute.HUB)
    }
    HubRow(stringResource(R.string.settings_route_edit_docks), stringResource(R.string.settings_hub_docks_subtitle)) {
        vm.openSettingsRoute(SettingsRoute.EDIT_DOCKS)
    }
    HubRow(stringResource(R.string.settings_route_gestures), stringResource(R.string.settings_hub_gestures_subtitle)) {
        vm.openSettingsRoute(SettingsRoute.GESTURES)
    }
    HubRow(
        stringResource(R.string.settings_route_nav_shortcuts),
        if (com.madlauncher.platform.MadOsRuntime.isMadOs(LocalContext.current))
            stringResource(R.string.settings_hub_nav_subtitle)
        else
            stringResource(R.string.settings_nav_a11y_remark),
    ) {
        vm.openSettingsRoute(SettingsRoute.NAV_SHORTCUTS)
    }
    SectionLabel(stringResource(R.string.settings_hub_section_widgets))
    HubRow(stringResource(R.string.settings_route_glance), stringResource(R.string.settings_hub_glance_subtitle)) {
        vm.openSettingsRoute(SettingsRoute.GLANCE)
    }
    if (vm.multiOnHome()) {
        HubRow(stringResource(R.string.settings_route_multi), stringResource(R.string.settings_hub_multi_subtitle)) {
            vm.openSettingsRoute(SettingsRoute.MULTI)
        }
    }
    SectionLabel(stringResource(R.string.settings_hub_section_search))
    HubRow(
        stringResource(R.string.action_box_commands_title),
        stringResource(R.string.action_box_commands_hub_sub),
    ) { vm.openSettingsRoute(SettingsRoute.ACTION_BOX_COMMANDS) }
    SectionLabel(stringResource(R.string.settings_hub_section_phone))
    HubRow(stringResource(R.string.settings_route_permissions), stringResource(R.string.settings_hub_permissions_subtitle)) {
        vm.openSettingsRoute(SettingsRoute.PERMISSIONS)
    }
    HubRow(stringResource(R.string.settings_route_extras), stringResource(R.string.extras_hub_subtitle)) {
        vm.openSettingsRoute(SettingsRoute.EXTRAS)
    }
    HubRow(stringResource(R.string.settings_route_about), stringResource(R.string.about_hub_sub)) {
        vm.openAbout(SettingsRoute.HUB)
    }
}

@Composable
private fun ThemesPage(vm: LauncherViewModel) {
    ActiveLookBanner(vm)
    SectionLabel(stringResource(R.string.theme_section_look))
    HubRow(stringResource(R.string.mad_look_title), stringResource(R.string.theme_menu_style_sub)) {
        vm.openSettingsRoute(SettingsRoute.THEME_STYLE)
    }
    HubRow(stringResource(R.string.theme_presets_title), stringResource(R.string.theme_menu_themes_sub)) {
        vm.openSettingsRoute(SettingsRoute.THEME_PRESETS)
    }
    HubRow(stringResource(R.string.theme_menu_colors), stringResource(R.string.theme_menu_colors_sub)) {
        vm.openSettingsRoute(SettingsRoute.THEME_COLORS)
    }
    HubRow(stringResource(R.string.settings_route_icons), stringResource(R.string.settings_hub_icons_subtitle)) {
        vm.openSettingsRoute(SettingsRoute.ICONS)
    }
    HubRow(stringResource(R.string.settings_route_fonts), stringResource(R.string.settings_hub_fonts_subtitle)) {
        vm.openSettingsRoute(SettingsRoute.FONTS)
    }
    SectionLabel(stringResource(R.string.theme_section_screens))
    HubRow(stringResource(R.string.theme_menu_home), stringResource(R.string.theme_menu_home_sub)) {
        vm.openSettingsRoute(SettingsRoute.THEME_HOME)
    }
    HubRow(stringResource(R.string.settings_app_drawer), stringResource(R.string.theme_menu_drawer_sub)) {
        vm.openSettingsRoute(SettingsRoute.THEME_DRAWER)
    }
    HubRow(stringResource(R.string.theme_menu_transparency), stringResource(R.string.theme_menu_transparency_sub)) {
        vm.openSettingsRoute(SettingsRoute.THEME_TRANSPARENCY)
    }
    HubRow(stringResource(R.string.theme_menu_motion), stringResource(R.string.theme_menu_motion_sub)) {
        vm.openSettingsRoute(SettingsRoute.THEME_MOTION)
    }
    SectionLabel(stringResource(R.string.theme_section_search))
    HubRow(stringResource(R.string.theme_menu_action_box), stringResource(R.string.theme_menu_action_box_sub)) {
        vm.openSettingsRoute(SettingsRoute.THEME_ACTION_BOX)
    }
}

@Composable
private fun ActiveLookBanner(vm: LauncherViewModel) {
    val s = vm.appearanceDraft
    val theme = LocalMadTheme.current
    val look = if (s.madLookChosen) s.madLook else null
    val title = if (look == null) {
        stringResource(R.string.theme_look_custom)
    } else {
        stringResource(look.titleRes())
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(lookCorner())
            .background(theme.colors.secondary)
            .clickable { vm.openSettingsRoute(SettingsRoute.THEME_STYLE) }
            .padding(12.dp),
    ) {
        Text(stringResource(R.string.theme_look_now), color = theme.colors.muted, fontSize = 12.sp)
        Text(title, color = theme.colors.fg, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        if (look != null) {
            Image(
                bitmap = look.previewBitmap(),
                contentDescription = title,
                contentScale = ContentScale.FillWidth,
                filterQuality = if (look.hardPixels()) FilterQuality.None else FilterQuality.Low,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .fillMaxWidth()
                    .height(88.dp)
                    .clip(lookCorner()),
            )
        }
    }
}

@Composable
private fun PaletteSourceCard(
    label: String,
    colors: MadColors,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalMadTheme.current
    Column(
        modifier = modifier
            .clip(lookCorner())
            .background(if (selected) theme.colors.primary.copy(alpha = 0.22f) else theme.colors.secondary)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) theme.colors.primary else theme.colors.border,
                shape = lookCorner(),
            )
            .clickable(onClick = onClick)
            .padding(10.dp),
    ) {
        Text(
            label,
            color = theme.colors.fg,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 13.sp,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(top = 8.dp),
        ) {
            listOf(colors.bg, colors.primary, colors.fg).forEach { swatch ->
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(swatch)
                        .border(1.dp, theme.colors.border, CircleShape),
                )
            }
        }
    }
}

@Composable
private fun HomeGridPreview(cells: Int, color: Color) {
    val n = cells.coerceIn(4, 6)
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
    ) {
        repeat(n) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(n) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(color.copy(alpha = 0.85f)),
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeActionBoxPage(vm: LauncherViewModel) {
    val s = vm.appearanceDraft
    val theme = LocalMadTheme.current
    Text(
        stringResource(R.string.theme_action_box_hint),
        color = theme.colors.muted,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        modifier = Modifier.padding(bottom = 4.dp),
    )
    ActionBoxPillPreview(vm)
    ToggleRow(SettingId.ACTION_BOX_LIGHT, s.actionBoxLight) {
        vm.patchAppearanceDraft { it.copy(actionBoxLight = !it.actionBoxLight) }
    }
    MadLookChoices(
        selected = s.actionBoxStyle(),
        onSelect = { look ->
            vm.patchAppearanceDraft { it.copy(actionBoxLook = look, actionBoxLookChosen = true) }
        },
        fg = theme.colors.fg,
        muted = theme.colors.muted,
        card = theme.colors.secondary,
        line = theme.colors.border,
        blue = theme.colors.primary,
        onBlue = theme.colors.bg,
    )
    HubRow(
        stringResource(R.string.theme_action_box_pill),
        stringResource(R.string.theme_action_box_pill_sub),
    ) {
        vm.openSettingsFrom(SettingsRoute.ACTION_BOX_COMMANDS, SettingsRoute.THEME_ACTION_BOX)
    }
}

@Composable
private fun ThemePresetsPage(vm: LauncherViewModel) {
    val s = vm.appearanceDraft
    val theme = LocalMadTheme.current
    val yours = s.appliedThemeId == AppearanceSettings.USER_THEME_ID
    Text(
        stringResource(R.string.theme_presets_hint),
        color = theme.colors.muted,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        modifier = Modifier.padding(bottom = 4.dp),
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(lookCorner())
            .background(if (yours) theme.colors.primary.copy(alpha = 0.22f) else theme.colors.secondary)
            .border(
                width = if (yours) 2.dp else 1.dp,
                color = if (yours) theme.colors.primary else theme.colors.border,
                shape = lookCorner(),
            )
            .clickable { vm.restoreUserTheme() }
            .padding(14.dp),
    ) {
        Text(
            stringResource(R.string.theme_yours),
            color = theme.colors.fg,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
        )
        Text(
            stringResource(if (s.userThemeJson.isBlank()) R.string.theme_yours_empty else R.string.theme_yours_sub),
            color = theme.colors.muted,
            fontSize = 12.sp,
        )
    }
    Text(
        stringResource(R.string.theme_yours_save),
        color = theme.colors.fg,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .clip(lookCorner())
            .background(theme.colors.secondary)
            .clickable { vm.saveUserTheme() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
    )
    val picked = runCatching { MadLookId.valueOf(s.appliedThemeId) }.getOrNull()
    MadLookChoices(
        selected = picked,
        onSelect = { vm.applyFullTheme(it) },
        fg = theme.colors.fg,
        muted = theme.colors.muted,
        card = theme.colors.secondary,
        line = theme.colors.border,
        blue = theme.colors.blue,
        onBlue = theme.colors.bg,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeStylePage(vm: LauncherViewModel) {
    val s = vm.appearanceDraft
    val theme = LocalMadTheme.current
    Text(
        stringResource(R.string.mad_look_hint),
        color = theme.colors.muted,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        modifier = Modifier.padding(bottom = 4.dp),
    )
    MadLookChoices(
        selected = if (s.madLookChosen) s.madLook else null,
        onSelect = { vm.applyMadLook(it) },
        fg = theme.colors.fg,
        muted = theme.colors.muted,
        card = theme.colors.secondary,
        line = theme.colors.border,
        blue = theme.colors.blue,
        onBlue = theme.colors.bg,
    )
    val chrome = s.lookChrome(theme.colors)
    SettingTarget(SettingId.MENU_SHAPE) {
        SectionLabel(stringResource(R.string.theme_mix_menu))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            menuShapeChoices().forEach { (id, label) ->
                val on = s.activeMenuShape() == id
                val shape = s.copy(menuShape = id, madLookChosen = true).menuOutline(18.dp)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(lookCorner())
                        .background(if (on) theme.colors.primary.copy(alpha = 0.28f) else theme.colors.secondary)
                        .clickable { vm.patchAppearanceDraft { it.copy(menuShape = id) } }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 54.dp, height = 28.dp)
                            .clip(shape)
                            .background(theme.colors.card)
                            .border(1.5.dp, if (on) theme.colors.primary else theme.colors.fg, shape),
                    )
                    Text(label, color = theme.colors.fg, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
    SettingTarget(SettingId.WIDGET_SHAPE) {
        SurfaceShapeRow(stringResource(R.string.theme_style_widgets), s, s.widgetShape) { id ->
            vm.patchAppearanceDraft { it.copy(widgetShape = id) }
        }
    }
    SectionLabel(stringResource(R.string.theme_mix_heading))
    Text(
        stringResource(R.string.theme_mix_hint),
        color = theme.colors.muted,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    )
    RangeSlider(SettingId.LOOK_WINDOW_CORNERS, if (s.lookRadius >= 0f) s.lookRadius else chrome.radius.value, 0f, 36f, onFinished = { vm.commitAppearanceDraft() }) { v ->
        vm.patchAppearanceDraft(live = true) { it.copy(lookRadius = v) }
    }
    RangeSlider(SettingId.LOOK_ROW_CORNERS, if (s.lookRowRadius >= 0f) s.lookRowRadius else chrome.rowRadius.value, 0f, 28f, onFinished = { vm.commitAppearanceDraft() }) { v ->
        vm.patchAppearanceDraft(live = true) { it.copy(lookRowRadius = v) }
    }
    RangeSlider(SettingId.LOOK_FILL, if (s.lookFill >= 0f) s.lookFill else chrome.fill.alpha, 0.15f, 1f, onFinished = { vm.commitAppearanceDraft() }) { v ->
        vm.patchAppearanceDraft(live = true) { it.copy(lookFill = v) }
    }
    RangeSlider(SettingId.LOOK_SHADOW, if (s.lookShadow >= 0f) s.lookShadow else chrome.shadow.value, 0f, 24f, onFinished = { vm.commitAppearanceDraft() }) { v ->
        vm.patchAppearanceDraft(live = true) { it.copy(lookShadow = v) }
    }
    SettingTarget(SettingId.LOOK_BORDER) {
        SectionLabel(stringResource(R.string.theme_mix_border))
        val borders = LookBorderId.entries
        SegmentedRow(
            borders.map { borderName(it) },
            borders.indexOf(s.lookBorder).coerceAtLeast(0),
        ) { idx ->
            vm.patchAppearanceDraft { it.copy(lookBorder = borders[idx]) }
        }
    }
    SettingTarget(SettingId.LOOK_RESET) {
        Text(
            stringResource(R.string.theme_mix_reset),
            color = theme.colors.primary,
            fontSize = 13.sp,
            modifier = Modifier
                .clickable {
                    vm.patchAppearanceDraft {
                        it.copy(
                            lookRadius = -1f,
                            lookRowRadius = -1f,
                            lookFill = -1f,
                            lookShadow = -1f,
                            lookBorder = LookBorderId.PRESET,
                            menuShape = MenuShapeId.STYLE,
                            widgetShape = MenuShapeId.STYLE,
                            pageShape = MenuShapeId.STYLE,
                            drawerShape = MenuShapeId.STYLE,
                        )
                    }
                }
                .padding(top = 8.dp),
        )
    }
}

private fun Color.toStoredArgb(): Long = toArgb().toLong() and 0xFFFFFFFFL

private data class LauncherInk(
    val keys: List<String>,
    val title: Int,
    val subtitle: Int,
    val swatch: (MadColors) -> Color,
)

private val launcherInks = listOf(
    LauncherInk(listOf("bg"), R.string.color_bg, R.string.color_bg_sub) { it.bg },
    LauncherInk(listOf("fg"), R.string.color_text, R.string.color_text_sub) { it.fg },
    LauncherInk(listOf("primary", "accent"), R.string.color_buttons, R.string.color_buttons_sub) { it.primary },
    LauncherInk(listOf("card"), R.string.color_cards, R.string.color_cards_sub) { it.card },
    LauncherInk(listOf("muted"), R.string.color_muted, R.string.color_muted_sub) { it.muted },
    LauncherInk(listOf("border"), R.string.color_lines, R.string.color_lines_sub) { it.border },
    LauncherInk(listOf("secondary"), R.string.color_surfaces, R.string.color_surfaces_sub) { it.secondary },
    LauncherInk(listOf("blue"), R.string.color_blue, R.string.color_blue_sub) { it.blue },
    LauncherInk(listOf("green"), R.string.color_green, R.string.color_green_sub) { it.green },
    LauncherInk(listOf("yellow"), R.string.color_yellow, R.string.color_yellow_sub) { it.yellow },
    LauncherInk(listOf("orange"), R.string.color_orange, R.string.color_orange_sub) { it.orange },
    LauncherInk(listOf("red"), R.string.color_red, R.string.color_red_sub) { it.red },
    LauncherInk(listOf("purple"), R.string.color_purple, R.string.color_purple_sub) { it.purple },
)

@Composable
private fun LauncherColorRows(vm: LauncherViewModel, source: MadColors) {
    val glance = vm.glanceSettings
    SectionLabel(stringResource(R.string.color_section_launcher))
    launcherInks.forEach { ink ->
        AccentColorPicker(
            selectedArgb = ink.swatch(source).toStoredArgb(),
            onPick = { argb ->
                vm.patchAppearanceDraft(live = true) { settings ->
                    settings.copy(launcherColors = settings.launcherColors + ink.keys.associateWith { argb })
                }
            },
            onPickFinished = { vm.commitAppearanceDraft() },
            title = stringResource(ink.title),
            subtitle = stringResource(ink.subtitle),
        )
    }
    val weather = glance.colors[GlanceElements.WEATHER]?.let { Color(it.toInt()) } ?: source.primary
    AccentColorPicker(
        selectedArgb = weather.toStoredArgb(),
        onPick = { argb -> vm.patchGlance { it.copy(colors = it.colors + (GlanceElements.WEATHER to argb)) } },
        title = stringResource(R.string.glance_element_weather),
        subtitle = stringResource(R.string.glance_color_weather),
    )
}

/** System or Wallpaper still owns every row. An edit, or a color that is not from that source, is yours. */
private fun AppearanceSettings.colorsFollow(source: MadColors, glance: GlanceSettings): Boolean {
    if (colorsAreYours) return false
    if (actionBoxPillArgb != source.primary.toStoredArgb()) return false
    if (actionBoxPillBorderArgb != source.primary.toStoredArgb()) return false
    if (actionBoxTextArgb != source.fg.toStoredArgb()) return false
    if (launcherColors.isNotEmpty()) return false
    if (glance.colors.isNotEmpty()) return false
    if (glance.background && glance.backgroundArgb != source.card.toStoredArgb()) return false
    return true
}

@Composable
private fun ThemeColorsPage(vm: LauncherViewModel) {
    val s = vm.appearanceDraft
    val theme = LocalMadTheme.current
    SectionLabel(stringResource(R.string.settings_section_palette))
    val context = LocalContext.current
    val night = (context.resources.configuration.uiMode and
        android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
        android.content.res.Configuration.UI_MODE_NIGHT_YES
    val base = sourceColors(context, night, s.palette, vm.wallpaperPalette)
    val followsSource = s.colorsFollow(base, vm.glanceSettings)
    val selectedSource = when {
        !followsSource -> ColorSource.YOURS
        s.palette == PaletteId.WALLPAPER -> ColorSource.WALLPAPER
        s.palette == PaletteId.MONO -> ColorSource.BW
        else -> ColorSource.SYSTEM
    }
    val edited = base.applyLauncherColors(s.launcherColors)
    val sources = listOf(
        ColorSource.SYSTEM to stringResource(R.string.settings_palette_system) to sourceColors(context, night, PaletteId.MATERIAL, vm.wallpaperPalette),
        ColorSource.WALLPAPER to stringResource(R.string.settings_palette_wallpaper) to sourceColors(context, night, PaletteId.WALLPAPER, vm.wallpaperPalette),
        ColorSource.BW to stringResource(R.string.settings_palette_bw) to sourceColors(context, night, PaletteId.MONO, vm.wallpaperPalette),
        ColorSource.YOURS to stringResource(R.string.settings_palette_yours) to edited,
    )
    SettingTarget(SettingId.COLOR_SOURCE) {
        sources.chunked(2).forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            ) {
                row.forEach { (labeled, colors) ->
                    val (id, label) = labeled
                    PaletteSourceCard(
                        label = label,
                        colors = colors,
                        selected = selectedSource == id,
                        onClick = { vm.applyColorSource(id) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        Text(
            stringResource(R.string.settings_palette_hint),
            color = LocalMadTheme.current.colors.muted,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
        )
        if (s.palette == PaletteId.WALLPAPER && vm.wallpaperPalette == null) {
            Text(stringResource(R.string.settings_no_wallpaper_colors), color = LocalMadTheme.current.colors.muted, fontSize = 11.sp)
        }
    }
    SettingTarget(SettingId.COLOR_LAUNCHER) {
        LauncherColorRows(vm, base.applyLauncherColors(s.launcherColors))
    }
    SectionLabel(stringResource(R.string.action_box_pill_colors))
    SettingTarget(SettingId.PILL_COLOR) {
        AccentColorPicker(
            selectedArgb = s.actionBoxPillArgb,
            onPick = { argb -> vm.patchAppearanceDraft(live = true) { it.copy(actionBoxPillArgb = argb) } },
            onPickFinished = { vm.commitAppearanceDraft() },
            title = stringResource(R.string.action_box_pill_color),
            subtitle = stringResource(R.string.action_box_pill_color_sub),
        )
    }
    SettingTarget(SettingId.PILL_BORDER) {
        AccentColorPicker(
            selectedArgb = s.actionBoxPillBorderArgb,
            onPick = { argb -> vm.patchAppearanceDraft(live = true) { it.copy(actionBoxPillBorderArgb = argb) } },
            onPickFinished = { vm.commitAppearanceDraft() },
            title = stringResource(R.string.action_box_pill_border),
            subtitle = stringResource(R.string.action_box_pill_border_sub),
        )
    }
    SettingTarget(SettingId.PILL_TEXT_COLOR) {
        AccentColorPicker(
            selectedArgb = s.actionBoxTextArgb,
            onPick = { argb -> vm.patchAppearanceDraft(live = true) { it.copy(actionBoxTextArgb = argb) } },
            onPickFinished = { vm.commitAppearanceDraft() },
            title = stringResource(R.string.action_box_text_color),
            subtitle = stringResource(R.string.action_box_text_color_sub),
        )
    }
    val glance = vm.glanceSettings
    val ink = theme.colors
    SectionLabel(stringResource(R.string.settings_route_glance))
    SettingTarget(SettingId.GLANCE_COLORS) {
        glance.order.forEach { id ->
            val fallback = glanceElementFallback(id, ink.fg, ink.primary, ink.muted)
            AccentColorPicker(
                selectedArgb = glance.colors[id] ?: fallback.toStoredArgb(),
                onPick = { argb -> vm.patchGlance { it.copy(colors = it.colors + (id to argb)) } },
                title = glanceElementColorTitle(id),
                subtitle = glanceElementColorCaption(id),
            )
        }
    }
    SettingTarget(SettingId.GLANCE_BACKGROUND) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.glance_background), color = ink.fg, fontSize = 15.sp)
                Text(stringResource(R.string.glance_background_sub), color = ink.muted, fontSize = 12.sp)
            }
            MadSwitch(
                checked = glance.background,
                onCheckedChange = { on -> vm.patchGlance { it.copy(background = on) } },
            )
        }
        if (glance.background) {
            AccentColorPicker(
                selectedArgb = glance.backgroundArgb,
                onPick = { argb -> vm.patchGlance { it.copy(backgroundArgb = argb) } },
                title = stringResource(R.string.glance_background),
                subtitle = stringResource(R.string.glance_background_sub),
            )
        }
    }
    val multiItems = vm.homePages.flatMap { it.items }.filter { it.widget == "multi" }
    multiItems.forEach { item ->
        val board = vm.multiBoardFor(item.id)
        SettingTarget(SettingId.MULTI_BACKGROUND) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.glance_page_glance), color = ink.fg, fontSize = 15.sp)
                    Text(stringResource(R.string.glance_background_sub), color = ink.muted, fontSize = 12.sp)
                }
                MadSwitch(
                    checked = board.background,
                    onCheckedChange = { on -> vm.patchMulti(item.id) { it.copy(background = on) } },
                )
            }
            if (board.background) {
                AccentColorPicker(
                    selectedArgb = board.backgroundArgb,
                    onPick = { argb -> vm.patchMulti(item.id) { it.copy(backgroundArgb = argb) } },
                    title = stringResource(R.string.glance_background),
                    subtitle = stringResource(R.string.glance_background_sub),
                )
            }
        }
    }
}

@Composable
private fun ThemeTransparencyPage(vm: LauncherViewModel) {
    val s = vm.appearanceDraft
    SectionLabel(stringResource(R.string.settings_section_transparency))
    ToggleRow(SettingId.BLUR_SEARCH, s.blurEnabled) {
        vm.patchAppearanceDraft { it.copy(blurEnabled = !it.blurEnabled) }
    }
    AlphaSlider(SettingId.ALPHA_WINDOWS, s.windowAlpha, onFinished = { vm.commitAppearanceDraft() }) { v -> vm.patchAppearanceDraft(live = true) { it.copy(windowAlpha = v) } }
    AlphaSlider(SettingId.ALPHA_DRAWER, s.drawerAlpha, onFinished = { vm.commitAppearanceDraft() }) { v -> vm.patchAppearanceDraft(live = true) { it.copy(drawerAlpha = v) } }
    AlphaSlider(SettingId.ALPHA_DOCK, s.dockAlpha, onFinished = { vm.commitAppearanceDraft() }) { v -> vm.patchAppearanceDraft(live = true) { it.copy(dockAlpha = v) } }
    AlphaSlider(SettingId.ALPHA_WIDGETS, s.widgetAlpha, onFinished = { vm.commitAppearanceDraft() }) { v -> vm.patchAppearanceDraft(live = true) { it.copy(widgetAlpha = v) } }
    AlphaSlider(SettingId.ALPHA_NEWS, s.newsAlpha, onFinished = { vm.commitAppearanceDraft() }) { v -> vm.patchAppearanceDraft(live = true) { it.copy(newsAlpha = v) } }
}

@Composable
private fun ThemeMotionPage(vm: LauncherViewModel) {
    val s = vm.appearanceDraft
    SectionLabel(stringResource(R.string.settings_section_page_switching))
    SettingTarget(SettingId.PAGE_EFFECT) {
        LabeledOptionGrid(
            options = PageEffectId.entries.map { it to pageEffectName(it) },
            selected = s.pageEffect,
            onPick = vm::setPageEffect,
        )
        Text(
            stringResource(R.string.theme_motion_hint),
            color = LocalMadTheme.current.colors.muted,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
        )
    }
    ToggleRow(
        SettingId.INFINITE_PAGES,
        s.infiniteHomePages,
    ) { vm.setInfiniteHomePages(!s.infiniteHomePages) }
    Text(
        stringResource(R.string.settings_infinite_home_pages_hint),
        color = LocalMadTheme.current.colors.muted,
        fontSize = 11.sp,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

@Composable
private fun ThemeHomePage(vm: LauncherViewModel) {
    val s = vm.appearanceDraft
    val theme = LocalMadTheme.current
    SettingTarget(SettingId.HOME_STYLE) {
        SectionLabel(stringResource(R.string.home_style_title))
        Text(
            stringResource(R.string.home_style_settings_hint),
            color = theme.colors.muted,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        HomeStyleChoices(
            selected = if (s.homeStyleChosen) s.homeStyle else null,
            onSelect = { vm.applyHomeStyle(it) },
            fg = theme.colors.fg,
            muted = theme.colors.muted,
            card = theme.colors.secondary,
            line = theme.colors.border,
            blue = theme.colors.blue,
            onBlue = theme.colors.bg,
        )
    }
    SectionLabel(stringResource(R.string.settings_section_page_grid))
    val gridSizes = HomeLayout.PAGE_GRID_SIZES
    val grid = s.homeGridSize.let { HomeLayout.normalizeGridSize(it) }
    SettingTarget(SettingId.PAGE_GRID) {
        SegmentedRow(gridSizes.map { "${it}×$it" }, gridSizes.indexOf(grid)) { idx ->
            vm.setDefaultHomeGridSize(gridSizes[idx])
        }
        HomeGridPreview(grid, theme.colors.primary)
        Text(
            stringResource(R.string.settings_page_grid_hint),
            color = LocalMadTheme.current.colors.muted,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .clip(lookCorner())
            .background(theme.colors.secondary.copy(alpha = s.widgetAlpha))
            .padding(12.dp),
    ) {
        Text(vm.clock.ifBlank { "12:00" }, color = theme.colors.fg, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text(vm.date, color = theme.colors.primary, fontSize = 12.sp, modifier = Modifier.align(Alignment.BottomStart))
    }
    ToggleRow(
        SettingId.LANDSCAPE_ROTATE,
        s.landscapeRotateContents,
    ) {
        vm.patchAppearanceDraft { it.copy(landscapeRotateContents = !it.landscapeRotateContents) }
    }
    Text(
        stringResource(R.string.settings_landscape_rotate_hint),
        color = LocalMadTheme.current.colors.muted,
        fontSize = 11.sp,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SurfaceShapeRow(
    label: String,
    settings: com.madlauncher.data.AppearanceSettings,
    selected: MenuShapeId,
    onPick: (MenuShapeId) -> Unit,
) {
    val theme = LocalMadTheme.current
    val shown = if (selected == MenuShapeId.STYLE) settings.activeMenuShape() else selected
    Text(label, color = theme.colors.fg, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        menuShapeChoices().forEach { (id, name) ->
            val on = shown == id
            val shape = settings.copy(menuShape = id, madLookChosen = true).menuOutline(18.dp)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(lookCorner())
                    .background(if (on) theme.colors.primary.copy(alpha = 0.28f) else theme.colors.secondary)
                    .clickable { onPick(if (on && selected != MenuShapeId.STYLE) MenuShapeId.STYLE else id) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 54.dp, height = 28.dp)
                        .clip(shape)
                        .background(theme.colors.card)
                        .border(1.5.dp, if (on) theme.colors.primary else theme.colors.fg, shape),
                )
                Text(name, color = theme.colors.fg, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
private fun IconShapeId.pickerLabel(): String = when (this) {
    IconShapeId.ROUNDED_SQUARE -> stringResource(R.string.settings_shape_rounded)
    IconShapeId.SQUARE -> stringResource(R.string.settings_shape_square)
    IconShapeId.SQUIRCLE -> stringResource(R.string.settings_shape_squircle)
    IconShapeId.CIRCLE -> stringResource(R.string.settings_shape_circle)
    IconShapeId.TEARDROP -> stringResource(R.string.settings_shape_teardrop)
    IconShapeId.HEXAGON -> stringResource(R.string.settings_shape_hexagon)
    IconShapeId.DIAMOND -> stringResource(R.string.settings_shape_diamond)
    IconShapeId.STEPPED -> stringResource(R.string.settings_shape_stepped)
    IconShapeId.CHAMFER -> stringResource(R.string.settings_shape_chamfer)
    IconShapeId.ADAPTIVE -> stringResource(R.string.settings_shape_adaptive)
}

@Composable
private fun menuShapeChoices(): List<Pair<MenuShapeId, String>> = listOf(
    MenuShapeId.SQUARE to stringResource(R.string.mad_look_bit8_title),
    MenuShapeId.STEPPED to stringResource(R.string.mad_look_bit16_title),
    MenuShapeId.CHAMFER to stringResource(R.string.mad_look_bit32_title),
    MenuShapeId.ROUND to stringResource(R.string.mad_look_bit64_title),
    MenuShapeId.SQUIRCLE to stringResource(R.string.mad_look_paper_title),
    MenuShapeId.SHARP to stringResource(R.string.mad_look_signal_title),
)

@Composable
private fun borderName(id: LookBorderId): String = when (id) {
    LookBorderId.PRESET -> stringResource(R.string.theme_border_preset)
    LookBorderId.NONE -> stringResource(R.string.theme_border_none)
    LookBorderId.HAIRLINE -> stringResource(R.string.theme_border_hairline)
    LookBorderId.LINE -> stringResource(R.string.theme_border_line)
    LookBorderId.ACCENT -> stringResource(R.string.theme_border_accent)
}

@Composable
private fun pageEffectName(id: PageEffectId): String = when (id) {
    PageEffectId.SLIDE -> stringResource(R.string.theme_motion_slide)
    PageEffectId.FADE -> stringResource(R.string.theme_motion_fade)
    PageEffectId.STACK -> stringResource(R.string.theme_motion_stack)
    PageEffectId.CUBE -> stringResource(R.string.theme_motion_cube)
    PageEffectId.DEPTH -> stringResource(R.string.theme_motion_depth)
    PageEffectId.BOOK -> stringResource(R.string.theme_motion_book)
    PageEffectId.FALL -> stringResource(R.string.theme_motion_fall)
}

@Composable
private fun IconsPage(vm: LauncherViewModel) {
    val s = vm.appearanceDraft
    val c = LocalMadTheme.current.colors
    LaunchedEffect(Unit) {
        vm.refreshIconPacks()
        vm.refreshIconStyles()
    }
    val previewDp = s.homeIconSizeDp.coerceIn(40f, 72f)
    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.settings_icons_preview), color = c.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        IconsLivePreview(vm, previewDp.dp)
        Text(stringResource(R.string.settings_icons_preview_hint), color = c.muted, fontSize = 12.sp)
        SliderScrollColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SettingTarget(SettingId.ICON_SHAPE) {
                Text(stringResource(R.string.settings_section_shape), color = c.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                ShapeOptionGrid(
                    shapes = listOf(
                        IconShapeId.ADAPTIVE,
                        IconShapeId.ROUNDED_SQUARE,
                        IconShapeId.SQUARE,
                        IconShapeId.STEPPED,
                        IconShapeId.CHAMFER,
                        IconShapeId.SQUIRCLE,
                        IconShapeId.CIRCLE,
                        IconShapeId.TEARDROP,
                        IconShapeId.HEXAGON,
                        IconShapeId.DIAMOND,
                    ),
                    selected = s.iconShape,
                    onPick = vm::setIconShape,
                )
            }
            SettingTarget(SettingId.ICON_FINISH) {
                Text(stringResource(R.string.settings_section_icon_finish), color = c.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                LabeledOptionGrid(
                    options = listOf(
                        IconFinishId.PLAIN to stringResource(R.string.settings_icon_finish_plain),
                        IconFinishId.SHINE to stringResource(R.string.settings_icon_finish_shine),
                        IconFinishId.RIVET to stringResource(R.string.settings_icon_finish_rivet),
                        IconFinishId.EINK to stringResource(R.string.settings_icon_finish_eink),
                    ),
                    selected = s.iconFinish,
                    onPick = vm::setIconFinish,
                )
            }
            SettingTarget(SettingId.ICON_STYLE) {
                Text(stringResource(R.string.settings_section_icon_style), color = c.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(stringResource(R.string.settings_icon_style_hint), color = c.muted, fontSize = 12.sp)
                IconStyleSection(vm)
            }
            SettingTarget(SettingId.ICON_SIZE) {
                Text(stringResource(R.string.settings_icon_size), color = c.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                MadSlider(
                    value = s.homeIconSizeDp,
                    onValueChange = { v -> vm.applyHomeIconSize(v, live = true) },
                    onValueChangeFinished = { vm.applyHomeIconSize(vm.appearanceDraft.homeIconSizeDp) },
                    valueRange = 40f..88f,
                )
                Text(stringResource(R.string.settings_icon_size_hint), color = c.muted, fontSize = 11.sp)
            }
            ToggleRow(SettingId.SYNC_DOCK_ICONS, s.syncDockIcons) {
                vm.setSyncDockIcons(!s.syncDockIcons)
            }
            Text(stringResource(R.string.settings_sync_dock_icons_hint), color = c.muted, fontSize = 11.sp)
            SettingTarget(SettingId.ICON_LABEL_SIZE) {
                Text(stringResource(R.string.settings_icon_label_size), color = c.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                MadSlider(
                    value = s.iconLabelSizeSp.coerceIn(9f, 16f),
                    onValueChange = { v -> vm.applyIconLabelSize(v, live = true) },
                    onValueChangeFinished = { vm.applyIconLabelSize(vm.appearanceDraft.iconLabelSizeSp) },
                    valueRange = 9f..16f,
                )
                Text(stringResource(R.string.settings_icon_label_hint), color = c.muted, fontSize = 11.sp)
            }
            Text(stringResource(R.string.settings_section_icon_bg), color = c.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            AlphaSlider(SettingId.ICON_BG_ALPHA, s.iconBgAlpha, onFinished = { vm.commitAppearanceDraft() }) { v ->
                vm.patchAppearanceDraft(live = true) { it.copy(iconBgAlpha = v) }
            }
            Text(stringResource(R.string.settings_icon_bg_hint), color = c.muted, fontSize = 11.sp)
            SettingTarget(SettingId.FOLDER_VIEW) {
                Text(stringResource(R.string.settings_folders), color = c.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                LabeledOptionGrid(
                    options = listOf(
                        FolderViewId.GRID to stringResource(R.string.settings_folder_grid),
                        FolderViewId.STACK to stringResource(R.string.settings_folder_stack),
                        FolderViewId.BADGE to stringResource(R.string.settings_folder_badge),
                    ),
                    selected = s.folderView,
                    onPick = { view -> vm.patchAppearanceDraft { it.copy(folderView = view) } },
                )
            }
            SettingTarget(SettingId.BADGE_STYLE) {
                Text(stringResource(R.string.settings_section_badges), color = c.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                LabeledOptionGrid(
                    options = listOf(
                        IconBadgeStyle.OFF to stringResource(R.string.settings_badge_off),
                        IconBadgeStyle.DOT to stringResource(R.string.settings_badge_dot),
                        IconBadgeStyle.NUMBER to stringResource(R.string.settings_badge_number),
                    ),
                    selected = s.iconBadgeStyle,
                    onPick = { style -> vm.patchAppearanceDraft { it.copy(iconBadgeStyle = style) } },
                )
            }
            ToggleRow(SettingId.SEARCH_MARKS, s.showSearchMarks) {
                vm.patchAppearanceDraft { it.copy(showSearchMarks = !it.showSearchMarks) }
            }
            Text(stringResource(R.string.action_box_show_marks_sub), color = c.muted, fontSize = 11.sp)
            SettingTarget(SettingId.ICON_PACK) {
                Text(stringResource(R.string.settings_section_icon_pack), color = c.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                HubRow(
                    stringResource(R.string.settings_icon_default),
                    if (s.iconPackPackage.isBlank()) {
                        stringResource(R.string.settings_icon_default_on)
                    } else {
                        stringResource(R.string.settings_icon_default_reset)
                    },
                ) { vm.setIconPack("") }
                vm.iconPacks.forEach { pack ->
                    HubRow(pack.label, pack.packageName) { vm.setIconPack(pack.packageName) }
                }
            }
        }
    }
}

@Composable
private fun IconStyleSection(vm: LauncherViewModel) {
    val revision = IconStyleStore.revision.intValue
    val selected = vm.appearanceDraft.iconStyleId
    val styles = remember(revision, vm.iconStyles) { vm.iconStyles }
    val designerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) vm.importIconStyle(result.data)
    }
    HubRow(
        stringResource(R.string.settings_icon_style_none),
        if (selected.isBlank()) {
            stringResource(R.string.settings_icon_style_on)
        } else {
            stringResource(R.string.settings_icon_style_none_on)
        },
    ) { vm.setIconStyle("") }
    styles.forEach { style ->
        val on = style.id == selected
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(lookCorner())
                    .clickable { vm.setIconStyle(style.id) }
                    .padding(horizontal = 12.dp, vertical = 14.dp),
            ) {
                Text(style.name, color = LocalMadTheme.current.colors.fg, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                Text(
                    if (on) stringResource(R.string.settings_icon_style_on) else style.id,
                    color = LocalMadTheme.current.colors.muted,
                    fontSize = 12.sp,
                )
            }
            Text(
                stringResource(R.string.settings_icon_style_remove),
                color = LocalMadTheme.current.colors.muted,
                fontSize = 13.sp,
                modifier = Modifier
                    .clip(lookCorner())
                    .clickable { vm.removeIconStyle(style.id) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            )
        }
    }
    vm.iconStyleDesigners.forEach { designer ->
        HubRow(stringResource(R.string.settings_icon_style_design), designer.label) {
            val intent = Intent(IconStyleStore.ACTION_INSTALL).apply {
                setClassName(designer.packageName, designer.className)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            runCatching { designerLauncher.launch(intent) }
        }
    }
}

@Composable
private fun IconsLivePreview(vm: LauncherViewModel, size: androidx.compose.ui.unit.Dp) {
    val c = LocalMadTheme.current.colors
    val samples = remember(vm.apps) { vm.apps.filter { it.icon != null }.take(4) }
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp)
            .clip(lookCorner())
            .background(c.secondary.copy(alpha = 0.55f))
            .padding(horizontal = 16.dp),
    ) {
        if (samples.isEmpty()) {
            listOf(IconShapeId.ADAPTIVE, IconShapeId.ROUNDED_SQUARE, IconShapeId.CIRCLE, IconShapeId.HEXAGON).forEach { shape ->
                MadShapePreview(shape, size, vm.appearanceDraft.iconBgAlpha)
            }
        } else {
            samples.forEach { app ->
                AppIcon(app.icon, app.label, size = size, packageName = app.packageName, activityName = app.activityName)
            }
        }
    }
}

@Composable
private fun ShapeOptionGrid(
    shapes: List<IconShapeId>,
    selected: IconShapeId,
    onPick: (IconShapeId) -> Unit,
) {
    LabeledOptionGrid(
        options = shapes.map { it to it.pickerLabel() },
        selected = selected,
        onPick = onPick,
    )
}

@Composable
private fun <T> LabeledOptionGrid(
    options: List<Pair<T, String>>,
    selected: T,
    onPick: (T) -> Unit,
) {
    val c = LocalMadTheme.current.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        options.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { (value, label) ->
                    val on = value == selected
                    Text(
                        label,
                        color = if (on) c.fg else c.muted,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
                            .weight(1f)
                            .clip(lookCorner())
                            .background(if (on) c.primary.copy(alpha = 0.35f) else c.secondary)
                            .clickable { onPick(value) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GesturesPage(vm: LauncherViewModel) {
    val s = vm.appearanceDraft
    ToggleRow(SettingId.LOCK_LAYOUT, s.lockHomeLayout) {
        vm.patchAppearanceDraft { it.copy(lockHomeLayout = !it.lockHomeLayout) }
    }
    if (s.showAdvanced) {
        SettingTarget(SettingId.LONG_PRESS_DELAY) {
            Text(stringResource(R.string.gesture_long_press), color = LocalMadTheme.current.colors.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            MadSlider(
                value = (if (s.iconLongPressMs <= 0) 400 else s.iconLongPressMs).toFloat(),
                onValueChange = { v -> vm.patchAppearanceDraft(live = true) { it.copy(iconLongPressMs = v.toInt()) } },
                onValueChangeFinished = { vm.commitAppearanceDraft() },
                valueRange = 250f..800f,
            )
        }
        SettingTarget(SettingId.DRAG_DISTANCE) {
            Text(stringResource(R.string.gesture_drag_distance), color = LocalMadTheme.current.colors.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            MadSlider(
                value = s.iconDragSlopDp.coerceIn(12f, 48f),
                onValueChange = { v -> vm.patchAppearanceDraft(live = true) { it.copy(iconDragSlopDp = v) } },
                onValueChangeFinished = { vm.commitAppearanceDraft() },
                valueRange = 12f..48f,
            )
        }
    }
    ToggleRow(
        SettingId.LANDSCAPE_GESTURES,
        s.landscapeGesturesEnabled,
    ) {
        vm.patchAppearanceDraft { it.copy(landscapeGesturesEnabled = !it.landscapeGesturesEnabled) }
    }
    Text(
        stringResource(R.string.gesture_landscape_enabled_hint),
        color = LocalMadTheme.current.colors.muted,
        fontSize = 12.sp,
        modifier = Modifier.padding(bottom = 8.dp),
    )
    val experimental = vm.useMadShadeWindows
    GestureId.entries.filter { it != GestureId.TAP_HOME }.forEach { gesture ->
        val current = s.gestures[gesture] ?: GestureActionId.NONE
        val shown = if (!experimental && current == GestureActionId.SYSTEM_APPS) {
            GestureActionId.NOTIFICATIONS
        } else {
            current
        }
        val settingId = SettingId.forGesture(gesture) ?: return@forEach
        SettingTarget(settingId, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), spacing = 0.dp) {
            Text(gestureLabel(gesture), color = LocalMadTheme.current.colors.fg, fontWeight = FontWeight.Medium)
            Text(gestureActionLabel(shown, experimental), color = LocalMadTheme.current.colors.muted, fontSize = 12.sp)
            FlowRowPicker(MadShadeWindows.gestureActions(experimental), shown, experimental) { picked ->
                vm.patchAppearanceDraft { it.copy(gestures = it.gestures + (gesture to picked)) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FontsPage(vm: LauncherViewModel, onPickFont: () -> Unit) {
    val s = vm.appearanceDraft
    val path = s.fontPath
    val theme = LocalMadTheme.current
    Text(
        stringResource(R.string.theme_font_sample),
        color = theme.colors.fg,
        fontSize = 22.sp,
        fontFamily = s.lookTypeface(),
    )
    Text(
        stringResource(R.string.theme_font_hint),
        color = theme.colors.muted,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    )
    SettingTarget(SettingId.FONT_CHOICE) {
        SectionLabel(stringResource(R.string.settings_font_label))
        val choices = listOf(
            MadFontId.SYSTEM to stringResource(R.string.settings_font_system),
            MadFontId.PAPER to stringResource(R.string.mad_look_paper_title),
            MadFontId.GLASS to stringResource(R.string.mad_look_glass_title),
            MadFontId.SIGNAL to stringResource(R.string.mad_look_signal_title),
            MadFontId.INK to stringResource(R.string.mad_look_ink_title),
            MadFontId.SHELF to stringResource(R.string.mad_look_shelf_title),
            MadFontId.BLOOM to stringResource(R.string.mad_look_bloom_title),
            MadFontId.BIT_8 to stringResource(R.string.mad_look_bit8_title),
            MadFontId.BIT_16 to stringResource(R.string.mad_look_bit16_title),
            MadFontId.BIT_32 to stringResource(R.string.mad_look_bit32_title),
            MadFontId.BIT_64 to stringResource(R.string.mad_look_bit64_title),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            choices.forEach { (id, label) ->
                val on = s.fontChoice == id
                Text(
                    label,
                    color = if (on) theme.colors.bg else theme.colors.fg,
                    fontSize = 13.sp,
                    fontFamily = s.copy(fontChoice = id).lookTypeface(),
                    modifier = Modifier
                        .clip(lookCorner())
                        .background(if (on) theme.colors.primary else theme.colors.secondary)
                        .clickable { vm.patchAppearanceDraft { it.copy(fontChoice = id) } }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
        }
    }
    SettingTarget(SettingId.FONT_FILE) {
        HubRow(
            stringResource(R.string.settings_font_choose),
            if (path.isBlank()) stringResource(R.string.settings_font_none) else path.substringAfterLast('/'),
        ) {
            if (path.isNotBlank() && s.fontChoice != MadFontId.FILE) {
                vm.patchAppearanceDraft { it.copy(fontChoice = MadFontId.FILE) }
            } else {
                onPickFont()
            }
        }
    }
}

@Composable
private fun ThemeDrawerPage(vm: LauncherViewModel) {
    val s = vm.appearanceDraft
    SettingTarget(SettingId.DRAWER_SHAPE) {
        SurfaceShapeRow(stringResource(R.string.theme_style_drawer), s, s.drawerShape) { id ->
            vm.patchAppearanceDraft { it.copy(drawerShape = id) }
        }
    }
    SettingTarget(SettingId.DRAWER_LAYOUT) {
        SectionLabel(stringResource(R.string.theme_drawer_layout))
        val layouts = DrawerLayoutId.entries
        SegmentedRow(
            listOf(
                stringResource(R.string.settings_drawer_list),
                "4",
                "5",
                "6",
            ),
            layouts.indexOf(s.drawerLayout).coerceAtLeast(0),
        ) { idx ->
            vm.patchAppearanceDraft { it.copy(drawerLayout = layouts[idx]) }
        }
    }
    SettingTarget(SettingId.DRAWER_SORT) {
        SectionLabel(stringResource(R.string.theme_drawer_sort))
        val sorts = DrawerSortId.entries
        SegmentedRow(
            listOf("A–Z", "Z–A", stringResource(R.string.theme_drawer_most_used)),
            sorts.indexOf(s.drawerSort).coerceAtLeast(0),
        ) { idx ->
            vm.setDrawerSort(sorts[idx])
        }
    }
    AlphaSlider(SettingId.ALPHA_DRAWER, s.drawerAlpha, onFinished = { vm.commitAppearanceDraft() }) { v ->
        vm.patchAppearanceDraft(live = true) { it.copy(drawerAlpha = v) }
    }
}

@Composable
private fun NavShortcutsPage(vm: LauncherViewModel) {
    val s = vm.appearanceDraft
    val c = LocalMadTheme.current.colors
    ToggleRow(SettingId.NAV_ENABLED, vm.useNavShortcuts) {
        vm.setExperimentalNavShortcuts(!vm.useNavShortcuts)
    }
    if (!com.madlauncher.platform.MadOsRuntime.isMadOs(LocalContext.current)) {
        Text(
            stringResource(R.string.settings_nav_a11y_remark),
            color = c.muted,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
        )
    }
    if (vm.useNavShortcuts) {
        MadShadeWindows.navKinds(vm.useMadShadeWindows).forEach { kind ->
            val placement = NavShortcutPlacements.placementOf(s.navShortcutSlots, kind)
            val enabled = placement.isActive
            SettingTarget(SettingId.forNavKind(kind), spacing = 0.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        val slot = s.navShortcutSlots.firstOrNull { it.kind == kind }
                        Text(
                            slot?.title?.takeIf { it.isNotBlank() } ?: navKindLabel(kind, false),
                            color = c.fg,
                            fontSize = 14.sp,
                        )
                        if (slot?.actionNeedsAccessibility() == true) {
                            Text(
                                stringResource(R.string.shortcut_power_needs_access),
                                color = c.muted,
                                fontSize = 11.sp,
                            )
                        }
                        if (enabled) {
                            Text(
                                stringResource(R.string.settings_nav_change),
                                color = c.primary,
                                fontSize = 12.sp,
                                modifier = Modifier.clickable { vm.editNavShortcut(kind) },
                            )
                        }
                        val actions = listOf(
                            com.madlauncher.data.GestureActionId.APP_DRAWER to stringResource(R.string.gesture_action_app_drawer),
                            com.madlauncher.data.GestureActionId.SEARCH to stringResource(R.string.gesture_action_search),
                            com.madlauncher.data.GestureActionId.NOTIFICATIONS to stringResource(R.string.gesture_action_notifications),
                            com.madlauncher.data.GestureActionId.QUICK_SETTINGS to stringResource(R.string.gesture_action_quick_settings),
                            com.madlauncher.data.GestureActionId.RECENTS to stringResource(R.string.gesture_action_recents),
                            com.madlauncher.data.GestureActionId.CUSTOMIZE to stringResource(R.string.gesture_action_customize),
                            com.madlauncher.data.GestureActionId.LOCK_SCREEN to stringResource(R.string.gesture_action_lock_screen),
                        )
                        val current = when (slot?.launchKey()) {
                            "mad-shade:notifications", "mad-gesture:NOTIFICATIONS" -> com.madlauncher.data.GestureActionId.NOTIFICATIONS
                            "mad-shade:quicksettings", "mad-gesture:QUICK_SETTINGS" -> com.madlauncher.data.GestureActionId.QUICK_SETTINGS
                            else -> slot?.launchKey()?.removePrefix("mad-gesture:")?.let { name ->
                                runCatching { com.madlauncher.data.GestureActionId.valueOf(name) }.getOrNull()
                            }
                        }
                        LabeledOptionGrid(
                            options = actions,
                            selected = current ?: com.madlauncher.data.GestureActionId.NONE,
                            onPick = { action ->
                                val title = actions.first { it.first == action }.second
                                vm.assignNavAction(kind, title, "mad-gesture:${action.name}")
                            },
                        )
                    }
                    if (enabled) {
                        Text(
                            navPlacementLabel(placement),
                            color = c.muted,
                            fontSize = 12.sp,
                        )
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(c.secondary)
                                .clickable {
                                    vm.patchAppearanceDraft { settings ->
                                        settings.copy(
                                            navShortcutSlots = NavShortcutPlacements.cycleChair(
                                                settings.navShortcutSlots,
                                                kind,
                                            ),
                                        )
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.CompareArrows,
                                contentDescription = stringResource(R.string.settings_nav_swap_side),
                                tint = c.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    MadSwitch(
                        checked = enabled,
                        onCheckedChange = { on ->
                            vm.patchAppearanceDraft { settings ->
                                settings.copy(
                                    navShortcutSlots = NavShortcutPlacements.setEnabled(
                                        settings.navShortcutSlots,
                                        kind,
                                        on,
                                    ),
                                )
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun MadRecentsBlock(vm: LauncherViewModel) {
    val context = LocalContext.current
    val theme = LocalMadTheme.current
    var pending by remember { mutableStateOf<ExperimentalGrants.Feature?>(null) }
    val missing = pending?.let { ExperimentalGrants.missing(context, vm.grants, it) }.orEmpty()

    LaunchedEffect(pending, vm.grants.notificationListener, vm.grants.overlay, vm.grants.accessibility, vm.grants.usageStats) {
        val feature = pending ?: return@LaunchedEffect
        if (ExperimentalGrants.missing(context, vm.grants, feature).isEmpty()) {
            when (feature) {
                ExperimentalGrants.Feature.NAV_SHORTCUTS -> vm.setExperimentalNavShortcuts(true)
                ExperimentalGrants.Feature.MAD_RECENTS -> vm.setExperimentalMadRecents(true)
            }
            pending = null
        }
    }

    ToggleRow(
        SettingId.MAD_RECENTS,
        vm.useMadRecents,
    ) {
        if (vm.useMadRecents) {
            vm.setExperimentalMadRecents(false)
        } else {
            val need = ExperimentalGrants.missing(context, vm.grants, ExperimentalGrants.Feature.MAD_RECENTS)
            if (need.isEmpty()) vm.setExperimentalMadRecents(true) else pending = ExperimentalGrants.Feature.MAD_RECENTS
        }
    }
    Text(
        if (vm.useMadRecents) {
            stringResource(R.string.settings_experimental_mad_recents_on)
        } else {
            stringResource(R.string.settings_experimental_mad_recents_off)
        },
        color = theme.colors.muted,
        fontSize = 11.sp,
        lineHeight = 15.sp,
    )
    if (pending != null) {
        ExperimentalGrantDialog(
            missing = missing,
            onOpenGrant = { id ->
                runCatching {
                    context.startActivity(
                        ExperimentalGrants.settingsIntent(context, id)
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            },
            onTurnOn = {
                vm.refreshGrants()
                val feature = pending ?: return@ExperimentalGrantDialog
                if (ExperimentalGrants.missing(context, vm.grants, feature).isNotEmpty()) return@ExperimentalGrantDialog
                when (feature) {
                    ExperimentalGrants.Feature.NAV_SHORTCUTS -> vm.setExperimentalNavShortcuts(true)
                    ExperimentalGrants.Feature.MAD_RECENTS -> vm.setExperimentalMadRecents(true)
                }
                pending = null
            },
            onCancel = { pending = null },
        )
    }
}

@Composable
private fun SocialBrowserPage(vm: LauncherViewModel) {
    val theme = LocalMadTheme.current
    var adding by remember { mutableStateOf(false) }
    var absentWindow by remember { mutableStateOf(false) }
    var urlFor by remember { mutableStateOf<com.madlauncher.data.LaunchableApp?>(null) }
    Text(
        stringResource(R.string.settings_social_browser_intro),
        color = theme.colors.muted,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    )
    val installedSocial = com.madlauncher.action.SocialBrowserApps.socialApps.filter { vm.browserAppInstalled(it.id) }
    val installedMessaging = com.madlauncher.action.SocialBrowserApps.messagingApps.filter { vm.browserAppInstalled(it.id) }
    if (installedSocial.isNotEmpty()) {
        BrowserSection(stringResource(R.string.settings_social_browser_social))
        installedSocial.forEach { app ->
            BrowserModeRow(app.label, com.madlauncher.action.SocialBrowserApps.options(app), vm.socialBrowserMode(app.id)) {
                vm.setSocialBrowserMode(app.id, it)
            }
        }
    }
    val installedSupported = com.madlauncher.action.SocialBrowserApps.supportedApps.filter { vm.browserAppInstalled(it.id) }
    if (installedSupported.isNotEmpty()) {
        BrowserSection(stringResource(R.string.settings_social_browser_supported))
        installedSupported.forEach { app ->
            BrowserModeRow(app.label, com.madlauncher.action.SocialBrowserApps.options(app), vm.socialBrowserMode(app.id)) {
                vm.setSocialBrowserMode(app.id, it)
            }
        }
    }
    if (installedMessaging.isNotEmpty()) {
        BrowserSection(stringResource(R.string.settings_social_browser_messaging))
        installedMessaging.forEach { app ->
            BrowserModeRow(app.label, com.madlauncher.action.SocialBrowserApps.options(app), vm.socialBrowserMode(app.id)) {
                vm.setSocialBrowserMode(app.id, it)
            }
        }
    }
    val added = vm.customBrowserApps().filter { vm.customBrowserInstalled(it.packageName) }
    if (added.isNotEmpty()) {
        BrowserSection(stringResource(R.string.settings_social_browser_added))
        added.forEach { app ->
            BrowserModeRow(app.label, com.madlauncher.action.SocialBrowserApps.customOptions(), app.mode) {
                vm.setCustomBrowserMode(app.packageName, it)
            }
            Text(
                stringResource(R.string.settings_social_browser_remove),
                color = theme.colors.muted,
                fontSize = 12.sp,
                modifier = Modifier
                    .clickable { vm.removeCustomBrowserApp(app.packageName) }
                    .padding(bottom = 8.dp),
            )
        }
    }
    if (vm.absentBrowserCount() > 0) {
        HubRow(
            stringResource(R.string.settings_social_browser_absent),
            stringResource(R.string.settings_social_browser_absent_sub, vm.absentBrowserCount()),
        ) {
            absentWindow = true
        }
    }
    if (absentWindow) {
        BrowserAbsentWindow(onClose = { absentWindow = false }) {
            SocialBrowserAbsentPage(vm)
        }
    }
    HubRow(
        stringResource(R.string.settings_social_browser_add),
        stringResource(R.string.settings_social_browser_add_sub),
    ) {
        adding = true
    }
    if (adding) {
        AddBrowserAppDialog(
            apps = vm.apps,
            taken = vm.customBrowserApps().map { it.packageName }.toSet(),
            onPick = { app ->
                adding = false
                urlFor = app
            },
            onCancel = { adding = false },
        )
    }
    val pendingUrl = urlFor
    if (pendingUrl != null) {
        BrowserUrlDialog(
            appName = pendingUrl.label,
            onSave = { url ->
                vm.addCustomBrowserApp(pendingUrl.packageName, pendingUrl.label, url)
                urlFor = null
            },
            onCancel = { urlFor = null },
        )
    }
}

@Composable
private fun BrowserAbsentWindow(onClose: () -> Unit, content: @Composable () -> Unit) {
    val theme = LocalMadTheme.current
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .clip(lookCorner())
                .background(theme.colors.card),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onClose)
                        .padding(8.dp),
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.settings_back),
                        tint = theme.colors.fg,
                    )
                }
                Text(
                    stringResource(R.string.settings_route_social_browser_absent),
                    color = theme.colors.fg,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun SocialBrowserAbsentPage(vm: LauncherViewModel) {
    val theme = LocalMadTheme.current
    Text(
        stringResource(R.string.settings_social_browser_absent_intro),
        color = theme.colors.muted,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    )
    val social = com.madlauncher.action.SocialBrowserApps.socialApps.filter { !vm.browserAppInstalled(it.id) }
    val messaging = com.madlauncher.action.SocialBrowserApps.messagingApps.filter { !vm.browserAppInstalled(it.id) }
    if (social.isNotEmpty()) {
        BrowserSection(stringResource(R.string.settings_social_browser_social))
        social.forEach { app ->
            BrowserModeRow(app.label, com.madlauncher.action.SocialBrowserApps.options(app), vm.absentBrowserMode(app.id)) {
                vm.setSocialBrowserMode(app.id, it)
            }
        }
    }
    val supported = com.madlauncher.action.SocialBrowserApps.supportedApps.filter { !vm.browserAppInstalled(it.id) }
    if (supported.isNotEmpty()) {
        BrowserSection(stringResource(R.string.settings_social_browser_supported))
        supported.forEach { app ->
            BrowserModeRow(app.label, com.madlauncher.action.SocialBrowserApps.options(app), vm.absentBrowserMode(app.id)) {
                vm.setSocialBrowserMode(app.id, it)
            }
        }
    }
    if (messaging.isNotEmpty()) {
        BrowserSection(stringResource(R.string.settings_social_browser_messaging))
        messaging.forEach { app ->
            BrowserModeRow(app.label, com.madlauncher.action.SocialBrowserApps.options(app), vm.absentBrowserMode(app.id)) {
                vm.setSocialBrowserMode(app.id, it)
            }
        }
    }
    val added = vm.customBrowserApps().filter { !vm.customBrowserInstalled(it.packageName) }
    if (added.isNotEmpty()) {
        BrowserSection(stringResource(R.string.settings_social_browser_added))
        added.forEach { app ->
            BrowserModeRow(app.label, com.madlauncher.action.SocialBrowserApps.customOptions(), app.mode) {
                vm.setCustomBrowserMode(app.packageName, it)
            }
            Text(
                stringResource(R.string.settings_social_browser_remove),
                color = theme.colors.muted,
                fontSize = 12.sp,
                modifier = Modifier
                    .clickable { vm.removeCustomBrowserApp(app.packageName) }
                    .padding(bottom = 8.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BrowserModeRow(
    label: String,
    modes: List<com.madlauncher.action.SocialBrowserApps.BrowserMode>,
    selected: com.madlauncher.action.SocialBrowserApps.BrowserMode,
    onPick: (com.madlauncher.action.SocialBrowserApps.BrowserMode) -> Unit,
) {
    val theme = LocalMadTheme.current
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(label, color = theme.colors.fg, fontSize = 15.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            modes.forEach { mode ->
                val on = mode == selected
                Text(
                    browserModeLabel(mode),
                    color = if (on) theme.colors.bg else theme.colors.fg,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .clip(lookCorner())
                        .background(if (on) theme.colors.primary else theme.colors.bg)
                        .clickable { onPick(mode) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun browserModeLabel(mode: com.madlauncher.action.SocialBrowserApps.BrowserMode): String =
    when (mode) {
        com.madlauncher.action.SocialBrowserApps.BrowserMode.OFF ->
            stringResource(R.string.settings_social_browser_mode_off)
        com.madlauncher.action.SocialBrowserApps.BrowserMode.ON ->
            stringResource(R.string.settings_social_browser_mode_on)
        com.madlauncher.action.SocialBrowserApps.BrowserMode.POST ->
            stringResource(R.string.settings_social_browser_mode_post)
        com.madlauncher.action.SocialBrowserApps.BrowserMode.MSG ->
            stringResource(R.string.settings_social_browser_mode_msg)
    }

@Composable
private fun BrowserSection(title: String) {
    Text(
        title,
        color = LocalMadTheme.current.colors.fg,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
    )
}

@Composable
private fun AddBrowserAppDialog(
    apps: List<com.madlauncher.data.LaunchableApp>,
    taken: Set<String>,
    onPick: (com.madlauncher.data.LaunchableApp) -> Unit,
    onCancel: () -> Unit,
) {
    val theme = LocalMadTheme.current
    var query by remember { mutableStateOf("") }
    val choices = apps
        .filter { app ->
            com.madlauncher.action.SocialBrowserApps.idFor(app.packageName) == null &&
                taken.none { it.equals(app.packageName, ignoreCase = true) }
        }
        .distinctBy { it.packageName }
        .filter { app ->
            query.isBlank() ||
                app.label.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true)
        }
        .take(40)
    androidx.compose.ui.window.Dialog(onDismissRequest = onCancel) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 480.dp)
                .clip(lookCorner())
                .background(theme.colors.card)
                .padding(16.dp),
        ) {
            Text(
                stringResource(R.string.settings_social_browser_add),
                color = theme.colors.fg,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
            )
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = theme.colors.fg, fontSize = 14.sp),
                cursorBrush = SolidColor(theme.colors.fg),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp)
                    .clip(lookCorner())
                    .background(theme.colors.bg)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text(
                            stringResource(R.string.settings_social_browser_search),
                            color = theme.colors.muted,
                            fontSize = 14.sp,
                        )
                    }
                    inner()
                },
            )
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                choices.forEach { app ->
                    Text(
                        app.label,
                        color = theme.colors.fg,
                        fontSize = 15.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(app) }
                            .padding(vertical = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun BrowserUrlDialog(
    appName: String,
    onSave: (String) -> Unit,
    onCancel: () -> Unit,
) {
    val theme = LocalMadTheme.current
    var url by remember { mutableStateOf("https://") }
    val ok = url.startsWith("https://") || url.startsWith("http://")
    androidx.compose.ui.window.Dialog(onDismissRequest = onCancel) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(lookCorner())
                .background(theme.colors.card)
                .padding(16.dp),
        ) {
            Text(
                appName,
                color = theme.colors.fg,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
            )
            Text(
                stringResource(R.string.settings_social_browser_add_url),
                color = theme.colors.muted,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 6.dp, bottom = 10.dp),
            )
            BasicTextField(
                value = url,
                onValueChange = { url = it },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = theme.colors.fg, fontSize = 14.sp),
                cursorBrush = SolidColor(theme.colors.fg),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(lookCorner())
                    .background(theme.colors.bg)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                Text(
                    stringResource(android.R.string.cancel),
                    color = theme.colors.muted,
                    modifier = Modifier
                        .clickable(onClick = onCancel)
                        .padding(12.dp),
                )
                Text(
                    stringResource(R.string.settings_social_browser_add_save),
                    color = if (ok && url.length > 8) theme.colors.fg else theme.colors.muted,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clickable(enabled = ok && url.length > 8) { onSave(url.trim()) }
                        .padding(12.dp),
                )
            }
        }
    }
}

@Composable
private fun ExperimentalGrantDialog(
    missing: List<String>,
    onOpenGrant: (String) -> Unit,
    onTurnOn: () -> Unit,
    onCancel: () -> Unit,
) {
    val theme = LocalMadTheme.current
    androidx.compose.ui.window.Dialog(onDismissRequest = onCancel) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(lookCorner())
                .background(theme.colors.card)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                stringResource(R.string.settings_experimental_need_grants_title),
                color = theme.colors.fg,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
            )
            Text(
                stringResource(R.string.settings_experimental_need_grants_body),
                color = theme.colors.muted,
                fontSize = 12.sp,
                lineHeight = 16.sp,
            )
            missing.forEach { id ->
                val label = when (id) {
                    ExperimentalGrants.NLS -> stringResource(R.string.settings_experimental_grant_nls)
                    ExperimentalGrants.OVERLAY -> stringResource(R.string.settings_experimental_grant_overlay)
                    ExperimentalGrants.A11Y -> stringResource(R.string.settings_experimental_grant_a11y)
                    ExperimentalGrants.USAGE -> stringResource(R.string.settings_experimental_grant_usage)
                    else -> id
                }
                Text(
                    label,
                    color = theme.colors.bg,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(lookCorner())
                        .background(theme.colors.primary)
                        .clickable { onOpenGrant(id) }
                        .padding(vertical = 12.dp),
                )
            }
            DialogButton(
                stringResource(R.string.settings_experimental_turn_on),
                primary = true,
                onClick = onTurnOn,
                theme = theme,
            )
            DialogButton(
                stringResource(R.string.settings_discard),
                primary = false,
                onClick = onCancel,
                theme = theme,
            )
        }
    }
}

@Composable
private fun PermissionsPage(vm: LauncherViewModel) {
    val theme = LocalMadTheme.current
    Text(
        stringResource(R.string.setup_permissions_now),
        color = theme.colors.muted,
        fontSize = 12.sp,
        modifier = Modifier.padding(bottom = 8.dp),
    )
    val grants = vm.grants
    val context = LocalContext.current
    HubRow(stringResource(R.string.tour_show), stringResource(R.string.tour_show_sub)) { vm.openTour(); vm.closeSettings() }
    HubRow(stringResource(R.string.setup_row_home_title), if (grants.defaultHome) stringResource(R.string.setup_done) else stringResource(R.string.setup_row_home_why)) { vm.openPermissionsSetup(); vm.closeSettings() }
    HubRow(stringResource(R.string.setup_row_listener_title), if (grants.notificationListener) stringResource(R.string.setup_done) else stringResource(R.string.setup_row_listener_why)) { vm.openPermissionsSetup(); vm.closeSettings() }
    HubRow(stringResource(R.string.setup_row_contacts_title), if (grants.contacts) stringResource(R.string.setup_done) else stringResource(R.string.setup_row_contacts_why)) { vm.openPermissionsSetup(); vm.closeSettings() }
    HubRow(stringResource(R.string.setup_row_post_title), if (grants.postNotifications) stringResource(R.string.setup_done) else stringResource(R.string.setup_row_post_why)) { vm.openPermissionsSetup(); vm.closeSettings() }
    if (!grants.systemDefault) {
        HubRow(
            stringResource(R.string.setup_row_a11y_title),
            if (grants.accessibility) stringResource(R.string.setup_done) else stringResource(R.string.setup_row_a11y_why),
        ) {
            if (grants.accessibility) return@HubRow
            runCatching {
                context.startActivity(
                    com.madlauncher.data.PermissionChecker.accessibilitySettings(context)
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }
}

@Composable
private fun EditDocksPage(vm: LauncherViewModel) {
    val s = vm.appearanceDraft
    val c = LocalMadTheme.current.colors
    val context = LocalContext.current
    val iconCap = maxDockIconDp(s.dockHeightDp, s.iconLabelSizeSp)
    val iconValue = s.dockIconSizeDp.coerceIn(32f, iconCap)
    Column(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.settings_dock_preview), color = c.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        LaunchedEffect(Unit) { vm.dockRevealed = true }
        Box(Modifier.fillMaxWidth()) {
            BottomDock(vm)
            Box(
                Modifier
                    .matchParentSize()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                event.changes.forEach { it.consume() }
                            }
                        }
                    },
            )
        }
        Text(stringResource(R.string.settings_dock_preview_hint), color = c.muted, fontSize = 12.sp)
        SliderScrollColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
    Text(stringResource(R.string.dock_bottom), color = c.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            ToggleRow(SettingId.DOCK_APPS_BUTTON, s.showDockApps) {
                vm.patchAppearanceDraft { it.copy(showDockApps = !it.showDockApps) }
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            ToggleRow(SettingId.DOCK_ACTION_BOX, s.showDockActionBox) {
                vm.patchAppearanceDraft { it.copy(showDockActionBox = !it.showDockActionBox) }
            }
        }
    }
    val bottomFollows = s.syncDockIcons && s.dockFollowsIconSize
    ToggleRow(SettingId.DOCK_MATCH_ICONS, s.dockFollowsIconSize) {
        vm.setDockFollowsIconSize(!s.dockFollowsIconSize)
    }
    Text(
        if (s.syncDockIcons) stringResource(R.string.dock_match_icons_hint) else stringResource(R.string.dock_match_icons_needs_sync),
        color = c.muted,
        fontSize = 11.sp,
    )
    SettingTarget(SettingId.DOCK_HEIGHT) {
        Text(stringResource(R.string.dock_height), color = c.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        MadSlider(
            value = s.dockHeightDp.coerceIn(56f, 148f),
            onValueChange = { v ->
                vm.patchAppearanceDraft(live = true) {
                    val cap = maxDockIconDp(v, it.iconLabelSizeSp)
                    it.copy(dockHeightDp = v, dockIconSizeDp = it.dockIconSizeDp.coerceIn(32f, cap))
                }
            },
            onValueChangeFinished = { vm.commitAppearanceDraft() },
            enabled = !bottomFollows,
            valueRange = 56f..148f,
        )
    }
    SettingTarget(SettingId.DOCK_ICON_SIZE) {
        Text(stringResource(R.string.dock_icon_size), color = c.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        MadSlider(
            value = iconValue.coerceIn(32f, iconCap.coerceAtLeast(32f)),
            onValueChange = { v -> vm.patchAppearanceDraft(live = true) { it.copy(dockIconSizeDp = v) } },
            onValueChangeFinished = { vm.commitAppearanceDraft() },
            enabled = !bottomFollows,
            valueRange = 32f..iconCap.coerceAtLeast(32.5f),
        )
    }
    ToggleRow(SettingId.DOCK_SECOND_ROW, s.dockSecondRow) {
        vm.patchAppearanceDraft { it.copy(dockSecondRow = !it.dockSecondRow) }
    }
    Text(
        stringResource(R.string.dock_second_row_hint),
        color = c.muted,
        fontSize = 11.sp,
        modifier = Modifier.padding(bottom = 4.dp),
    )
    SettingTarget(SettingId.DOCK_VISIBILITY) {
        Text(stringResource(R.string.dock_visibility), color = c.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
        SegmentedRow(
            listOf(stringResource(R.string.dock_always_show), stringResource(R.string.dock_auto_hide)),
            if (s.dockAutoHide.isAutoHide) 1 else 0,
        ) { idx ->
            vm.patchAppearanceDraft {
                it.copy(dockAutoHide = if (idx == 1) DockAutoHide.AUTOMATIC else DockAutoHide.REGULAR)
            }
        }
        Text(
            if (s.dockAutoHide.isAutoHide) {
                stringResource(R.string.dock_auto_hide_hint)
            } else {
                stringResource(R.string.dock_always_show_hint)
            },
            color = c.muted,
            fontSize = 11.sp,
        )
    }
    if (s.dockAutoHide.isAutoHide) {
        Text(
            stringResource(R.string.dock_auto_hide_bottom_warning),
            color = c.yellow,
            fontSize = 12.sp,
        )
    }

    EdgeSide.entries.forEach { side ->
        val label = when (side) {
            EdgeSide.LEFT -> stringResource(R.string.dock_left)
            EdgeSide.RIGHT -> stringResource(R.string.dock_right)
            EdgeSide.TOP -> stringResource(R.string.dock_top)
        }
        val ids = side.settingIds()
        SectionLabel(label)
        val enabled = vm.hasEdgePanel(side)
        ToggleRow(ids.enabled, enabled) { vm.toggleEdgePanel(side) }
        if (enabled) {
            val panel = vm.edgePanel(side) ?: return@forEach
            val edgeFollows = s.syncDockIcons && panel.followIconSize
            val thickness = panel.thicknessDp.coerceIn(48f, 160f)
            val edgeCap = edgeIconDp(88f, thickness).coerceAtLeast(24f)
            ToggleRow(ids.matchIcons, panel.followIconSize) {
                vm.setEdgeFollowsIconSize(side, !panel.followIconSize)
            }
            Text(
                if (s.syncDockIcons) stringResource(R.string.dock_match_icons_hint) else stringResource(R.string.dock_match_icons_needs_sync),
                color = c.muted,
                fontSize = 11.sp,
            )
            SettingTarget(ids.size) {
                Text(
                    if (side == EdgeSide.TOP) stringResource(R.string.dock_height) else stringResource(R.string.dock_width),
                    color = c.fg,
                    fontSize = 13.sp,
                )
                MadSlider(
                    value = thickness,
                    onValueChange = { v -> vm.patchEdgePanel(side) { it.copy(thicknessDp = v) } },
                    enabled = !edgeFollows,
                    valueRange = 48f..160f,
                )
            }
            SettingTarget(ids.iconSize) {
                Text(stringResource(R.string.dock_icon_size), color = c.fg, fontSize = 13.sp)
                MadSlider(
                    value = panel.iconSizeDp.coerceIn(24f, edgeCap),
                    onValueChange = { v -> vm.patchEdgePanel(side) { it.copy(iconSizeDp = v) } },
                    enabled = !edgeFollows,
                    valueRange = 24f..edgeCap.coerceAtLeast(24.5f),
                )
            }
            SettingTarget(ids.visibility) {
                Text(stringResource(R.string.dock_visibility), color = c.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                SegmentedRow(
                    listOf(stringResource(R.string.dock_always_show), stringResource(R.string.dock_auto_hide)),
                    if (panel.autoHide.isAutoHide) 1 else 0,
                ) { idx ->
                    vm.patchEdgePanel(side) {
                        it.copy(autoHide = if (idx == 1) DockAutoHide.AUTOMATIC else DockAutoHide.REGULAR)
                    }
                }
                Text(
                    if (panel.autoHide.isAutoHide) {
                        stringResource(R.string.dock_auto_hide_hint)
                    } else {
                        stringResource(R.string.dock_always_show_hint)
                    },
                    color = c.muted,
                    fontSize = 11.sp,
                )
            }
            if (side == EdgeSide.LEFT || side == EdgeSide.RIGHT) {
                ToggleRow(ids.overApps!!, panel.showOverApps) {
                    val enabling = !panel.showOverApps
                    if (enabling && !android.provider.Settings.canDrawOverlays(context)) {
                        runCatching {
                            context.startActivity(
                                com.madlauncher.data.PermissionChecker.overlaySettings(context)
                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        }
                    }
                    vm.patchEdgePanel(side) { it.copy(showOverApps = enabling) }
                }
                Text(
                    stringResource(R.string.dock_show_over_apps_hint),
                    color = c.muted,
                    fontSize = 11.sp,
                )
            }
        }
    }
        }
    }
}

@Composable
private fun ShareApkPage(vm: LauncherViewModel) {
    val theme = LocalMadTheme.current
    val c = theme.colors
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val url = remember { MadApkShare.downloadUrl() }
    val qr = remember(url) { MadApkShare.qrBitmap(640, url).asImageBitmap() }
    var sending by remember { mutableStateOf(false) }
    Text(
        stringResource(R.string.share_apk_version, BuildConfig.VERSION_NAME),
        color = c.fg,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
    )
    Text(
        stringResource(R.string.share_apk_hint),
        color = c.muted,
        fontSize = 12.sp,
        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            bitmap = qr,
            contentDescription = stringResource(R.string.share_apk_title),
            modifier = Modifier
                .size(220.dp)
                .clip(lookCorner())
                .background(Color.White)
                .padding(10.dp),
        )
    }
    Text(
        url,
        color = c.primary,
        fontSize = 12.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
    )
    DialogButton(
        if (sending) stringResource(R.string.share_apk_sending) else stringResource(R.string.share_apk_send),
        primary = true,
        onClick = {
            if (sending) return@DialogButton
            sending = true
            scope.launch {
                MadApkShare.preparePublicApk(context)
                    .onSuccess { file ->
                        runCatching {
                            context.startActivity(
                                android.content.Intent.createChooser(
                                    MadApkShare.apkFileIntent(context, file),
                                    context.getString(R.string.share_apk_send),
                                ),
                            )
                        }
                    }
                    .onFailure { err ->
                        vm.showToast(err.message ?: context.getString(R.string.share_apk_send_failed))
                    }
                sending = false
            }
        },
        theme = theme,
    )
    Spacer(Modifier.height(8.dp))
    DialogButton(stringResource(R.string.share_apk_copy_link), primary = false, onClick = {
        clipboard.setText(AnnotatedString(url))
        vm.showToast(context.getString(R.string.share_apk_copied))
    }, theme = theme)
    Spacer(Modifier.height(8.dp))
    DialogButton(stringResource(R.string.share_apk_share), primary = false, onClick = {
        runCatching {
            context.startActivity(
                android.content.Intent.createChooser(
                    MadApkShare.shareIntent(),
                    context.getString(R.string.share_apk_share),
                ),
            )
        }
    }, theme = theme)
}

@Composable
private fun ExtrasPage(vm: LauncherViewModel) {
    val c = LocalMadTheme.current.colors
    ToggleRow(SettingId.ADVANCED_TOOLS, vm.appearanceSettings.showAdvanced) {
        vm.patchAppearanceDraft { it.copy(showAdvanced = !it.showAdvanced) }
    }
    Text(
        stringResource(R.string.extras_advanced_sub),
        color = c.muted,
        fontSize = 12.sp,
        modifier = Modifier.padding(bottom = 8.dp),
    )
    if (!vm.independentActionBox && vm.appearanceSettings.showAdvanced) {
        MadRecentsBlock(vm)
    }
    if (!vm.independentActionBox) {
        HubRow(stringResource(R.string.settings_route_chats), stringResource(R.string.chats_intro)) {
            vm.openSettingsRoute(SettingsRoute.CHATS)
        }
    }
    if (!vm.independentActionBox && com.madlauncher.data.MadApkShare.isDistributorBuild()) {
        HubRow(
            stringResource(R.string.settings_route_share_apk),
            stringResource(R.string.settings_hub_share_apk_subtitle),
        ) { vm.openSettingsRoute(SettingsRoute.SHARE_APK) }
    }
    if (!vm.independentActionBox) {
        SettingTarget(SettingId.RUN_SETUP) {
            HubRow(
                stringResource(R.string.extras_run_setup),
                stringResource(R.string.extras_run_setup_sub),
            ) {
                vm.replaySetup()
                vm.closeSettings()
            }
        }
    }
    SettingTarget(SettingId.LANGUAGE) {
        SectionLabel(stringResource(R.string.extras_language_section))
        Text(
            stringResource(R.string.extras_language_follows_system),
            color = c.muted,
            fontSize = 12.sp,
        )
    }
    SettingTarget(SettingId.SEND_MESSAGE) {
        ExtrasMessageForm(vm)
    }
}

@Composable
private fun ExtrasMessageForm(vm: LauncherViewModel) {
    val c = LocalMadTheme.current.colors
    val theme = LocalMadTheme.current
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    val sending = vm.helpImproveSending
    LaunchedEffect(vm.helpImproveThanks) {
        if (vm.helpImproveThanks) {
            name = ""
            email = ""
            body = ""
        }
    }
    SectionLabel(stringResource(R.string.extras_message_section))
    Text(
        stringResource(R.string.extras_message_hint),
        color = c.muted,
        fontSize = 12.sp,
    )
    Spacer(Modifier.height(8.dp))
    ExtrasField(stringResource(R.string.extras_message_name), name) { name = it }
    Spacer(Modifier.height(8.dp))
    ExtrasField(stringResource(R.string.extras_message_email), email) { email = it }
    Spacer(Modifier.height(8.dp))
    ExtrasField(stringResource(R.string.extras_message_body), body, minLines = 4) { body = it }
    Spacer(Modifier.height(12.dp))
    Text(
        stringResource(if (sending) R.string.extras_message_sending else R.string.extras_message_submit),
        color = c.bg,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(lookCorner())
            .background(if (sending) c.muted else c.primary)
            .clickable {
                if (!sending) vm.submitHelpImprove(name, email, body)
            }
            .padding(vertical = 14.dp),
    )
    if (vm.helpImproveThanks) {
        ExtrasThanksDialog(theme) { vm.dismissHelpImproveThanks() }
    }
}

@Composable
private fun ExtrasThanksDialog(
    theme: com.madlauncher.ui.theme.MadThemeSpec,
    onDismiss: () -> Unit,
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(lookCorner())
                .background(theme.colors.card)
                .padding(16.dp),
        ) {
            Text(
                stringResource(R.string.extras_message_thanks_title),
                color = theme.colors.fg,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.extras_message_thanks_body),
                color = theme.colors.muted,
                fontSize = 14.sp,
            )
            Spacer(Modifier.height(16.dp))
            DialogButton(
                label = stringResource(R.string.extras_message_thanks_ok),
                primary = true,
                onClick = onDismiss,
                theme = theme,
            )
        }
    }
}

@Composable
private fun ExtrasField(
    hint: String,
    value: String,
    minLines: Int = 1,
    onChange: (String) -> Unit,
) {
    val c = LocalMadTheme.current.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(lookCorner())
            .background(c.bg)
            .border(1.dp, c.border, lookCorner())
            .padding(10.dp),
    ) {
        BasicTextField(
            value = value,
            onValueChange = onChange,
            textStyle = androidx.compose.ui.text.TextStyle(color = c.fg, fontSize = 13.sp),
            cursorBrush = SolidColor(c.primary),
            minLines = minLines,
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                if (value.isEmpty()) Text(hint, color = c.muted, fontSize = 13.sp)
                inner()
            },
        )
    }
}

@Composable
private fun settingsLook() = currentLookChrome()

@Composable
private fun HubRow(title: String, subtitle: String, onClick: () -> Unit) {
    val theme = LocalMadTheme.current
    val chrome = settingsLook()
    val shape = RoundedCornerShape(chrome.rowRadius)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (chrome.hairline) Color.Transparent
                else chrome.fill.copy(alpha = chrome.fill.alpha.coerceIn(0.35f, 0.96f)),
            )
            .then(
                if (chrome.hairline) {
                    Modifier.drawBehind {
                        drawLine(
                            color = theme.colors.fg.copy(alpha = 0.18f),
                            start = androidx.compose.ui.geometry.Offset(0f, size.height - 1f),
                            end = androidx.compose.ui.geometry.Offset(size.width, size.height - 1f),
                            strokeWidth = 1f,
                        )
                    }
                } else if (chrome.borderWidth > 0.dp && chrome.border.alpha > 0.01f) {
                    Modifier.border(chrome.borderWidth, chrome.border, shape)
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
    ) {
        Text(title, color = theme.colors.fg, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyLarge, fontFamily = chrome.font)
        Text(subtitle, color = theme.colors.muted, style = MaterialTheme.typography.bodyMedium, fontFamily = chrome.font)
    }
}

@Composable
internal fun SectionLabel(text: String) {
    val chrome = settingsLook()
    val lookNow = com.madlauncher.AppearanceBridge.settings
    val pixelLabel = lookNow.madLookChosen && (lookNow.madLook == com.madlauncher.data.MadLookId.SIGNAL || lookNow.madLook == com.madlauncher.data.MadLookId.BIT_8)
    val shown = if (chrome.hairline) text else if (pixelLabel) text.uppercase() else text
    Text(
        shown,
        color = LocalMadTheme.current.colors.muted,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        fontFamily = chrome.font,
        letterSpacing = if (shown == text.uppercase()) 1.4.sp else 0.4.sp,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
    )
}

@Composable
private fun SegmentedRow(labels: List<String>, selected: Int, onPick: (Int) -> Unit) {
    val chrome = settingsLook()
    val c = LocalMadTheme.current.colors
    val shape = RoundedCornerShape(chrome.rowRadius)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        labels.forEachIndexed { idx, label ->
            Text(
                label,
                color = if (idx == selected) c.fg else c.muted,
                style = MaterialTheme.typography.bodyLarge,
                fontFamily = chrome.font,
                modifier = Modifier
                    .clip(shape)
                    .background(if (idx == selected) c.primary.copy(alpha = 0.35f) else c.secondary.copy(alpha = 0.55f))
                    .clickable { onPick(idx) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            )
        }
    }
}

private val sliderScrollUnlocked = mutableStateOf(false)

/** Set while a finger is down on a [MadSlider], so the parent list does not take the drag. */
val LocalSliderScrollLock = staticCompositionLocalOf { sliderScrollUnlocked }

@Composable
fun SliderScrollColumn(
    modifier: Modifier = Modifier,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable ColumnScope.() -> Unit,
) {
    val lock = remember { mutableStateOf(false) }
    CompositionLocalProvider(LocalSliderScrollLock provides lock) {
        Column(
            modifier = modifier.verticalScroll(rememberScrollState(), enabled = !lock.value),
            verticalArrangement = verticalArrangement,
            content = content,
        )
    }
}

@Composable
fun MadSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val lock = LocalSliderScrollLock.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    SideEffect {
        if (pressed) lock.value = true
    }
    DisposableEffect(pressed) {
        if (!pressed) lock.value = false
        onDispose { lock.value = false }
    }
    val start = valueRange.start
    val end = valueRange.endInclusive
    val safeEnd = if (end > start) end else start + 0.001f
    Slider(
        value = value.coerceIn(start, safeEnd),
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        onValueChangeFinished = onValueChangeFinished,
        valueRange = start..safeEnd,
        steps = steps,
        interactionSource = interaction,
    )
}

@Composable
private fun RangeSlider(
    id: SettingId,
    value: Float,
    min: Float,
    max: Float,
    onFinished: () -> Unit = {},
    onChange: (Float) -> Unit,
) {
    val chrome = settingsLook()
    SettingTarget(id) {
        Text(stringResource(id.title), color = LocalMadTheme.current.colors.fg, style = MaterialTheme.typography.bodyLarge, fontFamily = chrome.font)
        MadSlider(
            value = value,
            onValueChange = onChange,
            onValueChangeFinished = onFinished,
            valueRange = min..max,
        )
    }
}

@Composable
private fun AlphaSlider(
    id: SettingId,
    value: Float,
    onFinished: () -> Unit = {},
    onChange: (Float) -> Unit,
) {
    SettingTarget(id) {
        Text(stringResource(id.title), color = LocalMadTheme.current.colors.fg, style = MaterialTheme.typography.bodyLarge)
        MadSlider(
            value = value,
            onValueChange = onChange,
            onValueChangeFinished = onFinished,
            valueRange = 0f..1f,
        )
    }
}

@Composable
private fun ToggleRow(id: SettingId, checked: Boolean, onToggle: () -> Unit) {
    val chrome = settingsLook()
    SettingTarget(id) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(id.title),
                color = LocalMadTheme.current.colors.fg,
                style = MaterialTheme.typography.bodyLarge,
                fontFamily = chrome.font,
                modifier = Modifier.weight(1f),
            )
            MadSwitch(checked = checked, onCheckedChange = { onToggle() })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRowPicker(
    items: List<GestureActionId>,
    selected: GestureActionId,
    experimental: Boolean = false,
    onPick: (GestureActionId) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEach { item ->
            Text(
                gestureActionLabel(item, experimental),
                style = MaterialTheme.typography.bodyLarge,
                color = if (item == selected) LocalMadTheme.current.colors.fg else LocalMadTheme.current.colors.muted,
                modifier = Modifier
                    .clip(lookCorner())
                    .background(if (item == selected) LocalMadTheme.current.colors.primary.copy(alpha = 0.3f) else Color.Transparent)
                    .clickable { onPick(item) }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun gestureLabel(gesture: GestureId): String = when (gesture) {
    GestureId.SWIPE_UP -> stringResource(R.string.gesture_swipe_up)
    GestureId.SWIPE_DOWN -> stringResource(R.string.gesture_swipe_down)
    GestureId.DOUBLE_TAP -> stringResource(R.string.gesture_double_tap)
    GestureId.TWO_FINGER_UP -> stringResource(R.string.gesture_two_finger_up)
    GestureId.TWO_FINGER_DOWN -> stringResource(R.string.gesture_two_finger_down)
    GestureId.PINCH_IN -> stringResource(R.string.gesture_pinch_in)
    GestureId.PINCH_OUT -> stringResource(R.string.gesture_pinch_out)
    GestureId.TAP_HOME -> stringResource(R.string.gesture_tap_home)
}

@Composable
private fun gestureActionLabel(action: GestureActionId, experimental: Boolean): String = when (action) {
    GestureActionId.NONE -> stringResource(R.string.gesture_action_none)
    GestureActionId.APP_DRAWER -> stringResource(R.string.gesture_action_app_drawer)
    GestureActionId.SEARCH -> stringResource(R.string.gesture_action_search)
    GestureActionId.NOTIFICATIONS -> if (experimental) {
        stringResource(R.string.gesture_action_messages)
    } else {
        stringResource(R.string.gesture_action_notifications)
    }
    GestureActionId.SYSTEM_APPS -> stringResource(R.string.gesture_action_system_apps)
    GestureActionId.QUICK_SETTINGS -> stringResource(R.string.gesture_action_quick_settings)
    GestureActionId.RECENTS -> stringResource(R.string.gesture_action_recents)
    GestureActionId.CUSTOMIZE -> stringResource(R.string.gesture_action_customize)
    GestureActionId.LOCK_SCREEN -> stringResource(R.string.gesture_action_lock_screen)
}

@Composable
private fun navPlacementLabel(placement: NavShortcutPlacement): String = when (placement) {
    NavShortcutPlacement.NAV_LEFT -> stringResource(R.string.settings_nav_left)
    NavShortcutPlacement.NAV_RIGHT -> stringResource(R.string.settings_nav_right)
    NavShortcutPlacement.SHADE -> stringResource(R.string.settings_nav_shade)
    NavShortcutPlacement.OFF -> stringResource(R.string.settings_nav_off)
}

@Composable
private fun navKindLabel(kind: NavShortcutKind, experimental: Boolean): String = when (kind) {
    NavShortcutKind.NOTIFICATIONS -> if (experimental) {
        stringResource(R.string.nav_shortcut_messages)
    } else {
        stringResource(R.string.nav_shortcut_notifications)
    }
    NavShortcutKind.SYSTEM_APPS -> stringResource(R.string.nav_shortcut_system_apps)
    NavShortcutKind.QUICK_SETTINGS -> stringResource(R.string.nav_shortcut_quick_settings)
}
