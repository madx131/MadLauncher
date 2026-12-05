package com.madlauncher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Process
import android.provider.Settings
import com.madlauncher.action.IntentExecutor
import com.madlauncher.action.WeatherLaunchGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class LaunchableApp(
    val label: String,
    val packageName: String,
    val activityName: String,
    val icon: Drawable?,
) {
    val id: String get() = "$packageName/$activityName"

    companion object {
        const val SETTINGS_ACTIVITY = "com.madlauncher.internal.LauncherSettings"
        const val ACTION_BOX_SETTINGS_ACTIVITY = "com.madlauncher.internal.ActionBoxSettings"

        fun isMadSettings(packageName: String, activityName: String, selfPackage: String): Boolean {
            if (!packageName.equals(selfPackage, ignoreCase = true)) return false
            return activityName == SETTINGS_ACTIVITY ||
                activityName.endsWith(".MainActivity") ||
                activityName == "com.madlauncher.MainActivity"
        }

        fun isActionBoxSettings(packageName: String, activityName: String, selfPackage: String): Boolean {
            if (!packageName.equals(selfPackage, ignoreCase = true)) return false
            return activityName == ACTION_BOX_SETTINGS_ACTIVITY
        }
    }
}

class InstalledAppsRepository(private val appContext: Context) {
    val context: Context get() = appContext

    suspend fun loadLaunchableApps(): List<LaunchableApp> = withContext(Dispatchers.IO) {
        val fromLauncher = runCatching {
            val launcherApps = appContext.getSystemService(LauncherApps::class.java) ?: return@runCatching null
            launcherApps.getActivityList(null, Process.myUserHandle()).mapNotNull { info ->
                val cn = info.componentName
                if (!isLauncherEnabled(cn.packageName, cn.className)) return@mapNotNull null
                LaunchableApp(
                    label = info.label?.toString() ?: cn.packageName,
                    packageName = cn.packageName,
                    activityName = cn.className,
                    icon = info.getBadgedIcon(0),
                )
            }
        }.getOrNull()
        val list = fromLauncher ?: queryLegacy()
        collapseDuplicateLaunchers(list)
            .let { injectMadEntries(it) }
            .sortedBy { it.label.lowercase() }
    }

    private fun queryLegacy(): List<LaunchableApp> {
        val pm = appContext.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolves = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        return resolves.mapNotNull { info ->
            val activity = info.activityInfo ?: return@mapNotNull null
            if (!isLauncherEnabled(activity.packageName, activity.name)) return@mapNotNull null
            LaunchableApp(
                label = info.loadLabel(pm)?.toString() ?: activity.packageName,
                packageName = activity.packageName,
                activityName = activity.name,
                icon = info.loadIcon(pm),
            )
        }
    }

    private fun isLauncherEnabled(packageName: String, activityName: String): Boolean {
        val pm = appContext.packageManager
        val cn = ComponentName(packageName, activityName)
        when (pm.getComponentEnabledSetting(cn)) {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED,
            -> return false
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> return true
        }
        val info = runCatching {
            pm.getActivityInfo(cn, PackageManager.MATCH_DISABLED_COMPONENTS)
        }.getOrNull() ?: return false
        return info.enabled && info.applicationInfo.enabled
    }

    private fun collapseDuplicateLaunchers(apps: List<LaunchableApp>): List<LaunchableApp> {
        val byId = apps.associateBy { it.id }
        val preferred = { pkg: String ->
            appContext.packageManager.getLaunchIntentForPackage(pkg)?.component?.className
        }
        val kept = LauncherEntryDeduper.collapse(
            apps.map { LauncherEntryDeduper.Entry(it.label, it.packageName, it.activityName) },
            preferred,
        )
        return kept.mapNotNull { byId["${it.packageName}/${it.activityName}"] }
    }

    private fun injectMadEntries(apps: List<LaunchableApp>): List<LaunchableApp> {
        if (com.madlauncher.BuildConfig.ACTION_BOX_APP) return apps
        val self = appContext.packageName
        val withoutHome = apps.filterNot {
            it.packageName.equals(self, ignoreCase = true) &&
                (it.activityName.endsWith(".MainActivity") || it.activityName == "com.madlauncher.MainActivity")
        }
        val icon = runCatching { appContext.packageManager.getApplicationIcon(self) }.getOrNull()
        val absIcon = androidx.core.content.ContextCompat.getDrawable(
            appContext,
            com.madlauncher.R.drawable.ic_action_box,
        ) ?: icon
        val extras = buildList {
            if (withoutHome.none { it.activityName == LaunchableApp.SETTINGS_ACTIVITY && it.packageName.equals(self, ignoreCase = true) }) {
                add(
                    LaunchableApp(
                        label = appContext.getString(com.madlauncher.R.string.mad_settings_label),
                        packageName = self,
                        activityName = LaunchableApp.SETTINGS_ACTIVITY,
                        icon = icon,
                    ),
                )
            }
            if (withoutHome.none { it.activityName == LaunchableApp.ACTION_BOX_SETTINGS_ACTIVITY && it.packageName.equals(self, ignoreCase = true) }) {
                add(
                    LaunchableApp(
                        label = appContext.getString(com.madlauncher.R.string.action_box_settings),
                        packageName = self,
                        activityName = LaunchableApp.ACTION_BOX_SETTINGS_ACTIVITY,
                        icon = absIcon,
                    ),
                )
            }
        }
        return withoutHome + extras
    }

    fun launch(app: LaunchableApp) {
        if (LaunchableApp.isMadSettings(app.packageName, app.activityName, appContext.packageName) ||
            LaunchableApp.isActionBoxSettings(app.packageName, app.activityName, appContext.packageName)
        ) {
            return
        }
        if (WeatherLaunchGuard.isBlocked(app.packageName)) {
            IntentExecutor(appContext).openWeather()
            return
        }
        val launcherApps = appContext.getSystemService(LauncherApps::class.java)
        val component = ComponentName(app.packageName, app.activityName)
        if (launcherApps != null) {
            val started = runCatching {
                launcherApps.startMainActivity(component, Process.myUserHandle(), null, null)
                true
            }.getOrDefault(false)
            if (started) return
        }
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(ComponentName(app.packageName, app.activityName))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(intent)
    }

    fun openDialer(number: String? = null) {
        val intent = if (number.isNullOrBlank()) {
            Intent(Intent.ACTION_DIAL)
        } else {
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(intent)
    }

    fun openBrowser(url: String = "https://www.google.com") {
        appContext.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun openSettings() {
        appContext.startActivity(
            Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun defaultDialer(): LaunchableApp? {
        val dial = Intent(Intent.ACTION_DIAL).addCategory(Intent.CATEGORY_DEFAULT)
        val info = appContext.packageManager.resolveActivity(dial, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo
            ?: return null
        return launchableFrom(info.packageName, info.name)
    }

    fun defaultBrowser(): LaunchableApp? {
        val view = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))
        val info = appContext.packageManager.resolveActivity(view, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo
            ?: return null
        if (info.packageName == appContext.packageName) return null
        return launchableFrom(info.packageName, info.name)
    }

    private fun launchableFrom(packageName: String, activityName: String): LaunchableApp? {
        val pm = appContext.packageManager
        val cn = ComponentName(packageName, activityName)
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(cn)
        val info = pm.resolveActivity(intent, 0) ?: pm.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(packageName),
            0,
        ).firstOrNull()
        val activity = info?.activityInfo ?: return LaunchableApp(packageName, packageName, activityName, null)
        return LaunchableApp(
            label = info.loadLabel(pm)?.toString() ?: packageName,
            packageName = activity.packageName,
            activityName = activity.name,
            icon = info.loadIcon(pm),
        )
    }

    /** Last home and drawer list, so the next open can draw icons before Package Manager finishes. */
    fun loadCachedApps(): List<LaunchableApp> {
        val file = File(cacheDir(), "apps.json")
        if (!file.exists()) return emptyList()
        val arr = runCatching { JSONArray(file.readText()) }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val pkg = o.optString("p")
                val activity = o.optString("a")
                val label = o.optString("l")
                if (pkg.isBlank() || activity.isBlank()) continue
                val iconFile = File(iconDir(), iconFileName(pkg, activity))
                val icon = if (iconFile.exists()) {
                    runCatching {
                        BitmapDrawable(appContext.resources, android.graphics.BitmapFactory.decodeFile(iconFile.absolutePath))
                    }.getOrNull()
                } else {
                    null
                }
                add(LaunchableApp(label.ifBlank { pkg }, pkg, activity, icon))
            }
        }
    }

    fun saveAppCache(apps: List<LaunchableApp>) {
        val dir = cacheDir()
        val icons = iconDir()
        val arr = JSONArray()
        apps.forEach { app ->
            arr.put(
                JSONObject()
                    .put("p", app.packageName)
                    .put("a", app.activityName)
                    .put("l", app.label),
            )
            val icon = app.icon ?: return@forEach
            val out = File(icons, iconFileName(app.packageName, app.activityName))
            runCatching { writeIcon(icon, out) }
        }
        File(dir, "apps.json").writeText(arr.toString())
    }

    private fun cacheDir(): File = File(appContext.filesDir, "app-layout").apply { mkdirs() }

    private fun iconDir(): File = File(cacheDir(), "icons").apply { mkdirs() }

    private fun iconFileName(packageName: String, activityName: String): String =
        "${packageName.hashCode()}_${activityName.hashCode()}.png"

    private fun writeIcon(drawable: Drawable, file: File) {
        val size = 96
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 90, it) }
        bitmap.recycle()
    }

    fun webSearch(query: String, engine: WebSearchEngine? = null) {
        val chosen = engine ?: LocalStore(appContext).appearanceSettings.webSearchEngine
        openBrowser(chosen.searchUrl(query))
    }
}
