package com.example.util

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
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Log
import androidx.core.content.FileProvider
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer

data class SplitVideoClip(
    val index: Int,
    val totalCount: Int,
    val startMs: Long,
    val endMs: Long,
    val durationMs: Long,
    val file: File,
    val uri: Uri,
    val posterFile: File? = null,
    val posterUri: Uri? = null
)

object VideoSplitterHelper {
    private const val TAG = "VideoSplitterHelper"
    const val DEFAULT_CHUNK_MS = 15_000L

    fun computeSegmentRangesMs(
        totalDurationMs: Long,
        maxChunkMs: Long = DEFAULT_CHUNK_MS
    ): List<LongRange> {
        if (totalDurationMs <= 0L || maxChunkMs <= 0L) return emptyList()
        val result = mutableListOf<LongRange>()
        var start = 0L
        while (start < totalDurationMs) {
            val end = minOf(totalDurationMs, start + maxChunkMs)
            result += start..end
            start = end
        }
        return result
    }

    suspend fun splitVideoTo15SecClips(
        context: Context,
        sourceUri: Uri,
        brandedOverlay: Boolean = false,
        breakingHeadline: String = "",
        onProgress: (current: Int, total: Int) -> Unit = { _, _ -> }
    ): Result<List<SplitVideoClip>> = withContext(Dispatchers.IO) {
        runCatching {
            val durationMs = queryDurationMs(context, sourceUri)
            require(durationMs > 0L) { "تعذر قراءة مدة الفيديو المختار." }

            val ranges = computeSegmentRangesMs(durationMs, DEFAULT_CHUNK_MS)
            require(ranges.isNotEmpty()) { "مدة الفيديو غير صالحة للتقسيم." }

            val outDir = File(context.cacheDir, "split_clips").apply {
                mkdirs()
                listFiles()?.forEach { it.delete() }
            }

            val stamp = System.currentTimeMillis() % 100_000
            val clips = mutableListOf<SplitVideoClip>()
            val total = ranges.size

            ranges.forEachIndexed { idx, range ->
                onProgress(idx + 1, total)
                val outFile = File(outDir, "negm_part_${idx + 1}_of_${total}_$stamp.mp4")
                extractSegmentToMp4(
                    context = context,
                    sourceUri = sourceUri,
                    startUs = range.first * 1_000L,
                    endUs = range.last * 1_000L,
                    outFile = outFile
                )
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                var posterFile: File? = null
                var posterUri: Uri? = null
                if (brandedOverlay) {
                    val coverFile = File(outDir, "negm_cover_${idx + 1}_of_${total}_$stamp.jpg")
                    val generated = runCatching {
                        generateBrandedClipPoster(
                            context = context,
                            sourceUri = sourceUri,
                            frameTimeMs = range.first + ((range.last - range.first) / 3L),
                            partIndex = idx + 1,
                            totalParts = total,
                            breakingHeadline = breakingHeadline,
                            outFile = coverFile
                        )
                    }.getOrNull()
                    if (generated != null && generated.exists()) {
                        posterFile = generated
                        posterUri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            generated
                        )
                    }
                }
                clips += SplitVideoClip(
                    index = idx + 1,
                    totalCount = total,
                    startMs = range.first,
                    endMs = range.last,
                    durationMs = (range.last - range.first).coerceAtLeast(1L),
                    file = outFile,
                    uri = uri,
                    posterFile = posterFile,
                    posterUri = posterUri
                )
            }
            clips
        }.onFailure {
            Log.e(TAG, "Video split failed", it)
        }
    }

    internal fun generateBrandedClipPoster(
        context: Context,
        sourceUri: Uri,
        frameTimeMs: Long,
        partIndex: Int,
        totalParts: Int,
        breakingHeadline: String,
        outFile: File
    ): File {
        val width = 1080
        val height = 1920
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.parseColor("#0B0D12"))

        val retriever = MediaMetadataRetriever()
        val frame = runCatching {
            retriever.setDataSource(context, sourceUri)
            retriever.getFrameAtTime(frameTimeMs * 1_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        }.getOrNull()
        runCatching { retriever.release() }

        if (frame != null) {
            val scale = maxOf(width.toFloat() / frame.width, height.toFloat() / frame.height)
            val drawW = frame.width * scale
            val drawH = frame.height * scale
            val left = (width - drawW) / 2f
            val top = (height - drawH) / 2f
            canvas.drawBitmap(frame, null, RectF(left, top, left + drawW, top + drawH), Paint(Paint.ANTI_ALIAS_FLAG))
            frame.recycle()
        }

        // Top and bottom broadcast scrims
        val topScrim = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, 380f, Color.argb(220, 8, 10, 16), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, width.toFloat(), 380f, topScrim)

        val bottomScrim = Paint().apply {
            shader = LinearGradient(0f, height - 680f, 0f, height.toFloat(), Color.TRANSPARENT, Color.argb(245, 8, 10, 16), Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, height - 680f, width.toFloat(), height.toFloat(), bottomScrim)

        // Crimson & Gold broadcast frame border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 10f
            color = Color.parseColor("#E31C25")
        }
        canvas.drawRoundRect(20f, 20f, width - 20f, height - 20f, 36f, 36f, borderPaint)

        val goldLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.parseColor("#D4AF37")
        }
        canvas.drawRoundRect(34f, 34f, width - 34f, height - 34f, 28f, 28f, goldLinePaint)

        // Official logo watermark badge (top-left)
        val logoBitmap = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_negm_official_logo)
        }.getOrNull()
        val logoRect = RectF(64f, 72f, 204f, 212f)
        val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(215, 16, 20, 29) }
        canvas.drawRoundRect(RectF(56f, 64f, 212f, 220f), 28f, 28f, badgeBg)
        if (logoBitmap != null) {
            canvas.drawBitmap(logoBitmap, null, logoRect, Paint(Paint.ANTI_ALIAS_FLAG))
            logoBitmap.recycle()
        }

        // Brand title next to logo
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("NEGM NEWS | نجم نيوز", 236f, 134f, brandPaint)
        val subBrandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D4AF37")
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("الجزء $partIndex / $totalParts • 15s REEL", 236f, 184f, subBrandPaint)

        // Breaking badge pill (bottom chyron)
        val pillRect = RectF(width - 330f, height - 470f, width - 64f, height - 394f)
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E31C25") }
        canvas.drawRoundRect(pillRect, 18f, 18f, pillPaint)
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 36f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("عاجل • LIVE", pillRect.centerX(), pillRect.centerY() + 13f, pillTextPaint)

        // Breaking bar background
        val barRect = RectF(56f, height - 376f, width - 56f, height - 132f)
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(235, 16, 20, 29) }
        canvas.drawRoundRect(barRect, 24f, 24f, barPaint)
        val barAccent = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E31C25") }
        canvas.drawRect(barRect.right - 14f, barRect.top + 16f, barRect.right, barRect.bottom - 16f, barAccent)

        // Headline text wrapped cleanly
        val headline = breakingHeadline.trim().ifBlank {
            "تغطية حصرية من غرفة أخبار نجم نيوز — الجزء $partIndex من $totalParts"
        }
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val textWidth = (barRect.width() - 88f).toInt().coerceAtLeast(200)
        @Suppress("DEPRECATION")
        val layout = StaticLayout(
            headline,
            textPaint,
            textWidth,
            Layout.Alignment.ALIGN_OPPOSITE,
            1.2f,
            0f,
            false
        )
        canvas.save()
        val drawY = barRect.top + ((barRect.height() - layout.height).coerceAtLeast(24f) / 2f)
        canvas.translate(barRect.left + 32f, drawY)
        layout.draw(canvas)
        canvas.restore()

        // Footer watermark
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(210, 226, 232, 240)
            textSize = 28f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("negmnews.duckdns.org  •  Mohamed negm", width / 2f, height - 74f, footerPaint)

        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, fos)
        }
        bitmap.recycle()
        return outFile
    }

    private fun queryDurationMs(context: Context, uri: Uri): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun extractSegmentToMp4(
        context: Context,
        sourceUri: Uri,
        startUs: Long,
        endUs: Long,
        outFile: File
    ) {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        try {
            extractor.setDataSource(context, sourceUri, null)
            val trackCount = extractor.trackCount
            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val trackIndexMap = mutableMapOf<Int, Int>()
            var maxBufferSize = 1024 * 1024

            for (i in 0 until trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                    extractor.selectTrack(i)
                    val dstTrack = muxer.addTrack(format)
                    trackIndexMap[i] = dstTrack
                    if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                        val size = format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
                        if (size > maxBufferSize) maxBufferSize = size
                    }
                }
            }
            check(trackIndexMap.isNotEmpty()) { "لا يحتوي الفيديو على مسار صوت أو صورة متوافق مع MP4." }

            val retriever = MediaMetadataRetriever()
            val rotation = runCatching {
                retriever.setDataSource(context, sourceUri)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull()
            }.getOrNull()
            runCatching { retriever.release() }
            if (rotation != null && rotation in listOf(0, 90, 180, 270)) {
                muxer.setOrientationHint(rotation)
            }

            muxer.start()
            val buffer = ByteBuffer.allocate(maxBufferSize)
            val bufferInfo = MediaCodec.BufferInfo()
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)

            var firstSampleOffsetUs = -1L
            while (true) {
                bufferInfo.offset = 0
                bufferInfo.size = extractor.readSampleData(buffer, 0)
                if (bufferInfo.size < 0) {
                    bufferInfo.size = 0
                    break
                }
                val sampleTimeUs = extractor.sampleTime
                if (sampleTimeUs > endUs) break

                if (sampleTimeUs >= startUs || firstSampleOffsetUs >= 0L) {
                    if (firstSampleOffsetUs < 0L) firstSampleOffsetUs = sampleTimeUs
                    val trackIdx = extractor.sampleTrackIndex
                    val dstIdx = trackIndexMap[trackIdx]
                    if (dstIdx != null) {
                        bufferInfo.presentationTimeUs = (sampleTimeUs - firstSampleOffsetUs).coerceAtLeast(0L)
                        bufferInfo.flags = extractor.sampleFlags
                        muxer.writeSampleData(dstIdx, buffer, bufferInfo)
                    }
                }
                extractor.advance()
            }
        } finally {
            runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
        }
    }
}
