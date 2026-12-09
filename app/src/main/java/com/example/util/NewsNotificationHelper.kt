package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.DEEP_LINK_HOST
import com.example.data.model.NewsArticle
import com.example.data.model.VERIFIED_JOURNALIST_NAME

object NewsNotificationHelper {
    const val CHANNEL_ID_LATEST_15MIN = "negm_latest_15min_channel"

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun ensureLatestChannel(context: Context): NotificationManager {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID_LATEST_15MIN,
                "تحديثات آخر الأخبار كل 15 دقيقة",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات تلقائية بأحدث الأخبار العاجلة والموثقة من NEGM NEWS"
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
        return manager
    }

    fun showLatestNewsNotification(context: Context, article: NewsArticle): Boolean {
        if (!hasNotificationPermission(context)) return false
        val manager = ensureLatestChannel(context)
        val deepLink = "$DEEP_LINK_HOST/news/${article.id}"
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = Uri.parse(deepLink)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            article.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val headerPrefix = if (article.breaking) "عاجل • نجم نيوز" else "آخر خبر • ${article.categoryName}"
        val subtitle = "${article.sourceName} • الصحفي: $VERIFIED_JOURNALIST_NAME"
        val bigText = buildString {
            append(article.title)
            if (article.summary.isNotBlank() && article.summary != article.title) {
                append("\n")
                append(article.summary.take(160))
            }
            append("\n")
            append(subtitle)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID_LATEST_15MIN)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(headerPrefix)
            .setContentText(article.title)
            .setSubText(article.sourceName)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify(article.id.hashCode(), notification)
        return true
    }
}
