package com.madlauncher.ai

import android.accessibilityservice.AccessibilityService
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import com.madlauncher.a11y.MadAccessibilityService
import com.madlauncher.platform.MadOsRuntime
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class ToolParam(val name: String, val type: String, val description: String, val required: Boolean = true)

/** Everything a tool gets when it runs. [activity] is set while the chat screen is open. */
class ToolContext(val context: Context, val agent: LocalAgent, val activity: Activity?)

interface AgentTool {
    val name: String
    val description: String
    val params: List<ToolParam>
    /** Changes something on the phone or leaves MAD: ask first unless the agent auto-approves. */
    val needsConfirm: Boolean
    /** Scopes the agent must hold before this tool is listed or runs. See [Scopes]. */
    val scopes: Set<String>
    /** Short line for the confirm dialog, e.g. "Set an alarm for 07:30". */
    fun describe(args: JSONObject): String = name + " " + args.toString()
    /** A sample request and the JSON args, used as a few-shot example in the prompt. */
    val example: Pair<String, String>? get() = null
    suspend fun run(ctx: ToolContext, args: JSONObject): String
}

/** Every tool MAD offers to local agents. Which ones an agent sees depends on its granted scopes. */
object AgentTools {
    val all: List<AgentTool> get() = InternetTools.all + SkillTool + PhoneTools.all + MoreTools.all
}

internal fun JSONObject.str(key: String): String = optString(key).trim()

internal fun startSafely(context: Context, intent: Intent): Boolean {
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

// ---------------------------------------------------------------- Internet

object InternetTools {
    val all: List<AgentTool> get() = listOf(WebSearch, FetchUrl, OpenUrl)

    private const val UA = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"

    fun httpGet(url: String, maxBytes: Int = 600_000): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 12_000
        conn.readTimeout = 15_000
        conn.instanceFollowRedirects = true
        conn.setRequestProperty("User-Agent", UA)
        conn.setRequestProperty("Accept-Language", Locale.getDefault().toLanguageTag() + ",en;q=0.8")
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            val bytes = conn.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                while (out.size() < maxBytes) {
                    val n = input.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                }
                out.toByteArray()
            }
            return String(bytes, Charsets.UTF_8)
        } finally {
            conn.disconnect()
        }
    }

    fun htmlToText(html: String): String {
        var s = html
        s = s.replace(Regex("(?is)<(script|style|noscript|svg|head|nav|footer)[^>]*>.*?</\\1>"), " ")
        s = s.replace(Regex("(?i)<br\\s*/?>|</p>|</div>|</li>|</h[1-6]>|</tr>"), "\n")
        s = s.replace(Regex("<[^>]+>"), " ")
        s = decodeEntities(s)
        s = s.replace(Regex("[ \\t\\x0B\\f\\r]+"), " ")
        s = s.replace(Regex("\\n\\s*\\n+"), "\n")
        return s.trim()
    }

    fun decodeEntities(s: String): String = s
        .replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
        .replace("&quot;", "\"").replace("&#39;", "'").replace("&#x27;", "'").replace("&apos;", "'")
        .replace(Regex("&#(\\d+);")) { m -> m.groupValues[1].toIntOrNull()?.let { String(Character.toChars(it)) } ?: m.value }

    data class SearchHit(val title: String, val url: String, val snippet: String)

    /** DuckDuckGo's HTML endpoint, no key. */
    fun parseDdg(html: String): List<SearchHit> {
        val links = Regex("""(?is)<a[^>]+class="[^"]*result__a[^"]*"[^>]+href="([^"]+)"[^>]*>(.*?)</a>""").findAll(html).toList()
        val snippets = Regex("""(?is)<(?:a|div)[^>]+class="[^"]*result__snippet[^"]*"[^>]*>(.*?)</(?:a|div)>""").findAll(html).toList()
        return links.mapIndexed { i, m ->
            var href = decodeEntities(m.groupValues[1])
            val uddg = Regex("[?&]uddg=([^&]+)").find(href)?.groupValues?.get(1)
            if (uddg != null) href = URLDecoder.decode(uddg, "UTF-8")
            if (href.startsWith("//")) href = "https:$href"
            SearchHit(
                title = htmlToText(m.groupValues[2]),
                url = href,
                snippet = snippets.getOrNull(i)?.groupValues?.get(1)?.let { htmlToText(it) }.orEmpty(),
            )
        }.filterNot { it.url.contains("duckduckgo.com/y.js") }
    }

    object WebSearch : AgentTool {
        override val scopes = setOf(Scopes.INTERNET)
        override val name = "web_search"
        override val example = "what's the weather in Paris today?" to """{"query": "weather Paris today"}"""
        override val description = "Search the web (DuckDuckGo). Returns titles, links and snippets."
        override val params = listOf(ToolParam("query", "string", "what to search for"))
        override val needsConfirm = false
        override fun describe(args: JSONObject) = "Search the web for \"${args.str("query")}\""
        override suspend fun run(ctx: ToolContext, args: JSONObject): String = withContext(Dispatchers.IO) {
            val q = args.str("query").ifBlank { return@withContext "Error: query is empty" }
            val html = httpGet("https://html.duckduckgo.com/html/?q=" + URLEncoder.encode(q, "UTF-8"))
            val hits = parseDdg(html).take(6)
            if (hits.isEmpty()) "No results." else hits.mapIndexed { i, h -> "${i + 1}. ${h.title}\n${h.url}\n${h.snippet}" }.joinToString("\n\n")
        }
    }

    object FetchUrl : AgentTool {
        override val scopes = setOf(Scopes.INTERNET)
        override val name = "fetch_url"
        override val description = "Read a web page as plain text (first part only)."
        override val params = listOf(ToolParam("url", "string", "the full http(s) address"))
        override val needsConfirm = false
        override fun describe(args: JSONObject) = "Read ${args.str("url")}"
        override suspend fun run(ctx: ToolContext, args: JSONObject): String = withContext(Dispatchers.IO) {
            val url = args.str("url").let { if (it.startsWith("http")) it else "https://$it" }
            val text = htmlToText(httpGet(url))
            if (text.length > 3500) text.take(3500) + "\n[cut]" else text
        }
    }

    object OpenUrl : AgentTool {
        override val scopes = setOf(Scopes.INTERNET)
        override val name = "open_url"
        override val description = "Open a web address in the user's browser."
        override val params = listOf(ToolParam("url", "string", "the address to open"))
        override val needsConfirm = true
        override fun describe(args: JSONObject) = "Open ${args.str("url")} in the browser"
        override suspend fun run(ctx: ToolContext, args: JSONObject): String {
            val url = args.str("url").let { if (it.startsWith("http")) it else "https://$it" }
            return if (startSafely(ctx.context, Intent(Intent.ACTION_VIEW, Uri.parse(url)))) "Opened." else "No browser could open it."
        }
    }
}

// ---------------------------------------------------------------- Skills

object SkillTool : AgentTool {
    override val scopes = setOf(Scopes.SKILLS)
    override val name = "read_skill"
    override val description = "Load the full instructions of one of your skills before you follow it."
    override val params = listOf(ToolParam("name", "string", "the skill name from the list"))
    override val needsConfirm = false
    override fun describe(args: JSONObject) = "Read the skill \"${args.str("name")}\""
    override suspend fun run(ctx: ToolContext, args: JSONObject): String {
        val wanted = args.str("name")
        val skill = Skills.list(ctx.context).filter { it.id in ctx.agent.skills }
            .firstOrNull { it.name.equals(wanted, ignoreCase = true) }
            ?: Skills.list(ctx.context).filter { it.id in ctx.agent.skills }.firstOrNull { it.name.contains(wanted, ignoreCase = true) }
            ?: return "No skill named \"$wanted\"."
        return skill.instructions.take(6000)
    }
}

// ---------------------------------------------------------------- Phone

object PhoneTools {
    val all: List<AgentTool> get() = listOf(
        OpenApp, SetAlarm, SetTimer, CreateEvent, Flashlight, SetVolume, SetBrightness,
        OpenSettings, BatteryStatus, StorageStatus, ShareText, NavAction,
    )

    object OpenApp : AgentTool {
        override val scopes = setOf(Scopes.DEVICE)
        override val name = "open_app"
        override val example = "open the camera" to """{"name": "Camera"}"""
        override val description = "Open an installed app by its name."
        override val params = listOf(ToolParam("name", "string", "app name, e.g. Camera"))
        override val needsConfirm = true
        override fun describe(args: JSONObject) = "Open ${args.str("name")}"
        override suspend fun run(ctx: ToolContext, args: JSONObject): String {
            val wanted = args.str("name").lowercase()
            if (wanted.isBlank()) return "Error: name is empty"
            val pm = ctx.context.packageManager
            val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val apps = pm.queryIntentActivities(main, PackageManager.MATCH_ALL)
                .map { it to it.loadLabel(pm).toString() }
            val hit = apps.firstOrNull { it.second.equals(wanted, ignoreCase = true) }
                ?: apps.firstOrNull { it.second.lowercase().startsWith(wanted) }
                ?: apps.firstOrNull { it.second.lowercase().contains(wanted) }
                ?: return "No app called ${args.str("name")}."
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setClassName(hit.first.activityInfo.packageName, hit.first.activityInfo.name)
            return if (startSafely(ctx.context, intent)) "Opened ${hit.second}." else "Couldn't open ${hit.second}."
        }
    }

    object SetAlarm : AgentTool {
        override val scopes = setOf(Scopes.ALARMS)
        override val name = "set_alarm"
        override val example = "wake me at 6:45" to """{"hour": 6, "minute": 45}"""
        override val description = "Set an alarm in the clock app."
        override val params = listOf(
            ToolParam("hour", "number", "0-23"),
            ToolParam("minute", "number", "0-59"),
            ToolParam("label", "string", "optional label", required = false),
        )
        override val needsConfirm = true
        override fun describe(args: JSONObject) = String.format(Locale.US, "Set an alarm for %02d:%02d", args.optInt("hour"), args.optInt("minute"))
        override suspend fun run(ctx: ToolContext, args: JSONObject): String {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM)
                .putExtra(AlarmClock.EXTRA_HOUR, args.optInt("hour").coerceIn(0, 23))
                .putExtra(AlarmClock.EXTRA_MINUTES, args.optInt("minute").coerceIn(0, 59))
                .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            args.str("label").takeIf { it.isNotBlank() }?.let { intent.putExtra(AlarmClock.EXTRA_MESSAGE, it) }
            return if (startSafely(ctx.context, intent)) "Alarm set." else "No clock app accepted the alarm."
        }
    }

    object SetTimer : AgentTool {
        override val scopes = setOf(Scopes.ALARMS)
        override val name = "set_timer"
        override val description = "Start a countdown timer."
        override val params = listOf(
            ToolParam("seconds", "number", "length in seconds"),
            ToolParam("label", "string", "optional label", required = false),
        )
        override val needsConfirm = true
        override fun describe(args: JSONObject): String {
            val s = args.optInt("seconds")
            return if (s >= 60) "Start a ${s / 60} min ${s % 60} s timer" else "Start a $s s timer"
        }
        override suspend fun run(ctx: ToolContext, args: JSONObject): String {
            val intent = Intent(AlarmClock.ACTION_SET_TIMER)
                .putExtra(AlarmClock.EXTRA_LENGTH, args.optInt("seconds").coerceIn(1, 86_400))
                .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            args.str("label").takeIf { it.isNotBlank() }?.let { intent.putExtra(AlarmClock.EXTRA_MESSAGE, it) }
            return if (startSafely(ctx.context, intent)) "Timer started." else "No clock app accepted the timer."
        }
    }

    object CreateEvent : AgentTool {
        override val scopes = setOf(Scopes.CALENDAR)
        override val name = "create_event"
        override val description = "Open the calendar with a new event filled in."
        override val params = listOf(
            ToolParam("title", "string", "event title"),
            ToolParam("start", "string", "start time as YYYY-MM-DD HH:MM"),
            ToolParam("end", "string", "end time as YYYY-MM-DD HH:MM", required = false),
            ToolParam("location", "string", "place", required = false),
        )
        override val needsConfirm = true
        override fun describe(args: JSONObject) = "Add \"${args.str("title")}\" at ${args.str("start")} to the calendar"
        override suspend fun run(ctx: ToolContext, args: JSONObject): String {
            val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
            val start = runCatching { fmt.parse(args.str("start"))?.time }.getOrNull()
                ?: return "Error: start must look like 2025-01-31 14:00"
            val end = runCatching { fmt.parse(args.str("end"))?.time }.getOrNull() ?: (start + 60 * 60 * 1000)
            val intent = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
                .putExtra(CalendarContract.Events.TITLE, args.str("title"))
                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start)
                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end)
            args.str("location").takeIf { it.isNotBlank() }?.let { intent.putExtra(CalendarContract.Events.EVENT_LOCATION, it) }
            return if (startSafely(ctx.context, intent)) "Calendar opened with the event. The user saves it there." else "No calendar app found."
        }
    }

    object Flashlight : AgentTool {
        override val scopes = setOf(Scopes.DEVICE)
        override val name = "flashlight"
        override val example = "turn on the flashlight" to """{"on": true}"""
        override val description = "Turn the flashlight on or off."
        override val params = listOf(ToolParam("on", "boolean", "true for on, false for off"))
        override val needsConfirm = true
        override fun describe(args: JSONObject) = if (args.optBoolean("on")) "Turn the flashlight on" else "Turn the flashlight off"
        override suspend fun run(ctx: ToolContext, args: JSONObject): String {
            val cm = ctx.context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return "No camera service."
            val id = cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
                ?: return "This phone has no flashlight."
            return runCatching { cm.setTorchMode(id, args.optBoolean("on")); if (args.optBoolean("on")) "Flashlight on." else "Flashlight off." }
                .getOrElse { "Couldn't change the flashlight: ${it.message}" }
        }
    }

    object SetVolume : AgentTool {
        override val scopes = setOf(Scopes.DEVICE)
        override val name = "set_volume"
        override val description = "Set a volume level."
        override val params = listOf(
            ToolParam("level", "number", "0-100 percent"),
            ToolParam("stream", "string", "media, ring, alarm or notification", required = false),
        )
        override val needsConfirm = true
        override fun describe(args: JSONObject) = "Set ${args.str("stream").ifBlank { "media" }} volume to ${args.optInt("level")}%"
        override suspend fun run(ctx: ToolContext, args: JSONObject): String {
            val am = ctx.context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val stream = when (args.str("stream").lowercase()) {
                "ring", "ringer" -> AudioManager.STREAM_RING
                "alarm" -> AudioManager.STREAM_ALARM
                "notification", "notifications" -> AudioManager.STREAM_NOTIFICATION
                else -> AudioManager.STREAM_MUSIC
            }
            val max = am.getStreamMaxVolume(stream)
            val v = (args.optInt("level").coerceIn(0, 100) * max + 50) / 100
            return runCatching { am.setStreamVolume(stream, v, AudioManager.FLAG_SHOW_UI); "Volume set to ${args.optInt("level")}%." }
                .getOrElse { "Android didn't allow that change (Do Not Disturb may block it)." }
        }
    }

    object SetBrightness : AgentTool {
        override val scopes = setOf(Scopes.DEVICE)
        override val name = "set_brightness"
        override val description = "Set screen brightness."
        override val params = listOf(ToolParam("level", "number", "0-100 percent"))
        override val needsConfirm = true
        override fun describe(args: JSONObject) = "Set brightness to ${args.optInt("level")}%"
        override suspend fun run(ctx: ToolContext, args: JSONObject): String {
            val pct = args.optInt("level").coerceIn(0, 100)
            if (Settings.System.canWrite(ctx.context)) {
                val ok = runCatching {
                    Settings.System.putInt(ctx.context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
                    Settings.System.putInt(ctx.context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, (pct * 255 + 50) / 100)
                }.isSuccess
                if (ok) return "Brightness set to $pct%."
            }
            val activity = ctx.activity ?: return "MAD can't change system brightness. Turn on Modify system settings for MAD."
            withContext(Dispatchers.Main) {
                activity.window.attributes = activity.window.attributes.apply { screenBrightness = pct / 100f }
            }
            return "Brightness set to $pct% while this screen is open (system brightness needs Modify system settings)."
        }
    }

    private val settingsPages = mapOf(
        "wifi" to Settings.ACTION_WIFI_SETTINGS,
        "bluetooth" to Settings.ACTION_BLUETOOTH_SETTINGS,
        "display" to Settings.ACTION_DISPLAY_SETTINGS,
        "sound" to Settings.ACTION_SOUND_SETTINGS,
        "battery" to Intent.ACTION_POWER_USAGE_SUMMARY,
        "apps" to Settings.ACTION_APPLICATION_SETTINGS,
        "location" to Settings.ACTION_LOCATION_SOURCE_SETTINGS,
        "accessibility" to Settings.ACTION_ACCESSIBILITY_SETTINGS,
        "notifications" to Settings.ACTION_APP_NOTIFICATION_SETTINGS,
        "storage" to Settings.ACTION_INTERNAL_STORAGE_SETTINGS,
        "date" to Settings.ACTION_DATE_SETTINGS,
        "language" to Settings.ACTION_LOCALE_SETTINGS,
        "mobile_data" to Settings.ACTION_DATA_ROAMING_SETTINGS,
        "airplane" to Settings.ACTION_AIRPLANE_MODE_SETTINGS,
        "nfc" to Settings.ACTION_NFC_SETTINGS,
        "security" to Settings.ACTION_SECURITY_SETTINGS,
        "main" to Settings.ACTION_SETTINGS,
    )

    object OpenSettings : AgentTool {
        override val scopes = setOf(Scopes.DEVICE)
        override val name = "open_settings"
        override val description = "Open a page of the phone's Settings."
        override val params = listOf(ToolParam("page", "string", settingsPages.keys.joinToString("|")))
        override val needsConfirm = true
        override fun describe(args: JSONObject) = "Open ${args.str("page").ifBlank { "main" }} settings"
        override suspend fun run(ctx: ToolContext, args: JSONObject): String {
            val page = args.str("page").lowercase().replace(' ', '_')
            // MAD OS is never sent to Accessibility settings.
            if (page == "accessibility" && MadOsRuntime.isMadOs(ctx.context)) return "That settings page isn't available on this device."
            val action = settingsPages[page] ?: Settings.ACTION_SETTINGS
            val intent = Intent(action)
            if (action == Settings.ACTION_APP_NOTIFICATION_SETTINGS) intent.putExtra(Settings.EXTRA_APP_PACKAGE, ctx.context.packageName)
            return if (startSafely(ctx.context, intent) || startSafely(ctx.context, Intent(Settings.ACTION_SETTINGS))) "Settings opened." else "Couldn't open Settings."
        }
    }

    object BatteryStatus : AgentTool {
        override val scopes = setOf(Scopes.DEVICE)
        override val name = "battery_status"
        override val example = "how much battery do I have?" to "{}"
        override val description = "Read battery level and charging state."
        override val params = emptyList<ToolParam>()
        override val needsConfirm = false
        override fun describe(args: JSONObject) = "Read the battery"
        override suspend fun run(ctx: ToolContext, args: JSONObject): String {
            val bm = ctx.context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            val charging = bm.isCharging
            return "Battery $level%, " + if (charging) "charging." else "not charging."
        }
    }

    object StorageStatus : AgentTool {
        override val scopes = setOf(Scopes.FILES)
        override val name = "storage_status"
        override val description = "Read free and total storage and RAM."
        override val params = emptyList<ToolParam>()
        override val needsConfirm = false
        override fun describe(args: JSONObject) = "Read storage"
        override suspend fun run(ctx: ToolContext, args: JSONObject): String {
            val st = StatFs(Environment.getDataDirectory().path)
            val am = ctx.context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            val mi = android.app.ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
            return "Storage: ${formatBytes(st.availableBytes)} free of ${formatBytes(st.totalBytes)}. RAM: ${formatBytes(mi.availMem)} free of ${formatBytes(mi.totalMem)}."
        }
    }

    object ShareText : AgentTool {
        override val scopes = setOf(Scopes.DEVICE)
        override val name = "share_text"
        override val description = "Open the share sheet with some text, so the user picks an app."
        override val params = listOf(ToolParam("text", "string", "what to share"))
        override val needsConfirm = true
        override fun describe(args: JSONObject) = "Share: ${args.str("text").take(80)}"
        override suspend fun run(ctx: ToolContext, args: JSONObject): String {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, args.str("text"))
            return if (startSafely(ctx.context, Intent.createChooser(send, null))) "Share sheet opened." else "Couldn't share."
        }
    }

    object NavAction : AgentTool {
        override val scopes = setOf(Scopes.NAVIGATION)
        override val name = "nav_action"
        override val description = "Press Back, Home or Recents, or pull down notifications (uses MAD's accessibility service)."
        override val params = listOf(ToolParam("action", "string", "back|home|recents|notifications"))
        override val needsConfirm = true
        override fun describe(args: JSONObject) = "Press ${args.str("action")}"
        override suspend fun run(ctx: ToolContext, args: JSONObject): String {
            val service = MadAccessibilityService.instance
                ?: return if (MadOsRuntime.isMadOs(ctx.context)) "Back, Home and Recents aren't available through this tool on this device."
                else "MAD's accessibility service is off, so I can't press buttons. Turn on Mad Launcher under Settings > Accessibility."
            val action = when (args.str("action").lowercase()) {
                "back" -> AccessibilityService.GLOBAL_ACTION_BACK
                "home" -> AccessibilityService.GLOBAL_ACTION_HOME
                "recents", "recent", "overview" -> AccessibilityService.GLOBAL_ACTION_RECENTS
                "notifications" -> AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS
                else -> return "Unknown action."
            }
            return if (service.performGlobalAction(action)) "Done." else "Android refused that action."
        }
    }
}

