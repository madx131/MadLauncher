package com.madlauncher.ai

import android.content.Context
import java.io.File
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

/**
 * A local agent: a model plus everything the user chose for it.
 * New per-agent options go in [options] (string map) so old saves keep loading.
 */
data class LocalAgent(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "My agent",
    val avatar: String = "🤖",
    val color: Long = 0xFF5E5CE6,
    val modelId: String? = null,
    val systemPrompt: String = DEFAULT_PROMPT,
    val temperature: Float = 0.7f,
    val topP: Float = 0.9f,
    val topK: Int = 40,
    val repeatPenalty: Float = 1.1f,
    val contextLength: Int = 4096,
    val maxTokens: Int = 512,
    /** Old on/off groups (internet, phone, skills). Only read once to migrate to scopes; see [PermissionGrants.migrate]. */
    val capabilities: Set<String> = emptySet(),
    /** Tools the user switched off inside an enabled capability. */
    val disabledTools: Set<String> = emptySet(),
    /** Skill ids this agent may use. */
    val skills: Set<String> = emptySet(),
    val autoApprove: Boolean = false,
    val maxToolSteps: Int = 4,
    val options: Map<String, String> = emptyMap(),
) {
    fun sampling() = SamplingParams(
        temperature = temperature,
        topP = topP,
        topK = topK,
        repeatPenalty = repeatPenalty,
        maxTokens = maxTokens,
        contextLength = contextLength,
    )

    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("name", name).put("avatar", avatar).put("color", color)
        .put("model", modelId ?: JSONObject.NULL).put("system", systemPrompt)
        .put("temp", temperature.toDouble()).put("topP", topP.toDouble()).put("topK", topK)
        .put("repeat", repeatPenalty.toDouble()).put("ctx", contextLength).put("max", maxTokens)
        .put("caps", JSONArray(capabilities.toList())).put("offTools", JSONArray(disabledTools.toList()))
        .put("skills", JSONArray(skills.toList())).put("auto", autoApprove).put("steps", maxToolSteps)
        .put("options", JSONObject(options as Map<*, *>))

    companion object {
        const val DEFAULT_PROMPT = "You are a helpful assistant running on the user's phone. Answer briefly and clearly."

        fun fromJson(o: JSONObject): LocalAgent {
            fun strings(key: String): Set<String> {
                val a = o.optJSONArray(key) ?: return emptySet()
                return (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() }.toSet()
            }
            val opts = o.optJSONObject("options")
            return LocalAgent(
                id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                name = o.optString("name", "My agent"),
                avatar = o.optString("avatar", "🤖"),
                color = o.optLong("color", 0xFF5E5CE6),
                modelId = if (o.isNull("model")) null else o.optString("model").ifBlank { null },
                systemPrompt = o.optString("system", DEFAULT_PROMPT),
                temperature = o.optDouble("temp", 0.7).toFloat(),
                topP = o.optDouble("topP", 0.9).toFloat(),
                topK = o.optInt("topK", 40),
                repeatPenalty = o.optDouble("repeat", 1.1).toFloat(),
                contextLength = o.optInt("ctx", 4096),
                maxTokens = o.optInt("max", 512),
                capabilities = strings("caps"),
                disabledTools = strings("offTools"),
                skills = strings("skills"),
                autoApprove = o.optBoolean("auto", false),
                maxToolSteps = o.optInt("steps", 4),
                options = opts?.keys()?.asSequence()?.associateWith { opts.optString(it) }.orEmpty(),
            )
        }
    }
}

object AgentStore {
    private const val PREFS = "mad_ai"

    fun load(context: Context): List<LocalAgent> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("agents", null) ?: return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val agents = (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(LocalAgent::fromJson) }
        // Agents saved before scopes existed keep what their old switches allowed. Runs once.
        runCatching { AiPermissions.store(context).migrateOnce(agents) }
        return agents
    }

    fun save(context: Context, agents: List<LocalAgent>) {
        val arr = JSONArray()
        agents.forEach { arr.put(it.toJson()) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("agents", arr.toString()).apply()
    }

    fun upsert(context: Context, agent: LocalAgent): List<LocalAgent> {
        val list = load(context).toMutableList()
        val i = list.indexOfFirst { it.id == agent.id }
        if (i >= 0) list[i] = agent else list += agent
        save(context, list)
        return list
    }

    fun delete(context: Context, id: String): List<LocalAgent> {
        val list = load(context).filterNot { it.id == id }
        save(context, list)
        ChatStore.clear(context, id)
        AiPermissions.store(context).reset(id)
        return list
    }

    fun get(context: Context, id: String): LocalAgent? = load(context).firstOrNull { it.id == id }

    var Context.aiMode: String
        get() = getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("mode", "online") ?: "online"
        set(value) { getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("mode", value).apply() }
}

/** One line in a local chat. Tool calls and results are kept so the model sees them next turn. */
data class ChatMessage(
    val role: String, // user | assistant | tool
    val text: String,
    val tool: String? = null,
    val time: Long = System.currentTimeMillis(),
    val error: Boolean = false,
)

object ChatStore {
    private fun file(context: Context, agentId: String) =
        File(context.filesDir, "ai/chats").apply { mkdirs() }.let { File(it, agentId.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".json") }

    fun load(context: Context, agentId: String): List<ChatMessage> {
        val f = file(context, agentId)
        if (!f.exists()) return emptyList()
        val arr = runCatching { JSONArray(f.readText()) }.getOrNull() ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            ChatMessage(
                role = o.optString("role"),
                text = o.optString("text"),
                tool = o.optString("tool").ifBlank { null },
                time = o.optLong("time"),
                error = o.optBoolean("error"),
            )
        }
    }

    fun save(context: Context, agentId: String, messages: List<ChatMessage>) {
        val arr = JSONArray()
        messages.takeLast(400).forEach { m ->
            arr.put(JSONObject().put("role", m.role).put("text", m.text).put("tool", m.tool ?: "").put("time", m.time).put("error", m.error))
        }
        runCatching { file(context, agentId).writeText(arr.toString()) }
    }

    fun clear(context: Context, agentId: String) {
        file(context, agentId).delete()
    }
}

