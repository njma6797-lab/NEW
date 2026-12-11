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
        language: AppLanguage = AppLanguage.AR
    ): Result<FacebookPosterResult> = withContext(Dispatchers.IO) {
        try {
            val rawUrl = article.imageUrl.ifBlank { article.originalImageUrl }
            val sourceBitmap = loadBitmapForUrlOrFallback(context, rawUrl)

            val size = 1080
            val poster = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(poster)

            // 1. Center-crop source photo across full 1080x1080 canvas
            val scale = maxOf(
                size.toFloat() / sourceBitmap.width.coerceAtLeast(1),
                size.toFloat() / sourceBitmap.height.coerceAtLeast(1)
            )
            val scaledW = sourceBitmap.width * scale
            val scaledH = sourceBitmap.height * scale
            val left = (size - scaledW) / 2f
            val top = (size - scaledH) / 2f
            val photoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(
                sourceBitmap,
                null,
                RectF(left, top, left + scaledW, top + scaledH),
                photoPaint
            )

            // 2. Top & Bottom Editorial Scrims + Signature Curved Broadcast Arcs ("قوس إخباري")
            val topScrim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, 300f,
                    Color.argb(230, 7, 15, 32),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, size.toFloat(), 300f, topScrim)

            val bottomScrim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 340f, 0f, size.toFloat(),
                    intArrayOf(
                        Color.TRANSPARENT,
                        Color.argb(215, 7, 15, 32),
                        Color.argb(250, 7, 15, 32)
                    ),
                    floatArrayOf(0f, 0.36f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 340f, size.toFloat(), size.toFloat(), bottomScrim)

            // Dual sweeping blue & crimson curved broadcast arcs (قوس النشر) framing the poster
            drawBroadcastCurvedArcs(canvas, size.toFloat())

            // 3. Top Sapphire-Crimson Broadcast Bar
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(217, 30, 42)
            }
            val topStripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, size.toFloat(), 0f,
                    intArrayOf(Color.rgb(6, 182, 212), Color.rgb(37, 99, 235), Color.rgb(217, 30, 42)),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, size.toFloat(), 14f, topStripePaint)

            val cairoTypeface = try {
                ResourcesCompat.getFont(context, R.font.cairo) ?: Typeface.DEFAULT_BOLD
            } catch (_: Exception) {
                Typeface.DEFAULT_BOLD
            }
            val boldTypeface = Typeface.create(cairoTypeface, Typeface.BOLD)

            // 4. Top-Left Official NEGM NEWS Logo Emblem + Brand Stamp
            val pad = 44f
            val logoSize = 84f
            val logoLeft = pad
            val logoTop = 34f
            drawOfficialLogoBadge(canvas, context, logoLeft, logoTop, logoSize)

            val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 36f
                typeface = boldTypeface
            }
            val subBrandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(56, 189, 248)
                textSize = 22f
                typeface = boldTypeface
            }
            canvas.drawText("NEGM NEWS", logoLeft + logoSize + 16f, 70f, brandPaint)
            canvas.drawText("نجم نيوز • @N3gmNews", logoLeft + logoSize + 16f, 102f, subBrandPaint)

            // 5. Top-Right Breaking / Category Pill
            val badgeLabel = if (article.breaking) {
                if (language == AppLanguage.EN) "BREAKING NEWS" else "خبر عاجل"
            } else {
                article.categoryName.ifBlank { if (language == AppLanguage.EN) "EXCLUSIVE" else "تغطية خاصة" }
            }
            val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 27f
                typeface = boldTypeface
            }
            val pillTextW = pillTextPaint.measureText(badgeLabel)
            val pillW = (pillTextW + 52f).coerceAtMost(410f)
            val pillRect = RectF(size - pad - pillW, 44f, size - pad, 102f)
            val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (article.breaking) Color.rgb(217, 30, 42) else Color.argb(225, 15, 23, 42)
            }
            canvas.drawRoundRect(pillRect, 28f, 28f, pillBgPaint)
            val pillBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
                color = if (article.breaking) Color.rgb(255, 209, 102) else Color.rgb(6, 182, 212)
            }
            canvas.drawRoundRect(pillRect, 28f, 28f, pillBorderPaint)
            canvas.drawText(
                badgeLabel,
                pillRect.left + (pillRect.width() - pillTextW) / 2f,
                pillRect.top + 39f,
                pillTextPaint
            )

            // 6. Headline Block with Crimson Vertical Bar & Multi-Line StaticLayout
            val headline = headlineOverride.trim().ifBlank { article.title }
            val textWidth = (size - pad * 2f - 28f).toInt()
            val headlineSize = when {
                headline.length > 130 -> 40f
                headline.length > 85 -> 48f
                else -> 54f
            }
            val headlinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = headlineSize
                typeface = boldTypeface
                setShadowLayer(8f, 0f, 3f, Color.argb(200, 0, 0, 0))
            }
            val headlineLayout = StaticLayout.Builder
                .obtain(headline, 0, headline.length, headlinePaint, textWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(6f, 1.08f)
                .setMaxLines(4)
                .build()

            val footerHeight = 96f
            val headlineBottom = size - footerHeight - 36f
            val headlineTop = (headlineBottom - headlineLayout.height).coerceAtLeast(360f)

            // Crimson Accent Line beside headline
            val accentRect = RectF(size - pad - 10f, headlineTop + 6f, size - pad, headlineBottom - 4f)
            canvas.drawRoundRect(accentRect, 5f, 5f, barPaint)

            canvas.save()
            canvas.translate(pad, headlineTop)
            headlineLayout.draw(canvas)
            canvas.restore()

            // 7. Footer Metadata Bar
            val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(95, 255, 255, 255)
                strokeWidth = 2f
            }
            val footerTop = size - footerHeight
            canvas.drawLine(pad, footerTop, size - pad, footerTop, dividerPaint)

            val metaPaintLeft = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(214, 220, 232)
                textSize = 26f
                typeface = boldTypeface
            }
            val metaPaintRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(255, 209, 102)
                textSize = 26f
                typeface = boldTypeface
            }
            val byline = "${article.sourceName.ifBlank { "NEGM NEWS" }} • $VERIFIED_JOURNALIST_NAME ✓"
            val domainTag = "fb.com/N3gmNews"
            val domainW = metaPaintRight.measureText(domainTag)
            canvas.drawText(byline, pad, footerTop + 56f, metaPaintLeft)
            canvas.drawText(domainTag, size - pad - domainW, footerTop + 56f, metaPaintRight)

            val sharedDir = File(context.cacheDir, "shared").apply { mkdirs() }
            val safeId = article.id.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(36).ifBlank { "post" }
            val outFile = File(sharedDir, "negm_fb_${safeId}.jpg")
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

    private fun drawBroadcastCurvedArcs(canvas: Canvas, canvasSize: Float) {
        // Upper sweeping cyan-sapphire curved broadcast arc ("قوس إخباري")
        val blueArcPath = Path().apply {
            moveTo(-40f, 172f)
            quadTo(canvasSize * 0.48f, 108f, canvasSize + 40f, 198f)
        }
        val blueArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 7f
            shader = LinearGradient(
                0f, 140f, canvasSize, 180f,
                intArrayOf(
                    Color.argb(230, 6, 182, 212),
                    Color.argb(240, 37, 99, 235),
                    Color.argb(0, 37, 99, 235)
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(blueArcPath, blueArcPaint)

        // Lower sweeping crimson-gold curved broadcast arc framing the headline chyron
        val crimsonArcPath = Path().apply {
            moveTo(-40f, canvasSize * 0.56f)
            cubicTo(
                canvasSize * 0.28f, canvasSize * 0.47f,
                canvasSize * 0.72f, canvasSize * 0.59f,
                canvasSize + 40f, canvasSize * 0.50f
            )
        }
        val crimsonArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 8.5f
            shader = LinearGradient(
                0f, canvasSize * 0.5f, canvasSize, canvasSize * 0.56f,
                intArrayOf(
                    Color.argb(0, 217, 30, 42),
                    Color.argb(240, 225, 29, 46),
                    Color.argb(220, 251, 191, 36)
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(crimsonArcPath, crimsonArcPaint)

        // Bottom outer corner curved border frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 4f
            shader = LinearGradient(
                0f, 0f, canvasSize, canvasSize,
                intArrayOf(Color.rgb(6, 182, 212), Color.rgb(217, 30, 42)),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(
            RectF(16f, 22f, canvasSize - 16f, canvasSize - 16f),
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
