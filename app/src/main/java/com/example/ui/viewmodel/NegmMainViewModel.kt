package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil.imageLoader
import com.example.BuildConfig
import com.example.data.local.AppLanguage
import com.example.data.local.ImageQualityMode
import com.example.data.local.InteractionType
import com.example.data.local.InvoiceRecord
import com.example.data.local.InvoiceStore
import com.example.data.local.PreferencesStore
import com.example.data.local.UserPreferences
import com.example.data.model.AppNotification
import com.example.data.model.AppSettings
import com.example.data.model.hasNewerUpdate
import com.example.data.model.AnalyticsSummary
import com.example.data.model.ArticleComment
import com.example.data.model.ArticleStatus
import com.example.data.model.AuthUserSession
import com.example.data.model.BookmarkItem
import com.example.data.model.BreakingNewsItem
import com.example.data.model.CategoryAnalyticsPoint
import com.example.data.model.ContactMessage
import com.example.data.model.DefaultCategories
import com.example.data.model.ModeratorAccess
import com.example.data.model.NewsArticle
import com.example.data.model.NewsCategory
import com.example.data.model.NewsVideoItem
import com.example.data.model.PublishPlatform
import com.example.data.model.SponsorRequest
import com.example.data.model.UpgradeRequest
import com.example.data.model.UserProfile
import com.example.data.model.VERIFIED_JOURNALIST_NAME
import com.example.data.model.canPublishAsOwner
import com.example.data.model.localizedName
import com.example.data.remote.AiAnalysisMode
import com.example.data.remote.FirebaseSafe
import com.example.data.remote.GoogleAuthManager
import com.example.data.remote.NegmAiRepository
import com.example.data.remote.NegmAiUiState
import com.example.data.repository.NewsRepository
import com.example.data.repository.UserRepository
import com.example.ui.theme.ArabicFontOption
import com.example.ui.theme.FontScaleOption
import com.example.ui.theme.LineSpacingOption
import com.example.util.DateFormatters
import com.example.util.ImageWatermarkProcessor
import com.example.util.NewsNotificationHelper
import com.example.util.PosterAspectMode
import com.example.util.PosterStylePreset
import com.example.util.ProcessedWatermarkResult
import com.example.util.ReelVideoEncoder
import com.example.util.ShareHelper
import com.example.util.SplitVideoClip
import com.example.util.VideoSplitterHelper
import com.example.widget.NegmLiveNewsWidgetProvider
import com.example.data.model.DEEP_LINK_HOST
import com.example.worker.FacebookAutoPublishScheduler
import com.example.worker.FacebookBusinessAccount
import com.example.worker.FacebookGraphPublisher
import com.example.worker.FacebookPageEngagement
import com.example.worker.FacebookTargetGroup
import com.example.worker.ManagedFacebookPage
import com.example.worker.NewsSyncScheduler
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

enum class SearchSortMode(val label: String) {
    LATEST("الأحدث"),
    MOST_VIEWED("الأكثر مشاهدة")
}

data class WeatherCity(
    val key: String,
    val nameAr: String,
    val nameEn: String,
    val lat: Double,
    val lon: Double
)

val SUPPORTED_WEATHER_CITIES = listOf(
    WeatherCity("cairo", "القاهرة", "Cairo", 30.0444, 31.2357),
    WeatherCity("riyadh", "الرياض", "Riyadh", 24.7136, 46.6753),
    WeatherCity("dubai", "دبي", "Dubai", 25.2048, 55.2708),
    WeatherCity("amman", "عمّان", "Amman", 31.9454, 35.9284),
    WeatherCity("beirut", "بيروت", "Beirut", 33.8938, 35.5018),
    WeatherCity("doha", "الدوحة", "Doha", 25.2854, 51.5310),
    WeatherCity("casablanca", "الدار البيضاء", "Casablanca", 33.5731, -7.5898),
    WeatherCity("london", "لندن", "London", 51.5072, -0.1276)
)

data class WeatherState(
    val cityKey: String = "cairo",
    val cityNameAr: String = "القاهرة",
    val cityNameEn: String = "Cairo",
    val tempC: Int? = null,
    val weatherCode: Int = 0,
    val isLoading: Boolean = false
) {
    fun iconEmoji(): String = when (weatherCode) {
        0 -> "☀️"
        1, 2 -> "🌤️"
        3 -> "☁️"
        45, 48 -> "🌫️"
        51, 53, 55, 61, 63, 65, 80, 81, 82 -> "🌧️"
        71, 73, 75 -> "❄️"
        95, 96, 99 -> "⛈️"
        else -> "⛅"
    }

    fun conditionLabel(isEnglish: Boolean): String = when (weatherCode) {
        0 -> if (isEnglish) "Clear Sky" else "سماء صافية"
        1, 2 -> if (isEnglish) "Partly Cloudy" else "غائم جزئياً"
        3 -> if (isEnglish) "Overcast" else "غائم"
        45, 48 -> if (isEnglish) "Foggy" else "ضبابي"
        51, 53, 55, 61, 63, 65, 80, 81, 82 -> if (isEnglish) "Rainy" else "أمطار"
        95, 96, 99 -> if (isEnglish) "Storm" else "عاصفة رعدية"
        else -> if (isEnglish) "Fair" else "معتدل"
    }
}

data class FloatingBubbleState(
    val article: NewsArticle? = null,
    val unreadCount: Int = 0,
    val isExpandedPopup: Boolean = false,
    val isVisible: Boolean = false,
    val queueIndex: Int = 0
)

enum class StudioMediaMode(val labelAr: String, val labelEn: String) {
    HD_POSTER("بوستر HD", "HD Poster"),
    REAL_MP4_VIDEO("فيديو MP4 حقيقي", "Real MP4 Video")
}

data class FacebookPostStudioState(
    val article: NewsArticle? = null,
    val headlineDraft: String = "",
    val captionDraft: String = "",
    val posterFile: File? = null,
    val posterUri: Uri? = null,
    val videoFile: File? = null,
    val videoUri: Uri? = null,
    val mediaMode: StudioMediaMode = StudioMediaMode.HD_POSTER,
    val aspectMode: PosterAspectMode = PosterAspectMode.FACEBOOK_SQUARE,
    val stylePreset: PosterStylePreset = PosterStylePreset.BROADCAST_CLASSIC,
    val targetPlatform: PublishPlatform = PublishPlatform.FACEBOOK,
    val isGenerating: Boolean = false,
    val isEncodingVideo: Boolean = false,
    val error: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class NegmMainViewModel @JvmOverloads constructor(
    application: Application,
    private val newsRepository: NewsRepository = NewsRepository(application),
    private val userRepository: UserRepository = UserRepository(application),
    private val preferencesStore: PreferencesStore = PreferencesStore(application),
    private val negmAiRepository: NegmAiRepository = NegmAiRepository(application),
    private val invoiceStore: InvoiceStore = InvoiceStore(application)
) : AndroidViewModel(application) {

    private val _session = MutableStateFlow<AuthUserSession?>(null)
    val session: StateFlow<AuthUserSession?> = _session.asStateFlow()

    private val _pageLimit = MutableStateFlow(80L)
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isSyncingToCloud = MutableStateFlow(false)
    val isSyncingToCloud: StateFlow<Boolean> = _isSyncingToCloud.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _liveVideos = MutableStateFlow<List<NewsVideoItem>>(emptyList())
    val liveVideos: StateFlow<List<NewsVideoItem>> = _liveVideos.asStateFlow()

    private val _isLoadingVideos = MutableStateFlow(false)
    val isLoadingVideos: StateFlow<Boolean> = _isLoadingVideos.asStateFlow()

    private val _facebookPostStudio = MutableStateFlow(FacebookPostStudioState())
    val facebookPostStudio: StateFlow<FacebookPostStudioState> = _facebookPostStudio.asStateFlow()

    private val _weatherState = MutableStateFlow(WeatherState())
    val weatherState: StateFlow<WeatherState> = _weatherState.asStateFlow()

    private val _floatingBubbleState = MutableStateFlow(FloatingBubbleState())
    val floatingBubbleState: StateFlow<FloatingBubbleState> = _floatingBubbleState.asStateFlow()

    private val _showAiSheet = MutableStateFlow(false)
    val showAiSheet: StateFlow<Boolean> = _showAiSheet.asStateFlow()

    private val _aiAttachedArticle = MutableStateFlow<NewsArticle?>(null)
    val aiAttachedArticle: StateFlow<NewsArticle?> = _aiAttachedArticle.asStateFlow()

    private val _aiUiState = MutableStateFlow<NegmAiUiState>(NegmAiUiState.Idle)
    val aiUiState: StateFlow<NegmAiUiState> = _aiUiState.asStateFlow()

    private val _aiAnalysisMode = MutableStateFlow(AiAnalysisMode.INSTANT)
    val aiAnalysisMode: StateFlow<AiAnalysisMode> = _aiAnalysisMode.asStateFlow()

    private val _autoListenArticleId = MutableStateFlow<String?>(null)
    val autoListenArticleId: StateFlow<String?> = _autoListenArticleId.asStateFlow()

    private var aiStreamJob: Job? = null

    private val _isSplittingVideo = MutableStateFlow(false)
    val isSplittingVideo: StateFlow<Boolean> = _isSplittingVideo.asStateFlow()

    private val _videoSplitProgress = MutableStateFlow<Pair<Int, Int>?>(null)
    val videoSplitProgress: StateFlow<Pair<Int, Int>?> = _videoSplitProgress.asStateFlow()

    private val _splitVideoClips = MutableStateFlow<List<SplitVideoClip>>(emptyList())
    val splitVideoClips: StateFlow<List<SplitVideoClip>> = _splitVideoClips.asStateFlow()

    val invoices: StateFlow<List<InvoiceRecord>> = invoiceStore.invoicesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _isCloudSyncingInvoices = MutableStateFlow(false)
    val isCloudSyncingInvoices: StateFlow<Boolean> = _isCloudSyncingInvoices.asStateFlow()

    private val weatherHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .build()
    }

    val isFirebaseConfigured: Boolean
        get() = newsRepository.isFirebaseConfigured

    val preferences: StateFlow<UserPreferences> = preferencesStore.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserPreferences())

    private val activeLanguageFlow = preferences
        .map { it.appLanguage }
        .distinctUntilChanged()

    private val _suppressedDuplicateCount = MutableStateFlow(0)
    val suppressedDuplicateCount: StateFlow<Int> = _suppressedDuplicateCount.asStateFlow()

    val publishedNews: StateFlow<List<NewsArticle>> = combine(_pageLimit, activeLanguageFlow) { limit, lang ->
        limit to lang
    }
        .flatMapLatest { (limit, lang) -> newsRepository.observePublishedNews(limit, lang) }
        .combine(preferences.map { it.autoDedupEnabled to it.autoDedupMode }.distinctUntilChanged()) { articles, (dedupOn, mode) ->
            if (!dedupOn) articles
            else com.example.util.HeadlineDeduplicator.deduplicateArticles(
                articles,
                com.example.util.HeadlineDeduplicator.Sensitivity.fromKey(mode)
            ).items
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val todayTop50News: StateFlow<List<NewsArticle>> = publishedNews
        .map { all ->
            all.filter { DateFormatters.isToday(it.effectivePublishedMs()) }
                .sortedByDescending { it.effectivePublishedMs() }
                .take(50)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val mostReadNews: StateFlow<List<NewsArticle>> = publishedNews
        .map { all -> all.sortedByDescending { it.viewsCount } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val breakingNewsItems: StateFlow<List<BreakingNewsItem>> = newsRepository.observeActiveBreakingNews()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val categories: StateFlow<List<NewsCategory>> = newsRepository.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DefaultCategories.canonical)

    val notifications: StateFlow<List<AppNotification>> = newsRepository.observeNotifications()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val publicSettings: StateFlow<AppSettings> = newsRepository.observePublicSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppSettings())

    val bookmarks: StateFlow<List<BookmarkItem>> = _session
        .flatMapLatest { s -> userRepository.observeBookmarks(s?.uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val userProfile: StateFlow<UserProfile?> = _session
        .flatMapLatest { s -> userRepository.observeUserProfile(s?.uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val myUpgradeRequest: StateFlow<UpgradeRequest?> = _session
        .flatMapLatest { s -> userRepository.observeMyUpgradeRequest(s?.uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    // Owner-only real-time streams (strictly gated behind verified owner account)
    val adminAllNews: StateFlow<List<NewsArticle>> = _session
        .flatMapLatest { s ->
            if (s.canPublishAsOwner()) newsRepository.observeAllNewsForAdmin()
            else flowOf(emptyList())
        }
        .combine(preferences.map { it.autoDedupEnabled to it.autoDedupMode }.distinctUntilChanged()) { articles, (dedupOn, mode) ->
            if (!dedupOn) {
                _suppressedDuplicateCount.value = 0
                articles
            } else {
                val res = com.example.util.HeadlineDeduplicator.deduplicateArticles(
                    articles,
                    com.example.util.HeadlineDeduplicator.Sensitivity.fromKey(mode)
                )
                _suppressedDuplicateCount.value = res.suppressedCount
                res.items
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminAllBreakingNews: StateFlow<List<BreakingNewsItem>> = _session
        .flatMapLatest { s ->
            if (s.canPublishAsOwner()) newsRepository.observeAllBreakingNewsForAdmin()
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminContactMessages: StateFlow<List<ContactMessage>> = _session
        .flatMapLatest { s ->
            if (s.canPublishAsOwner()) newsRepository.observeContactMessagesForAdmin()
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminAllComments: StateFlow<List<ArticleComment>> = _session
        .flatMapLatest { s ->
            if (s.canPublishAsOwner()) newsRepository.observeAllCommentsForAdmin()
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminModerators: StateFlow<List<ModeratorAccess>> = _session
        .flatMapLatest { s ->
            if (s.canPublishAsOwner()) newsRepository.observeModerators()
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminUpgradeRequests: StateFlow<List<UpgradeRequest>> = _session
        .flatMapLatest { s ->
            if (s?.isPrimaryOwner == true) userRepository.observeAllUpgradeRequestsForOwner()
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val sponsorRequests: StateFlow<List<SponsorRequest>> = _session
        .flatMapLatest { s ->
            if (s != null) newsRepository.observeSponsorRequests()
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val cloudAnalyticsSummary: StateFlow<AnalyticsSummary?> = _session
        .flatMapLatest { s ->
            if (s?.isAdminVerified == true) newsRepository.observeCloudAnalyticsSummary()
            else flowOf(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val cloudCategoryAnalytics: StateFlow<List<AnalyticsSummary>> = _session
        .flatMapLatest { s ->
            if (s?.isAdminVerified == true) newsRepository.observeCloudCategoryAnalytics()
            else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _cloudHealthStatus = MutableStateFlow("")
    val cloudHealthStatus: StateFlow<String> = _cloudHealthStatus.asStateFlow()

    private val _isCheckingCloudHealth = MutableStateFlow(false)
    val isCheckingCloudHealth: StateFlow<Boolean> = _isCheckingCloudHealth.asStateFlow()

    val categoryAnalytics: StateFlow<List<CategoryAnalyticsPoint>> = combine(
        categories,
        adminAllNews,
        publishedNews,
        bookmarks,
        combine(
            newsRepository.observeCategoryEngagements(),
            cloudCategoryAnalytics,
            adminAllComments
        ) { local, cloud, comments -> Triple(local, cloud, comments) }
    ) { cats, adminArticles, pubArticles, userBookmarks, analyticsBundle ->
        val (engagements, cloudCats, allComments) = analyticsBundle
        val mergedArticles = (adminArticles + pubArticles).distinctBy { it.id }
        val engagementByCat = engagements.associateBy { it.categoryId }
        val cloudByCat = cloudCats.associateBy { it.categoryId.ifBlank { it.id.removePrefix("cat_") } }

        cats.map { cat ->
            val catArticles = mergedArticles.filter {
                it.categoryId == cat.id || (cat.id == "breaking" && it.breaking)
            }
            val cloudCat = cloudByCat[cat.id]
            val articleReads = catArticles.sumOf { it.viewsCount }
            val reads = maxOf(articleReads, cloudCat?.totalViews ?: 0L)
            val engagement = engagementByCat[cat.id]
            val activeBookmarksCount = userBookmarks.count { it.categoryId == cat.id }.toLong()
            val liveCommentsCount = allComments.count { it.categoryId == cat.id }.toLong()
            val bookmarksTotal = maxOf(engagement?.bookmarksCount ?: 0L, activeBookmarksCount, cloudCat?.bookmarksCount ?: 0L)
            val sharesTotal = maxOf(engagement?.sharesCount ?: 0L, cloudCat?.sharesCount ?: 0L)
            val commentsTotal = maxOf(engagement?.commentsCount ?: 0L, liveCommentsCount, cloudCat?.commentsCount ?: 0L)
            val linkCopiesTotal = maxOf(engagement?.linkCopiesCount ?: 0L, cloudCat?.linkCopiesCount ?: 0L)
            CategoryAnalyticsPoint(
                categoryId = cat.id,
                categoryName = cat.localizedName(preferences.value.appLanguage),
                articleCount = maxOf(catArticles.size, cloudCat?.totalArticles?.toInt() ?: 0),
                readsCount = reads,
                interactionsCount = bookmarksTotal + sharesTotal + commentsTotal + linkCopiesTotal,
                bookmarksCount = bookmarksTotal,
                sharesCount = sharesTotal,
                commentsCount = commentsTotal,
                linkCopiesCount = linkCopiesTotal
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private var authListener: FirebaseAuth.AuthStateListener? = null

    init {
        attachAuthListener()
        NewsSyncScheduler.schedulePeriodicSync(getApplication())
        refreshNewsFeed()
        refreshLiveVideos()
        refreshWeather()
        startFifteenMinuteAutoRefreshLoop()
        observeBreakingBubbleArrivals()
        observeAppUpdates()
        observeOwnerInvoicesFromCloud()
        resyncFcmTopics(silent = true)
        resumeFbAutoPublishIfEnabled()
        observeCloudPushAlertsLive()
        resumeCloudBroadcast2MinIfEnabled()
    }

    private fun observeOwnerInvoicesFromCloud() {
        viewModelScope.launch {
            _session
                .flatMapLatest { s ->
                    if (s?.isPrimaryOwner == true) {
                        _isCloudSyncingInvoices.value = true
                        newsRepository.observeOwnerInvoices()
                    } else {
                        _isCloudSyncingInvoices.value = false
                        flowOf(null)
                    }
                }
                .collect { cloudRecords ->
                    if (cloudRecords != null) {
                        if (cloudRecords.isNotEmpty()) {
                            invoiceStore.replaceAllFromCloud(cloudRecords)
                        }
                        _isCloudSyncingInvoices.value = false
                    }
                }
        }
    }

    private fun observeAppUpdates() {
        viewModelScope.launch {
            combine(publicSettings, preferences) { settings, prefs -> settings to prefs }
                .collect { (settings, prefs) ->
                    if (settings.hasNewerUpdate(BuildConfig.VERSION_CODE) &&
                        prefs.notificationsEnabled &&
                        prefs.lastNotifiedUpdateVersionCode < settings.latestAppVersionCode
                    ) {
                        val shown = NewsNotificationHelper.showAppUpdateNotification(
                            context = getApplication(),
                            versionName = settings.latestAppVersionName.ifBlank { "${settings.latestAppVersionCode}" },
                            updateNotes = settings.latestAppUpdateNotes,
                            downloadUrl = settings.latestAppDownloadUrl,
                            language = prefs.appLanguage
                        )
                        if (shown || !NewsNotificationHelper.hasNotificationPermission(getApplication())) {
                            preferencesStore.setLastNotifiedUpdateVersionCode(settings.latestAppVersionCode)
                        }
                    }
                }
        }
    }

    private var hasEstablishedNotificationBaseline = false

    private fun observeBreakingBubbleArrivals() {
        viewModelScope.launch {
            publishedNews.collect { list ->
                if (list.isEmpty()) return@collect
                NegmLiveNewsWidgetProvider.updateAllWidgets(getApplication())

                if (_floatingBubbleState.value.article == null) {
                    val topStory = list.firstOrNull { it.breaking || it.pinned } ?: list.first()
                    _floatingBubbleState.value = FloatingBubbleState(
                        article = topStory,
                        unreadCount = 1,
                        isExpandedPopup = false,
                        isVisible = true,
                        queueIndex = 0
                    )
                }

                val prefs = preferencesStore.preferences.first()
                if (!hasEstablishedNotificationBaseline) {
                    hasEstablishedNotificationBaseline = true
                    if (prefs.lastNotifiedArticleId.isBlank()) {
                        // Seed lastNotifiedArticleId only for existing baseline unless a breaking item arrives later
                        return@collect
                    }
                }

                if (prefs.notificationsEnabled && NewsNotificationHelper.hasNotificationPermission(getApplication())) {
                    val newDispatch = list
                        .filter { !prefs.hasAlreadyNotified(it.id) && prefs.matchesNotificationFilter(it) }
                        .sortedWith(
                            compareByDescending<NewsArticle> { it.breaking || it.pinned }
                                .thenByDescending { it.effectivePublishedMs() }
                        )
                        .firstOrNull()

                    if (newDispatch != null && newDispatch.id != prefs.lastNotifiedArticleId) {
                        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
                        val inQuiet = prefs.isInQuietHours(hour)
                        val soundAllowed = prefs.notificationSoundEnabled && !inQuiet
                        val vibrationAllowed = prefs.notificationVibrationEnabled && !inQuiet
                        triggerFloatingBubbleForArticle(newDispatch)
                        val shown = NewsNotificationHelper.showLatestNewsNotification(
                            context = getApplication(),
                            article = newDispatch,
                            language = prefs.appLanguage,
                            soundEnabled = soundAllowed,
                            vibrationEnabled = vibrationAllowed
                        )
                        if (shown) {
                            preferencesStore.setLastNotifiedArticleId(newDispatch.id)
                        }
                    }
                }
            }
        }
    }

    fun selectWeatherCity(cityKey: String) {
        val city = SUPPORTED_WEATHER_CITIES.firstOrNull { it.key == cityKey } ?: return
        _weatherState.value = _weatherState.value.copy(
            cityKey = city.key,
            cityNameAr = city.nameAr,
            cityNameEn = city.nameEn,
            isLoading = true
        )
        refreshWeather(city.key)
    }

    fun refreshWeather(cityKey: String = _weatherState.value.cityKey) {
        val city = SUPPORTED_WEATHER_CITIES.firstOrNull { it.key == cityKey } ?: SUPPORTED_WEATHER_CITIES.first()
        viewModelScope.launch {
            _weatherState.value = _weatherState.value.copy(isLoading = true)
            val fetched = withContext(Dispatchers.IO) {
                runCatching {
                    val url = "https://api.open-meteo.com/v1/forecast?latitude=${city.lat}&longitude=${city.lon}&current=temperature_2m,weather_code&timezone=auto"
                    val req = Request.Builder().url(url).build()
                    weatherHttpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) return@runCatching null
                        val body = resp.body?.string().orEmpty()
                        if (body.isBlank()) return@runCatching null
                        val current = JSONObject(body).optJSONObject("current") ?: return@runCatching null
                        val temp = current.optDouble("temperature_2m", Double.NaN)
                        val code = current.optInt("weather_code", 0)
                        if (temp.isNaN()) null else (temp.roundToInt() to code)
                    }
                }.getOrNull()
            }
            _weatherState.value = _weatherState.value.copy(
                cityKey = city.key,
                cityNameAr = city.nameAr,
                cityNameEn = city.nameEn,
                tempC = fetched?.first ?: _weatherState.value.tempC,
                weatherCode = fetched?.second ?: _weatherState.value.weatherCode,
                isLoading = false
            )
        }
    }

    fun triggerFloatingBubbleForArticle(article: NewsArticle) {
        val current = _floatingBubbleState.value
        _floatingBubbleState.value = current.copy(
            article = article,
            unreadCount = (current.unreadCount + 1).coerceAtMost(99),
            isVisible = true
        )
    }

    fun openFloatingMiniApp(articleOverride: NewsArticle? = null) {
        val current = _floatingBubbleState.value
        val candidate = articleOverride
            ?: current.article
            ?: publishedNews.value.firstOrNull { it.breaking || it.pinned }
            ?: publishedNews.value.firstOrNull()
        if (candidate != null) {
            _floatingBubbleState.value = current.copy(
                article = candidate,
                unreadCount = 0,
                isExpandedPopup = true,
                isVisible = true
            )
        }
    }

    fun minimizeFloatingMiniApp() {
        _floatingBubbleState.value = _floatingBubbleState.value.copy(
            isExpandedPopup = false,
            isVisible = _floatingBubbleState.value.article != null
        )
    }

    fun dismissFloatingBubble() {
        _floatingBubbleState.value = _floatingBubbleState.value.copy(
            isExpandedPopup = false,
            isVisible = false,
            unreadCount = 0
        )
    }

    fun cycleFloatingMiniAppNext() {
        val list = publishedNews.value
        if (list.isEmpty()) return
        val nextIdx = (_floatingBubbleState.value.queueIndex + 1) % list.size.coerceAtMost(20)
        _floatingBubbleState.value = _floatingBubbleState.value.copy(
            article = list[nextIdx],
            queueIndex = nextIdx,
            unreadCount = 0,
            isExpandedPopup = true,
            isVisible = true
        )
    }

    private fun startFifteenMinuteAutoRefreshLoop() {
        viewModelScope.launch {
            while (isActive) {
                val mins = preferences.value.cloudAlertIntervalMinutes.coerceIn(2, 60)
                delay(mins * 60_000L)
                if (preferences.value.autoSyncEnabled) {
                    performOnlineRefresh(showSpinner = false)
                }
            }
        }
    }

    private fun observeCloudPushAlertsLive() {
        viewModelScope.launch {
            var initialized = false
            notifications.collect { list ->
                val newest = list.firstOrNull() ?: return@collect
                val prefs = preferencesStore.preferences.first()
                if (!initialized) {
                    initialized = true
                    if (prefs.lastSeenCloudNotificationId.isBlank()) {
                        preferencesStore.setLastSeenCloudNotificationId(newest.id)
                    }
                    return@collect
                }
                if (newest.id.isNotBlank() && newest.id != prefs.lastSeenCloudNotificationId) {
                    preferencesStore.setLastSeenCloudNotificationId(newest.id)
                    if (prefs.notificationsEnabled && NewsNotificationHelper.hasNotificationPermission(getApplication())) {
                        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
                        val inQuiet = prefs.isInQuietHours(hour)
                        NewsNotificationHelper.showCloudPushAlert(
                            context = getApplication(),
                            notificationId = newest.id,
                            title = newest.title,
                            body = newest.body,
                            newsId = newest.newsId,
                            soundEnabled = prefs.notificationSoundEnabled && !inQuiet,
                            vibrationEnabled = prefs.notificationVibrationEnabled && !inQuiet
                        )
                    }
                    if (newest.newsId.isNotBlank()) {
                        syncFloatingBubbleFromNotification(newest.newsId)
                    }
                }
            }
        }
    }

    fun syncFloatingBubbleFromNotification(newsId: String?) {
        if (newsId.isNullOrBlank()) return
        viewModelScope.launch {
            val found = (publishedNews.value + adminAllNews.value).firstOrNull { it.id == newsId }
                ?: newsRepository.getArticleById(newsId)
            if (found != null) {
                _floatingBubbleState.value = _floatingBubbleState.value.copy(
                    article = found,
                    unreadCount = (_floatingBubbleState.value.unreadCount + 1).coerceAtLeast(1).coerceAtMost(99),
                    isVisible = true
                )
            }
        }
    }

    private suspend fun performOnlineRefresh(
        showSpinner: Boolean,
        notifyOnDone: Boolean = false,
        languageOverride: AppLanguage? = null
    ) {
        if (showSpinner) _isRefreshing.value = true
        val prefs = preferencesStore.preferences.first()
        val lang = languageOverride ?: prefs.appLanguage
        val res = newsRepository.refreshLiveWireNews(lang)
        res.onSuccess { count ->
            preferencesStore.setLastSyncEpochMs(System.currentTimeMillis())
            NegmLiveNewsWidgetProvider.updateAllWidgets(getApplication())
            if (prefs.notificationsEnabled && NewsNotificationHelper.hasNotificationPermission(getApplication())) {
                val unseen = newsRepository.getRecentPublishedArticlesOnce(lang, limit = 25)
                    .filter { !prefs.hasAlreadyNotified(it.id) && prefs.matchesNotificationFilter(it) }
                    .sortedWith(
                        compareByDescending<NewsArticle> { it.breaking || it.pinned }
                            .thenByDescending { it.effectivePublishedMs() }
                    )
                    .take(5)
                if (unseen.isNotEmpty()) {
                    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
                    val inQuiet = prefs.isInQuietHours(hour)
                    val soundAllowed = prefs.notificationSoundEnabled && !inQuiet
                    val vibrationAllowed = prefs.notificationVibrationEnabled && !inQuiet
                    triggerFloatingBubbleForArticle(unseen.first())
                    if (prefs.breakingDigestEnabled && unseen.size >= 3) {
                        if (NewsNotificationHelper.showBreakingDigestNotification(
                                context = getApplication(),
                                articles = unseen,
                                language = lang,
                                soundEnabled = soundAllowed,
                                vibrationEnabled = vibrationAllowed
                            )
                        ) {
                            unseen.forEach { preferencesStore.setLastNotifiedArticleId(it.id) }
                        }
                    } else {
                        for (art in unseen) {
                            if (NewsNotificationHelper.showLatestNewsNotification(
                                    context = getApplication(),
                                    article = art,
                                    language = lang,
                                    soundEnabled = soundAllowed,
                                    vibrationEnabled = vibrationAllowed
                                )
                            ) {
                                preferencesStore.setLastNotifiedArticleId(art.id)
                            }
                        }
                    }
                }
            }
            if (notifyOnDone) {
                _statusMessage.value = if (lang == AppLanguage.EN) {
                    "Synced $count verified articles from live agencies"
                } else {
                    "تم تحديث $count خبرًا من المصادر الرسمية الحية"
                }
            }
        }.onFailure {
            if (notifyOnDone) {
                _statusMessage.value = if (lang == AppLanguage.EN) {
                    "Unable to reach live agencies right now"
                } else {
                    "تعذر الاتصال بالمصادر الحية حالياً"
                }
            }
        }
        if (showSpinner) _isRefreshing.value = false
    }

    fun refreshLiveVideos(languageOverride: AppLanguage? = null) {
        viewModelScope.launch {
            _isLoadingVideos.value = true
            val lang = languageOverride ?: preferences.value.appLanguage
            newsRepository.fetchLiveVideoBulletins(lang)
                .onSuccess { videos ->
                    if (videos.isNotEmpty()) _liveVideos.value = videos
                }
            _isLoadingVideos.value = false
        }
    }

    fun ensureAuthSessionSynced() {
        attachAuthListener()
        val user = FirebaseSafe.getAuth(getApplication())?.currentUser ?: return
        syncSignedInUserSession(user)
    }

    private fun attachAuthListener() {
        if (authListener != null) return
        val auth = FirebaseSafe.getAuth(getApplication()) ?: return
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            if (user == null) {
                _session.value = null
            } else {
                syncSignedInUserSession(user)
            }
        }
        authListener = listener
        auth.addAuthStateListener(listener)
    }

    private fun syncSignedInUserSession(user: com.google.firebase.auth.FirebaseUser) {
        viewModelScope.launch {
            val verification = newsRepository.verifyServerAdminRole(user)
            _session.value = AuthUserSession(
                uid = user.uid,
                email = user.email.orEmpty(),
                displayName = user.displayName ?: "قارئ نجم نيوز",
                photoUrl = user.photoUrl?.toString().orEmpty(),
                isEmailVerified = user.isEmailVerified,
                isAdminVerified = verification.isAdmin,
                isPrimaryOwner = verification.isPrimaryOwner,
                staffRole = verification.staffRole
            )
            userRepository.syncUserProfileOnSignIn(
                user,
                preferences.value.favoriteCategories.toList()
            )
        }
    }

    fun refreshNewsFeed(notifyOnDone: Boolean = false) {
        viewModelScope.launch {
            performOnlineRefresh(showSpinner = true, notifyOnDone = notifyOnDone)
            refreshLiveVideos()
        }
    }

    fun loadMoreNews() {
        _pageLimit.value = _pageLimit.value + 30L
    }

    fun consumeStatusMessage() {
        _statusMessage.value = null
    }

    fun postStatusMessage(message: String) {
        _statusMessage.value = message
    }

    suspend fun fetchArticleById(newsId: String): NewsArticle? =
        newsRepository.getArticleById(newsId)

    suspend fun enrichArticleFullContent(article: NewsArticle): NewsArticle =
        newsRepository.enrichArticleFullContentIfNeeded(article, preferences.value.appLanguage)

    fun searchArticles(query: String, sortMode: SearchSortMode): List<NewsArticle> {
        val q = query.trim().lowercase()
        val list = publishedNews.value
        val filtered = if (q.isEmpty()) list else list.filter { article ->
            article.title.lowercase().contains(q) ||
                article.summary.lowercase().contains(q) ||
                article.content.lowercase().contains(q) ||
                article.categoryName.lowercase().contains(q) ||
                article.sourceName.lowercase().contains(q) ||
                article.tags.any { it.lowercase().contains(q) }
        }
        return when (sortMode) {
            SearchSortMode.LATEST -> filtered.sortedByDescending { it.effectivePublishedMs() }
            SearchSortMode.MOST_VIEWED -> filtered.sortedByDescending { it.viewsCount }
        }
    }

    fun observeComments(newsId: String): StateFlow<List<ArticleComment>> =
        newsRepository.observeComments(newsId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun recordArticleView(newsId: String) {
        viewModelScope.launch {
            val catId = (publishedNews.value + adminAllNews.value)
                .firstOrNull { it.id == newsId }?.categoryId.orEmpty()
            newsRepository.incrementArticleView(newsId, catId)
        }
    }

    fun recordArticleShare(article: NewsArticle) {
        viewModelScope.launch {
            newsRepository.recordCategoryInteraction(article.categoryId, InteractionType.SHARE)
        }
    }

    fun recordArticleLinkCopy(article: NewsArticle) {
        viewModelScope.launch {
            newsRepository.recordCategoryInteraction(article.categoryId, InteractionType.LINK_COPY)
        }
    }

    fun toggleBookmark(article: NewsArticle, listName: String = "المفضلة") {
        viewModelScope.launch {
            val exists = bookmarks.value.any { it.newsId == article.id }
            val result = userRepository.toggleBookmark(article, exists, listName)
            result.onSuccess { saved ->
                if (saved) {
                    newsRepository.recordCategoryInteraction(article.categoryId, InteractionType.BOOKMARK)
                }
                _statusMessage.value = if (saved) "تم حفظ الخبر في $listName" else "تمت إزالة الخبر من المحفوظات"
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "تعذر تحديث المحفوظات"
            }
        }
    }

    fun moveBookmarkToList(newsId: String, newListName: String) {
        viewModelScope.launch {
            userRepository.moveBookmarkToList(newsId, newListName)
                .onSuccess {
                    _statusMessage.value = "تم نقل الخبر إلى قائمة: $newListName"
                }
        }
    }

    fun submitComment(
        newsId: String,
        text: String,
        parentCommentId: String = "",
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            val matched = (publishedNews.value + adminAllNews.value).firstOrNull { it.id == newsId }
            val result = newsRepository.addComment(
                newsId = newsId,
                newsTitle = matched?.title.orEmpty(),
                categoryId = matched?.categoryId.orEmpty(),
                text = text,
                parentCommentId = parentCommentId
            )
            result.onSuccess {
                val categoryId = matched?.categoryId.orEmpty()
                if (categoryId.isNotBlank()) {
                    newsRepository.recordCategoryInteraction(categoryId, InteractionType.COMMENT)
                }
                val isEn = preferences.value.appLanguage == AppLanguage.EN
                _statusMessage.value = if (isEn) "Your comment was published" else "تم نشر تعليقك بنجاح"
                onDone()
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "تعذر نشر التعليق"
            }
        }
    }

    fun editComment(commentId: String, newText: String, onDone: () -> Unit) {
        viewModelScope.launch {
            newsRepository.editComment(commentId, newText)
                .onSuccess {
                    val isEn = preferences.value.appLanguage == AppLanguage.EN
                    _statusMessage.value = if (isEn) "Comment updated" else "تم تحديث التعليق"
                    onDone()
                }
                .onFailure {
                    _statusMessage.value = it.localizedMessage ?: "تعذر تحديث التعليق"
                }
        }
    }

    fun toggleCommentLike(commentId: String) {
        viewModelScope.launch {
            newsRepository.toggleCommentLike(commentId)
                .onFailure {
                    _statusMessage.value = it.localizedMessage ?: "سجّل الدخول للإعجاب بالتعليق"
                }
        }
    }

    fun moderateCommentStatus(commentId: String, status: String) {
        viewModelScope.launch {
            newsRepository.moderateCommentStatus(commentId, status)
                .onSuccess {
                    val isEn = preferences.value.appLanguage == AppLanguage.EN
                    _statusMessage.value = if (status == "approved") {
                        if (isEn) "Comment approved" else "تم اعتماد التعليق ونشره"
                    } else {
                        if (isEn) "Comment hidden" else "تم إخفاء التعليق"
                    }
                }
                .onFailure {
                    _statusMessage.value = it.localizedMessage ?: "تعذر تحديث حالة التعليق"
                }
        }
    }

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferencesStore.setAppLanguage(language)
            _statusMessage.value = if (language == AppLanguage.EN) {
                "Switched to English (LTR) — updating news feed..."
            } else {
                "تم التحويل إلى العربية (RTL) — جاري تحديث الأخبار..."
            }
            performOnlineRefresh(showSpinner = true, notifyOnDone = false, languageOverride = language)
            refreshLiveVideos(languageOverride = language)
        }
    }

    fun sendTestRichNotification() {
        viewModelScope.launch {
            val lang = preferences.value.appLanguage
            val app = getApplication<Application>()
            if (!NewsNotificationHelper.hasNotificationPermission(app)) {
                _statusMessage.value = if (lang == AppLanguage.EN) {
                    "Please grant notification permission first."
                } else {
                    "يرجى السماح بإذن الإشعارات أولاً."
                }
                return@launch
            }
            val article = publishedNews.value.firstOrNull { it.imageUrl.startsWith("http") }
                ?: publishedNews.value.firstOrNull()
                ?: newsRepository.getLatestPublishedArticleOnce(lang)
                ?: NewsArticle(
                    id = "breaking_live_preview",
                    title = if (lang == AppLanguage.EN) {
                        "NEGM NEWS Live Desk: 24/7 Breaking Coverage Active"
                    } else {
                        "تغطية عاجلة من غرفة أخبار نجم نيوز: البث الإخباري يعمل على مدار الساعة"
                    },
                    summary = if (lang == AppLanguage.EN) {
                        "Live headlines, breaking ticker, and instant photo alerts every 15 minutes."
                    } else {
                        "تصلك أخبار الساعة العاجلة بالصور الكاملة والتنبيهات الفورية كل 15 دقيقة."
                    },
                    categoryId = "breaking",
                    categoryName = if (lang == AppLanguage.EN) "Breaking News" else "الأخبار العاجلة",
                    sourceName = "NEGM NEWS",
                    breaking = true,
                    languageCode = lang.code
                )
            val alertArticle = article.copy(breaking = true)
            triggerFloatingBubbleForArticle(alertArticle)
            val prefs = preferences.value
            val shown = NewsNotificationHelper.showLatestNewsNotification(
                context = app,
                article = alertArticle,
                language = lang,
                forceBreakingLabel = true,
                soundEnabled = prefs.notificationSoundEnabled,
                vibrationEnabled = prefs.notificationVibrationEnabled
            )
            _statusMessage.value = if (shown) {
                if (lang == AppLanguage.EN) "Breaking notification & floating bubble active" else "تم إرسال الإشعار وتنشيط دائرة الخبر العائمة"
            } else {
                if (lang == AppLanguage.EN) "Floating news bubble updated (system alerts blocked)" else "تم تنشيط دائرة الخبر العائمة"
            }
        }
    }

    // --- PREFERENCES ---
    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setDarkTheme(enabled) }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch { preferencesStore.setThemeMode(mode) }
    }

    fun setAmoledBlack(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setAmoledBlack(enabled) }
    }

    fun markNotificationsRead(latestTimestampMs: Long = System.currentTimeMillis()) {
        viewModelScope.launch {
            preferencesStore.setLastReadNotificationsMs(latestTimestampMs)
        }
    }

    fun setFontScale(option: FontScaleOption) {
        viewModelScope.launch { preferencesStore.setFontScale(option) }
    }

    fun stepFontScale(delta: Int) {
        val entries = FontScaleOption.entries
        val currentIdx = entries.indexOf(preferences.value.fontScale).coerceAtLeast(0)
        val nextIdx = (currentIdx + delta).coerceIn(0, entries.lastIndex)
        if (nextIdx == currentIdx) return
        val nextOption = entries[nextIdx]
        viewModelScope.launch {
            preferencesStore.setFontScale(nextOption)
            val isEn = preferences.value.appLanguage == AppLanguage.EN
            val label = if (isEn) nextOption.labelEn else nextOption.label
            _statusMessage.value = if (isEn) "Article text size: $label" else "حجم خط المقالات: $label"
        }
    }

    fun setFontStyle(option: ArabicFontOption) {
        viewModelScope.launch { preferencesStore.setFontStyle(option) }
    }

    fun setLineSpacing(option: LineSpacingOption) {
        viewModelScope.launch { preferencesStore.setLineSpacing(option) }
    }

    fun setImageQuality(mode: ImageQualityMode) {
        viewModelScope.launch {
            preferencesStore.setImageQuality(mode)
            _statusMessage.value = "تم ضبط جودة الصور على: ${mode.label}"
        }
    }

    fun setShowSummariesInFeed(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setShowSummariesInFeed(enabled) }
    }

    fun setAutoSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setAutoSyncEnabled(enabled)
            if (enabled) {
                NewsSyncScheduler.schedulePeriodicSync(getApplication())
            } else {
                NewsSyncScheduler.cancelPeriodicSync(getApplication())
            }
        }
    }

    fun computeImageCacheSizeBytes(): Long {
        val app = getApplication<Application>()
        val imgDir = File(app.cacheDir, "negm_image_cache")
        val sharedDir = File(app.cacheDir, "shared")
        return dirSize(imgDir) + dirSize(sharedDir)
    }

    private fun dirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun clearImageCache(onCleared: () -> Unit = {}) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val app = getApplication<Application>()
                runCatching {
                    app.imageLoader.memoryCache?.clear()
                    app.imageLoader.diskCache?.clear()
                }
                runCatching { File(app.cacheDir, "shared").deleteRecursively() }
            }
            _statusMessage.value = "تم مسح ذاكرة الصور المؤقتة بنجاح"
            onCleared()
        }
    }

    fun toggleFavoriteCategory(categoryId: String) {
        viewModelScope.launch { preferencesStore.toggleFavoriteCategory(categoryId) }
    }

    fun toggleHiddenCategory(categoryId: String) {
        viewModelScope.launch { preferencesStore.toggleHiddenCategory(categoryId) }
    }

    fun setCategoryOrder(orderedIds: List<String>) {
        viewModelScope.launch { preferencesStore.setCategoryOrder(orderedIds) }
    }

    fun setDataSaverEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setDataSaverEnabled(enabled) }
    }

    fun toggleFollowedTopic(topic: String) {
        viewModelScope.launch {
            preferencesStore.toggleFollowedTopic(topic)
            val nowFollowed = topic.trim() in preferences.value.followedTopics
            _statusMessage.value = if (nowFollowed) {
                "تمت إلغاء متابعة: $topic"
            } else {
                "تتم الآن متابعة: $topic"
            }
        }
    }

    fun toggleFollowedJournalist(name: String) {
        viewModelScope.launch {
            preferencesStore.toggleFollowedJournalist(name)
            val nowFollowed = name.trim() in preferences.value.followedJournalists
            _statusMessage.value = if (nowFollowed) {
                "تم إلغاء متابعة: $name"
            } else {
                "تتم الآن متابعة: $name"
            }
        }
    }

    fun syncBookmarksNow() {
        viewModelScope.launch {
            val user = _session.value
            if (user == null) {
                _statusMessage.value = "سجّل الدخول أولاً لمزامنة المحفوظات عبر أجهزتك"
                return@launch
            }
            refreshNewsFeed(notifyOnDone = false)
            _statusMessage.value = "تمت مزامنة المحفوظات مع حسابك (${bookmarks.value.size} خبر)"
        }
    }

    fun setPrintingEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setPrintingEnabled(enabled) }
    }

    fun setCompactFeedMode(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setCompactFeedMode(enabled) }
    }

    fun setShowReadingTime(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setShowReadingTime(enabled) }
    }

    fun setKeepScreenOnReading(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setKeepScreenOnReading(enabled) }
    }

    fun setAutoPlayCommercialBanner(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setAutoPlayCommercialBanner(enabled) }
    }

    fun setConfirmExternalLinks(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setConfirmExternalLinks(enabled) }
    }

    fun setDefaultSpeechRate(rate: Float) {
        viewModelScope.launch { preferencesStore.setDefaultSpeechRate(rate) }
    }

    fun setWidgetShowClock(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setWidgetShowClock(enabled)
            NegmLiveNewsWidgetProvider.updateAllWidgets(getApplication())
        }
    }

    fun setQuietHoursEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setQuietHoursEnabled(enabled) }
    }

    fun setQuietHoursStartHour(hour: Int) {
        viewModelScope.launch { preferencesStore.setQuietHoursStartHour(hour) }
    }

    fun setQuietHoursEndHour(hour: Int) {
        viewModelScope.launch { preferencesStore.setQuietHoursEndHour(hour) }
    }

    fun setBreakingDigestEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setBreakingDigestEnabled(enabled) }
    }

    fun setNeonEffectsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setNeonEffectsEnabled(enabled) }
    }

    fun setAutoRefreshOnOpen(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setAutoRefreshOnOpen(enabled) }
    }

    fun resetUserPreferences() {
        viewModelScope.launch {
            preferencesStore.resetToDefaults()
            NegmLiveNewsWidgetProvider.updateAllWidgets(getApplication())
            val isEn = preferences.value.appLanguage == AppLanguage.EN
            _statusMessage.value = if (isEn) "Settings restored to defaults" else "تمت استعادة الإعدادات الافتراضية"
        }
    }

    fun addInvoice(
        clientName: String,
        category: String,
        amount: Double,
        currency: String,
        notes: String
    ) {
        viewModelScope.launch {
            val created = invoiceStore.addInvoice(
                clientName = clientName,
                category = category,
                amount = amount,
                currency = currency,
                notes = notes
            )
            val synced = if (_session.value?.isPrimaryOwner == true) {
                newsRepository.saveOwnerInvoiceToCloud(created).isSuccess
            } else false
            val isEn = preferences.value.appLanguage == AppLanguage.EN
            _statusMessage.value = if (isEn) {
                if (synced) "Invoice ${created.invoiceNumber} synced to cloud" else "Invoice ${created.invoiceNumber} saved locally"
            } else {
                if (synced) "تم تسجيل الفاتورة ${created.invoiceNumber} ومزامنتها سحابياً" else "تم تسجيل الفاتورة ${created.invoiceNumber} بنجاح"
            }
        }
    }

    fun toggleInvoicePaid(invoiceId: String) {
        viewModelScope.launch {
            val existing = invoices.value.firstOrNull { it.id == invoiceId }
            invoiceStore.togglePaid(invoiceId)
            if (_session.value?.isPrimaryOwner == true && existing != null) {
                newsRepository.updateOwnerInvoicePaidInCloud(invoiceId, !existing.isPaid)
            }
        }
    }

    fun deleteInvoice(invoiceId: String) {
        viewModelScope.launch {
            invoiceStore.deleteInvoice(invoiceId)
            if (_session.value?.isPrimaryOwner == true) {
                newsRepository.deleteOwnerInvoiceFromCloud(invoiceId)
            }
            val isEn = preferences.value.appLanguage == AppLanguage.EN
            _statusMessage.value = if (isEn) "Invoice removed" else "تم حذف الفاتورة"
        }
    }

    fun submitSponsorRequest(
        companyName: String,
        contactInfo: String,
        packageType: String,
        budget: String,
        message: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val isEn = preferences.value.appLanguage == AppLanguage.EN
            newsRepository.submitSponsorRequest(
                companyName = companyName,
                contactInfo = contactInfo,
                packageType = packageType,
                budget = budget,
                message = message
            ).onSuccess {
                _statusMessage.value = if (isEn) {
                    "Sponsorship request sent — Owner will contact you shortly"
                } else {
                    "تم إرسال طلب الرعاية بنجاح — سيتواصل معك المالك قريباً"
                }
                onSuccess()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: if (isEn) "Sign in required to submit request" else "يرجى تسجيل الدخول لإرسال طلب الرعاية"
            }
        }
    }

    fun updateSponsorRequestStatus(requestId: String, status: String) {
        viewModelScope.launch {
            val isEn = preferences.value.appLanguage == AppLanguage.EN
            newsRepository.updateSponsorRequestStatus(requestId, status)
                .onSuccess {
                    _statusMessage.value = if (isEn) "Sponsor request updated" else "تم تحديث حالة طلب الرعاية"
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "تعذر تحديث الطلب"
                }
        }
    }

    fun updateCommercialBannerVideoUrl(videoUrl: String) {
        if (!_session.value.canPublishAsOwner()) {
            _statusMessage.value = "تحديث فيديو البنر للمالك فقط"
            return
        }
        viewModelScope.launch {
            val isEn = preferences.value.appLanguage == AppLanguage.EN
            newsRepository.updateCommercialBannerVideoUrl(videoUrl, publicSettings.value)
                .onSuccess {
                    _statusMessage.value = if (isEn) "Commercial banner video URL updated" else "تم تحديث رابط فيديو البنر الإعلاني بنجاح"
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "تعذر تحديث رابط البنر"
                }
        }
    }

    fun exportInvoicesCsv(context: Context) {
        val current = invoices.value
        val isEn = preferences.value.appLanguage == AppLanguage.EN
        if (current.isEmpty()) {
            _statusMessage.value = if (isEn) "No invoices recorded yet" else "لا توجد فواتير مسجلة للتصدير"
            return
        }
        InvoiceStore.exportInvoicesCsv(context, current, launchChooser = true)
            .onFailure {
                _statusMessage.value = it.localizedMessage ?: (if (isEn) "CSV export failed" else "تعذر تصدير سجل الفواتير")
            }
    }

    fun splitVideoInto15SecClips(
        context: Context,
        sourceUri: Uri,
        brandedOverlay: Boolean = false,
        breakingHeadline: String = ""
    ) {
        if (_isSplittingVideo.value) return
        viewModelScope.launch {
            val isEn = preferences.value.appLanguage == AppLanguage.EN
            _isSplittingVideo.value = true
            _videoSplitProgress.value = 1 to 1
            _splitVideoClips.value = emptyList()
            val result = VideoSplitterHelper.splitVideoTo15SecClips(
                context = context,
                sourceUri = sourceUri,
                brandedOverlay = brandedOverlay,
                breakingHeadline = breakingHeadline,
                onProgress = { cur, total -> _videoSplitProgress.value = cur to total }
            )
            _isSplittingVideo.value = false
            _videoSplitProgress.value = null
            result.onSuccess { clips ->
                _splitVideoClips.value = clips
                _statusMessage.value = if (isEn) {
                    val coverMsg = if (brandedOverlay) " with branded covers" else ""
                    "Split complete: ${clips.size} clips (max 15s each)$coverMsg"
                } else {
                    val coverMsg = if (brandedOverlay) " مع أغلفة شعار نجم نيوز" else ""
                    "تم تقسيم الفيديو بنجاح إلى ${clips.size} مقاطع (حتى 15 ثانية لكل مقطع)$coverMsg"
                }
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage
                    ?: if (isEn) "Could not split selected video" else "تعذر تقسيم الفيديو المختار"
            }
        }
    }

    fun clearSplitClips() {
        _splitVideoClips.value = emptyList()
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setNotificationsEnabled(enabled)
            userRepository.updateTopicSubscription("breaking_news", enabled)
            syncNotificationPreferencesToCloud()
            if (enabled) {
                val prefs = preferencesStore.preferences.first()
                val lang = prefs.appLanguage
                val app = getApplication<Application>()
                NewsNotificationHelper.ensureLatestChannel(app)
                NewsSyncScheduler.schedulePeriodicSync(app)
                if (NewsNotificationHelper.hasNotificationPermission(app)) {
                    val candidate = publishedNews.value.firstOrNull { prefs.matchesNotificationFilter(it) }
                        ?: publishedNews.value.firstOrNull()
                        ?: newsRepository.getRecentPublishedArticlesOnce(lang, limit = 10)
                            .firstOrNull { prefs.matchesNotificationFilter(it) }
                        ?: newsRepository.getLatestPublishedArticleOnce(lang)
                        ?: NewsArticle(
                            id = "breaking_live_welcome",
                            title = if (lang == AppLanguage.EN) {
                                "NEGM NEWS Alerts Active: Breaking & Live Coverage"
                            } else {
                                "تم تفعيل تنبيهات نجم نيوز: تصلك الأخبار العاجلة أولاً بأول"
                            },
                            summary = if (lang == AppLanguage.EN) {
                                "Instant breaking news alerts and 15-minute picture briefings are active."
                            } else {
                                "تصلك إشعارات الأخبار العاجلة والموثقة بالصور فور صدورها."
                            },
                            categoryId = "breaking",
                            categoryName = if (lang == AppLanguage.EN) "Breaking News" else "الأخبار العاجلة",
                            sourceName = "NEGM NEWS",
                            breaking = true,
                            languageCode = lang.code
                        )
                    triggerFloatingBubbleForArticle(candidate)
                    if (NewsNotificationHelper.showLatestNewsNotification(
                            context = app,
                            article = candidate,
                            language = lang,
                            soundEnabled = prefs.notificationSoundEnabled,
                            vibrationEnabled = prefs.notificationVibrationEnabled
                        )
                    ) {
                        preferencesStore.setLastNotifiedArticleId(candidate.id)
                    }
                }
            }
        }
    }

    fun toggleNotificationCategory(categoryId: String) {
        viewModelScope.launch {
            preferencesStore.toggleNotificationCategory(categoryId)
            syncNotificationPreferencesToCloud()
        }
    }

    fun clearNotificationCategoryFilters() {
        viewModelScope.launch {
            preferencesStore.setNotificationCategories(emptySet())
            syncNotificationPreferencesToCloud()
        }
    }

    fun setNotificationBreakingOnly(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setNotificationBreakingOnly(enabled)
            syncNotificationPreferencesToCloud()
        }
    }

    fun setNotificationSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setNotificationSoundEnabled(enabled)
            syncNotificationPreferencesToCloud()
        }
    }

    fun setNotificationVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setNotificationVibrationEnabled(enabled)
            syncNotificationPreferencesToCloud()
        }
    }

    private suspend fun syncNotificationPreferencesToCloud() {
        val prefs = preferencesStore.preferences.first()
        userRepository.saveNotificationPreferences(
            notificationCategories = prefs.notificationCategories,
            breakingOnly = prefs.notificationBreakingOnly,
            soundEnabled = prefs.notificationSoundEnabled,
            vibrationEnabled = prefs.notificationVibrationEnabled,
            notificationsEnabled = prefs.notificationsEnabled
        )
    }

    fun markNotificationPermissionPrompted() {
        viewModelScope.launch {
            preferencesStore.setNotificationPermissionPrompted(true)
        }
    }

    fun toggleTopicSubscription(topic: String) {
        viewModelScope.launch {
            val currentlyOn = preferences.value.subscribedTopics.contains(topic)
            preferencesStore.toggleTopicSubscription(topic)
            userRepository.updateTopicSubscription(topic, !currentlyOn)
        }
    }

    fun resyncFcmTopics(silent: Boolean = false) {
        viewModelScope.launch {
            val prefs = preferencesStore.preferences.first()
            val fcm = FirebaseSafe.getMessaging(getApplication())
            if (fcm == null) {
                if (!silent) {
                    _statusMessage.value = if (prefs.appLanguage == AppLanguage.EN) {
                        "Cloud push service is currently unavailable on this device."
                    } else {
                        "خدمة إشعارات FCM غير متاحة حالياً على هذا الجهاز."
                    }
                }
                return@launch
            }
            val token = runCatching { fcm.token.await() }.getOrNull().orEmpty()
            if (token.isNotBlank()) {
                preferencesStore.setFcmToken(token)
            }
            val masterEnabled = prefs.notificationsEnabled
            listOf("breaking_news", "all_news", "app_updates").forEach { topic ->
                val shouldSub = masterEnabled && (topic in prefs.subscribedTopics || topic == "breaking_news")
                userRepository.updateTopicSubscription(topic, shouldSub)
            }
            if (!silent) {
                _statusMessage.value = if (prefs.appLanguage == AppLanguage.EN) {
                    "FCM breaking push alerts & topics synced!"
                } else {
                    "تم تحديث اشتراكات إشعارات FCM العاجلة ومفتاح الجهاز بنجاح."
                }
            }
        }
    }

    fun setNeonAccentTheme(themeKey: String) {
        viewModelScope.launch {
            preferencesStore.setNeonAccentTheme(themeKey)
        }
    }

    fun setNeonGlowLevel(level: Int) {
        viewModelScope.launch {
            preferencesStore.setNeonGlowLevel(level)
        }
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setHapticFeedbackEnabled(enabled)
        }
    }

    // --- OWNER FACEBOOK AUTO-PUBLISHER (2 FULL POSTS / 5 MIN • ALL 5 META PERMISSIONS) ---
    private val _managedFacebookPages = MutableStateFlow<List<ManagedFacebookPage>>(emptyList())
    val managedFacebookPages: StateFlow<List<ManagedFacebookPage>> = _managedFacebookPages.asStateFlow()

    private val _fbBusinessAccounts = MutableStateFlow<List<FacebookBusinessAccount>>(emptyList())
    val fbBusinessAccounts: StateFlow<List<FacebookBusinessAccount>> = _fbBusinessAccounts.asStateFlow()

    private val _fbPageEngagement = MutableStateFlow<FacebookPageEngagement?>(null)
    val fbPageEngagement: StateFlow<FacebookPageEngagement?> = _fbPageEngagement.asStateFlow()

    private val _isFetchingFbPages = MutableStateFlow(false)
    val isFetchingFbPages: StateFlow<Boolean> = _isFetchingFbPages.asStateFlow()

    private val _isLoadingFbInsights = MutableStateFlow(false)
    val isLoadingFbInsights: StateFlow<Boolean> = _isLoadingFbInsights.asStateFlow()

    private val _isSyncingFbMetadata = MutableStateFlow(false)
    val isSyncingFbMetadata: StateFlow<Boolean> = _isSyncingFbMetadata.asStateFlow()

    private val _isCleaningFbPosts = MutableStateFlow(false)
    val isCleaningFbPosts: StateFlow<Boolean> = _isCleaningFbPosts.asStateFlow()

    private val _isPublishingFbVideo = MutableStateFlow(false)
    val isPublishingFbVideo: StateFlow<Boolean> = _isPublishingFbVideo.asStateFlow()

    private val _isSendingOneClickAlert = MutableStateFlow(false)
    val isSendingOneClickAlert: StateFlow<Boolean> = _isSendingOneClickAlert.asStateFlow()

    private var fbForegroundLoopJob: kotlinx.coroutines.Job? = null

    private fun resumeFbAutoPublishIfEnabled() {
        viewModelScope.launch {
            val prefs = preferencesStore.preferences.first()
            if (prefs.fbAutoPublishEnabled) {
                val safeMins = prefs.fbAutoPublishIntervalMinutes.coerceIn(2, 180)
                FacebookAutoPublishScheduler.schedulePeriodic(getApplication(), safeMins)
                ensureFbForegroundLoop(true, safeMins)
            }
        }
    }

    private fun ensureFbForegroundLoop(enabled: Boolean, intervalMinutes: Int) {
        fbForegroundLoopJob?.cancel()
        fbForegroundLoopJob = null
        if (!enabled) return
        val intervalMs = (intervalMinutes.coerceIn(2, 180) * 60_000L)
        fbForegroundLoopJob = viewModelScope.launch {
            var firstCheck = true
            while (true) {
                val latest = preferencesStore.preferences.first()
                if (!latest.fbAutoPublishEnabled) break
                val configured = latest.fbAutoPublishPageId.isNotBlank() && latest.fbAutoPublishPageToken.isNotBlank()
                if (configured) {
                    val elapsed = System.currentTimeMillis() - latest.fbAutoPublishLastRunMs
                    if (latest.fbAutoPublishLastRunMs <= 0L || elapsed >= (intervalMs - 25_000L)) {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            com.example.worker.FacebookGraphPublisher.runBatchNow(getApplication(), isManual = false)
                        }
                    } else if (firstCheck) {
                        val remainingMs = (intervalMs - elapsed).coerceIn(15_000L, intervalMs)
                        kotlinx.coroutines.delay(remainingMs)
                        firstCheck = false
                        continue
                    }
                }
                firstCheck = false
                kotlinx.coroutines.delay(intervalMs)
            }
        }
    }

    fun cycleBreakingTickerSpeed() {
        viewModelScope.launch {
            val current = preferencesStore.preferences.first().breakingTickerSpeed
            val next = when (current) {
                "slow" -> "normal"
                "normal" -> "fast"
                else -> "slow"
            }
            preferencesStore.setBreakingTickerSpeed(next)
            val label = when (next) {
                "slow" -> "بطيء (0.5×)"
                "fast" -> "سريع (2×)"
                else -> "عادي (1×)"
            }
            _statusMessage.value = "تم ضبط سرعة شريط الأخبار العاجلة: $label"
        }
    }

    fun sendOneClickBroadcastAlert() {
        if (!_session.value.canPublishAsOwner()) {
            _statusMessage.value = "إرسال الإشعار الفوري متاح للمالك فقط"
            return
        }
        if (_isSendingOneClickAlert.value) return
        val topArticle = publishedNews.value.firstOrNull { it.breaking }
            ?: publishedNews.value.firstOrNull()
        if (topArticle == null) {
            _statusMessage.value = "لا توجد أخبار منشورة حالياً لإرسال إشعار فوري بها."
            return
        }
        viewModelScope.launch {
            _isSendingOneClickAlert.value = true
            try {
                val title = "🔴 عاجل | ${topArticle.title.take(120)}"
                val body = topArticle.summary.ifBlank { topArticle.title }.take(380)
                newsRepository.sendNotificationBroadcast(
                    title = title,
                    body = body,
                    newsId = topArticle.id,
                    categoryId = topArticle.categoryId,
                    targetTopic = "breaking_news"
                ).onSuccess {
                    _statusMessage.value = "⚡ تم إرسال إشعار عاجل فوري لجميع المشتركين بنجاح!"
                }.onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "تعذر إرسال الإشعار الفوري."
                }
            } finally {
                _isSendingOneClickAlert.value = false
            }
        }
    }

    // --- AUTO-DEDUPLICATION SHIELD CONTROLS ---
    fun setAutoDedupEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setAutoDedupEnabled(enabled)
            _statusMessage.value = if (enabled) {
                "تم تفعيل الدرع التلقائي لمنع تكرار العناوين المماثلة."
            } else {
                "تم إيقاف التصفية التلقائية للتكرار مؤقتاً."
            }
        }
    }

    fun setAutoDedupMode(mode: String) {
        viewModelScope.launch {
            preferencesStore.setAutoDedupMode(mode)
            val label = when (mode) {
                "strict" -> "صارم (يمنع أدنى تشابه)"
                "smart" -> "ذكي (متوازن للأخبار المتقاربة)"
                else -> "متوازن"
            }
            _statusMessage.value = "تم ضبط حساسية منع التكرار: $label"
        }
    }

    fun setCloudAlertIntervalMinutes(minutes: Int) {
        viewModelScope.launch {
            preferencesStore.setCloudAlertIntervalMinutes(minutes)
            _statusMessage.value = "تم ضبط وتيرة تنبيهات الأخبار العاجلة إلى كل $minutes دقيقة."
        }
    }

    // --- 2-MINUTE AUTO CLOUD BROADCAST LOOP (OWNER ONLY) ---
    private var cloudBroadcastLoopJob: kotlinx.coroutines.Job? = null

    private fun resumeCloudBroadcast2MinIfEnabled() {
        viewModelScope.launch {
            val prefs = preferencesStore.preferences.first()
            if (prefs.autoCloudBroadcast2MinEnabled) {
                ensureCloudBroadcastLoop(true)
            }
        }
    }

    fun setAutoCloudBroadcast2MinEnabled(enabled: Boolean) {
        if (!_session.value.canPublishAsOwner()) {
            _statusMessage.value = "بث الإشعارات السحابية التلقائي متاح للمالك فقط"
            return
        }
        viewModelScope.launch {
            preferencesStore.setAutoCloudBroadcast2MinEnabled(enabled)
            ensureCloudBroadcastLoop(enabled)
            _statusMessage.value = if (enabled) {
                "⚡ تم تفعيل البث السحابي الفوري: خبر عاجل فريد كل دقيقتين لجميع المشتركين."
            } else {
                "تم إيقاف البث السحابي التلقائي كل دقيقتين."
            }
        }
    }

    private fun ensureCloudBroadcastLoop(enabled: Boolean) {
        cloudBroadcastLoopJob?.cancel()
        cloudBroadcastLoopJob = null
        if (!enabled) return
        cloudBroadcastLoopJob = viewModelScope.launch {
            while (isActive) {
                val prefs = preferencesStore.preferences.first()
                if (!prefs.autoCloudBroadcast2MinEnabled || !_session.value.canPublishAsOwner()) break
                val elapsed = System.currentTimeMillis() - prefs.autoCloudBroadcastLastRunMs
                if (prefs.autoCloudBroadcastLastRunMs <= 0L || elapsed >= 110_000L) {
                    val sentSet = prefs.autoCloudBroadcastIdsCsv.split("|").filter { it.isNotBlank() }.toSet()
                    val candidate = publishedNews.value
                        .sortedByDescending { if (it.breaking) 2 else if (it.pinned) 1 else 0 }
                        .firstOrNull { it.id !in sentSet }
                    if (candidate != null) {
                        val title = "${if (candidate.breaking) "🔴 عاجل" else "📰 تحديث"} | ${candidate.title.take(120)}"
                        val body = candidate.summary.ifBlank { candidate.title }.take(380)
                        val res = newsRepository.sendNotificationBroadcast(
                            title = title,
                            body = body,
                            newsId = candidate.id,
                            categoryId = candidate.categoryId,
                            targetTopic = "breaking_news"
                        )
                        if (res.isSuccess) {
                            preferencesStore.recordCloudBroadcastSent(candidate.id)
                        }
                    }
                }
                delay(120_000L)
            }
        }
    }

    // --- REGISTERED-USER NEGM_NES MULTI-API KEYS ---
    private val _userNegmApiSiteName = MutableStateFlow("")
    val userNegmApiSiteName: StateFlow<String> = _userNegmApiSiteName.asStateFlow()

    private val _userNegmApiDomain = MutableStateFlow("")
    val userNegmApiDomain: StateFlow<String> = _userNegmApiDomain.asStateFlow()

    private val _userNegmApiKeys = MutableStateFlow<List<com.example.data.model.NegmApiKeyConfig>>(emptyList())
    val userNegmApiKeys: StateFlow<List<com.example.data.model.NegmApiKeyConfig>> = _userNegmApiKeys.asStateFlow()

    private val _isSavingNegmApiKey = MutableStateFlow(false)
    val isSavingNegmApiKey: StateFlow<Boolean> = _isSavingNegmApiKey.asStateFlow()

    fun loadUserNegmApiKey() {
        val s = _session.value ?: return
        viewModelScope.launch {
            val keys = newsRepository.fetchUserNegmApiKeys(s.uid)
            _userNegmApiKeys.value = keys
            keys.firstOrNull()?.let { first ->
                preferencesStore.setUserNegmApiKey(first.apiKey)
                _userNegmApiSiteName.value = first.label
                _userNegmApiDomain.value = first.allowedDomain
            }
        }
    }

    fun generateOrSaveNegmApiKey(siteName: String, allowedDomain: String, regenerate: Boolean) {
        val first = _userNegmApiKeys.value.firstOrNull() ?: com.example.data.model.NegmApiKeyConfig()
        saveNegmApiKeyConfig(
            config = first.copy(
                label = siteName.ifBlank { first.label },
                allowedDomain = allowedDomain
            ),
            regenerate = regenerate
        )
    }

    fun saveNegmApiKeyConfig(
        config: com.example.data.model.NegmApiKeyConfig,
        regenerate: Boolean = false
    ) {
        val s = _session.value
        if (s == null) {
            _statusMessage.value = "سجّل دخولك أولاً لإدارة مفاتيح NEGM_NES المجانية."
            return
        }
        if (_isSavingNegmApiKey.value) return
        viewModelScope.launch {
            _isSavingNegmApiKey.value = true
            try {
                newsRepository.saveNegmApiKeyItem(
                    uid = s.uid,
                    email = s.email,
                    config = config,
                    regenerate = regenerate
                ).onSuccess { saved ->
                    val current = _userNegmApiKeys.value.toMutableList()
                    val idx = current.indexOfFirst { it.id == saved.id }
                    if (idx >= 0) current[idx] = saved else current.add(0, saved)
                    _userNegmApiKeys.value = current
                    preferencesStore.setUserNegmApiKey(saved.apiKey)
                    _userNegmApiSiteName.value = saved.label
                    _userNegmApiDomain.value = saved.allowedDomain
                    _statusMessage.value = if (regenerate) {
                        "✓ تم توليد مفتاح NEGM_NES جديد لـ «${saved.label}»!"
                    } else if (idx >= 0) {
                        "✓ تم تحديث إعدادات مفتاح «${saved.label}»!"
                    } else {
                        "✓ تم إنشاء مفتاح NEGM_NES جديد باسم «${saved.label}»!"
                    }
                }.onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "تعذر حفظ مفتاح NEGM_NES."
                }
            } finally {
                _isSavingNegmApiKey.value = false
            }
        }
    }

    fun toggleNegmApiKeyActive(config: com.example.data.model.NegmApiKeyConfig) {
        saveNegmApiKeyConfig(config.copy(active = !config.active), regenerate = false)
    }

    fun deleteNegmApiKeyConfig(keyId: String) {
        val s = _session.value ?: return
        viewModelScope.launch {
            newsRepository.deleteNegmApiKeyItem(s.uid, keyId).onSuccess {
                _userNegmApiKeys.value = _userNegmApiKeys.value.filterNot { it.id == keyId }
                _statusMessage.value = "✓ تم حذف مفتاح NEGM_NES بنجاح."
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "تعذر حذف المفتاح."
            }
        }
    }

    fun setNegmApiOnboardingSeen(seen: Boolean = true) {
        viewModelScope.launch {
            preferencesStore.setNegmApiOnboardingSeen(seen)
        }
    }

    fun setFbAutoPublishEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setFbAutoPublishEnabled(enabled)
            val prefs = preferencesStore.preferences.first()
            if (enabled) {
                FacebookAutoPublishScheduler.schedulePeriodic(getApplication(), prefs.fbAutoPublishIntervalMinutes)
                ensureFbForegroundLoop(true, prefs.fbAutoPublishIntervalMinutes)
                _statusMessage.value = if (prefs.fbAutoPublishPageId.isNotBlank() && prefs.fbAutoPublishPageToken.isNotBlank()) {
                    "تم تفعيل النشر التلقائي: خبرين ببنر نجم نيوز كل ${prefs.fbAutoPublishIntervalMinutes} دقيقة (الإشعارات كل 15 دقيقة)."
                } else {
                    "تم تفعيل الجدولة — يرجى تحديد الصفحة وإدخال Page Access Token لبدء النشر الفعلي."
                }
            } else {
                ensureFbForegroundLoop(false, prefs.fbAutoPublishIntervalMinutes)
                FacebookAutoPublishScheduler.cancel(getApplication())
                _statusMessage.value = "تم إيقاف النشر التلقائي على فيسبوك."
            }
        }
    }

    fun saveFbAutoPublishTarget(pageId: String, pageName: String, pageToken: String) {
        viewModelScope.launch {
            preferencesStore.setFbAutoPublishTarget(pageId, pageName, pageToken)
            val prefs = preferencesStore.preferences.first()
            if (prefs.fbAutoPublishEnabled) {
                FacebookAutoPublishScheduler.schedulePeriodic(getApplication(), prefs.fbAutoPublishIntervalMinutes)
                ensureFbForegroundLoop(true, prefs.fbAutoPublishIntervalMinutes)
            }
            _statusMessage.value = "تم حفظ إعدادات الصفحة (${pageName.ifBlank { pageId }}) محلياً بنجاح."
        }
    }

    fun setFbAutoPublishIntervalMinutes(minutes: Int) {
        viewModelScope.launch {
            preferencesStore.setFbAutoPublishIntervalMinutes(minutes)
            val prefs = preferencesStore.preferences.first()
            if (prefs.fbAutoPublishEnabled) {
                FacebookAutoPublishScheduler.schedulePeriodic(getApplication(), minutes)
                ensureFbForegroundLoop(true, minutes)
            }
            _statusMessage.value = "تم ضبط وتيرة النشر على فيسبوك: خبرين ببنر نجم نيوز كل $minutes دقيقة."
        }
    }

    fun fetchManagedFacebookPages(userAccessToken: String) {
        viewModelScope.launch {
            _isFetchingFbPages.value = true
            val result = FacebookGraphPublisher.fetchManagedPages(userAccessToken)
            val bizResult = FacebookGraphPublisher.fetchBusinessAccounts(userAccessToken)
            _isFetchingFbPages.value = false
            bizResult.onSuccess { _fbBusinessAccounts.value = it }
            result.fold(
                onSuccess = { pages ->
                    _managedFacebookPages.value = pages
                    val bizNote = _fbBusinessAccounts.value.size.takeIf { it > 0 }?.let { " و $it حساب أعمال" }.orEmpty()
                    _statusMessage.value = "تم جلب ${pages.size} صفحة$bizNote بنجاح — اختر الصفحة المطلوبة."
                },
                onFailure = { err ->
                    _statusMessage.value = err.message ?: "تعذر جلب الصفحات من Facebook."
                }
            )
        }
    }

    fun selectManagedFacebookPage(page: ManagedFacebookPage) {
        saveFbAutoPublishTarget(page.id, page.name, page.accessToken)
    }

    fun fetchFacebookPageEngagement(pageId: String, pageToken: String) {
        viewModelScope.launch {
            _isLoadingFbInsights.value = true
            val result = FacebookGraphPublisher.fetchPageEngagement(pageId, pageToken)
            _isLoadingFbInsights.value = false
            result.fold(
                onSuccess = { data ->
                    _fbPageEngagement.value = data
                    _statusMessage.value = "تم تحديث إحصائيات الصفحة «${data.pageName}» (${data.followersCount} متابع)."
                },
                onFailure = { err ->
                    _statusMessage.value = err.message ?: "تعذر جلب إحصائيات الصفحة."
                }
            )
        }
    }

    fun syncFacebookPageWebsiteMetadata(pageId: String, pageToken: String) {
        viewModelScope.launch {
            _isSyncingFbMetadata.value = true
            val result = FacebookGraphPublisher.updatePageWebsiteMetadata(pageId, pageToken, DEEP_LINK_HOST)
            _isSyncingFbMetadata.value = false
            result.fold(
                onSuccess = { url ->
                    _statusMessage.value = "تم تحديث رابط الموقع في بيانات الصفحة إلى $url بنجاح."
                },
                onFailure = { err ->
                    _statusMessage.value = err.message ?: "تعذر تحديث رابط الموقع في الصفحة."
                }
            )
        }
    }

    fun publishNextFacebookAutoPostNow() {
        viewModelScope.launch {
            val prefs = preferencesStore.preferences.first()
            if (prefs.fbAutoPublishPageId.isBlank() || prefs.fbAutoPublishPageToken.isBlank()) {
                _statusMessage.value = "يرجى تحديد معرف الصفحة وإدخال Page Access Token أولاً."
                return@launch
            }
            FacebookAutoPublishScheduler.triggerImmediate(getApplication())
            _statusMessage.value = "تم إرسال مهمة نشر خبرين كاملين بصور الأخبار إلى Facebook..."
        }
    }

    fun resetFbAutoPublishQueue() {
        viewModelScope.launch {
            preferencesStore.resetFbAutoPublishQueue()
            _statusMessage.value = "تم تصفير سجل النشر وبصمات العناوين وإعادة الترقيم إلى #001."
        }
    }

    fun cleanupFacebookDuplicatePosts(pageId: String, pageToken: String) {
        viewModelScope.launch {
            _isCleaningFbPosts.value = true
            val result = FacebookGraphPublisher.scanAndCleanupPagePosts(pageId, pageToken, limit = 40)
            _isCleaningFbPosts.value = false
            result.fold(
                onSuccess = { report ->
                    preferencesStore.recordFbAutoPublishStatus(report.summary)
                    _statusMessage.value = report.summary
                },
                onFailure = { err ->
                    val msg = err.message ?: "تعذر تنظيف المنشورات المكررة."
                    preferencesStore.recordFbAutoPublishStatus(msg)
                    _statusMessage.value = msg
                }
            )
        }
    }

    fun publishLatestYouTubeVideoToFacebook() {
        viewModelScope.launch {
            val prefs = preferencesStore.preferences.first()
            if (prefs.fbAutoPublishPageId.isBlank() || prefs.fbAutoPublishPageToken.isBlank()) {
                _statusMessage.value = "يرجى تحديد معرف الصفحة وإدخال Page Access Token أولاً."
                return@launch
            }
            val videos = _liveVideos.value
            if (videos.isEmpty()) {
                _statusMessage.value = "لا توجد فيديوهات يوتيوب محمّلة حالياً — حاول تحديث الصفحة أولاً."
                return@launch
            }
            _isPublishingFbVideo.value = true
            val seenIds = prefs.fbAutoPublishPublishedIdsCsv.split("|").filter { it.isNotBlank() }.toSet()
            val liveFps = FacebookGraphPublisher.fetchLivePageTitleFingerprints(
                prefs.fbAutoPublishPageId,
                prefs.fbAutoPublishPageToken,
                limit = 30
            )
            val video = videos.firstOrNull { v ->
                val fp = FacebookGraphPublisher.normalizeTitleFingerprint(v.title)
                "yt_${v.videoId}" !in seenIds && fp !in liveFps
            } ?: videos.first()
            val watchUrl = video.watchUrl.ifBlank { "https://www.youtube.com/watch?v=${video.videoId}" }
            val result = FacebookGraphPublisher.publishVideoBannerToPage(
                appContext = getApplication(),
                pageId = prefs.fbAutoPublishPageId,
                pageAccessToken = prefs.fbAutoPublishPageToken,
                title = video.title,
                description = video.description,
                channelName = video.channelName,
                thumbUrl = video.thumbnailUrl,
                watchUrl = watchUrl,
                editionNumber = prefs.fbAutoPublishEditionNumber,
                pageName = prefs.fbAutoPublishPageName.ifBlank { "NEGM NEWS" },
                isLive = video.title.contains("مباشر") || video.title.contains("live", ignoreCase = true) || video.description.contains("بث مباشر")
            )
            _isPublishingFbVideo.value = false
            result.fold(
                onSuccess = { receipt ->
                    val fp = FacebookGraphPublisher.normalizeTitleFingerprint(video.title)
                    val msg = "▶️ تم نشر فيديو «${video.title.take(36)}…» بأيقونة تشغيل عالية الدقة (${receipt.postId})"
                    preferencesStore.recordFbAutoPublishSuccess(
                        articleId = "yt_${video.videoId}",
                        editionNumber = prefs.fbAutoPublishEditionNumber,
                        statusMessage = msg,
                        titleFingerprint = fp
                    )
                    _statusMessage.value = msg
                },
                onFailure = { err ->
                    val msg = err.message ?: "تعذر نشر تقرير الفيديو."
                    preferencesStore.recordFbAutoPublishStatus(msg)
                    _statusMessage.value = msg
                }
            )
        }
    }

    fun parseFbTargetGroups(csv: String): List<FacebookTargetGroup> {
        return csv.split("\n")
            .mapNotNull { line ->
                val parts = line.split("::")
                if (parts.size >= 2) {
                    val name = parts[0].trim()
                    val urlOrId = parts[1].trim()
                    if (name.isNotBlank() && urlOrId.isNotBlank()) FacebookTargetGroup(name, urlOrId) else null
                } else null
            }
    }

    fun addFbTargetGroup(name: String, urlOrId: String) {
        val cleanName = name.trim()
        val cleanTarget = urlOrId.trim()
        if (cleanName.isBlank() || cleanTarget.isBlank()) {
            _statusMessage.value = "أدخل اسم المجموعة ومعرّفها أو رابطها أولاً."
            return
        }
        viewModelScope.launch {
            val prefs = preferencesStore.preferences.first()
            val existing = parseFbTargetGroups(prefs.fbTargetGroupsCsv)
                .filterNot { it.urlOrId.equals(cleanTarget, ignoreCase = true) }
            val updated = (listOf(FacebookTargetGroup(cleanName, cleanTarget)) + existing).take(25)
            preferencesStore.saveFbTargetGroupsCsv(updated.joinToString("\n") { "${it.name}::${it.urlOrId}" })
            _statusMessage.value = "✓ تمت إضافة مجموعة «$cleanName» إلى قائمة النشر."
        }
    }

    fun removeFbTargetGroup(urlOrId: String) {
        viewModelScope.launch {
            val prefs = preferencesStore.preferences.first()
            val updated = parseFbTargetGroups(prefs.fbTargetGroupsCsv)
                .filterNot { it.urlOrId.equals(urlOrId.trim(), ignoreCase = true) }
            preferencesStore.saveFbTargetGroupsCsv(updated.joinToString("\n") { "${it.name}::${it.urlOrId}" })
            _statusMessage.value = "تمت إزالة المجموعة من القائمة."
        }
    }

    fun publishNextArticleToFbGroup(context: android.content.Context, group: FacebookTargetGroup) {
        viewModelScope.launch {
            val prefs = preferencesStore.preferences.first()
            val article = newsRepository.getRecentPublishedArticlesOnce(prefs.appLanguage, limit = 25)
                .sortedByDescending { FacebookGraphPublisher.scoreArticleStrength(it) }
                .firstOrNull()
            if (article == null) {
                _statusMessage.value = "لا توجد أخبار جاهزة للنشر في المجموعة حالياً."
                return@launch
            }
            val edition = prefs.fbAutoPublishEditionNumber
            val pageName = prefs.fbAutoPublishPageName.ifBlank { "NEGM NEWS" }
            val fullCaption = FacebookGraphPublisher.buildFormattedPost(article, edition, pageName)
            val result = FacebookGraphPublisher.tryPublishToFacebookGroup(
                appContext = getApplication(),
                group = group,
                pageAccessToken = prefs.fbAutoPublishPageToken,
                article = article,
                editionNumber = edition,
                pageName = pageName
            )
            _statusMessage.value = result.message
            preferencesStore.recordFbAutoPublishStatus(result.message)
            if (!result.postedViaApi) {
                runCatching {
                    val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                    cm?.setPrimaryClip(android.content.ClipData.newPlainText("NEGM NEWS Group Post", fullCaption))
                    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(result.groupUrl)).apply {
                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                }
            }
        }
    }

    fun publishRealMp4FileToFacebook(uri: android.net.Uri, headline: String) {
        viewModelScope.launch {
            val prefs = preferencesStore.preferences.first()
            if (prefs.fbAutoPublishPageId.isBlank() || prefs.fbAutoPublishPageToken.isBlank()) {
                _statusMessage.value = "يرجى حفظ معرف الصفحة ورمز Page Access Token أولاً."
                return@launch
            }
            _isPublishingFbVideo.value = true
            val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    val app = getApplication<android.app.Application>()
                    val cacheDir = java.io.File(app.cacheDir, "negm_video_reports").apply { mkdirs() }
                    val tempMp4 = java.io.File(cacheDir, "negm_upload_${System.currentTimeMillis()}.mp4")
                    app.contentResolver.openInputStream(uri)?.use { input ->
                        tempMp4.outputStream().use { out -> input.copyTo(out) }
                    } ?: error("تعذر قراءة ملف الفيديو المختار.")
                    val safeHeadline = headline.trim().ifBlank { "تقرير فيديو حصري — نجم نيوز" }
                    val description = buildString {
                        appendLine("▶️ $safeHeadline")
                        appendLine()
                        appendLine("📺 تغطية مرئية حصرية من غرفة أخبار ${prefs.fbAutoPublishPageName.ifBlank { "NEGM NEWS" }}")
                        appendLine("🔗 التفاصيل: $DEEP_LINK_HOST")
                        append("#نجم_نيوز #NEGM_NEWS #فيديو #عاجل_الآن #شاهد #تريند #أخبار_اليوم")
                    }
                    val upload = FacebookGraphPublisher.publishRealMp4VideoToPage(
                        pageId = prefs.fbAutoPublishPageId,
                        pageAccessToken = prefs.fbAutoPublishPageToken,
                        videoFile = tempMp4,
                        title = safeHeadline,
                        description = description
                    )
                    upload.getOrThrow()
                }
            }
            _isPublishingFbVideo.value = false
            result.fold(
                onSuccess = { receipt ->
                    val msg = "🎬 تم رفع الفيديو الحقيقي MP4 مباشرة على صفحة فيسبوك (${receipt.postId})!"
                    preferencesStore.recordFbAutoPublishStatus(msg)
                    _statusMessage.value = msg
                },
                onFailure = { err ->
                    val msg = err.message ?: "تعذر رفع ملف الفيديو MP4."
                    preferencesStore.recordFbAutoPublishStatus(msg)
                    _statusMessage.value = msg
                }
            )
        }
    }

    // --- NEGM NEWS AI ASSISTANT ---
    fun openAiAssistant(article: NewsArticle? = null) {
        _aiAttachedArticle.value = article
        if (_aiUiState.value is NegmAiUiState.Error) {
            _aiUiState.value = NegmAiUiState.Idle
        }
        _showAiSheet.value = true
    }

    fun detachAiArticle() {
        _aiAttachedArticle.value = null
    }

    fun closeAiAssistant() {
        _showAiSheet.value = false
    }

    fun setAiAnalysisMode(mode: AiAnalysisMode) {
        _aiAnalysisMode.value = mode
    }

    fun askNegmAi(prompt: String) {
        aiStreamJob?.cancel()
        aiStreamJob = viewModelScope.launch {
            negmAiRepository.streamEditorialAnswer(
                userPrompt = prompt,
                attachedArticle = _aiAttachedArticle.value,
                headlineDigest = publishedNews.value.take(10),
                language = preferences.value.appLanguage,
                analysisMode = _aiAnalysisMode.value
            ) { nextState ->
                _aiUiState.value = nextState
            }
        }
    }

    // --- NOTIFICATION INTERACTIVE ACTIONS (LISTEN / SAVE / SHARE) ---
    fun consumeAutoListenArticleId() {
        _autoListenArticleId.value = null
    }

    fun handleNotificationAction(
        actionType: String?,
        newsId: String?,
        context: android.content.Context,
        onNavigateToArticle: (String) -> Unit
    ) {
        if (actionType.isNullOrBlank() || newsId.isNullOrBlank()) return
        viewModelScope.launch {
            val article = (publishedNews.value + adminAllNews.value).firstOrNull { it.id == newsId }
                ?: newsRepository.getArticleById(newsId)
            when (actionType) {
                NewsNotificationHelper.ACTION_LISTEN -> {
                    _autoListenArticleId.value = newsId
                    onNavigateToArticle(newsId)
                }
                NewsNotificationHelper.ACTION_SAVE -> {
                    if (article != null) {
                        val exists = bookmarks.value.any { it.newsId == article.id }
                        if (!exists) {
                            toggleBookmark(article)
                        } else {
                            _statusMessage.value = if (preferences.value.appLanguage == AppLanguage.EN) {
                                "Story already saved"
                            } else {
                                "الخبر محفوظ بالفعل في قائمتك"
                            }
                        }
                    }
                    onNavigateToArticle(newsId)
                }
                NewsNotificationHelper.ACTION_SHARE -> {
                    if (article != null) {
                        recordArticleShare(article)
                        ShareHelper.shareArticleWithWatermarkedImage(context, article, viewModelScope)
                    }
                }
            }
        }
    }

    // --- USER PROFILE LOGO CUSTOMIZATION & UPGRADE APPROVALS ---
    fun saveUserProfileCustomization(
        displayName: String,
        bio: String,
        customAvatarDataUrl: String?
    ) {
        viewModelScope.launch {
            val isEn = preferences.value.appLanguage == AppLanguage.EN
            userRepository.saveUserProfileCustomization(displayName, bio, customAvatarDataUrl)
                .onSuccess {
                    _statusMessage.value = if (isEn) "Profile and logo saved" else "تم حفظ الملف الشخصي والشعار بنجاح"
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: if (isEn) "Failed to save profile" else "تعذر حفظ الملف الشخصي"
                }
        }
    }

    fun submitUpgradeRequest(
        requestedRole: String,
        reason: String,
        portfolioUrl: String,
        displayNameOverride: String,
        avatarDataUrl: String
    ) {
        viewModelScope.launch {
            val isEn = preferences.value.appLanguage == AppLanguage.EN
            userRepository.submitUpgradeRequest(
                requestedRole = requestedRole,
                reason = reason,
                portfolioUrl = portfolioUrl,
                displayNameOverride = displayNameOverride,
                avatarDataUrl = avatarDataUrl
            ).onSuccess {
                _statusMessage.value = if (isEn) {
                    "Upgrade request submitted for Owner review"
                } else {
                    "تم إرسال طلب الترقية بنجاح وبانتظار موافقة المالك"
                }
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: if (isEn) "Request failed" else "تعذر إرسال طلب الترقية"
            }
        }
    }

    fun reviewUpgradeRequest(
        request: UpgradeRequest,
        approve: Boolean,
        reviewNote: String
    ) {
        viewModelScope.launch {
            val isEn = preferences.value.appLanguage == AppLanguage.EN
            userRepository.reviewUpgradeRequest(request, approve, reviewNote)
                .onSuccess {
                    _statusMessage.value = if (approve) {
                        if (isEn) "Upgrade approved for ${request.displayName}" else "تمت الموافقة على ترقية ${request.displayName}"
                    } else {
                        if (isEn) "Upgrade request rejected" else "تم رفض طلب الترقية"
                    }
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "تعذر تنفيذ المراجعة"
                }
        }
    }

    fun signOut(context: android.content.Context) {
        GoogleAuthManager.signOut(
            context = context,
            scope = viewModelScope,
            onBeforeSignOut = { _session.value = null },
            onSignOutComplete = { _statusMessage.value = "تم تسجيل الخروج بنجاح" }
        )
    }

    fun deleteAccount(context: android.content.Context) {
        viewModelScope.launch {
            val user = FirebaseSafe.getAuth(context)?.currentUser
            if (user == null) {
                _statusMessage.value = "لا يوجد حساب مسجّل حالياً"
                return@launch
            }
            val uid = user.uid
            runCatching {
                FirebaseSafe.getFirestore(context)?.collection("users")?.document(uid)?.delete()
            }
            user.delete().addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    _session.value = null
                    _statusMessage.value = "تم حذف حسابك بنجاح"
                } else {
                    val msg = task.exception?.localizedMessage.orEmpty()
                    _statusMessage.value = if (msg.contains("recent", ignoreCase = true)) {
                        "لحماية حسابك: يرجى تسجيل الخروج والدخول مرة أخرى ثم إعادة طلب حذف الحساب"
                    } else {
                        "تعذر حذف الحساب الآن: ${msg.ifBlank { "تحقق من الاتصال" }}"
                    }
                }
            }
        }
    }

    fun submitContactMessage(
        senderName: String,
        senderEmail: String,
        subject: String,
        message: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val res = userRepository.submitContactMessage(senderName, senderEmail, subject, message)
            res.onSuccess {
                _statusMessage.value = "تم إرسال رسالتك إلى إدارة نجم نيوز بنجاح"
                onSuccess()
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "تعذر إرسال الرسالة"
            }
        }
    }

    // --- ADMIN ACTIONS ---
    suspend fun processImageWithWatermark(uri: Uri): Result<ProcessedWatermarkResult> =
        newsRepository.processLocalImageWithWatermark(uri)

    suspend fun processImageUrlWithWatermark(imageUrl: String): Result<ProcessedWatermarkResult> =
        newsRepository.processImageUrlWithWatermark(imageUrl)

    fun syncWireToFirestore() {
        if (!_session.value.canPublishAsOwner()) {
            _statusMessage.value = "النشر والمزامنة السحابية للمالك فقط"
            return
        }
        if (_isSyncingToCloud.value) return
        viewModelScope.launch {
            _isSyncingToCloud.value = true
            val res = newsRepository.syncWireArticlesToFirestore(adminAllNews.value)
            res.onSuccess { count ->
                val localEng = newsRepository.observeCategoryEngagements().first()
                newsRepository.syncAnalyticsToCloud(
                    articles = adminAllNews.value,
                    categories = categories.value,
                    comments = adminAllComments.value,
                    localEngagements = localEng
                )
                _statusMessage.value = if (count > 0) {
                    "تمت مزامنة ونشر $count خبرًا رسميًا وتحديث التحليلات في Firebase"
                } else {
                    "قاعدة البيانات والتحليلات محدثة بالفعل بآخر أخبار المصادر الرسمية"
                }
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "تعذر المزامنة مع السحابة"
            }
            _isSyncingToCloud.value = false
        }
    }

    fun syncAnalyticsAndVerifyFirebase() {
        if (_isCheckingCloudHealth.value) return
        viewModelScope.launch {
            _isCheckingCloudHealth.value = true
            val health = newsRepository.verifyCloudConnectionHealth()
            if (_session.value.canPublishAsOwner()) {
                val localEng = newsRepository.observeCategoryEngagements().first()
                newsRepository.syncAnalyticsToCloud(
                    articles = adminAllNews.value,
                    categories = categories.value,
                    comments = adminAllComments.value,
                    localEngagements = localEng
                ).onSuccess { summary ->
                    val healthLine = health.getOrDefault("اتصال Firebase نشط ✓")
                    _cloudHealthStatus.value = "$healthLine • إجمالي القراءات: ${summary.totalViews} • التعليقات: ${summary.totalComments}"
                    _statusMessage.value = "تم فحص اتصال Firebase ومزامنة التحليلات والأخبار والتعليقات لحظياً!"
                }.onFailure { err ->
                    _cloudHealthStatus.value = "تعذر تحديث التحليلات: ${err.localizedMessage ?: "خطأ في الصلاحيات"}"
                    _statusMessage.value = _cloudHealthStatus.value
                }
            } else {
                health.onSuccess { msg ->
                    _cloudHealthStatus.value = msg
                    _statusMessage.value = msg
                }.onFailure { err ->
                    _cloudHealthStatus.value = "خطأ اتصال Firebase: ${err.localizedMessage ?: "غير متصل"}"
                    _statusMessage.value = _cloudHealthStatus.value
                }
            }
            _isCheckingCloudHealth.value = false
        }
    }

    fun saveAdminArticle(
        existingId: String?,
        title: String,
        summary: String,
        content: String,
        category: NewsCategory,
        processedCover: ProcessedWatermarkResult?,
        existingImageUrl: String,
        existingOriginalUrl: String,
        existingAdditionalUrls: List<String>,
        processedAdditionalImages: List<ProcessedWatermarkResult>,
        authorName: String,
        sourceName: String,
        sourceUrl: String,
        tagsCsv: String,
        breaking: Boolean,
        pinned: Boolean,
        status: ArticleStatus,
        scheduledEpochMs: Long?,
        preserveExistingPublishDate: Boolean,
        remoteImageUrlDraft: String = "",
        autoWatermarkOnPublish: Boolean = true,
        onComplete: (String?) -> Unit
    ) {
        if (!_session.value.canPublishAsOwner()) {
            _statusMessage.value = "النشر والتعديل متاح للمالك فقط"
            onComplete(null)
            return
        }
        viewModelScope.launch {
            var finalImageUrl = existingImageUrl
            var finalOrigUrl = existingOriginalUrl
            var storageWarning = false

            var effectiveCover = processedCover
            val candidateUrl = remoteImageUrlDraft.trim().ifBlank { existingImageUrl.trim() }
            if (effectiveCover == null &&
                autoWatermarkOnPublish &&
                candidateUrl.startsWith("http") &&
                !candidateUrl.contains("news_images%2Fwatermarked") &&
                !candidateUrl.contains("wm_")
            ) {
                val autoResult = newsRepository.processImageUrlWithWatermark(candidateUrl)
                autoResult.onSuccess {
                    effectiveCover = it
                }.onFailure {
                    if (finalImageUrl.isBlank() && remoteImageUrlDraft.trim().startsWith("http")) {
                        finalImageUrl = remoteImageUrlDraft.trim()
                        finalOrigUrl = remoteImageUrlDraft.trim()
                    }
                }
            }

            effectiveCover?.let { cover ->
                val outcome = newsRepository.uploadProcessedImages(
                    watermarkedFile = cover.watermarkedFile,
                    originalFile = cover.originalFile
                )
                finalImageUrl = outcome.watermarkedUrl
                finalOrigUrl = outcome.originalUrl
                if (!outcome.uploadedToCloud) {
                    storageWarning = true
                }
            }

            val finalExistingAdditional = if (autoWatermarkOnPublish) {
                val watermarkedExisting = mutableListOf<String>()
                for (url in existingAdditionalUrls) {
                    if (url.startsWith("http") && !url.contains("news_images%2Fwatermarked") && !url.contains("wm_")) {
                        val processedExtra = newsRepository.processImageUrlWithWatermark(url).getOrNull()
                        if (processedExtra != null) {
                            val (uploaded, ok) = newsRepository.uploadProcessedGalleryImages(listOf(processedExtra))
                            if (!ok) storageWarning = true
                            watermarkedExisting.addAll(uploaded)
                        } else {
                            watermarkedExisting.add(url)
                        }
                    } else {
                        watermarkedExisting.add(url)
                    }
                }
                watermarkedExisting
            } else {
                existingAdditionalUrls
            }

            val (uploadedExtras, extrasOk) = newsRepository.uploadProcessedGalleryImages(processedAdditionalImages)
            if (processedAdditionalImages.isNotEmpty() && !extrasOk) {
                storageWarning = true
            }
            val finalAdditionalImages = (finalExistingAdditional + uploadedExtras).distinct().take(10)

            val tags = tagsCsv.split(",", "،").map { it.trim() }.filter { it.isNotBlank() }
            val result = newsRepository.saveArticle(
                existingId = existingId,
                title = title,
                summary = summary,
                content = content,
                category = category,
                imageUrl = finalImageUrl,
                originalImageUrl = finalOrigUrl,
                additionalImages = finalAdditionalImages,
                authorName = authorName,
                sourceName = sourceName,
                sourceUrl = sourceUrl,
                tags = tags,
                breaking = breaking,
                pinned = pinned,
                status = status,
                scheduledEpochMs = scheduledEpochMs,
                existingArticles = adminAllNews.value,
                preserveExistingPublishDate = preserveExistingPublishDate
            )
            result.onSuccess { savedId ->
                _statusMessage.value = when {
                    storageWarning -> "تم حفظ الخبر، مع تنبيه: فعّل Firebase Storage وانشر storage.rules لرفع الصور سحابياً لكل الأجهزة"
                    existingId == null -> "تم حفظ ونشر الخبر بنجاح"
                    else -> "تم تحديث الخبر بنجاح"
                }
                onComplete(savedId)
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "تعذر حفظ الخبر"
                onComplete(null)
            }
        }
    }

    fun deleteAdminArticle(newsId: String) {
        viewModelScope.launch {
            newsRepository.deleteArticle(newsId)
                .onSuccess { _statusMessage.value = "تم حذف الخبر" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "فشل حذف الخبر" }
        }
    }

    fun updateAdminArticleStatus(article: NewsArticle, status: ArticleStatus) {
        viewModelScope.launch {
            newsRepository.updateArticleFlags(article, status = status)
                .onSuccess { _statusMessage.value = "تم تغيير الحالة إلى ${status.arabicLabel}" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "فشل تحديث الحالة" }
        }
    }

    fun toggleAdminPinned(article: NewsArticle) {
        viewModelScope.launch {
            newsRepository.updateArticleFlags(article, pinned = !article.pinned)
        }
    }

    fun toggleAdminBreaking(article: NewsArticle) {
        viewModelScope.launch {
            newsRepository.updateArticleFlags(article, breaking = !article.breaking)
        }
    }

    fun saveBreakingItem(existingId: String?, title: String, newsId: String, active: Boolean, priority: Long) {
        viewModelScope.launch {
            newsRepository.saveBreakingNewsItem(existingId, title, newsId, active, priority)
                .onSuccess { _statusMessage.value = "تم تحديث شريط الأخبار العاجلة" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "فشل تحديث الخبر العاجل" }
        }
    }

    fun deleteBreakingItem(id: String) {
        viewModelScope.launch {
            newsRepository.deleteBreakingNewsItem(id)
                .onSuccess { _statusMessage.value = "تم حذف الخبر العاجل" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "فشل الحذف" }
        }
    }

    fun saveCategory(id: String, name: String, order: Long, active: Boolean) {
        viewModelScope.launch {
            newsRepository.saveCategory(id, name, order, active)
                .onSuccess { _statusMessage.value = "تم حفظ القسم بنجاح" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "فشل حفظ القسم" }
        }
    }

    fun deleteCategory(id: String) {
        viewModelScope.launch {
            newsRepository.deleteCategory(id)
                .onSuccess { _statusMessage.value = "تم حذف القسم" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "فشل حذف القسم" }
        }
    }

    fun sendNotificationBroadcast(title: String, body: String, newsId: String, categoryId: String, topic: String) {
        viewModelScope.launch {
            newsRepository.sendNotificationBroadcast(title, body, newsId, categoryId, topic)
                .onSuccess { _statusMessage.value = "تم إرسال الإشعار للمشتركين" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "تعذر إرسال الإشعار" }
        }
    }

    fun updateAppSettings(commentsEnabled: Boolean, breakingTickerEnabled: Boolean, aboutSummary: String) {
        viewModelScope.launch {
            newsRepository.saveAppSettings(commentsEnabled, breakingTickerEnabled, aboutSummary)
                .onSuccess { _statusMessage.value = "تم حفظ إعدادات المنصة" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "فشل حفظ الإعدادات" }
        }
    }

    fun dismissUpdateBanner(versionCode: Int) {
        viewModelScope.launch {
            preferencesStore.setDismissedUpdateVersionCode(versionCode)
        }
    }

    fun publishAppUpdateRelease(
        versionCode: Int,
        versionName: String,
        updateNotes: String,
        downloadUrl: String
    ) {
        if (!_session.value.canPublishAsOwner()) {
            _statusMessage.value = "نشر تحديثات التطبيق متاح للمالك فقط"
            return
        }
        viewModelScope.launch {
            newsRepository.publishAppUpdateRelease(
                versionCode = versionCode,
                versionName = versionName,
                updateNotes = updateNotes,
                downloadUrl = downloadUrl,
                currentSettings = publicSettings.value
            ).onSuccess {
                val safeVersionName = versionName.trim().ifBlank { "$versionCode.0" }
                newsRepository.sendNotificationBroadcast(
                    title = "🚀 تحديث جديد v$safeVersionName لتطبيق نجم نيوز",
                    body = updateNotes.trim().ifBlank {
                        "إصدار جديد متاح الآن — اضغط لتنزيل التحديث والاستمتاع بالتحسينات الجديدة."
                    },
                    newsId = "",
                    categoryId = "breaking",
                    targetTopic = "app_updates"
                )
                NewsNotificationHelper.showAppUpdateNotification(
                    context = getApplication(),
                    versionName = safeVersionName,
                    updateNotes = updateNotes,
                    downloadUrl = downloadUrl,
                    language = preferences.value.appLanguage
                )
                _statusMessage.value = "تم نشر التحديث وإرسال إشعار التنزيل باللوجو للجميع"
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "تعذر نشر التحديث"
            }
        }
    }

    fun updateOwnerLiveBroadcast(active: Boolean, title: String, streamUrl: String) {
        if (!_session.value.canPublishAsOwner()) {
            _statusMessage.value = "إدارة البث المباشر الخاص متاحة للمالك فقط"
            return
        }
        viewModelScope.launch {
            newsRepository.updateOwnerLiveBroadcast(
                active = active,
                title = title,
                streamUrl = streamUrl,
                currentSettings = publicSettings.value
            ).onSuccess {
                if (active) {
                    newsRepository.sendNotificationBroadcast(
                        title = "🔴 بث مباشر الآن • ${title.trim().ifBlank { "نجم نيوز" }}",
                        body = "بدأ الآن بث مباشر خاص من غرفة أخبار نجم نيوز — افتح قسم البث المباشر للمشاهدة.",
                        newsId = "",
                        categoryId = "breaking",
                        targetTopic = "breaking_news"
                    )
                }
                _statusMessage.value = if (active) {
                    "تم تفعيل البث المباشر الخاص في قسم 24/7"
                } else {
                    "تم إيقاف البث المباشر الخاص"
                }
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "تعذر تحديث البث المباشر"
            }
        }
    }

    fun deleteComment(commentId: String) {
        viewModelScope.launch {
            newsRepository.deleteArticleComment(commentId)
                .onSuccess {
                    val isEn = preferences.value.appLanguage == AppLanguage.EN
                    _statusMessage.value = if (isEn) "Comment deleted" else "تم حذف التعليق"
                }
                .onFailure {
                    _statusMessage.value = it.localizedMessage ?: "تعذر حذف التعليق"
                }
        }
    }

    fun deleteContactMessage(id: String) {
        viewModelScope.launch {
            newsRepository.deleteContactMessage(id)
                .onSuccess { _statusMessage.value = "تم حذف الرسالة" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "تعذر حذف الرسالة" }
        }
    }

    // --- OWNER MODERATORS MANAGEMENT ---
    fun addOrUpdateModerator(email: String, displayName: String, role: String) {
        viewModelScope.launch {
            newsRepository.addOrUpdateModerator(email, displayName, role, active = true)
                .onSuccess {
                    _statusMessage.value = "تم تفعيل صلاحيات المشرف ($email) بنجاح"
                }
                .onFailure {
                    _statusMessage.value = it.localizedMessage ?: "تعذر إضافة المشرف"
                }
        }
    }

    fun toggleModeratorActive(emailId: String, active: Boolean) {
        viewModelScope.launch {
            newsRepository.toggleModeratorActive(emailId, active)
                .onSuccess {
                    _statusMessage.value = if (active) "تم تفعيل المشرف" else "تم إيقاف صلاحيات المشرف مؤقتاً"
                }
                .onFailure {
                    _statusMessage.value = it.localizedMessage ?: "تعذر تحديث حالة المشرف"
                }
        }
    }

    fun deleteModerator(emailId: String) {
        viewModelScope.launch {
            newsRepository.deleteModerator(emailId)
                .onSuccess { _statusMessage.value = "تمت إزالة المشرف نهائياً" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "تعذر حذف المشرف" }
        }
    }

    // --- OWNER 1-TAP BREAKING DISPATCH ---
    fun quickPublishBreakingDispatch(
        title: String,
        summary: String,
        sendPushNotification: Boolean
    ) {
        if (!_session.value.canPublishAsOwner()) {
            _statusMessage.value = "نشر الأخبار العاجلة للمالك فقط"
            return
        }
        val cleanTitle = title.trim()
        if (cleanTitle.length < 3) {
            _statusMessage.value = "يرجى كتابة عنوان العاجل أولاً (3 أحرف على الأقل)."
            return
        }
        val cleanBody = summary.trim().ifBlank { cleanTitle }
        viewModelScope.launch {
            val breakingCat = categories.value.firstOrNull { it.id == "breaking" }
                ?: DefaultCategories.canonical.first()
            val result = newsRepository.saveArticle(
                existingId = null,
                title = cleanTitle,
                summary = cleanBody.take(280),
                content = "$cleanBody\n\nتغطية عاجلة ومباشرة عبر غرفة أخبار نجم نيوز.",
                category = breakingCat,
                imageUrl = "",
                originalImageUrl = "",
                additionalImages = emptyList(),
                authorName = VERIFIED_JOURNALIST_NAME,
                sourceName = "نجم نيوز • عاجل",
                sourceUrl = "",
                tags = listOf("عاجل", "نجم نيوز"),
                breaking = true,
                pinned = true,
                status = ArticleStatus.PUBLISHED,
                scheduledEpochMs = null,
                existingArticles = adminAllNews.value,
                preserveExistingPublishDate = false
            )
            result.onSuccess { savedId ->
                val alertArticle = NewsArticle(
                    id = savedId,
                    title = cleanTitle,
                    summary = cleanBody,
                    content = cleanBody,
                    categoryId = "breaking",
                    categoryName = breakingCat.name,
                    sourceName = "NEGM NEWS",
                    breaking = true,
                    pinned = true,
                    localPublishedEpochMs = System.currentTimeMillis(),
                    languageCode = preferences.value.appLanguage.code
                )
                triggerFloatingBubbleForArticle(alertArticle)
                if (sendPushNotification) {
                    newsRepository.sendNotificationBroadcast(
                        title = "🔴 عاجل | $cleanTitle",
                        body = cleanBody,
                        newsId = savedId,
                        categoryId = "breaking",
                        targetTopic = "breaking_news"
                    )
                    val app = getApplication<Application>()
                    val prefs = preferences.value
                    if (NewsNotificationHelper.hasNotificationPermission(app)) {
                        if (NewsNotificationHelper.showLatestNewsNotification(
                                context = app,
                                article = alertArticle,
                                language = prefs.appLanguage,
                                forceBreakingLabel = true,
                                soundEnabled = prefs.notificationSoundEnabled,
                                vibrationEnabled = prefs.notificationVibrationEnabled
                            )
                        ) {
                            preferencesStore.setLastNotifiedArticleId(savedId)
                        }
                    }
                }
                _statusMessage.value = "تم نشر الخبر العاجل وتفعيله في الشريط فوراً"
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "تعذر نشر العاجل"
            }
        }
    }

    fun exportPublishedArticlesCsv(context: android.content.Context) {
        if (!_session.value.canPublishAsOwner()) {
            _statusMessage.value = "تصدير ملفات البيانات متاح للمالك فقط"
            return
        }
        val lang = preferences.value.appLanguage
        val merged = (adminAllNews.value + publishedNews.value)
            .distinctBy { it.id }
            .filter { it.status.equals(ArticleStatus.PUBLISHED.wireValue, ignoreCase = true) || it.status.isBlank() }
        ShareHelper.exportPublishedArticlesToCsv(context, merged, launchChooser = true)
            .onSuccess {
                _statusMessage.value = if (lang == AppLanguage.EN) {
                    "Exported ${merged.size} published articles to CSV"
                } else {
                    "تم تجهيز ملف CSV يتضمن ${merged.size} خبرًا منشوراً"
                }
            }
            .onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "تعذر تصدير ملف CSV"
            }
    }

    // --- OWNER BROADCAST POSTER, REAL MP4 REELS & DUAL FACEBOOK / TIKTOK STUDIO ---
    fun openFacebookPostStudio(
        article: NewsArticle,
        initialAspect: PosterAspectMode = PosterAspectMode.FACEBOOK_SQUARE,
        initialPlatform: PublishPlatform = PublishPlatform.FACEBOOK,
        initialMediaMode: StudioMediaMode = StudioMediaMode.HD_POSTER
    ) {
        if (!_session.value.canPublishAsOwner()) {
            _statusMessage.value = "النشر عبر استوديو البث متاح للمالك فقط"
            return
        }
        val lang = preferences.value.appLanguage
        val initialCaption = if (initialPlatform == PublishPlatform.TIKTOK) {
            ShareHelper.buildTikTokPostCaption(article, article.title, lang)
        } else {
            ShareHelper.buildFacebookPostCaption(article, article.title, lang)
        }
        val defaultStyle = if (article.breaking) PosterStylePreset.BREAKING_CRIMSON else PosterStylePreset.BROADCAST_CLASSIC
        _facebookPostStudio.value = FacebookPostStudioState(
            article = article,
            headlineDraft = article.title,
            captionDraft = initialCaption,
            posterFile = null,
            posterUri = null,
            videoFile = null,
            videoUri = null,
            mediaMode = initialMediaMode,
            aspectMode = initialAspect,
            stylePreset = defaultStyle,
            targetPlatform = initialPlatform,
            isGenerating = true,
            isEncodingVideo = initialMediaMode == StudioMediaMode.REAL_MP4_VIDEO,
            error = null
        )
        renderPosterInternal(article, article.title, initialAspect, defaultStyle, initialPlatform)
        if (initialMediaMode == StudioMediaMode.REAL_MP4_VIDEO) {
            encodeVideoInternal(article, article.title, initialAspect, defaultStyle, initialPlatform)
        }

        if (article.sourceUrl.isNotBlank() && (article.content.length < 400 || article.summary == article.title)) {
            viewModelScope.launch {
                val enriched = newsRepository.enrichArticleFullContentIfNeeded(article, lang)
                val current = _facebookPostStudio.value
                if (current.article?.id == article.id && enriched.content.length > article.content.length + 25) {
                    val activePlatform = current.targetPlatform
                    val activeHeadline = current.headlineDraft.ifBlank { enriched.title }
                    val updatedCaption = if (current.captionDraft == initialCaption) {
                        if (activePlatform == PublishPlatform.TIKTOK) {
                            ShareHelper.buildTikTokPostCaption(enriched, activeHeadline, lang)
                        } else {
                            ShareHelper.buildFacebookPostCaption(enriched, activeHeadline, lang)
                        }
                    } else {
                        current.captionDraft
                    }
                    _facebookPostStudio.value = current.copy(
                        article = enriched,
                        captionDraft = updatedCaption
                    )
                }
            }
        }
    }

    fun openVideoReelStudio(video: NewsVideoItem) {
        openFacebookPostStudio(
            article = video.toArticleStub(),
            initialAspect = PosterAspectMode.REELS_VERTICAL,
            initialPlatform = PublishPlatform.FACEBOOK,
            initialMediaMode = StudioMediaMode.REAL_MP4_VIDEO
        )
    }

    fun setStudioMediaMode(mode: StudioMediaMode) {
        val current = _facebookPostStudio.value
        val article = current.article ?: return
        _facebookPostStudio.value = current.copy(
            mediaMode = mode,
            error = null
        )
        if (mode == StudioMediaMode.REAL_MP4_VIDEO && current.videoUri == null && !current.isEncodingVideo) {
            encodeVideoInternal(
                article = article,
                headline = current.headlineDraft.ifBlank { article.title },
                aspectMode = current.aspectMode,
                stylePreset = current.stylePreset,
                platform = current.targetPlatform
            )
        }
    }

    fun regenerateFacebookPoster(newHeadline: String) {
        val current = _facebookPostStudio.value
        val article = current.article ?: return
        val lang = preferences.value.appLanguage
        val updatedCaption = if (current.targetPlatform == PublishPlatform.TIKTOK) {
            ShareHelper.buildTikTokPostCaption(article, newHeadline, lang)
        } else {
            ShareHelper.buildFacebookPostCaption(article, newHeadline, lang)
        }
        _facebookPostStudio.value = current.copy(
            headlineDraft = newHeadline,
            captionDraft = updatedCaption,
            videoFile = null,
            videoUri = null,
            isGenerating = true,
            isEncodingVideo = current.mediaMode == StudioMediaMode.REAL_MP4_VIDEO,
            error = null
        )
        renderPosterInternal(
            article = article,
            headline = newHeadline,
            aspectMode = current.aspectMode,
            stylePreset = current.stylePreset,
            platform = current.targetPlatform
        )
        if (current.mediaMode == StudioMediaMode.REAL_MP4_VIDEO) {
            encodeVideoInternal(
                article = article,
                headline = newHeadline,
                aspectMode = current.aspectMode,
                stylePreset = current.stylePreset,
                platform = current.targetPlatform
            )
        }
    }

    fun updatePosterStudioOptions(
        aspectMode: PosterAspectMode? = null,
        stylePreset: PosterStylePreset? = null,
        targetPlatform: PublishPlatform? = null
    ) {
        val current = _facebookPostStudio.value
        val article = current.article ?: return
        val nextAspect = aspectMode ?: current.aspectMode
        val nextStyle = stylePreset ?: current.stylePreset
        val nextPlatform = targetPlatform ?: current.targetPlatform
        val lang = preferences.value.appLanguage
        val updatedCaption = if (nextPlatform != current.targetPlatform) {
            if (nextPlatform == PublishPlatform.TIKTOK) {
                ShareHelper.buildTikTokPostCaption(article, current.headlineDraft, lang)
            } else {
                ShareHelper.buildFacebookPostCaption(article, current.headlineDraft, lang)
            }
        } else {
            current.captionDraft
        }
        val invalidateVideo = aspectMode != null || stylePreset != null
        _facebookPostStudio.value = current.copy(
            aspectMode = nextAspect,
            stylePreset = nextStyle,
            targetPlatform = nextPlatform,
            captionDraft = updatedCaption,
            videoFile = if (invalidateVideo) null else current.videoFile,
            videoUri = if (invalidateVideo) null else current.videoUri,
            isGenerating = true,
            isEncodingVideo = current.mediaMode == StudioMediaMode.REAL_MP4_VIDEO && (invalidateVideo || current.videoUri == null),
            error = null
        )
        renderPosterInternal(
            article = article,
            headline = current.headlineDraft.ifBlank { article.title },
            aspectMode = nextAspect,
            stylePreset = nextStyle,
            platform = nextPlatform
        )
        if (current.mediaMode == StudioMediaMode.REAL_MP4_VIDEO && (invalidateVideo || current.videoUri == null)) {
            encodeVideoInternal(
                article = article,
                headline = current.headlineDraft.ifBlank { article.title },
                aspectMode = nextAspect,
                stylePreset = nextStyle,
                platform = nextPlatform
            )
        }
    }

    private fun renderPosterInternal(
        article: NewsArticle,
        headline: String,
        aspectMode: PosterAspectMode,
        stylePreset: PosterStylePreset,
        platform: PublishPlatform
    ) {
        val lang = preferences.value.appLanguage
        viewModelScope.launch {
            val res = ImageWatermarkProcessor.generateBrandedFacebookPoster(
                context = getApplication(),
                article = article,
                headlineOverride = headline,
                language = lang,
                aspectMode = aspectMode,
                stylePreset = stylePreset,
                targetPlatform = platform
            )
            res.onSuccess { poster ->
                _facebookPostStudio.value = _facebookPostStudio.value.copy(
                    posterFile = poster.file,
                    posterUri = poster.uri,
                    isGenerating = false,
                    error = null
                )
            }.onFailure { err ->
                _facebookPostStudio.value = _facebookPostStudio.value.copy(
                    isGenerating = false,
                    error = err.localizedMessage ?: "تعذر تصميم بوستر الخبر"
                )
            }
        }
    }

    private fun encodeVideoInternal(
        article: NewsArticle,
        headline: String,
        aspectMode: PosterAspectMode,
        stylePreset: PosterStylePreset,
        platform: PublishPlatform
    ) {
        val lang = preferences.value.appLanguage
        viewModelScope.launch {
            val res = ReelVideoEncoder.generateBroadcastReelMp4(
                context = getApplication(),
                article = article,
                headlineOverride = headline,
                language = lang,
                aspectMode = aspectMode,
                stylePreset = stylePreset,
                targetPlatform = platform
            )
            res.onSuccess { reel ->
                _facebookPostStudio.value = _facebookPostStudio.value.copy(
                    videoFile = reel.file,
                    videoUri = reel.uri,
                    isEncodingVideo = false,
                    error = null
                )
            }.onFailure { err ->
                _facebookPostStudio.value = _facebookPostStudio.value.copy(
                    isEncodingVideo = false,
                    error = if (lang == AppLanguage.EN) {
                        "MP4 encoder unavailable (${err.localizedMessage ?: "codec"}); HD poster ready."
                    } else {
                        "تم تجهيز البوستر بجودة عالية؛ تعذر ضغط MP4 على هذا الجهاز."
                    }
                )
            }
        }
    }

    fun updateFacebookCaption(caption: String) {
        _facebookPostStudio.value = _facebookPostStudio.value.copy(captionDraft = caption)
    }

    fun closeFacebookPostStudio() {
        _facebookPostStudio.value = FacebookPostStudioState()
    }

    override fun onCleared() {
        super.onCleared()
        authListener?.let { listener ->
            FirebaseSafe.getAuth(getApplication())?.removeAuthStateListener(listener)
        }
    }
}
