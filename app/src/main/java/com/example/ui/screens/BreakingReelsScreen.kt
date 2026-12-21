package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AppLanguage
import com.example.data.model.NewsArticle
import com.example.data.model.VERIFIED_JOURNALIST_NAME
import com.example.ui.components.NegmNewsImage
import com.example.ui.theme.LocalNegmStrings
import com.example.ui.theme.LocalNeonAccentColor
import com.example.ui.theme.LocalNeonEffectsEnabled
import com.example.ui.theme.NegmLiveEmerald
import com.example.ui.theme.NegmNeonCrimson
import com.example.ui.theme.NegmNeonCyan
import com.example.ui.theme.NegmNeonGold
import com.example.ui.theme.NegmWhite
import com.example.util.DateFormatters

@Composable
fun BreakingReelsScreen(
    articles: List<NewsArticle>,
    favoriteCategoryIds: Set<String> = emptySet(),
    bookmarkedIds: Set<String> = emptySet(),
    isOwnerStaff: Boolean = false,
    onBack: () -> Unit,
    onOpenArticle: (NewsArticle) -> Unit,
    onToggleBookmark: (NewsArticle) -> Unit,
    onWhatsAppShare: (NewsArticle) -> Unit,
    onShareArticle: (NewsArticle) -> Unit,
    onCopyLink: (NewsArticle) -> Unit,
    onOpenFacebookStudio: (NewsArticle) -> Unit = {}
) {
    BackHandler(onBack = onBack)

    val strings = LocalNegmStrings.current
    val neonOn = LocalNeonEffectsEnabled.current
    val activeAccent = LocalNeonAccentColor.current
    var activeFilter by remember { mutableStateOf("all") }

    val feed = remember(articles, favoriteCategoryIds, activeFilter) {
        val base = when (activeFilter) {
            "urgent" -> articles.filter { it.breaking || it.categoryId == "breaking" }
            "for_you" -> if (favoriteCategoryIds.isNotEmpty()) {
                articles.sortedByDescending {
                    (if (it.categoryId in favoriteCategoryIds) 1_000_000L else 0L) +
                        (if (it.breaking) 250_000L else 0L) +
                        ((it.publishedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L) / 10_000L)
                }
            } else {
                articles.sortedByDescending { it.breaking || it.pinned }
            }
            else -> articles.sortedWith(
                compareByDescending<NewsArticle> { it.breaking || it.categoryId == "breaking" }
                    .thenByDescending { it.pinned }
                    .thenByDescending { it.publishedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
            )
        }
        base.ifEmpty { articles }
    }

    val pulseTransition = rememberInfiniteTransition(label = "reels_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(720, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "reels_dot"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF04060C))
            .testTag("breaking_reels_screen")
    ) {
        if (feed.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = activeAccent,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = if (strings.isEnglish) "No Breaking Reels Right Now" else "لا توجد ريلز أخبار عاجلة حالياً",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = NegmWhite
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.buttonColors(containerColor = activeAccent)
                ) {
                    Text(if (strings.isEnglish) "Back Home" else "العودة للرئيسية", color = NegmWhite)
                }
            }
        } else {
            val pagerState = rememberPagerState(pageCount = { feed.size })

            VerticalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("breaking_reels_pager")
            ) { page ->
                val article = feed[page]
                val isSaved = article.id in bookmarkedIds
                val isBreaking = article.breaking || article.categoryId == "breaking"

                Box(modifier = Modifier.fillMaxSize()) {
                    // Full-bleed background news visual
                    NegmNewsImage(
                        imageUrl = article.imageUrl,
                        contentDescription = article.title,
                        modifier = Modifier.fillMaxSize(),
                        showWatermarkChip = false
                    )

                    // Obsidian cinematic vignette + neon bottom aura
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xAA04060C),
                                        Color(0x2804060C),
                                        Color(0x6604060C),
                                        Color(0xE804060C),
                                        Color(0xF804060C)
                                    )
                                )
                            )
                    )

                    // Right-side floating neon glass action rail
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .navigationBarsPadding()
                            .padding(end = 14.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ReelActionButton(
                            icon = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            label = if (isSaved) (if (strings.isEnglish) "Saved" else "محفوظ") else (if (strings.isEnglish) "Save" else "حفظ"),
                            tint = if (isSaved) NegmNeonGold else NegmWhite,
                            accent = NegmNeonGold,
                            testTag = "reels_bookmark_btn",
                            onClick = { onToggleBookmark(article) }
                        )
                        ReelActionButton(
                            icon = Icons.Default.Chat,
                            label = if (strings.isEnglish) "WhatsApp" else "واتساب",
                            tint = NegmLiveEmerald,
                            accent = NegmLiveEmerald,
                            testTag = "reels_whatsapp_btn",
                            onClick = { onWhatsAppShare(article) }
                        )
                        ReelActionButton(
                            icon = Icons.Default.Share,
                            label = if (strings.isEnglish) "Share" else "مشاركة",
                            tint = NegmNeonCyan,
                            accent = NegmNeonCyan,
                            testTag = "reels_share_btn",
                            onClick = { onShareArticle(article) }
                        )
                        ReelActionButton(
                            icon = Icons.Default.ContentCopy,
                            label = if (strings.isEnglish) "Copy" else "نسخ",
                            tint = NegmWhite,
                            accent = activeAccent,
                            testTag = "reels_copy_link_btn",
                            onClick = { onCopyLink(article) }
                        )
                        if (isOwnerStaff) {
                            ReelActionButton(
                                icon = Icons.Default.AutoAwesome,
                                label = if (strings.isEnglish) "FB Neon" else "بوستر",
                                tint = NegmNeonGold,
                                accent = activeAccent,
                                testTag = "reels_fb_studio_btn",
                                onClick = { onOpenFacebookStudio(article) }
                            )
                        }
                    }

                    // Bottom glass breaking card
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(start = 16.dp, end = 86.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isBreaking) {
                                Surface(
                                    color = NegmNeonCrimson,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.shadow(
                                        elevation = if (neonOn) 10.dp else 0.dp,
                                        shape = RoundedCornerShape(999.dp),
                                        ambientColor = NegmNeonCrimson,
                                        spotColor = NegmNeonCrimson
                                    )
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(NegmWhite.copy(alpha = pulseAlpha))
                                        )
                                        Text(
                                            text = if (strings.isEnglish) "BREAKING" else "عاجل الآن",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = NegmWhite
                                        )
                                    }
                                }
                            }
                            Surface(
                                color = Color(0x990D1426),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(0.9.dp, NegmNeonCyan.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = article.categoryName.ifBlank { if (strings.isEnglish) "News" else "أخبار" },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = NegmNeonCyan,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = article.title,
                            style = MaterialTheme.typography.headlineSmall.copy(lineHeight = 32.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = NegmWhite,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("reels_headline_text")
                        )

                        if (article.summary.isNotBlank() && article.summary != article.title) {
                            Text(
                                text = article.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFD6E0F5),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = null,
                                tint = NegmNeonGold,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "${VERIFIED_JOURNALIST_NAME} • ${
                                    DateFormatters.formatRelative(
                                        article.publishedAt?.toDate()?.time ?: article.createdAt?.toDate()?.time ?: 0L,
                                        if (strings.isEnglish) AppLanguage.EN else AppLanguage.AR
                                    )
                                }",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFBAC6E0),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onOpenArticle(article) },
                                colors = ButtonDefaults.buttonColors(containerColor = activeAccent),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("reels_read_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = NegmWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.size(6.dp))
                                Text(
                                    text = if (strings.isEnglish) "Read Full Story" else "اقرأ التفاصيل",
                                    fontWeight = FontWeight.ExtraBold,
                                    color = NegmWhite
                                )
                            }

                            if (page == 0 && feed.size > 1) {
                                Surface(
                                    color = Color(0x660A1020),
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(0.8.dp, NegmWhite.copy(alpha = 0.25f))
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowUp,
                                            contentDescription = null,
                                            tint = NegmWhite,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (strings.isEnglish) "Swipe" else "اسحب",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NegmWhite
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Page counter pill
                    Surface(
                        color = Color(0x99060A14),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(0.9.dp, activeAccent.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .statusBarsPadding()
                            .padding(top = 12.dp, end = 14.dp)
                    ) {
                        Text(
                            text = "${page + 1} / ${feed.size}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = NegmWhite,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Floating top bar: Neon Back + filter pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 12.dp, end = 76.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = Color(0xAA080D1A),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, activeAccent.copy(alpha = 0.78f))
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(44.dp)
                        .testTag("reels_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = if (strings.isEnglish) "Back" else "رجوع",
                        tint = NegmWhite
                    )
                }
            }

            val filterOptions = listOf(
                "all" to (if (strings.isEnglish) "All" else "الكل"),
                "urgent" to (if (strings.isEnglish) "Breaking" else "عاجل"),
                "for_you" to (if (strings.isEnglish) "For You" else "لك")
            )
            filterOptions.forEach { (key, label) ->
                val selected = activeFilter == key
                Surface(
                    color = if (selected) activeAccent else Color(0xAA080D1A),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(
                        if (selected) 1.2.dp else 0.8.dp,
                        if (selected) NegmWhite.copy(alpha = 0.65f) else NegmWhite.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { activeFilter = key }
                        .testTag("reels_filter_$key")
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = NegmWhite,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ReelActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .semantics { contentDescription = label }
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color(0xB8080D1C))
                .border(1.1.dp, accent.copy(alpha = 0.72f), CircleShape)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = NegmWhite,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}
