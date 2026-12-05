package com.madlauncher.data

import androidx.compose.ui.graphics.Color
import com.madlauncher.action.SocialBrowserApps
import org.json.JSONArray
import org.json.JSONObject

enum class ThemeMode { SYSTEM, DARK, LIGHT }

enum class PaletteId { WALLPAPER, MATERIAL, MONO }

/** System, Wallpaper, and B/W replace every color. Your colors is the pick that follows an edit. */
enum class ColorSource { SYSTEM, WALLPAPER, BW, YOURS }

enum class IconShapeId {
    ROUNDED_SQUARE,
    SQUARE,
    SQUIRCLE,
    CIRCLE,
    TEARDROP,
    HEXAGON,
    DIAMOND,
    /** 16-bit stair corners. */
    STEPPED,
    /** 32-bit cut corners. */
    CHAMFER,
    /** Each app’s own silhouette. No MAD rounded tile. */
    ADAPTIVE,
}

enum class ActionBoxFontId { DEFAULT, SERIF, MONO }

/** Launcher type. [SYSTEM] is the phone font. The other names are faces shipped with MAD. */
enum class MadFontId {
    SYSTEM,
    FILE,
    PAPER,
    GLASS,
    SIGNAL,
    INK,
    SHELF,
    BLOOM,
    BIT_8,
    BIT_16,
    BIT_32,
    BIT_64,
}

/** Where the mic, settings, and close buttons sit on the Action Box input pill. */
enum class ActionBoxButtonsId { TRAILING, LEADING, SPLIT }

enum class PageEffectId { SLIDE, FADE, STACK, CUBE, DEPTH, BOOK, FALL }

/** How an icon is drawn, separate from its outline. */
enum class IconFinishId {
    PLAIN,
    /** A light streak on the icon and on windows. */
    SHINE,
    /** Corner bolts, as on an armour plate. */
    RIVET,
    /** Kaleido pigments: black, white, red, yellow, blue, green. */
    EINK,
    ;

    companion object {
        fun forLook(look: MadLookId): IconFinishId = when (look) {
            MadLookId.ARMOUR -> RIVET
            MadLookId.EINK -> EINK
            else -> PLAIN
        }
    }
}

enum class DockAutoHide {
    REGULAR,
    INTELLIGENT,
    AUTOMATIC,
    ;

    /** Legacy Intelligent is treated as always-show. */
    fun forUi(): DockAutoHide = if (this == AUTOMATIC) AUTOMATIC else REGULAR

    val isAutoHide: Boolean get() = this == AUTOMATIC
}

enum class DrawerLayoutId {
    LIST,
    GRID_4,
    GRID_5,
    GRID_6,
    ;

    val columns: Int
        get() = when (this) {
            LIST -> 0
            GRID_4 -> 4
            GRID_5 -> 5
            GRID_6 -> 6
        }
}

enum class DrawerSortId {
    NAME_AZ,
    NAME_ZA,
    MOST_USED,
}

enum class FolderViewId {
    GRID,
    STACK,
    BADGE,
}

    /** Notification badge drawn on app icons. */
enum class IconBadgeStyle {
    /** No badge on the icon. */
    OFF,
    /** Small unread indicator with no count. */
    DOT,
    /** Dot-style pill that includes the unread count. */
    NUMBER,
}

enum class NavShortcutMode { CLASSIC, NAV_BAR }

enum class NavShortcutKind { NOTIFICATIONS, SYSTEM_APPS, QUICK_SETTINGS }

enum class GestureId {
    SWIPE_UP,
    SWIPE_DOWN,
    DOUBLE_TAP,
    TWO_FINGER_UP,
    TWO_FINGER_DOWN,
    PINCH_IN,
    PINCH_OUT,
    TAP_HOME,
}

enum class GestureActionId {
    NONE,
    APP_DRAWER,
    SEARCH,
    NOTIFICATIONS,
    SYSTEM_APPS,
    QUICK_SETTINGS,
    RECENTS,
    CUSTOMIZE,
    LOCK_SCREEN,
}

/** How installed apps are placed. Chosen on the first-run setup screen. */
/** A named look: type, motion, icon shape, and the search sheet together. */
enum class MadLookId {
    /** Black, white, and the orange Action Box mark. */
    MAD,
    PAPER,
    GLASS,
    SIGNAL,
    INK,
    SHELF,
    BLOOM,
    BIT_8,
    BIT_16,
    BIT_32,
    BIT_64,
    /** Riveted plates. Square menus and square switches. */
    ARMOUR,
    /** Color e-ink. Paper, six pigments, and a page that turns. */
    EINK,
}

/** Search-type chip a style starts on. The drawn face is the bundled font for that look. */
fun MadLookId.presetFont(): ActionBoxFontId = when (this) {
    MadLookId.PAPER, MadLookId.EINK -> ActionBoxFontId.SERIF
    MadLookId.SIGNAL, MadLookId.BIT_8, MadLookId.BIT_16 -> ActionBoxFontId.MONO
    else -> ActionBoxFontId.DEFAULT
}

/** The bundled face that belongs to a style. */
fun MadLookId.bundledFont(): MadFontId = when (this) {
    MadLookId.MAD -> MadFontId.GLASS
    MadLookId.PAPER -> MadFontId.PAPER
    MadLookId.GLASS -> MadFontId.GLASS
    MadLookId.SIGNAL -> MadFontId.SIGNAL
    MadLookId.INK -> MadFontId.INK
    MadLookId.SHELF -> MadFontId.SHELF
    MadLookId.BLOOM -> MadFontId.BLOOM
    MadLookId.BIT_8 -> MadFontId.BIT_8
    MadLookId.BIT_16 -> MadFontId.BIT_16
    MadLookId.BIT_32 -> MadFontId.BIT_32
    MadLookId.BIT_64 -> MadFontId.BIT_64
    MadLookId.ARMOUR -> MadFontId.SIGNAL
    MadLookId.EINK -> MadFontId.PAPER
}

/** How menus and sheets draw their edge. [PRESET] keeps the chosen style. */
enum class LookBorderId { PRESET, NONE, HAIRLINE, LINE, ACCENT }

/** Window and row outline. [STYLE] follows the chosen look. */
enum class MenuShapeId { STYLE, SQUARE, STEPPED, CHAMFER, SQUIRCLE, ROUND, SHARP }

enum class HomeStyleId {
    /** Apps live in the drawer. Home pages stay as the user arranged them. */
    DRAWER,
    /** No drawer. Apps fill home pages, and a new page is added when one fills up. */
    PAGES,
    /** No drawer. Play Store categories become folders, with new pages when those fill up. */
    SMART,
}

data class NavShortcutSlot(
    val kind: NavShortcutKind,
    val placement: NavShortcutPlacement,
    /** Shortcut-maker action. Blank keeps the original bell or Quick Settings shade. */
    val action: String = "",
    val title: String = "",
    val packageName: String = "",
    val intentUri: String = "",
) {
    fun launchKey(): String = action.ifBlank {
        when (kind) {
            NavShortcutKind.NOTIFICATIONS -> "mad-shade:notifications"
            NavShortcutKind.QUICK_SETTINGS -> "mad-shade:quicksettings"
            NavShortcutKind.SYSTEM_APPS -> "mad-shade:notifications"
        }
    }

    /** Power, and any nav-bar button on a phone that is not MAD OS, needs the accessibility service. */
    fun actionNeedsAccessibility(): Boolean = launchKey() == "mad-action:power"
}

data class AppearanceSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val palette: PaletteId = PaletteId.MATERIAL,
    /** True after a color on the Colors page is edited. System and Wallpaper clear it. */
    val colorsAreYours: Boolean = false,
    /** Overrides for launcher inks (background, text, buttons, and the rest). Missing uses the source palette. */
    val launcherColors: Map<String, Long> = emptyMap(),
    val accentArgb: Long = BRAND_ACCENT,
    /** ActionBox dock pill + field background. */
    val actionBoxPillArgb: Long = BRAND_ACCENT,
    /** Outline of the dock pill and the search field. Independent of the fill. */
    val actionBoxPillBorderArgb: Long = BRAND_ACCENT,
    /** Text / icons inside the ActionBox pill. */
    val actionBoxTextArgb: Long = BRAND_ACCENT,
    val actionBoxFontScale: Float = 1f,
    val actionBoxPillScale: Float = 1f,
    val actionBoxFont: ActionBoxFontId = ActionBoxFontId.DEFAULT,
    val actionBoxButtons: ActionBoxButtonsId = ActionBoxButtonsId.TRAILING,
    /** Microphone button on the input pill. */
    val actionBoxShowMic: Boolean = true,
    /** Action Box settings button on the input pill. */
    val actionBoxShowSettings: Boolean = true,
    val windowAlpha: Float = 0.97f,
    val drawerAlpha: Float = 0.96f,
    val dockAlpha: Float = 0.88f,
    val widgetAlpha: Float = 0.88f,
    val newsAlpha: Float = 0.92f,
    /** Opacity of each app's adaptive-icon background layer. Glyph stays solid. */
    val iconBgAlpha: Float = 1f,
    val blurEnabled: Boolean = false,
    val blurAllScreens: Boolean = false,
    val iconShape: IconShapeId = IconShapeId.ROUNDED_SQUARE,
    /** Plain, shine, rivets, or color e-ink. Independent of [iconShape]. */
    val iconFinish: IconFinishId = IconFinishId.PLAIN,
    /** Installed MAD icon style (`filesDir/icon-styles/{id}`). Blank uses [iconShape]. */
    val iconStyleId: String = "",
    val iconPackPackage: String = "",
    val fontPath: String = "",
    /** [MadFontId.SYSTEM] is the phone font. A style pick sets this to that style's face. */
    val fontChoice: MadFontId = MadFontId.SYSTEM,
    val pageEffect: PageEffectId = PageEffectId.SLIDE,
    /** When true, swiping past the last home page wraps to the first (and vice versa). */
    val infiniteHomePages: Boolean = true,
    val navShortcutMode: NavShortcutMode = NavShortcutMode.NAV_BAR,
    val navShortcutSlots: List<NavShortcutSlot> = defaultNavSlots(),
    val gestures: Map<GestureId, GestureActionId> = defaultGestures(),
    /** When false (default), home-screen gestures are disabled in landscape so the grid can scroll freely. */
    val landscapeGesturesEnabled: Boolean = false,
    /**
     * Phone landscape: keep the portrait home/dock layout and turn icons, widgets, and dock
     * contents upright. Off by default (tablets reflow normally).
     */
    val landscapeRotateContents: Boolean = false,
    /** Default square grid size (3–5) for empty home pages. */
    val homeGridSize: Int = HomeLayout.DEFAULT_GRID,
    val showDockApps: Boolean = true,
    val showDockActionBox: Boolean = true,
    val dockHeightDp: Float = 68f,
    val dockIconSizeDp: Float = 50f,
    /** When true, the Icons size slider also sizes docks that follow it. */
    val syncDockIcons: Boolean = false,
    /** Bottom dock follows [homeIconSizeDp] while [syncDockIcons] is on. */
    val dockFollowsIconSize: Boolean = true,
    val homeIconSizeDp: Float = 56f,
    /** Caption under home, dock, drawer, and folder icons. */
    val iconLabelSizeSp: Float = 11f,
    val dockAutoHide: DockAutoHide = DockAutoHide.REGULAR,
    /** Swipe up on the dock (not home) slides the dock up and shows an extra app row underneath. */
    val dockSecondRow: Boolean = false,
    val drawerLayout: DrawerLayoutId = DrawerLayoutId.LIST,
    val drawerSort: DrawerSortId = DrawerSortId.NAME_AZ,
    val folderView: FolderViewId = FolderViewId.GRID,
    val iconBadgeStyle: IconBadgeStyle = IconBadgeStyle.NUMBER,
    /** Green and blue search checks on icons. Off hides the marks. Search itself stays. */
    val showSearchMarks: Boolean = true,
    val languageOverlay: String = "",
    /** Retired. Notifications and Quick Settings always open the system shade. */
    val experimentalMadWindows: Boolean = false,
    /** ActionBox pill opens a command picker. /h is always edited under ActionBox Settings. */
    val experimentalHelpWindow: Boolean = false,
    /** Nav-bar overlay shortcuts. Off = no overlays and no MAD intercept of nav taps. */
    val experimentalNavShortcuts: Boolean = true,
    /** MAD Recents window. Off = system Overview / Recents. */
    val experimentalMadRecents: Boolean = false,
    /**
     * Bang editing, command words, custom commands, gesture timing, and the MAD Recents switch.
     * Off for a normal home. The features keep working; only the controls are hidden.
     */
    val showAdvanced: Boolean = false,
    /** Unread app icons inside the MAD Glance (clock) widget. Off = clock/date/weather only. */
    val experimentalWidgetBadges: Boolean = false,
    /**
     * Catalog ids explicitly turned on. Apps whose default is already on are not listed here.
     * Apps that are on share one browser tab.
     */
    val experimentalSocialBrowserApps: Set<String> = emptySet(),
    /** Catalog ids explicitly turned off, including messaging apps that default on. */
    val experimentalSocialBrowserOff: Set<String> = emptySet(),
    /** Per-app Off / On / : post / @ msg. Missing ids use [SocialBrowserApps.defaultMode]. */
    val experimentalSocialBrowserMode: Map<String, SocialBrowserApps.BrowserMode> = emptyMap(),
    /** Apps added from Experimental → Open in browser. Default on. */
    val customBrowserApps: List<SocialBrowserApps.Custom> = emptyList(),
    /** Action Box "Search web" engine. Missing JSON → DuckDuckGo. */
    val webSearchEngine: WebSearchEngine = WebSearchEngine.DUCKDUCKGO,
    /** DuckDuckGo Instant Answer cards. Off = on-device calc/conversions only. */
    val instantAnswersEnabled: Boolean = true,
    /** Drawer, home pages, or Play category folders. */
    val homeStyle: HomeStyleId = HomeStyleId.DRAWER,
    /**
     * False only until the first-run style step is answered.
     * Saved settings from older builds count as already chosen (drawer).
     */
    val homeStyleChosen: Boolean = false,
    /** Side menu sits on the right of the search field. Off = left. */
    val actionBoxMenuOnRight: Boolean = true,
    /** Search field sits above the results. Off keeps it under the results. */
    val actionBoxFieldOnTop: Boolean = false,
    /** Action Box field and menu use a light surface. Off = dark. */
    val actionBoxLight: Boolean = false,
    /** Search-sheet style. Ignored until [actionBoxLookChosen]. */
    val actionBoxLook: MadLookId = MadLookId.MAD,
    /** Off until a style is picked under Themes → Action Box. */
    val actionBoxLookChosen: Boolean = false,
    val actionBoxToolCalc: Boolean = true,
    val actionBoxToolTemp: Boolean = true,
    val actionBoxToolMeasure: Boolean = true,
    val actionBoxToolPressure: Boolean = true,
    val actionBoxToolTranslate: Boolean = true,
    val actionBoxToolCurrency: Boolean = true,
    val actionBoxToolDuck: Boolean = true,
    val actionBoxToolAwake: Boolean = true,
    /** Menu row scale. 1 is the compact size; default is larger. */
    val actionBoxMenuScale: Float = 1.4f,
    /** MAD, Paper, Glass, or Signal. Ignored until [madLookChosen]. */
    val madLook: MadLookId = MadLookId.MAD,
    /** Off until the user picks a style in Visuals, so an older home is left as it is. */
    val madLookChosen: Boolean = false,
    /** Saved mix. Empty until the user saves, or until the first built-in theme is applied. */
    val userThemeJson: String = "",
    /** "USER" or a [MadLookId] name. Empty until a theme is applied. */
    val appliedThemeId: String = "",
    /** Below zero follows the style. Zero and up are the user's own mix. */
    val lookRadius: Float = -1f,
    val lookRowRadius: Float = -1f,
    val lookFill: Float = -1f,
    val lookShadow: Float = -1f,
    val lookBorder: LookBorderId = LookBorderId.PRESET,
    val menuShape: MenuShapeId = MenuShapeId.STYLE,
    val widgetShape: MenuShapeId = MenuShapeId.STYLE,
    val pageShape: MenuShapeId = MenuShapeId.STYLE,
    val drawerShape: MenuShapeId = MenuShapeId.STYLE,
    /** 0 uses the phone's long-press delay. */
    val iconLongPressMs: Int = 0,
    /** 0 uses about 24dp, or 2.5× touch slop when that is larger. */
    val iconDragSlopDp: Float = 24f,
    /** Home, dock, and drawer icons open a menu and do not drag. */
    val lockHomeLayout: Boolean = false,
) {
    val accentColor: Color get() = Color(accentArgb)

    /** Search sheet. A picked Action Box style wins. Otherwise the home style, or MAD. */
    fun actionBoxStyle(): MadLookId = when {
        actionBoxLookChosen -> actionBoxLook
        madLookChosen -> madLook
        else -> MadLookId.MAD
    }
    val actionBoxPillColor: Color get() = Color(actionBoxPillArgb)
    val actionBoxPillBorderColor: Color get() = Color(actionBoxPillBorderArgb)
    val actionBoxTextColor: Color get() = Color(actionBoxTextArgb)
    /** Web Instant Answer cards only when DuckDuckGo is the search engine. */
    val instantAnswerCardsEnabled: Boolean
        get() = instantAnswersEnabled && webSearchEngine == WebSearchEngine.DUCKDUCKGO

    /** Window shape only. The other Visuals sections stay as they are. */
    fun withMadLook(look: MadLookId): AppearanceSettings = copy(
        madLook = look,
        madLookChosen = true,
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

    /** Every Visuals section: style, Action Box, icons, colors, transparency, motion, home, drawer, fonts. */
    fun withFullTheme(look: MadLookId): AppearanceSettings {
        val spec = look.themeSpec()
        val a = spec.alphas
        return withMadLook(look).copy(
            palette = if (spec.wallpaper) PaletteId.WALLPAPER else PaletteId.MATERIAL,
            colorsAreYours = false,
            launcherColors = emptyMap(),
            accentArgb = spec.accent,
            actionBoxPillArgb = spec.accent,
            actionBoxPillBorderArgb = spec.accent,
            actionBoxTextArgb = spec.accent,
            actionBoxFont = look.presetFont(),
            actionBoxFontScale = 1f,
            actionBoxPillScale = 1f,
            actionBoxButtons = ActionBoxButtonsId.TRAILING,
            actionBoxLook = look,
            actionBoxLookChosen = true,
            actionBoxLight = spec.lightSearch,
            windowAlpha = a.window,
            drawerAlpha = a.drawer,
            dockAlpha = a.dock,
            widgetAlpha = a.widget,
            newsAlpha = a.news,
            iconBgAlpha = a.iconBg,
            blurEnabled = spec.blur,
            blurAllScreens = spec.blurAll,
            iconShape = spec.iconShape,
            iconFinish = spec.iconFinish,
            iconStyleId = "",
            iconPackPackage = "",
            homeIconSizeDp = spec.iconDp,
            iconLabelSizeSp = spec.labelSp,
            syncDockIcons = spec.syncDock,
            folderView = spec.folder,
            iconBadgeStyle = spec.badge,
            showSearchMarks = spec.marks,
            fontChoice = look.bundledFont(),
            pageEffect = spec.pageEffect,
            infiniteHomePages = spec.infinite,
            homeStyle = spec.home,
            homeStyleChosen = true,
            homeGridSize = spec.grid,
            landscapeRotateContents = false,
            showDockApps = spec.home == HomeStyleId.DRAWER,
            drawerLayout = spec.drawer,
            drawerSort = spec.sort,
            appliedThemeId = look.name,
        )
    }

    private fun Map<String, Long>.toColorJson(): JSONObject {
        val obj = JSONObject()
        forEach { (id, argb) -> obj.put(id, argb) }
        return obj
    }

    fun visualSnapshot(): String = JSONObject()
        .put("palette", palette.name)
        .put("colorsAreYours", colorsAreYours)
        .put("launcherColors", launcherColors.toColorJson())
        .put("accentArgb", accentArgb)
        .put("actionBoxPillArgb", actionBoxPillArgb)
        .put("actionBoxPillBorderArgb", actionBoxPillBorderArgb)
        .put("actionBoxTextArgb", actionBoxTextArgb)
        .put("windowAlpha", windowAlpha.toDouble())
        .put("drawerAlpha", drawerAlpha.toDouble())
        .put("dockAlpha", dockAlpha.toDouble())
        .put("widgetAlpha", widgetAlpha.toDouble())
        .put("newsAlpha", newsAlpha.toDouble())
        .put("iconBgAlpha", iconBgAlpha.toDouble())
        .put("blurEnabled", blurEnabled)
        .put("blurAllScreens", blurAllScreens)
        .put("iconShape", iconShape.name)
        .put("iconFinish", iconFinish.name)
        .put("fontChoice", fontChoice.name)
        .put("actionBoxFont", actionBoxFont.name)
        .put("pageEffect", pageEffect.name)
        .put("actionBoxLight", actionBoxLight)
        .put("actionBoxLook", actionBoxLook.name)
        .put("actionBoxLookChosen", actionBoxLookChosen)
        .put("madLook", madLook.name)
        .put("madLookChosen", madLookChosen)
        .put("lookRadius", lookRadius.toDouble())
        .put("lookRowRadius", lookRowRadius.toDouble())
        .put("lookFill", lookFill.toDouble())
        .put("lookShadow", lookShadow.toDouble())
        .put("lookBorder", lookBorder.name)
        .put("menuShape", menuShape.name)
        .put("widgetShape", widgetShape.name)
        .put("pageShape", pageShape.name)
        .put("drawerShape", drawerShape.name)
        .put("fontPath", fontPath)
        .put("infiniteHomePages", infiniteHomePages)
        .put("homeStyle", homeStyle.name)
        .put("homeStyleChosen", homeStyleChosen)
        .put("homeGridSize", homeGridSize)
        .put("landscapeRotateContents", landscapeRotateContents)
        .put("showDockApps", showDockApps)
        .put("drawerLayout", drawerLayout.name)
        .put("drawerSort", drawerSort.name)
        .put("folderView", folderView.name)
        .put("iconBadgeStyle", iconBadgeStyle.name)
        .put("showSearchMarks", showSearchMarks)
        .put("iconStyleId", iconStyleId)
        .put("iconPackPackage", iconPackPackage)
        .put("homeIconSizeDp", homeIconSizeDp.toDouble())
        .put("iconLabelSizeSp", iconLabelSizeSp.toDouble())
        .put("syncDockIcons", syncDockIcons)
        .put("actionBoxFontScale", actionBoxFontScale.toDouble())
        .put("actionBoxPillScale", actionBoxPillScale.toDouble())
        .put("actionBoxButtons", actionBoxButtons.name)
        .toString()

    fun rememberUserTheme(): AppearanceSettings =
        copy(userThemeJson = visualSnapshot(), appliedThemeId = USER_THEME_ID)

    fun restoreUserTheme(): AppearanceSettings {
        if (userThemeJson.isBlank()) return copy(appliedThemeId = USER_THEME_ID)
        val o = runCatching { JSONObject(userThemeJson) }.getOrNull()
            ?: return copy(appliedThemeId = USER_THEME_ID)
        return copy(
            palette = o.optEnum("palette", palette),
            colorsAreYours = o.optBoolean("colorsAreYours", colorsAreYours),
            launcherColors = o.optColorMap("launcherColors").ifEmpty { launcherColors },
            accentArgb = o.optLong("accentArgb", accentArgb),
            actionBoxPillArgb = o.optLong("actionBoxPillArgb", actionBoxPillArgb),
            actionBoxPillBorderArgb = o.optLong("actionBoxPillBorderArgb", actionBoxPillArgb),
            actionBoxTextArgb = o.optLong("actionBoxTextArgb", actionBoxTextArgb),
            windowAlpha = o.optDouble("windowAlpha", windowAlpha.toDouble()).toFloat(),
            drawerAlpha = o.optDouble("drawerAlpha", drawerAlpha.toDouble()).toFloat(),
            dockAlpha = o.optDouble("dockAlpha", dockAlpha.toDouble()).toFloat(),
            widgetAlpha = o.optDouble("widgetAlpha", widgetAlpha.toDouble()).toFloat(),
            newsAlpha = o.optDouble("newsAlpha", newsAlpha.toDouble()).toFloat(),
            iconBgAlpha = o.optDouble("iconBgAlpha", iconBgAlpha.toDouble()).toFloat(),
            blurEnabled = o.optBoolean("blurEnabled", blurEnabled),
            blurAllScreens = o.optBoolean("blurAllScreens", blurAllScreens),
            iconShape = o.optEnum("iconShape", iconShape),
            iconFinish = o.optEnum("iconFinish", iconFinish),
            fontChoice = o.optEnum("fontChoice", fontChoice),
            actionBoxFont = o.optEnum("actionBoxFont", actionBoxFont),
            pageEffect = o.optEnum("pageEffect", pageEffect),
            actionBoxLight = o.optBoolean("actionBoxLight", actionBoxLight),
            actionBoxLook = o.optEnum("actionBoxLook", actionBoxLook),
            actionBoxLookChosen = o.optBoolean("actionBoxLookChosen", actionBoxLookChosen),
            madLook = o.optEnum("madLook", madLook),
            madLookChosen = o.optBoolean("madLookChosen", madLookChosen),
            lookRadius = o.optDouble("lookRadius", lookRadius.toDouble()).toFloat(),
            lookRowRadius = o.optDouble("lookRowRadius", lookRowRadius.toDouble()).toFloat(),
            lookFill = o.optDouble("lookFill", lookFill.toDouble()).toFloat(),
            lookShadow = o.optDouble("lookShadow", lookShadow.toDouble()).toFloat(),
            lookBorder = o.optEnum("lookBorder", lookBorder),
            menuShape = o.optEnum("menuShape", menuShape),
            widgetShape = o.optEnum("widgetShape", widgetShape),
            pageShape = o.optEnum("pageShape", pageShape),
            drawerShape = o.optEnum("drawerShape", drawerShape),
            fontPath = o.optString("fontPath", fontPath),
            infiniteHomePages = o.optBoolean("infiniteHomePages", infiniteHomePages),
            homeStyle = o.optEnum("homeStyle", homeStyle),
            homeStyleChosen = o.optBoolean("homeStyleChosen", homeStyleChosen),
            homeGridSize = o.optInt("homeGridSize", homeGridSize),
            landscapeRotateContents = o.optBoolean("landscapeRotateContents", landscapeRotateContents),
            showDockApps = o.optBoolean("showDockApps", showDockApps),
            drawerLayout = o.optEnum("drawerLayout", drawerLayout),
            drawerSort = o.optEnum("drawerSort", drawerSort),
            folderView = o.optEnum("folderView", folderView),
            iconBadgeStyle = o.optEnum("iconBadgeStyle", iconBadgeStyle),
            showSearchMarks = o.optBoolean("showSearchMarks", showSearchMarks),
            iconStyleId = o.optString("iconStyleId", iconStyleId),
            iconPackPackage = o.optString("iconPackPackage", iconPackPackage),
            homeIconSizeDp = o.optDouble("homeIconSizeDp", homeIconSizeDp.toDouble()).toFloat(),
            iconLabelSizeSp = o.optDouble("iconLabelSizeSp", iconLabelSizeSp.toDouble()).toFloat(),
            syncDockIcons = o.optBoolean("syncDockIcons", syncDockIcons),
            actionBoxFontScale = o.optDouble("actionBoxFontScale", actionBoxFontScale.toDouble()).toFloat(),
            actionBoxPillScale = o.optDouble("actionBoxPillScale", actionBoxPillScale.toDouble()).toFloat(),
            actionBoxButtons = o.optEnum("actionBoxButtons", actionBoxButtons),
            appliedThemeId = USER_THEME_ID,
            userThemeJson = userThemeJson,
        )
    }

    companion object {
        /** Orange from the logo. Factory blue and purple accents move to this. */
        const val BRAND_ACCENT: Long = 0xFFF85800

        const val USER_THEME_ID: String = "USER"

        private val factoryAccents = longArrayOf(0xFF81A1C1, 0xFF6750A4)

        fun JSONObject.optColorMap(key: String): Map<String, Long> {
            val obj = optJSONObject(key) ?: return emptyMap()
            val out = linkedMapOf<String, Long>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                out[id] = obj.optLong(id)
            }
            return out
        }

        fun readBrandColors(o: JSONObject): Triple<Long, Long, Long> {
            val accent = o.optLong("accentArgb", BRAND_ACCENT)
            val pill = if (o.has("actionBoxPillArgb")) o.optLong("actionBoxPillArgb") else accent
            val text = if (o.has("actionBoxTextArgb")) o.optLong("actionBoxTextArgb") else accent
            val untouched = factoryAccents.contains(accent) &&
                factoryAccents.contains(pill) &&
                factoryAccents.contains(text)
            return if (untouched) {
                Triple(BRAND_ACCENT, BRAND_ACCENT, BRAND_ACCENT)
            } else {
                Triple(accent, pill, text)
            }
        }

        fun defaultNavSlots(): List<NavShortcutSlot> = listOf(
            NavShortcutSlot(NavShortcutKind.NOTIFICATIONS, NavShortcutPlacement.NAV_LEFT),
            NavShortcutSlot(NavShortcutKind.QUICK_SETTINGS, NavShortcutPlacement.NAV_RIGHT),
            NavShortcutSlot(NavShortcutKind.SYSTEM_APPS, NavShortcutPlacement.SHADE),
        )

        fun defaultGestures(): Map<GestureId, GestureActionId> = mapOf(
            GestureId.SWIPE_UP to GestureActionId.APP_DRAWER,
            GestureId.SWIPE_DOWN to GestureActionId.SEARCH,
            GestureId.DOUBLE_TAP to GestureActionId.NONE,
            GestureId.TWO_FINGER_UP to GestureActionId.NONE,
            GestureId.TWO_FINGER_DOWN to GestureActionId.NONE,
            GestureId.PINCH_IN to GestureActionId.CUSTOMIZE,
            GestureId.PINCH_OUT to GestureActionId.RECENTS,
        )

        /**
         * Tap home from home is not a gesture. The enum stays so older files
         * still parse. The saved action is dropped and is not written back.
         */
        private fun readGestures(raw: JSONObject?): Map<GestureId, GestureActionId> {
            val gestures = defaultGestures().toMutableMap()
            raw?.let { saved ->
                GestureId.entries.forEach { id ->
                    if (id == GestureId.TAP_HOME) return@forEach
                    val action = saved.optString(id.name, "")
                    if (action.isNotBlank()) {
                        runCatching { GestureActionId.valueOf(action) }.getOrNull()?.let { gestures[id] = it }
                    }
                }
            }
            gestures.remove(GestureId.TAP_HOME)
            return gestures
        }

        fun normalizePalette(id: PaletteId): PaletteId = id

        private fun readFontChoice(o: JSONObject): MadFontId {
            if (o.has("fontChoice")) return enumOr(o.optString("fontChoice"), MadFontId.SYSTEM)
            if (o.optString("fontPath", "").isNotBlank()) return MadFontId.FILE
            if (o.optBoolean("madLookChosen", false)) {
                return enumOr(o.optString("madLook"), MadLookId.PAPER).bundledFont()
            }
            return when (enumOr(o.optString("actionBoxFont"), ActionBoxFontId.DEFAULT)) {
                ActionBoxFontId.SERIF -> MadFontId.PAPER
                ActionBoxFontId.MONO -> MadFontId.SIGNAL
                else -> MadFontId.SYSTEM
            }
        }

        fun fromJson(raw: String?): AppearanceSettings {
            if (raw.isNullOrBlank()) return AppearanceSettings()
            val o = runCatching { JSONObject(raw) }.getOrNull() ?: return AppearanceSettings()
            val slots = buildList {
                val arr = o.optJSONArray("navSlots") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val s = arr.optJSONObject(i) ?: continue
                    val kind = runCatching { NavShortcutKind.valueOf(s.optString("kind")) }.getOrNull() ?: continue
                    val placement = when {
                        s.has("placement") ->
                            runCatching { NavShortcutPlacement.valueOf(s.optString("placement")) }.getOrNull()
                        s.has("side") -> when (s.optString("side")) {
                            "LEFT" -> NavShortcutPlacement.NAV_LEFT
                            "RIGHT" -> NavShortcutPlacement.NAV_RIGHT
                            else -> null
                        }
                        else -> null
                    } ?: continue
                    if (placement.isActive) {
                        add(
                            NavShortcutSlot(
                                kind = kind,
                                placement = placement,
                                action = s.optString("action", ""),
                                title = s.optString("title", ""),
                                packageName = s.optString("packageName", ""),
                                intentUri = s.optString("intentUri", ""),
                            ),
                        )
                    }
                }
            }
            val gestures = readGestures(o.optJSONObject("gestures"))
            val engine = enumOr(o.optString("webSearchEngine"), WebSearchEngine.DUCKDUCKGO)
            val savedLook = enumOr(o.optString("madLook"), MadLookId.GLASS)
            val savedPage = enumOr(o.optString("pageEffect"), PageEffectId.SLIDE)
            val savedFinish = if (o.has("iconFinish")) {
                enumOr(o.optString("iconFinish"), IconFinishId.PLAIN)
            } else {
                IconFinishId.forLook(savedLook)
            }
            val pageEffect = if (!o.has("iconFinish") && savedLook == MadLookId.ARMOUR && savedPage == PageEffectId.SLIDE) {
                PageEffectId.FALL
            } else {
                savedPage
            }
            val brandAccent = readBrandColors(o)
            return AppearanceSettings(
                themeMode = ThemeMode.SYSTEM,
                palette = removedPaletteOr(
                    o.optString("palette"),
                    normalizePalette(enumOr(o.optString("palette"), PaletteId.MATERIAL)),
                ),
                colorsAreYours = o.optBoolean("colorsAreYours", false),
                launcherColors = o.optColorMap("launcherColors"),
                accentArgb = brandAccent.first,
                actionBoxPillArgb = brandAccent.second,
                actionBoxPillBorderArgb = if (o.has("actionBoxPillBorderArgb")) {
                    o.optLong("actionBoxPillBorderArgb")
                } else {
                    brandAccent.second
                },
                actionBoxTextArgb = brandAccent.third,
                actionBoxFontScale = o.optDouble("actionBoxFontScale", 1.0).toFloat().coerceIn(0.75f, 1.5f),
                actionBoxPillScale = o.optDouble("actionBoxPillScale", 1.0).toFloat().coerceIn(0.75f, 1.5f),
                actionBoxFont = enumOr(o.optString("actionBoxFont"), ActionBoxFontId.DEFAULT),
                actionBoxButtons = enumOr(o.optString("actionBoxButtons"), ActionBoxButtonsId.TRAILING),
                actionBoxShowMic = o.optBoolean(
                    "actionBoxShowMic",
                    o.optBoolean("actionBoxToolButtons", true),
                ),
                actionBoxShowSettings = o.optBoolean(
                    "actionBoxShowSettings",
                    o.optBoolean("actionBoxToolButtons", true),
                ),
                windowAlpha = o.optDouble("windowAlpha", 0.97).toFloat(),
                drawerAlpha = o.optDouble("drawerAlpha", 0.96).toFloat(),
                dockAlpha = o.optDouble("dockAlpha", 0.88).toFloat(),
                widgetAlpha = o.optDouble("widgetAlpha", 0.88).toFloat(),
                newsAlpha = o.optDouble("newsAlpha", 0.92).toFloat(),
                iconBgAlpha = run {
                    // iconBgArgb meant dock-plate color; that era's alpha was not the icon fill.
                    if (o.has("iconBgArgb")) 1f
                    else o.optDouble("iconBgAlpha", 1.0).toFloat().coerceIn(0f, 1f)
                },
                blurEnabled = o.optBoolean("blurEnabled", false),
                blurAllScreens = o.optBoolean("blurAllScreens", false),
                iconShape = enumOr(o.optString("iconShape"), IconShapeId.ROUNDED_SQUARE),
                iconFinish = savedFinish,
                iconStyleId = o.optString("iconStyleId", ""),
                iconPackPackage = o.optString("iconPackPackage", ""),
                fontPath = o.optString("fontPath", ""),
                fontChoice = readFontChoice(o),
                pageEffect = pageEffect,
                infiniteHomePages = o.optBoolean("infiniteHomePages", true),
                navShortcutMode = enumOr(o.optString("navShortcutMode"), NavShortcutMode.NAV_BAR),
                navShortcutSlots = NavShortcutPlacements.normalize(slots.ifEmpty { defaultNavSlots() }),
                gestures = gestures,
                landscapeGesturesEnabled = o.optBoolean("landscapeGesturesEnabled", false),
                landscapeRotateContents = o.optBoolean("landscapeRotateContents", false),
                homeGridSize = HomeLayout.normalizeGridSize(
                    o.optInt("homeGridSize", HomeLayout.DEFAULT_GRID),
                ),
                showDockApps = o.optBoolean("showDockApps", true),
                showDockActionBox = o.optBoolean("showDockActionBox", true),
                dockHeightDp = o.optDouble("dockHeightDp", 68.0).toFloat(),
                dockIconSizeDp = o.optDouble("dockIconSizeDp", 50.0).toFloat(),
                syncDockIcons = o.optBoolean("syncDockIcons", false),
                dockFollowsIconSize = o.optBoolean("dockFollowsIconSize", true),
                homeIconSizeDp = o.optDouble("homeIconSizeDp", 56.0).toFloat(),
                iconLabelSizeSp = o.optDouble("iconLabelSizeSp", 11.0).toFloat(),
                dockAutoHide = enumOr(o.optString("dockAutoHide"), DockAutoHide.REGULAR).forUi(),
                dockSecondRow = o.optBoolean("dockSecondRow", false),
                drawerLayout = enumOr(o.optString("drawerLayout"), DrawerLayoutId.LIST),
                drawerSort = enumOr(o.optString("drawerSort"), DrawerSortId.NAME_AZ),
                folderView = enumOr(o.optString("folderView"), FolderViewId.GRID),
                iconBadgeStyle = enumOr(o.optString("iconBadgeStyle"), IconBadgeStyle.NUMBER),
                showSearchMarks = o.optBoolean("showSearchMarks", true),
                languageOverlay = LanguageCodes.migrateFileName(o.optString("languageOverlay", "")),
                experimentalMadWindows = false,
                experimentalHelpWindow = o.optBoolean("experimentalHelpWindow", false),
                experimentalNavShortcuts = o.optBoolean("experimentalNavShortcuts", true),
                experimentalMadRecents = o.optBoolean("experimentalMadRecents", false),
                showAdvanced = o.optBoolean("showAdvanced", false),
                experimentalWidgetBadges = o.optBoolean("experimentalWidgetBadges", false),
                experimentalSocialBrowserApps = socialBrowserApps(o),
                experimentalSocialBrowserOff = socialBrowserOff(o),
                experimentalSocialBrowserMode = socialBrowserMode(o),
                customBrowserApps = customBrowserApps(o),
                webSearchEngine = engine,
                instantAnswersEnabled = o.optBoolean("instantAnswersEnabled", true) &&
                    engine == WebSearchEngine.DUCKDUCKGO,
                homeStyle = enumOr(o.optString("homeStyle"), HomeStyleId.DRAWER),
                // Missing key means an older install. Keep the drawer they already use.
                homeStyleChosen = o.optBoolean("homeStyleChosen", true),
                actionBoxMenuOnRight = o.optBoolean("actionBoxMenuOnRight", true),
                actionBoxFieldOnTop = o.optBoolean("actionBoxFieldOnTop", false),
                actionBoxLight = o.optBoolean("actionBoxLight", false),
                actionBoxLook = enumOr(o.optString("actionBoxLook"), MadLookId.MAD),
                actionBoxLookChosen = o.optBoolean("actionBoxLookChosen", false),
                actionBoxToolCalc = o.optBoolean("actionBoxToolCalc", true),
                actionBoxToolTemp = o.optBoolean("actionBoxToolTemp", true),
                actionBoxToolMeasure = o.optBoolean("actionBoxToolMeasure", true),
                actionBoxToolPressure = o.optBoolean("actionBoxToolPressure", true),
                actionBoxToolTranslate = o.optBoolean("actionBoxToolTranslate", true),
                actionBoxToolCurrency = o.optBoolean("actionBoxToolCurrency", true),
                actionBoxToolDuck = o.optBoolean("actionBoxToolDuck", true),
                actionBoxToolAwake = o.optBoolean("actionBoxToolAwake", true),
                actionBoxMenuScale = o.optDouble("actionBoxMenuScale", 1.4).toFloat().coerceIn(1f, 1.6f),
                madLook = savedLook,
                madLookChosen = o.optBoolean("madLookChosen", false),
                userThemeJson = o.optString("userThemeJson", ""),
                appliedThemeId = o.optString("appliedThemeId", ""),
                lookRadius = o.optDouble("lookRadius", -1.0).toFloat(),
                lookRowRadius = o.optDouble("lookRowRadius", -1.0).toFloat(),
                lookFill = o.optDouble("lookFill", -1.0).toFloat(),
                lookShadow = o.optDouble("lookShadow", -1.0).toFloat(),
                lookBorder = enumOr(o.optString("lookBorder"), LookBorderId.PRESET),
                menuShape = enumOr(o.optString("menuShape"), MenuShapeId.STYLE),
                widgetShape = enumOr(o.optString("widgetShape"), MenuShapeId.STYLE),
                pageShape = enumOr(o.optString("pageShape"), MenuShapeId.STYLE),
                drawerShape = enumOr(o.optString("drawerShape"), MenuShapeId.STYLE),
                iconLongPressMs = o.optInt("iconLongPressMs", 0).coerceIn(0, 800),
                iconDragSlopDp = o.optDouble("iconDragSlopDp", 24.0).toFloat().coerceIn(0f, 64f),
                lockHomeLayout = o.optBoolean("lockHomeLayout", false),
            )
        }

        private fun socialBrowserApps(o: JSONObject): Set<String> {
            if (o.has("experimentalSocialBrowserApps")) {
                val arr = o.optJSONArray("experimentalSocialBrowserApps") ?: return emptySet()
                return buildSet {
                    for (i in 0 until arr.length()) {
                        val id = arr.optString(i)
                        if (id in SocialBrowserApps.ids) add(id)
                    }
                }
            }
            // Older builds stored one switch for every broken social app.
            return if (o.optBoolean("experimentalSocialBrowser", false)) {
                SocialBrowserApps.socialIds
            } else {
                emptySet()
            }
        }

        private fun socialBrowserOff(o: JSONObject): Set<String> {
            if (!o.has("experimentalSocialBrowserOff")) return emptySet()
            val arr = o.optJSONArray("experimentalSocialBrowserOff") ?: return emptySet()
            return buildSet {
                for (i in 0 until arr.length()) {
                    val id = arr.optString(i)
                    if (id in SocialBrowserApps.ids) add(id)
                }
            }
        }

        private fun socialBrowserMode(o: JSONObject): Map<String, SocialBrowserApps.BrowserMode> {
            val obj = o.optJSONObject("experimentalSocialBrowserMode") ?: return emptyMap()
            return buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val id = keys.next()
                    if (id !in SocialBrowserApps.ids) continue
                    val mode = SocialBrowserApps.parseMode(obj.optString(id)) ?: continue
                    put(id, mode)
                }
            }
        }

        private fun customBrowserApps(o: JSONObject): List<SocialBrowserApps.Custom> {
            val arr = o.optJSONArray("customBrowserApps") ?: return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val pkg = item.optString("packageName").trim()
                    val url = item.optString("url").trim()
                    if (pkg.isBlank() || !(url.startsWith("https://") || url.startsWith("http://"))) continue
                    if (SocialBrowserApps.idFor(pkg) != null) continue
                    val label = item.optString("label").ifBlank { pkg }
                    val mode = SocialBrowserApps.parseMode(item.optString("mode"))
                        ?: if (item.optBoolean("enabled", true)) {
                            SocialBrowserApps.BrowserMode.ON
                        } else {
                            SocialBrowserApps.BrowserMode.OFF
                        }
                    add(SocialBrowserApps.Custom(pkg, label, url, mode))
                }
            }
        }

        /** Nord and Steampunk were removed. Saved values become System. */
        private fun removedPaletteOr(raw: String, parsed: PaletteId): PaletteId = when (raw) {
            "NORD", "NORD_LIGHT", "STEAMPUNK" -> PaletteId.MATERIAL
            else -> parsed
        }

        private inline fun <reified T : Enum<T>> enumOr(raw: String, fallback: T): T {
            if (raw.isBlank()) return fallback
            return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
        }
    }

    fun toJson(): String {
        val slots = JSONArray()
        navShortcutSlots.forEach { slot ->
            slots.put(
                JSONObject()
                    .put("kind", slot.kind.name)
                    .put("placement", slot.placement.name)
                    .put("action", slot.action)
                    .put("title", slot.title)
                    .put("packageName", slot.packageName)
                    .put("intentUri", slot.intentUri),
            )
        }
        val gesturesJson = JSONObject()
        gestures.forEach { (id, action) ->
            if (id == GestureId.TAP_HOME) return@forEach
            gesturesJson.put(id.name, action.name)
        }
        return JSONObject()
            .put("themeMode", themeMode.name)
            .put("palette", palette.name)
            .put("colorsAreYours", colorsAreYours)
            .put("launcherColors", launcherColors.toColorJson())
            .put("accentArgb", accentArgb)
            .put("actionBoxPillArgb", actionBoxPillArgb)
            .put("actionBoxPillBorderArgb", actionBoxPillBorderArgb)
            .put("actionBoxTextArgb", actionBoxTextArgb)
            .put("actionBoxFontScale", actionBoxFontScale.toDouble())
            .put("actionBoxPillScale", actionBoxPillScale.toDouble())
            .put("actionBoxFont", actionBoxFont.name)
            .put("actionBoxButtons", actionBoxButtons.name)
            .put("actionBoxShowMic", actionBoxShowMic)
            .put("actionBoxShowSettings", actionBoxShowSettings)
            .put("windowAlpha", windowAlpha.toDouble())
            .put("drawerAlpha", drawerAlpha.toDouble())
            .put("dockAlpha", dockAlpha.toDouble())
            .put("widgetAlpha", widgetAlpha.toDouble())
            .put("newsAlpha", newsAlpha.toDouble())
            .put("iconBgAlpha", iconBgAlpha.toDouble())
            .put("blurEnabled", blurEnabled)
            .put("blurAllScreens", blurAllScreens)
            .put("iconShape", iconShape.name)
            .put("iconFinish", iconFinish.name)
            .put("iconStyleId", iconStyleId)
            .put("iconPackPackage", iconPackPackage)
            .put("fontPath", fontPath)
            .put("fontChoice", fontChoice.name)
            .put("pageEffect", pageEffect.name)
            .put("infiniteHomePages", infiniteHomePages)
            .put("navShortcutMode", navShortcutMode.name)
            .put("navSlots", slots)
            .put("gestures", gesturesJson)
            .put("landscapeGesturesEnabled", landscapeGesturesEnabled)
            .put("landscapeRotateContents", landscapeRotateContents)
            .put("homeGridSize", homeGridSize)
            .put("showDockApps", showDockApps)
            .put("showDockActionBox", showDockActionBox)
            .put("dockHeightDp", dockHeightDp.toDouble())
            .put("dockIconSizeDp", dockIconSizeDp.toDouble())
            .put("syncDockIcons", syncDockIcons)
            .put("dockFollowsIconSize", dockFollowsIconSize)
            .put("homeIconSizeDp", homeIconSizeDp.toDouble())
            .put("iconLabelSizeSp", iconLabelSizeSp.toDouble())
            .put("dockAutoHide", dockAutoHide.forUi().name)
            .put("dockSecondRow", dockSecondRow)
            .put("drawerLayout", drawerLayout.name)
            .put("drawerSort", drawerSort.name)
            .put("folderView", folderView.name)
            .put("iconBadgeStyle", iconBadgeStyle.name)
            .put("showSearchMarks", showSearchMarks)
            .put("languageOverlay", languageOverlay)
            .put("experimentalMadWindows", experimentalMadWindows)
            .put("experimentalHelpWindow", experimentalHelpWindow)
            .put("experimentalNavShortcuts", experimentalNavShortcuts)
            .put("experimentalMadRecents", experimentalMadRecents)
            .put("showAdvanced", showAdvanced)
            .put("experimentalWidgetBadges", experimentalWidgetBadges)
            .put("experimentalSocialBrowserApps", JSONArray().apply {
                experimentalSocialBrowserApps.forEach { put(it) }
            })
            .put("experimentalSocialBrowserOff", JSONArray().apply {
                experimentalSocialBrowserOff.forEach { put(it) }
            })
            .put("experimentalSocialBrowserMode", JSONObject().apply {
                experimentalSocialBrowserMode.forEach { (id, mode) -> put(id, mode.name.lowercase()) }
            })
            .put("customBrowserApps", JSONArray().apply {
                customBrowserApps.forEach { app ->
                    put(JSONObject().apply {
                        put("packageName", app.packageName)
                        put("label", app.label)
                        put("url", app.url)
                        put("mode", app.mode.name.lowercase())
                        put("enabled", app.enabled)
                    })
                }
            })
            .put("webSearchEngine", webSearchEngine.name)
            .put("instantAnswersEnabled", instantAnswersEnabled)
            .put("homeStyle", homeStyle.name)
            .put("homeStyleChosen", homeStyleChosen)
            .put("actionBoxMenuOnRight", actionBoxMenuOnRight)
            .put("actionBoxFieldOnTop", actionBoxFieldOnTop)
            .put("actionBoxLight", actionBoxLight)
            .put("actionBoxLook", actionBoxLook.name)
            .put("actionBoxLookChosen", actionBoxLookChosen)
            .put("actionBoxToolCalc", actionBoxToolCalc)
            .put("actionBoxToolTemp", actionBoxToolTemp)
            .put("actionBoxToolMeasure", actionBoxToolMeasure)
            .put("actionBoxToolPressure", actionBoxToolPressure)
            .put("actionBoxToolTranslate", actionBoxToolTranslate)
            .put("actionBoxToolCurrency", actionBoxToolCurrency)
            .put("actionBoxToolDuck", actionBoxToolDuck)
            .put("actionBoxToolAwake", actionBoxToolAwake)
            .put("actionBoxMenuScale", actionBoxMenuScale)
            .put("madLook", madLook.name)
            .put("madLookChosen", madLookChosen)
            .put("userThemeJson", userThemeJson)
            .put("appliedThemeId", appliedThemeId)
            .put("lookRadius", lookRadius.toDouble())
            .put("lookRowRadius", lookRowRadius.toDouble())
            .put("lookFill", lookFill.toDouble())
            .put("lookShadow", lookShadow.toDouble())
            .put("lookBorder", lookBorder.name)
            .put("menuShape", menuShape.name)
            .put("widgetShape", widgetShape.name)
            .put("pageShape", pageShape.name)
            .put("drawerShape", drawerShape.name)
            .put("iconLongPressMs", iconLongPressMs)
            .put("iconDragSlopDp", iconDragSlopDp.toDouble())
            .put("lockHomeLayout", lockHomeLayout)
            .toString()
    }
}

private data class ThemeAlphas(
    val window: Float,
    val drawer: Float,
    val dock: Float,
    val widget: Float,
    val news: Float,
    val iconBg: Float,
)

private data class ThemeSpec(
    val alphas: ThemeAlphas,
    val blur: Boolean,
    val blurAll: Boolean,
    val lightSearch: Boolean,
    val wallpaper: Boolean,
    val accent: Long,
    val pageEffect: PageEffectId,
    val iconShape: IconShapeId,
    val iconFinish: IconFinishId,
    val iconDp: Float,
    val labelSp: Float,
    val syncDock: Boolean,
    val folder: FolderViewId,
    val badge: IconBadgeStyle,
    val marks: Boolean,
    val infinite: Boolean,
    val home: HomeStyleId,
    val grid: Int,
    val drawer: DrawerLayoutId,
    val sort: DrawerSortId,
)

private fun MadLookId.themeSpec(): ThemeSpec = when (this) {
    MadLookId.MAD -> spec(
        alphas = ThemeAlphas(0.98f, 0.98f, 0.92f, 0.90f, 0.94f, 1f),
        accent = AppearanceSettings.BRAND_ACCENT,
        pageEffect = PageEffectId.SLIDE,
        iconShape = IconShapeId.SQUIRCLE,
        iconDp = 56f,
        home = HomeStyleId.DRAWER,
        grid = 4,
        drawer = DrawerLayoutId.LIST,
    )
    MadLookId.PAPER -> spec(
        alphas = ThemeAlphas(0.99f, 0.98f, 0.95f, 0.94f, 0.97f, 1f),
        lightSearch = true,
        accent = 0xFF8D6E63,
        pageEffect = PageEffectId.BOOK,
        iconShape = IconShapeId.SQUIRCLE,
        iconDp = 60f,
        home = HomeStyleId.DRAWER,
        grid = 4,
        drawer = DrawerLayoutId.LIST,
    )
    MadLookId.GLASS -> spec(
        alphas = ThemeAlphas(0.42f, 0.50f, 0.38f, 0.45f, 0.50f, 0.72f),
        blur = true,
        blurAll = true,
        wallpaper = true,
        accent = 0xFF7C3AED,
        pageEffect = PageEffectId.DEPTH,
        iconShape = IconShapeId.SQUIRCLE,
        iconFinish = IconFinishId.SHINE,
        iconDp = 52f,
        badge = IconBadgeStyle.DOT,
        home = HomeStyleId.DRAWER,
        grid = 5,
        drawer = DrawerLayoutId.GRID_5,
    )
    MadLookId.SIGNAL -> spec(
        alphas = ThemeAlphas(0.94f, 0.96f, 0.88f, 0.86f, 0.92f, 1f),
        accent = 0xFFB6FF3B,
        pageEffect = PageEffectId.CUBE,
        iconShape = IconShapeId.HEXAGON,
        iconDp = 48f,
        labelSp = 10f,
        folder = FolderViewId.BADGE,
        home = HomeStyleId.DRAWER,
        grid = 5,
        drawer = DrawerLayoutId.GRID_5,
        sort = DrawerSortId.MOST_USED,
    )
    MadLookId.INK -> spec(
        alphas = ThemeAlphas(0.86f, 0.90f, 0.55f, 0.70f, 0.80f, 1f),
        accent = 0xFF111111,
        pageEffect = PageEffectId.SLIDE,
        iconShape = IconShapeId.SQUARE,
        iconDp = 64f,
        home = HomeStyleId.PAGES,
        grid = 4,
        drawer = DrawerLayoutId.GRID_4,
    )
    MadLookId.SHELF -> spec(
        alphas = ThemeAlphas(0.62f, 0.70f, 0.50f, 0.58f, 0.66f, 1f),
        wallpaper = true,
        accent = 0xFFC4A574,
        pageEffect = PageEffectId.STACK,
        iconShape = IconShapeId.ROUNDED_SQUARE,
        iconDp = 58f,
        folder = FolderViewId.STACK,
        home = HomeStyleId.SMART,
        grid = 4,
        drawer = DrawerLayoutId.GRID_4,
    )
    MadLookId.BLOOM -> spec(
        alphas = ThemeAlphas(0.88f, 0.86f, 0.72f, 0.80f, 0.84f, 1f),
        wallpaper = true,
        accent = 0xFFE85D8C,
        pageEffect = PageEffectId.FADE,
        iconShape = IconShapeId.CIRCLE,
        iconFinish = IconFinishId.SHINE,
        iconDp = 54f,
        badge = IconBadgeStyle.DOT,
        home = HomeStyleId.SMART,
        grid = 5,
        drawer = DrawerLayoutId.GRID_6,
    )
    MadLookId.BIT_8 -> spec(
        alphas = ThemeAlphas(1f, 1f, 1f, 1f, 1f, 1f),
        accent = 0xFF3DDC84,
        pageEffect = PageEffectId.SLIDE,
        iconShape = IconShapeId.SQUARE,
        iconDp = 72f,
        labelSp = 13f,
        syncDock = true,
        infinite = false,
        home = HomeStyleId.PAGES,
        grid = 4,
        drawer = DrawerLayoutId.GRID_4,
    )
    MadLookId.BIT_16 -> spec(
        alphas = ThemeAlphas(0.98f, 0.98f, 0.96f, 0.96f, 0.98f, 1f),
        accent = 0xFF43A047,
        pageEffect = PageEffectId.STACK,
        iconShape = IconShapeId.STEPPED,
        iconDp = 64f,
        labelSp = 12f,
        infinite = false,
        home = HomeStyleId.PAGES,
        grid = 4,
        drawer = DrawerLayoutId.GRID_4,
    )
    MadLookId.BIT_32 -> spec(
        alphas = ThemeAlphas(0.96f, 0.96f, 0.90f, 0.92f, 0.94f, 1f),
        accent = 0xFF42A5F5,
        pageEffect = PageEffectId.CUBE,
        iconShape = IconShapeId.CHAMFER,
        iconDp = 56f,
        home = HomeStyleId.SMART,
        grid = 5,
        drawer = DrawerLayoutId.GRID_5,
    )
    MadLookId.BIT_64 -> spec(
        alphas = ThemeAlphas(0.78f, 0.80f, 0.62f, 0.70f, 0.74f, 1f),
        wallpaper = true,
        accent = 0xFFFFC107,
        pageEffect = PageEffectId.DEPTH,
        iconShape = IconShapeId.CIRCLE,
        iconDp = 50f,
        home = HomeStyleId.DRAWER,
        grid = 6,
        drawer = DrawerLayoutId.GRID_6,
    )
    MadLookId.ARMOUR -> spec(
        alphas = ThemeAlphas(0.98f, 0.98f, 0.94f, 0.96f, 0.96f, 1f),
        accent = 0xFFD07068,
        pageEffect = PageEffectId.FALL,
        iconShape = IconShapeId.SQUARE,
        iconFinish = IconFinishId.RIVET,
        iconDp = 60f,
        home = HomeStyleId.DRAWER,
        grid = 4,
        drawer = DrawerLayoutId.GRID_4,
    )
    MadLookId.EINK -> spec(
        alphas = ThemeAlphas(1f, 1f, 0.98f, 1f, 1f, 1f),
        lightSearch = true,
        accent = 0xFF111111,
        pageEffect = PageEffectId.BOOK,
        iconShape = IconShapeId.ROUNDED_SQUARE,
        iconFinish = IconFinishId.EINK,
        iconDp = 56f,
        badge = IconBadgeStyle.OFF,
        marks = false,
        home = HomeStyleId.DRAWER,
        grid = 4,
        drawer = DrawerLayoutId.LIST,
    )
}

private fun spec(
    alphas: ThemeAlphas,
    blur: Boolean = false,
    blurAll: Boolean = false,
    lightSearch: Boolean = false,
    wallpaper: Boolean = false,
    accent: Long,
    pageEffect: PageEffectId,
    iconShape: IconShapeId,
    iconFinish: IconFinishId = IconFinishId.PLAIN,
    iconDp: Float,
    labelSp: Float = 11f,
    syncDock: Boolean = false,
    folder: FolderViewId = FolderViewId.GRID,
    badge: IconBadgeStyle = IconBadgeStyle.NUMBER,
    marks: Boolean = true,
    infinite: Boolean = true,
    home: HomeStyleId,
    grid: Int,
    drawer: DrawerLayoutId,
    sort: DrawerSortId = DrawerSortId.NAME_AZ,
): ThemeSpec = ThemeSpec(
    alphas, blur, blurAll, lightSearch, wallpaper, accent, pageEffect, iconShape, iconFinish,
    iconDp, labelSp, syncDock, folder, badge, marks, infinite, home, grid, drawer, sort,
)

private inline fun <reified T : Enum<T>> JSONObject.optEnum(key: String, fallback: T): T {
    val raw = optString(key, "")
    if (raw.isEmpty()) return fallback
    return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
}
