package com.madlauncher.action

import android.content.Context
import android.content.Intent
import android.net.Uri
import org.json.JSONObject

/**
 * Opens DuckDuckGo's newbang form and fills the fields via [DdgNewBangActivity].
 * Plain https query params do not prefill that page.
 */
object DdgNewBang {
    const val EXTRA_SITE = "ddg_site"
    const val EXTRA_COMMAND = "ddg_command"
    const val EXTRA_URL = "ddg_url"
    const val EXTRA_EXAMPLE = "ddg_example"
    const val EXTRA_CATEGORY = "ddg_category"
    const val EXTRA_COMMENTS = "ddg_comments"
    const val EXTRA_UPDATE = "ddg_update"

    data class Draft(
        val site: String,
        val command: String,
        val url: String,
        val example: String = "test",
        val category: String = "Online Services",
        val comments: String = "",
        val updateExisting: Boolean = false,
    )

    fun ddgUrl(template: String): String =
        template.trim()
            .replace("{query}", "{{{s}}}")
            .replace("{q}", "{{{s}}}")
            .let { if ("{{{s}}}" in it) it else "$it${if ('?' in it) '&' else '?'}q={{{s}}}" }

    fun fromSearch(label: String, keyword: String, template: String, packageName: String = ""): Draft {
        val command = keyword.trim().removePrefix("!").lowercase().ifBlank { "app" }
        val url = ddgUrl(template)
        val exists = BangCatalog.exact(command) != null
        val hostName = SearchLinkTemplate.fromHost(template)?.replaceFirstChar { it.uppercase() }
        val asciiLabel = label.filter { it in 'A'..'Z' || it in 'a'..'z' || it.isWhitespace() }.trim()
        val site = hostName
            ?: asciiLabel.takeIf { it.isNotBlank() }
            ?: SearchLinkTemplate.fromPackage(packageName)?.replaceFirstChar { it.uppercase() }
            ?: command.replaceFirstChar { it.uppercase() }
        return Draft(
            site = site.ifBlank { "Site" },
            command = command,
            url = url,
            example = "test",
            category = guessCategory(url),
            comments = "Search bang for $site. Submitted from MAD Launcher.",
            updateExisting = exists,
        )
    }

    fun fromAiAgent(agent: AiAgents.Agent): Draft {
        val command = AiAgents.trigger(agent)
        val url = agent.askUrl.replace("{query}", "{{{s}}}")
        return Draft(
            site = agent.label,
            command = command,
            url = url,
            example = "hello",
            category = "Online Services",
            comments = "Ask bang for ${agent.label}. Submitted from MAD Launcher.",
            updateExisting = BangCatalog.exact(command) != null,
        )
    }

    fun open(context: Context, draft: Draft) {
        val intent = Intent(context, DdgNewBangActivity::class.java)
            .putExtra(EXTRA_SITE, draft.site)
            .putExtra(EXTRA_COMMAND, draft.command)
            .putExtra(EXTRA_URL, draft.url)
            .putExtra(EXTRA_EXAMPLE, draft.example)
            .putExtra(EXTRA_CATEGORY, draft.category)
            .putExtra(EXTRA_COMMENTS, draft.comments)
            .putExtra(EXTRA_UPDATE, draft.updateExisting)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun fillScript(draft: Draft): String {
        fun q(s: String) = JSONObject.quote(s)
        return if (draft.updateExisting) {
            """
            (function(){
              var btn = document.querySelector('.js-bang-update-btn');
              if (btn) btn.click();
              setTimeout(function(){
                function set(sel, val){
                  var el = document.querySelector(sel);
                  if (!el) return;
                  el.focus();
                  el.value = val;
                  el.dispatchEvent(new Event('input', {bubbles:true}));
                  el.dispatchEvent(new Event('change', {bubbles:true}));
                }
                set('.js-bang-original', ${q(draft.command)});
                var prop = document.querySelector('.js-bang-property');
                if (prop) {
                  for (var i = 0; i < prop.options.length; i++) {
                    var t = (prop.options[i].textContent || prop.options[i].value || '').toLowerCase();
                    if (t.indexOf('url') >= 0) { prop.selectedIndex = i; break; }
                  }
                  prop.dispatchEvent(new Event('change', {bubbles:true}));
                }
                setTimeout(function(){
                  set('.js-bang-url', ${q(draft.url)});
                  set('.js-bang-comments', ${q(draft.comments)});
                }, 250);
              }, 200);
            })();
            """.trimIndent()
        } else {
            """
            (function(){
              var btn = document.querySelector('.js-bang-new-btn');
              if (btn) btn.click();
              setTimeout(function(){
                function set(sel, val){
                  var el = document.querySelector(sel);
                  if (!el) return;
                  el.focus();
                  el.value = val;
                  el.dispatchEvent(new Event('input', {bubbles:true}));
                  el.dispatchEvent(new Event('change', {bubbles:true}));
                }
                set('.js-bang-site', ${q(draft.site)});
                set('.js-bang-trigger', ${q(draft.command)});
                set('.js-bang-url', ${q(draft.url)});
                set('.js-bang-search', ${q(draft.example)});
                set('.js-bang-category', ${q(draft.category)});
                set('.js-bang-comments', ${q(draft.comments)});
              }, 200);
            })();
            """.trimIndent()
        }
    }

    private fun guessCategory(url: String): String {
        val host = Uri.parse(url).host.orEmpty().lowercase()
        return when {
            "yad2" in host || "ebay" in host || "amazon" in host || "shop" in host -> "Shopping"
            "news" in host || "ynet" in host || "mako" in host -> "News"
            "translate" in host -> "Translation"
            else -> "Online Services"
        }
    }
}
