package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.NewsArticle
import com.example.ui.theme.ArabicFontOption
import com.example.ui.theme.FontScaleOption
import com.example.ui.theme.FontWeightOption
import com.example.ui.theme.LineSpacingOption
import com.example.ui.theme.NumeralStyleOption
import com.example.ui.theme.TextAlignOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.negmDataStore by preferencesDataStore(name = "negm_news_prefs")

enum class AppLanguage(val code: String, val label: String, val nativeName: String) {
    AR("ar", "العربية (RTL)", "العربية"),
    EN("en", "English (LTR)", "English");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) || it.name.equals(code, ignoreCase = true) } ?: AR
    }
}

enum class ImageQualityMode(val label: String, val labelEn: String, val subtitle: String, val subtitleEn: String, val maxTargetPx: Int) {
    HIGH("عالية HD", "High HD", "أعلى دقة أصلية مع تحسين مصادر الوكالات", "Highest original clarity with agency CDN boost", 0),
    BALANCED("متوازنة", "Balanced", "جودة واضحة مع استهلاك معتدل للبيانات", "Crisp quality with moderate data usage", 960),
    DATA_SAVER("توفير البيانات", "Data Saver", "تحميل أسرع وحجم أقل للصور", "Faster loads and lower data consumption", 560);

    companion object {
        fun fromName(name: String?): ImageQualityMode =
            entries.firstOrNull { it.name == name } ?: HIGH
    }
}

fun ImageQualityMode.localizedLabel(language: AppLanguage): String =
    if (language == AppLanguage.EN) labelEn else label

fun ImageQualityMode.localizedSubtitle(language: AppLanguage): String =
    if (language == AppLanguage.EN) subtitleEn else subtitle

data class UserPreferences(
    val darkTheme: Boolean = false,
    val amoledBlack: Boolean = false,
    val fontScale: FontScaleOption = FontScaleOption.MEDIUM,
    val fontStyle: ArabicFontOption = ArabicFontOption.IBM_PLEX_ARABIC,
    val lineSpacing: LineSpacingOption = LineSpacingOption.COMFORT,
    val imageQuality: ImageQualityMode = ImageQualityMode.HIGH,
    val showSummariesInFeed: Boolean = true,
    val autoSyncEnabled: Boolean = true,
    val favoriteCategories: Set<String> = emptySet(),
    val notificationsEnabled: Boolean = true,
    val notificationCategories: Set<String> = emptySet(),
    val notificationBreakingOnly: Boolean = false,
    val notificationSoundEnabled: Boolean = true,
    val notificationVibrationEnabled: Boolean = true,
    val notificationPermissionPrompted: Boolean = false,
    val lastNotifiedArticleId: String = "",
    val recentNotifiedIdsCsv: String = "",
    val subscribedTopics: Set<String> = setOf("breaking_news"),
    val appLanguage: AppLanguage = AppLanguage.AR,
    val languageLabel: String = appLanguage.label,
    val liveWireFeedsEnabled: Boolean = true,
    val lastSyncEpochMs: Long = 0L,
    val lastNotifiedUpdateVersionCode: Int = 0,
    val dismissedUpdateVersionCode: Int = 0,
    val printingEnabled: Boolean = true,
    val compactFeedMode: Boolean = false,
    val showReadingTime: Boolean = true,
    val keepScreenOnReading: Boolean = false,
    val autoPlayCommercialBanner: Boolean = true,
    val confirmExternalLinks: Boolean = false,
    val defaultSpeechRate: Float = 1.0f,
    val widgetShowClock: Boolean = true,
    val quietHoursEnabled: Boolean = false,
    val quietHoursStartHour: Int = 23,
    val quietHoursEndHour: Int = 7,
    val breakingDigestEnabled: Boolean = true,
    val neonEffectsEnabled: Boolean = false,
    val autoRefreshOnOpen: Boolean = true,
    val fcmToken: String = "",
    val neonAccentTheme: String = "crimson",
    val neonGlowLevel: Int = 0,
    val hapticFeedbackEnabled: Boolean = true,
    val fbAutoPublishEnabled: Boolean = false,
    val fbAutoPublishPageId: String = "",
    val fbAutoPublishPageName: String = "",
    val fbAutoPublishPageToken: String = "",
    val fbAutoPublishEditionNumber: Int = 1,
    val fbAutoPublishPublishedIdsCsv: String = "",
    val fbAutoPublishPublishedTitlesCsv: String = "",
    val fbAutoPublishLastRunMs: Long = 0L,
    val fbAutoPublishLastStatus: String = "",
    val fbAutoPublishIntervalMinutes: Int = 2,
    val fbTargetGroupsCsv: String = "",
    val breakingTickerSpeed: String = "normal",
    val autoDedupEnabled: Boolean = true,
    val autoDedupMode: String = "balanced",
    val cloudAlertIntervalMinutes: Int = 2,
    val autoCloudBroadcast2MinEnabled: Boolean = false,
    val autoCloudBroadcastIdsCsv: String = "",
    val autoCloudBroadcastLastRunMs: Long = 0L,
    val lastSeenCloudNotificationId: String = "",
    val userNegmApiKey: String = "",
    val negmApiOnboardingSeen: Boolean = false,
    val themeMode: String = "LIGHT",
    val hiddenCategories: Set<String> = emptySet(),
    val categoryOrderCsv: String = "",
    val dataSaverEnabled: Boolean = false,
    val followedTopics: Set<String> = emptySet(),
    val followedJournalists: Set<String> = emptySet(),
    // Batch 1: Typography & Numerals
    val headlineFontStyle: ArabicFontOption = ArabicFontOption.ALEXANDRIA,
    val englishHeadlineFont: ArabicFontOption = ArabicFontOption.PLAYFAIR_DISPLAY,
    val englishBodyFont: ArabicFontOption = ArabicFontOption.INTER,
    val headlineFontScale: FontScaleOption = FontScaleOption.MEDIUM,
    val fontWeightOption: FontWeightOption = FontWeightOption.NORMAL,
    val textAlignOption: TextAlignOption = TextAlignOption.START,
    val numeralStyle: NumeralStyleOption = NumeralStyleOption.WESTERN,
    // Batch 2: Layouts, Blocks & Reading Surfaces
    val homeLayoutMode: String = "BROADSHEET",
    val homeBlocksOrderCsv: String = "hero,top_news,today_file,editors_picks,photo_day,videos,opinions,infographics,on_this_day,latest,most_read,desks",
    val hiddenHomeBlocksCsv: String = "",
    val reduceMotionEnabled: Boolean = false,
    val warmPaperMode: Boolean = false,
    val highContrastMode: Boolean = false,
    val customCategoryAccentKey: String = "crimson",
    // Batch 4: Personalization & Digests
    val followedCountries: Set<String> = emptySet(),
    val mutedKeywords: Set<String> = emptySet(),
    val autoDownloadWifiOnly: Boolean = false,
    val onboardingInterestsDone: Boolean = true,
    val morningDigestEnabled: Boolean = true,
    val eveningDigestEnabled: Boolean = true,
    val weeklyDigestEnabled: Boolean = true,
    // Batch 5: Services, Notifications & Security
    val followOnlyNotifications: Boolean = false,
    val dailyMaxNotifications: Int = 12,
    val wifiOnlyVideoAutoplay: Boolean = true,
    val weatherCity: String = "Cairo",
    val tempUnit: String = "C",
    val biometricLockEnabled: Boolean = false,
    val lastReadNotificationsMs: Long = 0L
) {
    fun hasFbAutoPublished(articleId: String, titleFingerprint: String = ""): Boolean {
        if (articleId.isNotBlank() && fbAutoPublishPublishedIdsCsv.isNotBlank()) {
            if (fbAutoPublishPublishedIdsCsv.split("|").any { it == articleId }) return true
        }
        if (titleFingerprint.isNotBlank() && fbAutoPublishPublishedTitlesCsv.isNotBlank()) {
            if (fbAutoPublishPublishedTitlesCsv.split("|").any { it == titleFingerprint }) return true
        }
        return false
    }
    fun isInQuietHours(hourOfDay: Int): Boolean {
        if (!quietHoursEnabled) return false
        val h = hourOfDay.coerceIn(0, 23)
        val start = quietHoursStartHour.coerceIn(0, 23)
        val end = quietHoursEndHour.coerceIn(0, 23)
        if (start == end) return false
        return if (start < end) h in start until end else (h >= start || h < end)
    }

    fun hasAlreadyNotified(articleId: String): Boolean {
        if (articleId.isBlank()) return false
        if (articleId == lastNotifiedArticleId) return true
        return recentNotifiedIdsCsv.split("|").any { it == articleId }
    }

    fun matchesNotificationFilter(article: NewsArticle): Boolean {
        if (notificationBreakingOnly && !article.breaking && !article.pinned) return false
        if (notificationCategories.isEmpty()) return true
        return article.categoryId in notificationCategories ||
            (article.breaking && "breaking" in notificationCategories)
    }

    fun matchesPushPayloadFilter(categoryId: String, isBreaking: Boolean): Boolean {
        if (notificationBreakingOnly && !isBreaking) return false
        if (notificationCategories.isEmpty()) return true
        if (isBreaking && "breaking" in notificationCategories) return true
        if (categoryId.isBlank()) return true
        return categoryId in notificationCategories
    }
}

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
        val NOTIFICATION_CATEGORIES = stringSetPreferencesKey("notification_categories")
        val NOTIFICATION_BREAKING_ONLY = booleanPreferencesKey("notification_breaking_only")
        val NOTIFICATION_SOUND_ENABLED = booleanPreferencesKey("notification_sound_enabled")
        val NOTIFICATION_VIBRATION_ENABLED = booleanPreferencesKey("notification_vibration_enabled")
        val NOTIFICATION_PERMISSION_PROMPTED = booleanPreferencesKey("notification_permission_prompted")
        val LAST_NOTIFIED_ARTICLE_ID = stringPreferencesKey("last_notified_article_id")
        val RECENT_NOTIFIED_IDS_CSV = stringPreferencesKey("recent_notified_ids_csv")
        val SUBSCRIBED_TOPICS = stringSetPreferencesKey("subscribed_topics")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val LIVE_WIRE_ENABLED = booleanPreferencesKey("live_wire_enabled")
        val LAST_SYNC_EPOCH_MS = longPreferencesKey("last_sync_epoch_ms")
        val LAST_NOTIFIED_UPDATE_VERSION = intPreferencesKey("last_notified_update_version")
        val DISMISSED_UPDATE_VERSION = intPreferencesKey("dismissed_update_version")
        val PRINTING_ENABLED = booleanPreferencesKey("printing_enabled")
        val COMPACT_FEED_MODE = booleanPreferencesKey("compact_feed_mode")
        val SHOW_READING_TIME = booleanPreferencesKey("show_reading_time")
        val KEEP_SCREEN_ON_READING = booleanPreferencesKey("keep_screen_on_reading")
        val AUTO_PLAY_COMMERCIAL_BANNER = booleanPreferencesKey("auto_play_commercial_banner")
        val CONFIRM_EXTERNAL_LINKS = booleanPreferencesKey("confirm_external_links")
        val DEFAULT_SPEECH_RATE = floatPreferencesKey("default_speech_rate")
        val WIDGET_SHOW_CLOCK = booleanPreferencesKey("widget_show_clock")
        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_HOURS_START_HOUR = intPreferencesKey("quiet_hours_start_hour")
        val QUIET_HOURS_END_HOUR = intPreferencesKey("quiet_hours_end_hour")
        val BREAKING_DIGEST_ENABLED = booleanPreferencesKey("breaking_digest_enabled")
        val NEON_EFFECTS_ENABLED = booleanPreferencesKey("neon_effects_enabled")
        val AUTO_REFRESH_ON_OPEN = booleanPreferencesKey("auto_refresh_on_open")
        val FCM_TOKEN = stringPreferencesKey("fcm_token")
        val NEON_ACCENT_THEME = stringPreferencesKey("neon_accent_theme")
        val NEON_GLOW_LEVEL = intPreferencesKey("neon_glow_level")
        val HAPTIC_FEEDBACK_ENABLED = booleanPreferencesKey("haptic_feedback_enabled")
        val FB_AUTO_PUBLISH_ENABLED = booleanPreferencesKey("fb_auto_publish_enabled")
        val FB_AUTO_PUBLISH_PAGE_ID = stringPreferencesKey("fb_auto_publish_page_id")
        val FB_AUTO_PUBLISH_PAGE_NAME = stringPreferencesKey("fb_auto_publish_page_name")
        val FB_AUTO_PUBLISH_PAGE_TOKEN = stringPreferencesKey("fb_auto_publish_page_token")
        val FB_AUTO_PUBLISH_EDITION_NUM = intPreferencesKey("fb_auto_publish_edition_num")
        val FB_AUTO_PUBLISH_PUBLISHED_IDS = stringPreferencesKey("fb_auto_publish_published_ids")
        val FB_AUTO_PUBLISH_PUBLISHED_TITLES = stringPreferencesKey("fb_auto_publish_published_titles")
        val FB_AUTO_PUBLISH_LAST_RUN_MS = longPreferencesKey("fb_auto_publish_last_run_ms")
        val FB_AUTO_PUBLISH_LAST_STATUS = stringPreferencesKey("fb_auto_publish_last_status")
        val FB_AUTO_PUBLISH_INTERVAL_MIN = intPreferencesKey("fb_auto_publish_interval_min")
        val FB_TARGET_GROUPS_CSV = stringPreferencesKey("fb_target_groups_csv")
        val BREAKING_TICKER_SPEED = stringPreferencesKey("breaking_ticker_speed")
        val AUTO_DEDUP_ENABLED = booleanPreferencesKey("auto_dedup_enabled")
        val AUTO_DEDUP_MODE = stringPreferencesKey("auto_dedup_mode")
        val CLOUD_ALERT_INTERVAL_MIN = intPreferencesKey("cloud_alert_interval_min")
        val AUTO_CLOUD_BROADCAST_2MIN = booleanPreferencesKey("auto_cloud_broadcast_2min")
        val AUTO_CLOUD_BROADCAST_IDS_CSV = stringPreferencesKey("auto_cloud_broadcast_ids_csv")
        val AUTO_CLOUD_BROADCAST_LAST_RUN_MS = longPreferencesKey("auto_cloud_broadcast_last_run_ms")
        val LAST_SEEN_CLOUD_NOTIF_ID = stringPreferencesKey("last_seen_cloud_notif_id")
        val USER_NEGM_API_KEY = stringPreferencesKey("user_negm_api_key")
        val NEGM_API_ONBOARDING_SEEN = booleanPreferencesKey("negm_api_onboarding_seen")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HIDDEN_CATEGORIES = stringSetPreferencesKey("hidden_categories")
        val CATEGORY_ORDER_CSV = stringPreferencesKey("category_order_csv")
        val DATA_SAVER_ENABLED = booleanPreferencesKey("data_saver_enabled")
        val FOLLOWED_TOPICS = stringSetPreferencesKey("followed_topics")
        val FOLLOWED_JOURNALISTS = stringSetPreferencesKey("followed_journalists")
        val HEADLINE_FONT_STYLE = stringPreferencesKey("headline_font_style")
        val EN_HEADLINE_FONT = stringPreferencesKey("en_headline_font")
        val EN_BODY_FONT = stringPreferencesKey("en_body_font")
        val HEADLINE_FONT_SCALE = stringPreferencesKey("headline_font_scale")
        val FONT_WEIGHT_OPT = stringPreferencesKey("font_weight_opt")
        val TEXT_ALIGN_OPT = stringPreferencesKey("text_align_opt")
        val NUMERAL_STYLE = stringPreferencesKey("numeral_style")
        val HOME_LAYOUT_MODE = stringPreferencesKey("home_layout_mode")
        val HOME_BLOCKS_ORDER = stringPreferencesKey("home_blocks_order")
        val HIDDEN_HOME_BLOCKS = stringPreferencesKey("hidden_home_blocks")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val WARM_PAPER_MODE = booleanPreferencesKey("warm_paper_mode")
        val HIGH_CONTRAST_MODE = booleanPreferencesKey("high_contrast_mode")
        val CUSTOM_CAT_ACCENT = stringPreferencesKey("custom_cat_accent")
        val FOLLOWED_COUNTRIES = stringSetPreferencesKey("followed_countries")
        val MUTED_KEYWORDS = stringSetPreferencesKey("muted_keywords")
        val AUTO_DL_WIFI = booleanPreferencesKey("auto_dl_wifi")
        val ONBOARDING_INTERESTS_DONE = booleanPreferencesKey("onboarding_interests_done")
        val MORNING_DIGEST = booleanPreferencesKey("morning_digest")
        val EVENING_DIGEST = booleanPreferencesKey("evening_digest")
        val WEEKLY_DIGEST = booleanPreferencesKey("weekly_digest")
        val FOLLOW_ONLY_NOTIF = booleanPreferencesKey("follow_only_notif")
        val DAILY_MAX_NOTIF = intPreferencesKey("daily_max_notif")
        val WIFI_VIDEO_AUTOPLAY = booleanPreferencesKey("wifi_video_autoplay")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val TEMP_UNIT = stringPreferencesKey("temp_unit")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        val LAST_READ_NOTIFICATIONS_MS = longPreferencesKey("last_read_notifications_ms")
    }

    val preferences: Flow<UserPreferences> = context.negmDataStore.data.map { prefs ->
        val lang = AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE])
        UserPreferences(
            darkTheme = prefs[Keys.DARK_THEME] ?: false,
            amoledBlack = prefs[Keys.AMOLED_BLACK] ?: false,
            fontScale = FontScaleOption.fromName(prefs[Keys.FONT_SCALE]),
            fontStyle = ArabicFontOption.fromName(prefs[Keys.FONT_STYLE]),
            lineSpacing = LineSpacingOption.fromName(prefs[Keys.LINE_SPACING]),
            imageQuality = ImageQualityMode.fromName(prefs[Keys.IMAGE_QUALITY]),
            showSummariesInFeed = prefs[Keys.SHOW_SUMMARIES] ?: true,
            autoSyncEnabled = prefs[Keys.AUTO_SYNC_ENABLED] ?: true,
            favoriteCategories = prefs[Keys.FAVORITE_CATEGORIES] ?: emptySet(),
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            notificationCategories = prefs[Keys.NOTIFICATION_CATEGORIES] ?: emptySet(),
            notificationBreakingOnly = prefs[Keys.NOTIFICATION_BREAKING_ONLY] ?: false,
            notificationSoundEnabled = prefs[Keys.NOTIFICATION_SOUND_ENABLED] ?: true,
            notificationVibrationEnabled = prefs[Keys.NOTIFICATION_VIBRATION_ENABLED] ?: true,
            notificationPermissionPrompted = prefs[Keys.NOTIFICATION_PERMISSION_PROMPTED] ?: false,
            lastNotifiedArticleId = prefs[Keys.LAST_NOTIFIED_ARTICLE_ID] ?: "",
            recentNotifiedIdsCsv = prefs[Keys.RECENT_NOTIFIED_IDS_CSV] ?: "",
            subscribedTopics = prefs[Keys.SUBSCRIBED_TOPICS] ?: setOf("breaking_news"),
            appLanguage = lang,
            languageLabel = lang.label,
            liveWireFeedsEnabled = prefs[Keys.LIVE_WIRE_ENABLED] ?: true,
            lastSyncEpochMs = prefs[Keys.LAST_SYNC_EPOCH_MS] ?: 0L,
            lastNotifiedUpdateVersionCode = prefs[Keys.LAST_NOTIFIED_UPDATE_VERSION] ?: 0,
            dismissedUpdateVersionCode = prefs[Keys.DISMISSED_UPDATE_VERSION] ?: 0,
            printingEnabled = prefs[Keys.PRINTING_ENABLED] ?: true,
            compactFeedMode = prefs[Keys.COMPACT_FEED_MODE] ?: false,
            showReadingTime = prefs[Keys.SHOW_READING_TIME] ?: true,
            keepScreenOnReading = prefs[Keys.KEEP_SCREEN_ON_READING] ?: false,
            autoPlayCommercialBanner = prefs[Keys.AUTO_PLAY_COMMERCIAL_BANNER] ?: true,
            confirmExternalLinks = prefs[Keys.CONFIRM_EXTERNAL_LINKS] ?: false,
            defaultSpeechRate = (prefs[Keys.DEFAULT_SPEECH_RATE] ?: 1.0f).coerceIn(0.75f, 2.0f),
            widgetShowClock = prefs[Keys.WIDGET_SHOW_CLOCK] ?: true,
            quietHoursEnabled = prefs[Keys.QUIET_HOURS_ENABLED] ?: false,
            quietHoursStartHour = (prefs[Keys.QUIET_HOURS_START_HOUR] ?: 23).coerceIn(0, 23),
            quietHoursEndHour = (prefs[Keys.QUIET_HOURS_END_HOUR] ?: 7).coerceIn(0, 23),
            breakingDigestEnabled = prefs[Keys.BREAKING_DIGEST_ENABLED] ?: true,
            neonEffectsEnabled = prefs[Keys.NEON_EFFECTS_ENABLED] ?: false,
            autoRefreshOnOpen = prefs[Keys.AUTO_REFRESH_ON_OPEN] ?: true,
            fcmToken = prefs[Keys.FCM_TOKEN] ?: "",
            neonAccentTheme = prefs[Keys.NEON_ACCENT_THEME] ?: "crimson",
            neonGlowLevel = (prefs[Keys.NEON_GLOW_LEVEL] ?: 0).coerceIn(0, 2),
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK_ENABLED] ?: true,
            fbAutoPublishEnabled = prefs[Keys.FB_AUTO_PUBLISH_ENABLED] ?: false,
            fbAutoPublishPageId = prefs[Keys.FB_AUTO_PUBLISH_PAGE_ID] ?: "",
            fbAutoPublishPageName = prefs[Keys.FB_AUTO_PUBLISH_PAGE_NAME] ?: "",
            fbAutoPublishPageToken = prefs[Keys.FB_AUTO_PUBLISH_PAGE_TOKEN] ?: "",
            fbAutoPublishEditionNumber = (prefs[Keys.FB_AUTO_PUBLISH_EDITION_NUM] ?: 1).coerceAtLeast(1),
            fbAutoPublishPublishedIdsCsv = prefs[Keys.FB_AUTO_PUBLISH_PUBLISHED_IDS] ?: "",
            fbAutoPublishPublishedTitlesCsv = prefs[Keys.FB_AUTO_PUBLISH_PUBLISHED_TITLES] ?: "",
            fbAutoPublishLastRunMs = prefs[Keys.FB_AUTO_PUBLISH_LAST_RUN_MS] ?: 0L,
            fbAutoPublishLastStatus = prefs[Keys.FB_AUTO_PUBLISH_LAST_STATUS] ?: "",
            fbAutoPublishIntervalMinutes = (prefs[Keys.FB_AUTO_PUBLISH_INTERVAL_MIN] ?: 2).coerceIn(2, 180),
            fbTargetGroupsCsv = prefs[Keys.FB_TARGET_GROUPS_CSV] ?: "",
            breakingTickerSpeed = prefs[Keys.BREAKING_TICKER_SPEED]?.takeIf { it in setOf("slow", "normal", "fast") } ?: "normal",
            autoDedupEnabled = prefs[Keys.AUTO_DEDUP_ENABLED] ?: true,
            autoDedupMode = prefs[Keys.AUTO_DEDUP_MODE]?.takeIf { it in setOf("strict", "balanced", "smart") } ?: "balanced",
            cloudAlertIntervalMinutes = (prefs[Keys.CLOUD_ALERT_INTERVAL_MIN] ?: 2).coerceIn(2, 60),
            autoCloudBroadcast2MinEnabled = prefs[Keys.AUTO_CLOUD_BROADCAST_2MIN] ?: false,
            autoCloudBroadcastIdsCsv = prefs[Keys.AUTO_CLOUD_BROADCAST_IDS_CSV] ?: "",
            autoCloudBroadcastLastRunMs = prefs[Keys.AUTO_CLOUD_BROADCAST_LAST_RUN_MS] ?: 0L,
            lastSeenCloudNotificationId = prefs[Keys.LAST_SEEN_CLOUD_NOTIF_ID] ?: "",
            userNegmApiKey = prefs[Keys.USER_NEGM_API_KEY] ?: "",
            negmApiOnboardingSeen = prefs[Keys.NEGM_API_ONBOARDING_SEEN] ?: false,
            themeMode = prefs[Keys.THEME_MODE]?.takeIf { it in setOf("DARK", "LIGHT", "SYSTEM") }
                ?: if (prefs[Keys.DARK_THEME] == true) "DARK" else "LIGHT",
            hiddenCategories = prefs[Keys.HIDDEN_CATEGORIES] ?: emptySet(),
            categoryOrderCsv = prefs[Keys.CATEGORY_ORDER_CSV] ?: "",
            dataSaverEnabled = prefs[Keys.DATA_SAVER_ENABLED] ?: false,
            followedTopics = prefs[Keys.FOLLOWED_TOPICS] ?: emptySet(),
            followedJournalists = prefs[Keys.FOLLOWED_JOURNALISTS] ?: emptySet(),
            headlineFontStyle = ArabicFontOption.fromHeadlineName(prefs[Keys.HEADLINE_FONT_STYLE]),
            englishHeadlineFont = ArabicFontOption.entries.firstOrNull { it.name == prefs[Keys.EN_HEADLINE_FONT] } ?: ArabicFontOption.PLAYFAIR_DISPLAY,
            englishBodyFont = ArabicFontOption.entries.firstOrNull { it.name == prefs[Keys.EN_BODY_FONT] } ?: ArabicFontOption.INTER,
            headlineFontScale = FontScaleOption.fromName(prefs[Keys.HEADLINE_FONT_SCALE]),
            fontWeightOption = FontWeightOption.fromName(prefs[Keys.FONT_WEIGHT_OPT]),
            textAlignOption = TextAlignOption.fromName(prefs[Keys.TEXT_ALIGN_OPT]),
            numeralStyle = NumeralStyleOption.fromName(prefs[Keys.NUMERAL_STYLE]),
            homeLayoutMode = prefs[Keys.HOME_LAYOUT_MODE]?.takeIf { it in setOf("BROADSHEET", "MAGAZINE", "COMPACT") } ?: "BROADSHEET",
            homeBlocksOrderCsv = prefs[Keys.HOME_BLOCKS_ORDER]
                ?: "hero,top_news,today_file,editors_picks,photo_day,videos,opinions,infographics,on_this_day,latest,most_read,desks",
            hiddenHomeBlocksCsv = prefs[Keys.HIDDEN_HOME_BLOCKS] ?: "",
            reduceMotionEnabled = prefs[Keys.REDUCE_MOTION] ?: false,
            warmPaperMode = prefs[Keys.WARM_PAPER_MODE] ?: false,
            highContrastMode = prefs[Keys.HIGH_CONTRAST_MODE] ?: false,
            customCategoryAccentKey = prefs[Keys.CUSTOM_CAT_ACCENT] ?: "crimson",
            followedCountries = prefs[Keys.FOLLOWED_COUNTRIES] ?: emptySet(),
            mutedKeywords = prefs[Keys.MUTED_KEYWORDS] ?: emptySet(),
            autoDownloadWifiOnly = prefs[Keys.AUTO_DL_WIFI] ?: false,
            onboardingInterestsDone = prefs[Keys.ONBOARDING_INTERESTS_DONE] ?: true,
            morningDigestEnabled = prefs[Keys.MORNING_DIGEST] ?: true,
            eveningDigestEnabled = prefs[Keys.EVENING_DIGEST] ?: true,
            weeklyDigestEnabled = prefs[Keys.WEEKLY_DIGEST] ?: true,
            followOnlyNotifications = prefs[Keys.FOLLOW_ONLY_NOTIF] ?: false,
            dailyMaxNotifications = (prefs[Keys.DAILY_MAX_NOTIF] ?: 12).coerceIn(1, 100),
            wifiOnlyVideoAutoplay = prefs[Keys.WIFI_VIDEO_AUTOPLAY] ?: true,
            weatherCity = prefs[Keys.WEATHER_CITY] ?: "Cairo",
            tempUnit = if (prefs[Keys.TEMP_UNIT] == "F") "F" else "C",
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
            lastReadNotificationsMs = prefs[Keys.LAST_READ_NOTIFICATIONS_MS] ?: 0L
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.negmDataStore.edit {
            it[Keys.DARK_THEME] = enabled
            it[Keys.THEME_MODE] = if (enabled) "DARK" else "LIGHT"
        }
    }

    suspend fun setThemeMode(mode: String) {
        val safe = mode.uppercase().takeIf { it in setOf("DARK", "LIGHT", "SYSTEM") } ?: "DARK"
        context.negmDataStore.edit {
            it[Keys.THEME_MODE] = safe
            if (safe == "DARK") it[Keys.DARK_THEME] = true
            else if (safe == "LIGHT") it[Keys.DARK_THEME] = false
        }
    }

    suspend fun toggleHiddenCategory(categoryId: String) {
        context.negmDataStore.edit { prefs ->
            val current = (prefs[Keys.HIDDEN_CATEGORIES] ?: emptySet()).toMutableSet()
            if (!current.add(categoryId)) current.remove(categoryId)
            prefs[Keys.HIDDEN_CATEGORIES] = current
        }
    }

    suspend fun setCategoryOrder(orderedIds: List<String>) {
        val cleaned = orderedIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        context.negmDataStore.edit { prefs ->
            prefs[Keys.CATEGORY_ORDER_CSV] = cleaned.joinToString(",")
        }
    }

    suspend fun setDataSaverEnabled(enabled: Boolean) {
        context.negmDataStore.edit { prefs ->
            prefs[Keys.DATA_SAVER_ENABLED] = enabled
            if (enabled) {
                prefs[Keys.IMAGE_QUALITY] = ImageQualityMode.DATA_SAVER.name
                prefs[Keys.AUTO_PLAY_COMMERCIAL_BANNER] = false
            }
        }
    }

    suspend fun toggleFollowedTopic(topic: String) {
        val clean = topic.trim()
        if (clean.isBlank()) return
        context.negmDataStore.edit { prefs ->
            val current = (prefs[Keys.FOLLOWED_TOPICS] ?: emptySet()).toMutableSet()
            if (!current.add(clean)) current.remove(clean)
            prefs[Keys.FOLLOWED_TOPICS] = current
        }
    }

    suspend fun toggleFollowedJournalist(name: String) {
        val clean = name.trim()
        if (clean.isBlank()) return
        context.negmDataStore.edit { prefs ->
            val current = (prefs[Keys.FOLLOWED_JOURNALISTS] ?: emptySet()).toMutableSet()
            if (!current.add(clean)) current.remove(clean)
            prefs[Keys.FOLLOWED_JOURNALISTS] = current
        }
    }

    suspend fun setHeadlineFontStyle(option: ArabicFontOption) {
        context.negmDataStore.edit { it[Keys.HEADLINE_FONT_STYLE] = option.name }
    }

    suspend fun setEnglishFonts(headline: ArabicFontOption, body: ArabicFontOption) {
        context.negmDataStore.edit {
            it[Keys.EN_HEADLINE_FONT] = headline.name
            it[Keys.EN_BODY_FONT] = body.name
        }
    }

    suspend fun setHeadlineFontScale(option: FontScaleOption) {
        context.negmDataStore.edit { it[Keys.HEADLINE_FONT_SCALE] = option.name }
    }

    suspend fun setFontWeightOption(option: FontWeightOption) {
        context.negmDataStore.edit { it[Keys.FONT_WEIGHT_OPT] = option.name }
    }

    suspend fun setTextAlignOption(option: TextAlignOption) {
        context.negmDataStore.edit { it[Keys.TEXT_ALIGN_OPT] = option.name }
    }

    suspend fun setNumeralStyle(option: NumeralStyleOption) {
        context.negmDataStore.edit { it[Keys.NUMERAL_STYLE] = option.name }
    }

    suspend fun resetFontsToDefaults() {
        context.negmDataStore.edit {
            it[Keys.HEADLINE_FONT_STYLE] = ArabicFontOption.ALEXANDRIA.name
            it[Keys.FONT_STYLE] = ArabicFontOption.IBM_PLEX_ARABIC.name
            it[Keys.EN_HEADLINE_FONT] = ArabicFontOption.PLAYFAIR_DISPLAY.name
            it[Keys.EN_BODY_FONT] = ArabicFontOption.INTER.name
            it[Keys.FONT_SCALE] = FontScaleOption.MEDIUM.name
            it[Keys.HEADLINE_FONT_SCALE] = FontScaleOption.MEDIUM.name
            it[Keys.FONT_WEIGHT_OPT] = FontWeightOption.NORMAL.name
            it[Keys.TEXT_ALIGN_OPT] = TextAlignOption.START.name
            it[Keys.LINE_SPACING] = LineSpacingOption.COMFORT.name
        }
    }

    suspend fun setHomeLayoutMode(mode: String) {
        val safe = mode.uppercase().takeIf { it in setOf("BROADSHEET", "MAGAZINE", "COMPACT") } ?: "BROADSHEET"
        context.negmDataStore.edit { it[Keys.HOME_LAYOUT_MODE] = safe }
    }

    suspend fun setHomeBlocksOrder(order: List<String>) {
        context.negmDataStore.edit { it[Keys.HOME_BLOCKS_ORDER] = order.distinct().joinToString(",") }
    }

    suspend fun toggleHiddenHomeBlock(blockId: String) {
        context.negmDataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_HOME_BLOCKS].orEmpty().split(",").filter { it.isNotBlank() }.toMutableSet()
            if (!current.add(blockId)) current.remove(blockId)
            prefs[Keys.HIDDEN_HOME_BLOCKS] = current.joinToString(",")
        }
    }

    suspend fun setReduceMotionEnabled(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.REDUCE_MOTION] = enabled }
    }

    suspend fun setWarmPaperMode(enabled: Boolean) {
        context.negmDataStore.edit {
            it[Keys.WARM_PAPER_MODE] = enabled
            if (enabled) it[Keys.HIGH_CONTRAST_MODE] = false
        }
    }

    suspend fun setHighContrastMode(enabled: Boolean) {
        context.negmDataStore.edit {
            it[Keys.HIGH_CONTRAST_MODE] = enabled
            if (enabled) it[Keys.WARM_PAPER_MODE] = false
        }
    }

    suspend fun setCustomCategoryAccentKey(key: String) {
        context.negmDataStore.edit { it[Keys.CUSTOM_CAT_ACCENT] = key }
    }

    suspend fun toggleFollowedCountry(country: String) {
        val clean = country.trim()
        if (clean.isBlank()) return
        context.negmDataStore.edit { prefs ->
            val next = (prefs[Keys.FOLLOWED_COUNTRIES] ?: emptySet()).toMutableSet()
            if (!next.add(clean)) next.remove(clean)
            prefs[Keys.FOLLOWED_COUNTRIES] = next
        }
    }

    suspend fun addMutedKeyword(word: String) {
        val clean = word.trim()
        if (clean.isBlank()) return
        context.negmDataStore.edit { prefs ->
            val next = (prefs[Keys.MUTED_KEYWORDS] ?: emptySet()).toMutableSet()
            next.add(clean)
            prefs[Keys.MUTED_KEYWORDS] = next
        }
    }

    suspend fun removeMutedKeyword(word: String) {
        context.negmDataStore.edit { prefs ->
            val next = (prefs[Keys.MUTED_KEYWORDS] ?: emptySet()).toMutableSet()
            next.remove(word)
            prefs[Keys.MUTED_KEYWORDS] = next
        }
    }

    suspend fun setAutoDownloadWifiOnly(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.AUTO_DL_WIFI] = enabled }
    }

    suspend fun setOnboardingInterestsDone(done: Boolean) {
        context.negmDataStore.edit { it[Keys.ONBOARDING_INTERESTS_DONE] = done }
    }

    suspend fun setDigestPrefs(morning: Boolean, evening: Boolean, weekly: Boolean) {
        context.negmDataStore.edit {
            it[Keys.MORNING_DIGEST] = morning
            it[Keys.EVENING_DIGEST] = evening
            it[Keys.WEEKLY_DIGEST] = weekly
        }
    }

    suspend fun setFollowOnlyNotifications(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.FOLLOW_ONLY_NOTIF] = enabled }
    }

    suspend fun setDailyMaxNotifications(max: Int) {
        context.negmDataStore.edit { it[Keys.DAILY_MAX_NOTIF] = max.coerceIn(1, 100) }
    }

    suspend fun setWifiOnlyVideoAutoplay(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.WIFI_VIDEO_AUTOPLAY] = enabled }
    }

    suspend fun setWeatherCity(cityEn: String) {
        context.negmDataStore.edit { it[Keys.WEATHER_CITY] = cityEn.ifBlank { "Cairo" } }
    }

    suspend fun setTempUnit(unit: String) {
        context.negmDataStore.edit { it[Keys.TEMP_UNIT] = if (unit.equals("F", ignoreCase = true)) "F" else "C" }
    }

    suspend fun setBiometricLockEnabled(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    }

    suspend fun setLastReadNotificationsMs(epochMs: Long) {
        context.negmDataStore.edit { it[Keys.LAST_READ_NOTIFICATIONS_MS] = epochMs.coerceAtLeast(0L) }
    }

    suspend fun clearPersonalizationPrefs() {
        context.negmDataStore.edit {
            it.remove(Keys.FOLLOWED_TOPICS)
            it.remove(Keys.FOLLOWED_JOURNALISTS)
            it.remove(Keys.FOLLOWED_COUNTRIES)
            it.remove(Keys.MUTED_KEYWORDS)
            it.remove(Keys.FAVORITE_CATEGORIES)
        }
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

    suspend fun setAppLanguage(language: AppLanguage) {
        context.negmDataStore.edit { it[Keys.APP_LANGUAGE] = language.code }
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

    suspend fun toggleNotificationCategory(categoryId: String) {
        context.negmDataStore.edit { prefs ->
            val current = prefs[Keys.NOTIFICATION_CATEGORIES]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(categoryId)) current.remove(categoryId)
            prefs[Keys.NOTIFICATION_CATEGORIES] = current
        }
    }

    suspend fun setNotificationCategories(categories: Set<String>) {
        context.negmDataStore.edit { it[Keys.NOTIFICATION_CATEGORIES] = categories }
    }

    suspend fun setNotificationBreakingOnly(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.NOTIFICATION_BREAKING_ONLY] = enabled }
    }

    suspend fun setNotificationSoundEnabled(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.NOTIFICATION_SOUND_ENABLED] = enabled }
    }

    suspend fun setNotificationVibrationEnabled(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.NOTIFICATION_VIBRATION_ENABLED] = enabled }
    }

    suspend fun setNotificationPermissionPrompted(prompted: Boolean) {
        context.negmDataStore.edit { it[Keys.NOTIFICATION_PERMISSION_PROMPTED] = prompted }
    }

    suspend fun setLastNotifiedArticleId(articleId: String) {
        if (articleId.isBlank()) return
        context.negmDataStore.edit { prefs ->
            prefs[Keys.LAST_NOTIFIED_ARTICLE_ID] = articleId
            val existing = prefs[Keys.RECENT_NOTIFIED_IDS_CSV]
                ?.split("|")
                ?.filter { it.isNotBlank() && it != articleId }
                .orEmpty()
            val updated = (listOf(articleId) + existing).take(45)
            prefs[Keys.RECENT_NOTIFIED_IDS_CSV] = updated.joinToString("|")
        }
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

    suspend fun setLastNotifiedUpdateVersionCode(versionCode: Int) {
        context.negmDataStore.edit { it[Keys.LAST_NOTIFIED_UPDATE_VERSION] = versionCode }
    }

    suspend fun setDismissedUpdateVersionCode(versionCode: Int) {
        context.negmDataStore.edit { it[Keys.DISMISSED_UPDATE_VERSION] = versionCode }
    }

    suspend fun setPrintingEnabled(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.PRINTING_ENABLED] = enabled }
    }

    suspend fun setCompactFeedMode(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.COMPACT_FEED_MODE] = enabled }
    }

    suspend fun setShowReadingTime(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.SHOW_READING_TIME] = enabled }
    }

    suspend fun setKeepScreenOnReading(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.KEEP_SCREEN_ON_READING] = enabled }
    }

    suspend fun setAutoPlayCommercialBanner(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.AUTO_PLAY_COMMERCIAL_BANNER] = enabled }
    }

    suspend fun setConfirmExternalLinks(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.CONFIRM_EXTERNAL_LINKS] = enabled }
    }

    suspend fun setDefaultSpeechRate(rate: Float) {
        context.negmDataStore.edit { it[Keys.DEFAULT_SPEECH_RATE] = rate.coerceIn(0.75f, 2.0f) }
    }

    suspend fun setWidgetShowClock(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.WIDGET_SHOW_CLOCK] = enabled }
    }

    suspend fun setQuietHoursEnabled(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.QUIET_HOURS_ENABLED] = enabled }
    }

    suspend fun setQuietHoursStartHour(hour: Int) {
        context.negmDataStore.edit { it[Keys.QUIET_HOURS_START_HOUR] = hour.coerceIn(0, 23) }
    }

    suspend fun setQuietHoursEndHour(hour: Int) {
        context.negmDataStore.edit { it[Keys.QUIET_HOURS_END_HOUR] = hour.coerceIn(0, 23) }
    }

    suspend fun setBreakingDigestEnabled(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.BREAKING_DIGEST_ENABLED] = enabled }
    }

    suspend fun setNeonEffectsEnabled(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.NEON_EFFECTS_ENABLED] = enabled }
    }

    suspend fun setAutoRefreshOnOpen(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.AUTO_REFRESH_ON_OPEN] = enabled }
    }

    suspend fun setFcmToken(token: String) {
        context.negmDataStore.edit { it[Keys.FCM_TOKEN] = token.trim() }
    }

    suspend fun setNeonAccentTheme(themeKey: String) {
        val safe = themeKey.lowercase().takeIf { it in setOf("crimson", "cyan", "gold", "emerald") } ?: "crimson"
        context.negmDataStore.edit { it[Keys.NEON_ACCENT_THEME] = safe }
    }

    suspend fun setNeonGlowLevel(level: Int) {
        context.negmDataStore.edit {
            val clamped = level.coerceIn(0, 2)
            it[Keys.NEON_GLOW_LEVEL] = clamped
            it[Keys.NEON_EFFECTS_ENABLED] = clamped > 0
        }
    }

    suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.HAPTIC_FEEDBACK_ENABLED] = enabled }
    }

    suspend fun setFbAutoPublishEnabled(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.FB_AUTO_PUBLISH_ENABLED] = enabled }
    }

    suspend fun setFbAutoPublishTarget(pageId: String, pageName: String, pageToken: String) {
        context.negmDataStore.edit {
            it[Keys.FB_AUTO_PUBLISH_PAGE_ID] = pageId.trim()
            it[Keys.FB_AUTO_PUBLISH_PAGE_NAME] = pageName.trim()
            it[Keys.FB_AUTO_PUBLISH_PAGE_TOKEN] = pageToken.trim()
        }
    }

    suspend fun setFbAutoPublishIntervalMinutes(minutes: Int) {
        context.negmDataStore.edit { it[Keys.FB_AUTO_PUBLISH_INTERVAL_MIN] = minutes.coerceIn(2, 180) }
    }

    suspend fun saveFbTargetGroupsCsv(csv: String) {
        context.negmDataStore.edit { it[Keys.FB_TARGET_GROUPS_CSV] = csv.trim() }
    }

    suspend fun setBreakingTickerSpeed(speed: String) {
        val safe = speed.takeIf { it in setOf("slow", "normal", "fast") } ?: "normal"
        context.negmDataStore.edit { it[Keys.BREAKING_TICKER_SPEED] = safe }
    }

    suspend fun setAutoDedupEnabled(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.AUTO_DEDUP_ENABLED] = enabled }
    }

    suspend fun setAutoDedupMode(mode: String) {
        val safe = mode.takeIf { it in setOf("strict", "balanced", "smart") } ?: "balanced"
        context.negmDataStore.edit { it[Keys.AUTO_DEDUP_MODE] = safe }
    }

    suspend fun setCloudAlertIntervalMinutes(minutes: Int) {
        context.negmDataStore.edit { it[Keys.CLOUD_ALERT_INTERVAL_MIN] = minutes.coerceIn(2, 60) }
    }

    suspend fun setAutoCloudBroadcast2MinEnabled(enabled: Boolean) {
        context.negmDataStore.edit { it[Keys.AUTO_CLOUD_BROADCAST_2MIN] = enabled }
    }

    suspend fun recordCloudBroadcastSent(articleId: String) {
        context.negmDataStore.edit { prefs ->
            val existing = prefs[Keys.AUTO_CLOUD_BROADCAST_IDS_CSV].orEmpty()
                .split("|")
                .filter { it.isNotBlank() && it != articleId }
            prefs[Keys.AUTO_CLOUD_BROADCAST_IDS_CSV] = (listOf(articleId) + existing).take(200).joinToString("|")
            prefs[Keys.AUTO_CLOUD_BROADCAST_LAST_RUN_MS] = System.currentTimeMillis()
        }
    }

    suspend fun setLastSeenCloudNotificationId(notifId: String) {
        context.negmDataStore.edit { it[Keys.LAST_SEEN_CLOUD_NOTIF_ID] = notifId.trim() }
    }

    suspend fun setUserNegmApiKey(apiKey: String) {
        context.negmDataStore.edit { it[Keys.USER_NEGM_API_KEY] = apiKey.trim() }
    }

    suspend fun setNegmApiOnboardingSeen(seen: Boolean) {
        context.negmDataStore.edit { it[Keys.NEGM_API_ONBOARDING_SEEN] = seen }
    }

    suspend fun recordFbAutoPublishSuccess(
        articleId: String,
        editionNumber: Int,
        statusMessage: String,
        titleFingerprint: String = ""
    ) {
        context.negmDataStore.edit { prefs ->
            val existing = prefs[Keys.FB_AUTO_PUBLISH_PUBLISHED_IDS].orEmpty()
                .split("|")
                .filter { it.isNotBlank() && it != articleId }
            val updated = (listOf(articleId) + existing).take(200).joinToString("|")
            prefs[Keys.FB_AUTO_PUBLISH_PUBLISHED_IDS] = updated
            if (titleFingerprint.isNotBlank()) {
                val existingTitles = prefs[Keys.FB_AUTO_PUBLISH_PUBLISHED_TITLES].orEmpty()
                    .split("|")
                    .filter { it.isNotBlank() && it != titleFingerprint }
                prefs[Keys.FB_AUTO_PUBLISH_PUBLISHED_TITLES] = (listOf(titleFingerprint) + existingTitles).take(200).joinToString("|")
            }
            val currentStored = (prefs[Keys.FB_AUTO_PUBLISH_EDITION_NUM] ?: 1).coerceAtLeast(1)
            prefs[Keys.FB_AUTO_PUBLISH_EDITION_NUM] = maxOf(currentStored + 1, editionNumber + 1).coerceAtLeast(1)
            prefs[Keys.FB_AUTO_PUBLISH_LAST_RUN_MS] = System.currentTimeMillis()
            prefs[Keys.FB_AUTO_PUBLISH_LAST_STATUS] = statusMessage
        }
    }

    suspend fun recordFbAutoPublishStatus(statusMessage: String) {
        context.negmDataStore.edit { prefs ->
            prefs[Keys.FB_AUTO_PUBLISH_LAST_RUN_MS] = System.currentTimeMillis()
            prefs[Keys.FB_AUTO_PUBLISH_LAST_STATUS] = statusMessage
        }
    }

    suspend fun resetFbAutoPublishQueue() {
        context.negmDataStore.edit { prefs ->
            prefs[Keys.FB_AUTO_PUBLISH_PUBLISHED_IDS] = ""
            prefs[Keys.FB_AUTO_PUBLISH_PUBLISHED_TITLES] = ""
            prefs[Keys.FB_AUTO_PUBLISH_EDITION_NUM] = 1
            prefs[Keys.FB_AUTO_PUBLISH_LAST_STATUS] = "تم تصفير سجل النشر وإعادة الترقيم إلى #001"
        }
    }

    suspend fun resetToDefaults() {
        context.negmDataStore.edit { prefs ->
            val keepLastNotified = prefs[Keys.LAST_NOTIFIED_ARTICLE_ID]
            val keepRecentCsv = prefs[Keys.RECENT_NOTIFIED_IDS_CSV]
            val keepSyncMs = prefs[Keys.LAST_SYNC_EPOCH_MS]
            prefs.clear()
            if (keepLastNotified != null) prefs[Keys.LAST_NOTIFIED_ARTICLE_ID] = keepLastNotified
            if (keepRecentCsv != null) prefs[Keys.RECENT_NOTIFIED_IDS_CSV] = keepRecentCsv
            if (keepSyncMs != null) prefs[Keys.LAST_SYNC_EPOCH_MS] = keepSyncMs
        }
    }
}
