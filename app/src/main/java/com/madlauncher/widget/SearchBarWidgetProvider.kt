package com.madlauncher.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.madlauncher.ActionBoxActivity
import com.madlauncher.R

/** Home-screen search bar. A tap opens Action Box over the current home. */
class SearchBarWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id -> manager.updateAppWidget(id, views(context)) }
    }

    companion object {
        fun views(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.search_bar_widget)
            val open = PendingIntent.getActivity(
                context,
                0,
                ActionBoxActivity.intent(context),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.search_bar_widget, open)
            return views
        }
    }
}
