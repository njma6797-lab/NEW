package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.ArticleStatus
import com.example.data.model.AuthUserSession
import com.example.data.model.NewsArticle
import com.example.data.model.NewsCategory
import com.example.data.model.OWNER_EMAIL
import com.example.data.model.VERIFIED_JOURNALIST_NAME
import com.example.data.model.canPublishAsOwner
import com.example.ui.components.EmptyNewsState
import com.example.ui.components.SectionHeaderRow
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmLiveEmerald
import com.example.ui.theme.NegmWhite
import com.example.util.ProcessedWatermarkResult
import kotlinx.coroutines.launch

@Composable
fun AdminNewsEditorScreen(
    session: AuthUserSession?,
    existingArticle: NewsArticle?,
    categories: List<NewsCategory>,
    onProcessImageWatermark: suspend (Uri) -> Result<ProcessedWatermarkResult>,
    onProcessImageUrlWatermark: suspend (String) -> Result<ProcessedWatermarkResult>,
    onSaveArticle: (
        existingId: String?,
        title: String,
        summary: String,
        content: String,
        category: NewsCategory,
        processedCover: ProcessedWatermarkResult?,
        existingImageUrl: String,
        existingOriginalUrl: String,
        existingAdditionalUrls: List<String>,
        processedAdditionalImages: List<ProcessedWatermarkResult>,
        authorName: String,
        sourceName: String,
        sourceUrl: String,
        tagsCsv: String,
        breaking: Boolean,
        pinned: Boolean,
        status: ArticleStatus,
        scheduledEpochMs: Long?,
        preserveExistingPublishDate: Boolean,
        remoteImageUrlDraft: String,
        autoWatermarkOnPublish: Boolean,
        onComplete: (String?) -> Unit
    ) -> Unit,
    onFeedback: (String) -> Unit,
    onBackAfterSave: (String) -> Unit
) {
    if (!session.canPublishAsOwner()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            EmptyNewsState(
                title = "غير مصرح بالنشر أو التحرير",
                subtitle = "إضافة الأخبار ونشرها متاح حصرياً للمالك الموثق $OWNER_EMAIL فقط."
            )
        }
        return
    }

    val scope = rememberCoroutineScope()
    var title by remember(existingArticle) { mutableStateOf(existingArticle?.title.orEmpty()) }
    var summary by remember(existingArticle) { mutableStateOf(existingArticle?.summary.orEmpty()) }
    var content by remember(existingArticle) { mutableStateOf(existingArticle?.content.orEmpty()) }
    var authorName by remember(existingArticle) { mutableStateOf(existingArticle?.verifiedJournalistDisplay() ?: VERIFIED_JOURNALIST_NAME) }
    var sourceName by remember(existingArticle) { mutableStateOf(existingArticle?.sourceName ?: "نجم نيوز") }
    var sourceUrl by remember(existingArticle) { mutableStateOf(existingArticle?.sourceUrl.orEmpty()) }
    var tagsCsv by remember(existingArticle) { mutableStateOf(existingArticle?.tags?.joinToString("، ").orEmpty()) }
    var selectedCategory by remember(existingArticle, categories) {
        mutableStateOf(
            categories.firstOrNull { it.id == existingArticle?.categoryId } ?: categories.first()
        )
    }
    var status by remember(existingArticle) { mutableStateOf(existingArticle?.statusEnum() ?: ArticleStatus.PUBLISHED) }
    var breaking by remember(existingArticle) { mutableStateOf(existingArticle?.breaking ?: false) }
    var pinned by remember(existingArticle) { mutableStateOf(existingArticle?.pinned ?: false) }
    var scheduleDelayHours by remember { mutableLongStateOf(2L) }

    var remoteImageUrlDraft by remember { mutableStateOf("") }
    var autoWatermarkOnPublish by remember { mutableStateOf(true) }
    var isProcessingImage by remember { mutableStateOf(false) }
    var processedCover by remember { mutableStateOf<ProcessedWatermarkResult?>(null) }
    var processedAdditionalList by remember { mutableStateOf<List<ProcessedWatermarkResult>>(emptyList()) }
    val existingAdditionalUrls = remember(existingArticle) { existingArticle?.additionalImages.orEmpty() }
    var isSaving by remember { mutableStateOf(false) }

    val coverPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isProcessingImage = true
            scope.launch {
                val res = onProcessImageWatermark(uri)
                isProcessingImage = false
                res.onSuccess {
                    processedCover = it
                    onFeedback("تمت إضافة العلامة المائية لـ NEGM NEWS والاحتفاظ بالنسخة الأصلية")
                }.onFailure {
                    onFeedback(it.localizedMessage ?: "تعذر معالجة الصورة")
                }
            }
        }
    }

    val multiPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isNotEmpty()) {
            isProcessingImage = true
            scope.launch {
                val processed = mutableListOf<ProcessedWatermarkResult>()
                for (u in uris) {
                    onProcessImageWatermark(u).onSuccess {
                        processed.add(it)
                    }
                }
                isProcessingImage = false
                if (processed.isNotEmpty()) {
                    processedAdditionalList = processedAdditionalList + processed
                    onFeedback("تم تجهيز ${processed.size} صور إضافية بعلامة NEGM NEWS")
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .testTag("admin_news_editor_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionHeaderRow(title = if (existingArticle == null) "إضافة خبر جديد" else "تعديل الخبر")
            }

            // Image Upload & Watermark Dual Preview
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = NegmCrimson)
                            Text("صورة الخبر والعلامة المائية التلقائية", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "عند اختيار أي صورة أو إرفاق رابط صورة ونشر الخبر، يطبّق النظام تلقائياً العلامة المائية لشعار NEGM NEWS واسم نجم نيوز مع حفظ النسخة الأصلية.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "دمج شعار 'NEGM NEWS' تلقائياً عند النشر",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (autoWatermarkOnPublish) NegmLiveEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = autoWatermarkOnPublish,
                                onCheckedChange = { autoWatermarkOnPublish = it },
                                modifier = Modifier.testTag("admin_auto_watermark_switch")
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                enabled = !isProcessingImage,
                                colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = NegmWhite, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("رفع الصورة الرئيسية", color = NegmWhite, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    multiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                enabled = !isProcessingImage,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Collections, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("صور إضافية (${existingAdditionalUrls.size + processedAdditionalList.size})", maxLines = 1)
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = remoteImageUrlDraft,
                                onValueChange = { remoteImageUrlDraft = it },
                                label = { Text("أو رابط صورة مباشر (https://...)") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedButton(
                                onClick = {
                                    isProcessingImage = true
                                    scope.launch {
                                        val res = onProcessImageUrlWatermark(remoteImageUrlDraft)
                                        isProcessingImage = false
                                        res.onSuccess {
                                            processedCover = it
                                            remoteImageUrlDraft = ""
                                            onFeedback("تم تحميل الصورة ودمج العلامة المائية NEGM NEWS بنجاح")
                                        }.onFailure {
                                            onFeedback(it.localizedMessage ?: "تعذر جلب الصورة من الرابط")
                                        }
                                    }
                                },
                                enabled = !isProcessingImage && remoteImageUrlDraft.trim().startsWith("http")
                            ) {
                                Icon(Icons.Default.Link, contentDescription = "دمج من رابط", modifier = Modifier.size(18.dp))
                            }
                        }

                        if (isProcessingImage) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(Modifier.size(18.dp), color = NegmCrimson, strokeWidth = 2.dp)
                                Text("جاري تطبيق العلامة المائية...", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        val previewWm = processedCover?.watermarkedUri?.toString() ?: existingArticle?.imageUrl.orEmpty()
                        val previewOrig = processedCover?.originalUri?.toString() ?: existingArticle?.originalImageUrl.orEmpty()
                        if (previewWm.isNotBlank()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("نسخة النشر (بشعار NEGM NEWS)", style = MaterialTheme.typography.labelSmall, color = NegmLiveEmerald)
                                    Spacer(Modifier.height(4.dp))
                                    AsyncImage(
                                        model = previewWm,
                                        contentDescription = "نسخة النشر بالعلامة المائية",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(130.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                }
                                if (previewOrig.isNotBlank()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("النسخة الأصلية المحفوظة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(Modifier.height(4.dp))
                                        AsyncImage(
                                            model = previewOrig,
                                            contentDescription = "النسخة الأصلية",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(130.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                    }
                                }
                            }
                        }

                        val allPreviewExtras = processedAdditionalList.map { it.watermarkedUri.toString() } + existingAdditionalUrls
                        if (allPreviewExtras.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "الصور الإضافية المرفقة (${allPreviewExtras.size}) • مختومة بشعار NEGM NEWS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NegmLiveEmerald
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(allPreviewExtras) { extraUri ->
                                        AsyncImage(
                                            model = extraUri,
                                            contentDescription = "صورة مرفقة بالعلامة المائية",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(width = 110.dp, height = 74.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Category Selection
            item {
                Text("اختر القسم", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCategory.id == cat.id,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NegmCrimson,
                                selectedLabelColor = NegmWhite
                            )
                        )
                    }
                }
            }

            // Form Fields
            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان الخبر *") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("الوصف المختصر") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("محتوى الخبر الكامل *") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = authorName,
                        onValueChange = { authorName = it },
                        label = { Text("اسم المحرر") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = sourceName,
                        onValueChange = { sourceName = it },
                        label = { Text("اسم المصدر") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
            }
            item {
                OutlinedTextField(
                    value = sourceUrl,
                    onValueChange = { sourceUrl = it },
                    label = { Text("رابط المصدر الأصلي (https://...)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
            item {
                OutlinedTextField(
                    value = tagsCsv,
                    onValueChange = { tagsCsv = it },
                    label = { Text("الكلمات المفتاحية (افصل بينها بفاصلة)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }

            // Status & Flags
            item {
                Text("حالة النشر", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ArticleStatus.entries) { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.arabicLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NegmCrimson,
                                selectedLabelColor = NegmWhite
                            )
                        )
                    }
                }
                if (status == ArticleStatus.SCHEDULED) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1L, 2L, 6L, 24L).forEach { hrs ->
                            FilterChip(
                                selected = scheduleDelayHours == hrs,
                                onClick = { scheduleDelayHours = hrs },
                                label = { Text("بعد $hrs ساعة") }
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("تحديد الخبر كـ عاجل")
                            Switch(checked = breaking, onCheckedChange = { breaking = it })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("تثبيت الخبر في واجهة الرئيسية")
                            Switch(checked = pinned, onCheckedChange = { pinned = it })
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        isSaving = true
                        val scheduledTime = if (status == ArticleStatus.SCHEDULED)
                            System.currentTimeMillis() + (scheduleDelayHours * 3_600_000L) else null
                        onSaveArticle(
                            existingArticle?.id,
                            title,
                            summary,
                            content,
                            selectedCategory,
                            processedCover,
                            existingArticle?.imageUrl.orEmpty(),
                            existingArticle?.originalImageUrl.orEmpty(),
                            existingAdditionalUrls,
                            processedAdditionalList,
                            authorName,
                            sourceName,
                            sourceUrl,
                            tagsCsv,
                            breaking,
                            pinned,
                            status,
                            scheduledTime,
                            existingArticle?.publishedAt != null,
                            remoteImageUrlDraft,
                            autoWatermarkOnPublish
                        ) { savedId ->
                            isSaving = false
                            if (!savedId.isNullOrBlank()) {
                                onBackAfterSave(savedId)
                            }
                        }
                    },
                    enabled = !isSaving && !isProcessingImage && title.trim().length >= 3 && content.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("admin_save_news_btn")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(Modifier.size(20.dp), color = NegmWhite, strokeWidth = 2.dp)
                    } else {
                        Text(
                            text = if (status == ArticleStatus.PUBLISHED) "نشر الخبر الآن" else "حفظ (${status.arabicLabel})",
                            color = NegmWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
