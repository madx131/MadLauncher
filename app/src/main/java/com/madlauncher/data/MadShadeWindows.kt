package com.madlauncher.data

import com.madlauncher.platform.PlatformFeature

/**
 * Notifications and Quick Settings always use the system shade.
 * System & apps actions from the retired windows are remapped.
 */
object MadShadeWindows {
    val experimentalFeatures: Set<PlatformFeature> = setOf(
        PlatformFeature.NOTIF_SHADE_MIRROR,
        PlatformFeature.NOTIF_BIDIRECTIONAL_SYNC,
        PlatformFeature.QS_MIRROR,
        PlatformFeature.QS_TOGGLE_SYNC,
    )

    fun gestureActions(experimental: Boolean): List<GestureActionId> =
        if (experimental) {
            GestureActionId.entries
        } else {
            GestureActionId.entries.filter { it != GestureActionId.SYSTEM_APPS }
        }

    fun navKinds(experimental: Boolean): List<NavShortcutKind> =
        if (experimental) {
            NavShortcutKind.entries
        } else {
            NavShortcutKind.entries.filter { it != NavShortcutKind.SYSTEM_APPS }
        }

    fun sanitize(settings: AppearanceSettings): AppearanceSettings {
        val gestures = settings.gestures.mapValues { (_, action) ->
            if (action == GestureActionId.SYSTEM_APPS) GestureActionId.NOTIFICATIONS else action
        }
        val slots = settings.navShortcutSlots.filter { it.kind != NavShortcutKind.SYSTEM_APPS }
        return settings.copy(
            experimentalMadWindows = false,
            gestures = gestures,
            navShortcutSlots = NavShortcutPlacements.normalize(slots),
        )
    }
}
