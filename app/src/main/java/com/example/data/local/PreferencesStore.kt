package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ArabicFontOption
import com.example.ui.theme.FontScaleOption
import com.example.ui.theme.LineSpacingOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.negmDataStore by preferencesDataStore(name = "negm_news_prefs")

enum class ImageQualityMode(val label: String, val subtitle: String, val maxTargetPx: Int) {
    HIGH("عالية HD", "أعلى دقة أصلية مع تحسين مصادر الوكالات", 0),
    BALANCED("متوازنة", "جودة واضحة مع استهلاك معتدل للبيانات", 960),
    DATA_SAVER("توفير البيانات", "تحميل أسرع وحجم أقل للصور", 560);

    companion object {
        fun fromName(name: String?): ImageQualityMode =
            entries.firstOrNull { it.name == name } ?: HIGH
    }
}

data class UserPreferences(
    val darkTheme: Boolean = true,
    val amoledBlack: Boolean = false,
    val fontScale: FontScaleOption = FontScaleOption.MEDIUM,
    val fontStyle: ArabicFontOption = ArabicFontOption.CAIRO,
    val lineSpacing: LineSpacingOption = LineSpacingOption.COMFORT,
    val imageQuality: ImageQualityMode = ImageQualityMode.HIGH,
    val showSummariesInFeed: Boolean = true,
    val autoSyncEnabled: Boolean = true,
    val favoriteCategories: Set<String> = emptySet(),
    val notificationsEnabled: Boolean = true,
    val notificationPermissionPrompted: Boolean = false,
    val lastNotifiedArticleId: String = "",
    val subscribedTopics: Set<String> = setOf("breaking_news"),
    val languageLabel: String = "العربية (RTL)",
    val liveWireFeedsEnabled: Boolean = true,
    val lastSyncEpochMs: Long = 0L
)

class PreferencesStore(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val AMOLED_BLACK = booleanPreferencesKey("amoled_black")
        val FONT_SCALE = stringPreferencesKey("font_scale")
        val FONT_STYLE = stringPreferencesKey("font_style")
        val LINE_SPACING = stringPreferencesKey("line_spacing")
        val IMAGE_QUALITY = stringPreferencesKey("image_quality")
        val SHOW_SUMMARIES = booleanPreferencesKey("show_summaries")
        val AUTO_SYNC_ENABLED = booleanPreferencesKey("auto_sync_enabled")
        val FAVORITE_CATEGORIES = stringSetPreferencesKey("favorite_categories")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val NOTIFICATION_PERMISSION_PROMPTED = booleanPreferencesKey("notification_permission_prompted")
        val LAST_NOTIFIED_ARTICLE_ID = stringPreferencesKey("last_notified_article_id")
        val SUBSCRIBED_TOPICS = stringSetPreferencesKey("subscribed_topics")
        val LIVE_WIRE_ENABLED = booleanPreferencesKey("live_wire_enabled")
        val LAST_SYNC_EPOCH_MS = longPreferencesKey("last_sync_epoch_ms")
    }

    val preferences: Flow<UserPreferences> = context.negmDataStore.data.map { prefs ->
        UserPreferences(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            amoledBlack = prefs[Keys.AMOLED_BLACK] ?: false,
            fontScale = FontScaleOption.fromName(prefs[Keys.FONT_SCALE]),
            fontStyle = ArabicFontOption.fromName(prefs[Keys.FONT_STYLE]),
            lineSpacing = LineSpacingOption.fromName(prefs[Keys.LINE_SPACING]),
            imageQuality = ImageQualityMode.fromName(prefs[Keys.IMAGE_QUALITY]),
            showSummariesInFeed = prefs[Keys.SHOW_SUMMARIES] ?: true,
            autoSyncEnabled = prefs[Keys.AUTO_SYNC_ENABLED] ?: true,
            favoriteCategories = prefs[Keys.FAVORITE_CATEGORIES] ?: emptySet(),
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            notificationPermissionPrompted = prefs[Keys.NOTIFICATION_PERMISSION_PROMPTED] ?: false,
            lastNotifiedArticleId = prefs[Keys.LAST_NOTIFIED_ARTICLE_ID] ?: "",
            subscribedTopics = prefs[Keys.SUBSCRIBED_TOPICS] ?: setOf("breaking_news"),
            liveWireFeedsEnabled = prefs[Keys.LIVE_WIRE_ENABLED] ?: true,
            lastSyncEpochMs = prefs[Keys.LAST_SYNC_EPOCH_MS] ?: 0L
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setAmoledBlack(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.AMOLED_BLACK] = enabled }
    }

    suspend fun setFontScale(option: FontScaleOption) {
        context.negmDataStore.edit { it[Keys.FONT_SCALE] = option.name }
    }

    suspend fun setFontStyle(option: ArabicFontOption) {
        context.negmDataStore.edit { it[Keys.FONT_STYLE] = option.name }
    }

    suspend fun setLineSpacing(option: LineSpacingOption) {
        context.negmDataStore.edit { it[Keys.LINE_SPACING] = option.name }
    }

    suspend fun setImageQuality(mode: ImageQualityMode) {
        context.negmDataStore.edit { it[Keys.IMAGE_QUALITY] = mode.name }
    }

    suspend fun setShowSummariesInFeed(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.SHOW_SUMMARIES] = enabled }
    }

    suspend fun setAutoSyncEnabled(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.AUTO_SYNC_ENABLED] = enabled }
    }

    suspend fun toggleFavoriteCategory(categoryId: String) {
        context.negmDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_CATEGORIES]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(categoryId)) current.remove(categoryId)
            prefs[Keys.FAVORITE_CATEGORIES] = current
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setNotificationPermissionPrompted(prompted: Boolean) {
        context.negmDataStore.edit { it[Keys.NOTIFICATION_PERMISSION_PROMPTED] = prompted }
    }

    suspend fun setLastNotifiedArticleId(articleId: String) {
        context.negmDataStore.edit { it[Keys.LAST_NOTIFIED_ARTICLE_ID] = articleId }
    }

    suspend fun toggleTopicSubscription(topic: String) {
        context.negmDataStore.edit { prefs ->
            val current = prefs[Keys.SUBSCRIBED_TOPICS]?.toMutableSet() ?: mutableSetOf("breaking_news")
            if (!current.add(topic)) current.remove(topic)
            prefs[Keys.SUBSCRIBED_TOPICS] = current
        }
    }

    suspend fun setLiveWireEnabled(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.LIVE_WIRE_ENABLED] = enabled }
    }

    suspend fun setLastSyncEpochMs(epochMs: Long) {
        context.negmDataStore.edit { it[Keys.LAST_SYNC_EPOCH_MS] = epochMs }
    }
}
