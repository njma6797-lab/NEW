package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.ArticleStatus
import com.example.data.model.BookmarkItem
import com.example.data.model.NewsArticle
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import java.util.Date

@Entity(tableName = "cached_articles")
data class CachedArticleEntity(
    @PrimaryKey val id: String,
    val title: String,
    val summary: String,
    val content: String,
    val categoryId: String,
    val categoryName: String,
    val imageUrl: String,
    val originalImageUrl: String,
    val additionalImagesCsv: String,
    val authorName: String,
    val authorUid: String,
    val sourceName: String,
    val sourceUrl: String,
    val tagsCsv: String,
    val viewsCount: Long,
    val breaking: Boolean,
    val pinned: Boolean,
    val status: String,
    val publishedEpochMs: Long,
    val isExternalWire: Boolean
) {
    fun toDomain(): NewsArticle = NewsArticle(
        id = id,
        title = title,
        summary = summary,
        content = content,
        categoryId = categoryId,
        categoryName = categoryName,
        imageUrl = imageUrl,
        originalImageUrl = originalImageUrl,
        additionalImages = additionalImagesCsv.split("|").filter { it.isNotBlank() },
        authorName = authorName,
        authorUid = authorUid,
        sourceName = sourceName,
        sourceUrl = sourceUrl,
        tags = tagsCsv.split(",").filter { it.isNotBlank() },
        viewsCount = viewsCount,
        breaking = breaking,
        pinned = pinned,
        status = status,
        publishedAt = if (publishedEpochMs > 0L) Timestamp(Date(publishedEpochMs)) else null,
        isExternalWire = isExternalWire,
        localPublishedEpochMs = publishedEpochMs
    )

    companion object {
        fun fromDomain(article: NewsArticle): CachedArticleEntity = CachedArticleEntity(
            id = article.id,
            title = article.title,
            summary = article.summary,
            content = article.content,
            categoryId = article.categoryId,
            categoryName = article.categoryName,
            imageUrl = article.imageUrl,
            originalImageUrl = article.originalImageUrl,
            additionalImagesCsv = article.additionalImages.joinToString("|"),
            authorName = article.authorName,
            authorUid = article.authorUid,
            sourceName = article.sourceName,
            sourceUrl = article.sourceUrl,
            tagsCsv = article.tags.joinToString(","),
            viewsCount = article.viewsCount,
            breaking = article.breaking,
            pinned = article.pinned,
            status = article.status,
            publishedEpochMs = article.effectivePublishedMs().takeIf { it > 0L } ?: System.currentTimeMillis(),
            isExternalWire = article.isExternalWire
        )
    }
}

@Entity(tableName = "local_bookmarks")
data class LocalBookmarkEntity(
    @PrimaryKey val newsId: String,
    val title: String,
    val summary: String,
    val imageUrl: String,
    val categoryId: String,
    val categoryName: String,
    val sourceName: String,
    val sourceUrl: String,
    val listName: String,
    val savedEpochMs: Long
) {
    fun toDomain(userId: String = ""): BookmarkItem = BookmarkItem(
        id = newsId,
        newsId = newsId,
        userId = userId,
        title = title,
        summary = summary,
        imageUrl = imageUrl,
        categoryId = categoryId,
        categoryName = categoryName,
        sourceName = sourceName,
        sourceUrl = sourceUrl,
        listName = listName,
        savedAt = Timestamp(Date(savedEpochMs))
    )
}

@Dao
interface ArticleDao {
    @Query("SELECT * FROM cached_articles WHERE status = 'published' ORDER BY publishedEpochMs DESC")
    fun observePublished(): Flow<List<CachedArticleEntity>>

    @Query("SELECT * FROM cached_articles WHERE status = 'published' ORDER BY publishedEpochMs DESC LIMIT 1")
    suspend fun getLatestPublishedOnce(): CachedArticleEntity?

    @Query("SELECT * FROM cached_articles WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CachedArticleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CachedArticleEntity>)

    @Query("DELETE FROM cached_articles WHERE isExternalWire = 1")
    suspend fun clearExternalWire()

    @Query("DELETE FROM cached_articles WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE cached_articles SET viewsCount = viewsCount + 1 WHERE id = :id")
    suspend fun incrementViews(id: String)
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM local_bookmarks ORDER BY savedEpochMs DESC")
    fun observeAll(): Flow<List<LocalBookmarkEntity>>

    @Query("SELECT * FROM local_bookmarks ORDER BY savedEpochMs DESC")
    suspend fun getAllOnce(): List<LocalBookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: LocalBookmarkEntity)

    @Query("DELETE FROM local_bookmarks WHERE newsId = :newsId")
    suspend fun deleteByNewsId(newsId: String)
}

@Database(
    entities = [CachedArticleEntity::class, LocalBookmarkEntity::class],
    version = 1,
    exportSchema = false
)
abstract class NegmDatabase : RoomDatabase() {
    abstract fun articleDao(): ArticleDao
    abstract fun bookmarkDao(): BookmarkDao

    companion object {
        @Volatile
        private var instance: NegmDatabase? = null

        fun getInstance(context: Context): NegmDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    NegmDatabase::class.java,
                    "negm_news_cache.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
    }
}
