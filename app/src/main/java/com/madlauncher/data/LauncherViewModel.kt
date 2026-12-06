package com.madlauncher.data

import android.app.Application
import android.app.Notification
import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.ui.graphics.toArgb
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.madlauncher.R
import com.madlauncher.AppearanceBridge
import com.madlauncher.AppsReloadBus
import com.madlauncher.LauncherCommands
import com.madlauncher.MadApp
import com.madlauncher.SetupWindowPolicy
import com.madlauncher.data.LanguageOverlay
import com.madlauncher.NavShortcutBridge
import com.madlauncher.action.InstantAnswer
import com.madlauncher.action.InstantAnswerClient
import com.madlauncher.action.InstantModules
import com.madlauncher.action.BoxedConversion
import com.madlauncher.action.BoxedTranslation
import com.madlauncher.action.LiveRates
import com.madlauncher.action.OfflinePack
import com.madlauncher.action.AppFuzzy
import com.madlauncher.action.ActionAppKind
import com.madlauncher.action.AppChoice
import com.madlauncher.action.ActionApps
import com.madlauncher.action.AliasTarget
import com.madlauncher.action.CallResult
import com.madlauncher.action.PostResult
import com.madlauncher.action.ActionCommand
import com.madlauncher.action.AbsShortcutSuggest
import com.madlauncher.action.AppAddonGuess
import com.madlauncher.action.AppRecipientSync
import com.madlauncher.action.AppSpaceCapability
import com.madlauncher.action.SpaceCapableApp
import com.madlauncher.action.InboxOpenResult
import com.madlauncher.action.ReusedBrowser
import com.madlauncher.action.SocialBrowserApps
import com.madlauncher.action.SocialInbox
import com.madlauncher.action.SocialSearch
import com.madlauncher.action.CommandAliases
import com.madlauncher.action.UserShortcut
import com.madlauncher.action.UserShortcutCombo
import com.madlauncher.action.UserShortcutContact
import com.madlauncher.action.UserShortcutKind
import com.madlauncher.action.UserShortcuts
import com.madlauncher.action.RecipientPicker
import com.madlauncher.action.ParsedTranslate
import com.madlauncher.action.TranslateCommandParser
import com.madlauncher.action.TranslateLangSlot
import com.madlauncher.action.TranslatorLanguage
import com.madlauncher.action.TranslatorLanguages
import com.madlauncher.action.CommandDetector
import com.madlauncher.action.CommonAppShortcut
import com.madlauncher.action.CategoryAlias
import com.madlauncher.action.CommonAppShortcuts
import com.madlauncher.action.NewAppPrompts
import com.madlauncher.action.SpaceAddon
import com.madlauncher.action.BangCatalog
import com.madlauncher.action.BangEntry
import com.madlauncher.action.BangList
import com.madlauncher.action.BangRank
import com.madlauncher.action.ChatEntry
import com.madlauncher.action.ChatKind
import com.madlauncher.action.ChatSource
import com.madlauncher.action.CreatorStep
import com.madlauncher.action.CustomBang
import com.madlauncher.action.MessagingSearch
import com.madlauncher.action.PeopleHit
import com.madlauncher.action.PersonAction
import com.madlauncher.action.PersonActions
import com.madlauncher.action.RankedApp
import com.madlauncher.action.RankedSearch
import com.madlauncher.action.SearchCreatorConfig
import com.madlauncher.action.SearchCreatorSession
import com.madlauncher.action.SearchEntry
import com.madlauncher.action.SearchLinkTemplate
import com.madlauncher.action.SearchMode
import com.madlauncher.action.SearchSource
import com.madlauncher.action.SearchStatus
import com.madlauncher.action.CalcParser
import com.madlauncher.action.ContactInsertParser
import com.madlauncher.action.DefaultCommandApps
import com.madlauncher.action.InstalledActionApp
import com.madlauncher.action.ResolvedSearchApp
import com.madlauncher.action.SearchInAppResult
import com.madlauncher.action.SearchableAppDef
import com.madlauncher.action.FriendlyApps
import com.madlauncher.action.SearchableApps
import com.madlauncher.action.NavIntents
import com.madlauncher.action.WeatherLaunchGuard
import com.madlauncher.action.SendMessageResult
import com.madlauncher.notif.LiveNotif
import com.madlauncher.notif.MessagingAppRegistry
import com.madlauncher.notif.NotifClassifier
import com.madlauncher.notif.SmsInboxMonitor
import com.madlauncher.notif.NotificationHub
import com.madlauncher.notif.SystemBadgeHub
import com.madlauncher.notif.SystemShadeController
import com.madlauncher.platform.FeatureStatus
import com.madlauncher.platform.OemFamily
import com.madlauncher.platform.CompatibilityReport
import com.madlauncher.platform.DeviceOsInfo
import com.madlauncher.platform.FeedbackSubmitter
import com.madlauncher.platform.PlatformBridge
import com.madlauncher.platform.PlatformDetector
import com.madlauncher.platform.PlatformFeature
import com.madlauncher.platform.PlatformProber
import com.madlauncher.platform.PlatformProfile
import com.madlauncher.ui.settings.CommandEditId
import com.madlauncher.ui.settings.SettingsBackStack
import com.madlauncher.ui.settings.SettingsRoute
import com.madlauncher.ui.WindowGeom
import com.madlauncher.ui.dockHeightForSyncedIcon
import com.madlauncher.ui.edgeThicknessForSyncedIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class ToggleItem(
    val id: String,
    val label: String,
    val enabled: Boolean,
    /** Raw `sysui_qs_tiles` token used for status-bar click/sync. */
    val systemSpec: String = id,
)

data class UnreadApp(
    val packageName: String,
    val appName: String,
    val count: Int,
)

data class ThreadLine(
    val text: String,
    val outgoing: Boolean,
)

enum class NotifPane { Messages, System }

data class CommandAppEditorRow(
    val app: InstalledActionApp,
    val systemDefault: Boolean,
    val preferred: Boolean,
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as MadApp
    private val appsRepo get() = app.appsRepo
    private val contactsRepo get() = app.contacts
    private val store get() = app.store
    private val actionApps get() = app.actionApps
    private val intents get() = app.intents
    private val widgetHost get() = app.widgetHost
    private val widgetManager get() = AppWidgetManager.getInstance(app)
    private val usageTracker = AppUsageTracker(application, store)

    var apps by mutableStateOf<List<LaunchableApp>>(emptyList())
        private set
    /** Apps that support in-app search (`:yt`, etc.); refreshed with [reloadLaunchableApps]. */
    var searchableApps by mutableStateOf<List<ResolvedSearchApp>>(emptyList())
    var searchableReadyCount by mutableStateOf(0)
        private set
    var acceptedCommonPackages by mutableStateOf(store.acceptedCommonPackages)
        private set
    var loadingApps by mutableStateOf(true)
        private set
    val recents = mutableStateListOf<LaunchableApp>()
    var drawerRecent by mutableStateOf<List<AppUsageTracker.DrawerRecentApp>>(emptyList())
        private set
    private var recentsRefreshJob: Job? = null
    private var wallpaperPaletteJob: Job? = null
    private var recentsQueryJob: Job? = null
    private var appsReloadJob: Job? = null
    private var grantsObserved = false
    private val recentsIngestListener: (String) -> Unit = { pkg ->
        usageTracker.touchUsed(pkg)
        recentsRefreshJob?.cancel()
        recentsRefreshJob = viewModelScope.launch {
            bumpRecent(pkg)
            delay(250)
            refreshSystemRecents()
        }
    }

    var glanceSettings by mutableStateOf(store.glanceSettings)
        private set
    var deviceLoad by mutableStateOf(DeviceLoad.Snapshot())
        private set
    var multiBoards by mutableStateOf(store.multiBoards)
        private set
    var multiWidgetPickHost by mutableStateOf<String?>(null)
    var clock by mutableStateOf("")
        private set
    var date by mutableStateOf("")
        private set
    var greeting by mutableStateOf("Good morning")
        private set
    var weatherLabel by mutableStateOf("Weather")
        private set
    var grants by mutableStateOf(GrantState())
        private set
    var platformProfile by mutableStateOf(loadCachedPlatformProfile())
        private set
    var platformProbing by mutableStateOf(false)
        private set
    var deviceOsInfo by mutableStateOf(DeviceOsInfo.capture(getApplication()))
        private set
    var compatibilityReportSubmitted by mutableStateOf(store.compatibilityReportSubmitted)
        private set
    var persistentApps by mutableStateOf<List<PersistentApp>>(emptyList())
        private set
    var setupOpen by mutableStateOf(false)
    var tourOpen by mutableStateOf(false)
    var setupStep by mutableIntStateOf(0)
    private var setupOpenedByUser = false

    var notificationsOpen by mutableStateOf(false)
        private set
    /** Internal split of the single notifications window (full shade copy). */
    var notifPane by mutableStateOf(NotifPane.Messages)
        private set
    var systemNotifDropdownOpen by mutableStateOf(false)
    var quickSettingsOpen by mutableStateOf(false)
        private set
    var appDrawerOpen by mutableStateOf(false)
    /** Eats the tap that would otherwise land on whatever was under Uninstall. */
    var swallowPointer by mutableStateOf(false)
        private set
    var actionBoxOpen by mutableStateOf(false)
    var actionMenuOpen by mutableStateOf(false)
    /** App-menu Search: the pill only, and the query goes to that app. */
    var isolatedAppSearch by mutableStateOf(false)
        private set
    var actionTool by mutableStateOf<String?>(null)
        private set
    var eatActionEnter by mutableStateOf(false)
    var recentsOpen by mutableStateOf(false)
        private set
    var helpOpen by mutableStateOf(false)
    var commandPickerOpen by mutableStateOf(false)
    /** Command-menu folder waiting for an app pick. Null while typing a command. */
    var commandFolder by mutableStateOf<String?>(null)
        private set
    var barrelRollGen by mutableStateOf(0)
    var settingsRoute by mutableStateOf<SettingsRoute?>(null)
    /** Launcher settings live in their own task, so home back ignores this route. */
    var settingsExternal by mutableStateOf(false)
    var commandEditId by mutableStateOf<CommandEditId?>(null)
        private set
    /** `+` picked Open app / Quick combo — Your Commands opens with this kind. */
    var pendingYourCommandKind by mutableStateOf<UserShortcutKind?>(null)
        private set
    var pendingYourCommandPhrase by mutableStateOf("")
        private set
    var pendingNewAppShortcut by mutableStateOf<LaunchableApp?>(null)
        private set
    /** Set when the pending app is a known short name (`yt`, `waze`) rather than a word the user types. */
    var pendingCommonShortcut by mutableStateOf<com.madlauncher.action.CommonAppShortcut?>(null)
        private set
    var pendingNewAppRemaining by mutableStateOf(0)
        private set
    var newAppShortcutDraft by mutableStateOf("")
    var newAppShortcutError by mutableStateOf<String?>(null)
        private set
    private var pendingNewAppQueue = emptyList<LaunchableApp>()
    var appearanceSettings by mutableStateOf(store.appearanceSettings)
        private set
    var appearanceDraft by mutableStateOf(store.appearanceSettings)
    var appearanceEpoch by mutableStateOf(0)
    var iconPacks by mutableStateOf<List<com.madlauncher.data.IconPackResolver.PackInfo>>(emptyList())
        private set
    var iconStyles by mutableStateOf<List<IconStyleStore.Summary>>(emptyList())
        private set
    var iconStyleDesigners by mutableStateOf<List<IconStyleStore.Designer>>(emptyList())
        private set

    private val iconStyleListener: (String) -> Unit = { id ->
        refreshIconStyles()
        if (appearanceSettings.iconStyleId != id) {
            val next = appearanceSettings.copy(iconStyleId = id)
            appearanceSettings = next
            appearanceDraft = appearanceDraft.copy(iconStyleId = id)
            store.appearanceSettings = next
            AppearanceBridge.update(next)
            appearanceEpoch++
        }
    }
    var wallpaperPalette by mutableStateOf<WallpaperColorExtractor.WallpaperPalette?>(null)
    var wallpaperThemePrompt by mutableStateOf(false)
        private set
    private var pendingWallpaperSnapshot: WallpaperThemeWatch.Snapshot? = null
    private var ownWallpaperApply = false
    private var wallpaperCheckJob: Job? = null
    private var wallpaperReceiver: BroadcastReceiver? = null
    private var wallpaperColorsListener: Any? = null

    val settingsOpen: Boolean get() = settingsRoute != null

    val displayAppearance: AppearanceSettings
        get() = appearanceSettings

    /** Floating shade windows are retired. Notifications show on MadGlance badges. */
    val useMadShadeWindows: Boolean
        get() = false

    val useHelpWindow: Boolean
        get() = appearanceSettings.experimentalHelpWindow

    val useNavShortcuts: Boolean
        get() = appearanceSettings.experimentalNavShortcuts

    /** Shown under the nav-shortcuts toggle while Accessibility is being checked. */
    var navShortcutA11yNote by mutableStateOf<NavShortcutA11yNote?>(null)
        private set

    private var awaitingNavShortcutA11y = false

    val useMadRecents: Boolean
        get() = appearanceSettings.experimentalMadRecents

    val useWidgetBadges: Boolean
        get() = appearanceSettings.experimentalWidgetBadges

    fun socialBrowserMode(id: String): SocialBrowserApps.BrowserMode = SocialBrowserApps.mode(
        id,
        appearanceSettings.experimentalSocialBrowserMode,
        appearanceSettings.experimentalSocialBrowserApps,
        appearanceSettings.experimentalSocialBrowserOff,
    )

    fun customBrowserApps(): List<SocialBrowserApps.Custom> = appearanceSettings.customBrowserApps

    fun browserAppInstalled(id: String): Boolean =
        apps.any { SocialBrowserApps.idFor(it.packageName) == id }

    fun customBrowserInstalled(packageName: String): Boolean =
        apps.any { it.packageName.equals(packageName, ignoreCase = true) }

    /** Not installed yet: off until the user picks a choice. That choice is kept after install. */
    fun absentBrowserMode(id: String): SocialBrowserApps.BrowserMode =
        appearanceSettings.experimentalSocialBrowserMode[id] ?: SocialBrowserApps.BrowserMode.OFF

    fun socialBrowserEnabledCount(): Int =
        SocialBrowserApps.all.count {
            browserAppInstalled(it.id) && socialBrowserMode(it.id) != SocialBrowserApps.BrowserMode.OFF
        } + appearanceSettings.customBrowserApps.count { customBrowserInstalled(it.packageName) && it.enabled }

    fun socialBrowserTotalCount(): Int =
        SocialBrowserApps.all.count { browserAppInstalled(it.id) } +
            appearanceSettings.customBrowserApps.count { customBrowserInstalled(it.packageName) }

    fun absentBrowserCount(): Int =
        SocialBrowserApps.all.count { !browserAppInstalled(it.id) } +
            appearanceSettings.customBrowserApps.count { !customBrowserInstalled(it.packageName) }

    private fun allowsBrowser(packageName: String, command: SocialBrowserApps.BrowserCommand): Boolean =
        SocialBrowserApps.allowsCommand(
            packageName,
            command,
            appearanceSettings.experimentalSocialBrowserMode,
            appearanceSettings.experimentalSocialBrowserApps,
            appearanceSettings.experimentalSocialBrowserOff,
            appearanceSettings.customBrowserApps,
        )

    private fun browserMode(packageName: String): SocialBrowserApps.BrowserMode {
        val id = SocialBrowserApps.idFor(packageName)
        if (id != null) return socialBrowserMode(id)
        return appearanceSettings.customBrowserApps
            .firstOrNull { it.packageName.equals(packageName, ignoreCase = true) }
            ?.mode
            ?: SocialBrowserApps.BrowserMode.OFF
    }

    var toast by mutableStateOf<String?>(null)
        private set
    private var toastJob: Job? = null

    var liveNotifs by mutableStateOf<List<LiveNotif>>(emptyList())
        private set
    var listenerConnected by mutableStateOf(false)
        private set
    var binderFilter by mutableStateOf<String?>(null)
    val readIds = mutableStateListOf<String>()
    val dismissedIds = mutableStateListOf<String>()
    val floatingConvs = mutableStateListOf<FloatingConv>()
    private val outgoingByConversation = mutableStateMapOf<String, List<String>>()

    private fun syncAtPackages() {
        runCatching { MessagingAppRegistry.refresh(getApplication(), actionApps) }
    }
    private fun persistDismissedNotifs() {
        // Shade is source of truth — do not persist dismiss ghosts across process death.
        store.dismissedNotifKeys = emptySet()
        store.dismissedConversations = emptySet()
    }
    var actionQuery by mutableStateOf("")
    var composeApp by mutableStateOf<InstalledActionApp?>(null)
        private set
    var composeKind by mutableStateOf<ActionAppKind?>(null)
        private set
    var composeContact by mutableStateOf<ContactEntry?>(null)
        private set
    var searchScope by mutableStateOf<ResolvedSearchApp?>(null)
        private set
    /** True when the chip is the agent's ask bang, not its search bang. */
    var aiAskArmed by mutableStateOf(false)
        private set
    var bangScope by mutableStateOf<BangEntry?>(null)
        private set

    /** When set, the menu lists this bang's languages instead of the full bang list. */
    var revealedFamily by mutableStateOf<BangEntry?>(null)
        private set

    /** The language or bang row the user last chose, so the menu can show it stayed selected. */
    var searchPick by mutableStateOf<BangEntry?>(null)
        private set
    var contacts by mutableStateOf<List<ContactEntry>>(emptyList())
        private set
    var contactsSyncing by mutableStateOf(false)
        private set
    var contactsAllowed by mutableStateOf(false)
        private set
    var callContactQuery by mutableStateOf("")
        private set
    /** Name/number filter for @ messaging — kept after app pick clears [actionQuery]. */
    var recipientQuery by mutableStateOf("")
        private set
    /** `&` contact-first flow active (survives clearing the `&` prefix from the field). */
    var contactLookupActive by mutableStateOf(false)
        private set
    /** `calc` + space — in-box keypad so `=` does not flip Gboard back to letters. */
    var calcMode by mutableStateOf(false)
        private set
    /** Space addon for a common-app shortcut (clock reminder, calendar event, camera ready). */
    var spaceAddon by mutableStateOf<SpaceAddon?>(null)
        private set
    var spaceShortcutId by mutableStateOf<String?>(null)
        private set
    var stickyCompose by mutableStateOf(false)
        private set
    var translateFromCode by mutableStateOf<String?>(null)
        private set
    var translateToCode by mutableStateOf<String?>(null)
        private set
    var instantAnswer by mutableStateOf<InstantAnswer?>(null)
        private set
    var translatePreview by mutableStateOf<String?>(null)
        private set
    var translatePreviewBusy by mutableStateOf(false)
        private set
    var boxedTranslations by mutableStateOf<List<BoxedTranslation>>(emptyList())
        private set
    var boxedConversions by mutableStateOf<List<BoxedConversion>>(emptyList())
        private set
    private var conversionEpoch = 0
    var offlinePackReady by mutableStateOf(store.offlinePackReady)
        private set
    var offlineModules by mutableStateOf(store.offlineModuleIds)
        private set
    var offlineModuleBusy by mutableStateOf<String?>(null)
        private set
    var offlineCatalog by mutableStateOf<List<OfflinePack.Module>>(emptyList())
        private set
    private var instantAnswerJob: Job? = null
    private var translatePreviewJob: Job? = null
    private var pinRequestedCode: String? = null

    var notes by mutableStateOf(store.notes())
        private set
    var reminders by mutableStateOf(store.reminders())
        private set
    var floatingNote by mutableStateOf(store.notes().lastOrNull { it.floating })
        private set
    /** When set, [FloatingNote] should focus its text field for editing. */
    var editingStickyId by mutableStateOf<String?>(null)

    var scheduleDate by mutableStateOf("")
    var scheduleTime by mutableStateOf("")

    var preferredMessaging by mutableStateOf(store.preferredMessaging)
    var preferredEmail by mutableStateOf(store.preferredEmail)
    var preferredSocial by mutableStateOf(store.preferredSocial)
    var preferredNav by mutableStateOf(store.preferredNav)
    var actionBoxCommandsRev by mutableStateOf(0)
    var searchableSubmitRev by mutableStateOf(0)
        private set
    var searchableSubmittingPkg by mutableStateOf<String?>(null)
        private set
    var helpImproveSending by mutableStateOf(false)
        private set
    var helpImproveThanks by mutableStateOf(false)
        private set
    var independentActionBox by mutableStateOf(false)
        private set
    var settingsFromActionBox by mutableStateOf(false)
        private set
    var userAliases by mutableStateOf(store.userCommandAliases)
        private set
    var userShortcuts by mutableStateOf(store.userShortcuts)
        private set
    var customBangs by mutableStateOf(store.customBangs)
        private set
    var bangMarks by mutableStateOf(store.bangMarks)
        private set
    var searchEntries by mutableStateOf(store.searchEntries)
        private set
    var chatEntries by mutableStateOf(store.chatEntries)
        private set
    var chatFromNotifications by mutableStateOf(store.chatFromNotifications)
        private set
    var searchCreator by mutableStateOf<com.madlauncher.action.SearchCreatorSession?>(null)
        private set
    var searchCreatorPaste by mutableStateOf("")
        private set
    var peopleHits by mutableStateOf<List<com.madlauncher.action.PeopleHit>>(emptyList())
        private set
    var personSheet by mutableStateOf<com.madlauncher.action.PersonActions?>(null)
        private set
    private var peopleJob: Job? = null
    private var chatCallback: android.content.pm.LauncherApps.Callback? = null
    /** Bumped after [BangCatalog] finishes reading assets, so settings can redraw. */
    var bangCatalogRev by mutableStateOf(0)
        private set
    /** Word typed after `!+` when the `!` settings page opens. */
    var pendingBangPhrase by mutableStateOf("")
        private set
    var shortcutContactHits by mutableStateOf<List<ContactEntry>>(emptyList())
        private set
    var pendingUserShortcutPkg by mutableStateOf<String?>(null)
        private set
    var disabledBuiltInAliases by mutableStateOf(store.disabledBuiltInCommandAliases)
        private set
    var overlayStickyPending by mutableStateOf(false)
    var overlayGrantInFlight by mutableStateOf(false)

    var notifGeom by mutableStateOf(loadWindow("notif", 24f, 140f, 340f, 460f))
    var qsGeom by mutableStateOf(loadWindow("qs", 40f, 160f, 320f, 380f))
    var systemGeom by mutableStateOf(loadWindow("system", 28f, 100f, 340f, 440f))
    var actionGeom by mutableStateOf(loadWindow("action", 24f, 220f, 340f, 72f))
    var helpGeom by mutableStateOf(loadWindow("help", 32f, 100f, 340f, 480f))
    var settingsGeom by mutableStateOf(loadWindow("settings", 36f, 120f, 320f, 420f))
    var setupGeom by mutableStateOf(loadWindow("setup", 20f, 72f, 348f, 540f))
    var floatNotifW by mutableStateOf(store.floatNotifW)
        private set
    var floatNotifH by mutableStateOf(store.floatNotifH)
        private set

    private fun loadWindow(key: String, x: Float, y: Float, w: Float, h: Float): WindowGeom {
        val a = store.loadGeom(key, x, y, w, h)
        return WindowGeom(a[0], a[1], a[2], a[3])
    }

    fun saveWindow(kind: String, geom: WindowGeom) {
        when (kind) {
            "notif" -> notifGeom = geom
            "qs" -> qsGeom = geom
            "system" -> systemGeom = geom
            "action" -> actionGeom = geom
            "help" -> helpGeom = geom
            "settings" -> settingsGeom = geom
            "setup" -> setupGeom = geom
        }
        store.saveGeom(kind, geom.x, geom.y, geom.w, geom.h)
    }

    val hasOutsideTargets: Boolean
        get() = notificationsOpen || quickSettingsOpen || systemNotifDropdownOpen || helpOpen || settingsOpen || setupOpen ||
            openFolderId != null || floatingConvs.any { !it.minimized }

    fun dismissOutsideFloats() {
        notificationsOpen = false
        quickSettingsOpen = false
        systemNotifDropdownOpen = false
        helpOpen = false
        commandPickerOpen = false
        settingsRoute = null
        syncAppearanceDraft()
        if (!SetupWindowPolicy.keepOpen(
                setupOpen,
                store.setupDismissed,
                grants.requiredDone,
                independentActionBox,
            ) && !com.madlauncher.LauncherWindowDismiss.shouldPreserve()
        ) {
            setupOpen = false
        }
        openFolderId = null
        for (i in floatingConvs.indices) {
            if (!floatingConvs[i].minimized) {
                floatingConvs[i] = floatingConvs[i].copy(minimized = true)
            }
        }
    }

    /** Last-known on state for 3rd-party TileServices (no public state API). */
    private val customTileEnabled = mutableMapOf<String, Boolean>()
    private var qsTilesObserver: android.database.ContentObserver? = null

    var qsEditing by mutableStateOf(false)
    var qsReplaceId by mutableStateOf<String?>(null)
    var toggles by mutableStateOf(loadQsTiles())
        private set

    val availableQsTiles: List<QsTileSpec>
        get() {
            val have = toggles.map { it.id }.toSet()
            val fromSystem = SystemQsMirror.discoverExtraTiles(getApplication(), have)
                .map { QsTileSpec(it.id, it.label) }
            val fromCatalog = QsCatalog.all.filter { it.id !in have }
            return (fromSystem + fromCatalog).distinctBy { it.id }
        }

    private fun loadQsTiles(): List<ToggleItem> {
        val ctx = getApplication<Application>()
        val useMirror = isFeatureEnabled(PlatformFeature.QS_MIRROR)
        val mirrored = if (useMirror) SystemQsMirror.readTiles(ctx) else emptyList()
        if (mirrored.isNotEmpty()) {
            return mirrored.map { tile ->
                ToggleItem(
                    id = tile.id,
                    label = QsStateReader.liveLabel(ctx, tile.id, tile.label, tile.spec),
                    enabled = readTileEnabled(ctx, tile.id, tile.spec),
                    systemSpec = tile.spec,
                )
            }.also { list ->
                store.qsTileIds = list.map { it.id }
            }
        }
        // Fallback when Secure setting is empty / inaccessible.
        val device = QsStateReader.availableOnDevice(ctx)
        val saved = store.qsTileIds.filter { id -> device.any { it.id == id } || id.startsWith("custom:") }
        val ordered = LinkedHashSet<String>()
        saved.forEach { ordered.add(it) }
        device.forEach { ordered.add(it.id) }
        if (ordered.isEmpty()) QsCatalog.defaultIds.forEach { ordered.add(it) }
        return ordered.map { id ->
            val spec = SystemQsMirror.specForId(id) ?: id
            val fallback = QsCatalog.label(id)
            ToggleItem(
                id,
                QsStateReader.liveLabel(ctx, id, fallback, spec),
                readTileEnabled(ctx, id, spec),
                spec,
            )
        }
    }

    private fun readTileEnabled(ctx: Context, id: String, spec: String): Boolean {
        if (QsStateReader.canReadState(id, spec)) {
            return QsStateReader.isEnabled(ctx, id, spec)
        }
        if (id.startsWith("custom:")) {
            return customTileEnabled[id] ?: false
        }
        return QsStateReader.isEnabled(ctx, id, spec)
    }

    private fun persistQsTiles() {
        store.qsTileIds = toggles.map { it.id }
        // Keep the real status-bar row in the same order (extension / mirror).
        val specs = toggles.mapNotNull { tile ->
            tile.systemSpec.takeIf { it.isNotBlank() }
                ?: SystemQsMirror.specForId(tile.id)
        }
        SystemQsMirror.writeSpecs(getApplication(), specs)
    }

    var wallpaperPath by mutableStateOf(store.wallpaperPath)
        private set
    var dockSlots by mutableStateOf(store.dockSlots)
        private set
    var dockRow2Slots by mutableStateOf(store.dockRow2Slots)
        private set
    var dockSecondRowExpanded by mutableStateOf(false)
    var edgePanels by mutableStateOf(store.edgePanels)
        private set
    var expandedEdge by mutableStateOf<EdgeSide?>(null)
    var homePages by mutableStateOf(store.homePages)
        private set
    var homePageIndex by mutableStateOf(initialHomeIndex())
    var dockPickApp by mutableStateOf<LaunchableApp?>(null)
    var dockRevealed by mutableStateOf(false)
    var homeEditMode by mutableStateOf(false)
    var editingWidgetId by mutableStateOf<String?>(null)
    var homePagerLocked by mutableStateOf(false)

    fun lockHomePager() {
        homePagerLocked = true
    }

    fun unlockHomePagerIfIdle() {
        if (editingWidgetId == null && appHold == null) homePagerLocked = false
    }

    var widgetPickerOpen by mutableStateOf(false)
    var newsPickerOpen by mutableStateOf(false)
    var openFolderId by mutableStateOf<String?>(null)
    var newsProviders by mutableStateOf<List<NewsProvider>>(emptyList())
        private set
    var newsStories by mutableStateOf<List<NewsStory>>(emptyList())
        private set
    var newsLoading by mutableStateOf(false)
        private set
    var newsPlace by mutableStateOf<DevicePlace?>(null)
        private set
    var frequentApps by mutableStateOf<List<LaunchableApp>>(emptyList())
        private set
    var hasUsageAccess by mutableStateOf(false)
        private set
    var widgetCatalog by mutableStateOf<List<WidgetCatalogEntry>>(emptyList())
        private set
    var widgetCatalogLoading by mutableStateOf(false)
        private set
    var widgetBindIntent by mutableStateOf<Intent?>(null)
    var widgetConfigIntent by mutableStateOf<Intent?>(null)
    private var pendingMultiHostId: String? = null
    private var pendingAppWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var pendingAppWidgetSpan = 2 to 2
    private var pendingPlaceCol = -1
    private var pendingPlaceRow = -1
    var appHold by mutableStateOf<AppHold?>(null)
        private set
    var dragMoved by mutableStateOf(false)
        private set
    private var holdStartedAt = 0L
    private var lastHomeFlipMs = 0L
    var dragX by mutableStateOf(0f)
    var dragY by mutableStateOf(0f)
    var dragDropKey by mutableStateOf<String?>(null)
    var widgetResizePreview by mutableStateOf<Pair<String, Pair<Float, Float>>?>(null)
    var widgetMovePreview by mutableStateOf<Pair<String, Pair<Int, Int>>?>(null)
    /** When dragging a widget over another, the partner item id to swap with. */
    var widgetSwapPartnerId by mutableStateOf<String?>(null)
    var appMenu by mutableStateOf<AppHold?>(null)
    private var appMenuGuardUntil = 0L
    var iconEditTarget by mutableStateOf<String?>(null)
    var hiddenApps by mutableStateOf(store.hiddenApps)
        private set
    val dockDropRects = MutableList(HomeLayout.DOCK_ROW_SLOTS * 2) { RectF() }
    val homeDropRects = mutableMapOf<String, RectF>()
    fun clearHomeDropRectsForPage(pageIndex: Int) {
        val prefix = HomeDropHit.pagePrefix(pageIndex)
        homeDropRects.keys.filter { it.startsWith(prefix) }.forEach { homeDropRects.remove(it) }
    }

    fun setHomeDropRect(pageIndex: Int, col: Int, row: Int, grid: Int, rect: RectF) {
        pruneHomeDropRects(pageIndex, grid)
        if (col in 0 until grid && row in 0 until grid) {
            homeDropRects["$pageIndex:$col,$row"] = rect
        }
    }

    fun pruneHomeDropRects(pageIndex: Int, grid: Int) {
        val prefix = HomeDropHit.pagePrefix(pageIndex)
        homeDropRects.keys.filter { key ->
            if (!key.startsWith(prefix)) return@filter false
            val parsed = HomeDropHit.parseKey(key) ?: return@filter true
            parsed.second !in 0 until grid || parsed.third !in 0 until grid
        }.forEach { homeDropRects.remove(it) }
    }

    private fun pickHomeDrop(x: Float, y: Float): String? {
        return HomeDropHit.pick(homeDropRects, x, y, homePageIndex) { page, col, row ->
            val grid = homePages.getOrNull(page)?.let { gridSizeFor(it) } ?: return@pick false
            col in 0 until grid && row in 0 until grid
        }
    }
    /** Window-space bounds of laid-out home items (after cell padding), keyed by "pageIndex:itemId". */
    val homeItemHitRects = mutableMapOf<String, RectF>()
    val edgeDropRects = mutableMapOf<String, RectF>()

    fun setHomeItemHitRect(pageIndex: Int, itemId: String, rect: RectF?) {
        val key = "$pageIndex:$itemId"
        if (rect == null || rect.isEmpty) homeItemHitRects.remove(key)
        else homeItemHitRects[key] = RectF(rect)
    }

    fun gridSizeFor(page: HomePage): Int =
        HomeLayout.gridSizeFor(page, displayAppearance.homeGridSize)

    fun gridSizeFor(pageIndex: Int): Int =
        homePages.getOrNull(pageIndex)?.let { gridSizeFor(it) }
            ?: displayAppearance.homeGridSize.coerceIn(HomeLayout.MIN_GRID, HomeLayout.MAX_GRID)

    fun homeGridColumns(page: HomePage): Int = gridSizeFor(page)

    fun homeGridRows(page: HomePage): Int = gridSizeFor(page)

    fun setDefaultHomeGridSize(size: Int) {
        val clamped = HomeLayout.normalizeGridSize(size)
        patchAppearanceDraft { it.copy(homeGridSize = clamped) }
        applyThemeGridToEmptyPages(clamped)
        refreshFrequentApps()
    }

    private fun applyThemeGridToEmptyPages(size: Int) {
        var changed = false
        val next = homePages.map { page ->
            if (page.kind != HomePageKind.EMPTY) page
            else {
                changed = true
                clampPageItemsToGrid(page, size).copy(gridSize = size)
            }
        }
        if (!changed) return
        homePages = next
        store.homePages = next
    }

    fun setCurrentPageGridSize(size: Int) {
        val idx = homePageIndex
        val page = homePages.getOrNull(idx) ?: return
        if (page.kind != HomePageKind.EMPTY) return
        val clamped = HomeLayout.normalizeGridSize(size)
        replacePage(idx, clampPageItemsToGrid(page, clamped).copy(gridSize = clamped))
    }

    /**
     * True when a window-space point sits on a home desktop item (app / folder / widget).
     * Apps and folders use the full grid cell so a grab on a sparse/empty page starts a
     * drag instead of the wallpaper menu. Widgets still inset their edges so near-border
     * presses count as free wallpaper.
     */
    fun touchHitsHomeItem(windowX: Float, windowY: Float, pageIndex: Int = homePageIndex): Boolean {
        val page = homePages.getOrNull(pageIndex) ?: return false
        for (item in page.items) {
            val widgetish = item.isAppWidget ||
                item.widget.isNotBlank() ||
                item.kind.equals("glance", ignoreCase = true)
            if (!widgetish) {
                val spanX = item.spanX.toInt().coerceAtLeast(1)
                val spanY = item.spanY.toInt().coerceAtLeast(1)
                for (row in item.row until item.row + spanY) {
                    for (col in item.col until item.col + spanX) {
                        val cell = homeDropRects["$pageIndex:$col,$row"]
                        if (cell != null && cell.contains(windowX, windowY)) return true
                    }
                }
            }
            val rect = homeItemHitRects["$pageIndex:${item.id}"] ?: continue
            val inset = if (widgetish) homeItemEdgeInset(item, rect) else 0f
            if (rect.width() <= inset * 2f || rect.height() <= inset * 2f) {
                if (rect.contains(windowX, windowY)) return true
                continue
            }
            if (windowX >= rect.left + inset && windowX < rect.right - inset &&
                windowY >= rect.top + inset && windowY < rect.bottom - inset
            ) {
                return true
            }
        }
        return false
    }

    private fun homeItemEdgeInset(item: HomeItem, rect: RectF): Float {
        val widgetish = item.isAppWidget ||
            item.widget.isNotBlank() ||
            item.kind.equals("glance", ignoreCase = true)
        if (!widgetish) return 6f
        // Shrink widget hit box from the edges so free-space long-press works in the margin.
        val minSide = minOf(rect.width(), rect.height())
        return (minSide * 0.14f).coerceIn(18f, 56f)
    }

    val drawerApps: List<LaunchableApp>
        get() = apps.filter { it.packageName !in hiddenApps }

    fun sortDrawerApps(source: List<LaunchableApp>): List<LaunchableApp> {
        return when (displayAppearance.drawerSort) {
            DrawerSortId.NAME_AZ -> source.sortedBy { it.label.lowercase() }
            DrawerSortId.NAME_ZA -> source.sortedByDescending { it.label.lowercase() }
            DrawerSortId.MOST_USED -> {
                val stats = store.appLaunchStats
                source.sortedWith(
                    compareByDescending<LaunchableApp> { stats[it.packageName]?.count ?: 0 }
                        .thenByDescending { stats[it.packageName]?.lastUsed ?: 0L }
                        .thenBy { it.label.lowercase() },
                )
            }
        }
    }

    fun setDrawerSort(sort: DrawerSortId) {
        applyAppearance(appearanceSettings.copy(drawerSort = sort))
    }

    fun customIconPath(packageName: String): String? = store.customIconPath(packageName)

    val command: ActionCommand
        get() {
            when (composeKind) {
                ActionAppKind.Translator -> return ActionCommand.Translate(actionQuery)
                ActionAppKind.Notes -> return ActionCommand.NotePick(actionQuery)
                ActionAppKind.Ai -> return ActionCommand.AiAsk(actionQuery)
                ActionAppKind.Nav -> return ActionCommand.Navigate(actionQuery.trim())
                ActionAppKind.Contacts -> return ActionCommand.AddContact(actionQuery)
                ActionAppKind.Messaging, ActionAppKind.Email ->
                    if (composeApp == null) return ActionCommand.ChatPick(actionQuery)
                ActionAppKind.Social ->
                    if (composeApp == null) return ActionCommand.PostPick(actionQuery)
                ActionAppKind.VoiceCall ->
                    if (composeApp == null) return ActionCommand.Call(actionQuery.trim())
                ActionAppKind.VideoCall ->
                    if (composeApp == null) return ActionCommand.VideoCall(actionQuery.trim())
                else -> Unit
            }
            if (stickyCompose) {
                return ActionCommand.Note(actionQuery, floating = true)
            }
            pendingUserShortcutPkg?.let { pkg ->
                return ActionCommand.OpenApp(pkg, actionQuery.trim())
            }
            when (spaceAddon) {
                SpaceAddon.REMINDER -> return ActionCommand.Reminder(actionQuery)
                SpaceAddon.SCHEDULE -> return ActionCommand.Schedule(actionQuery)
                SpaceAddon.OPEN -> spaceShortcutId?.let { id ->
                    return ActionCommand.OpenCommonApp(id)
                }
                else -> Unit
            }
            if (contactLookupActive) {
                return ActionCommand.ContactLookup(
                    if (composeContact != null) "" else actionQuery.trim(),
                )
            }
            return CommandDetector.detect(actionQuery, skipUserShortcuts = calcMode).let(LanguageCommandPack::forward)
        }

    val mockNotifs = listOf(
        LiveNotif("m1", "com.google.android.apps.messaging", "Messages", "New message from Alice", "Are you free this evening?", "2m ago", 5, "sms|alice", listOf("Are you free this evening?"), canInlineReply = true, category = Notification.CATEGORY_MESSAGE),
        LiveNotif("m2", "com.google.android.calendar", "Calendar", "Meeting reminder", "Standup in 15 minutes — Daily sync", "8m ago", 4, "cal|standup", listOf("Standup in 15 minutes — Daily sync"), category = Notification.CATEGORY_EVENT),
        LiveNotif("m3a", "org.telegram.messenger", "Telegram", "Bob", "Check out this MAD launcher!", "12m ago", 3, "telegram|bob", listOf("Hey", "Check out this MAD launcher!"), canInlineReply = true, category = Notification.CATEGORY_MESSAGE),
        LiveNotif("m3b", "org.telegram.messenger", "Telegram", "Bob", "See you tonight", "11m ago", 3, "telegram|bob", listOf("Hey", "Check out this MAD launcher!", "See you tonight"), canInlineReply = true, category = Notification.CATEGORY_MESSAGE),
        LiveNotif("m4", "com.github.android", "GitHub", "CI passed", "mad-launcher #142", "1h ago", 2, "github|ci", listOf("mad-launcher #142"), category = Notification.CATEGORY_STATUS),
        LiveNotif("m5", "com.google.android.gm", "Gmail", "Deploy ready", "Release notes attached", "2h ago", 1, "gmail|deploy", listOf("Release notes attached"), category = Notification.CATEGORY_EMAIL),
        LiveNotif("m6", "com.android.systemui", "System UI", "Virtual SD card", "For storing photos and media", "Now", 6, "sys|sdcard", listOf("Virtual SD card"), ongoing = true, category = Notification.CATEGORY_SYSTEM),
    )

    private val notifSource: List<LiveNotif>
        get() = when {
            // Always prefer live data once the listener is connected — even if empty.
            // Falling back to mocks hid real notifications and made the panel look stuck.
            listenerConnected -> liveNotifs
            grants.notificationListener -> liveNotifs
            else -> mockNotifs
        }

    private val installedMessagingPkgs: Set<String>
        get() = NotificationHub.atPackageNames.ifEmpty {
            buildSet {
                addAll(actionApps.installed(ActionAppKind.Messaging).map { it.packageName })
                addAll(actionApps.installed(ActionAppKind.Email).map { it.packageName })
            }
        }

    private fun filteredSource(): List<LiveNotif> {
        val floating = floatingConvs.map { it.conversationId }.toSet()
        // Active shade is truth — do not hide rows with local dismiss ghosts.
        return notifSource.filter { it.conversationId !in floating }
    }

    val messagingNotifs: List<LiveNotif>
        get() {
            val filter = binderFilter
            // Long-press "Notifications": all alerts from that app (chat + other).
            if (filter != null) {
                return filteredSource()
                    .filter { it.packageName == filter }
                    .distinctBy { it.conversationId }
                    .sortedByDescending { it.postedAt }
            }
            val pkgs = installedMessagingPkgs
            return filteredSource()
                .filter { NotifClassifier.isMessagingWindow(it, pkgs) }
                .distinctBy { it.conversationId }
        }

    /** App label for notifications filtered to one app. */
    val binderFilterAppName: String?
        get() {
            val pkg = binderFilter ?: return null
            return notifSource.firstOrNull { it.packageName == pkg }?.appName
                ?: apps.firstOrNull { it.packageName == pkg }?.label
                ?: pkg
        }

    val systemNotifs: List<LiveNotif>
        get() {
            val pkgs = installedMessagingPkgs
            val runningPkgs = persistentApps.map { it.packageName }.toSet()
            return filteredSource()
                .filterNot { NotifClassifier.isMessagingWindow(it, pkgs) }
                // Media / ongoing players already listed under "Now playing / running"
                .filterNot { it.packageName in runningPkgs && (it.hasMediaSession || it.ongoing) }
                .distinctBy { it.key }
                .sortedByDescending { it.postedAt }
        }

    val displayedNotifs: List<LiveNotif>
        get() = messagingNotifs

    val unreadApps: List<UnreadApp>
        get() {
            val read = readIds.toSet()
            val dismissed = dismissedIds.toSet()
            val pkgs = installedMessagingPkgs
            return notifSource
                .filter {
                    it.key !in read &&
                        it.key !in dismissed &&
                        !NotificationHub.isDismissed(it.key) &&
                        !NotificationHub.isConversationDismissed(it.conversationId)
                }
                .filter { NotifClassifier.isMessagingWindow(it, pkgs) }
                .groupBy { it.packageName }
                .map { (pkg, items) -> UnreadApp(pkg, items.first().appName, items.size) }
        }

    /** System shade badge counts (OEM canShowBadge rules) — not MAD dismiss filters. */
    var systemBadgeCounts by mutableStateOf<Map<String, Int>>(emptyMap())
        private set

    /** Unread count for icon badges — any device with notification listener access. */
    fun unreadBadgeCount(packageName: String): Int {
        if (packageName.isBlank()) return 0
        if (!grants.notificationListener && !listenerConnected) return 0
        return systemBadgeCounts[packageName] ?: 0
    }

    val systemUnreadCount: Int
        get() {
            val read = readIds.toSet()
            val dismissed = dismissedIds.toSet()
            val pkgs = installedMessagingPkgs
            return notifSource.count {
                it.key !in read && it.key !in dismissed &&
                    !NotificationHub.isDismissed(it.key) &&
                    !NotificationHub.isConversationDismissed(it.conversationId) &&
                    !NotifClassifier.isMessagingWindow(it, pkgs)
            }
        }

    fun conversationThread(conversationId: String): List<LiveNotif> {
        return notifSource.filter { it.conversationId == conversationId }.sortedBy { it.postedAt }
    }

    fun conversationLines(conversationId: String): List<ThreadLine> {
        val incoming = conversationThread(conversationId)
            .flatMap { it.messages.ifEmpty { listOf(it.body) } }
            .filter { it.isNotBlank() }
            .distinct()
            .map { ThreadLine(it, outgoing = false) }
        val outgoing = outgoingByConversation[conversationId].orEmpty().map { ThreadLine(it, outgoing = true) }
        return (incoming + outgoing).takeLast(12)
    }

    fun latestInConversation(conversationId: String): LiveNotif? {
        return notifSource.filter { it.conversationId == conversationId }.maxByOrNull { it.postedAt }
    }

    private val persistentTracker = PersistentAppsTracker(application)

    private val remoteAppearance: (AppearanceSettings) -> Unit = { incoming ->
        if (incoming != appearanceSettings) {
            appearanceSettings = incoming
            appearanceDraft = incoming
            com.madlauncher.ui.BangSearchMarks.shown = incoming.showSearchMarks
            appearanceEpoch++
        }
    }

    init {
        IconStyleStore.addListener(iconStyleListener)
        if (com.madlauncher.BuildConfig.ACTION_BOX_APP) {
            independentActionBox = true
            setupOpen = false
        }
        CommandAliases.replaceExtras(userAliases)
        CommandAliases.replaceDisabledBuiltIns(disabledBuiltInAliases)
        CommonAppShortcuts.replaceDisabled(store.disabledCommonPhrases)
        UserShortcuts.replace(userShortcuts)
        migrateLocalizedBangKeywords()
        offlineCatalog = OfflinePack.catalog(getApplication())
        // Drop legacy ML Kit offline translate module if it was enabled.
        if ("translate" in offlineModules) saveOfflineModules(offlineModules)
        applyOfflineModules()
        viewModelScope.launch(Dispatchers.IO) {
            val text = runCatching {
                getApplication<Application>().assets.open("bangs.tsv")
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }
            }.getOrDefault("")
            BangCatalog.load(text)
            com.madlauncher.action.EmptySearchLinks.load(getApplication())
            runCatching { com.madlauncher.action.EmptySearchLinks.refresh(getApplication()) }
            withContext(Dispatchers.Main) {
                bangCatalogRev++
                refreshBangSearchMarks()
            }
        }
        refreshGrants()
        if (!com.madlauncher.BuildConfig.ACTION_BOX_APP) {
            migrateBuiltInWidgets()
            ensureDefaultGlanceWidget()
            registerChatShortcuts()
            ensureChatPeopleSearch()
            viewModelScope.launch(Dispatchers.IO) { reloadChats() }
            recoverOffGridHomeItems()
            applyAppearance(appearanceSettings, persist = false)
            AppearanceBridge.update(appearanceSettings)
            AppearanceBridge.addListener(remoteAppearance)
            clearStyleSheetReview()
            if (appearanceSettings.experimentalWidgetBadges && GlanceElements.UNREAD !in glanceSettings.enabled) {
                patchGlance { it.copy(enabled = it.enabled + GlanceElements.UNREAD) }
            }
            wallpaperPalette = WallpaperColorExtractor.decodeStored(store.appliedWallpaperPalette)
            startWallpaperWatch()
            scheduleWallpaperCheck()
            refreshClock()
            viewModelScope.launch {
                while (isActive) {
                    refreshClock()
                    deviceLoad = DeviceLoad.sample(getApplication())
                    val wait = if (glanceSettings.liveSeconds()) 1_000L else 15_000L
                    delay(wait)
                }
            }
            weatherLabel = WeatherFetcher.cachedLabel(getApplication()) ?: weatherLabel
            viewModelScope.launch {
                delay(800)
                refreshNews()
                while (isActive) {
                    delay(15 * 60_000)
                    refreshNews()
                }
            }
            viewModelScope.launch {
                delay(30 * 60_000)
                while (isActive) {
                    refreshWeather()
                    delay(30 * 60_000)
                }
            }
            viewModelScope.launch {
                while (isActive) {
                    persistentApps = persistentTracker.snapshot(liveNotifs)
                    delay(2_500)
                }
            }
        }
        contactsAllowed = contactsRepo.hasPermission()
        viewModelScope.launch {
            reloadLaunchableApps()
        }
        viewModelScope.launch {
            // Coalesce install/update storms; Clear-all used to restart icon loads every ~300ms.
            AppsReloadBus.tick.debounce(1_200).collect {
                reloadLaunchableApps()
            }
        }
        val shortcutListener = {
            viewModelScope.launch(Dispatchers.Main) {
                homePages = HomeLayout.recoverPages(store.homePages, displayAppearance.homeGridSize)
                store.homePages = homePages
                showToast("Home updated")
            }
            Unit
        }
        com.madlauncher.pin.ShortcutBus.addListener(shortcutListener)
        viewModelScope.launch {
            var lastMediaFingerprint = ""
            NotificationHub.items.collect { list ->
                liveNotifs = list
                RecipientHistory.mergeFromNotifs(store, list)
                // Keys present in the active shade are live again — clear local dismiss/read.
                val liveKeys = list.map { it.key }.toSet()
                dismissedIds.removeAll { it in liveKeys }
                readIds.removeAll { it in liveKeys }
                if (composeApp != null && composeContact == null &&
                    (composeKind == ActionAppKind.Messaging || composeKind == ActionAppKind.Email ||
                        composeKind == ActionAppKind.VoiceCall || composeKind == ActionAppKind.VideoCall)
                ) {
                    refreshContacts()
                }
                // Media widgets (YT Music, etc.) sometimes miss RemoteViews while a duplicate
                // pager host held the slot — nudge providers when the playing track changes.
                val mediaFp = list.filter { it.hasMediaSession }
                    .joinToString { "${it.packageName}|${it.title}|${it.body}" }
                if (mediaFp != lastMediaFingerprint) {
                    lastMediaFingerprint = mediaFp
                    list.filter { it.hasMediaSession }
                        .map { it.packageName }
                        .distinct()
                        .forEach { nudgeAppWidgetsForPackage(it) }
                }
            }
        }
        viewModelScope.launch {
            SystemBadgeHub.counts.collect { systemBadgeCounts = it }
        }
        viewModelScope.launch {
            NotificationHub.connected.collect { connected ->
                listenerConnected = connected
                if (connected) refreshPlatformProfile()
            }
        }
        viewModelScope.launch {
            NotificationHub.clearedKeys.collect { key ->
                // App or system cleared the status-bar notif (opened/read in-app, etc.).
                if (key !in readIds) readIds.add(key)
                if (key !in dismissedIds) dismissedIds.add(key)
                val conv = liveNotifs.firstOrNull { it.key == key }?.conversationId
                liveNotifs = liveNotifs.filterNot {
                    it.key == key || (conv != null && it.conversationId == conv)
                }
                // Drop floating chips for conversations that no longer have any live notifs.
                val goneConvs = floatingConvs.filter { fc ->
                    liveNotifs.none { it.conversationId == fc.conversationId }
                }.map { it.conversationId }
                if (goneConvs.isNotEmpty()) {
                    floatingConvs.removeAll { it.conversationId in goneConvs }
                }
                persistDismissedNotifs()
            }
        }
        viewModelScope.launch {
            NotificationHub.clearedConversations.collect { conversationId ->
                val keys = liveNotifs.filter { it.conversationId == conversationId }.map { it.key }
                keys.forEach { key ->
                    if (key !in readIds) readIds.add(key)
                    if (key !in dismissedIds) dismissedIds.add(key)
                }
                liveNotifs = liveNotifs.filterNot { it.conversationId == conversationId }
                floatingConvs.removeAll { it.conversationId == conversationId }
                persistDismissedNotifs()
            }
        }
        if (!com.madlauncher.BuildConfig.ACTION_BOX_APP) {
            viewModelScope.launch(Dispatchers.IO) {
                val path = store.wallpaperPath ?: return@launch
                val file = File(path)
                if (!file.exists()) return@launch
                if (WallpaperApplier.applyFile(getApplication(), file)) {
                    store.wallpaperPath = null
                    withContext(Dispatchers.Main) { wallpaperPath = null }
                }
            }
            registerQsMirrorObservers()
            RecentsIngest.addListener(recentsIngestListener)
        }
    }

    private fun registerQsMirrorObservers() {
        val ctx = getApplication<Application>()
        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        qsTilesObserver?.let { ctx.contentResolver.unregisterContentObserver(it) }
        qsTilesObserver = object : android.database.ContentObserver(handler) {
            override fun onChange(selfChange: Boolean) {
                reloadQsTilesFromSystem()
            }
        }.also { observer ->
            ctx.contentResolver.registerContentObserver(
                android.provider.Settings.Secure.getUriFor("sysui_qs_tiles"),
                false,
                observer,
            )
        }
        viewModelScope.launch {
            while (isActive) {
                if (quickSettingsOpen) refreshQsStates()
                delay(1200)
            }
        }
    }

    private fun refreshClock() {
        val now = Date()
        clock = DateFormat.getTimeInstance(DateFormat.SHORT).format(now).uppercase()
        date = DateFormat.getDateInstance(DateFormat.FULL).format(now)
        greeting = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 0..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    fun refreshGrants() {
        val ctx = getApplication<Application>()
        val previous = grants
        grants = PermissionChecker.snapshot(ctx)
        contactsAllowed = grants.contacts
        val first = !grantsObserved
        grantsObserved = true
        if (!com.madlauncher.BuildConfig.ACTION_BOX_APP) {
            SmsInboxMonitor.start(ctx)
        }
        if (independentActionBox) {
            setupOpen = false
        } else if (com.madlauncher.LauncherWindowDismiss.shouldPreserve() && setupOpen) {
            // Stay on screen while the user is in a grant / battery dialog.
        } else if (!appearanceSettings.homeStyleChosen && !store.setupDismissed &&
            !com.madlauncher.platform.MadOsRuntime.isMadOs(ctx)
        ) {
            setupOpen = true
        } else if (!store.setupDismissed && !grants.requiredDone && !com.madlauncher.platform.MadOsRuntime.isMadOs(ctx)) {
            setupOpen = true
        } else if (!setupOpenedByUser && (
                grants.requiredDone || com.madlauncher.platform.MadOsRuntime.isMadOs(ctx)
                )
        ) {
            setupOpen = false
        }
        if (!setupOpen && !tourOpen && store.setupDismissed && !store.tourSeen && !independentActionBox &&
            !com.madlauncher.BuildConfig.ACTION_BOX_APP
        ) {
            tourOpen = true
        }
        if (com.madlauncher.BuildConfig.ACTION_BOX_APP) return
        val locationTurnedOn = !previous.location && grants.location
        if (first || locationTurnedOn) {
            refreshWeather()
            if (grants.location) refreshNewsProviders()
        }
        // Cold start probes once, after the app list is warm. Later grant changes probe alone.
        if (!first && previous != grants) refreshPlatformProfile()
    }

    /** Home came forward. Grants and recents only — not a package rescan. */
    fun onHomeResume() {
        refreshGrants()
        // Light refresh: Overview Clear all must not wait on multi-day UsageEvents.
        refreshSystemRecents(heavy = false)
        onHostResume()
    }

    fun featureStatus(feature: PlatformFeature): FeatureStatus = platformProfile.status(feature)

    fun isFeatureEnabled(feature: PlatformFeature): Boolean = platformProfile.isEnabled(feature)

    fun isXiaomiPlatform(): Boolean {
        if (com.madlauncher.platform.MadOsRuntime.isMadOs(getApplication())) return false
        val f = platformProfile.oemFamily
        return f == OemFamily.XIAOMI_HYPEROS || f == OemFamily.MIUI
    }

    fun refreshPlatformProfile(recheckDelayMs: Long = 0L, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            platformProbing = true
            try {
                val ctx = getApplication<Application>()
                val probed = withContext(Dispatchers.IO) {
                    val family = PlatformDetector.detect(ctx)
                    val profile = PlatformProber.probe(ctx, family, recheckDelayMs)
                    Triple(family, profile, DeviceOsInfo.capture(ctx))
                }
                val (family, profile, device) = probed
                platformProfile = profile
                PlatformBridge.update(profile)
                deviceOsInfo = device
                store.savePlatformCapabilities(
                    family = family.name,
                    caps = profile.capabilities.mapKeys { it.key.name }.mapValues { it.value.name },
                    probedAt = profile.probedAtMillis,
                )
                store.actionBoxCatalog = profile.actionBoxCatalog
            } finally {
                platformProbing = false
                onComplete()
            }
        }
    }

    /** Re-probe only. Upload is a separate confirm dialog. */
    fun recheckCompatibility(onComplete: () -> Unit = {}) {
        refreshPlatformProfile(recheckDelayMs = 400L, onComplete = onComplete)
    }

    /**
     * Re-check then upload. Prefer [recheckCompatibility] + confirm, then this.
     */
    fun recheckAndUploadCompatibilityReport(
        userName: String = "",
        userEmail: String = "",
        userNotes: String = "",
        onComplete: () -> Unit = {},
    ) {
        uploadCompatibilityReport(userName, userEmail, userNotes, onComplete)
    }

    fun uploadCompatibilityReport(
        userName: String = "",
        userEmail: String = "",
        userNotes: String = "",
        onComplete: () -> Unit = {},
    ) {
        viewModelScope.launch {
            try {
                val ctx = getApplication<Application>()
                val report = buildCompatibilityReport(userName, userEmail, userNotes)
                val result = FeedbackSubmitter.submitCompatibilityReport(ctx, report)
                store.compatibilityReportSubmitted = true
                compatibilityReportSubmitted = true
                showToast(result.message)
            } finally {
                onComplete()
            }
        }
    }

    fun openSystemShade() {
        if (!isFeatureEnabled(PlatformFeature.SYSTEM_SHADE_EXPAND)) {
            showToast("System shade unavailable on this device")
            return
        }
        val ok = SystemShadeController.expandNotifications(getApplication())
        if (!ok) showToast("Could not open system shade")
    }

    private fun loadCachedPlatformProfile(): PlatformProfile {
        val familyName = store.platformOemFamily
        val family = runCatching { OemFamily.valueOf(familyName.orEmpty()) }.getOrDefault(OemFamily.UNKNOWN)
        val cached = store.loadPlatformCapabilities()
        val caps = if (cached.isEmpty()) {
            PlatformProfile.baseline(family)
        } else {
            cached.mapNotNull { (k, v) ->
                val feature = runCatching { PlatformFeature.valueOf(k) }.getOrNull() ?: return@mapNotNull null
                val status = runCatching { FeatureStatus.valueOf(v) }.getOrNull() ?: return@mapNotNull null
                feature to status
            }.toMap()
        }
        return PlatformProfile.build(
            family,
            caps,
            store.platformProbeAt,
            actionBoxCatalog = store.actionBoxCatalog,
        )
    }

    private fun suppressQsToggleError(): Boolean {
        val s = featureStatus(PlatformFeature.QS_TOGGLE_SYNC)
        return s == FeatureStatus.DEGRADED || s == FeatureStatus.UNKNOWN
    }

    private fun madVersionName(): String {
        return runCatching {
            val ctx = getApplication<Application>()
            ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName
        }.getOrNull() ?: "?"
    }

    fun buildCompatibilityReport(
        userName: String = "",
        userEmail: String = "",
        userNotes: String = "",
    ): CompatibilityReport {
        return CompatibilityReport(
            device = deviceOsInfo,
            madVersion = madVersionName(),
            probedAtMillis = platformProfile.probedAtMillis,
            features = platformProfile.capabilities,
            grants = grants,
            userNotes = userNotes,
            userName = userName,
            userEmail = userEmail,
            actionBoxCatalog = platformProfile.actionBoxCatalog.ifBlank { store.actionBoxCatalog },
        )
    }

    fun submitCompatibilityReport(
        userName: String,
        userEmail: String,
        userNotes: String,
        onComplete: () -> Unit = {},
    ) {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val report = buildCompatibilityReport(userName, userEmail, userNotes)
            val result = FeedbackSubmitter.submitCompatibilityReport(ctx, report)
            store.compatibilityReportSubmitted = true
            compatibilityReportSubmitted = true
            showToast(result.message)
            onComplete()
        }
    }

    fun skipCompatibilityReport() {
        store.compatibilityReportSubmitted = true
        compatibilityReportSubmitted = true
        showToast("Report skipped")
    }

    @Volatile
    private var appsReloadQueued = false

    fun reloadLaunchableApps() {
        // Never cancel a mid-flight icon load — Clear-all package storms used to restart
        // loadLaunchableApps for 30s+ and blank every home icon. Queue one follow-up instead.
        if (appsReloadJob?.isActive == true) {
            appsReloadQueued = true
            return
        }
        val job = viewModelScope.launch {
            val self = coroutineContext[Job]
            do {
                appsReloadQueued = false
                val cold = apps.isEmpty()
                var showedCache = false
                if (cold) {
                    val cached = withContext(Dispatchers.IO) { appsRepo.loadCachedApps() }
                    if (isActive && apps.isEmpty() && cached.isNotEmpty()) {
                        apps = cached
                        showedCache = true
                        loadingApps = false
                        restoreRecentsFromStore()
                    } else if (apps.isEmpty()) {
                        loadingApps = true
                    }
                }
                try {
                    val ctx = getApplication<Application>()
                    val previousApps = apps
                    val list = withContext(Dispatchers.IO) {
                        if (!isActive) return@withContext null
                        appsRepo.loadLaunchableApps()
                    } ?: return@launch
                    if (!isActive) return@launch
                    val reused = if (showedCache) list else reuseLaunchableApps(previousApps, list)
                    if (reused !== apps) apps = reused
                    if (appsReloadJob === self) loadingApps = false
                    restoreRecentsFromStore()
                    withContext(Dispatchers.IO) {
                        if (!isActive) return@withContext
                        runCatching { appsRepo.saveAppCache(list) }
                        actionApps.invalidate()
                        actionApps.warm()
                        val usage = store.appLaunchStats
                        val resolved = runCatching {
                            SearchableApps.resolveAll(ctx, list) { pkg -> usage[pkg]?.count ?: 0 }
                        }.getOrDefault(emptyList())
                        val ready = AppSpaceCapability.partition(ctx, list, resolved, ctx.packageName).first.size
                        runCatching { MessagingAppRegistry.refresh(ctx, actionApps) }
                        if (grants.readSms) runCatching { SmsInboxMonitor.refresh(ctx) }
                        withContext(Dispatchers.Main) {
                            if (!isActive || appsReloadJob !== self) return@withContext
                            searchableApps = resolved
                            searchableReadyCount = ready
                        }
                    }
                    if (!isActive || appsReloadJob !== self) return@launch
                    refreshSystemRecents(heavy = !cold)
                    migrateDockDefaults()
                    refreshFrequentApps()
                    refreshNewsProviders()
                    pruneUninstalledApps()
                    syncCategoryAliases()
                    refreshBangSearchMarks()
                    noteNewAppsOnHome()
                    syncHomeStyle()
                    refreshPlatformProfile()
                } finally {
                    if (appsReloadJob === self) loadingApps = false
                }
            } while (appsReloadQueued && isActive)
        }
        appsReloadJob = job
    }

    /** Keep the same icon instances when the home grid did not change. */
    private fun reuseLaunchableApps(
        previous: List<LaunchableApp>,
        loaded: List<LaunchableApp>,
    ): List<LaunchableApp> {
        if (previous.size == loaded.size &&
            previous.zip(loaded).all { (old, fresh) -> old.id == fresh.id && old.label == fresh.label }
        ) {
            return previous
        }
        val byId = previous.associateBy { it.id }
        return loaded.map { fresh ->
            val old = byId[fresh.id]
            if (old != null && old.label == fresh.label && old.icon != null) old else fresh
        }
    }

    private fun restoreRecentsFromStore() {
        if (recents.isNotEmpty()) return
        val byId = apps.associateBy { it.id }
        val hidden = store.dismissedRecentPackages
        store.recentAppIds.mapNotNull { byId[it] }
            .filter { it.packageName !in hidden }
            .forEach { recents.add(it) }
    }

    fun refreshSystemRecents(heavy: Boolean = true) {
        hasUsageAccess = usageTracker.hasUsageAccess()
        val recentsPool = apps.toList().ifEmpty { drawerApps }
        val drawerPool = drawerApps
        if (recentsPool.isEmpty() && drawerPool.isEmpty()) return
        recentsQueryJob?.cancel()
        val job = viewModelScope.launch(Dispatchers.IO) {
            val self = coroutineContext[Job]
            val next = if (recentsPool.isEmpty()) {
                emptyList()
            } else {
                usageTracker.recents(recentsPool, heavy = heavy)
            }
            val drawer = usageTracker.drawerRecentRow(
                next,
                drawerPool.ifEmpty { recentsPool },
                heavy = heavy,
            )
            withContext(Dispatchers.Main) {
                applyVisibleRecents(next)
                drawerRecent = drawer
            }
            // Catch up usage history after the UI is back — not on the Clear-all critical path.
            if (!heavy) {
                delay(1_200L)
                if (recentsQueryJob !== self || !isActive) return@launch
                val deep = if (recentsPool.isEmpty()) {
                    emptyList()
                } else {
                    usageTracker.recents(recentsPool, heavy = true)
                }
                val deepDrawer = usageTracker.drawerRecentRow(
                    deep,
                    drawerPool.ifEmpty { recentsPool },
                    heavy = true,
                )
                withContext(Dispatchers.Main) {
                    if (recentsQueryJob !== self) return@withContext
                    applyVisibleRecents(deep)
                    drawerRecent = deepDrawer
                }
            }
        }
        recentsQueryJob = job
    }

    override fun onCleared() {
        AppearanceBridge.removeListener(remoteAppearance)
        IconStyleStore.removeListener(iconStyleListener)
        RecentsIngest.removeListener(recentsIngestListener)
        stopWallpaperWatch()
        chatCallback?.let { callback ->
            runCatching { getApplication<Application>().getSystemService(android.content.pm.LauncherApps::class.java)?.unregisterCallback(callback) }
        }
        super.onCleared()
    }

    private fun applyVisibleRecents(next: List<LaunchableApp>) {
        val hidden = store.dismissedRecentPackages
        val visible = if (hidden.isEmpty()) next else next.filter { it.packageName !in hidden }
        recents.clear()
        recents.addAll(visible)
        store.recentAppIds = recents.map { it.id }
    }

    fun dismissRecent(app: LaunchableApp) {
        val pkg = app.packageName
        if (pkg.isBlank()) return
        store.dismissedRecentPackages = store.dismissedRecentPackages + pkg
        recents.removeAll { it.packageName == pkg }
        store.recentAppIds = recents.map { it.id }
        val label = app.label
        viewModelScope.launch(Dispatchers.Main) {
            val outcome = RecentTaskDismisser.dismiss(getApplication(), pkg, label)
            if (outcome == RecentTaskDismisser.Outcome.UNAVAILABLE) {
                showToast(overlayString(R.string.recents_dismiss_unavailable))
            }
        }
    }

    fun dismissAllRecents() {
        val apps = recents.map { it.packageName to it.label }
        store.dismissedRecentPackages = store.dismissedRecentPackages + apps.map { it.first }
        recents.clear()
        store.recentAppIds = emptyList()
        viewModelScope.launch(Dispatchers.Main) {
            val outcome = RecentTaskDismisser.dismissAll(getApplication(), apps)
            if (outcome == RecentTaskDismisser.Outcome.UNAVAILABLE) {
                showToast(overlayString(R.string.recents_dismiss_unavailable))
            }
        }
    }

    private fun undismissRecent(packageName: String) {
        val current = store.dismissedRecentPackages
        if (packageName !in current) return
        store.dismissedRecentPackages = current - packageName
    }

    private fun initialHomeIndex(): Int {
        val lastId = store.lastHomePageId
        if (lastId.isNotBlank()) {
            val lastIdx = homePages.indexOfFirst { it.id == lastId }
            if (lastIdx >= 0) return lastIdx
        }
        val id = store.homePageId
        val idx = homePages.indexOfFirst { it.id == id }
        return if (idx >= 0) idx else 0
    }

    fun persistLastHomePageIndex() {
        homePages.getOrNull(homePageIndex)?.id?.takeIf { it.isNotBlank() }?.let {
            store.lastHomePageId = it
        }
    }

    fun setAsHomePage(pageId: String) {
        store.homePageId = pageId
        val idx = homePages.indexOfFirst { it.id == pageId }
        if (idx >= 0) homePageIndex = idx
        showToast(overlayString(R.string.home_screen_set))
    }

    fun designatedHomeIndex(): Int {
        val id = store.homePageId
        val idx = homePages.indexOfFirst { it.id == id }
        return if (idx >= 0) idx else 0
    }

    fun storeHomePageId(): String = store.homePageId

    fun hostIndependentActionBox() {
        independentActionBox = true
        setupOpen = false
        CommandAliases.replaceExtras(userAliases)
        CommandAliases.replaceDisabledBuiltIns(disabledBuiltInAliases)
        CommonAppShortcuts.replaceDisabled(store.disabledCommonPhrases)
        UserShortcuts.replace(userShortcuts)
    }

    fun openActionBoxSettings() {
        val ctx = getApplication<Application>()
        ctx.startActivity(
            Intent(ctx, com.madlauncher.ActionBoxSettingsActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
        )
        closeActionBox()
    }

    fun addCommandAlias(target: AliasTarget, phrase: String) {
        val word = phrase.trim()
        if (word.isEmpty()) return
        val stock = CommandAliases.stockPhrases(target).any { it.equals(word, ignoreCase = true) }
        if (stock) {
            disabledBuiltInAliases = disabledBuiltInAliases - word.lowercase()
            store.disabledBuiltInCommandAliases = disabledBuiltInAliases
            CommandAliases.replaceDisabledBuiltIns(disabledBuiltInAliases)
        } else {
            userAliases = userAliases.withAdded(target, word)
            store.userCommandAliases = userAliases
            CommandAliases.replaceExtras(userAliases)
        }
        actionBoxCommandsRev++
    }

    fun removeCommandAlias(target: AliasTarget, phrase: String) {
        val stock = CommandAliases.stockPhrases(target).any { it.equals(phrase, ignoreCase = true) }
        if (stock) {
            disabledBuiltInAliases = disabledBuiltInAliases + phrase.lowercase()
            store.disabledBuiltInCommandAliases = disabledBuiltInAliases
            CommandAliases.replaceDisabledBuiltIns(disabledBuiltInAliases)
        } else {
            userAliases = userAliases.withRemoved(target, phrase)
            store.userCommandAliases = userAliases
            CommandAliases.replaceExtras(userAliases)
        }
        actionBoxCommandsRev++
    }

    fun renameCommandAlias(target: AliasTarget, oldPhrase: String, newPhrase: String) {
        val next = newPhrase.trim()
        if (next.isEmpty()) {
            removeCommandAlias(target, oldPhrase)
            return
        }
        if (next.equals(oldPhrase, ignoreCase = true)) return
        removeCommandAlias(target, oldPhrase)
        addCommandAlias(target, next)
    }

    fun addUserShortcut(
        phrases: List<String>,
        packageName: String,
        kind: UserShortcutKind = UserShortcutKind.OPEN_APP,
        combo: UserShortcutCombo? = null,
        contact: UserShortcutContact? = null,
    ): String? {
        val words = phrases.mapNotNull { UserShortcuts.normalizePhrase(it) }.distinctBy { it.lowercase() }
        if (words.isEmpty()) return overlayString(R.string.action_box_shortcut_need_words)
        if (packageName.isBlank()) {
            return overlayString(
                if (kind == UserShortcutKind.COMBO) R.string.action_box_shortcut_pick_combo_app
                else R.string.action_box_shortcut_pick_app,
            )
        }
        if (kind == UserShortcutKind.COMBO && combo == null) {
            return overlayString(R.string.action_box_shortcut_pick_combo)
        }
        words.forEach { word ->
            reservedShortcutReason(word)?.let { return it }
        }
        val item = UserShortcut(
            id = System.currentTimeMillis().toString(),
            phrases = words,
            packageName = packageName.trim(),
            kind = kind,
            combo = if (kind == UserShortcutKind.COMBO) combo else null,
            contact = if (kind == UserShortcutKind.COMBO && combo?.usesContact == true) contact else null,
        )
        persistUserShortcuts(userShortcuts + item)
        return null
    }

    private var launcherAtHome = false
    private var newAppsJob: Job? = null

    /**
     * Home screen became visible. The first visit only records installed apps.
     * Later visits offer a short name for a known app, or a 2–3 letter word for any other new app.
     */
    fun noteNewAppsOnHome() {
        if (com.madlauncher.BuildConfig.ACTION_BOX_APP) return
        if (!launcherAtHome || loadingApps) return
        if (settingsRoute != null && !settingsExternal) return
        if (pendingNewAppShortcut != null) return
        val facts = actionApps.peekPackageFacts()
        if (facts != null) {
            applyNewApps(facts)
            return
        }
        if (newAppsJob?.isActive == true) return
        newAppsJob = viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) { actionApps.packageFacts() }
            if (!isActive || !launcherAtHome) return@launch
            applyNewApps(loaded)
        }
    }

    private fun applyNewApps(facts: Map<String, ActionApps.PackageFact>) {
        if ((settingsRoute != null && !settingsExternal) || pendingNewAppShortcut != null) return
        val self = getApplication<Application>().packageName
        val current = apps.filterNot { it.packageName.equals(self, ignoreCase = true) }
            .distinctBy { it.packageName }
        val commonIds = CommonAppShortcuts.catalog.flatMap { item ->
            item.packages.map { it to item.id }
        }.toMap()
        val previouslyKnown = store.knownAbsPackages
        val placedByPackage = current.associate { app ->
            val fact = facts[app.packageName]
            app.packageName to ActionApps.placedKinds(
                app.label,
                app.packageName,
                fact?.category ?: android.content.pm.ApplicationInfo.CATEGORY_UNDEFINED,
                fact?.game == true,
            )
        }
        fileFuturePlacedApps(previouslyKnown, placedByPackage)
        syncCategoryAliases(facts)
        val recognized = placedByPackage.filterValues { it.isNotEmpty() }.keys
        val plan = NewAppPrompts.plan(
            currentPackages = current.map { it.packageName },
            known = store.knownAbsPackages,
            skipped = store.skippedAbsNewApps,
            shortcutPackages = userShortcuts.map { it.packageName }.toSet(),
            commonIdByPackage = commonIds,
            recognizedPackages = recognized,
        )
        val learned = plan.markKnown + plan.prompts.map { it.packageName }
        if (plan.snapshotAll || learned.isNotEmpty()) {
            store.knownAbsPackages = store.knownAbsPackages + learned
        }
        pendingNewAppQueue = emptyList()
        pendingNewAppShortcut = null
        pendingNewAppRemaining = 0
    }

    /** Full label (`Perplexity - Ask Anything`) or the saved product word (`perplexity`). */
    private fun categoryAppForQuery(raw: String): LaunchableApp? {
        val q = raw.trim()
        if (q.isEmpty()) return null
        apps.filter { it.label.equals(q, ignoreCase = true) }.singleOrNull()?.let { return it }
        if (q.any { it.isWhitespace() }) return null
        val pkg = store.categoryAliasWords.firstNotNullOfOrNull { line ->
            val parts = line.split('\t')
            if (parts.size == 2 && parts[1].equals(q, ignoreCase = true)) parts[0] else null
        } ?: return null
        return apps.firstOrNull { it.packageName == pkg }
    }

    /** A recognized app gets one typed word when the catalog does not already have it. */
    private fun syncCategoryAliases() {
        val facts = actionApps.peekPackageFacts()
        if (facts != null) {
            syncCategoryAliases(facts)
            return
        }
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) { actionApps.packageFacts() }
            if (isActive) syncCategoryAliases(loaded)
        }
    }

    private fun syncCategoryAliases(facts: Map<String, ActionApps.PackageFact>) {
        val installed = apps.map { it.packageName }.toSet()
        val kept = store.categoryAliasWords.filter { it.substringBefore('\t') in installed }.toMutableSet()
        val used = mutableSetOf<String>()
        CommonAppShortcuts.allPhrases().forEach { used.add(it.lowercase()) }
        UserShortcuts.allPhrases().forEach { used.add(it.lowercase()) }
        kept.forEach { line -> used.add(line.substringAfter('\t').lowercase()) }
        for (app in apps) {
            if (kept.any { it.startsWith("${app.packageName}\t") }) continue
            val fact = facts[app.packageName]
            val kinds = ActionApps.placedKinds(
                app.label,
                app.packageName,
                fact?.category ?: android.content.pm.ApplicationInfo.CATEGORY_UNDEFINED,
                fact?.game == true,
            )
            if (kinds.isEmpty()) continue
            val word = CategoryAlias.word(app.label) ?: continue
            if (word in used) continue
            val phrases = CommonAppShortcuts.byPackage(app.packageName)?.phrases.orEmpty()
            if (phrases.any { it.equals(word, ignoreCase = true) }) continue
            kept.add("${app.packageName}\t$word")
            used.add(word)
        }
        if (kept != store.categoryAliasWords) store.categoryAliasWords = kept
    }

    /** A later install is filed into the command it matches. The first home visit only snapshots. */
    private fun fileFuturePlacedApps(
        previouslyKnown: Set<String>,
        placedByPackage: Map<String, Set<ActionAppKind>>,
    ) {
        if (previouslyKnown.isEmpty()) return
        var changed = false
        for ((pkg, kinds) in placedByPackage) {
            if (pkg in previouslyKnown || kinds.isEmpty()) continue
            for (kind in kinds) {
                if (pkg in store.commandHidden(kind.name)) continue
                val extra = store.commandExtra(kind.name)
                if (pkg in extra) continue
                store.setCommandExtra(kind.name, extra + pkg)
                changed = true
            }
        }
        if (changed) actionBoxCommandsRev++
    }

    fun acceptCommonNewApp() {
        val app = pendingNewAppShortcut ?: return
        val common = pendingCommonShortcut ?: return
        val phrases = common.phrases.map { it.lowercase() }.toSet()
        val next = store.disabledCommonPhrases - phrases
        store.disabledCommonPhrases = next
        CommonAppShortcuts.replaceDisabled(next)
        store.knownAbsPackages = store.knownAbsPackages + app.packageName
        acceptedCommonPackages = store.acceptedCommonPackages + app.packageName
        store.acceptedCommonPackages = acceptedCommonPackages
        val word = common.phrases.minBy { it.length }
        showToast(overlayString(R.string.action_box_command_added, word))
        advanceNewAppQueue(app.packageName)
    }

    fun absShortcutSuggestions(app: LaunchableApp): List<String> =
        AbsShortcutSuggest.phrases(app.label, app.packageName)
            .filter { reservedShortcutReason(it) == null }
            .take(6)

    fun pickNewAppShortcutSuggestion(phrase: String) {
        newAppShortcutDraft = phrase
        newAppShortcutError = null
    }

    fun clearNewAppShortcutError() {
        newAppShortcutError = null
    }

    fun saveNewAppShortcut() {
        val app = pendingNewAppShortcut ?: return
        val word = newAppShortcutDraft.trim().lowercase()
        if (word.length !in 2..3 || !word.all { it.isLetter() }) {
            newAppShortcutError = overlayString(R.string.action_box_new_app_letters)
            return
        }
        val err = addUserShortcut(listOf(word), app.packageName)
        if (err != null) {
            newAppShortcutError = err
            return
        }
        store.knownAbsPackages = store.knownAbsPackages + app.packageName
        showToast(overlayString(R.string.action_box_command_added, word))
        advanceNewAppQueue(app.packageName)
    }

    fun skipNewAppShortcut() {
        val app = pendingNewAppShortcut ?: return
        pendingCommonShortcut?.let { disableCommonPhrases(it) }
        store.skippedAbsNewApps = store.skippedAbsNewApps + app.packageName
        store.knownAbsPackages = store.knownAbsPackages + app.packageName
        advanceNewAppQueue(app.packageName)
    }

    fun skipAllNewAppShortcuts() {
        pendingNewAppQueue.mapNotNull { CommonAppShortcuts.byPackage(it.packageName) }
            .forEach { disableCommonPhrases(it) }
        val pkgs = pendingNewAppQueue.map { it.packageName }.toSet()
        store.skippedAbsNewApps = store.skippedAbsNewApps + pkgs
        store.knownAbsPackages = store.knownAbsPackages + pkgs
        pendingNewAppQueue = emptyList()
        pendingNewAppShortcut = null
        pendingCommonShortcut = null
        pendingNewAppRemaining = 0
        newAppShortcutDraft = ""
        newAppShortcutError = null
    }

    private fun disableCommonPhrases(shortcut: com.madlauncher.action.CommonAppShortcut) {
        val next = store.disabledCommonPhrases + shortcut.phrases.map { it.lowercase() }
        store.disabledCommonPhrases = next
        CommonAppShortcuts.replaceDisabled(next)
    }

    /** Drop a home-prompt short name from Your commands. The app still opens by its name. */
    fun forgetDetectedShortcut(shortcutId: String) {
        val shortcut = CommonAppShortcuts.byId(shortcutId) ?: return
        disableCommonPhrases(shortcut)
        val drop = shortcut.packages.toSet()
        acceptedCommonPackages = acceptedCommonPackages - drop
        store.acceptedCommonPackages = acceptedCommonPackages
        actionBoxCommandsRev++
    }

    /**
     * Localized bangs (e.g. !יד2) become English from the site/package (!yad2).
     * Users can still type another language in Search Creator themselves.
     */
    private fun migrateLocalizedBangKeywords() {
        fun sameSearch(a: String, b: String): Boolean {
            if (a.isBlank() || b.isBlank()) return false
            return a.replace("{query}", "").replace("{{{s}}}", "").replace("{q}", "") ==
                b.replace("{query}", "").replace("{{{s}}}", "").replace("{q}", "")
        }
        fun linkedEntry(bang: CustomBang): SearchEntry? {
            val pkg = bang.packageName
            if (pkg.isNotBlank()) {
                searchEntries.firstOrNull { it.owns(pkg) || it.packageName == pkg }?.let { return it }
            }
            return searchEntries.firstOrNull { sameSearch(it.template, bang.searchUrl) }
        }

        val taken = searchEntries.map { it.keyword }.filter { it.isNotBlank() }.toMutableSet()
        var entriesChanged = false
        val nextEntries = searchEntries.map { entry ->
            if (entry.keyword.isBlank() || SearchLinkTemplate.isEnglishBang(entry.keyword)) return@map entry
            taken.remove(entry.keyword)
            val english = SearchLinkTemplate.suggestKeyword(
                entry.appLabel,
                taken,
                packageName = entry.packageName,
                templateUrl = entry.template,
            )
            taken.add(english)
            entriesChanged = true
            entry.copy(keyword = english)
        }
        if (entriesChanged) {
            searchEntries = nextEntries
            store.searchEntries = nextEntries
        }
        var bangsChanged = false
        val nextBangs = customBangs.map { bang ->
            val entry = linkedEntry(bang)
            val fromEntry = entry?.keyword?.takeIf { SearchLinkTemplate.isEnglishBang(it) }
            when {
                // Prefer the search-entry bang when this custom row is the same search.
                fromEntry != null && bang.phrase != fromEntry -> {
                    bangsChanged = true
                    bang.copy(id = fromEntry, phrase = fromEntry, packageName = bang.packageName.ifBlank { entry!!.packageName })
                }
                bang.phrase.isBlank() || SearchLinkTemplate.isEnglishBang(bang.phrase) -> bang
                else -> {
                    val english = fromEntry ?: SearchLinkTemplate.suggestKeyword(
                        bang.phrase,
                        taken,
                        packageName = bang.packageName.ifBlank { entry?.packageName.orEmpty() },
                        templateUrl = bang.searchUrl.ifBlank { entry?.template.orEmpty() },
                    )
                    taken.add(english)
                    bangsChanged = true
                    bang.copy(id = english, phrase = english)
                }
            }
        }.distinctBy { it.phrase.lowercase() }
        if (bangsChanged) persistCustomBangs(nextBangs)
        if (entriesChanged || bangsChanged) refreshBangSearchMarks()
    }

    /** An uninstalled app leaves Your commands, ! targets, command lists, and its short name. */
    private fun pruneUninstalledApps() {
        if (apps.isEmpty()) return
        fun stillInstalled(pkg: String) = apps.any { it.packageName.equals(pkg, ignoreCase = true) }
        val keptShortcuts = userShortcuts.filter { stillInstalled(it.packageName) }
        if (keptShortcuts.size != userShortcuts.size) persistUserShortcuts(keptShortcuts)
        val keptBangs = customBangs.filter { bang ->
            bang.packageName.isBlank() || stillInstalled(bang.packageName)
        }
        if (keptBangs.size != customBangs.size) persistCustomBangs(keptBangs)
        val known = store.knownAbsPackages
        val oldAccepted = acceptedCommonPackages
        val gone = known.filterNot { stillInstalled(it) }.toSet()
        if (gone.isNotEmpty()) {
            store.knownAbsPackages = known - gone
            store.skippedAbsNewApps = store.skippedAbsNewApps - gone
        }
        val keptAccepted = oldAccepted.filter { stillInstalled(it) }.toSet()
        if (keptAccepted.size != oldAccepted.size) {
            acceptedCommonPackages = keptAccepted
            store.acceptedCommonPackages = keptAccepted
        }
        val previouslyHad = known + oldAccepted
        CommonAppShortcuts.catalog.forEach { shortcut ->
            val had = shortcut.packages.any { it in previouslyHad }
            val remains = shortcut.packages.any { stillInstalled(it) }
            if (had && !remains) disableCommonPhrases(shortcut)
        }
        ActionAppKind.entries.forEach { kind ->
            val name = kind.name
            val extra = store.commandExtra(name)
            val extraLeft = extra.filter { stillInstalled(it) }
            if (extraLeft.size != extra.size) store.setCommandExtra(name, extraLeft)
            val hidden = store.commandHidden(name)
            val hiddenLeft = hidden.filter { stillInstalled(it) }.toSet()
            if (hiddenLeft.size != hidden.size) store.setCommandHidden(name, hiddenLeft)
            val order = store.commandOrder(name)
            val orderLeft = order.filter { stillInstalled(it) }
            if (orderLeft.size != order.size) store.setCommandOrder(name, orderLeft)
            val preferred = store.commandPreferred(name)
            if (preferred != null && !stillInstalled(preferred)) {
                store.setCommandPreferred(name, null)
            }
        }
        if (gone.isNotEmpty()) actionBoxCommandsRev++
    }

    private fun advanceNewAppQueue(donePkg: String) {
        pendingNewAppQueue = pendingNewAppQueue.filterNot { it.packageName == donePkg }
        showNextNewAppShortcut()
    }

    private fun showNextNewAppShortcut() {
        val next = pendingNewAppQueue.firstOrNull()
        pendingNewAppShortcut = next
        pendingCommonShortcut = next?.let { CommonAppShortcuts.byPackage(it.packageName) }
        pendingNewAppRemaining = pendingNewAppQueue.size
        newAppShortcutError = null
        newAppShortcutDraft = next?.let { absShortcutSuggestions(it).firstOrNull() }.orEmpty()
    }

    fun removeUserShortcut(id: String) {
        persistUserShortcuts(userShortcuts.filterNot { it.id == id })
    }

    fun addUserShortcutPhrase(id: String, phrase: String) {
        val word = UserShortcuts.normalizePhrase(phrase) ?: return
        reservedShortcutReason(word, exceptId = id)?.let {
            showToast(it)
            return
        }
        persistUserShortcuts(
            userShortcuts.map { if (it.id == id) it.withPhrase(word) else it },
        )
    }

    fun removeUserShortcutPhrase(id: String, phrase: String) {
        val next = userShortcuts.map { if (it.id == id) it.withoutPhrase(phrase) else it }
            .filter { it.phrases.isNotEmpty() }
        persistUserShortcuts(next)
    }

    fun renameUserShortcutPhrase(id: String, oldPhrase: String, newPhrase: String) {
        val word = UserShortcuts.normalizePhrase(newPhrase)
        if (word == null) {
            removeUserShortcutPhrase(id, oldPhrase)
            return
        }
        if (word.equals(oldPhrase, ignoreCase = true)) return
        reservedShortcutReason(word, exceptId = id)?.let {
            showToast(it)
            return
        }
        persistUserShortcuts(
            userShortcuts.map { if (it.id == id) it.renamed(oldPhrase, word) else it },
        )
    }

    fun setUserShortcutApp(id: String, packageName: String) {
        if (packageName.isBlank()) return
        persistUserShortcuts(
            userShortcuts.map { if (it.id == id) it.copy(packageName = packageName, contact = null) else it },
        )
    }

    fun setUserShortcutKind(id: String, kind: UserShortcutKind, combo: UserShortcutCombo? = null) {
        persistUserShortcuts(
            userShortcuts.map { shortcut ->
                if (shortcut.id != id) shortcut
                else shortcut.copy(
                    kind = kind,
                    combo = if (kind == UserShortcutKind.COMBO) combo ?: shortcut.combo else null,
                    contact = if (kind == UserShortcutKind.COMBO && (combo ?: shortcut.combo)?.usesContact == true) {
                        shortcut.contact
                    } else {
                        null
                    },
                )
            },
        )
    }

    fun setUserShortcutContact(id: String, contact: UserShortcutContact?) {
        persistUserShortcuts(
            userShortcuts.map { if (it.id == id) it.copy(contact = contact) else it },
        )
    }

    fun comboAppsFor(combo: UserShortcutCombo): List<InstalledActionApp> {
        val seen = linkedSetOf<String>()
        return buildList {
            combo.appKinds.forEach { kind ->
                installedFor(kind, "").forEach { app ->
                    if (seen.add(app.packageName)) add(app)
                }
            }
        }
    }

    fun searchShortcutContacts(packageName: String, query: String, emails: Boolean) {
        viewModelScope.launch {
            shortcutContactHits = RecipientPicker.load(
                contactsRepo = contactsRepo,
                store = store,
                notifs = notifSource,
                packageName = packageName,
                query = query,
                emails = emails,
            )
        }
    }

    fun runUserShortcut(packageName: String, payload: String) {
        if (payload.isNotBlank()) {
            beginAddonForPackage(packageName, payload)
            return
        }
        val launchable = apps.firstOrNull { it.packageName == packageName }
        val q = payload.trim()
        if (q.isNotEmpty()) {
            val searchable = searchableApps.firstOrNull { it.app.packageName == packageName }
            val result = runCatching {
                intents.searchInApp(
                    packageName = packageName,
                    query = q,
                    urls = searchable?.def?.urlsFor(q).orEmpty(),
                    assisted = searchable?.def?.assistedSearch ?: true,
                )
            }.getOrDefault(SearchInAppResult.Failed)
            when (result) {
                is SearchInAppResult.Failed -> {
                    val app = apps.firstOrNull { it.packageName == packageName }
                    if (app != null) launchApp(app) else runCatching { intents.launchPackage(packageName) }
                        .onFailure { showToast(overlayString(R.string.action_box_open_failed)) }
                }
                else -> Unit
            }
            closeActionBox()
            return
        }
        val app = apps.firstOrNull { it.packageName == packageName }
        if (app != null) {
            launchApp(app)
        } else {
            runCatching { intents.launchPackage(packageName) }
                .onFailure { showToast(overlayString(R.string.action_box_open_failed)) }
        }
        closeActionBox()
    }

    fun runQuickCombo(cmd: ActionCommand.QuickCombo) {
        val app = actionApps.resolvePackage(cmd.packageName)
        if (app == null) {
            showToast(overlayString(R.string.action_box_open_failed))
            return
        }
        when (cmd.combo) {
            UserShortcutCombo.SOCIAL -> openSocialComposer(app)
            UserShortcutCombo.CHAT -> {
                val contact = cmd.toContact()
                if (contact != null) {
                    openConversationNow(app, contact)
                } else {
                    pickAtApp(app)
                    if (cmd.payload.isNotBlank()) {
                        recipientQuery = cmd.payload
                        refreshContacts()
                    }
                }
            }
            UserShortcutCombo.CALL -> {
                pickApp(ActionAppKind.VoiceCall, app)
                val contact = cmd.toContact()
                if (contact != null) callContact(contact, video = false)
            }
            UserShortcutCombo.VIDEO -> {
                pickApp(ActionAppKind.VideoCall, app)
                val contact = cmd.toContact()
                if (contact != null) callContact(contact, video = true)
            }
        }
    }

    private fun persistUserShortcuts(next: List<UserShortcut>) {
        userShortcuts = next
        store.userShortcuts = next
        UserShortcuts.replace(next)
        actionBoxCommandsRev++
    }

    private fun reservedShortcutReason(phrase: String, exceptId: String? = null): String? {
        val word = UserShortcuts.normalizePhrase(phrase) ?: return overlayString(R.string.action_box_shortcut_need_word)
        if (word.lowercase() in reservedSlashCommands) {
            return overlayString(R.string.action_box_shortcut_builtin, word)
        }
        val builtin = AliasTarget.entries.any { target ->
            CommandAliases.allPhrases(target).any { it.equals(word, ignoreCase = true) }
        }
        if (builtin) return overlayString(R.string.action_box_shortcut_builtin, word)
        if (CommandAliases.calcPhrases().any { it.equals(word, ignoreCase = true) }) {
            return overlayString(R.string.action_box_shortcut_builtin, word)
        }
        if (CommonAppShortcuts.allPhrases().any { it.equals(word, ignoreCase = true) }) {
            return overlayString(R.string.action_box_shortcut_builtin, word)
        }
        if (UserShortcuts.phraseTaken(word, exceptId)) return overlayString(R.string.action_box_shortcut_taken, word)
        return null
    }

    private val reservedSlashCommands = setOf("/ss", "/ls", "/abs", "/s", "/n", "/t", "/g", "/c", "/r", "/h", "/a")

    fun openSetup(step: Int = 0) {
        setupOpenedByUser = true
        tourOpen = false
        setupStep = step
        setupOpen = true
    }

    /** Permissions list inside the wizard, not the picture tour. */
    fun openPermissionsSetup() = openSetup(step = 1)

    /** Picture tour only. Does not reopen the permission steps. */
    fun openTour() {
        setupOpen = false
        tourOpen = true
    }

    fun finishTour() {
        store.tourSeen = true
        tourOpen = false
    }

    /** Leave the picture tour and continue with permissions. */
    fun leaveTourForSetup() {
        store.tourSeen = true
        setupStep = 1
    }

    /** Extras → run the setup wizard from the first step. */
    fun replaySetup() {
        store.setupDismissed = false
        openSetup()
    }

    fun closeSetup() {
        setupOpen = false
    }

    fun skipSetup() {
        store.setupDismissed = true
        setupOpen = false
        setupOpenedByUser = false
        setupStep = 0
    }

    fun finishSetup() {
        if (!appearanceSettings.homeStyleChosen) {
            applyHomeStyle(appearanceSettings.homeStyle)
        }
        store.tourSeen = true
        skipSetup()
    }

    fun openFromOverlay(panel: String) {
        if (panel == "home") {
            homePressed()
            return
        }
        if (panel == "setup") {
            openSetup()
            return
        }
        openStockShade(panel)
    }

    private fun openStockShade(panel: String) {
        val ok = SystemShadeController.openStockPanel(getApplication(), panel)
        if (!ok) showToast("Could not open system shade")
    }

    fun toggleNotifications() {
        openStockShade("notifications")
    }

    /** Open the system notification shade for one app. */
    fun openAppNotifications(packageName: String) {
        if (packageName.isBlank() || packageName in HomeLayout.specialDock) return
        appMenu = null
        openStockShade("notifications")
    }

    fun selectNotifPane(pane: NotifPane) {
        notifPane = pane
        if (pane == NotifPane.System) binderFilter = null
    }

    fun closeNotifications() {
        notificationsOpen = false
        binderFilter = null
        systemNotifDropdownOpen = false
    }

    fun openSystemNotifShade() {
        openStockShade("notifications")
    }

    fun closeSystemNotifShade() {
        if (notificationsOpen && notifPane == NotifPane.System) {
            notificationsOpen = false
        }
        systemNotifDropdownOpen = false
    }

    fun toggleSystemNotifDropdown() {
        if (notificationsOpen && notifPane == NotifPane.System && binderFilter == null) {
            closeNotifications()
        } else {
            openSystemNotifShade()
        }
    }

    fun toggleQuickSettings() {
        openStockShade("quicksettings")
    }

    var dndDurationMenuOpen by mutableStateOf(false)

    fun refreshQsStates() {
        val ctx = getApplication<Application>()
        val mirrored = SystemQsMirror.readTiles(ctx)
        if (mirrored.isNotEmpty()) {
            toggles = mirrored.map { tile ->
                ToggleItem(
                    id = tile.id,
                    label = QsStateReader.liveLabel(ctx, tile.id, tile.label, tile.spec),
                    enabled = readTileEnabled(ctx, tile.id, tile.spec),
                    systemSpec = tile.spec,
                )
            }
            store.qsTileIds = toggles.map { it.id }
            return
        }
        toggles = toggles.map { tile ->
            tile.copy(
                enabled = readTileEnabled(ctx, tile.id, tile.systemSpec),
                label = QsStateReader.liveLabel(ctx, tile.id, tile.label, tile.systemSpec),
            )
        }
    }

    fun reloadQsTilesFromSystem() {
        toggles = loadQsTiles()
    }

    fun toggle(id: String) {
        if (qsEditing) {
            qsReplaceId = if (qsReplaceId == id) null else id
            return
        }
        val ctx = getApplication<Application>()
        val tile = toggles.firstOrNull { it.id == id } ?: return
        val spec = tile.systemSpec.takeIf { it.isNotBlank() }
            ?: SystemQsMirror.specForId(id, SystemQsMirror.readTiles(ctx))
            ?: id
        val before = readTileEnabled(ctx, id, spec)
        val isCustom = SystemQsMirror.isCustomSpec(spec)
        val mirrored = tile.systemSpec.isNotBlank()

        if (id == "dnd" || spec.equals("quietmode", ignoreCase = true) || spec == "dnd") {
            viewModelScope.launch {
                if (SystemQsMirror.clickTile(ctx, spec)) {
                    delay(400)
                    refreshQsStates()
                } else {
                    toggleDnd()
                }
            }
            return
        }

        viewModelScope.launch {
            val localFirst = featureStatus(PlatformFeature.QS_TOGGLE_SYNC) == FeatureStatus.DEGRADED
            val ok = QsToggleEngine.toggle(
                ctx = ctx,
                store = store,
                id = id,
                spec = spec,
                beforeEnabled = before,
                isCustom = isCustom,
                onCustomOptimisticFlip = { customTileEnabled[id] = !before },
                localFirst = localFirst,
            )
            refreshQsStates()
            when {
                ok -> Unit
                mirrored && !suppressQsToggleError() -> showToast("Couldn't toggle ${tile.label}")
                mirrored -> Unit
                else -> runCatching { intents.openQsTile(id) }
            }
        }
    }

    fun openDndDurationMenu() {
        if (qsEditing) return
        dndDurationMenuOpen = true
    }

    fun closeDndDurationMenu() {
        dndDurationMenuOpen = false
    }

    fun toggleDnd() {
        val app = getApplication<Application>()
        if (!DndController.hasPolicyAccess(app)) {
            requestDndPolicyAccess()
            return
        }
        val on = DndController.toggle(app)
        toggles = toggles.map { if (it.id == "dnd") it.copy(enabled = on) else it }
        showToast(if (on) "Do Not Disturb on" else "Do Not Disturb off")
    }

    fun setDndDuration(minutes: Int) {
        dndDurationMenuOpen = false
        val app = getApplication<Application>()
        if (!DndController.hasPolicyAccess(app)) {
            requestDndPolicyAccess()
            return
        }
        val ok = DndController.turnOn(app, minutes)
        if (!ok) {
            showToast("Couldn't enable Do Not Disturb")
            return
        }
        toggles = toggles.map { if (it.id == "dnd") it.copy(enabled = true) else it }
        val label = DndController.durationOptions.firstOrNull { it.minutes == minutes }?.label
            ?: "$minutes min"
        showToast("Do Not Disturb · $label")
    }

    private fun requestDndPolicyAccess() {
        showToast("Allow notification policy access for Do Not Disturb")
        runCatching {
            getApplication<Application>().startActivity(DndController.policyAccessIntent())
        }.onFailure {
            runCatching { intents.openQsTile("dnd") }
        }
    }

    fun openClockWidget() {
        runCatching { intents.openClock() }
            .onFailure { showToast("No clock app found") }
    }

    fun openCalendarWidget() {
        runCatching { intents.openCalendar() }
            .onFailure { showToast("No calendar app found") }
    }

    fun openWeatherWidget() {
        runCatching { intents.openWeather() }
            .onFailure { showToast("Couldn't open weather") }
    }

    fun launchPersistent(app: PersistentApp) {
        if (app.packageName in installedMessagingPkgs) {
            clearPackageNotifications(app.packageName)
        }
        runCatching { intents.launchPackage(app.packageName) }
            .onFailure { showToast("Couldn't open ${app.appName}") }
    }

    fun mediaPlayPause(app: PersistentApp) {
        if (!persistentTracker.playPause(app.packageName)) {
            showToast("Couldn't control ${app.appName}")
        } else {
            viewModelScope.launch {
                delay(200)
                persistentApps = persistentTracker.snapshot(liveNotifs)
            }
        }
    }

    fun mediaSkipNext(app: PersistentApp) {
        if (!persistentTracker.skipNext(app.packageName)) {
            showToast("No next track")
        } else {
            viewModelScope.launch {
                delay(250)
                persistentApps = persistentTracker.snapshot(liveNotifs)
            }
        }
    }

    fun mediaSkipPrevious(app: PersistentApp) {
        if (!persistentTracker.skipPrevious(app.packageName)) {
            showToast("No previous track")
        } else {
            viewModelScope.launch {
                delay(250)
                persistentApps = persistentTracker.snapshot(liveNotifs)
            }
        }
    }

    private fun refreshWeather() {
        viewModelScope.launch {
            val label = withContext(Dispatchers.IO) {
                WeatherFetcher.label(getApplication())
            }
            weatherLabel = label
        }
    }

    fun applyHomeStyle(style: HomeStyleId) {
        if (appearanceSettings.homeStyle == style && appearanceSettings.homeStyleChosen) return
        val leavingDrawer = appearanceSettings.homeStyle == HomeStyleId.DRAWER && style != HomeStyleId.DRAWER
        if (leavingDrawer) {
            persistLastHomePageIndex()
            store.saveDrawerHome(homePages, store.homePageId, store.lastHomePageId)
        }
        applyAppearance(
            appearanceSettings.copy(
                homeStyle = style,
                homeStyleChosen = true,
                showDockApps = style == HomeStyleId.DRAWER,
            ),
        )
        appDrawerOpen = false
        if (style == HomeStyleId.DRAWER) {
            store.homeStyleRebuild = false
            restoreDrawerHome()
            return
        }
        store.homeStyleRebuild = true
        viewModelScope.launch { syncHomeStyle(announce = true) }
    }

    private fun restoreDrawerHome() {
        val saved = store.loadDrawerHome()
        if (saved == null) {
            showToast(overlayString(R.string.home_style_restore_missing))
            return
        }
        homePages = saved.pages
        store.homePages = saved.pages
        store.homePageId = saved.homePageId
        store.lastHomePageId = saved.lastHomePageId
        homePageIndex = initialHomeIndex()
        showToast(overlayString(R.string.home_style_restored))
    }

    private suspend fun syncHomeStyle(announce: Boolean = false) {
        val style = appearanceSettings.homeStyle
        if (style == HomeStyleId.DRAWER || !appearanceSettings.homeStyleChosen) return
        val snapshot = apps.toList()
        val hidden = hiddenApps
        val self = getApplication<Application>().packageName
        val wanted = withContext(Dispatchers.IO) {
            val facts = actionApps.peekPackageFacts() ?: actionApps.packageFacts()
            snapshot.filter { app ->
                app.packageName !in hidden &&
                    !LaunchableApp.isMadSettings(app.packageName, app.activityName, self)
            }.map { app ->
                val cat = facts[app.packageName]?.category ?: ApplicationInfo.CATEGORY_UNDEFINED
                StyleApp(app.packageName, app.activityName, app.label, cat)
            }.distinctBy { it.id }
        }
        if (wanted.isEmpty()) return
        val grid = HomeLayout.normalizeGridSize(displayAppearance.homeGridSize)
        if (store.homeStyleRebuild) {
            val current = homePages
            val special = current.filter { it.kind != HomePageKind.EMPTY }
            val kept = current.filter { it.kind == HomePageKind.EMPTY }
                .flatMap { it.items }
                .filter { !it.isApp && !it.isFolder }
            val built = HomeOrganizer.fullLayout(
                style = style,
                apps = wanted,
                grid = grid,
                kept = kept,
                specialPages = special,
                categoryTitle = ::categoryTitle,
            )
            homePages = built
            store.homePages = built
            store.homeStylePlaced = wanted.map { it.id }.toSet()
            store.homeStyleRebuild = false
            if (homePageIndex > built.lastIndex) homePageIndex = 0
            if (announce) showToast(overlayString(R.string.home_style_rebuilt))
            return
        }
        val result = HomeOrganizer.sync(
            style = style,
            pages = homePages,
            apps = wanted,
            grid = grid,
            placedIds = store.homeStylePlaced,
            categoryTitle = ::categoryTitle,
        )
        if (result.pages != homePages) {
            homePages = result.pages
            store.homePages = result.pages
        }
        if (result.placedIds != store.homeStylePlaced) store.homeStylePlaced = result.placedIds
    }

    private fun categoryTitle(category: Int): String {
        val res = when (category) {
            ApplicationInfo.CATEGORY_GAME -> R.string.cat_game
            ApplicationInfo.CATEGORY_AUDIO -> R.string.cat_audio
            ApplicationInfo.CATEGORY_VIDEO -> R.string.cat_video
            ApplicationInfo.CATEGORY_IMAGE -> R.string.cat_image
            ApplicationInfo.CATEGORY_SOCIAL -> R.string.cat_social
            ApplicationInfo.CATEGORY_NEWS -> R.string.cat_news
            ApplicationInfo.CATEGORY_MAPS -> R.string.cat_maps
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> R.string.cat_productivity
            ApplicationInfo.CATEGORY_ACCESSIBILITY -> R.string.cat_accessibility
            else -> R.string.cat_other
        }
        return getApplication<Application>().getString(res)
    }

    fun openAppDrawer() {
        if (appearanceSettings.homeStyle != HomeStyleId.DRAWER) {
            showToast(overlayString(R.string.home_style_apps_on_home))
            return
        }
        if (appDrawerOpen) {
            appDrawerOpen = false
            return
        }
        cancelHold()
        recentsOpen = false
        actionBoxOpen = false
        systemNotifDropdownOpen = false
        openFolderId = null
        refreshSystemRecents()
        appDrawerOpen = true
    }

    fun openActionBox(@Suppress("UNUSED_PARAMETER") showCommandMenu: Boolean = false) {
        reloadAppearanceFromStore()
        recentsOpen = false
        appDrawerOpen = false
        actionBoxOpen = true
        eatActionEnter = true
        commandPickerOpen = false
        commandFolder = null
        actionQuery = ""
        actionMenuOpen = appearanceSettings.experimentalHelpWindow
        isolatedAppSearch = false
        actionTool = null
        clearCompose()
        searchScope = null
        bangScope = null
        revealedFamily = null
        searchPick = null
    }

    fun reloadAppearanceFromStore() {
        val next = store.appearanceSettings
        if (next == appearanceSettings) return
        appearanceSettings = next
        appearanceEpoch++
    }

    fun toggleActionMenu() {
        actionMenuOpen = !actionMenuOpen
    }

    fun selectActionTool(id: String) {
        actionTool = if (actionTool == id) null else id
        actionMenuOpen = true
    }

    /** Opens the matching installed app, or the built-in tool screen. */
    fun openTool(id: String) {
        closeActionBox()
        com.madlauncher.tool.ToolApps.launch(app, id)
    }

    fun applyHelpCommand(symbol: String) {
        commandPickerOpen = false
        if (symbol.startsWith("folder:")) {
            commandFolder = symbol.removePrefix("folder:")
            actionQuery = ""
            clearCompose()
            return
        }
        commandFolder = null
        when (symbol) {
            "/ls", "ls" -> openHomeSettings()
            "/ss", "ss" -> openSystemSettings()
            "/abs", "abs" -> openActionBoxSettings()
            "/h", "help" -> {
                commandPickerOpen = true
                actionQuery = ""
            }
            "+" -> onQueryChange("+ ")
            "@" -> onQueryChange("@")
            "#" -> onQueryChange("#")
            ":" -> onQueryChange(":")
            "*" -> onQueryChange("*")
            "?" -> onQueryChange("?")
            "&" -> onQueryChange("&")
            else -> {
                val inject = if (symbol.startsWith("/") || symbol.any { it.isLetter() }) {
                    "$symbol "
                } else {
                    symbol
                }
                onQueryChange(inject)
            }
        }
    }

    fun commandFolderTitleRes(): Int = when (commandFolder) {
        "msg" -> R.string.help_at_label
        "call" -> R.string.help_call_label
        "video" -> R.string.help_video_call_label
        "post" -> R.string.help_social_label
        "ai" -> R.string.help_group_label
        "go" -> R.string.help_nav_label
        "note" -> R.string.help_note_label
        "trans" -> R.string.help_translate_label
        "add contact" -> R.string.help_add_contact_label
        "games" -> R.string.help_games_label
        else -> R.string.help_title
    }

    fun commandFolderApps(): List<InstalledActionApp> {
        val kinds = when (commandFolder) {
            "msg" -> listOf(ActionAppKind.Messaging, ActionAppKind.Email)
            "call" -> listOf(ActionAppKind.VoiceCall)
            "video" -> listOf(ActionAppKind.VideoCall)
            "post" -> listOf(ActionAppKind.Social)
            "ai" -> listOf(ActionAppKind.Ai)
            "go" -> listOf(ActionAppKind.Nav)
            "note" -> listOf(ActionAppKind.Notes)
            "trans" -> listOf(ActionAppKind.Translator)
            "add contact" -> listOf(ActionAppKind.Contacts)
            "games" -> listOf(ActionAppKind.Game)
            else -> emptyList()
        }
        val seen = linkedSetOf<String>()
        return buildList {
            kinds.forEach { kind ->
                val rows = if (commandFolder == "post") postApps("") else installedFor(kind, "")
                rows.forEach { app ->
                    if (seen.add(app.packageName)) add(app)
                }
            }
        }
    }

    fun commandFolderDefaultPackage(): String? = when (commandFolder) {
        "msg" -> systemDefaultPackage(ActionAppKind.Messaging)
            ?: systemDefaultPackage(ActionAppKind.Email)
        "call" -> systemDefaultPackage(ActionAppKind.VoiceCall)
        "video" -> systemDefaultPackage(ActionAppKind.VideoCall)
        "post" -> systemDefaultPackage(ActionAppKind.Social)
        "ai" -> systemDefaultPackage(ActionAppKind.Ai)
        "go" -> systemDefaultPackage(ActionAppKind.Nav)
        "note" -> systemDefaultPackage(ActionAppKind.Notes)
        "trans" -> systemDefaultPackage(ActionAppKind.Translator)
        "add contact" -> systemDefaultPackage(ActionAppKind.Contacts)
        else -> null
    }

    /** Menu folder: the picked app runs the command. Typed words still use the first app. */
    fun pickCommandFolderApp(app: InstalledActionApp) {
        val folder = commandFolder ?: return
        commandFolder = null
        when (folder) {
            "msg" -> pickAtApp(app)
            "call" -> pickCallApp(ActionAppKind.VoiceCall, app, "")
            "video" -> pickCallApp(ActionAppKind.VideoCall, app, "")
            "post" -> openSocialComposer(app)
            "ai" -> {
                composeKind = ActionAppKind.Ai
                composeApp = app
                actionQuery = ""
            }
            "go" -> {
                composeKind = ActionAppKind.Nav
                composeApp = app
                actionQuery = ""
            }
            "note" -> {
                composeKind = ActionAppKind.Notes
                composeApp = app
                actionQuery = ""
            }
            "trans" -> {
                composeKind = ActionAppKind.Translator
                composeApp = app
                translateFromCode = null
                translateToCode = null
                actionQuery = ""
            }
            "add contact" -> {
                composeKind = ActionAppKind.Contacts
                composeApp = app
                actionQuery = ""
            }
            "games" -> launchActionApp(app)
        }
    }

    /** Bare name (`yt`, `x`, or an app's name): Open, Search, Post, website. */
    fun appChoice(): AppChoice? = when (val cmd = command) {
        is ActionCommand.OpenCommonApp -> {
            if (cmd.payload.isNotBlank()) null
            else {
                val shortcut = CommonAppShortcuts.byId(cmd.shortcutId)
                val app = shortcut?.let { resolveCommonApp(it) }
                if (shortcut == null || app == null) null
                else choiceFor(app.label, app.packageName, shortcut.id)
            }
        }
        is ActionCommand.OpenApp -> {
            if (cmd.payload.isNotBlank()) null
            else {
                val app = apps.firstOrNull { it.packageName == cmd.packageName }
                if (app == null) null
                else choiceFor(app.label, app.packageName, CommonAppShortcuts.byPackage(app.packageName)?.id)
            }
        }
        is ActionCommand.None -> {
            val app = categoryAppForQuery(actionQuery)
            if (app == null) null
            else choiceFor(app.label, app.packageName, CommonAppShortcuts.byPackage(app.packageName)?.id)
        }
        else -> null
    }

    fun runAppChoiceOpen() {
        val choice = appChoice() ?: return
        val shortcut = choice.shortcutId?.let { CommonAppShortcuts.byId(it) }
            ?: CommonAppShortcuts.byPackage(choice.packageName)
        if (shortcut != null) {
            launchCommonApp(shortcut)
            return
        }
        val app = apps.firstOrNull { it.packageName == choice.packageName } ?: return
        launchApp(app)
        closeActionBox()
    }

    fun runAppChoiceSearch() {
        val choice = appChoice() ?: return
        val shortcut = choice.shortcutId?.let { CommonAppShortcuts.byId(it) }
            ?: CommonAppShortcuts.byPackage(choice.packageName)
        if (shortcut != null && shortcut.addon in listOf(SpaceAddon.SEARCH, SpaceAddon.POST, SpaceAddon.NAV)) {
            beginCommonAddon(shortcut, "")
            return
        }
        beginAddonForPackage(choice.packageName)
    }

    fun runAppChoiceAsk() {
        val choice = appChoice() ?: return
        beginAddonForPackage(choice.packageName)
    }

    fun runAppChoicePost() {
        val choice = appChoice() ?: return
        val app = actionApps.resolvePackage(choice.packageName)
            ?: actionApps.find(ActionAppKind.Social, choice.packageName)
            ?: return
        openSocialComposer(app)
    }

    fun runAppChoiceBrowser() {
        val url = appChoice()?.browserUrl ?: return
        if (ReusedBrowser.open(getApplication(), url)) {
            showToast("Opening in the browser")
            LauncherCommands.suppressHomeBriefly()
            MadApp.instance.deferLauncherToBack()
            closeActionBox()
        } else {
            showToast("Couldn't open the browser")
        }
    }

    private fun choiceFor(label: String, packageName: String, shortcutId: String?): AppChoice {
        val shortcut = shortcutId?.let { CommonAppShortcuts.byId(it) }
            ?: CommonAppShortcuts.byPackage(packageName)
        val addon = shortcut?.addon
        val info = runCatching {
            getApplication<Application>().packageManager.getApplicationInfo(packageName, 0)
        }.getOrNull()
        val kinds = ActionApps.placedKinds(
            label,
            packageName,
            info?.category ?: android.content.pm.ApplicationInfo.CATEGORY_UNDEFINED,
            info != null && (info.flags and android.content.pm.ApplicationInfo.FLAG_IS_GAME) != 0,
        )
        val canSearch = FriendlyApps.canSearch(packageName)
        val canPost = FriendlyApps.canPost(packageName)
        val canAsk = addon == SpaceAddon.AI ||
            ActionAppKind.Ai in kinds ||
            actionApps.find(ActionAppKind.Ai, packageName) != null
        return AppChoice(
            label = label,
            packageName = packageName,
            shortcutId = shortcut?.id,
            canSearch = canSearch,
            canPost = canPost,
            canAsk = canAsk,
            browserUrl = if (FriendlyApps.isFriendly(packageName)) browserHome(packageName) else null,
        )
    }

    /** `!x` and `!x cats` open the website. The words after the name are not a search. */
    private fun openTypedWebsite(raw: String): Boolean {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("!")) return false
        val word = trimmed.removePrefix("!").trim().substringBefore(' ').substringBefore('\t')
        if (word.isEmpty()) return false
        val shortcut = CommonAppShortcuts.matchExact(word) ?: return false
        val pkg = resolveCommonApp(shortcut)?.packageName ?: shortcut.packages.firstOrNull() ?: return false
        val url = browserHome(pkg) ?: return false
        if (!ReusedBrowser.open(getApplication(), url)) {
            showToast("Couldn't open the browser")
            return true
        }
        showToast("Opening ${shortcut.label} in the browser")
        LauncherCommands.suppressHomeBriefly()
        MadApp.instance.deferLauncherToBack()
        closeActionBox()
        return true
    }

    private fun browserHome(packageName: String): String? {
        val raw = SocialBrowserApps.webUrl(packageName, customBrowserApps()) ?: return null
        val uri = Uri.parse(raw)
        val host = uri.host ?: return raw
        val scheme = uri.scheme ?: "https"
        return "$scheme://$host/"
    }

    /** `YouTube ` — Space searches when that app is one we know can search. */
    private fun bareAppSearchCommit(value: String): Boolean {
        if (value.isEmpty() || !value.last().isWhitespace()) return false
        val name = value.trimEnd()
        if (name.isEmpty()) return false
        if (CommonAppShortcuts.matchExact(name) != null) return false
        val app = categoryAppForQuery(name) ?: return false
        if (canAskPackage(app.packageName)) {
            beginAddonForPackage(app.packageName)
            return true
        }
        if (!canSearchPackage(app.packageName)) return false
        val shortcut = CommonAppShortcuts.byPackage(app.packageName)
        if (shortcut != null && shortcut.addon in listOf(SpaceAddon.SEARCH, SpaceAddon.POST, SpaceAddon.NAV)) {
            beginCommonAddon(shortcut, "")
        } else {
            beginAddonForPackage(app.packageName)
        }
        return true
    }

    private fun openGamesFolder(value: String): Boolean {
        if (value.isEmpty() || !value.last().isWhitespace()) return false
        if (!value.trim().equals("games", ignoreCase = true)) return false
        if (apps.any { it.label.equals("games", ignoreCase = true) }) return false
        commandFolder = "games"
        actionQuery = ""
        return true
    }

    private fun canAskPackage(packageName: String): Boolean {
        if (CommonAppShortcuts.byPackage(packageName)?.addon == SpaceAddon.AI) return true
        if (actionApps.find(ActionAppKind.Ai, packageName) != null) return true
        val label = apps.firstOrNull { it.packageName == packageName }?.label.orEmpty()
        return ActionApps.looksLikeAi(label, packageName)
    }

    private fun canSearchPackage(packageName: String): Boolean = FriendlyApps.canSearch(packageName)

    /** Post is offered only for an app whose composer stays in the app. */
    fun postApps(filter: String): List<InstalledActionApp> =
        installedFor(ActionAppKind.Social, filter).filter { FriendlyApps.canPost(it.packageName) }

    fun closeActionBox() {
        actionBoxOpen = false
        actionMenuOpen = false
        isolatedAppSearch = false
        actionTool = null
        eatActionEnter = true
        actionQuery = ""
        searchScope = null
        bangScope = null
        revealedFamily = null
        searchPick = null
        instantAnswer = null
        instantAnswerJob?.cancel()
        translatePreview = null
        translatePreviewBusy = false
        translatePreviewJob?.cancel()
        boxedTranslations = emptyList()
        pinRequestedCode = null
        boxedConversions = emptyList()
        clearCompose()
        helpOpen = false
        commandPickerOpen = false
        commandFolder = null
        if (settingsFromActionBox) {
            settingsRoute = null
            settingsFromActionBox = false
        }
    }

    fun playBarrelRoll() {
        barrelRollGen++
        viewModelScope.launch {
            delay(1_600)
            closeActionBox()
        }
    }

    fun openRecents() {
        appDrawerOpen = false
        actionBoxOpen = false
        if (useMadRecents) {
            refreshSystemRecents()
            recentsOpen = true
            return
        }
        recentsOpen = false
        val ok = SystemShadeController.expandRecents(getApplication())
        if (!ok) showToast("Could not open Recents")
    }

    fun closeRecents() {
        recentsOpen = false
    }

    fun dismissLauncherWindows() {
        appDrawerOpen = false
        actionBoxOpen = false
        recentsOpen = false
        helpOpen = false
        settingsRoute = null
        syncAppearanceDraft()
        if (!SetupWindowPolicy.keepOpen(
                setupOpen,
                store.setupDismissed,
                grants.requiredDone,
                independentActionBox,
            ) && !com.madlauncher.LauncherWindowDismiss.shouldPreserve()
        ) {
            setupOpen = false
        }
        searchScope = null
        bangScope = null
        searchPick = null
        actionQuery = ""
        clearCompose()
        commandPickerOpen = false
        commandFolder = null
        appMenu = null
        widgetPickerOpen = false
        newsPickerOpen = false
        systemNotifDropdownOpen = false
        notificationsOpen = false
        quickSettingsOpen = false
        binderFilter = null
        qsEditing = false
        qsReplaceId = null
        dndDurationMenuOpen = false
        openFolderId = null
        cancelHold()
        if (homeEditMode) exitHomeEdit()
        if (editingWidgetId != null) exitWidgetEdit()
        collapseEdge()
        for (i in floatingConvs.indices) {
            if (!floatingConvs[i].minimized) {
                floatingConvs[i] = floatingConvs[i].copy(minimized = true)
            }
        }
    }

    fun homePressed() {
        closeSearchCreator()
        dismissLauncherWindows()
        homePageIndex = designatedHomeIndex()
        persistLastHomePageIndex()
        if (!dockSecondRowExpanded) dockRevealed = false
        noteNewAppsOnHome()
    }

    fun handleBack(): Boolean {
        when {
            wallpaperThemePrompt -> declineWallpaperTheme()
            appMenu != null -> appMenu = null
            appHold != null -> cancelHold()
            widgetBindIntent != null || widgetConfigIntent != null -> cancelPendingAppWidget()
            widgetPickerOpen -> {
                widgetPickerOpen = false
                cancelPendingAppWidget()
            }
            newsPickerOpen -> newsPickerOpen = false
            searchCreator != null -> backSearchCreator()
            openFolderId != null -> openFolderId = null
            homeEditMode -> exitHomeEdit()
            editingWidgetId != null -> exitWidgetEdit()
            expandedEdge != null -> collapseEdge()
            tourOpen -> finishTour()
            setupOpen -> closeSetup()
            helpOpen -> helpOpen = false
            settingsRoute != null && !settingsExternal -> settingsBack()
            actionBoxOpen -> closeActionBox()
            appDrawerOpen -> appDrawerOpen = false
            dockSecondRowExpanded -> dockSecondRowExpanded = false
            recentsOpen -> closeRecents()
            notificationsOpen -> notificationsOpen = false
            systemNotifDropdownOpen -> closeSystemNotifShade()
            quickSettingsOpen -> quickSettingsOpen = false
            floatingConvs.any { !it.minimized } -> {
                for (i in floatingConvs.indices) {
                    if (!floatingConvs[i].minimized) {
                        floatingConvs[i] = floatingConvs[i].copy(minimized = true)
                    }
                }
            }
            else -> return false
        }
        return true
    }

    fun setBinder(packageName: String?) {
        binderFilter = if (binderFilter == packageName) null else packageName
    }

    fun dismissNotification(id: String) {
        val conv = notifSource.firstOrNull { it.key == id }?.conversationId
        val keys = if (conv != null) {
            notifSource.filter { it.conversationId == conv }.map { it.key }
        } else {
            listOf(id)
        }.distinct()
        keys.forEach { key ->
            if (key !in dismissedIds) dismissedIds.add(key)
            if (key !in readIds) readIds.add(key)
            NotificationHub.markDismissed(key)
        }
        liveNotifs = liveNotifs.filterNot { it.key in keys.toSet() }
        persistDismissedNotifs()
    }

    /** Dismiss every notification currently listed in the Notifications window (respects binder filter / pane). */
    fun dismissAllMessagingNotifs() {
        if (binderFilter == null && notifPane == NotifPane.System) {
            systemNotifs.forEach { dismissNotification(it.key) }
            return
        }
        val keys = displayedNotifs.flatMap { row ->
            notifSource.filter { it.conversationId == row.conversationId }.map { it.key }
        }.distinct()
        if (keys.isEmpty()) {
            // Fallback: clear everything currently shown in the filtered source for this window.
            val pkgs = installedMessagingPkgs
            val filter = binderFilter
            val fallback = filteredSource().filter { n ->
                if (filter != null) n.packageName == filter
                else NotifClassifier.isMessagingWindow(n, pkgs)
            }.map { it.key }
            fallback.forEach { dismissNotification(it) }
            return
        }
        keys.forEach { dismissNotification(it) }
    }

    fun markAsRead(id: String) {
        val conv = notifSource.firstOrNull { it.key == id }?.conversationId
        val keys = if (conv != null) {
            notifSource.filter { it.conversationId == conv }.map { it.key }
        } else {
            listOf(id)
        }.distinct()
        if (conv != null) {
            NotificationHub.markConversationDismissed(conv)
        }
        keys.forEach { key ->
            if (key !in readIds) readIds.add(key)
            if (key !in dismissedIds) dismissedIds.add(key)
            NotificationHub.requestMarkRead(key)
        }
        // Also clear from the MAD notifications window + icon badge.
        liveNotifs = liveNotifs.filterNot { it.key in keys.toSet() || (conv != null && it.conversationId == conv) }
        persistDismissedNotifs()
    }

    fun floatNotification(item: LiveNotif) {
        // Keep notification payloads for the floating thread; only clear icon badges.
        val keys = notifSource.filter { it.conversationId == item.conversationId }.map { it.key }
            .ifEmpty { listOf(item.key) }
        keys.forEach { key -> if (key !in readIds) readIds.add(key) }
        if (floatingConvs.none { it.conversationId == item.conversationId }) {
            val n = floatingConvs.size
            floatingConvs.add(
                FloatingConv(
                    conversationId = item.conversationId,
                    minimized = true,
                    x = 36f + n * 18f,
                    y = 160f + n * 28f,
                    w = floatNotifW,
                    h = floatNotifH,
                ),
            )
        }
    }

    fun resizeFloating(conversationId: String, w: Float, h: Float) {
        val idx = floatingConvs.indexOfFirst { it.conversationId == conversationId }
        if (idx >= 0) floatingConvs[idx] = floatingConvs[idx].copy(w = w, h = h)
        floatNotifW = w
        floatNotifH = h
        store.floatNotifW = w
        store.floatNotifH = h
    }

    fun moveFloating(conversationId: String, x: Float, y: Float) {
        val idx = floatingConvs.indexOfFirst { it.conversationId == conversationId }
        if (idx >= 0) floatingConvs[idx] = floatingConvs[idx].copy(x = x, y = y)
    }

    fun minimizeFloating(conversationId: String, minimized: Boolean) {
        val idx = floatingConvs.indexOfFirst { it.conversationId == conversationId }
        if (idx >= 0) floatingConvs[idx] = floatingConvs[idx].copy(minimized = minimized)
    }

    fun closeFloating(conversationId: String) {
        floatingConvs.removeAll { it.conversationId == conversationId }
        notifSource.filter { it.conversationId == conversationId }.forEach { markAsRead(it.key) }
    }

    fun sendReply(item: LiveNotif, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val sent = NotificationHub.reply(getApplication(), item.key, item.conversationId, trimmed)
        if (sent) {
            val prev = outgoingByConversation[item.conversationId].orEmpty()
            outgoingByConversation[item.conversationId] = prev + "You: $trimmed"
            // Reply counts as read — drop from Notifications / per-app windows immediately.
            // Many apps also cancel the status-bar notif; listener sync covers the rest.
            val keys = notifSource.filter { it.conversationId == item.conversationId }.map { it.key }
                .ifEmpty { listOf(item.key) }
                .distinct()
            keys.forEach { key ->
                if (key !in readIds) readIds.add(key)
                if (key !in dismissedIds) dismissedIds.add(key)
                NotificationHub.markDismissed(key)
            }
            liveNotifs = liveNotifs.filterNot { it.key in keys.toSet() }
            floatingConvs.removeAll { it.conversationId == item.conversationId }
            persistDismissedNotifs()
            showToast("Sent")
            return
        }
        val opened = NotificationHub.open?.let { runCatching { it(item.key); true }.getOrDefault(false) } ?: false
        if (!opened) {
            runCatching { intents.launchPackage(item.packageName) }
        }
        showToast("Inline reply unavailable — opened ${item.appName}")
    }

    fun toggleQsEditing() {
        qsEditing = !qsEditing
        if (!qsEditing) qsReplaceId = null
    }

    fun moveQsTile(id: String, delta: Int) {
        val list = toggles.toMutableList()
        val from = list.indexOfFirst { it.id == id }
        if (from < 0) return
        val to = (from + delta).coerceIn(0, list.lastIndex)
        if (from == to) return
        val item = list.removeAt(from)
        list.add(to, item)
        toggles = list
        persistQsTiles()
    }

    fun removeQsTile(id: String) {
        if (toggles.size <= 1) return
        toggles = toggles.filterNot { it.id == id }
        if (qsReplaceId == id) qsReplaceId = null
        persistQsTiles()
    }

    fun addQsTile(id: String) {
        val replace = qsReplaceId
        val ctx = getApplication<Application>()
        val discovered = SystemQsMirror.discoverExtraTiles(ctx, emptySet())
            .firstOrNull { it.id == id }
        val catalog = QsCatalog.spec(id)
        if (discovered == null && catalog == null && !id.startsWith("custom:")) return
        val label = discovered?.label ?: catalog?.label ?: id
        val systemSpec = discovered?.spec
            ?: SystemQsMirror.specForId(id)
            ?: id
        val newTile = ToggleItem(id, label, readTileEnabled(ctx, id, systemSpec), systemSpec)
        if (replace != null && toggles.any { it.id == replace }) {
            toggles = toggles.map { item ->
                if (item.id == replace) newTile else item
            }
            qsReplaceId = null
        } else if (toggles.none { it.id == id }) {
            toggles = toggles + newTile
        }
        persistQsTiles()
    }

    fun launchApp(app: LaunchableApp) {
        appDrawerOpen = false
        recentsOpen = false
        // Automatic side docks tuck away after launching an app from them.
        if (edgePanels.any { it.autoHide == DockAutoHide.AUTOMATIC }) {
            collapseEdge()
        }
        dockRevealed = false
        dockSecondRowExpanded = false
        if (LaunchableApp.isMadSettings(app.packageName, app.activityName, getApplication<Application>().packageName)) {
            openHomeSettings()
            return
        }
        if (LaunchableApp.isActionBoxSettings(app.packageName, app.activityName, getApplication<Application>().packageName)) {
            openActionBoxSettings()
            return
        }
        undismissRecent(app.packageName)
        recents.removeAll { it.id == app.id }
        recents.add(0, app)
        while (recents.size > 12) recents.removeAt(recents.lastIndex)
        store.recentAppIds = recents.map { it.id }
        usageTracker.recordLaunch(app.packageName)
        publishDrawerRecentFromLauncherRecents(app.packageName)
        refreshSystemRecents()
        refreshFrequentApps()
        if (app.packageName in installedMessagingPkgs) {
            clearPackageNotifications(app.packageName)
        }
        runCatching { appsRepo.launch(app) }
            .onFailure { showToast("Couldn't open ${app.label}") }
    }

    /** Opening a messaging/email app clears shade + MAD unread for that package (native-like). */
    private fun clearPackageNotifications(packageName: String) {
        val keys = notifSource.filter { it.packageName == packageName }.map { it.key }
        keys.forEach { key ->
            if (key !in readIds) readIds.add(key)
            if (key !in dismissedIds) dismissedIds.add(key)
        }
        NotificationHub.requestClearPackage(packageName)
        liveNotifs = liveNotifs.filterNot { it.packageName == packageName }
        persistDismissedNotifs()
    }

    fun launchShortcut(item: HomeItem) {
        if (!item.isShortcut) return
        if (item.activityName == "launch-app") {
            val app = apps.firstOrNull { it.packageName == item.packageName }
                ?: usageTracker.resolveLaunchable(item.packageName)
            if (app != null) launchApp(app) else showToast(overlayString(R.string.shortcut_missing))
            return
        }
        if (item.activityName.startsWith("split:")) {
            val parts = item.activityName.removePrefix("split:").split("|")
            if (parts.size == 2) launchSplitApps(parts[0], parts[1])
            else showToast(overlayString(R.string.shortcut_missing))
            return
        }
        if (item.activityName.startsWith("user-command:")) {
            runPlacedUserCommand(item.activityName.removePrefix("user-command:"))
            return
        }
        if (launchMadeShortcut(item)) return
        appDrawerOpen = false
        recentsOpen = false
        var launched = false
        if (item.intentUri.isNotBlank()) {
            val intent = runCatching {
                Intent.parseUri(item.intentUri, Intent.URI_INTENT_SCHEME)
            }.getOrNull()
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                rememberShortcutLaunch(item, intent)
                runCatching { app.startActivity(intent) }
                    .onFailure { showToast("Couldn't open ${item.title.ifBlank { "shortcut" }}") }
                launched = true
            }
        }
        if (!launched && item.packageName.isNotBlank() && item.activityName.isNotBlank() && Build.VERSION.SDK_INT >= 25) {
            val launcherApps = app.getSystemService(android.content.pm.LauncherApps::class.java)
            rememberShortcutLaunch(item, null)
            runCatching {
                launcherApps?.startShortcut(
                    item.packageName,
                    item.activityName,
                    null,
                    null,
                    android.os.Process.myUserHandle(),
                )
            }.onFailure { showToast("Couldn't open ${item.title.ifBlank { "shortcut" }}") }
            launched = true
        }
        if (!launched) {
            showToast("Shortcut is incomplete")
            return
        }
        if (RecentAppsMerge.isTrampolinePackage(item.packageName)) {
            viewModelScope.launch {
                delay(800)
                refreshSystemRecents()
            }
        }
    }

    private fun rememberShortcutLaunch(item: HomeItem, intent: Intent?) {
        val resolved = intent?.let {
            runCatching {
                app.packageManager.resolveActivity(it, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
                    ?.activityInfo?.packageName
            }.getOrNull()
        }
        val pkg = RecentAppsMerge.packageFromShortcut(
            itemPackage = item.packageName,
            intentPackage = intent?.`package`,
            componentPackage = intent?.component?.packageName,
            resolvedPackage = resolved,
        ) ?: return
        usageTracker.recordLaunch(pkg)
        bumpRecent(pkg)
        refreshSystemRecents()
    }

    private fun bumpRecent(packageName: String) {
        val found = apps.firstOrNull { it.packageName == packageName }
            ?: usageTracker.resolveLaunchable(packageName)
            ?: return
        undismissRecent(packageName)
        recents.removeAll { it.packageName == packageName }
        recents.add(0, found)
        while (recents.size > RecentAppsMerge.RECENTS_LIMIT) recents.removeAt(recents.lastIndex)
        store.recentAppIds = recents.map { it.id }
        publishDrawerRecentFromLauncherRecents(packageName)
    }

    private fun publishDrawerRecentFromLauncherRecents(openedPackage: String? = null) {
        val recentsPkgs = recents.map { it.packageName }
        val stillNew = drawerRecent
            .filter { it.newlyInstalled && it.app.packageName != openedPackage }
            .map { it.app }
        val byPkg = (recents + stillNew).associateBy { it.packageName }
        drawerRecent = RecentAppsMerge.drawerRow(
            recentsNewestFirst = recentsPkgs,
            neverOpenedInstallsNewestFirst = stillNew.map { it.packageName },
        ).mapNotNull { slot ->
            val app = byPkg[slot.packageName] ?: return@mapNotNull null
            AppUsageTracker.DrawerRecentApp(app, slot.newlyInstalled)
        }
    }

    fun dockPhone() {
        runCatching { appsRepo.openDialer() }
            .onFailure { showToast("No dialer available") }
    }

    fun dockBrowser() {
        runCatching { appsRepo.openBrowser() }
            .onFailure { showToast("No browser available") }
    }

    fun dockSettings() {
        runCatching { appsRepo.openSettings() }
            .onFailure { showToast("Couldn't open settings") }
    }

    fun activateDockSlot(index: Int) {
        if (homeEditMode) exitHomeEdit()
        when (val slot = dockSlotAt(index)) {
            "phone" -> dockPhone()
            "browser" -> dockBrowser()
            "actions" -> openActionBox()
            "apps" -> openAppDrawer()
            "settings", "launcher_settings" -> openHomeSettings()
            else -> {
                val parsed = HomeLayout.parseAppSlot(slot) ?: return
                resolveApp(parsed.first, parsed.second)?.let { launchApp(it) }
            }
        }
    }

    private fun migrateDockDefaults() {
        val next = dockSlots.toMutableList()
        var changed = false
        next.indices.forEach { i ->
            when (next[i]) {
                "phone" -> appsRepo.defaultDialer()?.let {
                    next[i] = HomeLayout.appSlot(it)
                    changed = true
                }
                "browser" -> appsRepo.defaultBrowser()?.let {
                    next[i] = HomeLayout.appSlot(it)
                    changed = true
                }
                "settings" -> {
                    next[i] = "launcher_settings"
                    changed = true
                }
            }
        }
        if (!displayAppearance.showDockActionBox) {
            next.indices.forEach { i -> if (next[i] == "actions") { next[i] = ""; changed = true } }
        } else if (next.none { it == "actions" } && displayAppearance.showDockActionBox) {
            val empty = next.indexOfFirst { it.isBlank() }
            if (empty >= 0) {
                next[empty] = "actions"
                changed = true
            }
        }
        if (!displayAppearance.showDockApps) {
            next.indices.forEach { i -> if (next[i] == "apps") { next[i] = ""; changed = true } }
        } else if (next.none { it == "apps" } && displayAppearance.showDockApps) {
            val empty = next.indexOfFirst { it.isBlank() }
            if (empty >= 0) {
                next[empty] = "apps"
                changed = true
            }
        }
        if (changed) {
            dockSlots = next
            store.dockSlots = next
        }
    }

    fun activeDockTargets(): List<String> {
        val targets = mutableListOf("bottom")
        if (hasEdgePanel(EdgeSide.LEFT)) targets += "left"
        if (hasEdgePanel(EdgeSide.RIGHT)) targets += "right"
        if (hasEdgePanel(EdgeSide.TOP)) targets += "top"
        return targets
    }

    fun requestAddToDock(app: LaunchableApp) {
        val targets = activeDockTargets()
        if (targets.size <= 1) {
            addAppToDock(app, "bottom")
            appMenu = null
        } else {
            dockPickApp = app
            appMenu = null
        }
    }

    fun addAppToDock(app: LaunchableApp, target: String) {
        dockPickApp = null
        when (target) {
            "left" -> addToEdge(app, EdgeSide.LEFT)
            "right" -> addToEdge(app, EdgeSide.RIGHT)
            "top" -> addToEdge(app, EdgeSide.TOP)
            else -> {
                val limit = if (displayAppearance.dockSecondRow) HomeLayout.DOCK_ROW_SLOTS * 2 else HomeLayout.DOCK_ROW_SLOTS
                val slots = dockSlotsCombined()
                val idx = slots.take(limit).indexOfFirst { it.isBlank() }.takeIf { it >= 0 }
                    ?: slots.take(limit).indexOfFirst { it !in HomeLayout.protectedDock && it != "launcher_settings" }.takeIf { it >= 0 }
                if (idx == null) {
                    showToast("No space on the dock")
                    return
                }
                placeOnDock(AppHold(app, "drawer"), idx)
            }
        }
    }

    private fun addToEdge(app: LaunchableApp, side: EdgeSide) {
        if (!hasEdgePanel(side)) addEdgePanel(side)
        val panel = edgePanels.firstOrNull { it.side == side } ?: return
        val empty = panel.slots.indexOfFirst { it.isBlank() }
        if (empty < 0) {
            showToast("No space on this dock")
            return
        }
        placeOnEdge(AppHold(app, "drawer"), side, empty)
    }

    fun disableActionBoxOnDock() {
        appMenu = null
        val next = dockSlots.toMutableList()
        next.indices.forEach { i -> if (next[i] == "actions") next[i] = "" }
        dockSlots = next
        store.dockSlots = next
        patchAppearance { it.copy(showDockActionBox = false) }
        showToast(overlayString(R.string.toast_action_box_disabled))
    }

    fun applyDockToggles() {
        migrateDockDefaults()
    }

    fun resolveApp(packageName: String, activityName: String): LaunchableApp? {
        apps.firstOrNull { it.packageName == packageName && it.activityName == activityName }?.let { return it }
        val self = getApplication<Application>().packageName
        if (LaunchableApp.isMadSettings(packageName, activityName, self)) {
            return apps.firstOrNull {
                it.packageName.equals(self, ignoreCase = true) && it.activityName == LaunchableApp.SETTINGS_ACTIVITY
            }
        }
        if (LaunchableApp.isActionBoxSettings(packageName, activityName, self)) {
            return apps.firstOrNull {
                it.packageName.equals(self, ignoreCase = true) &&
                    it.activityName == LaunchableApp.ACTION_BOX_SETTINGS_ACTIVITY
            }
        }
        return apps.firstOrNull { it.packageName == packageName }
    }

    fun resolveDockApp(index: Int): LaunchableApp? {
        val parsed = HomeLayout.parseAppSlot(dockSlotAt(index)) ?: return null
        return resolveApp(parsed.first, parsed.second)
    }

    /** True when this swipe already revealed the extra dock row (don't also open the drawer). */
    fun onDockPullUp(): Boolean {
        if (displayAppearance.dockSecondRow && !dockSecondRowExpanded) {
            expandDockSecondRow()
            return true
        }
        return false
    }

    fun onDockSwipeUp() {
        if (onDockPullUp()) return
        if (displayAppearance.dockSecondRow) {
            com.madlauncher.LauncherCommands.suppressHomeBriefly(1_500L)
        }
        runGestureAction(GestureId.SWIPE_UP)
    }

    private fun expandDockSecondRow() {
        dockRevealed = true
        dockSecondRowExpanded = true
        com.madlauncher.LauncherCommands.suppressHomeBriefly(1_500L)
    }

    fun onDockSwipeDown() {
        if (displayAppearance.dockSecondRow && dockSecondRowExpanded) {
            dockSecondRowExpanded = false
        } else {
            runGestureAction(GestureId.SWIPE_DOWN)
        }
    }

    fun dockSlotAt(index: Int): String {
        val row = HomeLayout.DOCK_ROW_SLOTS
        return if (index < row) dockSlots.getOrNull(index).orEmpty()
        else dockRow2Slots.getOrNull(index - row).orEmpty()
    }

    private fun padDockRow(list: List<String>): MutableList<String> {
        val row = HomeLayout.DOCK_ROW_SLOTS
        val next = list.take(row).toMutableList()
        while (next.size < row) next.add("")
        return next
    }

    private fun dockSlotsCombined(): MutableList<String> =
        (padDockRow(dockSlots) + padDockRow(dockRow2Slots)).toMutableList()

    private fun commitDockSlots(combined: List<String>) {
        val row = HomeLayout.DOCK_ROW_SLOTS
        val padded = combined.toMutableList()
        while (padded.size < row * 2) padded.add("")
        dockSlots = padded.take(row)
        store.dockSlots = dockSlots
        dockRow2Slots = padded.drop(row).take(row)
        store.dockRow2Slots = dockRow2Slots
    }

    fun enterHomeEdit() {
        homeEditMode = true
        editingWidgetId = null
        appMenu = null
        cancelHold()
        actionBoxOpen = false
        appDrawerOpen = false
        widgetPickerOpen = false
        newsPickerOpen = false
    }

    fun exitHomeEdit() {
        homeEditMode = false
        widgetResizePreview = null
        widgetMovePreview = null
        widgetSwapPartnerId = null
    }

    fun enterWidgetEdit(id: String) {
        editingWidgetId = id
        homePagerLocked = true
        homeEditMode = false
        appMenu = null
        cancelHold()
        actionBoxOpen = false
        appDrawerOpen = false
        widgetPickerOpen = false
    }

    fun exitWidgetEdit() {
        editingWidgetId = null
        widgetResizePreview = null
        widgetMovePreview = null
        widgetSwapPartnerId = null
        homePagerLocked = false
    }

    fun patchGlance(transform: (GlanceSettings) -> GlanceSettings) {
        val previous = glanceSettings
        glanceSettings = transform(previous)
        store.glanceSettings = glanceSettings
        val colorTouched = glanceSettings.colors != previous.colors ||
            glanceSettings.background != previous.background ||
            glanceSettings.backgroundArgb != previous.backgroundArgb
        if (colorTouched) markColorsYours()
    }

    fun setGlanceElement(id: String, on: Boolean) {
        if (id !in GlanceElements.all) return
        val enabled = if (on) glanceSettings.enabled + id else glanceSettings.enabled - id
        if (enabled.isEmpty()) return
        patchGlance { it.copy(enabled = enabled) }
        if (id == GlanceElements.UNREAD && appearanceSettings.experimentalWidgetBadges != on) {
            applyAppearance(appearanceSettings.copy(experimentalWidgetBadges = on))
        }
    }

    fun placeGlance(id: String, box: GlanceBox, persist: Boolean = true) {
        if (id !in GlanceElements.all) return
        val next = glanceSettings.copy(boxes = glanceSettings.boxes + (id to box.clamped()))
        glanceSettings = next
        if (persist) store.glanceSettings = next
    }

    fun moveGlanceElement(id: String, delta: Int) {
        val order = glanceSettings.order.toMutableList()
        val index = order.indexOf(id)
        val next = index + delta
        if (index < 0 || next !in order.indices) return
        val swapped = order[index]
        order[index] = order[next]
        order[next] = swapped
        patchGlance { it.copy(order = order) }
    }

    fun multiOnHome(): Boolean = homePages.any { page -> page.items.any { it.widget == "multi" } }

    fun multiBoardFor(itemId: String): MultiBoard = multiBoards[itemId] ?: MultiBoard()

    fun patchMulti(itemId: String, transform: (MultiBoard) -> MultiBoard) {
        val previous = multiBoardFor(itemId)
        val next = transform(previous)
        multiBoards = multiBoards + (itemId to next)
        store.multiBoards = multiBoards
        if (next.background != previous.background || next.backgroundArgb != previous.backgroundArgb) {
            markColorsYours()
        }
    }

    fun placeMultiSlot(itemId: String, index: Int, box: GlanceBox, persist: Boolean = true) {
        val board = multiBoardFor(itemId)
        if (index !in board.slots.indices) return
        val slots = board.slots.toMutableList()
        slots[index] = slots[index].copy(box = box.clamped())
        val next = board.copy(slots = slots)
        multiBoards = multiBoards + (itemId to next)
        if (persist) store.multiBoards = multiBoards
    }

    fun addMultiBuiltIn(itemId: String, kind: String) {
        if (kind != "glance" && kind != "notes") return
        val board = multiBoardFor(itemId)
        if (board.slots.any { it.kind == kind }) return
        val slot = MultiSlot(kind = kind, box = GlanceBox(0.04f, 0.04f, 0.72f, 0.42f))
        patchMulti(itemId) { it.copy(slots = it.slots + slot) }
    }

    fun removeMultiSlot(itemId: String, index: Int) {
        val board = multiBoardFor(itemId)
        val slot = board.slots.getOrNull(index) ?: return
        if (slot.kind == "app" && slot.appWidgetId != 0) {
            runCatching { widgetHost.discardHostView(slot.appWidgetId) }
            runCatching { widgetHost.deleteAppWidgetId(slot.appWidgetId) }
        }
        patchMulti(itemId) { it.copy(slots = it.slots.filterIndexed { i, _ -> i != index }) }
    }

    fun openMultiWidgetPicker(itemId: String) {
        multiWidgetPickHost = itemId
        widgetPickerOpen = true
        ensureWidgetCatalog()
    }

    fun ensureWidgetCatalog() {
        if (widgetCatalog.isNotEmpty() || widgetCatalogLoading) return
        widgetCatalogLoading = true
        viewModelScope.launch {
            try {
                widgetCatalog = withContext(Dispatchers.IO) { buildWidgetCatalog() }
            } catch (t: Throwable) {
                android.util.Log.e("MadWidget", "widget catalog failed", t)
                widgetCatalog = emptyList()
            } finally {
                widgetCatalogLoading = false
            }
        }
    }

    fun addAppWidgetToMulti(itemId: String, entry: WidgetCatalogEntry) {
        val info = entry.info ?: return
        multiWidgetPickHost = itemId
        addInstalledWidget(info)
    }

    fun closeWidgetPicker() {
        widgetPickerOpen = false
        if (pendingAppWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            multiWidgetPickHost = null
            pendingMultiHostId = null
        }
    }

    fun hasEdgePanel(side: EdgeSide): Boolean = edgePanels.any { it.side == side }

    fun toggleEdgePanel(side: EdgeSide) {
        if (hasEdgePanel(side)) removeEdgePanel(side) else addEdgePanel(side)
    }

    fun addEdgePanel(side: EdgeSide) {
        if (hasEdgePanel(side)) return
        val icon = appearanceSettings.homeIconSizeDp.coerceIn(32f, 88f)
        val panel = if (appearanceSettings.syncDockIcons) {
            EdgePanel(
                side,
                iconSizeDp = icon,
                thicknessDp = edgeThicknessForSyncedIcon(icon),
                followIconSize = true,
            )
        } else {
            EdgePanel(side)
        }
        edgePanels = edgePanels + panel
        store.edgePanels = edgePanels
        expandedEdge = side
        exitHomeEdit()
        showToast("Drag apps from the drawer onto the MAD Dock")
        com.madlauncher.overlay.EdgeDockOverlay.sync(getApplication())
    }

    fun patchEdgePanel(side: EdgeSide, transform: (EdgePanel) -> EdgePanel) {
        if (!hasEdgePanel(side)) return
        val previous = edgePanels.firstOrNull { it.side == side }
        edgePanels = edgePanels.map { if (it.side == side) transform(it) else it }
        store.edgePanels = edgePanels
        val next = edgePanels.firstOrNull { it.side == side } ?: return
        when (next.autoHide.forUi()) {
            DockAutoHide.REGULAR -> {
                if (expandedEdge == side) expandedEdge = null
            }
            DockAutoHide.AUTOMATIC -> {
                if (previous?.autoHide?.forUi() != DockAutoHide.AUTOMATIC) {
                    expandedEdge = null
                    clearEdgeSlotRects(side)
                }
            }
            else -> Unit
        }
        com.madlauncher.overlay.EdgeDockOverlay.sync(getApplication())
    }

    fun setSyncDockIcons(on: Boolean) {
        val base = appearanceDraft.copy(syncDockIcons = on)
        val next = if (on) base.sizedForIconSync() else base
        applyAppearance(next, persist = true)
        if (on) syncFollowingEdgeDocks(next.homeIconSizeDp)
    }

    fun setDockFollowsIconSize(on: Boolean) {
        val base = appearanceDraft.copy(dockFollowsIconSize = on)
        val next = if (on && base.syncDockIcons) base.sizedForIconSync() else base
        applyAppearance(next, persist = true)
    }

    fun setEdgeFollowsIconSize(side: EdgeSide, on: Boolean) {
        val icon = appearanceSettings.homeIconSizeDp.coerceIn(32f, 88f)
        patchEdgePanel(side) { panel ->
            if (appearanceSettings.syncDockIcons && on) {
                panel.copy(
                    followIconSize = true,
                    iconSizeDp = icon,
                    thicknessDp = edgeThicknessForSyncedIcon(icon),
                )
            } else {
                panel.copy(followIconSize = on)
            }
        }
    }

    fun applyHomeIconSize(iconDp: Float, live: Boolean = false) {
        val next = appearanceDraft.copy(homeIconSizeDp = iconDp.coerceIn(40f, 88f)).sizedForIconSync()
        applyAppearance(next, persist = !live, bumpEpoch = !live)
        if (!live && next.syncDockIcons) syncFollowingEdgeDocks(next.homeIconSizeDp)
    }

    fun applyIconLabelSize(labelSp: Float, live: Boolean = false) {
        val label = labelSp.coerceIn(9f, 16f)
        var next = appearanceDraft.copy(iconLabelSizeSp = label)
        if (next.syncDockIcons && next.dockFollowsIconSize) {
            next = next.copy(dockHeightDp = dockHeightForSyncedIcon(next.dockIconSizeDp, label))
        }
        applyAppearance(next, persist = !live, bumpEpoch = !live)
    }

    private fun AppearanceSettings.sizedForIconSync(): AppearanceSettings {
        if (!syncDockIcons || !dockFollowsIconSize) return this
        val dockIcon = homeIconSizeDp.coerceIn(32f, 88f)
        return copy(
            dockIconSizeDp = dockIcon,
            dockHeightDp = dockHeightForSyncedIcon(dockIcon, iconLabelSizeSp),
        )
    }

    private fun syncFollowingEdgeDocks(iconDp: Float) {
        val icon = iconDp.coerceIn(32f, 88f)
        val thickness = edgeThicknessForSyncedIcon(icon)
        edgePanels.filter { it.followIconSize }.forEach { panel ->
            if (panel.iconSizeDp == icon && panel.thicknessDp == thickness) return@forEach
            patchEdgePanel(panel.side) { it.copy(iconSizeDp = icon, thicknessDp = thickness) }
        }
    }

    fun edgePanel(side: EdgeSide): EdgePanel? = edgePanels.firstOrNull { it.side == side }

    fun edgeShouldShowExpanded(panel: EdgePanel): Boolean {
        // While editing docks, always show so width/icon/hide previews are visible.
        if (settingsRoute == com.madlauncher.ui.settings.SettingsRoute.EDIT_DOCKS) return true
        return when (panel.autoHide.forUi()) {
            DockAutoHide.REGULAR -> true
            DockAutoHide.AUTOMATIC -> expandedEdge == panel.side
            else -> true
        }
    }

    fun removeEdgePanel(side: EdgeSide) {
        edgePanels = edgePanels.filterNot { it.side == side }
        store.edgePanels = edgePanels
        edgeDropRects.keys.filter { it.startsWith("${side.key}:") }.forEach { edgeDropRects.remove(it) }
        if (expandedEdge == side) expandedEdge = null
        exitHomeEdit()
        showToast("MAD Dock removed")
        com.madlauncher.overlay.EdgeDockOverlay.sync(getApplication())
    }

    fun toggleEdgeExpanded(side: EdgeSide) {
        expandedEdge = if (expandedEdge == side) {
            clearEdgeSlotRects(side)
            null
        } else side
    }

    fun collapseEdge() {
        expandedEdge = null
        edgePanels.forEach { clearEdgeSlotRects(it.side) }
    }

    private fun clearEdgeSlotRects(side: EdgeSide) {
        edgeDropRects.keys.filter { it.startsWith("${side.key}:") && !it.endsWith("handle") }
            .toList()
            .forEach { edgeDropRects.remove(it) }
    }

    fun resolveEdgeApp(side: EdgeSide, index: Int): LaunchableApp? {
        val slot = edgePanels.firstOrNull { it.side == side }?.slots?.getOrNull(index).orEmpty()
        val parsed = HomeLayout.parseAppSlot(slot) ?: return null
        return resolveApp(parsed.first, parsed.second)
    }

    fun persistEdgePanels() {
        store.edgePanels = edgePanels
        com.madlauncher.overlay.EdgeDockOverlay.sync(getApplication())
    }

    fun hostLauncherSettings() {
        if (!com.madlauncher.BuildConfig.ACTION_BOX_APP) independentActionBox = false
        settingsExternal = true
        if (settingsRoute == null) openSettingsRoute(SettingsRoute.HUB)
    }

    fun openHomeSettings() {
        syncAppearanceDraft()
        exitHomeEdit()
        closeActionBox()
        if (!com.madlauncher.BuildConfig.ACTION_BOX_APP) independentActionBox = false
        settingsFromActionBox = independentActionBox
        settingsExternal = true
        settingsRoute = SettingsRoute.HUB
        val app = getApplication<Application>()
        app.startActivity(
            Intent(app, com.madlauncher.LauncherSettingsActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
        )
    }

    fun openSystemSettings() {
        exitHomeEdit()
        dockSettings()
    }

    fun syncAppearanceDraft() {
        appearanceDraft = appearanceSettings
    }

    fun patchAppearanceDraft(
        live: Boolean = false,
        transform: (AppearanceSettings) -> AppearanceSettings,
    ) {
        val previous = appearanceDraft
        var next = transform(previous)
        val colorTouched = next.actionBoxPillArgb != previous.actionBoxPillArgb ||
            next.actionBoxPillBorderArgb != previous.actionBoxPillBorderArgb ||
            next.actionBoxTextArgb != previous.actionBoxTextArgb ||
            next.accentArgb != previous.accentArgb ||
            next.launcherColors != previous.launcherColors
        if (colorTouched && !next.colorsAreYours) next = next.copy(colorsAreYours = true)
        applyAppearance(next, persist = !live, bumpEpoch = !live)
    }

    /** An edit on the Colors page. Does not rebuild the screen, so a drag can continue. */
    fun markColorsYours() {
        if (appearanceSettings.colorsAreYours) return
        applyAppearance(appearanceSettings.copy(colorsAreYours = true), persist = true, bumpEpoch = false)
    }

    /**
     * System, Wallpaper, and B/W write the Action Box and MadGlance colors from that source.
     * Your colors keeps whatever is already picked.
     */
    fun applyColorSource(source: ColorSource) {
        if (source == ColorSource.YOURS) {
            markColorsYours()
            return
        }
        val context = getApplication<Application>()
        val night = (context.resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val wallpaper = wallpaperPalette
        val paletteId = when (source) {
            ColorSource.WALLPAPER -> PaletteId.WALLPAPER
            ColorSource.BW -> PaletteId.MONO
            ColorSource.SYSTEM, ColorSource.YOURS -> PaletteId.MATERIAL
        }
        val colors = com.madlauncher.ui.theme.sourceColors(
            context,
            night,
            paletteId,
            wallpaper,
        )
        fun packed(color: androidx.compose.ui.graphics.Color): Long =
            color.toArgb().toLong() and 0xFFFFFFFFL
        val card = packed(colors.card)
        glanceSettings = glanceSettings.copy(colors = emptyMap(), backgroundArgb = card)
        store.glanceSettings = glanceSettings
        if (multiBoards.isNotEmpty()) {
            multiBoards = multiBoards.mapValues { (_, board) -> board.copy(backgroundArgb = card) }
            store.multiBoards = multiBoards
        }
        applyAppearance(
            appearanceSettings.copy(
                palette = paletteId,
                colorsAreYours = false,
                launcherColors = emptyMap(),
                accentArgb = packed(colors.accent),
                actionBoxPillArgb = packed(colors.primary),
                actionBoxPillBorderArgb = packed(colors.primary),
                actionBoxTextArgb = packed(colors.fg),
            ),
        )
        if (source == ColorSource.WALLPAPER && wallpaper == null) refreshWallpaperPalette()
    }

    /** Saves a drag that only updated memory, and refreshes the themed screen once. */
    fun commitAppearanceDraft() {
        applyAppearance(appearanceDraft, persist = true, bumpEpoch = true)
    }

    private var aboutParent: SettingsRoute = SettingsRoute.HUB

    fun openSettingsRoute(route: SettingsRoute) {
        if (route != SettingsRoute.ACTION_BOX_COMMAND_EDIT) commandEditId = null
        settingsRoute = route
        refreshPlatformProfile()
    }

    fun openAbout(from: SettingsRoute) {
        aboutParent = from
        openSettingsRoute(SettingsRoute.ABOUT)
    }

    fun openCommandEdit(id: CommandEditId) {
        if (id.hidesUntilAdvanced && !appearanceSettings.showAdvanced) return
        commandEditId = id
        settingsRoute = SettingsRoute.ACTION_BOX_COMMAND_EDIT
    }

    fun openCommandEditFromActionBox(id: CommandEditId) {
        settingsFromActionBox = true
        openCommandEdit(id)
    }

    fun consumePendingBangPhrase(): String {
        val word = pendingBangPhrase
        pendingBangPhrase = ""
        return word
    }

    /** `!+word` with no search text opens the `!` settings page to save that word. */
    fun startBangFromPlus(rawWord: String) {
        if (!appearanceSettings.showAdvanced) return
        pendingBangPhrase = CustomBang.normalizePhrase(rawWord).orEmpty()
        actionBoxOpen = false
        eatActionEnter = true
        actionQuery = ""
        searchScope = null
        bangScope = null
        instantAnswer = null
        instantAnswerJob?.cancel()
        translatePreview = null
        translatePreviewBusy = false
        translatePreviewJob?.cancel()
        boxedTranslations = emptyList()
        pinRequestedCode = null
        boxedConversions = emptyList()
        helpOpen = false
        commandPickerOpen = false
        clearCompose()
        openCommandEditFromActionBox(CommandEditId.SEARCH)
    }

    fun saveCustomBang(phraseRaw: String, packageName: String, searchUrl: String) {
        val phrase = CustomBang.normalizePhrase(phraseRaw)
        if (phrase == null) {
            showToast(overlayString(R.string.action_box_bang_need_word))
            return
        }
        val pkg = packageName.trim()
        val url = searchUrl.trim()
        if (pkg.isEmpty() && url.isEmpty()) {
            showToast(overlayString(R.string.action_box_bang_need_target))
            return
        }
        val bang = CustomBang(
            id = phrase,
            phrase = phrase,
            packageName = if (url.isNotBlank()) "" else pkg,
            searchUrl = url,
        )
        persistCustomBangs(customBangs.filterNot { it.phrase.equals(phrase, ignoreCase = true) } + bang)
        showToast(overlayString(R.string.action_box_bang_saved, phrase))
    }

    fun removeCustomBang(id: String) {
        persistCustomBangs(customBangs.filterNot { it.id == id })
    }

    private fun persistCustomBangs(next: List<CustomBang>) {
        customBangs = next
        store.customBangs = next
        refreshBangSearchMarks()
    }

    fun startYourCommandFromPlus(kind: UserShortcutKind, phrase: String = "") {
        if (!appearanceSettings.showAdvanced) return
        pendingYourCommandKind = kind
        pendingYourCommandPhrase = phrase.trim()
        actionBoxOpen = false
        eatActionEnter = true
        actionQuery = ""
        searchScope = null
        bangScope = null
        instantAnswer = null
        instantAnswerJob?.cancel()
        translatePreview = null
        translatePreviewBusy = false
        translatePreviewJob?.cancel()
        boxedTranslations = emptyList()
        pinRequestedCode = null
        boxedConversions = emptyList()
        helpOpen = false
        commandPickerOpen = false
        clearCompose()
        openCommandEditFromActionBox(CommandEditId.CUSTOM)
    }

    fun consumePendingYourCommand() {
        pendingYourCommandKind = null
        pendingYourCommandPhrase = ""
    }

    fun closeSettings() {
        settingsRoute = null
        settingsExternal = false
        commandEditId = null
        settingsFromActionBox = false
        syncAppearanceDraft()
        noteNewAppsOnHome()
    }

    fun settingsBack() {
        if (settingsRoute == SettingsRoute.ABOUT) {
            val parent = aboutParent
            aboutParent = SettingsRoute.HUB
            settingsRoute = parent
            return
        }
        if (settingsRoute == SettingsRoute.ACTION_BOX_COMMAND_EDIT) {
            commandEditId = null
            settingsRoute = SettingsRoute.ACTION_BOX_COMMANDS
            return
        }
        val next = SettingsBackStack.parent(
            settingsRoute,
            settingsFromActionBox,
            independentActionBox,
        )
        if (next == null) {
            closeSettings()
            return
        }
        settingsRoute = next
    }

    fun patchAppearance(transform: (AppearanceSettings) -> AppearanceSettings) {
        applyAppearance(transform(appearanceSettings))
    }

    fun applyAppearance(next: AppearanceSettings, persist: Boolean = true, bumpEpoch: Boolean = true) {
        val sanitized = MadShadeWindows.sanitize(next).let { s ->
            s.copy(
                themeMode = ThemeMode.SYSTEM,
                palette = AppearanceSettings.normalizePalette(s.palette),
                instantAnswersEnabled = s.instantAnswersEnabled &&
                    s.webSearchEngine == WebSearchEngine.DUCKDUCKGO,
            )
        }
        val overlay = LanguageCodes.migrateFileName(sanitized.languageOverlay)
        val applied = if (overlay == sanitized.languageOverlay) sanitized else sanitized.copy(languageOverlay = overlay)
        appearanceSettings = applied
        appearanceDraft = applied
        com.madlauncher.ui.BangSearchMarks.shown = applied.showSearchMarks
        if (!applied.dockSecondRow) dockSecondRowExpanded = false
        if (persist) {
            store.appearanceSettings = applied
            if (!com.madlauncher.BuildConfig.ACTION_BOX_APP) {
                NavShortcutBridge.update(applied)
                AppearanceBridge.update(applied)
                applyNavShortcutSystemPolicy()
                migrateDockDefaults()
            }
            IconStyleStore.activate(app, applied.iconStyleId)
        }
        // A slider drag must not bump this. MadLauncherTheme keys the whole
        // screen on it, so an increment drops the finger after the first press.
        if (bumpEpoch) appearanceEpoch++
    }

    var remoteLanguageCatalog by mutableStateOf<List<LanguagePackEntry>>(emptyList())
        private set
    var remoteLanguageLoading by mutableStateOf(false)
        private set
    var languageCatalogError by mutableStateOf<String?>(null)
        private set
    var languageDownloadingFile by mutableStateOf<String?>(null)
        private set
    var languageDownloadError by mutableStateOf<String?>(null)
        private set
    var installedLanguageLabels by mutableStateOf<Map<String, String>>(emptyMap())
        private set
    var installedLanguageRevision by mutableStateOf(0)
        private set
    var installedLanguagePacks by mutableStateOf<List<LanguagePackEntry>>(emptyList())
        private set

    fun refreshInstalledLanguagePacks() {
        val labels = remoteLanguageCatalog.associate { it.fileName to it.label } + installedLanguageLabels
        installedLanguagePacks = LanguageCatalog.installedEntries(getApplication(), labels)
    }

    fun setLanguageOverlay(fileName: String) {
        if (fileName.isNotBlank()) {
            val destName = LanguageCodes.migrateFileName(fileName)
            val dest = java.io.File(LanguageOverlay.deviceDir(getApplication()), destName)
            if (!dest.exists() || LanguageOverlay.parse(dest).isEmpty()) {
                LanguageOverlay.installBundledPack(getApplication(), fileName)
            }
        }
        store.languageUserPicked = true
        applyAppearance(appearanceSettings.copy(languageOverlay = fileName), persist = true)
        appearanceEpoch++
        installedLanguageRevision++
        refreshInstalledLanguagePacks()
        (getApplication() as? com.madlauncher.MadApp)?.foregroundActivity?.recreate()
    }

    fun openEditDocksFromControl() {
        cancelHold()
        appMenu = null
        appDrawerOpen = false
        recentsOpen = false
        closeActionBox()
        syncAppearanceDraft()
        if (homeEditMode) exitHomeEdit()
        settingsFromActionBox = independentActionBox
        openSettingsRoute(SettingsRoute.EDIT_DOCKS)
    }

    fun refreshRemoteLanguageCatalog() {
        viewModelScope.launch {
            remoteLanguageLoading = true
            languageCatalogError = null
            LanguageCatalog.fetchAvailable(getApplication())
                .onSuccess { list ->
                    remoteLanguageCatalog = list
                    if (list.isEmpty()) {
                        languageCatalogError = overlayString(R.string.toast_language_list_empty)
                    } else {
                        syncLanguagePackIfRemoteChanged(list)
                    }
                }
                .onFailure { languageCatalogError = it.message ?: overlayString(R.string.extras_download_failed) }
            remoteLanguageLoading = false
        }
    }

    /** Download the active overlay from GitHub only when the remote blob SHA differs. */
    private suspend fun syncLanguagePackIfRemoteChanged(catalog: List<LanguagePackEntry>) {
        val selected = appearanceSettings.languageOverlay
        if (selected.isBlank()) return
        val remote = catalog.firstOrNull { it.fileName.equals(selected, ignoreCase = true) } ?: return
        val remoteSha = remote.sha ?: return
        val ctx = getApplication<Application>()
        val dest = java.io.File(LanguageOverlay.deviceDir(ctx), remote.fileName)
        val localSha = if (dest.exists()) LanguageCatalog.gitBlobSha(dest.readBytes()) else null
        if (localSha == remoteSha) return
        LanguageCatalog.downloadPack(ctx, remote).onSuccess {
            installedLanguageRevision++
            refreshInstalledLanguagePacks()
            LanguageOverlay.load(ctx, remote.fileName)
            appearanceEpoch++
        }
    }

    fun downloadAndApplyLanguage(entry: LanguagePackEntry, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            languageDownloadingFile = entry.fileName
            languageDownloadError = null
            val ctx = getApplication<Application>()
            val dest = java.io.File(LanguageOverlay.deviceDir(ctx), entry.fileName)
            val localSha = dest.takeIf { it.exists() }?.let { LanguageCatalog.gitBlobSha(it.readBytes()) }
            val remoteSha = entry.sha
            if (remoteSha != null && localSha == remoteSha) {
                installedLanguageLabels = installedLanguageLabels + (entry.fileName to entry.label)
                installedLanguageRevision++
                refreshInstalledLanguagePacks()
                setLanguageOverlay(entry.fileName)
                showToast(overlayString(R.string.toast_language_installed, entry.label))
                onComplete(true)
                languageDownloadingFile = null
                return@launch
            }
            val bundledSha = LanguageCatalog.bundledBlobSha(ctx, entry.fileName)
            val remoteMatchesBundled = remoteSha == null || (bundledSha != null && remoteSha == bundledSha)
            if (remoteMatchesBundled && LanguageOverlay.installBundledPack(ctx, entry.fileName)) {
                installedLanguageLabels = installedLanguageLabels + (entry.fileName to entry.label)
                installedLanguageRevision++
                refreshInstalledLanguagePacks()
                setLanguageOverlay(entry.fileName)
                showToast(overlayString(R.string.toast_language_installed, entry.label))
                onComplete(true)
                languageDownloadingFile = null
                return@launch
            }
            showToast(overlayString(R.string.toast_language_downloading, entry.label))
            LanguageCatalog.downloadPack(ctx, entry)
                .onSuccess {
                    installedLanguageLabels = installedLanguageLabels + (entry.fileName to entry.label)
                    installedLanguageRevision++
                    refreshInstalledLanguagePacks()
                    setLanguageOverlay(entry.fileName)
                    showToast(overlayString(R.string.toast_language_installed, entry.label))
                    onComplete(true)
                }
                .onFailure { err ->
                    val msg = err.message ?: overlayString(R.string.extras_download_failed)
                    languageDownloadError = msg
                    showToast(msg)
                    onComplete(false)
                }
            languageDownloadingFile = null
        }
    }

    private fun applyNavShortcutSystemPolicy() {
        com.madlauncher.notif.SystemShadeController.syncWithAppearance(app, appearanceSettings)
    }

    fun setExperimentalHelpWindow(enabled: Boolean) {
        val next = appearanceSettings.copy(experimentalHelpWindow = enabled)
        applyAppearance(next)
        if (!enabled) {
            helpOpen = false
            commandPickerOpen = false
        }
    }

    fun setExperimentalWidgetBadges(enabled: Boolean) {
        applyAppearance(appearanceSettings.copy(experimentalWidgetBadges = enabled))
    }

    fun setSocialBrowserMode(id: String, mode: SocialBrowserApps.BrowserMode) {
        if (id !in SocialBrowserApps.ids) return
        val explicit = appearanceSettings.experimentalSocialBrowserMode.toMutableMap()
        explicit[id] = mode
        applyAppearance(
            appearanceSettings.copy(
                experimentalSocialBrowserMode = explicit,
                experimentalSocialBrowserApps = appearanceSettings.experimentalSocialBrowserApps - id,
                experimentalSocialBrowserOff = appearanceSettings.experimentalSocialBrowserOff - id,
            ),
        )
    }

    fun addCustomBrowserApp(packageName: String, label: String, url: String) {
        val clean = url.trim()
        if (!clean.startsWith("https://") && !clean.startsWith("http://")) return
        if (SocialBrowserApps.idFor(packageName) != null) return
        val next = appearanceSettings.customBrowserApps
            .filterNot { it.packageName.equals(packageName, ignoreCase = true) } +
            SocialBrowserApps.Custom(packageName, label.ifBlank { packageName }, clean)
        applyAppearance(appearanceSettings.copy(customBrowserApps = next))
        actionApps.invalidate()
    }

    fun setCustomBrowserMode(packageName: String, mode: SocialBrowserApps.BrowserMode) {
        val next = appearanceSettings.customBrowserApps.map { app ->
            if (app.packageName.equals(packageName, ignoreCase = true)) app.copy(mode = mode) else app
        }
        applyAppearance(appearanceSettings.copy(customBrowserApps = next))
    }

    fun removeCustomBrowserApp(packageName: String) {
        val next = appearanceSettings.customBrowserApps
            .filterNot { it.packageName.equals(packageName, ignoreCase = true) }
        applyAppearance(appearanceSettings.copy(customBrowserApps = next))
        actionApps.invalidate()
    }

    fun setExperimentalNavShortcuts(enabled: Boolean) {
        val next = appearanceSettings.copy(
            experimentalNavShortcuts = enabled,
            navShortcutMode = if (enabled) NavShortcutMode.NAV_BAR else NavShortcutMode.CLASSIC,
        )
        applyAppearance(next)
        NavShortcutBridge.requestRebuild()
    }

    /**
     * The nav-shortcuts switch. Off always sticks. On stays on when MAD OS draws
     * the buttons or the accessibility service is already enabled. Otherwise the
     * switch turns on, a short note is shown, and Accessibility settings opens.
     * [onNavShortcutA11yResume] turns it back off if the service is still disabled.
     */
    fun toggleNavShortcuts(context: Context) {
        val turningOn = !appearanceSettings.experimentalNavShortcuts
        val madOs = com.madlauncher.platform.MadOsRuntime.isMadOs(context)
        val serviceOn = PermissionChecker.isAccessibilityEnabled(context)
        when (NavShortcutAccess.onToggle(turningOn, madOs, serviceOn)) {
            NavShortcutAccess.ToggleResult.TURN_OFF -> {
                awaitingNavShortcutA11y = false
                navShortcutA11yNote = null
                setExperimentalNavShortcuts(false)
            }
            NavShortcutAccess.ToggleResult.TURN_ON -> {
                awaitingNavShortcutA11y = false
                navShortcutA11yNote = null
                setExperimentalNavShortcuts(true)
            }
            NavShortcutAccess.ToggleResult.ASK_ACCESSIBILITY -> {
                setExperimentalNavShortcuts(true)
                awaitingNavShortcutA11y = true
                navShortcutA11yNote = NavShortcutA11yNote.OPENING
                toastNavA11y(context, R.string.settings_nav_a11y_opening)
                // Let the explanation paint, then open settings on its own.
                Handler(Looper.getMainLooper()).postDelayed({
                    if (!awaitingNavShortcutA11y) return@postDelayed
                    if (!PermissionChecker.openAccessibilitySettings(context)) {
                        finishNavShortcutA11y(context)
                    }
                }, 450L)
            }
        }
    }

    fun onNavShortcutA11yResume(context: Context) {
        if (!awaitingNavShortcutA11y) return
        finishNavShortcutA11y(context)
    }

    private fun finishNavShortcutA11y(context: Context) {
        awaitingNavShortcutA11y = false
        val madOs = com.madlauncher.platform.MadOsRuntime.isMadOs(context)
        val serviceOn = PermissionChecker.isAccessibilityEnabled(context)
        grants = grants.copy(accessibility = serviceOn)
        if (NavShortcutAccess.keepEnabled(madOs, serviceOn)) {
            if (!appearanceSettings.experimentalNavShortcuts) {
                setExperimentalNavShortcuts(true)
            }
            navShortcutA11yNote = null
        } else {
            setExperimentalNavShortcuts(false)
            navShortcutA11yNote = NavShortcutA11yNote.STILL_OFF
            toastNavA11y(context, R.string.settings_nav_a11y_still_off)
        }
    }

    private fun toastNavA11y(context: Context, messageId: Int) {
        android.widget.Toast.makeText(
            context.applicationContext,
            overlayString(messageId),
            android.widget.Toast.LENGTH_LONG,
        ).show()
    }

    fun setExperimentalMadRecents(enabled: Boolean) {
        applyAppearance(appearanceSettings.copy(experimentalMadRecents = enabled))
        if (!enabled) recentsOpen = false
    }

    fun setWebSearchEngine(engine: WebSearchEngine) {
        val nextInstant = engine == WebSearchEngine.DUCKDUCKGO && appearanceSettings.instantAnswersEnabled
        appearanceSettings = appearanceSettings.copy(
            webSearchEngine = engine,
            instantAnswersEnabled = nextInstant,
        )
        store.appearanceSettings = appearanceSettings
        appearanceDraft = appearanceDraft.copy(
            webSearchEngine = engine,
            instantAnswersEnabled = nextInstant,
        )
        LiveRates.useDuckDuckGo = engine == WebSearchEngine.DUCKDUCKGO
        if (engine != WebSearchEngine.DUCKDUCKGO) {
            instantAnswerJob?.cancel()
            instantAnswer = instantAnswer?.takeIf { !it.fromDuckDuckGo }
        }
    }

    fun setInstantAnswersEnabled(enabled: Boolean) {
        if (enabled && appearanceSettings.webSearchEngine != WebSearchEngine.DUCKDUCKGO) {
            showToast(overlayString(R.string.action_box_instant_answers_ddg_only))
            return
        }
        appearanceSettings = appearanceSettings.copy(instantAnswersEnabled = enabled)
        store.appearanceSettings = appearanceSettings
        appearanceDraft = appearanceDraft.copy(instantAnswersEnabled = enabled)
        if (!enabled) {
            instantAnswerJob?.cancel()
            instantAnswer = instantAnswer?.takeIf { !it.fromDuckDuckGo }
        }
    }

    private fun clearStyleSheetReview() {
        val file = File(getApplication<Application>().filesDir, "style-sheet-notes.json")
        if (!file.exists()) return
        val previous = Regex(""""previousPalette"\s*:\s*"([A-Z_]+)"""")
            .find(file.readText())
            ?.groupValues
            ?.getOrNull(1)
        file.delete()
        val palette = previous?.let { runCatching { PaletteId.valueOf(it) }.getOrNull() } ?: return
        if (appearanceSettings.palette != palette) {
            applyAppearance(appearanceSettings.copy(palette = palette))
        }
    }

    fun refreshWallpaperPalette() {
        wallpaperPaletteJob?.cancel()
        wallpaperPaletteJob = viewModelScope.launch(Dispatchers.IO) {
            val palette = WallpaperColorExtractor.extract(getApplication())
            withContext(Dispatchers.Main) {
                wallpaperPalette = palette
                if (palette != null) {
                    store.appliedWallpaperPalette = WallpaperColorExtractor.encodeStored(palette)
                    val current = appearanceSettings
                    if (current.palette == PaletteId.WALLPAPER && !current.colorsAreYours) {
                        applyColorSource(ColorSource.WALLPAPER)
                    }
                }
            }
        }
    }

    fun onHostResume() {
        if (com.madlauncher.BuildConfig.ACTION_BOX_APP) return
        launcherAtHome = true
        scheduleWallpaperCheck()
        noteNewAppsOnHome()
    }

    fun onHostPause() {
        launcherAtHome = false
    }

    fun acceptWallpaperTheme() {
        val snap = pendingWallpaperSnapshot
        wallpaperThemePrompt = false
        pendingWallpaperSnapshot = null
        if (snap != null) store.wallpaperThemeAck = WallpaperThemeWatch.encode(snap)
        refreshWallpaperPalette()
        applyAppearance(appearanceSettings.copy(palette = PaletteId.WALLPAPER))
    }

    fun declineWallpaperTheme() {
        val snap = pendingWallpaperSnapshot
        wallpaperThemePrompt = false
        pendingWallpaperSnapshot = null
        if (snap != null) store.wallpaperThemeAck = WallpaperThemeWatch.encode(snap)
    }

    private fun startWallpaperWatch() {
        if (com.madlauncher.BuildConfig.ACTION_BOX_APP || wallpaperReceiver != null) return
        val appContext = getApplication<Application>()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                scheduleWallpaperCheck()
            }
        }
        wallpaperReceiver = receiver
        val filter = IntentFilter(Intent.ACTION_WALLPAPER_CHANGED)
        runCatching {
            if (Build.VERSION.SDK_INT >= 33) {
                appContext.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                appContext.registerReceiver(receiver, filter)
            }
        }
        if (Build.VERSION.SDK_INT >= 27) {
            val listener = WallpaperManager.OnColorsChangedListener { _, which ->
                val system = which == 0 || (which and WallpaperManager.FLAG_SYSTEM) != 0
                if (system) scheduleWallpaperCheck()
            }
            wallpaperColorsListener = listener
            runCatching {
                WallpaperManager.getInstance(appContext)
                    .addOnColorsChangedListener(listener, Handler(Looper.getMainLooper()))
            }
        }
    }

    private fun stopWallpaperWatch() {
        wallpaperCheckJob?.cancel()
        val appContext = getApplication<Application>()
        wallpaperReceiver?.let { receiver ->
            runCatching { appContext.unregisterReceiver(receiver) }
        }
        wallpaperReceiver = null
        val listener = wallpaperColorsListener
        wallpaperColorsListener = null
        if (listener != null && Build.VERSION.SDK_INT >= 27) {
            runCatching {
                WallpaperManager.getInstance(appContext)
                    .removeOnColorsChangedListener(listener as WallpaperManager.OnColorsChangedListener)
            }
        }
    }

    private fun scheduleWallpaperCheck() {
        if (com.madlauncher.BuildConfig.ACTION_BOX_APP) return
        wallpaperCheckJob?.cancel()
        wallpaperCheckJob = viewModelScope.launch {
            delay(700)
            if (ownWallpaperApply) return@launch
            val snap = withContext(Dispatchers.IO) {
                WallpaperThemeWatch.read(getApplication())
            } ?: return@launch
            when (WallpaperThemeWatch.decision(WallpaperThemeWatch.decode(store.wallpaperThemeAck), snap)) {
                WallpaperThemeWatch.Decision.BASELINE -> {
                    store.wallpaperThemeAck = WallpaperThemeWatch.encode(snap)
                    if (wallpaperPalette == null) refreshWallpaperPalette()
                }
                WallpaperThemeWatch.Decision.IGNORE -> {
                    if (wallpaperPalette == null) refreshWallpaperPalette()
                }
                WallpaperThemeWatch.Decision.PROMPT -> {
                    pendingWallpaperSnapshot = snap
                    wallpaperThemePrompt = true
                }
            }
        }
    }

    private fun finishOwnWallpaperApply() {
        viewModelScope.launch(Dispatchers.IO) {
            val snap = WallpaperThemeWatch.read(getApplication())
            withContext(Dispatchers.Main) {
                if (snap != null) store.wallpaperThemeAck = WallpaperThemeWatch.encode(snap)
                pendingWallpaperSnapshot = null
                wallpaperThemePrompt = false
                ownWallpaperApply = false
                refreshWallpaperPalette()
            }
        }
    }

    fun refreshIconPacks() {
        iconPacks = IconPackResolver.listInstalled(app)
        refreshIconStyles()
    }

    fun refreshIconStyles() {
        iconStyles = IconStyleStore.list(app)
        iconStyleDesigners = IconStyleStore.designers(app)
    }

    fun setIconStyle(id: String) {
        val nextSettings = appearanceSettings.copy(iconStyleId = id)
        val nextDraft = if (settingsOpen) appearanceDraft.copy(iconStyleId = id) else nextSettings
        appearanceSettings = nextSettings
        appearanceDraft = nextDraft
        store.appearanceSettings = nextSettings
        AppearanceBridge.update(nextSettings)
        IconStyleStore.activate(app, id, force = true)
        appearanceEpoch++
        refreshIconStyles()
    }

    fun removeIconStyle(id: String) {
        IconStyleStore.delete(app, id)
        refreshIconStyles()
    }

    fun importIconStyle(intent: android.content.Intent?) {
        val uri = IconStyleStore.uriFrom(intent) ?: run {
            showToast(overlayString(R.string.settings_icon_style_failed))
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val spec = IconStyleStore.import(app, uri)
            withContext(Dispatchers.Main) {
                if (spec == null) {
                    showToast(overlayString(R.string.settings_icon_style_failed))
                } else {
                    setIconStyle(spec.id)
                    showToast(overlayString(R.string.settings_icon_style_installed))
                }
            }
        }
    }

    fun applyMadLook(look: MadLookId) {
        patchAppearanceDraft { it.withMadLook(look) }
    }

    /** Built-in theme. The first switch stores the current mix, and the home, as Your theme. */
    fun applyFullTheme(look: MadLookId) {
        val before = appearanceSettings
        if (before.userThemeJson.isBlank()) {
            store.saveUserThemeHome(homePages, store.homePageId, store.lastHomePageId)
        }
        val kept = if (before.userThemeJson.isBlank()) {
            before.copy(userThemeJson = before.visualSnapshot())
        } else {
            before
        }
        val next = kept.withFullTheme(look)
        applyAppearance(next)
        adoptThemeHome(before, next)
    }

    fun saveUserTheme() {
        store.saveUserThemeHome(homePages, store.homePageId, store.lastHomePageId)
        patchAppearanceDraft { it.rememberUserTheme() }
    }

    fun restoreUserTheme() {
        val before = appearanceSettings
        val next = before.restoreUserTheme()
        applyAppearance(next)
        val saved = store.loadUserThemeHome()
        if (saved != null) {
            homePages = saved.pages
            store.homePages = saved.pages
            store.homePageId = saved.homePageId
            store.lastHomePageId = saved.lastHomePageId
            homePageIndex = initialHomeIndex()
            appDrawerOpen = false
            store.homeStyleRebuild = false
        } else {
            adoptThemeHome(before, next)
        }
    }

    private fun adoptThemeHome(before: AppearanceSettings, next: AppearanceSettings) {
        if (next.homeStyle == before.homeStyle && before.homeStyleChosen) return
        if (before.homeStyle == HomeStyleId.DRAWER && next.homeStyle != HomeStyleId.DRAWER) {
            persistLastHomePageIndex()
            store.saveDrawerHome(homePages, store.homePageId, store.lastHomePageId)
        }
        appDrawerOpen = false
        if (next.homeStyle == HomeStyleId.DRAWER) {
            store.homeStyleRebuild = false
            restoreDrawerHome()
            return
        }
        store.homeStyleRebuild = true
        viewModelScope.launch { syncHomeStyle(announce = false) }
    }

    fun setPageEffect(effect: PageEffectId) {
        val nextSettings = appearanceSettings.copy(pageEffect = effect)
        val nextDraft = if (settingsOpen) appearanceDraft.copy(pageEffect = effect) else nextSettings
        appearanceSettings = nextSettings
        appearanceDraft = nextDraft
        store.appearanceSettings = nextSettings
        AppearanceBridge.update(nextSettings)
        appearanceEpoch++
    }

    fun setInfiniteHomePages(enabled: Boolean) {
        val nextSettings = appearanceSettings.copy(infiniteHomePages = enabled)
        val nextDraft = if (settingsOpen) appearanceDraft.copy(infiniteHomePages = enabled) else nextSettings
        appearanceSettings = nextSettings
        appearanceDraft = nextDraft
        store.appearanceSettings = nextSettings
        AppearanceBridge.update(nextSettings)
        appearanceEpoch++
    }

    fun setIconFinish(finish: com.madlauncher.data.IconFinishId) {
        val nextSettings = appearanceSettings.copy(iconFinish = finish)
        val nextDraft = if (settingsOpen) appearanceDraft.copy(iconFinish = finish) else nextSettings
        appearanceSettings = nextSettings
        appearanceDraft = nextDraft
        store.appearanceSettings = nextSettings
        AppearanceBridge.update(nextSettings)
        appearanceEpoch++
    }

    fun setIconShape(shape: IconShapeId) {
        // Apply immediately so home/dock/drawer update without a separate Apply tap.
        val nextSettings = appearanceSettings.copy(iconShape = shape)
        val nextDraft = if (settingsOpen) appearanceDraft.copy(iconShape = shape) else nextSettings
        appearanceSettings = nextSettings
        appearanceDraft = nextDraft
        store.appearanceSettings = nextSettings
        AppearanceBridge.update(nextSettings)
        appearanceEpoch++
    }

    fun setIconPack(packageName: String) {
        IconPackResolver.clearCache()
        applyAppearance(appearanceSettings.copy(iconPackPackage = packageName), persist = true)
        appearanceEpoch++
    }

    fun setCustomFont(path: String) {
        applyAppearance(
            appearanceSettings.copy(
                fontPath = path,
                fontChoice = if (path.isBlank()) com.madlauncher.data.MadFontId.SYSTEM else com.madlauncher.data.MadFontId.FILE,
            ),
            persist = true,
        )
        appearanceEpoch++
    }

    fun runGestureAction(gesture: GestureId) {
        runGestureAction(appearanceSettings.gestures[gesture] ?: GestureActionId.NONE)
    }

    fun runGestureAction(action: GestureActionId) {
        if (appHold != null || widgetMovePreview != null) return
        when (action) {
            GestureActionId.NONE -> Unit
            GestureActionId.APP_DRAWER -> openAppDrawer()
            GestureActionId.SEARCH -> openActionBox()
            GestureActionId.NOTIFICATIONS -> toggleNotifications()
            GestureActionId.SYSTEM_APPS -> toggleSystemNotifDropdown()
            GestureActionId.QUICK_SETTINGS -> toggleQuickSettings()
            GestureActionId.RECENTS -> openRecents()
            GestureActionId.CUSTOMIZE -> enterHomeEdit()
            GestureActionId.LOCK_SCREEN -> lockScreen()
        }
    }

    fun lockScreen() {
        val svc = com.madlauncher.a11y.MadAccessibilityService.instance
        if (svc != null) {
            runCatching {
                svc.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
            }
            return
        }
        if (!com.madlauncher.platform.MadOsRuntime.isMadOs(getApplication())) {
            showToast("Enable accessibility for screen lock")
        }
    }

    fun resolvePackIcon(packageName: String, activityName: String): android.graphics.drawable.Drawable? {
        val pack = displayAppearance.iconPackPackage
        if (pack.isBlank()) return null
        return IconPackResolver.loadIcon(
            app,
            pack,
            android.content.ComponentName(packageName, activityName),
        )
    }

    fun addHomePage() {
        addHomePage(HomePageKind.EMPTY)
    }

    fun addHomePage(kind: HomePageKind) {
        if (kind == HomePageKind.NEWS) {
            viewModelScope.launch {
                val place = withContext(Dispatchers.IO) {
                    DevicePlaceFinder.current(app, grants.location)
                }
                newsPlace = place
                newsProviders = NewsCatalog.discover(app.packageManager, apps, place, grants.location)
                val providers = NewsCatalog.defaultSelection(
                    newsProviders,
                    apps.map { it.packageName }.toSet(),
                    place,
                    grants.location,
                )
                homePages = homePages + HomePage(
                    id = "p${System.currentTimeMillis()}",
                    items = emptyList(),
                    kind = kind,
                    newsProviders = providers,
                )
                store.homePages = homePages
                homePageIndex = homePages.lastIndex
                exitHomeEdit()
                refreshNews()
                newsPickerOpen = true
                showToast("News page added")
            }
            return
        }
        homePages = homePages + HomePage(
            id = "p${System.currentTimeMillis()}",
            items = emptyList(),
            kind = kind,
            gridSize = if (kind == HomePageKind.EMPTY) {
                displayAppearance.homeGridSize.coerceIn(HomeLayout.MIN_GRID, HomeLayout.MAX_GRID)
            } else {
                0
            },
            newsProviders = emptyList(),
        )
        store.homePages = homePages
        homePageIndex = homePages.lastIndex
        exitHomeEdit()
        when (kind) {
            HomePageKind.EMPTY -> showToast("Empty page added")
            HomePageKind.FREQUENT -> {
                refreshFrequentApps()
                showToast("Most-used page added")
            }
            HomePageKind.NEWS -> Unit
        }
    }

    fun toggleFrequentSort() {
        val page = homePages.getOrNull(homePageIndex) ?: return
        if (page.kind != HomePageKind.FREQUENT) return
        replacePage(homePageIndex, page.copy(frequentSortTop = !page.frequentSortTop))
        refreshFrequentApps()
    }

    fun openNewsPicker() {
        refreshNewsProviders()
        exitHomeEdit()
        newsPickerOpen = true
    }

    fun toggleNewsProvider(id: String) {
        val page = homePages.getOrNull(homePageIndex) ?: return
        if (page.kind != HomePageKind.NEWS) return
        val next = if (id in page.newsProviders) page.newsProviders - id else page.newsProviders + id
        replacePage(homePageIndex, page.copy(newsProviders = next))
        refreshNews()
    }

    fun refreshNewsProviders() {
        // Geocoder can block for seconds — never call on main (was ANR on resume).
        viewModelScope.launch {
            val place = withContext(Dispatchers.IO) {
                DevicePlaceFinder.current(app, grants.location)
            }
            newsPlace = place
            newsProviders = NewsCatalog.discover(app.packageManager, apps, place, grants.location)
        }
    }

    fun refreshFrequentApps() {
        hasUsageAccess = usageTracker.hasUsageAccess()
        val pinned = pinnedPackageNames()
        val pool = drawerApps.filter { it.packageName !in pinned }
        // Always most-used-first; FrequentAppsPage lays out from the bottom when sorted that way.
        val ranked = usageTracker.ranked(pool, mostUsedOnTop = true)
        val cap = HomeLayout.frequentCapacity(displayAppearance.homeGridSize)
        frequentApps = if (ranked.isNotEmpty()) ranked.take(cap)
        else recents.distinctBy { it.packageName }.filter { it.packageName !in pinned }.take(cap)
    }

    /** Packages already on the dock, home pages, or edge panels — excluded from Most used. */
    private fun pinnedPackageNames(): Set<String> {
        val out = linkedSetOf<String>()
        (dockSlots + dockRow2Slots).forEach { slot ->
            when (slot) {
                "phone" -> appsRepo.defaultDialer()?.let { out += it.packageName }
                "browser" -> appsRepo.defaultBrowser()?.let { out += it.packageName }
                else -> HomeLayout.parseAppSlot(slot)?.let { (pkg, _) -> out += pkg }
            }
        }
        homePages.forEach { page ->
            page.items.forEach { item ->
                when (item.kind) {
                    "app" -> if (item.packageName.isNotBlank()) out += item.packageName
                    "folder" -> item.folderApps.forEach { out += it.packageName }
                    else -> Unit
                }
            }
        }
        edgePanels.forEach { panel ->
            panel.slots.forEach { slot ->
                HomeLayout.parseAppSlot(slot)?.let { (pkg, _) -> out += pkg }
            }
        }
        return out
    }

    fun openUsageAccessSettings() {
        runCatching { app.startActivity(usageTracker.usageAccessIntent()) }
            .onFailure { showToast("Couldn't open usage access") }
    }

    fun refreshNews() {
        val page = homePages.filter { it.kind == HomePageKind.NEWS }.let { list ->
            list.firstOrNull { homePages.indexOf(it) == homePageIndex } ?: list.firstOrNull()
        } ?: run {
            newsStories = emptyList()
            return
        }
        val selected = newsProviders.filter { it.id in page.newsProviders }
        if (selected.isEmpty()) {
            newsStories = emptyList()
            return
        }
        newsLoading = true
        viewModelScope.launch {
            val rss = withContext(Dispatchers.IO) { NewsFetcher.fetch(selected) }
            val fromNotifs = liveNotifs.filter { n ->
                selected.any { it.packageName.isNotBlank() && it.packageName == n.packageName }
            }.map { n ->
                NewsStory(
                    id = "notif:${n.key}",
                    title = n.title.ifBlank { n.body },
                    url = "",
                    sourceId = n.packageName,
                    sourceName = n.appName,
                    publishedAt = n.postedAt,
                    snippet = n.body,
                    packageName = n.packageName,
                )
            }
            newsStories = (rss + fromNotifs)
                .distinctBy { it.title.lowercase() }
                .sortedByDescending { it.publishedAt }
            newsLoading = false
        }
    }

    fun openNewsStory(story: NewsStory) {
        if (story.url.isNotBlank()) {
            val view = Intent(Intent.ACTION_VIEW, Uri.parse(story.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (story.packageName.isNotBlank()) {
                view.`package` = story.packageName
                if (view.resolveActivity(app.packageManager) == null) view.`package` = null
            }
            runCatching { app.startActivity(view) }
                .onFailure {
                    resolveApp(story.packageName, "")?.let { launchApp(it) }
                        ?: showToast("Couldn't open story")
                }
            return
        }
        if (story.packageName.isNotBlank()) {
            resolveApp(story.packageName, "")?.let { launchApp(it) }
                ?: showToast("Install ${story.sourceName} to open stories")
        }
    }

    fun launchNewsProvider(provider: NewsProvider) {
        if (provider.packageName.isNotBlank()) {
            resolveApp(provider.packageName, "")?.let {
                launchApp(it)
                return
            }
        }
        if (provider.rssUrl.isNotBlank()) {
            openNewsStory(
                NewsStory(
                    id = provider.id,
                    title = provider.name,
                    url = provider.rssUrl.substringBefore("rss").ifBlank { "https://news.google.com" },
                    sourceId = provider.id,
                    sourceName = provider.name,
                    publishedAt = 0L,
                    packageName = provider.packageName,
                ),
            )
        }
    }

    fun removeHomePage() = removeHomePageAt(homePageIndex)

    fun removeHomePageAt(index: Int) {
        if (homePages.size <= 1) {
            showToast("Keep at least one page")
            return
        }
        if (index !in homePages.indices) return
        homePages.getOrNull(index)?.items?.forEach { deleteAppWidgetIfNeeded(it) }
        homePages = homePages.filterIndexed { i, _ -> i != index }
        store.homePages = homePages
        homePageIndex = when {
            homePageIndex > index -> homePageIndex - 1
            homePageIndex >= homePages.size -> homePages.lastIndex
            else -> homePageIndex
        }.coerceIn(0, homePages.lastIndex.coerceAtLeast(0))
        showToast("Page removed")
    }

    fun moveHomePage(delta: Int) {
        val from = homePageIndex.coerceIn(0, homePages.lastIndex)
        val to = from + delta
        if (to !in homePages.indices || from == to) return
        val pages = homePages.toMutableList()
        val page = pages.removeAt(from)
        pages.add(to, page)
        homePages = pages
        store.homePages = pages
        homePageIndex = to
    }

    fun canMoveHomePage(delta: Int): Boolean {
        val to = homePageIndex + delta
        return homePages.size > 1 && to in homePages.indices
    }

    fun openWidgetPicker() {
        val page = homePages.getOrNull(homePageIndex)
        if (page != null && page.kind != HomePageKind.EMPTY) {
            showToast("Widgets go on an empty page")
            return
        }
        homeEditMode = false
        widgetPickerOpen = true
        widgetCatalogLoading = true
        viewModelScope.launch {
            try {
                widgetCatalog = withContext(Dispatchers.IO) { buildWidgetCatalog() }
                android.util.Log.i("MadWidget", "widget catalog size=${widgetCatalog.size}")
            } catch (t: Throwable) {
                android.util.Log.e("MadWidget", "widget catalog failed", t)
                showToast("Couldn't load widgets")
                widgetCatalog = emptyList()
            } finally {
                widgetCatalogLoading = false
            }
        }
    }

    private fun buildWidgetCatalog(): List<WidgetCatalogEntry> {
        val pm = app.packageManager
        val glanceParts = GlanceElements.all.map { id ->
            WidgetCatalogEntry(
                providerKey = "builtin:glance-$id",
                appLabel = "MAD Glance",
                widgetLabel = GlanceElements.homeLabel(id),
                packageName = app.packageName,
                spanX = if (id == GlanceElements.CLOCK) 2 else 2,
                spanY = if (id == GlanceElements.CLOCK) 2 else 1,
                builtInId = GlanceElements.homeWidgetId(id),
            )
        }
        val builtIn = listOf(
            WidgetCatalogEntry(
                providerKey = "builtin:glance",
                appLabel = "MAD",
                widgetLabel = "MAD Glance",
                packageName = app.packageName,
                spanX = 4,
                spanY = 2,
                builtInId = "glance",
            ),
        ) + glanceParts + listOf(
            WidgetCatalogEntry(
                providerKey = "builtin:notes",
                appLabel = "MAD",
                widgetLabel = "Notes",
                packageName = app.packageName,
                spanX = 2,
                spanY = 2,
                builtInId = "notes",
            ),
            WidgetCatalogEntry(
                providerKey = "builtin:searchbar",
                appLabel = "MAD",
                widgetLabel = "Action Box",
                packageName = app.packageName,
                spanX = 4,
                spanY = 1,
                builtInId = "searchbar",
            ),
        )
        // Fast path: no previews here (lazy in UI). Discover every provider we can see.
        val thirdParty = discoverAppWidgetProviders()
            .map { info ->
                val key = info.provider.flattenToString()
                val widgetLabel = runCatching { info.loadLabel(pm)?.toString() }.getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: info.provider.className.substringAfterLast('.')
                val appLabelRaw = runCatching {
                    pm.getApplicationLabel(pm.getApplicationInfo(info.provider.packageName, 0)).toString()
                }.getOrDefault(info.provider.packageName)
                val appLabel = disambiguateWidgetAppLabel(info.provider.packageName, appLabelRaw)
                val span = spansFor(info)
                WidgetCatalogEntry(
                    providerKey = key,
                    appLabel = appLabel,
                    widgetLabel = widgetLabel,
                    packageName = info.provider.packageName,
                    spanX = span.first,
                    spanY = span.second,
                    info = info,
                )
            }
            .sortedWith(
                compareBy<WidgetCatalogEntry> { it.appLabel.lowercase() }
                    .thenBy { it.widgetLabel.lowercase() }
                    .thenBy { it.spanX * 10 + it.spanY },
            )
        return builtIn + thirdParty
    }

    /** Keep patched ports (RVX, etc.) findable when their label matches the stock app. */
    private fun disambiguateWidgetAppLabel(packageName: String, label: String): String {
        val pkg = packageName.lowercase()
        return when {
            pkg.startsWith("app.rvx.") || pkg.contains(".rvx.") -> {
                if (label.contains("rvx", ignoreCase = true) || label.contains("revanced", ignoreCase = true)) label
                else "RVX · $label"
            }
            pkg.contains("revanced") && !label.contains("revanced", ignoreCase = true) -> "ReVanced · $label"
            else -> label
        }
    }

    /**
     * Collect AppWidget providers the way a home launcher should: current profile,
     * all user profiles, plus any home/search/keyguard categories the public API exposes.
     */
    private fun discoverAppWidgetProviders(): List<AppWidgetProviderInfo> {
        val byKey = LinkedHashMap<String, AppWidgetProviderInfo>()
        fun addAll(list: List<AppWidgetProviderInfo>?) {
            list?.forEach { info ->
                val key = info.provider.flattenToString()
                if (key.isNotBlank()) byKey.putIfAbsent(key, info)
            }
        }
        addAll(runCatching { widgetManager.installedProviders }.getOrNull())
        runCatching {
            val um = app.getSystemService(android.content.Context.USER_SERVICE) as android.os.UserManager
            um.userProfiles.forEach { profile ->
                addAll(widgetManager.getInstalledProvidersForProfile(profile))
            }
        }
        // Hidden overload present on many OEMs: getInstalledProviders(categoryFilter).
        runCatching {
            val method = AppWidgetManager::class.java.getMethod(
                "getInstalledProviders",
                Int::class.javaPrimitiveType,
            )
            val cats = AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN or
                AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD or
                AppWidgetProviderInfo.WIDGET_CATEGORY_SEARCHBOX
            @Suppress("UNCHECKED_CAST")
            addAll(method.invoke(widgetManager, cats) as? List<AppWidgetProviderInfo>)
        }
        android.util.Log.i("MadWidget", "discovered providers=${byKey.size}")
        return byKey.values.toList()
    }

    fun loadWidgetPreviewBitmap(info: AppWidgetProviderInfo): android.graphics.Bitmap? {
        return loadWidgetPreview(info, app.resources.displayMetrics.densityDpi)
    }

    private fun loadWidgetPreview(info: AppWidgetProviderInfo, densityDpi: Int): android.graphics.Bitmap? {
        val drawable = runCatching { info.loadPreviewImage(app, densityDpi) }.getOrNull()
            ?: runCatching {
                if (info.previewImage != 0) {
                    app.packageManager.getDrawable(info.provider.packageName, info.previewImage, null)
                } else null
            }.getOrNull()
            ?: runCatching { app.packageManager.getApplicationIcon(info.provider.packageName) }.getOrNull()
            ?: return null
        return runCatching {
            val max = 256
            val w = (drawable.intrinsicWidth.takeIf { it > 0 } ?: 160).coerceAtMost(max)
            val h = (drawable.intrinsicHeight.takeIf { it > 0 } ?: 160).coerceAtMost(max)
            val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            drawable.setBounds(0, 0, w, h)
            drawable.draw(canvas)
            bmp
        }.getOrNull()
    }

    fun removeDesktopItem(id: String) {
        removeHomeItem(id)
        if (editingWidgetId == id) exitWidgetEdit()
    }

    fun addWidget(widget: String) {
        val page = homePages.getOrNull(homePageIndex) ?: return
        if (page.kind != HomePageKind.EMPTY) {
            showToast("Widgets go on an empty page")
            return
        }
        val tries = when {
            widget == "glance" -> listOf(4 to 2, 4 to 1, 2 to 2, 2 to 1, 1 to 1)
            widget == GlanceElements.homeWidgetId(GlanceElements.CLOCK) ->
                listOf(2 to 2, 4 to 1, 2 to 1, 1 to 1)
            widget.startsWith("glance-") -> listOf(2 to 1, 2 to 2, 4 to 1, 1 to 1)
            widget == "searchbar" -> listOf(4 to 1, 3 to 1, 2 to 1)
            else -> listOf(2 to 2, 1 to 1)
        }
        val placed = tries.firstNotNullOfOrNull { (spanX, spanY) ->
            firstEmptyCell(page, spanX, spanY)?.let { cell -> Triple(cell.first, cell.second, spanX to spanY) }
        }
        if (placed == null) {
            showToast("No space on this page")
            return
        }
        val item = HomeItem(
            id = "w${System.currentTimeMillis()}",
            kind = "widget",
            widget = widget,
            col = placed.first,
            row = placed.second,
            spanX = placed.third.first.toFloat(),
            spanY = placed.third.second.toFloat(),
        )
        replacePage(homePageIndex, page.copy(items = page.items + item))
        widgetPickerOpen = false
        enterWidgetEdit(item.id)
        showToast("Widget added — drag to move, handles to resize")
    }

    fun pickWidget(entry: WidgetCatalogEntry) {
        val builtIn = entry.builtInId
        if (builtIn != null) {
            addWidget(builtIn)
            return
        }
        val info = entry.info ?: return
        addInstalledWidget(info)
    }

    fun addInstalledWidget(entry: WidgetCatalogEntry) {
        val info = entry.info ?: return
        addInstalledWidget(info)
    }

    fun addInstalledWidget(info: AppWidgetProviderInfo) {
        pendingMultiHostId = multiWidgetPickHost
        if (pendingMultiHostId == null) {
            val page = homePages.getOrNull(homePageIndex) ?: return
            if (page.kind != HomePageKind.EMPTY) {
                showToast("Widgets go on an empty page")
                return
            }
            val span = spansFor(info)
            val cell = firstEmptyCell(page, span.first, span.second)
                ?: firstEmptyCell(page, 1, 1)
            if (cell == null) {
                showToast("No space on this page")
                return
            }
            pendingPlaceCol = cell.first
            pendingPlaceRow = cell.second
            pendingAppWidgetSpan = span
        }
        val id = widgetHost.allocateAppWidgetId()
        pendingAppWidgetId = id
        val bound = if (Build.VERSION.SDK_INT >= 17) {
            widgetManager.bindAppWidgetIdIfAllowed(id, info.provider)
        } else {
            widgetManager.bindAppWidgetIdIfAllowed(id, info.provider)
        }
        if (bound) {
            continueAppWidgetSetup(info.configure)
        } else {
            widgetBindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
            }
        }
    }

    fun onAppWidgetBindResult(ok: Boolean) {
        widgetBindIntent = null
        val id = pendingAppWidgetId
        if (!ok || id == AppWidgetManager.INVALID_APPWIDGET_ID) {
            cancelPendingAppWidget()
            return
        }
        val info = widgetManager.getAppWidgetInfo(id)
        if (info == null) {
            cancelPendingAppWidget()
            showToast("Couldn't bind that widget")
            return
        }
        pendingAppWidgetSpan = spansFor(info)
        continueAppWidgetSetup(info.configure)
    }

    fun onAppWidgetConfigResult(ok: Boolean) {
        widgetConfigIntent = null
        if (!ok) {
            cancelPendingAppWidget()
            return
        }
        placePendingAppWidget()
    }

    private fun continueAppWidgetSetup(configure: ComponentName?) {
        if (configure != null) {
            widgetConfigIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                component = configure
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingAppWidgetId)
            }
        } else {
            placePendingAppWidget()
        }
    }

    private fun placePendingAppWidget() {
        val id = pendingAppWidgetId
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val host = pendingMultiHostId
        if (host != null) {
            val info = widgetManager.getAppWidgetInfo(id)
            val slot = MultiSlot(
                kind = "app",
                appWidgetId = id,
                label = info?.loadLabel(app.packageManager)?.toString().orEmpty().ifBlank { "Widget" },
                box = GlanceBox(0.04f, 0.04f, 0.7f, 0.45f),
            )
            patchMulti(host) { it.copy(slots = it.slots + slot) }
            pendingAppWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            pendingMultiHostId = null
            multiWidgetPickHost = null
            widgetPickerOpen = false
            showToast("Widget added — drag it in the preview to place and resize")
            return
        }
        val page = homePages.getOrNull(homePageIndex) ?: run {
            cancelPendingAppWidget()
            return
        }
        var spanX = pendingAppWidgetSpan.first.coerceIn(1, homeGridColumns(page))
        var spanY = pendingAppWidgetSpan.second.coerceIn(1, homeGridRows(page))
        val preferred = if (pendingPlaceCol >= 0 && pendingPlaceRow >= 0) {
            pendingPlaceCol to pendingPlaceRow
        } else null
        pendingPlaceCol = -1
        pendingPlaceRow = -1
        val cols = homeGridColumns(page)
        val rows = homeGridRows(page)
        var cell = preferred?.takeIf { (col, row) ->
            col + spanX <= cols &&
                row + spanY <= rows &&
                !cellTaken(page, col, row, spanX = spanX, spanY = spanY)
        }
        if (cell == null) cell = firstEmptyCell(page, spanX, spanY)
        if (cell == null) {
            spanX = 1
            spanY = 1
            cell = preferred?.takeIf { (col, row) -> !cellTaken(page, col, row) }
                ?: firstEmptyCell(page, 1, 1)
        }
        if (cell == null) {
            cancelPendingAppWidget()
            showToast("No space on this page")
            return
        }
        val info = widgetManager.getAppWidgetInfo(id)
        val item = HomeItem(
            id = "aw$id",
            kind = "appwidget",
            widget = info?.loadLabel(app.packageManager)?.toString().orEmpty(),
            packageName = info?.provider?.packageName.orEmpty(),
            activityName = info?.provider?.className.orEmpty(),
            appWidgetId = id,
            col = cell.first,
            row = cell.second,
            spanX = spanX.toFloat(),
            spanY = spanY.toFloat(),
        )
        replacePage(homePageIndex, page.copy(items = page.items + item))
        pendingAppWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        widgetPickerOpen = false
        enterWidgetEdit(item.id)
        showToast("Widget added — drag to move, handles to resize")
    }

    private fun cancelPendingAppWidget() {
        if (pendingAppWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            runCatching { widgetHost.deleteAppWidgetId(pendingAppWidgetId) }
        }
        pendingAppWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        pendingPlaceCol = -1
        pendingPlaceRow = -1
        widgetBindIntent = null
        widgetConfigIntent = null
    }

    /** Ask a package to republish RemoteViews for any of its widgets on the home grid. */
    private fun nudgeAppWidgetsForPackage(packageName: String) {
        if (packageName.isBlank()) return
        val ids = homePages.flatMap { page ->
            page.items.filter { it.isAppWidget && it.appWidgetId != 0 }
                .mapNotNull { item ->
                    val info = widgetManager.getAppWidgetInfo(item.appWidgetId) ?: return@mapNotNull null
                    if (info.provider.packageName != packageName) return@mapNotNull null
                    item.appWidgetId to info.provider
                }
        }
        if (ids.isEmpty()) return
        ids.groupBy({ it.second }, { it.first }).forEach { (provider, widgetIds) ->
            val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).apply {
                component = provider
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, widgetIds.toIntArray())
            }
            runCatching { app.sendBroadcast(intent) }
        }
        widgetHost.ensureListening()
    }

    private fun spansFor(info: AppWidgetProviderInfo): Pair<Int, Int> {
        val cols = homeGridColumns(homePages.getOrNull(homePageIndex) ?: return 1 to 1)
        val rows = homeGridRows(homePages.getOrNull(homePageIndex) ?: return 1 to 1)
        if (Build.VERSION.SDK_INT >= 31 && info.targetCellWidth > 0 && info.targetCellHeight > 0) {
            return info.targetCellWidth.coerceIn(1, cols) to
                info.targetCellHeight.coerceIn(1, rows)
        }
        val spanX = ((info.minWidth + 30) / 70).coerceIn(1, cols)
        val spanY = ((info.minHeight + 30) / 70).coerceIn(1, rows)
        return spanX to spanY
    }

    private fun deleteAppWidgetIfNeeded(item: HomeItem) {
        if (item.appWidgetId != 0) {
            runCatching { widgetHost.discardHostView(item.appWidgetId) }
            runCatching { widgetHost.deleteAppWidgetId(item.appWidgetId) }
        }
    }

    fun resizeWidget(itemId: String, spanX: Float, spanY: Float) {
        val page = homePages.getOrNull(homePageIndex) ?: return
        val planned = HomeLayout.planWidgetResize(
            page.items,
            itemId,
            spanX,
            spanY,
            homeGridColumns(page),
        ) ?: run {
            showToast("Not enough space")
            return
        }
        replacePage(homePageIndex, page.copy(items = planned))
    }

    /** Snap a resize preview to whole grid tiles; null when leftover items cannot be packed. */
    fun snapWidgetSpan(itemId: String, spanX: Float, spanY: Float): Pair<Float, Float>? {
        val page = homePages.getOrNull(homePageIndex) ?: return null
        val planned = HomeLayout.planWidgetResize(
            page.items,
            itemId,
            spanX,
            spanY,
            homeGridColumns(page),
        ) ?: return null
        val widget = planned.firstOrNull { it.id == itemId } ?: return null
        return widget.spanX to widget.spanY
    }

    fun previewWidgetMove(itemId: String, col: Int, row: Int) {
        val page = homePages.getOrNull(homePageIndex) ?: return
        val item = page.items.firstOrNull { it.id == itemId } ?: return
        val cols = homeGridColumns(page)
        val rows = homeGridRows(page)
        val destCol = col.coerceIn(0, (cols - item.spanX).toInt().coerceAtLeast(0))
        val destRow = row.coerceIn(0, (rows - item.spanY).toInt().coerceAtLeast(0))
        if (destCol == item.col && destRow == item.row) {
            widgetMovePreview = null
            widgetSwapPartnerId = null
            dragDropKey = null
            return
        }
        val partner = findSwapPartner(page, item, destCol, destRow)
        if (partner != null &&
            widgetFits(page, item.col, item.row, partner.spanX, partner.spanY, partner.id, cols, setOf(itemId)) &&
            widgetFits(page, destCol, destRow, item.spanX, item.spanY, itemId, cols, setOf(partner.id))
        ) {
            widgetMovePreview = itemId to (destCol to destRow)
            widgetSwapPartnerId = partner.id
            dragDropKey = null
            return
        }
        widgetSwapPartnerId = null
        if (!widgetFits(page, destCol, destRow, item.spanX, item.spanY, itemId, cols)) return
        widgetMovePreview = itemId to (destCol to destRow)
        dragDropKey = "$homePageIndex:$destCol,$destRow"
    }

    fun commitWidgetMove(itemId: String) {
        val dest = widgetMovePreview?.takeIf { it.first == itemId }?.second
        val partnerId = widgetSwapPartnerId
        widgetMovePreview = null
        widgetSwapPartnerId = null
        dragDropKey = null
        if (dest == null) return
        val page = homePages.getOrNull(homePageIndex) ?: return
        val item = page.items.firstOrNull { it.id == itemId } ?: return
        if (item.col == dest.first && item.row == dest.second) return
        val grid = gridSizeFor(page)
        if (partnerId != null) {
            val partner = page.items.firstOrNull { it.id == partnerId } ?: return
            if (!widgetFits(page, item.col, item.row, partner.spanX, partner.spanY, partner.id, grid, setOf(itemId)) ||
                !widgetFits(page, dest.first, dest.second, item.spanX, item.spanY, itemId, grid, setOf(partner.id))
            ) {
                return
            }
            replacePage(
                homePageIndex,
                page.copy(
                    items = page.items.map {
                        when (it.id) {
                            itemId -> it.copy(col = dest.first, row = dest.second)
                            partnerId -> it.copy(col = item.col, row = item.row)
                            else -> it
                        }
                    },
                ),
            )
            return
        }
        if (!widgetFits(page, dest.first, dest.second, item.spanX, item.spanY, itemId, grid)) return
        replacePage(
            homePageIndex,
            page.copy(items = page.items.map { if (it.id == itemId) it.copy(col = dest.first, row = dest.second) else it }),
        )
    }

    fun cancelWidgetMove() {
        widgetMovePreview = null
        widgetSwapPartnerId = null
        dragDropKey = null
    }

    fun showIconMenu(
        app: LaunchableApp,
        from: String,
        itemId: String? = null,
        dockIndex: Int? = null,
        edgeSide: EdgeSide? = null,
        fromPageIndex: Int? = null,
    ) {
        appHold = null
        dragMoved = false
        appMenu = AppHold(
            app,
            from,
            itemId,
            dockIndex,
            edgeSide,
            fromPageIndex = fromPageIndex ?: if (from == "home") homePageIndex else null,
        )
        appMenuGuardUntil = SystemClock.uptimeMillis() + 400
    }

    fun beginAppHold(
        app: LaunchableApp,
        from: String,
        itemId: String? = null,
        dockIndex: Int? = null,
        edgeSide: EdgeSide? = null,
        fromPageIndex: Int? = null,
    ) {
        if (appearanceSettings.lockHomeLayout) return
        appHold = AppHold(
            app,
            from,
            itemId,
            dockIndex,
            edgeSide,
            fromPageIndex = fromPageIndex ?: if (from == "home") homePageIndex else null,
        )
        dragMoved = false
        holdStartedAt = SystemClock.uptimeMillis()
        appMenu = null
        // Don't lock the pager yet — flipping userScrollEnabled cancels the pointer and pops the menu.
        if (from == "drawer") {
            homeEditMode = false
            editingWidgetId = null
            recentsOpen = false
            systemNotifDropdownOpen = false
        }
    }

    fun updateHoldPointer(x: Float, y: Float, moved: Boolean) {
        dragX = x
        dragY = y
        val edgeHit = edgeDropRects.entries.firstOrNull { (_, rect) -> rect.contains(x, y) }?.key
        dragDropKey = edgeHit
            ?: dockDropRects.indices.firstOrNull { dockDropRects[it].contains(x, y) }?.let { "dock:$it" }
            ?: pickHomeDrop(x, y)
        if (edgeHit != null) {
            EdgeSide.fromKey(edgeHit.substringBefore(":"))?.let { expandedEdge = it }
        } else {
            edgePanels.forEach { panel ->
                val near = edgeDropRects.filterKeys { it.startsWith("${panel.side.key}:") }.values.any { rect ->
                    val pad = 80f
                    x >= rect.left - pad && x <= rect.right + pad && y >= rect.top - pad && y <= rect.bottom + pad
                }
                if (near) expandedEdge = panel.side
            }
        }
        if (moved && !dragMoved) {
            dragMoved = true
            homePagerLocked = true
            recentsOpen = false
            systemNotifDropdownOpen = false
            if (appHold?.from == "drawer") ensureEmptyHomeForPin()
        }
        if (dragMoved && (appHold?.from == "drawer" || appHold?.from == "home")) {
            maybeFlipHomePage(x)
        }
    }

    private fun ensureEmptyHomeForPin() {
        if (homePages.getOrNull(homePageIndex)?.kind == HomePageKind.EMPTY) return
        val existing = homePages.indexOfFirst { it.kind == HomePageKind.EMPTY }
        if (existing >= 0) {
            homePageIndex = existing
            persistLastHomePageIndex()
            return
        }
        homePages = homePages + HomePage(
            id = "p${System.currentTimeMillis()}",
            items = emptyList(),
            kind = HomePageKind.EMPTY,
            gridSize = HomeLayout.DEFAULT_GRID,
        )
        store.homePages = homePages
        homePageIndex = homePages.lastIndex
        persistLastHomePageIndex()
    }

    private fun maybeFlipHomePage(x: Float) {
        val now = android.os.SystemClock.uptimeMillis()
        if (now - lastHomeFlipMs < 550L) return
        val prefix = HomeDropHit.pagePrefix(homePageIndex)
        val rects = homeDropRects.filterKeys { it.startsWith(prefix) }.values
        if (rects.isEmpty()) return
        val left = rects.minOf { it.left }
        val right = rects.maxOf { it.right }
        val edge = ((right - left) * 0.12f).coerceIn(48f, 96f)
        val target = when {
            x < left + edge -> nearestEmptyPage(homePageIndex, -1)
            x > right - edge -> nearestEmptyPage(homePageIndex, +1)
            else -> null
        } ?: return
        if (target == homePageIndex) return
        homePageIndex = target
        persistLastHomePageIndex()
        lastHomeFlipMs = now
    }

    private fun nearestEmptyPage(from: Int, direction: Int): Int? {
        var i = from + direction
        while (i in homePages.indices) {
            if (homePages[i].kind == HomePageKind.EMPTY) return i
            i += direction
        }
        return null
    }

    fun endAppHold() {
        val hold = appHold ?: return
        if (dragMoved && !releasedOnOrigin(hold)) {
            val placed = dropHold(hold)
            if (hold.from == "drawer" && placed) appDrawerOpen = false
        }
        appMenu = null
        cancelHold()
    }

    fun dismissAppMenu() {
        if (SystemClock.uptimeMillis() < appMenuGuardUntil) return
        appMenu = null
    }

    private fun releasedOnOrigin(hold: AppHold): Boolean {
        val x = dragX
        val y = dragY
        return when (hold.from) {
            "home" -> {
                val pageIdx = hold.fromPageIndex ?: homePageIndex
                val item = homePages.getOrNull(pageIdx)?.items?.firstOrNull { it.id == hold.itemId }
                    ?: return true
                homeDropRects["$pageIdx:${item.col},${item.row}"]?.contains(x, y) == true
            }
            "dock" -> hold.dockIndex?.let { idx ->
                idx in dockDropRects.indices && dockDropRects[idx].contains(x, y)
            } == true
            "edge" -> {
                val key = "${hold.edgeSide?.key}:${hold.dockIndex}"
                edgeDropRects[key]?.contains(x, y) == true
            }
            else -> false
        }
    }

    fun cancelHold() {
        appHold = null
        dragMoved = false
        holdStartedAt = 0L
        dragDropKey = null
        unlockHomePagerIfIdle()
    }

    private fun dropHold(hold: AppHold): Boolean {
        val x = dragX
        val y = dragY
        val edgeHit = edgeDropRects.entries.firstOrNull { (_, rect) -> rect.contains(x, y) }?.key
        if (edgeHit != null) {
            val side = EdgeSide.fromKey(edgeHit.substringBefore(":"))
            val index = edgeHit.substringAfter(":").toIntOrNull()
            if (side != null && index != null) {
                placeOnEdge(hold, side, index)
                dragDropKey = null
                return true
            }
        }
        dockDropRects.forEachIndexed { index, rect ->
            if (rect.contains(x, y)) {
                placeOnDock(hold, index)
                dragDropKey = null
                return true
            }
        }
        val hitKey = pickHomeDrop(x, y)
        if (hitKey != null) {
            val parsed = HomeDropHit.parseKey(hitKey)
            if (parsed != null) {
                placeOnHome(hold, parsed.second, parsed.third, parsed.first)
                dragDropKey = null
                return true
            }
        }
        if (hold.from == "drawer" || hold.from == "frequent") {
            val page = homePages.getOrNull(homePageIndex)
            if (page?.kind == HomePageKind.EMPTY) {
                val empty = HomeLayout.firstEmptyCell(page.items, gridSizeFor(page))
                if (empty != null) {
                    placeOnHome(hold, empty.first, empty.second, homePageIndex)
                    dragDropKey = null
                    return true
                }
            }
        }
        if (hold.from != "drawer") showToast("Not placed")
        dragDropKey = null
        return false
    }

    private fun placeOnDock(hold: AppHold, index: Int) {
        val current = dockSlotsCombined()
        if (index !in current.indices) return
        val incoming = HomeLayout.appSlot(hold.app)
        if (current.getOrNull(index) in HomeLayout.protectedDock && incoming != current[index]) {
            val empty = current.indexOfFirst { it.isBlank() }
            if (empty >= 0) {
                current[empty] = incoming
            } else {
                showToast("That dock slot stays for launcher controls")
                return
            }
        } else {
            val previous = current[index]
            current[index] = incoming
            if (hold.dockIndex != null && hold.dockIndex != index && hold.dockIndex in current.indices) {
                current[hold.dockIndex] = previous
            }
        }
        if (hold.from == "home" && hold.itemId != null) {
            removeHomeItem(hold.itemId)
        }
        clearEdgeSlot(hold)
        commitDockSlots(current)
        showToast("Added to dock")
    }

    private fun placeOnEdge(hold: AppHold, side: EdgeSide, index: Int) {
        if (hold.app.packageName in setOf("phone", "browser", "actions", "apps", "settings")) {
            showToast("Launcher buttons stay on the bottom dock")
            return
        }
        val panel = edgePanels.firstOrNull { it.side == side } ?: return
        val slots = panel.slots.toMutableList()
        if (index !in slots.indices) return
        val incoming = HomeLayout.appSlot(hold.app)
        val previous = slots[index]
        slots[index] = incoming
        if (hold.from == "edge" && hold.edgeSide != null && hold.dockIndex != null) {
            if (hold.edgeSide == side) {
                if (hold.dockIndex != index) slots[hold.dockIndex] = previous
            } else {
                clearEdgeSlot(hold, slotsFor = side)
                val other = edgePanels.firstOrNull { it.side == hold.edgeSide } ?: return
                val otherSlots = other.slots.toMutableList()
                if (hold.dockIndex in otherSlots.indices) otherSlots[hold.dockIndex] = previous
                edgePanels = edgePanels.map {
                    when (it.side) {
                        side -> it.copy(slots = slots)
                        hold.edgeSide -> it.copy(slots = otherSlots)
                        else -> it
                    }
                }
                store.edgePanels = edgePanels
                if (hold.from == "home" && hold.itemId != null) removeHomeItem(hold.itemId)
                showToast("Added to MAD Dock")
                return
            }
        }
        edgePanels = edgePanels.map { if (it.side == side) it.copy(slots = slots) else it }
        store.edgePanels = edgePanels
        if (hold.from == "home" && hold.itemId != null) removeHomeItem(hold.itemId)
        if (hold.from == "dock" && hold.dockIndex != null) {
            val dock = dockSlotsCombined()
            if (hold.dockIndex in dock.indices) dock[hold.dockIndex] = ""
            commitDockSlots(dock)
        }
        showToast("Added to MAD Dock")
    }

    private fun clearEdgeSlot(hold: AppHold, slotsFor: EdgeSide? = null) {
        if (hold.from != "edge" || hold.edgeSide == null || hold.dockIndex == null) return
        if (slotsFor != null && hold.edgeSide == slotsFor) return
        edgePanels = edgePanels.map { panel ->
            if (panel.side != hold.edgeSide) panel
            else {
                val slots = panel.slots.toMutableList()
                if (hold.dockIndex in slots.indices) slots[hold.dockIndex] = ""
                panel.copy(slots = slots)
            }
        }
        store.edgePanels = edgePanels
    }

    private fun placeOnHome(hold: AppHold, col: Int, row: Int, pageIndex: Int = homePageIndex) {
        if (hold.app.packageName in setOf("phone", "browser", "actions", "apps", "settings", "launcher_settings")) {
            showToast("Launcher buttons stay on the dock")
            return
        }
        val page = homePages.getOrNull(pageIndex) ?: return
        if (page.kind != HomePageKind.EMPTY) {
            showToast("Drop apps on an empty page")
            return
        }
        val grid = gridSizeFor(page)
        if (col !in 0 until grid || row !in 0 until grid) {
            showToast("Not placed")
            return
        }
        val sourceItem = hold.itemId?.let { id ->
            homePages.flatMap { it.items }.firstOrNull { it.id == id }
        }
        // Widgets and folders move as a whole. Shortcuts can drop onto an app, shortcut, or folder.
        if (sourceItem != null && (sourceItem.isAppWidget || sourceItem.isFolder)) {
            val occupant = page.items.firstOrNull { it.id != hold.itemId && it.occupies(col, row) }
            if (occupant != null) {
                showToast("That cell is taken")
                return
            }
            homePages = homePages.mapIndexed { i, p ->
                val without = p.items.filterNot { it.id == sourceItem.id }
                if (i == pageIndex) p.copy(items = without + sourceItem.copy(col = col, row = row))
                else p.copy(items = without)
            }
            store.homePages = homePages
            clearHoldSource(hold)
            if (pageIndex != homePageIndex) homePageIndex = pageIndex
            showToast("Moved")
            return
        }
        val incoming = membersFromHold(hold)
        if (incoming.isEmpty()) return
        val occupant = page.items.firstOrNull { it.id != hold.itemId && it.occupies(col, row) }
        val pinFromDrawer = hold.from == "drawer" || hold.from == "frequent"
        if (occupant != null && pinFromDrawer && !dropCenteredOnCell(pageIndex, col, row)) {
            val empty = HomeLayout.firstEmptyCell(
                page.items.filter { it.id != hold.itemId },
                grid,
                col,
                row,
            )
            if (empty != null && (empty.first != col || empty.second != row)) {
                placeOnHome(hold, empty.first, empty.second, pageIndex)
                return
            }
        }
        when {
            occupant == null -> {
                if (sourceItem != null) {
                    homePages = homePages.mapIndexed { i, p ->
                        val without = p.items.filterNot { it.id == sourceItem.id }
                        if (i == pageIndex) p.copy(items = without + sourceItem.copy(col = col, row = row))
                        else p.copy(items = without)
                    }
                    store.homePages = homePages
                } else {
                    val item = HomeItem(
                        id = hold.itemId ?: "a${System.currentTimeMillis()}",
                        kind = "app",
                        packageName = hold.app.packageName,
                        activityName = hold.app.activityName,
                        col = col,
                        row = row,
                    )
                    replacePage(pageIndex, page.copy(items = page.items.filterNot { it.id == item.id } + item))
                }
                clearHoldSource(hold)
                if (pageIndex != homePageIndex) homePageIndex = pageIndex
                showToast("Added to home")
            }
            occupant.isApp || occupant.isFolder || occupant.isShortcut -> {
                val existing = when {
                    occupant.isFolder -> occupant.folderApps
                    occupant.isShortcut -> listOf(FolderApp.fromItem(occupant))
                    else -> listOf(FolderApp(occupant.packageName, occupant.activityName))
                }
                val merged = (existing + incoming)
                    .distinctBy { it.id }
                    .take(HomeLayout.FOLDER_MAX)
                if (merged.size <= 1) {
                    showToast("Couldn't create folder")
                    return
                }
                if (merged.size == existing.size && hold.itemId == null) {
                    showToast("Already in folder")
                    return
                }
                if (merged.size == existing.size && existing.size >= HomeLayout.FOLDER_MAX) {
                    showToast("Folder is full")
                    return
                }
                val folder = HomeItem(
                    id = if (occupant.isFolder) occupant.id else "f${System.currentTimeMillis()}",
                    kind = "folder",
                    title = if (occupant.isFolder) occupant.title.ifBlank { "Folder" } else "Folder",
                    col = col,
                    row = row,
                    folderApps = merged,
                )
                homePages = homePages.mapIndexed { i, p ->
                    val without = p.items.filterNot { it.id == occupant.id || it.id == hold.itemId }
                    if (i == pageIndex) p.copy(items = without.filterNot { it.id == folder.id } + folder)
                    else p.copy(items = without)
                }
                store.homePages = homePages
                clearHoldSource(hold)
                if (pageIndex != homePageIndex) homePageIndex = pageIndex
                showToast(if (occupant.isFolder) "Added to folder" else "Folder created")
            }
            else -> showToast("That cell is taken")
        }
    }

    private fun dropCenteredOnCell(pageIndex: Int, col: Int, row: Int): Boolean {
        val rect = homeDropRects["$pageIndex:$col,$row"] ?: return false
        return HomeDropHit.centeredIn(rect.left, rect.top, rect.right, rect.bottom, dragX, dragY)
    }

    private fun membersFromHold(hold: AppHold): List<FolderApp> {
        val source = hold.itemId?.let { id ->
            homePages.flatMap { it.items }.firstOrNull { it.id == id }
        }
        if (source?.isFolder == true) return source.folderApps
        if (source?.isShortcut == true) return listOf(FolderApp.fromItem(source))
        if (hold.app.packageName == "folder") return emptyList()
        return listOf(FolderApp.from(hold.app))
    }

    private fun clearHoldSource(hold: AppHold) {
        if (hold.dockIndex != null && hold.from == "dock") {
            val slots = dockSlotsCombined()
            if (hold.dockIndex in slots.indices) slots[hold.dockIndex] = ""
            commitDockSlots(slots)
        }
        clearEdgeSlot(hold)
    }

    fun openFolder(itemId: String) {
        openFolderId = itemId
        appMenu = null
    }

    fun closeFolder() {
        openFolderId = null
    }

    private var navFolderItem: HomeItem? = null

    fun folderItem(): HomeItem? {
        if (openFolderId == "nav-folder") return navFolderItem
        val id = openFolderId ?: return null
        return homePages.flatMap { it.items }.firstOrNull { it.id == id && it.isFolder }
    }

    private fun openNavFolder(title: String, packages: String) {
        val apps = packages.split('|').filter { it.isNotBlank() }.map { pkg ->
            val match = this.apps.firstOrNull { it.packageName == pkg }
            FolderApp(pkg, match?.activityName.orEmpty())
        }
        navFolderItem = HomeItem(
            id = "nav-folder",
            kind = "folder",
            title = title.ifBlank { "Folder" },
            col = 0,
            row = 0,
            folderApps = apps,
        )
        openFolder("nav-folder")
    }

    fun runNavShortcut(action: String, packageName: String, intentUri: String, title: String) {
        if (settingsRoute != null) closeSettings()
        launchShortcut(
            HomeItem(
                id = "nav-run",
                kind = "shortcut",
                packageName = packageName,
                activityName = action,
                title = title,
                col = 0,
                row = 0,
                intentUri = intentUri,
            ),
        )
    }

    fun renameFolder(itemId: String, title: String) {
        val name = title.trim().ifBlank { "Folder" }
        homePages = homePages.map { page ->
            page.copy(items = page.items.map { if (it.id == itemId && it.isFolder) it.copy(title = name) else it })
        }
        store.homePages = homePages
    }

    fun removeAppFromFolder(folderId: String, app: FolderApp) {
        val pageIndex = homePages.indexOfFirst { page ->
            page.items.any { it.id == folderId && it.isFolder }
        }
        if (pageIndex < 0) return
        val page = homePages[pageIndex]
        val folder = page.items.first { it.id == folderId }
        val remainingMembers = folder.folderApps.filterNot { it.id == app.id }
        val folderAfter = when {
            remainingMembers.isEmpty() -> null
            remainingMembers.size == 1 -> remainingMembers[0].toHomeItem(
                id = "a${System.currentTimeMillis()}",
                col = folder.col,
                row = folder.row,
            )
            else -> folder.copy(folderApps = remainingMembers)
        }
        val withoutExtracted = page.items.mapNotNull { item ->
            if (item.id != folderId) item else folderAfter
        }
        val empty = HomeLayout.firstEmptyCell(
            withoutExtracted,
            gridSizeFor(page),
            folder.col,
            folder.row,
        )
        if (empty == null) {
            showToast("No empty cell on this page")
            return
        }
        val extracted = app.toHomeItem(
            id = "a${System.currentTimeMillis() + 1}",
            col = empty.first,
            row = empty.second,
        )
        replacePage(pageIndex, page.copy(items = withoutExtracted + extracted))
        if (folderItem() == null) openFolderId = null
        showToast("Moved to home")
    }

    fun launchFolderApp(app: FolderApp) {
        if (app.isShortcut) {
            closeFolder()
            launchShortcut(app.toHomeItem("folder-launch", 0, 0))
            return
        }
        resolveApp(app.packageName, app.activityName)?.let {
            closeFolder()
            launchApp(it)
        }
    }

    private var uninstallStarting = false

    fun uninstallFromMenu() {
        val menu = appMenu ?: return
        val pkg = menu.app.packageName
        val label = menu.app.label
        if (pkg.isBlank() || pkg in HomeLayout.specialDock) {
            showToast("Can't uninstall that")
            appMenu = null
            return
        }
        if (uninstallStarting) return
        uninstallStarting = true
        // Keep the menu up through this tap. Closing it now lets the same
        // touch open whatever icon sits under the Uninstall row.
        swallowPointer = true
        viewModelScope.launch {
            delay(120)
            val started = runCatching { intents.uninstallApp(pkg) }.isSuccess
            appMenu = null
            if (!started) {
                swallowPointer = false
                uninstallStarting = false
                showToast("Couldn't uninstall $label")
                return@launch
            }
            delay(450)
            appDrawerOpen = false
            recentsOpen = false
            swallowPointer = false
            uninstallStarting = false
        }
    }

    fun removeFromMenu() {
        val menu = appMenu ?: return
        when (menu.from) {
            "dock" -> {
                val idx = menu.dockIndex ?: return
                if (dockSlotAt(idx) in HomeLayout.protectedDock) {
                    showToast("That dock button stays")
                } else {
                    val slots = dockSlotsCombined()
                    if (idx in slots.indices) slots[idx] = ""
                    commitDockSlots(slots)
                }
            }
            "home" -> menu.itemId?.let { removeHomeItem(it) }
            "edge" -> {
                val side = menu.edgeSide ?: return
                val idx = menu.dockIndex ?: return
                edgePanels = edgePanels.map { panel ->
                    if (panel.side != side) panel
                    else {
                        val slots = panel.slots.toMutableList()
                        if (idx in slots.indices) slots[idx] = ""
                        panel.copy(slots = slots)
                    }
                }
                store.edgePanels = edgePanels
            }
            else -> {
                hiddenApps = hiddenApps + menu.app.packageName
                store.hiddenApps = hiddenApps
                showToast("Hidden from the app drawer")
            }
        }
        appMenu = null
    }

    fun usesEmptyBang(packageName: String): Boolean {
        if (!blueSearchReady(packageName)) return false
        when (bangMarks[com.madlauncher.action.BangMarks.packageKey(packageName)]) {
            com.madlauncher.action.BangMark.BLUE -> return true
            com.madlauncher.action.BangMark.GREEN,
            com.madlauncher.action.BangMark.OFF,
            -> return false
            null -> Unit
        }
        val stored = searchEntries
            .filter { it.owns(packageName) && it.status == SearchStatus.OK }
            .map { it.template }
        return SocialSearch.usesEmptyBang(packageName, stored)
    }

    fun isSearchDisabled(packageName: String): Boolean =
        bangMarks[com.madlauncher.action.BangMarks.packageKey(packageName)] == com.madlauncher.action.BangMark.OFF

    fun isBangDisabled(trigger: String): Boolean =
        bangMarks[trigger.trim().lowercase()] == com.madlauncher.action.BangMark.OFF

    fun markFor(trigger: String, packageName: String?): com.madlauncher.action.BangMark {
        bangMarks[trigger.trim().lowercase()]?.let { return it }
        if (!packageName.isNullOrBlank()) {
            bangMarks[com.madlauncher.action.BangMarks.packageKey(packageName)]?.let { return it }
            if (blueSearchReady(packageName) && SocialSearch.isEmptyBangFamily(packageName)) {
                return com.madlauncher.action.BangMark.BLUE
            }
        }
        return com.madlauncher.action.BangMark.GREEN
    }

    fun searchMarkFor(packageName: String): com.madlauncher.action.BangMark {
        val stored = bangMarks[com.madlauncher.action.BangMarks.packageKey(packageName)]
        val green = greenSearchReady(packageName)
        val blue = blueSearchReady(packageName)
        return when (stored) {
            com.madlauncher.action.BangMark.OFF -> com.madlauncher.action.BangMark.OFF
            com.madlauncher.action.BangMark.BLUE -> when {
                blue -> com.madlauncher.action.BangMark.BLUE
                green -> com.madlauncher.action.BangMark.GREEN
                else -> com.madlauncher.action.BangMark.OFF
            }
            com.madlauncher.action.BangMark.GREEN -> when {
                green -> com.madlauncher.action.BangMark.GREEN
                blue -> com.madlauncher.action.BangMark.BLUE
                else -> com.madlauncher.action.BangMark.OFF
            }
            null -> when {
                blue && SocialSearch.isEmptyBangFamily(packageName) -> com.madlauncher.action.BangMark.BLUE
                green -> com.madlauncher.action.BangMark.GREEN
                blue -> com.madlauncher.action.BangMark.BLUE
                else -> com.madlauncher.action.BangMark.OFF
            }
        }
    }

    fun stageSearchMark(packageName: String, mark: com.madlauncher.action.BangMark) {
        val session = searchCreator ?: return
        if (session.packageName != packageName) return
        val current = searchMarkFor(packageName)
        searchCreator = session.copy(
            pendingMark = mark.takeUnless { it == current },
            addOpen = false,
            addTarget = null,
        )
    }

    fun confirmSearchMark() {
        val session = searchCreator ?: return
        val mark = session.pendingMark ?: return
        setSearchMark(session.packageName, mark)
        closeSearchCreator()
    }

    fun setSearchMark(packageName: String, mark: com.madlauncher.action.BangMark) {
        setBangMark(searchWord(packageName), packageName, mark)
        val session = searchCreator ?: return
        if (session.packageName == packageName && (session.addOpen || session.addTarget != null)) {
            searchCreator = session.copy(addOpen = false, addTarget = null)
        }
    }

    private fun searchWord(packageName: String): String {
        searchableApps.firstOrNull { it.app.packageName == packageName || packageName in it.def.packages }
            ?.def?.keywords?.firstOrNull()
            ?.let { return it }
        customBangs.firstOrNull { it.packageName == packageName && it.phrase.isNotBlank() }
            ?.phrase
            ?.let { return it }
        return ""
    }

    fun setBangMark(trigger: String, packageName: String?, mark: com.madlauncher.action.BangMark) {
        val next = bangMarks.toMutableMap()
        val word = trigger.trim().lowercase()
        if (word.isNotBlank()) next[word] = mark
        if (!packageName.isNullOrBlank()) next[com.madlauncher.action.BangMarks.packageKey(packageName)] = mark
        bangMarks = next
        store.bangMarks = next
        refreshBangSearchMarks()
    }

    fun packageForBang(entry: com.madlauncher.action.BangEntry): String? {
        installedAppForBang(entry)?.app?.packageName?.let { return it }
        val def = SearchableApps.catalog.firstOrNull { entry.trigger in it.keywords }
        return def?.packages?.firstOrNull { pkg -> apps.any { it.packageName == pkg } }
    }

    fun searchBangFromMenu() {
        val menu = appMenu ?: return
        val pkg = menu.app.packageName
        if (isSearchDisabled(pkg)) {
            appMenu = null
            showToast(overlayString(R.string.bang_mark_disabled))
            return
        }
        if (usesEmptyBang(pkg)) {
            appMenu = null
            openEmptyBang(pkg, actionQuery)
            return
        }
        val contact = ActionApps.needsContactSearch(pkg, menu.app.label)
        val custom = customBangs.firstOrNull { it.packageName == pkg && !it.isLink && it.phrase.isNotBlank() }
        val linked = bangLinkedApps[pkg]
        val entry = searchEntries.firstOrNull { it.owns(pkg) }
        val fromCatalog = searchableApps.firstOrNull { it.app.packageName == pkg || pkg in it.def.packages }
            ?: SearchableApps.catalog.firstOrNull { pkg in it.packages }?.let { ResolvedSearchApp(it, menu.app) }
        val scope = if (contact) {
            asContactSearchScope(
                entry?.takeIf { it.mode == SearchMode.CONTACT }?.let { searchEntryApp(menu.app, it) }
                    ?: fromCatalog
                    ?: contactCategorySearchApp(menu.app)
                    ?: return,
            )
        } else {
            entry?.let { searchEntryApp(menu.app, it) }
                ?: linked
                ?: custom?.let { customBangSearchApp(menu.app, it) }
                ?: fromCatalog
                ?: return
        }
        appMenu = null
        openActionBox()
        // Contact apps need the results menu (photos). Isolated pill-only hides it.
        isolatedAppSearch = !contact
        actionMenuOpen = contact || appearanceSettings.experimentalHelpWindow
        pickSearchScope(scope)
        if (contact) schedulePeople("")
    }

    private fun asContactSearchScope(scope: ResolvedSearchApp): ResolvedSearchApp {
        if (scope.def.contactSearch) return scope
        return scope.copy(def = scope.def.copy(contactSearch = true, siteSearch = false))
    }

    /** Messaging / calling / contacts categories → people search without a curated bang row. */
    private fun contactCategorySearchApp(app: LaunchableApp): ResolvedSearchApp? {
        if (!ActionApps.needsContactSearch(app.packageName, app.label)) return null
        return ResolvedSearchApp(
            SearchableAppDef(
                appName = app.label,
                displayName = app.label,
                keywords = listOf(app.label.lowercase()).filter { it.isNotBlank() },
                color = 0xFF81A1C1,
                packages = listOf(app.packageName),
                discovered = true,
                contactSearch = true,
                assistedSearch = true,
                siteSearch = false,
                searchUrl = { "" },
            ),
            app,
        )
    }

    /** Long-press menu: arm the agent's ask bang. */
    fun armAiAsk(packageName: String) {
        val agent = com.madlauncher.action.AiAgents.forPackage(packageName) ?: return
        val app = apps.firstOrNull { it.packageName == packageName } ?: run {
            showToast("${agent.label} isn't installed")
            return
        }
        val def = com.madlauncher.action.AiAgents.defs().firstOrNull { packageName in it.packages }
            ?: return
        val resolved = searchableApps.firstOrNull { it.app.packageName == packageName }
            ?: ResolvedSearchApp(def, app, searchComponent = null)
        appMenu = null
        openActionBox()
        actionMenuOpen = false
        isolatedAppSearch = true
        pickSearchScope(resolved)
        aiAskArmed = true
        showToast("Ask !${com.madlauncher.action.AiAgents.trigger(agent)}")
    }

    fun copyAiBangsForDuckDuckGo(packageName: String) {
        val agent = com.madlauncher.action.AiAgents.forPackage(packageName) ?: return
        appMenu = null
        runCatching {
            com.madlauncher.action.DdgNewBang.open(
                getApplication(),
                com.madlauncher.action.DdgNewBang.fromAiAgent(agent),
            )
        }.onFailure { showToast("Couldn't open DuckDuckGo") }
    }

    private fun searchEntryApp(app: LaunchableApp, entry: SearchEntry): ResolvedSearchApp {
        return ResolvedSearchApp(
            SearchableAppDef(
                appName = app.label,
                displayName = app.label,
                keywords = listOf(entry.keyword).filter { it.isNotBlank() },
                color = 0xFF81A1C1,
                packages = listOf(app.packageName) + entry.alternatePackages,
                discovered = true,
                contactSearch = entry.mode == SearchMode.CONTACT,
                assistedSearch = entry.template.isBlank() && entry.mode != SearchMode.CONTACT,
                searchUrl = { query ->
                    if (entry.template.isBlank()) "" else SearchLinkTemplate.apply(entry.template, query)
                },
            ),
            app,
        )
    }

    private fun customBangSearchApp(app: LaunchableApp, bang: CustomBang): ResolvedSearchApp {
        return ResolvedSearchApp(
            SearchableAppDef(
                appName = app.label,
                displayName = app.label,
                keywords = listOf(bang.phrase),
                color = 0xFF81A1C1,
                packages = listOf(app.packageName),
                discovered = true,
                assistedSearch = true,
                searchUrl = { query ->
                    if (bang.searchUrl.isBlank()) "" else CustomBang.applyUrl(bang.searchUrl, query)
                },
            ),
            app,
        )
    }

    private var bangLinkedApps: Map<String, ResolvedSearchApp> = emptyMap()
    private var bangSearchGen = 0

    private fun refreshBangSearchMarks() {
        val gen = ++bangSearchGen
        val snapshotApps = apps
        val snapshotBangs = customBangs
        val snapshotEntries = searchEntries
        val snapshotMarks = bangMarks
        val ctx = getApplication<Application>()
        viewModelScope.launch(Dispatchers.Default) {
            val linked = if (BangCatalog.count == 0) {
                emptyList()
            } else {
                SearchableApps.bangLinks(snapshotApps).apps
            }
            val browsers = SearchableApps.browserSearchApps(
                ctx,
                snapshotApps,
                linked.map { it.app.packageName }.toSet(),
            )
            val customPkgs = snapshotBangs.mapNotNull { bang ->
                bang.packageName.takeIf { it.isNotBlank() && !bang.isLink && bang.phrase.isNotBlank() }
            }
            val entryPkgs = snapshotEntries.flatMap { entry -> listOf(entry.packageName) + entry.alternatePackages }
            val aiPkgs = snapshotApps.map { it.packageName }.filter { com.madlauncher.action.AiAgents.owns(it) }
            val catalogPkgs = snapshotApps.map { it.packageName }.filter { pkg ->
                SearchableApps.catalog.any { def -> pkg in def.packages }
            }
            val contactPkgs = snapshotApps.mapNotNull { app ->
                app.packageName.takeIf { ActionApps.needsContactSearch(it, app.label) }
            }
            val byPkg = (linked + browsers).associateBy { it.app.packageName }
            val disabled = snapshotApps.map { it.packageName }.filter { pkg ->
                snapshotMarks[com.madlauncher.action.BangMarks.packageKey(pkg)] == com.madlauncher.action.BangMark.OFF
            }.toSet()
            val greenPkgs = HashSet<String>()
            val bluePkgs = HashSet<String>()
            for (pkg in byPkg.keys + customPkgs + entryPkgs + aiPkgs + catalogPkgs + contactPkgs) {
                if (pkg in disabled) continue
                val label = snapshotApps.firstOrNull { it.packageName == pkg }?.label.orEmpty()
                val probe = byPkg[pkg]?.def?.searchUrl?.invoke("test").orEmpty()
                val stored = snapshotEntries
                    .filter { it.owns(pkg) && it.status == SearchStatus.OK }
                    .map { it.template }
                val saved = stored.any { it.isNotBlank() } || snapshotEntries.any {
                    it.owns(pkg) && it.status == SearchStatus.OK && it.mode == SearchMode.CONTACT
                } || snapshotBangs.any {
                    it.packageName == pkg && SocialSearch.templateCarriesQuery(it.searchUrl)
                }
                val greenOk = com.madlauncher.action.SearchOffer.greenReady(pkg, label, probe, saved)
                val blueOk = com.madlauncher.action.SearchOffer.blueReady(pkg)
                val preferBlue = blueOk && SocialSearch.usesEmptyBang(pkg, stored)
                when (snapshotMarks[com.madlauncher.action.BangMarks.packageKey(pkg)]) {
                    com.madlauncher.action.BangMark.OFF -> Unit
                    com.madlauncher.action.BangMark.BLUE -> when {
                        blueOk -> bluePkgs.add(pkg)
                        greenOk -> greenPkgs.add(pkg)
                    }
                    com.madlauncher.action.BangMark.GREEN -> when {
                        greenOk -> greenPkgs.add(pkg)
                        blueOk -> bluePkgs.add(pkg)
                    }
                    null -> when {
                        preferBlue -> bluePkgs.add(pkg)
                        greenOk -> greenPkgs.add(pkg)
                        blueOk -> bluePkgs.add(pkg)
                    }
                }
            }
            val marked = greenPkgs
            val empty = bluePkgs
            withContext(Dispatchers.Main) {
                if (gen != bangSearchGen) return@withContext
                bangLinkedApps = byPkg
                com.madlauncher.ui.BangSearchMarks.packages = marked - empty - disabled
                com.madlauncher.ui.BangSearchMarks.emptyPackages = empty
            }
        }
    }

    fun openMenuAppSettings() {
        val pkg = appMenu?.app?.packageName ?: return
        appMenu = null
        runCatching { intents.openAppSettings(pkg) }
    }

    fun setWallpaper(uri: Uri) {
        ownWallpaperApply = true
        viewModelScope.launch(Dispatchers.IO) {
            val ok = WallpaperApplier.applyImage(getApplication(), uri)
            withContext(Dispatchers.Main) {
                if (ok) {
                    wallpaperPath = null
                    store.wallpaperPath = null
                    finishOwnWallpaperApply()
                    showToast("Wallpaper updated")
                } else {
                    ownWallpaperApply = false
                    showToast("Couldn't set wallpaper")
                }
            }
        }
    }

    /**
     * Prefer system crop-and-set; fall back to MAD center-crop apply.
     * @return crop Intent to launch, or null when already applied / failed.
     */
    fun prepareWallpaperUri(uri: Uri): Intent? {
        ownWallpaperApply = true
        return try {
            runCatching {
                app.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val crop = WallpaperApplier.cropAndSetIntent(app, uri)
            if (crop != null) return crop
            setWallpaper(uri)
            null
        } catch (thrown: Throwable) {
            ownWallpaperApply = false
            throw thrown
        }
    }

    fun onSystemWallpaperCropFinished(ok: Boolean) {
        if (ok) {
            wallpaperPath = null
            store.wallpaperPath = null
            finishOwnWallpaperApply()
            showToast("Wallpaper updated")
        } else {
            ownWallpaperApply = false
            showToast("Wallpaper crop cancelled")
        }
    }

    fun openLiveWallpapers() {
        runCatching { intents.openLiveWallpaperChooser() }
            .onFailure { showToast("No live wallpaper picker") }
    }

    fun openWallpaperTarget(intent: Intent) {
        val ctx = getApplication<Application>()
        val launch = Intent(intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(launch) }
            .onFailure { showToast(overlayString(R.string.wallpaper_app_failed)) }
    }

    fun handLiveWallpaperFile(uri: Uri) {
        val ctx = getApplication<Application>()
        val chooser = WallpaperTargets.liveFileChooser(ctx, uri, overlayString(R.string.shortcut_open_with))
        if (chooser == null) {
            showToast(overlayString(R.string.wallpaper_file_unsupported))
            return
        }
        runCatching { ctx.startActivity(chooser) }
            .onFailure { showToast(overlayString(R.string.wallpaper_file_unsupported)) }
    }

    fun setCustomIcon(uri: Uri) {
        val pkg = iconEditTarget ?: appMenu?.app?.packageName ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val out = File(getApplication<MadApp>().filesDir, "icon_${pkg.hashCode()}.png")
            runCatching {
                getApplication<MadApp>().contentResolver.openInputStream(uri)?.use { input ->
                    out.outputStream().use { input.copyTo(it) }
                }
            }
            withContext(Dispatchers.Main) {
                store.setCustomIconPath(pkg, out.absolutePath)
                iconEditTarget = null
                appMenu = null
                homePages = homePages.toList()
                dockSlots = dockSlots.toList()
                dockRow2Slots = dockRow2Slots.toList()
                showToast("Icon updated")
            }
        }
    }

    fun requestIconEdit() {
        iconEditTarget = appMenu?.app?.packageName
    }

    private fun removeHomeItem(id: String) {
        val idx = homePageIndex.coerceIn(0, homePages.lastIndex)
        val page = homePages[idx]
        page.items.firstOrNull { it.id == id }?.let { item ->
            deleteAppWidgetIfNeeded(item)
            if (item.widget == "multi") {
                multiBoardFor(item.id).slots.forEach { slot ->
                    if (slot.kind == "app" && slot.appWidgetId != 0) {
                        runCatching { widgetHost.discardHostView(slot.appWidgetId) }
                        runCatching { widgetHost.deleteAppWidgetId(slot.appWidgetId) }
                    }
                }
                multiBoards = multiBoards - item.id
                store.multiBoards = multiBoards
            }
        }
        replacePage(idx, page.copy(items = page.items.filterNot { it.id == id }))
    }

    private fun replacePage(index: Int, page: HomePage) {
        homePages = homePages.mapIndexed { i, old -> if (i == index) page else old }
        store.homePages = homePages
    }

    private fun cellTaken(page: HomePage, col: Int, row: Int, ignoreId: String? = null, spanX: Int = 1, spanY: Int = 1): Boolean {
        for (x in col until col + spanX) {
            for (y in row until row + spanY) {
                if (page.items.any { it.id != ignoreId && it.occupies(x, y) }) return true
            }
        }
        return false
    }

    private fun firstEmptyCell(page: HomePage, spanX: Int, spanY: Int): Pair<Int, Int>? {
        val cols = homeGridColumns(page)
        val rows = homeGridRows(page)
        for (row in 0..rows - spanY) {
            for (col in 0..cols - spanX) {
                if (!cellTaken(page, col, row, spanX = spanX, spanY = spanY)) return col to row
            }
        }
        return null
    }

    private fun clampPageItemsToGrid(page: HomePage, gridSize: Int): HomePage {
        return page.copy(items = HomeLayout.reflowItemsToGrid(page.items, gridSize))
    }

    private fun recoverOffGridHomeItems() {
        val recovered = HomeLayout.recoverPages(homePages, displayAppearance.homeGridSize)
        if (recovered == homePages) return
        homePages = recovered
        store.homePages = recovered
    }

    private fun rectsOverlap(
        colA: Int,
        rowA: Int,
        spanXA: Float,
        spanYA: Float,
        colB: Int,
        rowB: Int,
        spanXB: Float,
        spanYB: Float,
    ): Boolean {
        return colA < colB + spanXB && colA + spanXA > colB &&
            rowA < rowB + spanYB && rowA + spanYA > rowB
    }

    private fun findSwapPartner(page: HomePage, item: HomeItem, destCol: Int, destRow: Int): HomeItem? {
        val overlapping = page.items.filter { other ->
            other.id != item.id &&
                rectsOverlap(
                    destCol,
                    destRow,
                    item.spanX,
                    item.spanY,
                    other.col,
                    other.row,
                    other.spanX,
                    other.spanY,
                )
        }
        return overlapping.singleOrNull() ?: overlapping.firstOrNull()
    }

    private fun widgetFits(
        page: HomePage,
        col: Int,
        row: Int,
        spanX: Float,
        spanY: Float,
        ignoreId: String,
        grid: Int = gridSizeFor(page),
        alsoIgnore: Set<String> = emptySet(),
    ): Boolean {
        if (col < 0 || row < 0) return false
        val cols = grid
        val rows = homeGridRows(page)
        if (col + spanX > cols + 0.001f) return false
        if (row + spanY > rows + 0.001f) return false
        for (x in 0 until cols) {
            for (y in 0 until rows) {
                val here = x + 1 > col && x < col + spanX && y + 1 > row && y < row + spanY
                if (here && page.items.any { it.id != ignoreId && it.id !in alsoIgnore && it.occupies(x, y) }) {
                    return false
                }
            }
        }
        return true
    }

    private fun migrateBuiltInWidgets() {
        val old = setOf("clock", "date", "weather")
        var changed = false
        val dropBoards = mutableSetOf<String>()
        val migrated = homePages.map { page ->
            val firstOld = page.items.firstOrNull { it.kind == "widget" && it.widget in old }
            val items = page.items.mapNotNull { item ->
                when {
                    item.kind != "widget" -> item
                    item.widget in old -> {
                        changed = true
                        if (item.id == firstOld?.id) item.copy(widget = "glance") else null
                    }
                    // Mad Multi retired — same as MAD Glance on the home.
                    item.widget == "multi" -> {
                        changed = true
                        dropBoards += item.id
                        item.copy(widget = "glance")
                    }
                    else -> item
                }
            }
            page.copy(items = items)
        }
        if (!changed) return
        homePages = migrated
        store.homePages = migrated
        if (dropBoards.isNotEmpty()) {
            multiBoards = multiBoards.filterKeys { it !in dropBoards }
            store.multiBoards = multiBoards
        }
    }

    /** Page 0 ships with a single MAD Glance widget instead of a fixed header block. */
    private fun ensureDefaultGlanceWidget() {
        val page = homePages.getOrNull(0) ?: return
        if (page.kind != HomePageKind.EMPTY || page.items.isNotEmpty()) return
        val grid = gridSizeFor(page)
        val glance = HomeItem(
            id = "glance-default",
            kind = "widget",
            widget = "glance",
            col = 0,
            row = 0,
            spanX = minOf(4f, grid.toFloat()),
            spanY = minOf(2f, grid.toFloat()),
        )
        val pages = homePages.toMutableList()
        pages[0] = page.copy(items = listOf(glance))
        homePages = pages
        store.homePages = pages
    }

    fun installedFor(kind: ActionAppKind, filter: String): List<InstalledActionApp> {
        @Suppress("UNUSED_VARIABLE")
        val observeApps = apps
        val observeCommands = actionBoxCommandsRev
        val list = actionApps.installed(kind, "").toMutableList()
        store.commandExtra(kind.name).forEach { pkg ->
            if (kind == ActionAppKind.Contacts && !ActionApps.isReliableContactInsert(pkg)) return@forEach
            if (kind == ActionAppKind.Messaging && ActionApps.isCallerIdPackage(pkg)) return@forEach
            if (list.none { it.packageName == pkg }) {
                actionApps.resolvePackage(pkg)?.let { list.add(it) }
            }
        }
        if (kind == ActionAppKind.Contacts) {
            list.removeAll { !ActionApps.isReliableContactInsert(it.packageName) }
        } else if (kind == ActionAppKind.Messaging) {
            list.removeAll { ActionApps.isCallerIdPackage(it.packageName) }
        }
        val defaultPkg = DefaultCommandApps.packageFor(getApplication(), kind)
            ?.takeIf { kind != ActionAppKind.Contacts || ActionApps.isReliableContactInsert(it) }
        if (defaultPkg != null && list.none { it.packageName == defaultPkg }) {
            actionApps.resolvePackage(defaultPkg)?.let { list.add(0, it) }
        }
        val preferred = store.commandPreferred(kind.name)
        val hidden = store.commandHidden(kind.name)
        val order = store.commandOrder(kind.name)
        val ranked = DefaultCommandApps.arrange(
            apps = list,
            defaultPackage = defaultPkg,
            preferredPackage = preferred,
            hidden = hidden,
            order = order,
            pinDefault = false,
        )
        @Suppress("UNUSED_VARIABLE")
        val observed = observeCommands
        if (filter.isBlank()) return ranked
        val f = filter.trim()
        return AppFuzzy.rank(f, ranked, limit = 12, cutoff = 54) {
            "${it.name} ${it.packageName}"
        }
    }

    fun matchingSearchable(query: String): List<ResolvedSearchApp> {
        return SearchableApps.matching(query, searchableApps)
            .filter {
                FriendlyApps.canSearch(it.app.packageName) ||
                    com.madlauncher.action.AppSearch.carriesQuery(it.app.packageName) ||
                    com.madlauncher.action.AppSearch.opensEmpty(it.app.packageName) ||
                    usesEmptyBang(it.app.packageName)
            }
    }

    /** Apps for the search box. A name that starts with the query comes first. */
    fun searchApps(query: String): List<LaunchableApp> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return AppFuzzy.rank(q, apps, limit = 8, cutoff = 48) { it.label }
            .sortedWith(
                compareByDescending<LaunchableApp> { it.label.startsWith(q, ignoreCase = true) }
                    .thenByDescending { it.label.contains(q, ignoreCase = true) },
            )
    }

    fun searchWeb(query: String = actionQuery.trim()) {
        val q = query.trim()
        if (q.isEmpty()) return
        runCatching { intents.webSearch(q, appearanceSettings.webSearchEngine) }
        closeActionBox()
    }

    fun placeOpenAppShortcut(app: LaunchableApp) {
        placeHomeShortcut(app.label, app.packageName, "launch-app")
    }

    fun placeUserCommandOnPage(shortcut: UserShortcut) {
        val appLabel = apps.firstOrNull { it.packageName == shortcut.packageName }?.label
            ?: shortcut.packageName
        placeHomeShortcut(shortcut.homeLabel(appLabel), shortcut.packageName, "user-command:${shortcut.id}")
    }

    fun shortcutHomeLabel(item: HomeItem): String {
        if (item.activityName.startsWith("user-command:")) {
            val id = item.activityName.removePrefix("user-command:")
            val shortcut = userShortcuts.firstOrNull { it.id == id }
            if (shortcut != null) {
                val appLabel = apps.firstOrNull { it.packageName == shortcut.packageName }?.label
                    ?: shortcut.packageName
                return shortcut.homeLabel(appLabel)
            }
        }
        return item.title.ifBlank { "Shortcut" }
    }

    var navShortcutEditKind by mutableStateOf<com.madlauncher.data.NavShortcutKind?>(null)
        private set

    var iconMakerOpen by mutableStateOf(false)
    var iconMakerPackage by mutableStateOf<String?>(null)
        private set
    var iconMakerEditId by mutableStateOf<String?>(null)
        private set

    fun assignNavAction(kind: com.madlauncher.data.NavShortcutKind, title: String, activityName: String) {
        navShortcutEditKind = kind
        finishShortcut(title, "", activityName)
    }

    fun editNavShortcut(kind: com.madlauncher.data.NavShortcutKind) {
        openIconMaker()
        navShortcutEditKind = kind
    }

    fun openIconMaker(packageName: String? = null) {
        navShortcutEditKind = null
        iconMakerEditId = null
        iconMakerPackage = packageName?.takeIf { it.isNotBlank() }
        iconMakerOpen = true
        appMenu = null
        startShortcutMaker()
    }

    fun openShortcutEditor(itemId: String) {
        iconMakerEditId = itemId
        iconMakerPackage = null
        iconMakerOpen = true
        appMenu = null
        startShortcutMaker()
    }

    fun hostShortcutMaker() {
        iconMakerOpen = true
    }

    private fun startShortcutMaker() {
        val ctx = getApplication<Application>()
        ctx.startActivity(
            Intent(ctx, com.madlauncher.ShortcutMakerActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
        )
    }

    fun closeIconMaker() {
        iconMakerOpen = false
        iconMakerPackage = null
        iconMakerEditId = null
        navShortcutEditKind = null
    }

    fun homeItem(id: String): HomeItem? = homePages.asSequence().flatMap { it.items.asSequence() }.firstOrNull { it.id == id }

    fun iconMakerApps(combo: UserShortcutCombo): List<InstalledActionApp> {
        val kind = when (combo) {
            UserShortcutCombo.CHAT -> ActionAppKind.Messaging
            UserShortcutCombo.CALL -> ActionAppKind.VoiceCall
            UserShortcutCombo.VIDEO -> ActionAppKind.VideoCall
            UserShortcutCombo.SOCIAL -> ActionAppKind.Social
        }
        return actionApps.installed(kind)
    }

    fun placeWebIcon(name: String, url: String) {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return
        val withScheme = if (trimmed.contains("://")) trimmed else "https://$trimmed"
        val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(withScheme))
        val title = name.trim().ifBlank { withScheme.removePrefix("https://").removePrefix("http://") }
        placeHomeShortcut(title, intent.`package`.orEmpty(), "web", intent.toUri(Intent.URI_INTENT_SCHEME))
        closeIconMaker()
    }

    fun makePersonIcon(packageName: String, combo: UserShortcutCombo, contact: ContactEntry) {
        val phrase = nextShortcutPhrase()
        val error = addUserShortcut(
            phrases = listOf(phrase),
            packageName = packageName,
            kind = UserShortcutKind.COMBO,
            combo = combo,
            contact = UserShortcutContact.from(contact),
        )
        if (error != null) {
            showToast(error)
            return
        }
        val shortcut = userShortcuts.lastOrNull { it.packageName == packageName && it.contact?.id == contact.id }
            ?: userShortcuts.lastOrNull()
        if (shortcut != null) placeUserCommandOnPage(shortcut)
        closeIconMaker()
    }

    fun commApps(): List<InstalledActionApp> {
        return listOf(
            UserShortcutCombo.CHAT,
            UserShortcutCombo.CALL,
            UserShortcutCombo.VIDEO,
            UserShortcutCombo.SOCIAL,
        ).flatMap { iconMakerApps(it) }
            .distinctBy { it.packageName }
            .sortedBy { it.name.lowercase() }
    }

    fun exportedActivities(packageName: String): List<Pair<String, String>> {
        val pm = app.packageManager
        val info = runCatching {
            pm.getPackageInfo(packageName, PackageManager.GET_ACTIVITIES)
        }.getOrNull() ?: return emptyList()
        return info.activities.orEmpty()
            .filter { it.exported }
            .map { act ->
                val label = act.loadLabel(pm).toString().ifBlank { act.name.substringAfterLast('.') }
                label to act.name
            }
            .distinctBy { it.second }
            .sortedBy { it.first.lowercase() }
    }

    fun placeActivityShortcut(packageName: String, className: String, label: String) {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            component = ComponentName(packageName, className)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        finishShortcut(label, packageName, "activity", intent.toUri(Intent.URI_INTENT_SCHEME))
    }

    suspend fun makerContacts(query: String): List<ContactEntry> {
        val phones = contactsRepo.search(query, emails = false, limit = 400)
        val emails = contactsRepo.search(query, emails = true, limit = 200)
        val byId = LinkedHashMap<String, ContactEntry>()
        for (phone in phones) byId[phone.id] = phone
        for (mail in emails) {
            val existing = byId[mail.id]
            byId[mail.id] = if (existing == null) {
                mail
            } else {
                existing.copy(
                    email = mail.email ?: existing.email,
                    phone = existing.phone ?: mail.phone,
                    name = existing.name.ifBlank { mail.name },
                )
            }
        }
        return byId.values.sortedBy { it.name.lowercase() }
    }

    fun contactsReadable(): Boolean = contactsRepo.hasPermission()

    /** Messaging and calling categories only. */
    fun contactOpenApps(contact: ContactEntry): List<Triple<String, String, Intent>> {
        val phone = contact.phone?.trim().orEmpty()
        if (phone.isEmpty()) return emptyList()
        val pm = app.packageManager
        val facts = actionApps.peekPackageFacts()
        val messaging = actionApps.installed(ActionAppKind.Messaging).filter { appInfo ->
            val fact = facts?.get(appInfo.packageName)
            ActionAppKind.Messaging in ActionApps.placedKinds(
                appInfo.name,
                appInfo.packageName,
                fact?.category ?: ApplicationInfo.CATEGORY_UNDEFINED,
                fact?.game == true,
            )
        }
        val calling = (
            actionApps.installed(ActionAppKind.VoiceCall) +
                actionApps.installed(ActionAppKind.VideoCall)
            ).distinctBy { it.packageName }
        val byPkg = LinkedHashMap<String, Triple<String, String, Intent>>()
        fun add(pkg: String, label: String, intent: Intent) {
            if (pkg.isBlank() || byPkg.containsKey(pkg)) return
            val specific = Intent(intent).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (pm.resolveActivity(specific, 0) == null) return
            byPkg[pkg] = Triple(label.ifBlank { pkg }, pkg, specific)
        }
        val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phone)}"))
        calling.forEach { add(it.packageName, it.name, dial) }
        val sms = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(phone)}"))
        messaging.forEach { appInfo ->
            val deep = chatIntent(appInfo.packageName, phone)
            val intent = if (deep != null && pm.resolveActivity(Intent(deep).setPackage(appInfo.packageName), 0) != null) {
                deep
            } else {
                sms
            }
            add(appInfo.packageName, appInfo.name, intent)
        }
        return byPkg.values.sortedBy { it.first.lowercase() }
    }

    private fun chatIntent(packageName: String, phone: String): Intent? {
        val digits = phone.filter { it.isDigit() }
        if (digits.isEmpty()) return null
        val uri = when {
            packageName.startsWith("com.whatsapp") -> Uri.parse("https://wa.me/$digits")
            packageName.startsWith("org.telegram.messenger") -> Uri.parse("https://t.me/+$digits")
            packageName == "org.thoughtcrime.securesms" -> Uri.parse("https://signal.me/#p/+$digits")
            else -> return null
        }
        return Intent(Intent.ACTION_VIEW, uri)
    }

    suspend fun contactById(id: String): ContactEntry? = contactsRepo.byId(id)

    suspend fun contactPhoto(id: String): android.graphics.Bitmap? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val numeric = id.toLongOrNull() ?: return@withContext null
        openContactPhoto(numeric)?.let { scaleShortcutIcon(it) }
    }

    fun makerGroups(query: String): List<ContactGroup> = contactsRepo.groups(query)

    suspend fun groupPhoto(id: String): android.graphics.Bitmap? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val numeric = id.toLongOrNull() ?: return@withContext null
        readGroupPhoto(numeric)?.let { return@withContext scaleShortcutIcon(it) }
        val faces = groupMemberIds(numeric).take(4).mapNotNull { openContactPhoto(it) }
        collage(faces)?.let { scaleShortcutIcon(it) }
    }

    fun placeContactGroup(group: ContactGroup, icon: android.graphics.Bitmap?) {
        val id = group.id.toLongOrNull() ?: return
        val view = groupViewIntent(id)
        finishShortcut(group.title, "", "contact-group:${group.id}", view.toUri(Intent.URI_INTENT_SCHEME), icon)
    }

    /** WhatsApp groups it has published to the launcher, with the group photo. */
    fun makerWhatsAppGroups(query: String): List<WhatsAppGroupShortcut> {
        if (Build.VERSION.SDK_INT < 25) return emptyList()
        val launcherApps = app.getSystemService(android.content.pm.LauncherApps::class.java) ?: return emptyList()
        if (!launcherApps.hasShortcutHostPermission()) return emptyList()
        val needle = query.trim()
        val density = app.resources.displayMetrics.densityDpi
        var flags = android.content.pm.LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
            android.content.pm.LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED or
            android.content.pm.LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
        if (Build.VERSION.SDK_INT >= 30) {
            flags = flags or android.content.pm.LauncherApps.ShortcutQuery.FLAG_MATCH_CACHED
        }
        val pkgs = listOf("com.whatsapp", "com.whatsapp.w4b")
        return pkgs.flatMap { pkg ->
            val lookup = android.content.pm.LauncherApps.ShortcutQuery()
                .setPackage(pkg)
                .setQueryFlags(flags)
            val list = runCatching {
                launcherApps.getShortcuts(lookup, android.os.Process.myUserHandle())
            }.getOrNull().orEmpty()
            list.mapNotNull { info ->
                val jid = info.intents?.firstNotNullOfOrNull { intent ->
                    intent.getStringExtra("jid")?.takeIf { it.endsWith("@g.us") }
                } ?: info.id.takeIf { it.endsWith("@g.us") }
                if (jid == null) return@mapNotNull null
                val title = info.shortLabel?.toString()?.trim().orEmpty()
                    .ifBlank { info.longLabel?.toString()?.trim().orEmpty() }
                if (title.isBlank()) return@mapNotNull null
                if (needle.isNotBlank() && !title.contains(needle, ignoreCase = true)) return@mapNotNull null
                val icon = runCatching { launcherApps.getShortcutIconDrawable(info, density) }.getOrNull()
                    ?.let { drawableToBitmap(it) }
                    ?.let { scaleShortcutIcon(it) }
                WhatsAppGroupShortcut(pkg, info.id, title, icon)
            }
        }.distinctBy { it.shortcutId }.sortedBy { it.title.lowercase() }
    }

    fun placeWhatsAppGroup(group: WhatsAppGroupShortcut) {
        val jid = group.shortcutId.takeIf { it.endsWith("@g.us") } ?: group.shortcutId
        val view = com.madlauncher.action.WhatsAppCallBridge.conversationIntent(group.packageName, jid)
        finishShortcut(
            group.title,
            group.packageName,
            group.shortcutId,
            view.toUri(Intent.URI_INTENT_SCHEME),
            group.icon,
        )
    }

    private fun drawableToBitmap(drawable: android.graphics.drawable.Drawable): android.graphics.Bitmap {
        if (drawable is android.graphics.drawable.BitmapDrawable && drawable.bitmap != null) return drawable.bitmap
        val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: 192
        val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: 192
        val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        drawable.setBounds(0, 0, w, h)
        drawable.draw(canvas)
        return bmp
    }

    private fun openContactPhoto(id: Long): android.graphics.Bitmap? {
        val uri = android.content.ContentUris.withAppendedId(
            android.provider.ContactsContract.Contacts.CONTENT_URI,
            id,
        )
        val stream = android.provider.ContactsContract.Contacts.openContactPhotoInputStream(
            app.contentResolver,
            uri,
            true,
        ) ?: return null
        return stream.use { android.graphics.BitmapFactory.decodeStream(it) }
    }

    /** A photo stored on the group itself, when the contacts provider has one. */
    private fun readGroupPhoto(groupId: Long): android.graphics.Bitmap? {
        val cursor = runCatching {
            app.contentResolver.query(
                android.provider.ContactsContract.Groups.CONTENT_URI,
                null,
                "${android.provider.ContactsContract.Groups._ID}=?",
                arrayOf(groupId.toString()),
                null,
            )
        }.getOrNull() ?: return null
        cursor.use { rows ->
            if (!rows.moveToFirst()) return null
            for (column in 0 until rows.columnCount) {
                if (rows.isNull(column)) continue
                val name = rows.getColumnName(column).lowercase()
                if (!name.contains("photo") && !name.contains("avatar") && name != "icon") continue
                val type = rows.getType(column)
                if (type == android.database.Cursor.FIELD_TYPE_BLOB) {
                    val bytes = rows.getBlob(column) ?: continue
                    android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let { return it }
                }
                if (type == android.database.Cursor.FIELD_TYPE_STRING) {
                    val value = rows.getString(column).orEmpty()
                    if (!value.startsWith("content:") && !value.startsWith("file:")) continue
                    val decoded = runCatching {
                        app.contentResolver.openInputStream(Uri.parse(value))?.use {
                            android.graphics.BitmapFactory.decodeStream(it)
                        }
                    }.getOrNull()
                    if (decoded != null) return decoded
                }
            }
        }
        val photoUri = android.net.Uri.withAppendedPath(
            android.content.ContentUris.withAppendedId(android.provider.ContactsContract.Groups.CONTENT_URI, groupId),
            android.provider.ContactsContract.Contacts.Photo.CONTENT_DIRECTORY,
        )
        return runCatching {
            app.contentResolver.openInputStream(photoUri)?.use { android.graphics.BitmapFactory.decodeStream(it) }
        }.getOrNull()
    }

    private fun groupMemberIds(groupId: Long): List<Long> {
        val cursor = runCatching {
            app.contentResolver.query(
                android.provider.ContactsContract.Data.CONTENT_URI,
                arrayOf(android.provider.ContactsContract.Data.CONTACT_ID),
                "${android.provider.ContactsContract.Data.MIMETYPE}=? AND ${android.provider.ContactsContract.CommonDataKinds.GroupMembership.GROUP_ROW_ID}=?",
                arrayOf(
                    android.provider.ContactsContract.CommonDataKinds.GroupMembership.CONTENT_ITEM_TYPE,
                    groupId.toString(),
                ),
                null,
            )
        }.getOrNull() ?: return emptyList()
        val ids = LinkedHashSet<Long>()
        cursor.use {
            val index = it.getColumnIndex(android.provider.ContactsContract.Data.CONTACT_ID)
            if (index < 0) return emptyList()
            while (it.moveToNext()) {
                val id = it.getLong(index)
                if (id > 0) ids += id
            }
        }
        return ids.toList()
    }

    private fun collage(faces: List<android.graphics.Bitmap>): android.graphics.Bitmap? {
        val shots = faces.filter { it.width > 1 && it.height > 1 }.take(4)
        if (shots.isEmpty()) return null
        if (shots.size == 1) return shots[0]
        val size = 192
        val out = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(out)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG)
        if (shots.size == 2) {
            canvas.drawBitmap(shots[0], null, android.graphics.Rect(0, 0, size / 2, size), paint)
            canvas.drawBitmap(shots[1], null, android.graphics.Rect(size / 2, 0, size, size), paint)
        } else {
            val half = size / 2
            shots.forEachIndexed { index, face ->
                val col = index % 2
                val row = index / 2
                canvas.drawBitmap(
                    face,
                    null,
                    android.graphics.Rect(col * half, row * half, (col + 1) * half, (row + 1) * half),
                    paint,
                )
            }
        }
        return out
    }

    private fun groupViewIntent(id: Long): Intent {
        val candidates = listOf(
            Intent(
                Intent.ACTION_VIEW,
                android.content.ContentUris.withAppendedId(android.provider.ContactsContract.Groups.CONTENT_URI, id),
            ),
            Intent(Intent.ACTION_VIEW, Uri.parse("content://com.android.contacts/groups/$id")),
        )
        val resolved = candidates.firstOrNull {
            runCatching { app.packageManager.resolveActivity(it, 0) }.getOrNull() != null
        }
        return (resolved ?: candidates.first()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun decodeShortcutImage(uri: Uri): android.graphics.Bitmap? {
        val source = app.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it) }
            ?: return null
        return scaleShortcutIcon(source)
    }

    suspend fun websiteIcon(url: String): android.graphics.Bitmap? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val host = Uri.parse(url).host?.removePrefix("www.").orEmpty()
        if (host.isBlank()) return@withContext null
        val sources = listOf(
            "https://$host/apple-touch-icon.png",
            "https://$host/favicon.ico",
            "https://www.$host/favicon.ico",
        )
        for (src in sources) {
            val bmp = runCatching {
                val conn = java.net.URL(src).openConnection() as java.net.HttpURLConnection
                conn.connectTimeout = 4000
                conn.readTimeout = 4000
                conn.instanceFollowRedirects = true
                conn.setRequestProperty("User-Agent", "Mozilla/5.0")
                conn.inputStream.use { android.graphics.BitmapFactory.decodeStream(it) }
            }.getOrNull()
            if (bmp != null && bmp.width > 1 && bmp.height > 1) return@withContext scaleShortcutIcon(bmp)
        }
        null
    }

    fun browserApps(url: String): List<Triple<String, String, Intent>> {
        val target = normalizeWebUrl(url)
        if (target.isBlank()) return emptyList()
        val pm = app.packageManager
        val probe = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }
        return pm.queryIntentActivities(probe, PackageManager.MATCH_ALL)
            .map { it.activityInfo }
            .distinctBy { it.packageName }
            .filter { info ->
                val check = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.org")).apply {
                    addCategory(Intent.CATEGORY_BROWSABLE)
                    setPackage(info.packageName)
                }
                pm.queryIntentActivities(check, PackageManager.MATCH_ALL).isNotEmpty()
            }
            .map { info ->
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(target)).apply {
                    setPackage(info.packageName)
                    addCategory(Intent.CATEGORY_BROWSABLE)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val label = info.applicationInfo.loadLabel(pm).toString().ifBlank { info.packageName }
                Triple(label, info.packageName, intent)
            }
            .sortedBy { it.first.lowercase() }
    }

    fun makerMadeShortcuts(): List<HomeItem> {
        val exact = setOf("web", "file", "intent", "activity", "launch-app")
        val prefixes = listOf(
            "split:", "user-command:", "contact-", "contact-group:", "mad-settings:", "mad-tool:", "mad-action:", "mad-bang:", "float-",
        )
        return homePages.flatMap { it.items }.filter { item ->
            item.isFolder || (item.isShortcut && (item.activityName in exact || prefixes.any { p -> item.activityName.startsWith(p) }))
        }
    }

    fun beginShortcutEdit(itemId: String) {
        iconMakerEditId = itemId
        iconMakerPackage = null
        iconMakerOpen = true
    }

    fun clearShortcutEdit() {
        iconMakerEditId = null
    }

    fun normalizeWebUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.contains("://")) trimmed else "https://$trimmed"
    }

    fun placeWebShortcut(url: String, packageName: String, intent: Intent, icon: android.graphics.Bitmap?) {
        val target = normalizeWebUrl(url)
        if (target.isBlank()) return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        viewModelScope.launch {
            val art = icon ?: websiteIcon(target)
            val host = Uri.parse(target).host?.removePrefix("www.").orEmpty().ifBlank { target }
            finishShortcut(host, packageName, "web", intent.toUri(Intent.URI_INTENT_SCHEME), art)
        }
    }

    fun placeContactOpen(
        contact: ContactEntry,
        appLabel: String,
        packageName: String,
        intent: Intent,
        icon: android.graphics.Bitmap? = null,
    ) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val who = contact.name.trim().ifBlank { appLabel }
        val title = if (appLabel.isBlank() || appLabel.equals(who, ignoreCase = true)) who else "$appLabel to $who"
        val key = contact.id.takeIf { it.isNotBlank() }?.let { "contact-open:$it" } ?: "contact-open"
        finishShortcut(title, packageName, key, intent.toUri(Intent.URI_INTENT_SCHEME), icon)
    }

    private fun scaleShortcutIcon(source: android.graphics.Bitmap): android.graphics.Bitmap {
        val max = 192
        val largest = maxOf(source.width, source.height)
        if (largest <= max) return source
        val scale = max.toFloat() / largest
        return android.graphics.Bitmap.createScaledBitmap(
            source,
            (source.width * scale).toInt().coerceAtLeast(1),
            (source.height * scale).toInt().coerceAtLeast(1),
            true,
        )
    }

    fun placeContactAction(contact: ContactEntry, action: String) {
        val intent = when (action) {
            "call" -> contact.phone?.let { Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(it)}")) }
            "sms" -> contact.phone?.let { Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(it)}")) }
            "email" -> contact.email?.let { Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Uri.encode(it)}")) }
            else -> null
        } ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        finishShortcut(contact.name, "", "contact-$action", intent.toUri(Intent.URI_INTENT_SCHEME))
    }

    fun bindContactApp(contact: ContactEntry, packageName: String, combo: UserShortcutCombo) {
        val phrase = nextShortcutPhrase()
        val error = addUserShortcut(
            phrases = listOf(phrase),
            packageName = packageName,
            kind = UserShortcutKind.COMBO,
            combo = combo,
            contact = UserShortcutContact.from(contact),
        )
        if (error != null) {
            showToast(error)
            return
        }
        val shortcut = userShortcuts.lastOrNull { it.packageName == packageName && it.contact?.id == contact.id }
            ?: userShortcuts.lastOrNull()
            ?: return
        val appLabel = apps.firstOrNull { it.packageName == packageName }?.label ?: packageName
        finishShortcut(shortcut.homeLabel(appLabel), packageName, "user-command:${shortcut.id}")
    }

    fun placeIntentShortcut(title: String, intent: Intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val name = title.trim().ifBlank { intent.action?.substringAfterLast('.').orEmpty() }.ifBlank { "Shortcut" }
        finishShortcut(name, intent.`package`.orEmpty(), "intent", intent.toUri(Intent.URI_INTENT_SCHEME))
    }

    fun placeNamedShortcut(title: String, packageName: String, activityName: String, intentUri: String = "") {
        finishShortcut(title, packageName, activityName, intentUri)
    }

    fun appShortcutRows(packageName: String): List<Pair<String, String>> {
        if (Build.VERSION.SDK_INT < 25) return emptyList()
        val launcherApps = app.getSystemService(android.content.pm.LauncherApps::class.java) ?: return emptyList()
        val query = android.content.pm.LauncherApps.ShortcutQuery().apply {
            setPackage(packageName)
            setQueryFlags(
                android.content.pm.LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                    android.content.pm.LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                    android.content.pm.LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED,
            )
        }
        val list = runCatching {
            launcherApps.getShortcuts(query, android.os.Process.myUserHandle())
        }.getOrNull().orEmpty()
        return list.map { shortcut ->
            (shortcut.shortLabel?.toString() ?: shortcut.id) to shortcut.id
        }
    }

    fun placeLauncherShortcut(packageName: String, shortcutId: String, label: String) {
        finishShortcut(label, packageName, shortcutId)
    }

    fun placeSplitShortcut(first: LaunchableApp, second: LaunchableApp) {
        finishShortcut(
            "${first.label} | ${second.label}",
            first.packageName,
            "split:${first.packageName}|${second.packageName}",
        )
    }

    fun placeFileShortcut(uri: Uri, name: String) {
        runCatching {
            app.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val intent = Intent(Intent.ACTION_VIEW).setData(uri).addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
        val title = name.ifBlank { fileDisplayName(uri) }.ifBlank { "File" }
        viewModelScope.launch {
            val icon = withContext(Dispatchers.IO) { runCatching { imageShortcutIcon(uri) }.getOrNull() }
            finishShortcut(title, "", "file", intent.toUri(Intent.URI_INTENT_SCHEME), icon)
        }
    }

    /** Fills in a picture for an image file shortcut that was saved before thumbnails. */
    fun cacheFileShortcutIcon(id: String) {
        if (!fileIconTried.add(id)) return
        val item = homeItem(id) ?: return
        if (item.activityName != "file" || item.iconPath.isNotBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val uri = runCatching {
                Intent.parseUri(item.intentUri, Intent.URI_INTENT_SCHEME).data
            }.getOrNull() ?: return@launch
            val icon = runCatching { imageShortcutIcon(uri) }.getOrNull() ?: return@launch
            val path = com.madlauncher.pin.PinShortcutHelper.saveIcon(app, item.id, icon)
            withContext(Dispatchers.Main) {
                val current = homeItem(id) ?: return@withContext
                if (current.iconPath.isNotBlank()) return@withContext
                homePages = homePages.map { page ->
                    page.copy(items = page.items.map { if (it.id == id) it.copy(iconPath = path) else it })
                }
                store.homePages = homePages
            }
        }
    }

    private val fileIconTried = HashSet<String>()

    private fun fileDisplayName(uri: Uri): String {
        return runCatching {
            app.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        }.getOrNull().orEmpty()
    }

    private fun imageShortcutIcon(uri: Uri): android.graphics.Bitmap? {
        if (!isImageFile(uri)) return null
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        app.contentResolver.openInputStream(uri)?.use {
            android.graphics.BitmapFactory.decodeStream(it, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        val largest = maxOf(bounds.outWidth, bounds.outHeight)
        while (largest / sample > 384) sample *= 2
        val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = app.contentResolver.openInputStream(uri)?.use {
            android.graphics.BitmapFactory.decodeStream(it, null, opts)
        } ?: return null
        return scaleShortcutIcon(decoded)
    }

    private fun isImageFile(uri: Uri): Boolean {
        val type = app.contentResolver.getType(uri)?.lowercase().orEmpty()
        if (type.startsWith("image/")) return true
        val ext = fileDisplayName(uri).substringAfterLast('.', "").lowercase()
        return ext in setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "heif", "bmp")
    }

    fun placeShortcutFolder(title: String, picked: List<LaunchableApp>) {
        if (picked.size < 2) {
            showToast(overlayString(R.string.shortcut_folder_need_two))
            return
        }
        if (navShortcutEditKind != null) {
            finishShortcut(
                title.trim().ifBlank { "Folder" },
                "",
                "mad-folder",
                picked.distinctBy { it.packageName }.joinToString("|") { it.packageName },
            )
            return
        }
        val edit = iconMakerEditId?.let { homeItem(it) }
        if (edit?.isFolder == true) {
            val next = edit.copy(
                title = title.trim().ifBlank { edit.title.ifBlank { "Folder" } },
                folderApps = picked.distinctBy { it.packageName }.map { FolderApp.from(it) },
            )
            homePages = homePages.map { page -> page.copy(items = page.items.map { if (it.id == edit.id) next else it }) }
            store.homePages = homePages
            showToast(overlayString(R.string.shortcut_updated))
            closeIconMaker()
            return
        }
        val page = homePages.getOrNull(homePageIndex) ?: return
        if (page.kind != HomePageKind.EMPTY) {
            showToast(overlayString(R.string.shortcut_need_empty_page))
            return
        }
        val cell = firstEmptyCell(page, 1, 1)
        if (cell == null) {
            showToast(overlayString(R.string.shortcut_page_full))
            return
        }
        val folder = HomeItem(
            id = "f${System.currentTimeMillis()}",
            kind = "folder",
            title = title.trim().ifBlank { "Folder" },
            col = cell.first,
            row = cell.second,
            folderApps = picked.distinctBy { it.packageName }.map { FolderApp.from(it) },
        )
        replacePage(homePageIndex, page.copy(items = page.items + folder))
        homeEditMode = false
        showToast(overlayString(R.string.shortcut_added))
        closeIconMaker()
    }

    fun previewSplit(first: LaunchableApp, second: LaunchableApp) {
        launchSplitApps(first.packageName, second.packageName)
    }

    private fun launchSplitApps(first: String, second: String) {
        val pm = app.packageManager
        if (pm.getLaunchIntentForPackage(first) == null || pm.getLaunchIntentForPackage(second) == null) {
            showToast(overlayString(R.string.shortcut_missing))
            return
        }
        appDrawerOpen = false
        app.startActivity(
            Intent(app, com.madlauncher.SplitScreenActivity::class.java)
                .putExtra(com.madlauncher.SplitScreenActivity.EXTRA_FIRST, first)
                .putExtra(com.madlauncher.SplitScreenActivity.EXTRA_SECOND, second)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    private fun nextShortcutPhrase(): String {
        val used = userShortcuts.flatMap { it.phrases }.map { it.lowercase() }.toSet()
        for (n in 1..99) {
            if (n.toString() !in used) return n.toString()
        }
        return "p${System.currentTimeMillis() % 10000}"
    }

    private fun finishShortcut(
        title: String,
        packageName: String,
        activityName: String,
        intentUri: String = "",
        icon: android.graphics.Bitmap? = null,
    ) {
        val navKind = navShortcutEditKind
        if (navKind != null) {
            val slots = appearanceSettings.navShortcutSlots.map { slot ->
                if (slot.kind == navKind) {
                    slot.copy(
                        action = activityName,
                        title = title,
                        packageName = packageName,
                        intentUri = intentUri,
                    )
                } else {
                    slot
                }
            }
            applyAppearance(appearanceSettings.copy(navShortcutSlots = slots))
            appearanceDraft = appearanceSettings
            com.madlauncher.NavShortcutBridge.requestLayout()
            showToast(overlayString(R.string.shortcut_updated))
            closeIconMaker()
            return
        }
        val existing = iconMakerEditId?.let { homeItem(it) }
        if (existing != null && existing.isShortcut) {
            val path = icon?.let { com.madlauncher.pin.PinShortcutHelper.saveIcon(app, existing.id, it) } ?: existing.iconPath
            val next = existing.copy(
                title = title.ifBlank { existing.title },
                packageName = packageName,
                activityName = activityName,
                intentUri = intentUri,
                iconPath = path,
            )
            homePages = homePages.map { page -> page.copy(items = page.items.map { if (it.id == existing.id) next else it }) }
            store.homePages = homePages
            showToast(overlayString(R.string.shortcut_updated))
            closeIconMaker()
            return
        }
        val id = "sc${System.currentTimeMillis()}"
        val path = icon?.let { com.madlauncher.pin.PinShortcutHelper.saveIcon(app, id, it) }.orEmpty()
        if (placeHomeShortcut(title, packageName, activityName, intentUri, id, path)) closeIconMaker()
    }

    private fun launchMadeShortcut(item: HomeItem): Boolean {
        val name = item.activityName
        when {
            name.startsWith("mad-settings:") -> {
                val route = com.madlauncher.ui.settings.SettingsRoute.entries
                    .firstOrNull { it.name == name.removePrefix("mad-settings:") }
                    ?: com.madlauncher.ui.settings.SettingsRoute.HUB
                openSettingsRoute(route)
            }
            name.startsWith("mad-tool:") -> {
                closeActionBox()
                com.madlauncher.tool.ToolApps.launch(app, name.removePrefix("mad-tool:"))
            }
            name == "mad-shade:notifications" || name == "mad-gesture:NOTIFICATIONS" -> openStockShade("notifications")
            name == "mad-shade:quicksettings" || name == "mad-gesture:QUICK_SETTINGS" -> openStockShade("quicksettings")
            name.startsWith("mad-gesture:") -> {
                val id = runCatching { com.madlauncher.data.GestureActionId.valueOf(name.removePrefix("mad-gesture:")) }.getOrNull()
                if (id != null) runGestureAction(id)
            }
            name.startsWith("mad-folder") -> openNavFolder(item.title, item.intentUri)
            name.startsWith("mad-action:timer") -> launchTimer(name.removePrefix("mad-action:timer:").toIntOrNull() ?: 0)
            name.startsWith("mad-action:alarm") -> {
                val parts = name.removePrefix("mad-action:alarm:").split(":")
                launchAlarm(parts.getOrNull(0)?.toIntOrNull(), parts.getOrNull(1)?.toIntOrNull())
            }
            name == "mad-action:power" -> openPowerMenu()
            name.startsWith("mad-bang:") -> runBangShortcut(name.removePrefix("mad-bang:"), item.intentUri)
            name == "float-app" -> startFloating(app.packageManager.getLaunchIntentForPackage(item.packageName))
            name == "float-web" -> {
                val intent = runCatching { Intent.parseUri(item.intentUri, Intent.URI_INTENT_SCHEME) }.getOrNull()
                startFloating(intent)
            }
            else -> return false
        }
        return true
    }

    private fun launchTimer(seconds: Int) {
        val intent = Intent(android.provider.AlarmClock.ACTION_SET_TIMER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (seconds > 0) {
            intent.putExtra(android.provider.AlarmClock.EXTRA_LENGTH, seconds)
            intent.putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, true)
        }
        runCatching { app.startActivity(intent) }.onFailure { showToast(overlayString(R.string.shortcut_missing)) }
    }

    private fun launchAlarm(hour: Int?, minute: Int?) {
        val intent = Intent(android.provider.AlarmClock.ACTION_SET_ALARM).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (hour != null && minute != null) {
            intent.putExtra(android.provider.AlarmClock.EXTRA_HOUR, hour)
            intent.putExtra(android.provider.AlarmClock.EXTRA_MINUTES, minute)
        }
        runCatching { app.startActivity(intent) }.onFailure { showToast(overlayString(R.string.shortcut_missing)) }
    }

    private fun openPowerMenu() {
        val service = com.madlauncher.a11y.MadAccessibilityService.instance
        val opened = service?.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_POWER_DIALOG) == true
        if (!opened) showToast(overlayString(R.string.shortcut_power_needs_access))
    }

    private fun runBangShortcut(word: String, query: String) {
        val phrase = word.removePrefix("!").trim()
        val custom = customBangs.firstOrNull { it.phrase.equals(phrase, ignoreCase = true) }
        if (custom != null && custom.searchUrl.isNotBlank()) {
            val url = CustomBang.applyUrl(custom.searchUrl, query)
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { app.startActivity(intent) }.onFailure { showToast(overlayString(R.string.shortcut_missing)) }
            return
        }
        if (custom != null && custom.packageName.isNotBlank()) {
            if (query.isBlank()) {
                runCatching { intents.launchPackage(custom.packageName) }
            } else {
                intents.searchInApp(custom.packageName, query, emptyList(), assisted = true)
            }
            return
        }
        val entry = BangCatalog.exact(phrase)
        if (entry != null && query.isNotBlank()) {
            runCatalogBang(entry, query)
            return
        }
        openActionBox()
        onQueryChange(if (query.isBlank()) "!$phrase" else "!$phrase $query")
    }

    private fun startFloating(intent: Intent?) {
        if (intent == null) {
            showToast(overlayString(R.string.shortcut_missing))
            return
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
        val options = android.app.ActivityOptions.makeBasic()
        runCatching {
            val method = android.app.ActivityOptions::class.java.getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType)
            method.invoke(options, 5)
        }
        appDrawerOpen = false
        runCatching { app.startActivity(intent, options.toBundle()) }
            .onFailure { showToast(overlayString(R.string.shortcut_float_failed)) }
    }

    private fun placeHomeShortcut(
        title: String,
        packageName: String,
        activityName: String,
        intentUri: String = "",
        id: String = "sc${System.currentTimeMillis()}",
        iconPath: String = "",
    ): Boolean {
        val page = homePages.getOrNull(homePageIndex) ?: return false
        if (page.kind != HomePageKind.EMPTY) {
            showToast(overlayString(R.string.shortcut_need_empty_page))
            return false
        }
        val cell = firstEmptyCell(page, 1, 1)
        if (cell == null) {
            showToast(overlayString(R.string.shortcut_page_full))
            return false
        }
        val item = HomeItem(
            id = id,
            kind = "shortcut",
            packageName = packageName,
            activityName = activityName,
            title = title,
            col = cell.first,
            row = cell.second,
            intentUri = intentUri,
            iconPath = iconPath,
        )
        replacePage(homePageIndex, page.copy(items = page.items + item))
        homeEditMode = false
        appMenu = null
        showToast(overlayString(R.string.shortcut_added))
        return true
    }

    private fun runPlacedUserCommand(id: String) {
        val shortcut = userShortcuts.firstOrNull { it.id == id }
        if (shortcut == null) {
            showToast(overlayString(R.string.shortcut_missing))
            return
        }
        val contact = shortcut.contact
        if (shortcut.isCombo && shortcut.combo != null && contact != null && contact.isPresent) {
            runQuickCombo(
                ActionCommand.QuickCombo(
                    combo = shortcut.combo,
                    packageName = shortcut.packageName,
                    contactId = contact.id,
                    contactName = contact.name,
                    contactPhone = contact.phone,
                    contactEmail = contact.email,
                ),
            )
            return
        }
        runUserShortcut(shortcut.packageName, "")
    }

    fun matchingLaunchApps(query: String): List<LaunchableApp> {
        val q = query.trim()
        if (q.length < 2 || CommandDetector.isSymbolFilter(q) || q.startsWith("!")) return emptyList()
        return AppFuzzy.rank(q, apps, limit = 8, cutoff = 56) { app ->
            "${app.label} ${app.packageName}"
        }
    }

    fun autocompleteFor(query: String): String? {
        if (composeKind == ActionAppKind.Translator || command is ActionCommand.Translate) {
            return null
        }
        CommandAliases.autocomplete(query)?.let { return it }
        return SearchableApps.autocomplete(query, searchableApps, apps)
    }

    fun parsedTranslate(query: String): ParsedTranslate {
        if (composeKind == ActionAppKind.Translator) {
            val typed = TranslateCommandParser.parse(query)
            val text = if (typed.fromCode != null || typed.toCode != null) typed.text else query.trim()
            val from = translateFromCode ?: typed.fromCode
            val to = translateToCode ?: typed.toCode
            val slot = when {
                typed.activeSlot != null -> typed.activeSlot
                to == null -> TranslateLangSlot.To
                else -> null
            }
            return ParsedTranslate(
                fromCode = from,
                toCode = to,
                text = text,
                activeSlot = slot ?: TranslateLangSlot.To,
                partialLang = typed.partialLang,
            )
        }
        return TranslateCommandParser.parse(CommandAliases.translateTail(query))
    }

    fun translateLanguageSuggestions(query: String): List<TranslatorLanguage> {
        val parsed = parsedTranslate(query)
        return TranslatorLanguages.suggest(parsed.partialLang)
    }

    fun applyTranslateLanguage(lang: TranslatorLanguage) {
        val parsed = parsedTranslate(actionQuery)
        val slot = parsed.activeSlot ?: TranslateLangSlot.To
        composeKind = ActionAppKind.Translator
        if (slot == TranslateLangSlot.From) {
            translateFromCode = lang.code
        } else {
            translateToCode = lang.code
        }
        val text = parsed.text.ifBlank {
            CommandAliases.translateTail(actionQuery).ifBlank { actionQuery }.trim()
        }
        actionQuery = text
    }

    fun pickTranslatorApp(app: InstalledActionApp, tail: String) {
        val source = tail.ifBlank { actionQuery }
        val parsed = parsedTranslate(source)
        val text = parsed.text.ifBlank { source.trim() }
        if (text.isBlank()) {
            showToast("Type text to translate first")
            return
        }
        runCatching {
            intents.openTranslator(app, text, parsed.fromCode, parsed.toCode)
        }.onFailure { showToast("Couldn't open ${app.name}") }
        showToast("Translate in ${app.name}")
        closeActionBox()
    }

    fun pickSearchScope(app: ResolvedSearchApp) {
        if (isSearchDisabled(app.app.packageName)) {
            showToast(overlayString(R.string.bang_mark_disabled))
            closeActionBox()
            return
        }
        if (usesEmptyBang(app.app.packageName)) {
            openEmptyBang(app.app.packageName, actionQuery)
            return
        }
        searchScope = app
        aiAskArmed = false
        bangScope = null
        revealedFamily = null
        searchPick = null
        composeApp = null
        composeKind = null
        composeContact = null
        actionQuery = ""
        if (app.def.contactSearch || ActionApps.needsContactSearch(app.app.packageName, app.app.label)) {
            refreshChats()
            schedulePeople("")
        }
    }

    /** One-shot: learn chat names from notifications so WhatsApp groups show in people search. */
    private fun ensureChatPeopleSearch() {
        if (store.chatPeopleSearchV1) return
        store.chatPeopleSearchV1 = true
        store.chatFromNotifications = true
        chatFromNotifications = true
    }

    /** Pin the app and open its language list. Enter still searches the base language. */
    fun revealAppFamily(app: ResolvedSearchApp) {
        pickSearchScope(app)
        val seed = app.def.keywords.mapNotNull { BangCatalog.exact(it) }.maxByOrNull { it.rank }
        val parent = seed?.let { BangList.familyParent(it) }
        if (parent != null && BangList.subBangs(parent).isNotEmpty()) revealedFamily = parent
    }

    fun pickBangScope(entry: BangEntry) {
        val parent = BangList.familyParent(entry)
        bangScope = if (parent != null && !BangList.isLanguageEdition(entry)) parent else entry
        searchScope = null
        revealedFamily = parent?.takeIf { BangList.subBangs(it).isNotEmpty() }
        composeApp = null
        composeKind = null
        composeContact = null
    }

    /** A language row. An app handoff keeps the app and points its search at that language. */
    fun pickLanguage(entry: BangEntry) {
        val scope = searchScope
        if (scope != null) {
            searchScope = scope.copy(
                def = scope.def.copy(searchUrl = { query -> BangCatalog.apply(entry, query) }),
            )
            revealedFamily = BangList.familyParent(entry)
            return
        }
        pickBangScope(entry)
    }

    fun clearSearchTarget() {
        searchScope = null
        aiAskArmed = false
        bangScope = null
        revealedFamily = null
        searchPick = null
    }

    /** Pin a language. An installed app for that site searches in the app; otherwise the bang. */
    fun pinSearchLanguage(entry: BangEntry) {
        val parent = BangList.familyParent(entry) ?: entry
        val app = SearchableApps.bangLinks(apps).apps.firstOrNull { resolved ->
            resolved.def.keywords.any { kw ->
                val known = BangCatalog.exact(kw) ?: return@any false
                (BangList.familyParent(known)?.trigger ?: known.trigger) == parent.trigger
            }
        }
        searchPick = entry
        revealedFamily = null
        composeApp = null
        composeKind = null
        composeContact = null
        actionQuery = ""
        if (app != null) {
            searchScope = app.copy(
                def = app.def.copy(searchUrl = { query -> BangCatalog.apply(entry, query) }),
            )
            bangScope = null
        } else {
            bangScope = entry
            searchScope = null
        }
    }

    /** Pin a bang that is not a language choice. */
    fun pinBang(entry: BangEntry) {
        searchPick = entry
        bangScope = entry
        searchScope = null
        revealedFamily = null
        composeApp = null
        composeKind = null
        composeContact = null
        actionQuery = ""
    }

    private fun beginComposeAddon(kind: ActionAppKind) {
        composeContact = null
        contactLookupActive = false
        calcMode = false
        stickyCompose = false
        spaceAddon = null
        spaceShortcutId = null
        pendingUserShortcutPkg = null
        searchScope = null
        bangScope = null
        actionQuery = ""
        recipientQuery = ""
        callContactQuery = ""
        if (kind == ActionAppKind.Translator) {
            translateFromCode = null
            translateToCode = null
        }
        val apps = if (kind == ActionAppKind.Messaging || kind == ActionAppKind.Email) {
            installedForAt("")
        } else {
            installedFor(kind, "")
        }
        val app = apps.firstOrNull()
        if (app == null) {
            composeKind = kind
            composeApp = null
            if (kind == ActionAppKind.VoiceCall || kind == ActionAppKind.VideoCall ||
                kind == ActionAppKind.Messaging || kind == ActionAppKind.Email
            ) {
                refreshContacts()
            }
            showToast("No apps for that command")
            return
        }
        commitListFirstApp(kind, app)
    }

    /** Word+Space: bind the first app in that command’s edited list. */
    private fun commitListFirstApp(kind: ActionAppKind, app: InstalledActionApp) {
        when (kind) {
            ActionAppKind.Messaging, ActionAppKind.Email -> pickAtApp(app)
            ActionAppKind.Social -> {
                val poster = postApps("").firstOrNull()
                if (poster == null) {
                    showToast("No apps for that command")
                    return
                }
                pickApp(ActionAppKind.Social, poster)
            }
            ActionAppKind.VoiceCall -> pickCallApp(ActionAppKind.VoiceCall, app, "")
            ActionAppKind.VideoCall -> pickCallApp(ActionAppKind.VideoCall, app, "")
            ActionAppKind.Ai, ActionAppKind.Nav, ActionAppKind.Notes,
            ActionAppKind.Translator, ActionAppKind.Contacts,
            -> {
                composeKind = kind
                composeApp = app
                composeContact = null
            }
            ActionAppKind.Game -> launchActionApp(app)
        }
    }

    fun beginCommonAddon(shortcut: CommonAppShortcut, payload: String = "") {
        stickyCompose = false
        spaceShortcutId = shortcut.id
        spaceAddon = shortcut.addon
        when (shortcut.addon) {
            SpaceAddon.CALC -> {
                calcMode = true
                actionQuery = payload
                instantAnswer = null
            }
            SpaceAddon.SEARCH -> {
                val app = resolveCommonApp(shortcut)
                if (app == null) {
                    spaceAddon = null
                    spaceShortcutId = null
                    showToast("${shortcut.label} isn't installed")
                    actionQuery = ""
                    return
                }
                if (!FriendlyApps.canSearch(app.packageName)) {
                    launchApp(app)
                    closeActionBox()
                    return
                }
                pickSearchScope(resolvedSearchFor(shortcut, app))
                if (payload.isNotBlank()) actionQuery = payload
            }
            SpaceAddon.NAV -> {
                val navApp = resolveCommonApp(shortcut)
                if (navApp != null && !FriendlyApps.canSearch(navApp.packageName)) {
                    launchApp(navApp)
                    closeActionBox()
                    return
                }
                if (payload.isBlank()) {
                    beginInAppSearch(shortcut, placeSearch = true)
                    return
                }
                val app = resolveActionApp(shortcut, ActionAppKind.Nav)
                    ?: resolveCommonApp(shortcut)?.let { launch ->
                        InstalledActionApp(
                            name = launch.label,
                            packageName = launch.packageName,
                            color = androidx.compose.ui.graphics.Color(0xFF33CCFF),
                            icon = launch.icon,
                        )
                    }
                if (app == null) {
                    spaceAddon = null
                    spaceShortcutId = null
                    showToast("${shortcut.label} isn't installed")
                    actionQuery = ""
                    return
                }
                composeKind = ActionAppKind.Nav
                composeApp = app
                actionQuery = payload
            }
            SpaceAddon.NOTE -> {
                composeKind = ActionAppKind.Notes
                resolveActionApp(shortcut, ActionAppKind.Notes)?.let { composeApp = it }
                actionQuery = payload
            }
            SpaceAddon.CALL -> {
                val app = resolveActionApp(shortcut, ActionAppKind.VoiceCall)
                if (app != null) {
                    pickApp(ActionAppKind.VoiceCall, app)
                    if (payload.isNotBlank()) callContactQuery = payload
                } else {
                    spaceAddon = null
                    spaceShortcutId = null
                    showToast("${shortcut.label} isn't installed")
                    actionQuery = ""
                }
            }
            SpaceAddon.CHAT -> {
                val app = resolveActionApp(shortcut, ActionAppKind.Messaging)
                if (app != null) {
                    pickAtApp(app)
                    if (payload.isNotBlank()) {
                        recipientQuery = payload
                        refreshContacts()
                    }
                } else {
                    spaceAddon = null
                    spaceShortcutId = null
                    showToast("${shortcut.label} isn't installed")
                    actionQuery = ""
                }
            }
            SpaceAddon.EMAIL -> {
                val app = resolveActionApp(shortcut, ActionAppKind.Email)
                if (app != null) {
                    pickApp(ActionAppKind.Email, app)
                    if (payload.isNotBlank()) {
                        recipientQuery = payload
                        refreshContacts()
                    }
                } else {
                    spaceAddon = null
                    spaceShortcutId = null
                    showToast("${shortcut.label} isn't installed")
                    actionQuery = ""
                }
            }
            SpaceAddon.CONTACTS -> {
                contactLookupActive = true
                composeKind = null
                actionQuery = payload
                recipientQuery = payload
                refreshContacts()
            }
            SpaceAddon.REMINDER, SpaceAddon.SCHEDULE, SpaceAddon.OPEN -> {
                actionQuery = payload
            }
            SpaceAddon.TRANSLATE -> {
                composeKind = ActionAppKind.Translator
                translateFromCode = null
                translateToCode = null
                actionQuery = payload
            }
            SpaceAddon.AI -> {
                composeKind = ActionAppKind.Ai
                resolveActionApp(shortcut, ActionAppKind.Ai)?.let { composeApp = it }
                actionQuery = payload
            }
            SpaceAddon.POST -> {
                val posted = resolveCommonApp(shortcut)
                if (posted != null && !FriendlyApps.canPost(posted.packageName)) {
                    launchApp(posted)
                    closeActionBox()
                    return
                }
                if (payload.isBlank()) {
                    beginInAppSearch(shortcut)
                    return
                }
                val app = resolveActionApp(shortcut, ActionAppKind.Social)
                    ?: actionApps.resolvePackage(shortcut.packages.firstOrNull().orEmpty())
                if (app == null) {
                    spaceAddon = null
                    spaceShortcutId = null
                    showToast("${shortcut.label} isn't installed")
                    actionQuery = ""
                    return
                }
                val result = runCatching { intents.sharePost(app, payload) }.getOrElse { PostResult.Failed }
                announcePost(app, result, composerOnly = false)
            }
        }
    }

    private fun resolveCommonApp(shortcut: CommonAppShortcut): LaunchableApp? {
        val allowed = apps.filter { !WeatherLaunchGuard.isBlocked(it.packageName) }
        for (pkg in shortcut.packages) {
            allowed.firstOrNull { it.packageName == pkg }?.let { return it }
        }
        val labeled = allowed.filter { app ->
            !com.madlauncher.action.UnofficialApps.isUnofficial(app.packageName) &&
                shortcut.labels.any { lab -> app.label.equals(lab, ignoreCase = true) }
        }
        com.madlauncher.action.OfficialApps.prefer(labeled) { it.packageName }?.let { return it }
        val best = com.madlauncher.action.OfficialApps.prefer(categoryPackages(shortcut.category)) { it }
            ?: return null
        return allowed.firstOrNull { it.packageName == best }
    }

    /** Every app that handles the category, so a phone-maker default does not hide Google's. */
    private fun categoryPackages(category: String?): List<String> {
        val cat = category?.takeIf { it.isNotBlank() } ?: return emptyList()
        val intent = Intent(Intent.ACTION_MAIN).addCategory(cat)
        val pm = getApplication<Application>().packageManager
        val queried = runCatching {
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                pm.queryIntentActivities(intent, android.content.pm.PackageManager.ResolveInfoFlags.of(android.content.pm.PackageManager.MATCH_ALL.toLong()))
            } else {
                pm.queryIntentActivities(intent, android.content.pm.PackageManager.MATCH_ALL)
            }
        }.getOrDefault(emptyList()).mapNotNull { it.activityInfo?.packageName }
        val found = queried.filter { it.isNotBlank() && !WeatherLaunchGuard.isBlocked(it) }.distinct()
        if (found.isNotEmpty()) return found
        return listOfNotNull(categoryPackage(cat))
    }

    private fun categoryPackage(category: String?): String? {
        val cat = category?.takeIf { it.isNotBlank() } ?: return null
        val intent = Intent(Intent.ACTION_MAIN).addCategory(cat)
        val ri = runCatching {
            getApplication<Application>().packageManager.resolveActivity(
                intent,
                PackageManager.MATCH_DEFAULT_ONLY,
            )
        }.getOrNull() ?: return null
        val pkg = ri.activityInfo?.packageName ?: return null
        if (WeatherLaunchGuard.isBlocked(pkg)) return null
        return pkg
    }

    private fun resolveActionApp(shortcut: CommonAppShortcut, kind: ActionAppKind): InstalledActionApp? {
        val launch = resolveCommonApp(shortcut) ?: return null
        return actionApps.find(kind, launch.packageName)
            ?: actionApps.resolvePackage(launch.packageName)
    }

    private fun beginAddonForPackage(packageName: String, payload: String = "") {
        val label = apps.firstOrNull { it.packageName == packageName }?.label ?: packageName
        val addon = AppAddonGuess.forPackage(packageName, label)
        beginCommonAddon(
            CommonAppShortcut(
                id = "pkg:$packageName",
                label = label,
                phrases = emptyList(),
                packages = listOf(packageName),
                addon = addon,
            ),
            payload,
        )
    }

    private fun beginInAppSearch(
        shortcut: CommonAppShortcut,
        payload: String = "",
        placeSearch: Boolean = false,
    ) {
        val launch = resolveCommonApp(shortcut)
        if (launch == null) {
            spaceAddon = null
            spaceShortcutId = null
            showToast("${shortcut.label} isn't installed")
            actionQuery = ""
            return
        }
        pickSearchScope(
            if (placeSearch) resolvedPlaceSearch(shortcut, launch)
            else resolvedSearchFor(shortcut, launch),
        )
        spaceAddon = SpaceAddon.SEARCH
        if (payload.isNotBlank()) actionQuery = payload
    }

    private fun resolvedPlaceSearch(shortcut: CommonAppShortcut, app: LaunchableApp): ResolvedSearchApp {
        val def = SearchableAppDef(
            appName = shortcut.label,
            displayName = shortcut.label,
            keywords = shortcut.phrases,
            color = 0xFF33CCFF,
            packages = listOf(app.packageName),
            altSearchUrls = { q -> NavIntents.searchUris(app.packageName, q).drop(1) },
            searchUrl = { q -> NavIntents.searchUris(app.packageName, q).firstOrNull().orEmpty() },
        )
        val ctx = getApplication<Application>()
        return ResolvedSearchApp(
            def,
            app,
            searchComponent = SearchableApps.findSearchComponent(ctx, app.packageName),
        )
    }

    private fun resolvedSearchFor(shortcut: CommonAppShortcut, app: LaunchableApp): ResolvedSearchApp {
        searchableApps.firstOrNull { it.app.packageName == app.packageName }?.let { return it }
        val def = SearchableApps.catalog.firstOrNull { cat ->
            cat.packages.any { it in shortcut.packages }
        } ?: SearchableAppDef(
            appName = shortcut.label,
            displayName = shortcut.label,
            keywords = shortcut.phrases,
            color = 0xFF81A1C1,
            packages = listOf(app.packageName),
            siteSearch = false,
            searchUrl = { "" },
        )
        val ctx = getApplication<Application>()
        return ResolvedSearchApp(
            def,
            app,
            searchComponent = SearchableApps.findSearchComponent(ctx, app.packageName),
        )
    }

    private fun runCommonShortcut(cmd: ActionCommand.OpenCommonApp) {
        val shortcut = CommonAppShortcuts.byId(cmd.shortcutId) ?: return
        launchCommonApp(shortcut)
    }

    private fun launchCommonApp(shortcut: CommonAppShortcut) {
        if (shortcut.id == "weather") {
            runCatching { intents.openWeather() }
                .onFailure { showToast("Couldn't open weather") }
            LauncherCommands.suppressHomeBriefly()
            MadApp.instance.deferLauncherToBack()
            closeActionBox()
            return
        }
        val pkg = shortcut.packages.firstOrNull()
        if (pkg != null && browserMode(pkg) == SocialBrowserApps.BrowserMode.ON) {
            val url = SocialBrowserApps.webUrl(pkg)
            if (url != null && ReusedBrowser.open(getApplication(), url)) {
                showToast("Opening ${shortcut.label} in the browser")
                LauncherCommands.suppressHomeBriefly()
                MadApp.instance.deferLauncherToBack()
                closeActionBox()
                return
            }
        }
        val app = resolveCommonApp(shortcut)
        if (app == null) {
            showToast("${shortcut.label} isn't installed")
            return
        }
        launchApp(app)
        closeActionBox()
    }

    fun clearSearchScope() {
        searchScope = null
        bangScope = null
    }

    fun searchInScope() {
        val scope = searchScope ?: return
        val q = actionQuery.trim()
        if (q.isEmpty()) return
        if (aiAskArmed) {
            val agent = com.madlauncher.action.AiAgents.forPackage(scope.app.packageName)
            if (agent != null) {
                val installed = resolveInstalledAi(agent)
                if (installed != null) askAi(installed, q) else openAiAskInBrowser(agent, q)
                return
            }
        }
        val entry = searchEntries.firstOrNull { it.owns(scope.app.packageName) && it.status == SearchStatus.OK }
        val contact = scope.def.contactSearch ||
            entry?.mode == SearchMode.CONTACT ||
            MessagingSearch.isContactTarget(scope.app.packageName)
        if (contact) {
            runMessagingQuery(scope.app.packageName, q)
            return
        }
        if (entry != null && entry.template.isNotBlank()) {
            rememberSearch(entry.keyword.ifBlank { scope.app.packageName }, q)
            openSearchTemplate(entry, scope.app.packageName, q)
            return
        }
        rememberSearch(scope.app.packageName, q)
        val agent = com.madlauncher.action.AiAgents.forPackage(scope.app.packageName)
        if (agent != null) {
            val installed = resolveInstalledAi(agent)
            if (installed != null) askAi(installed, q) else openAiAskInBrowser(agent, q)
            return
        }
        if (scope.app.packageName.contains("whatsapp", ignoreCase = true)) {
            val result = runCatching { intents.openBangInWhatsApp(scope.app.packageName, q) }
                .getOrDefault(SearchInAppResult.Failed)
            when (result) {
                is SearchInAppResult.AssistedClipboard ->
                    showToast("Copied \"$q\" — paste into ${scope.def.displayName}")
                is SearchInAppResult.Failed ->
                    showToast("Couldn't open ${scope.def.displayName}")
                else -> Unit
            }
            closeActionBox()
            return
        }
        val result = runCatching {
            intents.searchInApp(
                packageName = scope.app.packageName,
                query = q,
                urls = scope.def.urlsFor(q),
                assisted = scope.def.assistedSearch,
                searchComponent = scope.searchComponent,
            )
        }.getOrDefault(SearchInAppResult.Failed)
        when (result) {
            is SearchInAppResult.AssistedClipboard ->
                showToast("Copied \"$q\" — paste into ${scope.def.displayName} search")
            is SearchInAppResult.Failed ->
                showToast("Couldn't search in ${scope.def.displayName}")
            else -> Unit
        }
        closeActionBox()
    }

    fun isTypedSearch(raw: String): Boolean {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("!") || trimmed.startsWith("!+")) return false
        val word = trimmed.removePrefix("!").trim().substringBefore(' ').substringBefore('\t').lowercase()
        if (word.isEmpty()) return false
        if (customBangs.any { it.phrase.equals(word, ignoreCase = true) }) return true
        if (searchEntries.any { it.keyword.equals(word, ignoreCase = true) }) return true
        if (searchableApps.any { app ->
                app.def.keywords.any { it.equals(word, ignoreCase = true) } ||
                    app.app.label.equals(word, ignoreCase = true)
            }
        ) return true
        return BangCatalog.exact(word) != null
    }

    fun rankedSearches(query: String): List<RankedSearch> {
        bangCatalogRev
        val needle = query.trim().removePrefix("!").trim()
        if (needle.isBlank()) return emptyList()
        val fromCatalog = searchableApps.map { resolved ->
            RankedApp(
                packageName = resolved.app.packageName,
                label = resolved.app.label,
                keywords = resolved.def.keywords + listOf(resolved.def.displayName, resolved.app.label),
                host = runCatching { BangRank.hostOf(resolved.def.searchUrl("a")) }.getOrDefault(""),
            )
        }
        val fromUser = searchEntries.mapNotNull { entry ->
            val app = apps.firstOrNull { entry.owns(it.packageName) } ?: return@mapNotNull null
            RankedApp(
                packageName = app.packageName,
                label = app.label.ifBlank { entry.appLabel },
                keywords = listOf(entry.keyword, entry.appLabel).filter { it.isNotBlank() },
                host = BangRank.hostOf(entry.template),
            )
        }
        return BangRank.rank(needle, fromCatalog + fromUser, BangList.search(needle, 40), store.bangUseCounts)
            .map { hit ->
                val agent = hit.packageName?.let { com.madlauncher.action.AiAgents.forPackage(it) }
                    ?: return@map hit
                hit.copy(
                    title = "Ask ${agent.label}",
                    keyword = com.madlauncher.action.AiAgents.trigger(agent),
                )
            }
    }

    fun scopeChipLabel(): String {
        val scope = searchScope ?: return ""
        val agent = com.madlauncher.action.AiAgents.forPackage(scope.app.packageName) ?: return scope.app.label
        return "Ask ${agent.label}"
    }

    fun recentSearches(key: String): List<String> = store.searchHistory[key].orEmpty()

    fun pickRankedSearch(hit: RankedSearch) {
        val pkg = hit.packageName
        if (pkg != null) {
            val resolved = searchableApps.firstOrNull { it.app.packageName == pkg || pkg in it.def.packages }
                ?: apps.firstOrNull { it.packageName == pkg }?.let { app ->
                    searchEntries.firstOrNull { it.owns(pkg) }?.let { searchEntryApp(app, it) }
                }
            if (resolved != null) {
                noteBangUse(hit.keyword)
                pickSearchScope(resolved)
                aiAskArmed = com.madlauncher.action.AiAgents.owns(pkg)
                return
            }
        }
        val entry = hit.entry ?: hit.keyword.let { BangCatalog.exact(it) }
        if (entry != null) {
            noteBangUse(entry.trigger)
            val app = searchableApps.firstOrNull { resolved ->
                resolved.def.keywords.any { it.equals(entry.trigger, ignoreCase = true) }
            }
            if (app != null) pickSearchScope(app) else pinBang(entry)
        }
    }

    private fun tryRunTypedSearch(raw: String): Boolean {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("!") || trimmed.startsWith("!+")) return false
        val inline = SearchableApps.parseInlineSearch(trimmed, searchableApps)
        if (inline != null) {
            val (resolved, query) = inline
            noteBangUse(resolved.def.keywords.firstOrNull().orEmpty())
            if (resolved.def.contactSearch || MessagingSearch.isContactTarget(resolved.app.packageName)) {
                runMessagingQuery(resolved.app.packageName, query)
            } else {
                rememberSearch(resolved.def.keywords.firstOrNull().orEmpty(), query)
                runInlineAppSearch(resolved, query)
            }
            return true
        }
        val custom = CustomBang.match(trimmed, customBangs)
        if (custom != null) {
            runCustomBang(custom.first, custom.second)
            return true
        }
        val body = trimmed.removePrefix("!").trim()
        val word = body.substringBefore(' ').substringBefore('\t').lowercase()
        if (word.isEmpty()) return false
        val user = searchEntries.firstOrNull { it.keyword.equals(word, ignoreCase = true) }
        val bang = BangCatalog.exact(word)
        val appKeyword = searchableApps.any { app -> app.def.keywords.any { it.equals(word, ignoreCase = true) } }
        if (user == null && bang == null && !appKeyword) return false
        val rest = body.substringAfter(' ', "").trim()
        if (rest.isBlank()) {
            val emptyApp = searchableApps.firstOrNull { resolved ->
                usesEmptyBang(resolved.app.packageName) &&
                    resolved.def.keywords.any { it.equals(word, ignoreCase = true) }
            }
            if (emptyApp != null) {
                noteBangUse(word)
                openEmptyBang(emptyApp.app.packageName, "")
            }
            return true
        }
        if (user != null) {
            val app = apps.firstOrNull { user.owns(it.packageName) }
            if (app != null && (user.mode == SearchMode.CONTACT || MessagingSearch.isContactTarget(app.packageName))) {
                runMessagingQuery(app.packageName, rest)
            } else if (user.template.isNotBlank()) {
                rememberSearch(word, rest)
                openSearchTemplate(user, user.packageName, rest)
            } else if (app != null) {
                runAdHocAppSearch(app, rest)
            }
            return true
        }
        val askAgent = com.madlauncher.action.AiAgents.agentFor(word)
        if (askAgent != null) {
            noteBangUse(word)
            val installed = resolveInstalledAi(askAgent)
            if (installed != null) askAi(installed, rest) else openAiAskInBrowser(askAgent, rest)
            return true
        }
        val app = searchableApps.firstOrNull { resolved ->
            resolved.def.keywords.any { it.equals(word, ignoreCase = true) }
        }
        if (app != null) {
            noteBangUse(word)
            if (app.def.contactSearch || MessagingSearch.isContactTarget(app.app.packageName)) {
                runMessagingQuery(app.app.packageName, rest)
            } else {
                rememberSearch(word, rest)
                runInlineAppSearch(app, rest)
            }
            return true
        }
        if (bang == null) return false
        val linked = SearchableApps.appForBang(apps, bang)
        noteBangUse(word)
        if (linked != null && (linked.def.contactSearch || MessagingSearch.isContactTarget(linked.app.packageName))) {
            runMessagingQuery(linked.app.packageName, rest)
            return true
        }
        if (linked != null) {
            rememberSearch(word, rest)
            runInlineAppSearch(linked, rest)
            return true
        }
        rememberSearch(word, rest)
        runCatalogBang(bang, rest)
        return true
    }

    private fun runMessagingQuery(pkg: String, query: String) {
        val digits = MessagingSearch.digitsOnly(query)
        if (digits != null) {
            val uri = when {
                pkg.contains("whatsapp") -> Uri.parse("https://api.whatsapp.com/send?phone=$digits")
                MessagingSearch.isSms(pkg) -> Uri.parse("sms:$digits")
                else -> Uri.parse("tel:$digits")
            }
            val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (pkg.contains("whatsapp")) intent.setPackage(pkg)
            runCatching { app.startActivity(intent) }.onFailure { showToast("Couldn't open that number") }
            closeActionBox()
            return
        }
        val hits = peopleHits.filter { hit ->
            hit.chat?.packageName == pkg || hit.packageName == pkg || hit.chat == null
        }
        val one = hits.singleOrNull()
            ?: hits.firstOrNull { it.title.equals(query.trim(), ignoreCase = true) }
        if (one != null) {
            openPeopleHit(one, forceChooser = false)
            return
        }
        if (hits.size > 1) {
            showToast(overlayString(R.string.action_box_pick_person))
            return
        }
        // Name not in contacts / chats — still confirm Enter via in-app or assisted search
        // (Instagram, Discord, and other contact-scoped apps).
        searchOutsideContacts(pkg, query)
    }

    /**
     * Dual rule for apps that are both contact-search and bang/searchable (Instagram, Discord, …):
     * people hit → open chat; no hit → same bang / in-app search path as before contact lock-in.
     */
    private fun searchOutsideContacts(pkg: String, query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        rememberSearch(pkg, q)
        if (pkg.contains("whatsapp", ignoreCase = true)) {
            val result = runCatching { intents.openBangInWhatsApp(pkg, q) }
                .getOrDefault(SearchInAppResult.Failed)
            val label = apps.firstOrNull { it.packageName == pkg }?.label ?: "WhatsApp"
            when (result) {
                is SearchInAppResult.AssistedClipboard ->
                    showToast("Copied \"$q\" — paste into $label")
                is SearchInAppResult.Failed ->
                    showToast("Couldn't open $label")
                else -> Unit
            }
            closeActionBox()
            return
        }
        // Prefer the curated catalog def (keeps bang URLs even when contact overlay set siteSearch=false).
        val catalog = SearchableApps.catalog.firstOrNull { pkg in it.packages }
        val resolved = searchableApps.firstOrNull { it.app.packageName == pkg }
        val urls = buildList {
            catalog?.urlsFor(q)?.let { addAll(it) }
            resolved?.def?.urlsFor(q)?.let { addAll(it) }
            addAll(SocialSearch.urls(pkg, q))
        }.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        val label = catalog?.displayName
            ?: resolved?.def?.displayName
            ?: apps.firstOrNull { it.packageName == pkg }?.label
            ?: pkg
        if (resolved != null) {
            val result = runCatching {
                intents.searchInApp(
                    packageName = pkg,
                    query = q,
                    urls = urls,
                    assisted = catalog?.assistedSearch ?: resolved.def.assistedSearch,
                    searchComponent = resolved.searchComponent,
                )
            }.getOrDefault(SearchInAppResult.Failed)
            when (result) {
                is SearchInAppResult.AssistedClipboard ->
                    showToast("Copied \"$q\" — paste into $label search")
                is SearchInAppResult.Failed -> {
                    // Last resort: open the http bang in the browser (pre-contact-search behavior).
                    val http = urls.firstOrNull { it.startsWith("http") }
                    if (http != null) {
                        openBangHttp(http, label)
                    } else {
                        showToast("Couldn't search in $label")
                    }
                }
                else -> Unit
            }
            closeActionBox()
            return
        }
        val http = urls.firstOrNull { it.startsWith("http") }
        if (http != null) {
            openBangHttp(http, label)
            closeActionBox()
            return
        }
        val result = runCatching {
            intents.searchInApp(pkg, q, urls, assisted = true)
        }.getOrDefault(SearchInAppResult.Failed)
        when (result) {
            is SearchInAppResult.AssistedClipboard ->
                showToast("Copied \"$q\" — paste into $label search")
            is SearchInAppResult.Failed ->
                showToast("Couldn't search in $label")
            else -> Unit
        }
        closeActionBox()
    }

    private fun openBangHttp(url: String, label: String) {
        val tagged = DuckDuckGoApp.tag(url)
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(tagged))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            getApplication<Application>().startActivity(intent)
        }.onFailure { showToast("Couldn't open $label") }
    }

    private fun openSearchTemplate(entry: SearchEntry, pkg: String, query: String) {
        val url = SearchLinkTemplate.apply(entry.template, query)
        val uri = Uri.parse(url)
        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        when (entry.mode) {
            SearchMode.BROWSER -> defaultBrowserPackage()?.let { intent.setPackage(it) }
            SearchMode.APP -> {
                val owner = app.packageManager.resolveActivity(
                    Intent(Intent.ACTION_VIEW, uri),
                    android.content.pm.PackageManager.MATCH_DEFAULT_ONLY,
                )?.activityInfo?.packageName
                if (owner != pkg) intent.setPackage(pkg)
            }
            SearchMode.CONTACT -> Unit
        }
        val started = runCatching { app.startActivity(intent) }.isSuccess
        if (!started) {
            val retry = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            defaultBrowserPackage()?.let { retry.setPackage(it) }
            runCatching { app.startActivity(retry) }.onFailure { showToast("Couldn't open ${entry.appLabel}") }
        }
        closeActionBox()
    }

    private fun defaultBrowserPackage(): String? {
        val info = app.packageManager.resolveActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")),
            android.content.pm.PackageManager.MATCH_DEFAULT_ONLY,
        )
        return info?.activityInfo?.packageName?.takeIf { it != "android" && it != app.packageName }
    }

    private fun rememberSearch(key: String, query: String) {
        val word = key.trim().lowercase()
        val text = query.trim()
        if (word.isBlank() || text.isBlank()) return
        val history = store.searchHistory.toMutableMap()
        history[word] = (listOf(text) + history[word].orEmpty().filterNot { it.equals(text, true) }).take(8)
        store.searchHistory = history
        noteBangUse(word)
    }

    private fun noteBangUse(key: String) {
        val word = key.trim().lowercase()
        if (word.isBlank()) return
        val counts = store.bangUseCounts.toMutableMap()
        counts[word] = (counts[word] ?: 0) + 1
        store.bangUseCounts = counts
    }

    private fun schedulePeople(raw: String) {
        peopleJob?.cancel()
        val scopePkg = searchScope?.app?.packageName
        val scopedContact = scopePkg != null && (
            searchScope?.def?.contactSearch == true ||
                ActionApps.needsContactSearch(scopePkg, searchScope?.app?.label.orEmpty()) ||
                searchEntries.any { it.owns(scopePkg) && it.mode == SearchMode.CONTACT }
            )
        val typedWord = raw.trim().removePrefix("!").substringBefore(' ').lowercase()
        val typedPkg = if (raw.trim().startsWith("!")) {
            searchableApps.firstOrNull { app ->
                app.def.contactSearch && app.def.keywords.any { it.equals(typedWord, true) }
            }?.app?.packageName
        } else {
            null
        }
        val q = when {
            searchScope != null || bangScope != null -> raw.trim()
            raw.trim().startsWith("!") -> raw.trim().substringAfter(' ', "").trim()
            else -> raw.trim()
        }
        val accountPkg = when {
            scopedContact -> scopePkg
            typedPkg != null -> typedPkg
            else -> null
        }
        val mixed = accountPkg == null && searchScope == null && bangScope == null &&
            !raw.trim().startsWith("!") && q.length >= 2
        // Contact-scoped browse: blank query still lists people with photos.
        if (!mixed && accountPkg == null) {
            peopleHits = emptyList()
            return
        }
        if (!mixed && !scopedContact && q.isBlank()) {
            peopleHits = emptyList()
            return
        }
        val chats = chatEntries
        val limit = if (scopedContact && q.isBlank()) 24 else 8
        val appLabels = apps.associate { it.packageName to it.label }
        val notifSnap = liveNotifs
        val storeSnap = store
        peopleJob = viewModelScope.launch {
            delay(if (q.isBlank() && scopedContact) 40 else 160)
            val hits = withContext(Dispatchers.IO) {
                val people = if (accountPkg != null) {
                    contactsRepo.searchForChat(
                        q,
                        MessagingSearch.accountType(accountPkg),
                        MessagingSearch.contactMimes(accountPkg),
                        limit,
                    )
                } else if (q.isNotBlank()) {
                    contactsRepo.search(q, limit = 6)
                } else {
                    emptyList()
                }
                // Unsaved private messages (notif / conversation history) — same pool groups use.
                RecipientHistory.mergeFromNotifs(storeSnap, notifSnap)
                val historyPeople = AppRecipientSync.sync(
                    notifs = notifSnap,
                    packageName = accountPkg,
                    query = q,
                    stored = RecipientHistory.storedFor(storeSnap, accountPkg),
                    limit = if (q.isBlank()) 16 else 8,
                )
                // Virtual contacts: conversation shortcuts + learned group / 1:1 names.
                val chatHits = chats.asSequence()
                    .filter { chat ->
                        (accountPkg == null || chat.packageName == accountPkg) &&
                            (q.isBlank() || chat.title.contains(q, ignoreCase = true))
                    }
                    .sortedWith(
                        compareByDescending<ChatEntry> { it.kind == ChatKind.GROUP || it.kind == ChatKind.CHANNEL }
                            .thenByDescending { it.kind == ChatKind.PERSON }
                            .thenByDescending { !it.isStale }
                            .thenByDescending { it.lastSeen },
                    )
                    .take(if (q.isBlank()) 20 else 10)
                    .toList()
                val phoneTitles = people.map { it.name.trim().lowercase() }.toHashSet()
                val chatTitles = chatHits.map { it.title.trim().lowercase() }.toHashSet()
                val peopleRows = people.map { contact ->
                    PeopleHit(
                        key = "c:${contact.id}",
                        title = contact.name,
                        subtitle = contact.phone.orEmpty(),
                        phone = contact.phone,
                        contactId = contact.id,
                        packageName = accountPkg,
                    )
                }
                val chatRows = chatHits.map { chat ->
                    val appLabel = appLabels[chat.packageName].orEmpty().ifBlank { chat.packageName }
                    val kindLabel = when (chat.kind) {
                        ChatKind.GROUP -> "Group"
                        ChatKind.CHANNEL -> "Channel"
                        ChatKind.PERSON -> "Chat"
                        ChatKind.UNKNOWN -> "Chat"
                    }
                    PeopleHit(
                        key = chat.id,
                        title = chat.title,
                        subtitle = if (appLabel.isNotBlank()) "$kindLabel · $appLabel" else kindLabel,
                        chat = chat,
                        packageName = chat.packageName,
                        fromAppHistory = chat.source == ChatSource.NOTIFICATION ||
                            chat.kind == ChatKind.PERSON ||
                            chat.kind == ChatKind.GROUP,
                    )
                }
                val historyRows = historyPeople
                    .asSequence()
                    .filter { entry ->
                        val key = entry.name.trim().lowercase()
                        key !in phoneTitles && key !in chatTitles
                    }
                    .map { entry ->
                        val appLabel = accountPkg?.let { appLabels[it] }.orEmpty()
                            .ifBlank { accountPkg.orEmpty() }
                        PeopleHit(
                            key = "h:${entry.id}",
                            title = entry.name,
                            subtitle = when {
                                !entry.phone.isNullOrBlank() -> entry.phone
                                appLabel.isNotBlank() -> "Chat · $appLabel"
                                else -> "Chat"
                            },
                            phone = entry.phone,
                            contactId = entry.id,
                            packageName = accountPkg,
                            fromAppHistory = true,
                        )
                    }
                    .toList()
                // Virtual threads (groups + unsaved PMs) first when browsing a messaging app.
                if (scopedContact && q.isBlank()) {
                    chatRows + historyRows + peopleRows
                } else {
                    peopleRows + chatRows + historyRows
                }
            }
            peopleHits = hits
        }
    }

    fun openPeopleHit(hit: PeopleHit, forceChooser: Boolean) {
        @Suppress("UNUSED_PARAMETER")
        val ignoredForce = forceChooser
        val chat = hit.chat
        if (chat != null) {
            val same = peopleHits.filter { it.chat != null && it.title.equals(hit.title, ignoreCase = true) }
            if (same.size > 1) {
                personSheet = PersonActions(
                    title = hit.title,
                    contactId = null,
                    phone = null,
                    packageName = null,
                    chat = null,
                    rows = same.map { row ->
                        PersonAction(row.key, row.chat?.packageName?.substringAfterLast('.').orEmpty())
                    },
                )
                return
            }
            val opened = com.madlauncher.data.ChatShortcutIndex.open(app, chat)
            if (!opened) {
                // Notification-learned / unsaved chat: search-open by name like groups without a shortcut.
                val installed = actionApps.resolvePackage(chat.packageName)
                    ?: InstalledActionApp(
                        name = apps.firstOrNull { it.packageName == chat.packageName }?.label
                            ?: chat.packageName.substringAfterLast('.'),
                        packageName = chat.packageName,
                        color = androidx.compose.ui.graphics.Color(0xFF81A1C1),
                        icon = apps.firstOrNull { it.packageName == chat.packageName }?.icon,
                    )
                val result = runCatching {
                    intents.openConversation(
                        installed,
                        ContactEntry(
                            id = chat.id,
                            name = chat.title,
                            fromAppHistory = true,
                        ),
                    )
                }.getOrDefault(com.madlauncher.action.OpenConversationResult.Failed)
                when (result) {
                    com.madlauncher.action.OpenConversationResult.AssistedClipboard ->
                        showToast("Copied \"${chat.title}\" — paste into search")
                    com.madlauncher.action.OpenConversationResult.Failed -> {
                        chatEntries = chatEntries.map { if (it.id == chat.id) it.copy(isStale = true) else it }
                        store.chatEntries = chatEntries
                        runCatching { intents.launchPackage(chat.packageName) }
                    }
                    else -> Unit
                }
            }
            closeActionBox()
            return
        }
        // App-scoped Search (WhatsApp / Messenger / Eyecon…): open in that app only.
        val scoped = searchScope
        if (scoped != null && (
                scoped.def.contactSearch ||
                    ActionApps.needsContactSearch(scoped.app.packageName, scoped.app.label)
                )
        ) {
            openScopedContactHit(scoped, hit)
            return
        }
        // Mixed people search → Call or Message → pick app.
        beginContactLookupFromHit(hit)
    }

    private fun openScopedContactHit(scope: ResolvedSearchApp, hit: PeopleHit) {
        val contact = ContactEntry(
            id = hit.contactId.orEmpty(),
            name = hit.title,
            phone = hit.phone,
            fromAppHistory = hit.fromAppHistory || hit.key.startsWith("h:"),
        )
        val pkg = scope.app.packageName
        val facts = actionApps.peekPackageFacts()?.get(pkg)
        val kinds = ActionApps.placedKinds(
            scope.app.label,
            pkg,
            facts?.category ?: android.content.pm.ApplicationInfo.CATEGORY_UNDEFINED,
            facts?.game == true,
        )
        val dialerOnly = ActionAppKind.VoiceCall in kinds &&
            ActionAppKind.Messaging !in kinds &&
            !MessagingSearch.isSms(pkg)
        if (dialerOnly) {
            val phone = contact.phone?.trim().orEmpty()
            if (phone.isBlank()) {
                showToast("No number for ${contact.name}")
                return
            }
            val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phone)}"))
                .setPackage(pkg)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val ok = runCatching { app.startActivity(dial) }.isSuccess || runCatching {
                app.startActivity(
                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phone)}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }.isSuccess
            if (ok) {
                showToast("Calling ${contact.name}")
                closeActionBox()
            } else {
                showToast("Couldn't open ${scope.app.label}")
            }
            return
        }
        val installed = actionApps.resolvePackage(pkg)
            ?: InstalledActionApp(
                name = scope.app.label,
                packageName = pkg,
                color = androidx.compose.ui.graphics.Color(scope.def.color),
                icon = scope.app.icon,
            )
        openConversationNow(installed, contact)
    }

    /** People row → contact lookup: Call/Message first, then which app. */
    fun beginContactLookupFromHit(hit: PeopleHit) {
        personSheet = null
        contactLookupActive = true
        composeApp = null
        composeKind = null
        composeContact = ContactEntry(
            id = hit.contactId.orEmpty(),
            name = hit.title,
            phone = hit.phone,
            fromAppHistory = hit.fromAppHistory || hit.key.startsWith("h:"),
        )
        actionQuery = ""
        recipientQuery = ""
        callContactQuery = ""
    }

    /** After contact: choose Call or Message before listing apps. */
    fun pickLookupKind(call: Boolean) {
        if (composeContact == null) return
        composeKind = if (call) ActionAppKind.VoiceCall else ActionAppKind.Messaging
        composeApp = null
    }

    /** Shortcut-maker style: open the contact with a chosen messaging/call app. */
    fun openContactWithApp(packageName: String, intent: Intent) {
        val contact = composeContact
        runCatching {
            app.startActivity(Intent(intent).setPackage(packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onSuccess {
            showToast(
                if (contact != null) "Opening ${contact.name}"
                else "Opening",
            )
            clearCompose()
            closeActionBox()
        }.onFailure {
            showToast("Couldn't open that app")
        }
    }

    fun runPersonAction(action: PersonAction, always: Boolean) {
        val sheet = personSheet ?: return
        if (always && !sheet.contactId.isNullOrBlank()) {
            store.contactActions = store.contactActions + (sheet.contactId to action.id)
        }
        val chat = peopleHits.firstOrNull { it.key == action.id }?.chat
        if (chat != null) {
            com.madlauncher.data.ChatShortcutIndex.open(app, chat)
            personSheet = null
            closeActionBox()
            return
        }
        val phone = sheet.phone?.filter { it.isDigit() || it == '+' }.orEmpty()
        when (action.id) {
            "call" -> runCatching {
                app.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            "sms" -> runCatching {
                app.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phone")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            else -> {
                val uri = sheet.contactId?.let { contactsRepo.dataUri(it, action.id) }
                if (uri != null) {
                    runCatching {
                        app.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                } else if (action.id.contains("whatsapp") && phone.isNotBlank()) {
                    runCatching {
                        app.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/send?phone=${phone.filter { it.isDigit() }}"))
                                .setPackage("com.whatsapp")
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                }
            }
        }
        personSheet = null
        closeActionBox()
    }

    fun dismissPersonSheet() {
        personSheet = null
    }

    private fun personRows(hit: PeopleHit): List<PersonAction> {
        val rows = mutableListOf<PersonAction>()
        if (!hit.phone.isNullOrBlank()) {
            rows += PersonAction("call", "Call")
            rows += PersonAction("sms", "Message")
        }
        if (hit.packageName?.contains("whatsapp") == true && !hit.phone.isNullOrBlank()) {
            rows += PersonAction("vnd.android.cursor.item/vnd.com.whatsapp.profile", "WhatsApp chat")
        }
        val id = hit.contactId ?: return rows
        val mimes = listOf(
            "vnd.android.cursor.item/vnd.com.whatsapp.profile" to "WhatsApp chat",
            "vnd.android.cursor.item/vnd.com.whatsapp.voip.call" to "WhatsApp call",
            "vnd.android.cursor.item/vnd.com.whatsapp.video.call" to "WhatsApp video",
            "vnd.android.cursor.item/vnd.org.telegram.messenger.android.profile" to "Telegram",
            "vnd.android.cursor.item/vnd.org.thoughtcrime.securesms.contact" to "Signal",
        )
        mimes.forEach { (mime, label) ->
            if (rows.any { it.id == mime }) return@forEach
            if (contactsRepo.dataUri(id, mime) != null) rows += PersonAction(mime, label)
        }
        return rows
    }

    fun greenSearchReady(packageName: String): Boolean {
        val label = apps.firstOrNull { it.packageName == packageName }?.label.orEmpty()
        val probe = searchableApps.firstOrNull { it.app.packageName == packageName }
            ?.def?.searchUrl?.invoke("test").orEmpty()
            .ifBlank { bangLinkedApps[packageName]?.def?.searchUrl?.invoke("test").orEmpty() }
            .ifBlank { catalogProbe(label) }
        val saved = searchEntries.any {
            it.owns(packageName) && it.status == SearchStatus.OK &&
                (it.mode == SearchMode.CONTACT || it.template.isNotBlank())
        } || customBangs.any {
            it.packageName == packageName && SocialSearch.templateCarriesQuery(it.searchUrl)
        }
        return com.madlauncher.action.SearchOffer.greenReady(packageName, label, probe, saved)
    }

    private val catalogProbeCache = HashMap<String, String>()

    private fun catalogProbe(label: String): String {
        val key = label.trim().lowercase()
        if (key.length < 2) return ""
        catalogProbeCache[key]?.let { return it }
        if (com.madlauncher.action.BangCatalog.count == 0) return ""
        val entry = com.madlauncher.action.BangCatalog.entries().firstOrNull { bang ->
            bang.name.equals(label, ignoreCase = true)
        }
        val url = if (entry == null) "" else com.madlauncher.action.BangCatalog.apply(entry, "test")
        catalogProbeCache[key] = url
        return url
    }

    fun blueSearchReady(packageName: String): Boolean =
        com.madlauncher.action.SearchOffer.blueReady(packageName)

    fun beginSearchAdd(which: com.madlauncher.action.BangMark? = null) {
        val session = searchCreator ?: return
        val target = which ?: when {
            !greenSearchReady(session.packageName) && blueSearchReady(session.packageName) ->
                com.madlauncher.action.BangMark.GREEN
            greenSearchReady(session.packageName) && !blueSearchReady(session.packageName) ->
                com.madlauncher.action.BangMark.BLUE
            else -> null
        }
        searchCreator = session.copy(addOpen = true, addTarget = target, note = "")
    }

    fun hasSearchFor(pkg: String): Boolean = greenSearchReady(pkg) || blueSearchReady(pkg)

    fun openSearchCreator(app: LaunchableApp) {
        if (!appearanceSettings.showAdvanced) {
            appMenu = null
            return
        }
        appMenu = null
        store.pendingSearchLink = ""
        val existing = searchEntries.firstOrNull { it.owns(app.packageName) }
        val known = SearchableApps.catalog.firstOrNull { app.packageName in it.packages }
        val variant = if (known == null) knownVariant(app) else null
        val taken = (customBangs.map { it.phrase } + searchEntries.map { it.keyword }).filter { it.isNotBlank() }.toSet()
        val contact = ActionApps.needsContactSearch(app.packageName, app.label) || known?.contactSearch == true
        val prefill = if (contact) {
            ""
        } else {
            prefillTemplate(app, known)
        }
        val templateForKeyword = existing?.template?.ifBlank { prefill } ?: prefill
        val suggested = SearchLinkTemplate.suggestKeyword(
            app.label,
            taken,
            packageName = app.packageName,
            templateUrl = templateForKeyword.ifBlank { known?.searchUrl?.invoke("test").orEmpty() },
        )
        // Keep an existing English bang; replace localized ones (e.g. יד2 → yad2).
        val keyword = existing?.keyword?.takeIf { SearchLinkTemplate.isEnglishBang(it) } ?: suggested
        searchCreatorPaste = ""
        searchCreator = SearchCreatorSession(
            packageName = app.packageName,
            label = app.label,
            step = if (existing != null) CreatorStep.KEYWORD else CreatorStep.INTRO,
            template = existing?.template ?: prefill,
            mode = existing?.mode ?: if (contact) {
                SearchMode.CONTACT
            } else {
                SearchMode.APP
            },
            keyword = keyword,
            status = existing?.status ?: SearchStatus.OK,
            editing = existing != null,
            siteHost = BangRank.hostOf(prefill.ifBlank { known?.searchUrl?.invoke("test").orEmpty() }),
            offerKnownApp = variant?.displayName,
        )
    }

    fun closeSearchCreator() {
        searchCreator = null
        searchCreatorPaste = ""
    }

    fun advanceSearchCreator() {
        val session = searchCreator ?: return
        val messaging = session.mode == SearchMode.CONTACT || MessagingSearch.isContactTarget(session.packageName)
        searchCreator = when {
            messaging -> session.copy(step = CreatorStep.KEYWORD, mode = SearchMode.CONTACT, note = "")
            session.template.isNotBlank() -> session.copy(step = CreatorStep.TEST, note = "")
            else -> session.copy(step = CreatorStep.CAPTURE, note = "")
        }
    }

    fun backSearchCreator() {
        val session = searchCreator ?: return
        if (session.step == CreatorStep.INTRO) {
            closeSearchCreator()
            return
        }
        val prev = when (session.step) {
            CreatorStep.CAPTURE, CreatorStep.TEST -> CreatorStep.INTRO
            CreatorStep.ASK -> CreatorStep.TEST
            CreatorStep.KEYWORD -> if (session.mode == SearchMode.CONTACT) CreatorStep.INTRO else CreatorStep.ASK
            CreatorStep.SHARE -> CreatorStep.KEYWORD
            else -> CreatorStep.INTRO
        }
        searchCreator = session.copy(step = prev, note = "", awaitingReturn = false, leftScreen = false)
    }

    fun setSearchCreatorHost(value: String) {
        searchCreator = searchCreator?.copy(siteHost = value.trim())
    }

    fun setSearchCreatorEmptyLink(value: String) {
        searchCreator = searchCreator?.copy(emptyLink = value.trim(), blueTried = false, note = "")
    }

    fun tryBlueSearchLink() {
        val session = searchCreator ?: return
        val link = com.madlauncher.action.EmptySearchLinks.clean(session.emptyLink)
        if (link == null) {
            searchCreator = session.copy(
                blueTried = false,
                note = overlayString(R.string.search_creator_blue_need_try),
            )
            return
        }
        val opened = intents.openInPackage(session.packageName, link)
        searchCreator = session.copy(
            emptyLink = link,
            blueTried = opened,
            note = overlayString(
                if (opened) R.string.search_creator_blue_opened else R.string.search_creator_blue_failed,
            ),
        )
    }

    fun saveBlueSearchLink() {
        val session = searchCreator ?: return
        val link = com.madlauncher.action.EmptySearchLinks.clean(session.emptyLink)
        if (!session.blueTried || link == null) {
            searchCreator = session.copy(note = overlayString(R.string.search_creator_blue_need_try))
            return
        }
        com.madlauncher.action.EmptySearchLinks.remember(getApplication(), session.packageName, link)
        setSearchMark(session.packageName, com.madlauncher.action.BangMark.BLUE)
        searchCreator = session.copy(
            emptyLink = link,
            note = overlayString(R.string.search_creator_blue_saved),
            addOpen = false,
            addTarget = null,
        )
    }

    fun sendBlueSearchLink() {
        val session = searchCreator ?: return
        val link = com.madlauncher.action.EmptySearchLinks.clean(session.emptyLink)
        if (!session.blueTried || link == null) {
            searchCreator = session.copy(note = overlayString(R.string.search_creator_blue_need_try))
            return
        }
        val pkg = session.packageName
        viewModelScope.launch(Dispatchers.IO) {
            com.madlauncher.action.EmptySearchLinks.remember(getApplication(), pkg, link)
            val sent = runCatching {
                com.madlauncher.action.EmptySearchLinks.publish(getApplication(), pkg, link)
            }.getOrDefault(false)
            withContext(Dispatchers.Main) {
                setSearchMark(pkg, com.madlauncher.action.BangMark.BLUE)
                val note = overlayString(
                    if (sent) R.string.search_creator_blue_sent else R.string.search_creator_blue_local_only,
                )
                showToast(note)
                searchCreator = searchCreator?.copy(emptyLink = link, blueTried = true, note = note)
            }
        }
    }

    fun updateSearchCreatorPaste(value: String) {
        searchCreatorPaste = value
    }

    fun setSearchCreatorKeyword(value: String) {
        searchCreator = searchCreator?.copy(keyword = value.trim().removePrefix("!"))
    }

    fun openSearchCreatorSite() {
        val session = searchCreator ?: return
        val host = session.siteHost.trim().removePrefix("https://").removePrefix("http://").substringBefore('/')
        val url = if (host.isBlank()) {
            "https://www.google.com/search?q=${Uri.encode(session.label)}"
        } else {
            "https://$host"
        }
        val opened = runCatching {
            app.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
        if (opened) {
            // Leave the home task so the browser, or the app that owns the link, can show it.
            MadApp.instance.deferLauncherToBack()
        } else {
            showToast("Couldn't open the website")
        }
    }

    fun submitSearchCreatorPaste() {
        onSearchLinkShared(searchCreatorPaste)
    }

    fun onSearchLinkShared(text: String) {
        val session = searchCreator ?: return
        store.pendingSearchLink = ""
        val template = SearchLinkTemplate.fromTestLink(text)
        searchCreator = if (template == null) {
            session.copy(note = "We couldn't find your search in that link. Make sure you searched for the word test.")
        } else {
            session.copy(template = template, step = CreatorStep.TEST, note = "")
        }
    }

    fun runSearchCreatorTest(browser: Boolean) {
        val session = searchCreator ?: return
        if (session.template.isBlank()) {
            searchCreator = session.copy(note = "We couldn't find your search in that link. Make sure you searched for the word test.")
            return
        }
        val url = SearchLinkTemplate.apply(session.template, "test")
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (browser) defaultBrowserPackage()?.let { intent.setPackage(it) }
        val ok = runCatching { app.startActivity(intent) }.isSuccess
        if (ok) MadApp.instance.deferLauncherToBack()
        searchCreator = if (ok) {
            session.copy(awaitingReturn = true, leftScreen = false, testingBrowser = browser, note = "")
        } else {
            session.copy(note = "Nothing opened.")
        }
    }

    fun onSearchCreatorPaused() {
        val session = searchCreator ?: return
        if (session.awaitingReturn) searchCreator = session.copy(leftScreen = true)
    }

    fun onSearchCreatorResume() {
        val pending = store.pendingSearchLink
        if (pending.isNotBlank() && searchCreator != null) {
            onSearchLinkShared(pending)
            return
        }
        val session = searchCreator ?: return
        if (session.awaitingReturn && session.leftScreen) {
            searchCreator = session.copy(step = CreatorStep.ASK, awaitingReturn = false, leftScreen = false)
        }
    }

    fun answerSearchCreator(inApp: Boolean) {
        val session = searchCreator ?: return
        if (inApp) {
            searchCreator = session.copy(
                step = CreatorStep.KEYWORD,
                mode = if (session.testingBrowser) SearchMode.BROWSER else SearchMode.APP,
                status = SearchStatus.OK,
                note = "",
            )
            return
        }
        if (!session.testingBrowser) {
            searchCreator = session.copy(note = "Try in the browser instead?")
            runSearchCreatorTest(browser = true)
            return
        }
        searchCreator = session.copy(
            step = CreatorStep.SHARE,
            status = SearchStatus.BROKEN,
            note = "Thanks, we'll send this to the developer to check.",
        )
    }

    fun acceptKnownSearch() {
        val session = searchCreator ?: return
        val known = SearchableApps.catalog.firstOrNull {
            it.displayName == session.offerKnownApp || it.appName == session.offerKnownApp
        } ?: return
        val template = SearchLinkTemplate.fromTestLink(known.searchUrl("test")).orEmpty()
        val taken = (customBangs.map { it.phrase } + searchEntries.map { it.keyword }).toSet()
        searchCreator = session.copy(
            template = template,
            mode = if (known.contactSearch) SearchMode.CONTACT else SearchMode.APP,
            step = if (known.contactSearch) CreatorStep.KEYWORD else CreatorStep.TEST,
            offerKnownApp = null,
            keyword = SearchLinkTemplate.suggestKeyword(
                known.appName,
                taken,
                packageName = session.packageName,
                templateUrl = template,
            ),
            note = "",
        )
    }

    fun saveSearchCreator() {
        val session = searchCreator ?: return
        val keyword = CustomBang.normalizePhrase(session.keyword).orEmpty()
        val entry = SearchEntry(
            id = session.packageName,
            packageName = session.packageName,
            appLabel = session.label,
            template = session.template,
            mode = session.mode,
            keyword = keyword,
            status = session.status,
            source = SearchSource.USER,
            createdAt = System.currentTimeMillis(),
        )
        searchEntries = searchEntries.filterNot { it.packageName == session.packageName } + entry
        store.searchEntries = searchEntries
        if (keyword.isNotBlank()) {
            saveCustomBang(keyword, session.packageName, if (session.mode == SearchMode.CONTACT) "" else session.template)
        }
        setSearchMark(session.packageName, com.madlauncher.action.BangMark.GREEN)
        refreshBangSearchMarks()
        searchCreator = session.copy(
            step = CreatorStep.SHARE,
            keyword = keyword,
            note = "",
            addOpen = false,
            addTarget = null,
        )
    }

    fun shareSearchCreator() {
        val session = searchCreator ?: return
        if (session.template.isBlank() || session.keyword.isBlank()) {
            showToast("Save a search URL and short name first")
            return
        }
        runCatching {
            com.madlauncher.action.DdgNewBang.open(
                getApplication(),
                com.madlauncher.action.DdgNewBang.fromSearch(
                    label = session.label,
                    keyword = session.keyword,
                    template = session.template,
                    packageName = session.packageName,
                ),
            )
        }.onFailure { showToast("Couldn't open DuckDuckGo") }
        closeSearchCreator()
    }

    private fun prefillTemplate(app: LaunchableApp, known: SearchableAppDef?): String {
        val fromKnown = known?.searchUrl?.invoke("test")?.let { SearchLinkTemplate.fromTestLink(it) }
        if (!fromKnown.isNullOrBlank()) return fromKnown
        val bang = BangCatalog.entries().firstOrNull { it.name.equals(app.label.trim(), ignoreCase = true) } ?: return ""
        return bang.url.replace("{{{s}}}", "{query}")
    }

    private fun knownVariant(app: LaunchableApp): SearchableAppDef? {
        if (com.madlauncher.action.UnofficialApps.isUnofficial(app.packageName)) return null
        val label = app.label.lowercase()
        return SearchableApps.catalog.firstOrNull { def ->
            val name = def.appName.lowercase()
            name.length >= 4 && label.contains(name)
        }
    }

    fun refreshChats() {
        viewModelScope.launch(Dispatchers.IO) { reloadChats() }
    }

    private fun reloadChats() {
        val fresh = com.madlauncher.data.ChatShortcutIndex.collect(app)
        val now = System.currentTimeMillis()
        val previous = store.chatEntries
        val shortcuts = ChatEntry.merge(previous.filter { it.source == ChatSource.SHORTCUT }, fresh, now)
        val others = previous.filter { it.source != ChatSource.SHORTCUT }
        val next = (shortcuts + others).distinctBy { it.id }
        store.chatEntries = next
        viewModelScope.launch(Dispatchers.Main) { chatEntries = next }
    }

    fun deleteChat(id: String) {
        chatEntries = chatEntries.filterNot { it.id == id }
        store.chatEntries = chatEntries
    }

    fun renameChat(id: String, title: String) {
        val nextTitle = title.trim()
        if (nextTitle.isBlank()) return
        chatEntries = chatEntries.map { if (it.id == id) it.copy(title = nextTitle) else it }
        store.chatEntries = chatEntries
    }

    fun addChatLink(title: String, link: String) {
        val trimmed = link.trim()
        if (!trimmed.startsWith("http") && !trimmed.startsWith("slack:")) {
            showToast("Paste a link from the chat app")
            return
        }
        val pkg = when {
            "t.me" in trimmed || "telegram" in trimmed -> "org.telegram.messenger"
            "discord.com" in trimmed -> "com.discord"
            "slack" in trimmed -> "com.Slack"
            else -> ""
        }
        val name = title.trim().ifBlank { trimmed.substringAfterLast('/').substringBefore('?').ifBlank { "Chat" } }
        val entry = ChatEntry(
            id = "link:${trimmed.hashCode()}",
            packageName = pkg,
            title = name,
            kind = if ("channel" in trimmed) ChatKind.CHANNEL else ChatKind.GROUP,
            source = ChatSource.LINK,
            deepLink = trimmed,
            lastSeen = System.currentTimeMillis(),
        )
        chatEntries = chatEntries.filterNot { it.id == entry.id } + entry
        store.chatEntries = chatEntries
        showToast("Saved")
    }

    fun updateChatFromNotifications(enabled: Boolean) {
        chatFromNotifications = enabled
        store.chatFromNotifications = enabled
    }

    private fun registerChatShortcuts() {
        val launcherApps = app.getSystemService(android.content.pm.LauncherApps::class.java) ?: return
        val callback = object : android.content.pm.LauncherApps.Callback() {
            override fun onShortcutsChanged(
                packageName: String,
                shortcuts: MutableList<android.content.pm.ShortcutInfo>,
                user: android.os.UserHandle,
            ) {
                refreshChats()
            }

            override fun onPackageRemoved(packageName: String, user: android.os.UserHandle) = Unit
            override fun onPackageAdded(packageName: String, user: android.os.UserHandle) = Unit
            override fun onPackageChanged(packageName: String, user: android.os.UserHandle) = Unit
            override fun onPackagesAvailable(
                packageNames: Array<out String>,
                user: android.os.UserHandle,
                replacing: Boolean,
            ) = Unit
            override fun onPackagesUnavailable(
                packageNames: Array<out String>,
                user: android.os.UserHandle,
                replacing: Boolean,
            ) = Unit
        }
        chatCallback = callback
        runCatching { launcherApps.registerCallback(callback) }
    }

    fun matchingCustomBangs(query: String): List<CustomBang> {
        val trimmed = query.trim()
        if (!trimmed.startsWith("!") || trimmed.startsWith("!+")) return emptyList()
        val word = trimmed.removePrefix("!").trim().substringBefore(' ').lowercase()
        if (word.isEmpty()) return customBangs
        return customBangs.filter { bang ->
            bang.phrase.startsWith(word) || word.startsWith(bang.phrase)
        }
    }

    /** `!+app query` against any installed app, not only the built-in list. */
    fun runAdHocAppSearch(app: LaunchableApp, query: String) {
        val resolved = searchableApps.firstOrNull { it.app.packageName == app.packageName }
        if (resolved != null) {
            runInlineAppSearch(resolved, query)
            return
        }
        val result = runCatching {
            intents.searchInApp(app.packageName, query, emptyList(), assisted = true)
        }.getOrDefault(SearchInAppResult.Failed)
        when (result) {
            is SearchInAppResult.AssistedClipboard ->
                showToast("Copied \"$query\" — paste into ${app.label} search")
            is SearchInAppResult.Failed -> showToast("Couldn't search in ${app.label}")
            else -> Unit
        }
        closeActionBox()
    }

    fun runCustomBang(bang: CustomBang, query: String) {
        when (markFor(bang.phrase, bang.packageName.ifBlank { null })) {
            com.madlauncher.action.BangMark.OFF -> {
                showToast(overlayString(R.string.bang_mark_disabled))
                closeActionBox()
                return
            }
            com.madlauncher.action.BangMark.BLUE -> {
                if (bang.packageName.isNotBlank()) {
                    openEmptyBang(bang.packageName, query)
                } else if (bang.searchUrl.isNotBlank()) {
                    openBangUrl(CustomBang.applyUrl(bang.searchUrl, ""), bang.phrase)
                }
                return
            }
            com.madlauncher.action.BangMark.GREEN -> Unit
        }
        val contact = MessagingSearch.isContactTarget(bang.packageName) ||
            searchEntries.any { it.owns(bang.packageName) && it.mode == SearchMode.CONTACT }
        if (contact) {
            runMessagingQuery(bang.packageName, query)
            return
        }
        if (bang.searchUrl.isNotBlank()) {
            val url = DuckDuckGoApp.tag(CustomBang.applyUrl(bang.searchUrl, query))
            runCatching {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                getApplication<Application>().startActivity(intent)
            }.onFailure { showToast("Couldn't open !${bang.phrase}") }
            closeActionBox()
            return
        }
        val app = apps.firstOrNull { it.packageName == bang.packageName }
        if (app == null) {
            showToast("That app is not installed")
            return
        }
        runAdHocAppSearch(app, query)
    }

    fun matchingBangCatalog(filter: String, limit: Int = 0): List<BangEntry> {
        if (appearanceSettings.webSearchEngine != WebSearchEngine.DUCKDUCKGO) return emptyList()
        bangCatalogRev
        return BangCatalog.search(filter, limit)
    }

    fun bangCatalogCount(): Int {
        bangCatalogRev
        return BangCatalog.count
    }

    private fun openBangUrl(url: String, label: String) {
        val tagged = DuckDuckGoApp.tag(url)
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(tagged))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            getApplication<Application>().startActivity(intent)
        }.onFailure { showToast("Couldn't open $label") }
        closeActionBox()
    }

    fun runCatalogBang(entry: BangEntry, query: String) {
        val pkg = packageForBang(entry)
        when (markFor(entry.trigger, pkg)) {
            com.madlauncher.action.BangMark.OFF -> {
                showToast(overlayString(R.string.bang_mark_disabled))
                closeActionBox()
                return
            }
            com.madlauncher.action.BangMark.BLUE -> {
                if (pkg != null && (
                        com.madlauncher.action.AppSearch.opensEmpty(pkg) ||
                            SocialSearch.emptySearch(pkg) != null
                        )
                ) {
                    openEmptyBang(pkg, query)
                    return
                }
                openBangUrl(BangCatalog.apply(entry, ""), entry.name)
                return
            }
            com.madlauncher.action.BangMark.GREEN -> Unit
        }
        if (pkg != null && com.madlauncher.action.AppSearch.carriesQuery(pkg)) {
            runCatching { intents.searchInApp(pkg, query, emptyList()) }
            closeActionBox()
            return
        }
        val url = DuckDuckGoApp.tag(BangCatalog.apply(entry, query))
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            getApplication<Application>().startActivity(intent)
        }.onFailure { showToast("Couldn't open ${entry.name}") }
        closeActionBox()
    }

    fun matchingWebBangs(query: String): List<com.madlauncher.action.SearchableAppDef> {
        return SearchableApps.matchingWeb(query, searchableApps)
    }

    fun runWebBang(def: com.madlauncher.action.SearchableAppDef, query: String) {
        val url = def.urlsFor(query).firstOrNull { it.startsWith("http") }?.let(DuckDuckGoApp::tag) ?: run {
            showToast("Couldn't open ${def.displayName}")
            return
        }
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            getApplication<Application>().startActivity(intent)
        }.onFailure { showToast("Couldn't open ${def.displayName}") }
        closeActionBox()
    }

    fun installedAppForBang(entry: BangEntry): ResolvedSearchApp? =
        SearchableApps.appForBang(apps, entry)

    private fun openEmptyBang(packageName: String, query: String) {
        val q = query.trim()
        if (q.isNotEmpty()) rememberSearch(packageName, q)
        runCatching { intents.searchInApp(packageName, "", emptyList()) }
        closeActionBox()
    }

    fun runBangInApp(app: ResolvedSearchApp, query: String) {
        if (query.isBlank()) {
            if (SocialSearch.emptySearch(app.app.packageName) != null) {
                intents.searchInApp(app.app.packageName, "", emptyList())
            } else {
                launchApp(app.app)
            }
            closeActionBox()
            return
        }
        runInlineAppSearch(app, query)
    }

    fun copySearchResult(text: String) {
        copyText(text)
        showToast(text)
    }

    /** One-shot `!yt cats` — the installed app when it is on the phone. */
    private fun runInlineAppSearch(app: ResolvedSearchApp, query: String) {
        val agent = com.madlauncher.action.AiAgents.forPackage(app.app.packageName)
        if (agent != null) {
            val installed = resolveInstalledAi(agent)
            if (installed != null) askAi(installed, query) else openAiAskInBrowser(agent, query)
            return
        }
        val result = runCatching {
            intents.searchInApp(
                packageName = app.app.packageName,
                query = query,
                urls = app.def.urlsFor(query),
                assisted = app.def.assistedSearch,
                searchComponent = app.searchComponent,
            )
        }.getOrDefault(SearchInAppResult.Failed)
        when (result) {
            is SearchInAppResult.AssistedClipboard ->
                showToast("Copied \"$query\" — paste into ${app.def.displayName} search")
            is SearchInAppResult.Failed ->
                showToast("Couldn't search in ${app.def.displayName}")
            else -> Unit
        }
        closeActionBox()
    }

    fun pickNotesApp(app: InstalledActionApp, text: String) {
        val body = text.ifBlank { actionQuery }.trim()
        if (body.isBlank()) {
            showToast("Type a note first")
            return
        }
        runCatching { intents.createNoteInApp(app, body) }
            .onFailure { showToast("Couldn't open ${app.name}") }
        showToast("Note in ${app.name}")
        closeActionBox()
    }

    fun pickAddContactApp(app: InstalledActionApp, details: String) {
        val raw = details.ifBlank { actionQuery }.trim()
        val (name, phone) = ContactInsertParser.parse(raw)
        if (!ActionApps.isReliableContactInsert(app.packageName)) {
            showToast("${app.name} can't add contacts — use the Contacts app")
            return
        }
        runCatching { intents.insertContact(app, name, phone) }
            .onFailure { showToast("Couldn't open ${app.name}") }
        closeActionBox()
    }

    fun pickCallApp(kind: ActionAppKind, app: InstalledActionApp, query: String) {
        searchScope = null
        composeKind = kind
        composeApp = app
        composeContact = null
        callContactQuery = query.trim()
        recipientQuery = ""
        actionQuery = ""
        RecipientHistory.mergeFromNotifs(store, notifSource)
        refreshContacts()
    }

    fun callContact(contact: ContactEntry, video: Boolean) {
        val app = composeApp ?: return
        val result = runCatching {
            if (video) intents.videoCall(app, contact) else intents.voiceCall(app, contact)
        }.getOrElse {
            showToast("Couldn't call via ${app.name}")
            closeActionBox()
            return
        }
        when (result) {
            CallResult.Started -> showToast("Calling ${contact.name} via ${app.name}")
            CallResult.Automating -> showToast("Starting call in ${app.name}…")
            CallResult.OpenedThread -> showToast("Opened ${app.name} — tap call there")
            CallResult.Failed -> showToast("Calls via ${app.name} aren't supported")
        }
        if (result != CallResult.Failed) closeActionBox()
    }

    fun pickApp(kind: ActionAppKind, app: InstalledActionApp) {
        if (kind == ActionAppKind.Social) {
            openSocialComposer(app)
            return
        }
        searchScope = null
        composeKind = kind
        composeApp = app
        composeContact = null
        val cmd = command
        when (cmd) {
            is ActionCommand.ChatPick -> recipientQuery = cmd.filter.trim()
            is ActionCommand.Call -> callContactQuery = cmd.query.trim()
            is ActionCommand.VideoCall -> callContactQuery = cmd.query.trim()
            else -> Unit
        }
        actionQuery = ""
        RecipientHistory.mergeFromNotifs(store, notifSource)
        when (kind) {
            ActionAppKind.Messaging, ActionAppKind.Email, ActionAppKind.Social,
            ActionAppKind.VoiceCall, ActionAppKind.VideoCall,
            -> {
                if (kind == ActionAppKind.Messaging || kind == ActionAppKind.Email) refreshContacts()
            }
            ActionAppKind.Nav, ActionAppKind.Ai, ActionAppKind.Notes, ActionAppKind.Translator,
            ActionAppKind.Contacts, ActionAppKind.Game,
            -> Unit
        }
    }

    private fun announcePost(app: InstalledActionApp, result: PostResult, composerOnly: Boolean) {
        val browserPost = allowsBrowser(app.packageName, SocialBrowserApps.BrowserCommand.POST)
        when (result) {
            PostResult.Started -> showToast(
                if (browserPost) "Opening ${app.name} in the browser"
                else if (composerOnly) "Opening ${app.name}"
                else "Post in ${app.name}",
            )
            PostResult.Automating -> {
                showToast("Opening ${app.name} composer…")
                LauncherCommands.suppressHomeBriefly()
                if (composerOnly) MadApp.instance.deferLauncherToBack()
            }
            PostResult.PasteManual -> showToast(
                if (browserPost) "Opening ${app.name} in the browser — text copied"
                else if (composerOnly) "Opened ${app.name} — tap the composer"
                else "Copied — paste in ${app.name} (Meta blocks filling from MAD)",
            )
            PostResult.NotWorking ->
                showToast("${app.name} posts aren't available in the app yet")
            PostResult.Failed -> showToast(
                if (composerOnly) "Couldn't open ${app.name}"
                else "Couldn't post to ${app.name}",
            )
        }
        if (result != PostResult.Failed && result != PostResult.NotWorking) closeActionBox()
    }

    fun openSocialComposer(app: InstalledActionApp) {
        if (!FriendlyApps.canPost(app.packageName)) {
            launchActionApp(app)
            return
        }
        val result = runCatching { intents.openComposer(app) }.getOrElse { PostResult.Failed }
        announcePost(app, result, composerOnly = true)
    }

    fun pickAtApp(app: InstalledActionApp) {
        if (SocialInbox.hasInbox(app.packageName)) {
            launchActionApp(app)
            return
        }
        if (openMessagingInBrowser(app)) return
        val kind = if (actionApps.find(ActionAppKind.Email, app.packageName) != null) {
            ActionAppKind.Email
        } else {
            ActionAppKind.Messaging
        }
        pickApp(kind, app)
    }

    fun openSocialInbox(app: InstalledActionApp) {
        when (SocialInbox.open(getApplication(), app.packageName)) {
            InboxOpenResult.Opened -> {
                showToast("Messages in the browser")
                LauncherCommands.suppressHomeBriefly()
                MadApp.instance.deferLauncherToBack()
                closeActionBox()
            }
            InboxOpenResult.NotWorking ->
                showToast("Messages in ${app.name} aren't available in the app yet")
            InboxOpenResult.Failed ->
                showToast("Couldn't open messages in the browser")
        }
    }

    private fun openMessagingInBrowser(app: InstalledActionApp): Boolean {
        if (!allowsBrowser(app.packageName, SocialBrowserApps.BrowserCommand.MSG)) return false
        val url = SocialInbox.webUrl(app.packageName)
            ?: SocialBrowserApps.webUrl(app.packageName, appearanceSettings.customBrowserApps)
        if (url == null) {
            showToast("${app.name} has no website chat")
            return true
        }
        val ok = ReusedBrowser.open(getApplication(), url)
        if (ok) {
            showToast("Opening ${app.name} in the browser")
            LauncherCommands.suppressHomeBriefly()
            MadApp.instance.deferLauncherToBack()
            closeActionBox()
        } else {
            showToast("Couldn't open ${app.name} in the browser")
        }
        return true
    }

    fun tapFilterApp(kind: ActionAppKind, app: InstalledActionApp) {
        if (SocialInbox.hasInbox(app.packageName)) {
            launchActionApp(app)
            return
        }
        if ((kind == ActionAppKind.Messaging || kind == ActionAppKind.Email) &&
            browserMode(app.packageName) == SocialBrowserApps.BrowserMode.ON &&
            openMessagingInBrowser(app)
        ) {
            return
        }
        launchActionApp(app)
    }

    /** Symbol-filter tap: open the app as if Enter on a common-app shortcut. */
    fun launchActionApp(app: InstalledActionApp) {
        val launchable = apps.firstOrNull { it.packageName == app.packageName }
        if (launchable != null) {
            launchApp(launchable)
            closeActionBox()
            return
        }
        val ctx = getApplication<Application>()
        val intent = ctx.packageManager.getLaunchIntentForPackage(app.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (intent != null) {
            runCatching { ctx.startActivity(intent) }
                .onSuccess { closeActionBox() }
                .onFailure { showToast("Couldn't open ${app.name}") }
        } else {
            showToast("Couldn't open ${app.name}")
        }
    }

    /** Symbol-filter long-press: the same Space addon as `gm ` / `wa `. */
    fun spaceActionForFilter(kind: ActionAppKind, app: InstalledActionApp) {
        actionQuery = ""
        when (kind) {
            ActionAppKind.Messaging, ActionAppKind.Email -> {
                if (SocialInbox.hasInbox(app.packageName)) {
                    launchActionApp(app)
                } else {
                    pickAtApp(app)
                }
                return
            }
            ActionAppKind.Social -> {
                openSocialComposer(app)
                return
            }
            else -> Unit
        }
        val shortcut = CommonAppShortcuts.byPackage(app.packageName)
        if (shortcut != null) {
            beginCommonAddon(shortcut)
            return
        }
        when (kind) {
            ActionAppKind.VoiceCall -> pickCallApp(ActionAppKind.VoiceCall, app, "")
            ActionAppKind.VideoCall -> pickCallApp(ActionAppKind.VideoCall, app, "")
            ActionAppKind.Ai -> {
                composeKind = ActionAppKind.Ai
                composeApp = app
                actionQuery = ""
            }
            else -> launchActionApp(app)
        }
    }

    /** `@ ` / `# ` / `: ` / `* ` / `? ` — Space addon on the first app in the edited list. */
    private fun commitSymbolFirstApp(symbol: String) {
        val kind = when (symbol) {
            "@" -> ActionAppKind.Messaging
            "#" -> ActionAppKind.VoiceCall
            ":", "：" -> ActionAppKind.Social
            "*" -> ActionAppKind.VideoCall
            "?" -> ActionAppKind.Ai
            else -> return
        }
        val apps = when (symbol) {
            "@" -> installedForAt("")
            ":", "：" -> postApps("")
            else -> installedFor(kind, "")
        }
        val app = apps.firstOrNull()
        if (app == null) {
            showToast("No apps for that command")
            actionQuery = ""
            return
        }
        val resolvedKind = if (symbol == "@" && actionApps.find(ActionAppKind.Email, app.packageName) != null) {
            ActionAppKind.Email
        } else {
            kind
        }
        spaceActionForFilter(resolvedKind, app)
    }

    private fun launchOrPromptFilter(
        apps: List<InstalledActionApp>,
        empty: String,
        pick: String,
    ) {
        when {
            apps.size == 1 -> launchActionApp(apps.first())
            apps.isEmpty() -> showToast(empty)
            else -> showToast(pick)
        }
    }

    fun installedForAt(filter: String): List<InstalledActionApp> {
        val seen = linkedSetOf<String>()
        return buildList {
            installedFor(ActionAppKind.Messaging, filter).forEach { app ->
                if (seen.add(app.packageName)) add(app)
            }
            installedFor(ActionAppKind.Email, filter).forEach { app ->
                if (seen.add(app.packageName)) add(app)
            }
            installedFor(ActionAppKind.Social, filter).forEach { app ->
                if (SocialInbox.hasInbox(app.packageName) && seen.add(app.packageName)) add(app)
            }
        }
    }

    fun pickContact(contact: ContactEntry) {
        val app = composeApp
        val kind = composeKind
        if (app != null && (kind == ActionAppKind.Messaging || kind == ActionAppKind.Email)) {
            openConversationNow(app, contact)
            return
        }
        composeContact = contact
        actionQuery = ""
        recipientQuery = ""
        callContactQuery = ""
    }

    private fun openConversationNow(app: InstalledActionApp, contact: ContactEntry) {
        val result = runCatching { intents.openConversation(app, contact) }
            .getOrDefault(com.madlauncher.action.OpenConversationResult.Failed)
        when (result) {
            com.madlauncher.action.OpenConversationResult.Automating -> {
                showToast("Finding ${contact.name} in ${app.name}…")
                LauncherCommands.suppressHomeBriefly(5_000L)
                MadApp.instance.deferLauncherToBack()
                closeActionBox()
            }
            com.madlauncher.action.OpenConversationResult.AssistedClipboard -> {
                showToast("Copied \"${contact.name}\" — paste into ${app.name} search")
                LauncherCommands.suppressHomeBriefly()
                MadApp.instance.deferLauncherToBack()
                closeActionBox()
            }
            com.madlauncher.action.OpenConversationResult.Opened -> {
                val where = if (
                    contact.name.isBlank() &&
                    SocialInbox.hasInbox(app.packageName) &&
                    allowsBrowser(app.packageName, SocialBrowserApps.BrowserCommand.MSG)
                ) {
                    "the browser"
                } else {
                    app.name
                }
                showToast("Opening ${contact.name} in $where")
                LauncherCommands.suppressHomeBriefly()
                MadApp.instance.deferLauncherToBack()
                closeActionBox()
            }
            com.madlauncher.action.OpenConversationResult.Failed -> {
                if (
                    SocialInbox.hasInbox(app.packageName) &&
                    !allowsBrowser(app.packageName, SocialBrowserApps.BrowserCommand.MSG)
                ) {
                    showToast("Messages in ${app.name} aren't available in the app yet")
                } else {
                    showToast("Couldn't open ${contact.name} in ${app.name}")
                }
            }
        }
    }

    /** `&` flow: contact picked → next pick message/call app. */
    fun pickLookupContact(contact: ContactEntry) {
        contactLookupActive = true
        composeApp = null
        composeKind = null
        composeContact = contact
        actionQuery = ""
        recipientQuery = ""
        callContactQuery = ""
    }

    /**
     * After Call/Message: open the contact in the chosen app.
     */
    fun pickLookupActionApp(app: InstalledActionApp, call: Boolean) {
        val contact = composeContact ?: return
        val wantCall = call || composeKind == ActionAppKind.VoiceCall
        if (wantCall) {
            composeKind = ActionAppKind.VoiceCall
            composeApp = app
            val result = runCatching { intents.voiceCall(app, contact) }.getOrElse { CallResult.Failed }
            when (result) {
                CallResult.Started -> showToast("Calling ${contact.name} via ${app.name}")
                CallResult.Automating -> showToast("Starting call in ${app.name}…")
                CallResult.OpenedThread -> showToast("Opened ${app.name} — tap call there")
                CallResult.Failed -> showToast("Couldn't call ${contact.name} via ${app.name}")
            }
            if (result != CallResult.Failed) closeActionBox()
            return
        }
        val kind = if (actionApps.find(ActionAppKind.Email, app.packageName) != null) {
            ActionAppKind.Email
        } else {
            ActionAppKind.Messaging
        }
        composeKind = kind
        composeApp = app
        actionQuery = ""
        recipientQuery = ""
        contactLookupActive = false
        openConversationNow(app, contact)
    }

    fun clearCompose() {
        composeApp = null
        composeKind = null
        composeContact = null
        contacts = emptyList()
        callContactQuery = ""
        recipientQuery = ""
        contactLookupActive = false
        calcMode = false
        spaceAddon = null
        spaceShortcutId = null
        stickyCompose = false
        pendingUserShortcutPkg = null
        translateFromCode = null
        translateToCode = null
    }

    fun dispatchMessage(app: InstalledActionApp, contact: ContactEntry, body: String) {
        val result = runCatching { intents.sendMessage(app, contact, body) }
            .getOrElse { SendMessageResult.Failed(it.message ?: "Send failed") }
        when (result) {
            SendMessageResult.OpenedComposer -> {
                showToast("Opened ${app.name} — tap Send there")
                closeActionBox()
            }
            SendMessageResult.Automating -> {
                showToast("Pasting in ${app.name}…")
                LauncherCommands.suppressHomeBriefly()
                closeActionBox()
            }
            is SendMessageResult.Failed -> showToast(result.reason)
        }
    }

    fun onContactsPermission(granted: Boolean) {
        contactsAllowed = granted
        if (granted) refreshContacts()
    }

    fun refreshContacts() {
        val app = composeApp
        val kind = composeKind
        val cmd = command
        val typed = actionQuery.trim()
        val filter = when {
            composeContact != null -> ""
            composeKind == ActionAppKind.VoiceCall || composeKind == ActionAppKind.VideoCall -> {
                callContactQuery.ifBlank { typed }.ifBlank {
                    when (cmd) {
                        is ActionCommand.Call -> cmd.query
                        is ActionCommand.VideoCall -> cmd.query
                        else -> ""
                    }
                }
            }
            else -> recipientQuery.ifBlank { typed }.ifBlank {
                when (cmd) {
                    is ActionCommand.ChatPick -> cmd.filter
                    is ActionCommand.ContactLookup -> cmd.filter
                    else -> ""
                }
            }
        }
        val emails = kind == ActionAppKind.Email
        contactsSyncing = true
        viewModelScope.launch {
            MessagingAppRegistry.refresh(getApplication(), actionApps)
            if (SmsInboxMonitor.hasReadSms(getApplication())) {
                SmsInboxMonitor.refresh(getApplication())
            }
            val merged = RecipientPicker.load(
                contactsRepo = contactsRepo,
                store = store,
                notifs = notifSource,
                packageName = app?.packageName,
                query = filter,
                emails = emails,
            )
            contacts = merged
            contactsAllowed = contactsRepo.hasPermission()
            contactsSyncing = false
        }
    }

    fun pinCurrency() {
        val request = LiveRates.currencyRequest(actionQuery.trim().removeSuffix("=").trim())
        if (request == null) {
            showToast("Type an amount and two currencies")
            return
        }
        if (boxedConversions.none { it.code == request.to } && boxedConversions.size >= 3) {
            showToast("3 conversions already")
            return
        }
        val epoch = ++conversionEpoch
        viewModelScope.launch {
            val hit = withContext(Dispatchers.IO) { LiveRates.currency(request.query) }
            if (hit == null || hit.text.isBlank()) {
                showToast("Couldn't convert")
                return@launch
            }
            if (epoch != conversionEpoch) return@launch
            val row = BoxedConversion(
                code = request.to,
                label = conversionLabel(request.amount, request.from, request.to),
                text = hit.text,
            )
            conversionEpoch++
            val index = boxedConversions.indexOfFirst { it.code == request.to }
            boxedConversions = if (index >= 0) {
                boxedConversions.toMutableList().also { it[index] = row }
            } else {
                boxedConversions + row
            }
        }
    }

    private fun consumeCurrencyEquals(value: String): Boolean {
        val trimmed = value.trim()
        if (trimmed.length < 2 || !trimmed.endsWith("=")) return false
        val body = trimmed.removeSuffix("=").trim()
        if (LiveRates.currencyRequest(body) == null) return false
        actionQuery = body
        pinCurrency()
        scheduleInstantAnswer(body)
        return true
    }

    private fun conversionLabel(amount: Double, from: String, to: String): String {
        val number = if (amount % 1.0 == 0.0) amount.toLong().toString() else amount.toString()
        return "$number $from → $to"
    }

    fun continueWithAnswer() {
        val next = instantAnswer?.continueValue?.takeIf { it.isNotBlank() } ?: return
        calcMode = true
        onQueryChange(next)
    }

    private fun continueInstant(value: String): String? {
        val card = instantAnswer ?: return null
        val next = card.continueValue?.takeIf { it.isNotBlank() } ?: return null
        val trimmed = value.trim()
        if (trimmed == "=") return next
        if (!trimmed.endsWith("=")) return null
        val base = trimmed.removeSuffix("=").trim()
        if (base.equals(card.heading.trim(), ignoreCase = true)) return next
        return null
    }

    fun evaluateCalc() {
        calcMode = true
        val q = actionQuery.trimEnd()
        if (q.isEmpty()) return
        onQueryChange(if (q.endsWith("=")) q else "$q=")
    }

    fun typeCalcKey(token: String) {
        calcMode = true
        when (token) {
            "=" -> evaluateCalc()
            "⌫" -> if (actionQuery.isNotEmpty()) onQueryChange(actionQuery.dropLast(1))
            else -> onQueryChange(actionQuery + token)
        }
    }

    /** Put a spoken phrase into the Action Box and run it (e.g. "one" → `1`, "message mom" → `msg+mom`). */
    fun applyVoiceCommand(spoken: String) {
        val normalized = com.madlauncher.action.VoiceCommandNormalizer.normalize(spoken)
        if (normalized.isBlank()) return
        onQueryChange(normalized)
        runPrimaryAction()
    }

    fun onQueryChange(value: String) {
        // Some keyboards insert a space after "!". That space only means "show bangs".
        val typed = if (value.matches(Regex("^!\\s+$"))) "!" else value
        commandPickerOpen = false
        commandFolder = null
        if (composeApp != null || composeKind != null || composeContact != null ||
            stickyCompose || calcMode || contactLookupActive || spaceAddon != null ||
            pendingUserShortcutPkg != null
        ) {
            clearCompose()
        }
        actionQuery = typed
        instantAnswer = null
        personSheet = null
        if (isTypedSearch(typed) || searchScope != null || bangScope != null) {
            instantAnswerJob?.cancel()
        } else {
            scheduleInstantAnswer(typed)
        }
        schedulePeople(typed)
    }

    private fun scheduleInstantAnswer(query: String) {
        instantAnswerJob?.cancel()
        if (!InstantAnswerClient.shouldLookup(query)) {
            instantAnswer = null
            return
        }
        if (!appearanceSettings.instantAnswerCardsEnabled) {
            instantAnswer = InstantModules.localAnswer(query)
            return
        }
        instantAnswerJob = viewModelScope.launch {
            delay(380)
            if (actionQuery.trim() != query.trim()) return@launch
            val hit = withContext(Dispatchers.IO) {
                val place = DevicePlaceFinder.current(getApplication(), grants.location)
                LiveRates.priceCountry = place.country
                LiveRates.priceLabel = place.label.ifBlank { place.countryName }
                LiveRates.useDuckDuckGo =
                    appearanceSettings.webSearchEngine == WebSearchEngine.DUCKDUCKGO
                InstantAnswerClient.fetch(query)
            }
            if (actionQuery.trim() == query.trim()) {
                instantAnswer = hit
                refreshBoxedConversions(query)
            }
        }
    }

    private fun refreshBoxedConversions(query: String) {
        val request = LiveRates.currencyRequest(query) ?: return
        viewModelScope.launch {
            val pins = boxedConversions
            val epoch = conversionEpoch
            if (pins.isEmpty()) return@launch
            val rows = withContext(Dispatchers.IO) {
                pins.map { row ->
                    val rewritten = "${trimAmount(request.amount)} ${request.from.lowercase()} to ${row.code.lowercase()}"
                    val hit = LiveRates.currency(rewritten)
                    if (hit == null || hit.text.isBlank()) {
                        row
                    } else {
                        row.copy(
                            label = conversionLabel(request.amount, request.from, row.code),
                            text = hit.text,
                        )
                    }
                }
            }
            if (epoch != conversionEpoch) return@launch
            if (LiveRates.currencyRequest(actionQuery) != null) boxedConversions = rows
        }
    }

    private fun trimAmount(amount: Double): String =
        if (amount % 1.0 == 0.0) amount.toLong().toString() else amount.toString()

    fun openInstantAnswer() {
        val url = instantAnswer?.url?.trim().orEmpty()
        if (url.isNotBlank()) {
            runCatching {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                getApplication<Application>().startActivity(intent)
            }
            closeActionBox()
            return
        }
        runPrimaryAction()
    }

    fun pinTranslation() {
        val parsed = parsedTranslate(actionQuery)
        val code = parsed.toCode ?: translateToCode
        val source = parsed.text.trim()
        if (source.isBlank()) {
            showToast("Type text to translate first")
            return
        }
        if (code.isNullOrBlank()) {
            showToast("Pick a language")
            return
        }
        if (boxedTranslations.none { it.code == code } && boxedTranslations.size >= 3) {
            showToast("3 translations already")
            return
        }
        pinRequestedCode = code
        scheduleTranslatePreview(source, parsed.fromCode, code)
    }

    private fun consumeTranslateEquals(value: String): Boolean {
        val trimmed = value.trim()
        if (trimmed.length < 2 || !trimmed.endsWith("=")) return false
        val body = trimmed.removeSuffix("=").trimEnd()
        val inTranslate = composeKind == ActionAppKind.Translator ||
            CommandDetector.detect(body) is ActionCommand.Translate ||
            CommandDetector.detect(trimmed) is ActionCommand.Translate
        if (!inTranslate) return false
        actionQuery = body
        pinTranslation()
        return true
    }

    fun scheduleTranslatePreview(text: String, fromCode: String?, toCode: String?) {
        translatePreviewJob?.cancel()
        val trimmed = text.trim()
        if (trimmed.isBlank()) {
            translatePreview = null
            translatePreviewBusy = false
            boxedTranslations = emptyList()
            pinRequestedCode = null
            return
        }
        val pins = boxedTranslations
        translatePreviewBusy = true
        translatePreviewJob = viewModelScope.launch {
            delay(280)
            val shown = withContext(Dispatchers.IO) {
                LiveRates.translate(trimmed, fromCode, toCode)
            }
            val refreshed = pins.map { pin ->
                if (pin.code == toCode && !shown.isNullOrBlank()) {
                    pin.copy(text = shown)
                } else {
                    val updated = withContext(Dispatchers.IO) {
                        LiveRates.translate(trimmed, fromCode, pin.code)
                    }
                    if (updated.isNullOrBlank()) pin else pin.copy(text = updated)
                }
            }
            translatePreview = shown
            var nextPins = refreshed
            val pinCode = pinRequestedCode
            if (pinCode != null && pinCode == toCode && !shown.isNullOrBlank()) {
                val label = TranslateCommandParser.label(pinCode) ?: pinCode
                val row = BoxedTranslation(pinCode, label, shown)
                val index = nextPins.indexOfFirst { it.code == pinCode }
                nextPins = if (index >= 0) {
                    nextPins.toMutableList().also { it[index] = row }
                } else {
                    nextPins + row
                }
                pinRequestedCode = null
            }
            if (pinCode != null && pinCode == toCode && shown.isNullOrBlank()) {
                pinRequestedCode = null
                showToast("Couldn't translate")
            }
            boxedTranslations = nextPins
            translatePreviewBusy = false
        }
    }

    fun copyTranslatePreview() {
        val text = translatePreview?.trim().orEmpty()
        if (text.isBlank()) {
            showToast("Translating…")
            return
        }
        copyText(text)
        showToast("Copied")
    }

    fun setOfflineModule(id: String, enabled: Boolean) {
        if (offlineModuleBusy != null) return
        if (!enabled) {
            saveOfflineModules(offlineModules - id)
            return
        }
        when (id) {
            OfflinePack.CURRENCY -> downloadCurrencyModule()
            else -> saveOfflineModules(offlineModules + id)
        }
    }

    private fun saveOfflineModules(ids: Set<String>) {
        val cleaned = ids - "translate"
        offlineModules = cleaned
        store.offlineModuleIds = cleaned
        store.offlinePackReady = OfflinePack.CURRENCY in cleaned
        offlinePackReady = store.offlinePackReady
        applyOfflineModules()
    }

    private fun applyOfflineModules() {
        InstantModules.enabledIds = offlineModules
        LiveRates.offlineRatesJson = store.offlineCurrencyJson
            .takeIf { OfflinePack.CURRENCY in offlineModules && it.isNotBlank() }
    }

    private fun downloadCurrencyModule() {
        offlineModuleBusy = OfflinePack.CURRENCY
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) { OfflinePack.download(getApplication()) }
            offlineModuleBusy = null
            saved.onSuccess { pack ->
                store.offlineCurrencyJson = pack.currencyJson
                saveOfflineModules(offlineModules + OfflinePack.CURRENCY)
                showToast("Currency rates saved")
            }.onFailure {
                showToast(it.message ?: "Couldn't download currency rates")
            }
        }
    }

    private fun isRecipientPickStep(): Boolean {
        if (composeApp == null || composeContact != null) return false
        return composeKind == ActionAppKind.Messaging ||
            composeKind == ActionAppKind.Email ||
            composeKind == ActionAppKind.VoiceCall ||
            composeKind == ActionAppKind.VideoCall
    }

    private fun tryPickRecipientFromQuery(): Boolean {
        if (!isRecipientPickStep()) return false
        val q = actionQuery.trim()
        if (q.isBlank()) {
            showToast("Pick a recent conversation")
            return true
        }
        val app = composeApp ?: return true
        val kind = composeKind ?: return true
        val filter = when (kind) {
            ActionAppKind.VoiceCall, ActionAppKind.VideoCall -> callContactQuery.ifBlank { q }
            else -> recipientQuery.ifBlank { q }
        }
        val matches = runBlocking {
            RecipientPicker.load(
                contactsRepo = contactsRepo,
                store = store,
                notifs = notifSource,
                packageName = app.packageName,
                query = filter,
                emails = kind == ActionAppKind.Email,
            )
        }
        contacts = matches
        val match = matches.firstOrNull()
        if (match == null) {
            showToast(if (contactsRepo.hasPermission()) "No matches in ${app.name} or phone contacts" else "No recent conversations in ${app.name}")
            return true
        }
        when (kind) {
            ActionAppKind.VoiceCall -> callContact(match, video = false)
            ActionAppKind.VideoCall -> callContact(match, video = true)
            else -> pickContact(match)
        }
        return true
    }

    fun runPrimaryAction() {
        eatActionEnter = true
        val q = actionQuery.trim()
        val scope = searchScope
        val bang = bangScope
        if (scope != null) {
            if (q.isNotEmpty()) searchInScope()
            return
        }
        if (bang != null) {
            if (q.isNotEmpty()) runCatalogBang(bang, q)
            return
        }
        if (tryRunTypedSearch(q)) return
        val settings = matchingSettings(q)
        if (settings.size == 1) {
            openSettingsCommand(settings.first())
            return
        }
        val app = appNamed(q)
        if (app != null) {
            launchApp(app)
            closeActionBox()
            return
        }
        val onePerson = peopleHits.singleOrNull()
        if (onePerson != null && !q.startsWith("!")) {
            openPeopleHit(onePerson, forceChooser = false)
            return
        }
        if (q.isNotEmpty()) searchWeb(q)
    }

    /** abs, ls, and ss, plus all three when the query is "settings". */
    fun matchingSettings(query: String): List<String> {
        val q = query.trim().removePrefix("/").lowercase()
        if (q.length < 2) return emptyList()
        if (q.length >= 3 && "settings".startsWith(q)) return listOf("abs", "ls", "ss")
        return buildList {
            if ("abs".startsWith(q) || q.startsWith("actionbox") || q.startsWith("action box")) add("abs")
            if (q == "ls" || q.startsWith("launcher")) add("ls")
            if (q == "ss" || q.startsWith("system")) add("ss")
        }
    }

    fun openSettingsCommand(id: String) {
        when (id) {
            "abs" -> openActionBoxSettings()
            "ls" -> openHomeSettings()
            "ss" -> openSystemSettings()
        }
    }

    /** An installed app the typed text is trying to open, rather than search for. */
    private fun appNamed(query: String): LaunchableApp? {
        val q = query.trim()
        if (q.length < 2 || q.startsWith("!")) return null
        apps.firstOrNull {
            it.packageName != "com.madlauncher" &&
                it.packageName != "com.madlauncher.actionbox" &&
                it.label.equals(q, ignoreCase = true)
        }?.let { return it }
        val prefix = apps.filter {
            it.packageName != "com.madlauncher" &&
                it.packageName != "com.madlauncher.actionbox" &&
                it.label.startsWith(q, ignoreCase = true)
        }
        return prefix.singleOrNull()
    }

    private fun copyText(text: String) {
        val cm = getApplication<Application>().getSystemService(android.content.Context.CLIPBOARD_SERVICE)
            as? android.content.ClipboardManager ?: return
        cm.setPrimaryClip(android.content.ClipData.newPlainText("MAD calc", text))
    }

    fun confirmEmergency() {
        runCatching { intents.dial("911") }
        closeActionBox()
    }

    fun saveReminder(text: String) {
        runCatching { intents.setReminder(text) }
            .onSuccess { closeActionBox() }
            .onFailure { showToast(it.message ?: overlayString(R.string.toast_reminder_no_clock)) }
    }

    fun saveNote(text: String, floating: Boolean) {
        val body = text.trim().ifBlank { if (floating) "" else "Note" }
        val collapsed = floating && body.isNotBlank()
        val note = store.addNote(body, floating, collapsed = collapsed)
        notes = store.notes()
        floatingNote = if (floating) note else notes.lastOrNull { it.floating }
        if (floating) editingStickyId = if (collapsed) null else note.id
        if (floating && independentActionBox) {
            showToast("Use /n to note in an app")
            closeActionBox()
            return
        }
        showToast(if (floating) "Sticky note added" else "Note saved")
        closeActionBox()
    }

    fun createStickyAndEdit() {
        homeEditMode = false
        saveNote("", floating = true)
    }

    fun updateFloatingNoteText(text: String) {
        val id = floatingNote?.id ?: return
        store.updateNoteText(id, text)
        refreshFloatingNote(id)
    }

    fun updateFloatingNoteTitle(title: String) {
        val id = floatingNote?.id ?: return
        store.updateNote(id) { it.copy(title = title) }
        refreshFloatingNote(id)
    }

    fun setFloatingNoteCollapsed(collapsed: Boolean) {
        val id = floatingNote?.id ?: return
        if (collapsed) editingStickyId = null
        store.updateNote(id) { it.copy(collapsed = collapsed) }
        refreshFloatingNote(id)
    }

    fun setFloatingNoteLayout(x: Int, y: Int, edge: String?) {
        val id = floatingNote?.id ?: return
        store.updateNote(id) { it.copy(x = x, y = y, pinnedEdge = edge) }
        refreshFloatingNote(id)
    }

    fun addStickyImages(uris: List<android.net.Uri>) {
        val id = floatingNote?.id ?: return
        val ctx = getApplication<Application>()
        val paths = uris.mapNotNull { com.madlauncher.overlay.StickyNoteImages.copyFromUri(ctx, id, it) }
        if (paths.isEmpty()) return
        store.updateNote(id) { it.copy(imagePaths = it.imagePaths + paths) }
        refreshFloatingNote(id)
    }

    fun removeStickyImage(path: String) {
        val id = floatingNote?.id ?: return
        com.madlauncher.overlay.StickyNoteImages.delete(path)
        store.updateNote(id) { it.copy(imagePaths = it.imagePaths.filterNot { p -> p == path }) }
        refreshFloatingNote(id)
    }

    private fun refreshFloatingNote(id: String) {
        notes = store.notes()
        floatingNote = notes.find { it.id == id }
    }

    fun clearEditingSticky() {
        editingStickyId = null
    }

    fun dismissFloatingNote() {
        floatingNote?.let { store.dismissFloating(it.id) }
        floatingNote = null
        editingStickyId = null
        notes = store.notes()
    }

    fun saveEvent(title: String, date: String, time: String) {
        val whenLabel = listOf(date, time).filter { it.isNotBlank() }.joinToString(" ")
        store.addEvent(title, whenLabel)
        val begin = parseWhen(date, time)
        runCatching { intents.insertCalendar(title, begin, begin?.let { it + 3_600_000 }) }
        showToast("Event: $title")
        closeActionBox()
    }

    fun navigateWith(app: InstalledActionApp, destination: String) {
        if (destination.isBlank()) {
            showToast("Type a destination")
            return
        }
        runCatching { intents.navigate(app, destination) }
        closeActionBox()
    }

    private fun openAiAskInBrowser(agent: com.madlauncher.action.AiAgents.Agent, prompt: String) {
        val url = com.madlauncher.action.AiAgents.askUrl(agent, prompt)
        val opened = com.madlauncher.action.ReusedBrowser.open(app, url) ||
            runCatching {
                app.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(url))
                        .addCategory(Intent.CATEGORY_BROWSABLE)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
                true
            }.getOrDefault(false)
        if (opened) {
            showToast("Asking ${agent.label}")
            closeActionBox()
        } else {
            showToast("Couldn't open ${agent.label}")
        }
    }

    /** Prefer PackageManager over the drawer list — an agent can be installed but hidden. */
    private fun resolveInstalledAi(agent: com.madlauncher.action.AiAgents.Agent): InstalledActionApp? {
        for (pkg in agent.packages) {
            actionApps.resolvePackage(pkg)?.let { return it }
            actionApps.find(com.madlauncher.action.ActionAppKind.Ai, pkg)?.let { return it }
        }
        return null
    }

    fun askAi(app: InstalledActionApp, prompt: String) {
        val body = prompt.ifBlank { actionQuery }.trim()
        runCatching { intents.askAi(app, body) }
            .onSuccess {
                showToast(
                    if (body.isBlank()) "Opening ${app.name}"
                    else "Asking ${app.name}",
                )
                closeActionBox()
            }
            .onFailure { showToast("Couldn't open ${app.name}") }
    }

    fun systemDefaultPackage(kind: ActionAppKind): String? =
        DefaultCommandApps.packageFor(getApplication(), kind)

    fun commandAppEditorRows(kind: ActionAppKind): List<CommandAppEditorRow> {
        @Suppress("UNUSED_VARIABLE")
        val observe = actionBoxCommandsRev to apps
        val discovered = actionApps.installed(kind, "").toMutableList()
        store.commandExtra(kind.name).forEach { pkg ->
            if (kind == ActionAppKind.Contacts && !ActionApps.isReliableContactInsert(pkg)) return@forEach
            if (kind == ActionAppKind.Messaging && ActionApps.isCallerIdPackage(pkg)) return@forEach
            if (discovered.none { it.packageName == pkg }) {
                actionApps.resolvePackage(pkg)?.let { discovered.add(it) }
            }
        }
        if (kind == ActionAppKind.Contacts) {
            discovered.removeAll { !ActionApps.isReliableContactInsert(it.packageName) }
        } else if (kind == ActionAppKind.Messaging) {
            discovered.removeAll { ActionApps.isCallerIdPackage(it.packageName) }
        }
        val defaultPkg = systemDefaultPackage(kind)
            ?.takeIf { kind != ActionAppKind.Contacts || ActionApps.isReliableContactInsert(it) }
        if (defaultPkg != null && discovered.none { it.packageName == defaultPkg }) {
            actionApps.resolvePackage(defaultPkg)?.let { discovered.add(0, it) }
        }
        val preferred = store.commandPreferred(kind.name)
        val hidden = store.commandHidden(kind.name)
        val order = store.commandOrder(kind.name)
        val ranked = DefaultCommandApps.arrange(
            apps = discovered,
            defaultPackage = defaultPkg,
            preferredPackage = preferred,
            hidden = hidden,
            order = order,
            pinDefault = false,
        )
        return ranked.map { app ->
            CommandAppEditorRow(
                app = app,
                systemDefault = app.packageName == defaultPkg,
                preferred = app.packageName == preferred,
            )
        }
    }

    fun addCommandApp(kind: ActionAppKind, packageName: String) {
        if (kind == ActionAppKind.Contacts && !ActionApps.isReliableContactInsert(packageName)) return
        if (kind == ActionAppKind.Messaging && ActionApps.isCallerIdPackage(packageName)) return
        patchCommandMembership(kind, packageName, include = true)
        actionBoxCommandsRev++
    }

    fun removeCommandApp(kind: ActionAppKind, packageName: String) {
        patchCommandMembership(kind, packageName, include = false)
        actionBoxCommandsRev++
    }

    fun dropCommandApp(from: ActionAppKind, packageName: String, to: ActionAppKind, toIndex: Int) {
        if (from == to) {
            val order = commandAppEditorRows(from).map { it.app.packageName }.toMutableList()
            if (!order.remove(packageName)) return
            order.add(toIndex.coerceIn(0, order.size), packageName)
            store.setCommandOrder(from.name, order)
            actionBoxCommandsRev++
            return
        }
        patchCommandMembership(from, packageName, include = false)
        patchCommandMembership(to, packageName, include = true)
        val dest = commandAppEditorRows(to).map { it.app.packageName }.toMutableList()
        dest.remove(packageName)
        dest.add(toIndex.coerceIn(0, dest.size), packageName)
        store.setCommandOrder(to.name, dest)
        actionBoxCommandsRev++
    }

    private fun patchCommandMembership(kind: ActionAppKind, packageName: String, include: Boolean) {
        val extra = store.commandExtra(kind.name).toMutableList()
        val hidden = store.commandHidden(kind.name).toMutableSet()
        val order = store.commandOrder(kind.name).toMutableList()
        if (include) {
            if (extra.none { it == packageName }) extra.add(packageName)
            hidden.remove(packageName)
            if (order.none { it == packageName }) order.add(packageName)
        } else {
            extra.removeAll { it == packageName }
            hidden.add(packageName)
            order.removeAll { it == packageName }
            if (store.commandPreferred(kind.name) == packageName) {
                store.setCommandPreferred(kind.name, null)
            }
        }
        store.setCommandExtra(kind.name, extra)
        store.setCommandHidden(kind.name, hidden)
        store.setCommandOrder(kind.name, order)
    }

    fun setPreferred(kind: ActionAppKind, packageName: String, announce: Boolean = true) {
        store.setCommandPreferred(kind.name, packageName)
        when (kind) {
            ActionAppKind.Messaging -> preferredMessaging = packageName
            ActionAppKind.Email -> preferredEmail = packageName
            ActionAppKind.Social -> preferredSocial = packageName
            ActionAppKind.Nav -> preferredNav = packageName
            else -> Unit
        }
        actionBoxCommandsRev++
        if (announce) showToast("Preferred app saved")
    }

    fun openListenerSettings() {
        runCatching { intents.openNotificationListenerSettings() }
    }

    fun listenerEnabled(): Boolean = grants.notificationListener || listenerConnected

    fun hasSubmittedSearchable(packageName: String): Boolean =
        packageName in store.submittedSearchablePackages

    fun searchableAppLists(): Pair<List<SpaceCapableApp>, List<LaunchableApp>> {
        val ctx = getApplication<Application>()
        val (ready, rest) = AppSpaceCapability.partition(ctx, apps, searchableApps, ctx.packageName)
        val friendly = ready.filter { FriendlyApps.canSearch(it.app.packageName) }
        val held = ready.filter { !FriendlyApps.canSearch(it.app.packageName) }.map { it.app }
        return friendly to (held + rest).distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
    }

    fun submitSearchableApp(app: LaunchableApp) {
        if (searchableSubmittingPkg != null) return
        if (hasSubmittedSearchable(app.packageName)) {
            showToast("Already sent ${app.label}")
            return
        }
        searchableSubmittingPkg = app.packageName
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val request = AppSpaceCapability.buildRequest(ctx, app, madVersionName())
            val result = FeedbackSubmitter.submitSearchableRequest(ctx, request)
            if (result.outcome == FeedbackSubmitter.SubmitOutcome.GITHUB_OK) {
                store.submittedSearchablePackages = store.submittedSearchablePackages + app.packageName
                searchableSubmitRev++
            }
            searchableSubmittingPkg = null
            showToast(result.message)
        }
    }

    fun submitHelpImprove(name: String, email: String, report: String) {
        if (helpImproveSending) return
        if (report.isBlank()) {
            showToast("Write an idea or bug report first")
            return
        }
        helpImproveSending = true
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val result = FeedbackSubmitter.submitHelpImprove(ctx, madVersionName(), name, email, report)
            helpImproveSending = false
            if (result.outcome == FeedbackSubmitter.SubmitOutcome.GITHUB_OK) {
                helpImproveThanks = true
            } else {
                showToast(result.message)
            }
        }
    }

    fun dismissHelpImproveThanks() {
        helpImproveThanks = false
    }

    private fun overlayString(id: Int, vararg args: Any): String {
        val ctx = getApplication<Application>()
        val template = LanguageOverlay.wrapGetString(ctx.resources, id) { ctx.getString(id) }
        return if (args.isEmpty()) template else String.format(template, *args)
    }

    fun showToast(message: String) {
        toast = message
        toastJob?.cancel()
        toastJob = viewModelScope.launch {
            delay(2200)
            if (toast == message) toast = null
        }
    }

    private fun parseWhen(date: String, time: String): Long? {
        if (date.isBlank() && time.isBlank()) return null
        val cal = Calendar.getInstance()
        val dateHit = Regex("(\\d{4})-(\\d{1,2})-(\\d{1,2})").find(date)
            ?: Regex("(\\d{1,2})/(\\d{1,2})").find(date)
        if (dateHit != null) {
            val g = dateHit.groupValues
            if (g.size >= 4) {
                cal.set(g[1].toInt(), g[2].toInt() - 1, g[3].toInt())
            } else {
                cal.set(Calendar.MONTH, g[1].toInt() - 1)
                cal.set(Calendar.DAY_OF_MONTH, g[2].toInt())
            }
        }
        val timeHit = Regex("(\\d{1,2}):(\\d{2})\\s*(am|pm)?", RegexOption.IGNORE_CASE).find(time)
        if (timeHit != null) {
            var hour = timeHit.groupValues[1].toInt()
            val minute = timeHit.groupValues[2].toInt()
            val ampm = timeHit.groupValues.getOrNull(3)?.lowercase(Locale.getDefault())
            if (ampm == "pm" && hour < 12) hour += 12
            if (ampm == "am" && hour == 12) hour = 0
            cal.set(Calendar.HOUR_OF_DAY, hour)
            cal.set(Calendar.MINUTE, minute)
        }
        return cal.timeInMillis
    }
}
