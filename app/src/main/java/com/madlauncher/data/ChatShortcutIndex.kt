package com.madlauncher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.net.Uri
import android.os.Build
import android.os.Process
import com.madlauncher.MadApp
import com.madlauncher.action.ActionApps
import com.madlauncher.action.ChatEntry
import com.madlauncher.action.ChatKind
import com.madlauncher.action.ChatSource
import com.madlauncher.action.MessagingSearch
import org.json.JSONObject

/** Conversation shortcuts published by chat apps, kept after the app stops publishing them. */
object ChatShortcutIndex {
    fun collect(context: Context): List<ChatEntry> {
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return emptyList()
        if (!launcherApps.hasShortcutHostPermission()) return emptyList()
        val byId = LinkedHashMap<String, ChatEntry>()
        fun ingest(list: List<ShortcutInfo>?) {
            list.orEmpty().forEach { info ->
                val entry = toEntry(info) ?: return@forEach
                byId.putIfAbsent(entry.id, entry)
            }
        }
        ingest(queryShortcuts(launcherApps, packageName = null))
        // OEM bulk queries sometimes miss WhatsApp; pull messaging packages explicitly.
        messagingPackages().forEach { pkg ->
            ingest(queryShortcuts(launcherApps, packageName = pkg))
        }
        return byId.values.toList()
    }

    fun open(context: Context, entry: ChatEntry): Boolean {
        if (openStoredLink(context, entry)) return true
        val named = entry.title.trim()
        if (named.isNotBlank()) {
            val live = collect(context).firstOrNull { chat ->
                chat.packageName.equals(entry.packageName, ignoreCase = true) &&
                    chat.title.equals(named, ignoreCase = true) &&
                    chat.id != entry.id &&
                    (!chat.deepLink.isNullOrBlank() || chat.shortcutId.isNotBlank())
            }
            if (live != null) {
                if (openStoredLink(context, live)) return true
                if (startShortcut(context, live)) return true
            }
        }
        return startShortcut(context, entry)
    }

    /** Open a chat or group by the name shown in Action Box, on any messaging app. */
    fun openNamed(context: Context, packageName: String, title: String): Boolean {
        val name = title.trim()
        if (name.isBlank()) return false
        val live = collect(context).firstOrNull { chat ->
            chat.packageName.equals(packageName, ignoreCase = true) &&
                chat.title.equals(name, ignoreCase = true)
        } ?: return false
        return open(context, live)
    }

    private fun startShortcut(context: Context, entry: ChatEntry): Boolean {
        if (entry.shortcutId.isBlank() || entry.packageName.isBlank()) return false
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return false
        return runCatching {
            launcherApps.startShortcut(entry.packageName, entry.shortcutId, null, null, Process.myUserHandle())
        }.isSuccess
    }

    private fun openStoredLink(context: Context, entry: ChatEntry): Boolean {
        val link = entry.deepLink?.trim().orEmpty()
        if (link.startsWith(WHATSAPP_JID)) {
            val jid = link.removePrefix(WHATSAPP_JID)
            if (com.madlauncher.action.WhatsAppCallBridge.openJid(context, entry.packageName, jid)) return true
        }
        if (link.startsWith(INTENT_LINK) && replayIntent(context, entry.packageName, link)) return true
        if (link.startsWith("http") || (link.contains("://") && !link.startsWith(INTENT_LINK))) {
            val view = Intent(Intent.ACTION_VIEW, Uri.parse(link))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (entry.packageName.isNotBlank()) view.setPackage(entry.packageName)
            if (runCatching { context.startActivity(view) }.isSuccess) return true
        }
        return false
    }

    /** Replay the shortcut intent the chat app published: screen, link, and thread extras. */
    private fun replayIntent(context: Context, packageName: String, link: String): Boolean {
        val raw = link.removePrefix(INTENT_LINK)
        val stored = runCatching { JSONObject(raw) }.getOrNull() ?: return false
        val component = stored.optString("c")
        val data = stored.optString("d")
        if (component.isBlank() && data.isBlank()) return false
        val intent = Intent(stored.optString("a").ifBlank { Intent.ACTION_VIEW }).apply {
            if (component.isNotBlank()) {
                this.component = ComponentName.unflattenFromString(component)
            } else if (packageName.isNotBlank()) {
                setPackage(packageName)
            }
            if (data.isNotBlank()) this.data = Uri.parse(data)
            stored.optJSONObject("e")?.keys()?.forEach { key ->
                val value = stored.optJSONObject("e")?.optString(key).orEmpty()
                if (key.isNotBlank() && value.isNotBlank()) putExtra(key, value)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        if (intent.component == null && packageName.isNotBlank()) {
            val resolved = runCatching { intent.resolveActivity(context.packageManager) }.getOrNull()
            if (resolved != null && !resolved.packageName.equals(packageName, ignoreCase = true)) return false
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun queryShortcuts(launcherApps: LauncherApps, packageName: String?): List<ShortcutInfo> {
        var flags = LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
            LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED or
            LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
        if (Build.VERSION.SDK_INT >= 30) {
            flags = flags or LauncherApps.ShortcutQuery.FLAG_MATCH_CACHED
        }
        val query = LauncherApps.ShortcutQuery().setQueryFlags(flags)
        if (!packageName.isNullOrBlank()) query.setPackage(packageName)
        return runCatching { launcherApps.getShortcuts(query, Process.myUserHandle()) }.getOrNull().orEmpty()
    }

    private fun messagingPackages(): List<String> {
        val fromCatalog = MessagingSearch.apps.flatMap { it.packages }
        val extras = listOf("com.whatsapp", "com.whatsapp.w4b")
        return (fromCatalog + extras).distinct()
    }

    private fun toEntry(info: ShortcutInfo): ChatEntry? {
        if (!isConversation(info)) return null
        val title = info.shortLabel?.toString()?.trim().orEmpty()
            .ifBlank { info.longLabel?.toString()?.trim().orEmpty() }
        if (title.isBlank()) return null
        val jid = whatsAppJid(info)
        return ChatEntry(
            id = "${info.`package`}:${info.id}",
            packageName = info.`package`,
            shortcutId = info.id,
            title = title,
            kind = kindOf(info, jid),
            source = ChatSource.SHORTCUT,
            deepLink = shortcutLink(info) ?: jid?.let { "$WHATSAPP_JID$it" },
            lastSeen = System.currentTimeMillis(),
        )
    }

    private fun isConversation(info: ShortcutInfo): Boolean {
        val categories = info.categories.orEmpty()
        if (categories.any { it == "android.shortcut.conversation" }) return true
        val pkg = info.`package`.orEmpty()
        if (!messagingPackages().any { it.equals(pkg, ignoreCase = true) }) return false
        // Pinned tiles and dynamic recent chats (1:1 + groups) from messaging apps.
        if (info.isPinned) return true
        if (Build.VERSION.SDK_INT >= 25 && info.isDynamic) return true
        if (Build.VERSION.SDK_INT >= 30 && info.isCached) return true
        return false
    }

    internal fun kindOf(info: ShortcutInfo, jid: String? = whatsAppJid(info)): ChatKind {
        val label = (info.longLabel ?: info.shortLabel)?.toString()?.lowercase().orEmpty()
        val id = info.id.lowercase()
        val thread = jid?.lowercase().orEmpty()
        return when {
            thread.endsWith("@g.us") || "group" in label || "group" in id || "community" in label -> ChatKind.GROUP
            thread.contains("@newsletter") || "channel" in label || "channel" in id -> ChatKind.CHANNEL
            else -> ChatKind.PERSON
        }
    }

    private fun whatsAppJid(info: ShortcutInfo): String? {
        if (!info.`package`.contains("whatsapp", ignoreCase = true)) return null
        val fromId = info.id.takeIf { it.contains("@") }
        val fromIntent = info.intents?.firstNotNullOfOrNull { it.getStringExtra("jid")?.takeIf { jid -> jid.contains("@") } }
        return fromIntent ?: fromId
    }

    private fun shortcutLink(info: ShortcutInfo): String? {
        val intent = info.intents?.firstOrNull { candidate ->
            candidate.component != null || candidate.data != null || candidate.extras != null
        } ?: return null
        val extras = JSONObject()
        val bundle = intent.extras
        bundle?.keySet()?.forEach { key ->
            if (extras.length() >= 12) return@forEach
            val value = bundle.get(key) as? String ?: return@forEach
            if (key.isBlank() || value.isBlank() || key.length > 40 || value.length > 180) return@forEach
            extras.put(key, value)
        }
        val component = intent.component?.flattenToShortString().orEmpty()
        val data = intent.dataString.orEmpty()
        if (component.isBlank() && data.isBlank() && extras.length() == 0) return null
        val stored = JSONObject()
            .put("a", intent.action.orEmpty())
            .put("c", component)
            .put("d", data)
        if (extras.length() > 0) stored.put("e", extras)
        return INTENT_LINK + stored.toString()
    }

    private const val WHATSAPP_JID = "mad-wa:"
    private const val INTENT_LINK = "mad-intent:"
}

/**
 * Saves chat / group names seen in messaging notifications.
 * Off until enabled (or one-time people-search migration). Does not touch badges.
 */
object ChatNotificationMemory {
    fun note(context: Context, sbn: android.service.notification.StatusBarNotification) {
        val app = context.applicationContext as? MadApp ?: return
        if (!app.store.chatFromNotifications) return
        if (!isMessagingPackage(sbn.packageName)) return
        val notif = sbn.notification
        val style = androidx.core.app.NotificationCompat.MessagingStyle
            .extractMessagingStyleFromNotification(notif)
        val title = style?.conversationTitle?.toString()?.trim().orEmpty()
            .ifBlank {
                notif.extras?.getCharSequence(android.app.Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
            }
        if (title.isBlank()) return
        // Skip generic shade chrome.
        val lower = title.lowercase()
        if (lower == "whatsapp" || lower == "telegram" || lower == "signal" || lower == "messages") return
        val group = when {
            style != null && Build.VERSION.SDK_INT >= 28 -> style.isGroupConversation
            "group" in lower || "community" in lower -> true
            else -> false
        }
        // Keep unsaved 1:1 private chats the same way as groups (title from the shade).
        val id = "notif:${sbn.packageName}:${title.lowercase()}"
        val previousId = app.store.chatEntries.firstOrNull { it.id == id }?.shortcutId.orEmpty()
        val shortcutId = if (Build.VERSION.SDK_INT >= 29) {
            notif.shortcutId?.takeIf { it.isNotBlank() } ?: previousId
        } else {
            previousId
        }
        val entry = ChatEntry(
            id = id,
            packageName = sbn.packageName,
            shortcutId = shortcutId,
            title = title,
            kind = if (group) ChatKind.GROUP else ChatKind.PERSON,
            source = ChatSource.NOTIFICATION,
            lastSeen = System.currentTimeMillis(),
        )
        val current = app.store.chatEntries
        if (current.any { it.id == id }) {
            app.store.chatEntries = current.map { if (it.id == id) entry.copy(isStale = false) else it }
        } else {
            // Prefer keeping groups + recent private chats; cap list.
            app.store.chatEntries = (current + entry)
                .sortedByDescending { it.lastSeen }
                .take(240)
        }
    }

    private fun isMessagingPackage(packageName: String): Boolean {
        if (MessagingSearch.isMessaging(packageName) || MessagingSearch.isSms(packageName)) return true
        return ActionApps.looksLikeMessaging(packageName, packageName)
    }
}
