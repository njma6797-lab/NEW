package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.data.model.NewsArticle
import com.example.data.model.NewsCategory
import com.example.data.model.localizedName
import com.example.data.repository.*
import com.example.ui.components.NegmNewsImage
import com.example.ui.theme.LocalAppLanguage
import com.example.util.DateFormatters
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyFeedAndCommunityScreen(
    articles: List<NewsArticle>,
    categories: List<NewsCategory>,
    prefs: UserPreferences,
    extrasStore: NegmLocalExtrasStore,
    onBack: () -> Unit,
    onOpenArticle: (NewsArticle) -> Unit,
    onToggleFollowTopic: (String) -> Unit,
    onToggleFollowCountry: (String) -> Unit,
    onAddMutedKeyword: (String) -> Unit,
    onRemoveMutedKeyword: (String) -> Unit,
    onClearHistory: () -> Unit,
    onClearPersonalization: () -> Unit,
    onOpenAuthorPage: (String) -> Unit = {}
) {
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    var activeTab by remember { mutableIntStateOf(0) } // 0=MyFeed, 1=Digests, 2=Community, 3=History
    var newMuteWord by remember { mutableStateOf("") }
    var history by remember { mutableStateOf(extrasStore.getReadingHistory()) }
    var tipTitle by remember { mutableStateOf("") }
    var tipDetails by remember { mutableStateOf("") }
    var tipLocation by remember { mutableStateOf("") }
    var tipContact by remember { mutableStateOf("") }
    var tipSentNotice by remember { mutableStateOf(false) }

    val availableCountries = listOf("مصر", "السعودية", "الإمارات", "فلسطين", "الأردن", "المغرب", "الولايات المتحدة", "أوروبا")
    val mutedLower = remember(prefs.mutedKeywords) { prefs.mutedKeywords.map { it.lowercase() } }

    val myFeedArticles = remember(articles, prefs.favoriteCategories, prefs.followedTopics, prefs.followedJournalists, prefs.followedCountries, mutedLower) {
        val base = articles.filterNot { art ->
            val hay = "${art.title} ${art.summary} ${art.categoryName}".lowercase()
            mutedLower.any { kw -> kw.isNotBlank() && hay.contains(kw) }
        }
        val hasPrefs = prefs.favoriteCategories.isNotEmpty() || prefs.followedTopics.isNotEmpty() ||
            prefs.followedJournalists.isNotEmpty() || prefs.followedCountries.isNotEmpty()
        if (!hasPrefs) base.take(25)
        else base.filter { art ->
            art.categoryId in prefs.favoriteCategories ||
                prefs.followedJournalists.any { art.authorName.contains(it, ignoreCase = true) } ||
                prefs.followedTopics.any { t -> art.title.contains(t, true) || art.summary.contains(t, true) || art.tags.any { it.contains(t, true) } } ||
                prefs.followedCountries.any { c -> art.countryTag.contains(c, true) || art.title.contains(c, true) }
        }.ifEmpty { base.take(20) }
    }

    val quizQuestions = remember(articles) {
        articles.filter { it.title.length >= 20 }.take(3).mapIndexed { idx, a ->
            val wrong = articles.filter { it.id != a.id && it.categoryName != a.categoryName }
                .map { it.categoryName }.distinct().take(2)
            val opts = (listOf(a.categoryName) + wrong).ifEmpty { listOf(a.categoryName, "عام") }.shuffled()
            Triple(a.title, a.categoryName, opts to idx)
        }
    }
    var quizAnswers by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }
    var pollVote by remember { mutableStateOf(extrasStore.getPollVote("main_daily_poll")) }
    var topicVote by remember { mutableStateOf(extrasStore.getPollVote("topic_of_week")) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEn) "My Feed & Community" else "خلاصتي والمجتمع", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("myfeed_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = if (isEn) "Back" else "رجوع")
                    }
                }
            )
        }
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize().padding(pad)) {
            ScrollableTabRow(selectedTabIndex = activeTab, edgePadding = 12.dp) {
                listOf(
                    if (isEn) "For You" else "خلاصتي",
                    if (isEn) "Digests" else "النشرات",
                    if (isEn) "Community" else "تفاعل",
                    if (isEn) "History" else "السجل"
                ).forEachIndexed { idx, label ->
                    Tab(selected = activeTab == idx, onClick = { activeTab = idx }, text = { Text(label) })
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                contentPadding = PaddingValues(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeTab) {
                    0 -> {
                        item {
                            Text(if (isEn) "Follow Countries" else "متابعة دولة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                availableCountries.forEach { c ->
                                    val selected = c in prefs.followedCountries
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onToggleFollowCountry(c) },
                                        label = { Text(c) }
                                    )
                                }
                            }
                        }
                        item {
                            Text(if (isEn) "Mute Words / Topics" else "كتم كلمة أو موضوع", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = newMuteWord,
                                    onValueChange = { newMuteWord = it },
                                    singleLine = true,
                                    placeholder = { Text(if (isEn) "Word to mute..." else "كلمة للكتم...") },
                                    modifier = Modifier.weight(1f).testTag("mute_keyword_input")
                                )
                                Button(onClick = {
                                    if (newMuteWord.isNotBlank()) {
                                        onAddMutedKeyword(newMuteWord.trim())
                                        newMuteWord = ""
                                    }
                                }, modifier = Modifier.minimumInteractiveComponentSize()) { Text(if (isEn) "Mute" else "كتم") }
                            }
                            if (prefs.mutedKeywords.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    prefs.mutedKeywords.forEach { kw ->
                                        InputChip(
                                            selected = true,
                                            onClick = { onRemoveMutedKeyword(kw) },
                                            label = { Text("$kw ×") }
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            Text(
                                if (isEn) "Personalized Stories (${myFeedArticles.size})" else "أخبار مخصصة لك (${myFeedArticles.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(myFeedArticles, key = { "mf_${it.id}" }) { art ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenArticle(art) }
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(art.categoryName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(art.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${art.verifiedJournalistDisplay()} • ${DateFormatters.formatRelative(art.effectivePublishedMs(), LocalAppLanguage.current)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.clickable { onOpenAuthorPage(art.verifiedJournalistDisplay()) }
                                    )
                                }
                                NegmNewsImage(
                                    imageUrl = art.imageUrl,
                                    contentDescription = art.title,
                                    showWatermarkChip = false,
                                    modifier = Modifier.size(84.dp, 64.dp)
                                )
                            }
                            HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outline)
                        }
                        item {
                            OutlinedButton(
                                onClick = {
                                    extrasStore.clearPersonalization()
                                    onClearPersonalization()
                                },
                                modifier = Modifier.fillMaxWidth().testTag("clear_personalization_btn")
                            ) {
                                Text(if (isEn) "Clear Personalization Data" else "مسح بيانات التخصيص")
                            }
                        }
                    }
                    1 -> {
                        val morning = articles.sortedByDescending { it.effectivePublishedMs() }.take(5)
                        val evening = articles.filter { it.breaking || it.pinned }.ifEmpty { articles.drop(5) }.take(5)
                        val weekly = articles.sortedByDescending { it.viewsCount }.take(7)

                        item { DigestCard(if (isEn) "Morning Edition" else "النشرة الصباحية", morning, onOpenArticle) }
                        item { DigestCard(if (isEn) "Evening Edition" else "النشرة المسائية", evening, onOpenArticle) }
                        item { DigestCard(if (isEn) "Weekly Digest" else "الملخص الأسبوعي", weekly, onOpenArticle) }
                    }
                    2 -> {
                        // Poll (#94)
                        item {
                            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(if (isEn) "Daily Reader Poll" else "استطلاع رأي القرّاء", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(if (isEn) "Which section do you follow most daily?" else "أي قسم تتابعه يوميًا بشكل أكبر؟", style = MaterialTheme.typography.bodyMedium)
                                    listOf(
                                        if (isEn) "Breaking & Politics" else "العاجل والسياسة",
                                        if (isEn) "Economy & Markets" else "الاقتصاد والأسواق",
                                        if (isEn) "Sports & Live Scores" else "الرياضة والمباريات",
                                        if (isEn) "Technology & Science" else "التكنولوجيا"
                                    ).forEach { opt ->
                                        val chosen = pollVote == opt
                                        FilterChip(
                                            selected = chosen,
                                            onClick = {
                                                pollVote = opt
                                                extrasStore.castPollVote("main_daily_poll", opt)
                                            },
                                            label = { Text(if (chosen) "✓ $opt" else opt) },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                        // Topic of Week Vote (#97)
                        item {
                            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(if (isEn) "Topic of the Week Vote" else "تصويت على ملف الأسبوع", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    val weekOptions = categories.take(4).map { it.localizedName(LocalAppLanguage.current) }
                                    weekOptions.forEach { opt ->
                                        val chosen = topicVote == opt
                                        FilterChip(
                                            selected = chosen,
                                            onClick = {
                                                topicVote = opt
                                                extrasStore.castPollVote("topic_of_week", opt)
                                            },
                                            label = { Text(if (chosen) "✓ $opt" else opt) },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                        // Weekly News Quiz (#95)
                        if (quizQuestions.isNotEmpty()) {
                            item {
                                val score = quizQuestions.indices.count { i -> quizAnswers[i] == quizQuestions[i].second }
                                LaunchedEffect(quizAnswers.size) {
                                    if (quizAnswers.size == quizQuestions.size) extrasStore.recordQuizScore(score)
                                }
                                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            if (isEn) "Weekly News Quiz (Best: ${extrasStore.getQuizBestScore()}/${quizQuestions.size})"
                                            else "مسابقة الأخبار الأسبوعية (أفضل نتيجة: ${extrasStore.getQuizBestScore()}/${quizQuestions.size})",
                                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold
                                        )
                                        quizQuestions.forEachIndexed { idx, (title, correct, pair) ->
                                            Text(
                                                "${idx + 1}. $title",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                pair.first.forEach { opt ->
                                                    val picked = quizAnswers[idx] == opt
                                                    FilterChip(
                                                        selected = picked,
                                                        onClick = { quizAnswers = quizAnswers + (idx to opt) },
                                                        label = {
                                                            Text(
                                                                if (picked) (if (opt == correct) "✓ $opt" else "✗ $opt") else opt
                                                            )
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        // Send Your News Tip (#96)
                        item {
                            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(if (isEn) "Submit Your News Tip (Reviewed)" else "ابعت خبرك (يُراجع قبل النشر)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    OutlinedTextField(value = tipTitle, onValueChange = { tipTitle = it }, label = { Text(if (isEn) "Headline" else "عنوان الخبر") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = tipDetails, onValueChange = { tipDetails = it }, label = { Text(if (isEn) "Details" else "التفاصيل") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = tipLocation, onValueChange = { tipLocation = it }, label = { Text(if (isEn) "City / Location" else "المكان / المدينة") }, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = tipContact, onValueChange = { tipContact = it }, label = { Text(if (isEn) "Contact (optional)" else "وسيلة تواصل (اختياري)") }, modifier = Modifier.fillMaxWidth())
                                    Button(
                                        onClick = {
                                            if (tipTitle.isNotBlank() && tipDetails.isNotBlank()) {
                                                extrasStore.submitUserTip(tipTitle, tipDetails, tipLocation, tipContact)
                                                tipTitle = ""; tipDetails = ""; tipLocation = ""; tipContact = ""
                                                tipSentNotice = true
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().testTag("submit_tip_btn")
                                    ) { Text(if (isEn) "Submit for Editorial Review" else "إرسال للمراجعة التحريرية") }
                                    if (tipSentNotice) {
                                        Text(
                                            if (isEn) "Received — queued for editor review." else "تم استلام رسالتك وهي قيد مراجعة التحرير.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    3 -> {
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(if (isEn) "Reading History (${history.size})" else "سجل القراءة (${history.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                TextButton(onClick = {
                                    extrasStore.clearReadingHistory()
                                    history = emptyList()
                                    onClearHistory()
                                }) { Text(if (isEn) "Clear All" else "مسح السجل") }
                            }
                        }
                        if (history.isEmpty()) {
                            item {
                                Text(if (isEn) "No reading history yet." else "لا يوجد سجل قراءة بعد.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            items(history, key = { "hist_${it.articleId}" }) { h ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            articles.firstOrNull { it.id == h.articleId }?.let(onOpenArticle)
                                        }
                                        .padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(h.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 2)
                                        Text("${h.categoryName} • ${DateFormatters.formatRelative(h.timestampMs, LocalAppLanguage.current)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    NegmNewsImage(imageUrl = h.imageUrl, contentDescription = h.title, showWatermarkChip = false, modifier = Modifier.size(72.dp, 54.dp))
                                }
                                HorizontalDivider(thickness = 0.8.dp, color = MaterialTheme.colorScheme.outline)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DigestCard(title: String, items: List<NewsArticle>, onOpenArticle: (NewsArticle) -> Unit) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            items.forEachIndexed { idx, a ->
                Row(modifier = Modifier.fillMaxWidth().clickable { onOpenArticle(a) }.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${idx + 1}.", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(a.title, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveServicesHubScreen(
    prefs: UserPreferences,
    onSelectCity: (String) -> Unit,
    onToggleTempUnit: (String) -> Unit,
    onBack: () -> Unit
) {
    val ctx = LocalContext.current
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    val scope = rememberCoroutineScope()

    var weather by remember { mutableStateOf<WeatherSnapshot?>(null) }
    var fx by remember { mutableStateOf<CurrencySnapshot?>(null) }
    var gold by remember { mutableStateOf<GoldSnapshot?>(null) }
    var prayer by remember { mutableStateOf<PrayerTimesSnapshot?>(null) }
    var matches by remember { mutableStateOf<List<MatchScoreItem>>(emptyList()) }
    var onThisDay by remember { mutableStateOf<List<HistoricalEventItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    fun reload() {
        loading = true
        scope.launch {
            val cal = Calendar.getInstance()
            weather = NegmLiveServicesRepository.fetchWeather(prefs.weatherCity)
            fx = NegmLiveServicesRepository.fetchCurrencyRates()
            gold = NegmLiveServicesRepository.fetchGoldPrices()
            prayer = NegmLiveServicesRepository.fetchPrayerTimes(prefs.weatherCity)
            matches = NegmLiveServicesRepository.fetchLiveMatches()
            onThisDay = NegmLiveServicesRepository.fetchOnThisDay(cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH), if (isEn) "en" else "ar")
            loading = false
        }
    }

    LaunchedEffect(prefs.weatherCity) { reload() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEn) "Services & Markets" else "الخدمات والأسواق الحية", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    IconButton(onClick = { reload() }) { Icon(Icons.Outlined.Refresh, contentDescription = "Refresh") }
                }
            )
        }
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(pad).padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (loading) {
                item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
            }
            // City & Temperature unit (#110, #111)
            item {
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (isEn) "Weather" else "الطقس", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(selected = prefs.tempUnit == "C", onClick = { onToggleTempUnit("C") }, label = { Text("°C") })
                                FilterChip(selected = prefs.tempUnit == "F", onClick = { onToggleTempUnit("F") }, label = { Text("°F") })
                            }
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            NegmLiveServicesRepository.supportedCities.forEach { (ar, en, _) ->
                                FilterChip(
                                    selected = prefs.weatherCity.equals(en, ignoreCase = true),
                                    onClick = { onSelectCity(en) },
                                    label = { Text(if (isEn) en else ar) }
                                )
                            }
                        }
                        val w = weather
                        if (w != null) {
                            Text("${w.cityName}: ${w.formattedTemp(prefs.tempUnit)} • ${w.windKmh.toInt()} km/h", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text("المصدر: ${w.sourceName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else if (!loading) {
                            Text(if (isEn) "Unable to reach weather source right now." else "تعذّر الوصول لمصدر الطقس حاليًا.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            // Currency rates (#112)
            item {
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(if (isEn) "Currency Rates (vs EGP)" else "أسعار العملات مقابل الجنيه المصري", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        val cur = fx
                        if (cur != null) {
                            cur.ratesToEgp.forEach { (code, value) ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("1 $code", fontWeight = FontWeight.SemiBold)
                                    Text(String.format(Locale.US, "%.2f EGP", value), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text("المصدر: ${cur.sourceName} • ${cur.updatedAt}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else if (!loading) {
                            Text(if (isEn) "Currency API unavailable offline." else "بيانات العملات غير متاحة حاليًا بدون إنترنت.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            // Gold prices (#113)
            item {
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(if (isEn) "Gold Prices" else "أسعار الذهب", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        val g = gold
                        if (g != null) {
                            Text(String.format(Locale.US, "الأونصة: $%.2f", g.ounceUsd), fontWeight = FontWeight.Bold)
                            Text(String.format(Locale.US, "عيار 24: %.0f EGP / جرام", g.gram24Egp))
                            Text(String.format(Locale.US, "عيار 21: %.0f EGP / جرام", g.gram21Egp), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Text(String.format(Locale.US, "عيار 18: %.0f EGP / جرام", g.gram18Egp))
                            Text("المصدر: ${g.sourceName} • ${g.updatedAt}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else if (!loading) {
                            Text(if (isEn) "Live gold spot unavailable right now." else "سعر الذهب الحي غير متاح مؤقتًا من المصدر.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            // Prayer times (#114)
            item {
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(if (isEn) "Prayer Times (${prefs.weatherCity})" else "مواقيت الصلاة (${prefs.weatherCity})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        val p = prayer
                        if (p != null) {
                            listOf(
                                (if (isEn) "Fajr" else "الفجر") to p.fajr,
                                (if (isEn) "Sunrise" else "الشروق") to p.sunrise,
                                (if (isEn) "Dhuhr" else "الظهر") to p.dhuhr,
                                (if (isEn) "Asr" else "العصر") to p.asr,
                                (if (isEn) "Maghrib" else "المغرب") to p.maghrib,
                                (if (isEn) "Isha" else "العشاء") to p.isha
                            ).forEach { (label, time) ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(label); Text(time, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text("المصدر: ${p.sourceName} • ${p.dateReadable}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else if (!loading) {
                            Text(if (isEn) "Prayer times unavailable offline." else "مواقيت الصلاة غير متاحة حاليًا.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            // Match scores (#115)
            item {
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (isEn) "Match Scores" else "نتائج المباريات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (matches.isNotEmpty()) {
                            matches.forEach { m ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${m.homeTeam} ${m.homeScore} - ${m.awayScore} ${m.awayTeam}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                    Text(m.statusText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Text("المصدر: ESPN Public Scoreboard", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else if (!loading) {
                            Text(if (isEn) "No live scoreboard events right now." else "لا توجد مباريات معروضة حاليًا من المصدر.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            // On This Day (#40)
            if (onThisDay.isNotEmpty()) {
                item {
                    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(if (isEn) "On This Day in History" else "حدث في مثل هذا اليوم", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            onThisDay.forEach { ev ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ev.sourceUrl))) }
                                        }
                                        .padding(vertical = 4.dp)
                                ) {
                                    Text("${ev.year} — ${ev.title}", style = MaterialTheme.typography.bodySmall)
                                    Text("المصدر: ${ev.sourceName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InAppInboxScreen(
    extrasStore: NegmLocalExtrasStore,
    onOpenNewsId: (String) -> Unit,
    onBack: () -> Unit
) {
    val isEn = LocalAppLanguage.current == AppLanguage.EN
    var messages by remember { mutableStateOf(extrasStore.getInbox()) }
    LaunchedEffect(Unit) { extrasStore.markAllInboxRead() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEn) "Notifications Inbox" else "صندوق الإشعارات", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    TextButton(onClick = { extrasStore.clearInbox(); messages = emptyList() }) {
                        Text(if (isEn) "Clear" else "مسح")
                    }
                }
            )
        }
    ) { pad ->
        if (messages.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                Text(if (isEn) "No notifications in inbox yet." else "لا توجد إشعارات محفوظة في الصندوق بعد.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(messages, key = { it.id }) { m ->
                    OutlinedCard(modifier = Modifier.fillMaxWidth().clickable { if (m.newsId.isNotBlank()) onOpenNewsId(m.newsId) }) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(m.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(m.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(DateFormatters.formatRelative(m.timestampMs, LocalAppLanguage.current), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}
