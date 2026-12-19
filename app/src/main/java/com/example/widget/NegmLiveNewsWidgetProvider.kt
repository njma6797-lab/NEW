package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppLanguage
import com.example.data.local.NegmDatabase
import com.example.data.local.PreferencesStore
import com.example.data.model.NewsArticle
import com.example.data.model.sortedByEditorialStrength
import com.example.data.repository.NewsRepository
import com.example.util.DateFormatters
import com.example.worker.NewsSyncScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class NegmLiveNewsWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = runCatching { goAsync() }.getOrNull()
        widgetScope.launch {
            try {
                renderAllWidgets(context.applicationContext, appWidgetIds)
            } finally {
                runCatching { pendingResult?.finish() }
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action.orEmpty()
        when (action) {
            ACTION_REFRESH_WIDGET -> {
                val appCtx = context.applicationContext
                val pendingResult = runCatching { goAsync() }.getOrNull()
                NewsSyncScheduler.triggerImmediateSync(appCtx)
                widgetScope.launch {
                    try {
                        val prefs = PreferencesStore(appCtx).preferences.first()
                        withTimeoutOrNull(4500L) {
                            NewsRepository(appCtx).refreshLiveWireNews(prefs.appLanguage)
                        }
                        saveIndex(appCtx, 0)
                        renderAllWidgets(appCtx)
                    } catch (e: Exception) {
                        Log.w(TAG, "Widget refresh note: ${e.message}")
                    } finally {
                        runCatching { pendingResult?.finish() }
                    }
                }
            }
            ACTION_NEXT_ARTICLE -> {
                val appCtx = context.applicationContext
                val pendingResult = runCatching { goAsync() }.getOrNull()
                widgetScope.launch {
                    try {
                        val nextIdx = getStoredIndex(appCtx) + 1
                        saveIndex(appCtx, nextIdx)
                        renderAllWidgets(appCtx)
                    } finally {
                        runCatching { pendingResult?.finish() }
                    }
                }
            }
            ACTION_PREV_ARTICLE -> {
                val appCtx = context.applicationContext
                val pendingResult = runCatching { goAsync() }.getOrNull()
                widgetScope.launch {
                    try {
                        val prevIdx = (getStoredIndex(appCtx) - 1).coerceAtLeast(0)
                        saveIndex(appCtx, prevIdx)
                        renderAllWidgets(appCtx)
                    } finally {
                        runCatching { pendingResult?.finish() }
                    }
                }
            }
            else -> super.onReceive(context, intent)
        }
    }

    companion object {
        private const val TAG = "NegmLiveWidget"
        const val ACTION_REFRESH_WIDGET = "com.example.widget.ACTION_REFRESH_WIDGET"
        const val ACTION_NEXT_ARTICLE = "com.example.widget.ACTION_NEXT_ARTICLE"
        const val ACTION_PREV_ARTICLE = "com.example.widget.ACTION_PREV_ARTICLE"
        private const val PREFS_NAME = "negm_live_widget_prefs"
        private const val KEY_CURRENT_INDEX = "current_article_index"

        private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        private val thumbClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(3, TimeUnit.SECONDS)
                .readTimeout(4, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .build()
        }

        fun updateAllWidgets(context: Context) {
            val appCtx = context.applicationContext
            widgetScope.launch {
                renderAllWidgets(appCtx)
            }
        }

        fun isPinWidgetSupported(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            return runCatching {
                AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported
            }.getOrDefault(false)
        }

        fun requestPinLiveNewsWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            return runCatching {
                val manager = AppWidgetManager.getInstance(context)
                if (!manager.isRequestPinAppWidgetSupported) return@runCatching false
                val provider = ComponentName(context, NegmLiveNewsWidgetProvider::class.java)
                manager.requestPinAppWidget(provider, null, null)
            }.getOrDefault(false)
        }

        private fun getStoredIndex(context: Context): Int =
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getInt(KEY_CURRENT_INDEX, 0)

        private fun saveIndex(context: Context, index: Int) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_CURRENT_INDEX, index.coerceAtLeast(0))
                .apply()
        }

        suspend fun renderAllWidgets(context: Context, explicitIds: IntArray? = null) {
            val appCtx = context.applicationContext
            val manager = runCatching { AppWidgetManager.getInstance(appCtx) }.getOrNull() ?: return
            val ids = explicitIds ?: runCatching {
                manager.getAppWidgetIds(ComponentName(appCtx, NegmLiveNewsWidgetProvider::class.java))
            }.getOrDefault(intArrayOf())
            if (ids.isEmpty()) return

            val prefs = runCatching { PreferencesStore(appCtx).preferences.first() }.getOrNull()
            val lang = prefs?.appLanguage ?: AppLanguage.AR
            val isEn = lang == AppLanguage.EN

            val dao = NegmDatabase.getInstance(appCtx).articleDao()
            val rawPrimary = runCatching { dao.getRecentPublishedOnce(lang.code, 20) }.getOrDefault(emptyList())
            val rawFallback = if (rawPrimary.isEmpty()) {
                val altLang = if (lang == AppLanguage.AR) "en" else "ar"
                runCatching { dao.getRecentPublishedOnce(altLang, 20) }.getOrDefault(emptyList())
            } else emptyList()

            val ordered = (rawPrimary + rawFallback)
                .map { it.toDomain() }
                .sortedByEditorialStrength()
                .sortedWith(
                    compareByDescending<NewsArticle> { it.breaking || it.pinned }
                        .thenByDescending { it.editorialRankScore() }
                )
                .take(15)

            val storedIndex = getStoredIndex(appCtx)
            val safeIndex = if (ordered.isNotEmpty()) storedIndex % ordered.size else 0
            if (ordered.isNotEmpty() && safeIndex != storedIndex) {
                saveIndex(appCtx, safeIndex)
            }
            val activeArticle = ordered.getOrNull(safeIndex)

            val breakingPool = ordered.filter { it.breaking || it.pinned }.ifEmpty { ordered }.take(6)
            val tickerLine = if (breakingPool.isNotEmpty()) {
                breakingPool.joinToString("   ◆   ") { it.title }
            } else if (isEn) {
                "NEGM NEWS • 24/7 Live Breaking News Wire & Verified Coverage"
            } else {
                "نجم نيوز • بث إخباري مباشر لآخر المستجدات العاجلة لحظة بلحظة"
            }

            val roundedThumb = activeArticle?.imageUrl
                ?.takeIf { it.isNotBlank() }
                ?.let { fetchRoundedThumbnailBitmap(it) }

            val views = RemoteViews(appCtx.packageName, R.layout.widget_negm_live_news)
            views.setViewVisibility(
                R.id.widget_clock,
                if (prefs?.widgetShowClock != false) View.VISIBLE else View.GONE
            )
            views.setTextViewText(R.id.widget_live_badge, if (isEn) "● LIVE" else "● مباشر")
            views.setTextViewText(R.id.widget_ticker_label, if (isEn) "BREAKING" else "عاجل")

            val relativeTime = activeArticle?.let {
                DateFormatters.formatRelative(it.effectivePublishedMs(), lang)
            } ?: (if (isEn) "Live Wire" else "البث المباشر")
            val counterSuffix = if (ordered.size > 1) " (${safeIndex + 1}/${ordered.size})" else ""
            views.setTextViewText(R.id.widget_meta_time, "• $relativeTime$counterSuffix")

            val categorySource = if (activeArticle != null) {
                val cat = activeArticle.categoryName.ifBlank {
                    if (isEn) "Breaking News" else "الأخبار العاجلة"
                }
                val src = activeArticle.sourceName.ifBlank { "NEGM NEWS" }
                "$cat • $src"
            } else {
                if (isEn) "Breaking News • NEGM NEWS" else "الأخبار العاجلة • نجم نيوز"
            }
            views.setTextViewText(R.id.widget_category_source, categorySource)

            views.setTextViewText(
                R.id.widget_headline,
                activeArticle?.title ?: if (isEn) {
                    "24/7 live coverage of breaking Arab & international news"
                } else {
                    "تغطية حية على مدار الساعة لأهم الأخبار العربية والعالمية"
                }
            )
            views.setTextViewText(R.id.widget_ticker_text, tickerLine)

            if (roundedThumb != null) {
                views.setImageViewBitmap(R.id.widget_thumb, roundedThumb)
            } else {
                views.setImageViewResource(R.id.widget_thumb, R.drawable.img_negm_official_logo)
            }

            val openStoryUri = if (activeArticle != null) {
                Uri.parse("negmnews://news/${Uri.encode(activeArticle.id)}")
            } else {
                Uri.parse("negmnews://")
            }
            val openStoryIntent = Intent(appCtx, MainActivity::class.java).apply {
                this.action = Intent.ACTION_VIEW
                data = openStoryUri
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            views.setOnClickPendingIntent(
                R.id.widget_story_container,
                PendingIntent.getActivity(
                    appCtx,
                    4010,
                    openStoryIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            val openBreakingIntent = Intent(appCtx, MainActivity::class.java).apply {
                this.action = Intent.ACTION_VIEW
                data = Uri.parse("negmnews://breaking")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            views.setOnClickPendingIntent(
                R.id.widget_ticker_container,
                PendingIntent.getActivity(
                    appCtx,
                    4013,
                    openBreakingIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            val openHomeIntent = Intent(appCtx, MainActivity::class.java).apply {
                this.action = Intent.ACTION_VIEW
                data = Uri.parse("negmnews://")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            views.setOnClickPendingIntent(
                R.id.widget_logo,
                PendingIntent.getActivity(
                    appCtx,
                    4014,
                    openHomeIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            val nextIntent = Intent(appCtx, NegmLiveNewsWidgetProvider::class.java).apply {
                action = ACTION_NEXT_ARTICLE
            }
            views.setOnClickPendingIntent(
                R.id.widget_btn_next,
                PendingIntent.getBroadcast(
                    appCtx,
                    4011,
                    nextIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            val refreshIntent = Intent(appCtx, NegmLiveNewsWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            views.setOnClickPendingIntent(
                R.id.widget_btn_refresh,
                PendingIntent.getBroadcast(
                    appCtx,
                    4012,
                    refreshIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            runCatching { manager.updateAppWidget(ids, views) }
        }

        private fun fetchRoundedThumbnailBitmap(imageUrl: String): Bitmap? {
            return runCatching {
                val request = Request.Builder()
                    .url(imageUrl)
                    .header("User-Agent", "NegmNewsAndroid/1.0")
                    .build()
                thumbClient.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching null
                    val bytes = resp.body?.bytes() ?: return@runCatching null
                    if (bytes.isEmpty() || bytes.size > 3_000_000) return@runCatching null
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    val sample = calculateSampleSize(bounds.outWidth, bounds.outHeight, 220, 180)
                    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                        ?: return@runCatching null
                    val rounded = createRoundedBitmap(decoded, 192, 156, 20f)
                    if (rounded !== decoded) decoded.recycle()
                    rounded
                }
            }.getOrNull()
        }

        private fun calculateSampleSize(w: Int, h: Int, reqW: Int, reqH: Int): Int {
            var inSample = 1
            if (h > reqH || w > reqW) {
                val halfH = h / 2
                val halfW = w / 2
                while ((halfH / inSample) >= reqH && (halfW / inSample) >= reqW) {
                    inSample *= 2
                }
            }
            return inSample.coerceAtLeast(1)
        }

        private fun createRoundedBitmap(
            src: Bitmap,
            targetW: Int,
            targetH: Int,
            cornerRadiusPx: Float
        ): Bitmap {
            val scaled = Bitmap.createScaledBitmap(src, targetW, targetH, true)
            val output = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val rect = Rect(0, 0, targetW, targetH)
            val rectF = RectF(rect)
            canvas.drawRoundRect(rectF, cornerRadiusPx, cornerRadiusPx, paint)
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            canvas.drawBitmap(scaled, rect, rect, paint)
            if (scaled !== src) scaled.recycle()
            return output
        }
    }
}
