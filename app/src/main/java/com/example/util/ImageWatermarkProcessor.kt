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
    ROYAL_GOLD("إطار ذهبي", "Royal Gold"),
    SPLIT_EDITORIAL("البطاقة المنقسمة", "Split Editorial"),
    MAGAZINE_COVER("غلاف صحفي", "Magazine Cover"),
    DARK_STUDIO_GLASS("استوديو زجاجي", "Studio Glass"),
    NEON_TICKER_PRO("نيون مباشر", "Neon Ticker Pro"),
    ROYAL_EMERALD("زمردي موثق", "Royal Emerald"),
    MASTHEAD_3D("عنوان ثلاثي الأبعاد", "3D Masthead"),
    URGENT_GOLD("ذهبي عاجل", "Urgent Gold"),
    CYBER_NEON_PULSE("سايبر نيون", "Cyber Neon"),
    BREAKING_LASER_RED("ليزر عاجل", "Laser Breaking"),
    MIDNIGHT_GOLD_LIVE("ذهبي ليلي", "Midnight Gold")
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

            val s = posterW / 1080f
            val crimson = Color.rgb(200, 16, 46)
            val brass = Color.rgb(198, 147, 58)
            val cyanGlow = Color.rgb(56, 189, 248)

            val emeraldGlow = Color.rgb(16, 185, 129)
            val neonAmber = Color.rgb(250, 204, 21)

            val primaryAccent = when (stylePreset) {
                PosterStylePreset.BROADCAST_CLASSIC -> Color.rgb(74, 144, 217)
                PosterStylePreset.BREAKING_CRIMSON -> crimson
                PosterStylePreset.ROYAL_GOLD -> brass
                PosterStylePreset.SPLIT_EDITORIAL -> brass
                PosterStylePreset.MAGAZINE_COVER -> Color.rgb(248, 250, 252)
                PosterStylePreset.DARK_STUDIO_GLASS -> cyanGlow
                PosterStylePreset.NEON_TICKER_PRO -> Color.rgb(34, 211, 238)
                PosterStylePreset.ROYAL_EMERALD -> emeraldGlow
                PosterStylePreset.MASTHEAD_3D -> Color.rgb(244, 63, 94)
                PosterStylePreset.URGENT_GOLD -> neonAmber
                PosterStylePreset.CYBER_NEON_PULSE -> Color.rgb(0, 229, 255)
                PosterStylePreset.BREAKING_LASER_RED -> Color.rgb(255, 23, 68)
                PosterStylePreset.MIDNIGHT_GOLD_LIVE -> Color.rgb(255, 196, 0)
            }
            val studioBgHex = when (stylePreset) {
                PosterStylePreset.BROADCAST_CLASSIC -> Color.rgb(10, 12, 16)
                PosterStylePreset.BREAKING_CRIMSON -> Color.rgb(20, 8, 12)
                PosterStylePreset.ROYAL_GOLD -> Color.rgb(12, 13, 18)
                PosterStylePreset.SPLIT_EDITORIAL -> Color.rgb(11, 16, 26)
                PosterStylePreset.MAGAZINE_COVER -> Color.rgb(15, 17, 22)
                PosterStylePreset.DARK_STUDIO_GLASS -> Color.rgb(9, 15, 28)
                PosterStylePreset.NEON_TICKER_PRO -> Color.rgb(7, 13, 24)
                PosterStylePreset.ROYAL_EMERALD -> Color.rgb(6, 20, 16)
                PosterStylePreset.MASTHEAD_3D -> Color.rgb(14, 10, 20)
                PosterStylePreset.URGENT_GOLD -> Color.rgb(22, 12, 8)
                PosterStylePreset.CYBER_NEON_PULSE -> Color.rgb(5, 7, 15)
                PosterStylePreset.BREAKING_LASER_RED -> Color.rgb(18, 4, 10)
                PosterStylePreset.MIDNIGHT_GOLD_LIVE -> Color.rgb(8, 10, 18)
            }
            canvas.drawColor(studioBgHex)

            val cairoTypeface = try {
                ResourcesCompat.getFont(context, R.font.cairo) ?: Typeface.DEFAULT_BOLD
            } catch (_: Exception) {
                Typeface.DEFAULT_BOLD
            }
            val amiriTypeface = try {
                ResourcesCompat.getFont(context, R.font.amiri) ?: cairoTypeface
            } catch (_: Exception) {
                cairoTypeface
            }
            val boldTypeface = Typeface.create(cairoTypeface, Typeface.BOLD)
            val serifBoldTypeface = Typeface.create(amiriTypeface, Typeface.BOLD)
            val photoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            // 1. Structural Background & Photo Placement per Frame Style
            when (stylePreset) {
                PosterStylePreset.SPLIT_EDITORIAL -> {
                    val splitY = posterH * (if (isReels) 0.50f else 0.53f)
                    val topPhotoRect = RectF(0f, 0f, posterW.toFloat(), splitY)
                    val pScale = maxOf(
                        topPhotoRect.width() / sourceBitmap.width.coerceAtLeast(1),
                        topPhotoRect.height() / sourceBitmap.height.coerceAtLeast(1)
                    )
                    val sw = sourceBitmap.width * pScale
                    val sh = sourceBitmap.height * pScale
                    val sx = (topPhotoRect.width() - sw) / 2f
                    val sy = (topPhotoRect.height() - sh) / 2f
                    canvas.save()
                    canvas.clipRect(topPhotoRect)
                    canvas.drawBitmap(sourceBitmap, null, RectF(sx, sy, sx + sw, sy + sh), photoPaint)
                    canvas.drawRect(
                        0f, 0f, posterW.toFloat(), 170f * s,
                        Paint().apply {
                            shader = LinearGradient(
                                0f, 0f, 0f, 170f * s,
                                Color.argb(215, 8, 12, 20), Color.TRANSPARENT, Shader.TileMode.CLAMP
                            )
                        }
                    )
                    canvas.restore()
                    // Lower broadsheet deck + crisp horizon divide
                    canvas.drawRect(0f, splitY, posterW.toFloat(), posterH.toFloat(), Paint().apply { color = Color.rgb(12, 17, 28) })
                    canvas.drawRect(0f, splitY - 5f * s, posterW.toFloat(), splitY + 3f * s, Paint().apply { color = brass })
                    canvas.drawRect(0f, splitY + 3f * s, posterW * 0.34f, splitY + 9f * s, Paint().apply { color = crimson })
                }

                PosterStylePreset.MAGAZINE_COVER -> {
                    val outerPad = 38f * s
                    val frameRect = RectF(outerPad, 124f * s, posterW - outerPad, posterH - 112f * s)
                    val pScale = maxOf(
                        frameRect.width() / sourceBitmap.width.coerceAtLeast(1),
                        frameRect.height() / sourceBitmap.height.coerceAtLeast(1)
                    )
                    val sw = sourceBitmap.width * pScale
                    val sh = sourceBitmap.height * pScale
                    val sx = frameRect.left + (frameRect.width() - sw) / 2f
                    val sy = frameRect.top + (frameRect.height() - sh) / 2f
                    canvas.save()
                    canvas.clipRect(frameRect)
                    canvas.drawBitmap(sourceBitmap, null, RectF(sx, sy, sx + sw, sy + sh), photoPaint)
                    val gradStart = frameRect.top + frameRect.height() * 0.42f
                    canvas.drawRect(
                        frameRect.left, gradStart, frameRect.right, frameRect.bottom,
                        Paint().apply {
                            shader = LinearGradient(
                                0f, gradStart, 0f, frameRect.bottom,
                                intArrayOf(Color.TRANSPARENT, Color.argb(215, 10, 12, 18), Color.argb(252, 10, 12, 18)),
                                floatArrayOf(0f, 0.45f, 1f),
                                Shader.TileMode.CLAMP
                            )
                        }
                    )
                    canvas.restore()
                    canvas.drawRect(
                        frameRect,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 4f * s
                            color = Color.argb(235, 248, 250, 252)
                        }
                    )
                }

                else -> {
                    val scale = maxOf(
                        posterW.toFloat() / sourceBitmap.width.coerceAtLeast(1),
                        posterH.toFloat() / sourceBitmap.height.coerceAtLeast(1)
                    )
                    val scaledW = sourceBitmap.width * scale
                    val scaledH = sourceBitmap.height * scale
                    val left = (posterW - scaledW) / 2f
                    val top = (posterH - scaledH) / 2f
                    canvas.drawBitmap(sourceBitmap, null, RectF(left, top, left + scaledW, top + scaledH), photoPaint)

                    val topScrimH = if (isReels) 420f else 310f
                    canvas.drawRect(
                        0f, 0f, posterW.toFloat(), topScrimH,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            shader = LinearGradient(
                                0f, 0f, 0f, topScrimH,
                                Color.argb(242, Color.red(studioBgHex), Color.green(studioBgHex), Color.blue(studioBgHex)),
                                Color.TRANSPARENT,
                                Shader.TileMode.CLAMP
                            )
                        }
                    )

                    val bottomScrimStart = if (isReels) posterH * 0.40f else 320f
                    canvas.drawRect(
                        0f, bottomScrimStart, posterW.toFloat(), posterH.toFloat(),
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            shader = LinearGradient(
                                0f, bottomScrimStart, 0f, posterH.toFloat(),
                                intArrayOf(
                                    Color.TRANSPARENT,
                                    Color.argb(228, Color.red(studioBgHex), Color.green(studioBgHex), Color.blue(studioBgHex)),
                                    Color.argb(252, Color.red(studioBgHex), Color.green(studioBgHex), Color.blue(studioBgHex))
                                ),
                                floatArrayOf(0f, 0.34f, 1f),
                                Shader.TileMode.CLAMP
                            )
                        }
                    )
                }
            }

            // Subtle telemetry grid in lower broadcast half
            val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(16, 255, 255, 255)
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

            // 2. Style-Specific Frame Accents & Mastheads
            when (stylePreset) {
                PosterStylePreset.BREAKING_CRIMSON -> {
                    // Full-width urgent crimson header bar
                    val barH = 22f * s
                    canvas.drawRect(0f, 0f, posterW.toFloat(), barH, Paint().apply { color = crimson })
                    canvas.drawRect(0f, barH, posterW.toFloat(), barH + 4f * s, Paint().apply { color = brass })
                    canvas.drawRect(
                        14f * s, 14f * s, posterW - 14f * s, posterH - 14f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 4f * s
                            color = crimson
                        }
                    )
                }

                PosterStylePreset.ROYAL_GOLD -> {
                    // Double brass frame + corner L-brackets
                    canvas.drawRect(
                        20f * s, 20f * s, posterW - 20f * s, posterH - 20f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 2.4f * s
                            color = brass
                        }
                    )
                    val cornerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.rgb(250, 204, 21)
                        strokeWidth = 7f * s
                        style = Paint.Style.STROKE
                    }
                    val cPad = 20f * s
                    val cLen = 58f * s
                    // Top-left, top-right, bottom-left, bottom-right brackets
                    canvas.drawLine(cPad, cPad, cPad + cLen, cPad, cornerPaint)
                    canvas.drawLine(cPad, cPad, cPad, cPad + cLen, cornerPaint)
                    canvas.drawLine(posterW - cPad - cLen, cPad, posterW - cPad, cPad, cornerPaint)
                    canvas.drawLine(posterW - cPad, cPad, posterW - cPad, cPad + cLen, cornerPaint)
                    canvas.drawLine(cPad, posterH - cPad, cPad + cLen, posterH - cPad, cornerPaint)
                    canvas.drawLine(cPad, posterH - cPad - cLen, cPad, posterH - cPad, cornerPaint)
                    canvas.drawLine(posterW - cPad - cLen, posterH - cPad, posterW - cPad, posterH - cPad, cornerPaint)
                    canvas.drawLine(posterW - cPad, posterH - cPad - cLen, posterW - cPad, posterH - cPad, cornerPaint)
                }

                PosterStylePreset.DARK_STUDIO_GLASS -> {
                    // Left vertical telemetry spine (Cyan -> Gold)
                    canvas.drawRect(
                        0f, 0f, 12f * s, posterH.toFloat(),
                        Paint().apply {
                            shader = LinearGradient(
                                0f, 0f, 0f, posterH.toFloat(),
                                cyanGlow, brass, Shader.TileMode.CLAMP
                            )
                        }
                    )
                    canvas.drawRect(
                        22f * s, 18f * s, posterW - 18f * s, posterH - 18f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 1.6f * s
                            color = Color.argb(115, 56, 189, 248)
                        }
                    )
                }

                PosterStylePreset.MAGAZINE_COVER -> {
                    canvas.drawRect(0f, 0f, posterW.toFloat(), 10f * s, Paint().apply { color = brass })
                }

                PosterStylePreset.NEON_TICKER_PRO -> {
                    canvas.drawRect(
                        0f, 0f, posterW.toFloat(), 14f * s,
                        Paint().apply {
                            shader = LinearGradient(0f, 0f, posterW.toFloat(), 0f, cyanGlow, crimson, Shader.TileMode.CLAMP)
                        }
                    )
                    canvas.drawRect(
                        16f * s, 16f * s, posterW - 16f * s, posterH - 16f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 3f * s
                            color = cyanGlow
                        }
                    )
                }

                PosterStylePreset.ROYAL_EMERALD -> {
                    canvas.drawRect(0f, 0f, posterW.toFloat(), 14f * s, Paint().apply { color = emeraldGlow })
                    canvas.drawRect(
                        20f * s, 20f * s, posterW - 20f * s, posterH - 20f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 2.6f * s
                            color = emeraldGlow
                        }
                    )
                }

                PosterStylePreset.MASTHEAD_3D -> {
                    canvas.drawRect(0f, 0f, posterW.toFloat(), 20f * s, Paint().apply { color = crimson })
                    canvas.drawRect(0f, 20f * s, posterW.toFloat(), 26f * s, Paint().apply { color = Color.WHITE })
                    canvas.drawRect(
                        22f * s, 26f * s, posterW - 14f * s, posterH - 14f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 4f * s
                            color = Color.argb(140, 244, 63, 94)
                        }
                    )
                }

                PosterStylePreset.URGENT_GOLD -> {
                    canvas.drawRect(0f, 0f, posterW.toFloat(), 18f * s, Paint().apply { color = neonAmber })
                    canvas.drawRect(0f, 18f * s, posterW.toFloat(), 25f * s, Paint().apply { color = crimson })
                    canvas.drawRect(
                        16f * s, 16f * s, posterW - 16f * s, posterH - 16f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 3.5f * s
                            color = neonAmber
                        }
                    )
                }

                PosterStylePreset.CYBER_NEON_PULSE,
                PosterStylePreset.BREAKING_LASER_RED,
                PosterStylePreset.MIDNIGHT_GOLD_LIVE -> {
                    val secondaryGlow = when (stylePreset) {
                        PosterStylePreset.CYBER_NEON_PULSE -> Color.rgb(255, 23, 68)
                        PosterStylePreset.BREAKING_LASER_RED -> Color.rgb(255, 196, 0)
                        else -> Color.rgb(0, 229, 255)
                    }
                    // Top laser bar
                    canvas.drawRect(
                        0f, 0f, posterW.toFloat(), 16f * s,
                        Paint().apply {
                            shader = LinearGradient(
                                0f, 0f, posterW.toFloat(), 0f,
                                intArrayOf(primaryAccent, secondaryGlow, primaryAccent),
                                null, Shader.TileMode.CLAMP
                            )
                        }
                    )
                    // Outer soft neon aura frame
                    canvas.drawRoundRect(
                        RectF(14f * s, 14f * s, posterW - 14f * s, posterH - 14f * s),
                        24f * s, 24f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 10f * s
                            color = Color.argb(65, Color.red(primaryAccent), Color.green(primaryAccent), Color.blue(primaryAccent))
                        }
                    )
                    // Sharp inner neon frame
                    canvas.drawRoundRect(
                        RectF(20f * s, 20f * s, posterW - 20f * s, posterH - 20f * s),
                        20f * s, 20f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 3.5f * s
                            shader = LinearGradient(
                                0f, 0f, posterW.toFloat(), posterH.toFloat(),
                                intArrayOf(primaryAccent, secondaryGlow, primaryAccent),
                                null, Shader.TileMode.CLAMP
                            )
                        }
                    )
                    // Cyber corner brackets
                    val bLen = 58f * s
                    val bPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 6f * s
                        color = primaryAccent
                    }
                    val m = 34f * s
                    canvas.drawLine(m, m, m + bLen, m, bPaint)
                    canvas.drawLine(m, m, m, m + bLen, bPaint)
                    canvas.drawLine(posterW - m, m, posterW - m - bLen, m, bPaint)
                    canvas.drawLine(posterW - m, m, posterW - m, m + bLen, bPaint)
                    canvas.drawLine(m, posterH - m, m + bLen, posterH - m, bPaint)
                    canvas.drawLine(m, posterH - m, m, posterH - m - bLen, bPaint)
                    canvas.drawLine(posterW - m, posterH - m, posterW - m - bLen, posterH - m, bPaint)
                    canvas.drawLine(posterW - m, posterH - m, posterW - m, posterH - m - bLen, bPaint)
                }

                else -> {
                    canvas.drawRect(0f, 0f, posterW.toFloat(), 11f * s, Paint().apply { color = crimson })
                    canvas.drawRect(0f, 11f * s, posterW.toFloat(), 14f * s, Paint().apply { color = brass })
                    canvas.drawRect(
                        18f * s, 18f * s, posterW - 18f * s, posterH - 18f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 1.6f * s
                            color = Color.argb(90, 255, 255, 255)
                        }
                    )
                }
            }

            // 3. Top Network Bug & Category/Breaking Tag
            val pad = (if (stylePreset == PosterStylePreset.MAGAZINE_COVER) 46f else 44f) * s
            val logoSize = (if (isReels) 88f else 76f) * s
            val logoLeft = pad
            val logoTop = when (stylePreset) {
                PosterStylePreset.MAGAZINE_COVER -> 28f * s
                PosterStylePreset.BREAKING_CRIMSON -> (if (isReels) 68f else 44f) * s
                else -> (if (isReels) 64f else 36f) * s
            }
            drawOfficialLogoBadge(canvas, context, logoLeft, logoTop, logoSize)

            val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = (if (isReels) 36f else 32f) * s
                typeface = if (stylePreset == PosterStylePreset.MAGAZINE_COVER || stylePreset == PosterStylePreset.ROYAL_GOLD) {
                    serifBoldTypeface
                } else {
                    boldTypeface
                }
            }
            val subBrandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (stylePreset == PosterStylePreset.DARK_STUDIO_GLASS) cyanGlow else brass
                textSize = 20f * s
                typeface = boldTypeface
            }
            canvas.drawText("NEGM NEWS", logoLeft + logoSize + 16f * s, logoTop + 34f * s, brandPaint)
            val handleTag = when {
                targetPlatform == PublishPlatform.TIKTOK -> "شبكة نجم نيوز • @N3gmNews • TikTok"
                stylePreset == PosterStylePreset.MAGAZINE_COVER -> "NEGM NEWS • THE ARCHIVE REPORT"
                else -> "شبكة ومكتبة نجم نيوز • @N3gmNews"
            }
            canvas.drawText(handleTag, logoLeft + logoSize + 16f * s, logoTop + 65f * s, subBrandPaint)

            val badgeLabel = when {
                stylePreset == PosterStylePreset.BREAKING_CRIMSON ->
                    if (language == AppLanguage.EN) "URGENT • BREAKING" else "خبر عاجل • متابعة فورية"
                isReels && article.breaking ->
                    if (language == AppLanguage.EN) "ON AIR • BREAKING" else "بث مباشر • عاجل"
                isReels -> article.categoryName.ifBlank { if (language == AppLanguage.EN) "BROADCAST REEL" else "نشرة فيديو" }
                article.breaking -> if (language == AppLanguage.EN) "BREAKING NEWS" else "خبر عاجل"
                else -> article.categoryName.ifBlank { if (language == AppLanguage.EN) "SPECIAL REPORT" else "تقرير خاص" }
            }
            val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 23f * s
                typeface = boldTypeface
            }
            val pillTextW = pillTextPaint.measureText(badgeLabel)
            val pillW = (pillTextW + 46f * s).coerceAtMost(420f * s)
            val pillTop = logoTop + 6f * s
            val pillRect = RectF(posterW - pad - pillW, pillTop, posterW - pad, pillTop + 50f * s)
            val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = when {
                    article.breaking || stylePreset == PosterStylePreset.BREAKING_CRIMSON -> crimson
                    stylePreset == PosterStylePreset.DARK_STUDIO_GLASS -> Color.argb(210, 15, 32, 54)
                    else -> Color.argb(232, 17, 21, 30)
                }
            }
            canvas.drawRoundRect(pillRect, 8f * s, 8f * s, pillBgPaint)
            canvas.drawRoundRect(
                pillRect, 8f * s, 8f * s,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.8f * s
                    color = if (stylePreset == PosterStylePreset.DARK_STUDIO_GLASS) cyanGlow else brass
                }
            )
            canvas.drawText(
                badgeLabel,
                pillRect.left + (pillRect.width() - pillTextW) / 2f,
                pillRect.top + 34f * s,
                pillTextPaint
            )

            // 4. Headline & Summary Deck Geometry per Style
            val headline = headlineOverride.trim().ifBlank { article.title }
            val footerHeight = (if (isReels) 136f else 88f) * s
            val cardPadH = 28f * s
            val cardPadV = 22f * s
            val headlineTypeface = when (stylePreset) {
                PosterStylePreset.ROYAL_GOLD, PosterStylePreset.MAGAZINE_COVER -> serifBoldTypeface
                else -> boldTypeface
            }
            val headAlignment = when (stylePreset) {
                PosterStylePreset.ROYAL_GOLD, PosterStylePreset.MAGAZINE_COVER -> Layout.Alignment.ALIGN_CENTER
                else -> Layout.Alignment.ALIGN_NORMAL
            }
            val textWidth = (posterW - pad * 2f - cardPadH * 2f - 20f * s).toInt().coerceAtLeast(180)
            val headlineSize = (when {
                isReels && headline.length > 120 -> 45f
                isReels -> 54f
                aspectMode == PosterAspectMode.BROADCAST_WIDE -> 38f
                headline.length > 130 -> 37f
                headline.length > 85 -> 43f
                else -> 49f
            }) * s

            val headlinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (stylePreset == PosterStylePreset.ROYAL_GOLD) Color.rgb(254, 249, 224) else Color.WHITE
                textSize = headlineSize
                typeface = headlineTypeface
                setShadowLayer(6f * s, 0f, 2f * s, Color.argb(190, 0, 0, 0))
            }
            val headlineLayout = StaticLayout.Builder
                .obtain(headline, 0, headline.length, headlinePaint, textWidth)
                .setAlignment(headAlignment)
                .setLineSpacing(5f * s, 1.08f)
                .setMaxLines(if (isReels) 5 else 4)
                .build()

            // Optional 2-line summary excerpt for SPLIT_EDITORIAL and DARK_STUDIO_GLASS
            val summaryExcerpt = article.summary.trim().takeIf {
                it.isNotBlank() &&
                    it != headline &&
                    (stylePreset == PosterStylePreset.SPLIT_EDITORIAL || stylePreset == PosterStylePreset.DARK_STUDIO_GLASS)
            }?.take(160)
            val summaryLayout = summaryExcerpt?.let { desc ->
                val descPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(203, 213, 225)
                    textSize = (if (isReels) 27f else 24f) * s
                    typeface = boldTypeface
                }
                StaticLayout.Builder
                    .obtain(desc, 0, desc.length, descPaint, textWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(4f * s, 1.05f)
                    .setMaxLines(2)
                    .build()
            }

            val summaryBlockH = if (summaryLayout != null) summaryLayout.height + 16f * s else 0f
            val headlineBottomAnchor = when (stylePreset) {
                PosterStylePreset.MAGAZINE_COVER -> posterH - footerHeight - 54f * s
                else -> posterH - footerHeight - 30f * s
            }
            val contentTotalH = headlineLayout.height + summaryBlockH
            val headlineTop = (headlineBottomAnchor - contentTotalH).coerceAtLeast(
                if (stylePreset == PosterStylePreset.SPLIT_EDITORIAL) posterH * 0.56f else posterH * 0.36f
            )

            val chyronRect = RectF(
                pad,
                headlineTop - cardPadV,
                posterW - pad,
                headlineTop + contentTotalH + cardPadV
            )

            when (stylePreset) {
                PosterStylePreset.SPLIT_EDITORIAL -> {
                    // Clean solid dark inset card inside lower deck
                    canvas.drawRoundRect(
                        chyronRect, 14f * s, 14f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(18, 25, 40) }
                    )
                    canvas.drawRoundRect(
                        chyronRect, 14f * s, 14f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 1.6f * s
                            color = Color.argb(120, 198, 147, 58)
                        }
                    )
                }

                PosterStylePreset.MAGAZINE_COVER -> {
                    // Minimalist bottom editorial rule instead of heavy solid box
                    canvas.drawLine(
                        pad + 18f * s, chyronRect.top, posterW - pad - 18f * s, chyronRect.top,
                        Paint().apply {
                            color = brass
                            strokeWidth = 3f * s
                        }
                    )
                }

                PosterStylePreset.ROYAL_GOLD -> {
                    canvas.drawRoundRect(
                        chyronRect, 10f * s, 10f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(214, 14, 16, 22) }
                    )
                    canvas.drawRoundRect(
                        chyronRect, 10f * s, 10f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 2.2f * s
                            color = Color.rgb(212, 175, 55)
                        }
                    )
                }

                PosterStylePreset.BREAKING_CRIMSON -> {
                    canvas.drawRoundRect(
                        chyronRect, 10f * s, 10f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(236, 28, 10, 14) }
                    )
                    canvas.drawRoundRect(
                        chyronRect, 10f * s, 10f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 2.4f * s
                            color = crimson
                        }
                    )
                    canvas.drawRect(
                        chyronRect.right - 14f * s, chyronRect.top + 10f * s,
                        chyronRect.right - 3f * s, chyronRect.bottom - 10f * s,
                        Paint().apply { color = crimson }
                    )
                }

                PosterStylePreset.DARK_STUDIO_GLASS -> {
                    canvas.drawRoundRect(
                        chyronRect, 18f * s, 18f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(198, 16, 26, 44) }
                    )
                    canvas.drawRoundRect(
                        chyronRect, 18f * s, 18f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 2f * s
                            color = Color.argb(140, 56, 189, 248)
                        }
                    )
                    canvas.drawRect(
                        chyronRect.left + 8f * s, chyronRect.top + 16f * s,
                        chyronRect.left + 15f * s, chyronRect.bottom - 16f * s,
                        Paint().apply { color = cyanGlow }
                    )
                }

                PosterStylePreset.NEON_TICKER_PRO -> {
                    canvas.drawRoundRect(
                        chyronRect, 14f * s, 14f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(226, 8, 16, 30) }
                    )
                    canvas.drawRoundRect(
                        chyronRect, 14f * s, 14f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 2.6f * s
                            color = cyanGlow
                        }
                    )
                }

                PosterStylePreset.ROYAL_EMERALD -> {
                    canvas.drawRoundRect(
                        chyronRect, 12f * s, 12f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(228, 7, 24, 18) }
                    )
                    canvas.drawRoundRect(
                        chyronRect, 12f * s, 12f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 2.2f * s
                            color = emeraldGlow
                        }
                    )
                }

                PosterStylePreset.MASTHEAD_3D -> {
                    val shadowRect = RectF(chyronRect.left + 8f * s, chyronRect.top + 8f * s, chyronRect.right + 8f * s, chyronRect.bottom + 8f * s)
                    canvas.drawRoundRect(shadowRect, 10f * s, 10f * s, Paint().apply { color = crimson })
                    canvas.drawRoundRect(chyronRect, 10f * s, 10f * s, Paint().apply { color = Color.rgb(16, 18, 28) })
                }

                PosterStylePreset.URGENT_GOLD -> {
                    canvas.drawRoundRect(
                        chyronRect, 10f * s, 10f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(232, 26, 14, 10) }
                    )
                    canvas.drawRoundRect(
                        chyronRect, 10f * s, 10f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 2.6f * s
                            color = neonAmber
                        }
                    )
                }

                PosterStylePreset.CYBER_NEON_PULSE,
                PosterStylePreset.BREAKING_LASER_RED,
                PosterStylePreset.MIDNIGHT_GOLD_LIVE -> {
                    canvas.drawRoundRect(
                        chyronRect, 18f * s, 18f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(226, 6, 10, 22) }
                    )
                    canvas.drawRoundRect(
                        chyronRect, 18f * s, 18f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 5f * s
                            color = Color.argb(72, Color.red(primaryAccent), Color.green(primaryAccent), Color.blue(primaryAccent))
                        }
                    )
                    canvas.drawRoundRect(
                        chyronRect, 18f * s, 18f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 2.5f * s
                            color = primaryAccent
                        }
                    )
                    canvas.drawRoundRect(
                        RectF(chyronRect.left + 12f * s, chyronRect.top + 10f * s, chyronRect.left + 22f * s, chyronRect.bottom - 10f * s),
                        6f * s, 6f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primaryAccent }
                    )
                }

                PosterStylePreset.BROADCAST_CLASSIC -> {
                    canvas.drawRoundRect(
                        chyronRect, 12f * s, 12f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(226, 14, 18, 26) }
                    )
                    canvas.drawRoundRect(
                        chyronRect, 12f * s, 12f * s,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = 1.5f * s
                            color = Color.argb(110, 198, 147, 58)
                        }
                    )
                    canvas.drawRect(
                        chyronRect.right - 12f * s, chyronRect.top + 12f * s,
                        chyronRect.right - 3f * s, chyronRect.bottom - 12f * s,
                        Paint().apply { color = crimson }
                    )
                }
            }

            canvas.save()
            canvas.translate(chyronRect.left + cardPadH, headlineTop)
            headlineLayout.draw(canvas)
            if (summaryLayout != null) {
                canvas.translate(0f, headlineLayout.height + 14f * s)
                summaryLayout.draw(canvas)
            }
            canvas.restore()

            // 5. Footer Metadata Bar
            val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(105, 255, 255, 255)
                strokeWidth = 2f
            }
            val footerTop = posterH - footerHeight
            canvas.drawLine(pad, footerTop, posterW - pad, footerTop, dividerPaint)

            val metaPaintLeft = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(222, 228, 240)
                textSize = 24f * s
                typeface = boldTypeface
            }
            val metaPaintRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (stylePreset == PosterStylePreset.ROYAL_GOLD) Color.rgb(253, 230, 138) else primaryAccent
                textSize = 24f * s
                typeface = boldTypeface
            }
            val byline = "${article.sourceName.ifBlank { "NEGM NEWS" }} • $VERIFIED_JOURNALIST_NAME ✓"
            val domainTag = if (targetPlatform == PublishPlatform.TIKTOK) {
                "TikTok • Reels • @N3gmNews"
            } else {
                "fb.com/N3gmNews"
            }
            val domainW = metaPaintRight.measureText(domainTag)
            canvas.drawText(byline, pad, footerTop + 54f * s, metaPaintLeft)
            canvas.drawText(domainTag, posterW - pad - domainW, footerTop + 54f * s, metaPaintRight)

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
