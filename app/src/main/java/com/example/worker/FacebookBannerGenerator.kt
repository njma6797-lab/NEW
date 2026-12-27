package com.example.worker

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import com.example.R
import com.example.data.model.NewsArticle
import com.example.data.model.VERIFIED_JOURNALIST_NAME
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.max

/**
 * Generates a crisp 1080x1080 branded NEGM NEWS broadcast banner JPEG for every Facebook post.
 * Composites the real article photo behind our dark editorial gradient frame, official logo,
 * category/breaking pill, bold Arabic RTL headline, summary lead, and broadcast footer bar.
 */
object FacebookBannerGenerator {

    private const val WIDTH = 1080
    private const val HEIGHT = 1080

    private val imageClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    fun generateBannerJpeg(
        context: Context,
        article: NewsArticle,
        editionNumber: Int,
        pageName: String = "NEGM NEWS"
    ): ByteArray? {
        return runCatching {
            val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            val isBreaking = article.breaking || article.categoryId == "breaking"
            val accentColor = when {
                isBreaking -> Color.parseColor("#FF2252")
                article.categoryId == "economy" -> Color.parseColor("#F59E0B")
                article.categoryId == "tech" -> Color.parseColor("#00E5FF")
                article.categoryId == "sports" -> Color.parseColor("#10B981")
                article.categoryId == "politics" -> Color.parseColor("#C8102E")
                else -> Color.parseColor("#E11D48")
            }
            val secondaryGlow = if (isBreaking) Color.parseColor("#00E5FF") else Color.parseColor("#C6933A")

            // 1) Base dark broadcast studio canvas
            canvas.drawColor(Color.parseColor("#070B14"))

            // 2) Draw cover photo (real article photo if reachable, otherwise bundled studio art)
            val remotePhoto = if (FacebookGraphPublisher.isUsableNewsPhotoUrl(article.imageUrl)) {
                downloadBitmap(article.imageUrl.trim())
            } else null
            val coverBitmap = remotePhoto ?: decodeSampledResource(context, R.drawable.img_about_studio, WIDTH, HEIGHT)
            if (coverBitmap != null) {
                drawCenterCrop(canvas, coverBitmap, RectF(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat()))
                if (coverBitmap != remotePhoto) {
                    coverBitmap.recycle()
                }
            }
            remotePhoto?.recycle()

            // 3) Top editorial vignette for logo + masthead
            val topGradPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, 260f,
                    intArrayOf(Color.argb(238, 6, 10, 20), Color.argb(120, 6, 10, 20), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, WIDTH.toFloat(), 260f, topGradPaint)

            // 4) Bottom deep scrim so Arabic headline & summary always pop at high contrast
            val bottomGradPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 410f, 0f, HEIGHT.toFloat(),
                    intArrayOf(
                        Color.TRANSPARENT,
                        Color.argb(175, 5, 8, 17),
                        Color.argb(242, 6, 10, 22),
                        Color.argb(255, 5, 8, 18)
                    ),
                    floatArrayOf(0f, 0.34f, 0.68f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 410f, WIDTH.toFloat(), HEIGHT.toFloat(), bottomGradPaint)

            // 5) Subtle crimson/neon outer broadcast frame
            val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 10f
                shader = LinearGradient(
                    0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(),
                    intArrayOf(accentColor, secondaryGlow, accentColor),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(5f, 5f, WIDTH - 5f, HEIGHT - 5f, framePaint)

            val innerLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f
                color = Color.argb(95, 255, 255, 255)
            }
            canvas.drawRoundRect(RectF(26f, 26f, WIDTH - 26f, HEIGHT - 26f), 22f, 22f, innerLinePaint)

            // 6) Official NEGM NEWS logo + masthead (top-right for RTL natural balance)
            val logoSize = 98
            val logoLeft = WIDTH - 52f - logoSize
            val logoTop = 48f
            val logoBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(235, 8, 14, 28) }
            val logoBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = accentColor
            }
            val logoRect = RectF(logoLeft, logoTop, logoLeft + logoSize, logoTop + logoSize)
            canvas.drawRoundRect(logoRect, 20f, 20f, logoBgPaint)
            canvas.drawRoundRect(logoRect, 20f, 20f, logoBorderPaint)

            val logoBmp = decodeSampledResource(context, R.drawable.img_negm_official_logo, logoSize, logoSize)
            if (logoBmp != null) {
                val inset = 8f
                canvas.drawBitmap(
                    logoBmp,
                    null,
                    RectF(logoLeft + inset, logoTop + inset, logoLeft + logoSize - inset, logoTop + logoSize - inset),
                    Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                )
                logoBmp.recycle()
            }

            val brandTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 36f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
                setShadowLayer(8f, 0f, 2f, Color.BLACK)
            }
            canvas.drawText(pageName.ifBlank { "NEGM NEWS" }, logoLeft - 18f, logoTop + 46f, brandTitlePaint)

            val brandSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = secondaryGlow
                textSize = 23f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText("نجم نيوز • بث مباشر 24/7", logoLeft - 18f, logoTop + 82f, brandSubPaint)

            // 7) Category / Breaking badge (top-left)
            val badgeLabel = when {
                isBreaking -> "عاجل ومؤكد • مباشر"
                article.categoryName.isNotBlank() -> article.categoryName
                else -> "تغطية خاصة"
            }
            val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 28f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val badgeTextW = badgeTextPaint.measureText(badgeLabel)
            val badgeRect = RectF(50f, 62f, 50f + badgeTextW + 66f, 124f)
            val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
            canvas.drawRoundRect(badgeRect, 32f, 32f, badgeBgPaint)
            // White live pulse dot inside badge
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            canvas.drawCircle(badgeRect.left + 28f, badgeRect.centerY(), 8f, dotPaint)
            canvas.drawText(badgeLabel, badgeRect.left + 46f, badgeRect.centerY() + 10f, badgeTextPaint)

            // Edition stamp pill under badge
            val numStr = editionNumber.coerceAtLeast(1).toString().padStart(3, '0')
            val edPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(235, 255, 255, 255)
                textSize = 21f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val edText = "نشرة #$numStr"
            val edW = edPaint.measureText(edText)
            val edRect = RectF(50f, 138f, 50f + edW + 34f, 180f)
            canvas.drawRoundRect(edRect, 14f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(210, 10, 16, 30) })
            canvas.drawRoundRect(edRect, 14f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f
                color = secondaryGlow
            })
            canvas.drawText(edText, edRect.left + 17f, edRect.centerY() + 7f, edPaint)

            // 8) Bottom broadcast card bar with accent stripe
            val footerTop = HEIGHT - 102f
            canvas.drawRect(0f, footerTop, WIDTH.toFloat(), HEIGHT.toFloat(), Paint().apply {
                color = Color.parseColor("#050914")
            })
            canvas.drawRect(0f, footerTop - 6f, WIDTH.toFloat(), footerTop, Paint().apply {
                color = accentColor
            })

            // Cairo timestamp + verified source + domain on footer bar
            val sdf = SimpleDateFormat("yyyy-MM-dd • HH:mm", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("Africa/Cairo")
            }
            val ts = sdf.format(Date())
            val sourceLabel = article.sourceName.ifBlank { "نجم نيوز" }
            val footerRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 25f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText("المصدر: $sourceLabel • $VERIFIED_JOURNALIST_NAME ✓", WIDTH - 50f, footerTop + 58f, footerRightPaint)

            val footerLeftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = secondaryGlow
                textSize = 24f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.LEFT
            }
            canvas.drawText("negmnews.web.app • $ts", 50f, footerTop + 58f, footerLeftPaint)

            // 9) Headline + 1-2 line lead summary (above footer bar, RTL StaticLayout)
            val textWidth = WIDTH - 108
            val headlineText = article.title.trim().ifBlank { "تغطية إخبارية عاجلة من نجم نيوز" }
            val headlineSize = when {
                headlineText.length > 95 -> 48f
                headlineText.length > 68 -> 54f
                else -> 60f
            }
            val headlinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = headlineSize
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                setShadowLayer(12f, 0f, 3f, Color.argb(230, 0, 0, 0))
            }
            val headlineLayout = buildRtlLayout(headlineText, headlinePaint, textWidth, maxLines = 3)

            val rawSummary = article.summary.ifBlank { article.content }
                .replace(Regex("\\s+"), " ")
                .trim()
            val cleanSummary = if (rawSummary.length > 155) {
                val slice = rawSummary.take(155)
                val lastSpace = slice.lastIndexOf(' ')
                (if (lastSpace > 80) slice.take(lastSpace) else slice).trimEnd('،', '.', ',', 'و', ' ') + "…"
            } else rawSummary
            val showSummary = cleanSummary.isNotBlank() && !headlineText.startsWith(cleanSummary.take(28))
            val summaryPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(232, 226, 232, 240)
                textSize = 29f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            val summaryLayout = if (showSummary) {
                buildRtlLayout(cleanSummary, summaryPaint, textWidth, maxLines = 2)
            } else null

            val totalTextH = headlineLayout.height + (summaryLayout?.let { it.height + 22 } ?: 0)
            val blockBottom = footerTop - 42f
            val blockTop = (blockBottom - totalTextH).coerceAtLeast(430f)

            // Crimson side bar next to headline (RTL right edge)
            canvas.drawRoundRect(
                RectF(WIDTH - 46f, blockTop, WIDTH - 34f, blockBottom),
                6f, 6f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
            )

            canvas.save()
            canvas.translate(46f, blockTop)
            headlineLayout.draw(canvas)
            if (summaryLayout != null) {
                canvas.translate(0f, headlineLayout.height + 22f)
                summaryLayout.draw(canvas)
            }
            canvas.restore()

            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            bitmap.recycle()
            out.toByteArray()
        }.getOrNull()
    }

    /**
     * Generates a crisp 1280x720 HD Video Poster Banner for YouTube / real news videos
     * featuring a prominent glowing Play icon, LIVE/VIDEO badge, NEGM NEWS logo, and bold RTL headline.
     */
    fun generateVideoBannerJpeg(
        context: Context,
        title: String,
        channelName: String,
        thumbUrl: String,
        pageName: String = "NEGM NEWS",
        editionNumber: Int = 1,
        isLive: Boolean = false
    ): ByteArray? {
        return runCatching {
            val w = 1280
            val h = 720
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val accent = Color.parseColor("#FF1744")
            val cyan = Color.parseColor("#00E5FF")

            canvas.drawColor(Color.parseColor("#050811"))
            val remote = if (FacebookGraphPublisher.isUsableNewsPhotoUrl(thumbUrl)) downloadBitmap(thumbUrl.trim()) else null
            val cover = remote ?: decodeSampledResource(context, R.drawable.img_about_studio, w, h)
            if (cover != null) {
                drawCenterCrop(canvas, cover, RectF(0f, 0f, w.toFloat(), h.toFloat()))
                if (cover != remote) cover.recycle()
            }
            remote?.recycle()

            // Editorial vignette scrim
            canvas.drawRect(
                0f, 0f, w.toFloat(), h.toFloat(),
                Paint().apply {
                    shader = LinearGradient(
                        0f, 0f, 0f, h.toFloat(),
                        intArrayOf(
                            Color.argb(190, 5, 8, 17),
                            Color.argb(70, 5, 8, 17),
                            Color.argb(215, 5, 8, 17),
                            Color.argb(252, 5, 8, 17)
                        ),
                        floatArrayOf(0f, 0.35f, 0.72f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
            )

            // Outer neon broadcast frame
            canvas.drawRect(
                4f, 4f, w - 4f, h - 4f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 8f
                    shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), accent, cyan, Shader.TileMode.CLAMP)
                }
            )

            // Top-right logo + masthead
            val logoSize = 76
            val logoLeft = w - 44f - logoSize
            val logoTop = 32f
            canvas.drawRoundRect(
                RectF(logoLeft, logoTop, logoLeft + logoSize, logoTop + logoSize),
                16f, 16f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(235, 8, 14, 28) }
            )
            val logoBmp = decodeSampledResource(context, R.drawable.img_negm_official_logo, logoSize, logoSize)
            if (logoBmp != null) {
                canvas.drawBitmap(
                    logoBmp, null,
                    RectF(logoLeft + 6f, logoTop + 6f, logoLeft + logoSize - 6f, logoTop + logoSize - 6f),
                    Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                )
                logoBmp.recycle()
            }
            canvas.drawText(
                pageName.ifBlank { "NEGM NEWS" },
                logoLeft - 14f, logoTop + 34f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 30f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.RIGHT
                }
            )
            canvas.drawText(
                "تغطية فيديو حصرية • نجم نيوز",
                logoLeft - 14f, logoTop + 62f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = cyan
                    textSize = 20f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.RIGHT
                }
            )

            // Top-left VIDEO / LIVE badge
            val badgeLabel = if (isLive) "بث مباشر • LIVE" else "تقرير فيديو • VIDEO"
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 25f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bw = badgePaint.measureText(badgeLabel) + 64f
            val bRect = RectF(42f, 40f, 42f + bw, 94f)
            canvas.drawRoundRect(bRect, 27f, 27f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })
            canvas.drawCircle(bRect.left + 24f, bRect.centerY(), 7f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
            canvas.drawText(badgeLabel, bRect.left + 42f, bRect.centerY() + 9f, badgePaint)

            // Prominent glowing center Play button icon
            val cx = w / 2f
            val cy = h * 0.42f
            val outerR = 76f
            canvas.drawCircle(
                cx, cy, outerR + 18f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(95, 255, 23, 68) }
            )
            canvas.drawCircle(
                cx, cy, outerR,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(235, 255, 23, 68) }
            )
            canvas.drawCircle(
                cx, cy, outerR,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 4.5f
                    color = Color.WHITE
                }
            )
            val tri = android.graphics.Path().apply {
                moveTo(cx - 18f, cy - 30f)
                lineTo(cx - 18f, cy + 30f)
                lineTo(cx + 32f, cy)
                close()
            }
            canvas.drawPath(tri, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })

            // Footer bar
            val footerTop = h - 72f
            canvas.drawRect(0f, footerTop, w.toFloat(), h.toFloat(), Paint().apply { color = Color.parseColor("#040812") })
            canvas.drawRect(0f, footerTop - 4f, w.toFloat(), footerTop, Paint().apply { color = accent })
            val numStr = editionNumber.coerceAtLeast(1).toString().padStart(3, '0')
            val sdf = SimpleDateFormat("yyyy-MM-dd • HH:mm", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("Africa/Cairo")
            }
            canvas.drawText(
                "المصدر: ${channelName.ifBlank { "YouTube Live" }} • $VERIFIED_JOURNALIST_NAME ✓",
                w - 44f, footerTop + 44f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 22f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.RIGHT
                }
            )
            canvas.drawText(
                "نشرة فيديو #$numStr • negmnews.web.app • ${sdf.format(Date())}",
                44f, footerTop + 44f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = cyan
                    textSize = 21f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.LEFT
                }
            )

            // Bold headline above footer
            val headText = title.trim().ifBlank { "تقرير فيديو عاجل من نجم نيوز" }
            val headPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = if (headText.length > 78) 40f else 48f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                setShadowLayer(10f, 0f, 3f, Color.BLACK)
            }
            val headLayout = buildRtlLayout(headText, headPaint, w - 104, maxLines = 2)
            val blockBottom = footerTop - 26f
            val blockTop = (blockBottom - headLayout.height).coerceAtLeast(h * 0.56f)
            canvas.drawRoundRect(
                RectF(w - 44f, blockTop, w - 34f, blockBottom),
                5f, 5f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
            )
            canvas.save()
            canvas.translate(46f, blockTop)
            headLayout.draw(canvas)
            canvas.restore()

            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            bitmap.recycle()
            out.toByteArray()
        }.getOrNull()
    }

    private fun buildRtlLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        maxLines: Int
    ): StaticLayout {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setLineSpacing(6f, 1.08f)
                .setIncludePad(false)
                .setMaxLines(maxLines)
                .build()
        } else {
            @Suppress("DEPRECATION")
            StaticLayout(text, paint, width, Layout.Alignment.ALIGN_NORMAL, 1.08f, 6f, false)
        }
    }

    private fun downloadBitmap(url: String): Bitmap? {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (compatible; NegmNewsBot/2.0)")
                .build()
            imageClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val bytes = resp.body?.bytes() ?: return null
                if (bytes.isEmpty()) return null
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        }.getOrNull()
    }

    private fun decodeSampledResource(context: Context, resId: Int, reqW: Int, reqH: Int): Bitmap? {
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, opts)
            var sample = 1
            while (opts.outHeight / sample > reqH * 2 || opts.outWidth / sample > reqW * 2) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = max(1, sample) }
            BitmapFactory.decodeResource(context.resources, resId, decodeOpts)
        }.getOrNull()
    }

    private fun drawCenterCrop(canvas: Canvas, bmp: Bitmap, dst: RectF) {
        val bw = bmp.width.toFloat()
        val bh = bmp.height.toFloat()
        val dw = dst.width()
        val dh = dst.height()
        if (bw <= 0f || bh <= 0f || dw <= 0f || dh <= 0f) return
        val srcRatio = bw / bh
        val dstRatio = dw / dh
        val srcRect = if (srcRatio > dstRatio) {
            val cropW = (bh * dstRatio).toInt()
            val xOff = ((bw - cropW) / 2f).toInt()
            Rect(xOff, 0, xOff + cropW, bmp.height)
        } else {
            val cropH = (bw / dstRatio).toInt()
            val yOff = ((bh - cropH) / 2f).toInt()
            Rect(0, yOff, bmp.width, yOff + cropH)
        }
        canvas.drawBitmap(bmp, srcRect, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    }
}
