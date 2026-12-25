package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SmallFloatingActionButton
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
import com.example.data.model.localizedName
import com.example.ui.components.BreakingNewsTicker
import com.example.ui.components.EmptyNewsState
import com.example.ui.components.NegmNewsImage
import com.example.ui.components.SkeletonNewsLoader
import com.example.ui.navigation.NegmRoutes
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalNegmStrings
import com.example.ui.theme.LocalShowReadingTime
import com.example.ui.theme.LocalShowSummariesInFeed
import com.example.ui.theme.NegmCrimson
import com.example.ui.viewmodel.SUPPORTED_WEATHER_CITIES
import com.example.ui.viewmodel.WeatherState
import com.example.util.DateFormatters
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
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
    var weatherMenuExpanded by remember { mutableStateOf(false) }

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
        when (selectedCategoryId) {
            "all" -> allowed
            "following" -> allowed.filter { art ->
                art.categoryId in favoriteCategoryIds ||
                    art.categoryName in followedTopics ||
                    art.verifiedJournalistDisplay() in followedJournalists ||
                    art.sourceName in followedJournalists
            }.ifEmpty { allowed }
            else -> publishedNews.filter { it.categoryId == selectedCategoryId }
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

                // 4. Solid red "عاجل" breaking bar — visible ONLY when breaking news exists
                if (appSettings.breakingTickerEnabled && breakingOnlyItems.isNotEmpty()) {
                    item(key = "home_breaking_ticker") {
                        BreakingNewsTicker(
                            items = breakingOnlyItems,
                            enabled = true,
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
                    // 5. Lead Hero Story — switches cleanly between BROADSHEET / MAGAZINE / COMPACT
                    if (heroArticle != null && "hero" !in hiddenHomeBlocks) {
                        item(key = "home_hero_${heroArticle.id}") {
                            if (homeLayoutMode == "COMPACT") {
                                BroadsheetHeadlineRow(
                                    article = heroArticle,
                                    lang = lang,
                                    showReadingTime = showReadingTime,
                                    onClick = { onOpenArticle(heroArticle) },
                                    modifier = Modifier.testTag("home_hero_card")
                                )
                            } else {
                                BroadsheetHeroArticle(
                                    article = heroArticle,
                                    lang = lang,
                                    showSummary = showSummaries || homeLayoutMode == "MAGAZINE",
                                    showReadingTime = showReadingTime,
                                    onClick = { onOpenArticle(heroArticle) }
                                )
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

                    // Per-section editorial desk blocks (ordered & filtered by user settings)
                    val defaultDeskIds = listOf(
                        "politics", "world", "economy", "local",
                        "tech", "sports", "art", "accidents", "variety"
                    )
                    val orderedDeskIds = defaultDeskIds
                        .sortedBy { orderIndexMap[it] ?: Int.MAX_VALUE }
                        .filter { it !in hiddenCategoryIds }

                    if (selectedCategoryId == "all") {
                        orderedDeskIds.forEach { catId ->
                            val catObj = categories.firstOrNull { it.id == catId } ?: return@forEach
                            val catArticles = publishedNews.filter { it.categoryId == catId }.take(4)
                            if (catArticles.isNotEmpty()) {
                                item(key = "desk_hdr_$catId") {
                                    BroadsheetSectionHeader(
                                        title = catObj.localizedName(lang),
                                        onMoreClick = { onNavigate(NegmRoutes.categoryDetail(catId)) },
                                        isEn = isEn
                                    )
                                }
                                item(key = "desk_lead_$catId") {
                                    BroadsheetHeroArticle(
                                        article = catArticles.first(),
                                        lang = lang,
                                        showSummary = false,
                                        showReadingTime = showReadingTime,
                                        cardTestTag = "desk_lead_card_$catId",
                                        onClick = { onOpenArticle(catArticles.first()) }
                                    )
                                }
                                val deskBriefs = catArticles.drop(1)
                                itemsIndexed(
                                    items = deskBriefs,
                                    key = { _, a -> "desk_${catId}_${a.id}" }
                                ) { idx, art ->
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        thickness = 0.8.dp,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                    BroadsheetHeadlineRow(
                                        article = art,
                                        lang = lang,
                                        showReadingTime = showReadingTime,
                                        onClick = { onOpenArticle(art) }
                                    )
                                }
                                item(key = "desk_div_$catId") {
                                    HorizontalDivider(
                                        thickness = 6.dp,
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Special Editorial Desk Blocks (#34–40): Today's File, Editor's Picks, Photo Day, Opinions, Infographics, On This Day
                    if (selectedCategoryId == "all") {
                        // Today's File (#34)
                        val todayFile = publishedNews.filter { it.isTodayFile || it.pinned }.ifEmpty { publishedNews.take(3) }.take(3)
                        if ("today_file" !in hiddenHomeBlocks && todayFile.isNotEmpty()) {
                            item(key = "block_today_file") {
                                BroadsheetSectionHeader(
                                    title = if (isEn) "Today's File" else "ملف اليوم",
                                    onMoreClick = onOpenMyFeed,
                                    isEn = isEn
                                )
                                todayFile.forEach { a ->
                                    BroadsheetHeadlineRow(article = a, lang = lang, showReadingTime = showReadingTime, onClick = { onOpenArticle(a) })
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.8.dp, color = MaterialTheme.colorScheme.outline)
                                }
                            }
                        }
                        // Editor's Picks (#35)
                        val editorsPicks = publishedNews.filter { it.isEditorsPick }.ifEmpty { mostReadNews.take(3) }.take(3)
                        if ("editors_picks" !in hiddenHomeBlocks && editorsPicks.isNotEmpty()) {
                            item(key = "block_editors_picks") {
                                BroadsheetSectionHeader(
                                    title = if (isEn) "Editor's Picks" else "اختيارات المحرر",
                                    onMoreClick = onOpenArchive,
                                    isEn = isEn
                                )
                                editorsPicks.forEach { a ->
                                    BroadsheetHeadlineRow(article = a, lang = lang, showReadingTime = showReadingTime, onClick = { onOpenArticle(a) })
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.8.dp, color = MaterialTheme.colorScheme.outline)
                                }
                            }
                        }
                        // Photos of the Day (#36)
                        val photoStories = publishedNews.filter { it.imageUrl.isNotBlank() }.take(6)
                        if ("photo_day" !in hiddenHomeBlocks && photoStories.isNotEmpty()) {
                            item(key = "block_photo_day") {
                                BroadsheetSectionHeader(
                                    title = if (isEn) "Photos of the Day" else "صور اليوم",
                                    onMoreClick = { onNavigate(NegmRoutes.CATEGORIES) },
                                    isEn = isEn
                                )
                                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(photoStories, key = { "pd_${it.id}" }) { p ->
                                        Column(modifier = Modifier.width(210.dp).clickable { onOpenArticle(p) }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            NegmNewsImage(imageUrl = p.imageUrl, contentDescription = p.title, showWatermarkChip = false, modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f))
                                            Text(p.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                                HorizontalDivider(thickness = 6.dp, color = MaterialTheme.colorScheme.surfaceVariant)
                            }
                        }
                        // Opinions & Analysis (#38)
                        val opinionItems = publishedNews.filter { it.isOpinion || it.categoryId == "politics" }.take(3)
                        if ("opinions" !in hiddenHomeBlocks && opinionItems.isNotEmpty()) {
                            item(key = "block_opinions") {
                                BroadsheetSectionHeader(
                                    title = if (isEn) "Opinion & Essays" else "رأي ومقالات",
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
                                        Text("“ ${op.title}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            op.verifiedJournalistDisplay(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.8.dp, color = MaterialTheme.colorScheme.outline)
                                }
                            }
                        }
                        // Infographics & Quick Services (#39, #110–115 shortcut)
                        item(key = "block_quick_hubs") {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(onClick = onOpenMyFeed, modifier = Modifier.weight(1f)) {
                                    Text(if (isEn) "My Feed" else "خلاصتي", maxLines = 1)
                                }
                                OutlinedButton(onClick = onOpenServices, modifier = Modifier.weight(1f)) {
                                    Text(if (isEn) "Markets & Prayer" else "الخدمات الحية", maxLines = 1)
                                }
                                OutlinedButton(onClick = onOpenArchive, modifier = Modifier.weight(1f)) {
                                    Text(if (isEn) "Archive" else "الأرشيف", maxLines = 1)
                                }
                            }
                        }
                        // On This Day (#40) — live Wikipedia feed with cited source
                        if ("on_this_day" !in hiddenHomeBlocks && onThisDayItems.isNotEmpty()) {
                            item(key = "block_on_this_day") {
                                BroadsheetSectionHeader(
                                    title = if (isEn) "On This Day" else "حدث في مثل هذا اليوم",
                                    onMoreClick = onOpenServices,
                                    isEn = isEn
                                )
                                onThisDayItems.take(3).forEach { ev ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ev.sourceUrl))) }
                                            }
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text("${ev.year} — ${ev.title}", style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                        Text("${if (isEn) "Source" else "المصدر"}: ${ev.sourceName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.8.dp, color = MaterialTheme.colorScheme.outline)
                                }
                            }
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
                style = MaterialTheme.typography.titleMedium,
                fontFamily = AmiriFontFamily,
                fontWeight = FontWeight.ExtraBold,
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

@Composable
private fun BroadsheetHeroArticle(
    article: NewsArticle,
    lang: AppLanguage,
    showSummary: Boolean,
    showReadingTime: Boolean,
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
            if (article.categoryName.isNotBlank()) {
                Text(
                    text = article.categoryName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = NegmCrimson
                )
            }
            Text(
                text = article.title,
                style = MaterialTheme.typography.headlineSmall,
                fontFamily = AmiriFontFamily,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 30.sp,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            if (showSummary && article.summary.isNotBlank()) {
                Text(
                    text = article.summary,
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
        }
    }
}

@Composable
private fun BroadsheetHeadlineRow(
    article: NewsArticle,
    lang: AppLanguage,
    showReadingTime: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEn = lang == AppLanguage.EN
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("home_article_row_${article.id}"),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (article.categoryName.isNotBlank()) {
                Text(
                    text = if (article.breaking) "${if (isEn) "Breaking" else "عاجل"} • ${article.categoryName}" else article.categoryName,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = NegmCrimson,
                    maxLines = 1
                )
            }
            Text(
                text = article.title,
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
            style = MaterialTheme.typography.titleLarge,
            fontFamily = AmiriFontFamily,
            fontWeight = FontWeight.ExtraBold,
            color = NegmCrimson,
            modifier = Modifier.width(24.dp)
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
