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
import com.example.data.local.PreferencesStore
import com.example.data.model.DEEP_LINK_HOST
import com.example.data.model.NewsArticle
import com.example.data.model.VERIFIED_JOURNALIST_NAME
import com.example.data.repository.NewsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class ManagedFacebookPage(
    val id: String,
    val name: String,
    val accessToken: String
)

object FacebookGraphPublisher {
    private const val GRAPH_VERSION = "v21.0"
    private const val GRAPH_BASE = "https://graph.facebook.com/$GRAPH_VERSION"

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(18, TimeUnit.SECONDS)
            .build()
    }

    fun buildFormattedPost(
        article: NewsArticle,
        editionNumber: Int,
        pageName: String = "NEGM NEWS"
    ): String {
        val num = editionNumber.coerceAtLeast(1).toString().padStart(3, '0')
        val timestamp = SimpleDateFormat("yyyy-MM-dd • HH:mm", Locale.US).format(Date())
        val isBreaking = article.breaking || article.categoryId == "breaking"
        val header = if (isBreaking) {
            "🚨 عاجل | نشرة نجم نيوز رقم #$num"
        } else {
            "📰 خبر رقم #$num | ${pageName.ifBlank { "NEGM NEWS" }}"
        }
        val categoryTag = article.categoryName.ifBlank { "أخبار" }
        val cleanSummary = article.summary
            .ifBlank { article.content.take(360) }
            .trim()
        val bullets = cleanSummary
            .split(Regex("[.\\n؟!]+"))
            .map { it.trim() }
            .filter { it.length > 10 }
            .take(4)

        val articleUrl = "$DEEP_LINK_HOST/?news=${URLEncoder.encode(article.id, "UTF-8")}"
        return buildString {
            appendLine(header)
            appendLine("━━━━━━━━━━━━━━━━━━")
            appendLine("📌 ${article.title.trim()}")
            appendLine()
            if (bullets.isNotEmpty()) {
                bullets.forEachIndexed { idx, line ->
                    appendLine("${idx + 1}. $line.")
                }
                appendLine()
            } else if (cleanSummary.isNotBlank()) {
                appendLine(cleanSummary)
                appendLine()
            }
            appendLine("🗂 القسم: $categoryTag")
            appendLine("✍️ إعداد: $VERIFIED_JOURNALIST_NAME")
            appendLine("🕒 التوقيت: $timestamp")
            appendLine("🔗 التفاصيل الكاملة: $articleUrl")
            appendLine("━━━━━━━━━━━━━━━━━━")
            val hashCat = categoryTag.replace(Regex("[^\\p{L}\\p{N}]+"), "_")
            append("#نجم_نيوز #NEGM_NEWS #عاجل #$hashCat")
        }
    }

    suspend fun fetchManagedPages(userAccessToken: String): Result<List<ManagedFacebookPage>> =
        withContext(Dispatchers.IO) {
            val cleanToken = userAccessToken.trim()
            if (cleanToken.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("يرجى إدخال رمز الوصول (Access Token) أولاً."))
            }
            try {
                val encodedToken = URLEncoder.encode(cleanToken, "UTF-8")
                val accountsUrl = "$GRAPH_BASE/me/accounts?fields=id,name,access_token&access_token=$encodedToken"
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
                                    pages.add(ManagedFacebookPage(id = id, name = name, accessToken = token))
                                }
                            }
                        }
                    } else {
                        accountsError = json?.optJSONObject("error")?.optString("message")
                            ?.takeIf { it.isNotBlank() }
                            ?: "HTTP ${resp.code}"
                    }
                }

                // Direct Page Access Token support: /me?fields=id,name
                if (pages.isEmpty()) {
                    val meUrl = "$GRAPH_BASE/me?fields=id,name&access_token=$encodedToken"
                    client.newCall(Request.Builder().url(meUrl).get().build()).execute().use { meResp ->
                        val meRaw = meResp.body?.string().orEmpty()
                        val meJson = runCatching { JSONObject(meRaw) }.getOrNull()
                        if (meResp.isSuccessful) {
                            val id = meJson?.optString("id").orEmpty()
                            val name = meJson?.optString("name").orEmpty().ifBlank { "Facebook Page" }
                            if (id.isNotBlank()) {
                                pages.add(ManagedFacebookPage(id = id, name = name, accessToken = cleanToken))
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

    suspend fun publishArticleToPage(
        pageId: String,
        pageAccessToken: String,
        article: NewsArticle,
        editionNumber: Int,
        pageName: String = "NEGM NEWS"
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanPageId = pageId.trim()
        val cleanToken = pageAccessToken.trim()
        if (cleanPageId.isBlank() || cleanToken.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("يرجى تحديد معرف الصفحة وإدخال Page Access Token صالح.")
            )
        }
        try {
            val formattedMessage = buildFormattedPost(article, editionNumber, pageName)
            val articleLink = "$DEEP_LINK_HOST/?news=${URLEncoder.encode(article.id, "UTF-8")}"
            val form = FormBody.Builder()
                .add("message", formattedMessage)
                .add("link", articleLink)
                .add("access_token", cleanToken)
                .build()
            val req = Request.Builder()
                .url("$GRAPH_BASE/$cleanPageId/feed")
                .post(form)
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
                Result.success(postId)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

class FacebookAutoPublishWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val store = PreferencesStore(applicationContext)
        val prefs = store.preferences.first()
        val isManual = inputData.getBoolean(KEY_MANUAL_TRIGGER, false)

        if (!prefs.fbAutoPublishEnabled && !isManual) {
            return Result.success()
        }
        if (prefs.fbAutoPublishPageId.isBlank() || prefs.fbAutoPublishPageToken.isBlank()) {
            store.recordFbAutoPublishStatus("بانتظار تحديد معرف الصفحة ورمز Page Access Token الصالح.")
            return Result.success()
        }

        return try {
            val repo = NewsRepository(applicationContext)
            val candidates = repo.getRecentPublishedArticlesOnce(prefs.appLanguage, limit = 40)
                .filter { !prefs.hasFbAutoPublished(it.id) }
                .sortedWith(
                    compareByDescending<NewsArticle> { it.breaking || it.categoryId == "breaking" }
                        .thenByDescending { it.pinned }
                        .thenByDescending { it.publishedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
                )

            val nextArticle = candidates.firstOrNull()
            if (nextArticle == null) {
                store.recordFbAutoPublishStatus("لا توجد أخبار جديدة غير منشورة حالياً على الصفحة.")
                return Result.success()
            }

            val edition = prefs.fbAutoPublishEditionNumber
            val result = FacebookGraphPublisher.publishArticleToPage(
                pageId = prefs.fbAutoPublishPageId,
                pageAccessToken = prefs.fbAutoPublishPageToken,
                article = nextArticle,
                editionNumber = edition,
                pageName = prefs.fbAutoPublishPageName.ifBlank { "NEGM NEWS" }
            )
            result.fold(
                onSuccess = { postId ->
                    val numStr = edition.toString().padStart(3, '0')
                    store.recordFbAutoPublishSuccess(
                        articleId = nextArticle.id,
                        editionNumber = edition,
                        statusMessage = "تم نشر النشرة #$numStr بنجاح (Post ID: $postId)"
                    )
                    Result.success()
                },
                onFailure = { err ->
                    Log.w(TAG, "FB auto-publish failed: ${err.message}")
                    store.recordFbAutoPublishStatus(err.message ?: "تعذر النشر التلقائي على فيسبوك.")
                    Result.retry()
                }
            )
        } catch (e: Exception) {
            Log.w(TAG, "FB auto-publish worker error: ${e.message}")
            store.recordFbAutoPublishStatus("خطأ غير متوقع: ${e.message}")
            Result.retry()
        }
    }

    companion object {
        const val KEY_MANUAL_TRIGGER = "manual_trigger"
        private const val TAG = "FbAutoPublishWorker"
    }
}

object FacebookAutoPublishScheduler {
    const val UNIQUE_PERIODIC_NAME = "negm_fb_15min_auto_publish"
    const val UNIQUE_IMMEDIATE_NAME = "negm_fb_auto_publish_now"

    fun schedulePeriodic(context: Context, intervalMinutes: Int = 15) {
        val safeMinutes = intervalMinutes.coerceIn(15, 180).toLong()
        runCatching {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = PeriodicWorkRequestBuilder<FacebookAutoPublishWorker>(safeMinutes, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, WorkRequest.MIN_BACKOFF_MILLIS, TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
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
            WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_PERIODIC_NAME)
        }
    }
}
