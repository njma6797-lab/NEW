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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import com.example.data.local.NegmLocalExtrasStore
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
import com.example.data.model.localizedName
import com.example.ui.components.EmptyNewsState
import com.example.ui.components.NegmNewsImage
import com.example.ui.components.NewsListCard
import com.example.ui.components.SectionHeaderRow
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalNegmStrings
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmCyanAccent
import com.example.ui.theme.NegmLiveEmerald
import com.example.ui.theme.NegmSapphire
import com.example.ui.theme.NegmWhite
import com.example.ui.viewmodel.SearchSortMode
import com.example.util.DateFormatters

@Composable
fun SearchScreen(
    allArticles: List<NewsArticle>,
    bookmarkedIds: Set<String>,
    searchProvider: (String, SearchSortMode) -> List<NewsArticle>,
    isOwnerStaff: Boolean = false,
    onOpenArticle: (NewsArticle) -> Unit,
    onToggleBookmark: (NewsArticle) -> Unit,
    onShareArticle: (NewsArticle) -> Unit,
    onFacebookPost: (NewsArticle) -> Unit = {},
    onCopyArticleLink: ((NewsArticle) -> Unit)? = null,
    onWhatsAppShare: ((NewsArticle) -> Unit)? = null,
    onOpenOwnerProfile: (() -> Unit)? = null
) {
    val strings = LocalNegmStrings.current
    var query by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(SearchSortMode.LATEST) }
    var selectedCategoryId by remember { mutableStateOf("all") }
    var selectedDateRange by remember { mutableStateOf("all") }

    val availableSections = remember(allArticles) {
        allArticles
            .map { it.categoryId to it.categoryName.ifBlank { it.categoryId } }
            .filter { it.first.isNotBlank() }
            .distinctBy { it.first }
    }

    val results = remember(query, sortMode, selectedCategoryId, selectedDateRange, allArticles) {
        val nowMs = System.currentTimeMillis()
        val minEpochMs = when (selectedDateRange) {
            "today" -> nowMs - 24L * 60L * 60L * 1000L
            "week" -> nowMs - 7L * 24L * 60L * 60L * 1000L
            "month" -> nowMs - 30L * 24L * 60L * 60L * 1000L
            else -> 0L
        }
        searchProvider(query, sortMode).filter { art ->
            val catOk = selectedCategoryId == "all" || art.categoryId == selectedCategoryId
            val dateOk = minEpochMs == 0L || art.effectivePublishedMs() >= minEpochMs
            catOk && dateOk
        }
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
                val ctx = LocalContext.current
                val extrasStore = remember(ctx) { NegmLocalExtrasStore(ctx) }
                var searchHistory by remember { mutableStateOf(extrasStore.getSearchHistory()) }
                val voiceLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.StartActivityForResult()
                ) { res ->
                    if (res.resultCode == Activity.RESULT_OK) {
                        val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
                        if (spoken.isNotBlank()) {
                            query = spoken
                            extrasStore.recordSearch(spoken)
                            searchHistory = extrasStore.getSearchHistory()
                        }
                    }
                }
                LaunchedEffect(query) {
                    val trimmed = query.trim()
                    if (trimmed.length >= 3) {
                        kotlinx.coroutines.delay(800)
                        extrasStore.recordSearch(trimmed)
                        searchHistory = extrasStore.getSearchHistory()
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(strings.searchHint) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = NegmCrimson) },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (strings.isEnglish) "en-US" else "ar-EG")
                                            putExtra(RecognizerIntent.EXTRA_PROMPT, if (strings.isEnglish) "Speak to search..." else "تحدث للبحث...")
                                        }
                                        runCatching { voiceLauncher.launch(intent) }
                                    },
                                    modifier = Modifier.testTag("search_voice_btn")
                                ) {
                                    Icon(Icons.Default.Mic, contentDescription = if (strings.isEnglish) "Voice search" else "بحث صوتي", tint = NegmCrimson)
                                }
                                if (query.isNotEmpty()) {
                                    IconButton(onClick = { query = "" }) {
                                        Icon(Icons.Default.Clear, contentDescription = if (strings.isEnglish) "Clear search" else "مسح البحث")
                                    }
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_input_field")
                    )

                    // Autocomplete Suggestions (#126)
                    val qTrim = query.trim()
                    if (qTrim.length >= 2) {
                        val suggestions = remember(qTrim, allArticles) {
                            allArticles.map { it.title }
                                .filter { it.contains(qTrim, ignoreCase = true) && !it.equals(qTrim, ignoreCase = true) }
                                .distinct()
                                .take(4)
                        }
                        if (suggestions.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(suggestions) { sug ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { query = sug.take(40) },
                                        label = { Text(sug.take(28)) }
                                    )
                                }
                            }
                        }
                    } else if (searchHistory.isNotEmpty()) {
                        // Search History with Clear (#127)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (strings.isEnglish) "Recent Searches" else "سجل البحث", style = MaterialTheme.typography.labelLarge)
                            TextButton(onClick = {
                                extrasStore.clearSearchHistory()
                                searchHistory = emptyList()
                            }) { Text(if (strings.isEnglish) "Clear" else "مسح") }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(searchHistory.take(8)) { h ->
                                FilterChip(
                                    selected = false,
                                    onClick = { query = h },
                                    label = { Text(h) }
                                )
                            }
                        }
                    }
                }
            }

            // Section Filter Row
            if (availableSections.isNotEmpty()) {
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("search_section_filter_row")
                    ) {
                        item(key = "srch_cat_all") {
                            FilterChip(
                                selected = selectedCategoryId == "all",
                                onClick = { selectedCategoryId = "all" },
                                label = { Text(if (strings.isEnglish) "All Sections" else "كل الأقسام") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NegmCrimson,
                                    selectedLabelColor = NegmWhite
                                ),
                                modifier = Modifier.testTag("search_cat_all")
                            )
                        }
                        items(availableSections, key = { "srch_cat_${it.first}" }) { (id, name) ->
                            FilterChip(
                                selected = selectedCategoryId == id,
                                onClick = { selectedCategoryId = if (selectedCategoryId == id) "all" else id },
                                label = { Text(name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NegmCrimson,
                                    selectedLabelColor = NegmWhite
                                ),
                                modifier = Modifier.testTag("search_cat_$id")
                            )
                        }
                    }
                }
            }

            // Date Range Filter Row
            item {
                val dateRanges = listOf(
                    "all" to (if (strings.isEnglish) "Anytime" else "كل الأوقات"),
                    "today" to (if (strings.isEnglish) "Today" else "اليوم"),
                    "week" to (if (strings.isEnglish) "7 Days" else "آخر 7 أيام"),
                    "month" to (if (strings.isEnglish) "30 Days" else "آخر 30 يوماً")
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("search_date_filter_row")
                ) {
                    items(dateRanges, key = { "srch_date_${it.first}" }) { (key, label) ->
                        FilterChip(
                            selected = selectedDateRange == key,
                            onClick = { selectedDateRange = key },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NegmCrimson.copy(alpha = 0.22f),
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.testTag("search_date_$key")
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SearchSortMode.entries.forEach { mode ->
                        val labelText = if (strings.isEnglish) {
                            when (mode) {
                                SearchSortMode.LATEST -> "Latest"
                                SearchSortMode.MOST_VIEWED -> "Most Viewed"
                            }
                        } else {
                            mode.label
                        }
                        FilterChip(
                            selected = sortMode == mode,
                            onClick = { sortMode = mode },
                            label = { Text(labelText) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NegmCrimson,
                                selectedLabelColor = NegmWhite
                            )
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = if (strings.isEnglish) "${results.size} results" else "${results.size} نتيجة",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (results.isEmpty()) {
                item {
                    EmptyNewsState(
                        title = if (strings.isEnglish) "No matching articles" else "لا توجد نتائج مطابقة",
                        subtitle = if (strings.isEnglish) "Try different keywords or another news section." else "جرّب البحث بكلمات مفتاحية أخرى أو اسم قسم مختلف."
                    )
                }
            } else {
                items(results, key = { "srch_${it.id}" }) { article ->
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
    onMoveBookmarkToList: (String, String) -> Unit = { _, _ -> },
    onNavigateToSettings: () -> Unit
) {
    val strings = LocalNegmStrings.current
    val allKey = "__all__"
    var selectedList by remember { mutableStateOf(allKey) }
    val defaultListName = if (strings.isEnglish) "Favorites" else "المفضلة"
    val presetLists = if (strings.isEnglish) {
        listOf("Favorites", "Read Later", "Breaking")
    } else {
        listOf("المفضلة", "للقراءة لاحقاً", "عاجل")
    }
    val lists = remember(bookmarks, defaultListName, presetLists) {
        val dynamic = bookmarks.map { it.listName.ifBlank { defaultListName } }
        (listOf(allKey) + presetLists + dynamic).distinct()
    }
    val filtered = remember(bookmarks, selectedList, defaultListName) {
        if (selectedList == allKey) bookmarks
        else bookmarks.filter { it.listName.ifBlank { defaultListName } == selectedList }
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
                SectionHeaderRow(title = strings.bookmarksTitle, badge = "${bookmarks.size}")
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, NegmCyanAccent.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (session != null) {
                                if (strings.isEnglish)
                                    "Your saved stories are synced with ${session.email}"
                                else
                                    "تتم مزامنة محفوظاتك سحابياً مع حساب ${session.email}"
                            } else {
                                if (strings.isEnglish)
                                    "Saved stories are stored locally. Sign in with Google to sync across devices."
                                else
                                    "المحفوظات محفوظة محلياً. سجّل الدخول بحساب Google لمزامنتها بين أجهزتك."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        if (session == null) {
                            Spacer(Modifier.widthIn(min = 8.dp))
                            OutlinedButton(onClick = onNavigateToSettings, shape = RoundedCornerShape(12.dp)) {
                                Text(strings.signInBtnShort)
                            }
                        }
                    }
                }
            }

            if (bookmarks.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(lists) { name ->
                            FilterChip(
                                selected = selectedList == name,
                                onClick = { selectedList = name },
                                label = { Text(if (name == allKey) strings.allLabel else name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NegmSapphire,
                                    selectedLabelColor = NegmWhite
                                ),
                                modifier = Modifier.testTag("bookmark_folder_chip_$name")
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyNewsState(
                        title = if (strings.isEnglish) "No saved stories yet" else "قائمة المحفوظات فارغة",
                        subtitle = if (strings.isEnglish) "Tap the bookmark icon on any article to read it later offline." else "اضغط على أيقونة الحفظ داخل أي خبر لحفظه وقراءته لاحقاً حتى بدون إنترنت."
                    )
                }
            } else {
                items(filtered, key = { it.newsId }) { item ->
                    val matched = publishedNews.firstOrNull { it.id == item.newsId }
                    val currentFolder = item.listName.ifBlank { defaultListName }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenArticleById(item.newsId) }
                            .testTag("bookmark_card_${item.newsId}"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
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
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${item.categoryName} • $currentFolder",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NegmCrimson
                                        )
                                        Surface(
                                            color = NegmLiveEmerald.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(5.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CloudDone,
                                                    contentDescription = null,
                                                    tint = NegmLiveEmerald,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Text(
                                                    text = if (strings.isEnglish) "Offline" else "دون إنترنت",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = NegmLiveEmerald
                                                )
                                            }
                                        }
                                    }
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
                                        contentDescription = if (strings.isEnglish) "Remove bookmark" else "إزالة من المحفوظات",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(presetLists) { targetFolder ->
                                    val isCurrent = currentFolder == targetFolder
                                    Surface(
                                        color = if (isCurrent) NegmCrimson.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(
                                            0.8.dp,
                                            if (isCurrent) NegmCrimson else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                        ),
                                        modifier = Modifier.clickable(enabled = !isCurrent) {
                                            onMoveBookmarkToList(item.newsId, targetFolder)
                                        }
                                    ) {
                                        Text(
                                            text = targetFolder,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isCurrent) NegmCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    categories: List<NewsCategory>,
    preferences: UserPreferences,
    onToggleTopic: (String) -> Unit,
    onOpenNews: (String) -> Unit,
    onToggleNotificationCategory: (String) -> Unit = {},
    onClearNotificationCategoryFilters: () -> Unit = {},
    onToggleNotificationBreakingOnly: (Boolean) -> Unit = {},
    onToggleNotificationSound: (Boolean) -> Unit = {},
    onToggleNotificationVibration: (Boolean) -> Unit = {},
    hasNotificationPermission: Boolean = true,
    onRequestNotificationPermission: () -> Unit = {},
    onSendTestNotification: () -> Unit = {}
) {
    val lang = LocalAppLanguage.current
    val strings = LocalNegmStrings.current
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
                SectionHeaderRow(title = strings.notificationsTitle, badge = "${notifications.size}")
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, NegmCrimson.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("notifications_preferences_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (strings.isEnglish) {
                                "Push Alert Preferences by News Section"
                            } else {
                                "تخصيص إشعارات الأقسام ونوع التنبيه"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (strings.isEnglish) {
                                "Choose specific sections or leave 'All Sections' active (empty selection sends all matching news alerts)."
                            } else {
                                "اختر الأقسام التي تهمك لتصلك تنبيهاتها، أو اترك «كل الأقسام» مفعلاً لاستقبال كافة الأخبار."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        androidx.compose.foundation.layout.FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            androidx.compose.material3.FilterChip(
                                selected = preferences.notificationCategories.isEmpty(),
                                onClick = onClearNotificationCategoryFilters,
                                label = { Text(if (strings.isEnglish) "All Sections" else "كل الأقسام") },
                                colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NegmCrimson,
                                    selectedLabelColor = com.example.ui.theme.NegmWhite
                                ),
                                modifier = Modifier.testTag("notif_cat_chip_all")
                            )
                            categories.forEach { cat ->
                                val selected = cat.id in preferences.notificationCategories
                                androidx.compose.material3.FilterChip(
                                    selected = selected,
                                    onClick = { onToggleNotificationCategory(cat.id) },
                                    label = { Text(cat.localizedName(lang)) },
                                    colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NegmCrimson,
                                        selectedLabelColor = com.example.ui.theme.NegmWhite
                                    ),
                                    modifier = Modifier.testTag("notif_cat_chip_${cat.id}")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (strings.isEnglish) "Breaking & Pinned Only" else "الأخبار العاجلة والمثبتة فقط",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Switch(
                                checked = preferences.notificationBreakingOnly,
                                onCheckedChange = onToggleNotificationBreakingOnly,
                                modifier = Modifier.testTag("notif_breaking_only_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (strings.isEnglish) "Alert Sound" else "صوت التنبيهات",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Switch(
                                checked = preferences.notificationSoundEnabled,
                                onCheckedChange = onToggleNotificationSound,
                                modifier = Modifier.testTag("notif_sound_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (strings.isEnglish) "Vibration" else "الاهتزاز مع الإشعار",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Switch(
                                checked = preferences.notificationVibrationEnabled,
                                onCheckedChange = onToggleNotificationVibration,
                                modifier = Modifier.testTag("notif_vibration_switch")
                            )
                        }

                        if (!hasNotificationPermission) {
                            androidx.compose.material3.Button(
                                onClick = onRequestNotificationPermission,
                                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("notif_grant_permission_btn")
                            ) {
                                Text(
                                    text = if (strings.isEnglish) "Allow System Notifications" else "السماح بإذن الإشعارات على الجهاز",
                                    color = NegmWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onSendTestNotification,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NegmCyanAccent.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("notif_send_test_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = NegmCyanAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (strings.isEnglish) "Send Test Breaking Notification Now" else "اختبار وصول الإشعارات الآن",
                                color = NegmCyanAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (notifications.isEmpty()) {
                item {
                    EmptyNewsState(
                        title = if (strings.isEnglish) "No new notifications" else "لا توجد إشعارات جديدة حالياً",
                        subtitle = if (strings.isEnglish) "Breaking alerts and live dispatches will appear here as they arrive." else "ستظهر هنا تنبيهات الأخبار العاجلة والتغطيات المهمة فور إرسالها."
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
                                    text = DateFormatters.formatRelative(notif.createdAt?.toDate()?.time ?: 0L, lang),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NegmCrimson
                                )
                            }
                        }
                    }
                }
            }

            item {
                SectionHeaderRow(
                    title = if (strings.isEnglish) "Section Notification Topics" else "تنبيهات الأقسام السحابية (FCM)"
                )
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
                        Text(cat.localizedName(lang), style = MaterialTheme.typography.titleSmall)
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
