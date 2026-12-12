package com.madlauncher.ai

import org.json.JSONObject

/** What the model asked for: a tool name and its arguments. */
data class ToolCall(val name: String, val args: JSONObject, val before: String)

/**
 * Plain JSON tool calls, because small local models differ in their native formats.
 * The model replies with only {"tool": "name", "args": {...}}. We also accept the common
 * variants ("name"/"arguments", <tool_call> tags, code fences).
 */
object ToolProtocol {
    const val RESULT_PREFIX = "TOOL_RESULT"

    fun instructions(tools: List<AgentTool>): String = buildString {
        append("You can use tools. To use one, reply with ONLY one JSON object and nothing else, for example:\n")
        append("{\"tool\": \"").append(tools.firstOrNull()?.name ?: "tool_name").append("\", \"args\": {")
        tools.firstOrNull()?.params?.firstOrNull()?.let { append("\"").append(it.name).append("\": \"...\"") }
        append("}}\n")
        append("You then get a message that starts with ").append(RESULT_PREFIX).append(". Use it to answer the user in plain words, or call another tool. ")
        append("Only use a tool when it helps. Never make up tool results. If the user only chats, just answer.\n")
        append("Tools:\n")
        tools.forEach { t ->
            append("- ").append(t.name).append('(')
            append(t.params.joinToString(", ") { p -> p.name + (if (p.required) "" else "?") + ": " + p.type })
            append("): ").append(t.description)
            if (t.params.isNotEmpty()) {
                append(" Args: ")
                append(t.params.joinToString("; ") { p -> p.name + " = " + p.description })
            }
            append('\n')
        }
    }

    fun resultMessage(name: String, result: String): String = "$RESULT_PREFIX $name:\n$result"

    /** Finds the first JSON object in [text] that names a known tool. */
    fun parse(text: String, known: Set<String>): ToolCall? {
        var i = text.indexOf('{')
        while (i >= 0) {
            val end = matchingBrace(text, i)
            if (end > i) {
                val obj = runCatching { JSONObject(text.substring(i, end + 1)) }.getOrNull()
                val call = obj?.let { fromJson(it, known) }
                if (call != null) {
                    val before = text.substring(0, i)
                        .replace("<tool_call>", "")
                        .replace(Regex("```(json)?\\s*$"), "")
                        .trim()
                    return call.copy(before = before)
                }
            }
            i = text.indexOf('{', i + 1)
        }
        return null
    }

    private fun fromJson(o: JSONObject, known: Set<String>): ToolCall? {
        val inner = o.optJSONObject("function")
        val name = listOf(o.optString("tool"), o.optString("name"), inner?.optString("name").orEmpty())
            .firstOrNull { it.isNotBlank() && it in known } ?: return null
        val rawArgs = o.opt("args") ?: o.opt("arguments") ?: o.opt("parameters") ?: inner?.opt("arguments")
        val args = when (rawArgs) {
            is JSONObject -> rawArgs
            is String -> runCatching { JSONObject(rawArgs) }.getOrElse { JSONObject() }
            else -> {
                // Flat form: {"tool": "x", "query": "..."}
                val flat = JSONObject()
                o.keys().forEach { k -> if (k != "tool" && k != "name") flat.put(k, o.get(k)) }
                flat
            }
        }
        return ToolCall(name, args, "")
    }

    /** Index of the brace closing the one at [start], skipping braces inside strings. */
    fun matchingBrace(text: String, start: Int): Int {
        var depth = 0
        var inString = false
        var escape = false
        for (j in start until text.length) {
            val c = text[j]
            if (inString) {
                when {
                    escape -> escape = false
                    c == '\\' -> escape = true
                    c == '"' -> inString = false
                }
                continue
            }
            when (c) {
                '"' -> inString = true
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return j
                }
            }
        }
        return -1
    }

    /** True while streamed text looks like the start of a tool call, so the UI can hide raw JSON. */
    fun looksLikeCall(partial: String): Boolean {
        val t = partial.trimStart()
        return t.startsWith("{") || t.startsWith("<tool_call>") || t.startsWith("```json") || t.startsWith("```{")
    }
}
