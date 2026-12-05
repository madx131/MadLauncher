package com.madlauncher.action

import org.json.JSONArray
import org.json.JSONObject

enum class ChatKind { PERSON, GROUP, CHANNEL, UNKNOWN }

enum class ChatSource { SHORTCUT, LINK, NOTIFICATION, MANUAL }

data class ChatEntry(
    val id: String,
    val packageName: String,
    val shortcutId: String = "",
    val title: String,
    val kind: ChatKind = ChatKind.UNKNOWN,
    val source: ChatSource = ChatSource.SHORTCUT,
    val deepLink: String? = null,
    val lastSeen: Long = 0L,
    val isStale: Boolean = false,
) {
    companion object {
        fun merge(previous: List<ChatEntry>, fresh: List<ChatEntry>, now: Long): List<ChatEntry> {
            val freshById = fresh.associateBy { it.id }
            val kept = previous.map { old ->
                val hit = freshById[old.id]
                if (hit != null) hit.copy(lastSeen = now, isStale = false) else old.copy(isStale = true)
            }
            val seen = kept.map { it.id }.toSet()
            val added = fresh.filter { it.id !in seen }.map { it.copy(lastSeen = now, isStale = false) }
            return (kept + added).distinctBy { it.id }
        }

        fun fromJson(raw: String?): List<ChatEntry> {
            if (raw.isNullOrBlank()) return emptyList()
            val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id")
                    val title = o.optString("title")
                    if (id.isBlank() || title.isBlank()) continue
                    add(
                        ChatEntry(
                            id = id,
                            packageName = o.optString("packageName"),
                            shortcutId = o.optString("shortcutId"),
                            title = title,
                            kind = enumOr(o.optString("kind"), ChatKind.UNKNOWN),
                            source = enumOr(o.optString("source"), ChatSource.SHORTCUT),
                            deepLink = o.optString("deepLink").ifBlank { null },
                            lastSeen = o.optLong("lastSeen"),
                            isStale = o.optBoolean("isStale"),
                        ),
                    )
                }
            }
        }

        fun toJson(items: List<ChatEntry>): String {
            val arr = JSONArray()
            items.forEach { entry ->
                arr.put(
                    JSONObject()
                        .put("id", entry.id)
                        .put("packageName", entry.packageName)
                        .put("shortcutId", entry.shortcutId)
                        .put("title", entry.title)
                        .put("kind", entry.kind.name)
                        .put("source", entry.source.name)
                        .put("deepLink", entry.deepLink ?: "")
                        .put("lastSeen", entry.lastSeen)
                        .put("isStale", entry.isStale),
                )
            }
            return arr.toString()
        }

        private inline fun <reified T : Enum<T>> enumOr(raw: String, fallback: T): T {
            if (raw.isBlank()) return fallback
            return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
        }
    }
}

data class PeopleHit(
    val key: String,
    val title: String,
    val subtitle: String,
    val phone: String? = null,
    val contactId: String? = null,
    val chat: ChatEntry? = null,
    val packageName: String? = null,
    /** Unsaved private message / notif thread — not a phone-book contact. */
    val fromAppHistory: Boolean = false,
)

data class PersonAction(
    val id: String,
    val label: String,
)

data class PersonActions(
    val title: String,
    val contactId: String?,
    val phone: String?,
    val packageName: String?,
    val chat: ChatEntry?,
    val rows: List<PersonAction>,
)
