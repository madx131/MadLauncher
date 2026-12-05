package com.madlauncher.action

import org.json.JSONObject

/** How a ! shortcut behaves. Chosen in All ! shortcuts, stored on the phone. */
enum class BangMark {
    /** Type the words in Action Box, then search. */
    GREEN,

    /** Open the app or site on its search screen, with the bar empty. */
    BLUE,

    /** Hidden until turned back on from All ! shortcuts. */
    OFF,
}

object BangMarks {
    fun fromJson(raw: String?): Map<String, BangMark> {
        if (raw.isNullOrBlank()) return emptyMap()
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyMap()
        val out = LinkedHashMap<String, BangMark>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val mark = runCatching { BangMark.valueOf(obj.optString(key)) }.getOrNull() ?: continue
            out[key.lowercase()] = mark
        }
        return out
    }

    fun toJson(marks: Map<String, BangMark>): String {
        val obj = JSONObject()
        marks.forEach { (key, mark) -> obj.put(key.lowercase(), mark.name) }
        return obj.toString()
    }

    fun packageKey(packageName: String): String = "pkg:${packageName.lowercase()}"
}
