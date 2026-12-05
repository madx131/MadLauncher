package com.madlauncher.data

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.service.wallpaper.WallpaperService

/** Wallpaper apps the long-press menu can hand off to. */
object WallpaperTargets {
    data class Target(
        val label: String,
        val packageName: String,
        val icon: Drawable?,
        val intent: Intent,
    )

    fun still(context: Context): List<Target> {
        val pm = context.packageManager
        val self = context.packageName
        return queryActivities(pm, Intent(Intent.ACTION_SET_WALLPAPER).addCategory(Intent.CATEGORY_DEFAULT))
            .mapNotNull { info ->
                val activity = info.activityInfo ?: return@mapNotNull null
                if (activity.packageName == self || !activity.exported || !activity.enabled) return@mapNotNull null
                val label = activity.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                Target(
                    label = label,
                    packageName = activity.packageName,
                    icon = runCatching { pm.getApplicationIcon(activity.packageName) }.getOrNull(),
                    intent = Intent(Intent.ACTION_SET_WALLPAPER)
                        .setComponent(ComponentName(activity.packageName, activity.name)),
                )
            }
            .distinctBy { it.intent.component?.flattenToString() }
            .sortedBy { it.label.lowercase() }
    }

    fun live(context: Context): List<Target> {
        val pm = context.packageManager
        val self = context.packageName
        val services = queryServices(pm, Intent(WallpaperService.SERVICE_INTERFACE))
            .mapNotNull { info ->
                val service = info.serviceInfo ?: return@mapNotNull null
                if (service.packageName == self || !service.enabled) return@mapNotNull null
                val label = service.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val component = ComponentName(service.packageName, service.name)
                Target(
                    label = label,
                    packageName = service.packageName,
                    icon = runCatching { pm.getApplicationIcon(service.packageName) }.getOrNull(),
                    intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
                        WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                        component,
                    ),
                )
            }
        val packages = services.map { it.packageName }.toSet()
        val pickers = queryActivities(pm, Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
            .mapNotNull { info ->
                val activity = info.activityInfo ?: return@mapNotNull null
                if (activity.packageName == self || activity.packageName in packages) return@mapNotNull null
                if (!activity.exported || !activity.enabled || activity.packageName == "android") return@mapNotNull null
                val label = activity.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                Target(
                    label = label,
                    packageName = activity.packageName,
                    icon = runCatching { pm.getApplicationIcon(activity.packageName) }.getOrNull(),
                    intent = Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)
                        .setComponent(ComponentName(activity.packageName, activity.name)),
                )
            }
        return (services + pickers)
            .distinctBy { target ->
                val component = if (Build.VERSION.SDK_INT >= 33) {
                    target.intent.getParcelableExtra(
                        WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                        ComponentName::class.java,
                    )
                } else {
                    @Suppress("DEPRECATION")
                    target.intent.getParcelableExtra<ComponentName>(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT)
                }
                component?.flattenToString() ?: target.intent.component?.flattenToString() ?: target.label
            }
            .sortedBy { it.label.lowercase() }
    }

    /** Apps that can take a picked file as a live wallpaper, or null when none can. */
    fun liveFileChooser(context: Context, uri: Uri, title: String): Intent? {
        val pm = context.packageManager
        val mime = context.contentResolver.getType(uri)?.takeIf { it.isNotBlank() } ?: "video/*"
        val attach = Intent(Intent.ACTION_ATTACH_DATA).apply {
            addCategory(Intent.CATEGORY_DEFAULT)
            setDataAndType(uri, mime)
            clipData = android.content.ClipData.newRawUri("wallpaper", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val matches = queryActivities(pm, attach).filter { info ->
            val activity = info.activityInfo ?: return@filter false
            activity.exported && activity.enabled && activity.packageName != context.packageName
        }
        if (matches.isEmpty()) return null
        return Intent.createChooser(attach, title).addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
    }

    private fun queryActivities(pm: PackageManager, intent: Intent): List<ResolveInfo> {
        return runCatching {
            if (Build.VERSION.SDK_INT >= 33) {
                pm.queryIntentActivities(
                    intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            }
        }.getOrDefault(emptyList())
    }

    private fun queryServices(pm: PackageManager, intent: Intent): List<ResolveInfo> {
        return runCatching {
            if (Build.VERSION.SDK_INT >= 33) {
                pm.queryIntentServices(
                    intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentServices(intent, PackageManager.MATCH_ALL)
            }
        }.getOrDefault(emptyList())
    }
}
