package com.tips.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews
import com.tips.app.MainActivity
import com.tips.app.R

class TipsQuickWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        const val EXTRA_WIDGET_ACTION = "com.tips.app.EXTRA_WIDGET_ACTION"
        const val ACTION_NEW_NOTE = "new_note"
        const val ACTION_OPEN_DRAWER = "open_drawer"

        private const val REQUEST_NEW_NOTE = 1001
        private const val REQUEST_OPEN_DRAWER = 1002

        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_tips_2x1)
            views.setOnClickPendingIntent(
                R.id.widget_btn_new_note,
                buildActionIntent(context, ACTION_NEW_NOTE, REQUEST_NEW_NOTE),
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_vault_tree,
                buildActionIntent(context, ACTION_OPEN_DRAWER, REQUEST_OPEN_DRAWER),
            )
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun buildActionIntent(
            context: Context,
            action: String,
            requestCode: Int,
        ): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                this.action = "com.tips.app.widget.$action"
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_WIDGET_ACTION, action)
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
