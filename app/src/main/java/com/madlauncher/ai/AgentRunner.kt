package com.madlauncher.ai

import android.app.Activity
import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Runs one user turn: generate, look for a tool call, ask the user if needed, run the tool,
 * feed the result back, and repeat until the model answers in plain words.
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

    fun systemPrompt(tools: List<AgentTool>): String = buildString {
        append(agent.systemPrompt.trim())
        append("\n\nNow: ").append(SimpleDateFormat("EEEE yyyy-MM-dd HH:mm", Locale.US).format(Date()))
        append(". Phone language: ").append(Locale.getDefault().displayLanguage).append('.')
        if (Capabilities.SKILLS in agent.capabilities) {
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
    fun turns(history: List<ChatMessage>, tools: List<AgentTool>): List<LlmTurn> {
        val out = mutableListOf(LlmTurn("system", systemPrompt(tools)))
        history.filterNot { it.error }.forEach { m ->
            when (m.role) {
                "user" -> out += LlmTurn("user", m.text)
                "assistant" -> out += LlmTurn("assistant", m.text)
                "tool" -> out += LlmTurn("user", ToolProtocol.resultMessage(m.tool ?: "tool", m.text))
            }
        }
        return out
    }

    suspend fun reply(history: List<ChatMessage>, confirm: Confirm, events: Events): Result<Unit> {
        val model = ModelStore.find(context, agent.modelId)
            ?: return Result.failure(IllegalStateException("Pick a model for this agent in its settings."))
        LocalLlm.ensure(context, model, agent.contextLength).onFailure { return Result.failure(it) }
        val tools = Capabilities.toolsFor(context, agent)
        val known = tools.map { it.name }.toSet()
        val working = history.toMutableList()
        var steps = 0
        while (true) {
            val text = StringBuilder()
            val result = LocalLlm.generate(turns(working, tools), agent.sampling()) { piece ->
                text.append(piece)
                events.onPartial(text.toString())
            }
            val reply = result.getOrElse { return Result.failure(it) }.trim()
            val call = if (tools.isNotEmpty() && steps < agent.maxToolSteps) ToolProtocol.parse(reply, known) else null
            if (call == null) {
                val msg = ChatMessage("assistant", reply.ifBlank { "…" })
                working += msg
                events.onMessage(msg)
                return Result.success(Unit)
            }
            steps++
            val tool = tools.first { it.name == call.name }
            // Keep the raw call so the model sees what it asked for next turn.
            val callMsg = ChatMessage("assistant", reply, tool = tool.name)
            working += callMsg
            events.onMessage(callMsg)
            val allowed = !tool.needsConfirm || agent.autoApprove || confirm.ask(tool, call)
            val output = if (!allowed) {
                "The user declined this action."
            } else {
                runCatching { tool.run(ToolContext(context, agent, activity), call.args) }
                    .getOrElse { "Error: ${it.message ?: it.javaClass.simpleName}" }
            }
            val resultMsg = ChatMessage("tool", output.take(4000), tool = tool.name)
            working += resultMsg
            events.onMessage(resultMsg)
            events.onPartial("")
        }
    }
}
