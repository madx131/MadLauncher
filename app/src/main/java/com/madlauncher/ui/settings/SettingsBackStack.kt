package com.madlauncher.ui.settings

/** Nested settings routes. Nav shortcuts live on the hub. Social browser and MAD Recents live under Extras. */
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
            independentActionBox -> SettingsRoute.HUB
            fromActionBox -> null
            else -> SettingsRoute.EDIT_DOCKS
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
