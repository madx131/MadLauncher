package com.madlauncher.systemui

import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.madlauncher.LauncherCommands
import com.madlauncher.MainActivity
import com.madlauncher.R
import com.madlauncher.a11y.MadAccessibilityService
import com.madlauncher.data.NavShortcutSlot
import com.madlauncher.notif.SystemShadeController

/** Runs a nav-bar shortcut from any screen. Launcher-only actions are handed to the home activity. */
object NavShortcutActions {
    fun launch(context: Context, slot: NavShortcutSlot) {
        val key = slot.launchKey()
        when {
            key == "mad-shade:notifications" || key == "mad-gesture:NOTIFICATIONS" -> {
                SystemShadeController.expandNotifications(context)
            }
            key == "mad-shade:quicksettings" || key == "mad-gesture:QUICK_SETTINGS" -> {
                SystemShadeController.expandQuickSettings(context)
            }
            key == "mad-gesture:LOCK_SCREEN" -> {
                val opened = MadAccessibilityService.instance
                    ?.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN) == true
                if (!opened) {
                    Toast.makeText(context, context.getString(R.string.shortcut_power_needs_access), Toast.LENGTH_SHORT).show()
                }
            }
            key == "mad-gesture:RECENTS" -> {
                val opened = MadAccessibilityService.instance
                    ?.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_RECENTS) == true
                if (!opened) handToLauncher(context, slot)
            }
            key == "mad-action:power" -> {
                val opened = MadAccessibilityService.instance
                    ?.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_POWER_DIALOG) == true
                if (!opened) {
                    Toast.makeText(context, context.getString(R.string.shortcut_power_needs_access), Toast.LENGTH_SHORT).show()
                }
            }
            key.startsWith("mad-action:timer") -> launchTimer(context, key.removePrefix("mad-action:timer:").toIntOrNull() ?: 0)
            key.startsWith("mad-action:alarm") -> {
                val parts = key.removePrefix("mad-action:alarm:").split(":")
                launchAlarm(context, parts.getOrNull(0)?.toIntOrNull(), parts.getOrNull(1)?.toIntOrNull())
            }
            slot.intentUri.isNotBlank() &&
                !key.startsWith("mad-folder") &&
                !key.startsWith("mad-settings:") &&
                !key.startsWith("mad-tool:") &&
                !key.startsWith("mad-bang:") &&
                !key.startsWith("user-command:") &&
                !key.startsWith("split:") -> {
                val intent = runCatching { Intent.parseUri(slot.intentUri, Intent.URI_INTENT_SCHEME) }.getOrNull()
                if (intent != null) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    runCatching { context.startActivity(intent) }
                }
            }
            else -> handToLauncher(context, slot)
        }
    }

    private fun handToLauncher(context: Context, slot: NavShortcutSlot) {
        LauncherCommands.suppressHomeBriefly()
        LauncherCommands.requestNav(
            action = slot.launchKey(),
            packageName = slot.packageName,
            intentUri = slot.intentUri,
            title = slot.title,
        )
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            .putExtra("navRun", "1")
        runCatching { context.startActivity(intent) }
    }

    private fun launchTimer(context: Context, seconds: Int) {
        val intent = Intent(android.provider.AlarmClock.ACTION_SET_TIMER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (seconds > 0) {
            intent.putExtra(android.provider.AlarmClock.EXTRA_LENGTH, seconds)
            intent.putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, true)
        }
        runCatching { context.startActivity(intent) }
    }

    private fun launchAlarm(context: Context, hour: Int?, minute: Int?) {
        val intent = Intent(android.provider.AlarmClock.ACTION_SET_ALARM).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (hour != null && minute != null) {
            intent.putExtra(android.provider.AlarmClock.EXTRA_HOUR, hour)
            intent.putExtra(android.provider.AlarmClock.EXTRA_MINUTES, minute)
        }
        runCatching { context.startActivity(intent) }
    }
}
