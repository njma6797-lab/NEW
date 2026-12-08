package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.data.local.CachedArticleEntity
import com.example.data.local.NegmDatabase
import com.example.data.model.AnalyticsSummary
import com.example.data.model.AppNotification
import com.example.data.model.AppSettings
import com.example.data.model.ArticleComment
import com.example.data.model.ArticleStatus
import com.example.data.model.BreakingNewsItem
import com.example.data.model.DefaultCategories
import com.example.data.model.NewsArticle
import com.example.data.model.NewsCategory
import com.example.data.model.OWNER_EMAIL
import com.example.data.remote.FirebaseSafe
import com.example.data.remote.OperationType
import com.example.data.remote.RssWireClient
import com.example.data.remote.handleFirestoreError
import com.example.util.ImageWatermarkProcessor
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.io.File
import java.util.Date
import java.util.UUID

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

    fun observePublishedNews(limitCount: Long = 100L): Flow<List<NewsArticle>> {
        val db = firestore
        val roomFlow = dbRoom.articleDao().observePublished().map { list -> list.map { it.toDomain() } }

        if (db == null) return roomFlow

        val firestoreFlow = db.collection("news")
            .whereEqualTo("status", ArticleStatus.PUBLISHED.wireValue)
            .limit(limitCount)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(NewsArticle::class.java, ServerTimestampBehavior.ESTIMATE)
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
            val remoteIds = remote.map { it.id }.toSet()
            val wireOnly = cached.filter { it.isExternalWire && it.id !in remoteIds }
            (remote + wireOnly)
                .distinctBy { it.id }
                .sortedWith(
                    compareByDescending<NewsArticle> { it.pinned }
                        .thenByDescending { it.effectivePublishedMs() }
                )
        }
    }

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
                    .sortedWith(compareBy<BreakingNewsItem> { it.priority }.thenByDescending { it.createdAt ?: Timestamp(0, 0) })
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
        if (db == null || newsId.isBlank() || newsId.startsWith("wire_")) {
            return flowOf(emptyList())
        }
        return db.collection("news").document(newsId).collection("comments")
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
                handleFirestoreError(fsErr ?: error, OperationType.LIST, "news/$newsId/comments")
                emit(emptyList())
            }
    }

    suspend fun refreshLiveWireNews(): Result<Int> {
        return try {
            val articles = rssWireClient.fetchLiveVerifiedNews(maxPerSource = 20)
            if (articles.isNotEmpty()) {
                dbRoom.articleDao().clearExternalWire()
                dbRoom.articleDao().upsertAll(articles.map { CachedArticleEntity.fromDomain(it) })
            }
            Result.success(articles.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("NewsRepository", "Live wire sync skipped: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun getArticleById(newsId: String): NewsArticle? {
        val cached = dbRoom.articleDao().getById(newsId)?.toDomain()
        val db = firestore ?: return cached
        return try {
            val snap = db.collection("news").document(newsId).get().await()
            snap.toObject(NewsArticle::class.java, ServerTimestampBehavior.ESTIMATE) ?: cached
        } catch (e: Exception) {
            cached
        }
    }

    suspend fun incrementArticleView(newsId: String) {
        try {
            dbRoom.articleDao().incrementViews(newsId)
            val db = firestore ?: return
            if (newsId.startsWith("wire_") || auth?.currentUser == null) return
            db.collection("news").document(newsId)
                .update("viewsCount", FieldValue.increment(1L))
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d("NewsRepository", "View count sync note: ${e.message}")
        }
    }

    suspend fun addComment(newsId: String, text: String): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("خدمة التعليقات تتطلب تفعيل Firebase."))
        val user = auth?.currentUser ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً لإضافة تعليق."))
        val cleanText = text.trim()
        if (cleanText.isEmpty() || cleanText.length > 1000) {
            return Result.failure(IllegalArgumentException("يجب أن يكون التعليق بين 1 و 1000 حرف."))
        }
        val path = "news/$newsId/comments"
        return try {
            val payload = mapOf(
                "userId" to user.uid,
                "authorName" to (user.displayName ?: "قارئ نجم نيوز").take(80),
                "text" to cleanText,
                "status" to "approved",
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("news").document(newsId).collection("comments").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- SERVER-VERIFIED ADMIN CHECK ---
    suspend fun verifyServerAdmin(user: FirebaseUser?): Boolean {
        if (user == null) return false
        val isOwnerEmailVerified = user.email.equals(OWNER_EMAIL, ignoreCase = true) && user.isEmailVerified
        val db = firestore ?: return false
        return try {
            val tokenResult = user.getIdToken(false).await()
            val hasCustomClaim = (tokenResult.claims["admin"] as? Boolean) == true
            val roleDoc = try {
                db.collection("admin_roles").document(user.uid).get().await()
            } catch (_: Exception) {
                null
            }
            val hasRoleDoc = roleDoc?.exists() == true
            val verified = isOwnerEmailVerified || hasCustomClaim || hasRoleDoc
            if (isOwnerEmailVerified && !hasRoleDoc) {
                ensureOwnerAdminRoleDoc(user)
            }
            verified
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            isOwnerEmailVerified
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

    // --- ADMIN IMAGE UPLOAD (ORIGINAL + WATERMARKED) ---
    suspend fun uploadProcessedImages(
        watermarkedFile: File,
        originalFile: File
    ): Result<Pair<String, String>> {
        val storageInstance = storage
        if (storageInstance == null) {
            return Result.success(Uri.fromFile(watermarkedFile).toString() to Uri.fromFile(originalFile).toString())
        }
        return try {
            val fileId = UUID.randomUUID().toString().take(12)
            val wmRef = storageInstance.reference.child("news_images/watermarked/wm_$fileId.jpg")
            val origRef = storageInstance.reference.child("news_images/originals/orig_$fileId.jpg")

            wmRef.putFile(Uri.fromFile(watermarkedFile)).await()
            val wmUrl = wmRef.downloadUrl.await().toString()

            origRef.putFile(Uri.fromFile(originalFile)).await()
            val origUrl = origRef.downloadUrl.await().toString()

            Result.success(wmUrl to origUrl)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("NewsRepository", "Firebase Storage upload unavailable, falling back to local URI: ${e.message}")
            Result.success(Uri.fromFile(watermarkedFile).toString() to Uri.fromFile(originalFile).toString())
        }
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
        existingArticles: List<NewsArticle>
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
                "authorName" to authorName.trim().ifBlank { user.displayName ?: "نجم نيوز" }.take(120),
                "sourceName" to sourceName.trim().ifBlank { "نجم نيوز" }.take(120),
                "sourceUrl" to sourceUrl.trim().take(1500),
                "tags" to tags.map { it.trim() }.filter { it.isNotBlank() }.take(20),
                "breaking" to breaking,
                "pinned" to pinned,
                "status" to status.wireValue,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (status == ArticleStatus.PUBLISHED) {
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

            // Sync breaking ticker entry if marked breaking & published
            if (breaking && status == ArticleStatus.PUBLISHED) {
                saveBreakingNewsItem(
                    existingId = null,
                    title = cleanTitle,
                    newsId = docRef.id,
                    active = true,
                    priority = 1L
                )
            }

            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existingId == null) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteArticle(newsId: String): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        return try {
            db.collection("news").document(newsId).delete().await()
            dbRoom.articleDao().deleteById(newsId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "news/$newsId")
            Result.failure(e)
        }
    }

    suspend fun updateArticleFlags(
        newsId: String,
        status: ArticleStatus? = null,
        pinned: Boolean? = null,
        breaking: Boolean? = null
    ): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        return try {
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (status != null) {
                updates["status"] = status.wireValue
                if (status == ArticleStatus.PUBLISHED) updates["publishedAt"] = FieldValue.serverTimestamp()
            }
            if (pinned != null) updates["pinned"] = pinned
            if (breaking != null) updates["breaking"] = breaking
            db.collection("news").document(newsId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "news/$newsId")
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

    suspend fun saveAppSettings(commentsEnabled: Boolean, breakingTickerEnabled: Boolean): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firebase غير متاح."))
        return try {
            db.collection("app_settings").document("public").set(
                mapOf(
                    "commentsEnabled" to commentsEnabled,
                    "breakingTickerEnabled" to breakingTickerEnabled,
                    "contactEmail" to OWNER_EMAIL,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "app_settings/public")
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
}
