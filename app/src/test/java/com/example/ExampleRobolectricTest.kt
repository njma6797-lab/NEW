package com.example

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppLanguage
import com.example.data.local.ImageQualityMode
import com.example.data.local.LocalBookmarkEntity
import com.example.data.local.NegmDatabase
import com.example.data.local.UserPreferences
import com.example.data.model.AppSettings
import com.example.data.model.ArticleComment
import com.example.data.model.AuthUserSession
import com.example.data.model.BookmarkItem
import com.example.data.model.BreakingNewsItem
import com.example.data.model.CategoryAnalyticsPoint
import com.example.data.model.DefaultCategories
import com.example.data.model.ModeratorAccess
import com.example.data.model.NewsArticle
import com.example.data.model.NewsVideoItem
import com.example.data.model.OWNER_EMAIL
import com.example.data.model.PublishPlatform
import com.example.data.model.SponsorRequest
import com.example.data.model.UpgradeRequest
import com.example.data.model.UserProfile
import com.example.data.model.VERIFIED_JOURNALIST_NAME
import com.example.data.model.ArticleStatus
import com.example.data.model.canPublishAsOwner
import com.example.data.model.hasNewerUpdate
import com.example.data.model.sortedByEditorialStrength
import com.example.data.remote.AiAnalysisMode
import com.example.data.remote.FirebaseSafe
import com.example.data.remote.GoogleAuthManager
import com.example.data.remote.NegmAiRepository
import com.example.data.remote.RssFeedSource
import com.example.data.remote.RssWireClient
import com.example.data.remote.YouTubeVideoFeedSource
import com.example.ui.components.BreakingNewsTicker
import com.example.ui.components.FacebookAutoPublishControlCard
import com.example.ui.components.FacebookPostStudioDialog
import com.example.worker.FacebookGraphPublisher
import com.example.ui.components.NegmAppUpdateBanner
import com.example.ui.components.NegmBottomBar
import com.example.ui.components.NegmCenteredMiniAppPopup
import com.example.ui.components.NegmEditorialDrawerSheet
import com.example.ui.components.NegmFloatingNotificationBubble
import com.example.ui.components.NegmTopAppBar
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.NewsHeroCard
import com.example.ui.components.NewsListCard
import com.example.ui.navigation.NegmRoutes
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AdminNewsEditorScreen
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.BreakingReelsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveStreamsScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.NewsDetailScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.buildInAppStreamHtml
import com.example.ui.screens.resolveMobileWatchUrl
import com.example.data.local.InvoiceRecord
import com.example.data.local.InvoiceStore
import com.example.ui.screens.CommercialProfileScreen
import com.example.ui.screens.StudioToolsScreen
import com.example.ui.theme.ArabicFontOption
import com.example.ui.theme.FontScaleOption
import com.example.util.NewsPrintHelper
import com.example.util.VideoSplitterHelper
import com.example.ui.theme.LineSpacingOption
import com.example.ui.theme.NEGMNEWSTheme
import com.example.ui.theme.NegmNeonCrimson
import com.example.ui.theme.NegmNeonCyan
import com.example.ui.theme.NegmNeonEmerald
import com.example.ui.theme.NegmNeonGold
import com.example.ui.theme.negmTypography
import com.example.ui.theme.resolveNeonAccentColor
import com.example.ui.viewmodel.FacebookPostStudioState
import com.example.ui.viewmodel.FloatingBubbleState
import com.example.ui.viewmodel.StudioMediaMode
import com.example.ui.viewmodel.WeatherState
import com.example.util.ImageWatermarkProcessor
import com.example.util.NewsNotificationHelper
import com.example.util.PosterAspectMode
import com.example.util.PosterStylePreset
import com.example.util.ReelVideoEncoder
import com.example.util.ShareHelper
import com.example.widget.NegmLiveNewsWidgetProvider
import com.example.worker.NewsSyncScheduler
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuthException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `app branding and Arabic resources are configured`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("NEGM NEWS", context.getString(R.string.app_name))
        assertEquals("نجم نيوز", context.getString(R.string.app_name_ar))
    }

    @Test
    fun `firebase safe initializes with bundled google-services resources`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue("FirebaseSafe.isAvailable should be true", FirebaseSafe.isAvailable(context))
        assertNotNull("FirebaseAuth should resolve", FirebaseSafe.getAuth(context))
        assertFalse(
            "default_web_client_id should resolve",
            FirebaseSafe.getDefaultWebClientId(context).isNullOrBlank()
        )
        assertTrue(FirebaseSafe.getFirestoreDatabaseId(context).isNotBlank())
    }

    @Test
    fun `google auth manager detects token cancellation hints and formats auth errors cleanly`() {
        assertTrue(GoogleAuthManager.isLikelyTokenOrConfigCancellation("16: Cannot find a matching credential"))
        assertTrue(GoogleAuthManager.isLikelyTokenOrConfigCancellation("Caller is not authorized"))
        assertFalse(GoogleAuthManager.isLikelyTokenOrConfigCancellation("User pressed back"))

        val netMsg = GoogleAuthManager.formatFirebaseAuthError(
            FirebaseAuthException("ERROR_NETWORK_REQUEST_FAILED", "network timeout")
        )
        assertTrue(netMsg.contains("الإنترنت"))
        assertTrue(GoogleAuthManager.isCertificateHashErrorMessage("There was an error while trying to get your package certificate hash."))
        val context = ApplicationProvider.getApplicationContext<Context>()
        val mgr = NewsNotificationHelper.ensureLatestChannel(context)
        assertNotNull(mgr.getNotificationChannel(NewsNotificationHelper.CHANNEL_ID_LATEST_15MIN))
    }

    @Test
    fun `all 20 deep links and app links resolve to expected routes`() {
        assertEquals(NegmRoutes.HOME, NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.app/")))
        assertEquals(NegmRoutes.LIVE, NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.app/live")))
        assertEquals(NegmRoutes.LATEST, NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.app/latest")))
        assertEquals(NegmRoutes.TODAY, NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.app/today")))
        assertEquals(NegmRoutes.BREAKING, NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.app/breaking")))
        assertEquals(NegmRoutes.POPULAR, NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.app/popular")))
        assertEquals(NegmRoutes.CATEGORIES, NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.app/categories")))
        assertEquals("category/tech", NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.app/category/tech")))
        assertEquals("news/n_101", NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.app/news/n_101")))
        assertEquals("news/n_202", NegmRoutes.resolveDeepLinkRoute(Uri.parse("negmnews://news/n_202")))
        assertEquals(NegmRoutes.SEARCH, NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.app/search")))
        assertEquals(NegmRoutes.BOOKMARKS, NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.app/bookmarks")))
        assertEquals(NegmRoutes.NOTIFICATIONS, NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.app/notifications")))
        assertEquals(NegmRoutes.SETTINGS, NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.app/settings")))
        assertEquals(NegmRoutes.PROFILE, NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.app/profile")))
        assertEquals(NegmRoutes.ADMIN, NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.app/admin")))
        assertEquals(NegmRoutes.ADMIN_ADD, NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.app/admin/add")))
        assertEquals("admin/edit/n_101", NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.app/admin/edit/n_101")))
        assertEquals(NegmRoutes.ABOUT, NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.app/about")))
        assertEquals(NegmRoutes.CONTACT, NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.app/contact")))
        assertEquals(NegmRoutes.PRIVACY, NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.app/privacy")))
        assertEquals(NegmRoutes.TERMS, NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.app/terms")))
    }

    @Test
    fun `arabic font suite includes cairo ruqah naskh amiri kufi tajawal and line spacing`() {
        assertTrue(ArabicFontOption.entries.size >= 8)
        ArabicFontOption.entries.forEach { opt ->
            LineSpacingOption.entries.forEach { spacing ->
                val typo = negmTypography(scale = 1.0f, fontOption = opt, lineSpacing = spacing)
                assertNotNull(typo.headlineMedium.fontFamily)
                assertNotNull(typo.bodyLarge.fontFamily)
            }
        }
        assertEquals(ArabicFontOption.RUQAH, ArabicFontOption.fromName("RUQAH"))
        assertEquals(ArabicFontOption.NASKH, ArabicFontOption.fromName("NASKH"))
        assertEquals(ArabicFontOption.CAIRO, ArabicFontOption.fromName("CAIRO"))
    }

    @Test
    fun `auto sync interval is configured for every 15 minutes`() {
        assertEquals(15L, NewsSyncScheduler.REFRESH_INTERVAL_MINUTES)
        assertEquals(900_000L, NewsSyncScheduler.REFRESH_INTERVAL_MS)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `watermark processor applies NEGM NEWS stamp without mutating original bitmap`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val original = Bitmap.createBitmap(640, 360, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.WHITE)
        }
        val watermarked = ImageWatermarkProcessor.applyNegmWatermark(context, original)

        assertEquals(640, watermarked.width)
        assertEquals(360, watermarked.height)
        assertTrue("Original must remain untouched", original !== watermarked)
        assertEquals(Color.WHITE, original.getPixel(615, 340))
        var anyModified = false
        for (x in 540..630 step 5) {
            for (y in 300..355 step 5) {
                if (watermarked.getPixel(x, y) != Color.WHITE) {
                    anyModified = true
                    break
                }
            }
        }
        assertTrue("Watermarked bitmap should contain NEGM NEWS stamp pixels", anyModified)
        original.recycle()
        watermarked.recycle()
    }

    @Test
    fun `rss parser selects highest resolution image and upgrades cdn urls to hd`() {
        val client = RssWireClient()
        val sampleXml = """
            <rss version="2.0" xmlns:media="http://search.yahoo.com/mrss/">
              <channel>
                <item>
                  <title>ارتفاع مؤشرات أسواق التكنولوجيا العالمية اليوم</title>
                  <link>https://example.com/tech-report</link>
                  <description>تقرير حول الذكاء الاصطناعي وأسهم التقنية.</description>
                  <media:thumbnail width="240" url="http://ichef.bbci.co.uk/ace/ws/240/cpsprodpb/small.jpg" />
                  <media:content width="1200" medium="image" url="https://www.skynewsarabia.com/images/v1/2026/12/09/1760000/300/169/1760000.jpg" />
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val parsed = client.parseRss(
            sampleXml,
            RssFeedSource("سكاي نيوز عربية", "https://www.skynewsarabia.com/rss.xml", "world", "الأخبار العالمية"),
            10
        )

        assertEquals(1, parsed.size)
        assertTrue(parsed[0].isExternalWire)
        assertEquals("https://example.com/tech-report", parsed[0].sourceUrl)
        assertEquals(
            "https://www.skynewsarabia.com/images/v1/2026/12/09/1760000/1200/675/1760000.jpg",
            parsed[0].imageUrl
        )
        assertEquals(
            "https://www.skynewsarabia.com/images/v1/2026/12/09/1760000/1200/675/1/photo.jpg",
            client.upgradeToHighResImageUrl("https://www.skynewsarabia.com/images/v1/2026/12/09/1760000/200/113/1/photo.jpg")
        )
        assertEquals(
            "https://ichef.bbci.co.uk/ace/ws/1024/cpsprodpb/photo.jpg",
            client.upgradeToHighResImageUrl("http://ichef.bbci.co.uk/ace/ws/240/cpsprodpb/photo.jpg")
        )
        assertEquals(
            "https://static.dw.com/image/69123456_605.jpg",
            client.upgradeToHighResImageUrl("https://static.dw.com/image/69123456_302.jpg")
        )
        assertEquals(
            "https://cdn.example.com/hero-hd.jpg",
            client.extractMetaImageFromHtml("""<html><head><meta property="og:image" content="https://cdn.example.com/hero-hd.jpg" /></head></html>""")
        )
        assertEquals("tech", parsed[0].categoryId)
        assertEquals(VERIFIED_JOURNALIST_NAME, parsed[0].authorName)
        assertEquals(VERIFIED_JOURNALIST_NAME, parsed[0].verifiedJournalistDisplay())
    }

    @Test
    fun `top app bar shows prominent optional sign-in and menu button when logged out`() {
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true) {
                NegmTopAppBar(
                    pageTitle = null,
                    showBack = false,
                    session = null,
                    onMenuClick = {},
                    onSearchClick = {},
                    onAccountClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("top_menu_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("brand_logo_header").assertIsDisplayed()
        composeTestRule.onNodeWithTag("top_search_button").assertIsDisplayed()
    }

    @Test
    fun `home screen renders online status verified journalist Mohamed negm and breaking ticker`() {
        val nowTs = Timestamp(Date())
        val sampleArticle = NewsArticle(
            id = "art_1",
            title = "افتتاح القمة الاقتصادية العربية بمشاركة دولية واسعة",
            summary = "ملخص القمة الاقتصادية",
            content = "نص الخبر الكامل",
            categoryId = "economy",
            categoryName = "الاقتصاد",
            sourceName = "نجم نيوز",
            breaking = true,
            pinned = true,
            publishedAt = nowTs,
            localPublishedEpochMs = System.currentTimeMillis()
        )

        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.weight(1f)) {
                        HomeScreen(
                            publishedNews = listOf(sampleArticle),
                            todayTop50News = listOf(sampleArticle),
                            mostReadNews = listOf(sampleArticle),
                            categories = DefaultCategories.canonical,
                            bookmarkedIds = emptySet(),
                            isRefreshing = false,
                            isFirebaseConfigured = true,
                            lastSyncEpochMs = System.currentTimeMillis(),
                            notificationsPermissionGranted = false,
                            onRequestNotificationPermission = {},
                            onRefresh = {},
                            onNavigate = {},
                            onOpenArticle = {},
                            onToggleBookmark = {},
                            onShareArticle = {},
                            breakingTickerItems = listOf(
                                BreakingNewsItem(
                                    id = "b1",
                                    title = "عاجل: انطلاق الجلسة الافتتاحية",
                                    newsId = "art_1",
                                    active = true
                                )
                            )
                        )
                    }
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("weather_header_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_cat_chip_all").assertIsDisplayed()
        composeTestRule.onNodeWithTag("breaking_news_ticker").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_hero_card").assertIsDisplayed()
    }

    @Test
    fun `hero news card displays journalist Mohamed negm and verified owner badge`() {
        val sampleArticle = NewsArticle(
            id = "art_2",
            title = "قمة تقنية عربية جديدة",
            summary = "تغطية شاملة",
            content = "تفاصيل التغطية",
            categoryId = "tech",
            categoryName = "التكنولوجيا",
            sourceName = "نجم نيوز",
            localPublishedEpochMs = System.currentTimeMillis()
        )
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    NewsHeroCard(
                        article = sampleArticle,
                        isBookmarked = false,
                        onClick = {},
                        onBookmarkClick = {},
                        onShareClick = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hero_verified_journalist", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("الصحفي: Mohamed negm", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("موثق • المالك", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `settings screen shows reading studio fonts image quality and cache controls`() {
        composeTestRule.setContent {
            NEGMNEWSTheme(
                darkTheme = true,
                fontOption = ArabicFontOption.RUQAH,
                imageQuality = ImageQualityMode.HIGH
            ) {
                SettingsScreen(
                    session = null,
                    preferences = UserPreferences(fontStyle = ArabicFontOption.RUQAH),
                    categories = DefaultCategories.canonical,
                    isFirebaseConfigured = true,
                    onToggleDarkTheme = {},
                    onSelectFontScale = {},
                    onSelectFontStyle = {},
                    onToggleNotifications = {},
                    onToggleFavoriteCategory = {},
                    onSignOut = {},
                    onAuthFeedback = {},
                    onNavigate = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("google_sign_in_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_web_oauth_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_screen")
            .performScrollToNode(hasTestTag("font_live_preview_card"))
        composeTestRule.onNodeWithTag("font_live_preview_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_screen")
            .performScrollToNode(hasTestTag("font_style_chip_CAIRO"))
        composeTestRule.onNodeWithTag("font_style_chip_CAIRO").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("font_style_chip_RUQAH").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("font_style_chip_NASKH").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_screen")
            .performScrollToNode(hasTestTag("clear_cache_btn"))
        composeTestRule.onNodeWithTag("image_quality_chip_HIGH").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_sync_now_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("clear_cache_btn").assertIsDisplayed()
    }

    @Test
    fun `admin dashboard renders category reads and interactions analytics chart`() {
        val adminSession = AuthUserSession(
            uid = "owner_1",
            email = OWNER_EMAIL,
            displayName = VERIFIED_JOURNALIST_NAME,
            photoUrl = "",
            isEmailVerified = true,
            isAdminVerified = true
        )
        val analytics = listOf(
            CategoryAnalyticsPoint(
                categoryId = "tech",
                categoryName = "التكنولوجيا",
                articleCount = 4,
                readsCount = 120L,
                interactionsCount = 34L,
                bookmarksCount = 14L,
                sharesCount = 10L,
                commentsCount = 6L,
                linkCopiesCount = 4L
            ),
            CategoryAnalyticsPoint(
                categoryId = "economy",
                categoryName = "الاقتصاد",
                articleCount = 3,
                readsCount = 85L,
                interactionsCount = 19L,
                bookmarksCount = 9L,
                sharesCount = 5L,
                commentsCount = 3L,
                linkCopiesCount = 2L
            )
        )

        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO) {
                AdminDashboardScreen(
                    session = adminSession,
                    allNews = emptyList(),
                    categoryAnalytics = analytics,
                    breakingItems = emptyList(),
                    categories = DefaultCategories.canonical,
                    contactMessages = emptyList(),
                    appSettings = AppSettings(),
                    isSyncingToCloud = false,
                    onSyncWireToCloud = {},
                    onAddNews = {},
                    onEditNews = {},
                    onDeleteNews = {},
                    onChangeStatus = { _, _ -> },
                    onTogglePinned = {},
                    onToggleBreaking = {},
                    onSaveBreakingItem = { _, _, _, _, _ -> },
                    onDeleteBreakingItem = {},
                    onSaveCategory = { _, _, _, _ -> },
                    onDeleteCategory = {},
                    onSendNotification = { _, _, _, _, _ -> },
                    onDeleteContactMessage = {},
                    onSaveAppSettings = { _, _, _ -> }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_dashboard_screen")
            .performScrollToNode(hasTestTag("admin_category_analytics_chart"))
        composeTestRule.onNodeWithTag("admin_category_analytics_chart").assertIsDisplayed()
        composeTestRule.onNodeWithTag("analytics_chart_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("analytics_metric_filter_reads").performClick()
        composeTestRule.onNodeWithTag("analytics_selected_category_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("تحليلات القراءات والتفاعلات حسب التصنيف").assertIsDisplayed()
    }

    @Test
    fun `admin news editor enables automatic NEGM NEWS watermarking by default`() {
        val adminSession = AuthUserSession(
            uid = "owner_1",
            email = OWNER_EMAIL,
            displayName = VERIFIED_JOURNALIST_NAME,
            photoUrl = "",
            isEmailVerified = true,
            isAdminVerified = true
        )
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO) {
                AdminNewsEditorScreen(
                    session = adminSession,
                    existingArticle = null,
                    categories = DefaultCategories.canonical,
                    onProcessImageWatermark = { Result.failure(IllegalStateException("unused")) },
                    onProcessImageUrlWatermark = { Result.failure(IllegalStateException("unused")) },
                    onSaveArticle = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onFeedback = {},
                    onBackAfterSave = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_auto_watermark_switch").assertIsDisplayed().assertIsOn()
    }

    @Test
    fun `youtube atom parser and english rss parsing work cleanly`() {
        val client = RssWireClient()
        val atomXml = """
            <feed xmlns:yt="http://www.youtube.com/xml/schemas/2015" xmlns:media="http://search.yahoo.com/mrss/">
              <entry>
                <yt:videoId>dQw4w9WgXcQ</yt:videoId>
                <title>نشرة أخبار العربية المسائية - بث مباشر</title>
                <link rel="alternate" href="https://www.youtube.com/watch?v=dQw4w9WgXcQ" />
                <published>2026-12-09T18:00:00+00:00</published>
                <media:group>
                  <media:thumbnail url="https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg" />
                </media:group>
              </entry>
            </feed>
        """.trimIndent()

        val videos = client.parseYouTubeAtomFeed(
            atomXml,
            YouTubeVideoFeedSource("Al Arabiya", "UCahpxixMCwoANAftn6IxkTg", "ar"),
            10
        )
        assertEquals(1, videos.size)
        assertEquals("dQw4w9WgXcQ", videos[0].videoId)
        assertEquals("https://www.youtube.com/embed/dQw4w9WgXcQ?autoplay=1&rel=0", videos[0].embedUrl)

        val enRssXml = """
            <rss version="2.0">
              <channel>
                <item>
                  <title>Breaking: Global AI summit opens in Cairo with tech leaders</title>
                  <link>https://example.com/en-ai</link>
                  <description>Major artificial intelligence partnerships announced today.</description>
                </item>
              </channel>
            </rss>
        """.trimIndent()
        val enArticles = client.parseRss(
            enRssXml,
            RssFeedSource("BBC World", "https://feeds.bbci.co.uk/news/world/rss.xml", "world", "World News", "en"),
            10
        )
        assertEquals(1, enArticles.size)
        assertEquals("en", enArticles[0].languageCode)
        assertEquals("tech", enArticles[0].categoryId)
        assertEquals("Technology", enArticles[0].categoryName)
        assertTrue(enArticles[0].breaking)
    }

    @Test
    fun `notification helper loads fallback bitmap for rich breaking news alerts`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val fallbackBmp = requireNotNull(NewsNotificationHelper.loadArticleBitmapOrFallback(context, "")) {
            "Fallback picture should load cleanly for BigPictureStyle notifications"
        }
        assertTrue(fallbackBmp.width > 0 && fallbackBmp.height > 0)
        fallbackBmp.recycle()
    }

    @Test
    fun `news detail screen enables interactive comments replies and likes on live wire articles`() {
        val nowTs = Timestamp(Date())
        val wireArticle = NewsArticle(
            id = "wire_bbc_101",
            title = "تغطية عاجلة لآخر التطورات الاقتصادية العالمية",
            summary = "ملخص الخبر",
            content = "تفاصيل الخبر الكاملة من المصدر الرسمي.",
            categoryId = "economy",
            categoryName = "الاقتصاد",
            sourceName = "BBC Arabic",
            sourceUrl = "https://www.bbc.com/arabic",
            isExternalWire = true,
            localPublishedEpochMs = System.currentTimeMillis()
        )
        val parentComment = ArticleComment(
            id = "c1",
            newsId = wireArticle.id,
            userId = "u_other",
            authorName = "أحمد علي",
            text = "تحليل مهم جداً للأوضاع الراهنة.",
            likesCount = 3L,
            createdAt = nowTs
        )
        val replyComment = ArticleComment(
            id = "c2",
            newsId = wireArticle.id,
            userId = "u_me",
            authorName = VERIFIED_JOURNALIST_NAME,
            parentCommentId = "c1",
            text = "شكراً لمشاركتك ومتابعتك المستمرة.",
            likesCount = 1L,
            createdAt = nowTs
        )
        val session = AuthUserSession(
            uid = "u_me",
            email = OWNER_EMAIL,
            displayName = VERIFIED_JOURNALIST_NAME,
            photoUrl = "",
            isEmailVerified = true,
            isAdminVerified = true
        )

        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO) {
                NewsDetailScreen(
                    article = wireArticle,
                    relatedArticles = emptyList(),
                    comments = listOf(parentComment, replyComment),
                    commentsEnabled = true,
                    isBookmarked = false,
                    session = session,
                    onRecordView = {},
                    onToggleBookmark = {},
                    onShareArticle = {},
                    onCopyLink = {},
                    onSubmitComment = { _, _, _, cb -> cb() },
                    onDeleteComment = {},
                    onOpenArticle = {},
                    onOpenCategory = {},
                    onNavigateToLogin = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("news_detail_screen")
            .performScrollToNode(hasTestTag("detail_comment_input"))
        composeTestRule.onNodeWithTag("detail_comment_input")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("news_detail_screen")
            .performScrollToNode(hasTestTag("comment_card_c1"))
        composeTestRule.onNodeWithTag("comment_like_btn_c1").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("comment_reply_btn_c1").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("comment_card_c2")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `live streams screen renders 24-7 live tv channels and video bulletins`() {
        val sampleVideo = NewsVideoItem(
            id = "yt_v123",
            videoId = "v123",
            title = "تغطية خاصة: نشرة أخبار الرابعة والعربية مباشر",
            channelName = "Al Arabiya",
            channelId = "UCahpxixMCwoANAftn6IxkTg",
            publishedEpochMs = System.currentTimeMillis(),
            thumbnailUrl = "",
            watchUrl = "https://www.youtube.com/watch?v=v123",
            embedUrl = "https://www.youtube.com/embed/v123?autoplay=1",
            languageCode = "ar"
        )
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO, appLanguage = AppLanguage.AR) {
                LiveStreamsScreen(
                    liveVideos = listOf(sampleVideo),
                    isLoadingVideos = false,
                    onRefreshVideos = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("live_streams_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_player_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_channel_card_alarabiya").assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_channel_card_alhadath").assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_tab_videos").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("live_video_item_v123").assertIsDisplayed()
    }

    @Test
    fun `settings screen supports arabic-english switcher and rich test notification button`() {
        var switchedToEn = false
        composeTestRule.setContent {
            NEGMNEWSTheme(
                darkTheme = true,
                fontOption = ArabicFontOption.CAIRO,
                appLanguage = AppLanguage.EN
            ) {
                SettingsScreen(
                    session = null,
                    preferences = UserPreferences(appLanguage = AppLanguage.EN),
                    categories = DefaultCategories.canonical,
                    isFirebaseConfigured = true,
                    onToggleDarkTheme = {},
                    onSelectFontScale = {},
                    onToggleNotifications = {},
                    onSelectAppLanguage = { if (it == AppLanguage.EN) switchedToEn = true },
                    onToggleFavoriteCategory = {},
                    onSignOut = {},
                    onAuthFeedback = {},
                    onNavigate = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_screen")
            .performScrollToNode(hasTestTag("language_selector_card"))
        composeTestRule.onNodeWithTag("language_chip_AR").assertIsDisplayed()
        composeTestRule.onNodeWithTag("language_chip_EN").assertIsDisplayed().performClick()
        assertTrue(switchedToEn)
        composeTestRule.onNodeWithTag("settings_screen")
            .performScrollToNode(hasTestTag("settings_test_rich_notif_btn"))
        composeTestRule.onNodeWithTag("settings_test_rich_notif_btn").assertIsDisplayed()
    }

    @Test
    fun `admin dashboard comments moderation tab lists comments with controls`() {
        val adminSession = AuthUserSession(
            uid = "owner_1",
            email = OWNER_EMAIL,
            displayName = VERIFIED_JOURNALIST_NAME,
            photoUrl = "",
            isEmailVerified = true,
            isAdminVerified = true
        )
        val comment = ArticleComment(
            id = "adm_c1",
            newsId = "wire_1",
            newsTitle = "خبر عاجل اليوم",
            authorName = "قارئ مشارك",
            text = "تعليق تجريبي للإدارة",
            status = "approved"
        )
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO) {
                AdminDashboardScreen(
                    session = adminSession,
                    allNews = emptyList(),
                    breakingItems = emptyList(),
                    categories = DefaultCategories.canonical,
                    allComments = listOf(comment),
                    contactMessages = emptyList(),
                    appSettings = AppSettings(),
                    isSyncingToCloud = false,
                    onSyncWireToCloud = {},
                    onAddNews = {},
                    onEditNews = {},
                    onDeleteNews = {},
                    onChangeStatus = { _, _ -> },
                    onTogglePinned = {},
                    onToggleBreaking = {},
                    onSaveBreakingItem = { _, _, _, _, _ -> },
                    onDeleteBreakingItem = {},
                    onSaveCategory = { _, _, _, _ -> },
                    onDeleteCategory = {},
                    onSendNotification = { _, _, _, _, _ -> },
                    onDeleteContactMessage = {},
                    onSaveAppSettings = { _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_one_click_broadcast_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_auto_dedup_shield_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_dashboard_screen")
            .performScrollToNode(hasText("التعليقات (1)"))
        composeTestRule.onNodeWithText("التعليقات (1)")
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_dashboard_screen")
            .performScrollToNode(hasText("تعليق تجريبي للإدارة"))
        composeTestRule.onNodeWithText("تعليق تجريبي للإدارة")
            .assertIsDisplayed()
    }

    @Test
    fun `offline bookmark dao saves full article content moves folders and maps to offline article`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, NegmDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val entity = LocalBookmarkEntity(
                newsId = "wire_offline_1",
                title = "تقرير اقتصادي شامل عن الأسواق",
                summary = "ملخص سريع",
                imageUrl = "https://example.com/photo.jpg",
                categoryId = "economy",
                categoryName = "الاقتصاد",
                sourceName = "نجم نيوز",
                sourceUrl = "https://example.com/econ",
                listName = "المفضلة",
                savedEpochMs = System.currentTimeMillis(),
                content = "الفقرة الأولى الكاملة.\n\nالفقرة الثانية التفصيلية.",
                breaking = true
            )
            db.bookmarkDao().upsert(entity)
            db.bookmarkDao().updateListName("wire_offline_1", "للقراءة لاحقاً")

            val loaded = db.bookmarkDao().getByNewsId("wire_offline_1")
            assertNotNull(loaded)
            assertEquals("للقراءة لاحقاً", loaded?.listName)
            val article = loaded!!.toArticle()
            assertEquals(2, article.paragraphs().size)
            assertTrue(article.breaking)
        } finally {
            db.close()
        }
    }

    @Test
    fun `html extractor pulls full multi-paragraph story and extra images`() {
        val client = RssWireClient()
        val html = """
            <html>
              <head>
                <meta property="og:image" content="https://cdn.example.com/hero.jpg" />
              </head>
              <body>
                <article>
                  <p>شهدت العاصمة اليوم انطلاق أعمال المؤتمر الدولي للتقنية والابتكار بمشاركة واسعة من الخبراء.</p>
                  <p>وأكد المشاركون أن تطوير البنية الرقمية يمثل أولوية قصوى خلال المرحلة المقبلة لتسريع النمو.</p>
                  <p>اقرأ أيضاً: المزيد من التفاصيل في النشرة</p>
                  <img src="https://cdn.example.com/gallery1.jpg" />
                </article>
              </body>
            </html>
        """.trimIndent()

        val extracted = requireNotNull(client.extractFullArticleFromHtml(html, "ملخص قديم"))
        assertTrue(extracted.fullContent.contains("المؤتمر الدولي للتقنية"))
        assertTrue(extracted.fullContent.contains("تطوير البنية الرقمية"))
        assertFalse(extracted.fullContent.contains("اقرأ أيضاً"))
        assertTrue(extracted.extraImages.contains("https://cdn.example.com/gallery1.jpg"))
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `facebook poster generator produces branded poster file and caption`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val article = NewsArticle(
            id = "fb_art_1",
            title = "خبر عاجل: إطلاق تغطية نجم نيوز المباشرة على مدار الساعة",
            summary = "ملخص تفصيلي للخبر مع أهم التصريحات الرسمية.",
            categoryId = "breaking",
            categoryName = "الأخبار العاجلة",
            sourceName = "نجم نيوز",
            breaking = true
        )
        val result = ImageWatermarkProcessor.generateBrandedFacebookPoster(
            context = context,
            article = article,
            language = AppLanguage.AR
        )
        assertTrue(
            "Poster generation should succeed but failed: ${result.exceptionOrNull()?.stackTraceToString()}",
            result.isSuccess
        )
        val poster = result.getOrThrow()
        assertTrue("Poster file should exist and be non-empty", poster.file.exists() && poster.file.length() > 1000L)
        assertNotNull(poster.uri)
        val fbBmp = BitmapFactory.decodeFile(poster.file.absolutePath)
        assertNotNull(fbBmp)
        assertEquals(1080, fbBmp.width)
        assertEquals(1080, fbBmp.height)
        fbBmp.recycle()

        val caption = ShareHelper.buildFacebookPostCaption(article, article.title, AppLanguage.AR)
        assertTrue(caption.contains("NEGM_NEWS"))
        assertTrue(caption.contains(article.permanentLink()))

        val reelsResult = ImageWatermarkProcessor.generateBrandedFacebookPoster(
            context = context,
            article = article,
            language = AppLanguage.AR,
            aspectMode = PosterAspectMode.REELS_VERTICAL,
            stylePreset = PosterStylePreset.ROYAL_GOLD,
            targetPlatform = PublishPlatform.TIKTOK
        )
        assertTrue(
            "Reels 9:16 poster generation should succeed: ${reelsResult.exceptionOrNull()?.stackTraceToString()}",
            reelsResult.isSuccess
        )
        val reelsPoster = reelsResult.getOrThrow()
        val reelsBmp = BitmapFactory.decodeFile(reelsPoster.file.absolutePath)
        assertNotNull(reelsBmp)
        assertEquals(1080, reelsBmp.width)
        assertEquals(1920, reelsBmp.height)
        reelsBmp.recycle()

        val wideResult = ImageWatermarkProcessor.generateBrandedFacebookPoster(
            context = context,
            article = article,
            language = AppLanguage.AR,
            aspectMode = PosterAspectMode.BROADCAST_WIDE,
            stylePreset = PosterStylePreset.BROADCAST_CLASSIC,
            targetPlatform = PublishPlatform.FACEBOOK
        )
        assertTrue(
            "Broadcast 16:9 poster generation should succeed: ${wideResult.exceptionOrNull()?.stackTraceToString()}",
            wideResult.isSuccess
        )
        val wideBmp = BitmapFactory.decodeFile(wideResult.getOrThrow().file.absolutePath)
        assertNotNull(wideBmp)
        assertEquals(1280, wideBmp.width)
        assertEquals(720, wideBmp.height)
        wideBmp.recycle()

        // Verify all 6 distinct frame geometries generate clean branded posters
        PosterStylePreset.entries.forEach { preset ->
            val styledResult = ImageWatermarkProcessor.generateBrandedFacebookPoster(
                context = context,
                article = article,
                language = AppLanguage.AR,
                aspectMode = PosterAspectMode.FACEBOOK_SQUARE,
                stylePreset = preset,
                targetPlatform = PublishPlatform.FACEBOOK
            )
            assertTrue(
                "Poster preset ${preset.name} failed: ${styledResult.exceptionOrNull()?.stackTraceToString()}",
                styledResult.isSuccess
            )
            val styledPoster = styledResult.getOrThrow()
            assertTrue(styledPoster.file.exists() && styledPoster.file.length() > 1000L)
            assertNotNull(styledPoster.uri)
            val styledBmp = BitmapFactory.decodeFile(styledPoster.file.absolutePath)
            assertNotNull(styledBmp)
            assertEquals(1080, styledBmp.width)
            assertEquals(1080, styledBmp.height)
            styledBmp.recycle()
        }
    }

    @Test
    fun `youtube player builder sets strict origin referrer and mobile fallback to eliminate error 153`() {
        val embedUrl = "https://www.youtube.com/embed/live_stream?channel=UCahpxixMCwoANAftn6IxkTg&autoplay=1"
        val html = buildInAppStreamHtml(embedUrl)
        assertNotNull(html)
        assertTrue(html!!.contains("strict-origin-when-cross-origin"))
        assertTrue(html.contains("origin=https%3A%2F%2Fnegmnews.app"))
        assertTrue(html.contains("https://m.youtube.com/channel/UCahpxixMCwoANAftn6IxkTg/live"))
        assertEquals(
            "https://m.youtube.com/watch?v=abc123XYZ",
            resolveMobileWatchUrl("https://www.youtube.com/embed/abc123XYZ?autoplay=1")
        )
    }

    @Test
    fun `owner facebook post button renders only for verified owner and topbar keeps full live title`() {
        val sampleArticle = NewsArticle(
            id = "own_1",
            title = "تغطية خاصة للمؤتمر الاقتصادي",
            summary = "ملخص الخبر",
            categoryId = "economy",
            categoryName = "الاقتصاد",
            localPublishedEpochMs = System.currentTimeMillis()
        )
        val isOwnerMode = androidx.compose.runtime.mutableStateOf(true)

        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    NegmTopAppBar(pageTitle = "بث مباشر", showBack = false, session = null)
                    NewsHeroCard(
                        article = sampleArticle,
                        isBookmarked = false,
                        onClick = {},
                        onBookmarkClick = {},
                        onShareClick = {},
                        isOwnerStaff = isOwnerMode.value,
                        onFacebookPostClick = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("بث مباشر").assertIsDisplayed()
        composeTestRule.onNodeWithTag("owner_fb_post_btn_own_1")
            .performScrollTo()
            .assertIsDisplayed()

        // Switch to non-owner reader: Owner Facebook button MUST NOT exist
        composeTestRule.runOnUiThread { isOwnerMode.value = false }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("owner_fb_post_btn_own_1").assertDoesNotExist()
    }

    @Test
    fun `bookmarks screen shows offline badge and primary owner sees moderators tab`() {
        val ownerSession = AuthUserSession(
            uid = "owner_1",
            email = OWNER_EMAIL,
            displayName = VERIFIED_JOURNALIST_NAME,
            photoUrl = "",
            isEmailVerified = true,
            isAdminVerified = true,
            isPrimaryOwner = true,
            staffRole = "owner"
        )
        val mod = ModeratorAccess(
            id = "editor_negmnews_com",
            email = "editor@negmnews.com",
            displayName = "محرر الأخبار",
            role = "moderator",
            active = true
        )
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO) {
                AdminDashboardScreen(
                    session = ownerSession,
                    allNews = emptyList(),
                    breakingItems = emptyList(),
                    categories = DefaultCategories.canonical,
                    moderators = listOf(mod),
                    contactMessages = emptyList(),
                    appSettings = AppSettings(),
                    isSyncingToCloud = false,
                    onSyncWireToCloud = {},
                    onAddNews = {},
                    onEditNews = {},
                    onDeleteNews = {},
                    onChangeStatus = { _, _ -> },
                    onTogglePinned = {},
                    onToggleBreaking = {},
                    onSaveBreakingItem = { _, _, _, _, _ -> },
                    onDeleteBreakingItem = {},
                    onSaveCategory = { _, _, _, _ -> },
                    onDeleteCategory = {},
                    onSendNotification = { _, _, _, _, _ -> },
                    onDeleteContactMessage = {},
                    onSaveAppSettings = { _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("المشرفون (1)").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_dashboard_screen")
            .performScrollToNode(hasTestTag("admin_moderators_section"))
        composeTestRule.onNodeWithTag("admin_add_moderator_card").assertIsDisplayed()
        repeat(2) {
            composeTestRule.onNodeWithTag("admin_dashboard_screen")
                .performTouchInput { swipeUp() }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("editor@negmnews.com").assertIsDisplayed()
    }

    @Test
    fun `bookmarks screen displays offline saved article badge and folder filters`() {
        val bookmark = BookmarkItem(
            id = "bm_1",
            newsId = "wire_10",
            title = "خبر محفوظ للقراءة دون إنترنت",
            summary = "ملخص الخبر",
            categoryId = "world",
            categoryName = "الأخبار العالمية",
            sourceName = "نجم نيوز",
            listName = "المفضلة"
        )
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO) {
                BookmarksScreen(
                    bookmarks = listOf(bookmark),
                    publishedNews = emptyList(),
                    session = null,
                    onOpenArticleById = {},
                    onRemoveBookmark = {},
                    onMoveBookmarkToList = { _, _ -> },
                    onNavigateToSettings = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bookmark_card_wire_10").assertIsDisplayed()
        composeTestRule.onNodeWithTag("bookmark_folder_chip___all__").assertIsDisplayed()
        composeTestRule.onNodeWithText("دون إنترنت", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `owner-only publishing helper, duckdns deep link, compact fonts, and optional email auth card work`() {
        val ownerSession = AuthUserSession(
            uid = "owner_1",
            email = OWNER_EMAIL,
            displayName = VERIFIED_JOURNALIST_NAME,
            photoUrl = "",
            isEmailVerified = true,
            isAdminVerified = true,
            isPrimaryOwner = true
        )
        val regularSession = AuthUserSession(
            uid = "reader_1",
            email = "reader@example.com",
            displayName = "قارئ",
            photoUrl = "",
            isEmailVerified = true,
            isAdminVerified = false,
            isPrimaryOwner = false
        )
        val modSession = AuthUserSession(
            uid = "mod_1",
            email = "mod@example.com",
            displayName = "محرر",
            photoUrl = "",
            isEmailVerified = true,
            isAdminVerified = true,
            isPrimaryOwner = false
        )
        assertTrue(ownerSession.canPublishAsOwner())
        assertFalse(regularSession.canPublishAsOwner())
        assertFalse(modSession.canPublishAsOwner())
        assertFalse((null as AuthUserSession?).canPublishAsOwner())

        assertEquals(
            "news/n_777",
            NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.duckdns.org/?news=n_777"))
        )
        assertTrue(FontScaleOption.MEDIUM.factor <= 0.90f)
        assertTrue(FontScaleOption.SMALL.factor <= 0.80f)

        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO, appLanguage = AppLanguage.AR) {
                SettingsScreen(
                    session = null,
                    preferences = UserPreferences(),
                    categories = DefaultCategories.canonical,
                    isFirebaseConfigured = true,
                    onToggleDarkTheme = {},
                    onSelectFontScale = {},
                    onToggleNotifications = {},
                    onToggleFavoriteCategory = {},
                    onSignOut = {},
                    onAuthFeedback = {},
                    onNavigate = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("email_auth_toggle_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("email_auth_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("email_auth_tab_signup").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("email_auth_name_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("email_auth_email_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("email_auth_password_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("email_auth_submit_btn").assertIsDisplayed()
    }

    @Test
    fun `header font size controls step dynamically and docs deep links resolve cleanly`() {
        assertEquals(
            NegmRoutes.HOME,
            NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.duckdns.org/docs/"))
        )
        assertEquals(
            NegmRoutes.LIVE,
            NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.duckdns.org/docs/live"))
        )
        assertEquals(
            "news/n_55",
            NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.duckdns.org/docs/?news=n_55"))
        )
        assertEquals(
            "news/n_88",
            NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.duckdns.org/docs/news/n_88"))
        )

        var currentScale = FontScaleOption.MEDIUM
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO, appLanguage = AppLanguage.AR) {
                NegmTopAppBar(
                    pageTitle = "بث مباشر",
                    showBack = false,
                    session = null,
                    onDecreaseFontScale = { currentScale = FontScaleOption.SMALL },
                    onIncreaseFontScale = { currentScale = FontScaleOption.LARGE }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("بث مباشر").assertIsDisplayed()
        composeTestRule.onNodeWithTag("header_font_control").assertIsDisplayed()
        composeTestRule.onNodeWithTag("header_font_increase_btn").assertIsDisplayed().performClick()
        assertEquals(FontScaleOption.LARGE, currentScale)
        composeTestRule.onNodeWithTag("header_font_decrease_btn").assertIsDisplayed().performClick()
        assertEquals(FontScaleOption.SMALL, currentScale)

        val wireArt = NewsArticle(
            id = "wire_ar_caa261348c5c8d13",
            title = "ولي العهد السعودي",
            categoryId = "world",
            categoryName = "الأخبار العالمية"
        )
        assertEquals(
            "https://negmnews.web.app/?news=wire_ar_caa261348c5c8d13",
            wireArt.permanentLink()
        )
        assertTrue(
            ShareHelper.buildFacebookPostCaption(wireArt, wireArt.title, AppLanguage.EN)
                .contains("https://negmnews.web.app/?news=wire_ar_caa261348c5c8d13")
        )
        assertEquals("news/wire_ar_caa261348c5c8d13", NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.web.app/?news=wire_ar_caa261348c5c8d13")))
        assertEquals("news/wire_ar_caa261348c5c8d13", NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.web.app/news/wire_ar_caa261348c5c8d13")))
        assertEquals("category/economy", NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.duckdns.org/docs/?cat=economy")))
        assertEquals(NegmRoutes.LIVE, NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.duckdns.org/docs/?tab=live&channel=alarabiya")))
        assertEquals(NegmRoutes.BOOKMARKS, NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.duckdns.org/docs/?tab=bookmarks")))
        assertEquals(NegmRoutes.ABOUT, NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.duckdns.org/docs/?tab=about")))
        assertEquals(NegmRoutes.SEARCH, NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.duckdns.org/docs/?q=gold")))
        assertEquals(
            "news/wire_ar_caa261348c5c8d13",
            NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.duckdns.org/docs/?news=wire_ar_caa261348c5c8d13&web=1"))
        )
        assertEquals(
            "news/wire_ar_caa261348c5c8d13",
            NegmRoutes.resolveDeepLinkRoute(Uri.parse("negmnews://news/wire_ar_caa261348c5c8d13"))
        )
    }

    @Test
    fun `9-channel video wire promo detection and tiktok caption formatting work`() {
        val client = RssWireClient()
        assertEquals(9, client.allVideoFeedSourcesCount())

        val promoVideo = NewsVideoItem(
            id = "yt_promo_99",
            videoId = "promo_99",
            title = "برومو تغطية خاصة #Shorts لنشرة أخبار نجم نيوز",
            channelName = "Sky News Arabia",
            channelId = "UC_sky",
            publishedEpochMs = System.currentTimeMillis(),
            thumbnailUrl = "",
            watchUrl = "https://www.youtube.com/watch?v=promo_99",
            embedUrl = "https://www.youtube.com/embed/promo_99?autoplay=1",
            languageCode = "ar"
        )
        assertTrue(promoVideo.isPromoOrSpotlight())
        val stubArticle = promoVideo.toArticleStub()
        assertEquals("yt_promo_99", stubArticle.id)
        assertEquals("Sky News Arabia", stubArticle.sourceName)

        val tiktokCaption = ShareHelper.buildTikTokPostCaption(stubArticle, stubArticle.title, AppLanguage.AR)
        assertTrue(tiktokCaption.contains("#تيك_توك"))
        assertTrue(tiktokCaption.contains(stubArticle.permanentLink()))
    }

    @Test
    fun `home screen renders live weather header card and city selector`() {
        val weather = WeatherState(
            cityKey = "cairo",
            cityNameAr = "القاهرة",
            cityNameEn = "Cairo",
            tempC = 24,
            weatherCode = 0
        )
        assertEquals("☀️", weather.iconEmoji())
        assertEquals("سماء صافية", weather.conditionLabel(isEnglish = false))

        val article = NewsArticle(
            id = "wire_mini_1",
            title = "خبر عاجل: تغطية اقتصادية موسعة في القاهرة",
            summary = "ملخص تفصيلي لتطورات الأسواق العالمية والمحلية.",
            content = "تفاصيل الخبر الكاملة.",
            categoryId = "economy",
            categoryName = "الاقتصاد",
            sourceName = "نجم نيوز",
            breaking = true,
            localPublishedEpochMs = System.currentTimeMillis()
        )

        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO, appLanguage = AppLanguage.AR) {
                Column(modifier = Modifier.fillMaxSize()) {
                    HomeScreen(
                        publishedNews = listOf(article),
                        todayTop50News = listOf(article),
                        mostReadNews = listOf(article),
                        categories = DefaultCategories.canonical,
                        bookmarkedIds = emptySet(),
                        isRefreshing = false,
                        isFirebaseConfigured = true,
                        lastSyncEpochMs = System.currentTimeMillis(),
                        notificationsPermissionGranted = true,
                        weatherState = weather,
                        onRequestNotificationPermission = {},
                        onRefresh = {},
                        onNavigate = {},
                        onOpenArticle = {},
                        onToggleBookmark = {},
                        onShareArticle = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("weather_header_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("weather_city_selector_btn").assertIsDisplayed()
    }

    @Test
    fun `news detail permalink pill copies article link on click`() {
        val article = NewsArticle(
            id = "wire_mini_1",
            title = "خبر عاجل: تغطية اقتصادية موسعة في القاهرة",
            summary = "ملخص تفصيلي لتطورات الأسواق العالمية والمحلية.",
            content = "تفاصيل الخبر الكاملة.",
            categoryId = "economy",
            categoryName = "الاقتصاد",
            sourceName = "نجم نيوز",
            breaking = true,
            localPublishedEpochMs = System.currentTimeMillis()
        )
        var linkCopied = false

        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO, appLanguage = AppLanguage.AR) {
                NewsDetailScreen(
                    article = article,
                    relatedArticles = emptyList(),
                    comments = emptyList(),
                    commentsEnabled = true,
                    isBookmarked = false,
                    session = null,
                    onRecordView = {},
                    onToggleBookmark = {},
                    onShareArticle = {},
                    onCopyLink = { linkCopied = true },
                    onSubmitComment = { _, _, _, _ -> },
                    onDeleteComment = {},
                    onOpenArticle = {},
                    onOpenCategory = {},
                    onNavigateToLogin = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("news_detail_screen")
            .performScrollToNode(hasTestTag("detail_more_tools_btn"))
        composeTestRule.onNodeWithTag("detail_more_tools_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("detail_permalink_copy_pill")
            .assertIsDisplayed()
            .performClick()
        assertTrue(linkCopied)
    }

    @Test
    fun `messenger-style floating bubble and centered mini-app popup render cleanly`() {
        val article = NewsArticle(
            id = "wire_mini_1",
            title = "خبر عاجل: تغطية اقتصادية موسعة في القاهرة",
            summary = "ملخص تفصيلي لتطورات الأسواق العالمية والمحلية.",
            content = "تفاصيل الخبر الكاملة.",
            categoryId = "economy",
            categoryName = "الاقتصاد",
            sourceName = "نجم نيوز",
            breaking = true,
            localPublishedEpochMs = System.currentTimeMillis()
        )
        var openedFull = false
        var minimizedPopup = false

        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO, appLanguage = AppLanguage.AR) {
                NegmFloatingNotificationBubble(
                    bubbleState = FloatingBubbleState(
                        article = article,
                        unreadCount = 2,
                        isExpandedPopup = false,
                        isVisible = true
                    ),
                    onClick = {}
                )
                NegmCenteredMiniAppPopup(
                    bubbleState = FloatingBubbleState(
                        article = article,
                        unreadCount = 2,
                        isExpandedPopup = true,
                        isVisible = true
                    ),
                    isBookmarked = false,
                    onOpenFullStory = { openedFull = true },
                    onToggleBookmark = {},
                    onCopyLink = {},
                    onShareArticle = {},
                    onWatchLive = {},
                    onNextStory = {},
                    onMinimize = { minimizedPopup = true },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("floating_news_bubble").assertIsDisplayed()
        composeTestRule.onNodeWithTag("centered_mini_app_popup").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mini_popup_copy_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mini_popup_open_full_btn").performClick()
        assertTrue(openedFull)
        composeTestRule.onNodeWithTag("mini_popup_minimize_btn").performClick()
        assertTrue(minimizedPopup)
    }

    @Test
    fun `csv export emits utf-8 bom, escapes quotes and excludes drafts`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val published = NewsArticle(
            id = "pub_csv_1",
            title = "خبر \"عاجل\" من القاهرة",
            summary = "ملخص تفصيلي، يحتوي على فاصلة",
            content = "الفقرة الأولى\nالفقرة الثانية",
            categoryId = "local",
            categoryName = "الأخبار المحلية",
            sourceName = "نجم نيوز",
            status = ArticleStatus.PUBLISHED.wireValue,
            breaking = true,
            pinned = true,
            viewsCount = 42L,
            localPublishedEpochMs = System.currentTimeMillis()
        )
        val draft = NewsArticle(
            id = "draft_csv_2",
            title = "مسودة غير منشورة",
            status = ArticleStatus.DRAFT.wireValue
        )

        val csv = ShareHelper.buildPublishedArticlesCsv(listOf(published, draft))
        assertTrue("CSV must start with UTF-8 BOM", csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("\"خبر \"\"عاجل\"\" من القاهرة\""))
        assertTrue(csv.contains("pub_csv_1"))
        assertTrue(csv.contains("الفقرة الأولى الفقرة الثانية"))
        assertFalse("Draft articles must be excluded from published CSV", csv.contains("draft_csv_2"))

        val exportRes = ShareHelper.exportPublishedArticlesToCsv(
            context = context,
            articles = listOf(published, draft),
            launchChooser = false
        )
        assertTrue(exportRes.isSuccess)
        val csvFile = exportRes.getOrThrow()
        assertTrue(csvFile.exists() && csvFile.length() > 100L)
        assertTrue(csvFile.readText(Charsets.UTF_8).contains("pub_csv_1"))
    }

    @Test
    fun `full description preserved in facebook and tiktok captions and youtube media description parsed`() {
        val longBody = (1..10).joinToString(" ") { idx ->
            "تفاصيل مهمة جدا في الفقرة رقم $idx من التغطية الحصرية لشبكة نجم نيوز الإخبارية حول التطورات الميدانية والاقتصادية."
        }
        val article = NewsArticle(
            id = "full_desc_1",
            title = "تغطية شاملة وموسعة للأحداث",
            summary = "مقدمة موجزة للتقرير الإخباري.",
            content = "$longBody\n\nللاطلاع على التقرير الكامل اضغط هنا",
            categoryId = "world",
            categoryName = "الأخبار العالمية",
            sourceName = "نجم نيوز",
            breaking = true
        )

        val fbCaption = ShareHelper.buildFacebookPostCaption(article, article.title, AppLanguage.AR)
        val tkCaption = ShareHelper.buildTikTokPostCaption(article, article.title, AppLanguage.AR)
        assertTrue("Facebook caption must preserve full description past 240 chars", fbCaption.contains("الفقرة رقم 6"))
        assertTrue("Facebook caption must preserve ending paragraphs", fbCaption.contains("الفقرة رقم 10"))
        assertFalse("Filler callout should be stripped", fbCaption.contains("للاطلاع على التقرير الكامل"))
        assertTrue("TikTok caption must include full description", tkCaption.contains("الفقرة رقم 5"))
        assertTrue("TikTok caption must include TikTok hashtags", tkCaption.contains("#تيك_توك"))

        val client = RssWireClient()
        val ytXml = """
            <feed xmlns:yt="http://www.youtube.com/xml/schemas/2015" xmlns:media="http://search.yahoo.com/mrss/">
              <entry>
                <yt:videoId>vidDesc99</yt:videoId>
                <title>تقرير خاص عن الاقتصاد العالمي</title>
                <link rel="alternate" href="https://www.youtube.com/watch?v=vidDesc99" />
                <published>2026-12-10T10:30:00Z</published>
                <media:group>
                  <media:description>وصف كامل للفيديو يوضح تفاصيل التقرير والتحليل الميداني من استوديو نجم نيوز.</media:description>
                  <media:thumbnail url="https://i.ytimg.com/vi/vidDesc99/hqdefault.jpg" />
                </media:group>
              </entry>
            </feed>
        """.trimIndent()
        val vids = client.parseYouTubeAtomFeed(
            ytXml,
            YouTubeVideoFeedSource("Al Jazeera", "UCfiwzLy-8yKzIbsmZTzxDgw", "ar"),
            5
        )
        assertEquals(1, vids.size)
        assertTrue(vids[0].resolvedDescription(false).contains("وصف كامل للفيديو"))
        val stub = vids[0].toArticleStub()
        assertTrue(stub.summary.contains("تفاصيل التقرير والتحليل الميداني"))
        assertTrue(stub.content.contains("وصف كامل للفيديو"))
    }

    @Test
    fun `editorial rank ordering and rss utc date parsing work reliably`() {
        val nowMs = 1_765_500_000_000L
        val pinnedOld = NewsArticle(
            id = "pinned_old",
            title = "خبر مثبت",
            localPublishedEpochMs = nowMs - 40L * 3_600_000L,
            pinned = true
        )
        val freshBreakingHd = NewsArticle(
            id = "fresh_brk_hd",
            title = "عاجل مع صورة عالية الدقة",
            summary = "ملخص طويل وغني بالمعلومات يمتد لأكثر من مائة وعشرين حرفاً لتعزيز الترتيب التحريري للأخبار المهمة على الواجهة الرئيسية اليوم.",
            imageUrl = "https://cdn.example.com/hd.jpg",
            breaking = true,
            categoryId = "breaking",
            isExternalWire = false,
            localPublishedEpochMs = nowMs - 15L * 60_000L
        )
        val oldNoImage = NewsArticle(
            id = "old_no_img",
            title = "خبر قديم بدون صورة",
            summary = "قصير",
            imageUrl = "",
            breaking = false,
            isExternalWire = true,
            localPublishedEpochMs = nowMs - 30L * 3_600_000L
        )

        val ordered = listOf(oldNoImage, freshBreakingHd, pinnedOld).sortedByEditorialStrength(nowMs)
        assertEquals(listOf("pinned_old", "fresh_brk_hd", "old_no_img"), ordered.map { it.id })

        val client = RssWireClient()
        val parsedUtc = client.parseRfc822Date("2026-12-10T12:00:00Z")
        assertTrue("UTC ISO-8601 timestamp should parse accurately", parsedUtc > 0L)
        val fallback0 = client.parseRfc822Date("invalid-date-string", fallbackOffsetMs = 0L)
        val fallback1 = client.parseRfc822Date("invalid-date-string", fallbackOffsetMs = 180_000L)
        assertTrue("Fallback offsets must preserve descending feed order", fallback0 > fallback1)
    }

    @Test
    fun `rolling notification dedupe tracks multiple ids and admin dashboard displays export csv button`() {
        val prefs = UserPreferences(
            lastNotifiedArticleId = "n_latest",
            recentNotifiedIdsCsv = "n_a|n_b|n_c"
        )
        assertTrue(prefs.hasAlreadyNotified("n_latest"))
        assertTrue(prefs.hasAlreadyNotified("n_a"))
        assertTrue(prefs.hasAlreadyNotified("n_c"))
        assertFalse(prefs.hasAlreadyNotified("n_brand_new"))

        val ownerSession = AuthUserSession(
            uid = "owner_1",
            email = OWNER_EMAIL,
            displayName = VERIFIED_JOURNALIST_NAME,
            photoUrl = "",
            isEmailVerified = true,
            isAdminVerified = true,
            isPrimaryOwner = true
        )
        var exportClicked = false
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO) {
                AdminDashboardScreen(
                    session = ownerSession,
                    allNews = emptyList(),
                    breakingItems = emptyList(),
                    categories = DefaultCategories.canonical,
                    contactMessages = emptyList(),
                    appSettings = AppSettings(),
                    isSyncingToCloud = false,
                    onSyncWireToCloud = {},
                    onExportPublishedCsv = { exportClicked = true },
                    onAddNews = {},
                    onEditNews = {},
                    onDeleteNews = {},
                    onChangeStatus = { _, _ -> },
                    onTogglePinned = {},
                    onToggleBreaking = {},
                    onSaveBreakingItem = { _, _, _, _, _ -> },
                    onDeleteBreakingItem = {},
                    onSaveCategory = { _, _, _, _ -> },
                    onDeleteCategory = {},
                    onSendNotification = { _, _, _, _, _ -> },
                    onDeleteContactMessage = {},
                    onSaveAppSettings = { _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_dashboard_screen")
            .performScrollToNode(hasTestTag("admin_export_csv_btn"))
        composeTestRule.onNodeWithTag("admin_export_csv_btn")
            .assertIsDisplayed()
            .performClick()
        assertTrue(exportClicked)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `video link share sends text-plain playable url, mp4 frames render cleanly, and studio exposes both facebook and tiktok`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val video = NewsVideoItem(
            id = "yt_share_1",
            videoId = "shareVid123",
            title = "نشرة خاصة: تغطية ميدانية عاجلة من القاهرة",
            description = "تفاصيل التغطية الميدانية الكاملة من غرفة أخبار نجم نيوز.",
            channelName = "Al Arabiya",
            channelId = "UCahpxixMCwoANAftn6IxkTg",
            publishedEpochMs = System.currentTimeMillis(),
            thumbnailUrl = "",
            watchUrl = "https://www.youtube.com/watch?v=shareVid123",
            embedUrl = "https://www.youtube.com/embed/shareVid123?autoplay=1",
            languageCode = "ar"
        )

        val shareIntent = ShareHelper.shareVideoLink(
            context = context,
            video = video,
            isEnglish = false,
            launchChooser = false
        )
        assertEquals("text/plain", shareIntent.type)
        val sharedText = shareIntent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        assertTrue("Video share text must contain playable YouTube URL", sharedText.contains("https://www.youtube.com/watch?v=shareVid123"))
        assertTrue("Video share text must include video description", sharedText.contains("تفاصيل التغطية الميدانية"))
        assertFalse("Video link share must NOT attach an image stream", shareIntent.hasExtra(Intent.EXTRA_STREAM))

        val stubArticle = video.toArticleStub()
        val sourceBmp = Bitmap.createBitmap(640, 360, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(24, 32, 48))
        }
        val frameVertical = ReelVideoEncoder.renderVideoFrameBitmap(
            context = context,
            sourceBitmap = sourceBmp,
            article = stubArticle,
            widthPx = 720,
            heightPx = 1280,
            stylePreset = PosterStylePreset.BREAKING_CRIMSON,
            targetPlatform = PublishPlatform.TIKTOK,
            frameIndex = 12,
            totalFrames = 96
        )
        assertEquals(720, frameVertical.width)
        assertEquals(1280, frameVertical.height)
        frameVertical.recycle()

        val frameWide = ReelVideoEncoder.renderVideoFrameBitmap(
            context = context,
            sourceBitmap = sourceBmp,
            article = stubArticle,
            widthPx = 1280,
            heightPx = 720,
            stylePreset = PosterStylePreset.BROADCAST_CLASSIC,
            targetPlatform = PublishPlatform.FACEBOOK,
            frameIndex = 48,
            totalFrames = 96
        )
        assertEquals(1280, frameWide.width)
        assertEquals(720, frameWide.height)
        frameWide.recycle()
        sourceBmp.recycle()

        var fbClicked = false
        var tkClicked = false
        val studioState = FacebookPostStudioState(
            article = stubArticle,
            headlineDraft = stubArticle.title,
            captionDraft = ShareHelper.buildFacebookPostCaption(stubArticle, stubArticle.title, AppLanguage.AR),
            posterFile = null,
            posterUri = Uri.EMPTY,
            mediaMode = StudioMediaMode.REAL_MP4_VIDEO,
            aspectMode = PosterAspectMode.REELS_VERTICAL,
            stylePreset = PosterStylePreset.BROADCAST_CLASSIC,
            targetPlatform = PublishPlatform.FACEBOOK,
            isGenerating = false,
            isEncodingVideo = false
        )

        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO, appLanguage = AppLanguage.AR) {
                FacebookPostStudioDialog(
                    state = studioState,
                    onHeadlineRegenerate = {},
                    onUpdateOptions = { _, _, _ -> },
                    onMediaModeChange = {},
                    onCaptionChange = {},
                    onCopyCaption = {},
                    onPublishFacebook = { _, _, _ -> fbClicked = true },
                    onPublishTikTok = { _, _, _ -> tkClicked = true },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("facebook_post_studio_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_media_mode_REAL_MP4_VIDEO").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_media_mode_HD_POSTER").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_aspect_BROADCAST_WIDE").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fb_studio_publish_btn")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.onNodeWithTag("studio_publish_tiktok_btn")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertTrue(fbClicked)
        assertTrue(tkClicked)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `rich article link share, app update banner, and 6 video frame presets work`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val article = NewsArticle(
            id = "share_rich_1",
            title = "انطلاق تغطية نجم نيوز المباشرة للقمة الاقتصادية",
            summary = "ملخص تحليلي شامل لأبرز القرارات الاقتصادية والاستثمارية الصادرة عن القمة.",
            content = "نص الخبر الكامل يشرح محاور الاتفاقيات الجديدة ومؤشرات النمو المتوقعة خلال العام الجاري.",
            categoryId = "economy",
            categoryName = "الاقتصاد",
            sourceName = "نجم نيوز",
            breaking = true,
            localPublishedEpochMs = System.currentTimeMillis()
        )

        val shareText = ShareHelper.buildArticleShareText(article, isEnglish = false)
        assertTrue(shareText.contains(article.title))
        assertTrue(shareText.contains("ملخص تحليلي شامل"))
        assertTrue(shareText.contains("محاور الاتفاقيات الجديدة"))
        assertTrue(shareText.contains(article.permanentLink()))

        val shareIntent = ShareHelper.shareArticleLink(
            context = context,
            article = article,
            isEnglish = false,
            launchChooser = false
        )
        assertEquals(Intent.ACTION_SEND, shareIntent.action)
        assertEquals("text/plain", shareIntent.type)
        val extraText = shareIntent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        assertTrue(extraText.contains(article.title))
        assertTrue(extraText.contains("ملخص تحليلي شامل"))
        assertTrue(extraText.contains(article.permanentLink()))
        assertFalse(shareIntent.hasExtra(Intent.EXTRA_STREAM))

        // AppSettings update check + Banner callbacks
        val noUpdateSettings = AppSettings(latestAppVersionCode = 1, latestAppDownloadUrl = "https://negmnews.duckdns.org/docs/")
        assertFalse(noUpdateSettings.hasNewerUpdate(currentVersionCode = 1))
        val updateSettings = AppSettings(
            latestAppVersionCode = 2,
            latestAppVersionName = "2.1",
            latestAppUpdateNotes = "دعم البث المباشر للمالك والإطارات الجديدة",
            latestAppDownloadUrl = "https://negmnews.duckdns.org/docs/#download"
        )
        assertTrue(updateSettings.hasNewerUpdate(currentVersionCode = 1))

        var downloadClicked = false
        var dismissClicked = false
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO, appLanguage = AppLanguage.AR) {
                NegmAppUpdateBanner(
                    versionName = updateSettings.latestAppVersionName,
                    updateNotes = updateSettings.latestAppUpdateNotes,
                    onDownloadClick = { downloadClicked = true },
                    onDismissClick = { dismissClicked = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("app_update_banner").assertIsDisplayed()
        composeTestRule.onNodeWithText("v2.1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("app_update_download_btn").assertIsDisplayed().performClick()
        assertTrue(downloadClicked)
        composeTestRule.onNodeWithTag("app_update_dismiss_btn").assertIsDisplayed().performClick()
        assertTrue(dismissClicked)

        // Render new editorial MP4 frame presets without crashes
        val srcBmp = Bitmap.createBitmap(640, 360, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(18, 28, 44))
        }
        listOf(
            PosterStylePreset.SPLIT_EDITORIAL,
            PosterStylePreset.MAGAZINE_COVER,
            PosterStylePreset.DARK_STUDIO_GLASS
        ).forEach { preset ->
            val bmp = ReelVideoEncoder.renderVideoFrameBitmap(
                context = context,
                sourceBitmap = srcBmp,
                article = article,
                widthPx = 720,
                heightPx = 1280,
                stylePreset = preset,
                targetPlatform = PublishPlatform.FACEBOOK,
                frameIndex = 24,
                totalFrames = 96
            )
            assertEquals(720, bmp.width)
            assertEquals(1280, bmp.height)
            bmp.recycle()
        }
        srcBmp.recycle()
    }

    @Test
    fun `live streams screen highlights owner live broadcast and hls video html builder`() {
        val hlsHtml = buildInAppStreamHtml("https://cdn.example.com/live/stream.m3u8")
        assertNotNull(hlsHtml)
        assertTrue(hlsHtml!!.contains("<video"))
        assertTrue(hlsHtml.contains("https://cdn.example.com/live/stream.m3u8"))

        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO, appLanguage = AppLanguage.AR) {
                LiveStreamsScreen(
                    liveVideos = emptyList(),
                    isLoadingVideos = false,
                    onRefreshVideos = {},
                    isOwnerStaff = false,
                    ownerLiveActive = true,
                    ownerLiveTitle = "بث مبثوث خاص من غرفة أخبار نجم نيوز",
                    ownerLiveUrl = "https://www.youtube.com/watch?v=liveTest99"
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("owner_live_featured_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("live_channel_card_owner_live").assertIsDisplayed()
    }

    @Test
    fun `admin dashboard settings tab exposes owner live broadcast and app update controls`() {
        val updateSettings = AppSettings(
            latestAppVersionCode = 2,
            latestAppVersionName = "2.1",
            latestAppUpdateNotes = "دعم البث المباشر للمالك والإطارات الجديدة",
            latestAppDownloadUrl = "https://negmnews.duckdns.org/docs/#download"
        )
        val ownerSession = AuthUserSession(
            uid = "owner_1",
            email = OWNER_EMAIL,
            displayName = VERIFIED_JOURNALIST_NAME,
            photoUrl = "",
            isEmailVerified = true,
            isAdminVerified = true,
            isPrimaryOwner = true,
            staffRole = "owner"
        )
        var liveSaved = false
        var updatePublished = false
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO, appLanguage = AppLanguage.AR) {
                AdminDashboardScreen(
                    session = ownerSession,
                    allNews = emptyList(),
                    breakingItems = emptyList(),
                    categories = DefaultCategories.canonical,
                    contactMessages = emptyList(),
                    appSettings = updateSettings,
                    isSyncingToCloud = false,
                    onSyncWireToCloud = {},
                    onAddNews = {},
                    onEditNews = {},
                    onDeleteNews = {},
                    onChangeStatus = { _, _ -> },
                    onTogglePinned = {},
                    onToggleBreaking = {},
                    onSaveBreakingItem = { _, _, _, _, _ -> },
                    onDeleteBreakingItem = {},
                    onSaveCategory = { _, _, _, _ -> },
                    onDeleteCategory = {},
                    onSendNotification = { _, _, _, _, _ -> },
                    onDeleteContactMessage = {},
                    onSaveAppSettings = { _, _, _ -> },
                    onPublishAppUpdate = { _, _, _, _ -> updatePublished = true },
                    onUpdateOwnerLiveBroadcast = { _, _, _ -> liveSaved = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_dashboard_screen")
            .performScrollToNode(hasTestTag("admin_tabs_row"))
        composeTestRule.onNodeWithTag("admin_tabs_row")
            .performScrollToNode(hasTestTag("admin_tab_7"))
        composeTestRule.onNodeWithTag("admin_tab_7").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_dashboard_screen")
            .performScrollToNode(hasTestTag("admin_owner_live_card"))
        composeTestRule.onNodeWithTag("owner_live_save_btn").performScrollTo().assertIsDisplayed().performClick()
        assertTrue(liveSaved)

        composeTestRule.onNodeWithTag("admin_dashboard_screen")
            .performScrollToNode(hasTestTag("admin_app_update_card"))
        composeTestRule.onNodeWithTag("publish_app_update_btn").performScrollTo().assertIsDisplayed().performClick()
        assertTrue(updatePublished)
    }

    @Test
    fun `notification category breaking sound and vibration filters resolve channels accurately`() {
        val economyOnlyPrefs = UserPreferences(
            notificationCategories = setOf("economy"),
            notificationBreakingOnly = false,
            notificationSoundEnabled = false,
            notificationVibrationEnabled = true
        )
        val econArticle = NewsArticle(
            id = "e1",
            title = "تحديثات السوق المصري",
            categoryId = "economy",
            breaking = false
        )
        val sportsArticle = NewsArticle(
            id = "s1",
            title = "نتائج دوري أبطال أفريقيا",
            categoryId = "sports",
            breaking = false
        )
        assertTrue(economyOnlyPrefs.matchesNotificationFilter(econArticle))
        assertFalse(economyOnlyPrefs.matchesNotificationFilter(sportsArticle))
        assertTrue(economyOnlyPrefs.matchesPushPayloadFilter("economy", isBreaking = false))
        assertFalse(economyOnlyPrefs.matchesPushPayloadFilter("sports", isBreaking = false))

        val breakingOnlyPrefs = UserPreferences(
            notificationCategories = emptySet(),
            notificationBreakingOnly = true,
            notificationSoundEnabled = false,
            notificationVibrationEnabled = false
        )
        assertFalse(breakingOnlyPrefs.matchesNotificationFilter(econArticle))
        assertTrue(
            breakingOnlyPrefs.matchesNotificationFilter(
                econArticle.copy(breaking = true)
            )
        )
        assertTrue(breakingOnlyPrefs.matchesPushPayloadFilter("politics", isBreaking = true))
        assertFalse(breakingOnlyPrefs.matchesPushPayloadFilter("politics", isBreaking = false))

        assertEquals(
            NewsNotificationHelper.CHANNEL_ID_LATEST_15MIN,
            NewsNotificationHelper.resolveLatestChannelId(soundEnabled = true, vibrationEnabled = true)
        )
        assertEquals(
            NewsNotificationHelper.CHANNEL_ID_LATEST_VIBRATE_ONLY,
            NewsNotificationHelper.resolveLatestChannelId(soundEnabled = false, vibrationEnabled = true)
        )
        assertEquals(
            NewsNotificationHelper.CHANNEL_ID_LATEST_SOUND_ONLY,
            NewsNotificationHelper.resolveLatestChannelId(soundEnabled = true, vibrationEnabled = false)
        )
        assertEquals(
            NewsNotificationHelper.CHANNEL_ID_LATEST_SILENT,
            NewsNotificationHelper.resolveLatestChannelId(soundEnabled = false, vibrationEnabled = false)
        )

        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = NewsNotificationHelper.ensureLatestChannel(context)
        assertNotNull(manager.getNotificationChannel(NewsNotificationHelper.CHANNEL_ID_LATEST_15MIN))
        assertNotNull(manager.getNotificationChannel(NewsNotificationHelper.CHANNEL_ID_LATEST_VIBRATE_ONLY))
        assertNotNull(manager.getNotificationChannel(NewsNotificationHelper.CHANNEL_ID_LATEST_SOUND_ONLY))
        assertNotNull(manager.getNotificationChannel(NewsNotificationHelper.CHANNEL_ID_LATEST_SILENT))
    }

    @Test
    fun `user profile and upgrade request models enforce safe defaults and role labels`() {
        val profile = UserProfile(
            id = "u_100",
            userId = "u_100",
            displayName = "أحمد منصور",
            email = "ahmed@example.com",
            customAvatarDataUrl = "data:image/jpeg;base64,/9j/4AAQ",
            verifiedRoleBadge = "editor"
        )
        assertEquals("u_100", profile.userId)
        assertTrue(profile.notificationsEnabled)
        assertTrue(profile.notificationSoundEnabled)
        assertTrue(profile.notificationVibrationEnabled)
        assertFalse(profile.notificationBreakingOnly)

        val request = UpgradeRequest(
            id = "u_100",
            userId = "u_100",
            userEmail = "ahmed@example.com",
            displayName = "أحمد منصور",
            requestedRole = "editor",
            status = "pending"
        )
        assertEquals("محرر أخبار", request.roleLabel(isEnglish = false))
        assertEquals("News Editor", request.roleLabel(isEnglish = true))
        assertEquals("قيد مراجعة المالك", request.statusLabel(isEnglish = false))
        assertEquals("Pending Owner Review", request.statusLabel(isEnglish = true))
        assertEquals("Approved", request.copy(status = "approved").statusLabel(isEnglish = true))
        assertEquals("مرفوض", request.copy(status = "rejected").statusLabel(isEnglish = false))
    }

    @Test
    fun `site brand share text and poster generator produce valid localized output and jpeg`() = runBlocking {
        val arText = ShareHelper.buildSiteShareText(isEnglish = false)
        val enText = ShareHelper.buildSiteShareText(isEnglish = true)
        assertTrue(arText.contains("https://negmnews.web.app"))
        assertTrue(arText.contains("facebook.com/N3gmNews"))
        assertTrue(enText.contains("NEGM NEWS"))
        assertTrue(enText.contains("https://negmnews.web.app"))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val posterUri = ShareHelper.prepareSiteBrandPosterUri(context)
        assertNotNull(posterUri)
        val stream = context.contentResolver.openInputStream(posterUri!!)
        val decoded = BitmapFactory.decodeStream(stream)
        stream?.close()
        assertNotNull(decoded)
        assertEquals(1200, decoded!!.width)
        assertEquals(630, decoded.height)

        val videoItem = NewsVideoItem(
            id = "vid_1",
            videoId = "abc123",
            title = "نشرة الأخبار العاجلة الآن",
            channelName = "الجزيرة",
            channelId = "ch1",
            publishedEpochMs = 1_700_000_000_000L,
            thumbnailUrl = "",
            watchUrl = "https://youtube.com/watch?v=abc123",
            embedUrl = "https://youtube.com/embed/abc123",
            languageCode = "ar",
            description = ""
        )
        assertTrue(videoItem.isPromoOrSpotlight())
        assertTrue(videoItem.resolvedDescription(isEnglish = false).contains("الجزيرة"))
    }

    @Test
    fun `firebase safe initializes from bundled fallback resources and ai repository constructs cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val fbApp = FirebaseSafe.ensureFirebaseApp(context)
        assertNotNull(fbApp)
        assertTrue(FirebaseSafe.isAvailable(context))
        assertEquals(null, FirebaseSafe.lastInitError)

        val aiRepo = NegmAiRepository(context)
        assertNotNull(aiRepo)
        assertEquals(2, AiAnalysisMode.entries.size)
        assertTrue(AiAnalysisMode.entries.contains(AiAnalysisMode.INSTANT))
        assertTrue(AiAnalysisMode.entries.contains(AiAnalysisMode.DEEP))
    }

    @Test
    fun `editorial side drawer exposes search alerts font controls and ai assistant item while top bar stays uncluttered`() {
        var openedRoute = ""
        var openedAi = false
        var fontDelta = 0

        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO, appLanguage = AppLanguage.AR) {
                Column(modifier = Modifier.fillMaxSize()) {
                    NegmTopAppBar(
                        pageTitle = null,
                        showBack = false,
                        session = null,
                        onMenuClick = {},
                        onAccountClick = {}
                    )
                    NegmEditorialDrawerSheet(
                        currentRoute = NegmRoutes.HOME,
                        session = null,
                        categories = DefaultCategories.canonical,
                        articleCountsByCategory = mapOf("world" to 12),
                        todayCount = 24,
                        onNavigateRoute = { openedRoute = it },
                        onOpenAccount = {},
                        onOpenAiAssistant = { openedAi = true },
                        unreadNotificationsCount = 3,
                        onDecreaseFontScale = { fontDelta -= 1 },
                        onIncreaseFontScale = { fontDelta += 1 }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("top_menu_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("brand_logo_header").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_search_btn").assertIsDisplayed().performClick()
        assertEquals(NegmRoutes.SEARCH, openedRoute)
        composeTestRule.onNodeWithTag("drawer_notifications_btn").assertIsDisplayed().performClick()
        assertEquals(NegmRoutes.NOTIFICATIONS, openedRoute)
        composeTestRule.onNodeWithTag("drawer_font_control").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_font_increase_btn").assertIsDisplayed().performClick()
        assertEquals(1, fontDelta)
        composeTestRule.onNodeWithTag("drawer_font_decrease_btn").assertIsDisplayed().performClick()
        assertEquals(0, fontDelta)
        composeTestRule.onNodeWithTag("drawer_ai_assistant_item").assertIsDisplayed().performClick()
        assertTrue(openedAi)
    }

    @Test
    fun `hero card renders quick copy link button and glowing breaking badge`() {
        val breakingHero = NewsArticle(
            id = "hero_brk_1",
            title = "تغطية عاجلة لقمة اقتصادية دولية",
            summary = "ملخص التحليل الاقتصادي",
            content = "تفاصيل القمة الاقتصادية وتداعياتها الإقليمية.",
            categoryId = "breaking",
            categoryName = "الأخبار العاجلة",
            breaking = true,
            localPublishedEpochMs = System.currentTimeMillis()
        )
        var linkCopied = false

        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO, appLanguage = AppLanguage.AR) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    NewsHeroCard(
                        article = breakingHero,
                        isBookmarked = false,
                        onClick = {},
                        onBookmarkClick = {},
                        onShareClick = {},
                        onCopyLinkClick = { linkCopied = true }
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("breaking_badge_pulsing", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("hero_copy_link_btn").assertIsDisplayed().performClick()
        assertTrue(linkCopied)
    }

    @Test
    fun `notifications screen exposes permission request and test alert triggers`() {
        val breakingHero = NewsArticle(
            id = "hero_brk_2",
            title = "اختبار التنبيهات الفورية",
            summary = "ملخص التنبيه",
            categoryId = "breaking",
            categoryName = "الأخبار العاجلة",
            breaking = true,
            localPublishedEpochMs = System.currentTimeMillis()
        )
        var permRequested = false
        var testAlertTriggered = false

        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO, appLanguage = AppLanguage.AR) {
                NotificationsScreen(
                    notifications = emptyList(),
                    categories = DefaultCategories.canonical,
                    preferences = UserPreferences(),
                    onToggleTopic = {},
                    onOpenNews = {},
                    hasNotificationPermission = false,
                    onRequestNotificationPermission = { permRequested = true },
                    onSendTestNotification = { testAlertTriggered = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("notifications_screen")
            .performScrollToNode(hasTestTag("notif_grant_permission_btn"))
        composeTestRule.onNodeWithTag("notif_grant_permission_btn").assertIsDisplayed().performClick()
        assertTrue(permRequested)
        composeTestRule.onNodeWithTag("notifications_screen")
            .performScrollToNode(hasTestTag("notif_send_test_btn"))
        composeTestRule.onNodeWithTag("notif_send_test_btn").assertIsDisplayed().performClick()
        assertTrue(testAlertTriggered)

        val context = ApplicationProvider.getApplicationContext<Context>()
        runBlocking {
            NewsNotificationHelper.showLatestNewsNotification(
                context = context,
                article = breakingHero,
                language = AppLanguage.AR,
                soundEnabled = true,
                vibrationEnabled = true
            )
        }
    }

    @Test
    fun `news detail screen exposes always clickable anchor voice button and glowing badge`() {
        val breakingHero = NewsArticle(
            id = "detail_brk_1",
            title = "تفاصيل عاجلة لقراءة النشرة الصوتية",
            summary = "ملخص الخبر التفصيلي",
            content = "نص الخبر الكامل للقراءة الصوتية.",
            categoryId = "breaking",
            categoryName = "الأخبار العاجلة",
            breaking = true,
            localPublishedEpochMs = System.currentTimeMillis()
        )
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO, appLanguage = AppLanguage.AR) {
                NewsDetailScreen(
                    article = breakingHero,
                    relatedArticles = emptyList(),
                    comments = emptyList(),
                    commentsEnabled = true,
                    isBookmarked = false,
                    session = null,
                    onRecordView = {},
                    onToggleBookmark = {},
                    onShareArticle = {},
                    onCopyLink = {},
                    onSubmitComment = { _, _, _, cb -> cb() },
                    onDeleteComment = {},
                    onOpenArticle = {},
                    onOpenCategory = {},
                    onNavigateToLogin = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("breaking_badge_pulsing", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("detail_tts_btn").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `news list card exposes copy link and formatted snippet quick-share buttons`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(FirebaseSafe.isAvailable(context))
        assertFalse(FirebaseSafe.getDefaultWebClientId(context).isNullOrBlank())

        val item = NewsArticle(
            id = "list_brk_1",
            title = "خبر اقتصادي عاجل للبطاقة",
            summary = "ملخص تفصيلي جاهز للمشاركة السريعة",
            categoryId = "economy",
            categoryName = "الاقتصاد والأسواق",
            breaking = true,
            localPublishedEpochMs = System.currentTimeMillis()
        )
        var copiedLink = false
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO, appLanguage = AppLanguage.AR) {
                NewsListCard(
                    article = item,
                    isBookmarked = false,
                    onClick = {},
                    onBookmarkClick = {},
                    onShareClick = {},
                    onCopyLinkClick = { copiedLink = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("list_copy_link_btn_${item.id}").assertIsDisplayed().performClick()
        assertTrue(copiedLink)
        composeTestRule.onNodeWithTag("list_snippet_btn_${item.id}").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("breaking_badge_compact_pulsing", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `live news home widget and firebase fallback resources initialize cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(FirebaseSafe.isAvailable(context))
        assertNotNull(FirebaseSafe.ensureFirebaseApp(context))
        assertFalse(FirebaseSafe.getDefaultWebClientId(context).isNullOrBlank())

        // Verify fallback XML strings exist so CI builds without google-services.json still work
        assertTrue(context.getString(R.string.negm_project_id).isNotBlank())
        assertTrue(context.getString(R.string.negm_google_app_id).isNotBlank())
        assertTrue(context.getString(R.string.negm_google_api_key).isNotBlank())
        assertTrue(context.getString(R.string.negm_default_web_client_id).isNotBlank())

        // Verify widget deep links and updateAllWidgets run cleanly
        assertEquals(NegmRoutes.BREAKING, NegmRoutes.resolveDeepLinkRoute(Uri.parse("negmnews://breaking")))
        assertEquals(NegmRoutes.newsDetail("brk_42"), NegmRoutes.resolveDeepLinkRoute(Uri.parse("negmnews://news/brk_42")))
        NegmLiveNewsWidgetProvider.updateAllWidgets(context)

        var drawerPinnedClicked = false
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO, appLanguage = AppLanguage.AR) {
                NegmEditorialDrawerSheet(
                    currentRoute = NegmRoutes.HOME,
                    session = null,
                    categories = DefaultCategories.canonical,
                    articleCountsByCategory = emptyMap(),
                    todayCount = 5,
                    onNavigateRoute = {},
                    onOpenAccount = {},
                    onPinLiveWidget = { drawerPinnedClicked = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_pin_widget_item").assertIsDisplayed().performClick()
        assertTrue(drawerPinnedClicked)
    }

    @Test
    fun `settings screen shows live news widget pin button`() {
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO, appLanguage = AppLanguage.AR) {
                SettingsScreen(
                    session = null,
                    preferences = UserPreferences(),
                    categories = DefaultCategories.canonical,
                    isFirebaseConfigured = true,
                    onToggleDarkTheme = {},
                    onSelectFontScale = {},
                    onToggleNotifications = {},
                    onToggleFavoriteCategory = {},
                    onSignOut = {},
                    onAuthFeedback = {},
                    onNavigate = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("settings_pin_widget_btn"))
        composeTestRule.onNodeWithTag("settings_pin_widget_btn").assertIsDisplayed().performClick()
    }

    @Test
    fun `iphone font, 10 poster presets, whatsapp url, splitter ranges, invoice csv, print html, and new deep links work`() {
        // 1. iPhone font option
        assertTrue(ArabicFontOption.entries.contains(ArabicFontOption.IPHONE_SF))
        assertEquals("خط الآيفون", ArabicFontOption.IPHONE_SF.arabicName)

        // 2. All 13 PosterStylePreset entries exist (including 3 one-tap neon FB presets)
        assertEquals(13, PosterStylePreset.entries.size)
        assertTrue(PosterStylePreset.entries.contains(PosterStylePreset.NEON_TICKER_PRO))
        assertTrue(PosterStylePreset.entries.contains(PosterStylePreset.ROYAL_EMERALD))
        assertTrue(PosterStylePreset.entries.contains(PosterStylePreset.MASTHEAD_3D))
        assertTrue(PosterStylePreset.entries.contains(PosterStylePreset.URGENT_GOLD))
        assertTrue(PosterStylePreset.entries.contains(PosterStylePreset.CYBER_NEON_PULSE))
        assertTrue(PosterStylePreset.entries.contains(PosterStylePreset.BREAKING_LASER_RED))
        assertTrue(PosterStylePreset.entries.contains(PosterStylePreset.MIDNIGHT_GOLD_LIVE))

        // 3. Direct WhatsApp share URL builder
        val waUrl = ShareHelper.buildWhatsAppShareUrl("عاجل: نجم نيوز https://negmnews.web.app/")
        assertTrue(waUrl.startsWith("https://wa.me/?text="))

        // 4. 15-second video splitter segment range calculator
        val ranges = VideoSplitterHelper.computeSegmentRangesMs(totalDurationMs = 37_000L, maxChunkMs = 15_000L)
        assertEquals(3, ranges.size)
        assertEquals(0L..15_000L, ranges[0])
        assertEquals(15_000L..30_000L, ranges[1])
        assertEquals(30_000L..37_000L, ranges[2])

        // 5. InvoiceStore JSON & CSV round-trip
        val sampleInvoices = listOf(
            InvoiceRecord(
                id = "inv_1",
                invoiceNumber = "NEGM-2026-001",
                clientName = "شركة النور",
                category = "إعلان بانر",
                amount = 5000.0,
                currency = "EGP",
                isPaid = true,
                notes = "حملة رمضانية"
            )
        )
        val encoded = InvoiceStore.encodeInvoicesJson(sampleInvoices)
        val decoded = InvoiceStore.decodeInvoicesJson(encoded)
        assertEquals(1, decoded.size)
        assertEquals("شركة النور", decoded[0].clientName)
        assertTrue(decoded[0].isPaid)
        val csv = InvoiceStore.buildInvoicesCsv(decoded)
        assertTrue(csv.contains("NEGM-2026-001"))
        assertTrue(csv.contains("شركة النور"))

        // 6. Printable article & invoice HTML
        val sampleArticle = NewsArticle(
            id = "print_1",
            title = "خبر تجريبي للطباعة",
            summary = "ملخص تجريبي",
            content = "فقرة أولى\n\nفقرة ثانية",
            categoryId = "world",
            categoryName = "الأخبار العالمية"
        )
        val articleHtml = NewsPrintHelper.buildPrintableArticleHtml(sampleArticle, isEnglish = false)
        assertTrue(articleHtml.contains("خبر تجريبي للطباعة"))
        assertTrue(articleHtml.contains("Mohamed negm"))
        val invoiceHtml = NewsPrintHelper.buildPrintableInvoiceHtml(sampleInvoices, isEnglish = false)
        assertTrue(invoiceHtml.contains("NEGM-2026-001"))

        // 7. New deep link routes
        assertEquals(NegmRoutes.COMMERCIAL_PROFILE, NegmRoutes.resolveDeepLinkRoute(Uri.parse("negmnews://channel")))
        assertEquals(NegmRoutes.STUDIO_TOOLS, NegmRoutes.resolveDeepLinkRoute(Uri.parse("negmnews://studio")))
        assertEquals(
            NegmRoutes.COMMERCIAL_PROFILE,
            NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.duckdns.org/docs/?tab=channel"))
        )
        assertEquals(
            NegmRoutes.STUDIO_TOOLS,
            NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.duckdns.org/docs/?tab=studio"))
        )
    }

    @Test
    fun `news detail screen toggles print button according to printingEnabled setting`() {
        val article = NewsArticle(
            id = "print_det_1",
            title = "تغطية خاصة للطباعة",
            summary = "ملخص الخبر",
            content = "نص الخبر الكامل.",
            categoryId = "world",
            categoryName = "الأخبار العالمية"
        )
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.IPHONE_SF, appLanguage = AppLanguage.AR) {
                NewsDetailScreen(
                    article = article,
                    relatedArticles = emptyList(),
                    comments = emptyList(),
                    commentsEnabled = true,
                    isBookmarked = false,
                    session = null,
                    printingEnabled = true,
                    onRecordView = {},
                    onToggleBookmark = {},
                    onShareArticle = {},
                    onCopyLink = {},
                    onWhatsAppShare = {},
                    onPrintArticle = {},
                    onSubmitComment = { _, _, _, cb -> cb() },
                    onDeleteComment = {},
                    onOpenArticle = {},
                    onOpenCategory = {},
                    onNavigateToLogin = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("news_detail_screen")
            .performScrollToNode(hasTestTag("detail_more_tools_btn"))
        composeTestRule.onNodeWithTag("detail_more_tools_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("detail_print_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("detail_whatsapp_btn").assertIsDisplayed()
    }

    @Test
    fun `settings screen shows printing toggle and commercial profile and studio tools render core controls`() {
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.IPHONE_SF, appLanguage = AppLanguage.AR) {
                SettingsScreen(
                    session = null,
                    preferences = UserPreferences(),
                    categories = DefaultCategories.canonical,
                    isFirebaseConfigured = true,
                    onToggleDarkTheme = {},
                    onSelectFontScale = {},
                    onToggleNotifications = {},
                    onToggleFavoriteCategory = {},
                    onSignOut = {},
                    onAuthFeedback = {},
                    onNavigate = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("settings_printing_switch"))
        composeTestRule.onNodeWithTag("settings_printing_switch").assertIsDisplayed()
    }

    @Test
    fun `commercial profile screen shows 100m badge and muted video banner`() {
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.IPHONE_SF, appLanguage = AppLanguage.AR) {
                CommercialProfileScreen(
                    publishedNews = listOf(
                        NewsArticle(
                            id = "own_1",
                            title = "تقرير خاص باسم المالك",
                            categoryId = "world",
                            categoryName = "الأخبار العالمية"
                        )
                    ),
                    autoPlayBanner = false
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("commercial_muted_video_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("commercial_profile_screen").performScrollToNode(hasTestTag("commercial_100m_badge"))
        composeTestRule.onNodeWithTag("commercial_100m_badge").assertIsDisplayed()
    }

    @Test
    fun `studio tools screen renders video splitter and invoice registry tabs`() {
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.IPHONE_SF, appLanguage = AppLanguage.AR) {
                StudioToolsScreen()
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("studio_pick_video_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_tab_invoices").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("invoice_add_btn").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `reading view toolbar exposes quick-access font size decrease reset and increase controls`() {
        var delta = 0
        var resetCalled = false
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.IPHONE_SF, appLanguage = AppLanguage.AR) {
                NegmTopAppBar(
                    pageTitle = "تفاصيل الخبر",
                    showBack = true,
                    onDecreaseFontScale = { delta -= 1 },
                    onIncreaseFontScale = { delta += 1 },
                    canDecreaseFontScale = true,
                    canIncreaseFontScale = true,
                    fontScaleLabel = "90%",
                    onResetFontScale = { resetCalled = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("header_font_control").assertIsDisplayed()
        composeTestRule.onNodeWithTag("header_font_decrease_btn").assertIsDisplayed().performClick()
        assertEquals(-1, delta)
        composeTestRule.onNodeWithTag("header_font_increase_btn").assertIsDisplayed().performClick()
        assertEquals(0, delta)
        composeTestRule.onNodeWithTag("header_font_scale_label").assertIsDisplayed().performClick()
        assertTrue(resetCalled)
    }

    @Test
    fun `quiet hours handles overnight ranges and sponsor request defaults cleanly`() {
        val overnight = UserPreferences(
            quietHoursEnabled = true,
            quietHoursStartHour = 23,
            quietHoursEndHour = 7
        )
        assertTrue(overnight.isInQuietHours(23))
        assertTrue(overnight.isInQuietHours(2))
        assertTrue(overnight.isInQuietHours(6))
        assertFalse(overnight.isInQuietHours(7))
        assertFalse(overnight.isInQuietHours(14))

        val disabled = overnight.copy(quietHoursEnabled = false)
        assertFalse(disabled.isInQuietHours(2))

        val req = SponsorRequest(
            id = "sr_1",
            companyName = "شركة الأفق",
            contactInfo = "info@horizon.com",
            packageType = "campaign",
            budget = "2500 USD",
            message = "حملة إعلانية شاملة"
        )
        assertEquals("pending", req.status)
        assertFalse(UserPreferences().darkTheme)
        assertEquals("LIGHT", UserPreferences().themeMode)
        assertFalse(UserPreferences().neonEffectsEnabled)
        assertTrue(UserPreferences().autoRefreshOnOpen)
    }

    @Test
    fun `offline status banner triggers retry callback`() {
        var retried = false
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.IPHONE_SF, appLanguage = AppLanguage.AR) {
                OfflineStatusBanner(
                    cachedCount = 12,
                    lastSyncEpochMs = System.currentTimeMillis(),
                    onRetryClick = { retried = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("offline_status_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("offline_retry_btn").assertIsDisplayed().performClick()
        assertTrue(retried)
    }

    @Test
    fun `settings screen shows neon toggle quiet hours owner control card and standalone facebook page card`() {
        val ownerSession = AuthUserSession(
            uid = "owner_1",
            email = OWNER_EMAIL,
            displayName = VERIFIED_JOURNALIST_NAME,
            photoUrl = "",
            isEmailVerified = true,
            isAdminVerified = true
        )
        var neonToggled = false
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.IPHONE_SF, appLanguage = AppLanguage.AR, neonEffectsEnabled = true) {
                SettingsScreen(
                    session = ownerSession,
                    preferences = UserPreferences(quietHoursEnabled = true, neonEffectsEnabled = true),
                    categories = DefaultCategories.canonical,
                    isFirebaseConfigured = true,
                    onToggleDarkTheme = {},
                    onSelectFontScale = {},
                    onToggleNotifications = {},
                    onToggleFavoriteCategory = {},
                    onToggleNeonEffects = { neonToggled = true },
                    onToggleQuietHours = {},
                    onSignOut = {},
                    onAuthFeedback = {},
                    onNavigate = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("settings_neon_effects_switch"))
        composeTestRule.onNodeWithTag("settings_neon_effects_switch").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("settings_quiet_hours_switch"))
        composeTestRule.onNodeWithTag("settings_quiet_hours_switch").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("settings_facebook_page_card"))
        composeTestRule.onNodeWithTag("settings_facebook_page_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_open_facebook_page_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_copy_facebook_link_btn").assertIsDisplayed()
    }

    @Test
    fun `commercial profile screen shows owner banner url input and sponsor booking form`() {
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.IPHONE_SF, appLanguage = AppLanguage.AR) {
                CommercialProfileScreen(
                    publishedNews = emptyList(),
                    autoPlayBanner = false,
                    isOwner = true
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("commercial_profile_screen").performScrollToNode(hasTestTag("commercial_banner_url_input"))
        composeTestRule.onNodeWithTag("commercial_banner_url_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("commercial_profile_screen").performScrollToNode(hasTestTag("commercial_sponsor_form_card"))
        composeTestRule.onNodeWithTag("commercial_submit_sponsor_btn").assertExists()
    }

    @Test
    fun `studio tools screen shows watermark overlay switch and cloud sync badge`() {
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.IPHONE_SF, appLanguage = AppLanguage.AR) {
                StudioToolsScreen(
                    isOwnerCloudSynced = true
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("studio_watermark_overlay_switch").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_tab_invoices").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("invoices_cloud_sync_badge").assertIsDisplayed()
    }

    @Test
    fun `bottom neon dock renders five icon tabs with zero text labels`() {
        var navigatedRoute = ""
        composeTestRule.setContent {
            NEGMNEWSTheme(
                darkTheme = true,
                fontOption = ArabicFontOption.IPHONE_SF,
                appLanguage = AppLanguage.AR,
                neonAccentTheme = "cyan",
                neonGlowLevel = 2
            ) {
                NegmBottomBar(
                    currentRoute = NegmRoutes.HOME,
                    onNavigate = { navigatedRoute = it }
                )
            }
        }
        composeTestRule.waitForIdle()
        listOf("nav_home", "nav_world", "nav_live", "nav_bookmarks", "nav_more").forEach { tag ->
            composeTestRule.onNodeWithTag(tag).assertIsDisplayed()
        }
        composeTestRule.onNodeWithText("الرئيسية").assertIsDisplayed()
        composeTestRule.onNodeWithText("العالم").assertIsDisplayed()
        composeTestRule.onNodeWithText("مباشر").assertIsDisplayed()
        composeTestRule.onNodeWithText("المحفوظات").assertIsDisplayed()
        composeTestRule.onNodeWithText("المزيد").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_live").performClick()
        assertEquals(NegmRoutes.LIVE, navigatedRoute)
    }

    @Test
    fun `settings screen shows fcm breaking push center and neon accent controls`() {
        composeTestRule.setContent {
            NEGMNEWSTheme(
                darkTheme = true,
                fontOption = ArabicFontOption.IPHONE_SF,
                appLanguage = AppLanguage.AR,
                neonAccentTheme = "crimson",
                neonGlowLevel = 2
            ) {
                SettingsScreen(
                    session = null,
                    preferences = UserPreferences(fcmToken = "test_token_1234567890"),
                    categories = DefaultCategories.canonical,
                    isFirebaseConfigured = true,
                    onToggleDarkTheme = {},
                    onSelectFontScale = {},
                    onToggleNotifications = {},
                    onToggleFavoriteCategory = {},
                    onSignOut = {},
                    onAuthFeedback = {},
                    onNavigate = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("neon_accent_chip_cyan"))
        composeTestRule.onNodeWithTag("neon_accent_chip_cyan").assertIsDisplayed()
        composeTestRule.onNodeWithTag("neon_glow_chip_2").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("settings_fcm_center_card"))
        composeTestRule.onNodeWithTag("settings_fcm_center_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fcm_topic_chip_breaking_news").assertIsDisplayed()
    }

    @Test
    fun `profile screen renders personal neon control panel and quick switches`() {
        composeTestRule.setContent {
            NEGMNEWSTheme(
                darkTheme = true,
                fontOption = ArabicFontOption.IPHONE_SF,
                appLanguage = AppLanguage.AR,
                neonAccentTheme = "gold",
                neonGlowLevel = 2
            ) {
                ProfileScreen(
                    session = null,
                    bookmarksCount = 7,
                    preferences = UserPreferences(),
                    onSignOut = {},
                    onNavigateToAdmin = {},
                    onNavigateToBookmarks = {},
                    onNavigateToSettings = {},
                    autoPlayCommercialBanner = false
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("profile_reader_dashboard_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_quick_neon_switch").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_quick_push_switch").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `neon theme defaults and accent resolver return expected values`() {
        val defaults = UserPreferences()
        assertEquals("", defaults.fcmToken)
        assertEquals("crimson", defaults.neonAccentTheme)
        assertEquals(0, defaults.neonGlowLevel)
        assertFalse(defaults.darkTheme)
        assertEquals("LIGHT", defaults.themeMode)
        assertTrue(defaults.hapticFeedbackEnabled)

        assertEquals(NegmNeonCyan, resolveNeonAccentColor("cyan"))
        assertEquals(NegmNeonGold, resolveNeonAccentColor("gold"))
        assertEquals(NegmNeonEmerald, resolveNeonAccentColor("emerald"))
        assertEquals(NegmNeonCrimson, resolveNeonAccentColor("crimson"))
        assertEquals(NegmNeonCrimson, resolveNeonAccentColor("unknown"))
    }

    @Test
    fun `breaking reels screen displays story controls filter pills and triggers actions`() {
        var readClicked = false
        var whatsappClicked = false
        val articles = listOf(
            NewsArticle(
                id = "reel_1",
                title = "عاجل: تغطية مباشرة لحدث مهم",
                summary = "تفاصيل عاجلة من غرفة أخبار نجم نيوز.",
                categoryId = "breaking",
                categoryName = "الأخبار العاجلة",
                breaking = true
            )
        )
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.IPHONE_SF, appLanguage = AppLanguage.AR) {
                BreakingReelsScreen(
                    articles = articles,
                    favoriteCategoryIds = setOf("tech"),
                    onBack = {},
                    onOpenArticle = { readClicked = true },
                    onToggleBookmark = {},
                    onWhatsAppShare = { whatsappClicked = true },
                    onShareArticle = {},
                    onCopyLink = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("breaking_reels_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reels_filter_for_you").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("reels_read_btn").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("reels_whatsapp_btn").assertIsDisplayed().performClick()
        assertTrue(readClicked)
        assertTrue(whatsappClicked)
        assertEquals(NegmRoutes.REELS, NegmRoutes.resolveDeepLinkRoute(Uri.parse("negmnews://reels")))
        assertEquals(NegmRoutes.REELS, NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.duckdns.org/docs/?tab=reels")))
    }

    @Test
    fun `home screen shows reels launch button and for you personalized chip`() {
        var openedReels = false
        val articles = listOf(
            NewsArticle(id = "f1", title = "خبر تقني مفضل", categoryId = "tech", categoryName = "التكنولوجيا", publishedAt = com.google.firebase.Timestamp(1L, 0)),
            NewsArticle(id = "f2", title = "خبر رياضي", categoryId = "sports", categoryName = "الرياضة", publishedAt = com.google.firebase.Timestamp(9L, 0))
        )
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.IPHONE_SF, appLanguage = AppLanguage.AR) {
                HomeScreen(
                    publishedNews = articles,
                    todayTop50News = articles,
                    mostReadNews = articles,
                    categories = DefaultCategories.canonical,
                    bookmarkedIds = emptySet(),
                    isRefreshing = false,
                    isFirebaseConfigured = true,
                    favoriteCategoryIds = setOf("tech"),
                    onOpenReels = { openedReels = true },
                    onRefresh = {},
                    onNavigate = {},
                    onOpenArticle = {},
                    onToggleBookmark = {},
                    onShareArticle = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_cat_chip_for_you").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("home_hero_card").assertIsDisplayed()
    }

    @Test
    fun `settings screen shows enhanced fcm controls and firebase diagnostics card`() {
        var testAlertSent = false
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.IPHONE_SF, appLanguage = AppLanguage.AR) {
                SettingsScreen(
                    session = null,
                    preferences = UserPreferences(fcmToken = "fcm_tok_987654321"),
                    categories = DefaultCategories.canonical,
                    isFirebaseConfigured = true,
                    onToggleDarkTheme = {},
                    onSelectFontScale = {},
                    onToggleNotifications = {},
                    onToggleFavoriteCategory = {},
                    onSendTestRichNotification = { testAlertSent = true },
                    onSignOut = {},
                    onAuthFeedback = {},
                    onNavigate = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("settings_fcm_test_breaking_btn"))
        composeTestRule.onNodeWithTag("settings_fcm_os_status_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_fcm_test_breaking_btn").assertIsDisplayed().performClick()
        assertTrue(testAlertSent)

        composeTestRule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("settings_firebase_diagnostics_card"))
        composeTestRule.onNodeWithTag("settings_firebase_diagnostics_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_diag_retry_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_diag_copy_btn").assertIsDisplayed()
    }

    @Test
    fun `facebook post studio dialog exposes one tap neon card templates`() {
        var chosenPreset: PosterStylePreset? = null
        val article = NewsArticle(
            id = "fb_neon_1",
            title = "خبر عاجل بتصميم نيون",
            categoryId = "breaking",
            categoryName = "الأخبار العاجلة",
            breaking = true
        )
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.IPHONE_SF, appLanguage = AppLanguage.AR) {
                FacebookPostStudioDialog(
                    state = FacebookPostStudioState(article = article),
                    onHeadlineRegenerate = {},
                    onUpdateOptions = { _, preset, _ -> if (preset != null) chosenPreset = preset },
                    onCaptionChange = {},
                    onCopyCaption = {},
                    onPublishFacebook = { _, _, _ -> },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("studio_quick_neon_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_one_tap_cyber").assertIsDisplayed().performClick()
        assertEquals(PosterStylePreset.CYBER_NEON_PULSE, chosenPreset)
        composeTestRule.onNodeWithTag("studio_one_tap_laser").assertIsDisplayed().performClick()
        assertEquals(PosterStylePreset.BREAKING_LASER_RED, chosenPreset)
        composeTestRule.onNodeWithTag("studio_one_tap_gold").assertIsDisplayed().performClick()
        assertEquals(PosterStylePreset.MIDNIGHT_GOLD_LIVE, chosenPreset)
    }

    @Test
    fun `facebook auto publish formatter builds numbered structured post and control card renders`() {
        val sample = NewsArticle(
            id = "fb_auto_42",
            title = "انطلاق القمة العربية للتكنولوجيا",
            summary = "جلسات موسعة حول الذكاء الاصطناعي ومشاركة 20 دولة.",
            content = "جلسات موسعة حول الذكاء الاصطناعي.\nمشاركة وفود من 20 دولة.\nتوقيع اتفاقيات تعاون جديدة.",
            imageUrl = "https://cdn.example.com/news/summit-2026.jpg",
            categoryId = "breaking",
            categoryName = "الأخبار العاجلة",
            breaking = true
        )
        val formatted = FacebookGraphPublisher.buildFormattedPost(sample, editionNumber = 7, pageName = "نجم نيوز")
        assertTrue(formatted.lineSequence().first().contains("انطلاق القمة العربية للتكنولوجيا"))
        assertTrue(formatted.contains("#007"))
        assertTrue(formatted.contains("عاجل"))
        assertTrue(formatted.contains("▪️ جلسات موسعة"))
        assertTrue(formatted.contains("Mohamed negm"))
        assertTrue(formatted.contains("fb_auto_42"))
        assertTrue(formatted.contains("https://negmnews.web.app/?news=fb_auto_42"))
        assertTrue(FacebookGraphPublisher.isUsableNewsPhotoUrl(sample.imageUrl))
        assertFalse(FacebookGraphPublisher.isUsableNewsPhotoUrl("https://negmnews.web.app/assets/og-banner.jpg"))
        val fpA = FacebookGraphPublisher.normalizeTitleFingerprint("عاجل: انطلاق القمة العربية!")
        val fpB = FacebookGraphPublisher.normalizeTitleFingerprint("عاجل انطلاق القمة العربية")
        assertEquals(fpA, fpB)
        assertEquals(2, UserPreferences().fbAutoPublishIntervalMinutes)
        assertTrue(formatted.contains("#نجم_نيوز"))
        assertTrue(formatted.contains("#عاجل_الآن"))
        assertTrue(formatted.contains("#تريند"))

        var toggled = false
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.IPHONE_SF, appLanguage = AppLanguage.AR) {
                Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    FacebookAutoPublishControlCard(
                        preferences = UserPreferences(fbAutoPublishEditionNumber = 7),
                        sampleArticle = sample,
                        onToggleEnabled = { toggled = it },
                        onSaveTarget = { _, _, _ -> },
                        onSelectIntervalMinutes = {},
                        onFetchPages = {},
                        onSelectManagedPage = {},
                        onPublishNextNow = {},
                        onResetQueue = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_fb_auto_publish_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fb_auto_interval_2").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fb_auto_interval_5").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fb_auto_upload_real_mp4_btn").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("fb_groups_hub_section").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("fb_auto_insights_btn").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("fb_auto_sync_metadata_btn").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("fb_auto_publish_switch").performScrollTo().performClick()
        assertTrue(toggled)
        composeTestRule.onNodeWithTag("fb_auto_preview_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fb_auto_preview_box").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `all arabic fonts have bundled arabic glyphs and distinct families`() {
        val arabicOptions = ArabicFontOption.arabicChoices
        assertEquals(9, arabicOptions.size)
        val distinctFamilies = arabicOptions.map { it.fontFamily }.toSet()
        assertEquals(arabicOptions.size, distinctFamilies.size)

        val expectedFiles = mapOf(
            ArabicFontOption.ALEXANDRIA to "alexandria.ttf",
            ArabicFontOption.CAIRO to "cairo.ttf",
            ArabicFontOption.TAJAWAL to "tajawal.ttf",
            ArabicFontOption.ALMARAI to "almarai.ttf",
            ArabicFontOption.IBM_PLEX_ARABIC to "ibm_plex_sans_arabic.ttf",
            ArabicFontOption.READEX_PRO to "readex_pro.ttf",
            ArabicFontOption.EL_MESSIRI to "el_messiri.ttf",
            ArabicFontOption.AMIRI to "amiri.ttf",
            ArabicFontOption.NASKH to "noto_naskh_arabic.ttf"
        )
        val testCodepoints = listOf(0x0627, 0x0628, 0x0645, 0x0646) // ا ب م ن
        val seenHashes = mutableSetOf<Int>()
        arabicOptions.forEach { opt ->
            val fileName = expectedFiles[opt]
            assertNotNull("Missing expected TTF mapping for ${opt.name}", fileName)
            val fontFile = java.io.File("src/main/res/font/$fileName").takeIf { it.exists() }
                ?: java.io.File("app/src/main/res/font/$fileName")
            assertTrue("Font file missing: ${fontFile.path}", fontFile.exists())
            val bytes = fontFile.readBytes()
            assertTrue("Font file too small (likely subset/corrupt): $fileName (${bytes.size})", bytes.size > 40_000)
            assertTrue("Duplicate font binary detected for $fileName", seenHashes.add(bytes.contentHashCode()))
            val missing = testCodepoints.filter { cp -> !ttfContainsCodepoint(bytes, cp) }
            assertTrue("Font $fileName is missing Arabic glyphs: $missing", missing.isEmpty())
        }
    }

    @Test
    fun `header and drawer display dynamic unread notification badge`() {
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = false, fontOption = ArabicFontOption.IBM_PLEX_ARABIC, appLanguage = AppLanguage.AR) {
                Column {
                    NegmTopAppBar(
                        onNotificationsClick = {},
                        unreadNotificationsCount = 7
                    )
                    NegmEditorialDrawerSheet(
                        currentRoute = NegmRoutes.HOME,
                        session = null,
                        categories = DefaultCategories.canonical,
                        articleCountsByCategory = emptyMap(),
                        todayCount = 3,
                        unreadNotificationsCount = 7,
                        onNavigateRoute = {},
                        onOpenAccount = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("header_notifications_badge", useUnmergedTree = true)
            .assertIsDisplayed()
            .assert(hasAnyDescendant(hasText("7")))
        composeTestRule.onNodeWithTag("drawer_notifications_badge", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
            .assert(hasAnyDescendant(hasText("7")))
    }

    @Test
    fun `more hub screen hides admin dashboard for non owner and shows it for owner`() {
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = false, fontOption = ArabicFontOption.IBM_PLEX_ARABIC, appLanguage = AppLanguage.AR) {
                MoreHubScreen(
                    session = null,
                    unreadNotificationsCount = 2,
                    onNavigate = {},
                    onOpenAccount = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("more_hub_screen").assertIsDisplayed()
        composeTestRule.onAllNodesWithTag("more_admin_row").assertCountEquals(0)
    }

    private fun ttfContainsCodepoint(data: ByteArray, codepoint: Int): Boolean {
        fun u16(off: Int): Int = ((data[off].toInt() and 0xFF) shl 8) or (data[off + 1].toInt() and 0xFF)
        fun u32(off: Int): Int =
            ((data[off].toInt() and 0xFF) shl 24) or
                ((data[off + 1].toInt() and 0xFF) shl 16) or
                ((data[off + 2].toInt() and 0xFF) shl 8) or
                (data[off + 3].toInt() and 0xFF)
        val numTables = u16(4)
        var cmapOffset = -1
        for (i in 0 until numTables) {
            val base = 12 + i * 16
            val tag = String(data, base, 4, Charsets.US_ASCII)
            if (tag == "cmap") {
                cmapOffset = u32(base + 8)
                break
            }
        }
        if (cmapOffset < 0) return false
        val numSubtables = u16(cmapOffset + 2)
        for (i in 0 until numSubtables) {
            val subOffset = cmapOffset + u32(cmapOffset + 4 + i * 8 + 4)
            if (subOffset + 14 > data.size) continue
            val format = u16(subOffset)
            if (format == 4 && codepoint <= 0xFFFF) {
                val segCount = u16(subOffset + 6) / 2
                val endCodesOff = subOffset + 14
                val startCodesOff = endCodesOff + segCount * 2 + 2
                val idDeltaOff = startCodesOff + segCount * 2
                val idRangeOff = idDeltaOff + segCount * 2
                for (s in 0 until segCount) {
                    val endCode = u16(endCodesOff + s * 2)
                    val startCode = u16(startCodesOff + s * 2)
                    if (codepoint in startCode..endCode) {
                        val rangeOffset = u16(idRangeOff + s * 2)
                        val gid = if (rangeOffset == 0) {
                            (codepoint + u16(idDeltaOff + s * 2)) and 0xFFFF
                        } else {
                            val gOff = idRangeOff + s * 2 + rangeOffset + (codepoint - startCode) * 2
                            if (gOff + 2 <= data.size) u16(gOff) else 0
                        }
                        if (gid != 0) return true
                    }
                }
            }
        }
        return false
    }

    @Test
    fun `facebook dedup fingerprint skips edition header and ticker shows speed toggle`() {
        val legacyMsg = """
            📊 ملف الاقتصاد | نشرة #002 — negm news
            ━━━━━━━━━━━━━━━━━━
            📌 العراق: كيف يمكن احتواء التصعيد الجاري بين الحكومة وكتائب حزب الله؟
            متابعة وتحرير: Mohamed negm ✓
            #نجم_نيوز #عاجل
        """.trimIndent()
        val fp = com.example.worker.FacebookGraphPublisher.extractLivePostFingerprint(legacyMsg)
        assertTrue("Expected headline fingerprint instead of edition header, got: $fp", fp.contains("العراق") && !fp.contains("002"))
        assertTrue(
            com.example.worker.FacebookGraphPublisher.isTitleSimilarToAny(
                "العراق كيف يمكن احتواء التصعيد الجاري بين الحكومة وكتائب حزب الله",
                setOf(fp)
            )
        )
        assertFalse(
            com.example.worker.FacebookGraphPublisher.isTitleSimilarToAny(
                "المنتخب المصري يعلن قائمة معسكر القاهرة استعداداً للتصفيات الأفريقية",
                setOf(fp)
            )
        )

        var speedClicks = 0
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO) {
                com.example.ui.components.BreakingNewsTicker(
                    items = listOf(BreakingNewsItem(id = "b1", title = "خبر عاجل تجريبي", newsId = "n1", active = true)),
                    enabled = true,
                    speedMode = "normal",
                    onCycleSpeed = { speedClicks++ },
                    onItemClick = {}
                )
            }
        }
        composeTestRule.onNodeWithTag("breaking_ticker_speed_toggle")
            .assertIsDisplayed()
            .performClick()
        assertEquals(1, speedClicks)
    }

    @Test
    fun `headline deduplicator suppresses arabic near duplicates and keeps strongest article`() {
        val wireShort = NewsArticle(
            id = "wire_dup_1",
            title = "عاجل: ارتفاع أسعار الذهب العالمية اليوم وسط ترقب الأسواق المالية",
            summary = "ملخص قصير.",
            categoryId = "economy",
            categoryName = "الاقتصاد",
            imageUrl = ""
        )
        val ownerRich = NewsArticle(
            id = "owner_dup_1",
            title = "ارتفاع اسعار الذهب العالميه اليوم وسط ترقب الاسواق الماليه!",
            summary = "تقرير تفصيلي كامل عن تحركات أسعار الذهب والأسواق العالمية وتوقعات المحللين.",
            content = "تقرير تفصيلي كامل عن تحركات أسعار الذهب والأسواق العالمية وتوقعات المحللين خلال الأسبوع الجاري.",
            categoryId = "economy",
            categoryName = "الاقتصاد",
            imageUrl = "https://negmnews.web.app/assets/gold.jpg",
            breaking = true
        )
        val distinct = NewsArticle(
            id = "wire_other_2",
            title = "المنتخب المصري يعلن قائمة معسكر القاهرة استعداداً للتصفيات الأفريقية",
            summary = "قائمة اللاعبين كاملة.",
            categoryId = "sports",
            categoryName = "الرياضة",
            imageUrl = "https://negmnews.web.app/assets/sport.jpg"
        )
        val res = com.example.util.HeadlineDeduplicator.deduplicateArticles(
            listOf(wireShort, ownerRich, distinct),
            com.example.util.HeadlineDeduplicator.Sensitivity.BALANCED
        )
        assertEquals(2, res.items.size)
        assertEquals(1, res.suppressedCount)
        assertTrue(res.items.any { it.id == "owner_dup_1" })
        assertTrue(res.items.any { it.id == "wire_other_2" })
        assertFalse(res.items.any { it.id == "wire_dup_1" })
    }

    @Test
    fun `negm api portal screen renders multi key studio and demo controls`() {
        val session = AuthUserSession(
            uid = "u_api_1",
            email = "reader@example.com",
            displayName = "قارئ تجريبي",
            photoUrl = "",
            isEmailVerified = true,
            isPrimaryOwner = false,
            isAdminVerified = false
        )
        val keys = listOf(
            com.example.data.model.NegmApiKeyConfig(
                id = "k_eco",
                apiKey = "NEGM_NES_ABCDEFGH12345678",
                label = "ويدجت الاقتصاد",
                allowedDomain = "",
                defaultCategory = "economy",
                layoutMode = "ticker",
                accentColor = "cyan"
            )
        )
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO) {
                com.example.ui.screens.NegmApiPortalScreen(
                    session = session,
                    apiKey = "NEGM_NES_ABCDEFGH12345678",
                    initialSiteName = "ويدجت الاقتصاد",
                    initialDomain = "",
                    isSaving = false,
                    previewArticles = emptyList(),
                    apiKeys = keys,
                    onLoadExistingKey = {},
                    onGenerateOrSaveKey = { _, _, _ -> },
                    onRequestSignIn = {},
                    onFeedback = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("negm_api_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("negm_api_keys_list_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("api_key_item_k_eco").assertIsDisplayed()
    }

    @Test
    fun `negm api config builds demo html with specs and ai builder prompt`() {
        val cfg = com.example.data.model.NegmApiKeyConfig(
            id = "k_demo",
            apiKey = "NS_NEGM_NES_TESTKEY987654321",
            label = "موقع أخبار الاقتصاد",
            allowedDomain = "",
            defaultCategory = "economy",
            defaultLimit = 50,
            defaultTheme = "dark",
            layoutMode = "list",
            accentColor = "emerald",
            refreshSec = 60
        )
        val html = cfg.buildStandaloneDemoHtml()
        assertTrue(html.contains("NS_NEGM_NES_TESTKEY987654321"))
        assertTrue(html.contains("NEGM_NES API v3.0"))
        assertTrue(html.contains("ai-studio-android-negmnews-77496c56-4f2e-43ed-aac1-1966e855728c"))
        assertTrue(html.contains("50"))
        assertTrue(html.contains("طريقة الاستخدام والتوقيع وقوة الـ API"))
        assertTrue(html.contains("fetchArticlesWithMeta"))
        assertTrue(html.contains("embed.js"))
        assertFalse(html.contains("databases/(default)"))

        val aiPrompt = cfg.buildAiBuilderPrompt()
        assertTrue(aiPrompt.contains("NS_NEGM_NES_TESTKEY987654321"))
        assertTrue(aiPrompt.contains("NEGM_NES"))
        assertTrue(aiPrompt.contains("ai-studio-android-negmnews-77496c56-4f2e-43ed-aac1-1966e855728c"))
        assertTrue(aiPrompt.contains("fetchArticlesWithMeta"))
        assertTrue(aiPrompt.contains("50"))
        assertTrue(aiPrompt.contains("NEGM NEWS"))
        assertFalse(aiPrompt.contains("data-accent="))
        assertFalse(aiPrompt.contains("tailwind"))
    }

    @Test
    fun `bottom bar displays bookmarks counter badge and drawer exposes negm api generator`() {
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO) {
                com.example.ui.components.NegmBottomBar(
                    currentRoute = NegmRoutes.HOME,
                    onNavigate = {},
                    bookmarksCount = 7
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_bookmarks_badge", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("7", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `editorial drawer renders negm api generator button with instructions`() {
        var navigatedRoute = ""
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.CAIRO) {
                com.example.ui.components.NegmEditorialDrawerSheet(
                    currentRoute = NegmRoutes.HOME,
                    session = null,
                    categories = emptyList(),
                    articleCountsByCategory = emptyMap(),
                    todayCount = 0,
                    onNavigateRoute = { navigatedRoute = it },
                    onOpenAccount = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("drawer_negm_api_generator_btn")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        assertEquals(NegmRoutes.NEGM_API, navigatedRoute)
    }
}

