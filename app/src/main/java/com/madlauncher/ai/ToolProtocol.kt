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
        append("# Tools\n")
        append("You are allowed to act on this phone and the web with the tools below; the user turned them on for you. ")
        append("When the user's request needs a tool, reply with ONLY one JSON object, no other words:\n")
        append("{\"tool\": \"<name>\", \"args\": {...}}\n")
        val examples = tools.mapNotNull { t -> t.example?.let { t.name to it } }.take(3)
        if (examples.isNotEmpty()) {
            append("Examples:\n")
            examples.forEach { (name, ex) ->
                append("User: ").append(ex.first).append('\n')
                append("Assistant: {\"tool\": \"").append(name).append("\", \"args\": ").append(ex.second).append("}\n")
            }
        }
        append("After the tool runs you get a message that starts with ").append(RESULT_PREFIX).append(". Then answer the user in plain words, or call another tool. ")
        append("If no tool is needed, just answer. Never make up tool results.\n")
        append("Available tools:\n")
        tools.forEach { t ->
            append("- ").append(t.name).append(": ").append(t.description)
            if (t.params.isNotEmpty()) {
                append(" args: ")
                append(t.params.joinToString("; ") { p -> p.name + " (" + p.type + (if (p.required) "" else ", optional") + ") " + p.description })
            } else {
                append(" args: none, use {}")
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
        return parseCallSyntax(text, known)
    }

    /** Small models sometimes write name(arg: value, arg2 = "x") instead of JSON. */
    private fun parseCallSyntax(text: String, known: Set<String>): ToolCall? {
        val m = Regex("""(?<![A-Za-z0-9_])([a-z_]+)\s*\(([^()]*)\)""").findAll(text).firstOrNull { it.groupValues[1] in known } ?: return null
        val args = JSONObject()
        splitArgs(m.groupValues[2]).forEach { part ->
            val sep = part.indexOfFirst { it == ':' || it == '=' }
            if (sep <= 0) return@forEach
            val key = part.substring(0, sep).trim().trim('"', '\'')
            val raw = part.substring(sep + 1).trim()
            val value: Any = when {
                raw.equals("true", true) -> true
                raw.equals("false", true) -> false
                raw.toLongOrNull() != null -> raw.toLong()
                raw.toDoubleOrNull() != null -> raw.toDouble()
                else -> raw.trim('"', '\'')
            }
            if (key.isNotEmpty()) args.put(key, value)
        }
        return ToolCall(m.groupValues[1], args, text.substring(0, m.range.first).trim())
    }

    private fun splitArgs(s: String): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var quote: Char? = null
        for (c in s) {
            when {
                quote != null -> { cur.append(c); if (c == quote) quote = null }
                c == '"' || c == '\'' -> { quote = c; cur.append(c) }
                c == ',' -> { out += cur.toString(); cur.setLength(0) }
                else -> cur.append(c)
            }
        }
        if (cur.isNotBlank()) out += cur.toString()
        return out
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
