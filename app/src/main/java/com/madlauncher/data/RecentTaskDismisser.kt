package com.madlauncher.data

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import com.madlauncher.a11y.MadAccessibilityService
import com.madlauncher.a11y.SystemOverviewDismiss

/**
 * Removes an app from the phone Overview.
 * Privileged installs can call removeTask. Sideloaded installs do not hold that permission,
 * so the accessibility service swipes the card off the system Overview.
 */
object RecentTaskDismisser {
    enum class Outcome { REMOVED, OVERVIEW, UNAVAILABLE }

    fun dismiss(context: Context, packageName: String, label: String): Outcome {
        val pkg = packageName.trim()
        if (pkg.isEmpty() || pkg == context.packageName) return Outcome.REMOVED
        val removed = removePackage(context, pkg)
        runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            am?.killBackgroundProcesses(pkg)
        }
        if (removed) return Outcome.REMOVED
        val labels = listOf(label.ifBlank { pkg })
        if (MadAccessibilityService.instance == null) return Outcome.UNAVAILABLE
        SystemOverviewDismiss.start(labels, clearAll = false)
        return Outcome.OVERVIEW
    }

    fun dismissAll(context: Context, apps: List<Pair<String, String>>): Outcome {
        val pending = apps.mapNotNull { (pkg, label) ->
            val name = pkg.trim()
            if (name.isEmpty() || name == context.packageName) return@mapNotNull null
            if (removePackage(context, name)) {
                runCatching {
                    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                    am?.killBackgroundProcesses(name)
                }
                null
            } else {
                label.ifBlank { name }
            }
        }
        if (pending.isEmpty()) return Outcome.REMOVED
        if (MadAccessibilityService.instance == null) return Outcome.UNAVAILABLE
        SystemOverviewDismiss.start(pending, clearAll = true)
        return Outcome.OVERVIEW
    }

    private fun removePackage(context: Context, packageName: String): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
        val ids = taskIdsFor(am, packageName)
        if (ids.isEmpty()) return false
        return ids.any { removeTask(am, it) }
    }

    @Suppress("DEPRECATION")
    private fun taskIdsFor(am: ActivityManager, packageName: String): List<Int> {
        val ids = LinkedHashSet<Int>()
        val tasks = runCatching {
            am.getRecentTasks(40, ActivityManager.RECENT_IGNORE_UNAVAILABLE or ActivityManager.RECENT_WITH_EXCLUDED)
        }.getOrNull().orEmpty()
        for (info in tasks) {
            val pkg = info.baseIntent?.component?.packageName
                ?: info.origActivity?.packageName
                ?: info.baseActivity?.packageName
                ?: info.topActivity?.packageName
                ?: continue
            if (pkg != packageName) continue
            if (Build.VERSION.SDK_INT >= 29 && info.taskId > 0) ids += info.taskId
            if (info.persistentId > 0) ids += info.persistentId
            if (info.id > 0) ids += info.id
        }
        serviceRecentIds(packageName).forEach { ids += it }
        return ids.toList()
    }

    private fun serviceRecentIds(packageName: String): List<Int> {
        val service = runCatching {
            val clazz = Class.forName("android.app.ActivityTaskManager")
            clazz.getMethod("getService").invoke(null)
        }.getOrNull() ?: return emptyList()
        val method = service.javaClass.methods.firstOrNull { candidate ->
            candidate.name == "getRecentTasks" && candidate.parameterTypes.size == 3
        } ?: return emptyList()
        val args = Array(method.parameterTypes.size) { index ->
            when (index) {
                0 -> 40
                1 -> ActivityManager.RECENT_IGNORE_UNAVAILABLE or ActivityManager.RECENT_WITH_EXCLUDED
                2 -> 0
                else -> false
            }
        }
        val raw = runCatching { method.invoke(service, *args) }.getOrNull() ?: return emptyList()
        val list = when (raw) {
            is List<*> -> raw
            else -> runCatching {
                raw.javaClass.methods.firstOrNull { it.name == "getList" && it.parameterTypes.isEmpty() }
                    ?.invoke(raw) as? List<*>
            }.getOrNull()
        } ?: return emptyList()
        val ids = ArrayList<Int>()
        for (item in list) {
            if (item !is ActivityManager.RecentTaskInfo) continue
            val pkg = item.baseIntent?.component?.packageName
                ?: item.baseActivity?.packageName
                ?: item.topActivity?.packageName
                ?: continue
            if (pkg != packageName) continue
            if (Build.VERSION.SDK_INT >= 29 && item.taskId > 0) ids += item.taskId
            if (item.persistentId > 0) ids += item.persistentId
        }
        return ids
    }

    private fun removeTask(am: ActivityManager, taskId: Int): Boolean {
        val viaManager = runCatching {
            val method = ActivityManager::class.java.getMethod("removeTask", Int::class.javaPrimitiveType)
            method.invoke(am, taskId) as? Boolean ?: true
        }
        if (viaManager.getOrNull() == true) return true
        return runCatching {
            val clazz = Class.forName("android.app.ActivityTaskManager")
            val service = clazz.getMethod("getService").invoke(null) ?: return@runCatching false
            val method = service.javaClass.methods.firstOrNull { candidate ->
                candidate.name == "removeTask" && candidate.parameterTypes.size == 1
            } ?: return@runCatching false
            method.invoke(service, taskId) as? Boolean ?: true
        }.getOrDefault(false)
    }
}
