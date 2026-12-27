package com.example.data.model

import android.net.Uri
import androidx.annotation.Keep
import com.example.data.local.AppLanguage
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val OWNER_EMAIL = "njma6797@gmail.com"
const val VERIFIED_JOURNALIST_NAME = "Mohamed negm"
const val DEEP_LINK_HOST = "https://negmnews.web.app"
const val CUSTOM_SCHEME = "negmnews"
const val OFFICIAL_FACEBOOK_URL = "https://www.facebook.com/N3gmNews"
const val OFFICIAL_FACEBOOK_HANDLE = "@N3gmNews"
const val OFFICIAL_TIKTOK_URL = "https://www.tiktok.com/"

enum class PublishPlatform {
    FACEBOOK,
    TIKTOK
}

enum class ArticleStatus(val wireValue: String, val arabicLabel: String) {
    PUBLISHED("published", "منشور"),
    DRAFT("draft", "مسودة"),
    SCHEDULED("scheduled", "مجدول"),
    PAUSED("paused", "متوقف");

    companion object {
        fun fromWire(value: String?): ArticleStatus =
            entries.firstOrNull { it.wireValue == value } ?: PUBLISHED
    }
}

@Keep
@IgnoreExtraProperties
data class NewsCategory(
    @DocumentId val id: String = "",
    val name: String = "",
    val slug: String = "",
    val order: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun NewsCategory.localizedName(language: AppLanguage): String {
    if (language != AppLanguage.EN) return name
    return when (id.lowercase()) {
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
        else -> name
    }
}

object DefaultCategories {
    val canonical: List<NewsCategory> = listOf(
        NewsCategory(id = "breaking", name = "الأخبار العاجلة", slug = "breaking", order = 1, active = true),
        NewsCategory(id = "local", name = "الأخبار المحلية", slug = "local", order = 2, active = true),
        NewsCategory(id = "world", name = "الأخبار العالمية", slug = "world", order = 3, active = true),
        NewsCategory(id = "politics", name = "السياسة", slug = "politics", order = 4, active = true),
        NewsCategory(id = "economy", name = "الاقتصاد", slug = "economy", order = 5, active = true),
        NewsCategory(id = "tech", name = "التكنولوجيا", slug = "tech", order = 6, active = true),
        NewsCategory(id = "sports", name = "الرياضة", slug = "sports", order = 7, active = true),
        NewsCategory(id = "art", name = "الفن", slug = "art", order = 8, active = true),
        NewsCategory(id = "accidents", name = "الحوادث", slug = "accidents", order = 9, active = true),
        NewsCategory(id = "variety", name = "المنوعات", slug = "variety", order = 10, active = true),
        NewsCategory(id = "food", name = "أكلتي", slug = "food", order = 11, active = true)
    )
}

@Keep
@IgnoreExtraProperties
data class NewsArticle(
    @DocumentId val id: String = "",
    val title: String = "",
    val summary: String = "",
    val content: String = "",
    val categoryId: String = "world",
    val categoryName: String = "الأخبار العالمية",
    val imageUrl: String = "",
    val originalImageUrl: String = "",
    val additionalImages: List<String> = emptyList(),
    val authorName: String = VERIFIED_JOURNALIST_NAME,
    val authorUid: String = "",
    val sourceName: String = "نجم نيوز",
    val sourceUrl: String = "",
    val tags: List<String> = emptyList(),
    val viewsCount: Long = 0L,
    val breaking: Boolean = false,
    val pinned: Boolean = false,
    val status: String = ArticleStatus.PUBLISHED.wireValue,
    @ServerTimestamp val publishedAt: Timestamp? = null,
    val scheduledAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    @get:Exclude val isExternalWire: Boolean = false,
    @get:Exclude val localPublishedEpochMs: Long = 0L,
    @get:Exclude val languageCode: String = "ar",
    val titleEn: String = "",
    val summaryEn: String = "",
    val contentEn: String = "",
    val isMachineTranslated: Boolean = false,
    val translationReviewed: Boolean = false,
    val verificationStatus: String = "verified",
    val correctionsLog: List<String> = emptyList(),
    val timelineNotes: List<String> = emptyList(),
    val imageCaption: String = "",
    val videoUrl: String = "",
    val breakingExpiresAtMs: Long = 0L,
    val isOpinion: Boolean = false,
    val isInfographic: Boolean = false,
    val isTodayFile: Boolean = false,
    val isEditorsPick: Boolean = false,
    val countryTag: String = "",
    val liveUpdates: List<String> = emptyList()
) {
    @Exclude
    fun hasEnglishVersion(): Boolean = titleEn.isNotBlank() && (contentEn.isNotBlank() || summaryEn.isNotBlank())

    @Exclude
    fun isBreakingActive(nowMs: Long = System.currentTimeMillis()): Boolean =
        breaking && (breakingExpiresAtMs <= 0L || breakingExpiresAtMs > nowMs)

    @Exclude
    fun effectivePublishedMs(): Long {
        if (localPublishedEpochMs > 0L) return localPublishedEpochMs
        val ts = publishedAt ?: createdAt ?: updatedAt
        return ts?.toDate()?.time ?: 0L
    }

    @Exclude
    fun verifiedJournalistDisplay(): String {
        val clean = authorName.trim()
        return if (clean.isBlank() ||
            clean == "هيئة تحرير نجم نيوز" ||
            (isExternalWire && clean == sourceName.trim())
        ) {
            VERIFIED_JOURNALIST_NAME
        } else {
            clean
        }
    }

    @Exclude
    fun statusEnum(): ArticleStatus = ArticleStatus.fromWire(status)

    @Exclude
    fun permanentLink(): String = "$DEEP_LINK_HOST/?news=${Uri.encode(id)}"

    @Exclude
    fun estimatedReadingMinutes(): Int {
        val text = "${title} ${summary} ${content}".trim()
        if (text.isBlank()) return 1
        val words = text.split(Regex("\\s+")).count { it.isNotBlank() }
        return ((words + 169) / 170).coerceIn(1, 15)
    }

    @Exclude
    fun paragraphs(): List<String> =
        content
            .replace("\r\n", "\n")
            .split(Regex("\n{2,}"))
            .map { it.trim() }
            .filter { it.isNotBlank() }

    @Exclude
    fun readingMinutes(): Int {
        val wordCount = (title + " " + summary + " " + content)
            .trim()
            .split(Regex("\\s+"))
            .count { it.isNotBlank() }
        return (wordCount / 160).coerceAtLeast(1)
    }

    @Exclude
    fun editorialRankScore(nowMs: Long = System.currentTimeMillis()): Long {
        val pubMs = effectivePublishedMs().coerceAtMost(nowMs)
        val ageMs = (nowMs - pubMs).coerceAtLeast(0L)
        val recencyScore = when {
            pubMs <= 0L -> -500_000L
            ageMs <= 30L * 60_000L -> 550_000L
            ageMs <= 2L * 3_600_000L -> 430_000L
            ageMs <= 6L * 3_600_000L -> 300_000L
            ageMs <= 12L * 3_600_000L -> 180_000L
            ageMs <= 24L * 3_600_000L -> 80_000L
            ageMs <= 48L * 3_600_000L -> -40_000L
            else -> -250_000L
        }
        val breakingBoost = when {
            breaking && ageMs <= 18L * 3_600_000L -> 220_000L
            breaking -> 25_000L
            else -> 0L
        }
        val ownerBoost = if (!isExternalWire) 110_000L else 0L
        val mediaBoost = if (imageUrl.isNotBlank()) 90_000L else -60_000L
        val depthBoost = when {
            summary.length >= 120 -> 45_000L
            summary.length >= 50 -> 25_000L
            else -> 0L
        }
        val categoryBoost = when (categoryId.lowercase()) {
            "breaking", "politics", "economy", "local", "world" -> 20_000L
            else -> 5_000L
        }
        val engagementBoost = viewsCount.coerceAtMost(500L) * 100L
        return recencyScore + breakingBoost + ownerBoost + mediaBoost + depthBoost + categoryBoost + engagementBoost
    }
}

fun List<NewsArticle>.sortedByEditorialStrength(nowMs: Long = System.currentTimeMillis()): List<NewsArticle> =
    sortedWith(
        compareByDescending<NewsArticle> { it.pinned }
            .thenByDescending { it.editorialRankScore(nowMs) }
            .thenByDescending { it.effectivePublishedMs() }
    )

@Keep
@IgnoreExtraProperties
data class BreakingNewsItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val newsId: String = "",
    val active: Boolean = true,
    val priority: Long = 1L,
    val authorUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ArticleComment(
    @DocumentId val id: String = "",
    val newsId: String = "",
    val newsTitle: String = "",
    val categoryId: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorPhotoUrl: String = "",
    val text: String = "",
    val parentCommentId: String = "",
    val likesCount: Long = 0L,
    val likedByUids: List<String> = emptyList(),
    val status: String = "approved",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class LiveTvChannel(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val networkTag: String = "",
    val badgeAr: String = "",
    val badgeEn: String = "",
    val descriptionAr: String = "",
    val descriptionEn: String = "",
    val languageCode: String = "ar",
    val streamUrl: String,
    val externalUrl: String = "",
    val externalWatchUrl: String = "",
    val youtubeChannelId: String = ""
) {
    fun displayName(language: AppLanguage): String = if (language == AppLanguage.EN) nameEn else nameAr
    fun displayBadge(language: AppLanguage): String =
        (if (language == AppLanguage.EN) badgeEn else badgeAr).ifBlank { networkTag }
    fun displayDescription(language: AppLanguage): String =
        (if (language == AppLanguage.EN) descriptionEn else descriptionAr).ifBlank { displayName(language) }
    fun resolvedExternalUrl(): String = externalWatchUrl.ifBlank { externalUrl }
}

data class NewsVideoItem(
    val id: String,
    val videoId: String,
    val title: String,
    val channelName: String,
    val channelId: String,
    val publishedEpochMs: Long,
    val thumbnailUrl: String,
    val watchUrl: String,
    val embedUrl: String,
    val languageCode: String,
    val description: String = ""
) {
    fun isPromoOrSpotlight(): Boolean {
        val hay = "$title $description".lowercase()
        val markers = listOf(
            "برومو", "إعلان", "اعلان", "تشويقي", "مباشر", "عاجل", "خاص", "ملخص", "نشرة",
            "promo", "trailer", "highlight", "breaking", "live", "special", "recap", "reel", "short"
        )
        return markers.any { hay.contains(it) }
    }

    fun resolvedDescription(isEnglish: Boolean = languageCode == "en"): String {
        val clean = description.trim()
        if (clean.isNotBlank() && clean != title.trim()) return clean
        return if (isEnglish) {
            "$title — Live video bulletin & Reels report from $channelName via NEGM NEWS."
        } else {
            "$title — تغطية فيديو وريلز مباشرة من $channelName عبر شبكة نجم نيوز الإخبارية."
        }
    }

    fun toArticleStub(): NewsArticle {
        val fullDesc = resolvedDescription()
        return NewsArticle(
            id = id,
            title = title,
            summary = fullDesc,
            content = "$fullDesc\n\nشاهد الفيديو الكامل عبر نجم نيوز: $watchUrl",
            categoryId = if (isPromoOrSpotlight()) "breaking" else "world",
            categoryName = if (languageCode == "en") "Video & Reels" else "فيديو وريلز",
            imageUrl = thumbnailUrl.ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" },
            originalImageUrl = thumbnailUrl.ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" },
            authorName = VERIFIED_JOURNALIST_NAME,
            sourceName = channelName,
            sourceUrl = watchUrl,
            breaking = isPromoOrSpotlight(),
            localPublishedEpochMs = publishedEpochMs,
            languageCode = languageCode
        )
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val customAvatarDataUrl: String = "",
    val bio: String = "",
    val verifiedRoleBadge: String = "",
    val favoriteCategories: List<String> = emptyList(),
    val notificationCategories: List<String> = emptyList(),
    val notificationBreakingOnly: Boolean = false,
    val notificationSoundEnabled: Boolean = true,
    val notificationVibrationEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UpgradeRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val displayName: String = "",
    val avatarDataUrl: String = "",
    val requestedRole: String = "reporter",
    val reason: String = "",
    val portfolioUrl: String = "",
    val status: String = "pending",
    val reviewNote: String = "",
    val reviewedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun roleLabel(isEnglish: Boolean): String = when (requestedRole.lowercase()) {
        "editor" -> if (isEnglish) "News Editor" else "محرر أخبار"
        "moderator" -> if (isEnglish) "Moderator" else "مشرف"
        else -> if (isEnglish) "Field Reporter" else "مراسل صحفي"
    }

    fun statusLabel(isEnglish: Boolean): String = when (status.lowercase()) {
        "approved" -> if (isEnglish) "Approved" else "تمت الموافقة"
        "rejected" -> if (isEnglish) "Rejected" else "مرفوض"
        else -> if (isEnglish) "Pending Owner Review" else "قيد مراجعة المالك"
    }
}

@Keep
@IgnoreExtraProperties
data class BookmarkItem(
    @DocumentId val id: String = "",
    val newsId: String = "",
    val userId: String = "",
    val title: String = "",
    val summary: String = "",
    val imageUrl: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val sourceName: String = "",
    val sourceUrl: String = "",
    val listName: String = "المفضلة",
    @ServerTimestamp val savedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val newsId: String = "",
    val categoryId: String = "",
    val imageUrl: String = "",
    val targetTopic: String = "breaking_news",
    val sentByUid: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "public",
    val commentsEnabled: Boolean = true,
    val breakingTickerEnabled: Boolean = true,
    val aboutSummary: String = "نجم نيوز (NEGM NEWS) منصة إخبارية عربية رقمية متكاملة تنقل الخبر الموثوق والتحليل العميق من مصادر عالمية ومحلية لحظة بلحظة.",
    val contactEmail: String = OWNER_EMAIL,
    val latestAppVersionCode: Int = 1,
    val latestAppVersionName: String = "1.0",
    val latestAppUpdateNotes: String = "",
    val latestAppDownloadUrl: String = "",
    val ownerLiveActive: Boolean = false,
    val ownerLiveTitle: String = "",
    val ownerLiveUrl: String = "",
    val commercialBannerVideoUrl: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SponsorRequest(
    @DocumentId val id: String = "",
    val companyName: String = "",
    val contactInfo: String = "",
    val packageType: String = "banner",
    val budget: String = "",
    val message: String = "",
    val status: String = "pending",
    val userId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun AppSettings.hasNewerUpdate(currentVersionCode: Int = 1): Boolean =
    latestAppVersionCode > currentVersionCode && latestAppDownloadUrl.isNotBlank()

@Keep
@IgnoreExtraProperties
data class AnalyticsSummary(
    @DocumentId val id: String = "summary",
    val totalViews: Long = 0L,
    val totalArticles: Long = 0L,
    val dailyReads: Long = 0L,
    val totalComments: Long = 0L,
    val categoryId: String = "",
    val bookmarksCount: Long = 0L,
    val sharesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val linkCopiesCount: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContactMessage(
    @DocumentId val id: String = "",
    val senderName: String = "",
    val senderEmail: String = "",
    val subject: String = "",
    val message: String = "",
    val userId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModeratorAccess(
    @DocumentId val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = "moderator",
    val active: Boolean = true,
    val addedByUid: String = "",
    val addedByEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AuthUserSession(
    val uid: String,
    val email: String,
    val displayName: String,
    val photoUrl: String,
    val isEmailVerified: Boolean,
    val isAdminVerified: Boolean,
    val isPrimaryOwner: Boolean = false,
    val staffRole: String = ""
)

fun AuthUserSession?.canPublishAsOwner(): Boolean =
    this != null &&
        isAdminVerified &&
        (isPrimaryOwner || (email.equals(OWNER_EMAIL, ignoreCase = true) && isEmailVerified))

data class CategoryAnalyticsPoint(
    val categoryId: String,
    val categoryName: String,
    val articleCount: Int,
    val readsCount: Long,
    val interactionsCount: Long,
    val bookmarksCount: Long,
    val sharesCount: Long,
    val commentsCount: Long,
    val linkCopiesCount: Long
)
