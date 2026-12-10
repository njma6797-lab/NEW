package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.ArticleComment
import com.example.data.model.ArticleStatus
import com.example.data.model.AuthUserSession
import com.example.data.model.BreakingNewsItem
import com.example.data.model.CategoryAnalyticsPoint
import com.example.data.model.ContactMessage
import com.example.data.model.NewsArticle
import com.example.data.model.NewsCategory
import com.example.data.model.OWNER_EMAIL
import com.example.ui.components.CategoryAnalyticsChartCard
import com.example.ui.components.EmptyNewsState
import com.example.ui.components.SectionHeaderRow
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmLiveEmerald
import com.example.ui.theme.NegmWhite
import com.example.util.DateFormatters

@Composable
fun AdminDashboardScreen(
    session: AuthUserSession?,
    allNews: List<NewsArticle>,
    categoryAnalytics: List<CategoryAnalyticsPoint> = emptyList(),
    breakingItems: List<BreakingNewsItem>,
    categories: List<NewsCategory>,
    allComments: List<ArticleComment> = emptyList(),
    contactMessages: List<ContactMessage>,
    appSettings: AppSettings,
    isSyncingToCloud: Boolean,
    onSyncWireToCloud: () -> Unit,
    onAddNews: () -> Unit,
    onEditNews: (String) -> Unit,
    onDeleteNews: (String) -> Unit,
    onChangeStatus: (NewsArticle, ArticleStatus) -> Unit,
    onTogglePinned: (NewsArticle) -> Unit,
    onToggleBreaking: (NewsArticle) -> Unit,
    onSaveBreakingItem: (String?, String, String, Boolean, Long) -> Unit,
    onDeleteBreakingItem: (String) -> Unit,
    onSaveCategory: (String, String, Long, Boolean) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onSendNotification: (String, String, String, String, String) -> Unit,
    onModerateCommentStatus: (String, String) -> Unit = { _, _ -> },
    onDeleteComment: (String) -> Unit = {},
    onDeleteContactMessage: (String) -> Unit,
    onSaveAppSettings: (Boolean, Boolean, String) -> Unit
) {
    if (session?.isAdminVerified != true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            EmptyNewsState(
                title = "وصول مقيد — للمالك فقط",
                subtitle = "لوحة التحكم متاحة حصرياً للحساب الموثق $OWNER_EMAIL عبر نظام الصلاحيات المحمي في Firebase."
            )
        }
        return
    }

    val tabs = listOf(
        "الأخبار",
        "الشريط العاجل",
        "الأقسام",
        "الإشعارات",
        "التعليقات (${allComments.size})",
        "الرسائل (${contactMessages.size})",
        "الإعدادات"
    )
    var selectedTab by remember { mutableIntStateOf(0) }
    var commentStatusFilter by remember { mutableStateOf("all") }

    val totalViews = categoryAnalytics.sumOf { it.readsCount }.takeIf { it > 0L } ?: allNews.sumOf { it.viewsCount }
    val totalInteractions = categoryAnalytics.sumOf { it.interactionsCount }
    val publishedCount = allNews.count { it.status == ArticleStatus.PUBLISHED.wireValue }
    val draftsCount = allNews.count { it.status == ArticleStatus.DRAFT.wireValue }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 900.dp)
                .testTag("admin_dashboard_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "لوحة تحكم المالك",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "المسؤول الموثق: ${session.email}",
                            style = MaterialTheme.typography.labelMedium,
                            color = NegmLiveEmerald
                        )
                    }
                    Button(
                        onClick = onAddNews,
                        colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("admin_add_news_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = NegmWhite)
                        Spacer(Modifier.width(4.dp))
                        Text("إضافة خبر", color = NegmWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Stats row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminStatCard("المنشورة", "$publishedCount", Modifier.weight(1f))
                    AdminStatCard("القراءات", "$totalViews", Modifier.weight(1f))
                    AdminStatCard("التفاعلات", "$totalInteractions", Modifier.weight(1f))
                    AdminStatCard("المسودات", "$draftsCount", Modifier.weight(1f))
                }
            }

            // Cloud RSS Wire Sync Action
            item {
                OutlinedButton(
                    onClick = onSyncWireToCloud,
                    enabled = !isSyncingToCloud,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NegmCrimson),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_sync_wire_cloud_btn")
                ) {
                    if (isSyncingToCloud) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = NegmCrimson, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("جاري جلب ومزامنة أخبار الوكالات إلى Firebase...", color = NegmCrimson)
                    } else {
                        Icon(Icons.Default.CloudSync, contentDescription = null, tint = NegmCrimson)
                        Spacer(Modifier.width(8.dp))
                        Text("مزامنة أخبار الوكالات الرسمية إلى السحابة (Firebase)", color = NegmCrimson, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Section Switcher
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tabs.size) { index ->
                        FilterChip(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            label = { Text(tabs[index]) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NegmCrimson,
                                selectedLabelColor = NegmWhite
                            )
                        )
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    item {
                        CategoryAnalyticsChartCard(data = categoryAnalytics)
                    }
                    item { SectionHeaderRow(title = "إدارة الأخبار (${allNews.size})") }
                    if (allNews.isEmpty()) {
                        item {
                            EmptyNewsState(
                                title = "لا توجد أخبار سحابية بعد",
                                subtitle = "أضف خبراً تحريرياً جديداً أو اضغط على زر المزامنة السحابية أعلاه لنشر أحدث أخبار الوكالات في Firebase.",
                                actionLabel = "إضافة خبر جديد",
                                onActionClick = onAddNews
                            )
                        }
                    } else {
                        items(allNews, key = { "adm_${it.id}" }) { article ->
                            AdminArticleRow(
                                article = article,
                                onEdit = { onEditNews(article.id) },
                                onDelete = { onDeleteNews(article.id) },
                                onTogglePublish = {
                                    val next = if (article.status == ArticleStatus.PUBLISHED.wireValue)
                                        ArticleStatus.PAUSED else ArticleStatus.PUBLISHED
                                    onChangeStatus(article, next)
                                },
                                onTogglePin = { onTogglePinned(article) },
                                onToggleBreaking = { onToggleBreaking(article) }
                            )
                        }
                    }
                }

                1 -> {
                    item {
                        BreakingNewsAdminSection(
                            breakingItems = breakingItems,
                            onSave = onSaveBreakingItem,
                            onDelete = onDeleteBreakingItem
                        )
                    }
                }

                2 -> {
                    item {
                        CategoriesAdminSection(
                            categories = categories,
                            onSaveCategory = onSaveCategory,
                            onDeleteCategory = onDeleteCategory
                        )
                    }
                }

                3 -> {
                    item {
                        NotificationsBroadcastSection(
                            categories = categories,
                            onSend = onSendNotification
                        )
                    }
                }

                4 -> {
                    item {
                        SectionHeaderRow(title = "إدارة ومراجعة التعليقات", badge = "${allComments.size}")
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("all" to "الكل", "approved" to "منشور", "hidden" to "مخفي").forEach { (key, label) ->
                                FilterChip(
                                    selected = commentStatusFilter == key,
                                    onClick = { commentStatusFilter = key },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NegmCrimson,
                                        selectedLabelColor = NegmWhite
                                    )
                                )
                            }
                        }
                    }
                    val filteredComments = if (commentStatusFilter == "all") allComments
                    else allComments.filter { it.status == commentStatusFilter }
                    if (filteredComments.isEmpty()) {
                        item {
                            EmptyNewsState(
                                title = "لا توجد تعليقات مطابقة",
                                subtitle = "ستظهر هنا جميع تعليقات وردود القراء للموافقة أو الإخفاء أو الحذف."
                            )
                        }
                    } else {
                        items(filteredComments, key = { "adm_cmt_${it.id}" }) { comment ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = comment.authorName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = NegmCrimson
                                        )
                                        Surface(
                                            color = if (comment.status == "approved") NegmLiveEmerald.copy(alpha = 0.2f)
                                            else MaterialTheme.colorScheme.errorContainer,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = if (comment.status == "approved") "منشور" else "مخفي",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (comment.status == "approved") NegmLiveEmerald else MaterialTheme.colorScheme.error,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (comment.newsTitle.isNotBlank()) {
                                        Text(
                                            text = "الخبر: ${comment.newsTitle}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                    Text(comment.text, style = MaterialTheme.typography.bodyMedium)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${comment.likesCount} إعجاب • ${DateFormatters.formatDateTime(comment.createdAt?.toDate()?.time ?: 0L)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row {
                                            IconButton(
                                                onClick = {
                                                    val next = if (comment.status == "approved") "hidden" else "approved"
                                                    onModerateCommentStatus(comment.id, next)
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = if (comment.status == "approved") Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                    contentDescription = "إظهار/إخفاء",
                                                    tint = NegmCrimson
                                                )
                                            }
                                            IconButton(onClick = { onDeleteComment(comment.id) }) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "حذف التعليق",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                5 -> {
                    item { SectionHeaderRow(title = "رسائل القرّاء الواردة", badge = "${contactMessages.size}") }
                    if (contactMessages.isEmpty()) {
                        item {
                            EmptyNewsState(
                                title = "صندوق الرسائل فارغ",
                                subtitle = "ستظهر هنا أي رسائل يرسلها القرّاء من صفحة تواصل معنا."
                            )
                        }
                    } else {
                        items(contactMessages, key = { "msg_${it.id}" }) { msg ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(msg.subject, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = "${msg.senderName} • ${msg.senderEmail}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NegmCrimson
                                            )
                                        }
                                        IconButton(onClick = { onDeleteContactMessage(msg.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف الرسالة", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                    Text(msg.message, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = DateFormatters.formatDateTime(msg.createdAt?.toDate()?.time ?: 0L),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                6 -> {
                    item {
                        PlatformSettingsAdminSection(
                            appSettings = appSettings,
                            allNews = allNews,
                            onSaveSettings = onSaveAppSettings
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = NegmCrimson, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AdminArticleRow(
    article: NewsArticle,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTogglePublish: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleBreaking: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = if (article.status == ArticleStatus.PUBLISHED.wireValue) NegmLiveEmerald.copy(alpha = 0.2f)
                    else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "${article.statusEnum().arabicLabel} • ${article.categoryName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (article.status == ArticleStatus.PUBLISHED.wireValue) NegmLiveEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = "${article.viewsCount} مشاهدة",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(article.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "تعديل", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    IconButton(onClick = onTogglePublish) {
                        Icon(
                            imageVector = if (article.status == ArticleStatus.PUBLISHED.wireValue) Icons.Default.PauseCircle else Icons.Default.PlayArrow,
                            contentDescription = "إيقاف/نشر",
                            tint = NegmCrimson
                        )
                    }
                    IconButton(onClick = onTogglePin) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = "تثبيت",
                            tint = if (article.pinned) NegmCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onToggleBreaking) {
                        Icon(
                            imageVector = Icons.Default.FlashOn,
                            contentDescription = "عاجل",
                            tint = if (article.breaking) NegmCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun BreakingNewsAdminSection(
    breakingItems: List<BreakingNewsItem>,
    onSave: (String?, String, String, Boolean, Long) -> Unit,
    onDelete: (String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var linkedNewsId by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeaderRow(title = "إدارة شريط الأخبار العاجلة")
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("نص الخبر العاجل") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = linkedNewsId,
            onValueChange = { linkedNewsId = it },
            label = { Text("معرّف الخبر المرتبط (اختياري)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Button(
            onClick = {
                if (title.trim().length >= 3) {
                    onSave(null, title, linkedNewsId, true, 1L)
                    title = ""
                    linkedNewsId = ""
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("نشر في الشريط العاجل", color = NegmWhite, fontWeight = FontWeight.Bold)
        }

        breakingItems.forEach { item ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (item.active) "نشط في الشريط" else "متوقف",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (item.active) NegmLiveEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = item.active,
                        onCheckedChange = { active -> onSave(item.id, item.title, item.newsId, active, item.priority) }
                    )
                    IconButton(onClick = { onDelete(item.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoriesAdminSection(
    categories: List<NewsCategory>,
    onSaveCategory: (String, String, Long, Boolean) -> Unit,
    onDeleteCategory: (String) -> Unit
) {
    var catId by remember { mutableStateOf("") }
    var catName by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeaderRow(title = "إدارة الأقسام")
        OutlinedTextField(
            value = catId,
            onValueChange = { catId = it },
            label = { Text("معرّف القسم بالإنجليزية (مثل: science)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = catName,
            onValueChange = { catName = it },
            label = { Text("اسم القسم بالعربية") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Button(
            onClick = {
                if (catName.isNotBlank()) {
                    onSaveCategory(catId.ifBlank { catName }, catName, (categories.size + 1).toLong(), true)
                    catId = ""
                    catName = ""
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("حفظ / إضافة قسم", color = NegmWhite, fontWeight = FontWeight.Bold)
        }

        categories.forEach { cat ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(cat.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("ID: ${cat.id}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDeleteCategory(cat.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationsBroadcastSection(
    categories: List<NewsCategory>,
    onSend: (String, String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var newsId by remember { mutableStateOf("") }
    var selectedTopic by remember { mutableStateOf("breaking_news") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeaderRow(title = "إرسال إشعار للمستخدمين")
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("عنوان الإشعار") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = body,
            onValueChange = { body = it },
            label = { Text("ملخص الخبر / نص الإشعار") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = newsId,
            onValueChange = { newsId = it },
            label = { Text("معرّف الخبر لفتحه عند الضغط (اختياري)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = selectedTopic == "breaking_news",
                    onClick = { selectedTopic = "breaking_news" },
                    label = { Text("عاجل للجميع") }
                )
            }
            items(categories) { cat ->
                val topic = "cat_${cat.id}"
                FilterChip(
                    selected = selectedTopic == topic,
                    onClick = { selectedTopic = topic },
                    label = { Text(cat.name) }
                )
            }
        }
        Button(
            onClick = {
                if (title.trim().length >= 2 && body.trim().length >= 2) {
                    onSend(title, body, newsId, selectedTopic.removePrefix("cat_"), selectedTopic)
                    title = ""
                    body = ""
                    newsId = ""
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Campaign, contentDescription = null, tint = NegmWhite)
            Spacer(Modifier.width(8.dp))
            Text("إرسال الإشعار الآن", color = NegmWhite, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PlatformSettingsAdminSection(
    appSettings: AppSettings,
    allNews: List<NewsArticle>,
    onSaveSettings: (Boolean, Boolean, String) -> Unit
) {
    var commentsEnabled by remember(appSettings) { mutableStateOf(appSettings.commentsEnabled) }
    var tickerEnabled by remember(appSettings) { mutableStateOf(appSettings.breakingTickerEnabled) }
    var aboutSummary by remember(appSettings) { mutableStateOf(appSettings.aboutSummary) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeaderRow(title = "إحصائيات المنصة والتحكم العام")
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("إجمالي الأخبار المسجلة: ${allNews.size}", style = MaterialTheme.typography.titleSmall)
                Text("إجمالي المشاهدات: ${allNews.sumOf { it.viewsCount }}", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تفعيل التعليقات على الأخبار")
                    Switch(checked = commentsEnabled, onCheckedChange = { commentsEnabled = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("إظهار شريط الأخبار العاجلة أسفل التطبيق")
                    Switch(checked = tickerEnabled, onCheckedChange = { tickerEnabled = it })
                }
                OutlinedTextField(
                    value = aboutSummary,
                    onValueChange = { aboutSummary = it },
                    label = { Text("نبذة عن نجم نيوز (صفحة من نحن)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { onSaveSettings(commentsEnabled, tickerEnabled, aboutSummary) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("حفظ إعدادات المنصة")
                }
            }
        }
    }
}
