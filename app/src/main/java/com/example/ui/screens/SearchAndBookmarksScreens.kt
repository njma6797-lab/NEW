package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.UserPreferences
import com.example.data.model.AppNotification
import com.example.data.model.AuthUserSession
import com.example.data.model.BookmarkItem
import com.example.data.model.NewsArticle
import com.example.data.model.NewsCategory
import com.example.ui.components.EmptyNewsState
import com.example.ui.components.NegmNewsImage
import com.example.ui.components.NewsListCard
import com.example.ui.components.SectionHeaderRow
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmWhite
import com.example.ui.viewmodel.SearchSortMode
import com.example.util.DateFormatters

@Composable
fun SearchScreen(
    allArticles: List<NewsArticle>,
    bookmarkedIds: Set<String>,
    searchProvider: (String, SearchSortMode) -> List<NewsArticle>,
    onOpenArticle: (NewsArticle) -> Unit,
    onToggleBookmark: (NewsArticle) -> Unit,
    onShareArticle: (NewsArticle) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(SearchSortMode.LATEST) }
    val results = remember(query, sortMode, allArticles) {
        searchProvider(query, sortMode)
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .testTag("search_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("ابحث بالعنوان، المحتوى، القسم أو الكلمات المفتاحية") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "مسح البحث")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_input_field")
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SearchSortMode.entries.forEach { mode ->
                        FilterChip(
                            selected = sortMode == mode,
                            onClick = { sortMode = mode },
                            label = { Text(mode.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NegmCrimson,
                                selectedLabelColor = NegmWhite
                            )
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "${results.size} نتيجة",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (results.isEmpty()) {
                item {
                    EmptyNewsState(
                        title = "لا توجد نتائج مطابقة",
                        subtitle = "جرّب البحث بكلمات مفتاحية أخرى أو اسم قسم مختلف."
                    )
                }
            } else {
                items(results, key = { "srch_${it.id}" }) { article ->
                    NewsListCard(
                        article = article,
                        isBookmarked = article.id in bookmarkedIds,
                        onClick = { onOpenArticle(article) },
                        onBookmarkClick = { onToggleBookmark(article) },
                        onShareClick = { onShareArticle(article) }
                    )
                }
            }
        }
    }
}

@Composable
fun BookmarksScreen(
    bookmarks: List<BookmarkItem>,
    publishedNews: List<NewsArticle>,
    session: AuthUserSession?,
    onOpenArticleById: (String) -> Unit,
    onRemoveBookmark: (BookmarkItem) -> Unit,
    onNavigateToSettings: () -> Unit
) {
    var selectedList by remember { mutableStateOf("الكل") }
    val lists = remember(bookmarks) {
        listOf("الكل") + bookmarks.map { it.listName.ifBlank { "المفضلة" } }.distinct()
    }
    val filtered = remember(bookmarks, selectedList) {
        if (selectedList == "الكل") bookmarks
        else bookmarks.filter { it.listName.ifBlank { "المفضلة" } == selectedList }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .testTag("bookmarks_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeaderRow(title = "المحفوظات والمفضلة", badge = "${bookmarks.size}")
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (session != null)
                                "تتم مزامنة محفوظاتك سحابياً مع حساب ${session.email}"
                            else
                                "المحفوظات محفوظة محلياً. سجّل الدخول بحساب Google لمزامنتها بين أجهزتك.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        if (session == null) {
                            Spacer(Modifier.widthIn(min = 8.dp))
                            OutlinedButton(onClick = onNavigateToSettings) {
                                Text("دخول")
                            }
                        }
                    }
                }
            }

            if (lists.size > 2) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(lists) { name ->
                            FilterChip(
                                selected = selectedList == name,
                                onClick = { selectedList = name },
                                label = { Text(name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NegmCrimson,
                                    selectedLabelColor = NegmWhite
                                )
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyNewsState(
                        title = "قائمة المحفوظات فارغة",
                        subtitle = "اضغط على أيقونة الحفظ داخل أي خبر لإضافته إلى مفضلتك وقراءته لاحقاً."
                    )
                }
            } else {
                items(filtered, key = { it.newsId }) { item ->
                    val matched = publishedNews.firstOrNull { it.id == item.newsId }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenArticleById(item.newsId) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NegmNewsImage(
                                imageUrl = matched?.imageUrl ?: item.imageUrl,
                                contentDescription = item.title,
                                showWatermarkChip = false,
                                modifier = Modifier
                                    .widthIn(min = 90.dp, max = 96.dp)
                                    .height(78.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${item.categoryName} • ${item.listName.ifBlank { "المفضلة" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NegmCrimson
                                )
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2
                                )
                                Text(
                                    text = item.sourceName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onRemoveBookmark(item) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "إزالة من المحفوظات",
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

@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    categories: List<NewsCategory>,
    preferences: UserPreferences,
    onToggleTopic: (String) -> Unit,
    onOpenNews: (String) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .testTag("notifications_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeaderRow(title = "الإشعارات والتنبيهات", badge = "${notifications.size}")
            }

            if (notifications.isEmpty()) {
                item {
                    EmptyNewsState(
                        title = "لا توجد إشعارات جديدة حالياً",
                        subtitle = "ستظهر هنا تنبيهات الأخبار العاجلة والتغطيات المهمة فور إرسالها."
                    )
                }
            } else {
                items(notifications, key = { it.id }) { notif ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (notif.newsId.isNotBlank()) onOpenNews(notif.newsId)
                            },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = NegmCrimson
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = notif.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = notif.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = DateFormatters.formatRelativeArabic(notif.createdAt?.toDate()?.time ?: 0L),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NegmCrimson
                                )
                            }
                        }
                    }
                }
            }

            item {
                SectionHeaderRow(title = "تنبيهات الأقسام المخصصة")
            }

            items(categories, key = { "notif_cat_${it.id}" }) { cat ->
                val topic = if (cat.id == "breaking") "breaking_news" else "cat_${cat.id}"
                val checked = preferences.subscribedTopics.contains(topic)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(cat.name, style = MaterialTheme.typography.titleSmall)
                        Switch(
                            checked = checked,
                            onCheckedChange = { onToggleTopic(topic) }
                        )
                    }
                }
            }
        }
    }
}
