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

private data class CandidateImage(
    val url: String,
    val width: Int,
    val priority: Int
)

class RssWireClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val ogEnrichmentClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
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
            val allWithWidth = sources.map { feed ->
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
                                if (body.isNotBlank()) parseRssWithWidths(body, feed, maxPerSource) else emptyList()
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

            val sorted = allWithWidth.distinctBy { it.first.id }
                .sortedByDescending { it.first.effectivePublishedMs() }

            // Enrich top 24 recent articles with canonical HD og:image when RSS didn't guarantee >= 800px
            val head = sorted.take(24).map { (article, parsedWidth) ->
                async {
                    if (needsHdEnrichment(article.imageUrl, parsedWidth) && article.sourceUrl.isNotBlank()) {
                        val ogImg = fetchHighResOgImage(article.sourceUrl)
                        if (!ogImg.isNullOrBlank()) {
                            article.copy(imageUrl = ogImg, originalImageUrl = ogImg)
                        } else {
                            article
                        }
                    } else {
                        article
                    }
                }
            }.awaitAll()

            head + sorted.drop(24).map { it.first }
        }
    }

    internal fun parseRss(xml: String, feed: RssFeedSource, limit: Int): List<NewsArticle> =
        parseRssWithWidths(xml, feed, limit).map { it.first }

    private fun parseRssWithWidths(xml: String, feed: RssFeedSource, limit: Int): List<Pair<NewsArticle, Int>> {
        val items = mutableListOf<Pair<NewsArticle, Int>>()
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
            val imageCandidates = mutableListOf<CandidateImage>()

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
                            imageCandidates.clear()
                        } else if (insideItem) {
                            when (tag) {
                                "title" -> title = decodeHtmlEntities(safeNextText(parser)).trim()
                                "link" -> {
                                    val href = parser.getAttributeValue(null, "href")
                                    link = if (!href.isNullOrBlank()) href.trim() else safeNextText(parser).trim()
                                }
                                "description", "summary", "content:encoded" -> {
                                    val chunk = safeNextText(parser)
                                    extractImageUrlsFromHtml(chunk).forEach { cand ->
                                        imageCandidates.add(cand)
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
                                "media:content", "enclosure", "itunes:image", "media:thumbnail" -> {
                                    val urlAttr = parser.getAttributeValue(null, "url")
                                        ?: parser.getAttributeValue(null, "href")
                                    val mediumAttr = parser.getAttributeValue(null, "medium")?.lowercase(Locale.ROOT)
                                    val typeAttr = parser.getAttributeValue(null, "type")?.lowercase(Locale.ROOT)
                                    val isImageTag = tag == "media:thumbnail" ||
                                        tag == "itunes:image" ||
                                        mediumAttr == null ||
                                        mediumAttr == "image" ||
                                        (typeAttr != null && typeAttr.startsWith("image/"))
                                    if (!urlAttr.isNullOrBlank() && isImageTag && !isLikelyTrackingPixel(urlAttr)) {
                                        val w = parser.getAttributeValue(null, "width")?.toIntOrNull() ?: 0
                                        val priority = when (tag) {
                                            "media:content" -> 3
                                            "enclosure" -> 2
                                            "itunes:image" -> 2
                                            else -> 1
                                        }
                                        imageCandidates.add(
                                            CandidateImage(
                                                url = upgradeToHighResImageUrl(urlAttr),
                                                width = w,
                                                priority = priority
                                            )
                                        )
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
                                val bestCandidate = pickBestCandidate(imageCandidates)
                                val bestImage = bestCandidate?.url.orEmpty()
                                val bestWidth = bestCandidate?.width ?: 0
                                val article = NewsArticle(
                                    id = id,
                                    title = title,
                                    summary = cleanSummary,
                                    content = "$cleanSummary\n\nللاطلاع على التقرير الكامل من المصدر الأصلي (${feed.sourceName})، يُرجى فتح رابط المصدر أدناه.",
                                    categoryId = inferredCategory.first,
                                    categoryName = inferredCategory.second,
                                    imageUrl = bestImage,
                                    originalImageUrl = bestImage,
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
                                items.add(article to bestWidth)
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

    private fun pickBestCandidate(candidates: List<CandidateImage>): CandidateImage? {
        if (candidates.isEmpty()) return null
        return candidates
            .sortedWith(
                compareByDescending<CandidateImage> { it.width }
                    .thenByDescending { it.priority }
            )
            .first()
    }

    private fun extractImageUrlsFromHtml(html: String): List<CandidateImage> {
        val regex = Regex("""<img[^>]+src=["']([^"']+)["'][^>]*>""", RegexOption.IGNORE_CASE)
        val widthRegex = Regex("""width=["']?(\d{2,4})""", RegexOption.IGNORE_CASE)
        return regex.findAll(html).mapNotNull { match ->
            val src = match.groupValues.getOrNull(1)?.trim() ?: return@mapNotNull null
            if (isLikelyTrackingPixel(src)) return@mapNotNull null
            val width = widthRegex.find(match.value)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
            if (width in 1..60) return@mapNotNull null
            CandidateImage(url = upgradeToHighResImageUrl(src), width = width, priority = 0)
        }.toList()
    }

    private fun isLikelyTrackingPixel(url: String): Boolean {
        val lower = url.lowercase(Locale.ROOT)
        return lower.contains("1x1") ||
            lower.contains("pixel") ||
            lower.contains("beacon") ||
            lower.contains("spacer") ||
            lower.endsWith(".svg")
    }

    internal fun upgradeToHighResImageUrl(rawUrl: String): String {
        var url = normalizeHttps(rawUrl)
        if (url.isBlank()) return ""

        // BBC News CDN: ichef.bbci.co.uk/ace/ws/240/... or /news/320/... -> 1024
        if (url.contains("ichef.bbci.co.uk", ignoreCase = true)) {
            url = url.replace(
                Regex("""/(ws|news|standard|cps)/(\d{2,3})/"""),
                "/$1/1024/"
            )
        }

        // Sky News Arabia CDN: /images/v1/2026/12/09/1760000/300/169/... -> /1200/675/...
        if (url.contains("skynewsarabia.com", ignoreCase = true)) {
            val replacedPath = url.replace(
                Regex("""(/images/[^?#]*/\d{4}/\d{2}/\d{2}/[^/]+)/\d{2,3}/\d{2,3}/"""),
                "$1/1200/675/"
            )
            url = if (replacedPath != url) {
                replacedPath
            } else {
                url.replace(
                    Regex("""/([1-9]\d{2})/(\d{2,3})/(?=[^?#]*\.(?:jpg|jpeg|png|webp))""", RegexOption.IGNORE_CASE),
                    "/1200/675/"
                )
            }
            url = url.replace(Regex("""([?&])(w|width)=\d{2,3}(&|$)"""), "$1$2=1200$3")
        }

        // France 24 / RFI CDN: s.france24.com/.../w:400/... -> w:1280
        if (url.contains("france24.com", ignoreCase = true)) {
            url = url.replace(Regex("""/w:\d{2,3}/"""), "/w:1280/")
            url = url.replace(Regex("""([?&])w=\d{2,3}(&|$)"""), "$1w=1280$2")
        }

        // DW Arabic CDN: static.dw.com/image/12345_302.jpg -> _605.jpg
        if (url.contains("dw.com", ignoreCase = true)) {
            url = url.replace(
                Regex("""_(?:10[0-9]|20[0-9]|30[0-9]|40[0-9])\.(jpg|jpeg|png|webp)""", RegexOption.IGNORE_CASE),
                "_605.$1"
            )
        }

        // Generic small width query parameter upgrades (?w=300 or ?width=320)
        url = url.replace(Regex("""([?&])(w|width)=([1-4]\d{2})(\b)"""), "$1$2=1200$4")

        return url
    }

    private fun needsHdEnrichment(imageUrl: String, parsedWidth: Int): Boolean {
        if (imageUrl.isBlank()) return true
        val lower = imageUrl.lowercase(Locale.ROOT)
        // Always enrich Sky News / DW / France24 unless RSS explicitly declared width >= 800
        if (parsedWidth in 1 until 800) return true
        if (parsedWidth == 0 && (lower.contains("skynewsarabia.com") || lower.contains("france24.com") || lower.contains("dw.com"))) {
            return true
        }
        return lower.contains("/120/") ||
            lower.contains("/150/") ||
            lower.contains("/160/") ||
            lower.contains("/200/") ||
            lower.contains("/240/") ||
            lower.contains("/300/") ||
            lower.contains("/320/") ||
            lower.contains("/400/") ||
            lower.contains("thumb")
    }

    private fun fetchHighResOgImage(articleUrl: String): String? {
        return try {
            val req = Request.Builder()
                .url(normalizeHttps(articleUrl))
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                )
                .header("Accept", "text/html,application/xhtml+xml")
                .build()
            ogEnrichmentClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val reader = resp.body?.charStream() ?: return null
                val buf = CharArray(49152)
                val read = reader.read(buf)
                if (read <= 0) return null
                val headSnippet = String(buf, 0, read)
                extractMetaImageFromHtml(headSnippet)?.let(::upgradeToHighResImageUrl)
            }
        } catch (_: Exception) {
            null
        }
    }

    internal fun extractMetaImageFromHtml(html: String): String? {
        val patterns = listOf(
            Regex("""<meta[^>]+(?:property|name)=["']og:image:secure_url["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""<meta[^>]+(?:property|name)=["']og:image["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
            Regex("""<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["']og:image["']""", RegexOption.IGNORE_CASE),
            Regex("""<meta[^>]+(?:property|name)=["']twitter:image(?::src)?["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        )
        for (pattern in patterns) {
            val found = pattern.find(html)?.groupValues?.getOrNull(1)?.trim()
            if (!found.isNullOrBlank() && !isLikelyTrackingPixel(found)) {
                return found
            }
        }
        return null
    }

    private fun safeNextText(parser: XmlPullParser): String {
        return try {
            parser.nextText()
        } catch (_: Exception) {
            ""
        }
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
