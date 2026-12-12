package com.madlauncher.ui.settings

/**
 * Nested settings routes. Home screen and the app drawer also open from Themes;
 * that opener passes its own parent. Social browser and MAD Recents live under Extras.
 */
object SettingsBackStack {
    fun parent(
        route: SettingsRoute?,
        fromActionBox: Boolean,
        independentActionBox: Boolean,
    ): SettingsRoute? = when (route) {
        SettingsRoute.ACTION_BOX_COMMAND_EDIT -> SettingsRoute.ACTION_BOX_COMMANDS
        SettingsRoute.SOCIAL_BROWSER_ABSENT -> SettingsRoute.SOCIAL_BROWSER
        SettingsRoute.SOCIAL_BROWSER -> SettingsRoute.EXTRAS
        SettingsRoute.NAV_SHORTCUTS -> SettingsRoute.HUB
        SettingsRoute.SHARE_APK -> SettingsRoute.EXTRAS
        SettingsRoute.CHATS -> SettingsRoute.EXTRAS
        SettingsRoute.ACTION_BOX_COMMANDS -> when {
            fromActionBox && !independentActionBox -> null
            else -> SettingsRoute.HUB
        }
        SettingsRoute.THEME_PRESETS,
        SettingsRoute.THEME_STYLE,
        SettingsRoute.THEME_ACTION_BOX,
        SettingsRoute.THEME_COLORS,
        SettingsRoute.THEME_TRANSPARENCY,
        SettingsRoute.THEME_MOTION,
        SettingsRoute.THEME_HOME,
        SettingsRoute.THEME_DRAWER,
        SettingsRoute.FONTS,
        SettingsRoute.ICONS,
        -> SettingsRoute.THEMES
        SettingsRoute.HUB, null -> null
        else -> SettingsRoute.HUB
    }
}
