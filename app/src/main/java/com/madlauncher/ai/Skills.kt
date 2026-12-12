package com.madlauncher.ai

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A skill: a name, a one-line description and instructions, saved as SKILL.md style markdown. */
data class Skill(
    val id: String,
    val name: String,
    val description: String,
    val instructions: String,
) {
    fun toMarkdown(): String = buildString {
        append("---\n")
        append("name: ").append(name.replace("\n", " ")).append('\n')
        append("description: ").append(description.replace("\n", " ")).append('\n')
        append("---\n\n")
        append(instructions.trim()).append('\n')
    }
}

object Skills {
    fun dir(context: Context): File = File(context.filesDir, "ai/skills").apply { mkdirs() }

    fun list(context: Context): List<Skill> =
        dir(context).listFiles { f -> f.name.endsWith(".md") }.orEmpty()
            .mapNotNull { f -> runCatching { parse(f.readText(), f.name.removeSuffix(".md")) }.getOrNull() }
            .sortedBy { it.name.lowercase() }

    fun save(context: Context, skill: Skill) {
        File(dir(context), skill.id + ".md").writeText(skill.toMarkdown())
    }

    fun delete(context: Context, id: String) {
        File(dir(context), "$id.md").delete()
    }

    /**
     * Reads YAML-ish front matter (name, description) and keeps the rest as instructions.
     * Without front matter the first heading is the name and the first paragraph the description.
     */
    fun parse(markdown: String, id: String = UUID.randomUUID().toString()): Skill {
        val text = markdown.replace("\r\n", "\n").trimStart('\uFEFF')
        var name = ""
        var description = ""
        var body = text
        if (text.startsWith("---")) {
            val end = text.indexOf("\n---", 3)
            if (end > 0) {
                val front = text.substring(3, end)
                body = text.substring(end + 4).trimStart('-', '\n')
                front.lines().forEach { line ->
                    val k = line.substringBefore(':').trim().lowercase()
                    val v = line.substringAfter(':', "").trim().trim('"', '\'')
                    when (k) {
                        "name", "title" -> name = v
                        "description" -> description = v
                    }
                }
            }
        }
        if (name.isBlank()) {
            name = body.lines().firstOrNull { it.trim().startsWith("#") }?.trim()?.trimStart('#')?.trim()
                ?: "Skill"
        }
        if (description.isBlank()) {
            description = body.lines().map { it.trim() }.firstOrNull { it.isNotEmpty() && !it.startsWith("#") }?.take(160).orEmpty()
        }
        return Skill(id = id, name = name.take(80), description = description.take(300), instructions = body.trim())
    }

    /** GitHub "blob" links become raw links so the markdown comes back, not the web page. */
    fun rawUrl(url: String): String {
        val u = url.trim()
        val m = Regex("""https?://github\.com/([^/]+)/([^/]+)/blob/(.+)""").matchEntire(u)
        return if (m != null) "https://raw.githubusercontent.com/${m.groupValues[1]}/${m.groupValues[2]}/${m.groupValues[3]}" else u
    }

    suspend fun importUrl(context: Context, url: String): Skill = withContext(Dispatchers.IO) {
        val conn = URL(rawUrl(url)).openConnection() as HttpURLConnection
        conn.connectTimeout = 15_000
        conn.readTimeout = 15_000
        conn.setRequestProperty("User-Agent", "MADLauncher-AI")
        val text = try {
            if (conn.responseCode !in 200..299) throw IllegalStateException("Server error ${conn.responseCode}")
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
        if (text.length > 200_000) throw IllegalStateException("That file is too big for a skill")
        val skill = parse(text, UUID.randomUUID().toString())
        save(context, skill)
        skill
    }

    fun importText(context: Context, text: String): Skill {
        val skill = parse(text, UUID.randomUUID().toString())
        save(context, skill)
        return skill
    }
}
