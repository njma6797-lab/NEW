package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.data.local.AppLanguage
import com.example.data.local.CachedArticleEntity
import com.example.data.local.CategoryEngagementEntity
import com.example.data.local.InteractionType
import com.example.data.local.NegmDatabase
import com.example.data.model.AnalyticsSummary
import com.example.data.model.AppNotification
import com.example.data.model.AppSettings
import com.example.data.model.ArticleComment
import com.example.data.model.ArticleStatus
import com.example.data.model.BreakingNewsItem
import com.example.data.model.ContactMessage
import com.example.data.model.DefaultCategories
import com.example.data.model.ModeratorAccess
import com.example.data.model.NewsArticle
import com.example.data.model.NewsCategory
import com.example.data.model.NewsVideoItem
import com.example.data.model.OWNER_EMAIL
import com.example.data.model.SponsorRequest
import com.example.data.model.VERIFIED_JOURNALIST_NAME
import com.example.data.model.sortedByEditorialStrength
import com.example.data.remote.FirebaseSafe
import com.example.data.remote.OperationType
import com.example.data.remote.RssWireClient
import com.example.data.remote.handleFirestoreError
import com.example.util.ImageWatermarkProcessor
import com.example.util.ProcessedWatermarkResult
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Date
import java.util.UUID

data class UploadMediaOutcome(
    val watermarkedUrl: String,
    val originalUrl: String,
    val uploadedToCloud: Boolean
)

data class AdminVerificationResult(
    val isAdmin: Boolean,
    val isPrimaryOwner: Boolean,
    val staffRole: String
)

class NewsRepository(
    private val context: Context,
    private val dbRoom: NegmDatabase = NegmDatabase.getInstance(context),
    private val rssWireClient: RssWireClient = RssWireClient()
) {
    private val appContext = context.applicationContext
    private val firestore get() = FirebaseSafe.getFirestore(appContext)
    private val auth get() = FirebaseSafe.getAuth(appContext)
    private val storage get() = FirebaseSafe.getStorage(appContext)

    val isFirebaseConfigured: Boolean
        get() = FirebaseSafe.isAvailable(appContext)

    /** Matches Web `safeDocId()` identically so cross-platform comments and bookmarks always share the same key. */
    fun normalizeSafeDocId(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").take(120)
        return cleaned.ifBlank { "item_${System.currentTimeMillis()}" }
    }

    fun observePublishedNews(
        limitCount: Long = 100L,
        language: AppLanguage = AppLanguage.AR
    ): Flow<List<NewsArticle>> {
        val db = firestore
        val roomFlow = dbRoom.articleDao().observePublishedByLanguage(language.code)
            .map { list -> list.map { it.toDomain() } }
            .distinctUntilChanged()

        if (db == null) return roomFlow

        val firestoreFlow = db.collection("news")
            .whereEqualTo("status", ArticleStatus.PUBLISHED.wireValue)
            .limit(limitCount)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(NewsArticle::class.java, ServerTimestampBehavior.ESTIMATE)
            }
            .onEach { remote ->
                if (remote.isNotEmpty()) {
                    try {
                        dbRoom.articleDao().upsertAll(
                            remote.map { CachedArticleEntity.fromDomain(it.copy(isExternalWire = false)) }
                        )
                    } catch (_: Exception) {
                    }
                }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                handleFirestoreError(fsErr ?: error, OperationType.LIST, "news")
                emit(emptyList())
            }

        return combine(firestoreFlow, roomFlow) { remote, cached ->
            val filteredRemote = remote.filter {
                it.languageCode.ifBlank { AppLanguage.AR.code } == language.code
            }
            val remoteIds = filteredRemote.map { it.id }.toSet()
            val fallbackCached = if (filteredRemote.isEmpty()) {
                cached
            } else {
                cached.filter { it.isExternalWire && it.id !in remoteIds }
            }
            (filteredRemote + fallbackCached)
                .distinctBy { it.id }
                .sortedByEditorialStrength()
        }.distinctUntilChanged()
    }

    /** Reactive count of locally cached Room articles available without internet. */
    fun observeOfflineCachedCount(): Flow<Int> = dbRoom.articleDao().observePublishedCount()

    /** Direct Room-only feed for offline browsing when network is unavailable. */
    fun observeOfflineCachedArticles(language: AppLanguage = AppLanguage.AR): Flow<List<NewsArticle>> =
        dbRoom.articleDao().observePublishedByLanguage(language.code)
            .map { list -> list.map { it.toDomain() }.sortedByEditorialStrength() }
            .distinctUntilChanged()

    fun observeAllNewsForAdmin(): Flow<List<NewsArticle>> {
        val db = firestore ?: return flowOf(emptyList())
        return db.collection("news")
            .limit(200L)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(NewsArticle::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.effectivePublishedMs() }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                handleFirestoreError(fsErr ?: error, OperationType.LIST, "news")
                emit(emptyList())
            }
    }

    fun observeActiveBreakingNews(): Flow<List<BreakingNewsItem>> {
        val db = firestore ?: return flowOf(emptyList())
        return db.collection("breaking_news")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(BreakingNewsItem::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareBy<BreakingNewsItem> { it.priority }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                handleFirestoreError(fsErr ?: error, OperationType.LIST, "breaking_news")
                emit(emptyList())
            }
    }

    fun observeAllBreakingNewsForAdmin(): Flow<List<BreakingNewsItem>> {
        val db = firestore ?: return flowOf(emptyList())
        return db.collection("breaking_news")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(BreakingNewsItem::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                handleFirestoreError(fsErr ?: error, OperationType.LIST, "breaking_news")
                emit(emptyList())
            }
    }

    fun observeCategories(): Flow<List<NewsCategory>> {
        val db = firestore ?: return flowOf(DefaultCategories.canonical)
        return db.collection("categories")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snapshot ->
                val remote = snapshot.toObjects(NewsCategory::class.java, ServerTimestampBehavior.ESTIMATE)
                if (remote.isEmpty()) DefaultCategories.canonical
                else remote.sortedBy { it.order }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                handleFirestoreError(fsErr ?: error, OperationType.LIST, "categories")
                emit(DefaultCategories.canonical)
            }
    }

    fun observeNotifications(): Flow<List<AppNotification>> {
        val db = firestore ?: return flowOf(emptyList())
        return db.collection("notifications")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(AppNotification::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                handleFirestoreError(fsErr ?: error, OperationType.LIST, "notifications")
                emit(emptyList())
            }
    }

    fun observePublicSettings(): Flow<AppSettings> {
        val db = firestore ?: return flowOf(AppSettings())
        return db.collection("app_settings")
            .document("public")
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(AppSettings::class.java, ServerTimestampBehavior.ESTIMATE) ?: AppSettings()
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(AppSettings())
            }
    }

    fun observeComments(newsId: String): Flow<List<ArticleComment>> {
        val db = firestore
        if (db == null || newsId.isBlank()) {
            return flowOf(emptyList())
        }
        val normalizedId = normalizeSafeDocId(newsId)
        return db.collection("article_comments")
            .whereEqualTo("newsId", normalizedId)
            .whereEqualTo("status", "approved")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ArticleComment::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                handleFirestoreError(fsErr ?: error, OperationType.LIST, "article_comments/$normalizedId")
                emit(emptyList())
            }
    }

    fun observeAllCommentsForAdmin(): Flow<List<ArticleComment>> {
        val db = firestore ?: return flowOf(emptyList())
        return db.collection("article_comments")
            .limit(200L)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ArticleComment::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                handleFirestoreError(fsErr ?: error, OperationType.LIST, "article_comments")
                emit(emptyList())
            }
    }

    fun observeContactMessagesForAdmin(): Flow<List<ContactMessage>> {
        val db = firestore ?: return flowOf(emptyList())
        return db.collection("contact_messages")
            .limit(100L)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ContactMessage::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                handleFirestoreError(fsErr ?: error, OperationType.LIST, "contact_messages")
                emit(emptyList())
            }
    }

    suspend fun deleteContactMessage(id: String): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        return try {
            db.collection("contact_messages").document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "contact_messages/$id")
            Result.failure(e)
        }
    }

    suspend fun refreshLiveWireNews(language: AppLanguage = AppLanguage.AR): Result<Int> {
        return try {
            val rawArticles = rssWireClient.fetchLiveVerifiedNews(maxPerSource = 18, language = language)
            val deduped = com.example.util.HeadlineDeduplicator.deduplicateArticles(
                rawArticles,
                com.example.util.HeadlineDeduplicator.Sensitivity.BALANCED
            ).items
            if (deduped.isNotEmpty()) {
                dbRoom.articleDao().clearExternalWireByLanguage(language.code)
                dbRoom.articleDao().upsertAll(deduped.map { CachedArticleEntity.fromDomain(it) })
            }
            Result.success(deduped.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("NewsRepository", "Live wire sync skipped: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun fetchLiveVideoBulletins(language: AppLanguage = AppLanguage.AR): Result<List<NewsVideoItem>> {
        return try {
            val videos = rssWireClient.fetchLiveVideoBulletins(language = language)
            Result.success(videos)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("NewsRepository", "Live video fetch failed: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun getLatestPublishedArticleOnce(language: AppLanguage = AppLanguage.AR): NewsArticle? =
        getRecentPublishedArticlesOnce(language, limit = 12).firstOrNull()

    suspend fun getRecentPublishedArticlesOnce(
        language: AppLanguage = AppLanguage.AR,
        limit: Int = 20
    ): List<NewsArticle> =
        dbRoom.articleDao().getRecentPublishedOnce(language.code, limit)
            .map { it.toDomain() }
            .sortedByEditorialStrength()

    suspend fun getArticleById(newsId: String): NewsArticle? {
        val cached = dbRoom.articleDao().getById(newsId)?.toDomain()
        val bookmarked = dbRoom.bookmarkDao().getByNewsId(newsId)?.toArticle()
        val db = firestore ?: return cached ?: bookmarked
        return try {
            val snap = db.collection("news").document(newsId).get().await()
            snap.toObject(NewsArticle::class.java, ServerTimestampBehavior.ESTIMATE) ?: cached ?: bookmarked
        } catch (_: Exception) {
            cached ?: bookmarked
        }
    }

    suspend fun enrichArticleFullContentIfNeeded(
        article: NewsArticle,
        language: AppLanguage
    ): NewsArticle {
        val hasBoilerplateTail = article.content.contains("للاطلاع على التقرير الكامل") ||
            article.content.contains("To read the full coverage")
        val needsEnrichment = article.sourceUrl.isNotBlank() &&
            (hasBoilerplateTail || article.content.length < 380)
        if (!needsEnrichment) return article

        val extracted = rssWireClient.fetchFullArticleContent(
            articleUrl = article.sourceUrl,
            fallbackSummary = article.summary,
            sourceName = article.sourceName,
            language = language
        ) ?: return article

        if (extracted.fullContent.length <= article.summary.length + 40) {
            return article
        }

        val mergedExtras = (article.additionalImages + extracted.extraImages)
            .filter { it.isNotBlank() && it != article.imageUrl }
            .distinct()
            .take(5)
        val enriched = article.copy(
            content = extracted.fullContent,
            additionalImages = mergedExtras
        )
        withContext(Dispatchers.IO) {
            runCatching {
                dbRoom.articleDao().updateContentAndExtras(
                    id = enriched.id,
                    content = enriched.content,
                    extraImagesCsv = mergedExtras.joinToString("|")
                )
            }
            runCatching {
                dbRoom.bookmarkDao().updateContent(
                    newsId = enriched.id,
                    content = enriched.content
                )
            }
        }
        return enriched
    }

    fun observeCategoryEngagements(): Flow<List<CategoryEngagementEntity>> =
        dbRoom.categoryEngagementDao().observeAll()

    fun observeCloudAnalyticsSummary(): Flow<AnalyticsSummary?> {
        val db = firestore ?: return flowOf(null)
        if (auth?.currentUser == null) return flowOf(null)
        return db.collection("analytics")
            .document("summary")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(AnalyticsSummary::class.java, ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(null)
            }
    }

    fun observeCloudCategoryAnalytics(): Flow<List<AnalyticsSummary>> {
        val db = firestore ?: return flowOf(emptyList())
        if (auth?.currentUser == null) return flowOf(emptyList())
        return db.collection("analytics")
            .snapshots()
            .map { snap ->
                snap.toObjects(AnalyticsSummary::class.java, ServerTimestampBehavior.ESTIMATE)
                    .filter { it.id.startsWith("cat_") }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(emptyList())
            }
    }

    suspend fun syncAnalyticsToCloud(
        articles: List<NewsArticle>,
        categories: List<NewsCategory>,
        comments: List<ArticleComment>,
        localEngagements: List<CategoryEngagementEntity> = emptyList()
    ): Result<AnalyticsSummary> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(IllegalStateException("Firebase غير متاح."))
        if (auth?.currentUser == null) {
            return@withContext Result.failure(IllegalStateException("يرجى تسجيل الدخول بحساب المالك أولاً."))
        }
        return@withContext try {
            val totalViews = articles.sumOf { it.viewsCount.coerceAtLeast(0L) }
            val totalArticles = articles.count { it.status == ArticleStatus.PUBLISHED.wireValue }.toLong()
            val totalComments = comments.size.toLong()
            val summaryRef = db.collection("analytics").document("summary")
            val existingSummary = runCatching { summaryRef.get().await() }.getOrNull()
            val dailyReads = maxOf(
                existingSummary?.getLong("dailyReads") ?: 0L,
                totalViews.coerceAtLeast(0L)
            )
            val summaryPayload = mapOf(
                "totalViews" to totalViews,
                "totalArticles" to totalArticles,
                "dailyReads" to dailyReads,
                "totalComments" to totalComments,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            summaryRef.set(summaryPayload).await()

            val engByCat = localEngagements.associateBy { it.categoryId }
            val batch = db.batch()
            categories.forEach { cat ->
                val safeCatId = normalizeSafeDocId(cat.id)
                val catDocRef = db.collection("analytics").document("cat_$safeCatId")
                val catArticles = articles.filter {
                    it.categoryId == cat.id || (cat.id == "breaking" && it.breaking)
                }
                val catViews = catArticles.sumOf { it.viewsCount.coerceAtLeast(0L) }
                val catComments = comments.count { it.categoryId == cat.id }.toLong()
                val local = engByCat[cat.id]
                batch.set(
                    catDocRef,
                    mapOf(
                        "categoryId" to cat.id.take(64),
                        "totalViews" to catViews,
                        "totalArticles" to catArticles.size.toLong(),
                        "dailyReads" to catViews,
                        "bookmarksCount" to (local?.bookmarksCount ?: 0L),
                        "sharesCount" to (local?.sharesCount ?: 0L),
                        "commentsCount" to maxOf(local?.commentsCount ?: 0L, catComments),
                        "linkCopiesCount" to (local?.linkCopiesCount ?: 0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                )
            }
            batch.commit().await()

            Result.success(
                AnalyticsSummary(
                    id = "summary",
                    totalViews = totalViews,
                    totalArticles = totalArticles,
                    dailyReads = dailyReads,
                    totalComments = totalComments
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "analytics/summary")
            Result.failure(e)
        }
    }

    suspend fun verifyCloudConnectionHealth(): Result<String> = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext Result.failure(
            IllegalStateException(FirebaseSafe.lastInitError ?: "Firebase غير مهيأ.")
        )
        return@withContext try {
            val settingsSnap = db.collection("app_settings").document("public").get().await()
            val newsSnap = db.collection("news")
                .whereEqualTo("status", ArticleStatus.PUBLISHED.wireValue)
                .limit(50L)
                .get()
                .await()
            val dbId = FirebaseSafe.getFirestoreDatabaseId(appContext)
            val signedInEmail = auth?.currentUser?.email.orEmpty().ifBlank { "زائر" }
            Result.success(
                "متصل بـ Firebase بنجاح ✓ • القاعدة: ${dbId.take(28)}… • الأخبار المتزامنة: ${newsSnap.size()} • الإعدادات: ${if (settingsSnap.exists()) "نشطة" else "قيد الإنشاء"} • الحساب: $signedInEmail"
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "app_settings/public")
            Result.failure(e)
        }
    }

    suspend fun recordCategoryInteraction(categoryId: String, type: InteractionType) {
        val cleanCat = categoryId.trim().ifBlank { return }
        withContext(Dispatchers.IO) {
            try {
                val dao = dbRoom.categoryEngagementDao()
                val current = dao.getByCategory(cleanCat) ?: CategoryEngagementEntity(categoryId = cleanCat)
                val updated = when (type) {
                    InteractionType.SHARE -> current.copy(sharesCount = current.sharesCount + 1L)
                    InteractionType.COMMENT -> current.copy(commentsCount = current.commentsCount + 1L)
                    InteractionType.BOOKMARK -> current.copy(bookmarksCount = current.bookmarksCount + 1L)
                    InteractionType.LINK_COPY -> current.copy(linkCopiesCount = current.linkCopiesCount + 1L)
                }
                dao.upsert(updated)
            } catch (e: Exception) {
                Log.d("NewsRepository", "Category engagement update note: ${e.message}")
            }

            // Mirror +1 interaction counter to cloud analytics doc when signed in
            val db = firestore ?: return@withContext
            if (auth?.currentUser == null) return@withContext
            val fieldName = when (type) {
                InteractionType.SHARE -> "sharesCount"
                InteractionType.COMMENT -> "commentsCount"
                InteractionType.BOOKMARK -> "bookmarksCount"
                InteractionType.LINK_COPY -> "linkCopiesCount"
            }
            val safeCatId = normalizeSafeDocId(cleanCat)
            runCatching {
                db.collection("analytics").document("cat_$safeCatId").update(
                    mapOf(
                        fieldName to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    suspend fun incrementArticleView(newsId: String, categoryId: String = "") {
        try {
            dbRoom.articleDao().incrementViews(newsId)
            val db = firestore ?: return
            if (newsId.startsWith("wire_") || auth?.currentUser == null) return
            db.collection("news").document(newsId)
                .update("viewsCount", FieldValue.increment(1L))
                .await()
            // Mirror +1 read to cloud summary and category analytics (safe rule-checked update)
            runCatching {
                db.collection("analytics").document("summary").update(
                    mapOf(
                        "totalViews" to FieldValue.increment(1L),
                        "dailyReads" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            if (categoryId.isNotBlank()) {
                val safeCatId = normalizeSafeDocId(categoryId)
                runCatching {
                    db.collection("analytics").document("cat_$safeCatId").update(
                        mapOf(
                            "totalViews" to FieldValue.increment(1L),
                            "dailyReads" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d("NewsRepository", "View count sync note: ${e.message}")
        }
    }

    suspend fun addComment(
        newsId: String,
        newsTitle: String,
        categoryId: String,
        text: String,
        parentCommentId: String = ""
    ): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("خدمة التعليقات تتطلب تفعيل Firebase."))
        val user = auth?.currentUser ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإضافة تعليق."))
        val cleanText = text.trim()
        if (cleanText.isEmpty() || cleanText.length > 1000) {
            return Result.failure(IllegalArgumentException("يجب أن يكون التعليق بين 1 و 1000 حرف."))
        }
        val normalizedNewsId = normalizeSafeDocId(newsId)
        return try {
            val payload = mapOf(
                "newsId" to normalizedNewsId,
                "newsTitle" to newsTitle.trim().take(280),
                "categoryId" to categoryId.trim().take(64),
                "userId" to user.uid,
                "authorName" to (user.displayName ?: "قارئ نجم نيوز").take(80),
                "authorPhotoUrl" to (user.photoUrl?.toString().orEmpty()).take(1000),
                "text" to cleanText,
                "parentCommentId" to parentCommentId.trim().take(128),
                "likesCount" to 0L,
                "likedByUids" to emptyList<String>(),
                "status" to "approved",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("article_comments").document().set(payload).await()
            runCatching {
                db.collection("analytics").document("summary").update(
                    mapOf(
                        "totalComments" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "article_comments/$normalizedNewsId")
            Result.failure(e)
        }
    }

    suspend fun editComment(commentId: String, newText: String): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        val cleanText = newText.trim()
        if (cleanText.isEmpty() || cleanText.length > 1000) {
            return Result.failure(IllegalArgumentException("يجب أن يكون التعليق بين 1 و 1000 حرف."))
        }
        return try {
            db.collection("article_comments").document(commentId).update(
                mapOf(
                    "text" to cleanText,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "article_comments/$commentId")
            Result.failure(e)
        }
    }

    suspend fun toggleCommentLike(commentId: String): Result<Boolean> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        val user = auth?.currentUser ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول للإعجاب بالتعليق."))
        val ref = db.collection("article_comments").document(commentId)
        return try {
            val nowLiked = db.runTransaction { tx ->
                val snap = tx.get(ref)
                @Suppress("UNCHECKED_CAST")
                val currentList = (snap.get("likedByUids") as? List<String>).orEmpty().toMutableList()
                val added = if (user.uid in currentList) {
                    currentList.remove(user.uid)
                    false
                } else {
                    currentList.add(user.uid)
                    true
                }
                tx.update(
                    ref,
                    mapOf(
                        "likedByUids" to currentList,
                        "likesCount" to currentList.size.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                added
            }.await()
            Result.success(nowLiked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "article_comments/$commentId")
            Result.failure(e)
        }
    }

    suspend fun moderateCommentStatus(commentId: String, status: String): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        return try {
            db.collection("article_comments").document(commentId).update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "article_comments/$commentId")
            Result.failure(e)
        }
    }

    suspend fun deleteArticleComment(commentId: String): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        return try {
            db.collection("article_comments").document(commentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "article_comments/$commentId")
            Result.failure(e)
        }
    }

    // --- SERVER-VERIFIED ADMIN & MODERATOR CHECK & CLOUD BOOTSTRAP ---
    suspend fun verifyServerAdmin(user: FirebaseUser?): Boolean =
        verifyServerAdminRole(user).isAdmin

    suspend fun verifyServerAdminRole(user: FirebaseUser?): AdminVerificationResult {
        if (user == null) return AdminVerificationResult(false, false, "")
        val normalizedEmail = user.email?.trim()?.lowercase().orEmpty()
        val isOwnerEmailVerified = normalizedEmail == OWNER_EMAIL.lowercase() && user.isEmailVerified
        val db = firestore ?: return AdminVerificationResult(false, false, "")
        return try {
            val tokenResult = user.getIdToken(false).await()
            val hasCustomClaim = (tokenResult.claims["admin"] as? Boolean) == true
            val roleDoc = try {
                db.collection("admin_roles").document(user.uid).get().await()
            } catch (_: Exception) {
                null
            }
            val hasRoleDoc = roleDoc?.exists() == true

            val moderatorDoc = if (normalizedEmail.isNotBlank() && user.isEmailVerified) {
                try {
                    db.collection("moderators").document(normalizedEmail).get().await()
                } catch (_: Exception) {
                    null
                }
            } else null
            val isActiveModerator = moderatorDoc?.exists() == true &&
                (moderatorDoc.getBoolean("active") == true)
            val modRole = moderatorDoc?.getString("role").orEmpty().ifBlank { "moderator" }

            val verified = isOwnerEmailVerified || hasCustomClaim || hasRoleDoc || isActiveModerator
            if (isOwnerEmailVerified && !hasRoleDoc) {
                ensureOwnerAdminRoleDoc(user)
            }
            if (verified) {
                bootstrapCloudDefaultsForAdmin()
            }
            val effectiveRole = when {
                isOwnerEmailVerified -> "owner"
                isActiveModerator -> modRole
                hasRoleDoc -> roleDoc?.getString("role").orEmpty().ifBlank { "admin" }
                hasCustomClaim -> "admin"
                else -> ""
            }
            AdminVerificationResult(
                isAdmin = verified,
                isPrimaryOwner = isOwnerEmailVerified,
                staffRole = effectiveRole
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            AdminVerificationResult(
                isAdmin = isOwnerEmailVerified,
                isPrimaryOwner = isOwnerEmailVerified,
                staffRole = if (isOwnerEmailVerified) "owner" else ""
            )
        }
    }

    fun observeModerators(): Flow<List<ModeratorAccess>> {
        val db = firestore ?: return flowOf(emptyList())
        return db.collection("moderators")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ModeratorAccess::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                handleFirestoreError(fsErr ?: error, OperationType.LIST, "moderators")
                emit(emptyList())
            }
    }

    suspend fun addOrUpdateModerator(
        email: String,
        displayName: String,
        role: String = "moderator",
        active: Boolean = true
    ): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        val user = auth?.currentUser ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول بحساب المالك."))
        val normalizedEmail = email.trim().lowercase()
        val emailRegex = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
        if (!emailRegex.matches(normalizedEmail) || normalizedEmail.length > 150) {
            return Result.failure(IllegalArgumentException("أدخل بريداً إلكترونياً صحيحاً للمشرف (Google Email)."))
        }
        if (normalizedEmail == OWNER_EMAIL.lowercase()) {
            return Result.failure(IllegalArgumentException("هذا البريد هو المالك الرئيسي للمنصة بالفعل."))
        }
        val cleanRole = if (role == "editor") "editor" else "moderator"
        val cleanName = displayName.trim().ifBlank { normalizedEmail.substringBefore("@") }.take(100)
        return try {
            db.collection("moderators").document(normalizedEmail).set(
                mapOf(
                    "email" to normalizedEmail,
                    "displayName" to cleanName,
                    "role" to cleanRole,
                    "active" to active,
                    "addedByUid" to user.uid,
                    "addedByEmail" to (user.email ?: OWNER_EMAIL),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "moderators/$normalizedEmail")
            Result.failure(e)
        }
    }

    suspend fun toggleModeratorActive(emailId: String, active: Boolean): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        val docId = emailId.trim().lowercase()
        return try {
            db.collection("moderators").document(docId).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "moderators/$docId")
            Result.failure(e)
        }
    }

    suspend fun deleteModerator(emailId: String): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        val docId = emailId.trim().lowercase()
        return try {
            db.collection("moderators").document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "moderators/$docId")
            Result.failure(e)
        }
    }

    private suspend fun ensureOwnerAdminRoleDoc(user: FirebaseUser) {
        val db = firestore ?: return
        try {
            db.collection("admin_roles").document(user.uid).set(
                mapOf(
                    "email" to (user.email ?: OWNER_EMAIL),
                    "role" to "owner",
                    "grantedBy" to user.uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: Exception) {
            Log.w("NewsRepository", "Could not initialize admin_roles doc: ${e.message}")
        }
    }

    private suspend fun bootstrapCloudDefaultsForAdmin() {
        val db = firestore ?: return
        try {
            val settingsRef = db.collection("app_settings").document("public")
            if (!settingsRef.get().await().exists()) {
                val defaults = AppSettings()
                settingsRef.set(
                    mapOf(
                        "commentsEnabled" to defaults.commentsEnabled,
                        "breakingTickerEnabled" to defaults.breakingTickerEnabled,
                        "aboutSummary" to defaults.aboutSummary,
                        "contactEmail" to OWNER_EMAIL,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val existingCats = db.collection("categories").limit(1).get().await()
            if (existingCats.isEmpty) {
                val batch = db.batch()
                DefaultCategories.canonical.forEach { cat ->
                    val ref = db.collection("categories").document(cat.id)
                    batch.set(
                        ref,
                        mapOf(
                            "name" to cat.name,
                            "slug" to cat.slug,
                            "order" to cat.order,
                            "active" to cat.active,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("NewsRepository", "Cloud defaults bootstrap note: ${e.message}")
        }
    }

    // --- SYNC VERIFIED LIVE WIRE ARTICLES TO FIRESTORE ---
    suspend fun syncWireArticlesToFirestore(
        existingCloudArticles: List<NewsArticle>,
        language: AppLanguage = AppLanguage.AR
    ): Result<Int> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح حالياً."))
        val user = auth?.currentUser ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول بحساب المالك."))

        return try {
            val liveItems = withContext(Dispatchers.IO) {
                rssWireClient.fetchLiveVerifiedNews(maxPerSource = 10, language = language)
            }
            if (liveItems.isEmpty()) {
                return Result.failure(IllegalStateException("تعذر جلب أخبار جديدة من المصادر الرسمية حالياً. تحقق من الاتصال بالإنترنت."))
            }

            val existingUrls = existingCloudArticles.map { it.sourceUrl.trim().lowercase() }.toSet()
            val existingTitles = existingCloudArticles.map { it.title.trim().lowercase() }.toSet()
            val candidates = liveItems.filter { item ->
                item.title.trim().length >= 3 &&
                    item.sourceUrl.trim().lowercase() !in existingUrls &&
                    item.title.trim().lowercase() !in existingTitles
            }.take(15)

            var syncedCount = 0
            for (item in candidates) {
                val docId = item.id.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(64)
                val ref = db.collection("news").document(docId)
                val alreadyExists = try { ref.get().await().exists() } catch (_: Exception) { false }
                if (!alreadyExists) {
                    val payload = mapOf(
                        "title" to item.title.trim().take(300),
                        "summary" to item.summary.trim().take(1000),
                        "content" to item.content.trim().take(50000),
                        "categoryId" to item.categoryId.take(64),
                        "categoryName" to item.categoryName.take(64),
                        "imageUrl" to item.imageUrl.take(1500),
                        "originalImageUrl" to item.originalImageUrl.take(1500),
                        "additionalImages" to emptyList<String>(),
                        "authorName" to VERIFIED_JOURNALIST_NAME,
                        "authorUid" to user.uid,
                        "sourceName" to item.sourceName.ifBlank { "نجم نيوز" }.take(120),
                        "sourceUrl" to item.sourceUrl.take(1500),
                        "tags" to item.tags.take(20),
                        "viewsCount" to 0L,
                        "breaking" to false,
                        "pinned" to false,
                        "status" to ArticleStatus.PUBLISHED.wireValue,
                        "publishedAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    ref.set(payload).await()
                    syncedCount++
                }
            }
            Result.success(syncedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "news")
            Result.failure(e)
        }
    }

    // --- ADMIN IMAGE UPLOAD (ORIGINAL + WATERMARKED) ---
    suspend fun uploadProcessedImages(
        watermarkedFile: File,
        originalFile: File
    ): UploadMediaOutcome {
        val storageInstance = storage
        if (storageInstance == null) {
            return UploadMediaOutcome(
                watermarkedUrl = Uri.fromFile(watermarkedFile).toString(),
                originalUrl = Uri.fromFile(originalFile).toString(),
                uploadedToCloud = false
            )
        }
        return try {
            val fileId = UUID.randomUUID().toString().take(12)
            val wmRef = storageInstance.reference.child("news_images/watermarked/wm_$fileId.jpg")
            val origRef = storageInstance.reference.child("news_images/originals/orig_$fileId.jpg")

            wmRef.putFile(Uri.fromFile(watermarkedFile)).await()
            val wmUrl = wmRef.downloadUrl.await().toString()

            origRef.putFile(Uri.fromFile(originalFile)).await()
            val origUrl = origRef.downloadUrl.await().toString()

            UploadMediaOutcome(
                watermarkedUrl = wmUrl,
                originalUrl = origUrl,
                uploadedToCloud = true
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("NewsRepository", "Firebase Storage upload unavailable: ${e.message}")
            UploadMediaOutcome(
                watermarkedUrl = Uri.fromFile(watermarkedFile).toString(),
                originalUrl = Uri.fromFile(originalFile).toString(),
                uploadedToCloud = false
            )
        }
    }

    suspend fun uploadProcessedGalleryImages(
        items: List<ProcessedWatermarkResult>
    ): Pair<List<String>, Boolean> {
        if (items.isEmpty()) return emptyList<String>() to true
        val storageInstance = storage
        val urls = mutableListOf<String>()
        var allUploaded = storageInstance != null

        for (item in items) {
            if (storageInstance != null) {
                try {
                    val fileId = UUID.randomUUID().toString().take(12)
                    val wmRef = storageInstance.reference.child("news_images/watermarked/extra_$fileId.jpg")
                    wmRef.putFile(Uri.fromFile(item.watermarkedFile)).await()
                    urls.add(wmRef.downloadUrl.await().toString())
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    allUploaded = false
                    urls.add(item.watermarkedUri.toString())
                }
            } else {
                urls.add(item.watermarkedUri.toString())
            }
        }
        return urls to allUploaded
    }

    // --- ADMIN NEWS CRUD ---
    suspend fun saveArticle(
        existingId: String?,
        title: String,
        summary: String,
        content: String,
        category: NewsCategory,
        imageUrl: String,
        originalImageUrl: String,
        additionalImages: List<String>,
        authorName: String,
        sourceName: String,
        sourceUrl: String,
        tags: List<String>,
        breaking: Boolean,
        pinned: Boolean,
        status: ArticleStatus,
        scheduledEpochMs: Long?,
        existingArticles: List<NewsArticle>,
        preserveExistingPublishDate: Boolean = false
    ): Result<String> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح حالياً."))
        val user = auth?.currentUser ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول بحساب المالك."))

        val cleanTitle = title.trim()
        val cleanContent = content.trim()
        if (cleanTitle.length < 3 || cleanTitle.length > 300) {
            return Result.failure(IllegalArgumentException("العنوان يجب أن يكون بين 3 و 300 حرف."))
        }
        if (cleanContent.isEmpty()) {
            return Result.failure(IllegalArgumentException("محتوى الخبر مطلوب."))
        }

        // Duplicate prevention check
        val isDuplicate = existingArticles.any { item ->
            item.id != existingId && (
                item.title.trim().equals(cleanTitle, ignoreCase = true) ||
                    (sourceUrl.isNotBlank() && item.sourceUrl.trim().equals(sourceUrl.trim(), ignoreCase = true))
                )
        }
        if (isDuplicate) {
            return Result.failure(IllegalArgumentException("هذا الخبر موجود مسبقاً (تكرار في العنوان أو رابط المصدر)."))
        }

        val docRef = if (existingId.isNullOrBlank()) {
            db.collection("news").document()
        } else {
            db.collection("news").document(existingId)
        }

        return try {
            val baseMap = mutableMapOf<String, Any?>(
                "title" to cleanTitle,
                "summary" to summary.trim().take(1000),
                "content" to cleanContent.take(50000),
                "categoryId" to category.id,
                "categoryName" to category.name,
                "imageUrl" to imageUrl.trim().take(1500),
                "originalImageUrl" to originalImageUrl.trim().take(1500),
                "additionalImages" to additionalImages.take(10),
                "authorName" to authorName.trim().ifBlank { VERIFIED_JOURNALIST_NAME }.take(120),
                "sourceName" to sourceName.trim().ifBlank { "نجم نيوز" }.take(120),
                "sourceUrl" to sourceUrl.trim().take(1500),
                "tags" to tags.map { it.trim() }.filter { it.isNotBlank() }.take(20),
                "breaking" to breaking,
                "pinned" to pinned,
                "status" to status.wireValue,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (status == ArticleStatus.PUBLISHED && !preserveExistingPublishDate) {
                baseMap["publishedAt"] = FieldValue.serverTimestamp()
            }
            if (status == ArticleStatus.SCHEDULED && scheduledEpochMs != null) {
                baseMap["scheduledAt"] = Timestamp(Date(scheduledEpochMs))
            }

            if (existingId.isNullOrBlank()) {
                baseMap["authorUid"] = user.uid
                baseMap["viewsCount"] = 0L
                baseMap["createdAt"] = FieldValue.serverTimestamp()
                @Suppress("UNCHECKED_CAST")
                val payload = baseMap.filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            } else {
                @Suppress("UNCHECKED_CAST")
                val payload = baseMap.filterValues { it != null } as Map<String, Any>
                docRef.update(payload).await()
            }

            // Deterministic sync with breaking ticker entry
            syncDeterministicBreakingEntry(
                newsId = docRef.id,
                title = cleanTitle,
                active = breaking && status == ArticleStatus.PUBLISHED
            )

            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existingId == null) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    private suspend fun syncDeterministicBreakingEntry(newsId: String, title: String, active: Boolean) {
        val db = firestore ?: return
        val user = auth?.currentUser ?: return
        val deterministicId = "brk_${newsId.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(110)}"
        val ref = db.collection("breaking_news").document(deterministicId)
        try {
            val exists = ref.get().await().exists()
            if (!exists && !active) return
            if (!exists) {
                ref.set(
                    mapOf(
                        "title" to title.trim().take(250),
                        "newsId" to newsId,
                        "active" to true,
                        "priority" to 1L,
                        "authorUid" to user.uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "title" to title.trim().take(250),
                        "newsId" to newsId,
                        "active" to active,
                        "priority" to 1L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: Exception) {
            Log.w("NewsRepository", "Breaking ticker sync note: ${e.message}")
        }
    }

    suspend fun deleteArticle(newsId: String): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        return try {
            db.collection("news").document(newsId).delete().await()
            dbRoom.articleDao().deleteById(newsId)
            val deterministicId = "brk_${newsId.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(110)}"
            runCatching { db.collection("breaking_news").document(deterministicId).delete().await() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "news/$newsId")
            Result.failure(e)
        }
    }

    suspend fun updateArticleFlags(
        article: NewsArticle,
        status: ArticleStatus? = null,
        pinned: Boolean? = null,
        breaking: Boolean? = null
    ): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        return try {
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (status != null) {
                updates["status"] = status.wireValue
                if (status == ArticleStatus.PUBLISHED && article.publishedAt == null) {
                    updates["publishedAt"] = FieldValue.serverTimestamp()
                }
            }
            if (pinned != null) updates["pinned"] = pinned
            if (breaking != null) updates["breaking"] = breaking
            db.collection("news").document(article.id).update(updates).await()

            val effectiveBreaking = breaking ?: article.breaking
            val effectiveStatus = status?.wireValue ?: article.status
            if (breaking != null || status != null) {
                syncDeterministicBreakingEntry(
                    newsId = article.id,
                    title = article.title,
                    active = effectiveBreaking && effectiveStatus == ArticleStatus.PUBLISHED.wireValue
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "news/${article.id}")
            Result.failure(e)
        }
    }

    // --- BREAKING NEWS ADMIN ---
    suspend fun saveBreakingNewsItem(
        existingId: String?,
        title: String,
        newsId: String,
        active: Boolean,
        priority: Long
    ): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        val user = auth?.currentUser ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول."))
        val cleanTitle = title.trim()
        if (cleanTitle.length < 3 || cleanTitle.length > 250) {
            return Result.failure(IllegalArgumentException("نص الخبر العاجل يجب أن يكون بين 3 و 250 حرف."))
        }
        val ref = if (existingId.isNullOrBlank()) db.collection("breaking_news").document()
        else db.collection("breaking_news").document(existingId)

        return try {
            if (existingId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "title" to cleanTitle,
                        "newsId" to newsId.trim(),
                        "active" to active,
                        "priority" to priority.coerceAtLeast(0L),
                        "authorUid" to user.uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "title" to cleanTitle,
                        "newsId" to newsId.trim(),
                        "active" to active,
                        "priority" to priority.coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteBreakingNewsItem(id: String): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        return try {
            db.collection("breaking_news").document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "breaking_news/$id")
            Result.failure(e)
        }
    }

    // --- CATEGORIES ADMIN ---
    suspend fun saveCategory(id: String, name: String, order: Long, active: Boolean): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        val cleanId = id.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "cat_${System.currentTimeMillis()}" }
        return try {
            db.collection("categories").document(cleanId).set(
                mapOf(
                    "name" to name.trim().take(60),
                    "slug" to cleanId,
                    "order" to order.coerceAtLeast(0L),
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "categories/$cleanId")
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(id: String): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        return try {
            db.collection("categories").document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "categories/$id")
            Result.failure(e)
        }
    }

    // --- NOTIFICATIONS BROADCAST ADMIN ---
    suspend fun sendNotificationBroadcast(
        title: String,
        body: String,
        newsId: String,
        categoryId: String,
        targetTopic: String
    ): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        val user = auth?.currentUser ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول."))
        return try {
            db.collection("notifications").document().set(
                mapOf(
                    "title" to title.trim().take(150),
                    "body" to body.trim().take(500),
                    "newsId" to newsId.trim(),
                    "categoryId" to categoryId.trim(),
                    "targetTopic" to targetTopic.ifBlank { "breaking_news" },
                    "sentByUid" to user.uid,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
            Result.failure(e)
        }
    }

    // --- REGISTERED-USER NEGM_NES SYNDICATION API KEY ---
    suspend fun fetchUserNegmApiKey(uid: String): Pair<String, Pair<String, String>>? {
        val db = firestore ?: return null
        if (uid.isBlank()) return null
        return try {
            val snap = db.collection("api_keys").document(uid).get().await()
            if (!snap.exists()) return null
            val key = snap.getString("apiKey").orEmpty()
            val siteName = snap.getString("siteName").orEmpty()
            val allowedDomain = snap.getString("allowedDomain").orEmpty()
            if (key.startsWith("NEGM_NES_")) key to (siteName to allowedDomain) else null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveOrGenerateNegmApiKey(
        uid: String,
        email: String,
        existingKey: String = "",
        siteName: String = "",
        allowedDomain: String = "",
        regenerate: Boolean = false
    ): Result<String> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        if (uid.isBlank()) return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً للحصول على مفتاح NEGM_NES."))
        val safeKey = if (!regenerate && existingKey.matches(Regex("^NEGM_NES_[a-zA-Z0-9_\\-]{12,48}$"))) {
            existingKey
        } else {
            val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789"
            val sr = java.security.SecureRandom()
            val rand = buildString(18) {
                repeat(18) { append(alphabet[sr.nextInt(alphabet.length)]) }
            }
            "NEGM_NES_$rand"
        }
        return try {
            val ref = db.collection("api_keys").document(uid)
            val snap = ref.get().await()
            val cleanSite = siteName.trim().take(120)
            val cleanDomain = allowedDomain.trim()
                .removePrefix("https://")
                .removePrefix("http://")
                .substringBefore("/")
                .take(160)
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "apiKey" to safeKey,
                        "siteName" to cleanSite,
                        "allowedDomain" to cleanDomain,
                        "active" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val docData = mutableMapOf<String, Any>(
                    "ownerUid" to uid,
                    "apiKey" to safeKey,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanSite.isNotBlank()) docData["siteName"] = cleanSite
                if (cleanDomain.isNotBlank()) docData["allowedDomain"] = cleanDomain
                if (email.isNotBlank()) docData["ownerEmail"] = email.trim().take(150)
                ref.set(docData).await()
            }
            Result.success(safeKey)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "api_keys/$uid")
            Result.failure(e)
        }
    }

    suspend fun fetchUserNegmApiKeys(uid: String): List<com.example.data.model.NegmApiKeyConfig> {
        val db = firestore ?: return emptyList()
        if (uid.isBlank()) return emptyList()
        return try {
            val subSnap = db.collection("api_keys").document(uid).collection("keys").get().await()
            val list = subSnap.documents.mapNotNull { doc ->
                val apiKey = doc.getString("apiKey").orEmpty()
                if (!apiKey.startsWith("NEGM_NES_")) return@mapNotNull null
                com.example.data.model.NegmApiKeyConfig(
                    id = doc.id,
                    apiKey = apiKey,
                    label = doc.getString("label").orEmpty().ifBlank { "مفتاح NEGM_NES" },
                    allowedDomain = doc.getString("allowedDomain").orEmpty(),
                    defaultCategory = doc.getString("defaultCategory").orEmpty().ifBlank { "all" },
                    defaultLimit = (doc.getLong("defaultLimit") ?: 6L).toInt().coerceIn(1, 20),
                    defaultTheme = doc.getString("defaultTheme").orEmpty().ifBlank { "dark" },
                    layoutMode = doc.getString("layoutMode").orEmpty().ifBlank { "grid" },
                    accentColor = doc.getString("accentColor").orEmpty().ifBlank { "crimson" },
                    showSummary = doc.getBoolean("showSummary") ?: true,
                    refreshSec = (doc.getLong("refreshSec") ?: 120L).toInt().coerceIn(0, 3600),
                    active = doc.getBoolean("active") ?: true
                )
            }
            if (list.isNotEmpty()) return list
            // Backward compatibility: surface legacy single key doc if user created one earlier
            val legacy = fetchUserNegmApiKey(uid)
            if (legacy != null) {
                listOf(
                    com.example.data.model.NegmApiKeyConfig(
                        id = "legacy_primary",
                        apiKey = legacy.first,
                        label = legacy.second.first.ifBlank { "المفتاح الرئيسي" },
                        allowedDomain = legacy.second.second
                    )
                )
            } else {
                emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun saveNegmApiKeyItem(
        uid: String,
        email: String,
        config: com.example.data.model.NegmApiKeyConfig,
        regenerate: Boolean = false
    ): Result<com.example.data.model.NegmApiKeyConfig> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        if (uid.isBlank()) return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً."))
        val isCreatingNew = config.id.isBlank() || config.id == "legacy_primary"
        val keyRegex = Regex("^(NS_[a-zA-Z0-9_\\-]{12,56}|NEGM_NES_[a-zA-Z0-9_\\-]{12,48})$")
        val safeKey = if (!regenerate && !isCreatingNew && config.apiKey.matches(keyRegex)) {
            config.apiKey
        } else {
            val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789"
            val sr = java.security.SecureRandom()
            val rand = buildString(16) {
                repeat(16) { append(alphabet[sr.nextInt(alphabet.length)]) }
            }
            "NS_NEGM_NES_$rand"
        }
        val keyId = config.id.takeIf { it.isNotBlank() && it != "legacy_primary" && it.matches(Regex("^[a-zA-Z0-9_\\-]{1,120}$")) }
            ?: "key_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val cleanLabel = config.label.trim().ifBlank { "مفتاح NEGM_NES" }.take(80)
        val cleanDomain = config.allowedDomain.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .take(160)
        val cleanCat = config.defaultCategory.takeIf {
            it in setOf("all", "breaking", "politics", "world", "economy", "sports", "tech", "local", "art", "variety")
        } ?: "all"
        val cleanLimit = config.defaultLimit.coerceIn(1, 50)
        val cleanTheme = if (config.defaultTheme == "light") "light" else "dark"
        val cleanLayout = config.layoutMode.takeIf { it in setOf("grid", "list", "ticker") } ?: "grid"
        val cleanAccent = config.accentColor.takeIf { it in setOf("crimson", "cyan", "emerald", "gold") } ?: "crimson"
        val cleanRefresh = config.refreshSec.coerceIn(0, 3600)

        return try {
            val ref = db.collection("api_keys").document(uid).collection("keys").document(keyId)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "apiKey" to safeKey,
                        "label" to cleanLabel,
                        "allowedDomain" to cleanDomain,
                        "defaultCategory" to cleanCat,
                        "defaultLimit" to cleanLimit,
                        "defaultTheme" to cleanTheme,
                        "layoutMode" to cleanLayout,
                        "accentColor" to cleanAccent,
                        "showSummary" to config.showSummary,
                        "refreshSec" to cleanRefresh,
                        "active" to config.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "ownerUid" to uid,
                    "apiKey" to safeKey,
                    "label" to cleanLabel,
                    "defaultCategory" to cleanCat,
                    "defaultLimit" to cleanLimit,
                    "defaultTheme" to cleanTheme,
                    "layoutMode" to cleanLayout,
                    "accentColor" to cleanAccent,
                    "showSummary" to config.showSummary,
                    "refreshSec" to cleanRefresh,
                    "active" to config.active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanDomain.isNotBlank()) payload["allowedDomain"] = cleanDomain
                if (email.isNotBlank()) payload["ownerEmail"] = email.trim().take(150)
                ref.set(payload).await()
            }
            Result.success(
                config.copy(
                    id = keyId,
                    apiKey = safeKey,
                    label = cleanLabel,
                    allowedDomain = cleanDomain,
                    defaultCategory = cleanCat,
                    defaultLimit = cleanLimit,
                    defaultTheme = cleanTheme,
                    layoutMode = cleanLayout,
                    accentColor = cleanAccent,
                    refreshSec = cleanRefresh
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "api_keys/$uid/keys/$keyId")
            Result.failure(e)
        }
    }

    suspend fun deleteNegmApiKeyItem(uid: String, keyId: String): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        if (uid.isBlank() || keyId.isBlank()) return Result.failure(IllegalArgumentException("معرف غير صالح."))
        return try {
            if (keyId == "legacy_primary") {
                db.collection("api_keys").document(uid).delete().await()
            } else {
                db.collection("api_keys").document(uid).collection("keys").document(keyId).delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "api_keys/$uid/keys/$keyId")
            Result.failure(e)
        }
    }

    suspend fun saveAppSettings(
        commentsEnabled: Boolean,
        breakingTickerEnabled: Boolean,
        aboutSummary: String
    ): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        return try {
            db.collection("app_settings").document("public").set(
                mapOf(
                    "commentsEnabled" to commentsEnabled,
                    "breakingTickerEnabled" to breakingTickerEnabled,
                    "aboutSummary" to aboutSummary.trim().ifBlank { AppSettings().aboutSummary }.take(2000),
                    "contactEmail" to OWNER_EMAIL,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "app_settings/public")
            Result.failure(e)
        }
    }

    suspend fun publishAppUpdateRelease(
        versionCode: Int,
        versionName: String,
        updateNotes: String,
        downloadUrl: String,
        currentSettings: AppSettings = AppSettings()
    ): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        val cleanUrl = downloadUrl.trim()
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            return Result.failure(IllegalArgumentException("يرجى إدخال رابط تنزيل صحيح يبدأ بـ https://"))
        }
        return try {
            db.collection("app_settings").document("public").set(
                mapOf(
                    "commentsEnabled" to currentSettings.commentsEnabled,
                    "breakingTickerEnabled" to currentSettings.breakingTickerEnabled,
                    "latestAppVersionCode" to versionCode.coerceAtLeast(1),
                    "latestAppVersionName" to versionName.trim().ifBlank { "$versionCode.0" }.take(40),
                    "latestAppUpdateNotes" to updateNotes.trim().take(1000),
                    "latestAppDownloadUrl" to cleanUrl.take(1500),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "app_settings/public")
            Result.failure(e)
        }
    }

    suspend fun updateOwnerLiveBroadcast(
        active: Boolean,
        title: String,
        streamUrl: String,
        currentSettings: AppSettings = AppSettings()
    ): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        val cleanUrl = streamUrl.trim()
        if (active && !cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            return Result.failure(IllegalArgumentException("يرجى إدخال رابط بث مباشر صحيح (YouTube Live / HLS .m3u8 / MP4)."))
        }
        return try {
            db.collection("app_settings").document("public").set(
                mapOf(
                    "commentsEnabled" to currentSettings.commentsEnabled,
                    "breakingTickerEnabled" to currentSettings.breakingTickerEnabled,
                    "ownerLiveActive" to active,
                    "ownerLiveTitle" to title.trim().ifBlank { "البث المباشر الرسمي • نجم نيوز" }.take(300),
                    "ownerLiveUrl" to cleanUrl.take(1500),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "app_settings/public")
            Result.failure(e)
        }
    }

    suspend fun updateCommercialBannerVideoUrl(
        videoUrl: String,
        currentSettings: AppSettings = AppSettings()
    ): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        val cleanUrl = videoUrl.trim()
        if (cleanUrl.isNotBlank() && !cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            return Result.failure(IllegalArgumentException("يرجى إدخال رابط فيديو صحيح يبدأ بـ https:// أو تركه فارغاً لاستخدام الفيديو المدمج."))
        }
        return try {
            db.collection("app_settings").document("public").set(
                mapOf(
                    "commentsEnabled" to currentSettings.commentsEnabled,
                    "breakingTickerEnabled" to currentSettings.breakingTickerEnabled,
                    "commercialBannerVideoUrl" to cleanUrl.take(1500),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "app_settings/public")
            Result.failure(e)
        }
    }

    fun observeOwnerInvoices(): Flow<List<com.example.data.local.InvoiceRecord>> {
        val db = firestore ?: return kotlinx.coroutines.flow.flowOf(emptyList())
        if (auth?.currentUser == null) return kotlinx.coroutines.flow.flowOf(emptyList())
        return db.collection("invoices")
            .orderBy("createdEpochMs", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    com.example.data.local.InvoiceRecord(
                        id = doc.id,
                        invoiceNumber = (data["invoiceNumber"] as? String).orEmpty(),
                        clientName = (data["clientName"] as? String).orEmpty(),
                        category = (data["category"] as? String).orEmpty(),
                        amount = (data["amount"] as? Number)?.toDouble() ?: 0.0,
                        currency = (data["currency"] as? String)?.ifBlank { "EGP" } ?: "EGP",
                        isPaid = (data["paid"] as? Boolean) ?: false,
                        createdEpochMs = (data["createdEpochMs"] as? Number)?.toLong() ?: 0L,
                        notes = (data["notes"] as? String).orEmpty()
                    )
                }
            }
            .catch { err ->
                if (err is CancellationException && err.cause !is FirebaseFirestoreException) throw err
                handleFirestoreError(err, OperationType.LIST, "invoices")
                emit(emptyList())
            }
    }

    suspend fun saveOwnerInvoiceToCloud(record: com.example.data.local.InvoiceRecord): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("سجّل الدخول بحساب المالك للمزامنة السحابية."))
        return try {
            val payload = mutableMapOf<String, Any>(
                "invoiceNumber" to record.invoiceNumber.take(64),
                "clientName" to record.clientName.take(160),
                "category" to record.category.take(120),
                "amount" to record.amount.coerceAtLeast(0.0),
                "currency" to record.currency.take(12),
                "paid" to record.isPaid,
                "createdEpochMs" to record.createdEpochMs.coerceAtLeast(0L),
                "ownerUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (record.notes.isNotBlank()) {
                payload["notes"] = record.notes.take(1000)
            }
            db.collection("invoices").document(record.id).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "invoices/${record.id}")
            Result.failure(e)
        }
    }

    suspend fun updateOwnerInvoicePaidInCloud(invoiceId: String, paid: Boolean): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        if (auth?.currentUser == null) return Result.failure(IllegalStateException("سجّل الدخول بحساب المالك."))
        return try {
            db.collection("invoices").document(invoiceId).update(
                mapOf(
                    "paid" to paid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "invoices/$invoiceId")
            Result.failure(e)
        }
    }

    suspend fun deleteOwnerInvoiceFromCloud(invoiceId: String): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        if (auth?.currentUser == null) return Result.failure(IllegalStateException("سجّل الدخول بحساب المالك."))
        return try {
            db.collection("invoices").document(invoiceId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "invoices/$invoiceId")
            Result.failure(e)
        }
    }

    suspend fun submitSponsorRequest(
        companyName: String,
        contactInfo: String,
        packageType: String,
        budget: String,
        message: String
    ): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        val uid = auth?.currentUser?.uid ?: return Result.failure(IllegalStateException("يُرجى تسجيل الدخول بحساب Google لإرسال طلب الرعاية."))
        val pkg = packageType.lowercase().takeIf { it in setOf("banner", "reel", "campaign") } ?: "banner"
        if (companyName.trim().length < 2) return Result.failure(IllegalArgumentException("أدخل اسم الشركة أو العلامة التجارية."))
        if (contactInfo.trim().length < 3) return Result.failure(IllegalArgumentException("أدخل بريد أو رقم للتواصل."))
        if (message.trim().length < 4) return Result.failure(IllegalArgumentException("أدخل تفاصيل الحملة الإعلانية."))
        return try {
            val payload = mutableMapOf<String, Any>(
                "companyName" to companyName.trim().take(150),
                "contactInfo" to contactInfo.trim().take(180),
                "packageType" to pkg,
                "message" to message.trim().take(2000),
                "status" to "pending",
                "userId" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (budget.isNotBlank()) {
                payload["budget"] = budget.trim().take(80)
            }
            db.collection("sponsor_requests").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "sponsor_requests")
            Result.failure(e)
        }
    }

    fun observeSponsorRequests(): Flow<List<SponsorRequest>> {
        val db = firestore ?: return kotlinx.coroutines.flow.flowOf(emptyList())
        if (auth?.currentUser == null) return kotlinx.coroutines.flow.flowOf(emptyList())
        return db.collection("sponsor_requests")
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(100)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(SponsorRequest::class.java)?.copy(id = doc.id)
                }
            }
            .catch { err ->
                if (err is CancellationException && err.cause !is FirebaseFirestoreException) throw err
                handleFirestoreError(err, OperationType.LIST, "sponsor_requests")
                emit(emptyList())
            }
    }

    suspend fun updateSponsorRequestStatus(requestId: String, status: String): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        val safeStatus = status.lowercase().takeIf { it in setOf("pending", "contacted", "approved", "rejected") } ?: "pending"
        return try {
            db.collection("sponsor_requests").document(requestId).update(
                mapOf(
                    "status" to safeStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "sponsor_requests/$requestId")
            Result.failure(e)
        }
    }

    suspend fun deleteComment(newsId: String, commentId: String): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        return try {
            db.collection("news").document(newsId).collection("comments").document(commentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "news/$newsId/comments/$commentId")
            Result.failure(e)
        }
    }

    suspend fun processLocalImageWithWatermark(uri: Uri) =
        ImageWatermarkProcessor.processPickedImageForPublish(appContext, uri)

    suspend fun processImageUrlWithWatermark(imageUrl: String) =
        ImageWatermarkProcessor.processImageUrlWithWatermark(appContext, imageUrl)
}
