package com.madlauncher.data

import com.madlauncher.action.AliasTarget
import com.madlauncher.action.CommandAliases
import com.madlauncher.action.UserAliasCatalog
import com.madlauncher.action.VoiceCommandNormalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LanguageCommandPackTest {
    @Test
    fun hebrewSpokenCommandBecomesTheEnglishToken() {
        val parsed = LanguageCommandPack.parse(readPack("heb.commands.json"))
        assertNotNull(parsed)
        assertEquals("he-IL", parsed!!.locale)
        LanguageCommandPack.apply(parsed)
        try {
            assertEquals("msg+אמא", VoiceCommandNormalizer.normalize("הודעה אמא"))
            assertEquals("1", VoiceCommandNormalizer.normalize("אחד"))
            assertEquals("11", VoiceCommandNormalizer.normalize("אחת עשרה"))
            assertEquals("1", VoiceCommandNormalizer.normalize("one"))
            assertEquals("calc ", VoiceCommandNormalizer.normalize("חשב"))
            assertEquals("reminder in 20 minutes", VoiceCommandNormalizer.normalize("תזכורת בעוד 20 דקות"))
            assertEquals("reminder in 25 minutes", VoiceCommandNormalizer.normalize("תזכורת בעוד עשרים וחמש דקות"))
            assertEquals("reminder in 1 hour", VoiceCommandNormalizer.normalize("תזכורת בעוד שעה"))
            assertEquals("reminder at 8 pm", VoiceCommandNormalizer.normalize("תזכורת בשעה 8 בערב"))
            assertEquals("translate from english to hebrew היי", VoiceCommandNormalizer.normalize("תרגם מאנגלית לעברית היי"))
            assertEquals("2 + 3", VoiceCommandNormalizer.normalize("חשב 2 ועוד 3"))
            assertEquals("msg+אמא", VoiceCommandNormalizer.normalize("הודעה אל אמא"))
            assertEquals("go+חיפה", VoiceCommandNormalizer.normalize("נווט אל חיפה"))
            assertEquals("note+קנה חלב", VoiceCommandNormalizer.normalize("פתק קנה חלב"))
            assertEquals(20 * 60, com.madlauncher.action.ReminderParser.parse("בעוד 20 דקות").timerSeconds)
            assertEquals("6", com.madlauncher.action.CalcParser.tryParse("חשב שתיים כפול שלוש")?.answer)
            assertNotNull(CommandAliases.match("msg mom"))
            assertTrue(CommandAliases.isCalcCommit("חשב "))
            assertTrue(CommandAliases.packPhrases(AliasTarget.Chat).any { it == "הודעה" })
        } finally {
            LanguageCommandPack.apply(null)
        }
    }

    @Test
    fun russianPackKeepsEnglishWords() {
        val parsed = LanguageCommandPack.parse(readPack("rus.commands.json"))
        assertEquals("ru-RU", parsed!!.locale)
        LanguageCommandPack.apply(parsed)
        try {
            assertEquals("go+дом", VoiceCommandNormalizer.normalize("маршрут дом"))
            assertEquals("go+дома", VoiceCommandNormalizer.normalize("маршрут до дома"))
            assertEquals("reminder in 20 minutes", VoiceCommandNormalizer.normalize("напомни через 20 минут"))
            assertEquals("reminder in 25 minutes", VoiceCommandNormalizer.normalize("напомни через двадцать пять минут"))
            assertEquals("reminder at 8 pm", VoiceCommandNormalizer.normalize("напомни в 8 вечера"))
            assertEquals("translate from english to russian привет", VoiceCommandNormalizer.normalize("переведи с английского на русский привет"))
            assertEquals("2 + 3", VoiceCommandNormalizer.normalize("посчитай 2 плюс 3"))
            assertEquals("дня рождения", LanguageCommandPack.rewrite("time", "дня рождения"))
            assertEquals("2", VoiceCommandNormalizer.normalize("два"))
            assertNotNull(CommandAliases.match("go home"))
            assertEquals("en", LanguageCommandPack.apply(null).let { LanguageCommandPack.speechLanguageTag() })
        } finally {
            LanguageCommandPack.apply(null)
        }
    }

    @Test
    fun englishClearsPackWordsWithoutTouchingUserWords() {
        CommandAliases.replaceExtras(UserAliasCatalog.Empty.withAdded(AliasTarget.Chat, "mensaje"))
        LanguageCommandPack.apply(
            LanguageCommandPack.parse(
                """
                {"format":1,"locale":"he-IL","commands":{"Chat":["הודעה"]},"numberWords":{"אפס":"0"}}
                """.trimIndent(),
            ),
        )
        LanguageCommandPack.apply(null)
        try {
            assertEquals("en", LanguageCommandPack.speechLanguageTag())
            assertTrue(CommandAliases.packPhrases(AliasTarget.Chat).isEmpty())
            assertTrue(CommandAliases.allPhrases(AliasTarget.Chat).any { it == "mensaje" })
            assertTrue(CommandAliases.allPhrases(AliasTarget.Chat).any { it.equals("msg", ignoreCase = true) })
            assertNull(LanguageCommandPack.parse("""{"format":1,"locale":"","commands":{}}"""))
        } finally {
            CommandAliases.replaceExtras(UserAliasCatalog.Empty)
            LanguageCommandPack.apply(null)
        }
    }

    private fun readPack(name: String): String {
        val file = listOf(File("Lang/$name"), File("../Lang/$name"), File("../../Lang/$name"))
            .firstOrNull { it.isFile }
            ?: error("$name not found")
        return file.readText()
    }
}
