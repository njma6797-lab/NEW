package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppLanguage
import com.example.data.model.DEEP_LINK_HOST
import com.example.data.model.NewsArticle
import com.example.data.model.VERIFIED_JOURNALIST_NAME
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

object NewsNotificationHelper {
    const val CHANNEL_ID_LATEST_15MIN = "negm_latest_15min_channel"
    const val CHANNEL_ID_LATEST_VIBRATE_ONLY = "negm_latest_vibrate_only"
    const val CHANNEL_ID_LATEST_SOUND_ONLY = "negm_latest_sound_only"
    const val CHANNEL_ID_LATEST_SILENT = "negm_latest_silent"
    const val CHANNEL_ID_APP_UPDATES = "negm_app_updates_channel"
    const val GROUP_KEY_BREAKING = "negm_breaking_group"
    const val EXTRA_OPEN_MINI_BUBBLE = "open_mini_bubble"
    const val EXTRA_NOTIF_ACTION = "negm_notif_action"
    const val EXTRA_NOTIF_NEWS_ID = "negm_notif_news_id"
    const val ACTION_LISTEN = "listen"
    const val ACTION_SAVE = "save"
    const val ACTION_SHARE = "share"

    private val imageFetchClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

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

    fun isSystemNotificationsEnabled(context: Context): Boolean {
        val granted = hasNotificationPermission(context)
        if (!granted) return false
        return runCatching {
            androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()
        }.getOrDefault(true)
    }

    fun resolveLatestChannelId(soundEnabled: Boolean, vibrationEnabled: Boolean): String = when {
        soundEnabled && vibrationEnabled -> CHANNEL_ID_LATEST_15MIN
        !soundEnabled && vibrationEnabled -> CHANNEL_ID_LATEST_VIBRATE_ONLY
        soundEnabled && !vibrationEnabled -> CHANNEL_ID_LATEST_SOUND_ONLY
        else -> CHANNEL_ID_LATEST_SILENT
    }

    fun ensureLatestChannel(context: Context): NotificationManager {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val defaultChannel = NotificationChannel(
                CHANNEL_ID_LATEST_15MIN,
                "تحديثات آخر الأخبار كل 15 دقيقة",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات تلقائية بأحدث الأخبار العاجلة والموثقة بالصور من NEGM NEWS"
                enableVibration(true)
                setShowBadge(true)
            }
            val vibrateOnlyChannel = NotificationChannel(
                CHANNEL_ID_LATEST_VIBRATE_ONLY,
                "أخبار نجم نيوز (اهتزاز فقط)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تنبيهات الأخبار بالاهتزاز دون صوت"
                setSound(null, null)
                enableVibration(true)
                setShowBadge(true)
            }
            val soundOnlyChannel = NotificationChannel(
                CHANNEL_ID_LATEST_SOUND_ONLY,
                "أخبار نجم نيوز (صوت فقط)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تنبيهات الأخبار بالصوت دون اهتزاز"
                enableVibration(false)
                setShowBadge(true)
            }
            val silentChannel = NotificationChannel(
                CHANNEL_ID_LATEST_SILENT,
                "أخبار نجم نيوز (صامت)",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "إشعارات الأخبار الصامتة في شريط التنبيهات"
                setSound(null, null)
                enableVibration(false)
                setShowBadge(true)
            }
            manager.createNotificationChannel(defaultChannel)
            manager.createNotificationChannel(vibrateOnlyChannel)
            manager.createNotificationChannel(soundOnlyChannel)
            manager.createNotificationChannel(silentChannel)
        }
        return manager
    }

    fun ensureUpdateChannel(context: Context): NotificationManager {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID_APP_UPDATES,
                "تحديثات تطبيق NEGM NEWS",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات الإصدارات الجديدة وزر التحميل المباشر للتطبيق"
                enableVibration(true)
                setShowBadge(true)
            }
            manager.createNotificationChannel(channel)
        }
        return manager
    }

    fun showAppUpdateNotification(
        context: Context,
        versionName: String,
        updateNotes: String,
        downloadUrl: String,
        language: AppLanguage = AppLanguage.AR
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        val safeUrl = downloadUrl.trim().ifBlank { "https://negmnews.web.app/" }
        val parsedUri = runCatching { Uri.parse(safeUrl) }.getOrNull() ?: return false
        val manager = ensureUpdateChannel(context)

        val downloadIntent = Intent(Intent.ACTION_VIEW, parsedUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val downloadPendingIntent = PendingIntent.getActivity(
            context,
            902026,
            downloadIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isEn = language == AppLanguage.EN
        val title = if (isEn) {
            "NEGM NEWS Update v$versionName Ready"
        } else {
            "تحديث جديد لتطبيق نجم نيوز v$versionName"
        }
        val body = updateNotes.trim().ifBlank {
            if (isEn) {
                "New broadcast quality, live streams, and speed upgrades. Tap Download to install."
            } else {
                "إصدار جديد يتضمن تحسينات الجودة والبث المباشر والسرعة — اضغط لتنزيل التحديث الآن."
            }
        }
        val logoBitmap = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_negm_official_logo)
        }.getOrNull()

        val builder = NotificationCompat.Builder(context, CHANNEL_ID_APP_UPDATES)
            .setSmallIcon(R.drawable.ic_stat_negm_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setSubText("NEGM NEWS • Update")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setAutoCancel(true)
            .setContentIntent(downloadPendingIntent)
            .addAction(
                0,
                if (isEn) "Download Update" else "تنزيل التحديث",
                downloadPendingIntent
            )

        if (logoBitmap != null) {
            builder.setLargeIcon(logoBitmap)
            builder.setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(logoBitmap)
                    .bigLargeIcon(logoBitmap)
                    .setBigContentTitle(title)
                    .setSummaryText(body)
            )
        } else {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(body))
        }

        manager.notify(902026, builder.build())
        return true
    }

    fun buildActionPendingIntent(
        context: Context,
        newsId: String,
        actionType: String,
        requestCode: Int
    ): PendingIntent {
        val deepLink = "$DEEP_LINK_HOST/news/$newsId"
        val actionIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = Uri.parse(deepLink)
            putExtra(EXTRA_NOTIF_ACTION, actionType)
            putExtra(EXTRA_NOTIF_NEWS_ID, newsId)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            actionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    suspend fun showLatestNewsNotification(
        context: Context,
        article: NewsArticle,
        language: AppLanguage = AppLanguage.AR,
        forceBreakingLabel: Boolean = false,
        soundEnabled: Boolean = true,
        vibrationEnabled: Boolean = true
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        val manager = ensureLatestChannel(context)
        val channelId = resolveLatestChannelId(soundEnabled, vibrationEnabled)
        val deepLink = "$DEEP_LINK_HOST/news/${article.id}"
        val notifId = (article.id.hashCode() and 0x0FFFFFFF).coerceAtLeast(101)
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = Uri.parse(deepLink)
            putExtra(EXTRA_OPEN_MINI_BUBBLE, article.id)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isBreaking = article.breaking || forceBreakingLabel
        val isEn = language == AppLanguage.EN || article.languageCode == "en"
        val headerPrefix = when {
            isBreaking && isEn -> "🔴 BREAKING NEWS • NEGM NEWS"
            isBreaking -> "🔴 خبر عاجل • نجم نيوز"
            isEn -> "📰 BREAKING & LATEST • ${article.categoryName.ifBlank { "NEGM NEWS" }}"
            else -> "📰 آخر خبر عاجل • ${article.categoryName.ifBlank { "نجم نيوز" }}"
        }
        val sourceLine = if (isEn) {
            "${article.sourceName.ifBlank { "NEGM NEWS" }} • $VERIFIED_JOURNALIST_NAME"
        } else {
            "${article.sourceName.ifBlank { "نجم نيوز" }} • الصحفي: $VERIFIED_JOURNALIST_NAME"
        }

        val pictureBitmap = loadArticleBitmapOrFallback(context, article.imageUrl)
        val listenPi = buildActionPendingIntent(context, article.id, ACTION_LISTEN, notifId * 10 + 1)
        val savePi = buildActionPendingIntent(context, article.id, ACTION_SAVE, notifId * 10 + 2)
        val sharePi = buildActionPendingIntent(context, article.id, ACTION_SHARE, notifId * 10 + 3)

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_negm_notification)
            .setContentTitle(headerPrefix)
            .setContentText(article.title)
            .setSubText(article.sourceName.ifBlank { "NEGM NEWS" })
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .setGroup(GROUP_KEY_BREAKING)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_ALL)
            .setAutoCancel(true)
            .setSilent(!soundEnabled && !vibrationEnabled)
            .setPriority(if (!soundEnabled && !vibrationEnabled) NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setContentIntent(pendingIntent)
            .addAction(0, if (isEn) "Listen" else "استماع", listenPi)
            .addAction(0, if (isEn) "Save" else "حفظ", savePi)
            .addAction(0, if (isEn) "Share" else "مشاركة", sharePi)

        if (pictureBitmap != null) {
            val summaryText = buildString {
                append(article.title)
                if (article.summary.isNotBlank() && article.summary != article.title) {
                    append("\n")
                    append(article.summary.take(220))
                }
            }
            builder.setLargeIcon(pictureBitmap)
            builder.setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(pictureBitmap)
                    .bigLargeIcon(null as Bitmap?)
                    .setBigContentTitle(headerPrefix)
                    .setSummaryText(summaryText)
            )
        } else {
            val bigText = buildString {
                append(article.title)
                if (article.summary.isNotBlank() && article.summary != article.title) {
                    append("\n")
                    append(article.summary.take(280))
                }
                append("\n")
                append(sourceLine)
            }
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
        }

        manager.notify(notifId, builder.build())
        return true
    }

    suspend fun showBreakingDigestNotification(
        context: Context,
        articles: List<NewsArticle>,
        language: AppLanguage = AppLanguage.AR,
        soundEnabled: Boolean = true,
        vibrationEnabled: Boolean = true
    ): Boolean {
        if (articles.isEmpty() || !hasNotificationPermission(context)) return false
        val manager = ensureLatestChannel(context)
        val channelId = resolveLatestChannelId(soundEnabled, vibrationEnabled)
        val lead = articles.first()
        val deepLink = "$DEEP_LINK_HOST/news/${lead.id}"
        val digestNotifId = 905050
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = Uri.parse(deepLink)
            putExtra(EXTRA_OPEN_MINI_BUBBLE, lead.id)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            digestNotifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val isEn = language == AppLanguage.EN
        val title = if (isEn) {
            "Breaking Digest • ${articles.size} New Stories"
        } else {
            "ملخص عاجل • ${articles.size} أخبار جديدة"
        }
        val inboxStyle = NotificationCompat.InboxStyle()
            .setBigContentTitle(title)
            .setSummaryText(if (isEn) "NEGM NEWS Breaking Digest" else "ملخص غرفة أخبار نجم نيوز")
        articles.take(6).forEach { art ->
            val prefix = if (art.breaking) "🔴 " else "• "
            inboxStyle.addLine("$prefix${art.title.take(120)}")
        }
        val largeIcon = loadArticleBitmapOrFallback(context, lead.imageUrl)
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_negm_notification)
            .setContentTitle(title)
            .setContentText(lead.title)
            .setSubText("NEGM NEWS • Digest")
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .setGroup(GROUP_KEY_BREAKING)
            .setGroupSummary(true)
            .setAutoCancel(true)
            .setSilent(!soundEnabled && !vibrationEnabled)
            .setPriority(if (!soundEnabled && !vibrationEnabled) NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setStyle(inboxStyle)
            .setContentIntent(pendingIntent)

        if (largeIcon != null) {
            builder.setLargeIcon(largeIcon)
        }
        manager.notify(digestNotifId, builder.build())
        return true
    }

    fun showCloudPushAlert(
        context: Context,
        notificationId: String,
        title: String,
        body: String,
        newsId: String,
        soundEnabled: Boolean = true,
        vibrationEnabled: Boolean = true
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        val manager = ensureLatestChannel(context)
        val channelId = resolveLatestChannelId(soundEnabled, vibrationEnabled)
        val targetUri = if (newsId.isNotBlank()) {
            Uri.parse("$DEEP_LINK_HOST/news/$newsId")
        } else {
            Uri.parse("$DEEP_LINK_HOST/")
        }
        val notifIntId = (notificationId.hashCode() and 0x7FFFFFFF).coerceAtLeast(1000)
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = targetUri
            if (newsId.isNotBlank()) putExtra(EXTRA_OPEN_MINI_BUBBLE, newsId)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifIntId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_negm_notification)
            .setContentTitle(title.ifBlank { "🔴 عاجل • نجم نيوز" })
            .setContentText(body.ifBlank { title })
            .setSubText("NEGM NEWS • إشعار سحابي فوري")
            .setStyle(NotificationCompat.BigTextStyle().bigText(body.ifBlank { title }))
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .setGroup(GROUP_KEY_BREAKING)
            .setAutoCancel(true)
            .setSilent(!soundEnabled && !vibrationEnabled)
            .setPriority(if (!soundEnabled && !vibrationEnabled) NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setContentIntent(pendingIntent)

        manager.notify(notifIntId, builder.build())
        return true
    }

    internal suspend fun loadArticleBitmapOrFallback(context: Context, imageUrl: String): Bitmap? =
        withContext(Dispatchers.IO) {
            if (imageUrl.startsWith("http", ignoreCase = true)) {
                try {
                    val req = Request.Builder()
                        .url(imageUrl)
                        .header(
                            "User-Agent",
                            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0.0.0 Mobile Safari/537.36"
                        )
                        .build()
                    imageFetchClient.newCall(req).execute().use { response ->
                        if (response.isSuccessful) {
                            val bytes = response.body?.bytes()
                            if (bytes != null && bytes.isNotEmpty()) {
                                val decoded = decodeBoundedBitmap(bytes, 1024, 576)
                                if (decoded != null) return@withContext decoded
                            }
                        }
                    }
                } catch (_: Exception) {
                }
            }
            try {
                val options = BitmapFactory.Options().apply { inSampleSize = 2 }
                BitmapFactory.decodeResource(context.resources, R.drawable.img_news_fallback, options)
            } catch (_: Exception) {
                null
            }
        }

    private fun decodeBoundedBitmap(bytes: ByteArray, reqWidth: Int, reqHeight: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var inSampleSize = 1
        if (bounds.outHeight > reqHeight || bounds.outWidth > reqWidth) {
            val halfH = bounds.outHeight / 2
            val halfW = bounds.outWidth / 2
            while (halfH / inSampleSize >= reqHeight && halfW / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        val opts = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }
}

