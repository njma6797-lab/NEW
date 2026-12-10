package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.NewsArticle
import com.example.data.model.NewsCategory
import com.example.data.model.localizedName
import com.example.ui.components.EmptyNewsState
import com.example.ui.components.NewsHeroCard
import com.example.ui.components.NewsHorizontalCard
import com.example.ui.components.NewsListCard
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.SkeletonNewsLoader
import com.example.ui.navigation.NegmRoutes
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalNegmStrings
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmLiveEmerald
import com.example.ui.theme.NegmWhite
import com.example.util.DateFormatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    publishedNews: List<NewsArticle>,
    todayTop50News: List<NewsArticle>,
    mostReadNews: List<NewsArticle>,
    categories: List<NewsCategory>,
    bookmarkedIds: Set<String>,
    isRefreshing: Boolean,
    isFirebaseConfigured: Boolean,
    lastSyncEpochMs: Long = 0L,
    notificationsPermissionGranted: Boolean = true,
    onRequestNotificationPermission: () -> Unit = {},
    onRefresh: () -> Unit,
    onNavigate: (String) -> Unit,
    onOpenArticle: (NewsArticle) -> Unit,
    onToggleBookmark: (NewsArticle) -> Unit,
    onShareArticle: (NewsArticle) -> Unit
) {
    val lang = LocalAppLanguage.current
    val strings = LocalNegmStrings.current
    var selectedCategoryId by remember { mutableStateOf("all") }

    val filteredFeed = remember(publishedNews, selectedCategoryId) {
        when (selectedCategoryId) {
            "all" -> publishedNews
            "breaking" -> publishedNews.filter { it.breaking || it.categoryId == "breaking" }
            else -> publishedNews.filter { it.categoryId == selectedCategoryId }
        }
    }
    val heroArticle = filteredFeed.firstOrNull { it.pinned } ?: filteredFeed.firstOrNull()
    val breakingSection = publishedNews.filter { it.breaking || it.categoryId == "breaking" }.take(6)
    val latestSection = filteredFeed.filter { it.id != heroArticle?.id }.take(8)
    val popularSection = mostReadNews.take(6)

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp)
                    .testTag("home_feed_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                        modifier = Modifier.testTag("online_live_status_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .background(NegmLiveEmerald, CircleShape)
                                )
                                Column {
                                    Text(
                                        text = if (isFirebaseConfigured) {
                                            strings.liveOnlineBannerTitle
                                        } else {
                                            strings.liveOnlineBannerFallbackTitle
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val syncLabel = if (lastSyncEpochMs > 0L) {
                                        if (strings.isEnglish) {
                                            "Updated: ${DateFormatters.formatRelative(lastSyncEpochMs, lang)} • ${todayTop50News.size} today"
                                        } else {
                                            "آخر تحديث: ${DateFormatters.formatRelative(lastSyncEpochMs, lang)} • اليوم ${todayTop50News.size} خبرًا"
                                        }
                                    } else {
                                        strings.syncEvery15MinSubtitle
                                    }
                                    Text(
                                        text = syncLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clickable(enabled = !isRefreshing, onClick = onRefresh)
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .testTag("home_refresh_now_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = strings.refresh,
                                    tint = NegmCrimson,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isRefreshing) strings.refreshing else strings.refresh,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NegmCrimson,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // 24/7 Live News TV & Video Reports Banner
                item {
                    Surface(
                        color = NegmCrimson.copy(alpha = 0.13f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, NegmCrimson.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigate(NegmRoutes.LIVE) }
                            .testTag("home_live_tv_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    color = NegmCrimson,
                                    shape = CircleShape,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.LiveTv,
                                            contentDescription = strings.navLive,
                                            tint = NegmWhite,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = strings.live247BannerTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = strings.live247BannerSubtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                color = NegmCrimson,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = strings.watchNow,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = NegmWhite,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                if (!notificationsPermissionGranted) {
                    item {
                        Surface(
                            color = NegmCrimson.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, NegmCrimson.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_notification_permission_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.NotificationsActive,
                                        contentDescription = null,
                                        tint = NegmCrimson,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column {
                                        Text(
                                            text = if (strings.isEnglish)
                                                "Enable Breaking News Picture Alerts (15 min)"
                                            else
                                                "تفعيل إشعارات آخر خبر بالصورة كل 15 دقيقة",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (strings.isEnglish)
                                                "Allow alerts to receive breaking news with headline photos."
                                            else
                                                "اسمح بالإشعارات لتصلك الأخبار العاجلة بصورتها فور تحديثها.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Button(
                                    onClick = onRequestNotificationPermission,
                                    colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("home_enable_notifications_btn")
                                ) {
                                    Text(
                                        if (strings.isEnglish) "Allow" else "السماح",
                                        color = NegmWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick Category Filter Bar
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("home_categories_row")
                    ) {
                        item(key = "cat_all") {
                            val isSelected = selectedCategoryId == "all"
                            Surface(
                                color = if (isSelected) NegmCrimson else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) NegmCrimson else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .clickable { selectedCategoryId = "all" }
                                    .testTag("home_cat_chip_all")
                            ) {
                                Text(
                                    text = strings.allLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) NegmWhite else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                        items(categories, key = { it.id }) { cat ->
                            val isSelected = selectedCategoryId == cat.id
                            Surface(
                                color = if (isSelected) NegmCrimson else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) NegmCrimson else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .clickable {
                                        selectedCategoryId = if (isSelected) "all" else cat.id
                                    }
                                    .testTag("home_cat_chip_${cat.id}")
                            ) {
                                Text(
                                    text = cat.localizedName(lang),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) NegmWhite else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                if (isRefreshing && publishedNews.isEmpty()) {
                    item { SkeletonNewsLoader() }
                } else if (filteredFeed.isEmpty()) {
                    item {
                        val activeCatName = categories.firstOrNull { it.id == selectedCategoryId }?.localizedName(lang)
                        EmptyNewsState(
                            title = if (activeCatName != null) {
                                if (strings.isEnglish) "No stories in $activeCatName right now" else "لا توجد أخبار في قسم $activeCatName حالياً"
                            } else {
                                if (strings.isEnglish) "No stories loaded yet" else "لا توجد أخبار منشورة حالياً"
                            },
                            subtitle = if (activeCatName != null) {
                                if (strings.isEnglish) "Tap All to see every section or open the category page." else "اضغط على «الكل» لعرض جميع الأخبار أو افتح صفحة القسم."
                            } else {
                                if (strings.isEnglish) "Pull down to refresh live news agencies or publish from Owner Dashboard." else "اسحب للتحديث لجلب أحدث الأخبار من المصادر الموثوقة، أو قم بنشر أخبار جديدة من لوحة تحكم المالك."
                            },
                            actionLabel = if (selectedCategoryId != "all") strings.allLabel else strings.refresh,
                            onActionClick = {
                                if (selectedCategoryId != "all") selectedCategoryId = "all" else onRefresh()
                            }
                        )
                    }
                } else {
                    if (heroArticle != null) {
                        item {
                            NewsHeroCard(
                                article = heroArticle,
                                isBookmarked = heroArticle.id in bookmarkedIds,
                                onClick = { onOpenArticle(heroArticle) },
                                onBookmarkClick = { onToggleBookmark(heroArticle) },
                                onShareClick = { onShareArticle(heroArticle) }
                            )
                        }
                    }

                    if (breakingSection.isNotEmpty() && selectedCategoryId == "all") {
                        item {
                            SectionHeaderRow(
                                title = strings.breakingNewsTitle,
                                badge = "${breakingSection.size}",
                                onMoreClick = { onNavigate(NegmRoutes.BREAKING) }
                            )
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(breakingSection, key = { "brk_${it.id}" }) { article ->
                                    NewsHorizontalCard(
                                        article = article,
                                        onClick = { onOpenArticle(article) }
                                    )
                                }
                            }
                        }
                    }

                    if (latestSection.isNotEmpty()) {
                        val selectedCat = categories.firstOrNull { it.id == selectedCategoryId }
                        item {
                            SectionHeaderRow(
                                title = selectedCat?.localizedName(lang) ?: strings.latestNewsTitle,
                                onMoreClick = {
                                    if (selectedCat != null) {
                                        onNavigate(NegmRoutes.categoryDetail(selectedCat.id))
                                    } else {
                                        onNavigate(NegmRoutes.LATEST)
                                    }
                                }
                            )
                        }
                        items(latestSection.take(6), key = { "latest_${it.id}" }) { article ->
                            NewsListCard(
                                article = article,
                                isBookmarked = article.id in bookmarkedIds,
                                onClick = { onOpenArticle(article) },
                                onBookmarkClick = { onToggleBookmark(article) },
                                onShareClick = { onShareArticle(article) }
                            )
                        }
                    }

                    item {
                        SectionHeaderRow(
                            title = strings.todayTop50Title,
                            badge = if (strings.isEnglish) "${todayTop50News.size} / 50" else "متاح ${todayTop50News.size} من 50",
                            onMoreClick = { onNavigate(NegmRoutes.TODAY) }
                        )
                    }
                    if (todayTop50News.isEmpty()) {
                        item {
                            EmptyNewsState(
                                title = if (strings.isEnglish) "No stories published today yet (0 / 50)" else "لا توجد أخبار منشورة اليوم بعد (0 من 50)",
                                subtitle = if (strings.isEnglish) "This feed tracks real articles published today without placeholders." else "يعرض هذا القسم آخر 50 خبرًا منشورًا فعليًا خلال اليوم دون اختلاق أي أخبار.",
                                actionLabel = strings.latestNewsTitle,
                                onActionClick = { onNavigate(NegmRoutes.LATEST) }
                            )
                        }
                    } else {
                        items(todayTop50News.take(6), key = { "today_${it.id}" }) { article ->
                            NewsListCard(
                                article = article,
                                isBookmarked = article.id in bookmarkedIds,
                                onClick = { onOpenArticle(article) },
                                onBookmarkClick = { onToggleBookmark(article) },
                                onShareClick = { onShareArticle(article) }
                            )
                        }
                        item {
                            Button(
                                onClick = { onNavigate(NegmRoutes.TODAY) },
                                colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (strings.isEnglish)
                                        "View All Today's Stories (${todayTop50News.size})"
                                    else
                                        "عرض كافة أخبار اليوم (${todayTop50News.size})",
                                    color = NegmWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (popularSection.isNotEmpty()) {
                        item {
                            SectionHeaderRow(
                                title = strings.mostReadTitle,
                                onMoreClick = { onNavigate(NegmRoutes.POPULAR) }
                            )
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(popularSection, key = { "pop_${it.id}" }) { article ->
                                    NewsHorizontalCard(
                                        article = article,
                                        onClick = { onOpenArticle(article) }
                                    )
                                }
                            }
                        }
                    }

                    val editorialCategoryIds = listOf(
                        "local", "world", "politics", "economy",
                        "tech", "sports", "art", "accidents", "variety"
                    )
                    editorialCategoryIds.forEach { catId ->
                        val catObj = categories.firstOrNull { it.id == catId } ?: return@forEach
                        val catName = catObj.localizedName(lang)
                        val catArticles = publishedNews.filter { it.categoryId == catId }.take(5)
                        item(key = "sec_$catId") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SectionHeaderRow(
                                    title = catName,
                                    badge = if (catArticles.isNotEmpty()) "${catArticles.size}" else null,
                                    onMoreClick = { onNavigate(NegmRoutes.categoryDetail(catId)) }
                                )
                                if (catArticles.isNotEmpty()) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        items(catArticles, key = { "cat_${catId}_${it.id}" }) { article ->
                                            NewsHorizontalCard(
                                                article = article,
                                                onClick = { onOpenArticle(article) }
                                            )
                                        }
                                    }
                                } else {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onNavigate(NegmRoutes.categoryDetail(catId)) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (strings.isEnglish)
                                                    "No stories in $catName right now"
                                                else
                                                    "لا توجد أخبار منشورة في قسم $catName حالياً",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = strings.readMore,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = NegmCrimson
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

