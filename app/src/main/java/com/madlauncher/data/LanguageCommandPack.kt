package com.madlauncher.data

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import com.madlauncher.action.ActionCommand
import com.madlauncher.action.AliasTarget
import com.madlauncher.action.CommandAliases
import com.madlauncher.action.CommandDetector
import com.madlauncher.action.UserAliasCatalog
import java.io.File

/**
 * Sibling of a UI language pack: `heb.json` loads `heb.commands.json`.
 * MAD ships Hebrew and Russian. Later languages will be a separate addon that
 * drops the same pair of files into the lang folder. English built-in command
 * words stay. Pack words are replaced when the language changes.
 * Speech recognition uses [locale].
 *
 * [grammar] turns the words the English parsers need ("in", "minutes", "from", "+")
 * into those English words. Names, note text, and AI prompts stay as spoken.
 */
object LanguageCommandPack {
    const val FORMAT = 1

    data class Parsed(
        val locale: String,
        val commands: UserAliasCatalog,
        val calc: List<String>,
        val numberWords: Map<String, String>,
        val grammar: Map<String, Map<String, String>> = emptyMap(),
        val leads: Map<String, List<String>> = emptyMap(),
    )

    val revision = mutableIntStateOf(0)

    @Volatile
    var locale: String = "en"
        private set

    @Volatile
    var numberWords: Map<String, String> = emptyMap()
        private set

    @Volatile
    private var grammar: Map<String, Map<String, String>> = emptyMap()

    @Volatile
    private var leads: Map<String, List<String>> = emptyMap()

    fun speechLanguageTag(): String = locale.ifBlank { "en" }

    fun load(context: Context, uiFileName: String) {
        val migrated = LanguageCodes.migrateFileName(uiFileName)
        if (migrated.isBlank() || !LanguageCodes.isShippedPack(migrated)) {
            apply(null)
            return
        }
        val sibling = migrated.removeSuffix(".json") + ".commands.json"
        val device = File(LanguageOverlay.deviceDir(context), sibling)
        val text = when {
            device.isFile -> runCatching { device.readText() }.getOrNull()
            else -> runCatching {
                context.assets.open("lang/$sibling").bufferedReader().use { it.readText() }
            }.getOrNull()
        }
        apply(text?.let { parse(it) })
    }

    fun parse(raw: String): Parsed? {
        val obj = JsonValues.obj(JsonValues.parse(raw)) ?: return null
        val format = JsonValues.number(obj["format"])?.toInt() ?: return null
        if (format != FORMAT) return null
        val locale = JsonValues.text(obj["locale"]).orEmpty().trim()
        if (locale.isEmpty() || locale.length > 16 || !locale.matches(Regex("^[A-Za-z]{2,3}(-[A-Za-z0-9]{2,8})?$"))) {
            return null
        }
        val commandsObj = JsonValues.obj(obj["commands"])
        val extra = mutableMapOf<AliasTarget, List<String>>()
        val calc = ArrayList<String>()
        commandsObj?.forEach { (key, value) ->
            val phrases = stringList(JsonValues.list(value))
            if (key == "Calc") {
                calc += phrases
            } else {
                val target = runCatching { AliasTarget.valueOf(key) }.getOrNull() ?: return@forEach
                if (phrases.isNotEmpty()) extra[target] = phrases
            }
        }
        val numbers = linkedMapOf<String, String>()
        JsonValues.obj(obj["numberWords"])?.forEach { (key, value) ->
            val word = key.trim().lowercase()
            val digit = JsonValues.text(value).orEmpty().trim()
            if (word.isEmpty() || word.length > 32 || !digit.matches(Regex("^[0-9]{1,3}$"))) return@forEach
            numbers[word] = digit
        }
        return Parsed(
            locale,
            UserAliasCatalog(extra),
            calc.distinctBy { it.lowercase() },
            numbers,
            phraseTables(JsonValues.obj(obj["grammar"])),
            leadLists(JsonValues.obj(obj["leads"])),
        )
    }

    fun apply(parsed: Parsed?) {
        if (parsed == null) {
            locale = "en"
            numberWords = emptyMap()
            grammar = emptyMap()
            leads = emptyMap()
            CommandAliases.replacePack(UserAliasCatalog.Empty)
        } else {
            locale = parsed.locale
            numberWords = parsed.numberWords
            grammar = parsed.grammar
            leads = parsed.leads
            CommandAliases.replacePack(parsed.commands, parsed.calc)
        }
        revision.intValue++
    }

    /** English form of a pack phrase, so reminder/translate/calc parsers can run it. */
    fun rewrite(group: String, raw: String): String {
        val table = grammar[group].orEmpty()
        val withNumbers = group == "time" || group == "calc"
        if (table.isEmpty() && !(withNumbers && numberWords.isNotEmpty())) return raw.trim()
        var tokens = tokenize(raw)
        if (tokens.isEmpty()) return ""
        tokens = replacePhrases(tokens, table, if (withNumbers) numberWords else emptyMap())
        tokens = applyMarked(tokens, table, grammar["languages"].orEmpty())
        if (withNumbers) tokens = mergeCompoundNumbers(tokens)
        if (group == "time") tokens = fillBareUnits(tokens)
        return tokens.joinToString(" ")
    }

    /** Drop a leading "to" word (`אל`, `до`) from a name or destination. */
    fun stripLead(group: String, raw: String): String {
        val words = leads[group].orEmpty()
        val tokens = tokenize(raw)
        if (tokens.isEmpty()) return ""
        if (words.any { it.equals(tokens.first(), ignoreCase = true) }) {
            return tokens.drop(1).joinToString(" ")
        }
        return tokens.joinToString(" ")
    }

    /**
     * Body after a pack calculator word, with operator words turned into `+ - * /`.
     * Empty when the phrase is only the calculator word. Null when it is not a calc phrase.
     */
    fun calcExpression(raw: String, packOnly: Boolean = false): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val lower = trimmed.lowercase()
        val phrases = if (packOnly) CommandAliases.packCalc else CommandAliases.calcPhrases()
        val phrase = phrases
            .sortedByDescending { it.length }
            .firstOrNull { candidate ->
                val key = candidate.lowercase()
                lower == key || lower.startsWith("$key ")
            } ?: return null
        val rest = trimmed.substring(phrase.length).trim()
        if (rest.isEmpty()) return ""
        return rewrite("calc", rest)
    }

    /** Rewrite the parts of [command] that the English engine has to read. */
    fun forward(command: ActionCommand): ActionCommand = when (command) {
        is ActionCommand.Reminder -> command.copy(text = rewrite("time", command.text))
        is ActionCommand.Schedule -> command.copy(activity = rewrite("time", command.activity))
        is ActionCommand.Translate -> command.copy(tail = rewrite("translate", command.tail))
        is ActionCommand.Navigate -> command.copy(
            destination = CommandDetector.stripNavToPrefix(stripLead("nav", command.destination)),
        )
        is ActionCommand.ChatPick -> command.copy(filter = stripLead("recipient", command.filter))
        is ActionCommand.Call -> command.copy(query = stripLead("recipient", command.query))
        is ActionCommand.VideoCall -> command.copy(query = stripLead("recipient", command.query))
        else -> command
    }

    private fun tokenize(raw: String): List<String> =
        raw.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }

    private fun replacePhrases(
        tokens: List<String>,
        table: Map<String, String>,
        numbers: Map<String, String>,
    ): List<String> {
        val phrases = linkedMapOf<String, String>()
        numbers.forEach { (key, value) -> phrases[key.lowercase()] = value }
        table.forEach { (key, value) ->
            if (!value.startsWith("@")) phrases[key.lowercase()] = value
        }
        val ordered = phrases.entries.sortedWith(
            compareByDescending<Map.Entry<String, String>> { it.key.count { ch -> ch == ' ' } }
                .thenByDescending { it.key.length },
        )
        val out = ArrayList<String>(tokens.size)
        var i = 0
        while (i < tokens.size) {
            var consumed = 0
            var replacement: String? = null
            for ((phrase, value) in ordered) {
                val parts = phrase.split(' ')
                if (i + parts.size > tokens.size) continue
                val hit = parts.indices.all { tokens[i + it].equals(parts[it], ignoreCase = true) }
                if (!hit) continue
                consumed = parts.size
                replacement = value
                break
            }
            if (replacement != null) {
                out += replacement.split(' ').filter { it.isNotEmpty() }
                i += consumed
                continue
            }
            val token = tokens[i]
            val vav = if (token.startsWith("ו") && token.length > 1) {
                numbers[token.substring(1).lowercase()]
            } else {
                null
            }
            if (vav != null) out += "ו$vav" else out += token
            i++
        }
        return out
    }

    private fun applyMarked(
        tokens: List<String>,
        table: Map<String, String>,
        languages: Map<String, String>,
    ): List<String> {
        val marked = table.filterValues { it.startsWith("@") }
            .entries.associate { it.key.lowercase() to it.value }
        if (marked.isEmpty()) return tokens
        val out = ArrayList<String>(tokens.size)
        var i = 0
        while (i < tokens.size) {
            val spec = marked[tokens[i].lowercase()]
            val next = tokens.getOrNull(i + 1)
            when {
                spec == "@:30" && out.lastOrNull()?.any { it.isDigit() } == true -> {
                    val prev = out.removeAt(out.lastIndex)
                    out += if (':' in prev) prev else "$prev:30"
                    i++
                }
                (spec == "@am" || spec == "@pm") && out.lastOrNull()?.let { isNumberToken(it) } == true -> {
                    out += if (spec == "@am") "am" else "pm"
                    i++
                }
                spec == "@in" && next != null && followsIn(next) -> {
                    out += "in"
                    i++
                }
                spec == "@at" && next != null && isNumberToken(next) -> {
                    out += "at"
                    i++
                }
                (spec == "@from" || spec == "@to") && next != null -> {
                    val lang = languages[next.lowercase()]
                    if (lang != null) {
                        out += if (spec == "@from") "from" else "to"
                        out += lang
                        i += 2
                    } else {
                        out += tokens[i]
                        i++
                    }
                }
                else -> {
                    out += tokens[i]
                    i++
                }
            }
        }
        return out
    }

    private fun followsIn(token: String): Boolean {
        if (isNumberToken(token)) return true
        return token.lowercase() in setOf("hour", "hours", "minute", "minutes", "second", "seconds")
    }

    private fun isNumberToken(token: String): Boolean =
        token.matches(Regex("""\d{1,3}(:\d{2})?"""))

    private fun mergeCompoundNumbers(tokens: List<String>): List<String> {
        val out = ArrayList<String>(tokens.size)
        for (token in tokens) {
            val vavOnes = if (token.startsWith("ו") && token.length > 1) token.substring(1).toIntOrNull() else null
            val ones = token.toIntOrNull()
            val prev = out.lastOrNull()?.toIntOrNull()
            val prevIsTen = prev != null && prev >= 20 && prev % 10 == 0
            when {
                vavOnes != null && vavOnes in 0..9 && prevIsTen ->
                    out[out.lastIndex] = ((prev ?: 0) + vavOnes).toString()
                vavOnes != null && vavOnes in 0..9 -> out += vavOnes.toString()
                ones != null && ones in 1..9 && prevIsTen ->
                    out[out.lastIndex] = ((prev ?: 0) + ones).toString()
                else -> out += token
            }
        }
        return out
    }

    private fun fillBareUnits(tokens: List<String>): List<String> {
        val out = ArrayList<String>(tokens.size + 2)
        for (token in tokens) {
            val bare = token.lowercase() in setOf("hour", "minute", "second")
            val prevIsNumber = out.lastOrNull()?.let { isNumberToken(it) } == true
            if (bare && !prevIsNumber) out += "1"
            out += token
        }
        return out
    }

    private fun phraseTables(root: Map<String, Any?>?): Map<String, Map<String, String>> {
        if (root == null) return emptyMap()
        val out = linkedMapOf<String, Map<String, String>>()
        root.forEach { (group, value) ->
            val table = linkedMapOf<String, String>()
            JsonValues.obj(value)?.forEach { (key, raw) ->
                val phrase = key.trim().lowercase()
                val english = JsonValues.text(raw).orEmpty().trim()
                if (phrase.isEmpty() || phrase.length > 48 || !safeEnglish(english)) return@forEach
                if (table.size >= 160) return@forEach
                table[phrase] = english
            }
            if (table.isNotEmpty()) out[group] = table
        }
        return out
    }

    private fun leadLists(root: Map<String, Any?>?): Map<String, List<String>> {
        if (root == null) return emptyMap()
        val out = linkedMapOf<String, List<String>>()
        root.forEach { (group, value) ->
            val words = stringList(JsonValues.list(value)).take(16)
            if (words.isNotEmpty()) out[group] = words
        }
        return out
    }

    private fun safeEnglish(value: String): Boolean {
        if (value.isEmpty() || value.length > 40) return false
        return value.matches(Regex("""(@in|@at|@:30|@from|@to|@am|@pm|[A-Za-z0-9:+*/=. -]+)"""))
    }

    private fun stringList(array: List<Any?>?): List<String> {
        if (array == null) return emptyList()
        val out = ArrayList<String>(array.size)
        for (item in array) {
            val word = JsonValues.text(item).orEmpty().trim()
            if (word.isNotEmpty() && word.length <= 40) out += word
        }
        return out.distinctBy { it.lowercase() }.take(12)
    }
}
