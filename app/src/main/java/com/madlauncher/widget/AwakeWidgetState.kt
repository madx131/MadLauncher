package com.madlauncher.widget

import com.madlauncher.tool.AwakeProfile

enum class AwakeWidgetStatus { OFF, ON, ON_APPS, WAITING_SCHEDULE }

/** Decides what the Awake widget says. Pure, so it can be tested without a phone. */
object AwakeWidgetState {
    fun status(enabled: Boolean, profile: AwakeProfile, nowMinute: Int, inWindow: (Int, Int, Int) -> Boolean): AwakeWidgetStatus {
        if (!enabled) return AwakeWidgetStatus.OFF
        if (profile.schedule && !inWindow(nowMinute, profile.startMin, profile.endMin)) {
            return AwakeWidgetStatus.WAITING_SCHEDULE
        }
        return if (profile.packages.isNotEmpty()) AwakeWidgetStatus.ON_APPS else AwakeWidgetStatus.ON
    }

    /** The profile after [current], wrapping round. Unknown ids start from the first. */
    fun nextProfileId(ids: List<String>, current: String): String {
        if (ids.isEmpty()) return current
        val at = ids.indexOf(current)
        return ids[(at + 1) % ids.size]
    }
}

/** An amount and the two currencies the converter widget refreshes. */
data class CurrencyPair(val amount: String, val from: String, val to: String) {
    fun encode(): String = amount + "|" + from + "|" + to

    companion object {
        val DEFAULT = CurrencyPair("1", "usd", "eur")

        fun parse(raw: String?): CurrencyPair {
            val parts = raw.orEmpty().split("|")
            if (parts.size != 3) return DEFAULT
            val amount = parts[0].trim()
            if (amount.toDoubleOrNull() == null || parts[1].isBlank() || parts[2].isBlank()) return DEFAULT
            return CurrencyPair(amount, parts[1].trim().lowercase(), parts[2].trim().lowercase())
        }
    }
}

/** Converter widget sub line: the source amount and currency first, then the time, so a narrow widget only cuts the time. */
object ConverterWidgetLine {
    fun sub(title: String, time: String?): String {
        val pair = title.trim().let { if (it.endsWith("=")) it else "$it =" }.trim()
        return if (time.isNullOrBlank()) pair else "$pair · $time"
    }
}
