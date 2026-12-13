package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.local.LocalBookmarkEntity
import com.example.data.local.NegmDatabase
import com.example.data.model.BookmarkItem
import com.example.data.model.NewsArticle
import com.example.data.model.OWNER_EMAIL
import com.example.data.model.UpgradeRequest
import com.example.data.model.UserProfile
import com.example.data.remote.FirebaseSafe
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class UserRepository(
    context: Context,
    private val dbRoom: NegmDatabase = NegmDatabase.getInstance(context)
) {
    private val appContext = context.applicationContext
    private val firestore get() = FirebaseSafe.getFirestore(appContext)
    private val auth get() = FirebaseSafe.getAuth(appContext)
    private val messaging get() = FirebaseSafe.getMessaging(appContext)

    fun observeBookmarks(uid: String?): Flow<List<BookmarkItem>> {
        val localFlow = dbRoom.bookmarkDao().observeAll().map { list ->
            list.map { it.toDomain(uid.orEmpty()) }
        }
        val db = firestore
        if (uid.isNullOrBlank() || db == null) {
            return localFlow
        }
        val path = "users/$uid/bookmarks"
        val remoteFlow = db.collection("users").document(uid).collection("bookmarks")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(BookmarkItem::class.java, ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth?.currentUser?.uid == uid) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                }
                emit(emptyList())
            }

        return kotlinx.coroutines.flow.combine(localFlow, remoteFlow) { localList, remoteList ->
            val merged = linkedMapOf<String, BookmarkItem>()
            localList.forEach { merged[it.newsId] = it }
            remoteList.forEach { remote ->
                if (remote.newsId.isNotBlank() && !merged.containsKey(remote.newsId)) {
                    merged[remote.newsId] = remote
                }
            }
            merged.values.sortedByDescending { it.savedAt?.toDate()?.time ?: 0L }
        }
    }

    suspend fun syncUserProfileOnSignIn(user: FirebaseUser, favoriteCategories: List<String>) {
        val db = firestore ?: return
        val docRef = db.collection("users").document(user.uid)
        try {
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to user.uid,
                        "displayName" to (user.displayName ?: "قارئ نجم نيوز").take(100),
                        "email" to (user.email ?: "").take(150),
                        "photoUrl" to (user.photoUrl?.toString() ?: "").take(1000),
                        "favoriteCategories" to favoriteCategories.take(15),
                        "notificationsEnabled" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val existingDisplayName = snap.getString("displayName").orEmpty().trim()
                val updateFields = mutableMapOf<String, Any>(
                    "email" to (user.email ?: "").take(150),
                    "photoUrl" to (user.photoUrl?.toString() ?: "").take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (existingDisplayName.isBlank()) {
                    updateFields["displayName"] = (user.displayName ?: "قارئ نجم نيوز").take(100)
                }
                docRef.update(updateFields).await()
            }

            // Sync any local guest bookmarks into cloud bookmarks
            val localBookmarks = dbRoom.bookmarkDao().getAllOnce()
            val validIdRegex = Regex("^[a-zA-Z0-9_-]{1,128}$")
            for (local in localBookmarks) {
                if (!validIdRegex.matches(local.newsId)) continue
                val bmRef = docRef.collection("bookmarks").document(local.newsId)
                val existing = try { bmRef.get().await().exists() } catch (_: Exception) { false }
                if (!existing) {
                    bmRef.set(
                        mapOf(
                            "newsId" to local.newsId,
                            "userId" to user.uid,
                            "title" to local.title.ifBlank { "خبر محفوظ" }.take(300),
                            "summary" to local.summary.take(1000),
                            "imageUrl" to local.imageUrl.take(1500),
                            "categoryId" to local.categoryId.ifBlank { "world" }.take(64),
                            "categoryName" to local.categoryName.ifBlank { "الأخبار العالمية" }.take(64),
                            "sourceName" to local.sourceName.take(120),
                            "sourceUrl" to local.sourceUrl.take(1500),
                            "listName" to local.listName.ifBlank { "المفضلة" }.take(64),
                            "savedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
        }
    }

    fun observeUserProfile(uid: String?): Flow<UserProfile?> {
        val db = firestore
        if (uid.isNullOrBlank() || db == null) {
            return kotlinx.coroutines.flow.flowOf(null)
        }
        return db.collection("users").document(uid)
            .snapshots()
            .map { snap -> snap.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth?.currentUser?.uid == uid) {
                    handleFirestoreError(fsErr ?: error, OperationType.GET, "users/$uid")
                }
                emit(null)
            }
    }

    suspend fun toggleBookmark(
        article: NewsArticle,
        isCurrentlyBookmarked: Boolean,
        listName: String = "المفضلة"
    ): Result<Boolean> {
        val uid = auth?.currentUser?.uid
        val db = firestore

        return try {
            if (isCurrentlyBookmarked) {
                dbRoom.bookmarkDao().deleteByNewsId(article.id)
                if (uid != null && db != null) {
                    runCatching {
                        db.collection("users").document(uid)
                            .collection("bookmarks").document(article.id)
                            .delete().await()
                    }
                }
                Result.success(false)
            } else {
                dbRoom.bookmarkDao().upsert(
                    LocalBookmarkEntity(
                        newsId = article.id,
                        title = article.title,
                        summary = article.summary,
                        imageUrl = article.imageUrl,
                        categoryId = article.categoryId,
                        categoryName = article.categoryName,
                        sourceName = article.sourceName,
                        sourceUrl = article.sourceUrl,
                        listName = listName,
                        savedEpochMs = System.currentTimeMillis(),
                        content = article.content,
                        authorName = article.verifiedJournalistDisplay(),
                        publishedEpochMs = article.effectivePublishedMs(),
                        breaking = article.breaking
                    )
                )
                if (uid != null && db != null) {
                    runCatching {
                        db.collection("users").document(uid)
                            .collection("bookmarks").document(article.id)
                            .set(
                                mapOf(
                                    "newsId" to article.id,
                                    "userId" to uid,
                                    "title" to article.title.take(300),
                                    "summary" to article.summary.take(1000),
                                    "imageUrl" to article.imageUrl.take(1500),
                                    "categoryId" to article.categoryId.take(64),
                                    "categoryName" to article.categoryName.take(64),
                                    "sourceName" to article.sourceName.take(120),
                                    "sourceUrl" to article.sourceUrl.take(1500),
                                    "listName" to listName.take(64),
                                    "savedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                    }
                }
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/${uid ?: "local"}/bookmarks/${article.id}")
            Result.failure(e)
        }
    }

    suspend fun moveBookmarkToList(newsId: String, newListName: String): Result<Unit> {
        val cleanList = newListName.trim().ifBlank { "المفضلة" }.take(64)
        val uid = auth?.currentUser?.uid
        val db = firestore
        return try {
            dbRoom.bookmarkDao().updateListName(newsId, cleanList)
            if (uid != null && db != null) {
                runCatching {
                    db.collection("users").document(uid)
                        .collection("bookmarks").document(newsId)
                        .update("listName", cleanList)
                        .await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateTopicSubscription(topic: String, subscribe: Boolean) {
        val fcm = messaging ?: return
        try {
            if (subscribe) fcm.subscribeToTopic(topic).await()
            else fcm.unsubscribeFromTopic(topic).await()
        } catch (e: Exception) {
            Log.w("UserRepository", "FCM topic update skipped for $topic: ${e.message}")
        }
    }

    suspend fun submitContactMessage(
        senderName: String,
        senderEmail: String,
        subject: String,
        message: String
    ): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("الإرسال المباشر يتطلب الاتصال بـ Firebase."))
        val user = auth?.currentUser ?: return Result.failure(IllegalStateException("يُرجى تسجيل الدخول بحساب Google لإرسال الرسالة مباشرة، أو مراسلتنا عبر البريد الإلكتروني."))
        return try {
            db.collection("contact_messages").document().set(
                mapOf(
                    "senderName" to senderName.trim().take(100),
                    "senderEmail" to senderEmail.trim().take(150),
                    "subject" to subject.trim().take(150),
                    "message" to message.trim().take(2000),
                    "userId" to user.uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "contact_messages")
            Result.failure(e)
        }
    }

    suspend fun saveNotificationPreferences(
        notificationCategories: Set<String>,
        breakingOnly: Boolean,
        soundEnabled: Boolean,
        vibrationEnabled: Boolean,
        notificationsEnabled: Boolean
    ): Result<Unit> {
        val db = firestore ?: return Result.success(Unit)
        val user = auth?.currentUser ?: return Result.success(Unit)
        val docRef = db.collection("users").document(user.uid)
        return try {
            val snap = docRef.get().await()
            val payload = mapOf(
                "notificationCategories" to notificationCategories.toList().take(20),
                "notificationBreakingOnly" to breakingOnly,
                "notificationSoundEnabled" to soundEnabled,
                "notificationVibrationEnabled" to vibrationEnabled,
                "notificationsEnabled" to notificationsEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                docRef.update(payload).await()
            } else {
                docRef.set(
                    payload + mapOf(
                        "userId" to user.uid,
                        "displayName" to (user.displayName ?: "قارئ نجم نيوز").take(100),
                        "email" to (user.email ?: "").take(150),
                        "photoUrl" to (user.photoUrl?.toString() ?: "").take(1000),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveUserProfileCustomization(
        displayName: String,
        bio: String,
        customAvatarDataUrl: String?
    ): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("خدمة السحابة غير مفعّلة."))
        val user = auth?.currentUser ?: return Result.failure(IllegalStateException("يُرجى تسجيل الدخول بحساب Google أولاً لحفظ ملفك الشخصي."))
        val cleanName = displayName.trim().ifBlank { user.displayName ?: "قارئ نجم نيوز" }.take(100)
        val cleanBio = bio.trim().take(300)
        val docRef = db.collection("users").document(user.uid)
        return try {
            val snap = docRef.get().await()
            val fields = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "bio" to cleanBio,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (customAvatarDataUrl != null) {
                fields["customAvatarDataUrl"] = customAvatarDataUrl.take(195_000)
            }
            if (snap.exists()) {
                docRef.update(fields).await()
            } else {
                fields["userId"] = user.uid
                fields["email"] = (user.email ?: "").take(150)
                fields["photoUrl"] = (user.photoUrl?.toString() ?: "").take(1000)
                fields["notificationsEnabled"] = true
                fields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(fields).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeMyUpgradeRequest(uid: String?): Flow<UpgradeRequest?> {
        val db = firestore
        if (uid.isNullOrBlank() || db == null) {
            return kotlinx.coroutines.flow.flowOf(null)
        }
        return db.collection("upgrade_requests").document(uid)
            .snapshots()
            .map { snap -> snap.toObject(UpgradeRequest::class.java, ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth?.currentUser?.uid == uid) {
                    handleFirestoreError(fsErr ?: error, OperationType.GET, "upgrade_requests/$uid")
                }
                emit(null)
            }
    }

    fun observeAllUpgradeRequestsForOwner(): Flow<List<UpgradeRequest>> {
        val db = firestore ?: return kotlinx.coroutines.flow.flowOf(emptyList())
        return db.collection("upgrade_requests")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(UpgradeRequest::class.java, ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                handleFirestoreError(fsErr ?: error, OperationType.LIST, "upgrade_requests")
                emit(emptyList())
            }
    }

    suspend fun submitUpgradeRequest(
        requestedRole: String,
        reason: String,
        portfolioUrl: String = "",
        displayNameOverride: String = "",
        avatarDataUrl: String = ""
    ): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("خدمة السحابة غير مفعّلة."))
        val user = auth?.currentUser ?: return Result.failure(IllegalStateException("يُرجى تسجيل الدخول أولاً لتقديم طلب ترقية."))
        val safeRole = requestedRole.lowercase().takeIf { it in setOf("reporter", "moderator", "editor") } ?: "reporter"
        val cleanReason = reason.trim().take(1000)
        if (cleanReason.length < 4) {
            return Result.failure(IllegalArgumentException("يُرجى كتابة نبذة أو سبب واضح (4 أحرف على الأقل)."))
        }
        val cleanName = displayNameOverride.trim().ifBlank { user.displayName ?: "عضو نجم نيوز" }.take(100)
        val cleanEmail = (user.email ?: "").trim().take(150)
        if (cleanEmail.length < 3) {
            return Result.failure(IllegalStateException("البريد الإلكتروني غير متاح في الحساب الحالي."))
        }
        val docRef = db.collection("upgrade_requests").document(user.uid)
        return try {
            val snap = docRef.get().await()
            if (snap.exists() && snap.getString("status") == "approved") {
                return Result.failure(IllegalStateException("حسابك حاصل بالفعل على موافقة الترقية من المالك."))
            }
            val payload = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "userEmail" to cleanEmail,
                "requestedRole" to safeRole,
                "reason" to cleanReason,
                "portfolioUrl" to portfolioUrl.trim().take(500),
                "status" to "pending",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (avatarDataUrl.isNotBlank()) {
                payload["avatarDataUrl"] = avatarDataUrl.take(195_000)
            }
            if (snap.exists()) {
                docRef.update(payload).await()
            } else {
                payload["userId"] = user.uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun reviewUpgradeRequest(
        request: UpgradeRequest,
        approve: Boolean,
        reviewNote: String = ""
    ): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("خدمة السحابة غير مفعّلة."))
        val owner = auth?.currentUser ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول بحساب المالك."))
        if (!owner.email.equals(OWNER_EMAIL, ignoreCase = true) || !owner.isEmailVerified) {
            return Result.failure(SecurityException("مراجعة طلبات الترقية متاحة للمالك الرئيسي فقط."))
        }
        val targetUid = request.userId.ifBlank { request.id }
        if (targetUid.isBlank()) {
            return Result.failure(IllegalArgumentException("معرف المستخدم غير صالح."))
        }
        val newStatus = if (approve) "approved" else "rejected"
        val cleanNote = reviewNote.trim().take(500)
        return try {
            // 1. Update upgrade_requests/{uid}
            db.collection("upgrade_requests").document(targetUid).update(
                mapOf(
                    "status" to newStatus,
                    "reviewNote" to cleanNote,
                    "reviewedByUid" to owner.uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // 2. If approved, stamp verifiedRoleBadge on users/{uid} (and add to moderators if moderator/editor)
            if (approve) {
                val safeRole = request.requestedRole.lowercase().takeIf { it in setOf("reporter", "moderator", "editor") } ?: "reporter"
                val userDocRef = db.collection("users").document(targetUid)
                val userSnap = runCatching { userDocRef.get().await() }.getOrNull()
                if (userSnap != null && userSnap.exists()) {
                    userDocRef.update(
                        mapOf(
                            "verifiedRoleBadge" to safeRole,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                val targetEmail = request.userEmail.trim().lowercase()
                if ((safeRole == "moderator" || safeRole == "editor") && targetEmail.contains("@")) {
                    val modRef = db.collection("moderators").document(targetEmail)
                    val modSnap = runCatching { modRef.get().await() }.getOrNull()
                    if (modSnap != null && modSnap.exists()) {
                        modRef.update(
                            mapOf(
                                "displayName" to request.displayName.ifBlank { targetEmail }.take(80),
                                "role" to safeRole,
                                "active" to true,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    } else {
                        modRef.set(
                            mapOf(
                                "email" to targetEmail,
                                "displayName" to request.displayName.ifBlank { targetEmail }.take(80),
                                "role" to safeRole,
                                "active" to true,
                                "addedByUid" to owner.uid,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "upgrade_requests/$targetUid")
            Result.failure(e)
        }
    }
}
