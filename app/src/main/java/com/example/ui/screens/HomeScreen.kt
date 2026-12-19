package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.local.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.NewsArticle
import com.example.data.model.NewsCategory
import com.example.data.model.hasNewerUpdate
import com.example.data.model.localizedName
import com.example.ui.components.EmptyNewsState
import com.example.ui.components.NegmAppUpdateBanner
import com.example.ui.components.NegmNewsImage
import com.example.ui.components.NewsHeroCard
import com.example.ui.components.NewsHorizontalCard
import com.example.ui.components.NewsListCard
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.SkeletonNewsLoader
import com.example.ui.navigation.NegmRoutes
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalNegmStrings
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmCyanAccent
import com.example.ui.theme.NegmGoldAccent
import com.example.ui.theme.NegmLiveEmerald
import com.example.ui.theme.NegmSapphire
import com.example.ui.theme.NegmWhite
import com.example.ui.viewmodel.SUPPORTED_WEATHER_CITIES
import com.example.ui.viewmodel.WeatherState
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
    isOwnerStaff: Boolean = false,
    weatherState: WeatherState = WeatherState(),
    appSettings: AppSettings = AppSettings(),
    currentVersionCode: Int = BuildConfig.VERSION_CODE,
    dismissedUpdateVersionCode: Int = 0,
    onSelectWeatherCity: (String) -> Unit = {},
    onRefreshWeather: () -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    onDownloadAppUpdate: (String) -> Unit = {},
    onDismissUpdateBanner: (Int) -> Unit = {},
    onRefresh: () -> Unit,
    onNavigate: (String) -> Unit,
    onOpenArticle: (NewsArticle) -> Unit,
    onToggleBookmark: (NewsArticle) -> Unit,
    onShareArticle: (NewsArticle) -> Unit,
    onFacebookPost: (NewsArticle) -> Unit = {},
    onCopyArticleLink: (NewsArticle) -> Unit = {},
    onWhatsAppShare: (NewsArticle) -> Unit = {},
    onOpenOwnerProfile: () -> Unit = {}
) {
    val lang = LocalAppLanguage.current
    val strings = LocalNegmStrings.current
    var selectedCategoryId by remember { mutableStateOf("all") }
    var weatherMenuExpanded by remember { mutableStateOf(false) }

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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 0. BROADCAST NEWSROOM MASTHEAD + LIVE WEATHER FORECAST CARD
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            shadowElevation = 2.dp,
                            border = BorderStroke(1.dp, NegmCrimson.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_newsroom_masthead")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                NegmCrimson.copy(alpha = 0.14f),
                                                MaterialTheme.colorScheme.surface,
                                                NegmGoldAccent.copy(alpha = 0.08f)
                                            )
                                        )
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        color = NegmCrimson,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = if (strings.isEnglish) "ON AIR" else "على الهواء",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = NegmWhite,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = if (strings.isEnglish) {
                                            "NEGM NEWSROOM • Global Desk & Library"
                                        } else {
                                            "غرفة أخبار ومكتبة نجم نيوز • بث إخباري 24 ساعة"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    color = NegmGoldAccent.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(0.8.dp, NegmGoldAccent.copy(alpha = 0.7f))
                                ) {
                                    Text(
                                        text = "${publishedNews.size} ${strings.publishedTodaySuffix}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = NegmGoldAccent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        // Live Regional Weather Forecast Card
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            shadowElevation = 2.dp,
                            border = BorderStroke(0.9.dp, NegmCyanAccent.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("weather_header_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.clickable { onRefreshWeather() }
                                ) {
                                    Text(
                                        text = weatherState.iconEmoji(),
                                        style = MaterialTheme.typography.headlineSmall
                                    )
                                    Column {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = weatherState.tempC?.let { "$it°C" } ?: "--°C",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = NegmGoldAccent
                                            )
                                            Text(
                                                text = "• ${weatherState.conditionLabel(lang == AppLanguage.EN)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = if (strings.isEnglish) "Live Regional Weather Desk" else "نشرة الطقس الإقليمية المباشرة",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Box {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier
                                            .clickable { weatherMenuExpanded = true }
                                            .testTag("weather_city_selector_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = if (lang == AppLanguage.EN) weatherState.cityNameEn else weatherState.cityNameAr,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Icon(
                                                imageVector = Icons.Default.ArrowDropDown,
                                                contentDescription = if (strings.isEnglish) "Select city" else "تغيير المدينة",
                                                tint = NegmCrimson,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = weatherMenuExpanded,
                                        onDismissRequest = { weatherMenuExpanded = false }
                                    ) {
                                        SUPPORTED_WEATHER_CITIES.forEach { city ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(if (lang == AppLanguage.EN) city.nameEn else city.nameAr)
                                                },
                                                onClick = {
                                                    weatherMenuExpanded = false
                                                    onSelectWeatherCity(city.key)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (appSettings.hasNewerUpdate(currentVersionCode) &&
                            dismissedUpdateVersionCode < appSettings.latestAppVersionCode
                        ) {
                            NegmAppUpdateBanner(
                                versionName = appSettings.latestAppVersionName.ifBlank { "${appSettings.latestAppVersionCode}.0" },
                                updateNotes = appSettings.latestAppUpdateNotes,
                                onDownloadClick = { onDownloadAppUpdate(appSettings.latestAppDownloadUrl) },
                                onDismissClick = { onDismissUpdateBanner(appSettings.latestAppVersionCode) }
                            )
                        }
                    }
                }

                // 1. FIRST: Editorial Category Desk Filter Bar
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("home_categories_row")
                    ) {
                        item(key = "cat_all") {
                            val isSelected = selectedCategoryId == "all"
                            Surface(
                                color = if (isSelected) NegmCrimson else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(10.dp),
                                shadowElevation = if (isSelected) 3.dp else 0.dp,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) NegmCrimson else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedCategoryId = "all" }
                                    .testTag("home_cat_chip_all")
                            ) {
                                Text(
                                    text = strings.allLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (isSelected) NegmWhite else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                        items(categories, key = { it.id }) { cat ->
                            val isSelected = selectedCategoryId == cat.id
                            Surface(
                                color = if (isSelected) NegmCrimson else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(10.dp),
                                shadowElevation = if (isSelected) 3.dp else 0.dp,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) NegmCrimson else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        selectedCategoryId = if (isSelected) "all" else cat.id
                                    }
                                    .testTag("home_cat_chip_${cat.id}")
                            ) {
                                Text(
                                    text = cat.localizedName(lang),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (isSelected) NegmWhite else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                // 2. SECOND: News-First Immersive Magazine Cover Hero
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
                                onShareClick = { onShareArticle(heroArticle) },
                                isOwnerStaff = isOwnerStaff,
                                onFacebookPostClick = { onFacebookPost(heroArticle) },
                                onCopyLinkClick = { onCopyArticleLink(heroArticle) },
                                onWhatsAppShareClick = { onWhatsAppShare(heroArticle) },
                                onOwnerClick = onOpenOwnerProfile
                            )
                        }
                    }
                }

                // 3. THIRD: 2-Column Split Bento Dashboard Row (Live Wire Status + 24/7 Live TV)
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Left Bento: Online Live Status & 15-min Auto-Sync
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("online_live_status_banner")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(NegmLiveEmerald, CircleShape)
                                    )
                                    Text(
                                        text = if (isFirebaseConfigured) {
                                            strings.liveOnlineBannerTitle
                                        } else {
                                            strings.liveOnlineBannerFallbackTitle
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                val syncLabel = if (lastSyncEpochMs > 0L) {
                                    if (strings.isEnglish) {
                                        "${DateFormatters.formatRelative(lastSyncEpochMs, lang)} • ${todayTop50News.size} today"
                                    } else {
                                        "آخر تحديث: ${DateFormatters.formatRelative(lastSyncEpochMs, lang)}"
                                    }
                                } else {
                                    strings.syncEvery15MinSubtitle
                                }
                                Text(
                                    text = syncLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(0.8.dp, NegmGoldAccent.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .clickable(enabled = !isRefreshing, onClick = onRefresh)
                                        .testTag("home_refresh_now_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = strings.refresh,
                                            tint = NegmGoldAccent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = if (isRefreshing) strings.refreshing else strings.refresh,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NegmGoldAccent,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        // Right Bento: 24/7 Live TV Quick Launch
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(0.9.dp, NegmCrimson.copy(alpha = 0.72f)),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onNavigate(NegmRoutes.LIVE) }
                                .testTag("home_live_tv_banner")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        color = NegmCrimson,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.LiveTv,
                                                contentDescription = strings.navLive,
                                                tint = NegmWhite,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = strings.live247BannerTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = strings.live247BannerSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    color = NegmCrimson,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = strings.watchNow,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = NegmWhite,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. FOURTH: Notification Permission Card (if ungranted)
                if (!notificationsPermissionGranted) {
                    item {
                        Surface(
                            color = NegmGoldAccent.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, NegmGoldAccent.copy(alpha = 0.55f)),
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
                                        tint = NegmGoldAccent,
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

                if (filteredFeed.isNotEmpty()) {
                    // 5. FIFTH: Today's Top 50 Numbered Editorial Digest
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
                        itemsIndexed(todayTop50News.take(5), key = { _, art -> "today_rank_${art.id}" }) { index, article ->
                            RankedEditorialDigestCard(
                                rank = index + 1,
                                article = article,
                                onClick = { onOpenArticle(article) }
                            )
                        }
                        item {
                            Button(
                                onClick = { onNavigate(NegmRoutes.TODAY) },
                                colors = ButtonDefaults.buttonColors(containerColor = NegmSapphire),
                                shape = RoundedCornerShape(14.dp),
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

                    // 6. SIXTH: Breaking News Immersive Poster Carousel
                    if (breakingSection.isNotEmpty() && selectedCategoryId == "all") {
                        item {
                            SectionHeaderRow(
                                title = strings.breakingNewsTitle,
                                badge = "${breakingSection.size}",
                                onMoreClick = { onNavigate(NegmRoutes.BREAKING) }
                            )
                            Spacer(Modifier.height(10.dp))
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

                    // 7. SEVENTH: Latest Wire Asymmetric Feed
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
                                onShareClick = { onShareArticle(article) },
                                isOwnerStaff = isOwnerStaff,
                                onFacebookPostClick = { onFacebookPost(article) },
                                onCopyLinkClick = { onCopyArticleLink(article) },
                                onWhatsAppShareClick = { onWhatsAppShare(article) },
                                onOwnerClick = onOpenOwnerProfile
                            )
                        }
                    }

                    // 8. EIGHTH: Most Read Trending Carousel
                    if (popularSection.isNotEmpty()) {
                        item {
                            SectionHeaderRow(
                                title = strings.mostReadTitle,
                                onMoreClick = { onNavigate(NegmRoutes.POPULAR) }
                            )
                            Spacer(Modifier.height(10.dp))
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

                    // 9. NINTH: Curated Editorial Category Spotlights
                    val editorialCategoryIds = listOf(
                        "politics", "world", "economy", "local",
                        "tech", "sports", "art", "accidents", "variety"
                    )
                    editorialCategoryIds.forEach { catId ->
                        val catObj = categories.firstOrNull { it.id == catId } ?: return@forEach
                        val catName = catObj.localizedName(lang)
                        val catArticles = publishedNews.filter { it.categoryId == catId }.take(5)
                        if (catArticles.isNotEmpty()) {
                            item(key = "sec_$catId") {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SectionHeaderRow(
                                        title = catName,
                                        badge = "${catArticles.size}",
                                        onMoreClick = { onNavigate(NegmRoutes.categoryDetail(catId)) }
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        items(catArticles, key = { "cat_${catId}_${it.id}" }) { article ->
                                            NewsHorizontalCard(
                                                article = article,
                                                onClick = { onOpenArticle(article) }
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

@Composable
private fun RankedEditorialDigestCard(
    rank: Int,
    article: NewsArticle,
    onClick: () -> Unit
) {
    val lang = LocalAppLanguage.current
    var visible by remember(article.id) { mutableStateOf(false) }
    LaunchedEffect(article.id) {
        visible = true
    }
    val enterAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = (260 + (rank * 55)).coerceAtMost(620)),
        label = "trending_fade_alpha"
    )
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = enterAlpha
                translationY = (1f - enterAlpha) * 16f
            }
            .clickable(onClick = onClick)
            .testTag("trending_digest_item_$rank"),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = if (rank <= 2) NegmCrimson else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(8.dp),
                border = if (rank <= 2) null else BorderStroke(0.8.dp, NegmGoldAccent.copy(alpha = 0.55f)),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = String.format("%02d", rank),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (rank <= 2) NegmWhite else NegmGoldAccent
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = article.categoryName,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = NegmGoldAccent,
                    maxLines = 1
                )
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = AmiriFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${article.sourceName} • ${DateFormatters.formatRelative(article.effectivePublishedMs(), lang)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            NegmNewsImage(
                imageUrl = article.imageUrl,
                contentDescription = article.title,
                showWatermarkChip = false,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
        }
    }
}
