package com.madlauncher.ai

import android.app.Activity
import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.json.JSONObject

/** SKIP = not now: nothing is saved and the agent carries on without it. */
enum class AccessChoice { ONCE, ALWAYS, DENY, SKIP }

/** What the chat screen provides when an agent needs something from the user. */
interface AccessHandler {
    /** Shows "<agent> wants access to <scope>: <why>" and waits for the choice. */
    suspend fun request(agent: LocalAgent, scope: Scope, why: String): AccessChoice

    /** Asks Android for runtime permissions. True when all of them are granted. */
    suspend fun ensureAndroid(permissions: List<String>): Boolean
}

/** The one tool every agent with something left to ask for can see. It is how a model asks for access. */
class RequestAccessTool(private val options: List<Scope>) : AgentTool {
    override val name = NAME
    override val scopes: Set<String> = emptySet()
    override val description =
        "Ask the user for access you don't have yet, only when none of your tools can do the job. Possible scopes: " +
            options.joinToString("; ") { it.id + " (" + it.why + ")" } + "."
    override val params = listOf(
        ToolParam("scope", "string", "one of: " + options.joinToString("|") { it.id }),
        ToolParam("reason", "string", "why you need it, in a few words"),
    )
    override val needsConfirm = false
    override suspend fun run(ctx: ToolContext, args: JSONObject): String = ""

    companion object { const val NAME = "request_access" }
}

/**
 * Runs one user turn: generate, look for a tool call, ask the user if needed, run the tool,
 * feed the result back, and repeat until the model answers in plain words.
 * The model only sees tools from scopes the agent holds; anything else goes through an access request.
 */
class AgentRunner(
    private val context: Context,
    private val agent: LocalAgent,
    private val activity: Activity?,
) {
    /** Called before a tool that changes something. Return true to allow. */
    fun interface Confirm {
        suspend fun ask(tool: AgentTool, call: ToolCall): Boolean
    }

    interface Events {
        /** Streaming text of the reply being written (whole text so far). */
        fun onPartial(text: String)
        /** A finished message to add to the chat. */
        fun onMessage(message: ChatMessage)
    }

    fun systemPrompt(tools: List<AgentTool>, grantedScopes: Set<String>): String = buildString {
        append(agent.systemPrompt.trim())
        append("\n\nNow: ").append(SimpleDateFormat("EEEE yyyy-MM-dd HH:mm", Locale.US).format(Date()))
        append(". Phone language: ").append(Locale.getDefault().displayLanguage).append('.')
        if (Scopes.SKILLS in grantedScopes) {
            val skills = Skills.list(context).filter { it.id in agent.skills }
            if (skills.isNotEmpty()) {
                append("\n\nYour skills (call read_skill with the name to get the full instructions before you follow one):\n")
                skills.forEach { append("- ").append(it.name).append(": ").append(it.description).append('\n') }
                // Short skills go straight into the prompt so small models don't need the extra step.
                val inline = skills.filter { it.instructions.length < 1200 }
                if (inline.isNotEmpty() && skills.size <= 3) {
                    inline.forEach { append("\n## Skill: ").append(it.name).append('\n').append(it.instructions).append('\n') }
                }
            }
        }
        if (tools.isNotEmpty()) append("\n\n").append(ToolProtocol.instructions(tools))
    }

    /** Builds what the model sees from the saved chat. */
    fun turns(history: List<ChatMessage>, tools: List<AgentTool>, grantedScopes: Set<String>): List<LlmTurn> {
        val out = mutableListOf(LlmTurn("system", systemPrompt(tools, grantedScopes)))
        history.filterNot { it.error }.forEach { m ->
            when (m.role) {
                "user" -> out += LlmTurn("user", m.text)
                "assistant" -> out += LlmTurn("assistant", m.text)
                "tool" -> out += LlmTurn("user", ToolProtocol.resultMessage(m.tool ?: "tool", m.text))
            }
        }
        return out
    }

    private suspend fun resolve(scope: Scope, why: String, once: MutableSet<String>, events: Events, access: AccessHandler): Boolean {
        val store = AiPermissions.store(context)
        val choice = access.request(agent, scope, why)
        val note = when (choice) {
            AccessChoice.ONCE -> { once += scope.id; AccessNote.encode(AccessNote.ONCE, scope.id) }
            AccessChoice.ALWAYS -> { store.set(agent.id, scope.id, ScopeState.ALLOWED); AccessNote.encode(AccessNote.ALWAYS, scope.id, agent.name) }
            AccessChoice.DENY -> { store.set(agent.id, scope.id, ScopeState.NOT_ALLOWED); AccessNote.encode(AccessNote.DENY, scope.id, agent.name) }
            AccessChoice.SKIP -> AccessNote.encode(AccessNote.SKIP, scope.id)
        }
        events.onMessage(ChatMessage("access", note, tool = scope.id))
        if (choice == AccessChoice.DENY || choice == AccessChoice.SKIP) return false
        val need = AiPermissions.missingAndroid(context, scope.id)
        if (need.isNotEmpty()) access.ensureAndroid(need)
        return true
    }

    suspend fun reply(history: List<ChatMessage>, confirm: Confirm, events: Events, access: AccessHandler): Result<Unit> {
        val model = ModelStore.find(context, agent.modelId)
            ?: return Result.failure(IllegalStateException("Pick a model for this agent in its settings."))
        LocalLlm.ensure(context, model, agent.contextLength).onFailure { return Result.failure(it) }
        val store = AiPermissions.store(context)
        val once = mutableSetOf<String>()
        val usable = AgentTools.all.filterNot { it.name in agent.disabledTools }
        val hasSkills = agent.skills.isNotEmpty()
        val working = history.toMutableList()

        // The user asked for something that needs a scope the agent doesn't hold yet.
        val lastUser = history.lastOrNull { it.role == "user" }?.text.orEmpty()
        ScopeFilter.detect(lastUser, store.load(agent.id), once, usable).take(3).forEach { scope ->
            resolve(scope, AccessWhy.MESSAGE, once, events, access)
        }

        var steps = 0
        while (true) {
            val grants = store.load(agent.id)
            val visible = ScopeFilter.visible(usable, grants, once, emptySet(), hasSkills)
            val requestable = ScopeFilter.requestable(usable, grants, once)
            val offered = if (requestable.isEmpty()) visible else visible + RequestAccessTool(requestable)
            val text = StringBuilder()
            val result = LocalLlm.generate(turns(working, offered, ScopeFilter.granted(grants, once)), agent.sampling()) { piece ->
                text.append(piece)
                events.onPartial(text.toString())
            }
            val reply = result.getOrElse { return Result.failure(it) }.trim()
            val names = usable.map { it.name }.toSet() + RequestAccessTool.NAME
            val call = if (steps < agent.maxToolSteps) ToolProtocol.parse(reply, names) else null
            if (call == null) {
                val msg = ChatMessage("assistant", reply.ifBlank { "…" })
                working += msg
                events.onMessage(msg)
                return Result.success(Unit)
            }
            steps++
            // Keep the raw call so the model sees what it asked for next turn.
            val callMsg = ChatMessage("assistant", reply, tool = call.name)
            working += callMsg
            events.onMessage(callMsg)

            val output: String
            if (call.name == RequestAccessTool.NAME) {
                val scope = Scopes.find(call.args.optString("scope"))
                output = when {
                    scope == null -> "Unknown scope. Choose one of: " + requestable.joinToString(", ") { it.id }
                    grants.state(scope.id) == ScopeState.NOT_ALLOWED -> "The user refused ${scope.title} for this agent. Don't ask again; tell them you can't do that."
                    scope.id in ScopeFilter.granted(grants, once) -> "${scope.title} is already allowed."
                    scope !in requestable -> "There is nothing you can do with ${scope.title}."
                    else -> {
                        val why = call.args.optString("reason").trim().ifBlank { AccessWhy.scope(scope.id) }
                        if (resolve(scope, why, once, events, access)) {
                            val now = ScopeFilter.visible(usable, store.load(agent.id), once, emptySet(), hasSkills)
                                .filter { scope.id in it.scopes }.joinToString(", ") { it.name }
                            "Access to ${scope.title} granted. You can now use: $now."
                        } else {
                            "The user declined access to ${scope.title}. Tell them you can't do that without it."
                        }
                    }
                }
            } else {
                val tool = usable.first { it.name == call.name }
                var blocked: String? = null
                for (sid in ScopeFilter.missing(tool, grants, once)) {
                    val scope = Scopes.byId[sid] ?: continue
                    if (grants.state(sid) == ScopeState.NOT_ALLOWED) {
                        blocked = "The user has not allowed ${scope.title} for this agent. Tell them you can't do that."
                        break
                    }
                    if (!resolve(scope, AccessWhy.WANTS + tool.describe(call.args).replaceFirstChar { it.lowercase() }, once, events, access)) {
                        blocked = "The user declined access to ${scope.title}. Tell them you can't do that without it."
                        break
                    }
                }
                if (blocked == null) {
                    val androidMissing = tool.scopes.flatMap { AiPermissions.missingAndroid(context, it) }
                    if (androidMissing.isNotEmpty() && !access.ensureAndroid(androidMissing)) {
                        blocked = "Android has not given MAD the permission this needs. Tell the user to allow it."
                    }
                }
                output = if (blocked != null) {
                    blocked
                } else if (tool.needsConfirm && !agent.autoApprove && !confirm.ask(tool, call)) {
                    "The user declined this action."
                } else {
                    runCatching { tool.run(ToolContext(context, agent, activity), call.args) }
                        .getOrElse { "Error: ${it.message ?: it.javaClass.simpleName}" }
                }
            }
            val resultMsg = ChatMessage("tool", output.take(4000), tool = call.name)
            working += resultMsg
            events.onMessage(resultMsg)
            events.onPartial("")
        }
    }
}


