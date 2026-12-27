package com.example.data.remote

import android.util.Log
import android.util.Xml
import com.example.data.local.AppLanguage
import com.example.data.model.ArticleStatus
import com.example.data.model.NewsArticle
import com.example.data.model.NewsVideoItem
import com.example.data.model.VERIFIED_JOURNALIST_NAME
import com.example.data.model.sortedByEditorialStrength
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
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class RssFeedSource(
    val sourceName: String,
    val url: String,
    val categoryId: String,
    val categoryName: String,
    val languageCode: String = "ar"
)

data class YouTubeVideoFeedSource(
    val channelName: String,
    val channelId: String,
    val languageCode: String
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
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val ogEnrichmentClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val arabicSources = listOf(
        RssFeedSource("BBC عربي", "https://feeds.bbci.co.uk/arabic/rss.xml", "world", "الأخبار العالمية", "ar"),
        RssFeedSource("BBC الشرق الأوسط", "https://feeds.bbci.co.uk/arabic/middleeast/rss.xml", "local", "الأخبار المحلية", "ar"),
        RssFeedSource("الجزيرة نت", "https://www.aljazeera.net/aljazeerarss/a7c186be-1baa-4bd4-9d80-a84db769f779/73d0e1b4-532f-45ef-b135-bfdff8b8cab9", "world", "الأخبار العالمية", "ar"),
        RssFeedSource("فرانس 24", "https://www.france24.com/ar/top-stories/rss", "politics", "السياسة", "ar"),
        RssFeedSource("DW عربية", "https://rss.dw.com/rdf/rss-ar-all", "economy", "الاقتصاد", "ar"),
        RssFeedSource("سكاي نيوز عربية", "https://www.skynewsarabia.com/rss.xml", "world", "الأخبار العالمية", "ar")
    )

    private val englishSources = listOf(
        RssFeedSource("BBC World News", "https://feeds.bbci.co.uk/news/world/rss.xml", "world", "World News", "en"),
        RssFeedSource("BBC Middle East", "https://feeds.bbci.co.uk/news/world/middle_east/rss.xml", "local", "Local News", "en"),
        RssFeedSource("Al Jazeera English", "https://www.aljazeera.com/xml/rss/all.xml", "world", "World News", "en"),
        RssFeedSource("DW News", "https://rss.dw.com/rdf/rss-en-all", "politics", "Politics", "en"),
        RssFeedSource("Sky News", "https://feeds.skynews.com/feeds/rss/world.xml", "world", "World News", "en")
    )

    private val arabicVideoFeeds = listOf(
        YouTubeVideoFeedSource("العربية • Al Arabiya", "UCahpxixMCwoANAftn6IxkTg", "ar"),
        YouTubeVideoFeedSource("الحدث • Al Hadath", "UCrj5BGAhtWxDfqbza9T9hqA", "ar"),
        YouTubeVideoFeedSource("الجزيرة • Al Jazeera", "UCfiwzLy-8yKzIbsmZTzxDgw", "ar"),
        YouTubeVideoFeedSource("سكاي نيوز عربية", "UCIJXOvggjKtCagMfxvcCzAA", "ar"),
        YouTubeVideoFeedSource("BBC عربي", "UCelk6aHijZq-GJBBB9YpReA", "ar")
    )

    private val englishVideoFeeds = listOf(
        YouTubeVideoFeedSource("Al Jazeera English", "UCNye-wNBqNL5ZzHSJj3l8Bg", "en"),
        YouTubeVideoFeedSource("FRANCE 24 English", "UCQfwfsi5VrQ8yKZ-UWmAEFg", "en"),
        YouTubeVideoFeedSource("DW News", "UCknLrEdhRCp1aegoMqRaCZg", "en"),
        YouTubeVideoFeedSource("Sky News", "UCoMdktPbSTixAyNGwb-UYkQ", "en")
    )

    internal fun allVideoFeedSourcesCount(): Int = arabicVideoFeeds.size + englishVideoFeeds.size

    private fun fetchStringWithRetry(url: String, acceptHeader: String): String? {
        repeat(2) { attempt ->
            try {
                val request = Request.Builder()
                    .url(url)
                    .header(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                    )
                    .header("Accept", acceptHeader)
                    .build()
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string().orEmpty()
                        if (body.isNotBlank()) return body
                    } else if (response.code in 400..499) {
                        return null
                    }
                }
            } catch (e: Exception) {
                if (attempt == 1) {
                    Log.w("RssWireClient", "Fetch failed ($url): ${e.message}")
                }
            }
        }
        return null
    }

    suspend fun fetchLiveVerifiedNews(
        maxPerSource: Int = 18,
        language: AppLanguage = AppLanguage.AR
    ): List<NewsArticle> = withContext(Dispatchers.IO) {
        val activeSources = if (language == AppLanguage.EN) englishSources else arabicSources
        coroutineScope {
            val allWithWidth = activeSources.map { feed ->
                async {
                    val body = fetchStringWithRetry(
                        feed.url,
                        "application/rss+xml, application/xml, text/xml, */*"
                    )
                    if (!body.isNullOrBlank()) {
                        parseRssWithWidths(body, feed, maxPerSource, language)
                    } else {
                        emptyList()
                    }
                }
            }.awaitAll().flatten()

            val sorted = allWithWidth.distinctBy { it.first.id }
                .sortedWith(
                    compareByDescending<Pair<NewsArticle, Int>> { it.first.editorialRankScore() }
                        .thenByDescending { it.first.effectivePublishedMs() }
                )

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

            (head + sorted.drop(24).map { it.first }).sortedByEditorialStrength()
        }
    }

    suspend fun fetchLiveVideoBulletins(
        language: AppLanguage = AppLanguage.AR,
        maxPerChannel: Int = 6
    ): List<NewsVideoItem> = withContext(Dispatchers.IO) {
        val feeds = if (language == AppLanguage.EN) {
            englishVideoFeeds + arabicVideoFeeds
        } else {
            arabicVideoFeeds + englishVideoFeeds
        }
        coroutineScope {
            feeds.map { src ->
                async {
                    val xml = fetchStringWithRetry(
                        "https://www.youtube.com/feeds/videos.xml?channel_id=${src.channelId}",
                        "application/atom+xml, application/xml, text/xml, */*"
                    )
                    if (!xml.isNullOrBlank()) parseYouTubeAtomFeed(xml, src, maxPerChannel)
                    else emptyList()
                }
            }.awaitAll()
                .flatten()
                .distinctBy { it.videoId }
                .sortedByDescending { it.publishedEpochMs }
        }
    }

    internal fun parseYouTubeAtomFeed(
        xml: String,
        source: YouTubeVideoFeedSource,
        limit: Int
    ): List<NewsVideoItem> {
        val list = mutableListOf<NewsVideoItem>()
        try {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(StringReader(xml))

            var eventType = parser.eventType
            var insideEntry = false
            var videoId = ""
            var title = ""
            var description = ""
            var link = ""
            var published = ""
            var thumb = ""

            while (eventType != XmlPullParser.END_DOCUMENT && list.size < limit) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        val tag = parser.name.lowercase(Locale.ROOT)
                        if (tag == "entry") {
                            insideEntry = true
                            videoId = ""
                            title = ""
                            description = ""
                            link = ""
                            published = ""
                            thumb = ""
                        } else if (insideEntry) {
                            when (tag) {
                                "yt:videoid" -> videoId = safeNextText(parser).trim()
                                "title" -> if (title.isBlank()) title = decodeHtmlEntities(safeNextText(parser)).trim()
                                "media:description", "description", "summary" -> {
                                    val descText = stripHtml(safeNextText(parser)).trim()
                                    if (descText.length > description.length) {
                                        description = descText
                                    }
                                }
                                "link" -> {
                                    val href = parser.getAttributeValue(null, "href")
                                    if (!href.isNullOrBlank()) link = href.trim()
                                }
                                "published", "updated" -> if (published.isBlank()) published = safeNextText(parser).trim()
                                "media:thumbnail" -> {
                                    val u = parser.getAttributeValue(null, "url")
                                    if (!u.isNullOrBlank()) thumb = normalizeHttps(u)
                                }
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name.lowercase(Locale.ROOT) == "entry" && insideEntry) {
                            insideEntry = false
                            if (videoId.isNotBlank() && title.isNotBlank()) {
                                val resolvedThumb = thumb.ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" }
                                list.add(
                                    NewsVideoItem(
                                        id = "yt_$videoId",
                                        videoId = videoId,
                                        title = title,
                                        channelName = source.channelName,
                                        channelId = source.channelId,
                                        publishedEpochMs = parseRfc822Date(published, fallbackOffsetMs = list.size * 600_000L),
                                        thumbnailUrl = resolvedThumb,
                                        watchUrl = link.ifBlank { "https://www.youtube.com/watch?v=$videoId" },
                                        embedUrl = "https://www.youtube.com/embed/$videoId?autoplay=1&rel=0",
                                        languageCode = source.languageCode,
                                        description = description.take(900)
                                    )
                                )
                            }
                        }
                    }
                }
                eventType = parser.next()
            }
        } catch (e: Exception) {
            Log.w("RssWireClient", "Video feed parse error for ${source.channelName}: ${e.message}")
        }
        return list
    }

    internal fun parseRss(
        xml: String,
        feed: RssFeedSource,
        limit: Int,
        language: AppLanguage = AppLanguage.fromCode(feed.languageCode)
    ): List<NewsArticle> =
        parseRssWithWidths(xml, feed, limit, language).map { it.first }

    private fun parseRssWithWidths(
        xml: String,
        feed: RssFeedSource,
        limit: Int,
        language: AppLanguage
    ): List<Pair<NewsArticle, Int>> {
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
            var videoUrl = ""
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
                                    val isVideoTag = mediumAttr == "video" ||
                                        (typeAttr != null && typeAttr.startsWith("video/")) ||
                                        (urlAttr != null && Regex("\\.(mp4|m3u8|webm)(\\?|$)", RegexOption.IGNORE_CASE).containsMatchIn(urlAttr))
                                    if (!urlAttr.isNullOrBlank() && isVideoTag && videoUrl.isBlank()) {
                                        videoUrl = urlAttr.trim()
                                    }
                                    val isImageTag = !isVideoTag && (
                                        tag == "media:thumbnail" ||
                                            tag == "itunes:image" ||
                                            mediumAttr == null ||
                                            mediumAttr == "image" ||
                                            (typeAttr != null && typeAttr.startsWith("image/"))
                                        )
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
                                val parsedEpoch = parseRfc822Date(pubDate, fallbackOffsetMs = items.size * 600_000L)
                                val description = stripHtml(rawDescription).trim()
                                val inferredCategory = classifyCategory(title, description, feed, language)
                                val cleanSummary = description.take(650).ifBlank { title }
                                val id = "wire_${language.code}_" + sha1Short(link)
                                val bestCandidate = pickBestCandidate(imageCandidates)
                                val bestImage = bestCandidate?.url.orEmpty()
                                val bestWidth = bestCandidate?.width ?: 0
                                val fullContent = if (description.length > 650) description else cleanSummary
                                val isBreakingHeadline = inferredCategory.first == "breaking" ||
                                    title.contains("عاجل") ||
                                    title.contains("breaking", ignoreCase = true)
                                val article = NewsArticle(
                                    id = id,
                                    title = title,
                                    summary = cleanSummary,
                                    content = fullContent,
                                    categoryId = inferredCategory.first,
                                    categoryName = inferredCategory.second,
                                    imageUrl = bestImage,
                                    originalImageUrl = bestImage,
                                    videoUrl = videoUrl,
                                    authorName = VERIFIED_JOURNALIST_NAME,
                                    sourceName = feed.sourceName,
                                    sourceUrl = link,
                                    tags = listOf(feed.sourceName, inferredCategory.second),
                                    viewsCount = 0L,
                                    breaking = isBreakingHeadline,
                                    pinned = false,
                                    status = ArticleStatus.PUBLISHED.wireValue,
                                    publishedAt = Timestamp(Date(parsedEpoch)),
                                    isExternalWire = true,
                                    localPublishedEpochMs = parsedEpoch,
                                    languageCode = language.code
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

        if (url.contains("ichef.bbci.co.uk", ignoreCase = true)) {
            url = url.replace(
                Regex("""/(ws|news|standard|cps)/(\d{2,3})/"""),
                "/$1/1024/"
            )
        }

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

        if (url.contains("france24.com", ignoreCase = true)) {
            url = url.replace(Regex("""/w:\d{2,3}/"""), "/w:1280/")
            url = url.replace(Regex("""([?&])w=\d{2,3}(&|$)"""), "$1w=1280$2")
        }

        if (url.contains("dw.com", ignoreCase = true)) {
            url = url.replace(
                Regex("""_(?:10[0-9]|20[0-9]|30[0-9]|40[0-9])\.(jpg|jpeg|png|webp)""", RegexOption.IGNORE_CASE),
                "_605.$1"
            )
        }

        url = url.replace(Regex("""([?&])(w|width)=([1-4]\d{2})(\b)"""), "$1$2=1200$4")
        return url
    }

    private fun needsHdEnrichment(imageUrl: String, parsedWidth: Int): Boolean {
        if (imageUrl.isBlank()) return true
        val lower = imageUrl.lowercase(Locale.ROOT)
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

    data class ExtractedFullArticle(
        val fullContent: String,
        val extraImages: List<String>
    )

    suspend fun fetchFullArticleContent(
        articleUrl: String,
        fallbackSummary: String,
        sourceName: String,
        language: AppLanguage
    ): ExtractedFullArticle? = withContext(Dispatchers.IO) {
        if (articleUrl.isBlank()) return@withContext null
        try {
            val req = Request.Builder()
                .url(normalizeHttps(articleUrl))
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                )
                .header("Accept", "text/html,application/xhtml+xml")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val html = resp.body?.string().orEmpty()
                if (html.isBlank()) return@withContext null
                val parsed = extractFullArticleFromHtml(html, fallbackSummary)
                if (parsed != null && parsed.fullContent.length > fallbackSummary.length + 40) {
                    val footer = if (language == AppLanguage.EN) {
                        "\n\n— Verified coverage via ${sourceName.ifBlank { "NEGM NEWS" }}"
                    } else {
                        "\n\n— تغطية شاملة وموثقة عبر ${sourceName.ifBlank { "نجم نيوز" }}"
                    }
                    parsed.copy(fullContent = parsed.fullContent + footer)
                } else {
                    parsed
                }
            }
        } catch (e: Exception) {
            Log.d("RssWireClient", "Full article fetch skipped ($articleUrl): ${e.message}")
            null
        }
    }

    internal fun extractFullArticleFromHtml(
        html: String,
        fallbackSummary: String = ""
    ): ExtractedFullArticle? {
        val cleaned = html
            .replace(Regex("<script[^>]*type=[\"']application/ld\\+json[\"'][^>]*>[\\s\\S]*?</script>", RegexOption.IGNORE_CASE)) { m ->
                "<!--JSONLD_START-->${m.value}<!--JSONLD_END-->"
            }

        val jsonLdBody = extractJsonLdArticleBody(html)

        // Focus on <article> or <main> first for cleaner prose paragraphs
        val articleSegment = Regex("<article[^>]*>([\\s\\S]*?)</article>", RegexOption.IGNORE_CASE)
            .find(cleaned)?.groupValues?.getOrNull(1)
            ?: Regex("<main[^>]*>([\\s\\S]*?)</main>", RegexOption.IGNORE_CASE)
                .find(cleaned)?.groupValues?.getOrNull(1)
            ?: cleaned

        val strippedHtml = articleSegment
            .replace(Regex("<(script|style|noscript|nav|header|footer|aside|form)[^>]*>[\\s\\S]*?</\\1>", RegexOption.IGNORE_CASE), " ")

        val paragraphs = Regex("<p[^>]*>([\\s\\S]*?)</p>", RegexOption.IGNORE_CASE)
            .findAll(strippedHtml)
            .map { match -> stripHtml(match.groupValues[1]).trim() }
            .filter { p ->
                p.length >= 38 &&
                    !isBoilerplateParagraph(p)
            }
            .distinct()
            .take(28)
            .toList()

        val proseFromParagraphs = paragraphs.joinToString("\n\n")
        val bestProse = when {
            proseFromParagraphs.length >= (jsonLdBody?.length ?: 0) -> proseFromParagraphs
            !jsonLdBody.isNullOrBlank() -> formatLongProseIntoParagraphs(jsonLdBody)
            else -> proseFromParagraphs
        }

        val finalContent = if (bestProse.length > fallbackSummary.trim().length + 30) {
            bestProse
        } else if (!jsonLdBody.isNullOrBlank() && jsonLdBody.length > fallbackSummary.length) {
            formatLongProseIntoParagraphs(jsonLdBody)
        } else {
            return null
        }

        val extraImages = extractImageUrlsFromHtml(articleSegment)
            .map { it.url }
            .filter { it.startsWith("https://") && !isLikelyTrackingPixel(it) }
            .distinct()
            .take(5)

        return ExtractedFullArticle(
            fullContent = finalContent.take(25000),
            extraImages = extraImages
        )
    }

    private fun extractJsonLdArticleBody(html: String): String? {
        val bodyMatch = Regex("\"articleBody\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
            .find(html)?.groupValues?.getOrNull(1) ?: return null
        val decoded = decodeJsonEscapes(bodyMatch).trim()
        return decoded.takeIf { it.length >= 120 }
    }

    private fun formatLongProseIntoParagraphs(text: String): String {
        val clean = decodeHtmlEntities(text).replace(Regex("[ \t]+"), " ").trim()
        if (clean.contains("\n\n")) return clean
        val sentences = clean.split(Regex("(?<=[.!?؟])\\s+"))
        if (sentences.size <= 3) return clean
        return sentences.chunked(3).joinToString("\n\n") { it.joinToString(" ") }
    }

    private fun decodeJsonEscapes(input: String): String {
        val step1 = input
            .replace("\\n", "\n")
            .replace("\\r", "")
            .replace("\\t", " ")
            .replace("\\\"", "\"")
            .replace("\\/", "/")
            .replace("\\\\", "\\")
        return Regex("\\\\u([0-9a-fA-F]{4})").replace(step1) { m ->
            val code = m.groupValues[1].toIntOrNull(16)
            code?.toChar()?.toString() ?: m.value
        }
    }

    private fun isBoilerplateParagraph(text: String): Boolean {
        val low = text.lowercase(Locale.ROOT)
        return low.contains("cookie") ||
            low.contains("privacy policy") ||
            low.contains("all rights reserved") ||
            low.contains("subscribe") ||
            low.contains("sign up") ||
            low.contains("جميع الحقوق") ||
            low.contains("سياسة الخصوصية") ||
            low.contains("ملفات تعريف الارتباط") ||
            low.contains("اشترك في") ||
            low.contains("تابعوا") ||
            low.contains("انضموا إلينا") ||
            low.startsWith("اقرأ أيضاً") ||
            low.startsWith("read more:") ||
            low.startsWith("advertising")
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

    private fun classifyCategory(
        title: String,
        desc: String,
        fallback: RssFeedSource,
        language: AppLanguage
    ): Pair<String, String> {
        val titleLower = title.lowercase(Locale.ROOT)
        val text = "$title $desc".lowercase(Locale.ROOT)
        val isSecurityOrConflict = listOf(
            "تصعيد", "كتائب", "حزب الله", "استعداد قتالي", "إنذار", "عسكري", "الجيش", "غارة", "صاروخ", "قصف",
            "حرب", "اشتباك", "سفارة", "مسلح", "هجوم", "اعتقال", "استهداف", "ميليشيا", "أمن", "عملية عسكرية",
            "military", "missile", "airstrike", "strike", "war ", "conflict", "troops", "embassy", "attack", "militia", "pentagon"
        ).any { text.contains(it) }
        val isStrongEconomy = listOf(
            "اقتصاد", "نفط", "أسهم", "دولار", "بنك", "بورصة", "تضخم", "فائدة", "ذهب", "عملات", "استثمار", "ميزانية",
            "economy", "market", "inflation", "oil", "trade", "bank", "stock", "currency", "fed ", "gdp"
        ).any { titleLower.contains(it) } ||
            (!isSecurityOrConflict && listOf(
                "بورصة", "تضخم", "أسهم", "سعر الصرف", "الدولار", "البنك المركزي", "أسعار النفط",
                "stock market", "inflation", "central bank", "oil prices", "gdp"
            ).any { text.contains(it) })
        val catId = when {
            isSecurityOrConflict -> "world"
            text.contains("رياض") || text.contains("كرة") || text.contains("دوري") || text.contains("مباراة") || text.contains("مونديال") ||
                text.contains("football") || text.contains("soccer") || text.contains("olympic") || text.contains("championship") || text.contains("premier league") -> "sports"
            text.contains("تكنولوج") || text.contains("ذكاء اصطناعي") || text.contains("هاتف") || text.contains("رقمي") || text.contains("برمج") ||
                text.contains("ai ") || text.contains("artificial intelligence") || text.contains("tech") || text.contains("cyber") || text.contains("apple") || text.contains("google") -> "tech"
            isStrongEconomy -> "economy"
            text.contains("فن") || text.contains("سينما") || text.contains("مهرجان") || text.contains("موسيق") || text.contains("ثقاف") ||
                text.contains("cinema") || text.contains("film") || text.contains("music") || text.contains("festival") || text.contains("culture") -> "art"
            text.contains("حادث") || text.contains("زلزال") || text.contains("حريق") || text.contains("شرطة") || text.contains("فيضان") ||
                text.contains("earthquake") || text.contains("crash") || text.contains("flood") || text.contains("fire") || text.contains("police") -> "accidents"
            text.contains("محلي") || text.contains("القاهرة") || text.contains("الرياض") || text.contains("بغداد") || text.contains("بيروت") || text.contains("دمشق") || text.contains("عمان") ||
                text.contains("cairo") || text.contains("riyadh") || text.contains("baghdad") || text.contains("beirut") || text.contains("gaza") -> "local"
            text.contains("أكل") || text.contains("مطبخ") || text.contains("طبخ") || text.contains("طعام") || text.contains("وصف") || text.contains("شيف") || text.contains("غذاء") || text.contains("مطعم") ||
                text.contains("food") || text.contains("recipe") || text.contains("cooking") || text.contains("kitchen") || text.contains("cuisine") || text.contains("nutrition") || text.contains("restaurant") -> "food"
            text.contains("رئيس") || text.contains("حكوم") || text.contains("برلمان") || text.contains("وزير") || text.contains("انتخاب") ||
                text.contains("president") || text.contains("minister") || text.contains("parliament") || text.contains("election") || text.contains("diplom") -> "politics"
            else -> if (fallback.categoryId == "economy") "world" else fallback.categoryId
        }
        val catName = if (language == AppLanguage.EN) {
            when (catId) {
                "breaking" -> "Breaking News"
                "local" -> "Local News"
                "world" -> "World News"
                "politics" -> "Politics"
                "economy" -> "Economy"
                "tech" -> "Technology"
                "sports" -> "Sports"
                "art" -> "Arts & Culture"
                "accidents" -> "Incidents"
                "variety" -> "Lifestyle"
                "food" -> "Food & Kitchen"
                else -> fallback.categoryName
            }
        } else {
            when (catId) {
                "breaking" -> "الأخبار العاجلة"
                "local" -> "الأخبار المحلية"
                "world" -> "الأخبار العالمية"
                "politics" -> "السياسة"
                "economy" -> "الاقتصاد"
                "tech" -> "التكنولوجيا"
                "sports" -> "الرياضة"
                "art" -> "الفن"
                "accidents" -> "الحوادث"
                "variety" -> "المنوعات"
                "food" -> "أكلتي"
                else -> fallback.categoryName
            }
        }
        return catId to catName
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

    internal fun parseRfc822Date(raw: String, fallbackOffsetMs: Long = 0L): Long {
        val now = System.currentTimeMillis()
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return (now - fallbackOffsetMs).coerceAtLeast(1L)
        val utcZone = TimeZone.getTimeZone("UTC")
        val formatSpecs: List<Pair<String, TimeZone?>> = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z" to null,
            "EEE, d MMM yyyy HH:mm:ss Z" to null,
            "EEE, dd MMM yyyy HH:mm:ss zzz" to null,
            "EEE, d MMM yyyy HH:mm:ss zzz" to null,
            "dd MMM yyyy HH:mm:ss Z" to null,
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX" to null,
            "yyyy-MM-dd'T'HH:mm:ssXXX" to null,
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'" to utcZone,
            "yyyy-MM-dd'T'HH:mm:ss'Z'" to utcZone,
            "yyyy-MM-dd HH:mm:ss Z" to null,
            "yyyy-MM-dd HH:mm:ss" to utcZone
        )
        for ((pattern, tz) in formatSpecs) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.ENGLISH).apply {
                    if (tz != null) timeZone = tz
                }
                val parsed = sdf.parse(trimmed)
                if (parsed != null) return parsed.time.coerceAtMost(now)
            } catch (_: Exception) {
            }
        }
        return (now - fallbackOffsetMs).coerceAtLeast(1L)
    }

    private fun sha1Short(input: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray())
        return digest.take(8).joinToString("") { "%02x".format(it) }
    }
}
