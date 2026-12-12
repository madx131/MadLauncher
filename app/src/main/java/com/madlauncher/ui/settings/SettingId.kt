package com.madlauncher.ui.settings

import androidx.annotation.StringRes
import com.madlauncher.R
import com.madlauncher.data.EdgeSide
import com.madlauncher.data.GestureId
import com.madlauncher.data.NavShortcutKind

/**
 * Every individual setting that Launcher settings search can find, in one place.
 *
 * A row on a settings page marks itself with [SettingTarget] (or one of the row helpers that take
 * a [SettingId]). Search is built from this list, so a setting that has an entry here is found by
 * its title, summary and [keywords], shown with its path, and scrolled to and highlighted when
 * opened. [SettingsIndexTest] fails when an entry is missing from the index or is not on a page.
 *
 * [route] is the page that shows the setting. [group] is an optional sub-heading on that page
 * (for example the left dock) that is added to the path.
 */
internal enum class SettingId(
    val route: SettingsRoute,
    @StringRes val title: Int,
    @StringRes val summary: Int? = null,
    @StringRes val group: Int? = null,
    val keywords: String = "",
    /** Only on the page while Extras > Extra search tools is on. */
    val advancedOnly: Boolean = false,
) {
    // Look > Search sheet
    ACTION_BOX_LIGHT(SettingsRoute.THEME_ACTION_BOX, R.string.action_box_theme_light, R.string.theme_action_box_hint, null,
        "light dark action box search sheet look"),

    // Look > Looks
    MENU_SHAPE(SettingsRoute.THEME_STYLE, R.string.theme_mix_menu, null, null,
        "menu shape corners round square stepped chamfer bloom paper long-press rows"),
    WIDGET_SHAPE(SettingsRoute.THEME_STYLE, R.string.theme_style_widgets, null, null,
        "widget widgets shape corners madglance cards"),
    LOOK_WINDOW_CORNERS(SettingsRoute.THEME_STYLE, R.string.theme_mix_window_corners, R.string.theme_mix_hint, R.string.theme_mix_heading,
        "radius round sheets windows mix custom"),
    LOOK_ROW_CORNERS(SettingsRoute.THEME_STYLE, R.string.theme_mix_row_corners, R.string.theme_mix_hint, R.string.theme_mix_heading,
        "radius round rows buttons mix custom"),
    LOOK_FILL(SettingsRoute.THEME_STYLE, R.string.theme_mix_fill, R.string.theme_mix_hint, R.string.theme_mix_heading,
        "opacity transparency background mix custom"),
    LOOK_SHADOW(SettingsRoute.THEME_STYLE, R.string.theme_mix_shadow, R.string.theme_mix_hint, R.string.theme_mix_heading,
        "elevation depth mix custom"),
    LOOK_BORDER(SettingsRoute.THEME_STYLE, R.string.theme_mix_border, R.string.theme_mix_hint, R.string.theme_mix_heading,
        "border outline edge hairline line accent none mix custom"),
    LOOK_RESET(SettingsRoute.THEME_STYLE, R.string.theme_mix_reset, R.string.theme_mix_hint, R.string.theme_mix_heading,
        "reset undo default restore mix custom"),

    // Look > Colors
    COLOR_SOURCE(SettingsRoute.THEME_COLORS, R.string.settings_section_palette, R.string.settings_palette_hint, null,
        "system wallpaper black white bw mono your colors dynamic material palette theme"),
    COLOR_LAUNCHER(SettingsRoute.THEME_COLORS, R.string.color_section_launcher, null, null,
        "accent text ink buttons muted card background primary highlight"),
    PILL_COLOR(SettingsRoute.THEME_COLORS, R.string.action_box_pill_color, R.string.action_box_pill_color_sub, R.string.action_box_pill_colors,
        "action box pill dock search field background colour"),
    PILL_BORDER(SettingsRoute.THEME_COLORS, R.string.action_box_pill_border, R.string.action_box_pill_border_sub, R.string.action_box_pill_colors,
        "action box pill outline edge colour"),
    PILL_TEXT_COLOR(SettingsRoute.THEME_COLORS, R.string.action_box_text_color, R.string.action_box_text_color_sub, R.string.action_box_pill_colors,
        "action box pill icons font colour"),
    GLANCE_COLORS(SettingsRoute.THEME_COLORS, R.string.settings_find_glance_colors, null, null,
        "madglance glance clock date weather stats badges battery colour element"),

    // Look > Transparency
    BLUR_SEARCH(SettingsRoute.THEME_TRANSPARENCY, R.string.theme_blur_search, null, null,
        "blur frosted glass action box background"),
    ALPHA_WINDOWS(SettingsRoute.THEME_TRANSPARENCY, R.string.settings_alpha_windows, null, null,
        "opacity transparency alpha sheets menus"),
    ALPHA_DRAWER(SettingsRoute.THEME_TRANSPARENCY, R.string.settings_alpha_app_drawer, null, null,
        "opacity transparency alpha apps list"),
    ALPHA_DOCK(SettingsRoute.THEME_TRANSPARENCY, R.string.settings_alpha_dock, null, null,
        "opacity transparency alpha bottom bar"),
    ALPHA_WIDGETS(SettingsRoute.THEME_TRANSPARENCY, R.string.settings_alpha_widgets, null, null,
        "opacity transparency alpha madglance glance"),
    ALPHA_NEWS(SettingsRoute.THEME_TRANSPARENCY, R.string.settings_alpha_news, null, null,
        "opacity transparency alpha news page"),

    // Look > Motion
    PAGE_EFFECT(SettingsRoute.THEME_MOTION, R.string.settings_section_page_switching, R.string.theme_motion_hint, null,
        "slide fade stack cube depth book fall swipe animation transition effect"),
    INFINITE_PAGES(SettingsRoute.THEME_MOTION, R.string.settings_infinite_home_pages, R.string.settings_infinite_home_pages_hint, null,
        "loop wrap around endless circular pages"),

    // Look > Icons
    ICON_SHAPE(SettingsRoute.ICONS, R.string.settings_section_shape, null, null,
        "icons round squircle circle square teardrop hexagon diamond adaptive stepped chamfer"),
    ICON_FINISH(SettingsRoute.ICONS, R.string.settings_section_icon_finish, null, null,
        "plain shine rivet e-ink eink gloss icons look"),
    ICON_STYLE(SettingsRoute.ICONS, R.string.settings_section_icon_style, R.string.settings_icon_style_hint, null,
        "icon style import design designer custom pixel art"),
    ICON_SIZE(SettingsRoute.ICONS, R.string.settings_icon_size, R.string.settings_icon_size_hint, null,
        "icons bigger smaller large small home screen"),
    SYNC_DOCK_ICONS(SettingsRoute.ICONS, R.string.settings_sync_dock_icons, R.string.settings_sync_dock_icons_hint, null,
        "dock same size match home icons"),
    ICON_LABEL_SIZE(SettingsRoute.ICONS, R.string.settings_icon_label_size, R.string.settings_icon_label_hint, null,
        "icon names text font size app name labels"),
    ICON_BG_ALPHA(SettingsRoute.ICONS, R.string.settings_alpha_icon_bg, R.string.settings_icon_bg_hint, null,
        "icon background plate opacity transparency"),
    FOLDER_VIEW(SettingsRoute.ICONS, R.string.settings_folders, null, null,
        "folder grid stack badge groups"),
    BADGE_STYLE(SettingsRoute.ICONS, R.string.settings_section_badges, null, null,
        "notification dot number count unread off"),
    SEARCH_MARKS(SettingsRoute.ICONS, R.string.action_box_show_marks, R.string.action_box_show_marks_sub, null,
        "green blue check marks bang action box search icons"),
    ICON_PACK(SettingsRoute.ICONS, R.string.settings_section_icon_pack, null, null,
        "pack theme third party default reset"),

    // Look > Fonts
    FONT_CHOICE(SettingsRoute.FONTS, R.string.settings_font_label, R.string.theme_font_hint, null,
        "typeface type face system paper glass signal ink shelf bloom bit pixel serif mono"),
    FONT_FILE(SettingsRoute.FONTS, R.string.settings_font_choose, null, null,
        "custom file ttf otf import your own"),

    // Home > Home screen
    HOME_STYLE(SettingsRoute.THEME_HOME, R.string.home_style_title, R.string.home_style_settings_hint, null,
        "pages smart organizer layout rebuild drawer"),
    PAGE_GRID(SettingsRoute.THEME_HOME, R.string.settings_section_page_grid, R.string.settings_page_grid_hint, null,
        "columns rows grid size cells icons per page"),
    LANDSCAPE_ROTATE(SettingsRoute.THEME_HOME, R.string.settings_landscape_rotate, R.string.settings_landscape_rotate_hint, null,
        "rotate sideways horizontal screen orientation"),

    // Home > App drawer
    DRAWER_SHAPE(SettingsRoute.THEME_DRAWER, R.string.theme_style_drawer, null, null,
        "corners shape round square"),
    DRAWER_LAYOUT(SettingsRoute.THEME_DRAWER, R.string.theme_drawer_layout, null, null,
        "list grid columns 4 5 6"),
    DRAWER_SORT(SettingsRoute.THEME_DRAWER, R.string.theme_drawer_sort, null, null,
        "order alphabetical a-z z-a most used"),

    // Home > Docks
    DOCK_APPS_BUTTON(SettingsRoute.EDIT_DOCKS, R.string.dock_apps_button, null, R.string.dock_bottom,
        "app drawer button all apps"),
    DOCK_ACTION_BOX(SettingsRoute.EDIT_DOCKS, R.string.dock_action_box, null, R.string.dock_bottom,
        "action box pill search show hide"),
    DOCK_MATCH_ICONS(SettingsRoute.EDIT_DOCKS, R.string.dock_match_icons, R.string.dock_match_icons_hint, R.string.dock_bottom,
        "same size follow home icons"),
    DOCK_HEIGHT(SettingsRoute.EDIT_DOCKS, R.string.dock_height, null, R.string.dock_bottom,
        "bar thickness taller shorter"),
    DOCK_ICON_SIZE(SettingsRoute.EDIT_DOCKS, R.string.dock_icon_size, null, R.string.dock_bottom,
        "icons bigger smaller"),
    DOCK_SECOND_ROW(SettingsRoute.EDIT_DOCKS, R.string.dock_second_row, R.string.dock_second_row_hint, R.string.dock_bottom,
        "hidden extra row swipe reveal more apps"),
    DOCK_VISIBILITY(SettingsRoute.EDIT_DOCKS, R.string.dock_visibility, R.string.dock_auto_hide_hint, R.string.dock_bottom,
        "always show auto hide automatic"),
    DOCK_LEFT_ENABLED(SettingsRoute.EDIT_DOCKS, R.string.dock_enabled, null, R.string.dock_left,
        "add side dock edge panel on off"),
    DOCK_LEFT_MATCH_ICONS(SettingsRoute.EDIT_DOCKS, R.string.dock_match_icons, R.string.dock_match_icons_hint, R.string.dock_left,
        "same size follow home icons"),
    DOCK_LEFT_WIDTH(SettingsRoute.EDIT_DOCKS, R.string.dock_width, null, R.string.dock_left,
        "thickness wider narrower"),
    DOCK_LEFT_ICON_SIZE(SettingsRoute.EDIT_DOCKS, R.string.dock_icon_size, null, R.string.dock_left,
        "icons bigger smaller"),
    DOCK_LEFT_VISIBILITY(SettingsRoute.EDIT_DOCKS, R.string.dock_visibility, R.string.dock_auto_hide_hint, R.string.dock_left,
        "always show auto hide automatic"),
    DOCK_LEFT_OVER_APPS(SettingsRoute.EDIT_DOCKS, R.string.dock_show_over_apps, R.string.dock_show_over_apps_hint, R.string.dock_left,
        "overlay on top of apps draw over permission"),
    DOCK_RIGHT_ENABLED(SettingsRoute.EDIT_DOCKS, R.string.dock_enabled, null, R.string.dock_right,
        "add side dock edge panel on off"),
    DOCK_RIGHT_MATCH_ICONS(SettingsRoute.EDIT_DOCKS, R.string.dock_match_icons, R.string.dock_match_icons_hint, R.string.dock_right,
        "same size follow home icons"),
    DOCK_RIGHT_WIDTH(SettingsRoute.EDIT_DOCKS, R.string.dock_width, null, R.string.dock_right,
        "thickness wider narrower"),
    DOCK_RIGHT_ICON_SIZE(SettingsRoute.EDIT_DOCKS, R.string.dock_icon_size, null, R.string.dock_right,
        "icons bigger smaller"),
    DOCK_RIGHT_VISIBILITY(SettingsRoute.EDIT_DOCKS, R.string.dock_visibility, R.string.dock_auto_hide_hint, R.string.dock_right,
        "always show auto hide automatic"),
    DOCK_RIGHT_OVER_APPS(SettingsRoute.EDIT_DOCKS, R.string.dock_show_over_apps, R.string.dock_show_over_apps_hint, R.string.dock_right,
        "overlay on top of apps draw over permission"),
    DOCK_TOP_ENABLED(SettingsRoute.EDIT_DOCKS, R.string.dock_enabled, null, R.string.dock_top,
        "add edge panel on off"),
    DOCK_TOP_MATCH_ICONS(SettingsRoute.EDIT_DOCKS, R.string.dock_match_icons, R.string.dock_match_icons_hint, R.string.dock_top,
        "same size follow home icons"),
    DOCK_TOP_HEIGHT(SettingsRoute.EDIT_DOCKS, R.string.dock_height, null, R.string.dock_top,
        "thickness taller shorter"),
    DOCK_TOP_ICON_SIZE(SettingsRoute.EDIT_DOCKS, R.string.dock_icon_size, null, R.string.dock_top,
        "icons bigger smaller"),
    DOCK_TOP_VISIBILITY(SettingsRoute.EDIT_DOCKS, R.string.dock_visibility, R.string.dock_auto_hide_hint, R.string.dock_top,
        "always show auto hide automatic"),

    // Home > Gestures
    LOCK_LAYOUT(SettingsRoute.GESTURES, R.string.gesture_lock_layout, null, null,
        "lock home screen layout prevent moving dragging icons"),
    LONG_PRESS_DELAY(SettingsRoute.GESTURES, R.string.gesture_long_press, null, null,
        "hold press time duration milliseconds icon", advancedOnly = true),
    DRAG_DISTANCE(SettingsRoute.GESTURES, R.string.gesture_drag_distance, null, null,
        "drag slop threshold icon move", advancedOnly = true),
    LANDSCAPE_GESTURES(SettingsRoute.GESTURES, R.string.gesture_landscape_enabled, R.string.gesture_landscape_enabled_hint, null,
        "sideways horizontal rotate swipe"),
    GESTURE_SWIPE_UP(SettingsRoute.GESTURES, R.string.gesture_swipe_up, null, null,
        "action app drawer search notifications quick settings recents lock"),
    GESTURE_SWIPE_DOWN(SettingsRoute.GESTURES, R.string.gesture_swipe_down, null, null,
        "action app drawer search notifications quick settings recents lock"),
    GESTURE_DOUBLE_TAP(SettingsRoute.GESTURES, R.string.gesture_double_tap, null, null,
        "action lock screen search notifications quick settings recents"),
    GESTURE_TWO_FINGER_UP(SettingsRoute.GESTURES, R.string.gesture_two_finger_up, null, null,
        "action two fingers app drawer search notifications quick settings recents lock"),
    GESTURE_TWO_FINGER_DOWN(SettingsRoute.GESTURES, R.string.gesture_two_finger_down, null, null,
        "action two fingers app drawer search notifications quick settings recents lock"),
    GESTURE_PINCH_IN(SettingsRoute.GESTURES, R.string.gesture_pinch_in, null, null,
        "action zoom out fingers recents customize"),
    GESTURE_PINCH_OUT(SettingsRoute.GESTURES, R.string.gesture_pinch_out, null, null,
        "action zoom in fingers recents customize"),

    // Home > Nav shortcuts
    NAV_ENABLED(SettingsRoute.NAV_SHORTCUTS, R.string.settings_experimental_nav_shortcuts, R.string.settings_nav_a11y_remark, null,
        "navigation bar buttons accessibility on off turn on"),
    NAV_NOTIFICATIONS(SettingsRoute.NAV_SHORTCUTS, R.string.nav_shortcut_notifications, null, null,
        "navigation bar button messages shade left right side"),
    NAV_SYSTEM_APPS(SettingsRoute.NAV_SHORTCUTS, R.string.nav_shortcut_system_apps, null, null,
        "navigation bar button system apps settings left right side"),
    NAV_QUICK_SETTINGS(SettingsRoute.NAV_SHORTCUTS, R.string.nav_shortcut_quick_settings, null, null,
        "navigation bar button quick settings tiles wifi left right side"),

    // Widgets > MadGlance
    GLANCE_ELEMENTS(SettingsRoute.GLANCE, R.string.glance_elements, null, null,
        "clock date weather stats badges battery unread show hide turn on off pieces style font size colour color element"),
    GLANCE_PLACE_SEPARATE(SettingsRoute.GLANCE, R.string.glance_place_separate, null, null,
        "add place separate single piece widget home page"),
    GLANCE_BACKGROUND(SettingsRoute.GLANCE, R.string.glance_background, R.string.glance_background_sub, null,
        "card plate colour color"),
    GLANCE_ALPHA(SettingsRoute.GLANCE, R.string.glance_alpha, null, null,
        "opacity transparency background"),

    // Widgets > Multi widget
    MULTI_BACKGROUND(SettingsRoute.MULTI, R.string.glance_background, R.string.glance_background_sub, null,
        "multi widget card plate colour color"),
    MULTI_ALPHA(SettingsRoute.MULTI, R.string.glance_alpha, null, null,
        "multi widget opacity transparency background"),

    // Search > Action Box
    PILL_SIZE(SettingsRoute.ACTION_BOX_COMMANDS, R.string.action_box_pill_size, null, null,
        "action box pill bigger smaller scale dock"),
    PILL_FONT_SIZE(SettingsRoute.ACTION_BOX_COMMANDS, R.string.action_box_pill_font_size, null, null,
        "action box pill text bigger smaller scale"),
    PILL_FONT(SettingsRoute.ACTION_BOX_COMMANDS, R.string.action_box_pill_font, null, null,
        "action box pill default serif mono typeface"),
    PILL_BUTTONS(SettingsRoute.ACTION_BOX_COMMANDS, R.string.action_box_pill_buttons, null, null,
        "action box pill end start split mic settings side"),
    PILL_MIC(SettingsRoute.ACTION_BOX_COMMANDS, R.string.action_box_pill_show_mic, R.string.action_box_pill_show_mic_sub, null,
        "action box voice microphone speech"),
    PILL_SETTINGS_BUTTON(SettingsRoute.ACTION_BOX_COMMANDS, R.string.action_box_pill_show_settings, R.string.action_box_pill_show_settings_sub, null,
        "action box gear cog button"),
    SEARCH_ENGINE(SettingsRoute.ACTION_BOX_COMMANDS, R.string.action_box_search_engine, null, null,
        "web duckduckgo ddg google bing brave bangs optional modules"),
    HELP_WINDOW(SettingsRoute.ACTION_BOX_COMMANDS, R.string.settings_experimental_help_window, R.string.settings_experimental_help_window_off, null,
        "help menu window question mark tips"),

    // Phone > Extras
    ADVANCED_TOOLS(SettingsRoute.EXTRAS, R.string.extras_advanced, R.string.extras_advanced_sub, null,
        "advanced extra search tools bang edit command words experimental more options"),
    MAD_RECENTS(SettingsRoute.EXTRAS, R.string.settings_experimental_mad_recents, R.string.settings_experimental_mad_recents_off, null,
        "recent apps overview pinch usage access experimental", advancedOnly = true),
    RUN_SETUP(SettingsRoute.EXTRAS, R.string.extras_run_setup, R.string.extras_run_setup_sub, null,
        "setup wizard again permissions first run welcome"),
    LANGUAGE(SettingsRoute.EXTRAS, R.string.extras_language_section, R.string.extras_language_follows_system, null,
        "translation hebrew russian english locale"),
    SEND_MESSAGE(SettingsRoute.EXTRAS, R.string.extras_message_section, null, null,
        "bug report feedback contact developer write to us"),

    // Phone > Extras > Chats
    CHATS_FROM_NOTIFICATIONS(SettingsRoute.CHATS, R.string.chats_from_notifications, R.string.chats_from_notifications_hint, null,
        "learn chats groups people whatsapp telegram"),
    CHATS_ADD_LINK(SettingsRoute.CHATS, R.string.chats_add_link, null, null,
        "save chat link group invite name"),
    ;

    companion object {
        fun forGesture(gesture: GestureId): SettingId? = when (gesture) {
            GestureId.SWIPE_UP -> GESTURE_SWIPE_UP
            GestureId.SWIPE_DOWN -> GESTURE_SWIPE_DOWN
            GestureId.DOUBLE_TAP -> GESTURE_DOUBLE_TAP
            GestureId.TWO_FINGER_UP -> GESTURE_TWO_FINGER_UP
            GestureId.TWO_FINGER_DOWN -> GESTURE_TWO_FINGER_DOWN
            GestureId.PINCH_IN -> GESTURE_PINCH_IN
            GestureId.PINCH_OUT -> GESTURE_PINCH_OUT
            GestureId.TAP_HOME -> null
        }

        fun forNavKind(kind: NavShortcutKind): SettingId = when (kind) {
            NavShortcutKind.NOTIFICATIONS -> NAV_NOTIFICATIONS
            NavShortcutKind.SYSTEM_APPS -> NAV_SYSTEM_APPS
            NavShortcutKind.QUICK_SETTINGS -> NAV_QUICK_SETTINGS
        }
    }
}

/** The settings of one side dock. Over-apps exists on the left and right docks only. */
internal data class EdgeDockSettingIds(
    val enabled: SettingId,
    val matchIcons: SettingId,
    val size: SettingId,
    val iconSize: SettingId,
    val visibility: SettingId,
    val overApps: SettingId?,
)

internal fun EdgeSide.settingIds(): EdgeDockSettingIds = when (this) {
    EdgeSide.LEFT -> EdgeDockSettingIds(
        SettingId.DOCK_LEFT_ENABLED, SettingId.DOCK_LEFT_MATCH_ICONS, SettingId.DOCK_LEFT_WIDTH,
        SettingId.DOCK_LEFT_ICON_SIZE, SettingId.DOCK_LEFT_VISIBILITY, SettingId.DOCK_LEFT_OVER_APPS,
    )
    EdgeSide.RIGHT -> EdgeDockSettingIds(
        SettingId.DOCK_RIGHT_ENABLED, SettingId.DOCK_RIGHT_MATCH_ICONS, SettingId.DOCK_RIGHT_WIDTH,
        SettingId.DOCK_RIGHT_ICON_SIZE, SettingId.DOCK_RIGHT_VISIBILITY, SettingId.DOCK_RIGHT_OVER_APPS,
    )
    EdgeSide.TOP -> EdgeDockSettingIds(
        SettingId.DOCK_TOP_ENABLED, SettingId.DOCK_TOP_MATCH_ICONS, SettingId.DOCK_TOP_HEIGHT,
        SettingId.DOCK_TOP_ICON_SIZE, SettingId.DOCK_TOP_VISIBILITY, null,
    )
}
