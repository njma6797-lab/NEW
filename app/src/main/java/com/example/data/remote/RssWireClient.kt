package com.example.data.remote

import android.util.Log
import android.util.Xml
import com.example.data.model.ArticleStatus
import com.example.data.model.NewsArticle
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class RssFeedSource(
    val sourceName: String,
    val url: String,
    val categoryId: String,
    val categoryName: String
)

class RssWireClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val sources = listOf(
        RssFeedSource("BBC عربي", "https://feeds.bbci.co.uk/arabic/rss.xml", "world", "الأخبار العالمية"),
        RssFeedSource("فرانس 24", "https://www.france24.com/ar/rss", "politics", "السياسة"),
        RssFeedSource("DW عربية", "https://rss.dw.com/xml/rss-ar-all", "economy", "الاقتصاد")
    )

    suspend fun fetchLiveVerifiedNews(maxPerSource: Int = 20): List<NewsArticle> = withContext(Dispatchers.IO) {
        val collected = mutableListOf<NewsArticle>()
        for (feed in sources) {
            try {
                val request = Request.Builder()
                    .url(feed.url)
                    .header("User-Agent", "NEGM-NEWS-Android/1.0")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string().orEmpty()
                        if (body.isNotBlank()) {
                            collected.addAll(parseRss(body, feed, maxPerSource))
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w("RssWireClient", "Skipped feed ${feed.sourceName}: ${e.message}")
            }
        }
        collected.distinctBy { it.id }.sortedByDescending { it.effectivePublishedMs() }
    }

    internal fun parseRss(xml: String, feed: RssFeedSource, limit: Int): List<NewsArticle> {
        val items = mutableListOf<NewsArticle>()
        try {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(StringReader(xml))

            var eventType = parser.eventType
            var insideItem = false
            var title = ""
            var link = ""
            var description = ""
            var pubDate = ""
            var imageUrl = ""

            while (eventType != XmlPullParser.END_DOCUMENT && items.size < limit) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        val tag = parser.name.lowercase(Locale.ROOT)
                        if (tag == "item" || tag == "entry") {
                            insideItem = true
                            title = ""
                            link = ""
                            description = ""
                            pubDate = ""
                            imageUrl = ""
                        } else if (insideItem) {
                            when (tag) {
                                "title" -> title = parser.nextText().trim()
                                "link" -> {
                                    val href = parser.getAttributeValue(null, "href")
                                    link = if (!href.isNullOrBlank()) href else parser.nextText().trim()
                                }
                                "description", "summary" -> description = stripHtml(parser.nextText()).trim()
                                "pubdate", "published", "updated" -> pubDate = parser.nextText().trim()
                                "media:thumbnail", "media:content", "enclosure" -> {
                                    val urlAttr = parser.getAttributeValue(null, "url")
                                    if (!urlAttr.isNullOrBlank() && imageUrl.isBlank()) {
                                        imageUrl = urlAttr
                                    }
                                }
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        val tag = parser.name.lowercase(Locale.ROOT)
                        if ((tag == "item" || tag == "entry") && insideItem) {
                            insideItem = false
                            if (title.isNotBlank() && link.isNotBlank()) {
                                val parsedEpoch = parseRfc822Date(pubDate)
                                val inferredCategory = classifyCategory(title, description, feed)
                                val cleanSummary = description.take(280).ifBlank { title }
                                val id = "wire_" + sha1Short(link)
                                items.add(
                                    NewsArticle(
                                        id = id,
                                        title = title,
                                        summary = cleanSummary,
                                        content = "$cleanSummary\n\nللاطلاع على التقرير الكامل من المصدر الأصلي (${feed.sourceName})، يُرجى فتح رابط المصدر أدناه.",
                                        categoryId = inferredCategory.first,
                                        categoryName = inferredCategory.second,
                                        imageUrl = imageUrl,
                                        originalImageUrl = imageUrl,
                                        authorName = feed.sourceName,
                                        sourceName = feed.sourceName,
                                        sourceUrl = link,
                                        tags = listOf(feed.sourceName, inferredCategory.second),
                                        viewsCount = 0L,
                                        breaking = false,
                                        pinned = false,
                                        status = ArticleStatus.PUBLISHED.wireValue,
                                        publishedAt = Timestamp(Date(parsedEpoch)),
                                        isExternalWire = true,
                                        localPublishedEpochMs = parsedEpoch
                                    )
                                )
                            }
                        }
                    }
                }
                eventType = parser.next()
            }
        } catch (e: Exception) {
            Log.w("RssWireClient", "RSS parse error for ${feed.sourceName}: ${e.message}")
        }
        return items
    }

    private fun classifyCategory(title: String, desc: String, fallback: RssFeedSource): Pair<String, String> {
        val text = "$title $desc"
        return when {
            text.contains("رياض") || text.contains("كرة") || text.contains("دوري") || text.contains("مباراة") ->
                "sports" to "الرياضة"
            text.contains("تكنولوج") || text.contains("ذكاء اصطناعي") || text.contains("هاتف") || text.contains("رقمي") ->
                "tech" to "التكنولوجيا"
            text.contains("اقتصاد") || text.contains("نفط") || text.contains("أسهم") || text.contains("دولار") || text.contains("بنك") ->
                "economy" to "الاقتصاد"
            text.contains("فن") || text.contains("سينما") || text.contains("مهرجان") || text.contains("موسيق") ->
                "art" to "الفن"
            text.contains("حادث") || text.contains("زلزال") || text.contains("حريق") || text.contains("شرطة") ->
                "accidents" to "الحوادث"
            text.contains("محلي") || text.contains("القاهرة") || text.contains("الرياض") || text.contains("بغداد") ->
                "local" to "الأخبار المحلية"
            text.contains("رئيس") || text.contains("حكوم") || text.contains("برلمان") || text.contains("وزير") ->
                "politics" to "السياسة"
            else -> fallback.categoryId to fallback.categoryName
        }
    }

    private fun stripHtml(input: String): String =
        input.replace(Regex("<[^>]*>"), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace(Regex("\\s+"), " ")

    private fun parseRfc822Date(raw: String): Long {
        if (raw.isBlank()) return System.currentTimeMillis()
        val formats = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss zzz",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX"
        )
        for (pattern in formats) {
            try {
                val parsed = SimpleDateFormat(pattern, Locale.ENGLISH).parse(raw)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return System.currentTimeMillis()
    }

    private fun sha1Short(input: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray())
        return digest.take(8).joinToString("") { "%02x".format(it) }
    }
}
