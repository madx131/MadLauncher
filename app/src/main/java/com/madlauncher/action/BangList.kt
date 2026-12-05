package com.madlauncher.action

/**
 * The bangs Action Box actually shows.
 * Engine switches stay in Action Box settings. Duplicate triggers for one site
 * collapse to the highest-ranked trigger. The short menu is the top global
 * bangs plus sites whose domain matches the phone's country.
 */
object BangList {
    val grok = BangEntry(
        trigger = "grok",
        name = "Grok",
        url = "https://grok.com/?q={{{s}}}",
        rank = Int.MAX_VALUE,
    )

    private val engineTriggers = setOf(
        "ddg", "duckduckgo", "s", "startpage", "sp",
        "brave", "bing", "b", "yahoo", "y", "ecosia", "yandex",
    )

    fun usable(): List<BangEntry> {
        val best = LinkedHashMap<String, BangEntry>()
        for (entry in all()) {
            if (entry.trigger in engineTriggers) continue
            val key = dedupeKey(entry)
            if (key.length < 2) continue
            val prev = best[key]
            if (prev == null || entry.rank > prev.rank) best[key] = entry
        }
        return best.values.sortedByDescending { it.rank }
    }

    /**
     * Short label for a language edition, such as "Wiki (DE)".
     * Null when the bang is not a language-specific search.
     */
    fun languageCaption(entry: BangEntry): String? {
        wikiCaption(entry)?.let { return it }
        val match = PAREN_LANG.matchEntire(entry.name.trim()) ?: return null
        val code = match.groupValues[2]
        if (code.length !in 2..3) return null
        return "${shortFamily(match.groupValues[1])} (${code.uppercase()})"
    }

    /** One row per site. Language editions stay behind that row. */
    fun roots(): List<BangEntry> = grouped().roots

    /** Language editions of [entry]'s site. Empty when the bang has no languages. */
    fun subBangs(entry: BangEntry, preferredLang: String = ""): List<BangEntry> {
        val grouped = grouped()
        val parent = grouped.parentOf[entry.trigger] ?: return emptyList()
        val kids = grouped.childrenOf[parent.trigger].orEmpty()
        val pref = preferredLang.trim().lowercase()
        if (pref.isEmpty()) return kids
        return kids.sortedWith(
            compareByDescending<BangEntry> { matchesLang(it, pref) }.thenByDescending { it.rank },
        )
    }

    fun familyParent(entry: BangEntry): BangEntry? {
        val grouped = grouped()
        val parent = grouped.parentOf[entry.trigger] ?: return null
        if (grouped.childrenOf[parent.trigger].isNullOrEmpty()) return null
        return parent
    }

    /** True for a language edition, not for the base bang it belongs to. */
    fun isLanguageEdition(entry: BangEntry): Boolean {
        val parent = familyParent(entry) ?: return false
        return parent.trigger != entry.trigger
    }

    /** The language itself, such as "German" or "EN→FR", without the site name. */
    fun languageName(entry: BangEntry): String {
        val label = subLabel(entry)
        val code = Regex("""\(([^)]+)\)\s*$""").find(label)?.groupValues?.get(1)
        if (code != null) return LANG_NAMES[code.lowercase()] ?: code
        return label
    }

    /** Short language line, such as "Wiki (DE)", "Australia", or "EN→FR". */
    fun subLabel(entry: BangEntry): String {
        languageCaption(entry)?.let { return it }
        DIRECTION.find(entry.name)?.let { match ->
            return "${match.groupValues[1].uppercase()}→${match.groupValues[2].uppercase()}"
        }
        TO_LANG.find(entry.name)?.let { match ->
            val word = match.groupValues[1]
            return "to ${word.replaceFirstChar { it.titlecase() }}"
        }
        LANG_WORD.find(entry.name)?.let { match ->
            return match.value.replaceFirstChar { it.titlecase() }
        }
        return entry.name
    }

    fun featured(country: String): List<BangEntry> {
        val all = roots()
        val tld = country.trim().lowercase().takeIf { it.length == 2 }
        val local = if (tld == null) emptyList() else all.filter { host(it).endsWith(".$tld") }.take(8)
        val pinned = listOfNotNull(
            all.firstOrNull { it.trigger == "grok" },
            all.firstOrNull { it.trigger == "ai" },
        )
        val global = all.filter { entry ->
            entry.trigger != "grok" && entry.trigger != "ai" && entry !in local
        }.take(12)
        return (pinned + local + global).distinctBy { it.trigger }
    }

    fun search(query: String, limit: Int = 40): List<BangEntry> {
        val q = query.trim().removePrefix("!").trim().lowercase()
        val grouped = grouped()
        if (q.isEmpty()) return grouped.roots.take(limit)
        val hits = LinkedHashMap<String, BangEntry>()
        fun consider(entry: BangEntry) {
            val shown = grouped.parentOf[entry.trigger]?.takeIf { grouped.childrenOf.containsKey(it.trigger) } ?: entry
            if (shown.trigger in hits) return
            val self = entry.trigger.startsWith(q) ||
                (q.length >= 2 && entry.name.contains(q, ignoreCase = true))
            if (self) hits[shown.trigger] = shown
        }
        for (entry in grouped.roots) consider(entry)
        for (kids in grouped.childrenOf.values) kids.forEach { consider(it) }
        return hits.values.sortedWith(
            compareBy<BangEntry> { matchScore(it, q) }.thenByDescending { it.rank },
        ).take(limit)
    }

    /** Languages of this site, English or the base bang first, then A–Z. */
    fun searchLanguages(entry: BangEntry): List<BangEntry> {
        val parent = familyParent(entry) ?: return emptyList()
        val all = listOf(parent) + subBangs(parent)
        val english = all.firstOrNull { captionCode(it) == "en" }
        val head = english ?: parent
        val rest = all.filter { it.trigger != head.trigger }.sortedBy { languageName(it).lowercase() }
        return listOf(head) + rest
    }

    private fun matchScore(entry: BangEntry, q: String): Int {
        val name = entry.name.lowercase()
        val trigger = entry.trigger.lowercase()
        return when {
            name == q || trigger == q -> 0
            name.startsWith(q) || trigger.startsWith(q) -> 1
            name.contains(q) -> 2
            else -> 3
        }
    }

    private fun captionCode(entry: BangEntry): String {
        val caption = languageCaption(entry) ?: subLabel(entry)
        return Regex("""\(([^)]+)\)\s*$""").find(caption)?.groupValues?.get(1)?.lowercase().orEmpty()
    }

    fun host(entry: BangEntry): String {
        val raw = entry.url.substringAfter("://", entry.url).substringBefore("/").substringBefore("?")
        return raw.removePrefix("www.").lowercase()
    }

    private fun all(): List<BangEntry> {
        val catalog = BangCatalog.entries()
        return if (catalog.any { it.trigger == grok.trigger }) catalog else listOf(grok) + catalog
    }

    /** Same site, including spelling differences and language aliases. */
    private fun dedupeKey(entry: BangEntry): String {
        wikiKey(host(entry))?.let { return it }
        return entry.name.lowercase().replace(Regex("[^a-z0-9]"), "")
    }

    private fun wikiCaption(entry: BangEntry): String? {
        val host = host(entry)
        val parts = host.split('.')
        val projectIdx = parts.indexOfFirst { it in WIKI_SHORT }
        if (projectIdx < 0) return null
        val project = parts[projectIdx]
        val lang = wikiLang(parts, projectIdx)
        val shown = if (lang == "simple") "Simple" else lang.uppercase()
        return "${WIKI_SHORT.getValue(project)} ($shown)"
    }

    /** Language edition of a wiki, with the mobile host folded into the main one. */
    private fun wikiKey(host: String): String? {
        val parts = host.split('.')
        val projectIdx = parts.indexOfFirst { it in WIKI_SHORT }
        if (projectIdx < 0) return null
        val project = parts[projectIdx]
        return "${wikiLang(parts, projectIdx)}.$project.org"
    }

    private fun wikiLang(parts: List<String>, projectIdx: Int): String {
        val lang = when {
            projectIdx >= 2 && parts[projectIdx - 1] == "m" -> parts[projectIdx - 2]
            projectIdx >= 1 && parts[projectIdx - 1] == "m" -> "en"
            projectIdx >= 1 -> parts[projectIdx - 1]
            else -> ""
        }
        return if (lang.isEmpty() || lang == "www") "en" else lang
    }

    private fun shortFamily(base: String): String {
        val key = base.lowercase()
        return when {
            "wikipedia" in key || key == "wiki" -> "Wiki"
            "wiktionary" in key -> "Wikt"
            "wikiquote" in key -> "Quote"
            "wordreference" in key -> "WordRef"
            "youtube" in key -> "YouTube"
            base.length <= 12 -> base
            else -> base.substringBefore(' ').take(12)
        }
    }

    private val WIKI_SHORT = mapOf(
        "wikipedia" to "Wiki",
        "wiktionary" to "Wikt",
        "wikiquote" to "Quote",
        "wikibooks" to "Books",
        "wikinews" to "News",
        "wikivoyage" to "Voyage",
        "wikisource" to "Source",
        "wikiversity" to "Wikiv",
    )

    private val PAREN_LANG = Regex("""^(.+?)\s*\(([A-Za-z]{2,3})\)$""")
    private val DIRECTION = Regex("""\b([A-Za-z]{2})\s*(?:->|→|<->)\s*([A-Za-z]{2})\b""")
    private val TO_LANG = Regex(
        """\bto\s+(english|german|french|spanish|italian|portuguese|dutch|polish|russian|japanese|chinese|korean|swedish|norwegian|danish|finnish|czech|hungarian|turkish|hebrew|arabic|ukrainian|catalan|greek)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val LANG_WORD = Regex(
        """\b(english|german|french|spanish|italian|portuguese|dutch|polish|russian|japanese|chinese|korean|swedish|norwegian|danish|finnish|czech|hungarian|turkish|hebrew|arabic|ukrainian|catalan|greek|australia|germany|austria|france|spain|italy|japan|brazil|mexico|canada|switzerland|belgium|netherlands|sweden|norway|denmark|finland|poland|portugal|ireland|scotland|israel|india|korea|russia|greece|hungary|taiwan)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val LANG_NAMES = mapOf(
        "en" to "English",
        "de" to "German",
        "fr" to "French",
        "es" to "Spanish",
        "it" to "Italian",
        "pt" to "Portuguese",
        "nl" to "Dutch",
        "pl" to "Polish",
        "ru" to "Russian",
        "ja" to "Japanese",
        "zh" to "Chinese",
        "ko" to "Korean",
        "sv" to "Swedish",
        "da" to "Danish",
        "fi" to "Finnish",
        "no" to "Norwegian",
        "cs" to "Czech",
        "hu" to "Hungarian",
        "tr" to "Turkish",
        "he" to "Hebrew",
        "iw" to "Hebrew",
        "ar" to "Arabic",
        "uk" to "Ukrainian",
        "ca" to "Catalan",
        "el" to "Greek",
        "ro" to "Romanian",
        "id" to "Indonesian",
        "th" to "Thai",
        "vi" to "Vietnamese",
        "hi" to "Hindi",
        "eo" to "Esperanto",
        "simple" to "Simple",
        "us" to "US",
        "au" to "Australia",
        "br" to "Brazil",
        "mx" to "Mexico",
        "tw" to "Taiwan",
    )

    private val LANG_CODES = setOf(
        "en", "de", "fr", "es", "it", "pt", "nl", "pl", "ru", "ja", "zh", "ko", "sv", "da", "fi", "no",
        "cs", "hu", "tr", "he", "ar", "uk", "ca", "id", "th", "vi", "el", "ro", "bg", "hr", "sk", "sl",
        "et", "lv", "lt", "hi", "eo", "simple", "iw",
    )
    private val COUNTRY_TLD = setOf(
        "au", "br", "ca", "de", "es", "fr", "it", "jp", "mx", "nl", "pl", "ru", "se", "fi", "no", "dk",
        "pt", "kr", "in", "il", "tr", "ua", "ar", "cl", "at", "be", "ch", "cz", "gr", "hu", "ie", "nz",
        "sg", "za", "th", "id", "vn", "ro", "bg", "hr", "sk", "si", "lt", "lv", "ee", "cn", "tw", "hk",
        "my", "ph", "sa", "ae", "eg", "uk",
    )
    private val COMPOUND_CC = setOf(
        "com.au", "co.uk", "co.jp", "com.br", "com.mx", "co.il", "com.tr", "co.kr", "co.in", "com.ar",
        "com.sg", "co.za", "com.hk", "co.nz", "com.tw", "co.id", "com.ua", "co.th", "com.eg", "com.my",
        "com.ph", "com.vn", "com.pk", "co.za",
    )

    private data class Tag(
        val entry: BangEntry,
        val brand: String,
        val stem: String,
        val lang: String?,
    )

    private class Grouped(
        val roots: List<BangEntry>,
        val parentOf: Map<String, BangEntry>,
        val childrenOf: Map<String, List<BangEntry>>,
    )

    private var cachedEntries: List<BangEntry>? = null
    private var cachedGroups: Grouped? = null

    private fun grouped(): Grouped {
        val src = BangCatalog.entries()
        val hit = cachedGroups
        if (hit != null && cachedEntries === src) return hit
        val built = buildGroups()
        cachedEntries = src
        cachedGroups = built
        return built
    }

    private fun buildGroups(): Grouped {
        val buckets = LinkedHashMap<String, MutableList<Tag>>()
        for (entry in usable()) {
            val host = host(entry)
            val brand = brand(host)
            val stem = stem(entry.name).ifBlank { brand }
            val tag = Tag(entry, brand, stem, langOf(entry, host))
            buckets.getOrPut("$brand|$stem") { ArrayList() }.add(tag)
        }
        val basesByBrand = HashMap<String, MutableList<MutableList<Tag>>>()
        for (bucket in buckets.values) {
            if (bucket.none { it.lang == null }) continue
            basesByBrand.getOrPut(bucket.first().brand) { ArrayList() }.add(bucket)
        }
        val keys = buckets.keys.toList()
        for (key in keys) {
            val bucket = buckets[key] ?: continue
            if (bucket.isEmpty() || bucket.any { it.lang == null }) continue
            val stem = bucket.first().stem
            val bases = basesByBrand[bucket.first().brand].orEmpty()
            var best: MutableList<Tag>? = null
            var bestLonger = false
            var bestLen = -1
            var bestRank = -1
            for (candidate in bases) {
                val base = candidate.first { it.lang == null }
                val baseStem = base.stem
                if (baseStem.length < 4 || stem.length < 4) continue
                val orphanTail = if (stem.startsWith(baseStem)) stem.removePrefix(baseStem) else null
                val baseTail = if (baseStem.startsWith(stem)) baseStem.removePrefix(stem) else null
                val orphanIsLonger = orphanTail != null
                val fits = when {
                    orphanTail == null && baseTail == null -> false
                    orphanIsLonger -> orphanTail.isEmpty() || orphanTail.length <= 3
                    else -> true
                }
                if (!fits) continue
                val rank = candidate.filter { it.lang == null }.maxOf { it.entry.rank }
                val better = when {
                    best == null -> true
                    orphanIsLonger != bestLonger -> orphanIsLonger
                    orphanIsLonger && baseStem.length != bestLen -> baseStem.length > bestLen
                    else -> rank > bestRank
                }
                if (better) {
                    best = candidate
                    bestLonger = orphanIsLonger
                    bestLen = baseStem.length
                    bestRank = rank
                }
            }
            val onlyBase = if (best == null && bases.size == 1) bases.first() else best
            if (onlyBase != null) {
                onlyBase.addAll(bucket)
                buckets.remove(key)
            }
        }
        val parentOf = HashMap<String, BangEntry>()
        val childrenOf = HashMap<String, List<BangEntry>>()
        val nested = HashSet<String>()
        for (bucket in buckets.values) {
            if (bucket.size < 2 || bucket.none { it.lang != null }) continue
            val parent = pickParent(bucket)
            val kids = bucket
                .filter { it.entry.trigger != parent.trigger && it.lang != null }
                .map { it.entry }
                .sortedByDescending { it.rank }
            if (kids.isEmpty()) continue
            childrenOf[parent.trigger] = kids
            parentOf[parent.trigger] = parent
            nested.add(parent.trigger)
            for (kid in kids) {
                parentOf[kid.trigger] = parent
                nested.add(kid.trigger)
            }
            for (extra in bucket) {
                if (extra.entry.trigger != parent.trigger) nested.add(extra.entry.trigger)
            }
        }
        val roots = usable().filter { it.trigger !in nested || childrenOf.containsKey(it.trigger) }
        return Grouped(roots, parentOf, childrenOf)
    }

    private fun pickParent(bucket: List<Tag>): BangEntry {
        bucket.filter { it.lang == null }.maxByOrNull { it.entry.rank }?.let { return it.entry }
        bucket.filter { isEnglish(it.lang) }.maxByOrNull { it.entry.rank }?.let { return it.entry }
        return bucket.maxBy { it.entry.rank }.entry
    }

    private fun isEnglish(lang: String?): Boolean {
        val code = lang?.lowercase() ?: return false
        return code == "en" || code == "eng" || code == "english" || code == "us"
    }

    private fun matchesLang(entry: BangEntry, pref: String): Boolean {
        val lang = langOf(entry, host(entry))?.lowercase() ?: return false
        return lang == pref || lang.startsWith(pref) || pref.startsWith(lang)
    }

    private fun langOf(entry: BangEntry, host: String): String? {
        wikiLangCode(host)?.let { code ->
            if (code != "en" && code != "www") return code
        }
        PAREN_LANG.matchEntire(entry.name.trim())?.let { return it.groupValues[2].lowercase() }
        DIRECTION.find(entry.name)?.let {
            return "${it.groupValues[1]}-${it.groupValues[2]}".lowercase()
        }
        TO_LANG.find(entry.name)?.let { return it.groupValues[1].lowercase() }
        LANG_WORD.find(entry.name)?.let { return it.value.lowercase() }
        return foldedLang(host)
    }

    private fun wikiLangCode(host: String): String? {
        val parts = host.split('.')
        val idx = parts.indexOfFirst { it in WIKI_SHORT }
        if (idx < 0) return null
        return wikiLang(parts, idx)
    }

    private fun foldedLang(host: String): String? {
        val parts = host.split('.').filter { it.isNotEmpty() }
        if (parts.any { it in WIKI_SHORT }) return null
        if (parts.size >= 3) {
            val compound = "${parts[parts.size - 2]}.${parts.last()}"
            if (compound in COMPOUND_CC) return parts.last()
        }
        if (parts.size >= 2 && parts.last() in COUNTRY_TLD) return parts.last()
        return null
    }

    private fun brand(host: String): String {
        val parts = host.split('.').filter { it.isNotEmpty() }
        parts.firstOrNull { it in WIKI_SHORT }?.let { return it }
        var left = parts
        if (left.size >= 3) {
            val compound = "${left[left.size - 2]}.${left.last()}"
            if (compound in COMPOUND_CC) left = left.dropLast(2)
        }
        if (left.size >= 2 && left.last() in COUNTRY_TLD) left = left.dropLast(1)
        if (left.size >= 2 && left.last() in setOf("com", "org", "net")) left = left.dropLast(1)
        if (left.size >= 2 && left.first() in LANG_CODES) left = left.drop(1)
        return left.joinToString(".").ifBlank { host }
    }

    private fun stem(name: String): String {
        var text = name.lowercase()
        text = text.replace(Regex("""\.[a-z]{2,3}\b"""), " ")
        text = DIRECTION.replace(text, " ")
        text = TO_LANG.replace(text, " ")
        text = text.replace(Regex("""\([a-z]{2,3}\)"""), " ")
        text = LANG_WORD.replace(text, " ")
        return text.replace(Regex("[^a-z0-9]"), "")
    }
}
