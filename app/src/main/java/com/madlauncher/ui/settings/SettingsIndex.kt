package com.madlauncher.ui.settings

/**
 * Pages Search settings can open. Command editing and the not-installed browser
 * list stay off the index; they are reached from a parent page.
 */
internal object SettingsIndex {
    val routes: Set<SettingsRoute> = SettingsRoute.entries.toSet() - setOf(
        SettingsRoute.HUB,
        SettingsRoute.ACTION_BOX_COMMAND_EDIT,
        SettingsRoute.SOCIAL_BROWSER_ABSENT,
    )

    /** Every individual setting the search can open. The list is [SettingId], so a new setting is found without editing this file. */
    val settings: List<SettingId> = SettingId.entries.toList()

    /** Extra words so a renamed or moved page is still found. Matched case-insensitively. */
    fun keywords(route: SettingsRoute): String = when (route) {
        SettingsRoute.THEMES ->
            "visuals look looks style styles color colors icon icons font fonts opacity transparency motion home drawer"
        SettingsRoute.THEME_PRESETS ->
            "themes theme preset presets whole mix your theme saved"
        SettingsRoute.THEME_STYLE ->
            "styles style looks look mad paper glass signal ink shelf bloom armour armor eink e-ink 8-bit 16-bit 32-bit 64-bit bit menu shape corners border shadow mix"
        SettingsRoute.THEME_ACTION_BOX ->
            "action box search sheet look pill font buttons mic colors light"
        SettingsRoute.THEME_COLORS ->
            "palette system wallpaper black white bw mono your colors accent pill madglance glance background"
        SettingsRoute.THEME_TRANSPARENCY ->
            "opacity alpha blur window windows drawer dock widgets news glass"
        SettingsRoute.THEME_MOTION ->
            "page swipe slide fade stack cube depth book fall infinite loop animation"
        SettingsRoute.THEME_HOME ->
            "home screen pages grid landscape portrait drawer style organizer"
        SettingsRoute.THEME_DRAWER ->
            "app drawer shape layout sort list grid alpha most used"
        SettingsRoute.ICONS ->
            "shape badge badges pack packs size label folder finish shine rivet adaptive squircle"
        SettingsRoute.FONTS ->
            "font typeface type face system serif mono file paper glass signal"
        SettingsRoute.GESTURES ->
            "swipe double tap pinch home lock layout drag landscape"
        SettingsRoute.NAV_SHORTCUTS ->
            "nav bar navigation buttons accessibility shortcuts recents shade"
        SettingsRoute.GLANCE ->
            "mad glance clock date weather stats badges widget background"
        SettingsRoute.MULTI ->
            "multi widget pages mad multi"
        SettingsRoute.EDIT_DOCKS ->
            "dock docks height icons auto-hide edge pill apps button"
        SettingsRoute.ACTION_BOX_COMMANDS ->
            "actionbox action box search pill font engine bang instant answers mic settings"
        SettingsRoute.PERMISSIONS ->
            "setup grants permission home notification accessibility contacts battery overlay"
        SettingsRoute.EXTRAS ->
            "advanced recents language message setup share experimental"
        SettingsRoute.SOCIAL_BROWSER ->
            "browser posts messages open in browser social"
        SettingsRoute.CHATS ->
            "chats messaging messages email"
        SettingsRoute.SHARE_APK ->
            "share apk qr download link"
        SettingsRoute.ABOUT ->
            "about version tour license"
        else -> ""
    }
}

/**
 * A query matches when every word of it is found in the title, subtitle or keywords, so
 * "icon size" finds Icon size and "dock left" finds the left dock's settings.
 */
internal fun settingsQueryMatches(
    title: String,
    subtitle: String,
    keywords: String,
    query: String,
): Boolean {
    val words = query.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (words.isEmpty()) return false
    return words.all { word ->
        title.contains(word, ignoreCase = true) ||
            subtitle.contains(word, ignoreCase = true) ||
            keywords.contains(word, ignoreCase = true)
    }
}
