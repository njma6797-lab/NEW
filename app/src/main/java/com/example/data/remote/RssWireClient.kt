package com.example.data.remote

import android.util.Log
import android.util.Xml
import com.example.data.model.ArticleStatus
import com.example.data.model.NewsArticle
import com.example.data.model.VERIFIED_JOURNALIST_NAME
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val sources = listOf(
        RssFeedSource("BBC عربي", "https://feeds.bbci.co.uk/arabic/rss.xml", "world", "الأخبار العالمية"),
        RssFeedSource("BBC الشرق الأوسط", "https://feeds.bbci.co.uk/arabic/middleeast/rss.xml", "local", "الأخبار المحلية"),
        RssFeedSource("فرانس 24", "https://www.france24.com/ar/top-stories/rss", "politics", "السياسة"),
        RssFeedSource("DW عربية", "https://rss.dw.com/rdf/rss-ar-all", "economy", "الاقتصاد"),
        RssFeedSource("سكاي نيوز عربية", "https://www.skynewsarabia.com/rss.xml", "world", "الأخبار العالمية")
    )

    suspend fun fetchLiveVerifiedNews(maxPerSource: Int = 18): List<NewsArticle> = withContext(Dispatchers.IO) {
        coroutineScope {
            val all = sources.map { feed ->
                async {
                    try {
                        val request = Request.Builder()
                            .url(feed.url)
                            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) NEGM-NEWS/1.0")
                            .header("Accept", "application/rss+xml, application/xml, text/xml, */*")
                            .build()
                        client.newCall(request).execute().use { response ->
                            if (response.isSuccessful) {
                                val body = response.body?.string().orEmpty()
                                if (body.isNotBlank()) parseRss(body, feed, maxPerSource) else emptyList()
                            } else {
                                Log.w("RssWireClient", "HTTP ${response.code} from ${feed.sourceName}")
                                emptyList()
                            }
                        }
                    } catch (e: Exception) {
                        Log.w("RssWireClient", "Skipped feed ${feed.sourceName}: ${e.message}")
                        emptyList()
                    }
                }
            }.awaitAll().flatten()

            all.distinctBy { it.id }
                .sortedByDescending { it.effectivePublishedMs() }
        }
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
            var rawDescription = ""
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
                            rawDescription = ""
                            pubDate = ""
                            imageUrl = ""
                        } else if (insideItem) {
                            when (tag) {
                                "title" -> title = decodeHtmlEntities(safeNextText(parser)).trim()
                                "link" -> {
                                    val href = parser.getAttributeValue(null, "href")
                                    link = if (!href.isNullOrBlank()) href.trim() else safeNextText(parser).trim()
                                }
                                "description", "summary", "content:encoded" -> {
                                    val chunk = safeNextText(parser)
                                    if (imageUrl.isBlank()) {
                                        extractFirstImageUrl(chunk)?.let { imageUrl = it }
                                    }
                                    if (rawDescription.isBlank() || tag == "description") {
                                        rawDescription = chunk
                                    }
                                }
                                "pubdate", "published", "updated", "dc:date" -> {
                                    if (pubDate.isBlank()) {
                                        pubDate = safeNextText(parser).trim()
                                    }
                                }
                                "media:thumbnail", "media:content", "enclosure", "itunes:image" -> {
                                    val urlAttr = parser.getAttributeValue(null, "url")
                                        ?: parser.getAttributeValue(null, "href")
                                    if (!urlAttr.isNullOrBlank() && imageUrl.isBlank()) {
                                        imageUrl = normalizeHttps(urlAttr.trim())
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
                                val description = stripHtml(rawDescription).trim()
                                val inferredCategory = classifyCategory(title, description, feed)
                                val cleanSummary = description.take(280).ifBlank { title }
                                val id = "wire_" + sha1Short(link)
                                val normalizedImage = normalizeHttps(imageUrl)
                                items.add(
                                    NewsArticle(
                                        id = id,
                                        title = title,
                                        summary = cleanSummary,
                                        content = "$cleanSummary\n\nللاطلاع على التقرير الكامل من المصدر الأصلي (${feed.sourceName})، يُرجى فتح رابط المصدر أدناه.",
                                        categoryId = inferredCategory.first,
                                        categoryName = inferredCategory.second,
                                        imageUrl = normalizedImage,
                                        originalImageUrl = normalizedImage,
                                        authorName = VERIFIED_JOURNALIST_NAME,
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

    private fun safeNextText(parser: XmlPullParser): String {
        return try {
            parser.nextText()
        } catch (_: Exception) {
            ""
        }
    }

    private fun extractFirstImageUrl(html: String): String? {
        val match = Regex("""<img[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(html)
        return match?.groupValues?.getOrNull(1)?.trim()?.let(::normalizeHttps)
    }

    private fun normalizeHttps(url: String): String {
        val clean = url.trim()
        return if (clean.startsWith("http://", ignoreCase = true)) {
            "https://" + clean.removePrefix("http://").removePrefix("HTTP://")
        } else clean
    }

    private fun classifyCategory(title: String, desc: String, fallback: RssFeedSource): Pair<String, String> {
        val text = "$title $desc"
        return when {
            text.contains("رياض") || text.contains("كرة") || text.contains("دوري") || text.contains("مباراة") || text.contains("مونديال") ->
                "sports" to "الرياضة"
            text.contains("تكنولوج") || text.contains("ذكاء اصطناعي") || text.contains("هاتف") || text.contains("رقمي") || text.contains("برمج") ->
                "tech" to "التكنولوجيا"
            text.contains("اقتصاد") || text.contains("نفط") || text.contains("أسهم") || text.contains("دولار") || text.contains("بنك") || text.contains("بورصة") ->
                "economy" to "الاقتصاد"
            text.contains("فن") || text.contains("سينما") || text.contains("مهرجان") || text.contains("موسيق") || text.contains("ثقاف") ->
                "art" to "الفن"
            text.contains("حادث") || text.contains("زلزال") || text.contains("حريق") || text.contains("شرطة") || text.contains("فيضان") ->
                "accidents" to "الحوادث"
            text.contains("محلي") || text.contains("القاهرة") || text.contains("الرياض") || text.contains("بغداد") || text.contains("بيروت") || text.contains("دمشق") || text.contains("عمان") ->
                "local" to "الأخبار المحلية"
            text.contains("رئيس") || text.contains("حكوم") || text.contains("برلمان") || text.contains("وزير") || text.contains("انتخاب") ->
                "politics" to "السياسة"
            else -> fallback.categoryId to fallback.categoryName
        }
    }

    private fun stripHtml(input: String): String =
        decodeHtmlEntities(input.replace(Regex("<[^>]*>"), " "))
            .replace(Regex("\\s+"), " ")

    private fun decodeHtmlEntities(input: String): String =
        input.replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace(Regex("&#(\\d+);")) { m ->
                m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: m.value
            }

    private fun parseRfc822Date(raw: String): Long {
        if (raw.isBlank()) return System.currentTimeMillis()
        val formats = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss zzz",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"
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
