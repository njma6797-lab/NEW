package com.example.util

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer

data class SplitVideoClip(
    val index: Int,
    val totalCount: Int,
    val startMs: Long,
    val endMs: Long,
    val durationMs: Long,
    val file: File,
    val uri: Uri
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
                clips += SplitVideoClip(
                    index = idx + 1,
                    totalCount = total,
                    startMs = range.first,
                    endMs = range.last,
                    durationMs = (range.last - range.first).coerceAtLeast(1L),
                    file = outFile,
                    uri = uri
                )
            }
            clips
        }.onFailure {
            Log.e(TAG, "Video split failed", it)
        }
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
