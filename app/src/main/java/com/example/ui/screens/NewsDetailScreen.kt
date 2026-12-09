package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ArticleComment
import com.example.data.model.AuthUserSession
import com.example.data.model.NewsArticle
import com.example.ui.components.EmptyNewsState
import com.example.ui.components.NegmNewsImage
import com.example.ui.components.NewsHorizontalCard
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.VerifiedJournalistBadge
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmWhite
import com.example.util.DateFormatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewsDetailScreen(
    article: NewsArticle?,
    relatedArticles: List<NewsArticle>,
    comments: List<ArticleComment>,
    commentsEnabled: Boolean,
    isBookmarked: Boolean,
    session: AuthUserSession?,
    onRecordView: (String) -> Unit,
    onToggleBookmark: (NewsArticle) -> Unit,
    onShareArticle: (NewsArticle) -> Unit,
    onCopyLink: (NewsArticle) -> Unit,
    onSubmitComment: (String, String, () -> Unit) -> Unit,
    onDeleteComment: (String, String) -> Unit,
    onOpenArticle: (NewsArticle) -> Unit,
    onOpenCategory: (String) -> Unit,
    onNavigateToLogin: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    var showFullSourceNotice by remember { mutableStateOf(false) }
    var commentDraft by remember { mutableStateOf("") }

    LaunchedEffect(article?.id) {
        if (article != null) {
            onRecordView(article.id)
        }
    }

    if (article == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            EmptyNewsState(
                title = "الخبر غير متوفر",
                subtitle = "قد يكون الخبر قد أُزيل أو أن الرابط غير مكتمل."
            )
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .testTag("news_detail_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Image with NEGM NEWS watermark
            item {
                NegmNewsImage(
                    imageUrl = article.imageUrl,
                    contentDescription = article.title,
                    showWatermarkChip = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .clip(RoundedCornerShape(18.dp))
                )
            }

            // Category, Breaking, Date & Views
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (article.breaking) {
                            Surface(color = NegmCrimson, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = "عاجل",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NegmWhite,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.clickable { onOpenCategory(article.categoryId) }
                        ) {
                            Text(
                                text = article.categoryName,
                                style = MaterialTheme.typography.labelMedium,
                                color = NegmCrimson,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = "عدد المشاهدات",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${article.viewsCount} مشاهدة",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Title & Meta
            item {
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "نُشر في: ${DateFormatters.formatDateTime(article.effectivePublishedMs())}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                VerifiedJournalistBadge(
                    journalistName = article.verifiedJournalistDisplay(),
                    compact = false,
                    modifier = Modifier.testTag("detail_verified_journalist")
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "المصدر: ${article.sourceName}",
                    style = MaterialTheme.typography.labelLarge,
                    color = NegmCrimson
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "الرابط الثابت: ${article.permanentLink()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Action Toolbar: Share (with watermarked image), Copy Link, Save
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onShareArticle(article) },
                        colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_share_btn")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("مشاركة", color = NegmWhite, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onToggleBookmark(article) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (isBookmarked) NegmCrimson else MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_save_btn")
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = null,
                            tint = if (isBookmarked) NegmCrimson else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBookmarked) "محفوظ" else "حفظ", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onCopyLink(article) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("detail_copy_link_btn")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "نسخ الرابط", modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Summary & Full Content
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (article.summary.isNotBlank()) {
                            Text(
                                text = article.summary,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        }
                        Text(
                            text = article.content,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Original Source Link & Attribution
            if (article.sourceUrl.isNotBlank()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "المصدر الأصلي: ${article.sourceName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (showFullSourceNotice) "إخفاء" else "عرض المزيد",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NegmCrimson,
                                    modifier = Modifier.clickable { showFullSourceNotice = !showFullSourceNotice }
                                )
                            }
                            if (showFullSourceNotice) {
                                Text(
                                    text = "تلتزم نجم نيوز بنشر ملخصات أصلية وتوجيه القارئ مباشرةً إلى رابط المصدر الموثوق للاطلاع على التغطية الكاملة.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = {
                                    runCatching { uriHandler.openUri(article.sourceUrl) }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, NegmCrimson),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_original_source_btn")
                            ) {
                                Icon(Icons.Default.OpenInNew, contentDescription = null, tint = NegmCrimson)
                                Spacer(Modifier.width(8.dp))
                                Text("فتح رابط المصدر الأصلي", color = NegmCrimson, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Additional Gallery Images
            if (article.additionalImages.isNotEmpty()) {
                item {
                    SectionHeaderRow(title = "صور إضافية")
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(article.additionalImages) { extraImg ->
                            NegmNewsImage(
                                imageUrl = extraImg,
                                contentDescription = "${article.title} - صورة إضافية",
                                showWatermarkChip = true,
                                modifier = Modifier
                                    .size(width = 220.dp, height = 140.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                    }
                }
            }

            // Keywords / Tags
            if (article.tags.isNotEmpty()) {
                item {
                    SectionHeaderRow(title = "الكلمات المفتاحية")
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        article.tags.forEach { tag ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Comments (when enabled and not an external wire item)
            if (commentsEnabled && !article.isExternalWire) {
                item {
                    SectionHeaderRow(title = "التعليقات", badge = "${comments.size}")
                    Spacer(Modifier.height(8.dp))
                    if (session != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = commentDraft,
                                onValueChange = { commentDraft = it },
                                placeholder = { Text("أضف تعليقك...") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            IconButton(
                                onClick = {
                                    if (commentDraft.isNotBlank()) {
                                        onSubmitComment(article.id, commentDraft) {
                                            commentDraft = ""
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إرسال التعليق", tint = NegmCrimson)
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = onNavigateToLogin,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("سجّل الدخول عبر Google للمشاركة في التعليقات")
                        }
                    }
                }

                items(comments, key = { it.id }) { comment ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = comment.authorName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NegmCrimson
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = comment.text,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            if (session?.isAdminVerified == true || session?.uid == comment.userId) {
                                IconButton(onClick = { onDeleteComment(article.id, comment.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف التعليق", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }

            // Related Articles
            if (relatedArticles.isNotEmpty()) {
                item {
                    SectionHeaderRow(title = "أخبار ذات صلة")
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(relatedArticles, key = { "rel_${it.id}" }) { rel ->
                            NewsHorizontalCard(
                                article = rel,
                                onClick = { onOpenArticle(rel) }
                            )
                        }
                    }
                }
            }
        }
    }
}
