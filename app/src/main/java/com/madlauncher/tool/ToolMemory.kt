package com.madlauncher.tool

import android.content.Context
import com.madlauncher.widget.ToolWidgets

/** The last answer each MAD Tool gave, so its home-screen widget can show it. */
object ToolMemory {
    private const val PREFS = "mad_tool_widgets"

    data class Last(
        val title: String,
        val value: String,
        /** Tool-specific detail, e.g. the currency pair to refresh. */
        val extra: String = "",
        val at: Long = System.currentTimeMillis(),
    ) {
        fun sameAnswer(other: Last?): Boolean =
            other != null && other.title == title && other.value == value && other.extra == extra
    }

    fun save(context: Context, tool: String, last: Last) {
        if (last.value.isBlank()) return
        if (last.sameAnswer(load(context, tool))) return
        prefs(context).edit()
            .putString("title_" + tool, last.title)
            .putString("value_" + tool, last.value)
            .putString("extra_" + tool, last.extra)
            .putLong("at_" + tool, last.at)
            .apply()
        ToolWidgets.refresh(context, tool)
    }

    fun load(context: Context, tool: String): Last? {
        val p = prefs(context)
        val value = p.getString("value_" + tool, null) ?: return null
        return Last(
            title = p.getString("title_" + tool, "").orEmpty(),
            value = value,
            extra = p.getString("extra_" + tool, "").orEmpty(),
            at = p.getLong("at_" + tool, 0L),
        )
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
