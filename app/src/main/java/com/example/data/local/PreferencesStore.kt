package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.FontScaleOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.negmDataStore by preferencesDataStore(name = "negm_news_prefs")

data class UserPreferences(
    val darkTheme: Boolean = true,
    val fontScale: FontScaleOption = FontScaleOption.MEDIUM,
    val favoriteCategories: Set<String> = emptySet(),
    val notificationsEnabled: Boolean = true,
    val subscribedTopics: Set<String> = setOf("breaking_news"),
    val languageLabel: String = "العربية (RTL)",
    val liveWireFeedsEnabled: Boolean = true
)

class PreferencesStore(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val FONT_SCALE = stringPreferencesKey("font_scale")
        val FAVORITE_CATEGORIES = stringSetPreferencesKey("favorite_categories")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val SUBSCRIBED_TOPICS = stringSetPreferencesKey("subscribed_topics")
        val LIVE_WIRE_ENABLED = booleanPreferencesKey("live_wire_enabled")
    }

    val preferences: Flow<UserPreferences> = context.negmDataStore.data.map { prefs ->
        UserPreferences(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            fontScale = FontScaleOption.fromName(prefs[Keys.FONT_SCALE]),
            favoriteCategories = prefs[Keys.FAVORITE_CATEGORIES] ?: emptySet(),
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            subscribedTopics = prefs[Keys.SUBSCRIBED_TOPICS] ?: setOf("breaking_news"),
            liveWireFeedsEnabled = prefs[Keys.LIVE_WIRE_ENABLED] ?: true
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setFontScale(option: FontScaleOption) {
        context.negmDataStore.edit { it[Keys.FONT_SCALE] = option.name }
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
}
