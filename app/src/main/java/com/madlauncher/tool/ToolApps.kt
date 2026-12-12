package com.madlauncher.tool

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

/** Opens MAD Tools on a tab. Answers stay inside the app. */
object ToolApps {
    const val CALC = "calc"
    const val TEMP = "temp"
    const val MEASURE = "measure"
    const val PRESSURE = "pressure"
    const val CURRENCY = "currency"
    const val TRANSLATE = "translate"
    const val DUCK = "duck"
    const val AWAKE = "awake"

    private val calcPackages = listOf(
        "com.google.android.calculator",
        "com.android.calculator2",
        "com.miui.calculator",
        "com.sec.android.app.popupcalculator",
        "com.oneplus.calculator",
        "com.coloros.calculator",
        "com.huawei.calculator",
        "com.hihonor.calculator",
        "com.transsion.calculator",
    )
    private val translatePackages = listOf(
        "com.google.android.apps.translate",
        "com.microsoft.translator",
        "com.deepl.mobiletranslator",
    )

    fun launch(context: Context, tool: String) {
        val tab = if (tool == "answers") DUCK else tool
        val intent = Intent(context, MadToolsActivity::class.java)
            .putExtra(MadToolsActivity.EXTRA_TOOL, tab)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun translatorInstalled(context: Context): Boolean = resolve(context, translatePackages, translateLabels) != null

    /** An intent for the phone's own calculator, or null when none is found. */
    fun calculatorIntent(context: Context): Intent? = resolve(context, calcPackages, setOf("calculator", "מחשבון"))

    /** An intent for an installed translator app, or null when none is found. */
    fun translatorIntent(context: Context): Intent? = resolve(context, translatePackages, translateLabels)

    fun openCalculator(context: Context): Boolean = start(context, calcPackages, setOf("calculator", "מחשבון"))

    fun openTranslator(context: Context): Boolean = start(context, translatePackages, translateLabels)

    private val translateLabels = setOf("translate", "google translate", "תרגום")

    private fun start(context: Context, packages: List<String>, labels: Set<String>): Boolean {
        val intent = resolve(context, packages, labels) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(intent) }.isSuccess
    }

    private fun resolve(context: Context, packages: List<String>, labels: Set<String>): Intent? {
        val pm = context.packageManager
        packages.firstNotNullOfOrNull { pm.getLaunchIntentForPackage(it) }?.let { return it }
        val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val hit = pm.queryIntentActivities(main, PackageManager.MATCH_DEFAULT_ONLY).firstOrNull { info ->
            if (info.activityInfo.packageName == context.packageName) return@firstOrNull false
            info.loadLabel(pm).toString().trim().lowercase() in labels
        } ?: return null
        return Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(ComponentName(hit.activityInfo.packageName, hit.activityInfo.name))
    }
}
