package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AppLanguage
import com.example.data.local.UserPreferences
import com.example.data.model.NewsArticle
import com.example.ui.theme.NegmFacebookBlue
import com.example.ui.theme.NegmNeonCyan
import com.example.ui.theme.NegmNeonEmerald
import com.example.ui.theme.NegmNeonGold
import com.example.ui.theme.NegmWhite
import com.example.util.DateFormatters
import com.example.worker.FacebookGraphPublisher
import com.example.worker.ManagedFacebookPage

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FacebookAutoPublishControlCard(
    preferences: UserPreferences,
    sampleArticle: NewsArticle?,
    managedPages: List<ManagedFacebookPage> = emptyList(),
    isFetchingPages: Boolean = false,
    onToggleEnabled: (Boolean) -> Unit,
    onSaveTarget: (pageId: String, pageName: String, pageToken: String) -> Unit,
    onSelectIntervalMinutes: (Int) -> Unit,
    onFetchPages: (userAccessToken: String) -> Unit,
    onSelectManagedPage: (ManagedFacebookPage) -> Unit,
    onPublishNextNow: () -> Unit,
    onResetQueue: () -> Unit
) {
    var pageIdInput by remember(preferences.fbAutoPublishPageId) {
        mutableStateOf(preferences.fbAutoPublishPageId)
    }
    var pageNameInput by remember(preferences.fbAutoPublishPageName) {
        mutableStateOf(preferences.fbAutoPublishPageName.ifBlank { "NEGM NEWS" })
    }
    var tokenInput by remember(preferences.fbAutoPublishPageToken) {
        mutableStateOf(preferences.fbAutoPublishPageToken)
    }
    var showToken by remember { mutableStateOf(false) }
    var showPreview by remember { mutableStateOf(false) }

    val configured = preferences.fbAutoPublishPageId.isNotBlank() && preferences.fbAutoPublishPageToken.isNotBlank()
    val editionPreview = preferences.fbAutoPublishEditionNumber.toString().padStart(3, '0')
    val publishedCount = remember(preferences.fbAutoPublishPublishedIdsCsv) {
        preferences.fbAutoPublishPublishedIdsCsv.split("|").count { it.isNotBlank() }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.3.dp,
            if (preferences.fbAutoPublishEnabled && configured) NegmNeonEmerald.copy(alpha = 0.8f)
            else NegmFacebookBlue.copy(alpha = 0.72f)
        ),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_fb_auto_publish_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        color = NegmFacebookBlue.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Public,
                            contentDescription = null,
                            tint = NegmFacebookBlue,
                            modifier = Modifier.padding(8.dp).size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "النشر التلقائي على فيسبوك (كل 15 دقيقة)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "نشر مرقّم ومنسّق تلقائياً عبر Meta Graph API v21.0",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = preferences.fbAutoPublishEnabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier.testTag("fb_auto_publish_switch")
                )
            }

            // Live State Banner + 3-Step Activation Checklist
            val isLiveReady = preferences.fbAutoPublishEnabled && configured
            Surface(
                color = if (isLiveReady) NegmNeonEmerald.copy(alpha = 0.14f) else NegmFacebookBlue.copy(alpha = 0.10f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    1.dp,
                    if (isLiveReady) NegmNeonEmerald.copy(alpha = 0.7f) else NegmFacebookBlue.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(11.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isLiveReady) Icons.Default.CheckCircle else Icons.Default.Schedule,
                            contentDescription = null,
                            tint = if (isLiveReady) NegmNeonEmerald else NegmFacebookBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isLiveReady) {
                                "نشط الآن • ينشر على «${pageNameInput.ifBlank { "NEGM NEWS" }}» كل ${preferences.fbAutoPublishIntervalMinutes} دقيقة"
                            } else if (configured) {
                                "الصفحة جاهزة — فعّل المفتاح لبدء النشر التلقائي كل ${preferences.fbAutoPublishIntervalMinutes} دقيقة"
                            } else {
                                "خطوات التفعيل: 1) أدخل Token ← 2) اختر الصفحة ← 3) فعّل المفتاح"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isLiveReady) NegmNeonEmerald else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("pages_show_list", "pages_manage_posts", "ترقيم #001 تلقائي").forEach { tag ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Status KPI Strip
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
                        Text("النشرة القادمة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("#$editionPreview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = NegmNeonGold)
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("تم نشرها", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$publishedCount", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = NegmNeonCyan)
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("الفاصل", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${preferences.fbAutoPublishIntervalMinutes} د", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = NegmNeonEmerald)
                    }
                }
            }

            // Interval selector
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(15, 30, 60, 120).forEach { min ->
                    FilterChip(
                        selected = preferences.fbAutoPublishIntervalMinutes == min,
                        onClick = { onSelectIntervalMinutes(min) },
                        label = { Text("كل $min دقيقة", fontWeight = FontWeight.Bold) },
                        modifier = Modifier.testTag("fb_auto_interval_$min")
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            // Access Token + Fetch Pages from Meta Graph API
            OutlinedTextField(
                value = tokenInput,
                onValueChange = { tokenInput = it },
                label = { Text("Page / User Access Token (يُحفظ محلياً فقط)") },
                placeholder = { Text("EAAG...") },
                singleLine = true,
                visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showToken = !showToken }) {
                        Icon(
                            imageVector = if (showToken) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "إظهار أو إخفاء الرمز"
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fb_auto_token_input")
            )

            OutlinedButton(
                onClick = { onFetchPages(tokenInput) },
                enabled = !isFetchingPages && tokenInput.isNotBlank(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fb_auto_fetch_pages_btn")
            ) {
                if (isFetchingPages) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text("جلب صفحاتي من Facebook واختيار الصفحة", fontWeight = FontWeight.Bold)
            }

            if (managedPages.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "اختر الصفحة المطلوب النشر عليها تلقائياً:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = NegmNeonCyan
                    )
                    managedPages.forEach { page ->
                        val selected = page.id == pageIdInput
                        Surface(
                            color = if (selected) NegmFacebookBlue.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (selected) NegmNeonCyan else MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    pageIdInput = page.id
                                    pageNameInput = page.name
                                    if (page.accessToken.isNotBlank()) tokenInput = page.accessToken
                                    onSelectManagedPage(page)
                                }
                                .testTag("fb_managed_page_${page.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(page.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("ID: ${page.id}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = pageIdInput,
                    onValueChange = { pageIdInput = it },
                    label = { Text("Page ID") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("fb_auto_page_id_input")
                )
                OutlinedTextField(
                    value = pageNameInput,
                    onValueChange = { pageNameInput = it },
                    label = { Text("اسم الصفحة") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("fb_auto_page_name_input")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onSaveTarget(pageIdInput, pageNameInput, tokenInput) },
                    colors = ButtonDefaults.buttonColors(containerColor = NegmFacebookBlue),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("fb_auto_save_btn")
                ) {
                    Text("حفظ إعدادات الصفحة", color = NegmWhite, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                }
                Button(
                    onClick = onPublishNextNow,
                    colors = ButtonDefaults.buttonColors(containerColor = NegmNeonEmerald),
                    shape = RoundedCornerShape(10.dp),
                    enabled = configured,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("fb_auto_publish_now_btn")
                ) {
                    Text("نشر التالي الآن", color = Color(0xFF05070D), fontWeight = FontWeight.ExtraBold, maxLines = 1)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showPreview = !showPreview },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("fb_auto_preview_btn")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (showPreview) "إخفاء المعاينة" else "معاينة القالب المرقّم", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onResetQueue,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("fb_auto_reset_queue_btn")
                ) {
                    Text("تصفير الترقيم #001", maxLines = 1)
                }
            }

            if (showPreview) {
                val previewArticle = sampleArticle ?: NewsArticle(
                    id = "preview_1",
                    title = "خبر تجريبي لعرض قالب النشر التلقائي المرقّم",
                    summary = "تحديث فوري من غرفة أخبار نجم نيوز. متابعة كاملة على مدار الساعة. تغطية شاملة وموثقة.",
                    categoryId = "breaking",
                    categoryName = "الأخبار العاجلة",
                    breaking = true
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NegmNeonCyan.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fb_auto_preview_box")
                ) {
                    Text(
                        text = FacebookGraphPublisher.buildFormattedPost(
                            article = previewArticle,
                            editionNumber = preferences.fbAutoPublishEditionNumber,
                            pageName = pageNameInput.ifBlank { "NEGM NEWS" }
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (preferences.fbAutoPublishLastStatus.isNotBlank()) {
                val timeLabel = if (preferences.fbAutoPublishLastRunMs > 0L) {
                    " • ${DateFormatters.formatRelative(preferences.fbAutoPublishLastRunMs, AppLanguage.AR)}"
                } else ""
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "آخر حالة$timeLabel:\n${preferences.fbAutoPublishLastStatus}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}
