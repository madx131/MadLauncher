package com.madlauncher.tool

import android.content.Context
import com.madlauncher.data.LocalStore
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.UUID

/** An AI the user added. Login stays on that site. `{query}` is where the question goes. */
data class UserAi(
    val id: String,
    val name: String,
    val url: String,
    val needsLogin: Boolean,
)

object UserAis {
    fun load(context: Context): List<UserAi> {
        val raw = LocalStore(context).userAisJson
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val name = obj.optString("name").trim()
                val url = obj.optString("url").trim()
                if (name.isEmpty() || url.isEmpty()) continue
                add(
                    UserAi(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        name = name,
                        url = url,
                        needsLogin = obj.optBoolean("login"),
                    ),
                )
            }
        }
    }

    fun save(context: Context, items: List<UserAi>) {
        val arr = JSONArray()
        items.forEach { ai ->
            arr.put(
                JSONObject()
                    .put("id", ai.id)
                    .put("name", ai.name)
                    .put("url", ai.url)
                    .put("login", ai.needsLogin),
            )
        }
        LocalStore(context).userAisJson = arr.toString()
    }

    fun selectedId(context: Context, items: List<UserAi>): String? {
        val saved = LocalStore(context).userAiSelected
        if (saved != null && items.any { it.id == saved }) return saved
        return items.firstOrNull()?.id
    }

    fun select(context: Context, id: String?) {
        LocalStore(context).userAiSelected = id
    }

    fun normalize(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.contains("://")) trimmed else "https://$trimmed"
    }

    /** Fills `{query}` when the address has one. Otherwise the address is the site itself. */
    fun askUrl(ai: UserAi, query: String): String {
        val base = normalize(ai.url)
        if (!base.contains("{query}")) return base
        val encoded = URLEncoder.encode(query, Charsets.UTF_8.name())
        return base.replace("{query}", encoded)
    }

    fun carriesQuery(ai: UserAi): Boolean = normalize(ai.url).contains("{query}")
}
