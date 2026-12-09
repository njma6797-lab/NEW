package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.BreakingNewsItem
import com.example.data.model.DefaultCategories
import com.example.data.model.NewsArticle
import com.example.data.remote.RssFeedSource
import com.example.data.remote.RssWireClient
import com.example.ui.components.BreakingNewsTicker
import com.example.ui.navigation.NegmRoutes
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.NEGMNEWSTheme
import com.example.util.ImageWatermarkProcessor
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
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
        // Verify bottom badge area in watermarked bitmap was painted
        var anyModified = false
        for (x in 560..630 step 5) {
            for (y in 310..355 step 5) {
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
    fun `rss parser extracts verified news with source url and category`() {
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
    }

    @Test
    fun `home screen and breaking news ticker render properly in Compose`() {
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
            NEGMNEWSTheme(darkTheme = true) {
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
        composeTestRule.onNodeWithTag("breaking_news_ticker").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hero_news_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_feed_list")
            .performScrollToNode(hasText("آخر 50 خبرًا اليوم"))
        composeTestRule.onNodeWithText("آخر 50 خبرًا اليوم").assertIsDisplayed()
    }
}
