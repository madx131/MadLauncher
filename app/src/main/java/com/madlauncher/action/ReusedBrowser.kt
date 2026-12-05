package com.madlauncher.action

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Browser
import com.madlauncher.data.LocalStore

/**
 * Opens an https page in a real browser and asks that browser to reuse one tab.
 *
 * [Browser.EXTRA_APPLICATION_ID] is the contract Chrome, Samsung Internet, and Firefox
 * use to find the tab this app already opened and navigate it, instead of stacking
 * a new tab on every launch. The target package is a browser so social apps cannot
 * claim the link and bounce it into the app.
 */
object ReusedBrowser {
    /** Same id for every social browser open, so they all share one tab. */
    internal const val TAB_ID_SUFFIX = ".mad.social.tab"

    /** Chrome reads this extra; false keeps the app-id tab instead of adding another. */
    private const val EXTRA_CREATE_NEW_TAB = "create_new_tab"

    fun enabled(
        context: Context,
        packageName: String,
        command: SocialBrowserApps.BrowserCommand,
    ): Boolean =
        runCatching {
            val settings = LocalStore(context).appearanceSettings
            SocialBrowserApps.allowsCommand(
                packageName,
                command,
                settings.experimentalSocialBrowserMode,
                settings.experimentalSocialBrowserApps,
                settings.experimentalSocialBrowserOff,
                settings.customBrowserApps,
            )
        }.getOrDefault(false)

    /** Opens the website when this app's @ command is set to the browser. */
    fun openIfEnabled(context: Context, packageName: String): Boolean {
        val settings = runCatching { LocalStore(context).appearanceSettings }.getOrNull() ?: return false
        if (!SocialBrowserApps.allowsCommand(
                packageName,
                SocialBrowserApps.BrowserCommand.MSG,
                settings.experimentalSocialBrowserMode,
                settings.experimentalSocialBrowserApps,
                settings.experimentalSocialBrowserOff,
                settings.customBrowserApps,
            )
        ) {
            return false
        }
        val url = SocialBrowserApps.webUrl(packageName, settings.customBrowserApps) ?: return false
        return open(context, url)
    }

    fun open(context: Context, url: String): Boolean {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        if (uri.scheme != "https" && uri.scheme != "http") return false
        val browser = browserPackage(context) ?: return false
        return openInPackage(context, uri, browser)
    }

    /**
     * Opens [url] in a real browser only. Never falls back to a bare VIEW — that lets
     * Copilot / ChatGPT claim the https link and drop the query.
     * Edge is skipped for Microsoft hosts because it often hands off to the Copilot app.
     */
    fun openAwayFromApp(
        context: Context,
        url: String,
        blockedPackages: Collection<String> = emptyList(),
    ): Boolean {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        if (uri.scheme != "https" && uri.scheme != "http") return false
        val host = uri.host.orEmpty().lowercase()
        val blocked = blockedPackages.toMutableSet().apply {
            addAll(AiAgents.all.flatMap { it.packages })
            add("com.microsoft.bing")
            add("com.microsoft.copilot")
            // Edge / Bing hand Copilot links into the app and drop the query.
            if ("copilot.microsoft.com" in host || "bing.com" in host || host.endsWith(".microsoft.com")) {
                add("com.microsoft.emmx")
                add("com.microsoft.bing")
            }
        }
        for (browser in browserCandidates(context)) {
            if (browser in blocked) continue
            if (openInPackage(context, uri, browser)) return true
        }
        return false
    }

    private fun openInPackage(context: Context, uri: Uri, browser: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            setPackage(browser)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP,
            )
            val tabId = context.packageName + TAB_ID_SUFFIX
            putExtra(Browser.EXTRA_APPLICATION_ID, tabId)
            putExtra(EXTRA_CREATE_NEW_TAB, false)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    /** The phone's default https browser, then other installed browsers. */
    internal fun browserPackage(context: Context): String? =
        browserCandidates(context).firstOrNull()

    private fun browserCandidates(context: Context): List<String> {
        val pm = context.packageManager
        val probe = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com/"))
            .addCategory(Intent.CATEGORY_BROWSABLE)
        val installed = runCatching {
            pm.queryIntentActivities(probe, PackageManager.MATCH_ALL)
                .mapNotNull { it.activityInfo?.packageName }
                .distinct()
        }.getOrDefault(emptyList())
        val known = listOf(
            "com.android.chrome",
            "com.chrome.beta",
            "com.chrome.dev",
            "com.sec.android.app.sbrowser",
            "org.mozilla.firefox",
            "com.brave.browser",
            "com.opera.browser",
            "com.duckduckgo.mobile.android",
            "com.android.browser",
            "com.microsoft.emmx",
        )
        val ordered = LinkedHashSet<String>()
        val resolved = runCatching {
            pm.resolveActivity(probe, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        }.getOrNull()
        // Prefer the system default (Edge on this phone), not Chrome-first.
        if (isBrowserPackage(context, resolved) && resolved !in AiAgents.all.flatMap { it.packages }) {
            ordered.add(resolved!!)
        }
        known.filterTo(ordered) { it in installed && isBrowserPackage(context, it) }
        installed.filterTo(ordered) { isBrowserPackage(context, it) }
        return ordered.toList()
    }

    private fun isBrowserPackage(context: Context, packageName: String?): Boolean {
        if (packageName.isNullOrBlank()) return false
        if (packageName == "android" || packageName == context.packageName) return false
        if (AiAgents.owns(packageName)) return false
        if (packageName == "com.microsoft.bing" || packageName == "com.microsoft.copilot") return false
        // Must also handle a plain https home page — filters out many app-link hijackers.
        val pm = context.packageManager
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_BROWSER).setPackage(packageName)
        val isAppBrowser = runCatching {
            pm.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY) != null
        }.getOrDefault(false)
        if (isAppBrowser) return true
        return packageName in setOf(
            "com.android.chrome",
            "com.chrome.beta",
            "com.chrome.dev",
            "com.sec.android.app.sbrowser",
            "org.mozilla.firefox",
            "com.brave.browser",
            "com.opera.browser",
            "com.duckduckgo.mobile.android",
            "com.android.browser",
            "com.microsoft.emmx",
        )
    }
}
