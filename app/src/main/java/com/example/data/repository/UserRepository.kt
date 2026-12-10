package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.local.LocalBookmarkEntity
import com.example.data.local.NegmDatabase
import com.example.data.model.BookmarkItem
import com.example.data.model.NewsArticle
import com.example.data.model.UserProfile
import com.example.data.remote.FirebaseSafe
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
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
                docRef.update(
                    mapOf(
                        "displayName" to (user.displayName ?: "قارئ نجم نيوز").take(100),
                        "email" to (user.email ?: "").take(150),
                        "photoUrl" to (user.photoUrl?.toString() ?: "").take(1000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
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
}
