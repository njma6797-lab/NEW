package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.DEEP_LINK_HOST
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class NegmMessagingService : FirebaseMessagingService() {

    private val imageClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .build()
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val newsId = remoteMessage.data["newsId"].orEmpty()
        val deepLink = remoteMessage.data["deepLink"]
            ?: if (newsId.isNotBlank()) "$DEEP_LINK_HOST/news/$newsId" else "$DEEP_LINK_HOST/breaking"

        val title = remoteMessage.notification?.title
            ?: remoteMessage.data["title"]
            ?: "🔴 خبر عاجل • NEGM NEWS"
        val body = remoteMessage.notification?.body
            ?: remoteMessage.data["body"]
            ?: "خبر جديد على نجم نيوز"
        val imageUrl = remoteMessage.notification?.imageUrl?.toString()
            ?: remoteMessage.data["imageUrl"].orEmpty()

        showNotification(title = title, body = body, deepLink = deepLink, imageUrl = imageUrl)
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
    }

    private fun showNotification(title: String, body: String, deepLink: String, imageUrl: String) {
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

        val bitmap = fetchPushBitmap(imageUrl)
        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)

        if (bitmap != null) {
            builder.setLargeIcon(bitmap)
            builder.setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(bitmap)
                    .bigLargeIcon(null as Bitmap?)
                    .setBigContentTitle(title)
                    .setSummaryText(body)
            )
        } else {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(body))
        }

        manager.notify(System.currentTimeMillis().toInt(), builder.build())
    }

    private fun fetchPushBitmap(imageUrl: String): Bitmap? {
        if (imageUrl.startsWith("http", ignoreCase = true)) {
            try {
                val req = Request.Builder().url(imageUrl).build()
                imageClient.newCall(req).execute().use { resp ->
                    val bytes = resp.body?.bytes()
                    if (resp.isSuccessful && bytes != null && bytes.isNotEmpty()) {
                        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    }
                }
            } catch (_: Exception) {
            }
        }
        return runCatching {
            BitmapFactory.decodeResource(resources, R.drawable.img_news_fallback)
        }.getOrNull()
    }
}

