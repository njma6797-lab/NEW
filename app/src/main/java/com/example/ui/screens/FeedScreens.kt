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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.NewsArticle
import com.example.data.model.NewsCategory
import com.example.data.model.localizedName
import com.example.ui.components.EmptyNewsState
import com.example.ui.components.NewsListCard
import com.example.ui.components.SectionHeaderRow
import com.example.ui.navigation.NegmRoutes
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalNegmStrings
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmCyanAccent
import com.example.ui.theme.NegmGoldAccent
import com.example.ui.theme.NegmLiveEmerald
import com.example.ui.theme.NegmSapphire
import com.example.ui.theme.NegmWhite

@Composable
fun ArticleFeedListScreen(
    title: String,
    subtitle: String? = null,
    articles: List<NewsArticle>,
    bookmarkedIds: Set<String>,
    emptyTitle: String,
    emptySubtitle: String,
    showLoadMore: Boolean = false,
    isOwnerStaff: Boolean = false,
    onLoadMore: () -> Unit = {},
    onOpenArticle: (NewsArticle) -> Unit,
    onToggleBookmark: (NewsArticle) -> Unit,
    onShareArticle: (NewsArticle) -> Unit,
    onFacebookPost: (NewsArticle) -> Unit = {},
    onCopyArticleLink: ((NewsArticle) -> Unit)? = null,
    onWhatsAppShare: ((NewsArticle) -> Unit)? = null,
    onOpenOwnerProfile: (() -> Unit)? = null
) {
    val strings = LocalNegmStrings.current
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .testTag("article_feed_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeaderRow(
                    title = title,
                    badge = "${articles.size}"
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (articles.isEmpty()) {
                item {
                    EmptyNewsState(
                        title = emptyTitle,
                        subtitle = emptySubtitle
                    )
                }
            } else {
                items(articles, key = { it.id }) { article ->
                    NewsListCard(
                        article = article,
                        isBookmarked = article.id in bookmarkedIds,
                        onClick = { onOpenArticle(article) },
                        onBookmarkClick = { onToggleBookmark(article) },
                        onShareClick = { onShareArticle(article) },
                        isOwnerStaff = isOwnerStaff,
                        onFacebookPostClick = { onFacebookPost(article) },
                        onCopyLinkClick = onCopyArticleLink?.let { cb -> { cb(article) } },
                        onWhatsAppShareClick = onWhatsAppShare?.let { cb -> { cb(article) } },
                        onOwnerClick = onOpenOwnerProfile
                    )
                }
                if (showLoadMore) {
                    item {
                        Button(
                            onClick = onLoadMore,
                            colors = ButtonDefaults.buttonColors(containerColor = NegmSapphire),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("load_more_news_btn")
                        ) {
                            Text(
                                text = strings.readMore,
                                color = NegmWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CategoriesScreen(
    categories: List<NewsCategory>,
    publishedNews: List<NewsArticle>,
    onNavigate: (String) -> Unit
) {
    val lang = LocalAppLanguage.current
    val strings = LocalNegmStrings.current
    val accentCycle = listOf(NegmCrimson, NegmCyanAccent, NegmSapphire, NegmGoldAccent, NegmLiveEmerald)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionHeaderRow(title = strings.categoriesTitle, badge = "${categories.size}")

            // Featured Bento Hub (3 quick highlight tiles)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = Color.Transparent,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(listOf(NegmCrimson, NegmGoldAccent)))
                        .clickable { onNavigate(NegmRoutes.TODAY) }
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Today, contentDescription = null, tint = NegmWhite, modifier = Modifier.size(20.dp))
                        Text(
                            text = strings.todayTop50Title,
                            color = NegmWhite,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    color = Color.Transparent,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(listOf(NegmSapphire, NegmCyanAccent)))
                        .clickable { onNavigate(NegmRoutes.POPULAR) }
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.TrendingUp, contentDescription = null, tint = NegmWhite, modifier = Modifier.size(20.dp))
                        Text(
                            text = strings.mostReadTitle,
                            color = NegmWhite,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("categories_grid")
            ) {
                itemsIndexed(categories, key = { _, it -> it.id }) { idx, cat ->
                    val count = publishedNews.count { it.categoryId == cat.id || (cat.id == "breaking" && it.breaking) }
                    val accent = accentCycle[idx % accentCycle.size]
                    val catIcon = categoryIconForId(cat.id)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigate(NegmRoutes.categoryDetail(cat.id)) }
                            .testTag("category_card_${cat.id}"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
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
                                Surface(
                                    color = accent.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(
                                        imageVector = catIcon,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier
                                            .padding(7.dp)
                                            .size(18.dp)
                                    )
                                }
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = accent
                                )
                            }
                            Text(
                                text = cat.localizedName(lang),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$count ${strings.publishedTodaySuffix}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun categoryIconForId(id: String): ImageVector = when (id) {
    "breaking" -> Icons.Default.Bolt
    "world" -> Icons.Default.Public
    "politics" -> Icons.Default.AccountBalance
    "economy" -> Icons.Default.TrendingUp
    "tech" -> Icons.Default.Computer
    "sports" -> Icons.Default.SportsSoccer
    "art" -> Icons.Default.Movie
    "accidents" -> Icons.Default.Warning
    "food" -> Icons.Default.Restaurant
    else -> Icons.Default.Newspaper
}
