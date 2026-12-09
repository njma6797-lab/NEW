package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.UserPreferences
import com.example.data.model.BreakingNewsItem
import com.example.data.model.DefaultCategories
import com.example.data.model.NewsArticle
import com.example.data.model.VERIFIED_JOURNALIST_NAME
import com.example.data.remote.RssFeedSource
import com.example.data.remote.RssWireClient
import com.example.ui.components.BreakingNewsTicker
import com.example.ui.components.NewsHeroCard
import com.example.ui.navigation.NegmRoutes
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ArabicFontOption
import com.example.ui.theme.NEGMNEWSTheme
import com.example.ui.theme.negmTypography
import com.example.util.ImageWatermarkProcessor
import com.example.worker.NewsSyncScheduler
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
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
    fun `all 20 deep links and app links resolve to expected routes`() {
        assertEquals(NegmRoutes.HOME, NegmRoutes.resolveDeepLinkRoute(Uri.parse("https://negmnews.app/")))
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
    fun `arabic font suite includes cairo ruqah naskh amiri kufi and tajawal`() {
        assertTrue(ArabicFontOption.entries.size >= 8)
        ArabicFontOption.entries.forEach { opt ->
            val typo = negmTypography(scale = 1.0f, fontOption = opt)
            assertNotNull(typo.headlineMedium.fontFamily)
            assertNotNull(typo.bodyLarge.fontFamily)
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
    fun `rss parser extracts verified news with source url category and Mohamed negm credit`() {
        val sampleXml = """
            <rss version="2.0" xmlns:dc="http://purl.org/dc/elements/1.1/">
              <channel>
                <item>
                  <title>ارتفاع مؤشرات أسواق التكنولوجيا العالمية اليوم</title>
                  <link>https://example.com/tech-report</link>
                  <description><![CDATA[<img src="http://example.com/photo.jpg" />تقرير حول الذكاء الاصطناعي وأسهم التقنية.]]></description>
                  <dc:date>2026-12-08T12:00:00Z</dc:date>
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val parsed = RssWireClient().parseRss(
            sampleXml,
            RssFeedSource("BBC عربي", "https://feeds.bbci.co.uk/arabic/rss.xml", "world", "الأخبار العالمية"),
            10
        )

        assertEquals(1, parsed.size)
        assertTrue(parsed[0].isExternalWire)
        assertEquals("https://example.com/tech-report", parsed[0].sourceUrl)
        assertEquals("https://example.com/photo.jpg", parsed[0].imageUrl)
        assertEquals("tech", parsed[0].categoryId)
        assertEquals(VERIFIED_JOURNALIST_NAME, parsed[0].authorName)
        assertEquals(VERIFIED_JOURNALIST_NAME, parsed[0].verifiedJournalistDisplay())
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
                            onRefresh = {},
                            onNavigate = {},
                            onOpenArticle = {},
                            onToggleBookmark = {},
                            onShareArticle = {}
                        )
                    }
                    BreakingNewsTicker(
                        items = listOf(BreakingNewsItem(id = "b1", title = "عاجل: انطلاق الجلسة الافتتاحية", newsId = "art_1", active = true)),
                        enabled = true,
                        onItemClick = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("online_live_status_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("breaking_news_ticker").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hero_news_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hero_verified_journalist", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("الصحفي: Mohamed negm", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("موثق • المالك", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("home_feed_list")
            .performScrollToNode(hasText("آخر 50 خبرًا اليوم"))
        composeTestRule.onNodeWithText("آخر 50 خبرًا اليوم").assertIsDisplayed()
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
    fun `settings screen shows Arabic font chips and optional google sign-in`() {
        composeTestRule.setContent {
            NEGMNEWSTheme(darkTheme = true, fontOption = ArabicFontOption.RUQAH) {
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
        composeTestRule.onNodeWithTag("settings_screen")
            .performScrollToNode(hasText("نوع الخط العربي"))
        composeTestRule.onNodeWithTag("font_style_chip_CAIRO").assertIsDisplayed()
        composeTestRule.onNodeWithTag("font_style_chip_RUQAH").assertIsDisplayed()
        composeTestRule.onNodeWithTag("font_style_chip_NASKH").assertIsDisplayed()
    }
}
