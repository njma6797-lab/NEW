package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppLanguage
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmNeonCyan
import com.example.ui.theme.NegmNeonEmerald
import com.example.ui.theme.NegmNeonGold
import com.example.ui.theme.NegmWhite
import com.example.util.DateFormatters
import com.example.util.VideoCacheCleanupManager
import com.example.util.VideoCacheSummary
import kotlinx.coroutines.launch

/**
 * Owner dashboard utility to inspect, delete individual clips, or clear all cached local video/audio files.
 */
@Composable
fun VideoCacheCleanupCard(
    modifier: Modifier = Modifier,
    onFeedback: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var summary by remember { mutableStateOf(VideoCacheSummary()) }
    var isWorking by remember { mutableStateOf(false) }

    val refresh: () -> Unit = {
        scope.launch {
            isWorking = true
            summary = VideoCacheCleanupManager.scanCachedVideos(context)
            isWorking = false
        }
    }

    LaunchedEffect(Unit) { refresh() }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, NegmNeonCyan.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_video_cleanup_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = NegmNeonCyan.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VideoLibrary,
                            contentDescription = null,
                            tint = NegmNeonCyan,
                            modifier = Modifier.padding(8.dp).size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "تنظيف ذاكرة الفيديوهات المحلية",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "إدارة المقاطع المؤقتة وملفات الصوت لتحرير مساحة الجهاز",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = refresh,
                    modifier = Modifier.testTag("video_cleanup_refresh_btn")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "تحديث قائمة الفيديوهات")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("الملفات المخزنة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "${summary.fileCount} ملف",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = NegmNeonGold
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("المساحة المستخدمة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = summary.formattedTotalSize(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (summary.totalBytes > 25L * 1024L * 1024L) NegmCrimson else NegmNeonEmerald
                        )
                    }
                }
            }

            if (summary.entries.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                summary.entries.take(6).forEach { entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${entry.folderLabel} • ${VideoCacheCleanupManager.formatBytes(entry.sizeBytes)} • ${DateFormatters.formatRelative(entry.lastModifiedMs, AppLanguage.AR)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                scope.launch {
                                    val ok = VideoCacheCleanupManager.deleteClip(entry.path)
                                    if (ok) onFeedback("تم حذف المقطع «${entry.name}» بنجاح.")
                                    refresh()
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "حذف المقطع",
                                tint = NegmCrimson
                            )
                        }
                    }
                }
                if (summary.entries.size > 6) {
                    Text(
                        text = "+ ${summary.entries.size - 6} ملفات إضافية",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Text(
                    text = "✓ مساحة الفيديوهات المؤقتة نظيفة تماماً حالياً.",
                    style = MaterialTheme.typography.labelMedium,
                    color = NegmNeonEmerald,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        scope.launch {
                            isWorking = true
                            val (count, freed) = VideoCacheCleanupManager.clearAllCachedVideos(context)
                            summary = VideoCacheCleanupManager.scanCachedVideos(context)
                            isWorking = false
                            val msg = if (count > 0) {
                                "🧹 تم حذف $count ملف فيديو مؤقت وتحرير ${VideoCacheCleanupManager.formatBytes(freed)} من مساحة الجهاز."
                            } else {
                                "✓ لا توجد ملفات فيديو مؤقتة للحذف."
                            }
                            onFeedback(msg)
                        }
                    },
                    enabled = !isWorking && summary.entries.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("video_cleanup_clear_all_btn")
                ) {
                    Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp), tint = NegmWhite)
                    Spacer(Modifier.width(6.dp))
                    Text("تنظيف الكل وتوفير المساحة", color = NegmWhite, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = refresh,
                    enabled = !isWorking,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("فحص الآن", maxLines = 1)
                }
            }
        }
    }
}
