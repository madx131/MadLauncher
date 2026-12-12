package com.madlauncher.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.text.format.DateFormat
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import android.widget.Toast
import com.madlauncher.R
import com.madlauncher.tool.AwakeProfile
import com.madlauncher.tool.AwakeService
import com.madlauncher.tool.AwakeStore
import com.madlauncher.tool.MadToolsActivity
import com.madlauncher.tool.ToolAnswers
import com.madlauncher.tool.ToolApps
import com.madlauncher.tool.ToolMemory
import com.madlauncher.tool.UserAis
import java.util.Calendar
import java.util.Date

/** One home-screen widget per MAD Tool (the strip in MadToolsWidgetProvider stays as is). */
object ToolWidgets {
    val providers: Map<String, Class<out ToolWidgetProvider>> = mapOf(
        ToolApps.CALC to CalcToolWidget::class.java,
        ToolApps.TEMP to TempToolWidget::class.java,
        ToolApps.MEASURE to MeasureToolWidget::class.java,
        ToolApps.PRESSURE to PressureToolWidget::class.java,
        ToolApps.CURRENCY to CurrencyToolWidget::class.java,
        ToolApps.TRANSLATE to TranslateToolWidget::class.java,
        ToolApps.DUCK to AiToolWidget::class.java,
        ToolApps.AWAKE to AwakeToolWidget::class.java,
    )

    /** Redraws every placed widget of one tool. Safe to call from anywhere. */
    fun refresh(context: Context, tool: String) {
        val cls = providers[tool] ?: return
        runCatching {
            val app = context.applicationContext
            val manager = AppWidgetManager.getInstance(app)
            val ids = manager.getAppWidgetIds(ComponentName(app, cls))
            if (ids.isEmpty()) return
            val views = cls.getDeclaredConstructor().newInstance().render(app)
            ids.forEach { manager.updateAppWidget(it, views) }
        }
    }

    fun open(context: Context, tool: String, request: Int, extraKey: String? = null, extraValue: String? = null): PendingIntent {
        val intent = Intent(context, MadToolsActivity::class.java)
            .putExtra(MadToolsActivity.EXTRA_TOOL, tool)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (extraKey != null && extraValue != null) intent.putExtra(extraKey, extraValue)
        return PendingIntent.getActivity(context, request, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun broadcast(context: Context, cls: Class<*>, action: String, request: Int): PendingIntent {
        val intent = Intent(context, cls).setAction(action)
        return PendingIntent.getBroadcast(context, request, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    /** Wires the small side button to another app, or hides it when that app is missing. */
    fun appButton(context: Context, views: RemoteViews, intent: Intent?, request: Int) {
        if (intent == null) {
            views.setViewVisibility(R.id.tw_action, View.GONE)
            return
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        views.setViewVisibility(R.id.tw_action, View.VISIBLE)
        views.setOnClickPendingIntent(
            R.id.tw_action,
            PendingIntent.getActivity(context, request, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
        )
    }
}

abstract class ToolWidgetProvider : AppWidgetProvider() {
    abstract fun render(context: Context): RemoteViews

    open fun onAction(context: Context, intent: Intent) = Unit

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val views = render(context)
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        onAction(context, intent)
    }
}

/** Shows the tool's last answer; a tap opens the tool. */
open class LastResultWidget(
    private val tool: String,
    private val layout: Int,
    private val hint: Int,
    private val base: Int,
) : ToolWidgetProvider() {
    override fun render(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, layout)
        val last = ToolMemory.load(context, tool)
        if (last == null) {
            views.setTextViewText(R.id.tw_value, context.getString(hint))
            views.setTextViewTextSize(R.id.tw_value, TypedValue.COMPLEX_UNIT_SP, 14f)
            views.setInt(R.id.tw_value, "setMaxLines", 2)
            views.setViewVisibility(R.id.tw_sub, View.GONE)
        } else {
            views.setTextViewText(R.id.tw_value, last.value)
            views.setTextViewTextSize(R.id.tw_value, TypedValue.COMPLEX_UNIT_SP, 20f)
            views.setInt(R.id.tw_value, "setMaxLines", 1)
            views.setTextViewText(R.id.tw_sub, subLine(context, last))
            views.setViewVisibility(R.id.tw_sub, View.VISIBLE)
        }
        views.setOnClickPendingIntent(R.id.tw_root, ToolWidgets.open(context, tool, base))
        decorate(context, views, last)
        return views
    }

    protected open fun subLine(context: Context, last: ToolMemory.Last): String = last.title

    protected open fun decorate(context: Context, views: RemoteViews, last: ToolMemory.Last?) = Unit
}

class CalcToolWidget : LastResultWidget(ToolApps.CALC, R.layout.tw_calc, R.string.tw_hint_calc, 100) {
    override fun decorate(context: Context, views: RemoteViews, last: ToolMemory.Last?) {
        ToolWidgets.appButton(context, views, ToolApps.calculatorIntent(context), 101)
    }
}

class TempToolWidget : LastResultWidget(ToolApps.TEMP, R.layout.tw_temp, R.string.tw_hint_temp, 110)

class MeasureToolWidget : LastResultWidget(ToolApps.MEASURE, R.layout.tw_measure, R.string.tw_hint_measure, 120)

class PressureToolWidget : LastResultWidget(ToolApps.PRESSURE, R.layout.tw_pressure, R.string.tw_hint_pressure, 130)

class TranslateToolWidget : LastResultWidget(ToolApps.TRANSLATE, R.layout.tw_translate, R.string.tw_hint_translate, 150) {
    override fun decorate(context: Context, views: RemoteViews, last: ToolMemory.Last?) {
        ToolWidgets.appButton(context, views, ToolApps.translatorIntent(context), 151)
    }
}

/** Last conversion plus a refresh button that fetches the rate again without opening MAD. */
class CurrencyToolWidget : LastResultWidget(ToolApps.CURRENCY, R.layout.tw_currency, R.string.tw_hint_currency, 140) {
    override fun subLine(context: Context, last: ToolMemory.Last): String {
        val title = last.title.removeSuffix(" =")
        if (last.at <= 0L) return title
        val time = DateFormat.getTimeFormat(context).format(Date(last.at))
        return context.getString(R.string.tw_updated, time) + " · " + title
    }

    override fun decorate(context: Context, views: RemoteViews, last: ToolMemory.Last?) {
        views.setOnClickPendingIntent(R.id.tw_action, ToolWidgets.broadcast(context, CurrencyToolWidget::class.java, ACTION_REFRESH, 141))
    }

    override fun onAction(context: Context, intent: Intent) {
        if (intent.action != ACTION_REFRESH) return
        val pending = goAsync()
        val app = context.applicationContext
        Thread {
            try {
                val pair = CurrencyPair.parse(ToolMemory.load(app, ToolApps.CURRENCY)?.extra)
                val hit = runCatching { ToolAnswers.currency(pair.amount, pair.from, pair.to) }.getOrNull()
                val number = hit?.continueValue
                if (number.isNullOrBlank()) {
                    Handler(Looper.getMainLooper()).post {
                        Toast.makeText(app, R.string.tw_offline, Toast.LENGTH_SHORT).show()
                    }
                } else {
                    ToolMemory.save(
                        app,
                        ToolApps.CURRENCY,
                        ToolMemory.Last(
                            pair.amount + " " + pair.from.uppercase() + " =",
                            number + " " + pair.to.uppercase(),
                            pair.encode(),
                        ),
                    )
                    // Same answer, newer time: save() skips identical answers, so redraw directly.
                    ToolWidgets.refresh(app, ToolApps.CURRENCY)
                }
            } finally {
                pending.finish()
            }
        }.start()
    }

    companion object {
        const val ACTION_REFRESH = "com.madlauncher.widget.CURRENCY_REFRESH"
    }
}

class AwakeToolWidget : ToolWidgetProvider() {
    override fun render(context: Context): RemoteViews {
        val store = AwakeStore(context)
        val profile = store.active()
        val now = Calendar.getInstance()
        val minute = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val status = AwakeWidgetState.status(store.enabled, profile, minute, AwakeStore.Companion::inWindow)
        val on = status != AwakeWidgetStatus.OFF
        val views = RemoteViews(context.packageName, R.layout.tw_awake)
        val name = profileName(context, profile)
        views.setTextViewText(R.id.tw_value, context.getString(if (on) R.string.tool_awake_on else R.string.tool_awake_off) + " · " + name)
        views.setTextViewText(
            R.id.tw_sub,
            context.getString(
                when (status) {
                    AwakeWidgetStatus.OFF -> R.string.tool_awake_status_off
                    AwakeWidgetStatus.ON -> R.string.tool_awake_status_on
                    AwakeWidgetStatus.ON_APPS -> R.string.tool_awake_status_on_apps
                    AwakeWidgetStatus.WAITING_SCHEDULE -> R.string.tool_awake_status_schedule
                },
            ),
        )
        views.setTextViewText(R.id.tw_toggle, context.getString(if (store.enabled) R.string.tool_awake_turn_off else R.string.tool_awake_turn_on))
        views.setInt(R.id.tw_toggle, "setBackgroundResource", if (store.enabled) R.drawable.tw_pill_on_bg else R.drawable.tw_pill_bg)
        views.setTextColor(
            R.id.tw_toggle,
            context.getColor(if (store.enabled) R.color.tw_on_text else R.color.tw_fg),
        )
        views.setTextViewText(R.id.tw_profile, context.getString(R.string.tw_awake_profile, name))
        views.setOnClickPendingIntent(R.id.tw_root, ToolWidgets.open(context, ToolApps.AWAKE, 170))
        views.setOnClickPendingIntent(R.id.tw_toggle, ToolWidgets.broadcast(context, AwakeToolWidget::class.java, ACTION_TOGGLE, 171))
        views.setOnClickPendingIntent(R.id.tw_profile, ToolWidgets.broadcast(context, AwakeToolWidget::class.java, ACTION_PROFILE, 172))
        return views
    }

    override fun onAction(context: Context, intent: Intent) {
        val store = AwakeStore(context)
        when (intent.action) {
            ACTION_TOGGLE -> {
                val next = !store.enabled
                store.enabled = next
                val started = runCatching { AwakeService.sync(context) }.isSuccess
                if (!started) {
                    store.enabled = !next
                    Toast.makeText(context, R.string.tw_awake_failed, Toast.LENGTH_LONG).show()
                }
            }
            ACTION_PROFILE -> {
                store.profileId = AwakeWidgetState.nextProfileId(store.profiles().map { it.id }, store.profileId)
                if (store.shouldRun()) runCatching { AwakeService.sync(context) }
            }
        }
        ToolWidgets.refresh(context, ToolApps.AWAKE)
    }

    private fun profileName(context: Context, profile: AwakeProfile): String = context.getString(
        when (profile.id) {
            AwakeStore.ID_READING -> R.string.tool_awake_profile_reading
            AwakeStore.ID_WORKOUT -> R.string.tool_awake_profile_workout
            AwakeStore.ID_NAVIGATION -> R.string.tool_awake_profile_navigation
            AwakeStore.ID_CUSTOM -> R.string.tool_awake_profile_custom
            else -> R.string.tool_awake_profile_always
        },
    )

    companion object {
        const val ACTION_TOGGLE = "com.madlauncher.widget.AWAKE_TOGGLE"
        const val ACTION_PROFILE = "com.madlauncher.widget.AWAKE_PROFILE"
    }
}

/** Which AIs the assistant widget offers, and how choosing one is applied. */
object AiWidgetChoices {
    data class Choice(val id: String, val name: String)

    fun load(context: Context): List<Choice> =
        UserAis.load(context).map { Choice(it.id, it.name) }

    fun apply(context: Context, id: String) {
        UserAis.select(context, id)
    }
}

class AiToolWidget : ToolWidgetProvider() {
    private val chips = listOf(R.id.tw_chip1, R.id.tw_chip2, R.id.tw_chip3, R.id.tw_chip4, R.id.tw_chip5, R.id.tw_chip6)

    override fun render(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.tw_ai)
        val choices = AiWidgetChoices.load(context)
        views.setTextViewText(R.id.tw_sub, context.getString(if (choices.isEmpty()) R.string.tw_ai_none else R.string.tw_ai_hint))
        chips.forEachIndexed { index, viewId ->
            val choice = choices.getOrNull(index)
            if (choice == null) {
                views.setViewVisibility(viewId, View.GONE)
            } else {
                views.setViewVisibility(viewId, View.VISIBLE)
                views.setTextViewText(viewId, choice.name)
                views.setOnClickPendingIntent(viewId, ToolWidgets.open(context, ToolApps.DUCK, 162 + index, MadToolsActivity.EXTRA_AI, choice.id))
            }
        }
        views.setOnClickPendingIntent(R.id.tw_root, ToolWidgets.open(context, ToolApps.DUCK, 160))
        views.setOnClickPendingIntent(R.id.tw_action, ToolWidgets.open(context, ToolApps.DUCK, 161))
        return views
    }
}
