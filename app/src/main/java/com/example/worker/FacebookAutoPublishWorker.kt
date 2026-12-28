package com.example.worker

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.WorkerParameters
import com.example.data.local.AppLanguage
import com.example.data.local.PreferencesStore
import com.example.data.model.DEEP_LINK_HOST
import com.example.data.model.NewsArticle
import com.example.data.model.VERIFIED_JOURNALIST_NAME
import com.example.data.remote.RssWireClient
import com.example.data.repository.NewsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class ManagedFacebookPage(
    val id: String,
    val name: String,
    val accessToken: String,
    val category: String = "",
    val followersCount: Long = 0L,
    val fanCount: Long = 0L
)

data class FacebookBusinessAccount(
    val id: String,
    val name: String,
    val verificationStatus: String = ""
)

data class FacebookPageEngagement(
    val pageName: String,
    val followersCount: Long,
    val fanCount: Long,
    val talkingAboutCount: Long,
    val website: String,
    val recentPostSummaries: List<String>
)

data class FacebookPublishReceipt(
    val postId: String,
    val mode: String // "banner", "video_banner", "video_mp4", or "feed"
)

data class FacebookCleanupReport(
    val scanned: Int,
    val deleted: Int,
    val kept: Int,
    val failed: Int,
    val summary: String
)

data class FacebookTargetGroup(
    val name: String,
    val urlOrId: String
) {
    fun isNumericGroupId(): Boolean = urlOrId.trim().matches(Regex("^\\d{6,}$"))
    fun resolvedUrl(): String {
        val clean = urlOrId.trim()
        return if (clean.startsWith("http", ignoreCase = true)) clean
        else "https://www.facebook.com/groups/$clean"
    }
}

data class FacebookGroupPublishResult(
    val postedViaApi: Boolean,
    val message: String,
    val groupUrl: String
)

object FacebookGraphPublisher {
    private const val GRAPH_VERSION = "v21.0"
    private const val GRAPH_BASE = "https://graph.facebook.com/$GRAPH_VERSION"
    private const val GRAPH_VIDEO_BASE = "https://graph-video.facebook.com/$GRAPH_VERSION"
    const val DEFAULT_BATCH_SIZE = 2
    internal val publishMutex = Mutex()

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    fun normalizeTitleFingerprint(title: String): String {
        return title.lowercase(Locale.ROOT)
            .replace(Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]"), "")
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .trim()
            .take(68)
    }

    fun isUsableNewsPhotoUrl(url: String): Boolean {
        val clean = url.trim()
        if (!clean.startsWith("https://", ignoreCase = true) && !clean.startsWith("http://", ignoreCase = true)) {
            return false
        }
        return !Regex("news-fallback|studio\\.jpg|og-banner\\.jpg", RegexOption.IGNORE_CASE).containsMatchIn(clean)
    }

    fun scoreArticleStrength(article: NewsArticle): Double {
        val bodyLen = (if (article.content.length >= article.summary.length) article.content else article.summary).trim().length
        var score = 0.0
        if (article.breaking || article.categoryId == "breaking") score += 100.0
        if (article.pinned) score += 50.0
        if (isUsableNewsPhotoUrl(article.imageUrl)) score += 45.0
        if (bodyLen >= 220) score += 30.0 else if (bodyLen >= 100) score += 15.0
        val publishedMs = article.publishedAt?.toDate()?.time ?: article.createdAt?.toDate()?.time ?: 0L
        if (publishedMs > 0L) {
            val ageHours = ((System.currentTimeMillis() - publishedMs).coerceAtLeast(0L)) / 3_600_000.0
            score += (24.0 - ageHours).coerceAtLeast(0.0)
        }
        return score
    }

    fun buildFormattedPost(
        article: NewsArticle,
        editionNumber: Int,
        pageName: String = "NEGM NEWS"
    ): String {
        val num = editionNumber.coerceAtLeast(1).toString().padStart(3, '0')
        val sdf = SimpleDateFormat("yyyy-MM-dd • HH:mm", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Africa/Cairo")
        }
        val timestamp = sdf.format(Date())
        val isBreaking = article.breaking || article.categoryId == "breaking"
        val safePage = pageName.ifBlank { "NEGM NEWS" }
        val leadTag = when {
            isBreaking -> "🚨 عاجل ومؤكد"
            article.categoryId == "economy" -> "📊 اقتصاد وأسواق"
            article.categoryId == "tech" -> "💻 تكنولوجيا"
            article.categoryId == "sports" -> "⚽ رياضة"
            article.categoryId == "politics" -> "🏛️ سياسة"
            article.categoryId == "world" -> "🌍 أخبار العالم"
            article.categoryId == "local" -> "📍 أخبار محلية"
            else -> "📰 تغطية خاصة"
        }
        val categoryTag = article.categoryName.ifBlank { "أخبار" }
        val rawTitle = article.title.trim()
        val rawSummary = article.summary.trim()
        val rawContent = article.content.trim()
        val fullBody = (if (rawContent.length > rawSummary.length) rawContent else rawSummary.ifBlank { rawContent }).take(2600)
        val paragraphs = fullBody
            .split(Regex("\\n+"))
            .map { it.trim() }
            .filter { it.length > 10 && it != rawTitle }
            .take(10)
        val source = article.sourceName.ifBlank { "نجم نيوز" }
        val articleUrl = "$DEEP_LINK_HOST/?news=${URLEncoder.encode(article.id, "UTF-8")}"
        val hashCat = categoryTag.replace(Regex("[^\\p{L}\\p{N}]+"), "_").ifBlank { "أخبار" }

        // Headline FIRST on line 1 so Facebook feed never hides the news behind "...المزيد"
        return buildString {
            appendLine("$leadTag | $rawTitle")
            appendLine()
            if (rawSummary.isNotBlank() && rawSummary != rawTitle &&
                (paragraphs.isEmpty() || !paragraphs.first().startsWith(rawSummary.take(40)))
            ) {
                appendLine(rawSummary)
                appendLine()
            }
            when {
                paragraphs.size > 1 -> {
                    paragraphs.forEachIndexed { idx, line ->
                        appendLine("▪️ $line")
                        if (idx < paragraphs.lastIndex) appendLine()
                    }
                    appendLine()
                }
                paragraphs.size == 1 -> {
                    appendLine(paragraphs.first())
                    appendLine()
                }
                fullBody.isNotBlank() && fullBody != rawTitle -> {
                    appendLine(fullBody)
                    appendLine()
                }
            }
            appendLine("━━━━━━━━━━━━━━━━━━")
            appendLine("📺 $safePage | نشرة #$num • القسم: $categoryTag • المصدر: $source")
            appendLine("✍️ متابعة وتحرير: $VERIFIED_JOURNALIST_NAME ✓")
            appendLine("🕒 توقيت القاهرة: $timestamp")
            appendLine("🔗 اقرأ التفاصيل الكاملة: $articleUrl")
            append(buildHighReachHashtags(article, categoryTag))
        }
    }

    /** Generates high-reach Arabic + English + dynamic headline-topic hashtags for maximum Facebook discovery. */
    fun buildHighReachHashtags(article: NewsArticle, categoryTag: String = article.categoryName): String {
        val tags = linkedSetOf("#نجم_نيوز", "#NEGM_NEWS", "#عاجل_الآن", "#أخبار_اليوم")
        val hashCat = categoryTag.replace(Regex("[^\\p{L}\\p{N}]+"), "_").trim('_')
        if (hashCat.isNotBlank()) tags.add("#$hashCat")
        when (article.categoryId) {
            "economy" -> tags.addAll(listOf("#اقتصاد", "#أسواق", "#الدولار", "#الذهب", "#أخبار_الاقتصاد"))
            "tech" -> tags.addAll(listOf("#تكنولوجيا", "#الذكاء_الاصطناعي", "#تقنية", "#TechNews"))
            "sports" -> tags.addAll(listOf("#رياضة", "#كرة_القدم", "#مباريات_اليوم", "#كورة"))
            "politics" -> tags.addAll(listOf("#سياسة", "#الشرق_الأوسط", "#تحليل_سياسي"))
            "world" -> tags.addAll(listOf("#أخبار_العالم", "#عاجل", "#الشرق_الأوسط", "#WorldNews"))
            "local" -> tags.addAll(listOf("#أخبار_محلية", "#مصر", "#عاجل_مصر"))
            else -> tags.addAll(listOf("#عاجل", "#أخبار_مباشرة"))
        }
        val stopWords = setOf(
            "من", "في", "على", "إلى", "عن", "مع", "بعد", "قبل", "بين", "حول", "وسط", "تحت", "فوق", "ضد", "نحو",
            "الذي", "التي", "هذا", "هذه", "ذلك", "كيف", "لماذا", "أعلن", "قالت", "يقول", "أكد", "يكشف", "يواجه"
        )
        article.title.split(Regex("[^\\p{L}\\p{N}]+"))
            .map { it.trim() }
            .filter { it.length in 4..18 && it !in stopWords && !it.all { ch -> ch.isDigit() } }
            .distinct()
            .take(3)
            .forEach { kw -> tags.add("#$kw") }
        tags.addAll(listOf("#تريند", "#متابعة_مباشرة", "#شاهد"))
        return tags.take(12).joinToString(" ")
    }

    /** Permission: pages_show_list (with direct Page Token /me fallback). */
    suspend fun fetchManagedPages(userAccessToken: String): Result<List<ManagedFacebookPage>> =
        withContext(Dispatchers.IO) {
            val cleanToken = userAccessToken.trim()
            if (cleanToken.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("يرجى إدخال رمز الوصول (Access Token) أولاً."))
            }
            try {
                val encodedToken = URLEncoder.encode(cleanToken, "UTF-8")
                val accountsUrl = "$GRAPH_BASE/me/accounts?fields=id,name,access_token,category,followers_count,fan_count&access_token=$encodedToken"
                val pages = mutableListOf<ManagedFacebookPage>()
                var accountsError: String? = null

                client.newCall(Request.Builder().url(accountsUrl).get().build()).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    val json = runCatching { JSONObject(raw) }.getOrNull()
                    if (resp.isSuccessful) {
                        val arr = json?.optJSONArray("data")
                        if (arr != null) {
                            for (i in 0 until arr.length()) {
                                val obj = arr.optJSONObject(i) ?: continue
                                val id = obj.optString("id")
                                val name = obj.optString("name")
                                val token = obj.optString("access_token").ifBlank { cleanToken }
                                if (id.isNotBlank() && name.isNotBlank()) {
                                    pages.add(
                                        ManagedFacebookPage(
                                            id = id,
                                            name = name,
                                            accessToken = token,
                                            category = obj.optString("category"),
                                            followersCount = obj.optLong("followers_count", 0L),
                                            fanCount = obj.optLong("fan_count", 0L)
                                        )
                                    )
                                }
                            }
                        }
                    } else {
                        accountsError = json?.optJSONObject("error")?.optString("message")
                            ?.takeIf { it.isNotBlank() }
                            ?: "HTTP ${resp.code}"
                    }
                }

                // Direct Page Access Token fallback: /me?fields=id,name,...
                if (pages.isEmpty()) {
                    val meUrl = "$GRAPH_BASE/me?fields=id,name,category,followers_count,fan_count&access_token=$encodedToken"
                    client.newCall(Request.Builder().url(meUrl).get().build()).execute().use { meResp ->
                        val meRaw = meResp.body?.string().orEmpty()
                        val meJson = runCatching { JSONObject(meRaw) }.getOrNull()
                        if (meResp.isSuccessful) {
                            val id = meJson?.optString("id").orEmpty()
                            val name = meJson?.optString("name").orEmpty().ifBlank { "Facebook Page" }
                            if (id.isNotBlank()) {
                                pages.add(
                                    ManagedFacebookPage(
                                        id = id,
                                        name = name,
                                        accessToken = cleanToken,
                                        category = meJson?.optString("category").orEmpty(),
                                        followersCount = meJson?.optLong("followers_count", 0L) ?: 0L,
                                        fanCount = meJson?.optLong("fan_count", 0L) ?: 0L
                                    )
                                )
                            }
                        } else if (accountsError.isNullOrBlank()) {
                            accountsError = meJson?.optJSONObject("error")?.optString("message")
                                ?.takeIf { it.isNotBlank() }
                                ?: "HTTP ${meResp.code}"
                        }
                    }
                }

                if (pages.isEmpty()) {
                    val reason = accountsError?.let { "خطأ Meta API: $it" }
                        ?: "لم يتم العثور على صفحات مُدارة مرتبطة بهذا الرمز (تحقق من صلاحية pages_show_list / pages_manage_posts)."
                    Result.failure(IllegalStateException(reason))
                } else {
                    Result.success(pages)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /** Permission: business_management. */
    suspend fun fetchBusinessAccounts(accessToken: String): Result<List<FacebookBusinessAccount>> =
        withContext(Dispatchers.IO) {
            val clean = accessToken.trim()
            if (clean.isBlank()) return@withContext Result.success(emptyList())
            try {
                val url = "$GRAPH_BASE/me/businesses?fields=id,name,verification_status&access_token=${URLEncoder.encode(clean, "UTF-8")}"
                client.newCall(Request.Builder().url(url).get().build()).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    val json = runCatching { JSONObject(raw) }.getOrNull()
                    if (!resp.isSuccessful) return@withContext Result.success(emptyList())
                    val arr = json?.optJSONArray("data") ?: return@withContext Result.success(emptyList())
                    val list = mutableListOf<FacebookBusinessAccount>()
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val id = obj.optString("id")
                        val name = obj.optString("name")
                        if (id.isNotBlank() && name.isNotBlank()) {
                            list.add(FacebookBusinessAccount(id, name, obj.optString("verification_status")))
                        }
                    }
                    Result.success(list)
                }
            } catch (e: Exception) {
                Result.success(emptyList())
            }
        }

    /** Permission: pages_read_engagement. */
    suspend fun fetchPageEngagement(pageId: String, pageAccessToken: String): Result<FacebookPageEngagement> =
        withContext(Dispatchers.IO) {
            val pid = pageId.trim()
            val tok = pageAccessToken.trim()
            if (pid.isBlank() || tok.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("يرجى تحديد الصفحة والرمز أولاً."))
            }
            try {
                val encTok = URLEncoder.encode(tok, "UTF-8")
                val metaUrl = "$GRAPH_BASE/$pid?fields=name,fan_count,followers_count,talking_about_count,website&access_token=$encTok"
                val metaJson = client.newCall(Request.Builder().url(metaUrl).get().build()).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    val obj = runCatching { JSONObject(raw) }.getOrNull()
                    if (!resp.isSuccessful || obj == null) {
                        val msg = obj?.optJSONObject("error")?.optString("message").orEmpty().ifBlank { "HTTP ${resp.code}" }
                        return@withContext Result.failure(IllegalStateException("تعذر قراءة إحصائيات الصفحة: $msg"))
                    }
                    obj
                }
                val summaries = mutableListOf<String>()
                val postsUrl = "$GRAPH_BASE/$pid/posts?fields=id,message,shares,reactions.summary(total_count),comments.summary(total_count)&limit=5&access_token=$encTok"
                runCatching {
                    client.newCall(Request.Builder().url(postsUrl).get().build()).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val arr = JSONObject(resp.body?.string().orEmpty()).optJSONArray("data")
                            if (arr != null) {
                                for (i in 0 until arr.length()) {
                                    val p = arr.optJSONObject(i) ?: continue
                                    val postId = p.optString("id")
                                    val rx = p.optJSONObject("reactions")?.optJSONObject("summary")?.optInt("total_count", 0) ?: 0
                                    val cm = p.optJSONObject("comments")?.optJSONObject("summary")?.optInt("total_count", 0) ?: 0
                                    val sh = p.optJSONObject("shares")?.optInt("count", 0) ?: 0
                                    var views = -1L
                                    if (postId.isNotBlank()) {
                                        runCatching {
                                            val insUrl = "$GRAPH_BASE/$postId/insights?metric=post_impressions_unique,post_impressions&access_token=$encTok"
                                            client.newCall(Request.Builder().url(insUrl).get().build()).execute().use { insResp ->
                                                if (insResp.isSuccessful) {
                                                    val insArr = JSONObject(insResp.body?.string().orEmpty()).optJSONArray("data")
                                                    if (insArr != null) {
                                                        for (j in 0 until insArr.length()) {
                                                            val m = insArr.optJSONObject(j) ?: continue
                                                            val v = m.optJSONArray("values")?.optJSONObject(0)?.optLong("value", -1L) ?: -1L
                                                            if (v > views) views = v
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    val viewLabel = if (views >= 0L) " • 👁 $views" else ""
                                    val snip = p.optString("message", "منشور").replace(Regex("\\s+"), " ").take(46)
                                    summaries.add("${i + 1}) $snip… (👍 $rx • 💬 $cm • ↗ $sh$viewLabel)")
                                }
                            }
                        }
                    }
                }
                Result.success(
                    FacebookPageEngagement(
                        pageName = metaJson.optString("name", pid),
                        followersCount = metaJson.optLong("followers_count", 0L),
                        fanCount = metaJson.optLong("fan_count", 0L),
                        talkingAboutCount = metaJson.optLong("talking_about_count", 0L),
                        website = metaJson.optString("website"),
                        recentPostSummaries = summaries
                    )
                )
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /** Permission: pages_manage_metadata. */
    suspend fun updatePageWebsiteMetadata(
        pageId: String,
        pageAccessToken: String,
        websiteUrl: String = DEEP_LINK_HOST
    ): Result<String> = withContext(Dispatchers.IO) {
        val pid = pageId.trim()
        val tok = pageAccessToken.trim()
        if (pid.isBlank() || tok.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("يرجى تحديد الصفحة والرمز أولاً."))
        }
        try {
            val form = FormBody.Builder()
                .add("website", websiteUrl.trim())
                .add("access_token", tok)
                .build()
            val req = Request.Builder().url("$GRAPH_BASE/$pid").post(form).build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(raw) }.getOrNull()
                if (!resp.isSuccessful || json?.optBoolean("success", true) == false) {
                    val msg = json?.optJSONObject("error")?.optString("message").orEmpty().ifBlank { "HTTP ${resp.code}" }
                    return@withContext Result.failure(IllegalStateException("تعذر تحديث بيانات الصفحة: $msg"))
                }
                Result.success(websiteUrl.trim())
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Permission: pages_manage_posts.
     * Publishes as a REAL HD NEWS PHOTO (/photos) with the FULL story caption when the article has a real image URL
     * so Facebook never replaces the post with the generic homepage link banner.
     * Falls back cleanly to a full-text /feed post WITHOUT passing `link=` so no homepage card hijacks the story.
     */
    suspend fun publishArticleToPage(
        pageId: String,
        pageAccessToken: String,
        article: NewsArticle,
        editionNumber: Int,
        pageName: String = "NEGM NEWS",
        appContext: Context? = null
    ): Result<FacebookPublishReceipt> = withContext(Dispatchers.IO) {
        val cleanPageId = pageId.trim()
        val cleanToken = pageAccessToken.trim()
        if (cleanPageId.isBlank() || cleanToken.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("يرجى تحديد معرف الصفحة وإدخال Page Access Token صالح.")
            )
        }
        try {
            // Hydrate full multi-paragraph story from source HTML when RSS snippet is short
            var enrichedArticle = article
            if (article.content.trim().length < 350 && article.sourceUrl.startsWith("http")) {
                runCatching {
                    val extracted = RssWireClient().fetchFullArticleContent(
                        articleUrl = article.sourceUrl,
                        fallbackSummary = article.summary,
                        sourceName = article.sourceName,
                        language = AppLanguage.AR
                    )
                    val bestText = extracted?.fullContent?.trim().orEmpty()
                    if (bestText.length > enrichedArticle.content.trim().length) {
                        enrichedArticle = enrichedArticle.copy(
                            content = bestText,
                            summary = enrichedArticle.summary.ifBlank { bestText.take(260) }
                        )
                    }
                }
            }

            val fullStory = buildFormattedPost(enrichedArticle, editionNumber, pageName)

            // 1) PRIMARY (STRICT on Android): Render & upload 1080x1080 branded NEGM NEWS broadcast banner JPEG directly
            if (appContext != null) {
                val bannerBytes = FacebookBannerGenerator.generateBannerJpeg(
                    context = appContext,
                    article = enrichedArticle,
                    editionNumber = editionNumber,
                    pageName = pageName
                )
                if (bannerBytes == null || bannerBytes.isEmpty()) {
                    return@withContext Result.failure(
                        IllegalStateException("تعذر توليد بنر نجم نيوز للخبر — تم تأجيل النشر لمنع نشر صورة بدون بنر.")
                    )
                }
                val multipart = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("caption", fullStory)
                    .addFormDataPart("published", "true")
                    .addFormDataPart("access_token", cleanToken)
                    .addFormDataPart(
                        "source",
                        "negm_news_banner_$editionNumber.jpg",
                        bannerBytes.toRequestBody("image/jpeg".toMediaType())
                    )
                    .build()
                val bannerReq = Request.Builder()
                    .url("$GRAPH_BASE/$cleanPageId/photos")
                    .post(multipart)
                    .build()
                client.newCall(bannerReq).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    val json = runCatching { JSONObject(raw) }.getOrNull()
                    if (resp.isSuccessful) {
                        val pid = json?.optString("post_id").orEmpty()
                            .ifBlank { json?.optString("id").orEmpty() }
                            .ifBlank { "published" }
                        return@withContext Result.success(FacebookPublishReceipt(pid, "banner"))
                    }
                    val apiMsg = json?.optJSONObject("error")?.optString("message")
                        ?.takeIf { it.isNotBlank() } ?: "HTTP ${resp.code}"
                    return@withContext Result.failure(IllegalStateException("فشل رفع بنر نجم نيوز إلى Meta: $apiMsg"))
                }
            }

            // 2) Fallback: /{pageId}/photos with real article photo URL + full caption
            if (isUsableNewsPhotoUrl(enrichedArticle.imageUrl)) {
                val photoForm = FormBody.Builder()
                    .add("url", enrichedArticle.imageUrl.trim())
                    .add("caption", fullStory)
                    .add("published", "true")
                    .add("access_token", cleanToken)
                    .build()
                val photoReq = Request.Builder()
                    .url("$GRAPH_BASE/$cleanPageId/photos")
                    .post(photoForm)
                    .build()
                runCatching {
                    client.newCall(photoReq).execute().use { resp ->
                        val raw = resp.body?.string().orEmpty()
                        val json = runCatching { JSONObject(raw) }.getOrNull()
                        if (resp.isSuccessful) {
                            val pid = json?.optString("post_id").orEmpty()
                                .ifBlank { json?.optString("id").orEmpty() }
                                .ifBlank { "published" }
                            return@withContext Result.success(FacebookPublishReceipt(pid, "photo"))
                        }
                    }
                }
            }

            // 3) Final fallback: /{pageId}/feed with full story text ONLY (no `link=` param to prevent generic site preview)
            val feedForm = FormBody.Builder()
                .add("message", fullStory)
                .add("access_token", cleanToken)
                .build()
            val req = Request.Builder()
                .url("$GRAPH_BASE/$cleanPageId/feed")
                .post(feedForm)
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(raw) }.getOrNull()
                if (!resp.isSuccessful) {
                    val apiMsg = json?.optJSONObject("error")?.optString("message")
                        ?.takeIf { it.isNotBlank() }
                        ?: "HTTP ${resp.code}"
                    return@withContext Result.failure(IllegalStateException("فشل النشر عبر Meta: $apiMsg"))
                }
                val postId = json?.optString("id").orEmpty().ifBlank { "published" }
                Result.success(FacebookPublishReceipt(postId, "feed"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Extract normalized headline fingerprint from an existing live Facebook post message. */
    fun extractLivePostFingerprint(message: String): String {
        val candidateLine = message.lineSequence()
            .map { it.trim() }
            .firstOrNull { line ->
                line.length > 10 &&
                    !line.contains("━") &&
                    !line.contains("نشرة #") &&
                    !line.contains("نشرة فيديو #") &&
                    !line.contains("متابعة وتحرير") &&
                    !line.contains("توقيت القاهرة") &&
                    !line.contains("اقرأ التفاصيل") &&
                    !line.startsWith("#") &&
                    !line.equals("negm news", ignoreCase = true)
            }
            .orEmpty()
        val cleaned = if (candidateLine.contains("|")) {
            val after = candidateLine.substringAfter("|").trim()
            val before = candidateLine.substringBefore("|").trim()
            if (after.contains("نشرة") || after.contains("negm", ignoreCase = true)) before else after
        } else {
            candidateLine
        }
        return normalizeTitleFingerprint(cleaned)
    }

    private fun tokenizeForSimilarity(normalized: String): Set<String> {
        val stop = setOf("من", "في", "على", "إلى", "عن", "مع", "بعد", "قبل", "بين", "حول", "وسط", "عاجل", "أخبار", "تقرير", "خاص", "العالم", "اليوم")
        return normalized.split(" ")
            .map { it.trim() }
            .filter { it.length >= 3 && it !in stop }
            .toSet()
    }

    fun isTitleSimilarToAny(title: String, existingNormalizedTitles: Set<String>): Boolean {
        val norm = normalizeTitleFingerprint(title)
        if (norm.isBlank()) return false
        if (norm in existingNormalizedTitles) return true
        val prefix = norm.take(30)
        if (prefix.length >= 22 && existingNormalizedTitles.any { it.startsWith(prefix) || norm.startsWith(it.take(30)) && it.length >= 22 }) {
            return true
        }
        val tokens = tokenizeForSimilarity(norm)
        if (tokens.size < 3) return false
        for (existing in existingNormalizedTitles) {
            val exTokens = tokenizeForSimilarity(existing)
            if (exTokens.size < 3) continue
            val intersection = tokens.intersect(exTokens).size
            val union = tokens.union(exTokens).size
            if (union > 0 && (intersection.toDouble() / union.toDouble()) >= 0.62) {
                return true
            }
        }
        return false
    }

    data class LivePageAuditResult(
        val ok: Boolean,
        val fingerprints: Set<String> = emptySet(),
        val articleIds: Set<String> = emptySet(),
        val highestEdition: Int = 0,
        val duplicatePostIdsToDelete: List<String> = emptyList(),
        val errorMessage: String = ""
    )

    /**
     * Scans up to 100 live Facebook Page posts (fail-closed on network/API errors) to collect:
     * - normalized headline fingerprints
     * - embedded `?news=<id>` IDs
     * - highest `نشرة #NNN` edition number
     * - older duplicate post IDs for automatic silent cleanup
     */
    suspend fun auditLivePagePosts(
        pageId: String,
        pageAccessToken: String,
        limit: Int = 100
    ): LivePageAuditResult = withContext(Dispatchers.IO) {
        val pid = pageId.trim()
        val tok = pageAccessToken.trim()
        if (pid.isBlank() || tok.isBlank()) {
            return@withContext LivePageAuditResult(ok = false, errorMessage = "بيانات الصفحة غير مكتملة.")
        }
        try {
            val encTok = URLEncoder.encode(tok, "UTF-8")
            val primaryUrl = "$GRAPH_BASE/$pid/posts?fields=id,message,full_picture,created_time&limit=$limit&access_token=$encTok"
            val rawPosts = mutableListOf<Triple<String, String, Boolean>>()
            var lastError = ""
            var fetchSucceeded = false

            for (url in listOf(
                primaryUrl,
                "$GRAPH_BASE/$pid/published_posts?fields=id,message,full_picture,created_time&limit=$limit&access_token=$encTok"
            )) {
                client.newCall(Request.Builder().url(url).get().build()).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    val json = runCatching { JSONObject(body) }.getOrNull()
                    if (resp.isSuccessful && json != null) {
                        val arr = json.optJSONArray("data")
                        if (arr != null) {
                            for (i in 0 until arr.length()) {
                                val obj = arr.optJSONObject(i) ?: continue
                                val id = obj.optString("id")
                                if (id.isNotBlank()) {
                                    rawPosts.add(
                                        Triple(
                                            id,
                                            obj.optString("message"),
                                            obj.optString("full_picture").isNotBlank()
                                        )
                                    )
                                }
                            }
                        }
                        fetchSucceeded = true
                    } else {
                        lastError = json?.optJSONObject("error")?.optString("message")
                            ?.takeIf { it.isNotBlank() } ?: "HTTP ${resp.code}"
                    }
                }
                if (fetchSucceeded) break
            }

            if (!fetchSucceeded) {
                return@withContext LivePageAuditResult(ok = false, errorMessage = lastError.ifBlank { "تعذر فحص منشورات الصفحة" })
            }

            val fps = mutableSetOf<String>()
            val ids = mutableSetOf<String>()
            var maxEd = 0
            val editionRegex = Regex("نشرة\\s*#(\\d{1,5})")
            val newsIdRegex = Regex("[?&]news=([a-zA-Z0-9_-]+)")
            val keptFingerprints = mutableListOf<String>()
            val duplicateIds = mutableListOf<String>()

            // Posts arrive newest-first: keep newest post (preferring posts with picture) and flag duplicates
            val ordered = rawPosts.sortedByDescending { (_, _, hasPic) -> if (hasPic) 1 else 0 }
            for ((postId, msg, _) in ordered) {
                editionRegex.findAll(msg).forEach { m ->
                    val n = m.groupValues[1].toIntOrNull() ?: 0
                    if (n > maxEd) maxEd = n
                }
                newsIdRegex.find(msg)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }?.let { ids.add(it) }
                val fp = extractLivePostFingerprint(msg)
                if (fp.length >= 12) {
                    if (isTitleSimilarToAny(fp, keptFingerprints.toSet())) {
                        duplicateIds.add(postId)
                    } else {
                        keptFingerprints.add(fp)
                        fps.add(fp)
                    }
                }
            }

            LivePageAuditResult(
                ok = true,
                fingerprints = fps,
                articleIds = ids,
                highestEdition = maxEd,
                duplicatePostIdsToDelete = duplicateIds.distinct()
            )
        } catch (e: Exception) {
            LivePageAuditResult(ok = false, errorMessage = e.message ?: "خطأ اتصال بـ Facebook")
        }
    }

    /** Silently deletes known duplicate post IDs on the Facebook Page. */
    suspend fun deleteDuplicatePostsQuietly(pageAccessToken: String, postIds: List<String>): Int = withContext(Dispatchers.IO) {
        if (postIds.isEmpty() || pageAccessToken.isBlank()) return@withContext 0
        val encTok = URLEncoder.encode(pageAccessToken.trim(), "UTF-8")
        var deleted = 0
        for (postId in postIds.take(15)) {
            val ok = runCatching {
                val delUrl = "$GRAPH_BASE/$postId?access_token=$encTok"
                client.newCall(Request.Builder().url(delUrl).delete().build()).execute().use { it.isSuccessful }
            }.getOrDefault(false)
            if (ok) deleted++
            delay(180L)
        }
        deleted
    }

    /** Fetches live post title fingerprints from Facebook to guarantee zero duplicates across Android + Web. */
    suspend fun fetchLivePageTitleFingerprints(
        pageId: String,
        pageAccessToken: String,
        limit: Int = 80
    ): Set<String> {
        val audit = auditLivePagePosts(pageId, pageAccessToken, limit)
        if (!audit.ok) return emptySet()
        return audit.fingerprints + audit.articleIds.map { "id:$it" }
    }

    /** Returns the highest live `#NNN` edition number found on the Facebook Page so Android & Web stay synchronized. */
    suspend fun fetchHighestLiveEditionNumber(
        pageId: String,
        pageAccessToken: String,
        limit: Int = 25
    ): Int = withContext(Dispatchers.IO) {
        val pid = pageId.trim()
        val tok = pageAccessToken.trim()
        if (pid.isBlank() || tok.isBlank()) return@withContext 0
        runCatching {
            val encTok = URLEncoder.encode(tok, "UTF-8")
            val url = "$GRAPH_BASE/$pid/posts?fields=message&limit=$limit&access_token=$encTok"
            client.newCall(Request.Builder().url(url).get().build()).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext 0
                val arr = JSONObject(resp.body?.string().orEmpty()).optJSONArray("data") ?: return@withContext 0
                var maxEd = 0
                val regex = Regex("نشرة\\s*#(\\d{1,5})")
                for (i in 0 until arr.length()) {
                    val msg = arr.optJSONObject(i)?.optString("message").orEmpty()
                    regex.findAll(msg).forEach { m ->
                        val n = m.groupValues[1].toIntOrNull() ?: 0
                        if (n > maxEd) maxEd = n
                    }
                }
                maxEd
            }
        }.getOrDefault(0)
    }

    /**
     * Attempts direct Meta Graph API Group publish when a numeric Group ID is provided.
     * Note: Meta deprecated `publish_to_groups` on Graph API v19+; on API rejection we cleanly
     * signal the UI to launch the ready-to-paste Facebook Group share flow (banner + full hashtags).
     */
    suspend fun tryPublishToFacebookGroup(
        appContext: Context,
        group: FacebookTargetGroup,
        pageAccessToken: String,
        article: NewsArticle,
        editionNumber: Int,
        pageName: String = "NEGM NEWS"
    ): FacebookGroupPublishResult = withContext(Dispatchers.IO) {
        val groupUrl = group.resolvedUrl()
        val cleanTok = pageAccessToken.trim()
        if (!group.isNumericGroupId() || cleanTok.isBlank()) {
            return@withContext FacebookGroupPublishResult(
                postedViaApi = false,
                message = "تم تجهيز المنشور والبنر + الهاشتاجات القوية للمجموعة «${group.name}» — الصقه مباشرة في المجموعة.",
                groupUrl = groupUrl
            )
        }
        val caption = buildFormattedPost(article, editionNumber, pageName)
        val bannerBytes = FacebookBannerGenerator.generateBannerJpeg(appContext, article, editionNumber, pageName)
        val apiOutcome = runCatching {
            val req = if (bannerBytes != null && bannerBytes.isNotEmpty()) {
                val mp = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("caption", caption)
                    .addFormDataPart("access_token", cleanTok)
                    .addFormDataPart("source", "negm_group_$editionNumber.jpg", bannerBytes.toRequestBody("image/jpeg".toMediaType()))
                    .build()
                Request.Builder().url("$GRAPH_BASE/${group.urlOrId.trim()}/photos").post(mp).build()
            } else {
                val form = FormBody.Builder()
                    .add("message", caption)
                    .add("access_token", cleanTok)
                    .build()
                Request.Builder().url("$GRAPH_BASE/${group.urlOrId.trim()}/feed").post(form).build()
            }
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val id = runCatching { JSONObject(resp.body?.string().orEmpty()).optString("id") }.getOrDefault("")
                    return@runCatching true to "✓ تم النشر مباشرة في المجموعة «${group.name}» ($id)"
                }
                val err = runCatching { JSONObject(resp.body?.string().orEmpty()).optJSONObject("error")?.optString("message") }.getOrNull().orEmpty()
                false to "Meta قيّدت النشر التلقائي للمجموعات (${err.ifBlank { "HTTP ${resp.code}" }}) — تم فتح المجموعة مع نسخ الخبر والهاشتاجات للّصق السريع!"
            }
        }.getOrElse {
            false to "تم فتح المجموعة «${group.name}» مع نسخ الخبر والهاشتاجات للّصق الفوري!"
        }
        FacebookGroupPublishResult(apiOutcome.first, apiOutcome.second, groupUrl)
    }

    /**
     * Scans the latest posts on the Facebook Page and deletes duplicate stories and broken text-only orphans,
     * keeping the strongest/newest post with media for each unique news story.
     */
    suspend fun scanAndCleanupPagePosts(
        pageId: String,
        pageAccessToken: String,
        limit: Int = 40
    ): Result<FacebookCleanupReport> = withContext(Dispatchers.IO) {
        val pid = pageId.trim()
        val tok = pageAccessToken.trim()
        if (pid.isBlank() || tok.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("يرجى تحديد معرف الصفحة والرمز أولاً."))
        }
        try {
            val encTok = URLEncoder.encode(tok, "UTF-8")
            val listUrl = "$GRAPH_BASE/$pid/posts?fields=id,message,full_picture,created_time&limit=$limit&access_token=$encTok"
            val posts = client.newCall(Request.Builder().url(listUrl).get().build()).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(raw) }.getOrNull()
                if (!resp.isSuccessful || json == null) {
                    val err = json?.optJSONObject("error")?.optString("message").orEmpty().ifBlank { "HTTP ${resp.code}" }
                    return@withContext Result.failure(IllegalStateException("تعذر قراءة منشورات الصفحة: $err"))
                }
                val arr = json.optJSONArray("data") ?: return@withContext Result.success(
                    FacebookCleanupReport(0, 0, 0, 0, "لا توجد منشورات للفحص.")
                )
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val id = obj.optString("id")
                        if (id.isNotBlank()) {
                            add(
                                Triple(
                                    id,
                                    obj.optString("message"),
                                    obj.optString("full_picture").isNotBlank()
                                )
                            )
                        }
                    }
                }
            }

            val seenStoryKeeper = mutableSetOf<String>()
            val toDelete = mutableListOf<String>()
            var kept = 0

            // First pass: keep the first (newest) media post for each story fingerprint
            val grouped = posts.groupBy { (_, msg, _) ->
                extractLivePostFingerprint(msg).takeIf { it.length >= 12 } ?: "unique_${msg.hashCode()}"
            }
            for ((fp, group) in grouped) {
                if (fp.startsWith("unique_")) {
                    for ((id, msg, hasPic) in group) {
                        val isBrokenOrphan = !hasPic && (
                            msg.isBlank() ||
                                msg.contains("تغطية خاصة #") ||
                                msg.contains("ملف الاقتصاد | نشرة #")
                            )
                        if (isBrokenOrphan) toDelete.add(id) else kept++
                    }
                    continue
                }
                val sorted = group.sortedByDescending { (_, _, hasPic) -> if (hasPic) 1 else 0 }
                val winner = sorted.first()
                seenStoryKeeper.add(winner.first)
                kept++
                sorted.drop(1).forEach { (id, _, _) -> toDelete.add(id) }
                // Also drop single text-only old broken auto-posts without media
                if (!winner.third && (winner.second.contains("نشرة #00") || winner.second.contains("ملف الاقتصاد |"))) {
                    toDelete.add(winner.first)
                    kept--
                }
            }

            var deleted = 0
            var failed = 0
            for (postId in toDelete.distinct()) {
                val delUrl = "$GRAPH_BASE/$postId?access_token=$encTok"
                val ok = runCatching {
                    client.newCall(Request.Builder().url(delUrl).delete().build()).execute().use { it.isSuccessful }
                }.getOrDefault(false)
                if (ok) deleted++ else failed++
                delay(250L)
            }

            val summary = if (toDelete.isEmpty()) {
                "✓ الصفحة نظيفة تماماً (${posts.size} منشور مفحوص، لا توجد منشورات مكررة أو تالفة)."
            } else {
                "🧹 تم تنظيف الصفحة: حذف $deleted منشور مكرر/بدون بنر من أصل ${posts.size} • تم الاحتفاظ بـ $kept منشور" +
                    (if (failed > 0) " • تعذر حذف $failed" else "")
            }
            Result.success(FacebookCleanupReport(posts.size, deleted, kept, failed, summary))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Publishes a YouTube/Live video report with a crisp 1280x720 HD glowing Play-icon poster banner. */
    suspend fun publishVideoBannerToPage(
        appContext: Context,
        pageId: String,
        pageAccessToken: String,
        title: String,
        description: String,
        channelName: String,
        thumbUrl: String,
        watchUrl: String,
        editionNumber: Int,
        pageName: String = "NEGM NEWS",
        isLive: Boolean = false
    ): Result<FacebookPublishReceipt> = withContext(Dispatchers.IO) {
        val cleanPageId = pageId.trim()
        val cleanToken = pageAccessToken.trim()
        if (cleanPageId.isBlank() || cleanToken.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("يرجى تحديد معرف الصفحة والرمز أولاً."))
        }
        try {
            val bannerBytes = FacebookBannerGenerator.generateVideoBannerJpeg(
                context = appContext,
                title = title,
                channelName = channelName,
                thumbUrl = thumbUrl,
                pageName = pageName,
                editionNumber = editionNumber,
                isLive = isLive
            ) ?: return@withContext Result.failure(IllegalStateException("تعذر تجهيز بنر الفيديو."))

            val numStr = editionNumber.coerceAtLeast(1).toString().padStart(3, '0')
            val caption = buildString {
                appendLine("${if (isLive) "🔴 بث مباشر الآن" else "▶️ تقرير فيديو حصري"} | ${title.trim()}")
                appendLine()
                if (description.isNotBlank()) {
                    appendLine(description.trim().take(1200))
                    appendLine()
                }
                appendLine("📺 شاهد الفيديو الكامل الآن: $watchUrl")
                appendLine("━━━━━━━━━━━━━━━━━━")
                appendLine("🎬 $pageName • نشرة فيديو #$numStr • القناة: $channelName")
                appendLine("✍️ متابعة: $VERIFIED_JOURNALIST_NAME ✓")
                append("#نجم_نيوز #NEGM_NEWS #فيديو #عاجل #بث_مباشر")
            }

            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("caption", caption)
                .addFormDataPart("published", "true")
                .addFormDataPart("access_token", cleanToken)
                .addFormDataPart(
                    "source",
                    "negm_video_banner_$editionNumber.jpg",
                    bannerBytes.toRequestBody("image/jpeg".toMediaType())
                )
                .build()
            val req = Request.Builder()
                .url("$GRAPH_BASE/$cleanPageId/photos")
                .post(multipart)
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(raw) }.getOrNull()
                if (!resp.isSuccessful) {
                    val apiMsg = json?.optJSONObject("error")?.optString("message").orEmpty().ifBlank { "HTTP ${resp.code}" }
                    return@withContext Result.failure(IllegalStateException("تعذر نشر تقرير الفيديو: $apiMsg"))
                }
                val pid = json?.optString("post_id").orEmpty().ifBlank { json?.optString("id").orEmpty() }.ifBlank { "published" }
                Result.success(FacebookPublishReceipt(pid, "video_banner"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Uploads a real MP4 video file directly to Facebook Page /{pageId}/videos. */
    suspend fun publishRealMp4VideoToPage(
        pageId: String,
        pageAccessToken: String,
        videoFile: java.io.File,
        title: String,
        description: String
    ): Result<FacebookPublishReceipt> = withContext(Dispatchers.IO) {
        val cleanPageId = pageId.trim()
        val cleanToken = pageAccessToken.trim()
        if (cleanPageId.isBlank() || cleanToken.isBlank() || !videoFile.exists()) {
            return@withContext Result.failure(IllegalArgumentException("بيانات الفيديو أو الصفحة غير مكتملة."))
        }
        try {
            val bytes = videoFile.readBytes()
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("title", title.trim().take(180))
                .addFormDataPart("description", description.trim())
                .addFormDataPart("access_token", cleanToken)
                .addFormDataPart(
                    "source",
                    videoFile.name,
                    bytes.toRequestBody("video/mp4".toMediaType())
                )
                .build()
            val req = Request.Builder()
                .url("$GRAPH_VIDEO_BASE/$cleanPageId/videos")
                .post(multipart)
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(raw) }.getOrNull()
                if (!resp.isSuccessful) {
                    val apiMsg = json?.optJSONObject("error")?.optString("message").orEmpty().ifBlank { "HTTP ${resp.code}" }
                    return@withContext Result.failure(IllegalStateException("فشل رفع الفيديو الحقيقي لفيسبوك: $apiMsg"))
                }
                val vidId = json?.optString("id").orEmpty().ifBlank { "uploaded" }
                Result.success(FacebookPublishReceipt(vidId, "video_mp4"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Reusable in-process batch publisher called by both WorkManager AND the 2-minute foreground loop
     * so publishing stays rock-solid even when Android Doze throttles background jobs.
     */
    suspend fun runBatchNow(applicationContext: Context, isManual: Boolean = false): Boolean {
        val store = PreferencesStore(applicationContext)
        val prefs = store.preferences.first()

        if (!prefs.fbAutoPublishEnabled && !isManual) {
            return true
        }
        if (prefs.fbAutoPublishPageId.isBlank() || prefs.fbAutoPublishPageToken.isBlank()) {
            store.recordFbAutoPublishStatus("بانتظار تحديد معرف الصفحة ورمز Page Access Token الصالح.")
            return true
        }

        val minGapMs = ((prefs.fbAutoPublishIntervalMinutes * 60_000L) - 25_000L).coerceAtLeast(85_000L)
        if (!isManual && prefs.fbAutoPublishLastRunMs > 0L && (System.currentTimeMillis() - prefs.fbAutoPublishLastRunMs) < minGapMs) {
            return true
        }

        if (!FacebookGraphPublisher.publishMutex.tryLock()) {
            return true
        }
        return try {
            val repo = NewsRepository(applicationContext)
            var allRecent = repo.getRecentPublishedArticlesOnce(prefs.appLanguage, limit = 100)
            val seenIds = prefs.fbAutoPublishPublishedIdsCsv.split("|").filter { it.isNotBlank() }.toMutableSet()
            val seenTitles = prefs.fbAutoPublishPublishedTitlesCsv.split("|").filter { it.isNotBlank() }.toMutableSet()

            // Fail-closed live audit against Facebook Page (up to 100 posts + auto-cleanup of any existing duplicates)
            val audit = FacebookGraphPublisher.auditLivePagePosts(
                pageId = prefs.fbAutoPublishPageId,
                pageAccessToken = prefs.fbAutoPublishPageToken,
                limit = 100
            )
            if (!audit.ok) {
                store.recordFbAutoPublishStatus("⏸ تم تأجيل الدفعة مؤقتاً لمنع التكرار (${audit.errorMessage}). سيتم إعادة المحاولة تلقائياً.")
                return false
            }
            seenIds.addAll(audit.articleIds)
            seenTitles.addAll(audit.fingerprints)

            // Auto-clean any duplicate posts found live on the page so user never has to tap cleanup manually!
            val autoDeleted = if (audit.duplicatePostIdsToDelete.isNotEmpty()) {
                FacebookGraphPublisher.deleteDuplicatePostsQuietly(
                    prefs.fbAutoPublishPageToken,
                    audit.duplicatePostIdsToDelete
                )
            } else 0

            // Auto-refresh live RSS feeds whenever unpublished fresh pool is low (< 4)
            val initialFreshCount = allRecent.count { art ->
                !seenIds.contains(art.id) && !FacebookGraphPublisher.isTitleSimilarToAny(art.title, seenTitles)
            }
            if (initialFreshCount < 4) {
                runCatching { repo.refreshLiveWireNews(prefs.appLanguage) }
                allRecent = repo.getRecentPublishedArticlesOnce(prefs.appLanguage, limit = 100)
            }

            val batch = allRecent
                .sortedByDescending { FacebookGraphPublisher.scoreArticleStrength(it) }
                .filter { art ->
                    val fp = FacebookGraphPublisher.normalizeTitleFingerprint(art.title)
                    val isDup = seenIds.contains(art.id) ||
                        FacebookGraphPublisher.isTitleSimilarToAny(art.title, seenTitles)
                    if (!isDup) {
                        seenIds.add(art.id)
                        if (fp.isNotBlank()) seenTitles.add(fp)
                        true
                    } else false
                }
                .take(FacebookGraphPublisher.DEFAULT_BATCH_SIZE)

            if (batch.isEmpty()) {
                val cleanNote = if (autoDeleted > 0) " • تم حذف $autoDeleted منشور مكرر تلقائياً" else ""
                store.recordFbAutoPublishStatus("⏳ بانتظار أخبار جديدة بعد تحديث الخلاصات الحية (حماية ضد التكرار نشطة$cleanNote).")
                return true
            }

            var currentEdition = maxOf(prefs.fbAutoPublishEditionNumber, audit.highestEdition + 1)
            val pageName = prefs.fbAutoPublishPageName.ifBlank { "NEGM NEWS" }
            val receipts = mutableListOf<String>()
            var lastError: String? = null

            for ((idx, art) in batch.withIndex()) {
                val res = FacebookGraphPublisher.publishArticleToPage(
                    pageId = prefs.fbAutoPublishPageId,
                    pageAccessToken = prefs.fbAutoPublishPageToken,
                    article = art,
                    editionNumber = currentEdition,
                    pageName = pageName,
                    appContext = applicationContext
                )
                res.fold(
                    onSuccess = { r ->
                        val numStr = currentEdition.toString().padStart(3, '0')
                        val modeLabel = when (r.mode) {
                            "banner" -> "بانر نجم نيوز+خبر كامل"
                            "video_banner" -> "بانر فيديو+خبر كامل"
                            "video_mp4" -> "فيديو MP4 حقيقي"
                            else -> "خبر كامل"
                        }
                        val fp = FacebookGraphPublisher.normalizeTitleFingerprint(art.title)
                        store.recordFbAutoPublishSuccess(
                            articleId = art.id,
                            editionNumber = currentEdition,
                            statusMessage = "تم نشر النشرة #$numStr ($modeLabel) — ${r.postId}",
                            titleFingerprint = fp
                        )
                        receipts.add("#$numStr ($modeLabel)")
                        currentEdition += 1
                    },
                    onFailure = { err ->
                        lastError = err.message
                        Log.w("FbAutoPublish", "FB auto-publish item failed: ${err.message}")
                    }
                )
                if (idx < batch.lastIndex) delay(1600L)
            }

            val cleanNote = if (autoDeleted > 0) " • تم تنظيف $autoDeleted مكرر تلقائياً" else ""
            if (receipts.isNotEmpty()) {
                val summary = "✓ تم نشر ${receipts.size} خبر ببنر رسمي بدون تكرار: ${receipts.joinToString(" • ")}$cleanNote" +
                    (lastError?.let { " | تعذر: $it" } ?: "")
                store.recordFbAutoPublishStatus(summary)
            } else {
                store.recordFbAutoPublishStatus((lastError ?: "تعذر النشر التلقائي على فيسبوك.") + cleanNote)
            }

            receipts.isNotEmpty()
        } catch (e: Exception) {
            Log.w("FbAutoPublish", "FB auto-publish worker error: ${e.message}")
            store.recordFbAutoPublishStatus("خطأ غير متوقع: ${e.message}")
            false
        } finally {
            FacebookGraphPublisher.publishMutex.unlock()
            if (prefs.fbAutoPublishEnabled && prefs.fbAutoPublishIntervalMinutes < 15) {
                FacebookAutoPublishScheduler.scheduleNextShortRun(applicationContext, prefs.fbAutoPublishIntervalMinutes)
            }
        }
    }
}

class FacebookAutoPublishWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val isManual = inputData.getBoolean(KEY_MANUAL_TRIGGER, false)
        val ok = FacebookGraphPublisher.runBatchNow(applicationContext, isManual = isManual)
        return if (ok) Result.success() else Result.retry()
    }

    companion object {
        const val KEY_MANUAL_TRIGGER = "manual_trigger"
        private const val TAG = "FbAutoPublishWorker"
    }
}

object FacebookAutoPublishScheduler {
    const val UNIQUE_PERIODIC_NAME = "negm_fb_15min_auto_publish"
    const val UNIQUE_CHAINED_NAME = "negm_fb_5min_chained_publish"
    const val UNIQUE_IMMEDIATE_NAME = "negm_fb_auto_publish_now"

    fun schedulePeriodic(context: Context, intervalMinutes: Int = 2) {
        val safeMinutes = intervalMinutes.coerceIn(2, 180)
        runCatching {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            // Keep a 15-min periodic safety net (WorkManager minimum periodic interval)
            val periodicMins = safeMinutes.coerceAtLeast(15).toLong()
            val periodicReq = PeriodicWorkRequestBuilder<FacebookAutoPublishWorker>(periodicMins, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, WorkRequest.MIN_BACKOFF_MILLIS, TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                periodicReq
            )
            if (safeMinutes < 15) {
                scheduleNextShortRun(context, safeMinutes)
            } else {
                WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_CHAINED_NAME)
            }
        }
    }

    fun scheduleNextShortRun(context: Context, intervalMinutes: Int = 2) {
        val delayMins = intervalMinutes.coerceIn(2, 14).toLong()
        runCatching {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = OneTimeWorkRequestBuilder<FacebookAutoPublishWorker>()
                .setConstraints(constraints)
                .setInitialDelay(delayMins, TimeUnit.MINUTES)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, WorkRequest.MIN_BACKOFF_MILLIS, TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                UNIQUE_CHAINED_NAME,
                ExistingWorkPolicy.REPLACE,
                req
            )
        }
    }

    fun triggerImmediate(context: Context) {
        runCatching {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val data = androidx.work.workDataOf(FacebookAutoPublishWorker.KEY_MANUAL_TRIGGER to true)
            val req = OneTimeWorkRequestBuilder<FacebookAutoPublishWorker>()
                .setConstraints(constraints)
                .setInputData(data)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                UNIQUE_IMMEDIATE_NAME,
                ExistingWorkPolicy.REPLACE,
                req
            )
        }
    }

    fun cancel(context: Context) {
        runCatching {
            val wm = WorkManager.getInstance(context.applicationContext)
            wm.cancelUniqueWork(UNIQUE_PERIODIC_NAME)
            wm.cancelUniqueWork(UNIQUE_CHAINED_NAME)
        }
    }
}
