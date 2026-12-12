package com.madlauncher.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiAssistantTest {
    private val known = setOf("web_search", "set_alarm", "fetch_url")

    @Test
    fun parsesPlainJsonCall() {
        val call = ToolProtocol.parse("""{"tool": "web_search", "args": {"query": "weather paris"}}""", known)
        assertNotNull(call)
        assertEquals("web_search", call!!.name)
        assertEquals("weather paris", call.args.getString("query"))
        assertEquals("", call.before)
    }

    @Test
    fun parsesFencedCallWithTextBefore() {
        val text = "Let me check.\n```json\n{\"tool\":\"set_alarm\",\"args\":{\"hour\":7,\"minute\":30}}\n```"
        val call = ToolProtocol.parse(text, known)!!
        assertEquals("set_alarm", call.name)
        assertEquals(7, call.args.getInt("hour"))
        assertEquals("Let me check.", call.before)
    }

    @Test
    fun parsesQwenStyleToolCall() {
        val text = "<tool_call>\n{\"name\": \"fetch_url\", \"arguments\": {\"url\": \"https://a.b/{x}\"}}\n</tool_call>"
        val call = ToolProtocol.parse(text, known)!!
        assertEquals("fetch_url", call.name)
        assertEquals("https://a.b/{x}", call.args.getString("url"))
    }

    @Test
    fun parsesStringArgumentsAndFlatForm() {
        val a = ToolProtocol.parse("""{"tool":"web_search","arguments":"{\"query\":\"x\"}"}""", known)!!
        assertEquals("x", a.args.getString("query"))
        val b = ToolProtocol.parse("""{"tool":"web_search","query":"y"}""", known)!!
        assertEquals("y", b.args.getString("query"))
    }

    @Test
    fun parsesFunctionCallSyntax() {
        val call = ToolProtocol.parse("flashlight(on: true)", setOf("flashlight"))!!
        assertEquals("flashlight", call.name)
        assertEquals(true, call.args.getBoolean("on"))
        val alarm = ToolProtocol.parse("Sure! set_alarm(hour=7, minute=30, label=\"gym, early\")", setOf("set_alarm"))!!
        assertEquals(7, alarm.args.getInt("hour"))
        assertEquals("gym, early", alarm.args.getString("label"))
        assertEquals("Sure!", alarm.before)
        assertNull(ToolProtocol.parse("I like print(x) a lot", setOf("flashlight")))
    }

    @Test
    fun ignoresUnknownToolsAndProse() {
        assertNull(ToolProtocol.parse("""{"tool": "rm_rf", "args": {}}""", known))
        assertNull(ToolProtocol.parse("Sure, here is a set {of} braces.", known))
    }

    @Test
    fun braceMatchingSkipsStrings() {
        val s = """{"a": "}{", "b": {"c": 1}} tail"""
        assertEquals(s.indexOf(" tail") - 1, ToolProtocol.matchingBrace(s, 0))
    }

    @Test
    fun skillFrontMatter() {
        val skill = Skills.parse("---\nname: Packing list\ndescription: Make a packing list for a trip\n---\n\n# Steps\n1. Ask where.\n", "id1")
        assertEquals("Packing list", skill.name)
        assertEquals("Make a packing list for a trip", skill.description)
        assertTrue(skill.instructions.startsWith("# Steps"))
        val again = Skills.parse(skill.toMarkdown(), "id1")
        assertEquals(skill, again)
    }

    @Test
    fun skillWithoutFrontMatter() {
        val skill = Skills.parse("# Recipe helper\nTurns a dish into a shopping list.\n\nMore text.", "id2")
        assertEquals("Recipe helper", skill.name)
        assertEquals("Turns a dish into a shopping list.", skill.description)
    }

    @Test
    fun githubBlobBecomesRaw() {
        assertEquals(
            "https://raw.githubusercontent.com/me/repo/main/skills/SKILL.md",
            Skills.rawUrl("https://github.com/me/repo/blob/main/skills/SKILL.md"),
        )
    }

    @Test
    fun quantAndFit() {
        assertEquals("Q4_K_M", HuggingFace.quantOf("qwen2.5-0.5b-instruct-q4_k_m.gguf"))
        assertEquals("Q8_0", HuggingFace.quantOf("Llama-3.2-1B-Instruct-Q8_0.gguf"))
        assertEquals("IQ4_XS", HuggingFace.quantOf("model-IQ4_XS.gguf"))
        val gb = 1024L * 1024 * 1024
        assertEquals(ModelFit.GOOD, HuggingFace.fit(gb / 2, 12 * gb))
        assertEquals(ModelFit.TOO_BIG, HuggingFace.fit(8 * gb, 8 * gb))
    }

    @Test
    fun downloadUrlEncodesPath() {
        assertEquals(
            "https://huggingface.co/a/b/resolve/main/sub%20dir/x.gguf?download=true",
            HuggingFace.downloadUrl("a/b", "sub dir/x.gguf"),
        )
    }

    @Test
    fun oldQueryUrlsStartOnTheSite() {
        assertEquals("https://chatgpt.com/", AiServices.startUrl("https://chatgpt.com/?q={query}"))
        assertEquals("https://x.ai/chat", AiServices.startUrl("x.ai/chat"))
    }

    @Test
    fun parsesDuckDuckGoHtml() {
        val html = """
            <div class="result"><a rel="nofollow" class="result__a" href="//duckduckgo.com/l/?uddg=https%3A%2F%2Fexample.com%2Fa&amp;rut=1">Example <b>A</b></a>
            <a class="result__snippet" href="x">Snippet &amp; more</a></div>
        """.trimIndent()
        val hits = InternetTools.parseDdg(html)
        assertEquals(1, hits.size)
        assertEquals("https://example.com/a", hits[0].url)
        assertEquals("Example A", hits[0].title)
        assertEquals("Snippet & more", hits[0].snippet)
    }
}
