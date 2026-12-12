package com.madlauncher.ai

import org.json.JSONObject

/**
 * What an agent may touch on the phone. Every tool names the scopes it needs ([AgentTool.scopes]).
 * An agent starts with none: its tools are not even listed to the model until the user allows a scope.
 */
data class Scope(
    val id: String,
    val title: String,
    /** One line for the settings screen. */
    val summary: String,
    /** Shown on the request card: "<Agent> wants access to <title>: <why>". */
    val why: String,
    /** If the user's message matches, the agent asks for this scope before answering. Null = never. */
    val trigger: Regex? = null,
)

object Scopes {
    const val INTERNET = "internet"
    const val CONTACTS = "contacts"
    const val PHOTOS = "photos"
    const val FILES = "files"
    const val CALENDAR = "calendar"
    const val LOCATION = "location"
    const val CAMERA = "camera"
    const val MICROPHONE = "microphone"
    const val PHONE_SMS = "phone_sms"
    const val NOTIFICATIONS = "notifications"
    const val ALARMS = "alarms"
    const val DEVICE = "device"
    const val NAVIGATION = "navigation"
    const val SKILLS = "skills"

    private fun rx(p: String) = Regex(p, RegexOption.IGNORE_CASE)

    val all: List<Scope> = listOf(
        Scope(INTERNET, "Internet", "Search the web and read pages.",
            "search the web and read web pages",
            rx("""\b(search (the )?(web|internet|online)|google|look (it |that |this )?up|on the (web|internet)|news|weather|website|https?://|www\.)""")),
        Scope(CONTACTS, "Contacts", "Look people up in your contacts.",
            "look up people and phone numbers in your contacts",
            rx("""\b(contacts?|phone ?book|phone number of|number for)\b""")),
        Scope(PHOTOS, "Photos & media", "List your recent photos (names, dates, albums).",
            "see which photos you have taken recently (names, dates and albums, not the pictures themselves)",
            rx("""\b(photos?|pictures?|gallery|screenshots?|images?)\b""")),
        Scope(FILES, "Files & storage", "Read free space and list folders.",
            "check free storage and list files in your folders",
            rx("""\b(files?|folders?|downloads?|storage|disk space|free space)\b""")),
        Scope(CALENDAR, "Calendar", "Add events to your calendar.",
            "add events to your calendar",
            rx("""\b(calendar|appointment|meeting|add an event)\b""")),
        Scope(LOCATION, "Location", "Read your approximate location.",
            "read your approximate location",
            rx("""\b(where am i|my location|near me|nearby|current location|gps)\b""")),
        Scope(CAMERA, "Camera", "Open the camera app.",
            "open the camera app",
            rx("""\b(camera|selfie)\b""")),
        Scope(MICROPHONE, "Microphone", "Listen through the microphone (no tool uses this yet).",
            "listen through the microphone"),
        Scope(PHONE_SMS, "Phone & SMS", "Start a call or a text message (you press call/send).",
            "start phone calls and text messages for you to confirm in the phone and messages apps",
            rx("""\b(call (him|her|them|my|mom|dad|\+?\d)|dial|sms|text message|send (him |her |them )?a text)\b""")),
        Scope(NOTIFICATIONS, "Notifications", "Show notifications from MAD.",
            "show notifications on this phone",
            rx("""\b(notify me|send me a notification|show a notification)\b""")),
        Scope(ALARMS, "Alarms & timers", "Set alarms and timers.",
            "set alarms and timers",
            rx("""\b(alarm|timer|wake me|remind me|countdown)\b""")),
        Scope(DEVICE, "Device controls", "Open apps and settings, flashlight, volume, brightness, battery, share.",
            "open apps and settings, use the flashlight, change volume and brightness, read the battery and share text",
            rx("""\b(flashlight|torch|volume|brightness|battery|launch|open (the )?(app|settings|wi-?fi settings))\b""")),
        Scope(NAVIGATION, "System navigation", "Press Back, Home and Recents (uses the accessibility service).",
            "press Back, Home and Recents for you",
            rx("""\b(go (back|home)|press (back|home|recents)|recent apps|recents)\b""")),
        Scope(SKILLS, "Skills", "Use the skills you picked for this agent.",
            "read the skills you picked for it"),
    )

    val byId: Map<String, Scope> = all.associateBy { it.id }

    /** Accepts an id or a title, e.g. "phone_sms", "Photos & media", "photos". */
    fun find(text: String?): Scope? {
        val t = text?.trim()?.lowercase().orEmpty()
        if (t.isEmpty()) return null
        byId[t]?.let { return it }
        all.firstOrNull { it.title.lowercase() == t }?.let { return it }
        return all.firstOrNull { t in it.id || it.id in t || it.title.lowercase().startsWith(t) }
    }

    fun title(id: String): String = byId[id]?.title ?: id

    /** Android runtime permissions MAD needs before this scope's tools work. */
    fun androidPermissions(scopeId: String, sdk: Int): List<String> = when (scopeId) {
        CONTACTS -> listOf("android.permission.READ_CONTACTS")
        PHOTOS -> listOf(if (sdk >= 33) "android.permission.READ_MEDIA_IMAGES" else "android.permission.READ_EXTERNAL_STORAGE")
        FILES -> if (sdk <= 32) listOf("android.permission.READ_EXTERNAL_STORAGE") else emptyList()
        LOCATION -> listOf("android.permission.ACCESS_COARSE_LOCATION")
        NOTIFICATIONS -> if (sdk >= 33) listOf("android.permission.POST_NOTIFICATIONS") else emptyList()
        MICROPHONE -> listOf("android.permission.RECORD_AUDIO")
        else -> emptyList()
    }
}

/** What the user chose for one scope on one agent. A scope with no entry is [ASK]. */
enum class ScopeState(val label: String) {
    /** The user said no. The agent can't use it and doesn't ask again until this is changed. */
    NOT_ALLOWED("Not allowed"),
    /** Not granted yet. Its tools stay hidden; the agent may ask when it needs it. */
    ASK("Ask"),
    /** Always allowed for this agent. */
    ALLOWED("Allowed"),
}

/** The saved choices of one agent. Plain data so it can be tested without Android. */
data class PermissionGrants(val states: Map<String, ScopeState> = emptyMap()) {
    fun state(scopeId: String): ScopeState = states[scopeId] ?: ScopeState.ASK
    fun allowed(): Set<String> = states.filterValues { it == ScopeState.ALLOWED }.keys
    fun with(scopeId: String, state: ScopeState): PermissionGrants =
        PermissionGrants(if (state == ScopeState.ASK) states - scopeId else states + (scopeId to state))

    fun toJson(): String {
        val o = JSONObject()
        states.forEach { (k, v) -> if (v != ScopeState.ASK) o.put(k, if (v == ScopeState.ALLOWED) "allow" else "deny") }
        return o.toString()
    }

    companion object {
        fun fromJson(raw: String?): PermissionGrants {
            if (raw.isNullOrBlank()) return PermissionGrants()
            val o = runCatching { JSONObject(raw) }.getOrNull() ?: return PermissionGrants()
            val map = mutableMapOf<String, ScopeState>()
            o.keys().forEach { k ->
                when (o.optString(k)) {
                    "allow" -> map[k] = ScopeState.ALLOWED
                    "deny" -> map[k] = ScopeState.NOT_ALLOWED
                }
            }
            return PermissionGrants(map)
        }

        /**
         * Agents made before scopes existed had Internet / Phone / Skills switched on as whole groups.
         * Internet and Device controls carry over as Allowed (what the user had enabled); everything
         * else, including alarms, calendar and system navigation, goes back to Ask.
         */
        fun migrate(oldCapabilities: Set<String>): PermissionGrants {
            var g = PermissionGrants()
            if ("internet" in oldCapabilities) g = g.with(Scopes.INTERNET, ScopeState.ALLOWED)
            if ("phone" in oldCapabilities) g = g.with(Scopes.DEVICE, ScopeState.ALLOWED)
            if ("skills" in oldCapabilities) g = g.with(Scopes.SKILLS, ScopeState.ALLOWED)
            return g
        }
    }
}

/** Where grants are kept: a tiny key/value seam so tests can use a map and the app uses SharedPreferences. */
interface KeyValueStore {
    fun get(key: String): String?
    fun put(key: String, value: String)
    fun remove(key: String)
}

class MapStore(val map: MutableMap<String, String> = mutableMapOf()) : KeyValueStore {
    override fun get(key: String) = map[key]
    override fun put(key: String, value: String) { map[key] = value }
    override fun remove(key: String) { map.remove(key) }
}

/** Grants saved per agent id, so they survive restarts and never leak to another agent. */
class GrantStore(private val kv: KeyValueStore) {
    fun load(agentId: String): PermissionGrants = PermissionGrants.fromJson(kv.get(KEY + agentId))

    fun save(agentId: String, grants: PermissionGrants) {
        if (grants.states.isEmpty()) kv.remove(KEY + agentId) else kv.put(KEY + agentId, grants.toJson())
    }

    fun set(agentId: String, scopeId: String, state: ScopeState): PermissionGrants =
        load(agentId).with(scopeId, state).also { save(agentId, it) }

    fun reset(agentId: String) = kv.remove(KEY + agentId)

    /** Runs once: gives agents saved before scopes existed the grants their old switches implied. */
    fun migrateOnce(agents: List<LocalAgent>) {
        if (kv.get(MIGRATED) != null) return
        agents.forEach { a ->
            if (kv.get(KEY + a.id) == null) save(a.id, PermissionGrants.migrate(a.capabilities))
        }
        kv.put(MIGRATED, "1")
    }

    companion object {
        private const val KEY = "grants."
        private const val MIGRATED = "migrated.v1"
    }
}

/** Which tools an agent may see, and which scopes it would have to ask for. */
object ScopeFilter {
    /** [once] holds scopes allowed for the current message only. */
    fun granted(grants: PermissionGrants, once: Set<String>): Set<String> = grants.allowed() + once

    fun missing(tool: AgentTool, grants: PermissionGrants, once: Set<String> = emptySet()): List<String> =
        tool.scopes.filter { it !in granted(grants, once) }

    fun visible(
        all: List<AgentTool>,
        grants: PermissionGrants,
        once: Set<String> = emptySet(),
        disabledTools: Set<String> = emptySet(),
        hasSkills: Boolean = true,
    ): List<AgentTool> = all
        .filter { missing(it, grants, once).isEmpty() }
        .filterNot { it.name in disabledTools }
        .filterNot { it.scopes.contains(Scopes.SKILLS) && !hasSkills }

    /** Scopes the agent could still ask for: not granted, not refused, and with at least one tool. */
    fun requestable(all: List<AgentTool>, grants: PermissionGrants, once: Set<String> = emptySet()): List<Scope> {
        val granted = granted(grants, once)
        val withTools = all.flatMap { it.scopes }.toSet()
        return Scopes.all.filter { it.id in withTools && it.id !in granted && grants.state(it.id) == ScopeState.ASK }
    }

    /** Scopes in [Scopes.all] whose trigger matches what the user wrote and that are still undecided. */
    fun detect(text: String, grants: PermissionGrants, once: Set<String> = emptySet(), all: List<AgentTool>): List<Scope> {
        val withTools = all.flatMap { it.scopes }.toSet()
        return requestable(all, grants, once).filter { s -> s.id in withTools && s.trigger?.containsMatchIn(text) == true }
    }
}

/** Starting points for "New agent". They only suggest scopes; the user confirms each one in the chat. */
data class AgentTemplate(
    val id: String,
    val title: String,
    val summary: String,
    val name: String,
    val avatar: String,
    val prompt: String,
    val suggested: List<String>,
)

object AgentTemplates {
    val all: List<AgentTemplate> = listOf(
        AgentTemplate(
            "search", "Search assistant", "Finds things on the web.",
            "Search assistant", "🔎",
            "You are a search assistant on the user's phone. Look things up on the web when you need current facts, then answer briefly and name your source.",
            listOf(Scopes.INTERNET),
        ),
        AgentTemplate(
            "files", "Files assistant", "Helps with storage, files and photos.",
            "Files assistant", "🗂️",
            "You help the user understand what is taking space on their phone and find their files and photos. Be brief and exact.",
            listOf(Scopes.FILES, Scopes.PHOTOS),
        ),
        AgentTemplate(
            "phone", "Phone helper", "Alarms, timers, calendar and device switches.",
            "Phone helper", "📱",
            "You are a phone helper. Do what the user asks with the phone's tools (alarms, timers, calendar, flashlight, volume and so on). Confirm in one short sentence.",
            listOf(Scopes.DEVICE, Scopes.ALARMS, Scopes.CALENDAR),
        ),
        AgentTemplate(
            "blank", "Blank", "No access to anything. Add it later in settings.",
            "Agent", "🤖",
            LocalAgent.DEFAULT_PROMPT,
            emptyList(),
        ),
    )

    fun byId(id: String?): AgentTemplate? = all.firstOrNull { it.id == id }
}


/**
 * Lock-line notes in the chat are saved as codes ("@note:always|internet|Assistant"), not as English,
 * so the chat shows them in the phone's language. [decode] also reads notes saved by the first version.
 */
object AccessNote {
    const val ONCE = "once"
    const val ALWAYS = "always"
    const val DENY = "deny"
    const val SKIP = "skip"
    private const val PREFIX = "@note:"

    fun encode(kind: String, scopeId: String, agentName: String = ""): String =
        PREFIX + kind + "|" + scopeId + "|" + agentName

    data class Parsed(val kind: String, val scopeId: String, val agentName: String)

    fun decode(text: String): Parsed? {
        if (text.startsWith(PREFIX)) {
            val p = text.removePrefix(PREFIX).split('|', limit = 3)
            if (p.size < 2) return null
            return Parsed(p[0], p[1], p.getOrElse(2) { "" })
        }
        // Notes written before they became codes.
        val legacy = listOf(
            Regex("^Always allowed (.+) for (.+)$") to ALWAYS,
            Regex("^Denied (.+) for (.+)$") to DENY,
            Regex("^Allowed (.+) once$") to ONCE,
            Regex("^Skipped (.+)$") to SKIP,
        )
        for ((rx, kind) in legacy) {
            val m = rx.find(text) ?: continue
            val title = m.groupValues[1]
            val scope = Scopes.all.firstOrNull { it.title == title } ?: continue
            return Parsed(kind, scope.id, m.groupValues.getOrElse(2) { "" })
        }
        return null
    }
}

/** Why an access request is shown. Codes stand for fixed texts so they can be translated in the chat. */
object AccessWhy {
    const val MESSAGE = "@why:message"
    const val WANTS = "@why:wants:"
    fun scope(scopeId: String) = "@why:scope:" + scopeId

    sealed interface Parsed {
        data object Message : Parsed
        data class Wants(val action: String) : Parsed
        data class ScopeWhy(val scopeId: String) : Parsed
        data class Free(val text: String) : Parsed
    }

    fun decode(why: String, scope: Scope): Parsed = when {
        why == MESSAGE -> Parsed.Message
        why.startsWith(WANTS) -> Parsed.Wants(why.removePrefix(WANTS))
        why.startsWith("@why:scope:") -> Parsed.ScopeWhy(why.removePrefix("@why:scope:"))
        why == scope.why -> Parsed.ScopeWhy(scope.id)
        else -> Parsed.Free(why)
    }
}
