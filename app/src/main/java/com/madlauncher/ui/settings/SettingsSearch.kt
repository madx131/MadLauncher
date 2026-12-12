package com.madlauncher.ui.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.madlauncher.R
import com.madlauncher.ui.theme.LocalMadTheme
import kotlinx.coroutines.delay

/** The setting Search settings just opened. The page it lives on scrolls to it and flashes it once. */
internal object SettingsFocus {
    var target by mutableStateOf<SettingId?>(null)
        private set

    fun request(id: SettingId) {
        target = id
    }

    fun clear(id: SettingId? = null) {
        if (id == null || target == id) target = null
    }
}

/**
 * Marks a group of controls as one searchable setting. When Search settings opened this setting,
 * the page scrolls it into view and highlights it for a moment. Wrap the label, control and hint
 * together; the highlight covers all of them.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SettingTarget(
    id: SettingId,
    modifier: Modifier = Modifier,
    spacing: Dp = 8.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val requester = remember { BringIntoViewRequester() }
    val glow = remember { Animatable(0f) }
    val focused = SettingsFocus.target == id
    LaunchedEffect(focused) {
        if (!focused) return@LaunchedEffect
        delay(350) // let the page finish laying out
        runCatching { requester.bringIntoView() }
        repeat(3) {
            glow.animateTo(1f, tween(260))
            glow.animateTo(0.2f, tween(260))
        }
        glow.animateTo(0f, tween(450))
        SettingsFocus.clear(id)
    }
    val tint = LocalMadTheme.current.colors.primary
    Column(
        modifier = modifier
            .bringIntoViewRequester(requester)
            .drawBehind {
                val a = glow.value
                if (a > 0f) {
                    drawRoundRect(
                        color = tint.copy(alpha = 0.34f * a),
                        cornerRadius = CornerRadius(10.dp.toPx()),
                    )
                }
            },
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}

/** Hub section a page is listed under. */
internal fun settingsSectionRes(route: SettingsRoute): Int = when (route) {
    SettingsRoute.HUB,
    SettingsRoute.THEMES,
    SettingsRoute.THEME_PRESETS,
    SettingsRoute.THEME_STYLE,
    SettingsRoute.THEME_ACTION_BOX,
    SettingsRoute.THEME_COLORS,
    SettingsRoute.THEME_TRANSPARENCY,
    SettingsRoute.THEME_MOTION,
    SettingsRoute.ICONS,
    SettingsRoute.FONTS,
    -> R.string.settings_hub_section_look
    SettingsRoute.THEME_HOME,
    SettingsRoute.THEME_DRAWER,
    SettingsRoute.EDIT_DOCKS,
    SettingsRoute.GESTURES,
    SettingsRoute.NAV_SHORTCUTS,
    -> R.string.settings_hub_section_home
    SettingsRoute.GLANCE,
    SettingsRoute.MULTI,
    -> R.string.settings_hub_section_widgets
    SettingsRoute.ACTION_BOX_COMMANDS,
    SettingsRoute.ACTION_BOX_COMMAND_EDIT,
    -> R.string.settings_hub_section_search
    SettingsRoute.PERMISSIONS,
    SettingsRoute.EXTRAS,
    SettingsRoute.SOCIAL_BROWSER,
    SettingsRoute.SOCIAL_BROWSER_ABSENT,
    SettingsRoute.CHATS,
    SettingsRoute.SHARE_APK,
    SettingsRoute.ABOUT,
    -> R.string.settings_hub_section_phone
}

/** Header text of a page. The command editor's title depends on what is being edited, so it has none. */
internal fun settingsPageTitleRes(route: SettingsRoute): Int? = when (route) {
    SettingsRoute.HUB -> R.string.settings_route_hub
    SettingsRoute.THEMES -> R.string.settings_route_themes
    SettingsRoute.THEME_PRESETS -> R.string.theme_presets_title
    SettingsRoute.THEME_STYLE -> R.string.mad_look_title
    SettingsRoute.THEME_ACTION_BOX -> R.string.theme_menu_action_box
    SettingsRoute.THEME_COLORS -> R.string.theme_menu_colors
    SettingsRoute.THEME_TRANSPARENCY -> R.string.theme_menu_transparency
    SettingsRoute.THEME_MOTION -> R.string.theme_menu_motion
    SettingsRoute.THEME_HOME -> R.string.theme_menu_home
    SettingsRoute.THEME_DRAWER -> R.string.settings_app_drawer
    SettingsRoute.ICONS -> R.string.settings_route_icons
    SettingsRoute.GESTURES -> R.string.settings_route_gestures
    SettingsRoute.FONTS -> R.string.settings_route_fonts
    SettingsRoute.NAV_SHORTCUTS -> R.string.settings_route_nav_shortcuts
    SettingsRoute.PERMISSIONS -> R.string.settings_route_permissions
    SettingsRoute.EDIT_DOCKS -> R.string.settings_route_edit_docks
    SettingsRoute.ACTION_BOX_COMMANDS -> R.string.action_box_commands_title
    SettingsRoute.ACTION_BOX_COMMAND_EDIT -> null
    SettingsRoute.EXTRAS -> R.string.settings_route_extras
    SettingsRoute.SOCIAL_BROWSER -> R.string.settings_route_social_browser
    SettingsRoute.SOCIAL_BROWSER_ABSENT -> R.string.settings_route_social_browser_absent
    SettingsRoute.SHARE_APK -> R.string.settings_route_share_apk
    SettingsRoute.ABOUT -> R.string.settings_route_about
    SettingsRoute.GLANCE -> R.string.settings_route_glance
    SettingsRoute.CHATS -> R.string.settings_route_chats
    SettingsRoute.MULTI -> R.string.settings_route_multi
}

/**
 * Where a page sits: hub section, then the pages above it (Extras for Chats), then the page.
 * Themes is left out so the path reads Look > Icons, as the hub does.
 */
internal fun settingsPagePathRes(route: SettingsRoute): List<Int> {
    val chain = ArrayList<SettingsRoute>()
    var at: SettingsRoute? = route
    while (at != null && at != SettingsRoute.HUB && at != SettingsRoute.THEMES) {
        chain.add(0, at)
        at = SettingsBackStack.parent(at, fromActionBox = false, independentActionBox = false)
    }
    return listOf(settingsSectionRes(route)) + chain.mapNotNull { settingsPageTitleRes(it) }
}

/** Resource ids of the path segments, e.g. Look, Icons for [SettingId.ICON_SIZE]. */
internal fun SettingId.pathRes(): List<Int> = settingsPagePathRes(route) + listOfNotNull(group)
