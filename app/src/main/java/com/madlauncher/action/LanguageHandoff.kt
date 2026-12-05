package com.madlauncher.action

import android.content.Context
import android.content.Intent
import android.net.Uri
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * A chosen language edition has to open that edition. The installed app's own
 * search screen keeps the phone's default language, the same way Wikipedia did.
 */
object LanguageHandoff {
    private val WIKI_PROJECTS = listOf(
        "wikipedia",
        "wiktionary",
        "wikiquote",
        "wikibooks",
        "wikinews",
        "wikivoyage",
        "wikisource",
        "wikiversity",
    )

    fun open(context: Context, packageName: String, query: String, rawUrl: String): Boolean {
        translateUrl(rawUrl, query)?.let { url ->
            return openView(context, packageName, Uri.parse(url))
        }
        mapsUrl(rawUrl, query)?.let { url ->
            return openView(context, packageName, Uri.parse(url))
        }
        youTubeUrl(rawUrl, query)?.let { url ->
            return openView(context, packageName, Uri.parse(url))
        }
        regionalStoreUrl(rawUrl)?.let { url ->
            return openView(context, packageName, Uri.parse(url))
        }
        val wiki = wikiTarget(rawUrl) ?: return false
        if (wiki.project == "wikipedia" && wiki.lang == "en" && packageName == "org.wikipedia") {
            return false
        }
        Thread {
            val title = wikiTitle(wiki.lang, wiki.project, query) ?: query
            val page = Uri.Builder()
                .scheme("https")
                .authority("${wiki.lang}.${wiki.project}.org")
                .appendPath("wiki")
                .appendPath(title.replace(' ', '_'))
                .build()
            openView(context, packageName, page)
        }.start()
        return true
    }

    fun translateUrl(rawUrl: String, query: String): String? {
        val uri = Uri.parse(rawUrl)
        val host = hostOf(uri) ?: return null
        if (host != "translate.google.com" && !host.startsWith("translate.google.")) return null
        val frag = uri.fragment?.split("/", limit = 3).orEmpty()
        val sl = frag.getOrNull(0)?.ifBlank { null } ?: uri.getQueryParameter("sl") ?: "auto"
        val tl = frag.getOrNull(1)?.ifBlank { null } ?: uri.getQueryParameter("tl") ?: return null
        return Uri.Builder()
            .scheme("https")
            .authority("translate.google.com")
            .appendQueryParameter("sl", sl)
            .appendQueryParameter("tl", tl)
            .appendQueryParameter("text", query)
            .appendQueryParameter("op", "translate")
            .build()
            .toString()
    }

    fun mapsUrl(rawUrl: String, query: String): String? {
        val uri = Uri.parse(rawUrl)
        val host = hostOf(uri) ?: return null
        val country = when {
            host.startsWith("maps.google.") -> host.removePrefix("maps.google.")
            host.startsWith("google.") && uri.path.orEmpty().startsWith("/maps") -> host.removePrefix("google.")
            else -> return null
        }
        if (country == "com" || country.isEmpty()) return null
        return Uri.Builder()
            .scheme("https")
            .authority("maps.google.$country")
            .appendPath("maps")
            .appendQueryParameter("q", query)
            .build()
            .toString()
    }

    fun youTubeUrl(rawUrl: String, query: String): String? {
        val host = hostOf(Uri.parse(rawUrl)) ?: return null
        if (host == "youtube.com" || host == "m.youtube.com" || host == "youtu.be") return null
        val tld = when {
            host.startsWith("youtube.") -> host.removePrefix("youtube.")
            else -> return null
        }
        val gl = regionCode(tld)
        val hl = when (gl) {
            "GB" -> "en"
            "BR" -> "pt"
            "JP" -> "ja"
            "KR" -> "ko"
            "MX" -> "es"
            "TW" -> "zh"
            else -> gl.lowercase()
        }
        return Uri.Builder()
            .scheme("https")
            .authority("www.youtube.com")
            .appendPath("results")
            .appendQueryParameter("search_query", query)
            .appendQueryParameter("gl", gl)
            .appendQueryParameter("hl", hl)
            .build()
            .toString()
    }

    fun regionalStoreUrl(rawUrl: String): String? {
        val uri = Uri.parse(rawUrl)
        val host = hostOf(uri) ?: return null
        val regional = when {
            host.startsWith("amazon.") && host != "amazon.com" -> true
            host.startsWith("ebay.") && host != "ebay.com" -> true
            else -> false
        }
        if (!regional) return null
        return uri.buildUpon().scheme("https").build().toString()
    }

    fun wikiTarget(rawUrl: String): WikiTarget? {
        val host = hostOf(Uri.parse(rawUrl)) ?: return null
        val project = WIKI_PROJECTS.firstOrNull { site ->
            host == "$site.org" || host.endsWith(".$site.org")
        } ?: return null
        val prefix = host.removeSuffix(".$project.org").removeSuffix(project).trim('.')
        val lang = prefix.removeSuffix(".m").trim('.').ifEmpty { "en" }
        return WikiTarget(if (lang == "www") "en" else lang, project)
    }

    private fun regionCode(tld: String): String = when (tld) {
        "co.uk" -> "GB"
        "co.jp" -> "JP"
        "com.br" -> "BR"
        "com.au" -> "AU"
        "com.mx" -> "MX"
        "com.tr" -> "TR"
        "co.kr" -> "KR"
        "com.tw" -> "TW"
        else -> tld.substringAfterLast('.').uppercase()
    }

    private fun wikiTitle(lang: String, project: String, query: String): String? {
        val api = Uri.Builder()
            .scheme("https")
            .authority("$lang.$project.org")
            .appendPath("w")
            .appendPath("api.php")
            .appendQueryParameter("action", "query")
            .appendQueryParameter("list", "search")
            .appendQueryParameter("srsearch", query)
            .appendQueryParameter("srlimit", "1")
            .appendQueryParameter("format", "json")
            .build()
            .toString()
        return runCatching {
            val conn = URL(api).openConnection() as HttpURLConnection
            conn.connectTimeout = 4000
            conn.readTimeout = 4000
            conn.setRequestProperty("User-Agent", "MADLauncher (Android; language search)")
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val hits = JSONObject(body).getJSONObject("query").getJSONArray("search")
            if (hits.length() == 0) null else hits.getJSONObject(0).getString("title")
        }.getOrNull()
    }

    private fun openView(context: Context, packageName: String, uri: Uri): Boolean {
        val targeted = Intent(Intent.ACTION_VIEW, uri)
            .setPackage(packageName.ifBlank { null })
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val resolved = targeted.resolveActivity(context.packageManager)
        val intent = if (packageName.isNotBlank() && resolved?.packageName == packageName) {
            targeted
        } else {
            Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun hostOf(uri: Uri): String? =
        uri.host?.lowercase()?.removePrefix("www.")?.removePrefix("m.")?.ifBlank { null }

    data class WikiTarget(val lang: String, val project: String)
}
