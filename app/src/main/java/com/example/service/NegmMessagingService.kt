package com.example.service

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppLanguage
import com.example.data.local.CachedArticleEntity
import com.example.data.local.NegmDatabase
import com.example.data.local.PreferencesStore
import com.example.data.local.UserPreferences
import com.example.data.model.DEEP_LINK_HOST
import com.example.data.model.NewsArticle
import com.example.util.NewsNotificationHelper
import com.google.firebase.Timestamp
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.Calendar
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
        val categoryId = remoteMessage.data["categoryId"].orEmpty()
        val isBreaking = remoteMessage.data["breaking"] == "true" || categoryId == "breaking"
        val isUpdatePush = remoteMessage.data["topic"] == "app_updates" ||
            remoteMessage.data["downloadUrl"].orEmpty().isNotBlank()

        val prefs = runCatching {
            runBlocking { PreferencesStore(applicationContext).preferences.first() }
        }.getOrDefault(UserPreferences())

        if (!prefs.notificationsEnabled) return
        if (!isUpdatePush && !prefs.matchesPushPayloadFilter(categoryId, isBreaking)) return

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
        val videoUrl = remoteMessage.data["videoUrl"].orEmpty()

        // Cache incoming FCM breaking headline directly into Room for offline reading
        if (newsId.isNotBlank() && !isUpdatePush) {
            serviceScope.launch {
                runCatching {
                    val now = System.currentTimeMillis()
                    val cached = CachedArticleEntity.fromDomain(
                        NewsArticle(
                            id = newsId,
                            title = title,
                            summary = body,
                            content = body,
                            categoryId = categoryId.ifBlank { if (isBreaking) "breaking" else "world" },
                            categoryName = if (isBreaking) "الأخبار العاجلة" else "أخبار نجم نيوز",
                            imageUrl = imageUrl,
                            originalImageUrl = imageUrl,
                            videoUrl = videoUrl,
                            sourceName = remoteMessage.data["sourceName"].orEmpty().ifBlank { "نجم نيوز" },
                            breaking = isBreaking,
                            publishedAt = Timestamp.now(),
                            localPublishedEpochMs = now,
                            languageCode = prefs.appLanguage.code
                        )
                    )
                    NegmDatabase.getInstance(applicationContext).articleDao().upsertAll(listOf(cached))
                }
            }
        }

        showNotification(
            newsId = newsId,
            title = title,
            body = body,
            deepLink = deepLink,
            imageUrl = imageUrl,
            prefs = prefs
        )
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        if (token.isBlank()) return
        serviceScope.launch {
            runCatching {
                val store = PreferencesStore(applicationContext)
                store.setFcmToken(token)
                val prefs = store.preferences.first()
                if (prefs.notificationsEnabled) {
                    val fcm = FirebaseMessaging.getInstance()
                    if ("breaking_news" in prefs.subscribedTopics) fcm.subscribeToTopic("breaking_news")
                    if ("all_news" in prefs.subscribedTopics) fcm.subscribeToTopic("all_news")
                    if ("app_updates" in prefs.subscribedTopics) fcm.subscribeToTopic("app_updates")
                }
            }
        }
    }

    private fun showNotification(
        newsId: String,
        title: String,
        body: String,
        deepLink: String,
        imageUrl: String,
        prefs: UserPreferences
    ) {
        val manager = NewsNotificationHelper.ensureLatestChannel(this)
        val inQuietHours = prefs.isInQuietHours(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
        val soundOn = prefs.notificationSoundEnabled && !inQuietHours
        val vibOn = prefs.notificationVibrationEnabled && !inQuietHours
        val channelId = NewsNotificationHelper.resolveLatestChannelId(
            soundEnabled = soundOn,
            vibrationEnabled = vibOn
        )

        val notifId = ((newsId.ifBlank { deepLink }).hashCode() and 0x0FFFFFFF).coerceAtLeast(201)
        val intent = Intent(this, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = Uri.parse(deepLink)
            if (newsId.isNotBlank()) {
                putExtra(NewsNotificationHelper.EXTRA_OPEN_MINI_BUBBLE, newsId)
            }
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            notifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isEn = prefs.appLanguage == AppLanguage.EN
        val bitmap = fetchPushBitmap(imageUrl)
        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_stat_negm_notification)
            .setColor(0xFFFF1744.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setGroup(NewsNotificationHelper.GROUP_KEY_BREAKING)
            .setSilent(!soundOn && !vibOn)
            .setPriority(
                if (!soundOn && !vibOn) {
                    NotificationCompat.PRIORITY_DEFAULT
                } else {
                    NotificationCompat.PRIORITY_HIGH
                }
            )
            .setContentIntent(pendingIntent)

        if (newsId.isNotBlank()) {
            builder
                .addAction(
                    0,
                    if (isEn) "Listen" else "استماع",
                    NewsNotificationHelper.buildActionPendingIntent(
                        this, newsId, NewsNotificationHelper.ACTION_LISTEN, notifId * 10 + 1
                    )
                )
                .addAction(
                    0,
                    if (isEn) "Save" else "حفظ",
                    NewsNotificationHelper.buildActionPendingIntent(
                        this, newsId, NewsNotificationHelper.ACTION_SAVE, notifId * 10 + 2
                    )
                )
                .addAction(
                    0,
                    if (isEn) "Share" else "مشاركة",
                    NewsNotificationHelper.buildActionPendingIntent(
                        this, newsId, NewsNotificationHelper.ACTION_SHARE, notifId * 10 + 3
                    )
                )
        }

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

        manager.notify(notifId, builder.build())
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

