package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.DEEP_LINK_HOST
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class NegmMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val newsId = remoteMessage.data["newsId"].orEmpty()
        val deepLink = remoteMessage.data["deepLink"]
            ?: if (newsId.isNotBlank()) "$DEEP_LINK_HOST/news/$newsId" else "$DEEP_LINK_HOST/breaking"

        val title = remoteMessage.notification?.title
            ?: remoteMessage.data["title"]
            ?: "عاجل | NEGM NEWS"
        val body = remoteMessage.notification?.body
            ?: remoteMessage.data["body"]
            ?: "خبر جديد على نجم نيوز"

        showNotification(title = title, body = body, deepLink = deepLink)
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
    }

    private fun showNotification(title: String, body: String, deepLink: String) {
        val channelId = "negm_breaking_channel"
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "الأخبار العاجلة - نجم نيوز",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات الأخبار العاجلة والتغطيات المباشرة من NEGM NEWS"
            }
            manager.createNotificationChannel(channel)
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = Uri.parse(deepLink)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            deepLink.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify(System.currentTimeMillis().toInt(), notification)
    }
}
