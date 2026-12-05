package com.madlauncher.action

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.madlauncher.data.InstalledAppsRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Opens every installed app whose label matches a bang, the same way Action Box does,
 * and records whether the screen stays in that app.
 *
 * A bang link the app accepts and then sends to a browser shows up as redirected.
 */
@RunWith(AndroidJUnit4::class)
class BangAppHandoffDeviceTest {
    @Test(timeout = 20 * 60 * 1000)
    fun everyBangMatchedAppStaysInTheApp() {
        val instr = InstrumentationRegistry.getInstrumentation()
        val context = instr.targetContext
        val bangs = context.assets.open("bangs.tsv").bufferedReader().use { it.readText() }
        BangCatalog.load(bangs)
        val apps = runBlocking { InstalledAppsRepository(context).loadLaunchableApps() }
        val links = SearchableApps.bangLinks(apps)
        val only = InstrumentationRegistry.getArguments().getString("only")?.trim().orEmpty()
        val intents = IntentExecutor(context)
        val lines = ArrayList<String>()
        lines.add("matched ${links.apps.size}")
        for (scope in links.apps.sortedBy { it.app.label.lowercase() }) {
            val pkg = scope.app.packageName
            if (only.isNotEmpty() && pkg != only) continue
            val query = "madtest"
            home(instr)
            val result = runCatching {
                if (pkg.contains("whatsapp", ignoreCase = true)) {
                    intents.openBangInWhatsApp(pkg, query)
                } else {
                    intents.searchInApp(
                        packageName = pkg,
                        query = query,
                        urls = scope.def.urlsFor(query),
                        assisted = scope.def.assistedSearch,
                        searchComponent = scope.searchComponent,
                    )
                }
            }.getOrElse { SearchInAppResult.Failed }
            Thread.sleep(1500)
            val early = focused(instr)
            Thread.sleep(2000)
            val late = focused(instr)
            val verdict = verdict(pkg, result, early, late)
            val url = scope.def.urlsFor(query).firstOrNull().orEmpty()
            lines.add(
                "$verdict\t${scope.app.label}\t$pkg\t${result::class.java.simpleName}\t$early\t$late\t$url",
            )
            println(lines.last())
        }
        val report = lines.joinToString("\n")
        context.openFileOutput("bang-handoff.txt", android.content.Context.MODE_PRIVATE).use {
            it.write(report.toByteArray())
        }
        println(report)
        if (only.isNotEmpty()) return
        val bad = lines.filter {
            val kind = it.substringBefore("\t")
            kind == "redirected" || kind == "browser" || kind == "left" || kind == "other"
        }
        if (bad.isNotEmpty()) {
            fail("Bang handoff left the app:\n" + bad.joinToString("\n"))
        }
    }

    private fun home(instr: android.app.Instrumentation) {
        instr.uiAutomation.executeShellCommand("input keyevent 3").closeQuietly()
        Thread.sleep(400)
    }

    private fun focused(instr: android.app.Instrumentation): String {
        val fd = instr.uiAutomation.executeShellCommand("dumpsys activity activities")
        val text = android.os.ParcelFileDescriptor.AutoCloseInputStream(fd).bufferedReader().use { it.readText() }
        val match = Regex("""mFocusedApp=ActivityRecord\{[^ ]+ u\d+ ([^/\s]+)/(\S+)""")
            .findAll(text)
            .lastOrNull()
            ?: return ""
        return match.groupValues[1] + "/" + match.groupValues[2]
    }

    private fun verdict(target: String, result: SearchInAppResult, early: String, late: String): String {
        val latePkg = late.substringBefore("/")
        val earlyPkg = early.substringBefore("/")
        val handedLink = result is SearchInAppResult.OpenedDeepLink || result is SearchInAppResult.OpenedSearchIntent
        if (latePkg == target) return if (handedLink) "search" else "opened"
        if (earlyPkg == target && latePkg != target) return "redirected"
        if (latePkg in BROWSERS || late.contains("CustomTab", ignoreCase = true)) return "browser"
        if (latePkg.isEmpty() || latePkg == "com.madlauncher" || latePkg.contains("launcher")) return "left"
        return "other"
    }

    private fun android.os.ParcelFileDescriptor.closeQuietly() {
        runCatching { close() }
    }

    private companion object {
        val BROWSERS = setOf(
            "com.android.chrome",
            "com.chrome.beta",
            "com.chrome.dev",
            "com.microsoft.emmx",
            "com.vivaldi.browser",
            "org.mozilla.firefox",
            "com.android.browser",
            "com.mi.globalbrowser",
            "com.sec.android.app.sbrowser",
        )
    }
}
