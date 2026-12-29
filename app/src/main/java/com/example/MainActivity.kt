package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.BreakingNewsItem
import com.example.data.model.NewsArticle
import com.example.data.model.canPublishAsOwner
import com.example.data.model.localizedName
import com.example.data.remote.GoogleAuthManager
import com.example.data.remote.configureAppCheck
import com.example.ui.components.ApkFingerprintCopyCard
import com.example.ui.components.BreakingNewsTicker
import com.example.ui.components.FacebookPostStudioDialog
import com.example.ui.components.NegmAiAssistantSheet
import com.example.ui.components.NegmBottomBar
import com.example.ui.components.NegmBrandLogo
import com.example.ui.components.NegmCenteredMiniAppPopup
import com.example.ui.components.NegmEditorialDrawerSheet
import com.example.ui.components.NegmFloatingNotificationBubble
import com.example.ui.components.NegmTopAppBar
import com.example.ui.navigation.NegmRoutes
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AdminNewsEditorScreen
import com.example.ui.screens.ArticleFeedListScreen
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.BreakingReelsScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.CommercialProfileScreen
import android.net.Uri
import com.example.ui.screens.ContactScreen
import com.example.ui.screens.EditorialPolicyScreen
import com.example.ui.screens.InAppInboxScreen
import com.example.ui.screens.LiveServicesHubScreen
import com.example.ui.screens.MyFeedAndCommunityScreen
import com.example.ui.screens.TopicOrAuthorPageScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LegalDocumentScreen
import com.example.ui.screens.LiveStreamsScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.NewsDetailScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioToolsScreen
import com.example.data.local.AppLanguage
import androidx.compose.animation.core.tween
import com.example.ui.theme.FontScaleOption
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalNegmStrings
import com.example.ui.theme.NEGMNEWSTheme
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmWhite
import com.example.ui.viewmodel.NegmMainViewModel
import com.example.util.NewsNotificationHelper
import com.example.util.NewsPrintHelper
import com.example.util.ShareHelper
import com.example.util.ShortcutPinHelper
import com.example.widget.NegmLiveNewsWidgetProvider
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val pendingDeepLinkRoute = mutableStateOf<String?>(null)
    private val pendingBubbleArticleId = mutableStateOf<String?>(null)
    private val pendingNotifAction = mutableStateOf<Pair<String, String>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        pendingDeepLinkRoute.value = NegmRoutes.resolveDeepLinkRoute(intent?.data)
        pendingBubbleArticleId.value = intent?.getStringExtra(NewsNotificationHelper.EXTRA_OPEN_MINI_BUBBLE)
        val act = intent?.getStringExtra(NewsNotificationHelper.EXTRA_NOTIF_ACTION)
        val actNewsId = intent?.getStringExtra(NewsNotificationHelper.EXTRA_NOTIF_NEWS_ID)
        if (!act.isNullOrBlank() && !actNewsId.isNullOrBlank()) {
            pendingNotifAction.value = act to actNewsId
        }

        setContent {
            val viewModel: NegmMainViewModel = viewModel()
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()

            val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
            val effectiveDarkTheme = when (prefs.themeMode) {
                "LIGHT" -> false
                "SYSTEM" -> systemDark
                else -> prefs.darkTheme
            }
            NEGMNEWSTheme(
                darkTheme = effectiveDarkTheme,
                amoledBlack = prefs.amoledBlack,
                warmPaperMode = prefs.warmPaperMode,
                highContrastMode = prefs.highContrastMode,
                reduceMotion = prefs.reduceMotionEnabled,
                fontScale = prefs.fontScale,
                headlineFontScale = prefs.headlineFontScale,
                fontOption = prefs.fontStyle,
                headlineFontOption = prefs.headlineFontStyle,
                englishBodyFont = prefs.englishBodyFont,
                englishHeadlineFont = prefs.englishHeadlineFont,
                lineSpacing = prefs.lineSpacing,
                fontWeightOption = prefs.fontWeightOption,
                textAlignOption = prefs.textAlignOption,
                numeralStyle = prefs.numeralStyle,
                imageQuality = prefs.imageQuality,
                showSummariesInFeed = prefs.showSummariesInFeed,
                appLanguage = prefs.appLanguage,
                compactFeedMode = prefs.compactFeedMode,
                showReadingTime = prefs.showReadingTime,
                neonEffectsEnabled = prefs.neonEffectsEnabled,
                neonAccentTheme = prefs.neonAccentTheme,
                neonGlowLevel = prefs.neonGlowLevel
            ) {
                NegmNewsAppRoot(
                    viewModel = viewModel,
                    pendingDeepLinkRoute = pendingDeepLinkRoute.value,
                    onConsumeDeepLink = { pendingDeepLinkRoute.value = null },
                    pendingBubbleArticleId = pendingBubbleArticleId.value,
                    onConsumeBubbleArticleId = { pendingBubbleArticleId.value = null },
                    pendingNotifAction = pendingNotifAction.value,
                    onConsumeNotifAction = { pendingNotifAction.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingDeepLinkRoute.value = NegmRoutes.resolveDeepLinkRoute(intent.data)
        pendingBubbleArticleId.value = intent.getStringExtra(NewsNotificationHelper.EXTRA_OPEN_MINI_BUBBLE)
        val act = intent.getStringExtra(NewsNotificationHelper.EXTRA_NOTIF_ACTION)
        val actNewsId = intent.getStringExtra(NewsNotificationHelper.EXTRA_NOTIF_NEWS_ID)
        if (!act.isNullOrBlank() && !actNewsId.isNullOrBlank()) {
            pendingNotifAction.value = act to actNewsId
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NegmNewsAppRoot(
    viewModel: NegmMainViewModel,
    pendingDeepLinkRoute: String? = null,
    onConsumeDeepLink: () -> Unit = {},
    pendingBubbleArticleId: String? = null,
    onConsumeBubbleArticleId: () -> Unit = {},
    pendingNotifAction: Pair<String, String>? = null,
    onConsumeNotifAction: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var showSignInSheet by remember { mutableStateOf(false) }
    var isSigningInModal by remember { mutableStateOf(false) }
    var modalAuthMessage by remember { mutableStateOf<String?>(null) }

    val session by viewModel.session.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    var notificationsPermissionGranted by remember {
        mutableStateOf(NewsNotificationHelper.hasNotificationPermission(context))
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsPermissionGranted = granted || NewsNotificationHelper.hasNotificationPermission(context)
        viewModel.markNotificationPermissionPrompted()
        viewModel.setNotificationsEnabled(notificationsPermissionGranted)
        if (notificationsPermissionGranted) {
            viewModel.postStatusMessage("تم تفعيل إشعارات آخر خبر كل 15 دقيقة")
        } else {
            viewModel.postStatusMessage("يمكنك تفعيل إذن الإشعارات لاحقاً من الإعدادات")
        }
    }
    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            notificationsPermissionGranted = true
            viewModel.setNotificationsEnabled(true)
        }
    }
    val publishedNews by viewModel.publishedNews.collectAsStateWithLifecycle()
    val todayTop50 by viewModel.todayTop50News.collectAsStateWithLifecycle()
    val mostRead by viewModel.mostReadNews.collectAsStateWithLifecycle()
    val breakingItems by viewModel.breakingNewsItems.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val publicSettings by viewModel.publicSettings.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val isSyncingToCloud by viewModel.isSyncingToCloud.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val lang = LocalAppLanguage.current
    val strings = LocalNegmStrings.current
    val adminAllNews by viewModel.adminAllNews.collectAsStateWithLifecycle()
    val adminAllBreaking by viewModel.adminAllBreakingNews.collectAsStateWithLifecycle()
    val adminContactMessages by viewModel.adminContactMessages.collectAsStateWithLifecycle()
    val adminAllComments by viewModel.adminAllComments.collectAsStateWithLifecycle()
    val adminModerators by viewModel.adminModerators.collectAsStateWithLifecycle()
    val adminUpgradeRequests by viewModel.adminUpgradeRequests.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val myUpgradeRequest by viewModel.myUpgradeRequest.collectAsStateWithLifecycle()
    val showAiSheet by viewModel.showAiSheet.collectAsStateWithLifecycle()
    val aiAttachedArticle by viewModel.aiAttachedArticle.collectAsStateWithLifecycle()
    val aiUiState by viewModel.aiUiState.collectAsStateWithLifecycle()
    val aiAnalysisMode by viewModel.aiAnalysisMode.collectAsStateWithLifecycle()
    val autoListenArticleId by viewModel.autoListenArticleId.collectAsStateWithLifecycle()
    val categoryAnalytics by viewModel.categoryAnalytics.collectAsStateWithLifecycle()
    val liveVideos by viewModel.liveVideos.collectAsStateWithLifecycle()
    val isLoadingVideos by viewModel.isLoadingVideos.collectAsStateWithLifecycle()
    val facebookPostStudio by viewModel.facebookPostStudio.collectAsStateWithLifecycle()
    val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()
    val floatingBubbleState by viewModel.floatingBubbleState.collectAsStateWithLifecycle()
    val invoices by viewModel.invoices.collectAsStateWithLifecycle()
    val isCloudSyncingInvoices by viewModel.isCloudSyncingInvoices.collectAsStateWithLifecycle()
    val sponsorRequests by viewModel.sponsorRequests.collectAsStateWithLifecycle()
    val managedFacebookPages by viewModel.managedFacebookPages.collectAsStateWithLifecycle()
    val fbBusinessAccounts by viewModel.fbBusinessAccounts.collectAsStateWithLifecycle()
    val fbPageEngagement by viewModel.fbPageEngagement.collectAsStateWithLifecycle()
    val isFetchingFbPages by viewModel.isFetchingFbPages.collectAsStateWithLifecycle()
    val isLoadingFbInsights by viewModel.isLoadingFbInsights.collectAsStateWithLifecycle()
    val isSyncingFbMetadata by viewModel.isSyncingFbMetadata.collectAsStateWithLifecycle()
    val isCleaningFbPosts by viewModel.isCleaningFbPosts.collectAsStateWithLifecycle()
    val isPublishingFbVideo by viewModel.isPublishingFbVideo.collectAsStateWithLifecycle()
    val isSendingOneClickAlert by viewModel.isSendingOneClickAlert.collectAsStateWithLifecycle()
    val cloudAnalyticsSummary by viewModel.cloudAnalyticsSummary.collectAsStateWithLifecycle()
    val cloudHealthStatus by viewModel.cloudHealthStatus.collectAsStateWithLifecycle()
    val isCheckingCloudHealth by viewModel.isCheckingCloudHealth.collectAsStateWithLifecycle()
    val isSplittingVideo by viewModel.isSplittingVideo.collectAsStateWithLifecycle()
    val videoSplitProgress by viewModel.videoSplitProgress.collectAsStateWithLifecycle()
    val splitVideoClips by viewModel.splitVideoClips.collectAsStateWithLifecycle()
    val suppressedDuplicateCount by viewModel.suppressedDuplicateCount.collectAsStateWithLifecycle()
    val userNegmApiSiteName by viewModel.userNegmApiSiteName.collectAsStateWithLifecycle()
    val userNegmApiDomain by viewModel.userNegmApiDomain.collectAsStateWithLifecycle()
    val userNegmApiKeys by viewModel.userNegmApiKeys.collectAsStateWithLifecycle()
    val isSavingNegmApiKey by viewModel.isSavingNegmApiKey.collectAsStateWithLifecycle()
    val isOwnerStaff = session.canPublishAsOwner()

    var isOnline by remember { mutableStateOf(true) }
    androidx.compose.runtime.DisposableEffect(context) {
        val cm = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
        fun checkOnline(): Boolean {
            if (cm == null) return true
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            return caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }
        isOnline = checkOnline()
        val callback = object : android.net.ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: android.net.Network) { isOnline = true }
            override fun onLost(network: android.net.Network) { isOnline = checkOnline() }
            override fun onCapabilitiesChanged(network: android.net.Network, caps: android.net.NetworkCapabilities) {
                isOnline = caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
            }
        }
        runCatching { cm?.registerDefaultNetworkCallback(callback) }
        onDispose { runCatching { cm?.unregisterNetworkCallback(callback) } }
    }

    val effectiveBreakingTicker = remember(breakingItems, publishedNews) {
        if (breakingItems.isNotEmpty()) {
            breakingItems
        } else {
            publishedNews.filter { it.breaking }.take(10).mapIndexed { index, art ->
                BreakingNewsItem(
                    id = "art_${art.id}",
                    title = art.title,
                    newsId = art.id,
                    active = true,
                    priority = index.toLong()
                )
            }
        }
    }

    val bookmarkedIds = remember(bookmarks) { bookmarks.map { it.newsId }.toSet() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // Recover pending web OAuth result or perform silent Google Sign-In attempt at startup
    LaunchedEffect(Unit) {
        NewsNotificationHelper.ensureLatestChannel(context)
        GoogleAuthManager.handlePendingWebAuthResult(
            context = context,
            scope = scope,
            onAuthSuccess = {
                isSigningInModal = false
                showSignInSheet = false
                modalAuthMessage = null
                viewModel.postStatusMessage("مرحباً بك في NEGM NEWS")
            },
            onAuthError = { err ->
                isSigningInModal = false
                viewModel.postStatusMessage(err)
            }
        )
        GoogleAuthManager.attemptAutoSignIn(
            context = context,
            scope = scope,
            onAuthSuccess = {},
            onUnauthenticated = {}
        )
    }

    LaunchedEffect(preferences.notificationPermissionPrompted) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !preferences.notificationPermissionPrompted &&
            !NewsNotificationHelper.hasNotificationPermission(context)
        ) {
            viewModel.markNotificationPermissionPrompted()
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(session) {
        if (session != null && showSignInSheet) {
            isSigningInModal = false
            showSignInSheet = false
            modalAuthMessage = null
        }
    }

    LaunchedEffect(pendingDeepLinkRoute) {
        if (!pendingDeepLinkRoute.isNullOrBlank()) {
            navController.navigate(pendingDeepLinkRoute) {
                launchSingleTop = true
            }
            onConsumeDeepLink()
        }
    }

    LaunchedEffect(pendingBubbleArticleId) {
        if (!pendingBubbleArticleId.isNullOrBlank()) {
            viewModel.syncFloatingBubbleFromNotification(pendingBubbleArticleId)
            onConsumeBubbleArticleId()
        }
    }

    LaunchedEffect(pendingNotifAction) {
        pendingNotifAction?.let { (actionType, newsId) ->
            viewModel.handleNotificationAction(
                actionType = actionType,
                newsId = newsId,
                context = context,
                onNavigateToArticle = { id ->
                    navController.navigate(NegmRoutes.newsDetail(id)) {
                        launchSingleTop = true
                    }
                }
            )
            onConsumeNotifAction()
        }
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeStatusMessage()
        }
    }

    val navigateSingleTop: (String) -> Unit = { route ->
        navController.navigate(route) {
            launchSingleTop = true
        }
    }

    val navigateBottomTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openArticle: (NewsArticle) -> Unit = { article ->
        navigateSingleTop(NegmRoutes.newsDetail(article.id))
    }

    val shareArticle: (NewsArticle) -> Unit = { article ->
        viewModel.recordArticleShare(article)
        ShareHelper.shareArticleWithWatermarkedImage(context, article, scope)
    }

    val copyArticleLink: (NewsArticle) -> Unit = { article ->
        viewModel.recordArticleLinkCopy(article)
        ShareHelper.copyArticleLink(context, article)
        viewModel.postStatusMessage(
            if (strings.isEnglish) "Story link copied" else "تم نسخ رابط الخبر"
        )
    }

    val openFacebookPostStudio: (NewsArticle) -> Unit = { article ->
        viewModel.openFacebookPostStudio(article)
    }

    val shareArticleWhatsApp: (NewsArticle) -> Unit = { article ->
        viewModel.recordArticleShare(article)
        ShareHelper.shareArticleToWhatsApp(context, article, strings.isEnglish)
    }

    val openCommercialProfile: () -> Unit = {
        navigateSingleTop(NegmRoutes.COMMERCIAL_PROFILE)
    }

    val pageTitle = when {
        currentRoute == NegmRoutes.HOME -> null
        currentRoute == NegmRoutes.LIVE -> strings.navLive
        currentRoute == NegmRoutes.LATEST -> strings.latestNewsTitle
        currentRoute == NegmRoutes.TODAY -> strings.todayTop50Title
        currentRoute == NegmRoutes.BREAKING -> strings.breakingNewsTitle
        currentRoute == NegmRoutes.POPULAR -> strings.mostReadTitle
        currentRoute == NegmRoutes.CATEGORIES -> strings.navCategories
        currentRoute == NegmRoutes.CATEGORY_DETAIL -> {
            val id = backStackEntry?.arguments?.getString("id")
            categories.firstOrNull { it.id == id }?.localizedName(lang) ?: strings.navCategories
        }
        currentRoute == NegmRoutes.NEWS_DETAIL -> strings.newsDetailTitle
        currentRoute == NegmRoutes.SEARCH -> strings.searchTitle
        currentRoute == NegmRoutes.BOOKMARKS -> strings.navBookmarks
        currentRoute == NegmRoutes.NOTIFICATIONS -> strings.notificationsTitle
        currentRoute == NegmRoutes.SETTINGS -> strings.settingsTitle
        currentRoute == NegmRoutes.PROFILE -> strings.profileTitle
        currentRoute == NegmRoutes.COMMERCIAL_PROFILE -> strings.commercialChannelTitle
        currentRoute == NegmRoutes.STUDIO_TOOLS -> strings.studioToolsTitle
        currentRoute == NegmRoutes.NEGM_API -> if (strings.isEnglish) "NEGM_NES Free API" else "بوابة NEGM_NES API"
        currentRoute == NegmRoutes.ADMIN -> strings.adminDashboardTitle
        currentRoute == NegmRoutes.ADMIN_ADD -> if (strings.isEnglish) "Add Story" else "إضافة خبر"
        currentRoute == NegmRoutes.ADMIN_EDIT -> if (strings.isEnglish) "Edit Story" else "تعديل خبر"
        currentRoute == NegmRoutes.ABOUT -> strings.aboutTitle
        currentRoute == NegmRoutes.CONTACT -> strings.contactTitle
        currentRoute == NegmRoutes.PRIVACY -> strings.privacyTitle
        currentRoute == NegmRoutes.TERMS -> strings.termsTitle
        currentRoute == NegmRoutes.MORE -> if (strings.isEnglish) "More" else "المزيد"
        currentRoute == NegmRoutes.MY_FEED -> if (strings.isEnglish) "My Feed" else "خلاصتي"
        currentRoute == NegmRoutes.SERVICES -> if (strings.isEnglish) "Live Services" else "الخدمات الحية"
        currentRoute == NegmRoutes.INBOX -> if (strings.isEnglish) "News Digests" else "النشرات"
        currentRoute == NegmRoutes.ARCHIVE -> if (strings.isEnglish) "Archive" else "الأرشيف"
        currentRoute == NegmRoutes.EDITORIAL_POLICY -> if (strings.isEnglish) "Editorial Policy" else "سياسة التحرير"
        else -> null
    }

    val unreadNotificationsCount = remember(notifications, preferences.lastReadNotificationsMs) {
        val lastRead = preferences.lastReadNotificationsMs
        if (lastRead <= 0L) notifications.size
        else notifications.count { (it.createdAt?.toDate()?.time ?: 0L) > lastRead }
    }

    val showBack = currentRoute != null && currentRoute !in NegmRoutes.bottomNavRoutes
    val articleCountsByCategory = remember(publishedNews) {
        publishedNews.groupingBy { it.categoryId }.eachCount()
    }

    Box(modifier = Modifier.fillMaxSize()) {
    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !showBack,
        drawerContent = {
            NegmEditorialDrawerSheet(
                currentRoute = currentRoute,
                session = session,
                categories = categories,
                articleCountsByCategory = articleCountsByCategory,
                todayCount = todayTop50.size,
                onNavigateRoute = { route ->
                    scope.launch { drawerState.close() }
                    if (route in NegmRoutes.bottomNavRoutes) navigateBottomTab(route)
                    else navigateSingleTop(route)
                },
                onOpenAccount = {
                    scope.launch { drawerState.close() }
                    if (session == null) showSignInSheet = true
                    else navigateSingleTop(NegmRoutes.PROFILE)
                },
                userProfile = userProfile,
                onOpenAiAssistant = {
                    scope.launch { drawerState.close() }
                    viewModel.openAiAssistant(null)
                },
                unreadNotificationsCount = unreadNotificationsCount,
                onDecreaseFontScale = { viewModel.stepFontScale(-1) },
                onIncreaseFontScale = { viewModel.stepFontScale(1) },
                canDecreaseFontScale = preferences.fontScale.ordinal > 0,
                canIncreaseFontScale = preferences.fontScale.ordinal < FontScaleOption.entries.lastIndex,
                onPinLiveWidget = {
                    scope.launch { drawerState.close() }
                    NegmLiveNewsWidgetProvider.updateAllWidgets(context)
                    val pinned = NegmLiveNewsWidgetProvider.requestPinLiveNewsWidget(context)
                    viewModel.postStatusMessage(
                        if (pinned) {
                            if (strings.isEnglish)
                                "Confirm adding the NEGM NEWS live widget to your home screen."
                            else
                                "أكّد إضافة أيقونة البث الإخباري المباشر إلى الشاشة الرئيسية."
                        } else {
                            if (strings.isEnglish)
                                "Long-press your home screen -> Widgets -> select NEGM NEWS live widget."
                            else
                                "اضغط مطولاً على خلفية الهاتف -> الأدوات (Widgets) -> اختر أيقونة NEGM NEWS."
                        }
                    )
                }
            )
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column {
                    val isReadingView = currentRoute == NegmRoutes.NEWS_DETAIL
                    val readingFontPercent = kotlin.math.round(preferences.fontScale.factor * 100f).toInt()
                    NegmTopAppBar(
                        pageTitle = pageTitle,
                        showBack = showBack,
                        session = session,
                        userProfile = userProfile,
                        onMenuClick = { scope.launch { drawerState.open() } },
                        onBackClick = { navController.popBackStack() },
                        onLogoClick = { navigateBottomTab(NegmRoutes.HOME) },
                        onSearchClick = { navigateSingleTop(NegmRoutes.SEARCH) },
                        onNotificationsClick = { navigateSingleTop(NegmRoutes.NOTIFICATIONS) },
                        unreadNotificationsCount = unreadNotificationsCount,
                        onToggleLanguage = {
                            val next = if (preferences.appLanguage == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
                            viewModel.setAppLanguage(next)
                        },
                        onAccountClick = {
                            if (session == null) {
                                showSignInSheet = true
                            } else {
                                navigateSingleTop(NegmRoutes.PROFILE)
                            }
                        },
                        onDecreaseFontScale = if (isReadingView) ({ viewModel.stepFontScale(-1) }) else null,
                        onIncreaseFontScale = if (isReadingView) ({ viewModel.stepFontScale(1) }) else null,
                        canDecreaseFontScale = preferences.fontScale.ordinal > 0,
                        canIncreaseFontScale = preferences.fontScale.ordinal < FontScaleOption.entries.lastIndex,
                        fontScaleLabel = if (isReadingView) "${readingFontPercent}%" else null,
                        onResetFontScale = if (isReadingView) ({ viewModel.setFontScale(FontScaleOption.MEDIUM) }) else null
                    )
                    if (currentRoute != NegmRoutes.HOME) {
                        BreakingNewsTicker(
                            items = effectiveBreakingTicker,
                            enabled = publicSettings.breakingTickerEnabled,
                            speedMode = preferences.breakingTickerSpeed,
                            onCycleSpeed = viewModel::cycleBreakingTickerSpeed,
                            onItemClick = { item ->
                                if (item.newsId.isNotBlank()) {
                                    navigateSingleTop(NegmRoutes.newsDetail(item.newsId))
                                } else {
                                    navigateSingleTop(NegmRoutes.BREAKING)
                                }
                            }
                        )
                    }
                    if (!isOnline) {
                        com.example.ui.components.OfflineStatusBanner(
                            cachedCount = publishedNews.size,
                            lastSyncEpochMs = preferences.lastSyncEpochMs,
                            onRetryClick = { viewModel.refreshNewsFeed(notifyOnDone = true) }
                        )
                    }
                    // Stage 0.f: Slim non-blocking first-visit banner instead of blocking AlertDialog
                    if (!preferences.negmApiOnboardingSeen && currentRoute != NegmRoutes.NEGM_API) {
                        androidx.compose.material3.Surface(
                            color = com.example.ui.theme.NegmNavy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("negm_api_onboarding_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (strings.isEnglish)
                                        "NEGM_NES API: Share original news free (50/min)"
                                    else
                                        "NEGM_NES API: انقل أخبارنا الأصلية مجاناً (50/د)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NegmWhite,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    androidx.compose.material3.TextButton(
                                        onClick = {
                                            viewModel.setNegmApiOnboardingSeen(true)
                                            navigateSingleTop(NegmRoutes.NEGM_API)
                                        },
                                        modifier = Modifier.testTag("negm_api_onboarding_open_btn")
                                    ) {
                                        Text(
                                            text = if (strings.isEnglish) "Open" else "افتح",
                                            color = com.example.ui.theme.NegmGoldAccent,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    androidx.compose.material3.IconButton(
                                        onClick = { viewModel.setNegmApiOnboardingSeen(true) },
                                        modifier = Modifier.testTag("negm_api_onboarding_dismiss_btn")
                                    ) {
                                        Icon(
                                            imageVector = androidx.compose.material.icons.Icons.Filled.Close,
                                            contentDescription = if (strings.isEnglish) "Dismiss" else "إغلاق",
                                            tint = NegmWhite,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            bottomBar = {
                NegmBottomBar(
                    currentRoute = currentRoute,
                    onNavigate = navigateBottomTab,
                    bookmarksCount = bookmarks.size
                )
            }
        ) { innerPadding ->
            val navDur = if (preferences.reduceMotionEnabled) 0 else 220
            NavHost(
                navController = navController,
                startDestination = NegmRoutes.HOME,
                enterTransition = { fadeIn(animationSpec = tween(navDur)) },
                exitTransition = { fadeOut(animationSpec = tween(navDur)) },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                composable(NegmRoutes.HOME) {
                    HomeScreen(
                        publishedNews = publishedNews,
                        todayTop50News = todayTop50,
                        mostReadNews = mostRead,
                        categories = categories,
                        bookmarkedIds = bookmarkedIds,
                        isRefreshing = isRefreshing,
                        isFirebaseConfigured = viewModel.isFirebaseConfigured,
                        lastSyncEpochMs = preferences.lastSyncEpochMs,
                        notificationsPermissionGranted = notificationsPermissionGranted,
                        isOwnerStaff = isOwnerStaff,
                        weatherState = weatherState,
                        onSelectWeatherCity = viewModel::selectWeatherCity,
                        onRefreshWeather = { viewModel.refreshWeather() },
                        onRequestNotificationPermission = requestNotificationPermission,
                        onRefresh = viewModel::refreshNewsFeed,
                        onNavigate = navigateSingleTop,
                        onOpenArticle = openArticle,
                        onToggleBookmark = { viewModel.toggleBookmark(it) },
                        onShareArticle = shareArticle,
                        onFacebookPost = openFacebookPostStudio,
                        onCopyArticleLink = copyArticleLink,
                        onWhatsAppShare = shareArticleWhatsApp,
                        onOpenOwnerProfile = openCommercialProfile,
                        favoriteCategoryIds = preferences.favoriteCategories,
                        hiddenCategoryIds = preferences.hiddenCategories,
                        categoryOrderCsv = preferences.categoryOrderCsv,
                        followedTopics = preferences.followedTopics,
                        followedJournalists = preferences.followedJournalists,
                        breakingTickerItems = effectiveBreakingTicker,
                        tickerSpeedMode = preferences.breakingTickerSpeed,
                        onCycleTickerSpeed = viewModel::cycleBreakingTickerSpeed,
                        liveVideos = liveVideos,
                        onOpenReels = { navigateSingleTop(NegmRoutes.REELS) },
                        appSettings = publicSettings,
                        currentVersionCode = BuildConfig.VERSION_CODE,
                        dismissedUpdateVersionCode = preferences.dismissedUpdateVersionCode,
                        onDownloadAppUpdate = { url ->
                            if (!ShareHelper.openDownloadUrl(context, url)) {
                                ShareHelper.openDownloadUrl(context, "https://negmnews.web.app/")
                            }
                        },
                        onDismissUpdateBanner = viewModel::dismissUpdateBanner,
                        homeLayoutMode = preferences.homeLayoutMode,
                        hiddenHomeBlocks = preferences.hiddenHomeBlocksCsv.split(",").filter { it.isNotBlank() }.toSet(),
                        mutedKeywords = preferences.mutedKeywords,
                        onOpenMyFeed = { navigateSingleTop(NegmRoutes.MY_FEED) },
                        onOpenServices = { navigateSingleTop(NegmRoutes.SERVICES) },
                        onOpenArchive = { navigateSingleTop(NegmRoutes.ARCHIVE) },
                        onOpenAuthorPage = { author -> navigateSingleTop(NegmRoutes.authorPage(author)) }
                    )
                }

            composable(NegmRoutes.REELS) {
                BreakingReelsScreen(
                    articles = publishedNews,
                    favoriteCategoryIds = preferences.favoriteCategories,
                    bookmarkedIds = bookmarkedIds,
                    isOwnerStaff = isOwnerStaff,
                    onBack = { navController.popBackStack() },
                    onOpenArticle = openArticle,
                    onToggleBookmark = { viewModel.toggleBookmark(it) },
                    onWhatsAppShare = shareArticleWhatsApp,
                    onShareArticle = shareArticle,
                    onCopyLink = copyArticleLink,
                    onOpenFacebookStudio = openFacebookPostStudio
                )
            }

            composable(NegmRoutes.LIVE) {
                LiveStreamsScreen(
                    liveVideos = liveVideos,
                    isLoadingVideos = isLoadingVideos,
                    isOwnerStaff = isOwnerStaff,
                    onRefreshVideos = viewModel::refreshLiveVideos,
                    onCreateReelPoster = viewModel::openVideoReelStudio,
                    onCopyVideoLink = { video ->
                        ShareHelper.copyPlainText(context, video.title, video.watchUrl)
                        viewModel.postStatusMessage(
                            if (strings.isEnglish) "Video link copied" else "تم نسخ رابط الفيديو"
                        )
                    },
                    onShareVideo = { video ->
                        val stub = video.toArticleStub()
                        viewModel.recordArticleShare(stub)
                        ShareHelper.shareVideoLink(context, video, strings.isEnglish)
                    },
                    ownerLiveActive = publicSettings.ownerLiveActive,
                    ownerLiveTitle = publicSettings.ownerLiveTitle,
                    ownerLiveUrl = publicSettings.ownerLiveUrl,
                    onOpenReels = { navigateSingleTop(NegmRoutes.REELS) },
                    publishedCount = publishedNews.size
                )
            }

            composable(NegmRoutes.LATEST) {
                ArticleFeedListScreen(
                    title = strings.latestNewsTitle,
                    articles = publishedNews,
                    bookmarkedIds = bookmarkedIds,
                    emptyTitle = if (strings.isEnglish) "No stories available right now" else "لا توجد أخبار متاحة حالياً",
                    emptySubtitle = if (strings.isEnglish) "Live feed sync is fetching headlines." else "تحديث الأخبار جارٍ من المصادر الرسمية.",
                    showLoadMore = publishedNews.isNotEmpty(),
                    isOwnerStaff = isOwnerStaff,
                    onLoadMore = viewModel::loadMoreNews,
                    onOpenArticle = openArticle,
                    onToggleBookmark = { viewModel.toggleBookmark(it) },
                    onShareArticle = shareArticle,
                    onFacebookPost = openFacebookPostStudio,
                    onCopyArticleLink = copyArticleLink,
                    onWhatsAppShare = shareArticleWhatsApp,
                    onOpenOwnerProfile = openCommercialProfile
                )
            }

            composable(NegmRoutes.TODAY) {
                ArticleFeedListScreen(
                    title = strings.todayTop50Title,
                    subtitle = if (strings.isEnglish)
                        "Showing ${todayTop50.size} stories published today (up to 50), sorted newest first."
                    else
                        "يعرض ${todayTop50.size} خبرًا حقيقيًا منشورًا اليوم من أصل 50 كحد أقصى مرتبة من الأحدث إلى الأقدم.",
                    articles = todayTop50,
                    bookmarkedIds = bookmarkedIds,
                    emptyTitle = if (strings.isEnglish) "No stories published today yet" else "لا توجد أخبار منشورة اليوم بعد",
                    emptySubtitle = if (strings.isEnglish) "Only genuine live stories published today appear here." else "لا يعرض النظام أي أخبار وهمية؛ فور نشر أخبار جديدة اليوم ستظهر هنا مباشرة.",
                    isOwnerStaff = isOwnerStaff,
                    onOpenArticle = openArticle,
                    onToggleBookmark = { viewModel.toggleBookmark(it) },
                    onShareArticle = shareArticle,
                    onFacebookPost = openFacebookPostStudio,
                    onCopyArticleLink = copyArticleLink,
                    onWhatsAppShare = shareArticleWhatsApp,
                    onOpenOwnerProfile = openCommercialProfile
                )
            }

            composable(NegmRoutes.BREAKING) {
                val breakingFeed = publishedNews.filter { it.breaking || it.categoryId == "breaking" }
                ArticleFeedListScreen(
                    title = strings.breakingNewsTitle,
                    articles = breakingFeed,
                    bookmarkedIds = bookmarkedIds,
                    emptyTitle = if (strings.isEnglish) "No breaking alerts right now" else "لا توجد أخبار عاجلة حالياً",
                    emptySubtitle = if (strings.isEnglish) "Breaking dispatches appear here and on the live ticker immediately." else "عند نشر أي خبر عاجل سيظهر هنا وفي الشريط المتحرك مباشرة.",
                    isOwnerStaff = isOwnerStaff,
                    onOpenArticle = openArticle,
                    onToggleBookmark = { viewModel.toggleBookmark(it) },
                    onShareArticle = shareArticle,
                    onFacebookPost = openFacebookPostStudio,
                    onCopyArticleLink = copyArticleLink,
                    onWhatsAppShare = shareArticleWhatsApp,
                    onOpenOwnerProfile = openCommercialProfile
                )
            }

            composable(NegmRoutes.POPULAR) {
                ArticleFeedListScreen(
                    title = strings.mostReadTitle,
                    articles = mostRead,
                    bookmarkedIds = bookmarkedIds,
                    emptyTitle = if (strings.isEnglish) "No view counts recorded yet" else "لا توجد قراءات مسجلة بعد",
                    emptySubtitle = if (strings.isEnglish) "Top viewed stories will appear here automatically." else "ستظهر هنا الأخبار الأعلى مشاهدة من القراء.",
                    isOwnerStaff = isOwnerStaff,
                    onOpenArticle = openArticle,
                    onToggleBookmark = { viewModel.toggleBookmark(it) },
                    onShareArticle = shareArticle,
                    onFacebookPost = openFacebookPostStudio,
                    onCopyArticleLink = copyArticleLink,
                    onWhatsAppShare = shareArticleWhatsApp,
                    onOpenOwnerProfile = openCommercialProfile
                )
            }

            composable(NegmRoutes.CATEGORIES) {
                CategoriesScreen(
                    categories = categories,
                    publishedNews = publishedNews,
                    onNavigate = navigateSingleTop
                )
            }

            composable(
                route = NegmRoutes.CATEGORY_DETAIL,
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { entry ->
                val catId = entry.arguments?.getString("id").orEmpty()
                val category = categories.firstOrNull { it.id == catId }
                val catArticles = publishedNews.filter {
                    it.categoryId == catId || (catId == "breaking" && it.breaking)
                }
                ArticleFeedListScreen(
                    title = category?.localizedName(lang) ?: catId,
                    articles = catArticles,
                    bookmarkedIds = bookmarkedIds,
                    emptyTitle = if (strings.isEnglish) "No stories in this section right now" else "لا توجد أخبار في هذا القسم حالياً",
                    emptySubtitle = if (strings.isEnglish) "Explore other sections or refresh the live wire." else "تابع التحديثات أو تصفح الأقسام الأخرى في نجم نيوز.",
                    isOwnerStaff = isOwnerStaff,
                    onOpenArticle = openArticle,
                    onToggleBookmark = { viewModel.toggleBookmark(it) },
                    onShareArticle = shareArticle,
                    onFacebookPost = openFacebookPostStudio,
                    onCopyArticleLink = copyArticleLink,
                    onWhatsAppShare = shareArticleWhatsApp,
                    onOpenOwnerProfile = openCommercialProfile
                )
            }

            composable(
                route = NegmRoutes.NEWS_DETAIL,
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { entry ->
                val newsId = entry.arguments?.getString("id").orEmpty()
                val inMemoryArticle = publishedNews.firstOrNull { it.id == newsId }
                    ?: adminAllNews.firstOrNull { it.id == newsId }
                var fetchedArticle by remember(newsId) { mutableStateOf<NewsArticle?>(null) }
                var enrichedArticle by remember(newsId) { mutableStateOf<NewsArticle?>(null) }
                var isFetchingDeepLink by remember(newsId) { mutableStateOf(inMemoryArticle == null) }
                var isEnrichingFullContent by remember(newsId) { mutableStateOf(false) }

                LaunchedEffect(newsId, inMemoryArticle) {
                    val baseArticle = if (inMemoryArticle == null && newsId.isNotBlank()) {
                        isFetchingDeepLink = true
                        val resolved = viewModel.fetchArticleById(newsId)
                        fetchedArticle = resolved
                        isFetchingDeepLink = false
                        resolved
                    } else {
                        isFetchingDeepLink = false
                        inMemoryArticle
                    }
                    if (baseArticle != null) {
                        isEnrichingFullContent = true
                        enrichedArticle = viewModel.enrichArticleFullContent(baseArticle)
                        isEnrichingFullContent = false
                    }
                }

                val article = enrichedArticle ?: inMemoryArticle ?: fetchedArticle
                val related = if (article != null) {
                    publishedNews.filter { it.categoryId == article.categoryId && it.id != article.id }.take(6)
                } else emptyList()
                val comments by viewModel.observeComments(newsId).collectAsStateWithLifecycle()

                if (article == null && isFetchingDeepLink) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = NegmCrimson)
                    }
                } else {
                    NewsDetailScreen(
                        article = article,
                        relatedArticles = related,
                        comments = comments,
                        commentsEnabled = publicSettings.commentsEnabled,
                        isBookmarked = newsId in bookmarkedIds,
                        session = session,
                        isEnrichingFullContent = isEnrichingFullContent,
                        isOwnerStaff = isOwnerStaff,
                        followedTopics = preferences.followedTopics,
                        followedJournalists = preferences.followedJournalists,
                        onToggleFollowTopic = viewModel::toggleFollowedTopic,
                        onToggleFollowJournalist = viewModel::toggleFollowedJournalist,
                        autoListenRequested = autoListenArticleId == newsId,
                        onConsumeAutoListen = viewModel::consumeAutoListenArticleId,
                        onOpenAiAssistant = { viewModel.openAiAssistant(it) },
                        onFacebookPost = openFacebookPostStudio,
                        onRecordView = viewModel::recordArticleView,
                        onToggleBookmark = { viewModel.toggleBookmark(it) },
                        onShareArticle = shareArticle,
                        onCopyLink = {
                            viewModel.recordArticleLinkCopy(it)
                            ShareHelper.copyArticleLink(context, it)
                            viewModel.postStatusMessage("تم نسخ رابط الخبر الدائم")
                        },
                        onSubmitComment = viewModel::submitComment,
                        onEditComment = viewModel::editComment,
                        onToggleCommentLike = viewModel::toggleCommentLike,
                        onDeleteComment = viewModel::deleteComment,
                        onOpenArticle = openArticle,
                        onOpenCategory = { navigateSingleTop(NegmRoutes.categoryDetail(it)) },
                        onNavigateToLogin = { showSignInSheet = true },
                        printingEnabled = preferences.printingEnabled,
                        defaultSpeechRate = preferences.defaultSpeechRate,
                        keepScreenOnReading = preferences.keepScreenOnReading,
                        showReadingTime = preferences.showReadingTime,
                        onWhatsAppShare = shareArticleWhatsApp,
                        onPinShortcut = { target ->
                            val ok = ShortcutPinHelper.pinArticleShortcut(context, target)
                            viewModel.postStatusMessage(
                                if (ok) {
                                    if (strings.isEnglish) "Confirm pinning this story to your home screen."
                                    else "أكّد إضافة اختصار هذا الخبر على خلفية هاتفك."
                                } else {
                                    if (strings.isEnglish) "Shortcut pinning is not supported by this launcher."
                                    else "المشغل الحالي لا يدعم تثبيت الاختصارات تلقائياً."
                                }
                            )
                        },
                        onPrintArticle = { target ->
                            NewsPrintHelper.printArticle(context, target, strings.isEnglish)
                        },
                        onOpenOwnerProfile = openCommercialProfile
                    )
                }
            }

            composable(NegmRoutes.SEARCH) {
                SearchScreen(
                    allArticles = publishedNews,
                    bookmarkedIds = bookmarkedIds,
                    searchProvider = viewModel::searchArticles,
                    isOwnerStaff = isOwnerStaff,
                    onOpenArticle = openArticle,
                    onToggleBookmark = { viewModel.toggleBookmark(it) },
                    onShareArticle = shareArticle,
                    onFacebookPost = openFacebookPostStudio,
                    onCopyArticleLink = copyArticleLink,
                    onWhatsAppShare = shareArticleWhatsApp,
                    onOpenOwnerProfile = openCommercialProfile
                )
            }

            composable(NegmRoutes.BOOKMARKS) {
                BookmarksScreen(
                    bookmarks = bookmarks,
                    publishedNews = publishedNews,
                    session = session,
                    onOpenArticleById = { id -> navigateSingleTop(NegmRoutes.newsDetail(id)) },
                    onRemoveBookmark = { bm ->
                        val fallback = NewsArticle(
                            id = bm.newsId,
                            title = bm.title,
                            categoryId = bm.categoryId,
                            categoryName = bm.categoryName
                        )
                        viewModel.toggleBookmark(fallback)
                    },
                    onMoveBookmarkToList = viewModel::moveBookmarkToList,
                    onNavigateToSettings = { showSignInSheet = true }
                )
            }

            composable(NegmRoutes.NOTIFICATIONS) {
                LaunchedEffect(notifications.size) {
                    val maxTs = notifications.maxOfOrNull { it.createdAt?.toDate()?.time ?: 0L } ?: 0L
                    viewModel.markNotificationsRead(maxOf(System.currentTimeMillis(), maxTs))
                }
                NotificationsScreen(
                    notifications = notifications,
                    categories = categories,
                    preferences = preferences,
                    onToggleTopic = viewModel::toggleTopicSubscription,
                    onOpenNews = { id -> navigateSingleTop(NegmRoutes.newsDetail(id)) },
                    onToggleNotificationCategory = viewModel::toggleNotificationCategory,
                    onClearNotificationCategoryFilters = viewModel::clearNotificationCategoryFilters,
                    onToggleNotificationBreakingOnly = viewModel::setNotificationBreakingOnly,
                    onToggleNotificationSound = viewModel::setNotificationSoundEnabled,
                    onToggleNotificationVibration = viewModel::setNotificationVibrationEnabled,
                    hasNotificationPermission = notificationsPermissionGranted,
                    onRequestNotificationPermission = requestNotificationPermission,
                    onSendTestNotification = viewModel::sendTestRichNotification
                )
            }

            composable(NegmRoutes.SETTINGS) {
                SettingsScreen(
                    session = session,
                    preferences = preferences,
                    categories = categories,
                    isFirebaseConfigured = viewModel.isFirebaseConfigured,
                    isRefreshing = isRefreshing,
                    onToggleDarkTheme = viewModel::setDarkTheme,
                    onToggleAmoledBlack = viewModel::setAmoledBlack,
                    onSelectFontScale = viewModel::setFontScale,
                    onSelectFontStyle = viewModel::setFontStyle,
                    onSelectLineSpacing = viewModel::setLineSpacing,
                    onSelectImageQuality = viewModel::setImageQuality,
                    onToggleShowSummaries = viewModel::setShowSummariesInFeed,
                    onToggleAutoSync = viewModel::setAutoSyncEnabled,
                    onSyncNow = { viewModel.refreshNewsFeed(notifyOnDone = true) },
                    onComputeCacheSizeBytes = viewModel::computeImageCacheSizeBytes,
                    onClearImageCache = { cb -> viewModel.clearImageCache(cb) },
                    onToggleNotifications = viewModel::setNotificationsEnabled,
                    onToggleNotificationCategory = viewModel::toggleNotificationCategory,
                    onClearNotificationCategoryFilters = viewModel::clearNotificationCategoryFilters,
                    onToggleNotificationBreakingOnly = viewModel::setNotificationBreakingOnly,
                    onToggleNotificationSound = viewModel::setNotificationSoundEnabled,
                    onToggleNotificationVibration = viewModel::setNotificationVibrationEnabled,
                    onSelectAppLanguage = viewModel::setAppLanguage,
                    onSendTestRichNotification = viewModel::sendTestRichNotification,
                    onToggleFavoriteCategory = viewModel::toggleFavoriteCategory,
                    onSignOut = { viewModel.signOut(context) },
                    onAuthFeedback = viewModel::postStatusMessage,
                    onNavigate = navigateSingleTop,
                    appSettings = publicSettings,
                    onDownloadAppUpdate = { url ->
                        if (!ShareHelper.openDownloadUrl(context, url)) {
                            ShareHelper.openDownloadUrl(context, "https://negmnews.web.app/")
                        }
                    },
                    onTogglePrintingEnabled = viewModel::setPrintingEnabled,
                    onToggleCompactFeedMode = viewModel::setCompactFeedMode,
                    onToggleShowReadingTime = viewModel::setShowReadingTime,
                    onToggleKeepScreenOnReading = viewModel::setKeepScreenOnReading,
                    onToggleAutoPlayCommercialBanner = viewModel::setAutoPlayCommercialBanner,
                    onToggleConfirmExternalLinks = viewModel::setConfirmExternalLinks,
                    onSelectDefaultSpeechRate = viewModel::setDefaultSpeechRate,
                    onToggleWidgetShowClock = viewModel::setWidgetShowClock,
                    onToggleQuietHours = viewModel::setQuietHoursEnabled,
                    onChangeQuietHoursStart = viewModel::setQuietHoursStartHour,
                    onChangeQuietHoursEnd = viewModel::setQuietHoursEndHour,
                    onToggleBreakingDigest = viewModel::setBreakingDigestEnabled,
                    onToggleNeonEffects = viewModel::setNeonEffectsEnabled,
                    onToggleAutoRefreshOnOpen = viewModel::setAutoRefreshOnOpen,
                    pendingSponsorRequestsCount = sponsorRequests.count { it.status == "pending" },
                    onSelectNeonAccentTheme = viewModel::setNeonAccentTheme,
                    onSelectNeonGlowLevel = viewModel::setNeonGlowLevel,
                    onToggleHapticFeedback = viewModel::setHapticFeedbackEnabled,
                    onToggleTopicSubscription = viewModel::toggleTopicSubscription,
                    onResyncFcmTopics = { viewModel.resyncFcmTopics(silent = false) },
                    onSelectThemeMode = viewModel::setThemeMode,
                    onToggleHiddenCategory = viewModel::toggleHiddenCategory,
                    onSetCategoryOrder = viewModel::setCategoryOrder,
                    onToggleDataSaver = viewModel::setDataSaverEnabled,
                    onSyncBookmarksNow = viewModel::syncBookmarksNow,
                    onDeleteAccount = { viewModel.deleteAccount(context) },
                    onResetDefaults = viewModel::resetUserPreferences,
                    onOpenMyFeed = { navigateSingleTop(NegmRoutes.MY_FEED) },
                    onOpenServices = { navigateSingleTop(NegmRoutes.SERVICES) },
                    onOpenInbox = { navigateSingleTop(NegmRoutes.INBOX) },
                    onOpenArchive = { navigateSingleTop(NegmRoutes.ARCHIVE) },
                    onOpenEditorialPolicy = { navigateSingleTop(NegmRoutes.EDITORIAL_POLICY) },
                    publishedNewsForTools = publishedNews
                )
            }

            composable(NegmRoutes.PROFILE) {
                ProfileScreen(
                    session = session,
                    bookmarksCount = bookmarks.size,
                    preferences = preferences,
                    onSignOut = { viewModel.signOut(context) },
                    onNavigateToAdmin = { navigateSingleTop(NegmRoutes.ADMIN) },
                    onNavigateToBookmarks = { navigateBottomTab(NegmRoutes.BOOKMARKS) },
                    onNavigateToSettings = { navigateBottomTab(NegmRoutes.SETTINGS) },
                    userProfile = userProfile,
                    myUpgradeRequest = myUpgradeRequest,
                    onSaveProfile = viewModel::saveUserProfileCustomization,
                    onSubmitUpgradeRequest = viewModel::submitUpgradeRequest,
                    onFeedback = viewModel::postStatusMessage,
                    autoPlayCommercialBanner = preferences.autoPlayCommercialBanner,
                    onNavigateToCommercialChannel = openCommercialProfile,
                    onNavigateToStudioTools = { navigateSingleTop(NegmRoutes.STUDIO_TOOLS) },
                    onNavigateToApiPortal = { navigateSingleTop(NegmRoutes.NEGM_API) },
                    onToggleNeonEffects = viewModel::setNeonEffectsEnabled,
                    onToggleNotifications = viewModel::setNotificationsEnabled,
                    onToggleDarkTheme = viewModel::setDarkTheme,
                    onNavigateToBreaking = { navigateSingleTop(NegmRoutes.BREAKING) },
                    onNavigateToLive = { navigateBottomTab(NegmRoutes.LIVE) },
                    onNavigateToReels = { navigateSingleTop(NegmRoutes.REELS) }
                )
            }

            composable(NegmRoutes.COMMERCIAL_PROFILE) {
                CommercialProfileScreen(
                    publishedNews = publishedNews,
                    autoPlayBanner = preferences.autoPlayCommercialBanner,
                    bannerVideoUrl = publicSettings.commercialBannerVideoUrl,
                    isOwner = session?.isPrimaryOwner == true || isOwnerStaff,
                    sponsorRequests = sponsorRequests,
                    onSubmitSponsorRequest = viewModel::submitSponsorRequest,
                    onUpdateSponsorStatus = viewModel::updateSponsorRequestStatus,
                    onUpdateBannerVideoUrl = viewModel::updateCommercialBannerVideoUrl,
                    onOpenArticle = openArticle,
                    onShareChannel = {
                        ShareHelper.shareSiteWithBrandPoster(context, strings.isEnglish, scope)
                    },
                    onOpenStudioTools = { navigateSingleTop(NegmRoutes.STUDIO_TOOLS) },
                    onContactOwner = { navigateSingleTop(NegmRoutes.CONTACT) }
                )
            }

            composable(NegmRoutes.STUDIO_TOOLS) {
                StudioToolsScreen(
                    invoices = invoices,
                    isCloudSyncingInvoices = isCloudSyncingInvoices,
                    isOwnerCloudSynced = session?.isPrimaryOwner == true,
                    isSplittingVideo = isSplittingVideo,
                    videoSplitProgress = videoSplitProgress,
                    splitVideoClips = splitVideoClips,
                    onPickAndSplitVideo = { uri -> viewModel.splitVideoInto15SecClips(context, uri) },
                    onPickAndSplitVideoOverlay = { uri, overlay, headline ->
                        viewModel.splitVideoInto15SecClips(context, uri, overlay, headline)
                    },
                    onClearSplitClips = viewModel::clearSplitClips,
                    onAddInvoice = viewModel::addInvoice,
                    onToggleInvoicePaid = viewModel::toggleInvoicePaid,
                    onDeleteInvoice = viewModel::deleteInvoice,
                    onExportInvoicesCsv = { viewModel.exportInvoicesCsv(context) },
                    onFeedback = viewModel::postStatusMessage
                )
            }

            composable(NegmRoutes.NEGM_API) {
                com.example.ui.screens.NegmApiPortalScreen(
                    session = session,
                    apiKey = preferences.userNegmApiKey,
                    initialSiteName = userNegmApiSiteName,
                    initialDomain = userNegmApiDomain,
                    isSaving = isSavingNegmApiKey,
                    previewArticles = publishedNews.filter { art ->
                        val idLow = art.id.lowercase()
                        !idLow.startsWith("wire_") && !idLow.startsWith("rss_") && !idLow.startsWith("live_") &&
                            (art.sourceUrl.isBlank() || art.sourceUrl.startsWith(com.example.data.model.DEEP_LINK_HOST, ignoreCase = true)) &&
                            (art.sourceName.isBlank() || art.sourceName.contains("نجم") || art.sourceName.contains("NEGM", ignoreCase = true))
                    }.take(50),
                    apiKeys = userNegmApiKeys,
                    onLoadExistingKey = viewModel::loadUserNegmApiKey,
                    onGenerateOrSaveKey = viewModel::generateOrSaveNegmApiKey,
                    onSaveKeyConfig = viewModel::saveNegmApiKeyConfig,
                    onToggleKeyActive = viewModel::toggleNegmApiKeyActive,
                    onDeleteKey = viewModel::deleteNegmApiKeyConfig,
                    onRequestSignIn = { showSignInSheet = true },
                    onFeedback = viewModel::postStatusMessage
                )
            }

            composable(NegmRoutes.ADMIN) {
                AdminDashboardScreen(
                    session = session,
                    allNews = adminAllNews,
                    categoryAnalytics = categoryAnalytics,
                    breakingItems = adminAllBreaking,
                    categories = categories,
                    allComments = adminAllComments,
                    moderators = adminModerators,
                    contactMessages = adminContactMessages,
                    notifications = notifications,
                    appSettings = publicSettings,
                    isSyncingToCloud = isSyncingToCloud,
                    onSyncWireToCloud = viewModel::syncWireToFirestore,
                    onAddNews = { navigateSingleTop(NegmRoutes.ADMIN_ADD) },
                    onEditNews = { id -> navigateSingleTop(NegmRoutes.adminEdit(id)) },
                    onDeleteNews = viewModel::deleteAdminArticle,
                    onChangeStatus = viewModel::updateAdminArticleStatus,
                    onTogglePinned = viewModel::toggleAdminPinned,
                    onToggleBreaking = viewModel::toggleAdminBreaking,
                    onFacebookPost = openFacebookPostStudio,
                    onQuickPublishBreaking = viewModel::quickPublishBreakingDispatch,
                    onSaveBreakingItem = viewModel::saveBreakingItem,
                    onDeleteBreakingItem = viewModel::deleteBreakingItem,
                    onSaveCategory = viewModel::saveCategory,
                    onDeleteCategory = viewModel::deleteCategory,
                    onSendNotification = viewModel::sendNotificationBroadcast,
                    onModerateCommentStatus = viewModel::moderateCommentStatus,
                    onDeleteComment = viewModel::deleteComment,
                    onAddModerator = viewModel::addOrUpdateModerator,
                    onToggleModeratorActive = viewModel::toggleModeratorActive,
                    onDeleteModerator = viewModel::deleteModerator,
                    onDeleteContactMessage = viewModel::deleteContactMessage,
                    onSaveAppSettings = viewModel::updateAppSettings,
                    onExportPublishedCsv = { viewModel.exportPublishedArticlesCsv(context) },
                    onPublishAppUpdate = viewModel::publishAppUpdateRelease,
                    onUpdateOwnerLiveBroadcast = viewModel::updateOwnerLiveBroadcast,
                    upgradeRequests = adminUpgradeRequests,
                    onReviewUpgradeRequest = viewModel::reviewUpgradeRequest,
                    preferences = preferences,
                    managedFacebookPages = managedFacebookPages,
                    fbBusinessAccounts = fbBusinessAccounts,
                    fbPageEngagement = fbPageEngagement,
                    isFetchingFbPages = isFetchingFbPages,
                    isLoadingFbInsights = isLoadingFbInsights,
                    isSyncingFbMetadata = isSyncingFbMetadata,
                    isCleaningFbPosts = isCleaningFbPosts,
                    isPublishingFbVideo = isPublishingFbVideo,
                    onToggleFbAutoPublish = viewModel::setFbAutoPublishEnabled,
                    onSaveFbAutoPublishTarget = viewModel::saveFbAutoPublishTarget,
                    onSelectFbAutoPublishInterval = viewModel::setFbAutoPublishIntervalMinutes,
                    onFetchManagedFbPages = viewModel::fetchManagedFacebookPages,
                    onSelectManagedFbPage = viewModel::selectManagedFacebookPage,
                    onPublishNextFbAutoPostNow = viewModel::publishNextFacebookAutoPostNow,
                    onResetFbAutoPublishQueue = viewModel::resetFbAutoPublishQueue,
                    onFetchFbInsights = viewModel::fetchFacebookPageEngagement,
                    onSyncFbWebsiteMetadata = viewModel::syncFacebookPageWebsiteMetadata,
                    onCleanupFbPosts = viewModel::cleanupFacebookDuplicatePosts,
                    onPublishLatestFbVideo = viewModel::publishLatestYouTubeVideoToFacebook,
                    onAddFbTargetGroup = viewModel::addFbTargetGroup,
                    onRemoveFbTargetGroup = viewModel::removeFbTargetGroup,
                    onPublishToFbGroup = { grp -> viewModel.publishNextArticleToFbGroup(context, grp) },
                    onPublishRealMp4ToFb = viewModel::publishRealMp4FileToFacebook,
                    onFeedback = viewModel::postStatusMessage,
                    cloudAnalyticsSummary = cloudAnalyticsSummary,
                    cloudHealthStatus = cloudHealthStatus,
                    isCheckingCloudHealth = isCheckingCloudHealth,
                    onVerifyAndSyncFirebase = viewModel::syncAnalyticsAndVerifyFirebase,
                    isSendingOneClickAlert = isSendingOneClickAlert,
                    onOneClickBroadcastAlert = viewModel::sendOneClickBroadcastAlert,
                    suppressedDuplicateCount = suppressedDuplicateCount,
                    onToggleAutoDedup = viewModel::setAutoDedupEnabled,
                    onChangeAutoDedupMode = viewModel::setAutoDedupMode,
                    onToggleAutoCloudBroadcast2Min = viewModel::setAutoCloudBroadcast2MinEnabled
                )
            }

            composable(NegmRoutes.ADMIN_ADD) {
                AdminNewsEditorScreen(
                    session = session,
                    existingArticle = null,
                    categories = categories,
                    onProcessImageWatermark = viewModel::processImageWithWatermark,
                    onProcessImageUrlWatermark = viewModel::processImageUrlWithWatermark,
                    onSaveArticle = viewModel::saveAdminArticle,
                    onFeedback = viewModel::postStatusMessage,
                    onBackAfterSave = { navController.popBackStack() }
                )
            }

            composable(
                route = NegmRoutes.ADMIN_EDIT,
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                val article = adminAllNews.firstOrNull { it.id == id } ?: publishedNews.firstOrNull { it.id == id }
                AdminNewsEditorScreen(
                    session = session,
                    existingArticle = article,
                    categories = categories,
                    onProcessImageWatermark = viewModel::processImageWithWatermark,
                    onProcessImageUrlWatermark = viewModel::processImageUrlWithWatermark,
                    onSaveArticle = viewModel::saveAdminArticle,
                    onFeedback = viewModel::postStatusMessage,
                    onBackAfterSave = { navController.popBackStack() }
                )
            }

            composable(NegmRoutes.MORE) {
                MoreHubScreen(
                    session = session,
                    unreadNotificationsCount = unreadNotificationsCount,
                    onNavigate = navigateSingleTop,
                    onOpenAccount = {
                        if (session == null) showSignInSheet = true
                        else navigateSingleTop(NegmRoutes.PROFILE)
                    }
                )
            }

            composable(NegmRoutes.ABOUT) {
                AboutScreen(aboutSummary = publicSettings.aboutSummary)
            }

            composable(NegmRoutes.CONTACT) {
                ContactScreen(
                    session = session,
                    onSubmitContact = viewModel::submitContactMessage
                )
            }

            composable(NegmRoutes.PRIVACY) {
                LegalDocumentScreen(
                    title = "سياسة الخصوصية - نجم نيوز",
                    paragraphs = listOf(
                        "تحترم منصة NEGM NEWS (نجم نيوز) خصوصية المستخدمين ولا تطلب إنشاء حساب لتصفح الأخبار العامة.",
                        "عند اختيارك تسجيل الدخول عبر Google، تُستخدم بيانات حسابك (الاسم، البريد الإلكتروني، الصورة الشخصية) فقط لمزامنة محفوظاتك وتفضيلاتك وتخصيص الإشعارات.",
                        "لا نبيع أو نشارك بياناتك الشخصية مع أطراف ثالثة، ويمكنك حذف محفوظاتك أو تسجيل الخروج في أي وقت من الإعدادات."
                    )
                )
            }

            composable(NegmRoutes.TERMS) {
                LegalDocumentScreen(
                    title = "شروط الاستخدام - نجم نيوز",
                    paragraphs = listOf(
                        "جميع المقالات والملخصات المنشورة في نجم نيوز تخضع لحقوق النشر، ويتم إرجاع الأخبار المنقولة من الوكالات الدولية إلى مصادرها الأصلية بروابط مباشرة.",
                        "الصور المنشورة عبر المنصة تحمل العلامة المائية الرسمية لـ NEGM NEWS لحفظ حقوق التحرير والملكية البصرية.",
                        "يُحظر نشر أو محاولة تعديل المحتوى الإداري إلا من قبل الإدارة المخولة عبر نظام الصلاحيات الرسمي."
                    )
                )
            }

            composable(NegmRoutes.MY_FEED) {
                val extrasStore = remember(context) { com.example.data.local.NegmLocalExtrasStore(context) }
                val prefsStore = remember(context) { com.example.data.local.PreferencesStore(context) }
                MyFeedAndCommunityScreen(
                    articles = publishedNews,
                    categories = categories,
                    prefs = preferences,
                    extrasStore = extrasStore,
                    onBack = { navController.popBackStack() },
                    onOpenArticle = openArticle,
                    onToggleFollowTopic = { viewModel.toggleFollowedTopic(it) },
                    onToggleFollowCountry = { c -> scope.launch { prefsStore.toggleFollowedCountry(c) } },
                    onAddMutedKeyword = { w -> scope.launch { prefsStore.addMutedKeyword(w) } },
                    onRemoveMutedKeyword = { w -> scope.launch { prefsStore.removeMutedKeyword(w) } },
                    onClearHistory = {},
                    onClearPersonalization = { scope.launch { prefsStore.clearPersonalizationPrefs() } },
                    onOpenAuthorPage = { name -> navigateSingleTop(NegmRoutes.authorPage(name)) }
                )
            }

            composable(NegmRoutes.SERVICES) {
                val prefsStore = remember(context) { com.example.data.local.PreferencesStore(context) }
                LiveServicesHubScreen(
                    prefs = preferences,
                    onSelectCity = { city -> scope.launch { prefsStore.setWeatherCity(city) } },
                    onToggleTempUnit = { u -> scope.launch { prefsStore.setTempUnit(u) } },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(NegmRoutes.INBOX) {
                val extrasStore = remember(context) { com.example.data.local.NegmLocalExtrasStore(context) }
                InAppInboxScreen(
                    extrasStore = extrasStore,
                    onOpenNewsId = { id -> navigateSingleTop(NegmRoutes.newsDetail(id)) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(NegmRoutes.ARCHIVE) {
                TopicOrAuthorPageScreen(
                    mode = "archive",
                    queryValue = "",
                    articles = publishedNews,
                    isFollowed = false,
                    onToggleFollow = {},
                    onOpenArticle = openArticle,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(NegmRoutes.EDITORIAL_POLICY) {
                EditorialPolicyScreen(onBack = { navController.popBackStack() })
            }

            composable(NegmRoutes.TOPIC_PAGE) { entry ->
                val tag = Uri.decode(entry.arguments?.getString("tag").orEmpty())
                TopicOrAuthorPageScreen(
                    mode = "topic",
                    queryValue = tag,
                    articles = publishedNews,
                    isFollowed = tag in preferences.followedTopics,
                    onToggleFollow = { viewModel.toggleFollowedTopic(tag) },
                    onOpenArticle = openArticle,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(NegmRoutes.AUTHOR_PAGE) { entry ->
                val name = Uri.decode(entry.arguments?.getString("name").orEmpty())
                TopicOrAuthorPageScreen(
                    mode = "author",
                    queryValue = name,
                    articles = publishedNews,
                    isFollowed = name in preferences.followedJournalists,
                    onToggleFollow = { viewModel.toggleFollowedJournalist(name) },
                    onOpenArticle = openArticle,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
    }

    // First-visit NEGM_NES API intro is now rendered as a slim non-blocking banner in topBar (Stage 0.f).

    // Floating notification bubble removed per broadsheet Home redesign; update alert uses dismissible modal below.
    if (publicSettings.latestAppVersionCode > BuildConfig.VERSION_CODE &&
        preferences.dismissedUpdateVersionCode < publicSettings.latestAppVersionCode
    ) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { viewModel.dismissUpdateBanner(publicSettings.latestAppVersionCode) },
            title = {
                Text(
                    if (strings.isEnglish) "App Update Available" else "تحديث جديد متاح لنجم نيوز",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    publicSettings.latestAppUpdateNotes.ifBlank {
                        if (strings.isEnglish) "Version ${publicSettings.latestAppVersionName} is ready with improvements."
                        else "الإصدار ${publicSettings.latestAppVersionName} متاح الآن بتحسينات جديدة."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.dismissUpdateBanner(publicSettings.latestAppVersionCode)
                        if (!ShareHelper.openDownloadUrl(context, publicSettings.latestAppDownloadUrl)) {
                            ShareHelper.openDownloadUrl(context, "https://negmnews.web.app/")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson)
                ) {
                    Text(if (strings.isEnglish) "Download" else "تنزيل التحديث", color = NegmWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissUpdateBanner(publicSettings.latestAppVersionCode) }) {
                    Text(if (strings.isEnglish) "Later" else "إغلاق")
                }
            }
        )
    }
    }

    if (showSignInSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                if (!isSigningInModal) {
                    showSignInSheet = false
                    modalAuthMessage = null
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                NegmBrandLogo()
                Text(
                    text = strings.signInWithGoogle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (strings.isEnglish)
                        "Live reading & 24/7 streams are completely open. Sign in with Google to sync bookmarks, join comments, and unlock the Owner Dashboard."
                    else
                        "التصفح مفتوح بالكامل أونلاين دون قيود. يمنحك تسجيل الدخول الاختياري مزامنة المحفوظات بين أجهزتك، المشاركة بالتعليقات، ودخول لوحة تحكم المالك.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!modalAuthMessage.isNullOrBlank()) {
                    Surface(
                        color = NegmCrimson.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NegmCrimson.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("modal_auth_feedback_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = NegmCrimson,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = modalAuthMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    if (GoogleAuthManager.isCertificateHashErrorMessage(modalAuthMessage)) {
                        ApkFingerprintCopyCard(
                            onCopied = { viewModel.postStatusMessage(it) }
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = {
                        modalAuthMessage = null
                        isSigningInModal = true
                        GoogleAuthManager.signInInteractive(
                            context = context,
                            scope = scope,
                            onAuthSuccess = {
                                isSigningInModal = false
                                showSignInSheet = false
                                modalAuthMessage = null
                                viewModel.ensureAuthSessionSynced()
                                viewModel.postStatusMessage(if (strings.isEnglish) "Welcome to NEGM NEWS" else "مرحباً بك في NEGM NEWS")
                            },
                            onAuthError = { err ->
                                isSigningInModal = false
                                modalAuthMessage = err
                            },
                            onAuthCancelled = { hint ->
                                isSigningInModal = false
                                modalAuthMessage = hint
                                    ?: (if (strings.isEnglish)
                                        "Quick Google Sign-In did not complete. Try browser sign-in below."
                                    else
                                        "لم يكتمل تسجيل الدخول السريع. جرّب «الدخول عبر متصفح Google» بالأسفل.")
                            }
                        )
                    },
                    enabled = !isSigningInModal,
                    colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("modal_google_sign_in_btn")
                ) {
                    if (isSigningInModal) {
                        CircularProgressIndicator(Modifier.size(20.dp), color = NegmWhite, strokeWidth = 2.dp)
                    } else {
                        Text(strings.signInWithGoogle, color = NegmWhite, fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick = {
                        modalAuthMessage = null
                        isSigningInModal = true
                        GoogleAuthManager.signInWithGoogleWebOAuth(
                            context = context,
                            scope = scope,
                            onAuthSuccess = {
                                isSigningInModal = false
                                showSignInSheet = false
                                modalAuthMessage = null
                                viewModel.ensureAuthSessionSynced()
                                viewModel.postStatusMessage(if (strings.isEnglish) "Welcome to NEGM NEWS" else "مرحباً بك في NEGM NEWS")
                            },
                            onAuthError = { err ->
                                isSigningInModal = false
                                modalAuthMessage = err
                            },
                            onAuthCancelled = { hint ->
                                isSigningInModal = false
                                modalAuthMessage = hint
                            }
                        )
                    },
                    enabled = !isSigningInModal,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("modal_google_web_oauth_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenInBrowser,
                        contentDescription = null,
                        tint = NegmCrimson,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(strings.signInWebOAuth, fontWeight = FontWeight.SemiBold)
                }

                TextButton(
                    onClick = {
                        showSignInSheet = false
                        modalAuthMessage = null
                        navController.navigate(NegmRoutes.SETTINGS)
                    },
                    enabled = !isSigningInModal
                ) {
                    Text(
                        if (strings.isEnglish) "Or create an optional Email account in Settings" else "أو إنشاء حساب عادي بالبريد من الإعدادات",
                        color = NegmCrimson,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                TextButton(
                    onClick = {
                        showSignInSheet = false
                        modalAuthMessage = null
                    },
                    enabled = !isSigningInModal
                ) {
                    Text(strings.continueAsGuest, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (facebookPostStudio.article != null) {
        FacebookPostStudioDialog(
            state = facebookPostStudio,
            onHeadlineRegenerate = viewModel::regenerateFacebookPoster,
            onUpdateOptions = viewModel::updatePosterStudioOptions,
            onMediaModeChange = viewModel::setStudioMediaMode,
            onCaptionChange = viewModel::updateFacebookCaption,
            onCopyCaption = { text ->
                ShareHelper.copyPlainText(context, "NEGM NEWS Social Post", text)
                viewModel.postStatusMessage(
                    if (strings.isEnglish) "Post caption copied" else "تم نسخ نص البوست للحافظة"
                )
            },
            onPublishFacebook = { mediaUri, isVideo, caption ->
                facebookPostStudio.article?.let { viewModel.recordArticleShare(it) }
                val openedFbDirect = ShareHelper.sharePosterToFacebook(context, mediaUri, caption, isVideo = isVideo)
                viewModel.closeFacebookPostStudio()
                viewModel.postStatusMessage(
                    if (openedFbDirect) {
                        if (isVideo) {
                            if (strings.isEnglish) "Caption copied & Facebook opened with MP4 video" else "تم نسخ النص وفتح فيسبوك مع الفيديو MP4"
                        } else {
                            if (strings.isEnglish) "Caption copied & Facebook opened with poster" else "تم نسخ النص وفتح فيسبوك مع صورة الخبر"
                        }
                    } else {
                        if (strings.isEnglish) "Caption copied! Choose Facebook from share menu" else "تم نسخ النص! اختر فيسبوك من قائمة المشاركة لإتمام النشر"
                    }
                )
            },
            onPublishTikTok = { mediaUri, isVideo, caption ->
                facebookPostStudio.article?.let { viewModel.recordArticleShare(it) }
                val openedTikTokDirect = ShareHelper.sharePosterToTikTok(context, mediaUri, caption, isVideo = isVideo)
                viewModel.closeFacebookPostStudio()
                viewModel.postStatusMessage(
                    if (openedTikTokDirect) {
                        if (isVideo) {
                            if (strings.isEnglish) "Caption copied & TikTok opened with MP4 Reel" else "تم نسخ النص وفتح تيك توك مع الفيديو MP4"
                        } else {
                            if (strings.isEnglish) "Caption copied & TikTok opened with Reels poster" else "تم نسخ النص وفتح تيك توك مع بوستر الريلز"
                        }
                    } else {
                        if (strings.isEnglish) "Caption copied! Choose TikTok from share menu" else "تم نسخ النص! اختر تيك توك أو الريلز من قائمة المشاركة لإتمام النشر"
                    }
                )
            },
            onPublishWhatsApp = { mediaUri, isVideo, caption ->
                val art = facebookPostStudio.article
                art?.let { viewModel.recordArticleShare(it) }
                if (mediaUri != null) {
                    ShareHelper.shareMediaFileToPlatform(
                        context = context,
                        uri = mediaUri,
                        mimeType = if (isVideo) "video/mp4" else "image/*",
                        caption = caption,
                        targetPackage = "com.whatsapp"
                    )
                } else if (art != null) {
                    ShareHelper.shareArticleToWhatsApp(context, art, strings.isEnglish)
                }
                viewModel.closeFacebookPostStudio()
                viewModel.postStatusMessage(
                    if (strings.isEnglish) "Opening WhatsApp with your story..." else "جاري فتح واتساب لمشاركة الخبر..."
                )
            },
            onDismiss = viewModel::closeFacebookPostStudio
        )
    }

    if (showAiSheet) {
        NegmAiAssistantSheet(
            uiState = aiUiState,
            attachedArticle = aiAttachedArticle,
            analysisMode = aiAnalysisMode,
            onSelectAnalysisMode = viewModel::setAiAnalysisMode,
            onAskPrompt = viewModel::askNegmAi,
            onDetachArticle = viewModel::detachAiArticle,
            onCopyResponse = { text ->
                ShareHelper.copyPlainText(context, "NEGM NEWS AI", text)
                viewModel.postStatusMessage(
                    if (strings.isEnglish) "AI analysis copied" else "تم نسخ التحليل الذكي"
                )
            },
            onDismiss = viewModel::closeAiAssistant
        )
    }
}
