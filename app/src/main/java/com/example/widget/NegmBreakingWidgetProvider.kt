package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.NegmDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NegmBreakingWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = runCatching { goAsync() }.getOrNull()
        scope.launch {
            try {
                val db = NegmDatabase.getInstance(context.applicationContext)
                val latest = db.articleDao().getRecentPublishedOnce(limit = 10)
                    .firstOrNull { it.breaking } ?: db.articleDao().getLatestPublishedOnce()
                val title = latest?.title ?: "تابع آخر الأخبار العاجلة عبر نجم نيوز"
                val deepLink = if (latest != null) "negmnews://news/${latest.id}" else "negmnews://home"

                appWidgetIds.forEach { id ->
                    val views = RemoteViews(context.packageName, R.layout.widget_breaking_ticker)
                    views.setTextViewText(R.id.breaking_widget_headline, title)
                    val openIntent = Intent(context, MainActivity::class.java).apply {
                        action = Intent.ACTION_VIEW
                        data = Uri.parse(deepLink)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    val pi = PendingIntent.getActivity(
                        context,
                        id + 900,
                        openIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.breaking_widget_root, pi)
                    appWidgetManager.updateAppWidget(id, views)
                }
            } finally {
                runCatching { pending?.finish() }
            }
        }
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
