package com.madlauncher.platform

import android.content.Context
import com.madlauncher.action.ActionAppKind
import com.madlauncher.action.ActionApps
import com.madlauncher.action.CallAppMode
import com.madlauncher.action.CallAppRegistry
import com.madlauncher.action.ContactReach
import com.madlauncher.action.InstalledActionApp
import com.madlauncher.data.PermissionChecker
import com.madlauncher.notif.NotificationHub

/**
 * Discovers which home shortcuts this device can actually run
 * (installed apps + permissions). Re-run after package install/update/uninstall.
 */
object ActionBoxCapabilityProbe {
    data class Result(
        val capabilities: Map<PlatformFeature, FeatureStatus>,
        /** Human-readable catalog for compatibility reports. */
        val catalogSummary: String,
    )

    fun probe(context: Context): Result {
        val apps = (context.applicationContext as? com.madlauncher.MadApp)?.actionApps
            ?: ActionApps(context)
        val grants = PermissionChecker.snapshot(context)
        val contacts = grants.contacts

        val messaging = apps.installed(ActionAppKind.Messaging)
        val email = apps.installed(ActionAppKind.Email)
        val voiceCall = CallAppRegistry.discover(context, CallAppMode.Voice, "", messaging)
        val dialerInstalled = voiceCall.any { ContactReach.isDialerPackage(it.packageName) }

        val caps = mutableMapOf<PlatformFeature, FeatureStatus>()
        caps[PlatformFeature.SHORTCUT_MESSAGE] = when {
            messaging.isEmpty() && email.isEmpty() -> FeatureStatus.NOT_INSTALLED
            !contacts -> FeatureStatus.DEGRADED
            else -> FeatureStatus.WORKING
        }
        caps[PlatformFeature.SHORTCUT_PHONE_CALL] = when {
            !dialerInstalled -> FeatureStatus.NOT_INSTALLED
            else -> FeatureStatus.WORKING
        }
        caps[PlatformFeature.SHORTCUT_OTHER_CALL] = FeatureStatus.UNAVAILABLE

        val catalog = buildString {
            appendLine("Message shortcuts: ${names(messaging)}")
            appendLine("Email: ${names(email)}")
            appendLine("Phone: ${if (dialerInstalled) "installed" else "missing"}")
            appendLine("Calls in other apps: not available")
            appendLine("Contacts permission: $contacts")
            appendLine("Notification access: ${grants.notificationListener} (connected=${NotificationHub.connected.value})")
            appendLine("Accessibility: ${grants.accessibility}")
        }.trim()

        return Result(caps, catalog)
    }

    private fun names(list: List<InstalledActionApp>): String =
        if (list.isEmpty()) "(none)" else list.joinToString { it.name }
}
