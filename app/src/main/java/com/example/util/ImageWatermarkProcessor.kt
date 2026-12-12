package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Log
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.AppLanguage
import com.example.data.model.NewsArticle
import com.example.data.model.PublishPlatform
import com.example.data.model.VERIFIED_JOURNALIST_NAME
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

data class ProcessedWatermarkResult(
    val originalFile: File,
    val watermarkedFile: File,
    val originalUri: Uri,
    val watermarkedUri: Uri
)

data class FacebookPosterResult(
    val file: File,
    val uri: Uri
)

enum class PosterAspectMode(
    val widthPx: Int,
    val heightPx: Int,
    val labelAr: String,
    val labelEn: String
) {
    FACEBOOK_SQUARE(1080, 1080, "فيسبوك 1:1", "Facebook 1:1"),
    REELS_VERTICAL(1080, 1920, "ريلز / تيك توك 9:16", "Reels / TikTok 9:16")
}

enum class PosterStylePreset(val labelAr: String, val labelEn: String) {
    BROADCAST_CLASSIC("استوديو نجم", "Studio Classic"),
    BREAKING_CRIMSON("عاجل أحمر", "Breaking Crimson"),
    ROYAL_GOLD("إطار ذهبي", "Royal Gold")
}

object ImageWatermarkProcessor {
    private const val TAG = "ImageWatermark"
    private const val MAX_UPLOAD_BYTES = 10L * 1024L * 1024L // 10 MB
    private val allowedMimeTypes = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun processPickedImageForPublish(
        context: Context,
        sourceUri: Uri
    ): Result<ProcessedWatermarkResult> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(sourceUri)?.lowercase() ?: "image/jpeg"
            require(mimeType in allowedMimeTypes) {
                "نوع الملف غير مدعوم. يُسمح فقط بصور JPEG أو PNG أو WEBP."
            }

            val rawBytes = resolver.openInputStream(sourceUri)?.use { it.readBytes() }
                ?: error("تعذر قراءة الصورة المختارة.")
            require(rawBytes.isNotEmpty() && rawBytes.size <= MAX_UPLOAD_BYTES) {
                "حجم الصورة يتجاوز الحد الأقصى المسموح به (10 ميجابايت)."
            }

            val id = UUID.randomUUID().toString().take(12)
            val originalsDir = File(context.filesDir, "negm_originals").apply { mkdirs() }
            val watermarkedDir = File(context.filesDir, "negm_watermarked").apply { mkdirs() }

            val originalFile = File(originalsDir, "orig_$id.jpg")
            val decodedOriginal = decodeSampledBitmap(rawBytes, maxDimension = 2048)
                ?: error("تعذر معالجة بيانات الصورة.")

            FileOutputStream(originalFile).use { out ->
                decodedOriginal.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }

            val watermarkedBitmap = applyNegmWatermark(context, decodedOriginal)
            val watermarkedFile = File(watermarkedDir, "wm_$id.jpg")
            FileOutputStream(watermarkedFile).use { out ->
                watermarkedBitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }

            if (watermarkedBitmap !== decodedOriginal) {
                watermarkedBitmap.recycle()
            }
            decodedOriginal.recycle()

            val authority = "${context.packageName}.fileprovider"
            val origUri = FileProvider.getUriForFile(context, authority, originalFile)
            val wmUri = FileProvider.getUriForFile(context, authority, watermarkedFile)

            Result.success(
                ProcessedWatermarkResult(
                    originalFile = originalFile,
                    watermarkedFile = watermarkedFile,
                    originalUri = origUri,
                    watermarkedUri = wmUri
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Watermark processing failed", e)
            Result.failure(e)
        }
    }

    suspend fun processImageUrlWithWatermark(
        context: Context,
        imageUrl: String
    ): Result<ProcessedWatermarkResult> = withContext(Dispatchers.IO) {
        try {
            val normalizedUrl = imageUrl.trim()
            require(normalizedUrl.startsWith("https://") || normalizedUrl.startsWith("http://")) {
                "يرجى إدخال رابط صورة صحيح يبدأ بـ https://"
            }
            val request = Request.Builder()
                .url(normalizedUrl)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                )
                .build()
            val rawBytes = httpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) error("تعذر تحميل الصورة من الرابط (HTTP ${resp.code})")
                resp.body?.bytes() ?: error("تعذر قراءة بيانات الصورة")
            }
            require(rawBytes.isNotEmpty() && rawBytes.size <= MAX_UPLOAD_BYTES) {
                "حجم الصورة يتجاوز الحد الأقصى المسموح به (10 ميجابايت)."
            }

            val id = UUID.randomUUID().toString().take(12)
            val originalsDir = File(context.filesDir, "negm_originals").apply { mkdirs() }
            val watermarkedDir = File(context.filesDir, "negm_watermarked").apply { mkdirs() }

            val originalFile = File(originalsDir, "orig_$id.jpg")
            val decodedOriginal = decodeSampledBitmap(rawBytes, maxDimension = 2048)
                ?: error("الرابط لا يشير إلى صورة صالحة.")

            FileOutputStream(originalFile).use { out ->
                decodedOriginal.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }

            val watermarkedBitmap = applyNegmWatermark(context, decodedOriginal)
            val watermarkedFile = File(watermarkedDir, "wm_$id.jpg")
            FileOutputStream(watermarkedFile).use { out ->
                watermarkedBitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }

            if (watermarkedBitmap !== decodedOriginal) {
                watermarkedBitmap.recycle()
            }
            decodedOriginal.recycle()

            val authority = "${context.packageName}.fileprovider"
            val origUri = FileProvider.getUriForFile(context, authority, originalFile)
            val wmUri = FileProvider.getUriForFile(context, authority, watermarkedFile)

            Result.success(
                ProcessedWatermarkResult(
                    originalFile = originalFile,
                    watermarkedFile = watermarkedFile,
                    originalUri = origUri,
                    watermarkedUri = wmUri
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "URL watermark processing failed", e)
            Result.failure(e)
        }
    }

    suspend fun prepareShareableWatermarkedImage(
        context: Context,
        imageUrl: String,
        articleId: String
    ): Uri? = withContext(Dispatchers.IO) {
        try {
            val bitmap: Bitmap = when {
                imageUrl.startsWith("file://") || imageUrl.startsWith("/") -> {
                    val path = imageUrl.removePrefix("file://")
                    BitmapFactory.decodeFile(path)
                }
                imageUrl.startsWith("content://") -> {
                    context.contentResolver.openInputStream(Uri.parse(imageUrl))?.use {
                        BitmapFactory.decodeStream(it)
                    }
                }
                imageUrl.startsWith("http://") || imageUrl.startsWith("https://") -> {
                    val request = Request.Builder()
                        .url(imageUrl)
                        .header(
                            "User-Agent",
                            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                        )
                        .build()
                    httpClient.newCall(request).execute().use { resp ->
                        if (resp.isSuccessful) {
                            resp.body?.bytes()?.let { decodeSampledBitmap(it, 1920) }
                        } else null
                    }
                }
                else -> null
            } ?: BitmapFactory.decodeResource(context.resources, R.drawable.img_news_fallback)

            val watermarked = applyNegmWatermark(context, bitmap)
            val sharedDir = File(context.cacheDir, "shared").apply { mkdirs() }
            val safeId = articleId.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(40).ifBlank { "article" }
            val outFile = File(sharedDir, "negm_share_$safeId.jpg")
            FileOutputStream(outFile).use { out ->
                watermarked.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }
            if (watermarked !== bitmap) watermarked.recycle()
            bitmap.recycle()

            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        } catch (e: Exception) {
            Log.w(TAG, "Could not prepare watermarked share image: ${e.message}")
            null
        }
    }

    suspend fun generateBrandedFacebookPoster(
        context: Context,
        article: NewsArticle,
        headlineOverride: String = article.title,
        language: AppLanguage = AppLanguage.AR,
        aspectMode: PosterAspectMode = PosterAspectMode.FACEBOOK_SQUARE,
        stylePreset: PosterStylePreset = PosterStylePreset.BROADCAST_CLASSIC,
        targetPlatform: PublishPlatform = PublishPlatform.FACEBOOK
    ): Result<FacebookPosterResult> = withContext(Dispatchers.IO) {
        try {
            val rawUrl = article.imageUrl.ifBlank { article.originalImageUrl }
            val sourceBitmap = loadBitmapForUrlOrFallback(context, rawUrl)

            val posterW = aspectMode.widthPx
            val posterH = aspectMode.heightPx
            val isReels = aspectMode == PosterAspectMode.REELS_VERTICAL
            val poster = Bitmap.createBitmap(posterW, posterH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(poster)

            val primaryAccent = when (stylePreset) {
                PosterStylePreset.BROADCAST_CLASSIC -> Color.rgb(6, 182, 212)
                PosterStylePreset.BREAKING_CRIMSON -> Color.rgb(255, 77, 46)
                PosterStylePreset.ROYAL_GOLD -> Color.rgb(251, 191, 36)
            }
            val secondaryAccent = when (stylePreset) {
                PosterStylePreset.BROADCAST_CLASSIC -> Color.rgb(225, 29, 46)
                PosterStylePreset.BREAKING_CRIMSON -> Color.rgb(251, 191, 36)
                PosterStylePreset.ROYAL_GOLD -> Color.rgb(56, 189, 248)
            }
            val studioBgHex = when (stylePreset) {
                PosterStylePreset.BROADCAST_CLASSIC -> Color.rgb(7, 13, 28)
                PosterStylePreset.BREAKING_CRIMSON -> Color.rgb(22, 8, 12)
                PosterStylePreset.ROYAL_GOLD -> Color.rgb(12, 13, 18)
            }
            canvas.drawColor(studioBgHex)

            // 1. Center-crop source photo across canvas (or crisp upper-center showcase on Reels)
            val scale = maxOf(
                posterW.toFloat() / sourceBitmap.width.coerceAtLeast(1),
                posterH.toFloat() / sourceBitmap.height.coerceAtLeast(1)
            )
            val scaledW = sourceBitmap.width * scale
            val scaledH = sourceBitmap.height * scale
            val left = (posterW - scaledW) / 2f
            val top = (posterH - scaledH) / 2f
            val photoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(
                sourceBitmap,
                null,
                RectF(left, top, left + scaledW, top + scaledH),
                photoPaint
            )

            // 2. Top & Bottom Editorial Scrims + Subtle Broadcast Telemetry Grid
            val topScrimH = if (isReels) 420f else 310f
            val topScrim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, topScrimH,
                    Color.argb(242, Color.red(studioBgHex), Color.green(studioBgHex), Color.blue(studioBgHex)),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, posterW.toFloat(), topScrimH, topScrim)

            val bottomScrimStart = if (isReels) posterH * 0.42f else 330f
            val bottomScrim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, bottomScrimStart, 0f, posterH.toFloat(),
                    intArrayOf(
                        Color.TRANSPARENT,
                        Color.argb(225, Color.red(studioBgHex), Color.green(studioBgHex), Color.blue(studioBgHex)),
                        Color.argb(252, Color.red(studioBgHex), Color.green(studioBgHex), Color.blue(studioBgHex))
                    ),
                    floatArrayOf(0f, 0.34f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, bottomScrimStart, posterW.toFloat(), posterH.toFloat(), bottomScrim)

            val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(18, 255, 255, 255)
                strokeWidth = 1.2f
            }
            val gridStart = (posterH * 0.62f).toInt()
            var gx = 54f
            while (gx < posterW) {
                canvas.drawLine(gx, gridStart.toFloat(), gx, posterH.toFloat(), gridPaint)
                gx += 54f
            }
            var gy = gridStart.toFloat()
            while (gy < posterH) {
                canvas.drawLine(0f, gy, posterW.toFloat(), gy, gridPaint)
                gy += 54f
            }

            // Dual sweeping signature broadcast curved arcs + metallic frame
            drawBroadcastCurvedArcs(
                canvas = canvas,
                canvasW = posterW.toFloat(),
                canvasH = posterH.toFloat(),
                primaryAccent = primaryAccent,
                secondaryAccent = secondaryAccent
            )

            // 3. Top Broadcast Gradient Bar
            val topStripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, posterW.toFloat(), 0f,
                    intArrayOf(primaryAccent, Color.rgb(37, 99, 235), secondaryAccent),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, posterW.toFloat(), 16f, topStripePaint)

            val cairoTypeface = try {
                ResourcesCompat.getFont(context, R.font.cairo) ?: Typeface.DEFAULT_BOLD
            } catch (_: Exception) {
                Typeface.DEFAULT_BOLD
            }
            val boldTypeface = Typeface.create(cairoTypeface, Typeface.BOLD)

            // 4. Top-Left Official NEGM NEWS Logo Emblem + Brand Stamp
            val pad = 48f
            val logoSize = if (isReels) 96f else 86f
            val logoLeft = pad
            val logoTop = if (isReels) 72f else 38f
            drawOfficialLogoBadge(canvas, context, logoLeft, logoTop, logoSize)

            val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = if (isReels) 40f else 36f
                typeface = boldTypeface
            }
            val subBrandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = primaryAccent
                textSize = 23f
                typeface = boldTypeface
            }
            canvas.drawText("NEGM NEWS", logoLeft + logoSize + 18f, logoTop + 38f, brandPaint)
            val handleTag = if (targetPlatform == PublishPlatform.TIKTOK) {
                "نجم نيوز • REELS • TIKTOK"
            } else {
                "نجم نيوز • @N3gmNews"
            }
            canvas.drawText(handleTag, logoLeft + logoSize + 18f, logoTop + 72f, subBrandPaint)

            // 5. Top-Right Breaking / Category Pill
            val badgeLabel = when {
                isReels && article.breaking -> if (language == AppLanguage.EN) "BREAKING REEL" else "ريلز عاجل"
                isReels -> article.categoryName.ifBlank { if (language == AppLanguage.EN) "NEWS REEL" else "ريلز نجم" }
                article.breaking -> if (language == AppLanguage.EN) "BREAKING NEWS" else "خبر عاجل"
                else -> article.categoryName.ifBlank { if (language == AppLanguage.EN) "EXCLUSIVE" else "تغطية خاصة" }
            }
            val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 26f
                typeface = boldTypeface
            }
            val pillTextW = pillTextPaint.measureText(badgeLabel)
            val pillW = (pillTextW + 52f).coerceAtMost(420f)
            val pillTop = logoTop + 8f
            val pillRect = RectF(posterW - pad - pillW, pillTop, posterW - pad, pillTop + 58f)
            val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (article.breaking || stylePreset == PosterStylePreset.BREAKING_CRIMSON) {
                    Color.rgb(217, 30, 42)
                } else {
                    Color.argb(230, 15, 23, 42)
                }
            }
            canvas.drawRoundRect(pillRect, 29f, 29f, pillBgPaint)
            val pillBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
                color = primaryAccent
            }
            canvas.drawRoundRect(pillRect, 29f, 29f, pillBorderPaint)
            canvas.drawText(
                badgeLabel,
                pillRect.left + (pillRect.width() - pillTextW) / 2f,
                pillRect.top + 38f,
                pillTextPaint
            )

            // 6. Glass Lower-Third Broadcast Chyron Card + Headline + Vertical Accent Bar
            val headline = headlineOverride.trim().ifBlank { article.title }
            val footerHeight = if (isReels) 150f else 98f
            val cardPadH = 26f
            val cardPadV = 22f
            val textWidth = (posterW - pad * 2f - cardPadH * 2f - 22f).toInt()
            val headlineSize = when {
                isReels && headline.length > 120 -> 48f
                isReels -> 58f
                headline.length > 130 -> 38f
                headline.length > 85 -> 45f
                else -> 51f
            }
            val headlinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = headlineSize
                typeface = boldTypeface
                setShadowLayer(8f, 0f, 3f, Color.argb(210, 0, 0, 0))
            }
            val headlineLayout = StaticLayout.Builder
                .obtain(headline, 0, headline.length, headlinePaint, textWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(6f, 1.1f)
                .setMaxLines(if (isReels) 5 else 4)
                .build()

            val headlineBottom = posterH - footerHeight - 42f
            val headlineTop = (headlineBottom - headlineLayout.height).coerceAtLeast(posterH * 0.38f)

            val chyronRect = RectF(
                pad - 6f,
                headlineTop - cardPadV,
                posterW - pad + 6f,
                headlineBottom + cardPadV
            )
            val chyronBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(198, 9, 14, 28)
            }
            canvas.drawRoundRect(chyronRect, 24f, 24f, chyronBg)
            val chyronBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f
                color = Color.argb(95, Color.red(primaryAccent), Color.green(primaryAccent), Color.blue(primaryAccent))
            }
            canvas.drawRoundRect(chyronRect, 24f, 24f, chyronBorder)

            val accentBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = secondaryAccent
            }
            val accentRect = RectF(
                chyronRect.right - 16f,
                chyronRect.top + 14f,
                chyronRect.right - 6f,
                chyronRect.bottom - 14f
            )
            canvas.drawRoundRect(accentRect, 5f, 5f, accentBarPaint)

            canvas.save()
            canvas.translate(chyronRect.left + cardPadH, headlineTop)
            headlineLayout.draw(canvas)
            canvas.restore()

            // 7. Footer Metadata Bar
            val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(105, 255, 255, 255)
                strokeWidth = 2f
            }
            val footerTop = posterH - footerHeight
            canvas.drawLine(pad, footerTop, posterW - pad, footerTop, dividerPaint)

            val metaPaintLeft = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(222, 228, 240)
                textSize = 25f
                typeface = boldTypeface
            }
            val metaPaintRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (stylePreset == PosterStylePreset.ROYAL_GOLD) Color.rgb(253, 230, 138) else primaryAccent
                textSize = 25f
                typeface = boldTypeface
            }
            val byline = "${article.sourceName.ifBlank { "NEGM NEWS" }} • $VERIFIED_JOURNALIST_NAME ✓"
            val domainTag = if (targetPlatform == PublishPlatform.TIKTOK) {
                "TikTok • Reels • @N3gmNews"
            } else {
                "fb.com/N3gmNews"
            }
            val domainW = metaPaintRight.measureText(domainTag)
            canvas.drawText(byline, pad, footerTop + 56f, metaPaintLeft)
            canvas.drawText(domainTag, posterW - pad - domainW, footerTop + 56f, metaPaintRight)

            val sharedDir = File(context.cacheDir, "shared").apply { mkdirs() }
            val safeId = article.id.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "post" }
            val outFile = File(
                sharedDir,
                "negm_fb_${safeId}_${aspectMode.ordinal}_${stylePreset.ordinal}_${targetPlatform.ordinal}.jpg"
            )
            FileOutputStream(outFile).use { out ->
                poster.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }
            poster.recycle()
            sourceBitmap.recycle()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            Result.success(FacebookPosterResult(file = outFile, uri = uri))
        } catch (e: Exception) {
            Log.e(TAG, "Facebook poster generation failed", e)
            Result.failure(e)
        }
    }

    private fun loadBitmapForUrlOrFallback(context: Context, imageUrl: String): Bitmap {
        val loaded = try {
            when {
                imageUrl.startsWith("file://") || imageUrl.startsWith("/") -> {
                    BitmapFactory.decodeFile(imageUrl.removePrefix("file://"))
                }
                imageUrl.startsWith("content://") -> {
                    context.contentResolver.openInputStream(Uri.parse(imageUrl))?.use {
                        BitmapFactory.decodeStream(it)
                    }
                }
                imageUrl.startsWith("http://") || imageUrl.startsWith("https://") -> {
                    val request = Request.Builder()
                        .url(imageUrl)
                        .header(
                            "User-Agent",
                            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                        )
                        .build()
                    httpClient.newCall(request).execute().use { resp ->
                        if (resp.isSuccessful) {
                            resp.body?.bytes()?.let { decodeSampledBitmap(it, 1600) }
                        } else null
                    }
                }
                else -> null
            }
        } catch (_: Exception) {
            null
        }
        return loaded ?: BitmapFactory.decodeResource(context.resources, R.drawable.img_news_fallback)
    }

    fun applyNegmWatermark(context: Context, source: Bitmap): Bitmap {
        val width = source.width.coerceAtLeast(320)
        val height = source.height.coerceAtLeast(240)
        val result = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(result)

        val cairoTypeface = try {
            ResourcesCompat.getFont(context, R.font.cairo) ?: Typeface.DEFAULT_BOLD
        } catch (_: Exception) {
            Typeface.DEFAULT_BOLD
        }

        val minDim = min(width, height).toFloat()

        // 1. Subtle bottom gradient strip so badge stays legible without blocking the photo center
        val stripHeight = (minDim * 0.16f).coerceIn(48f, 150f)
        val stripPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, height - stripHeight,
                0f, height.toFloat(),
                Color.TRANSPARENT,
                Color.argb(170, 11, 13, 17),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, height - stripHeight, width.toFloat(), height.toFloat(), stripPaint)

        // 2. Subtle translucent security stamp in top-left corner (non-intrusive)
        val stampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(46, 255, 255, 255)
            textSize = (minDim * 0.036f).coerceIn(14f, 34f)
            typeface = Typeface.create(cairoTypeface, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        val margin = (minDim * 0.035f).coerceIn(14f, 40f)
        canvas.drawText("NEGM NEWS", margin, margin + stampPaint.textSize, stampPaint)

        // 3. Signature NEGM NEWS | نجم نيوز Editorial Badge at bottom-right
        val textSizeMain = (minDim * 0.036f).coerceIn(15f, 34f)
        val textSizeSub = (textSizeMain * 0.82f)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = textSizeMain
            typeface = Typeface.create(cairoTypeface, Typeface.BOLD)
        }
        val arabicPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(235, 235, 238, 245)
            textSize = textSizeSub
            typeface = Typeface.create(cairoTypeface, Typeface.BOLD)
        }

        val labelEn = "NEGM NEWS"
        val labelAr = "نجم نيوز • Mohamed negm"
        val enWidth = brandPaint.measureText(labelEn)
        val arWidth = arabicPaint.measureText(labelAr)
        val starRadius = (textSizeMain * 0.65f)
        val innerPad = (minDim * 0.024f).coerceIn(10f, 24f)
        val accentWidth = (minDim * 0.01f).coerceIn(4f, 10f)

        val textBlockWidth = maxOf(enWidth, arWidth)
        val badgeWidth = accentWidth + innerPad + (starRadius * 2f) + innerPad + textBlockWidth + innerPad
        val badgeHeight = (textSizeMain + textSizeSub + innerPad * 1.6f)

        val badgeRight = width - margin
        val badgeBottom = height - margin
        val badgeLeft = (badgeRight - badgeWidth).coerceAtLeast(margin)
        val badgeTop = (badgeBottom - badgeHeight).coerceAtLeast(margin)
        val badgeRect = RectF(badgeLeft, badgeTop, badgeRight, badgeBottom)

        // Dark glass pill background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 13, 16, 22)
        }
        val cornerRadius = (badgeHeight * 0.22f)
        canvas.drawRoundRect(badgeRect, cornerRadius, cornerRadius, bgPaint)

        // Thin border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            color = Color.argb(120, 255, 255, 255)
        }
        canvas.drawRoundRect(badgeRect, cornerRadius, cornerRadius, borderPaint)

        // Crimson vertical accent bar inside badge (right edge)
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(217, 30, 42)
        }
        val accentRect = RectF(
            badgeRight - accentWidth - 2f,
            badgeTop + 4f,
            badgeRight - 2f,
            badgeBottom - 4f
        )
        canvas.drawRoundRect(accentRect, accentWidth / 2f, accentWidth / 2f, accentPaint)

        // Draw official NEGM NEWS emblem on the left side of the badge
        val starCx = badgeLeft + innerPad + starRadius
        val starCy = (badgeTop + badgeBottom) / 2f
        val logoRadius = starRadius * 1.15f
        val logoRectLeft = starCx - logoRadius
        val logoRectTop = starCy - logoRadius
        val officialDrawn = drawOfficialLogoBadge(canvas, context, logoRectLeft, logoRectTop, logoRadius * 2f)
        if (!officialDrawn) {
            drawNegmStar(canvas, starCx, starCy, starRadius)
        }

        // Draw English & Arabic names
        val textX = starCx + starRadius + (innerPad * 0.75f)
        val enBaseline = badgeTop + innerPad * 0.65f + textSizeMain * 0.85f
        val arBaseline = enBaseline + textSizeSub + (innerPad * 0.22f)
        canvas.drawText(labelEn, textX, enBaseline, brandPaint)
        canvas.drawText(labelAr, textX, arBaseline, arabicPaint)

        return result
    }

    private fun drawBroadcastCurvedArcs(
        canvas: Canvas,
        canvasW: Float,
        canvasH: Float,
        primaryAccent: Int,
        secondaryAccent: Int
    ) {
        val topArcY = canvasH * 0.17f
        val blueArcPath = Path().apply {
            moveTo(-40f, topArcY)
            quadTo(canvasW * 0.48f, topArcY - 64f, canvasW + 40f, topArcY + 28f)
        }
        val blueArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 7.5f
            shader = LinearGradient(
                0f, topArcY - 40f, canvasW, topArcY + 20f,
                intArrayOf(
                    primaryAccent,
                    Color.argb(240, 37, 99, 235),
                    Color.argb(0, 37, 99, 235)
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(blueArcPath, blueArcPaint)

        val crimsonArcPath = Path().apply {
            moveTo(-40f, canvasH * 0.50f)
            cubicTo(
                canvasW * 0.28f, canvasH * 0.42f,
                canvasW * 0.72f, canvasH * 0.53f,
                canvasW + 40f, canvasH * 0.45f
            )
        }
        val crimsonArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 9f
            shader = LinearGradient(
                0f, canvasH * 0.46f, canvasW, canvasH * 0.52f,
                intArrayOf(
                    Color.argb(0, 217, 30, 42),
                    secondaryAccent,
                    primaryAccent
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(crimsonArcPath, crimsonArcPaint)

        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4.5f
            shader = LinearGradient(
                0f, 0f, canvasW, canvasH,
                intArrayOf(primaryAccent, secondaryAccent),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(
            RectF(16f, 22f, canvasW - 16f, canvasH - 16f),
            36f,
            36f,
            framePaint
        )
    }

    private fun drawOfficialLogoBadge(
        canvas: Canvas,
        context: Context,
        left: Float,
        top: Float,
        sizePx: Float
    ): Boolean {
        val logoBitmap = try {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_negm_official_logo)
        } catch (_: Exception) {
            null
        } ?: return false

        val rect = RectF(left, top, left + sizePx, top + sizePx)
        val corner = sizePx * 0.22f
        canvas.save()
        val clipPath = Path().apply { addRoundRect(rect, corner, corner, Path.Direction.CW) }
        canvas.clipPath(clipPath)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(logoBitmap, null, rect, paint)
        canvas.restore()

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (sizePx * 0.035f).coerceAtLeast(1.5f)
            color = Color.argb(210, 56, 189, 248)
        }
        canvas.drawRoundRect(rect, corner, corner, borderPaint)
        logoBitmap.recycle()
        return true
    }

    private fun drawNegmStar(canvas: Canvas, cx: Float, cy: Float, outerR: Float) {
        val innerR = outerR * 0.42f
        val path = Path()
        val points = 8
        for (i in 0 until points * 2) {
            val angle = Math.toRadians((i * 180.0 / points) - 90.0)
            val r = if (i % 2 == 0) outerR else innerR
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()

        val crimsonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(217, 30, 42)
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = (outerR * 0.14f).coerceAtLeast(1.5f)
        }
        canvas.drawPath(path, crimsonPaint)
        canvas.drawPath(path, strokePaint)
    }

    private fun decodeSampledBitmap(bytes: ByteArray, maxDimension: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
        var sampleSize = 1
        while (boundsOpts.outWidth / sampleSize > maxDimension || boundsOpts.outHeight / sampleSize > maxDimension) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
    }
}
