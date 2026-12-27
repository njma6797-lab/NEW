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
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VideoFile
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
import com.example.worker.FacebookBusinessAccount
import com.example.worker.FacebookGraphPublisher
import com.example.worker.FacebookPageEngagement
import com.example.worker.FacebookTargetGroup
import com.example.worker.ManagedFacebookPage

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FacebookAutoPublishControlCard(
    preferences: UserPreferences,
    sampleArticle: NewsArticle?,
    managedPages: List<ManagedFacebookPage> = emptyList(),
    businessAccounts: List<FacebookBusinessAccount> = emptyList(),
    pageEngagement: FacebookPageEngagement? = null,
    isFetchingPages: Boolean = false,
    isLoadingInsights: Boolean = false,
    isSyncingMetadata: Boolean = false,
    isCleaningPosts: Boolean = false,
    isPublishingVideo: Boolean = false,
    onToggleEnabled: (Boolean) -> Unit,
    onSaveTarget: (pageId: String, pageName: String, pageToken: String) -> Unit,
    onSelectIntervalMinutes: (Int) -> Unit,
    onFetchPages: (userAccessToken: String) -> Unit,
    onSelectManagedPage: (ManagedFacebookPage) -> Unit,
    onPublishNextNow: () -> Unit,
    onResetQueue: () -> Unit,
    onFetchInsights: (pageId: String, pageToken: String) -> Unit = { _, _ -> },
    onSyncWebsiteMetadata: (pageId: String, pageToken: String) -> Unit = { _, _ -> },
    onCleanupDuplicatePosts: (pageId: String, pageToken: String) -> Unit = { _, _ -> },
    onPublishLatestVideo: () -> Unit = {},
    onAddTargetGroup: (name: String, urlOrId: String) -> Unit = { _, _ -> },
    onRemoveTargetGroup: (urlOrId: String) -> Unit = {},
    onPublishToGroup: (FacebookTargetGroup) -> Unit = {},
    onPublishRealMp4: (uri: Uri, headline: String) -> Unit = { _, _ -> }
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
    var groupNameInput by remember { mutableStateOf("") }
    var groupTargetInput by remember { mutableStateOf("") }

    val savedGroups = remember(preferences.fbTargetGroupsCsv) {
        preferences.fbTargetGroupsCsv.split("\n").mapNotNull { line ->
            val parts = line.split("::")
            if (parts.size >= 2) {
                val n = parts[0].trim()
                val u = parts[1].trim()
                if (n.isNotBlank() && u.isNotBlank()) FacebookTargetGroup(n, u) else null
            } else null
        }
    }

    val mp4UploadPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPublishRealMp4(uri, sampleArticle?.title.orEmpty().ifBlank { "تقرير فيديو حصري — نجم نيوز" })
        }
    }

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
                            text = "النشر التلقائي على فيسبوك (خبرين كل ${preferences.fbAutoPublishIntervalMinutes} د)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "نشر بانر نجم نيوز المخصص + الخبر الكامل • إحصائيات المشاهدات • الإشعارات كل 15 د",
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
                                "نشط الآن • خبران كاملان منفصلان على «${pageNameInput.ifBlank { "NEGM NEWS" }}» كل ${preferences.fbAutoPublishIntervalMinutes} دقيقة"
                            } else if (configured) {
                                "الصفحة جاهزة — فعّل المفتاح لنشر خبرين كاملين بصور الأخبار كل ${preferences.fbAutoPublishIntervalMinutes} دقيقة"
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
                        listOf(
                            "pages_show_list",
                            "pages_manage_posts",
                            "pages_read_engagement",
                            "pages_manage_metadata",
                            "business_management"
                        ).forEach { tag ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(0.7.dp, NegmFacebookBlue.copy(alpha = 0.55f))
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
                        Text("الفاصل / الدفعة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${preferences.fbAutoPublishIntervalMinutes} د • خبرين", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = NegmNeonEmerald)
                    }
                }
            }

            // Interval selector (2 min default -> 2 distinct full articles; push notifications stay 15 min)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(2, 5, 15, 30, 60).forEach { min ->
                    FilterChip(
                        selected = preferences.fbAutoPublishIntervalMinutes == min,
                        onClick = { onSelectIntervalMinutes(min) },
                        label = {
                            Text(
                                text = when (min) {
                                    2 -> "كل 2 د (خبرين)"
                                    5 -> "كل 5 د (خبرين)"
                                    else -> "كل $min دقيقة"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        },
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
                Text("جلب صفحاتي وحسابات الأعمال من Facebook", fontWeight = FontWeight.Bold)
            }

            if (businessAccounts.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    businessAccounts.forEach { biz ->
                        Surface(
                            color = NegmNeonGold.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(0.8.dp, NegmNeonGold.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Business, contentDescription = null, tint = NegmNeonGold, modifier = Modifier.size(13.dp))
                                Text(
                                    text = "${biz.name} (${biz.id})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(page.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val meta = listOfNotNull(
                                        page.category.takeIf { it.isNotBlank() },
                                        page.followersCount.takeIf { it > 0L }?.let { "$it متابع" }
                                    ).joinToString(" • ")
                                    if (meta.isNotBlank()) {
                                        Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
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
                    label = { Text("Page ID (مثال: 1420098624529385)") },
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
                    Text("نشر خبرين كاملين الآن", color = Color(0xFF05070D), fontWeight = FontWeight.ExtraBold, maxLines = 1)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onFetchInsights(pageIdInput, tokenInput) },
                    enabled = !isLoadingInsights && pageIdInput.isNotBlank() && tokenInput.isNotBlank(),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("fb_auto_insights_btn")
                ) {
                    if (isLoadingInsights) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.BarChart, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Text("إحصائيات وتفاعل الصفحة", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { onSyncWebsiteMetadata(pageIdInput, tokenInput) },
                    enabled = !isSyncingMetadata && pageIdInput.isNotBlank() && tokenInput.isNotBlank(),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("fb_auto_sync_metadata_btn")
                ) {
                    if (isSyncingMetadata) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Text("تحديث رابط الموقع", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onPublishLatestVideo,
                    enabled = !isPublishingVideo && pageIdInput.isNotBlank() && tokenInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE11D48)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("fb_auto_publish_video_btn")
                ) {
                    if (isPublishingVideo) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = NegmWhite)
                    } else {
                        Icon(Icons.Default.PlayCircleFilled, contentDescription = null, modifier = Modifier.size(16.dp), tint = NegmWhite)
                    }
                    Spacer(Modifier.width(4.dp))
                    Text("نشر فيديو يوتيوب بأيقونة", color = NegmWhite, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { onCleanupDuplicatePosts(pageIdInput, tokenInput) },
                    enabled = !isCleaningPosts && pageIdInput.isNotBlank() && tokenInput.isNotBlank(),
                    border = BorderStroke(1.dp, NegmNeonGold.copy(alpha = 0.8f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("fb_auto_cleanup_btn")
                ) {
                    if (isCleaningPosts) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = NegmNeonGold)
                    } else {
                        Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp), tint = NegmNeonGold)
                    }
                    Spacer(Modifier.width(4.dp))
                    Text("تنظيف المكرر فوراً", color = NegmNeonGold, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            // Direct Real MP4 Video Picker & Upload to Facebook /{pageId}/videos
            OutlinedButton(
                onClick = {
                    mp4UploadPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                    )
                },
                enabled = !isPublishingVideo && pageIdInput.isNotBlank() && tokenInput.isNotBlank(),
                border = BorderStroke(1.dp, NegmNeonCyan.copy(alpha = 0.85f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fb_auto_upload_real_mp4_btn")
            ) {
                Icon(Icons.Default.VideoFile, contentDescription = null, modifier = Modifier.size(18.dp), tint = NegmNeonCyan)
                Spacer(Modifier.width(6.dp))
                Text("اختيار ورفع فيديو MP4 حقيقي مباشرة لفيسبوك", color = NegmNeonCyan, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            // Facebook Groups Publishing Hub
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, NegmFacebookBlue.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fb_groups_hub_section")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Groups, contentDescription = null, tint = NegmFacebookBlue, modifier = Modifier.size(18.dp))
                        Text(
                            text = "مجموعات فيسبوك المستهدفة (${savedGroups.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Text(
                        text = "يدعم المحاولة المباشرة عبر Graph API عند إدخال Group ID رقمي، ومع قيود Meta الحديثة للمجموعات ينسخ الخبر والهاشتاجات القوية ويفتح المجموعة للّصق الفوري.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = groupNameInput,
                            onValueChange = { groupNameInput = it },
                            label = { Text("اسم المجموعة") },
                            singleLine = true,
                            modifier = Modifier.weight(0.9f).testTag("fb_group_name_input")
                        )
                        OutlinedTextField(
                            value = groupTargetInput,
                            onValueChange = { groupTargetInput = it },
                            label = { Text("ID أو رابط المجموعة") },
                            singleLine = true,
                            modifier = Modifier.weight(1.1f).testTag("fb_group_target_input")
                        )
                        Button(
                            onClick = {
                                onAddTargetGroup(groupNameInput, groupTargetInput)
                                groupNameInput = ""
                                groupTargetInput = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NegmFacebookBlue),
                            modifier = Modifier.testTag("fb_group_add_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "إضافة مجموعة", tint = NegmWhite, modifier = Modifier.size(18.dp))
                        }
                    }
                    savedGroups.forEach { grp ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(grp.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(grp.urlOrId, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Button(
                                    onClick = { onPublishToGroup(grp) },
                                    colors = ButtonDefaults.buttonColors(containerColor = NegmNeonEmerald),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("fb_group_publish_${grp.urlOrId.take(10)}")
                                ) {
                                    Text("نشر للمجموعة", color = Color(0xFF05070D), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
                                }
                                IconButton(onClick = { onRemoveTargetGroup(grp.urlOrId) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "حذف المجموعة", tint = Color(0xFFFF1744))
                                }
                            }
                        }
                    }
                }
            }

            if (pageEngagement != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NegmNeonEmerald.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fb_auto_insights_box")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "تفاعل «${pageEngagement.pageName}»",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = NegmNeonEmerald
                        )
                        Text(
                            text = "المتابعون: ${pageEngagement.followersCount} • المعجبون: ${pageEngagement.fanCount} • يتحدثون عنها: ${pageEngagement.talkingAboutCount}",
                            style = MaterialTheme.typography.labelSmall
                        )
                        if (pageEngagement.website.isNotBlank()) {
                            Text(
                                text = "الموقع المسجل: ${pageEngagement.website}",
                                style = MaterialTheme.typography.labelSmall,
                                color = NegmNeonCyan
                            )
                        }
                        if (pageEngagement.recentPostSummaries.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            pageEngagement.recentPostSummaries.forEach { summary ->
                                Text(summary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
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
                    Text(if (showPreview) "إخفاء المعاينة" else "معاينة القالب الكامل", maxLines = 1)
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
