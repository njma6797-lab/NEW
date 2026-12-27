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
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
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
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.sin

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
    private const val DURATION_SECONDS = 6
    private const val MAX_DURATION_SECONDS = 18
    private const val TOTAL_FRAMES = VIDEO_FPS * DURATION_SECONDS
    private const val VIDEO_BITRATE = 2_800_000
    private const val AUDIO_BITRATE = 96_000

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
        var audioCodec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var sourceBitmap: Bitmap? = null
        var narrationFile: File? = null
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

            // Synthesize real spoken news narration (headline + lead summary) to WAV via device TTS
            val narrationText = buildString {
                append(headlineOverride.trim().ifBlank { article.title.trim() })
                val lead = article.summary.trim().take(240)
                if (lead.isNotBlank() && !headlineOverride.startsWith(lead.take(24))) {
                    append(". ")
                    append(lead)
                }
            }.take(380)
            val tempWav = File(sharedDir, "negm_tts_${safeId}_${System.currentTimeMillis() % 10000}.wav")
            val wavInfo = synthesizeNarrationWav(context, narrationText, language, tempWav)
            if (wavInfo != null) {
                narrationFile = tempWav
            } else {
                tempWav.delete()
            }

            val targetDurationSec = if (wavInfo != null) {
                (wavInfo.durationMs / 1000.0 + 0.6).toInt().coerceIn(DURATION_SECONDS, MAX_DURATION_SECONDS)
            } else {
                DURATION_SECONDS
            }
            val totalFrames = VIDEO_FPS * targetDurationSec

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

            // Prepare optional AAC audio encoder when real TTS narration was synthesized
            val useAudio = wavInfo != null && narrationFile != null && narrationFile.exists()
            var audioFormatReady: MediaFormat? = null
            if (useAudio) {
                runCatching {
                    val aFmt = MediaFormat.createAudioFormat(
                        MediaFormat.MIMETYPE_AUDIO_AAC,
                        wavInfo!!.sampleRate,
                        wavInfo.channels
                    ).apply {
                        setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                        setInteger(MediaFormat.KEY_BIT_RATE, AUDIO_BITRATE)
                        setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
                    }
                    audioCodec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply {
                        configure(aFmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                        start()
                    }
                }.onFailure {
                    Log.w(TAG, "AAC encoder unavailable, falling back to video-only: ${it.message}")
                    runCatching { audioCodec?.release() }
                    audioCodec = null
                }
            }

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var videoTrackIndex = -1
            var audioTrackIndex = -1
            var videoFormatReady: MediaFormat? = null
            var muxerStarted = false
            val needsAudioTrack = (audioCodec != null)

            fun tryStartMuxer() {
                if (muxerStarted) return
                if (videoFormatReady != null && (!needsAudioTrack || audioFormatReady != null)) {
                    videoTrackIndex = muxer.addTrack(videoFormatReady!!)
                    if (needsAudioTrack && audioFormatReady != null) {
                        audioTrackIndex = muxer.addTrack(audioFormatReady!!)
                    }
                    muxer.start()
                    muxerStarted = true
                }
            }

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

            val pendingVideoSamples = mutableListOf<Pair<ByteArray, MediaCodec.BufferInfo>>()

            try {
                while (!outputDone) {
                    if (!inputDone) {
                        val inIdx = codec.dequeueInputBuffer(15_000L)
                        if (inIdx >= 0) {
                            val inBuf: ByteBuffer? = codec.getInputBuffer(inIdx)
                            if (frameIdx >= totalFrames) {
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
                                    totalFrames = totalFrames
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
                            videoFormatReady = codec.outputFormat
                            tryStartMuxer()
                        }
                        outIdx >= 0 -> {
                            val encoded = codec.getOutputBuffer(outIdx)
                            if (encoded != null && bufferInfo.size > 0 &&
                                (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                            ) {
                                encoded.position(bufferInfo.offset)
                                encoded.limit(bufferInfo.offset + bufferInfo.size)
                                if (muxerStarted) {
                                    muxer.writeSampleData(videoTrackIndex, encoded, bufferInfo)
                                } else {
                                    val copy = ByteArray(bufferInfo.size)
                                    encoded.get(copy)
                                    val infoCopy = MediaCodec.BufferInfo().apply {
                                        set(0, copy.size, bufferInfo.presentationTimeUs, bufferInfo.flags)
                                    }
                                    pendingVideoSamples.add(copy to infoCopy)
                                }
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                outputDone = true
                            }
                        }
                    }
                }

                // Encode and mux real TTS voiceover PCM -> AAC if available
                if (audioCodec != null && wavInfo != null && narrationFile != null) {
                    val aInfo = MediaCodec.BufferInfo()
                    val raf = RandomAccessFile(narrationFile, "r")
                    try {
                        raf.seek(wavInfo.dataOffset.toLong())
                        val bytesPerSample = wavInfo.channels * 2
                        val maxChunk = 4096
                        val readBuf = ByteArray(maxChunk)
                        var bytesConsumed = 0L
                        var audioInputDone = false
                        var audioOutputDone = false

                        while (!audioOutputDone) {
                            if (!audioInputDone) {
                                val aIn = audioCodec!!.dequeueInputBuffer(10_000L)
                                if (aIn >= 0) {
                                    val inBuf = audioCodec!!.getInputBuffer(aIn)
                                    val toRead = minOf(maxChunk, inBuf?.capacity() ?: maxChunk)
                                    val read = raf.read(readBuf, 0, toRead)
                                    if (read <= 0) {
                                        val ptsUs = (bytesConsumed / bytesPerSample.coerceAtLeast(1)) * 1_000_000L / wavInfo.sampleRate.coerceAtLeast(1)
                                        audioCodec!!.queueInputBuffer(aIn, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                        audioInputDone = true
                                    } else {
                                        val ptsUs = (bytesConsumed / bytesPerSample.coerceAtLeast(1)) * 1_000_000L / wavInfo.sampleRate.coerceAtLeast(1)
                                        inBuf?.clear()
                                        inBuf?.put(readBuf, 0, read)
                                        audioCodec!!.queueInputBuffer(aIn, 0, read, ptsUs, 0)
                                        bytesConsumed += read
                                    }
                                }
                            }
                            val aOut = audioCodec!!.dequeueOutputBuffer(aInfo, 10_000L)
                            when {
                                aOut == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                                    audioFormatReady = audioCodec!!.outputFormat
                                    tryStartMuxer()
                                    if (muxerStarted && pendingVideoSamples.isNotEmpty()) {
                                        pendingVideoSamples.forEach { (data, info) ->
                                            muxer.writeSampleData(videoTrackIndex, ByteBuffer.wrap(data), info)
                                        }
                                        pendingVideoSamples.clear()
                                    }
                                }
                                aOut >= 0 -> {
                                    val encoded = audioCodec!!.getOutputBuffer(aOut)
                                    if (encoded != null && aInfo.size > 0 &&
                                        (aInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 &&
                                        muxerStarted && audioTrackIndex >= 0
                                    ) {
                                        encoded.position(aInfo.offset)
                                        encoded.limit(aInfo.offset + aInfo.size)
                                        muxer.writeSampleData(audioTrackIndex, encoded, aInfo)
                                    }
                                    audioCodec!!.releaseOutputBuffer(aOut, false)
                                    if ((aInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                        audioOutputDone = true
                                    }
                                }
                            }
                        }
                    } finally {
                        raf.close()
                    }
                } else if (!muxerStarted && videoFormatReady != null) {
                    videoTrackIndex = muxer.addTrack(videoFormatReady!!)
                    muxer.start()
                    muxerStarted = true
                    pendingVideoSamples.forEach { (data, info) ->
                        muxer.writeSampleData(videoTrackIndex, ByteBuffer.wrap(data), info)
                    }
                    pendingVideoSamples.clear()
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
                    durationMs = targetDurationSec * 1000L,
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
            runCatching { audioCodec?.stop() }
            runCatching { audioCodec?.release() }
            runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { sourceBitmap?.recycle() }
            runCatching { narrationFile?.delete() }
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

        // 7. Clean Institutional Broadcast Footer + Live Audio Waveform Indicator (no ugly sliding ticker)
        val tickerTop = heightPx - tickerBarH
        canvas.drawRect(0f, tickerTop, widthPx.toFloat(), heightPx.toFloat(), Paint().apply { color = Color.rgb(8, 12, 22) })
        canvas.drawRect(0f, tickerTop, widthPx.toFloat(), tickerTop + (3f * s), Paint().apply { color = crimson })

        val timeClock = SimpleDateFormat("HH:mm", Locale.ENGLISH).format(Date())
        val clockW = 132f * s
        canvas.drawRect(0f, tickerTop + (3f * s), clockW, heightPx.toFloat(), Paint().apply { color = crimson })
        val clockPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 23f * s
            typeface = boldTypeface
        }
        val cw = clockPaint.measureText(timeClock)
        canvas.drawText(timeClock, (clockW - cw) / 2f, tickerTop + tickerBarH * 0.68f, clockPaint)

        // Subtle live voice equalizer bars next to clock badge
        val eqStartX = clockW + 22f * s
        val eqCenterY = tickerTop + tickerBarH * 0.54f
        val phase = frameIndex.toFloat() * 0.45f
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cyanGlow }
        for (b in 0 until 7) {
            val hFactor = (0.35f + 0.65f * abs(sin(phase + b * 0.72f)))
            val bh = (10f + 22f * hFactor) * s
            val bx = eqStartX + (b * 10f * s)
            canvas.drawRoundRect(
                RectF(bx, eqCenterY - bh / 2f, bx + 5.5f * s, eqCenterY + bh / 2f),
                3f * s, 3f * s,
                barPaint
            )
        }

        // Crisp static broadcast brand credit (clean & readable on every frame)
        val creditStr = if (language == AppLanguage.EN) {
            "NEGM NEWS REPORT  •  negmnews.web.app"
        } else {
            "تقرير نجم نيوز الموثّق  •  negmnews.web.app"
        }
        val creditPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(235, 240, 248)
            textSize = 21f * s
            typeface = boldTypeface
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(creditStr, widthPx - pad, tickerTop + tickerBarH * 0.67f, creditPaint)

        // Clean Broadcast Play Emblem in upper-mid open frame
        val emblemR = (if (isVertical) 44f else 36f) * s
        val emblemCx = widthPx / 2f
        val emblemCy = (chyronRect.top - emblemR * 1.4f).coerceAtLeast(bugTop + bugSize + emblemR + 24f * s)
        if (chyronRect.top > bugTop + bugSize + emblemR * 2.2f) {
            canvas.drawCircle(emblemCx, emblemCy, emblemR + 8f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(65, 255, 23, 68) })
            canvas.drawCircle(emblemCx, emblemCy, emblemR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(185, 14, 18, 28) })
            canvas.drawCircle(emblemCx, emblemCy, emblemR, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f * s
                color = if (article.breaking) crimson else cyanGlow
            })
            val pTri = Path().apply {
                moveTo(emblemCx - emblemR * 0.22f, emblemCy - emblemR * 0.34f)
                lineTo(emblemCx - emblemR * 0.22f, emblemCy + emblemR * 0.34f)
                lineTo(emblemCx + emblemR * 0.38f, emblemCy)
                close()
            }
            canvas.drawPath(pTri, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        }

        return bitmap
    }

    private data class WavAudioInfo(
        val sampleRate: Int,
        val channels: Int,
        val dataOffset: Int,
        val dataSize: Int,
        val durationMs: Long
    )

    /** Synthesizes Arabic/English news voiceover narration to a PCM WAV file using device TextToSpeech. */
    private suspend fun synthesizeNarrationWav(
        context: Context,
        text: String,
        language: AppLanguage,
        outFile: File
    ): WavAudioInfo? {
        if (text.isBlank()) return null
        val ok = withTimeoutOrNull(12_000L) {
            suspendCancellableCoroutine<Boolean> { cont ->
                val done = AtomicBoolean(false)
                var tts: TextToSpeech? = null
                fun finish(result: Boolean) {
                    if (done.compareAndSet(false, true)) {
                        runCatching { tts?.stop() }
                        runCatching { tts?.shutdown() }
                        if (cont.isActive) cont.resume(result)
                    }
                }
                cont.invokeOnCancellation { finish(false) }
                runCatching {
                    tts = TextToSpeech(context.applicationContext) { status ->
                        if (status != TextToSpeech.SUCCESS) {
                            finish(false)
                            return@TextToSpeech
                        }
                        val targetLocale = if (language == AppLanguage.EN) Locale.US else Locale("ar", "EG")
                        val langRes = tts?.setLanguage(targetLocale)
                        if (langRes == TextToSpeech.LANG_MISSING_DATA || langRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                            if (language != AppLanguage.EN) tts?.setLanguage(Locale("ar"))
                        }
                        tts?.setSpeechRate(1.02f)
                        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) = Unit
                            override fun onDone(utteranceId: String?) = finish(outFile.exists() && outFile.length() > 2048L)
                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) = finish(false)
                            override fun onError(utteranceId: String?, errorCode: Int) = finish(false)
                        })
                        val params = Bundle()
                        val res = tts?.synthesizeToFile(text, params, outFile, "negm_reel_tts")
                        if (res != TextToSpeech.SUCCESS) finish(false)
                    }
                }.onFailure { finish(false) }
            }
        } ?: false
        if (!ok || !outFile.exists() || outFile.length() <= 44L) return null
        return parseWavHeader(outFile)
    }

    private fun parseWavHeader(file: File): WavAudioInfo? = runCatching {
        RandomAccessFile(file, "r").use { raf ->
            val header = ByteArray(44)
            if (raf.read(header) < 44) return null
            val bb = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
            val riff = String(header, 0, 4)
            val wave = String(header, 8, 4)
            if (riff != "RIFF" || wave != "WAVE") return null
            val channels = bb.getShort(22).toInt().coerceAtLeast(1)
            val sampleRate = bb.getInt(24).coerceAtLeast(8000)
            val bitsPerSample = bb.getShort(34).toInt().coerceAtLeast(8)
            var pos = 12
            while (pos + 8 <= file.length()) {
                raf.seek(pos.toLong())
                val chunkHdr = ByteArray(8)
                if (raf.read(chunkHdr) < 8) break
                val id = String(chunkHdr, 0, 4)
                val size = ByteBuffer.wrap(chunkHdr, 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
                if (id == "data" && size > 0) {
                    val bytesPerSec = sampleRate * channels * (bitsPerSample / 8)
                    val durationMs = (size.toLong() * 1000L) / bytesPerSec.coerceAtLeast(1)
                    return WavAudioInfo(sampleRate, channels, pos + 8, size, durationMs)
                }
                pos += 8 + size.coerceAtLeast(0)
            }
            null
        }
    }.getOrNull()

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
