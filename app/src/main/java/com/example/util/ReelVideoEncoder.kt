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
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaMuxer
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
import java.io.File
import java.nio.ByteBuffer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ReelVideoResult(
    val file: File,
    val uri: Uri,
    val durationMs: Long,
    val widthPx: Int,
    val heightPx: Int
)

/**
 * Generates real H.264 (.mp4) broadcast news reel videos from an article/video frame + headline
 * with smooth Ken Burns zoom motion, pulsing ON AIR masthead, broadcast lower-third chyron,
 * and sliding editorial ticker strip.
 */
object ReelVideoEncoder {
    private const val TAG = "ReelVideoEncoder"
    private const val VIDEO_FPS = 24
    private const val DURATION_SECONDS = 4
    private const val TOTAL_FRAMES = VIDEO_FPS * DURATION_SECONDS
    private const val VIDEO_BITRATE = 2_600_000

    suspend fun generateBroadcastReelMp4(
        context: Context,
        article: NewsArticle,
        headlineOverride: String = article.title,
        language: AppLanguage = AppLanguage.AR,
        aspectMode: PosterAspectMode = PosterAspectMode.REELS_VERTICAL,
        stylePreset: PosterStylePreset = PosterStylePreset.BROADCAST_CLASSIC,
        targetPlatform: PublishPlatform = PublishPlatform.FACEBOOK
    ): Result<ReelVideoResult> = withContext(Dispatchers.IO) {
        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var sourceBitmap: Bitmap? = null
        try {
            val encodeWidth = when (aspectMode) {
                PosterAspectMode.REELS_VERTICAL -> 720
                PosterAspectMode.FACEBOOK_SQUARE -> 720
                PosterAspectMode.BROADCAST_WIDE -> 1280
            }
            val encodeHeight = when (aspectMode) {
                PosterAspectMode.REELS_VERTICAL -> 1280
                PosterAspectMode.FACEBOOK_SQUARE -> 720
                PosterAspectMode.BROADCAST_WIDE -> 720
            }

            val rawUrl = article.imageUrl.ifBlank { article.originalImageUrl }
            sourceBitmap = ImageWatermarkProcessor.loadBitmapForUrlOrFallback(context, rawUrl)

            val sharedDir = File(context.cacheDir, "shared").apply { mkdirs() }
            val safeId = article.id.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(28).ifBlank { "reel" }
            val outFile = File(
                sharedDir,
                "negm_reel_${safeId}_${aspectMode.ordinal}_${stylePreset.ordinal}_${System.currentTimeMillis() % 10000}.mp4"
            )
            if (outFile.exists()) outFile.delete()

            val mime = MediaFormat.MIMETYPE_VIDEO_AVC
            val colorFormat = selectSupportedColorFormat(mime)
                ?: MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar

            val format = MediaFormat.createVideoFormat(mime, encodeWidth, encodeHeight).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, colorFormat)
                setInteger(MediaFormat.KEY_BIT_RATE, VIDEO_BITRATE)
                setInteger(MediaFormat.KEY_FRAME_RATE, VIDEO_FPS)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            codec = MediaCodec.createEncoderByType(mime)
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var trackIndex = -1
            var muxerStarted = false

            val logoBitmap = runCatching {
                BitmapFactory.decodeResource(context.resources, R.drawable.img_negm_official_logo)
            }.getOrNull()

            val yuvBuffer = ByteArray(encodeWidth * encodeHeight * 3 / 2)
            val argbPixels = IntArray(encodeWidth * encodeHeight)
            val bufferInfo = MediaCodec.BufferInfo()
            val frameDurationUs = 1_000_000L / VIDEO_FPS
            val semiPlanar = (colorFormat == MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar)

            var inputDone = false
            var outputDone = false
            var frameIdx = 0

            try {
                while (!outputDone) {
                    if (!inputDone) {
                        val inIdx = codec.dequeueInputBuffer(15_000L)
                        if (inIdx >= 0) {
                            val inBuf: ByteBuffer? = codec.getInputBuffer(inIdx)
                            if (frameIdx >= TOTAL_FRAMES) {
                                codec.queueInputBuffer(
                                    inIdx,
                                    0,
                                    0,
                                    frameIdx * frameDurationUs,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                inputDone = true
                            } else {
                                val frameBitmap = renderVideoFrameBitmap(
                                    context = context,
                                    sourceBitmap = sourceBitmap,
                                    logoBitmap = logoBitmap,
                                    article = article,
                                    headlineOverride = headlineOverride,
                                    language = language,
                                    widthPx = encodeWidth,
                                    heightPx = encodeHeight,
                                    stylePreset = stylePreset,
                                    targetPlatform = targetPlatform,
                                    frameIndex = frameIdx,
                                    totalFrames = TOTAL_FRAMES
                                )
                                frameBitmap.getPixels(
                                    argbPixels,
                                    0,
                                    encodeWidth,
                                    0,
                                    0,
                                    encodeWidth,
                                    encodeHeight
                                )
                                frameBitmap.recycle()

                                encodeArgbToYuv420(
                                    argb = argbPixels,
                                    yuv = yuvBuffer,
                                    width = encodeWidth,
                                    height = encodeHeight,
                                    semiPlanar = semiPlanar
                                )

                                inBuf?.clear()
                                val writeLen = minOf(yuvBuffer.size, inBuf?.capacity() ?: yuvBuffer.size)
                                inBuf?.put(yuvBuffer, 0, writeLen)
                                codec.queueInputBuffer(
                                    inIdx,
                                    0,
                                    writeLen,
                                    frameIdx * frameDurationUs,
                                    0
                                )
                                frameIdx++
                            }
                        }
                    }

                    val outIdx = codec.dequeueOutputBuffer(bufferInfo, 15_000L)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> Unit
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            check(!muxerStarted) { "MediaCodec output format changed twice" }
                            trackIndex = muxer.addTrack(codec.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                        outIdx >= 0 -> {
                            val encoded = codec.getOutputBuffer(outIdx)
                            if (encoded != null && bufferInfo.size > 0 &&
                                (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 &&
                                muxerStarted
                            ) {
                                encoded.position(bufferInfo.offset)
                                encoded.limit(bufferInfo.offset + bufferInfo.size)
                                muxer.writeSampleData(trackIndex, encoded, bufferInfo)
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                outputDone = true
                            }
                        }
                    }
                }
            } finally {
                logoBitmap?.recycle()
            }

            check(outFile.exists() && outFile.length() > 1024L) {
                "Generated MP4 file was empty"
            }

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            Result.success(
                ReelVideoResult(
                    file = outFile,
                    uri = uri,
                    durationMs = DURATION_SECONDS * 1000L,
                    widthPx = encodeWidth,
                    heightPx = encodeHeight
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "MP4 generation failed", e)
            Result.failure(e)
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { sourceBitmap?.recycle() }
        }
    }

    /**
     * Renders a single crisp Broadcast TV Network video frame (usable both for live MP4 encoding
     * and JVM/Robolectric visual unit testing).
     */
    fun renderVideoFrameBitmap(
        context: Context,
        sourceBitmap: Bitmap,
        logoBitmap: Bitmap? = null,
        article: NewsArticle,
        headlineOverride: String = article.title,
        language: AppLanguage = AppLanguage.AR,
        widthPx: Int = 720,
        heightPx: Int = 1280,
        stylePreset: PosterStylePreset = PosterStylePreset.BROADCAST_CLASSIC,
        targetPlatform: PublishPlatform = PublishPlatform.FACEBOOK,
        frameIndex: Int = 0,
        totalFrames: Int = TOTAL_FRAMES
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val isVertical = heightPx > widthPx
        val isWide = widthPx > heightPx

        val crimson = Color.rgb(200, 16, 46)
        val brass = Color.rgb(198, 147, 58)
        val cyanGlow = Color.rgb(56, 189, 248)
        val emeraldGlow = Color.rgb(16, 185, 129)
        val neonAmber = Color.rgb(250, 204, 21)
        val studioNavy = when (stylePreset) {
            PosterStylePreset.BREAKING_CRIMSON -> Color.rgb(18, 8, 12)
            PosterStylePreset.SPLIT_EDITORIAL -> Color.rgb(11, 16, 26)
            PosterStylePreset.MAGAZINE_COVER -> Color.rgb(15, 17, 22)
            PosterStylePreset.DARK_STUDIO_GLASS -> Color.rgb(9, 15, 28)
            PosterStylePreset.NEON_TICKER_PRO -> Color.rgb(7, 13, 24)
            PosterStylePreset.ROYAL_EMERALD -> Color.rgb(6, 20, 16)
            PosterStylePreset.MASTHEAD_3D -> Color.rgb(14, 10, 20)
            PosterStylePreset.URGENT_GOLD -> Color.rgb(22, 12, 8)
            else -> Color.rgb(10, 12, 16)
        }
        val deskSlate = Color.rgb(17, 21, 30)
        val accent = when (stylePreset) {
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

        canvas.drawColor(studioNavy)

        // 1. Slow Ken Burns cinematic zoom on background news photo
        val progress = (frameIndex.toFloat() / totalFrames.coerceAtLeast(1)).coerceIn(0f, 1f)
        val zoom = 1.0f + (0.065f * progress)
        val photoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val s = widthPx / 1080f

        when (stylePreset) {
            PosterStylePreset.SPLIT_EDITORIAL -> {
                val splitY = heightPx * (if (isVertical) 0.48f else 0.52f)
                val topPhotoRect = RectF(0f, 0f, widthPx.toFloat(), splitY)
                val baseScale = maxOf(
                    topPhotoRect.width() / sourceBitmap.width.coerceAtLeast(1),
                    topPhotoRect.height() / sourceBitmap.height.coerceAtLeast(1)
                ) * zoom
                val dw = sourceBitmap.width * baseScale
                val dh = sourceBitmap.height * baseScale
                val panShift = (progress - 0.5f) * (widthPx * 0.025f)
                val left = (topPhotoRect.width() - dw) / 2f + panShift
                val top = (topPhotoRect.height() - dh) / 2f
                canvas.save()
                canvas.clipRect(topPhotoRect)
                canvas.drawBitmap(sourceBitmap, null, RectF(left, top, left + dw, top + dh), photoPaint)
                canvas.drawRect(
                    0f, 0f, widthPx.toFloat(), 160f * s,
                    Paint().apply {
                        shader = LinearGradient(
                            0f, 0f, 0f, 160f * s,
                            Color.argb(215, 8, 12, 20), Color.TRANSPARENT, Shader.TileMode.CLAMP
                        )
                    }
                )
                canvas.restore()
                canvas.drawRect(0f, splitY, widthPx.toFloat(), heightPx.toFloat(), Paint().apply { color = Color.rgb(12, 17, 28) })
                canvas.drawRect(0f, splitY - 4f * s, widthPx.toFloat(), splitY + 3f * s, Paint().apply { color = brass })
                canvas.drawRect(0f, splitY + 3f * s, widthPx * 0.36f, splitY + 8f * s, Paint().apply { color = crimson })
            }

            PosterStylePreset.MAGAZINE_COVER -> {
                val outerPad = 34f * s
                val frameRect = RectF(outerPad, 120f * s, widthPx - outerPad, heightPx - 140f * s)
                val baseScale = maxOf(
                    frameRect.width() / sourceBitmap.width.coerceAtLeast(1),
                    frameRect.height() / sourceBitmap.height.coerceAtLeast(1)
                ) * zoom
                val dw = sourceBitmap.width * baseScale
                val dh = sourceBitmap.height * baseScale
                val panShift = (progress - 0.5f) * (widthPx * 0.02f)
                val left = frameRect.left + (frameRect.width() - dw) / 2f + panShift
                val top = frameRect.top + (frameRect.height() - dh) / 2f
                canvas.save()
                canvas.clipRect(frameRect)
                canvas.drawBitmap(sourceBitmap, null, RectF(left, top, left + dw, top + dh), photoPaint)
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
                        strokeWidth = 3.5f * s
                        color = Color.argb(235, 248, 250, 252)
                    }
                )
            }

            else -> {
                val baseScale = maxOf(
                    widthPx.toFloat() / sourceBitmap.width.coerceAtLeast(1),
                    heightPx.toFloat() / sourceBitmap.height.coerceAtLeast(1)
                ) * zoom
                val dw = sourceBitmap.width * baseScale
                val dh = sourceBitmap.height * baseScale
                val panShift = (progress - 0.5f) * (widthPx * 0.025f)
                val left = (widthPx - dw) / 2f + panShift
                val top = (heightPx - dh) / 2f
                canvas.drawBitmap(sourceBitmap, null, RectF(left, top, left + dw, top + dh), photoPaint)

                val topScrimH = heightPx * 0.24f
                canvas.drawRect(
                    0f,
                    0f,
                    widthPx.toFloat(),
                    topScrimH,
                    Paint().apply {
                        shader = LinearGradient(
                            0f, 0f, 0f, topScrimH,
                            Color.argb(232, Color.red(studioNavy), Color.green(studioNavy), Color.blue(studioNavy)),
                            Color.TRANSPARENT,
                            Shader.TileMode.CLAMP
                        )
                    }
                )

                val botScrimTop = heightPx * if (isVertical) 0.42f else 0.35f
                canvas.drawRect(
                    0f,
                    botScrimTop,
                    widthPx.toFloat(),
                    heightPx.toFloat(),
                    Paint().apply {
                        shader = LinearGradient(
                            0f, botScrimTop, 0f, heightPx.toFloat(),
                            intArrayOf(
                                Color.TRANSPARENT,
                                Color.argb(220, Color.red(studioNavy), Color.green(studioNavy), Color.blue(studioNavy)),
                                Color.argb(252, Color.red(studioNavy), Color.green(studioNavy), Color.blue(studioNavy))
                            ),
                            floatArrayOf(0f, 0.38f, 1f),
                            Shader.TileMode.CLAMP
                        )
                    }
                )
            }
        }

        // 3. Top Broadcast Network Hairline Rules per Style
        when (stylePreset) {
            PosterStylePreset.BREAKING_CRIMSON -> {
                canvas.drawRect(0f, 0f, widthPx.toFloat(), (18f * s).coerceAtLeast(8f), Paint().apply { color = crimson })
                canvas.drawRect(
                    12f * s, 12f * s, widthPx - 12f * s, heightPx - 12f * s,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = (4f * s).coerceAtLeast(2f)
                        color = crimson
                    }
                )
            }
            PosterStylePreset.ROYAL_GOLD -> {
                val cPad = 18f * s
                val cLen = 50f * s
                val cornerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(250, 204, 21)
                    strokeWidth = (6f * s).coerceAtLeast(3f)
                    style = Paint.Style.STROKE
                }
                canvas.drawRect(
                    cPad, cPad, widthPx - cPad, heightPx - cPad,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = (2f * s).coerceAtLeast(1f)
                        color = brass
                    }
                )
                canvas.drawLine(cPad, cPad, cPad + cLen, cPad, cornerPaint)
                canvas.drawLine(cPad, cPad, cPad, cPad + cLen, cornerPaint)
                canvas.drawLine(widthPx - cPad - cLen, cPad, widthPx - cPad, cPad, cornerPaint)
                canvas.drawLine(widthPx - cPad, cPad, widthPx - cPad, cPad + cLen, cornerPaint)
            }
            PosterStylePreset.DARK_STUDIO_GLASS -> {
                canvas.drawRect(
                    0f, 0f, (10f * s).coerceAtLeast(5f), heightPx.toFloat(),
                    Paint().apply {
                        shader = LinearGradient(0f, 0f, 0f, heightPx.toFloat(), cyanGlow, brass, Shader.TileMode.CLAMP)
                    }
                )
            }
            else -> {
                canvas.drawRect(0f, 0f, widthPx.toFloat(), (10f * s).coerceAtLeast(5f), Paint().apply { color = crimson })
                canvas.drawRect(0f, (10f * s).coerceAtLeast(5f), widthPx.toFloat(), (13f * s).coerceAtLeast(7f), Paint().apply { color = brass })
            }
        }

        val amiriOrCairo = try {
            ResourcesCompat.getFont(context, R.font.cairo) ?: Typeface.DEFAULT_BOLD
        } catch (_: Exception) {
            Typeface.DEFAULT_BOLD
        }
        val amiriFont = try {
            ResourcesCompat.getFont(context, R.font.amiri) ?: amiriOrCairo
        } catch (_: Exception) {
            amiriOrCairo
        }
        val boldTypeface = Typeface.create(amiriOrCairo, Typeface.BOLD)
        val serifBoldTypeface = Typeface.create(amiriFont, Typeface.BOLD)

        // 4. Top-Left Network Bug + Blinking ON AIR Lamp
        val pad = 44f * s
        val bugSize = (if (isVertical) 82f else 74f) * s
        val bugTop = 34f * s
        val resolvedLogo = logoBitmap ?: runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_negm_official_logo)
        }.getOrNull()
        if (resolvedLogo != null) {
            val rect = RectF(pad, bugTop, pad + bugSize, bugTop + bugSize)
            canvas.save()
            val clipPath = Path().apply {
                addRoundRect(rect, 12f * s, 12f * s, Path.Direction.CW)
            }
            canvas.clipPath(clipPath)
            canvas.drawBitmap(resolvedLogo, null, rect, photoPaint)
            canvas.restore()
            canvas.drawRoundRect(
                rect,
                12f * s,
                12f * s,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 2f * s
                    color = brass
                }
            )
            if (logoBitmap == null) resolvedLogo.recycle()
        }

        val brandX = pad + bugSize + (16f * s)
        canvas.drawText(
            "NEGM NEWS",
            brandX,
            bugTop + 34f * s,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 34f * s
                typeface = boldTypeface
            }
        )
        canvas.drawText(
            if (language == AppLanguage.EN) "BROADCAST NETWORK & ARCHIVE" else "شبكة ومكتبة نجم نيوز الإخبارية",
            brandX,
            bugTop + 66f * s,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = brass
                textSize = 21f * s
                typeface = boldTypeface
            }
        )

        // Top-Right Blinking ON AIR / Category Tag
        val blinkOn = ((frameIndex / 10) % 2) == 0
        val pillLabel = if (article.breaking) {
            if (language == AppLanguage.EN) "ON AIR • BREAKING" else "بث مباشر • عاجل"
        } else {
            article.categoryName.ifBlank { if (language == AppLanguage.EN) "NEWS DESK" else "نشرة الأخبار" }
        }
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 23f * s
            typeface = boldTypeface
        }
        val pillW = (pillPaint.measureText(pillLabel) + 64f * s).coerceAtMost(widthPx * 0.42f)
        val pillH = 48f * s
        val pillRect = RectF(widthPx - pad - pillW, bugTop + 10f * s, widthPx - pad, bugTop + 10f * s + pillH)
        canvas.drawRoundRect(
            pillRect,
            8f * s,
            8f * s,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (article.breaking) crimson else Color.argb(230, 17, 21, 30)
            }
        )
        canvas.drawRoundRect(
            pillRect,
            8f * s,
            8f * s,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.6f * s
                color = if (article.breaking) Color.argb(140, 255, 255, 255) else accent
            }
        )
        canvas.drawCircle(
            pillRect.left + 20f * s,
            pillRect.centerY(),
            6f * s,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (blinkOn) Color.WHITE else Color.argb(90, 255, 255, 255)
            }
        )
        canvas.drawText(
            pillLabel,
            pillRect.left + 36f * s,
            pillRect.centerY() + 8f * s,
            pillPaint
        )

        // 5. Lower-Third Broadcast Chyron Box
        val tickerBarH = 56f * s
        val footerBarH = 58f * s
        val chyronBottom = heightPx - tickerBarH - footerBarH - (18f * s)

        val headline = headlineOverride.trim().ifBlank { article.title }
        val cardPadH = 28f * s
        val cardPadV = 20f * s
        val textMaxW = (widthPx - pad * 2f - cardPadH * 2f - 18f * s).toInt().coerceAtLeast(160)
        val headSize = (when {
            isVertical && headline.length > 105 -> 44f
            isVertical -> 52f
            isWide -> 36f
            headline.length > 110 -> 38f
            else -> 46f
        }) * s

        val useSerif = stylePreset == PosterStylePreset.ROYAL_GOLD || stylePreset == PosterStylePreset.MAGAZINE_COVER
        val headPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (stylePreset == PosterStylePreset.ROYAL_GOLD) Color.rgb(254, 249, 224) else Color.WHITE
            textSize = headSize
            typeface = if (useSerif) serifBoldTypeface else boldTypeface
            setShadowLayer(6f * s, 0f, 2f * s, Color.argb(180, 0, 0, 0))
        }
        val headLayout = StaticLayout.Builder
            .obtain(headline, 0, headline.length, headPaint, textMaxW)
            .setAlignment(if (useSerif) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(4f * s, 1.08f)
            .setMaxLines(if (isVertical) 5 else 4)
            .build()

        val headlineTop = (chyronBottom - cardPadV - headLayout.height)
            .coerceAtLeast(if (stylePreset == PosterStylePreset.SPLIT_EDITORIAL) heightPx * 0.54f else heightPx * 0.36f)
        val chyronRect = RectF(
            pad,
            headlineTop - cardPadV,
            widthPx - pad,
            chyronBottom
        )
        when (stylePreset) {
            PosterStylePreset.MAGAZINE_COVER -> {
                canvas.drawLine(
                    pad + 16f * s, chyronRect.top, widthPx - pad - 16f * s, chyronRect.top,
                    Paint().apply { color = brass; strokeWidth = 3f * s }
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
                        strokeWidth = 1.8f * s
                        color = Color.argb(135, 56, 189, 248)
                    }
                )
                canvas.drawRect(
                    chyronRect.left + 8f * s, chyronRect.top + 14f * s,
                    chyronRect.left + 15f * s, chyronRect.bottom - 14f * s,
                    Paint().apply { color = cyanGlow }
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
                        strokeWidth = 2.2f * s
                        color = crimson
                    }
                )
            }
            else -> {
                canvas.drawRoundRect(
                    chyronRect,
                    12f * s,
                    12f * s,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(226, Color.red(deskSlate), Color.green(deskSlate), Color.blue(deskSlate))
                    }
                )
                canvas.drawRoundRect(
                    chyronRect,
                    12f * s,
                    12f * s,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 1.6f * s
                        color = Color.argb(95, 198, 147, 58)
                    }
                )
                canvas.drawRect(
                    chyronRect.right - 10f * s,
                    chyronRect.top + 12f * s,
                    chyronRect.right - 2f * s,
                    chyronRect.bottom - 12f * s,
                    Paint().apply { color = crimson }
                )
            }
        }

        canvas.save()
        canvas.translate(chyronRect.left + cardPadH, headlineTop)
        headLayout.draw(canvas)
        canvas.restore()

        // 6. Metadata Byline Strip
        val metaTop = chyronBottom + (8f * s)
        val byline = "${article.sourceName.ifBlank { "NEGM NEWS" }} • $VERIFIED_JOURNALIST_NAME ✓"
        val channelRight = if (targetPlatform == PublishPlatform.TIKTOK) "@N3gmNews • TikTok" else "fb.com/N3gmNews"
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(218, 224, 236)
            textSize = 22f * s
            typeface = boldTypeface
        }
        val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = brass
            textSize = 22f * s
            typeface = boldTypeface
        }
        canvas.drawText(byline, pad, metaTop + 34f * s, metaPaint)
        canvas.drawText(
            channelRight,
            widthPx - pad - rightPaint.measureText(channelRight),
            metaTop + 34f * s,
            rightPaint
        )

        // 7. Bottom Animated Broadcast Ticker Band
        val tickerTop = heightPx - tickerBarH
        canvas.drawRect(0f, tickerTop, widthPx.toFloat(), heightPx.toFloat(), Paint().apply { color = Color.rgb(14, 18, 26) })
        canvas.drawRect(0f, tickerTop, widthPx.toFloat(), tickerTop + (2.5f * s), Paint().apply { color = crimson })

        val timeClock = SimpleDateFormat("HH:mm", Locale.ENGLISH).format(Date())
        val clockW = 128f * s
        canvas.drawRect(0f, tickerTop + (2.5f * s), clockW, heightPx.toFloat(), Paint().apply { color = crimson })
        val clockPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 23f * s
            typeface = boldTypeface
        }
        val cw = clockPaint.measureText(timeClock)
        canvas.drawText(timeClock, (clockW - cw) / 2f, tickerTop + tickerBarH * 0.68f, clockPaint)

        // Animated scrolling newsroom wire credit
        val tickerStr = if (language == AppLanguage.EN) {
            "NEGM NEWS LIVE WIRE  •  $headline  •  negmnews.duckdns.org  •  @N3gmNews"
        } else {
            "نشرة نجم نيوز المباشرة  •  $headline  •  negmnews.duckdns.org  •  @N3gmNews"
        }
        val tickerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(235, 240, 248)
            textSize = 21f * s
            typeface = boldTypeface
        }
        canvas.save()
        canvas.clipRect(clockW + 8f * s, tickerTop, widthPx.toFloat(), heightPx.toFloat())
        val offsetX = widthPx - ((frameIndex.toFloat() / totalFrames.coerceAtLeast(1)) * widthPx * 1.15f)
        canvas.drawText(tickerStr, offsetX, tickerTop + tickerBarH * 0.67f, tickerPaint)
        canvas.restore()

        return bitmap
    }

    private fun selectSupportedColorFormat(mimeType: String): Int? {
        val list = runCatching { MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos }.getOrNull()
            ?: return null
        for (info in list) {
            if (!info.isEncoder) continue
            if (info.supportedTypes.none { it.equals(mimeType, ignoreCase = true) }) continue
            val caps = runCatching { info.getCapabilitiesForType(mimeType) }.getOrNull() ?: continue
            val formats = caps.colorFormats
            if (formats.contains(MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar)) {
                return MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar
            }
            if (formats.contains(MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar)) {
                return MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar
            }
        }
        return null
    }

    private fun encodeArgbToYuv420(
        argb: IntArray,
        yuv: ByteArray,
        width: Int,
        height: Int,
        semiPlanar: Boolean
    ) {
        val frameSize = width * height
        val chromaPlaneSize = frameSize / 4
        var yIndex = 0
        var uvIndex = frameSize
        var uIndex = frameSize
        var vIndex = frameSize + chromaPlaneSize

        for (j in 0 until height) {
            for (i in 0 until width) {
                val c = argb[j * width + i]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF

                val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                yuv[yIndex++] = y.coerceIn(0, 255).toByte()

                if ((j and 1) == 0 && (i and 1) == 0) {
                    val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    if (semiPlanar) {
                        if (uvIndex + 1 < yuv.size) {
                            yuv[uvIndex++] = u.coerceIn(0, 255).toByte()
                            yuv[uvIndex++] = v.coerceIn(0, 255).toByte()
                        }
                    } else {
                        if (uIndex < frameSize + chromaPlaneSize) {
                            yuv[uIndex++] = u.coerceIn(0, 255).toByte()
                        }
                        if (vIndex < yuv.size) {
                            yuv[vIndex++] = v.coerceIn(0, 255).toByte()
                        }
                    }
                }
            }
        }
    }
}
