package com.madlauncher.action

/** One row in the search-shortcut list. Installed apps sort ahead of the public catalog. */
data class RankedSearch(
    val title: String,
    val keyword: String,
    val tier: Int,
    val packageName: String? = null,
    val entry: BangEntry? = null,
)

data class RankedApp(
    val packageName: String,
    val label: String,
    val keywords: List<String>,
    val host: String = "",
)

object BangRank {
    fun rank(
        query: String,
        apps: List<RankedApp>,
        catalog: List<BangEntry>,
        usage: Map<String, Int>,
        limit: Int = 12,
    ): List<RankedSearch> {
        val needle = query.trim().removePrefix("!").trim().substringBefore(' ').substringBefore('\t').lowercase()
        if (needle.isEmpty()) return emptyList()
        val installed = apps.mapNotNull { app ->
            val score = matchScore(needle, app.label, app.keywords) ?: return@mapNotNull null
            score to app
        }.sortedWith(compareBy<Pair<Int, RankedApp>> { it.first }.thenBy { it.second.label.lowercase() })
        val hosts = installed.map { it.second.host }.filter { it.length >= 3 }.toSet()
        val usedPackages = installed.map { it.second.packageName }.toSet()
        val tier1 = installed.map { (_, app) ->
            RankedSearch(
                title = app.label,
                keyword = app.keywords.firstOrNull { it.startsWith(needle) } ?: app.keywords.firstOrNull().orEmpty(),
                tier = 1,
                packageName = app.packageName,
            )
        }
        val rest = catalog.filter { entry ->
            entry.host().isNotEmpty() && entry.host() !in hosts &&
                matchScore(needle, entry.name, listOf(entry.trigger)) != null
        }
        val tier2 = rest.filter { (usage[it.trigger] ?: 0) > 0 }
            .sortedByDescending { usage[it.trigger] ?: 0 }
            .map { entry ->
                RankedSearch(entry.name, entry.trigger, tier = 2, entry = entry)
            }
        val tier3 = rest.filter { (usage[it.trigger] ?: 0) <= 0 }
            .sortedWith(compareByDescending<BangEntry> { it.rank }.thenBy { it.name.lowercase() })
            .map { entry ->
                RankedSearch(entry.name, entry.trigger, tier = 3, entry = entry)
            }
        return (tier1 + tier2 + tier3)
            .distinctBy { "${it.packageName.orEmpty()}|${it.keyword}|${it.entry?.trigger.orEmpty()}" }
            .filter { it.packageName == null || it.packageName in usedPackages || it.tier == 1 }
            .take(limit)
    }

    /** Lower is a closer match. Null means no match. */
    fun matchScore(needle: String, label: String, keywords: List<String>): Int? {
        if (needle.isEmpty()) return null
        val name = label.lowercase()
        val words = keywords.map { it.lowercase() }
        return when {
            name == needle || words.any { it == needle } -> 0
            name.startsWith(needle) || words.any { it.startsWith(needle) } -> 1
            needle.length >= 2 && (name.contains(needle) || words.any { it.contains(needle) }) -> 2
            else -> null
        }
    }

    fun hostOf(url: String): String {
        val raw = url.substringAfter("://", url).substringBefore('/').substringBefore('?')
        return raw.removePrefix("www.").lowercase()
    }
}

private fun BangEntry.host(): String = BangRank.hostOf(url)
