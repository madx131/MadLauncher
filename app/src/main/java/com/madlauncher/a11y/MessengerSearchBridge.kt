package com.madlauncher.a11y

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import com.madlauncher.MadApp
import com.madlauncher.data.NameKey

/** Open a chat by typing the contact name into Search and tapping that row. */
object MessengerSearchBridge {
    enum class Phase {
        OpenSearch,
        TypeQuery,
        PickResult,
        Done,
    }

    enum class BeginResult {
        /** Accessibility will type the name and tap the row. */
        Automating,
        /** App opened and name copied — user pastes into Search. */
        AssistedClipboard,
        Failed,
    }

    class Request(
        val packageName: String,
        val contactName: String,
        val queries: List<String> = searchQueries(contactName),
        var queryIndex: Int = 0,
        val deadlineMs: Long = System.currentTimeMillis() + 18_000L,
        var phase: Phase = Phase.OpenSearch,
        var picked: Boolean = false,
    )

    @Volatile
    var pending: Request? = null
        private set

    fun begin(context: Context, packageName: String, contactName: String): BeginResult {
        val name = contactName.trim()
        if (name.isBlank()) return BeginResult.Failed
        copyName(context, name)
        val launch = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return BeginResult.Failed
        launch.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_REORDER_TO_FRONT,
        )
        if (!startFromUi(context, launch)) return BeginResult.Failed
        val a11y = MadAccessibilityService.instance != null
        if (!a11y) {
            pending = null
            return BeginResult.AssistedClipboard
        }
        pending = Request(packageName = packageName, contactName = name)
        MadAccessibilityService.instance?.scheduleMessengerSearch(700L)
        MadAccessibilityService.instance?.scheduleMessengerSearch(1_400L)
        MadAccessibilityService.instance?.scheduleMessengerSearch(2_400L)
        return BeginResult.Automating
    }

    fun clear() {
        pending = null
    }

    fun markDone() {
        pending = null
    }

    fun searchQueries(name: String): List<String> {
        val full = name.trim()
        if (full.isEmpty()) return emptyList()
        val joined = NameKey.joinMarks(full)
        val words = NameKey.fold(full).split(' ').filter { it.length >= 3 }
        return (listOf(full, joined) + words).distinct()
    }

    private fun copyName(context: Context, name: String) {
        val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clip.setPrimaryClip(ClipData.newPlainText("MAD contact", name))
    }

    /** Same rule as IntentExecutor: Android 15 drops app-context starts from Action Box. */
    private fun startFromUi(context: Context, intent: Intent): Boolean {
        val activity = runCatching { MadApp.instance.foregroundActivity }.getOrNull()
        return runCatching {
            if (activity != null && !activity.isFinishing) {
                activity.startActivity(intent)
            } else {
                context.startActivity(intent)
            }
            true
        }.getOrDefault(false)
    }
}
