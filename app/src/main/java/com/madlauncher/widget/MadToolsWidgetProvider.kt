package com.madlauncher.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.madlauncher.R
import com.madlauncher.tool.MadToolsActivity
import com.madlauncher.tool.ToolApps

/** Home-screen strip. Each label opens that MAD Tools tab. */
class MadToolsWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id -> manager.updateAppWidget(id, views(context)) }
    }

    companion object {
        private val seats = listOf(
            R.id.mad_tools_calc to ToolApps.CALC,
            R.id.mad_tools_temp to ToolApps.TEMP,
            R.id.mad_tools_measure to ToolApps.MEASURE,
            R.id.mad_tools_pressure to ToolApps.PRESSURE,
            R.id.mad_tools_currency to ToolApps.CURRENCY,
            R.id.mad_tools_translate to ToolApps.TRANSLATE,
            R.id.mad_tools_duck to ToolApps.DUCK,
        )

        fun views(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.mad_tools_widget)
            seats.forEachIndexed { index, (viewId, tool) ->
                views.setOnClickPendingIntent(viewId, open(context, tool, index + 1))
            }
            views.setOnClickPendingIntent(R.id.mad_tools_title, open(context, ToolApps.CALC, 0))
            return views
        }

        private fun open(context: Context, tool: String, request: Int): PendingIntent {
            val intent = Intent(context, MadToolsActivity::class.java)
                .putExtra(MadToolsActivity.EXTRA_TOOL, tool)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return PendingIntent.getActivity(
                context,
                request,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
