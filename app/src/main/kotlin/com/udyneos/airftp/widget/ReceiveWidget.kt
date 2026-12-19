package com.udyneos.airftp.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.udyneos.airftp.MainActivity
import com.udyneos.airftp.R

class ReceiveWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateWidget(context, appWidgetManager, id)
    }

    companion object {
        fun updateAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, ReceiveWidget::class.java))
            for (id in ids) updateWidget(context, mgr, id)
        }

        private fun updateWidget(context: Context, mgr: AppWidgetManager, id: Int) {
            val receiving = context.getSharedPreferences("airftp", Context.MODE_PRIVATE)
                .getBoolean("receiving", false)
            val views = RemoteViews(context.packageName, R.layout.widget_receive)
            views.setTextViewText(
                R.id.widget_button,
                context.getString(if (receiving) R.string.widget_receive_on else R.string.widget_receive_off)
            )
            val intent = Intent(context, MainActivity::class.java).apply {
                putExtra("TOGGLE_RECEIVE", true)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val pi = PendingIntent.getActivity(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_button, pi)
            mgr.updateAppWidget(id, views)
        }
    }
}