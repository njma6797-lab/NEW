package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tag
import com.example.ui.components.NegmQrShareDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import com.example.data.repository.HistoricalEventItem
import com.example.data.repository.NegmLiveServicesRepository
import java.util.Calendar
import com.example.BuildConfig
import com.example.data.local.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.BreakingNewsItem
import com.example.data.model.NewsArticle
import com.example.data.model.NewsCategory
import com.example.data.model.NewsVideoItem
import com.example.data.model.localizedName
import com.example.ui.components.BreakingNewsTicker
import com.example.ui.components.EmptyNewsState
import com.example.ui.components.NegmNewsImage
import com.example.ui.components.SkeletonNewsLoader
import com.example.ui.components.negmBounceGlow
import com.example.ui.navigation.NegmRoutes
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalNegmStrings
import com.example.ui.theme.LocalShowReadingTime
import com.example.ui.theme.LocalShowSummariesInFeed
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmNeonCyan
import com.example.ui.theme.NegmWhite
import com.example.ui.viewmodel.SUPPORTED_WEATHER_CITIES
import com.example.ui.viewmodel.WeatherState
import com.example.util.DateFormatters
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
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
    onOpenOwnerProfile: () -> Unit = {},
    favoriteCategoryIds: Set<String> = emptySet(),
    hiddenCategoryIds: Set<String> = emptySet(),
    categoryOrderCsv: String = "",
    followedTopics: Set<String> = emptySet(),
    followedJournalists: Set<String> = emptySet(),
    breakingTickerItems: List<BreakingNewsItem> = emptyList(),
    tickerSpeedMode: String = "normal",
    onCycleTickerSpeed: (() -> Unit)? = null,
    liveVideos: List<NewsVideoItem> = emptyList(),
    onOpenReels: () -> Unit = {},
    homeLayoutMode: String = "BROADSHEET",
    hiddenHomeBlocks: Set<String> = emptySet(),
    mutedKeywords: Set<String> = emptySet(),
    onOpenMyFeed: () -> Unit = {},
    onOpenServices: () -> Unit = {},
    onOpenArchive: () -> Unit = {},
    onOpenAuthorPage: (String) -> Unit = {}
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val showScrollTop by remember { derivedStateOf { listState.firstVisibleItemIndex > 2 } }
    var visibleExtraCount by remember { mutableIntStateOf(10) }
    var onThisDayItems by remember { mutableStateOf<List<HistoricalEventItem>>(emptyList()) }

    val lang = LocalAppLanguage.current
    val strings = LocalNegmStrings.current
    val showSummaries = LocalShowSummariesInFeed.current
    val showReadingTime = LocalShowReadingTime.current
    val isEn = lang == AppLanguage.EN

    LaunchedEffect(lang) {
        val cal = Calendar.getInstance()
        onThisDayItems = NegmLiveServicesRepository.fetchOnThisDay(
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
            if (isEn) "en" else "ar"
        )
    }

    var selectedCategoryId by remember { mutableStateOf("all") }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var liveSearchQuery by remember { mutableStateOf("") }
    var weatherMenuExpanded by remember { mutableStateOf(false) }
    var qrArticle by remember { mutableStateOf<NewsArticle?>(null) }

    val openTelegramShare: (NewsArticle) -> Unit = { art ->
        val shareUrl = "https://negmnews.web.app/?news=${Uri.encode(art.id)}"
        val shareText = "${art.title} — NEGM NEWS | نجم نيوز"
        val tgUri = Uri.parse("https://t.me/share/url?url=${Uri.encode(shareUrl)}&text=${Uri.encode(shareText)}")
        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, tgUri)) }
    }

    val trendingTags = remember(publishedNews) {
        extractTrendingTopicTags(publishedNews, maxTags = 10)
    }

    val orderIndexMap = remember(categoryOrderCsv) {
        categoryOrderCsv.split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .withIndex()
            .associate { it.value to it.index }
    }
    val visibleCategories = remember(categories, hiddenCategoryIds, orderIndexMap) {
        categories
            .filter { it.id !in hiddenCategoryIds }
            .sortedBy { orderIndexMap[it.id] ?: Int.MAX_VALUE }
    }

    val mutedLower = remember(mutedKeywords) { mutedKeywords.map { it.lowercase() }.filter { it.isNotBlank() } }
    val filteredFeed = remember(
        publishedNews,
        selectedCategoryId,
        selectedTag,
        liveSearchQuery,
        favoriteCategoryIds,
        hiddenCategoryIds,
        followedTopics,
        followedJournalists,
        mutedLower
    ) {
        val allowed = publishedNews.filter { art ->
            art.categoryId !in hiddenCategoryIds &&
                mutedLower.none { kw ->
                    art.title.lowercase().contains(kw) || art.summary.lowercase().contains(kw)
                }
        }
        val byCat = when (selectedCategoryId) {
            "all" -> allowed
            "following" -> allowed.filter { art ->
                art.categoryId in favoriteCategoryIds ||
                    art.categoryName in followedTopics ||
                    art.verifiedJournalistDisplay() in followedJournalists ||
                    art.sourceName in followedJournalists
            }.ifEmpty { allowed }
            else -> publishedNews.filter { it.categoryId == selectedCategoryId }
        }
        val activeTag = selectedTag?.trim()?.lowercase().orEmpty()
        val byTag = if (activeTag.isEmpty()) {
            byCat
        } else {
            byCat.filter { art ->
                art.title.lowercase().contains(activeTag) ||
                    art.summary.lowercase().contains(activeTag) ||
                    art.categoryName.lowercase().contains(activeTag) ||
                    art.tags.any { it.lowercase().contains(activeTag) }
            }
        }
        val q = liveSearchQuery.trim().lowercase()
        if (q.isEmpty()) {
            byTag
        } else {
            byTag.filter { art ->
                art.title.lowercase().contains(q) ||
                    art.summary.lowercase().contains(q) ||
                    art.categoryName.lowercase().contains(q) ||
                    art.tags.any { it.lowercase().contains(q) }
            }
        }
    }

    val breakingOnlyItems = remember(breakingTickerItems, publishedNews) {
        if (breakingTickerItems.isNotEmpty()) {
            breakingTickerItems
        } else {
            publishedNews
                .filter { it.breaking || it.categoryId == "breaking" }
                .take(8)
                .map {
                    BreakingNewsItem(
                        id = it.id,
                        title = it.title,
                        newsId = it.id
                    )
                }
        }
    }

    val heroArticle = filteredFeed.firstOrNull { it.pinned } ?: filteredFeed.firstOrNull()
    val topNewsList = remember(filteredFeed, heroArticle) {
        filteredFeed.filter { it.id != heroArticle?.id }.take(8)
    }
    val latestSection = remember(filteredFeed, heroArticle, topNewsList) {
        val usedIds = buildSet {
            heroArticle?.id?.let(::add)
            topNewsList.forEach { add(it.id) }
        }
        filteredFeed.filter { it.id !in usedIds }.take(10)
    }
    val popularSection = remember(mostReadNews) { mostReadNews.take(6) }

    val formattedDate = remember(lang) {
        val locale = if (lang == AppLanguage.EN) Locale.ENGLISH else Locale.forLanguageTag("ar-EG")
        val pattern = if (lang == AppLanguage.EN) "EEE, d MMM yyyy" else "EEEE d MMMM yyyy"
        runCatching { SimpleDateFormat(pattern, locale).format(Date()) }.getOrDefault("")
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            val columnCount = when {
                maxWidth >= 960.dp -> 3
                maxWidth >= 600.dp -> 2
                else -> 1
            }
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (columnCount >= 3) 1280.dp else if (columnCount == 2) 920.dp else 820.dp)
                    .background(MaterialTheme.colorScheme.background)
                    .testTag("home_feed_list"),
                contentPadding = PaddingValues(bottom = 84.dp)
            ) {
                // 2. Date & Weather — compact single hairline row
                item(key = "home_date_weather") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .testTag("weather_header_card"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Box {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clickable { weatherMenuExpanded = true }
                                    .padding(start = 8.dp)
                                    .testTag("weather_city_selector_btn")
                            ) {
                                Text(
                                    text = "${if (isEn) weatherState.cityNameEn else weatherState.cityNameAr} ${weatherState.tempC?.let { "$it°" } ?: "--°"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = if (isEn) "Select city" else "تغيير المدينة",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = weatherMenuExpanded,
                                onDismissRequest = { weatherMenuExpanded = false }
                            ) {
                                SUPPORTED_WEATHER_CITIES.forEach { city ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(if (isEn) city.nameEn else city.nameAr)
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
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
                }

                // 3. Sticky text-only sections rail with red underline on active tab (#41)
                stickyHeader(key = "home_categories_strip") {
                    val hasFollowing = favoriteCategoryIds.isNotEmpty() || followedTopics.isNotEmpty() || followedJournalists.isNotEmpty()
                    Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_categories_row"),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        item(key = "cat_all") {
                            BroadsheetSectionTab(
                                label = if (isEn) "Home" else "الرئيسية",
                                selected = selectedCategoryId == "all",
                                testTag = "home_cat_chip_all",
                                onClick = { selectedCategoryId = "all" }
                            )
                        }
                        if (hasFollowing) {
                            item(key = "cat_following") {
                                BroadsheetSectionTab(
                                    label = if (isEn) "Following" else "المتابَعة",
                                    selected = selectedCategoryId == "following",
                                    testTag = "home_cat_chip_for_you",
                                    onClick = { selectedCategoryId = "following" }
                                )
                            }
                        }
                        items(visibleCategories, key = { "cat_${it.id}" }) { cat ->
                            BroadsheetSectionTab(
                                label = cat.localizedName(lang),
                                selected = selectedCategoryId == cat.id,
                                testTag = "home_cat_chip_${cat.id}",
                                onClick = { selectedCategoryId = cat.id }
                            )
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
                    }
                }

                // 4. Solid red "عاجل" breaking bar with inline Audio toggle & Tech/Economy filters
                if (appSettings.breakingTickerEnabled && breakingOnlyItems.isNotEmpty()) {
                    item(key = "home_breaking_ticker") {
                        val techTickerItems = remember(publishedNews) {
                            publishedNews.filter { it.categoryId == "tech" }.take(10).map {
                                BreakingNewsItem(id = "t_${it.id}", title = it.title, newsId = it.id, active = true)
                            }
                        }
                        val economyTickerItems = remember(publishedNews) {
                            publishedNews.filter { it.categoryId == "economy" }.take(10).map {
                                BreakingNewsItem(id = "e_${it.id}", title = it.title, newsId = it.id, active = true)
                            }
                        }
                        BreakingNewsTicker(
                            items = breakingOnlyItems,
                            enabled = true,
                            techItems = techTickerItems,
                            economyItems = economyTickerItems,
                            speedMode = tickerSpeedMode,
                            onCycleSpeed = onCycleTickerSpeed,
                            onItemClick = { item ->
                                if (item.newsId.isNotBlank()) {
                                    onNavigate(NegmRoutes.newsDetail(item.newsId))
                                } else {
                                    onNavigate(NegmRoutes.BREAKING)
                                }
                            }
                        )
                    }
                }

                // 4a. Real-time inline search bar with instant keyword highlighting
                item(key = "home_realtime_search") {
                    OutlinedTextField(
                        value = liveSearchQuery,
                        onValueChange = { liveSearchQuery = it },
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = if (isEn) "Search headlines" else "بحث فوري",
                                tint = NegmCrimson
                            )
                        },
                        trailingIcon = {
                            if (liveSearchQuery.isNotBlank()) {
                                IconButton(
                                    onClick = { liveSearchQuery = "" },
                                    modifier = Modifier.testTag("home_realtime_search_clear")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = if (isEn) "Clear search" else "مسح البحث"
                                    )
                                }
                            }
                        },
                        placeholder = {
                            Text(
                                text = if (isEn) "Instant search in headlines & keywords..." else "ابحث فوراً في العناوين والكلمات المفتاحية...",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .testTag("home_realtime_search_bar")
                    )
                }

                // 4b. Dynamic quick filter bar: All / Politics / Economy / Sports
                item(key = "home_dynamic_quick_filters") {
                    val quickFilters = remember(isEn) {
                        listOf(
                            "all" to (if (isEn) "All News" else "كل الأخبار"),
                            "politics" to (if (isEn) "Politics" else "سياسة"),
                            "economy" to (if (isEn) "Economy" else "اقتصاد"),
                            "sports" to (if (isEn) "Sports" else "رياضة")
                        )
                    }
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .testTag("home_dynamic_filter_bar"),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(quickFilters, key = { "qf_${it.first}" }) { (id, label) ->
                            val isSelected = selectedCategoryId == id
                            val chipInteraction = remember { MutableInteractionSource() }
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedCategoryId = id },
                                interactionSource = chipInteraction,
                                label = {
                                    Text(
                                        text = label,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NegmCrimson,
                                    selectedLabelColor = NegmWhite
                                ),
                                modifier = Modifier
                                    .negmBounceGlow(
                                        glowColor = NegmCrimson,
                                        cornerRadius = 10.dp,
                                        pressedScale = 0.93f,
                                        interactionSource = chipInteraction
                                    )
                                    .testTag("home_quick_filter_$id")
                            )
                        }
                    }
                }

                // 4c. Dynamic Trending Tag Cloud Filter for instant topic discovery
                if (trendingTags.isNotEmpty()) {
                    item(key = "home_tag_cloud") {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .testTag("home_tag_cloud_bar")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Tag,
                                            contentDescription = null,
                                            tint = NegmCrimson,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (isEn) "Trending Topics" else "سحابة الوسوم المتداولة",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                    if (selectedTag != null) {
                                        val clearInteraction = remember { MutableInteractionSource() }
                                        Surface(
                                            color = NegmCrimson.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(999.dp),
                                            border = BorderStroke(0.8.dp, NegmCrimson.copy(alpha = 0.55f)),
                                            modifier = Modifier
                                                .negmBounceGlow(
                                                    glowColor = NegmCrimson,
                                                    cornerRadius = 999.dp,
                                                    interactionSource = clearInteraction
                                                )
                                                .clickable(
                                                    interactionSource = clearInteraction,
                                                    indication = null
                                                ) { selectedTag = null }
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                                .testTag("home_tag_clear_btn")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = if (isEn) "Clear tag" else "إلغاء الوسم",
                                                    tint = NegmCrimson,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = if (isEn) "Clear" else "الكل",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = NegmCrimson
                                                )
                                            }
                                        }
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    trendingTags.forEachIndexed { idx, (tag, count) ->
                                        val active = selectedTag?.equals(tag, ignoreCase = true) == true
                                        val pillInteraction = remember { MutableInteractionSource() }
                                        Surface(
                                            color = if (active) NegmCrimson else MaterialTheme.colorScheme.surface,
                                            shape = RoundedCornerShape(999.dp),
                                            border = BorderStroke(
                                                width = if (active) 1.2.dp else 0.8.dp,
                                                color = if (active) NegmNeonCyan.copy(alpha = 0.9f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                                            ),
                                            modifier = Modifier
                                                .negmBounceGlow(
                                                    glowColor = if (active) NegmNeonCyan else NegmCrimson,
                                                    cornerRadius = 999.dp,
                                                    pressedScale = 0.92f,
                                                    interactionSource = pillInteraction
                                                )
                                                .clickable(
                                                    interactionSource = pillInteraction,
                                                    indication = null
                                                ) {
                                                    selectedTag = if (active) null else tag
                                                }
                                                .testTag("home_tag_chip_$idx")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "#$tag",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                    color = if (active) NegmWhite else MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "$count",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (active) NegmWhite.copy(alpha = 0.85f) else NegmCrimson
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Loading / empty states
                if (publishedNews.isEmpty() && isRefreshing) {
                    item(key = "home_skeleton") {
                        Box(modifier = Modifier.padding(16.dp)) {
                            SkeletonNewsLoader()
                        }
                    }
                } else if (filteredFeed.isEmpty()) {
                    item(key = "home_empty") {
                        Box(modifier = Modifier.padding(16.dp)) {
                            EmptyNewsState(
                                title = if (isEn) "No stories in this section yet" else "لا توجد أخبار في هذا القسم حالياً",
                                subtitle = if (isEn) "Pull down to refresh live headlines." else "اسحب للأسفل لتحديث أحدث العناوين."
                            )
                        }
                    }
                } else {
                    // 4. Lead Hero Story (28sp bold) + 3 related headlines directly beneath
                    if (heroArticle != null && "hero" !in hiddenHomeBlocks) {
                        val heroRelated = filteredFeed.filter { it.id != heroArticle.id }.take(3)
                        item(key = "home_hero_${heroArticle.id}") {
                            if (homeLayoutMode == "COMPACT") {
                                BroadsheetHeadlineRow(
                                    article = heroArticle,
                                    lang = lang,
                                    showReadingTime = showReadingTime,
                                    highlightQuery = liveSearchQuery,
                                    onWhatsAppShare = { onWhatsAppShare(heroArticle) },
                                    onTelegramShare = { openTelegramShare(heroArticle) },
                                    onQrShare = { qrArticle = heroArticle },
                                    onClick = { onOpenArticle(heroArticle) },
                                    modifier = Modifier.testTag("home_hero_card")
                                )
                            } else {
                                BroadsheetHeroArticle(
                                    article = heroArticle,
                                    lang = lang,
                                    showSummary = showSummaries || homeLayoutMode == "MAGAZINE",
                                    showReadingTime = showReadingTime,
                                    highlightQuery = liveSearchQuery,
                                    onWhatsAppShare = { onWhatsAppShare(heroArticle) },
                                    onTelegramShare = { openTelegramShare(heroArticle) },
                                    onQrShare = { qrArticle = heroArticle },
                                    onClick = { onOpenArticle(heroArticle) }
                                )
                            }
                            if (heroRelated.isNotEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp)
                                ) {
                                    heroRelated.forEachIndexed { idx, rel ->
                                        HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outline)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onOpenArticle(rel) }
                                                .padding(vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .background(NegmCrimson, RoundedCornerShape(3.dp))
                                            )
                                            Text(
                                                text = rel.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onBackground,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(
                                thickness = 6.dp,
                                color = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }

                    // 5. Today's Digest — 5 concise bullet points (hidden if empty)
                    val digestItems = todayTop50News.ifEmpty { filteredFeed }.take(5)
                    if ("today_file" !in hiddenHomeBlocks && digestItems.isNotEmpty()) {
                        item(key = "home_today_digest_5") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                    .padding(bottom = 12.dp)
                            ) {
                                BroadsheetSectionHeader(
                                    title = if (isEn) "Today's Digest" else "موجز اليوم",
                                    onMoreClick = { onNavigate(NegmRoutes.TODAY) },
                                    isEn = isEn
                                )
                                digestItems.forEachIndexed { i, dArt ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenArticle(dArt) }
                                            .padding(horizontal = 16.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "${i + 1}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = NegmCrimson
                                        )
                                        Text(
                                            text = dArt.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(
                                thickness = 6.dp,
                                color = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }

                    // 6. "أهم الأخبار" — flat list (title on right/start, small photo on left/end, hairline dividers)
                    if (topNewsList.isNotEmpty()) {
                        item(key = "header_top_news") {
                            BroadsheetSectionHeader(
                                title = if (isEn) "Top News" else "أهم الأخبار",
                                onMoreClick = { onNavigate(NegmRoutes.TODAY) },
                                isEn = isEn
                            )
                        }
                        itemsIndexed(
                            items = topNewsList,
                            key = { _, art -> "top_${art.id}" }
                        ) { index, article ->
                            BroadsheetHeadlineRow(
                                article = article,
                                lang = lang,
                                showReadingTime = showReadingTime,
                                highlightQuery = liveSearchQuery,
                                onWhatsAppShare = { onWhatsAppShare(article) },
                                onTelegramShare = { openTelegramShare(article) },
                                onQrShare = { qrArticle = article },
                                onClick = { onOpenArticle(article) }
                            )
                            if (index < topNewsList.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    thickness = 0.8.dp,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                        item(key = "div_after_top") {
                            HorizontalDivider(
                                thickness = 6.dp,
                                color = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }

                    // Latest news list
                    if (latestSection.isNotEmpty()) {
                        item(key = "header_latest") {
                            BroadsheetSectionHeader(
                                title = strings.latestNewsTitle,
                                onMoreClick = { onNavigate(NegmRoutes.LATEST) },
                                isEn = isEn
                            )
                        }
                        itemsIndexed(
                            items = latestSection,
                            key = { _, art -> "lat_${art.id}" }
                        ) { index, article ->
                            BroadsheetHeadlineRow(
                                article = article,
                                lang = lang,
                                showReadingTime = showReadingTime,
                                highlightQuery = liveSearchQuery,
                                onWhatsAppShare = { onWhatsAppShare(article) },
                                onTelegramShare = { openTelegramShare(article) },
                                onQrShare = { qrArticle = article },
                                onClick = { onOpenArticle(article) }
                            )
                            if (index < latestSection.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    thickness = 0.8.dp,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                        item(key = "div_after_latest") {
                            HorizontalDivider(
                                thickness = 6.dp,
                                color = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }

                    // Most read numbered list
                    if (popularSection.isNotEmpty()) {
                        item(key = "header_popular") {
                            BroadsheetSectionHeader(
                                title = strings.mostReadTitle,
                                onMoreClick = { onNavigate(NegmRoutes.POPULAR) },
                                isEn = isEn
                            )
                        }
                        itemsIndexed(
                            items = popularSection,
                            key = { _, art -> "pop_${art.id}" }
                        ) { index, article ->
                            BroadsheetRankedRow(
                                rank = index + 1,
                                article = article,
                                lang = lang,
                                onClick = { onOpenArticle(article) }
                            )
                            if (index < popularSection.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    thickness = 0.8.dp,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                        item(key = "div_after_pop") {
                            HorizontalDivider(
                                thickness = 6.dp,
                                color = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }

                    // 7. World by Region — 2 cards per row (hidden when empty)
                    val worldItems = publishedNews.filter { it.categoryId == "world" || it.countryTag.isNotBlank() }.take(6)
                    if (selectedCategoryId == "all" && worldItems.isNotEmpty()) {
                        item(key = "home_world_grid_2up") {
                            BroadsheetSectionHeader(
                                title = if (isEn) "World by Region" else "العالم حسب المنطقة",
                                onMoreClick = { onNavigate(NegmRoutes.categoryDetail("world")) },
                                isEn = isEn
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                worldItems.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        pair.forEach { wArt ->
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable { onOpenArticle(wArt) },
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                NegmNewsImage(
                                                    imageUrl = wArt.imageUrl,
                                                    contentDescription = wArt.title,
                                                    showWatermarkChip = false,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .aspectRatio(16f / 10f)
                                                        .clip(RoundedCornerShape(8.dp))
                                                )
                                                Text(
                                                    text = wArt.countryTag.ifBlank { wArt.categoryName },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = NegmCrimson,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = wArt.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onBackground,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = DateFormatters.formatRelative(wArt.effectivePublishedMs(), lang),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(
                                thickness = 6.dp,
                                color = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }

                    // 9a. Opinion & Analysis (hidden if empty)
                    val opinionItems = publishedNews.filter { it.isOpinion }.ifEmpty {
                        publishedNews.filter { it.categoryId == "politics" }
                    }.take(3)
                    if (selectedCategoryId == "all" && "opinions" !in hiddenHomeBlocks && opinionItems.isNotEmpty()) {
                        item(key = "block_opinions") {
                            BroadsheetSectionHeader(
                                title = if (isEn) "Opinion & Analysis" else "رأي وتحليلات",
                                onMoreClick = { onOpenAuthorPage(opinionItems.first().verifiedJournalistDisplay()) },
                                isEn = isEn
                            )
                            opinionItems.forEach { op ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenArticle(op) }
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = op.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = op.verifiedJournalistDisplay(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NegmCrimson
                                    )
                                }
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.8.dp, color = MaterialTheme.colorScheme.outline)
                            }
                            HorizontalDivider(thickness = 6.dp, color = MaterialTheme.colorScheme.surfaceVariant)
                        }
                    }

                    // 9b. Dedicated YouTube Live & Video Bulletins Strip
                    val videoStories = publishedNews.filter { it.videoUrl.isNotBlank() }.take(4)
                    if (selectedCategoryId == "all" && "videos" !in hiddenHomeBlocks && (liveVideos.isNotEmpty() || videoStories.isNotEmpty())) {
                        item(key = "block_videos") {
                            BroadsheetSectionHeader(
                                title = if (isEn) "YouTube Live & Video Reports" else "لايفات اليوتيوب وتقارير الفيديو",
                                onMoreClick = { onNavigate(NegmRoutes.LIVE) },
                                isEn = isEn
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.testTag("home_youtube_videos_strip")
                            ) {
                                if (liveVideos.isNotEmpty()) {
                                    items(liveVideos.take(8), key = { "yt_${it.videoId}" }) { yt ->
                                        Column(
                                            modifier = Modifier
                                                .width(235.dp)
                                                .clickable { onNavigate(NegmRoutes.LIVE) },
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(16f / 9f)
                                                    .clip(RoundedCornerShape(10.dp))
                                            ) {
                                                NegmNewsImage(
                                                    imageUrl = yt.thumbnailUrl,
                                                    contentDescription = yt.title,
                                                    showWatermarkChip = false,
                                                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                                                )
                                                Surface(
                                                    color = NegmCrimson.copy(alpha = 0.92f),
                                                    shape = RoundedCornerShape(999.dp),
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(8.dp)
                                                ) {
                                                    Text(
                                                        text = if (isEn) "▶ YouTube" else "▶ يوتيوب",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = NegmWhite,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = yt.channelName,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = NegmCrimson,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = yt.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                } else {
                                    items(videoStories, key = { "vid_${it.id}" }) { v ->
                                        Column(
                                            modifier = Modifier
                                                .width(220.dp)
                                                .clickable { onOpenArticle(v) },
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            NegmNewsImage(
                                                imageUrl = v.imageUrl,
                                                contentDescription = v.title,
                                                showWatermarkChip = false,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(16f / 9f)
                                                    .clip(RoundedCornerShape(8.dp))
                                            )
                                            Text(
                                                text = v.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(thickness = 6.dp, color = MaterialTheme.colorScheme.surfaceVariant)
                        }
                    }

                    // 10. Agency Footer: من نحن • سياسة التحرير • التصحيحات • تواصل
                    item(key = "home_agency_footer") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(com.example.ui.theme.NegmNavy)
                                .padding(horizontal = 16.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "NEGM NEWS | نجم نيوز",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = com.example.ui.theme.NegmWhite
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                listOf(
                                    (if (isEn) "About" else "من نحن") to NegmRoutes.ABOUT,
                                    (if (isEn) "Editorial" else "سياسة التحرير") to NegmRoutes.EDITORIAL_POLICY,
                                    (if (isEn) "Corrections" else "التصحيحات") to NegmRoutes.EDITORIAL_POLICY,
                                    (if (isEn) "Contact" else "تواصل") to NegmRoutes.CONTACT
                                ).forEach { (label, route) ->
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = com.example.ui.theme.NegmWhite.copy(alpha = 0.88f),
                                        modifier = Modifier
                                            .clickable { onNavigate(route) }
                                            .padding(horizontal = 4.dp, vertical = 8.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (isEn) "Independent International News Agency" else "وكالة أنباء دولية مستقلة",
                                style = MaterialTheme.typography.labelSmall,
                                color = com.example.ui.theme.NegmWhite.copy(alpha = 0.65f)
                            )
                        }
                    }

                    // Incremental Load More pagination (#44)
                    if (filteredFeed.size > visibleExtraCount) {
                        item(key = "home_load_more") {
                            OutlinedButton(
                                onClick = { visibleExtraCount += 12 },
                                modifier = Modifier.fillMaxWidth().padding(16.dp).testTag("home_load_more_btn")
                            ) {
                                Text(if (isEn) "Load More Stories" else "تحميل المزيد من الأخبار")
                            }
                        }
                    }
                }
            }

            // Scroll-to-Top Floating Button (#42)
            if (showScrollTop) {
                SmallFloatingActionButton(
                    onClick = { scope.launch { listState.animateScrollToItem(0) } },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp)
                        .testTag("home_scroll_top_btn")
                ) {
                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = if (isEn) "Back to top" else "العودة لأعلى")
                }
            }
        }
        val activeQr = qrArticle
        if (activeQr != null) {
            NegmQrShareDialog(
                article = activeQr,
                isEnglish = isEn,
                onDismiss = { qrArticle = null },
                onShareLink = { art ->
                    qrArticle = null
                    onShareArticle(art)
                }
            )
        }
    }
}

@Composable
private fun BroadsheetSectionTab(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(IntrinsicSize.Max)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
            color = if (selected) NegmCrimson else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.padding(vertical = 11.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .background(if (selected) NegmCrimson else androidx.compose.ui.graphics.Color.Transparent)
        )
    }
}

@Composable
private fun BroadsheetSectionHeader(
    title: String,
    onMoreClick: () -> Unit,
    isEn: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 3.5.dp, height = 18.dp)
                    .background(NegmCrimson)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Text(
            text = if (isEn) "More" else "المزيد",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = NegmCrimson,
            modifier = Modifier
                .clickable(onClick = onMoreClick)
                .padding(horizontal = 6.dp, vertical = 4.dp)
        )
    }
}

private fun highlightKeywordText(text: String, query: String): AnnotatedString {
    val cleanQuery = query.trim()
    if (cleanQuery.isEmpty() || text.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        val lowerText = text.lowercase()
        val lowerQuery = cleanQuery.lowercase()
        var startIdx = 0
        while (startIdx < lowerText.length) {
            val matchIdx = lowerText.indexOf(lowerQuery, startIdx)
            if (matchIdx < 0) break
            addStyle(
                style = SpanStyle(
                    background = Color(0xFFFACC15).copy(alpha = 0.55f),
                    color = Color(0xFF0A0F1C),
                    fontWeight = FontWeight.ExtraBold
                ),
                start = matchIdx,
                end = matchIdx + lowerQuery.length
            )
            startIdx = matchIdx + lowerQuery.length
        }
    }
}

@Composable
private fun PulsingBreakingBadge(isEn: Boolean, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "breakingPulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.78f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
        label = "breakingPulseAlpha"
    )
    val pulseScale by transition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
        label = "breakingPulseScale"
    )
    Surface(
        color = NegmCrimson,
        shape = RoundedCornerShape(4.dp),
        modifier = modifier.graphicsLayer {
            alpha = pulseAlpha
            scaleX = pulseScale
            scaleY = pulseScale
        }
    ) {
        Text(
            text = if (isEn) "BREAKING" else "عاجل",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = NegmWhite,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun DirectCardShareRow(
    articleId: String,
    isEn: Boolean,
    onWhatsAppShare: () -> Unit,
    onTelegramShare: () -> Unit,
    onQrShare: () -> Unit = {}
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = Color(0xFF25D366).copy(alpha = 0.14f),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(0.8.dp, Color(0xFF16A34A).copy(alpha = 0.55f)),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clickable(onClick = onWhatsAppShare)
                .testTag("card_share_wa_$articleId")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Chat,
                    contentDescription = if (isEn) "Share on WhatsApp" else "مشاركة عبر واتساب",
                    tint = Color(0xFF15803D),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (isEn) "WhatsApp" else "واتساب",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF15803D)
                )
            }
        }
        Surface(
            color = Color(0xFF0088CC).copy(alpha = 0.14f),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(0.8.dp, Color(0xFF0284C7).copy(alpha = 0.55f)),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clickable(onClick = onTelegramShare)
                .testTag("card_share_tg_$articleId")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = if (isEn) "Share on Telegram" else "مشاركة عبر تليجرام",
                    tint = Color(0xFF0369A1),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (isEn) "Telegram" else "تليجرام",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0369A1)
                )
            }
        }
        Surface(
            color = com.example.ui.theme.NegmNavy.copy(alpha = 0.10f),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clickable(onClick = onQrShare)
                .testTag("card_share_qr_$articleId")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.QrCode2,
                    contentDescription = if (isEn) "QR Code Share" else "مشاركة برمز QR",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "QR",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun BroadsheetHeroArticle(
    article: NewsArticle,
    lang: AppLanguage,
    showSummary: Boolean,
    showReadingTime: Boolean,
    highlightQuery: String = "",
    onWhatsAppShare: () -> Unit = {},
    onTelegramShare: () -> Unit = {},
    onQrShare: () -> Unit = {},
    cardTestTag: String = "home_hero_card",
    onClick: () -> Unit
) {
    val isEn = lang == AppLanguage.EN
    val timeText = DateFormatters.formatRelative(article.effectivePublishedMs(), lang)
    val authorText = article.verifiedJournalistDisplay().ifBlank { article.sourceName.ifBlank { if (isEn) "NEGM NEWS" else "نجم نيوز" } }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(bottom = 14.dp)
            .testTag(cardTestTag),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Pure clean photo — ZERO text, badges, or buttons overlaid on top
        NegmNewsImage(
            imageUrl = article.imageUrl,
            contentDescription = article.title,
            showWatermarkChip = false,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (article.breaking) {
                    PulsingBreakingBadge(isEn = isEn)
                }
                if (article.categoryName.isNotBlank()) {
                    Text(
                        text = article.categoryName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = NegmCrimson
                    )
                }
            }
            Text(
                text = highlightKeywordText(article.title, highlightQuery),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            if (showSummary && article.summary.isNotBlank()) {
                Text(
                    text = highlightKeywordText(article.summary, highlightQuery),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = authorText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "•",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (showReadingTime) {
                    val mins = article.estimatedReadingMinutes()
                    Text(
                        text = if (isEn) "• $mins min" else "• $mins د",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            DirectCardShareRow(
                articleId = article.id,
                isEn = isEn,
                onWhatsAppShare = onWhatsAppShare,
                onTelegramShare = onTelegramShare,
                onQrShare = onQrShare
            )
        }
    }
}

@Composable
private fun FeedArticleFadeInItem(
    index: Int,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(durationMillis = 360, delayMillis = (index.coerceAtMost(6) * 40))) +
            slideInVertically(animationSpec = tween(durationMillis = 360, delayMillis = (index.coerceAtMost(6) * 40))) { it / 10 }
    ) {
        content()
    }
}

@Composable
private fun BroadsheetHeadlineRow(
    article: NewsArticle,
    lang: AppLanguage,
    showReadingTime: Boolean,
    highlightQuery: String = "",
    onWhatsAppShare: () -> Unit = {},
    onTelegramShare: () -> Unit = {},
    onQrShare: () -> Unit = {},
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEn = lang == AppLanguage.EN
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = if (isHovered) 1.018f else 1f,
        animationSpec = tween(durationMillis = 180),
        label = "headlineHoverScale"
    )
    val elevation by animateDpAsState(
        targetValue = if (isHovered) 6.dp else 0.dp,
        animationSpec = tween(durationMillis = 180),
        label = "headlineHoverElevation"
    )
    FeedArticleFadeInItem(index = 0) {
        Surface(
            color = if (isHovered) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f) else MaterialTheme.colorScheme.background,
            shadowElevation = elevation,
            shape = RoundedCornerShape(if (isHovered) 10.dp else 0.dp),
            modifier = modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .hoverable(interactionSource = interactionSource)
                .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
                .testTag("home_article_row_${article.id}")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (article.breaking) {
                                PulsingBreakingBadge(isEn = isEn)
                            }
                            if (article.categoryName.isNotBlank()) {
                                Text(
                                    text = article.categoryName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = NegmCrimson,
                                    maxLines = 1
                                )
                            }
                        }
                        Text(
                            text = highlightKeywordText(article.title, highlightQuery),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 22.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append(DateFormatters.formatRelative(article.effectivePublishedMs(), lang))
                                if (showReadingTime) {
                                    append(if (isEn) " • ${article.estimatedReadingMinutes()} min" else " • ${article.estimatedReadingMinutes()} د")
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    NegmNewsImage(
                        imageUrl = article.imageUrl,
                        contentDescription = article.title,
                        showWatermarkChip = false,
                        modifier = Modifier
                            .width(104.dp)
                            .height(72.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                }
                DirectCardShareRow(
                    articleId = article.id,
                    isEn = isEn,
                    onWhatsAppShare = onWhatsAppShare,
                    onTelegramShare = onTelegramShare,
                    onQrShare = onQrShare
                )
            }
        }
    }
}

@Composable
private fun BroadsheetRankedRow(
    rank: Int,
    article: NewsArticle,
    lang: AppLanguage,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$rank",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.ExtraBold,
            color = NegmCrimson,
            modifier = Modifier.width(34.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = article.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${article.categoryName} • ${DateFormatters.formatRelative(article.effectivePublishedMs(), lang)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private val TAG_CLOUD_STOP_WORDS = setOf(
    "في", "من", "على", "إلى", "عن", "مع", "هذا", "هذه", "ذلك", "تلك", "التي", "الذي", "الذين",
    "بعد", "قبل", "خلال", "حول", "بين", "أو", "ثم", "كما", "لكن", "حتى", "منذ", "نحو", "دون",
    "على", "فوق", "تحت", "أمام", "عند", "كل", "بعض", "غير", "أكثر", "أقل", "قد", "لقد", "كان",
    "كانت", "يكون", "تكون", "يتم", "تم", "قال", "قالت", "أعلن", "أكد", "يعلن", "بسبب", "رغم",
    "عبر", "ضد", "لدى", "نحن", "هم", "هي", "هو", "أن", "إن", "لا", "ما", "لم", "لن", "هل",
    "عاجل", "أخبار", "نجم", "نيوز", "فيديو", "صور", "مباشر", "اليوم", "جديد", "جديدة", "التقرير",
    "the", "and", "for", "with", "that", "this", "from", "are", "was", "were", "has", "have",
    "will", "into", "over", "after", "about", "news", "live", "video", "report", "breaking"
)

internal fun extractTrendingTopicTags(
    articles: List<NewsArticle>,
    maxTags: Int = 10
): List<Pair<String, Int>> {
    if (articles.isEmpty()) return emptyList()
    val counts = LinkedHashMap<String, Int>()
    val displayForm = HashMap<String, String>()
    val tokenSplit = Regex("[\\s,،.;:!?؟\"'()\\[\\]{}|/\\\\—–\\-•]+")

    articles.take(80).forEach { art ->
        val rawTokens = buildList {
            addAll(art.tags)
            addAll(art.title.split(tokenSplit))
        }
        val seenInArticle = HashSet<String>()
        rawTokens.forEach { raw ->
            val cleaned = raw.trim().trim('#', '«', '»', '“', '”')
            if (cleaned.length < 3 || cleaned.length > 20) return@forEach
            if (cleaned.all { it.isDigit() }) return@forEach
            val key = cleaned.lowercase()
                .replace("أ", "ا").replace("إ", "ا").replace("آ", "ا")
            if (key in TAG_CLOUD_STOP_WORDS || cleaned.lowercase() in TAG_CLOUD_STOP_WORDS) return@forEach
            if (!seenInArticle.add(key)) return@forEach
            counts[key] = (counts[key] ?: 0) + 1
            displayForm.putIfAbsent(key, cleaned)
        }
    }

    return counts.entries
        .filter { it.value >= 2 || counts.size <= maxTags }
        .sortedByDescending { it.value }
        .take(maxTags)
        .map { (key, count) -> (displayForm[key] ?: key) to count }
}

