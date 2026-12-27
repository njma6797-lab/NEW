package com.example.util

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DecimalFormat

data class CachedVideoEntry(
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val folderLabel: String
)

data class VideoCacheSummary(
    val entries: List<CachedVideoEntry> = emptyList(),
    val totalBytes: Long = 0L
) {
    val fileCount: Int get() = entries.size
    fun formattedTotalSize(): String = VideoCacheCleanupManager.formatBytes(totalBytes)
}

/**
 * Dedicated local storage optimizer for cached MP4 news reels, split video clips, and temporary TTS audio files.
 */
object VideoCacheCleanupManager {
    private val VIDEO_EXTENSIONS = setOf("mp4", "webm", "mkv", "mov", "m4v", "wav", "aac")

    suspend fun scanCachedVideos(context: Context): VideoCacheSummary = withContext(Dispatchers.IO) {
        val dirs = listOf(
            File(context.cacheDir, "shared") to "مقاطع المشاركة",
            File(context.cacheDir, "split_clips") to "مقاطع 15 ثانية",
            File(context.cacheDir, "negm_video_reports") to "تقارير الفيديو"
        )
        val entries = mutableListOf<CachedVideoEntry>()
        for ((dir, label) in dirs) {
            if (!dir.exists() || !dir.isDirectory) continue
            dir.listFiles()?.forEach { file ->
                if (file.isFile && file.extension.lowercase() in VIDEO_EXTENSIONS) {
                    entries.add(
                        CachedVideoEntry(
                            path = file.absolutePath,
                            name = file.name,
                            sizeBytes = file.length().coerceAtLeast(0L),
                            lastModifiedMs = file.lastModified(),
                            folderLabel = label
                        )
                    )
                }
            }
        }
        val sorted = entries.sortedByDescending { it.lastModifiedMs }
        VideoCacheSummary(
            entries = sorted,
            totalBytes = sorted.sumOf { it.sizeBytes }
        )
    }

    suspend fun deleteClip(path: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(path)
            file.exists() && file.delete()
        }.getOrDefault(false)
    }

    suspend fun clearAllCachedVideos(context: Context): Pair<Int, Long> = withContext(Dispatchers.IO) {
        val summary = scanCachedVideos(context)
        var deletedCount = 0
        var freedBytes = 0L
        for (entry in summary.entries) {
            val ok = runCatching { File(entry.path).delete() }.getOrDefault(false)
            if (ok) {
                deletedCount += 1
                freedBytes += entry.sizeBytes
            }
        }
        deletedCount to freedBytes
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val df = DecimalFormat("0.0")
        val kb = bytes / 1024.0
        if (kb < 1024.0) return "${df.format(kb)} KB"
        val mb = kb / 1024.0
        if (mb < 1024.0) return "${df.format(mb)} MB"
        return "${df.format(mb / 1024.0)} GB"
    }
}
