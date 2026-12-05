package com.madlauncher.platform

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.madlauncher.data.PermissionChecker

data class PlatformFixStep(
    val label: String,
    val intent: Intent?,
)

object PlatformHelp {
    fun featureTitle(feature: PlatformFeature): String = when (feature) {
        PlatformFeature.NOTIF_SHADE_MIRROR -> "Messages & System & apps mirror"
        PlatformFeature.NOTIF_BIDIRECTIONAL_SYNC -> "Dismiss sync with status bar"
        PlatformFeature.NOTIF_BADGES -> "App icon badges"
        PlatformFeature.QS_MIRROR -> "Quick Settings mirror"
        PlatformFeature.QS_TOGGLE_SYNC -> "Quick Settings toggles"
        PlatformFeature.NAV_SHORTCUT_OVERLAY -> "Nav bar shortcuts"
        PlatformFeature.SYSTEM_SHADE_EXPAND -> "Open system notification shade"
        PlatformFeature.SHORTCUT_MESSAGE -> "Message a person"
        PlatformFeature.SHORTCUT_PHONE_CALL -> "Phone call"
        PlatformFeature.SHORTCUT_OTHER_CALL -> "Calls in other apps"
    }

    fun statusLabel(status: FeatureStatus): String = when (status) {
        FeatureStatus.WORKING -> "Working"
        FeatureStatus.DEGRADED -> "Limited"
        FeatureStatus.UNAVAILABLE -> "Limitation"
        FeatureStatus.UNKNOWN -> "Needs setup"
        FeatureStatus.NOT_INSTALLED -> "Not installed"
    }

    fun explanation(feature: PlatformFeature, family: OemFamily, status: FeatureStatus): String {
        if (status == FeatureStatus.WORKING) {
            return "This feature is fully supported on your device."
        }
        if (status == FeatureStatus.NOT_INSTALLED) {
            return notInstalledExplanation(feature)
        }
        return when (feature) {
            PlatformFeature.NOTIF_SHADE_MIRROR -> when (family) {
                OemFamily.XIAOMI_HYPEROS, OemFamily.MIUI ->
                    "HyperOS may hide or re-post some alerts. MAD shows what the notification listener receives — it may not match the stock shade exactly."
                else ->
                    "Notification access must be enabled and the listener connected for a live mirror of the status bar."
            }
            PlatformFeature.NOTIF_BIDIRECTIONAL_SYNC ->
                "Dismiss or mark-read in MAD cancels the same shade key; swipe/open in the shade drops it in MAD. If a ROM ignores cancel (HyperOS, ColorOS, some EMUI), MAD snoozes that row only after cancel fails. A newer message still shows. Notification listener access is required."
            PlatformFeature.NOTIF_BADGES -> "Icon badges use notification access (Permissions & setup). Once that is granted, unread dots and counts work on this phone."
            PlatformFeature.QS_MIRROR -> "Quick Settings mirror reads the system tile list. Some ROMs block the setting."
            PlatformFeature.QS_TOGGLE_SYNC -> when (family) {
                OemFamily.XIAOMI_HYPEROS, OemFamily.MIUI ->
                    "Stock tiles (Wi‑Fi, sound, mobile data) often ignore status-bar clicks on HyperOS. MAD uses local toggles when possible."
                else -> "Toggles need permission to change settings or a working status-bar click path."
            }
            PlatformFeature.NAV_SHORTCUT_OVERLAY -> when (family) {
                OemFamily.XIAOMI_HYPEROS, OemFamily.MIUI ->
                    "Recents Clear all on HyperOS can remove overlay buttons. Accessibility must stay on; pin MAD in recents if buttons vanish."
                OemFamily.STOCK ->
                    "On MAD OS, nav shortcuts are owned by SystemUI as a system default — Accessibility is not required."
                else -> "Nav shortcuts need accessibility enabled and battery exemption."
            }
            PlatformFeature.SYSTEM_SHADE_EXPAND -> "Opening the stock shade from MAD may be limited on some OEM skins."
            PlatformFeature.SHORTCUT_MESSAGE ->
                "Allow Contacts in Permissions & setup so a shortcut can pick a person. The shortcut opens the chat. Nothing is sent until you tap Send in the app."
            PlatformFeature.SHORTCUT_PHONE_CALL ->
                "A phone shortcut opens the Phone app with the number. Install or enable Phone."
            PlatformFeature.SHORTCUT_OTHER_CALL ->
                "WhatsApp, Messenger, Telegram, and similar apps have no public call API. A message shortcut can still open the chat when the app allows it. Open the app itself to place a call there."
        }
    }

    private fun notInstalledExplanation(feature: PlatformFeature): String = when (feature) {
        PlatformFeature.SHORTCUT_PHONE_CALL ->
            "No Phone app on this device. A phone shortcut needs one."
        PlatformFeature.SHORTCUT_MESSAGE ->
            "No messaging or email apps installed. A message shortcut appears after you install one (Messages, WhatsApp, Gmail)."
        else ->
            "This isn't on the phone. MAD only lists it after the app is installed."
    }

    fun fixSteps(context: Context, feature: PlatformFeature, family: OemFamily): List<PlatformFixStep> {
        val pkg = context.packageName
        val pm = context.packageManager
        val steps = mutableListOf<PlatformFixStep>()

        when (feature) {
            PlatformFeature.NOTIF_SHADE_MIRROR,
            PlatformFeature.NOTIF_BIDIRECTIONAL_SYNC,
            PlatformFeature.NOTIF_BADGES,
            -> {
                steps += PlatformFixStep(
                    "Notification access",
                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),
                )
            }
            PlatformFeature.NAV_SHORTCUT_OVERLAY -> {
                if (!MadOsRuntime.isMadOs(context)) {
                    steps += PlatformFixStep(
                        "Accessibility",
                        PermissionChecker.accessibilitySettings(context),
                    )
                }
            }
            PlatformFeature.QS_MIRROR, PlatformFeature.QS_TOGGLE_SYNC -> Unit
            PlatformFeature.SYSTEM_SHADE_EXPAND -> Unit
            PlatformFeature.SHORTCUT_MESSAGE -> {
                steps += PlatformFixStep(
                    "Contacts",
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")),
                )
            }
            PlatformFeature.SHORTCUT_PHONE_CALL,
            PlatformFeature.SHORTCUT_OTHER_CALL,
            -> Unit
        }

        when (family) {
            OemFamily.XIAOMI_HYPEROS, OemFamily.MIUI -> {
                steps += PlatformFixStep("Autostart (Security app)", xiaomiAutostartIntent(pm, pkg))
                steps += PlatformFixStep("Battery: No restrictions", appDetailsIntent(pkg))
            }
            OemFamily.SAMSUNG -> {
                steps += PlatformFixStep("Sleeping apps exemption", samsungBatteryIntent(pm))
                steps += PlatformFixStep("App battery settings", appDetailsIntent(pkg))
            }
            else -> {
                steps += PlatformFixStep("Battery optimization", PermissionChecker.batteryRequest(context))
            }
        }

        if (feature == PlatformFeature.NAV_SHORTCUT_OVERLAY) {
            steps += PlatformFixStep("Battery optimization", PermissionChecker.batteryRequest(context))
        }

        return steps.distinctBy { it.label }
    }

    private fun appDetailsIntent(pkg: String): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))

    private fun xiaomiAutostartIntent(pm: android.content.pm.PackageManager, pkg: String): Intent {
        val intents = listOf(
            Intent().setClassName(
                "com.miui.securitycenter",
                "com.miui.permcenter.autostart.AutoStartManagementActivity",
            ),
            Intent().setClassName(
                "com.miui.securitycenter",
                "com.miui.permcenter.MainAcitivty",
            ),
        )
        return intents.firstOrNull { it.resolveActivity(pm) != null }
            ?: appDetailsIntent(pkg)
    }

    private fun samsungBatteryIntent(pm: android.content.pm.PackageManager): Intent? {
        val intent = Intent().setClassName(
            "com.samsung.android.lool",
            "com.samsung.android.sm.battery.ui.BatteryActivity",
        )
        return if (intent.resolveActivity(pm) != null) intent else null
    }
}
