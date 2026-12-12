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
    FACEBOOK_SQUARE(1080, 1080, "بوستر 1:1", "Feed 1:1"),
    REELS_VERTICAL(1080, 1920, "ريلز / تيك توك 9:16", "Reels / TikTok 9:16"),
    BROADCAST_WIDE(1280, 720, "بث عريض 16:9", "Broadcast 16:9")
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
                PosterStylePreset.BROADCAST_CLASSIC -> Color.rgb(74, 144, 217)
                PosterStylePreset.BREAKING_CRIMSON -> Color.rgb(200, 16, 46)
                PosterStylePreset.ROYAL_GOLD -> Color.rgb(198, 147, 58)
            }
            val secondaryAccent = when (stylePreset) {
                PosterStylePreset.BROADCAST_CLASSIC -> Color.rgb(200, 16, 46)
                PosterStylePreset.BREAKING_CRIMSON -> Color.rgb(198, 147, 58)
                PosterStylePreset.ROYAL_GOLD -> Color.rgb(200, 16, 46)
            }
            val studioBgHex = when (stylePreset) {
                PosterStylePreset.BROADCAST_CLASSIC -> Color.rgb(10, 12, 16)
                PosterStylePreset.BREAKING_CRIMSON -> Color.rgb(18, 9, 12)
                PosterStylePreset.ROYAL_GOLD -> Color.rgb(12, 14, 18)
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

            val s = posterW / 1080f
            val crimson = Color.rgb(200, 16, 46)
            val brass = Color.rgb(198, 147, 58)

            // 3. Clean Broadcast Network Top Editorial Rules (zero distracting curves across subjects)
            canvas.drawRect(0f, 0f, posterW.toFloat(), 11f * s, Paint().apply { color = crimson })
            canvas.drawRect(0f, 11f * s, posterW.toFloat(), 14f * s, Paint().apply { color = brass })
            canvas.drawRect(
                18f * s,
                18f * s,
                posterW - 18f * s,
                posterH - 18f * s,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.6f * s
                    color = Color.argb(90, 255, 255, 255)
                }
            )

            val cairoTypeface = try {
                ResourcesCompat.getFont(context, R.font.cairo) ?: Typeface.DEFAULT_BOLD
            } catch (_: Exception) {
                Typeface.DEFAULT_BOLD
            }
            val boldTypeface = Typeface.create(cairoTypeface, Typeface.BOLD)

            // 4. Top-Left Official NEGM NEWS Network Bug
            val pad = 44f * s
            val logoSize = (if (isReels) 90f else 78f) * s
            val logoLeft = pad
            val logoTop = (if (isReels) 64f else 36f) * s
            drawOfficialLogoBadge(canvas, context, logoLeft, logoTop, logoSize)

            val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = (if (isReels) 38f else 33f) * s
                typeface = boldTypeface
            }
            val subBrandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = brass
                textSize = 21f * s
                typeface = boldTypeface
            }
            canvas.drawText("NEGM NEWS", logoLeft + logoSize + 16f * s, logoTop + 34f * s, brandPaint)
            val handleTag = when (targetPlatform) {
                PublishPlatform.TIKTOK -> "شبكة نجم نيوز • @N3gmNews • TikTok"
                PublishPlatform.FACEBOOK -> "شبكة ومكتبة نجم نيوز • @N3gmNews"
            }
            canvas.drawText(handleTag, logoLeft + logoSize + 16f * s, logoTop + 66f * s, subBrandPaint)

            // 5. Top-Right Sharp Breaking / Category Network Plate
            val badgeLabel = when {
                isReels && article.breaking -> if (language == AppLanguage.EN) "ON AIR • BREAKING" else "بث مباشر • عاجل"
                isReels -> article.categoryName.ifBlank { if (language == AppLanguage.EN) "BROADCAST REEL" else "نشرة فيديو" }
                article.breaking -> if (language == AppLanguage.EN) "BREAKING NEWS" else "خبر عاجل"
                else -> article.categoryName.ifBlank { if (language == AppLanguage.EN) "SPECIAL REPORT" else "تقرير خاص" }
            }
            val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 24f * s
                typeface = boldTypeface
            }
            val pillTextW = pillTextPaint.measureText(badgeLabel)
            val pillW = (pillTextW + 46f * s).coerceAtMost(400f * s)
            val pillTop = logoTop + 6f * s
            val pillRect = RectF(posterW - pad - pillW, pillTop, posterW - pad, pillTop + 52f * s)
            val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (article.breaking || stylePreset == PosterStylePreset.BREAKING_CRIMSON) {
                    crimson
                } else {
                    Color.argb(232, 17, 21, 30)
                }
            }
            canvas.drawRoundRect(pillRect, 8f * s, 8f * s, pillBgPaint)
            val pillBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.8f * s
                color = brass
            }
            canvas.drawRoundRect(pillRect, 8f * s, 8f * s, pillBorderPaint)
            canvas.drawText(
                badgeLabel,
                pillRect.left + (pillRect.width() - pillTextW) / 2f,
                pillRect.top + 35f * s,
                pillTextPaint
            )

            // 6. Sharp TV Network Lower-Third Broadcast Chyron + Headline
            val headline = headlineOverride.trim().ifBlank { article.title }
            val footerHeight = (if (isReels) 136f else 88f) * s
            val cardPadH = 26f * s
            val cardPadV = 20f * s
            val textWidth = (posterW - pad * 2f - cardPadH * 2f - 20f * s).toInt().coerceAtLeast(180)
            val headlineSize = (when {
                isReels && headline.length > 120 -> 46f
                isReels -> 56f
                aspectMode == PosterAspectMode.BROADCAST_WIDE -> 38f
                headline.length > 130 -> 38f
                headline.length > 85 -> 44f
                else -> 50f
            }) * s
            val headlinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = headlineSize
                typeface = boldTypeface
                setShadowLayer(6f * s, 0f, 2f * s, Color.argb(190, 0, 0, 0))
            }
            val headlineLayout = StaticLayout.Builder
                .obtain(headline, 0, headline.length, headlinePaint, textWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(5f * s, 1.08f)
                .setMaxLines(if (isReels) 5 else 4)
                .build()

            val headlineBottom = posterH - footerHeight - 34f * s
            val headlineTop = (headlineBottom - headlineLayout.height).coerceAtLeast(posterH * 0.36f)

            val chyronRect = RectF(
                pad,
                headlineTop - cardPadV,
                posterW - pad,
                headlineBottom + cardPadV
            )
            val chyronBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(226, 14, 18, 26)
            }
            canvas.drawRoundRect(chyronRect, 12f * s, 12f * s, chyronBg)
            val chyronBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.5f * s
                color = Color.argb(110, 198, 147, 58)
            }
            canvas.drawRoundRect(chyronRect, 12f * s, 12f * s, chyronBorder)

            val accentBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = crimson
            }
            val accentRect = RectF(
                chyronRect.right - 12f * s,
                chyronRect.top + 12f * s,
                chyronRect.right - 3f * s,
                chyronRect.bottom - 12f * s
            )
            canvas.drawRect(accentRect, accentBarPaint)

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

    internal fun loadBitmapForUrlOrFallback(context: Context, imageUrl: String): Bitmap {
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
