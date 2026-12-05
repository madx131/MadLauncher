package com.madlauncher.action

import org.json.JSONArray
import org.json.JSONObject

enum class SearchMode { APP, BROWSER, CONTACT }

enum class SearchStatus { OK, BROKEN }

enum class SearchSource { USER, BUILTIN, DDG }

/** A search the user (or a built-in) attached to an app. User rows override a built-in for the same package. */
data class SearchEntry(
    val id: String,
    val packageName: String,
    val appLabel: String,
    val template: String = "",
    val mode: SearchMode = SearchMode.APP,
    val keyword: String = "",
    val status: SearchStatus = SearchStatus.OK,
    val source: SearchSource = SearchSource.USER,
    val alternatePackages: List<String> = emptyList(),
    val createdAt: Long = 0L,
) {
    fun owns(pkg: String): Boolean = pkg == packageName || pkg in alternatePackages

    companion object {
        fun fromJson(raw: String?): List<SearchEntry> {
            if (raw.isNullOrBlank()) return emptyList()
            val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val pkg = o.optString("packageName")
                    if (pkg.isBlank()) continue
                    val alts = buildList {
                        val a = o.optJSONArray("alternatePackages") ?: JSONArray()
                        for (n in 0 until a.length()) {
                            val p = a.optString(n)
                            if (p.isNotBlank()) add(p)
                        }
                    }
                    add(
                        SearchEntry(
                            id = o.optString("id").ifBlank { pkg },
                            packageName = pkg,
                            appLabel = o.optString("appLabel"),
                            template = o.optString("template"),
                            mode = enumOr(o.optString("mode"), SearchMode.APP),
                            keyword = o.optString("keyword").lowercase(),
                            status = enumOr(o.optString("status"), SearchStatus.OK),
                            source = enumOr(o.optString("source"), SearchSource.USER),
                            alternatePackages = alts,
                            createdAt = o.optLong("createdAt"),
                        ),
                    )
                }
            }
        }

        fun toJson(items: List<SearchEntry>): String {
            val arr = JSONArray()
            items.forEach { entry ->
                arr.put(
                    JSONObject()
                        .put("id", entry.id)
                        .put("packageName", entry.packageName)
                        .put("appLabel", entry.appLabel)
                        .put("template", entry.template)
                        .put("mode", entry.mode.name)
                        .put("keyword", entry.keyword)
                        .put("status", entry.status.name)
                        .put("source", entry.source.name)
                        .put("alternatePackages", JSONArray().apply { entry.alternatePackages.forEach { put(it) } })
                        .put("createdAt", entry.createdAt),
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

/** Swap [DEVELOPER_EMAIL] for another address, or leave it blank to open the share sheet with no recipient. */
object SearchCreatorConfig {
    const val DEVELOPER_EMAIL = ""
}

enum class CreatorStep { INTRO, CAPTURE, TEST, ASK, KEYWORD, SHARE }

data class SearchCreatorSession(
    val packageName: String,
    val label: String,
    val step: CreatorStep,
    val template: String = "",
    val mode: SearchMode = SearchMode.APP,
    val keyword: String = "",
    val status: SearchStatus = SearchStatus.OK,
    val note: String = "",
    val editing: Boolean = false,
    val siteHost: String = "",
    val offerKnownApp: String? = null,
    val awaitingReturn: Boolean = false,
    val leftScreen: Boolean = false,
    val testingBrowser: Boolean = false,
    val emptyLink: String = "",
    val blueTried: Boolean = false,
    val addOpen: Boolean = false,
    val addTarget: BangMark? = null,
    /** Green, blue, or off chosen in Edit search, waiting for Confirm. */
    val pendingMark: BangMark? = null,
)
