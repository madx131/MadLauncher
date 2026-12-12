package com.madlauncher.tool

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** One screen-awake setup: timeout, brightness, motion, schedule, and apps. */
data class AwakeProfile(
    val id: String,
    val holdMinutes: Int,
    val brightness: Int,
    val dimWhenIdle: Boolean,
    val dimAfterSec: Int,
    val motion: Boolean,
    val schedule: Boolean,
    val startMin: Int,
    val endMin: Int,
    val packages: List<String>,
)

class AwakeStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, false)
        set(value) { prefs.edit().putBoolean(KEY_ENABLED, value).commit()
            com.madlauncher.widget.ToolWidgets.refresh(appContext, ToolApps.AWAKE)
        }

    var profileId: String
        get() = prefs.getString(KEY_PROFILE, ID_ALWAYS) ?: ID_ALWAYS
        set(value) {
            prefs.edit().putString(KEY_PROFILE, value).apply()
            com.madlauncher.widget.ToolWidgets.refresh(appContext, ToolApps.AWAKE)
        }

    var floatButton: Boolean
        get() = prefs.getBoolean(KEY_FLOAT, false)
        set(value) { prefs.edit().putBoolean(KEY_FLOAT, value).apply() }

    var savedTimeout: Int
        get() = prefs.getInt(KEY_SAVED_TIMEOUT, -1)
        set(value) { prefs.edit().putInt(KEY_SAVED_TIMEOUT, value).apply() }

    var savedBrightness: Int
        get() = prefs.getInt(KEY_SAVED_BRIGHTNESS, -1)
        set(value) { prefs.edit().putInt(KEY_SAVED_BRIGHTNESS, value).apply() }

    var savedBrightnessMode: Int
        get() = prefs.getInt(KEY_SAVED_MODE, -1)
        set(value) { prefs.edit().putInt(KEY_SAVED_MODE, value).apply() }

    var buttonX: Int
        get() = prefs.getInt(KEY_BUTTON_X, 24)
        set(value) { prefs.edit().putInt(KEY_BUTTON_X, value).apply() }

    var buttonY: Int
        get() = prefs.getInt(KEY_BUTTON_Y, 280)
        set(value) { prefs.edit().putInt(KEY_BUTTON_Y, value).apply() }

    fun shouldRun(): Boolean = enabled || floatButton

    fun active(): AwakeProfile = profile(profileId)

    fun profile(id: String): AwakeProfile = profiles().firstOrNull { it.id == id } ?: defaults().first()

    fun profiles(): List<AwakeProfile> {
        val raw = prefs.getString(KEY_PROFILES, null) ?: return defaults().also { saveAll(it) }
        return runCatching { parse(raw) }.getOrElse { defaults() }
    }

    fun save(profile: AwakeProfile) {
        val next = profiles().map { if (it.id == profile.id) profile else it }
        saveAll(next)
    }

    private fun saveAll(list: List<AwakeProfile>) {
        val array = JSONArray()
        list.forEach { profile ->
            array.put(
                JSONObject()
                    .put("id", profile.id)
                    .put("holdMinutes", profile.holdMinutes)
                    .put("brightness", profile.brightness)
                    .put("dimWhenIdle", profile.dimWhenIdle)
                    .put("dimAfterSec", profile.dimAfterSec)
                    .put("motion", profile.motion)
                    .put("schedule", profile.schedule)
                    .put("startMin", profile.startMin)
                    .put("endMin", profile.endMin)
                    .put("packages", JSONArray(profile.packages)),
            )
        }
        prefs.edit().putString(KEY_PROFILES, array.toString()).apply()
    }

    private fun parse(raw: String): List<AwakeProfile> {
        val array = JSONArray(raw)
        val parsed = buildList {
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                val packages = o.optJSONArray("packages")
                add(
                    AwakeProfile(
                        id = o.getString("id"),
                        holdMinutes = o.optInt("holdMinutes", 0),
                        brightness = o.optInt("brightness", -1),
                        dimWhenIdle = o.optBoolean("dimWhenIdle", false),
                        dimAfterSec = o.optInt("dimAfterSec", 30),
                        motion = o.optBoolean("motion", false),
                        schedule = o.optBoolean("schedule", false),
                        startMin = o.optInt("startMin", 8 * 60),
                        endMin = o.optInt("endMin", 17 * 60),
                        packages = buildList {
                            if (packages != null) {
                                for (p in 0 until packages.length()) add(packages.getString(p))
                            }
                        },
                    ),
                )
            }
        }
        val byId = parsed.associateBy { it.id }
        return defaults().map { fallback -> byId[fallback.id] ?: fallback }
    }

    companion object {
        const val ID_ALWAYS = "always"
        const val ID_READING = "reading"
        const val ID_WORKOUT = "workout"
        const val ID_NAVIGATION = "navigation"
        const val ID_CUSTOM = "custom"

        private const val PREFS = "mad_awake"
        private const val KEY_ENABLED = "enabled"
        private const val KEY_PROFILE = "profile"
        private const val KEY_FLOAT = "float"
        private const val KEY_PROFILES = "profiles"
        private const val KEY_SAVED_TIMEOUT = "saved_timeout"
        private const val KEY_SAVED_BRIGHTNESS = "saved_brightness"
        private const val KEY_SAVED_MODE = "saved_mode"
        private const val KEY_BUTTON_X = "button_x"
        private const val KEY_BUTTON_Y = "button_y"

        fun defaults(): List<AwakeProfile> = listOf(
            AwakeProfile(ID_ALWAYS, 0, -1, false, 30, false, false, 8 * 60, 17 * 60, emptyList()),
            AwakeProfile(ID_READING, 0, 70, true, 45, false, false, 8 * 60, 23 * 60, emptyList()),
            AwakeProfile(ID_WORKOUT, 0, -1, false, 20, true, false, 6 * 60, 22 * 60, emptyList()),
            AwakeProfile(ID_NAVIGATION, 0, 220, false, 30, false, false, 7 * 60, 22 * 60, emptyList()),
            AwakeProfile(ID_CUSTOM, 0, -1, false, 30, false, false, 8 * 60, 18 * 60, emptyList()),
        )

        fun inWindow(nowMin: Int, start: Int, end: Int): Boolean {
            if (start == end) return true
            return if (start < end) nowMin in start until end else nowMin >= start || nowMin < end
        }
    }
}
