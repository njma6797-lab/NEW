package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.data.model.NewsArticle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.FormatLineSpacing
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.data.local.AppLanguage
import com.example.data.local.ImageQualityMode
import com.example.data.local.UserPreferences
import com.example.data.local.localizedLabel
import com.example.data.local.localizedSubtitle
import com.example.data.model.AppSettings
import com.example.data.model.AuthUserSession
import com.example.data.model.NewsCategory
import com.example.data.model.OFFICIAL_FACEBOOK_HANDLE
import com.example.data.model.OFFICIAL_FACEBOOK_URL
import com.example.data.model.OWNER_EMAIL
import com.example.data.model.UpgradeRequest
import com.example.data.model.UserProfile
import com.example.data.model.VERIFIED_JOURNALIST_NAME
import com.example.data.model.canPublishAsOwner
import com.example.data.model.hasNewerUpdate
import com.example.data.model.localizedName
import com.example.data.remote.FirebaseSafe
import com.example.data.remote.GoogleAuthManager
import com.example.util.NewsNotificationHelper
import com.example.ui.components.ApkFingerprintCopyCard
import com.example.ui.components.NegmBrandLogo
import com.example.ui.components.NegmUserAvatar
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.VerifiedJournalistBadge
import com.example.ui.navigation.NegmRoutes
import com.example.ui.theme.ArabicFontOption
import com.example.ui.theme.FontScaleOption
import com.example.ui.theme.LineSpacingOption
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalNegmStrings
import com.example.ui.theme.LocalNeonEffectsEnabled
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmFacebookBlue
import com.example.ui.theme.NegmGold
import com.example.ui.theme.NegmLiveEmerald
import com.example.ui.theme.NegmNeonCrimson
import com.example.ui.theme.NegmNeonCyan
import com.example.ui.theme.NegmNeonEmerald
import com.example.ui.theme.NegmNeonFacebook
import com.example.ui.theme.NegmNeonGold
import com.example.ui.theme.NegmWhite
import com.example.util.DateFormatters
import com.example.util.ShareHelper
import com.example.util.ShortcutPinHelper
import com.example.widget.NegmLiveNewsWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    session: AuthUserSession?,
    preferences: UserPreferences,
    categories: List<NewsCategory>,
    isFirebaseConfigured: Boolean,
    isRefreshing: Boolean = false,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleAmoledBlack: (Boolean) -> Unit = {},
    onSelectFontScale: (FontScaleOption) -> Unit,
    onSelectFontStyle: (ArabicFontOption) -> Unit = {},
    onSelectLineSpacing: (LineSpacingOption) -> Unit = {},
    onSelectImageQuality: (ImageQualityMode) -> Unit = {},
    onToggleShowSummaries: (Boolean) -> Unit = {},
    onToggleAutoSync: (Boolean) -> Unit = {},
    onSyncNow: () -> Unit = {},
    onComputeCacheSizeBytes: () -> Long = { 0L },
    onClearImageCache: (onCleared: () -> Unit) -> Unit = { it() },
    onToggleNotifications: (Boolean) -> Unit,
    onToggleNotificationCategory: (String) -> Unit = {},
    onClearNotificationCategoryFilters: () -> Unit = {},
    onToggleNotificationBreakingOnly: (Boolean) -> Unit = {},
    onToggleNotificationSound: (Boolean) -> Unit = {},
    onToggleNotificationVibration: (Boolean) -> Unit = {},
    onSelectAppLanguage: (AppLanguage) -> Unit = {},
    onSendTestRichNotification: () -> Unit = {},
    onToggleFavoriteCategory: (String) -> Unit,
    onSignOut: () -> Unit,
    onAuthFeedback: (String) -> Unit,
    onNavigate: (String) -> Unit,
    appSettings: AppSettings = AppSettings(),
    onDownloadAppUpdate: (String) -> Unit = {},
    onTogglePrintingEnabled: (Boolean) -> Unit = {},
    onToggleCompactFeedMode: (Boolean) -> Unit = {},
    onToggleShowReadingTime: (Boolean) -> Unit = {},
    onToggleKeepScreenOnReading: (Boolean) -> Unit = {},
    onToggleAutoPlayCommercialBanner: (Boolean) -> Unit = {},
    onToggleConfirmExternalLinks: (Boolean) -> Unit = {},
    onSelectDefaultSpeechRate: (Float) -> Unit = {},
    onToggleWidgetShowClock: (Boolean) -> Unit = {},
    onToggleQuietHours: (Boolean) -> Unit = {},
    onChangeQuietHoursStart: (Int) -> Unit = {},
    onChangeQuietHoursEnd: (Int) -> Unit = {},
    onToggleBreakingDigest: (Boolean) -> Unit = {},
    onToggleNeonEffects: (Boolean) -> Unit = {},
    onToggleAutoRefreshOnOpen: (Boolean) -> Unit = {},
    pendingSponsorRequestsCount: Int = 0,
    onSelectNeonAccentTheme: (String) -> Unit = {},
    onSelectNeonGlowLevel: (Int) -> Unit = {},
    onToggleHapticFeedback: (Boolean) -> Unit = {},
    onToggleTopicSubscription: (String) -> Unit = {},
    onResyncFcmTopics: () -> Unit = {},
    onSelectThemeMode: (String) -> Unit = {},
    onToggleHiddenCategory: (String) -> Unit = {},
    onSetCategoryOrder: (List<String>) -> Unit = {},
    onToggleDataSaver: (Boolean) -> Unit = {},
    onSyncBookmarksNow: () -> Unit = {},
    onDeleteAccount: () -> Unit = {},
    onResetDefaults: () -> Unit = {},
    onOpenMyFeed: () -> Unit = {},
    onOpenServices: () -> Unit = {},
    onOpenInbox: () -> Unit = {},
    onOpenArchive: () -> Unit = {},
    onOpenEditorialPolicy: () -> Unit = {},
    publishedNewsForTools: List<NewsArticle> = emptyList()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lang = LocalAppLanguage.current
    val strings = LocalNegmStrings.current
    var isSigningIn by remember { mutableStateOf(false) }
    var localAuthMessage by remember { mutableStateOf<String?>(null) }
    var showEmailAuthForm by remember { mutableStateOf(false) }
    var isCreateAccountMode by remember { mutableStateOf(false) }
    var emailDisplayName by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var cacheSizeBytes by remember { mutableLongStateOf(0L) }
    var settingsQuery by remember { mutableStateOf("") }

    fun matchesQuery(vararg keywords: String): Boolean {
        val q = settingsQuery.trim()
        if (q.isEmpty()) return true
        return keywords.any { it.contains(q, ignoreCase = true) }
    }

    LaunchedEffect(Unit) {
        cacheSizeBytes = withContext(Dispatchers.IO) { onComputeCacheSizeBytes() }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        onToggleNotifications(granted)
        if (!granted) {
            onAuthFeedback(
                if (strings.isEnglish) "Notification permission was denied in system settings."
                else "تم رفض إذن الإشعارات من إعدادات النظام."
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .testTag("settings_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Search inside Settings
            item(key = "settings_search_bar") {
                OutlinedTextField(
                    value = settingsQuery,
                    onValueChange = { settingsQuery = it },
                    placeholder = {
                        Text(
                            if (strings.isEnglish) "Search settings (fonts, alerts, theme...)"
                            else "ابحث في الإعدادات (الخطوط، الإشعارات، المظهر...)"
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (settingsQuery.isNotEmpty()) {
                            androidx.compose.material3.IconButton(onClick = { settingsQuery = "" }) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = if (strings.isEnglish) "Clear search" else "مسح البحث"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_search_input")
                )
            }

            // 1. Account & Cloud Sync Card
            if (matchesQuery("account", "google", "login", "sign", "sync", "cloud", "حساب", "دخول", "مزامنة", "سحابة", "تسجيل")) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (strings.isEnglish) "Reader Account & Cloud Sync" else "حساب القارئ والمزامنة السحابية",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = if (isFirebaseConfigured) NegmLiveEmerald.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CloudDone,
                                        contentDescription = null,
                                        tint = if (isFirebaseConfigured) NegmLiveEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isFirebaseConfigured) {
                                            if (strings.isEnglish) "Cloud Active" else "السحابة نشطة"
                                        } else {
                                            if (strings.isEnglish) "Direct Wire" else "تصفح مباشر"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isFirebaseConfigured) NegmLiveEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (session == null) {
                            Text(
                                text = if (strings.isEnglish)
                                    "All live stories and TV streams are open without sign-in. Sign in with Google or create an optional reader account to sync bookmarks & comments. Publishing is Owner-Only."
                                else
                                    "التصفح متاح للجميع دون تسجيل دخول. يمكنك تسجيل الدخول بحساب Google أو إنشاء حساب قارئ لمزامنة المحفوظات والتعليقات، بينما يقتصر النشر على المالك فقط.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!localAuthMessage.isNullOrBlank()) {
                                Surface(
                                    color = NegmCrimson.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, NegmCrimson.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_auth_feedback_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = null,
                                            tint = NegmCrimson,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = localAuthMessage.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                if (GoogleAuthManager.isCertificateHashErrorMessage(localAuthMessage)) {
                                    ApkFingerprintCopyCard(
                                        onCopied = onAuthFeedback
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    localAuthMessage = null
                                    isSigningIn = true
                                    GoogleAuthManager.signInInteractive(
                                        context = context,
                                        scope = scope,
                                        onAuthSuccess = {
                                            isSigningIn = false
                                            localAuthMessage = null
                                            onAuthFeedback("تم تسجيل الدخول بنجاح — مرحباً بك في NEGM NEWS")
                                        },
                                        onAuthError = { err ->
                                            isSigningIn = false
                                            localAuthMessage = err
                                            onAuthFeedback(err)
                                        },
                                        onAuthCancelled = { hint ->
                                            isSigningIn = false
                                            val msg = hint
                                                ?: "لم يكتمل تسجيل الدخول السريع. جرّب «الدخول عبر متصفح Google» بالأسفل."
                                            localAuthMessage = msg
                                            onAuthFeedback(msg)
                                        }
                                    )
                                },
                                enabled = !isSigningIn,
                                colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("google_sign_in_btn")
                            ) {
                                if (isSigningIn) {
                                    CircularProgressIndicator(Modifier.size(20.dp), color = NegmWhite, strokeWidth = 2.dp)
                                } else {
                                    Text(strings.signInWithGoogle, color = NegmWhite, fontWeight = FontWeight.Bold)
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    localAuthMessage = null
                                    isSigningIn = true
                                    GoogleAuthManager.signInWithGoogleWebOAuth(
                                        context = context,
                                        scope = scope,
                                        onAuthSuccess = {
                                            isSigningIn = false
                                            localAuthMessage = null
                                            onAuthFeedback(if (strings.isEnglish) "Signed in successfully" else "تم تسجيل الدخول بنجاح — مرحباً بك في NEGM NEWS")
                                        },
                                        onAuthError = { err ->
                                            isSigningIn = false
                                            localAuthMessage = err
                                            onAuthFeedback(err)
                                        },
                                        onAuthCancelled = { hint ->
                                            isSigningIn = false
                                            localAuthMessage = hint
                                        }
                                    )
                                },
                                enabled = !isSigningIn,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("google_web_oauth_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.OpenInBrowser,
                                    contentDescription = null,
                                    tint = NegmCrimson,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(strings.signInWebOAuth, fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = { showEmailAuthForm = !showEmailAuthForm },
                                enabled = !isSigningIn,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("email_auth_toggle_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Email,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (strings.isEnglish)
                                        "Optional: Email & Password Account"
                                    else
                                        "اختياري: تسجيل الدخول أو إنشاء حساب بالبريد",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            if (showEmailAuthForm) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("email_auth_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            FilterChip(
                                                selected = !isCreateAccountMode,
                                                onClick = { isCreateAccountMode = false },
                                                label = {
                                                    Text(if (strings.isEnglish) "Sign In" else "تسجيل الدخول")
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = NegmCrimson,
                                                    selectedLabelColor = NegmWhite
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("email_auth_tab_signin")
                                            )
                                            FilterChip(
                                                selected = isCreateAccountMode,
                                                onClick = { isCreateAccountMode = true },
                                                label = {
                                                    Text(if (strings.isEnglish) "Create Account" else "إنشاء حساب قارئ")
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = NegmCrimson,
                                                    selectedLabelColor = NegmWhite
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("email_auth_tab_signup")
                                            )
                                        }

                                        if (isCreateAccountMode) {
                                            OutlinedTextField(
                                                value = emailDisplayName,
                                                onValueChange = { emailDisplayName = it },
                                                label = { Text(if (strings.isEnglish) "Full Name" else "الاسم") },
                                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                                singleLine = true,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("email_auth_name_input")
                                            )
                                        }

                                        OutlinedTextField(
                                            value = emailInput,
                                            onValueChange = { emailInput = it },
                                            label = { Text(if (strings.isEnglish) "Email Address" else "البريد الإلكتروني") },
                                            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                            singleLine = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("email_auth_email_input")
                                        )

                                        OutlinedTextField(
                                            value = passwordInput,
                                            onValueChange = { passwordInput = it },
                                            label = { Text(if (strings.isEnglish) "Password (6+ chars)" else "كلمة المرور (6 أحرف فأكثر)") },
                                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                            trailingIcon = {
                                                androidx.compose.material3.IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                                    Icon(
                                                        imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                        contentDescription = null
                                                    )
                                                }
                                            },
                                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                            singleLine = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("email_auth_password_input")
                                        )

                                        Text(
                                            text = if (strings.isEnglish)
                                                "Reader accounts sync bookmarks & comments only. Publishing is Owner-Only."
                                            else
                                                "حساب القارئ مخصص لحفظ الأخبار والمشاركة بالتعليقات فقط، بينما يقتصر النشر على المالك.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        Button(
                                            onClick = {
                                                localAuthMessage = null
                                                isSigningIn = true
                                                if (isCreateAccountMode) {
                                                    GoogleAuthManager.createEmailAccount(
                                                        context = context,
                                                        scope = scope,
                                                        displayName = emailDisplayName,
                                                        email = emailInput,
                                                        password = passwordInput,
                                                        onAuthSuccess = {
                                                            isSigningIn = false
                                                            localAuthMessage = null
                                                            showEmailAuthForm = false
                                                            onAuthFeedback(
                                                                if (strings.isEnglish) "Account created & signed in"
                                                                else "تم إنشاء الحساب وتسجيل الدخول بنجاح"
                                                            )
                                                        },
                                                        onAuthError = { err ->
                                                            isSigningIn = false
                                                            localAuthMessage = err
                                                            onAuthFeedback(err)
                                                        }
                                                    )
                                                } else {
                                                    GoogleAuthManager.signInWithEmail(
                                                        context = context,
                                                        scope = scope,
                                                        email = emailInput,
                                                        password = passwordInput,
                                                        onAuthSuccess = {
                                                            isSigningIn = false
                                                            localAuthMessage = null
                                                            showEmailAuthForm = false
                                                            onAuthFeedback(
                                                                if (strings.isEnglish) "Signed in successfully"
                                                                else "تم تسجيل الدخول بنجاح"
                                                            )
                                                        },
                                                        onAuthError = { err ->
                                                            isSigningIn = false
                                                            localAuthMessage = err
                                                            onAuthFeedback(err)
                                                        }
                                                    )
                                                }
                                            },
                                            enabled = !isSigningIn,
                                            colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("email_auth_submit_btn")
                                        ) {
                                            if (isSigningIn) {
                                                CircularProgressIndicator(Modifier.size(18.dp), color = NegmWhite, strokeWidth = 2.dp)
                                            } else {
                                                Text(
                                                    text = if (isCreateAccountMode) {
                                                        if (strings.isEnglish) "Create Reader Account" else "إنشاء الحساب"
                                                    } else {
                                                        if (strings.isEnglish) "Sign In with Email" else "تسجيل الدخول بالبريد"
                                                    },
                                                    color = NegmWhite,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigate(NegmRoutes.PROFILE) },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (session.photoUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = session.photoUrl,
                                        contentDescription = session.displayName,
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Surface(
                                        color = NegmCrimson,
                                        shape = CircleShape,
                                        modifier = Modifier.size(54.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Person, contentDescription = null, tint = NegmWhite)
                                        }
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = session.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = session.email,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    if (session.canPublishAsOwner()) {
                                        Surface(
                                            color = NegmLiveEmerald.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = strings.verifiedOwnerTag,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NegmLiveEmerald,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    } else {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = if (strings.isEnglish)
                                                    "Reader Account • Publishing Owner-Only"
                                                else
                                                    "حساب قارئ • النشر للمالك فقط",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = strings.profileTitle)
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onNavigate(NegmRoutes.PROFILE) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(strings.profileTitle)
                                }
                                OutlinedButton(
                                    onClick = onSignOut,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sign_out_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.signOut)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = onSyncBookmarksNow,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_sync_bookmarks_btn")
                                ) {
                                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (strings.isEnglish) "Sync Saved" else "مزامنة المحفوظات")
                                }
                                OutlinedButton(
                                    onClick = { showDeleteAccountDialog = true },
                                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_delete_account_btn")
                                ) {
                                    Text(if (strings.isEnglish) "Delete Account" else "حذف الحساب")
                                }
                            }
                        }
                    }
                }
                if (showDeleteAccountDialog) {
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { showDeleteAccountDialog = false },
                        title = {
                            Text(if (strings.isEnglish) "Delete Account?" else "حذف الحساب نهائياً؟")
                        },
                        text = {
                            Text(
                                if (strings.isEnglish)
                                    "Your account profile will be permanently deleted. This action cannot be undone."
                                else
                                    "سيتم حذف ملف حسابك نهائياً ولا يمكن التراجع عن هذه الخطوة."
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showDeleteAccountDialog = false
                                    onDeleteAccount()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text(if (strings.isEnglish) "Delete" else "حذف")
                            }
                        },
                        dismissButton = {
                            androidx.compose.material3.TextButton(onClick = { showDeleteAccountDialog = false }) {
                                Text(if (strings.isEnglish) "Cancel" else "إلغاء")
                            }
                        }
                    )
                }
            }

            // Interactive App & News Language Switcher Card (Arabic RTL <-> English LTR)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, NegmCrimson.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("language_selector_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Language, contentDescription = null, tint = NegmCrimson)
                            Column {
                                Text(
                                    text = strings.languageSectionTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.languageSectionSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = preferences.appLanguage == AppLanguage.AR,
                                onClick = { onSelectAppLanguage(AppLanguage.AR) },
                                label = { Text(strings.arabicOptionLabel) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NegmCrimson,
                                    selectedLabelColor = NegmWhite
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("language_chip_AR")
                            )
                            FilterChip(
                                selected = preferences.appLanguage == AppLanguage.EN,
                                onClick = { onSelectAppLanguage(AppLanguage.EN) },
                                label = { Text(strings.englishOptionLabel) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NegmCrimson,
                                    selectedLabelColor = NegmWhite
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("language_chip_EN")
                            )
                        }
                    }
                }
            }

            // Owner Full Control Command Center (shown ONLY when verified Owner njma6797@gmail.com is signed in)
            if (session.canPublishAsOwner()) {
                item {
                    val neonOn = LocalNeonEffectsEnabled.current
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigate(NegmRoutes.ADMIN) }
                            .testTag("open_admin_dashboard_card"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            width = if (neonOn) 1.6.dp else 1.2.dp,
                            color = if (neonOn) NegmNeonCrimson else NegmCrimson
                        ),
                        shape = RoundedCornerShape(18.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (neonOn) 8.dp else 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    androidx.compose.ui.graphics.Brush.horizontalGradient(
                                        listOf(NegmCrimson.copy(alpha = 0.24f), NegmGold.copy(alpha = 0.08f))
                                    )
                                )
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        color = if (neonOn) NegmNeonCrimson else NegmCrimson,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = NegmWhite, modifier = Modifier.size(26.dp))
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = if (strings.isEnglish) "Owner Full Control Center" else "لوحة تحكم المدير الكاملة",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (strings.isEnglish)
                                                "Full command over news, ticker, live TV, sponsors, invoices & updates"
                                            else
                                                "تحكم كامل بكل الأخبار، الشريط العاجل، البث المباشر، الرعايات، الفواتير والتحديثات",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = if (neonOn) NegmNeonGold else NegmGold)
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OwnerStatusBadge(
                                    label = if (appSettings.breakingTickerEnabled)
                                        (if (strings.isEnglish) "Ticker ON" else "العاجل: نشط")
                                    else (if (strings.isEnglish) "Ticker OFF" else "العاجل: متوقف"),
                                    accent = if (appSettings.breakingTickerEnabled) NegmNeonEmerald else NegmCrimson
                                )
                                OwnerStatusBadge(
                                    label = if (appSettings.commentsEnabled)
                                        (if (strings.isEnglish) "Comments ON" else "التعليقات: نشطة")
                                    else (if (strings.isEnglish) "Comments OFF" else "التعليقات: مغلقة"),
                                    accent = if (appSettings.commentsEnabled) NegmNeonCyan else NegmGold
                                )
                                OwnerStatusBadge(
                                    label = if (appSettings.ownerLiveActive)
                                        (if (strings.isEnglish) "LIVE ON AIR" else "بث المالك: مباشر")
                                    else (if (strings.isEnglish) "Live Standby" else "البث: جاهز"),
                                    accent = if (appSettings.ownerLiveActive) NegmNeonCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (pendingSponsorRequestsCount > 0) {
                                    OwnerStatusBadge(
                                        label = if (strings.isEnglish) "Sponsors: $pendingSponsorRequestsCount" else "طلبات رعاية: $pendingSponsorRequestsCount",
                                        accent = NegmNeonGold
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onNavigate(NegmRoutes.ADMIN) },
                                    colors = ButtonDefaults.buttonColors(containerColor = if (neonOn) NegmNeonCrimson else NegmCrimson),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_owner_open_dashboard_btn")
                                ) {
                                    Text(
                                        text = if (strings.isEnglish) "Control Panel" else "فتح التحكم",
                                        color = NegmWhite,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onNavigate(NegmRoutes.STUDIO_TOOLS) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_owner_open_invoices_btn")
                                ) {
                                    Text(
                                        text = if (strings.isEnglish) "Invoices & 15s" else "الفواتير و15ث",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            }

            // 2. Reading & Arabic Font Studio
            if (matchesQuery("theme", "dark", "light", "amoled", "neon", "glow", "haptic", "مظهر", "فاتح", "غامق", "ليلي", "نيون", "ألوان", "اهتزاز")) {
            item {
                SectionHeaderRow(
                    title = if (strings.isEnglish) "Reading & Font Studio" else "استوديو القراءة والخطوط",
                    badge = preferences.fontStyle.arabicName
                )
                Spacer(Modifier.height(6.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // Dark mode switch
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.DarkMode, contentDescription = null, tint = NegmCrimson)
                                Column {
                                    Text(
                                        if (strings.isEnglish) "Dark Broadcast Theme" else "الوضع الليلي الداكن",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        if (strings.isEnglish) "Comfortable high-contrast night reading" else "تباين مريح للقراءة الليلية",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = preferences.darkTheme,
                                onCheckedChange = onToggleDarkTheme,
                                modifier = Modifier.testTag("dark_mode_switch")
                            )
                        }

                        // 3-Way Theme Mode: Light / Dark / Follow System
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "DARK" to (if (strings.isEnglish) "Dark" else "غامق"),
                                "LIGHT" to (if (strings.isEnglish) "Light" else "فاتح"),
                                "SYSTEM" to (if (strings.isEnglish) "System" else "حسب الجهاز")
                            ).forEach { (mode, label) ->
                                val selected = preferences.themeMode.equals(mode, ignoreCase = true)
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectThemeMode(mode) },
                                    label = { Text(label, fontWeight = FontWeight.Bold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NegmCrimson,
                                        selectedLabelColor = NegmWhite
                                    ),
                                    modifier = Modifier.testTag("theme_mode_chip_$mode")
                                )
                            }
                        }

                        if (preferences.darkTheme) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black)
                                    )
                                    Column {
                                        Text(
                                            if (strings.isEnglish) "Pure AMOLED Black" else "وضع AMOLED الأسود النقي",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            if (strings.isEnglish) "True black background to save battery" else "خلفية سوداء بالكامل لتوفير البطارية",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = preferences.amoledBlack,
                                    onCheckedChange = onToggleAmoledBlack,
                                    modifier = Modifier.testTag("amoled_mode_switch")
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        SettingsToggleRow(
                            title = if (strings.isEnglish) "Neon Broadcast Lighting" else "إضاءة النيون الإخبارية (Neon Glow)",
                            subtitle = if (strings.isEnglish) "Crisp neon accents across top bar, dock, tickers and cards" else "إطارات وألوان نيون احترافية على الشريط العلوي والسفلي والبطاقات",
                            icon = Icons.Default.Bolt,
                            checked = preferences.neonEffectsEnabled,
                            onCheckedChange = onToggleNeonEffects,
                            testTag = "settings_neon_effects_switch"
                        )

                        // 360° Neon Studio Accent & Glow Intensity Picker
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (strings.isEnglish) "Neon Accent Color" else "لون إضاءة النيون الأساسي",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val accentOptions = listOf(
                                    Triple("crimson", if (strings.isEnglish) "Crimson" else "قرمزي", NegmNeonCrimson),
                                    Triple("cyan", if (strings.isEnglish) "Cyber Cyan" else "سماوي", NegmNeonCyan),
                                    Triple("gold", if (strings.isEnglish) "Hyper Gold" else "ذهبي", NegmNeonGold),
                                    Triple("emerald", if (strings.isEnglish) "Emerald" else "زمردي", NegmNeonEmerald)
                                )
                                accentOptions.forEach { (key, label, swatch) ->
                                    val selected = preferences.neonAccentTheme.equals(key, ignoreCase = true)
                                    Surface(
                                        color = if (selected) swatch.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(
                                            if (selected) 1.5.dp else 0.9.dp,
                                            if (selected) swatch else MaterialTheme.colorScheme.outline
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable { onSelectNeonAccentTheme(key) }
                                            .testTag("neon_accent_chip_$key")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(swatch)
                                            )
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                color = if (selected) swatch else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = if (strings.isEnglish) "Glow Intensity" else "قوة التوهج النيوني",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val levels = listOf(
                                    0 to (if (strings.isEnglish) "Off" else "إيقاف"),
                                    1 to (if (strings.isEnglish) "Crisp" else "ناعم"),
                                    2 to (if (strings.isEnglish) "Hyper" else "أقصى")
                                )
                                levels.forEach { (lvl, lbl) ->
                                    val selected = preferences.neonGlowLevel == lvl
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSelectNeonGlowLevel(lvl) },
                                        label = { Text(lbl, fontWeight = FontWeight.Bold) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("neon_glow_chip_$lvl")
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        SettingsToggleRow(
                            title = if (strings.isEnglish) "Haptic Feedback" else "الاهتزاز التفاعلي عند الضغط",
                            subtitle = if (strings.isEnglish) "Subtle tactile response on buttons and switches" else "استجابة لمسية ناعمة عند استخدام الأزرار والتبديلات",
                            icon = Icons.Default.Tune,
                            checked = preferences.hapticFeedbackEnabled,
                            onCheckedChange = onToggleHapticFeedback,
                            testTag = "settings_haptic_switch"
                        )
                    }
                }
            }

            }

            // 2b. Dedicated Arabic Font & Typography Card
            if (matchesQuery("font", "typography", "arabic", "english", "cairo", "alexandria", "ibm", "tajawal", "almarai", "amiri", "size", "scale", "خط", "خطوط", "عربي", "إنجليزي", "قراءة", "حجم", "مسافة")) {
            item {
                SectionHeaderRow(
                    title = if (strings.isEnglish) "Typography & Reading Comfort" else "الخطوط وراحة القراءة",
                    badge = preferences.fontStyle.arabicName
                )
                Spacer(Modifier.height(6.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // Font Selection + Live Newspaper Preview
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.FontDownload, contentDescription = null, tint = NegmCrimson)
                                Column {
                                    Text(
                                        if (strings.isEnglish) "Arabic Typography Style" else "نوع الخط العربي",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = if (strings.isEnglish)
                                            "Choose from ${ArabicFontOption.entries.size} editorial fonts (iPhone SF, Cairo, Ruqah, Naskh, Amiri, Kufi, Tajawal)"
                                        else
                                            "اختر من ${ArabicFontOption.entries.size} خطوط عربية أصلية بينها خط الآيفون، القاهرة، الرقعة، النسخ، الأميري، الكوفي، وتجوال",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Live interactive newspaper preview card
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, NegmCrimson.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("font_live_preview_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(color = NegmCrimson, shape = RoundedCornerShape(6.dp)) {
                                            Text(
                                                text = if (strings.isEnglish) "LIVE PREVIEW" else "معاينة مباشرة",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NegmWhite,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = "${preferences.fontStyle.arabicName} • ${if (strings.isEnglish) preferences.fontScale.labelEn else preferences.fontScale.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = if (strings.isEnglish)
                                            "Special Coverage: Global Technology & Economic Summit Opens in Cairo"
                                        else
                                            "تغطية خاصة: انطلاق قمة التكنولوجيا والاقتصاد العربي بمشاركة دولية واسعة",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    VerifiedJournalistBadge(
                                        journalistName = VERIFIED_JOURNALIST_NAME,
                                        compact = false
                                    )
                                    Text(
                                        text = if (strings.isEnglish)
                                            "Stories and reports across the app will appear using this selected font scale and line spacing."
                                        else
                                            "هكذا سيظهر نص الأخبار والتقارير التحليلية داخل التطبيق بالخط وحجم القراءة وتباعد الأسطر الذي اخترته.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Visual 2-column Font Grid with authentic calligraphy previews
                            val fontRows = remember { ArabicFontOption.entries.chunked(2) }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                fontRows.forEach { rowFonts ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowFonts.forEach { fontOpt ->
                                            val selected = preferences.fontStyle == fontOpt
                                            Surface(
                                                color = if (selected) NegmCrimson.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(
                                                    width = if (selected) 1.5.dp else 1.dp,
                                                    color = if (selected) NegmCrimson else MaterialTheme.colorScheme.outline
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable { onSelectFontStyle(fontOpt) }
                                                    .testTag("font_style_chip_${fontOpt.name}")
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = fontOpt.arabicName,
                                                            fontFamily = fontOpt.fontFamily,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = (15f * fontOpt.opticalScale).sp,
                                                            color = if (selected) NegmCrimson else MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        if (selected) {
                                                            Icon(
                                                                imageVector = Icons.Default.CheckCircle,
                                                                contentDescription = "مختار",
                                                                tint = NegmCrimson,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = fontOpt.samplePhrase,
                                                        fontFamily = fontOpt.fontFamily,
                                                        fontSize = (13f * fontOpt.opticalScale).sp,
                                                        lineHeight = (19f * fontOpt.opticalScale * fontOpt.lineHeightRatio).sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = fontOpt.description,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                        if (rowFonts.size == 1) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        // Font Size Chips
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.FormatSize, contentDescription = null, tint = NegmCrimson)
                                Text(
                                    if (strings.isEnglish) "Font Size" else "حجم الخط",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FontScaleOption.entries.forEach { opt ->
                                    FilterChip(
                                        selected = preferences.fontScale == opt,
                                        onClick = { onSelectFontScale(opt) },
                                        label = { Text(if (strings.isEnglish) opt.labelEn else opt.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NegmCrimson,
                                            selectedLabelColor = NegmWhite
                                        ),
                                        modifier = Modifier.testTag("font_scale_chip_${opt.name}")
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        // Line Spacing Chips
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.FormatLineSpacing, contentDescription = null, tint = NegmCrimson)
                                Text(
                                    if (strings.isEnglish) "Line Spacing" else "تباعد الأسطر",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                LineSpacingOption.entries.forEach { opt ->
                                    FilterChip(
                                        selected = preferences.lineSpacing == opt,
                                        onClick = { onSelectLineSpacing(opt) },
                                        label = { Text(if (strings.isEnglish) opt.labelEn else opt.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NegmCrimson,
                                            selectedLabelColor = NegmWhite
                                        ),
                                        modifier = Modifier.testTag("line_spacing_chip_${opt.name}")
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        // Show Article Summary in Feed Switch
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Article, contentDescription = null, tint = NegmCrimson)
                                Column {
                                    Text(
                                        if (strings.isEnglish) "Show Summaries in Feed" else "إظهار الملخص في البطاقات",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = if (strings.isEnglish) "Display short excerpt under headline" else "عرض مقتطف مختصر أسفل عنوان الخبر",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = preferences.showSummariesInFeed,
                                onCheckedChange = onToggleShowSummaries,
                                modifier = Modifier.testTag("show_summaries_switch")
                            )
                        }
                    }
                }
            }

            }

            // 3. Image Quality, Online Sync & Cache Control
            if (matchesQuery("cache", "data", "saver", "image", "quality", "wifi", "video", "offline", "بيانات", "كاش", "مؤقت", "صور", "جودة", "توفير", "فيديو", "نت")) {
            item {
                SectionHeaderRow(
                    title = if (strings.isEnglish) "Media Quality, Sync & Alerts" else "جودة الصور، المزامنة والإشعارات"
                )
                Spacer(Modifier.height(6.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.HighQuality, contentDescription = null, tint = NegmCrimson)
                                Column {
                                    Text(
                                        if (strings.isEnglish) "Image Resolution Mode" else "دقة وجودة عرض الصور",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = preferences.imageQuality.localizedSubtitle(lang),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ImageQualityMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = preferences.imageQuality == mode,
                                        onClick = { onSelectImageQuality(mode) },
                                        label = { Text(mode.localizedLabel(lang)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NegmCrimson,
                                            selectedLabelColor = NegmWhite
                                        ),
                                        modifier = Modifier.testTag("image_quality_chip_${mode.name}")
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        // Auto-sync every 15 minutes
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Sync, contentDescription = null, tint = NegmLiveEmerald)
                                Column {
                                    Text(
                                        if (strings.isEnglish) "Auto-Sync Every 15 Minutes" else "المزامنة التلقائية كل 15 دقيقة",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    val lastSyncText = if (preferences.lastSyncEpochMs > 0L) {
                                        if (strings.isEnglish)
                                            "Last sync: ${DateFormatters.formatRelative(preferences.lastSyncEpochMs, lang)}"
                                        else
                                            "آخر تحديث: ${DateFormatters.formatRelative(preferences.lastSyncEpochMs, lang)}"
                                    } else {
                                        strings.syncEvery15MinSubtitle
                                    }
                                    Text(
                                        text = lastSyncText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = preferences.autoSyncEnabled,
                                onCheckedChange = onToggleAutoSync,
                                modifier = Modifier.testTag("auto_sync_switch")
                            )
                        }

                        OutlinedButton(
                            onClick = onSyncNow,
                            enabled = !isRefreshing,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_sync_now_btn")
                        ) {
                            if (isRefreshing) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = NegmCrimson)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.refreshing)
                            } else {
                                Icon(Icons.Default.Refresh, contentDescription = null, tint = NegmCrimson, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (strings.isEnglish) "Sync News & HD Photos Now" else "مزامنة الأخبار والصور عالية الدقة الآن",
                                    color = NegmCrimson,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        // Image Cache cleaner
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.CleaningServices, contentDescription = null, tint = NegmCrimson)
                                Column {
                                    Text(
                                        if (strings.isEnglish) "Image Cache Storage" else "ذاكرة الصور المؤقتة",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = if (strings.isEnglish)
                                            "Used: ${formatSizeMb(cacheSizeBytes, true)}"
                                        else
                                            "المساحة المستخدمة: ${formatSizeMb(cacheSizeBytes, false)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    onClearImageCache {
                                        cacheSizeBytes = 0L
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("clear_cache_btn")
                            ) {
                                Text(if (strings.isEnglish) "Clear Cache" else "مسح الكاش")
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.Notifications, contentDescription = null, tint = NegmCrimson)
                                Text(
                                    if (strings.isEnglish) "Breaking News Picture Alerts" else "تنبيهات الأخبار العاجلة بالصور",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            Switch(
                                checked = preferences.notificationsEnabled,
                                onCheckedChange = { enable ->
                                    if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) onToggleNotifications(true)
                                        else notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onToggleNotifications(enable)
                                    }
                                },
                                modifier = Modifier.testTag("notifications_switch")
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (strings.isEnglish) "Sections to Alert Me About" else "أقسام الإشعارات الفورية",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (strings.isEnglish)
                                    "Pick your preferred sections or leave All Sections selected."
                                else
                                    "اختر الأقسام التي تريد استلام إشعاراتها (كل الأقسام مفعلة افتراضياً).",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = preferences.notificationCategories.isEmpty(),
                                    onClick = onClearNotificationCategoryFilters,
                                    label = { Text(if (strings.isEnglish) "All Sections" else "كل الأقسام") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NegmCrimson,
                                        selectedLabelColor = NegmWhite
                                    ),
                                    modifier = Modifier.testTag("settings_notif_cat_all")
                                )
                                categories.forEach { cat ->
                                    val selected = cat.id in preferences.notificationCategories
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onToggleNotificationCategory(cat.id) },
                                        label = { Text(cat.localizedName(lang)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NegmCrimson,
                                            selectedLabelColor = NegmWhite
                                        ),
                                        modifier = Modifier.testTag("settings_notif_cat_${cat.id}")
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (strings.isEnglish) "Breaking & Pinned Only" else "العاجل والمثبت فقط",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Switch(
                                    checked = preferences.notificationBreakingOnly,
                                    onCheckedChange = onToggleNotificationBreakingOnly,
                                    modifier = Modifier.testTag("settings_notif_breaking_only_switch")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (strings.isEnglish) "Notification Sound" else "صوت التنبيه",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Switch(
                                    checked = preferences.notificationSoundEnabled,
                                    onCheckedChange = onToggleNotificationSound,
                                    modifier = Modifier.testTag("settings_notif_sound_switch")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (strings.isEnglish) "Vibration" else "الاهتزاز",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Switch(
                                    checked = preferences.notificationVibrationEnabled,
                                    onCheckedChange = onToggleNotificationVibration,
                                    modifier = Modifier.testTag("settings_notif_vibration_switch")
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onSendTestRichNotification()
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_test_rich_notif_btn")
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = NegmCrimson, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.testRichNotificationBtn, color = NegmCrimson, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                val launched = runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                    true
                                }.getOrDefault(false)
                                if (!launched) {
                                    runCatching {
                                        context.startActivity(
                                            Intent(
                                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                Uri.fromParts("package", context.packageName, null)
                                            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                                        )
                                    }
                                }
                                onAuthFeedback(
                                    if (strings.isEnglish)
                                        "Select NEGM NEWS and set battery to Unrestricted for non-stop 24/7 alerts."
                                    else
                                        "اختر NEGM NEWS ثم فعّل «غير مقيد» لضمان عدم توقف الإشعارات بالخلفية."
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_battery_optimization_btn")
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = null, tint = NegmLiveEmerald, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (strings.isEnglish)
                                    "Allow Uninterrupted Background Alerts (Battery)"
                                else
                                    "تفعيل استمرار الإشعارات بالخلفية (تخطي توفير البطارية)",
                                color = NegmLiveEmerald,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.Language, contentDescription = null, tint = NegmCrimson)
                                Text(strings.languageSectionTitle, style = MaterialTheme.typography.titleSmall)
                            }
                            Text(
                                text = if (lang == AppLanguage.EN) strings.englishOptionLabel else strings.arabicOptionLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = NegmCrimson
                            )
                        }
                    }
                }
            }

            }

            // 3A. Smart Alert Controls: Digest, Quiet Hours & Auto-Refresh
            if (matchesQuery("alert", "quiet", "digest", "refresh", "notification", "إشعارات", "تنبيهات", "هدوء", "ملخص", "تحديث")) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SettingsToggleRow(
                            title = if (strings.isEnglish) "Breaking News Digest (3+)" else "تجميع العاجل (ملخص تلقائي)",
                            subtitle = if (strings.isEnglish) "Bundle 3 or more urgent stories into one clean notification" else "دمج 3 أخبار عاجلة أو أكثر في إشعار ملخص واحد مرتب",
                            icon = Icons.Default.NotificationsActive,
                            checked = preferences.breakingDigestEnabled,
                            onCheckedChange = onToggleBreakingDigest,
                            testTag = "settings_breaking_digest_switch"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsToggleRow(
                            title = if (strings.isEnglish) "Quiet Hours (Silent Alerts)" else "ساعات الهدوء (إسكات التنبيهات ليلاً)",
                            subtitle = if (strings.isEnglish) "Silence sound & vibration during sleep hours" else "كتم الصوت والاهتزاز تلقائياً خلال الساعات المحددة",
                            icon = Icons.Default.Bedtime,
                            checked = preferences.quietHoursEnabled,
                            onCheckedChange = onToggleQuietHours,
                            testTag = "settings_quiet_hours_switch"
                        )
                        if (preferences.quietHoursEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                QuietHourStepper(
                                    label = if (strings.isEnglish) "From" else "من الساعة",
                                    hour = preferences.quietHoursStartHour,
                                    onDecrement = { onChangeQuietHoursStart((preferences.quietHoursStartHour + 23) % 24) },
                                    onIncrement = { onChangeQuietHoursStart((preferences.quietHoursStartHour + 1) % 24) },
                                    tagPrefix = "quiet_start",
                                    modifier = Modifier.weight(1f)
                                )
                                QuietHourStepper(
                                    label = if (strings.isEnglish) "To" else "إلى الساعة",
                                    hour = preferences.quietHoursEndHour,
                                    onDecrement = { onChangeQuietHoursEnd((preferences.quietHoursEndHour + 23) % 24) },
                                    onIncrement = { onChangeQuietHoursEnd((preferences.quietHoursEndHour + 1) % 24) },
                                    tagPrefix = "quiet_end",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsToggleRow(
                            title = if (strings.isEnglish) "Auto-Refresh on Launch" else "تحديث الأخبار تلقائياً عند الفتح",
                            subtitle = if (strings.isEnglish) "Fetch latest wire stories right when opening NEGM NEWS" else "جلب أحدث الأخبار فور تشغيل التطبيق",
                            icon = Icons.Default.Refresh,
                            checked = preferences.autoRefreshOnOpen,
                            onCheckedChange = onToggleAutoRefreshOnOpen,
                            testTag = "settings_auto_refresh_open_switch"
                        )
                    }
                }
            }

            }

            // 3A-FCM. Firebase Cloud Messaging (FCM) Breaking Push Control Center
            if (matchesQuery("fcm", "push", "breaking", "topic", "notification", "إشعارات", "عاجل", "مواضيع")) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.2.dp, NegmNeonCyan.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_fcm_center_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = NegmNeonCyan)
                                Column {
                                    Text(
                                        text = if (strings.isEnglish) "FCM Breaking Push Center" else "مركز إشعارات العاجل الفورية (FCM)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = if (strings.isEnglish) "Real-time cloud topics & device push token" else "اشتراك مباشر في قنوات التنبيهات السحابية ومفتاح الجهاز",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                color = if (preferences.fcmToken.isNotBlank()) NegmNeonEmerald.copy(alpha = 0.16f) else NegmNeonGold.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(
                                    0.8.dp,
                                    if (preferences.fcmToken.isNotBlank()) NegmNeonEmerald else NegmNeonGold
                                )
                            ) {
                                Text(
                                    text = if (preferences.fcmToken.isNotBlank()) {
                                        if (strings.isEnglish) "LIVE" else "متصل"
                                    } else {
                                        if (strings.isEnglish) "SYNC" else "مزامنة"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (preferences.fcmToken.isNotBlank()) NegmNeonEmerald else NegmNeonGold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val fcmTopics = listOf(
                                "breaking_news" to (if (strings.isEnglish) "Breaking News" else "الأخبار العاجلة"),
                                "all_news" to (if (strings.isEnglish) "All Headlines" else "كل الأخبار"),
                                "app_updates" to (if (strings.isEnglish) "App Updates" else "تحديثات التطبيق")
                            )
                            fcmTopics.forEach { (topicKey, topicLabel) ->
                                val subscribed = topicKey in preferences.subscribedTopics
                                FilterChip(
                                    selected = subscribed,
                                    onClick = { onToggleTopicSubscription(topicKey) },
                                    label = { Text(topicLabel, fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.testTag("fcm_topic_chip_$topicKey")
                                )
                            }
                        }

                        if (preferences.fcmToken.isNotBlank()) {
                            val preview = if (preferences.fcmToken.length > 26) {
                                "${preferences.fcmToken.take(14)}...${preferences.fcmToken.takeLast(8)}"
                            } else preferences.fcmToken
                            Text(
                                text = if (strings.isEnglish) "Device Token: $preview" else "معرّف الجهاز: $preview",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onResyncFcmTopics,
                                colors = ButtonDefaults.buttonColors(containerColor = NegmNeonCyan),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_fcm_resync_btn")
                            ) {
                                Text(
                                    text = if (strings.isEnglish) "Resync FCM" else "تحديث الاشتراك",
                                    color = Color(0xFF05070D),
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    if (preferences.fcmToken.isNotBlank()) {
                                        ShareHelper.copyPlainText(context, "FCM Token", preferences.fcmToken)
                                        onAuthFeedback(if (strings.isEnglish) "FCM token copied." else "تم نسخ مفتاح FCM للجهاز.")
                                    } else {
                                        onResyncFcmTopics()
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_fcm_copy_token_btn")
                            ) {
                                Text(
                                    text = if (strings.isEnglish) "Copy Token" else "نسخ المفتاح",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Live OS Notification Status & Sound/Quiet Hours summary
                        val sysNotifOn = remember(preferences.notificationsEnabled) {
                            NewsNotificationHelper.isSystemNotificationsEnabled(context)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = (if (sysNotifOn) NegmNeonEmerald else NegmNeonCrimson).copy(alpha = 0.14f),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(0.8.dp, if (sysNotifOn) NegmNeonEmerald else NegmNeonCrimson),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        if (!sysNotifOn) {
                                            runCatching {
                                                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                                }
                                                context.startActivity(intent)
                                            }
                                        }
                                    }
                                    .testTag("settings_fcm_os_status_pill")
                            ) {
                                Text(
                                    text = if (sysNotifOn) {
                                        if (strings.isEnglish) "OS: ALLOWED" else "النظام: مسموح"
                                    } else {
                                        if (strings.isEnglish) "OS: BLOCKED (Tap)" else "النظام: محظور (اضغط)"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (sysNotifOn) NegmNeonEmerald else NegmNeonCrimson,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                val modeText = when {
                                    preferences.quietHoursEnabled -> if (strings.isEnglish) "Quiet Hours ON" else "ساعات الهدوء مفعّلة"
                                    preferences.notificationSoundEnabled && preferences.notificationVibrationEnabled -> if (strings.isEnglish) "Sound + Vibe" else "صوت + اهتزاز"
                                    preferences.notificationSoundEnabled -> if (strings.isEnglish) "Sound Only" else "صوت فقط"
                                    preferences.notificationVibrationEnabled -> if (strings.isEnglish) "Vibe Only" else "اهتزاز فقط"
                                    else -> if (strings.isEnglish) "Silent" else "صامت"
                                }
                                Text(
                                    text = modeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onSendTestRichNotification,
                            border = BorderStroke(1.dp, NegmNeonCrimson),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_fcm_test_breaking_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = NegmNeonCrimson,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (strings.isEnglish) "Send Breaking Alert Preview" else "إرسال إشعار عاجل تجريبي الآن",
                                color = NegmNeonCrimson,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            }

            // 3A-DIAG. In-App Firebase & Google Sign-In Diagnostics Card
            if (matchesQuery("firebase", "diagnostic", "sha", "fingerprint", "google", "تشخيص", "بصمة")) {
            item {
                var diagTick by remember { mutableStateOf(0) }
                val diagReport = remember(diagTick, session?.uid) {
                    FirebaseSafe.collectDiagnostics(context)
                }
                val allOk = diagReport.firebaseAppReady && diagReport.hasWebClientId
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.2.dp,
                        if (allOk) NegmNeonEmerald.copy(alpha = 0.65f) else NegmNeonCrimson.copy(alpha = 0.78f)
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_firebase_diagnostics_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VerifiedUser,
                                    contentDescription = null,
                                    tint = if (allOk) NegmNeonEmerald else NegmNeonCrimson
                                )
                                Column {
                                    Text(
                                        text = if (strings.isEnglish) "Firebase & Sign-In Diagnostics" else "تشخيص Firebase وتسجيل دخول Google",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = if (strings.isEnglish) "Live health check for cloud auth & build keys" else "فحص مباشر لحالة الاتصال السحابي ومفاتيح التطبيق",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                color = (if (allOk) NegmNeonEmerald else NegmNeonCrimson).copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = if (allOk) {
                                        if (strings.isEnglish) "HEALTHY" else "سليم"
                                    } else {
                                        if (strings.isEnglish) "CHECK" else "تحقق"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (allOk) NegmNeonEmerald else NegmNeonCrimson,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val checkItems = listOf(
                                Triple(
                                    if (strings.isEnglish) "FirebaseApp" else "تهيئة FirebaseApp",
                                    diagReport.firebaseAppReady,
                                    if (diagReport.firebaseAppReady) diagReport.projectId.ifBlank { "OK" } else "Missing"
                                ),
                                Triple(
                                    if (strings.isEnglish) "Google Web Client ID" else "معرّف Google OAuth",
                                    diagReport.hasWebClientId,
                                    if (diagReport.hasWebClientId) "OK" else "Missing"
                                ),
                                Triple(
                                    if (strings.isEnglish) "Auth Session" else "جلسة الحساب",
                                    diagReport.authSignedIn,
                                    if (diagReport.authSignedIn) diagReport.authEmail.ifBlank { "Active" } else (if (strings.isEnglish) "Guest" else "زائر")
                                ),
                                Triple(
                                    if (strings.isEnglish) "Signing SHA-1" else "بصمة التوقيع SHA-1",
                                    diagReport.activeSha1.isNotBlank(),
                                    if (diagReport.activeSha1.length > 14) "${diagReport.activeSha1.take(8)}...${diagReport.activeSha1.takeLast(6)}" else diagReport.activeSha1.ifBlank { "N/A" }
                                )
                            )
                            checkItems.forEach { (label, ok, detail) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "• $label",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = detail,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (ok) NegmNeonEmerald else NegmNeonGold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (diagReport.lastError.isNotBlank()) {
                            Surface(
                                color = NegmNeonCrimson.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(0.8.dp, NegmNeonCrimson.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = diagReport.lastError,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NegmNeonCrimson,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    diagTick += 1
                                    val fresh = FirebaseSafe.collectDiagnostics(context)
                                    onAuthFeedback(
                                        if (fresh.firebaseAppReady && fresh.hasWebClientId) {
                                            if (strings.isEnglish) "Firebase & Auth check passed!" else "فحص Firebase وتسجيل الدخول سليم بالكامل!"
                                        } else {
                                            fresh.lastError.ifBlank {
                                                if (strings.isEnglish) "Check incomplete Firebase config." else "يوجد نقص في مفاتيح تهيئة Firebase."
                                            }
                                        }
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = if (allOk) NegmNeonEmerald else NegmNeonCrimson),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_diag_retry_btn")
                            ) {
                                Text(
                                    text = if (strings.isEnglish) "Re-Check" else "إعادة الفحص",
                                    color = Color(0xFF05070D),
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    ShareHelper.copyPlainText(
                                        context,
                                        "NEGM Diagnostics",
                                        diagReport.toSummaryText(strings.isEnglish)
                                    )
                                    onAuthFeedback(if (strings.isEnglish) "Diagnostics report copied." else "تم نسخ تقرير التشخيص.")
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_diag_copy_btn")
                            ) {
                                Text(
                                    text = if (strings.isEnglish) "Copy Report" else "نسخ التقرير",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }

                        if (!diagReport.authSignedIn) {
                            OutlinedButton(
                                onClick = {
                                    GoogleAuthManager.signInWithGoogleWebOAuth(
                                        context = context,
                                        scope = scope,
                                        onAuthSuccess = {
                                            diagTick += 1
                                            onAuthFeedback(if (strings.isEnglish) "Signed in via Google!" else "تم تسجيل الدخول عبر Google بنجاح!")
                                        },
                                        onAuthError = { msg -> onAuthFeedback(msg) },
                                        onAuthCancelled = { msg -> if (!msg.isNullOrBlank()) onAuthFeedback(msg) }
                                    )
                                },
                                border = BorderStroke(1.dp, NegmNeonGold.copy(alpha = 0.75f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_diag_web_oauth_btn")
                            ) {
                                Text(
                                    text = if (strings.isEnglish) "Open Google Browser Sign-In Fallback" else "الدخول البديل عبر متصفح Google",
                                    color = NegmNeonGold,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            }

            // 3B. Home Screen Live Broadcast Clock & Breaking Ticker Widget
            if (matchesQuery("widget", "clock", "ticker", "ويدجت", "ساعة", "شريط")) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, NegmCrimson.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Widgets, contentDescription = null, tint = NegmCrimson)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (strings.isEnglish)
                                        "Home Screen Live News & Clock Widget"
                                    else
                                        "أيقونة البث الإخباري المباشر على الخلفية (Widget)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (strings.isEnglish)
                                        "Displays a live clock, latest breaking headline, and scrolling urgent ticker directly on your wallpaper."
                                    else
                                        "تعرض الساعة مع آخر خبر عاجل وشريط أخبار متحرك مباشرة على خلفية الهاتف مثل أيقونة الساعة.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Button(
                            onClick = {
                                NegmLiveNewsWidgetProvider.updateAllWidgets(context)
                                val pinned = NegmLiveNewsWidgetProvider.requestPinLiveNewsWidget(context)
                                onAuthFeedback(
                                    if (pinned) {
                                        if (strings.isEnglish)
                                            "Confirm adding the NEGM NEWS live widget to your home screen."
                                        else
                                            "أكّد إضافة أيقونة البث الإخباري المباشر إلى الشاشة الرئيسية."
                                    } else {
                                        if (strings.isEnglish)
                                            "Long-press your home screen -> Widgets -> choose NEGM NEWS to place the live clock & ticker widget."
                                        else
                                            "اضغط مطولاً على خلفية الشاشة الرئيسية -> الأدوات (Widgets) -> اختر NEGM NEWS لإضافة أيقونة البث المباشر والساعة."
                                    }
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_pin_widget_btn")
                        ) {
                            Icon(Icons.Default.Widgets, contentDescription = null, tint = NegmWhite, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (strings.isEnglish)
                                    "Add Live News Widget to Home Screen"
                                else
                                    "إضافة أيقونة البث المباشر للشاشة الرئيسية",
                                color = NegmWhite,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (strings.isEnglish) "Show Live Clock on Widget" else "إظهار الساعة الحية داخل الودجت",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Switch(
                                checked = preferences.widgetShowClock,
                                onCheckedChange = onToggleWidgetShowClock,
                                modifier = Modifier.testTag("settings_widget_clock_switch")
                            )
                        }
                    }
                }
            }

            }

            // 3C. Printing, Reading Controls & Rich Experience Preferences
            if (matchesQuery("print", "reading", "language", "طباعة", "لغة", "قراءة", "عربي", "إنجليزي")) {
            item {
                SectionHeaderRow(
                    title = if (strings.isEnglish) "Printing & Reading Preferences" else "الطباعة وتخصيص القراءة المتقدم"
                )
                Spacer(Modifier.height(6.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingsToggleRow(
                            title = if (strings.isEnglish) "Enable Article Printing" else "تفعيل زر طباعة الأخبار",
                            subtitle = if (strings.isEnglish) "Show the Print button inside news articles" else "إظهار زر الطباعة مباشرة داخل أي خبر لطباعته أو حفظه PDF",
                            icon = Icons.Default.Print,
                            checked = preferences.printingEnabled,
                            onCheckedChange = onTogglePrintingEnabled,
                            testTag = "settings_printing_switch"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsToggleRow(
                            title = if (strings.isEnglish) "Compact News Cards" else "عرض الأخبار المضغوط",
                            subtitle = if (strings.isEnglish) "Show more headlines per screen" else "عرض عدد أكبر من العناوين في الشاشة الواحدة",
                            icon = Icons.Default.Article,
                            checked = preferences.compactFeedMode,
                            onCheckedChange = onToggleCompactFeedMode,
                            testTag = "settings_compact_feed_switch"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsToggleRow(
                            title = if (strings.isEnglish) "Show Reading Time Badge" else "إظهار مدة القراءة المتوقعة",
                            subtitle = if (strings.isEnglish) "Display estimated minutes inside articles" else "عرض عدد الدقائق المتوقعة لقراءة الخبر",
                            icon = Icons.Default.Schedule,
                            checked = preferences.showReadingTime,
                            onCheckedChange = onToggleShowReadingTime,
                            testTag = "settings_reading_time_switch"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsToggleRow(
                            title = if (strings.isEnglish) "Keep Screen On While Reading" else "إبقاء الشاشة مضاءة أثناء القراءة",
                            subtitle = if (strings.isEnglish) "Prevent screen sleep on long stories" else "منع انطفاء الشاشة تلقائياً أثناء قراءة التقارير الطويلة",
                            icon = Icons.Default.ScreenLockPortrait,
                            checked = preferences.keepScreenOnReading,
                            onCheckedChange = onToggleKeepScreenOnReading,
                            testTag = "settings_keep_screen_on_switch"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsToggleRow(
                            title = if (strings.isEnglish) "Data Saver Mode" else "توفير الإنترنت والبيانات",
                            subtitle = if (strings.isEnglish) "Reduce image size and disable autoplay videos" else "خفض حجم الصور وإيقاف التشغيل التلقائي للفيديو لتوفير الباقة",
                            icon = Icons.Default.HighQuality,
                            checked = preferences.dataSaverEnabled,
                            onCheckedChange = onToggleDataSaver,
                            testTag = "settings_data_saver_switch"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsToggleRow(
                            title = if (strings.isEnglish) "Autoplay Muted Commercial Banner" else "تشغيل الفيديو تلقائياً",
                            subtitle = if (strings.isEnglish) "Loop the 100M+ channel video silently" else "تشغيل بانر الفيديو تلقائياً بدون صوت",
                            icon = Icons.Default.Campaign,
                            checked = preferences.autoPlayCommercialBanner,
                            onCheckedChange = onToggleAutoPlayCommercialBanner,
                            testTag = "settings_autoplay_banner_switch"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsToggleRow(
                            title = if (strings.isEnglish) "Confirm External Links" else "تأكيد قبل فتح الروابط الخارجية",
                            subtitle = if (strings.isEnglish) "Extra safety prompt before leaving the app" else "تفعيل التنبيه قبل الانتقال لمصادر خارج التطبيق",
                            icon = Icons.Default.OpenInBrowser,
                            checked = preferences.confirmExternalLinks,
                            onCheckedChange = onToggleConfirmExternalLinks,
                            testTag = "settings_confirm_links_switch"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.Speed, contentDescription = null, tint = NegmCrimson)
                                Text(
                                    text = if (strings.isEnglish) "Default Audio Briefing Speed" else "سرعة النشرة الصوتية الافتراضية",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(1.0f to "1.0x", 1.25f to "1.25x", 1.5f to "1.5x").forEach { (rate, label) ->
                                    FilterChip(
                                        selected = kotlin.math.abs(preferences.defaultSpeechRate - rate) < 0.05f,
                                        onClick = { onSelectDefaultSpeechRate(rate) },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NegmCrimson,
                                            selectedLabelColor = NegmWhite
                                        ),
                                        modifier = Modifier.testTag("settings_speech_rate_$label")
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        OutlinedButton(
                            onClick = onResetDefaults,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_reset_defaults_btn")
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, tint = NegmCrimson, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (strings.isEnglish) "Reset Preferences to Defaults" else "استعادة الإعدادات الافتراضية",
                                color = NegmCrimson,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Advanced Typography, Layouts, Surfaces, Digests, Cache, Biometric Lock, Devices, Export & Diagnostics (Batches 1–6)
            item(key = "settings_advanced_power_panels") {
                val extrasStore = remember(context) { com.example.data.local.NegmLocalExtrasStore(context) }
                val prefsStore = remember(context) { com.example.data.local.PreferencesStore(context) }
                com.example.ui.components.AdvancedSettingsPanels(
                    prefs = preferences,
                    prefsStore = prefsStore,
                    extrasStore = extrasStore,
                    articles = publishedNewsForTools,
                    isOwnerStaff = session.canPublishAsOwner(),
                    onOpenMyFeed = onOpenMyFeed,
                    onOpenServices = onOpenServices,
                    onOpenInbox = onOpenInbox,
                    onOpenArchive = onOpenArchive,
                    onOpenEditorialPolicy = onOpenEditorialPolicy
                )
            }

            }

            // 3D. Home Screen Wallpaper Shortcuts Hub
            if (matchesQuery("shortcut", "wallpaper", "اختصار", "شاشة")) {
            item {
                SectionHeaderRow(
                    title = if (strings.isEnglish) "Wallpaper Quick Shortcuts" else "اختصارات الخلفية السريعة"
                )
                Spacer(Modifier.height(6.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (strings.isEnglish)
                                "Pin direct NEGM NEWS shortcuts onto your phone wallpaper with one tap."
                            else
                                "أضف اختصارات مباشرة لأقسام نجم نيوز وشريط العاجل والبث والأدوات على خلفية هاتفك بضغطة واحدة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val pinItems = listOf(
                            Triple("breaking", if (strings.isEnglish) "Breaking" else "شريط العاجل", "negmnews://breaking"),
                            Triple("live", if (strings.isEnglish) "Live TV 24/7" else "البث المباشر", "negmnews://live"),
                            Triple("today", if (strings.isEnglish) "Top 50 Today" else "أخبار اليوم", "negmnews://today"),
                            Triple("channel", if (strings.isEnglish) "Channel 100M+" else "القناة التجارية", "negmnews://channel"),
                            Triple("studio", if (strings.isEnglish) "15s & Invoices" else "الاستوديو والفواتير", "negmnews://studio")
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pinItems.forEach { (id, label, uriStr) ->
                                OutlinedButton(
                                    onClick = {
                                        val ok = ShortcutPinHelper.pinSectionShortcut(
                                            context = context,
                                            shortcutId = id,
                                            shortLabel = label,
                                            longLabel = "NEGM NEWS • $label",
                                            deepLinkUri = uriStr
                                        )
                                        onAuthFeedback(
                                            if (ok) {
                                                if (strings.isEnglish) "Confirm pinning '$label' shortcut to home screen."
                                                else "أكّد إضافة اختصار «$label» إلى شاشة هاتفك."
                                            } else {
                                                if (strings.isEnglish) "Launcher does not support shortcut pinning on this device."
                                                else "المشغل الحالي لا يدعم تثبيت الاختصارات تلقائياً."
                                            }
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("settings_pin_shortcut_$id")
                                ) {
                                    Icon(Icons.Default.PushPin, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(label, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            }

            // 3E. Dedicated Standalone Official Facebook Page Section
            if (matchesQuery("facebook", "social", "فيسبوك", "صفحة", "تواصل")) {
            item {
                val neonOn = LocalNeonEffectsEnabled.current
                val fbAccent = if (neonOn) NegmNeonFacebook else NegmFacebookBlue
                val fbUriHandler = LocalUriHandler.current
                SectionHeaderRow(
                    title = if (strings.isEnglish) "Official Facebook Page" else "صفحة فيسبوك الرسمية",
                    badge = "LIVE PAGE"
                )
                Spacer(Modifier.height(6.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(if (neonOn) 1.5.dp else 1.dp, fbAccent.copy(alpha = if (neonOn) 0.9f else 0.55f)),
                    shape = RoundedCornerShape(18.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (neonOn) 6.dp else 1.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_facebook_page_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                androidx.compose.ui.graphics.Brush.horizontalGradient(
                                    listOf(fbAccent.copy(alpha = 0.16f), Color.Transparent)
                                )
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                color = fbAccent,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "f",
                                        color = NegmWhite,
                                        fontSize = 30.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = if (strings.isEnglish) "NEGM NEWS • Official Page" else "نجم نيوز • الصفحة الرسمية",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = strings.verifiedOwnerTag,
                                        tint = fbAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = OFFICIAL_FACEBOOK_HANDLE,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = fbAccent,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (strings.isEnglish)
                                        "Instant breaking reels, live news broadcasts & direct reader updates"
                                    else
                                        "بث الأخبار العاجلة، الريلز اليومية، والتغطيات الحصرية لحظة بلحظة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { runCatching { fbUriHandler.openUri(OFFICIAL_FACEBOOK_URL) } },
                                colors = ButtonDefaults.buttonColors(containerColor = fbAccent),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_open_facebook_page_btn")
                            ) {
                                Icon(Icons.Default.OpenInBrowser, contentDescription = null, tint = NegmWhite, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (strings.isEnglish) "Visit Facebook Page" else "فتح صفحة فيسبوك",
                                    color = NegmWhite,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    ShareHelper.copyPlainText(context, "NEGM NEWS Facebook", OFFICIAL_FACEBOOK_URL)
                                    onAuthFeedback(
                                        if (strings.isEnglish) "Facebook page link copied" else "تم نسخ رابط صفحة فيسبوك الرسمية"
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_copy_facebook_link_btn")
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = if (strings.isEnglish) "Copy link" else "نسخ الرابط", tint = fbAccent, modifier = Modifier.size(18.dp))
                            }
                            OutlinedButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "تابع صفحة نجم نيوز الرسمية على فيسبوك:\n$OFFICIAL_FACEBOOK_URL")
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(shareIntent, "NEGM NEWS Facebook"))
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_share_facebook_btn")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = strings.share, tint = fbAccent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            }

            // 3F. Commercial Channel (100M+) & Studio Tools Entry Cards
            if (matchesQuery("studio", "commercial", "استوديو", "إعلانات", "تجاري")) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, NegmGold.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        SettingsLinkRow(
                            title = if (strings.isEnglish) "NEGM NEWS Commercial Channel (100M+)" else "القناة التجارية الموثقة (100M+ متابع)",
                            icon = Icons.Default.Campaign
                        ) { onNavigate(NegmRoutes.COMMERCIAL_PROFILE) }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsLinkRow(
                            title = if (strings.isEnglish) "15s Video Splitter & Invoice Registry" else "تقسيم الفيديو 15ث وسجل الفواتير",
                            icon = Icons.Default.MovieCreation
                        ) { onNavigate(NegmRoutes.STUDIO_TOOLS) }
                    }
                }
            }

            }

            // 4. Favorite Categories
            if (matchesQuery("category", "section", "favorite", "أقسام", "مفضلة", "ترتيب", "إخفاء")) {
            item {
                SectionHeaderRow(
                    title = if (strings.isEnglish) "Favorite Sections" else "الأقسام المفضلة"
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val selected = preferences.favoriteCategories.contains(cat.id)
                        FilterChip(
                            selected = selected,
                            onClick = { onToggleFavoriteCategory(cat.id) },
                            label = { Text(cat.localizedName(lang)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NegmCrimson,
                                selectedLabelColor = NegmWhite
                            )
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                SectionHeaderRow(
                    title = if (strings.isEnglish) "Hidden Sections" else "إخفاء أقسام من الرئيسية",
                    badge = if (preferences.hiddenCategories.isNotEmpty()) "${preferences.hiddenCategories.size}" else null
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (strings.isEnglish) "Tap a section to hide it from your Home feed and desk blocks." else "اضغط على أي قسم لإخفائه مؤقتاً من الرئيسية وأقسام التصفح.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val isHidden = preferences.hiddenCategories.contains(cat.id)
                        FilterChip(
                            selected = isHidden,
                            onClick = { onToggleHiddenCategory(cat.id) },
                            label = { Text(if (isHidden) "✕ ${cat.localizedName(lang)}" else cat.localizedName(lang)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            modifier = Modifier.testTag("settings_hide_cat_${cat.id}")
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                SectionHeaderRow(
                    title = if (strings.isEnglish) "Section Order" else "ترتيب الأقسام في الرئيسية"
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (strings.isEnglish) "Reorder how sections appear in the Home strip and desk blocks." else "رتّب ظهور الأقسام في شريط الرئيسية وبلوكات الأقسام.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                val orderedCats = remember(categories, preferences.categoryOrderCsv) {
                    val idxMap = preferences.categoryOrderCsv.split(",")
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .withIndex()
                        .associate { it.value to it.index }
                    categories.sortedBy { idxMap[it.id] ?: Int.MAX_VALUE }
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        orderedCats.forEachIndexed { index, cat ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${index + 1}. ${cat.localizedName(lang)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (cat.id in preferences.hiddenCategories) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    androidx.compose.material3.IconButton(
                                        onClick = {
                                            if (index > 0) {
                                                val ids = orderedCats.map { it.id }.toMutableList()
                                                val tmp = ids[index - 1]
                                                ids[index - 1] = ids[index]
                                                ids[index] = tmp
                                                onSetCategoryOrder(ids)
                                            }
                                        },
                                        enabled = index > 0,
                                        modifier = Modifier.testTag("settings_cat_order_up_${cat.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowUp,
                                            contentDescription = if (strings.isEnglish) "Move ${cat.localizedName(lang)} up" else "تقديم قسم ${cat.localizedName(lang)}"
                                        )
                                    }
                                    androidx.compose.material3.IconButton(
                                        onClick = {
                                            if (index < orderedCats.lastIndex) {
                                                val ids = orderedCats.map { it.id }.toMutableList()
                                                val tmp = ids[index + 1]
                                                ids[index + 1] = ids[index]
                                                ids[index] = tmp
                                                onSetCategoryOrder(ids)
                                            }
                                        },
                                        enabled = index < orderedCats.lastIndex,
                                        modifier = Modifier.testTag("settings_cat_order_down_${cat.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = if (strings.isEnglish) "Move ${cat.localizedName(lang)} down" else "تأخير قسم ${cat.localizedName(lang)}"
                                        )
                                    }
                                }
                            }
                            if (index < orderedCats.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                            }
                        }
                    }
                }
            }

            }

            // 5. About, Share, Contact, Legal, Version
            if (matchesQuery("about", "contact", "privacy", "policy", "version", "bug", "من نحن", "تواصل", "خصوصية", "إصدار", "خطأ", "سياسة")) {
            item {
                SectionHeaderRow(
                    title = if (strings.isEnglish) "About NEGM NEWS, Support & Legal" else "عن نجم نيوز والدعم والقانونية"
                )
                Spacer(Modifier.height(6.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column {
                        SettingsLinkRow(strings.notificationsTitle, Icons.Default.Notifications) {
                            onNavigate(NegmRoutes.NOTIFICATIONS)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsLinkRow(
                            if (strings.isEnglish) "Share NEGM NEWS App" else "مشاركة تطبيق NEGM NEWS",
                            Icons.Default.Share
                        ) {
                            ShareHelper.shareSiteWithBrandPoster(context, strings.isEnglish, scope)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        val settingsUriHandler = LocalUriHandler.current
                        SettingsLinkRow(
                            if (strings.isEnglish) "Official Facebook Page ($OFFICIAL_FACEBOOK_HANDLE)" else "صفحة فيسبوك الرسمية ($OFFICIAL_FACEBOOK_HANDLE)",
                            Icons.Default.OpenInBrowser
                        ) {
                            runCatching { settingsUriHandler.openUri(OFFICIAL_FACEBOOK_URL) }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsLinkRow(strings.aboutTitle, Icons.Default.Info) {
                            onNavigate(NegmRoutes.ABOUT)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsLinkRow("${strings.contactTitle} ($OWNER_EMAIL)", Icons.Default.Mail) {
                            onNavigate(NegmRoutes.CONTACT)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsLinkRow(
                            if (strings.isEnglish) "Report a Bug or Issue" else "الإبلاغ عن خطأ أو مشكلة",
                            Icons.Default.BugReport
                        ) {
                            onNavigate(NegmRoutes.CONTACT)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsLinkRow(strings.privacyTitle, Icons.Default.Policy) {
                            onNavigate(NegmRoutes.PRIVACY)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsLinkRow(strings.termsTitle, Icons.Default.VerifiedUser) {
                            onNavigate(NegmRoutes.TERMS)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(if (strings.isEnglish) "App Version" else "إصدار التطبيق", style = MaterialTheme.typography.bodyMedium)
                            Text("v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.labelLarge, color = NegmCrimson)
                        }
                        if (appSettings.hasNewerUpdate(BuildConfig.VERSION_CODE)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(NegmLiveEmerald.copy(alpha = 0.08f))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.img_negm_official_logo),
                                        contentDescription = "NEGM NEWS",
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (strings.isEnglish)
                                                "Update Available • v${appSettings.latestAppVersionName}"
                                            else
                                                "تحديث جديد متاح • الإصدار v${appSettings.latestAppVersionName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = NegmLiveEmerald
                                        )
                                        if (appSettings.latestAppUpdateNotes.isNotBlank()) {
                                            Text(
                                                text = appSettings.latestAppUpdateNotes,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                Button(
                                    onClick = { onDownloadAppUpdate(appSettings.latestAppDownloadUrl) },
                                    colors = ButtonDefaults.buttonColors(containerColor = NegmLiveEmerald),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_download_update_btn")
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, tint = NegmWhite, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (strings.isEnglish) "Download Update" else "تنزيل التحديث الآن",
                                        color = NegmWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

private fun formatSizeMb(bytes: Long, isEnglish: Boolean): String {
    val unit = if (isEnglish) "MB" else "ميجابايت"
    if (bytes <= 0L) return "0.0 $unit"
    val mb = bytes / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f %s", mb, unit)
}

@Composable
private fun SettingsLinkRow(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(icon, contentDescription = null, tint = NegmCrimson)
            Text(title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(icon, contentDescription = null, tint = NegmCrimson)
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun OwnerStatusBadge(
    label: String,
    accent: Color
) {
    Surface(
        color = accent.copy(alpha = 0.16f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.9.dp, accent.copy(alpha = 0.65f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = accent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun QuietHourStepper(
    label: String,
    hour: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                androidx.compose.material3.IconButton(
                    onClick = onDecrement,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("${tagPrefix}_dec_btn")
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease hour")
                }
                Text(
                    text = String.format(Locale.US, "%02d:00", hour),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                androidx.compose.material3.IconButton(
                    onClick = onIncrement,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("${tagPrefix}_inc_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Increase hour")
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(
    session: AuthUserSession?,
    bookmarksCount: Int,
    preferences: UserPreferences,
    onSignOut: () -> Unit,
    onNavigateToAdmin: () -> Unit,
    onNavigateToBookmarks: () -> Unit,
    onNavigateToSettings: () -> Unit,
    userProfile: UserProfile? = null,
    myUpgradeRequest: UpgradeRequest? = null,
    onSaveProfile: (String, String, String?) -> Unit = { _, _, _ -> },
    onSubmitUpgradeRequest: (String, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onFeedback: (String) -> Unit = {},
    autoPlayCommercialBanner: Boolean = true,
    onNavigateToCommercialChannel: () -> Unit = {},
    onNavigateToStudioTools: () -> Unit = {},
    onNavigateToApiPortal: () -> Unit = {},
    onToggleNeonEffects: (Boolean) -> Unit = {},
    onToggleNotifications: (Boolean) -> Unit = {},
    onToggleDarkTheme: (Boolean) -> Unit = {},
    onNavigateToBreaking: () -> Unit = {},
    onNavigateToLive: () -> Unit = {},
    onNavigateToReels: () -> Unit = {}
) {
    val strings = LocalNegmStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MutedCommercialVideoBannerCard(
                autoPlay = autoPlayCommercialBanner,
                isEnglish = strings.isEnglish
            )

            // 360° Neon User Command Dashboard
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.2.dp, NegmNeonCyan.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_reader_dashboard_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (strings.isEnglish) "⚡ Personal Control Panel" else "⚡ لوحة تحكم المستخدم السريعة",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = NegmNeonCyan
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProfileStatMiniCard(
                            value = bookmarksCount.toString(),
                            label = if (strings.isEnglish) "Saved" else "محفوظة",
                            accent = NegmNeonCrimson,
                            modifier = Modifier.weight(1f)
                        )
                        ProfileStatMiniCard(
                            value = preferences.favoriteCategories.size.toString(),
                            label = if (strings.isEnglish) "Sections" else "أقسامي",
                            accent = NegmNeonGold,
                            modifier = Modifier.weight(1f)
                        )
                        ProfileStatMiniCard(
                            value = preferences.subscribedTopics.size.toString(),
                            label = if (strings.isEnglish) "FCM" else "تنبيهات",
                            accent = NegmNeonEmerald,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = onNavigateToBreaking,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_quick_breaking_btn")
                        ) {
                            Text(if (strings.isEnglish) "Urgent" else "عاجل", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onNavigateToLive,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_quick_live_btn")
                        ) {
                            Text(if (strings.isEnglish) "Live" else "مباشر", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onNavigateToBookmarks,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_quick_bookmarks_btn")
                        ) {
                            Text(if (strings.isEnglish) "Saved" else "حفظ", maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                    Button(
                        onClick = onNavigateToReels,
                        colors = ButtonDefaults.buttonColors(containerColor = NegmNeonCyan),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_quick_reels_btn")
                    ) {
                        Text(
                            text = if (strings.isEnglish) "⚡ Launch Breaking News Reels" else "⚡ فتح ريلز الأخبار العاجلة (سحب عمودي)",
                            color = Color(0xFF05070D),
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsToggleRow(
                        title = if (strings.isEnglish) "Neon Glow Lighting" else "أنوار النيون الاحترافية",
                        subtitle = if (strings.isEnglish) "Toggle glowing newsroom borders" else "تشغيل أو إيقاف الإضاءة النيونية",
                        icon = Icons.Default.Bolt,
                        checked = preferences.neonEffectsEnabled,
                        onCheckedChange = onToggleNeonEffects,
                        testTag = "profile_quick_neon_switch"
                    )
                    SettingsToggleRow(
                        title = if (strings.isEnglish) "Breaking Push Alerts (FCM)" else "إشعارات العاجل الفورية (FCM)",
                        subtitle = if (strings.isEnglish) "Instant urgent alerts on your phone" else "تصلك التنبيهات العاجلة فوراً",
                        icon = Icons.Default.NotificationsActive,
                        checked = preferences.notificationsEnabled,
                        onCheckedChange = onToggleNotifications,
                        testTag = "profile_quick_push_switch"
                    )
                    SettingsToggleRow(
                        title = if (strings.isEnglish) "Dark Broadcast Mode" else "الوضع الليلي الإخباري",
                        subtitle = if (strings.isEnglish) "Deep obsidian reading comfort" else "راحة بصرية فائقة مع خلفية داكنة",
                        icon = Icons.Default.DarkMode,
                        checked = preferences.darkTheme,
                        onCheckedChange = onToggleDarkTheme,
                        testTag = "profile_quick_dark_switch"
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onNavigateToCommercialChannel,
                    colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_open_commercial_btn")
                ) {
                    Text(
                        text = if (strings.isEnglish) "Channel 100M+" else "القناة التجارية 100M+",
                        color = NegmWhite,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onNavigateToStudioTools,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_open_studio_tools_btn")
                ) {
                    Text(
                        text = if (strings.isEnglish) "15s & Invoices" else "15ث والفواتير",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            OutlinedButton(
                onClick = onNavigateToApiPortal,
                border = BorderStroke(1.2.dp, NegmNeonCyan.copy(alpha = 0.72f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_open_negm_api_btn")
            ) {
                Icon(Icons.Default.Code, contentDescription = null, tint = NegmNeonCyan, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (strings.isEnglish) "Free NEGM_NES News API (Watermarked)" else "مفتاح NEGM_NES API المجاني لنقل الأخبار المختومة",
                    color = NegmNeonCyan,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (session == null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NegmBrandLogo()
                        Text(
                            if (strings.isEnglish) "Browsing as Guest" else "أنت تتصفح كزائر حالياً",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (strings.isEnglish)
                                "Go to Settings to sign in with Google or create an optional reader account."
                            else
                                "انتقل إلى الإعدادات لتسجيل الدخول بحساب Google لرفع شعارك الخاص، تعديل ملفك، أو طلب ترقية لحسابك.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(
                            onClick = onNavigateToSettings,
                            colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson)
                        ) {
                            Text(
                                if (strings.isEnglish) "Open Settings & Sign In" else "فتح الإعدادات وتسجيل الدخول",
                                color = NegmWhite
                            )
                        }
                    }
                }
            } else {
                val isOwner = session.canPublishAsOwner()
                var displayNameDraft by remember(session.uid, userProfile?.displayName) {
                    mutableStateOf(
                        userProfile?.displayName?.takeIf { it.isNotBlank() } ?: session.displayName
                    )
                }
                var bioDraft by remember(session.uid, userProfile?.bio) {
                    mutableStateOf(userProfile?.bio.orEmpty())
                }
                var customAvatarDraft by remember(session.uid, userProfile?.customAvatarDataUrl) {
                    mutableStateOf<String?>(null)
                }
                var isProcessingAvatar by remember { mutableStateOf(false) }

                val effectiveAvatarDataUrl = customAvatarDraft ?: userProfile?.customAvatarDataUrl.orEmpty()
                val effectivePhotoUrl = userProfile?.photoUrl?.takeIf { it.isNotBlank() } ?: session.photoUrl

                val avatarPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia()
                ) { uri ->
                    if (uri == null) return@rememberLauncherForActivityResult
                    isProcessingAvatar = true
                    scope.launch {
                        val compressed = compressProfileAvatarToDataUrl(context, uri)
                        isProcessingAvatar = false
                        if (compressed != null) {
                            customAvatarDraft = compressed
                            onFeedback(
                                if (strings.isEnglish) "Custom logo prepared — tap Save Profile."
                                else "تم تجهيز الشعار الشخصي — اضغط حفظ التعديلات لاعتماده."
                            )
                        } else {
                            onFeedback(
                                if (strings.isEnglish) "Could not read selected image."
                                else "تعذّر قراءة الصورة المختارة."
                            )
                        }
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("profile_header_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            NegmUserAvatar(
                                photoUrl = effectivePhotoUrl,
                                customAvatarDataUrl = effectiveAvatarDataUrl,
                                displayName = displayNameDraft,
                                size = 92.dp,
                                cornerRadius = 22.dp,
                                borderColor = if (isOwner) NegmLiveEmerald else NegmGold,
                                isOwnerHighlight = isOwner
                            )
                            Surface(
                                color = NegmCrimson,
                                shape = CircleShape,
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .size(34.dp)
                                    .clickable(enabled = !isProcessingAvatar) {
                                        avatarPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                    .testTag("profile_pick_logo_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isProcessingAvatar) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            color = NegmWhite,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.PhotoCamera,
                                            contentDescription = if (strings.isEnglish) "Upload custom logo" else "رفع صورة أو شعار مخصص",
                                            tint = NegmWhite,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    avatarPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("profile_upload_logo_text_btn")
                            ) {
                                Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (strings.isEnglish) "Upload Logo / Photo" else "إضافة صورة / لوجو")
                            }
                            if (effectiveAvatarDataUrl.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { customAvatarDraft = "" },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("profile_clear_logo_btn")
                                ) {
                                    Text(if (strings.isEnglish) "Reset" else "استعادة")
                                }
                            }
                        }

                        Text(displayNameDraft, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(session.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        val verifiedBadge = userProfile?.verifiedRoleBadge.orEmpty()
                        val roleText = when {
                            isOwner -> if (strings.isEnglish) "Role: Platform Owner (Full Publishing)" else "الصلاحية: مالك المنصة (نشر وإدارة كاملة)"
                            verifiedBadge == "editor" -> if (strings.isEnglish) "Verified Badge: News Editor ✓" else "شارة موثقة: محرر أخبار معتمد ✓"
                            verifiedBadge == "moderator" -> if (strings.isEnglish) "Verified Badge: Moderator ✓" else "شارة موثقة: مشرف معتمد ✓"
                            verifiedBadge == "reporter" -> if (strings.isEnglish) "Verified Badge: Field Reporter ✓" else "شارة موثقة: مراسل صحفي معتمد ✓"
                            else -> if (strings.isEnglish) "Role: Verified Reader Account" else "الصلاحية: حساب قارئ موثق"
                        }
                        Surface(
                            color = (if (isOwner || verifiedBadge.isNotBlank()) NegmLiveEmerald else NegmCrimson).copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = roleText,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isOwner || verifiedBadge.isNotBlank()) NegmLiveEmerald else NegmCrimson,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Edit Display Name, Bio & Custom Logo Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeaderRow(
                            title = if (strings.isEnglish) "Customize Profile & Logo" else "تخصيص الاسم واللوجو والنبذة"
                        )
                        OutlinedTextField(
                            value = displayNameDraft,
                            onValueChange = { displayNameDraft = it.take(100) },
                            label = { Text(if (strings.isEnglish) "Display Name" else "الاسم الظاهر") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_display_name_input")
                        )
                        OutlinedTextField(
                            value = bioDraft,
                            onValueChange = { bioDraft = it.take(300) },
                            label = { Text(if (strings.isEnglish) "Editorial / Reader Bio" else "نبذة تعريفية عنك أو تخصصك الإخباري") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_bio_input")
                        )
                        Button(
                            onClick = {
                                onSaveProfile(displayNameDraft, bioDraft, customAvatarDraft)
                                customAvatarDraft = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_save_btn")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NegmWhite, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (strings.isEnglish) "Save Profile & Logo" else "حفظ الملف الشخصي والشعار",
                                color = NegmWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onNavigateToBookmarks),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text("$bookmarksCount", style = MaterialTheme.typography.headlineSmall, color = NegmCrimson, fontWeight = FontWeight.Bold)
                            Text(strings.bookmarksTitle, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text("${preferences.favoriteCategories.size}", style = MaterialTheme.typography.headlineSmall, color = NegmCrimson, fontWeight = FontWeight.Bold)
                            Text(if (strings.isEnglish) "Favorite Sections" else "الأقسام المفضلة", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                // Role Upgrade Request Workflow (for non-owner accounts; owner reviews in AdminDashboard)
                if (!isOwner) {
                    var requestedRole by remember(myUpgradeRequest?.requestedRole) {
                        mutableStateOf(myUpgradeRequest?.requestedRole?.ifBlank { "reporter" } ?: "reporter")
                    }
                    var upgradeReason by remember(myUpgradeRequest?.reason) {
                        mutableStateOf(myUpgradeRequest?.reason.orEmpty())
                    }
                    var portfolioUrl by remember(myUpgradeRequest?.portfolioUrl) {
                        mutableStateOf(myUpgradeRequest?.portfolioUrl.orEmpty())
                    }
                    val reqStatus = myUpgradeRequest?.status.orEmpty().lowercase()

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, NegmGold.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("profile_upgrade_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Upgrade, contentDescription = null, tint = NegmGold)
                                Text(
                                    text = if (strings.isEnglish) "Account Upgrade Request (Owner Approval)" else "طلب ترقية الحساب (بموافقة المالك)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (myUpgradeRequest != null) {
                                val statusColor = when (reqStatus) {
                                    "approved" -> NegmLiveEmerald
                                    "rejected" -> NegmCrimson
                                    else -> NegmGold
                                }
                                Surface(
                                    color = statusColor.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "${myUpgradeRequest.roleLabel(strings.isEnglish)} • ${myUpgradeRequest.statusLabel(strings.isEnglish)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = statusColor
                                        )
                                        if (myUpgradeRequest.reviewNote.isNotBlank()) {
                                            Text(
                                                text = if (strings.isEnglish) "Owner note: ${myUpgradeRequest.reviewNote}"
                                                else "ملاحظة المالك: ${myUpgradeRequest.reviewNote}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            if (reqStatus != "approved") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        "reporter" to (if (strings.isEnglish) "Reporter" else "مراسل"),
                                        "moderator" to (if (strings.isEnglish) "Moderator" else "مشرف"),
                                        "editor" to (if (strings.isEnglish) "Editor" else "محرر")
                                    ).forEach { (roleKey, roleLabel) ->
                                        FilterChip(
                                            selected = requestedRole == roleKey,
                                            onClick = { requestedRole = roleKey },
                                            label = { Text(roleLabel) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = NegmCrimson,
                                                selectedLabelColor = NegmWhite
                                            ),
                                            modifier = Modifier.testTag("profile_upgrade_role_$roleKey")
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = upgradeReason,
                                    onValueChange = { upgradeReason = it.take(1000) },
                                    label = { Text(if (strings.isEnglish) "Why do you want this role?" else "سبب طلب الترقية وخبرتك الصحفية") },
                                    minLines = 2,
                                    maxLines = 4,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("profile_upgrade_reason_input")
                                )
                                OutlinedTextField(
                                    value = portfolioUrl,
                                    onValueChange = { portfolioUrl = it.take(500) },
                                    label = { Text(if (strings.isEnglish) "Portfolio / Social Link (optional)" else "رابط أعمال أو حساب تواصل (اختياري)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("profile_upgrade_portfolio_input")
                                )
                                Button(
                                    onClick = {
                                        onSubmitUpgradeRequest(
                                            requestedRole,
                                            upgradeReason,
                                            portfolioUrl,
                                            displayNameDraft,
                                            effectiveAvatarDataUrl
                                        )
                                    },
                                    enabled = upgradeReason.trim().length >= 4,
                                    colors = ButtonDefaults.buttonColors(containerColor = NegmGold),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("profile_upgrade_submit_btn")
                                ) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (reqStatus == "pending") {
                                            if (strings.isEnglish) "Update Upgrade Request" else "تحديث طلب الترقية"
                                        } else {
                                            if (strings.isEnglish) "Submit Upgrade Request to Owner" else "إرسال طلب الترقية للمالك"
                                        },
                                        color = Color.Black,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                if (isOwner) {
                    Button(
                        onClick = onNavigateToAdmin,
                        colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.adminDashboardTitle, color = NegmWhite, fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
                    Text(strings.signOut)
                }
            }
        }
    }
}

private suspend fun compressProfileAvatarToDataUrl(
    context: android.content.Context,
    uri: Uri
): String? = withContext(Dispatchers.IO) {
    runCatching {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return@withContext null
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
            ?: return@withContext null
        val maxSide = 256
        val ratio = minOf(maxSide.toFloat() / decoded.width, maxSide.toFloat() / decoded.height, 1f)
        val targetW = (decoded.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (decoded.height * ratio).toInt().coerceAtLeast(1)
        val scaled = if (targetW != decoded.width || targetH != decoded.height) {
            Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
        } else {
            decoded
        }
        val qualities = listOf(82, 68, 52, 38)
        var encoded = ""
        for (q in qualities) {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, q, out)
            val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            encoded = "data:image/jpeg;base64,$b64"
            if (encoded.length <= 120_000) break
        }
        if (scaled !== decoded) scaled.recycle()
        decoded.recycle()
        encoded.takeIf { it.length <= 195_000 }
    }.getOrNull()
}

@Composable
fun AboutScreen(aboutSummary: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Image(
                    painter = painterResource(id = R.drawable.img_about_studio),
                    contentDescription = "استوديو نجم نيوز",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(18.dp))
                )
            }
            item {
                NegmBrandLogo()
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "من نحن — NEGM NEWS | نجم نيوز",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = aboutSummary,
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "نلتزم بالمهنية الصحفية، سرعة التغطية المباشرة للأخبار العاجلة، وحفظ حقوق الملكية الفكرية بإرجاع كل خبر إلى مصدره الأصلي الموثوق وتوثيق الصور بهوية نجم نيوز.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                val aboutUriHandler = LocalUriHandler.current
                Button(
                    onClick = { runCatching { aboutUriHandler.openUri(OFFICIAL_FACEBOOK_URL) } },
                    colors = ButtonDefaults.buttonColors(containerColor = NegmFacebookBlue),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.OpenInBrowser, contentDescription = null, tint = NegmWhite)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "تابع صفحتنا الرسمية على فيسبوك ($OFFICIAL_FACEBOOK_HANDLE)",
                        color = NegmWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun ContactScreen(
    session: AuthUserSession?,
    onSubmitContact: (String, String, String, String, () -> Unit) -> Unit
) {
    var name by remember { mutableStateOf(session?.displayName.orEmpty()) }
    var email by remember { mutableStateOf(session?.email.orEmpty()) }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val contactUriHandler = LocalUriHandler.current

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeaderRow(title = "اتصل بإدارة نجم نيوز")
                Text(
                    text = "البريد الرسمي للإدارة: $OWNER_EMAIL",
                    style = MaterialTheme.typography.bodySmall,
                    color = NegmCrimson
                )
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { runCatching { contactUriHandler.openUri(OFFICIAL_FACEBOOK_URL) } },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, NegmFacebookBlue),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.OpenInBrowser, contentDescription = null, tint = NegmFacebookBlue)
                    Spacer(Modifier.width(6.dp))
                    Text("صفحة فيسبوك: facebook.com/N3gmNews", color = NegmFacebookBlue, fontWeight = FontWeight.Bold)
                }
            }
            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("الاسم الكامل") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
            item {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("البريد الإلكتروني") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
            item {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("عنوان الرسالة") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
            item {
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("نص الرسالة") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                )
            }
            item {
                Button(
                    onClick = {
                        onSubmitContact(name, email, subject, message) {
                            subject = ""
                            message = ""
                        }
                    },
                    enabled = name.trim().length >= 2 && email.contains("@") && subject.trim().length >= 2 && message.trim().length >= 5,
                    colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("إرسال الرسالة", color = NegmWhite, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun LegalDocumentScreen(title: String, paragraphs: List<String>) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { SectionHeaderRow(title = title) }
            items(paragraphs.size) { index ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = paragraphs[index],
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileStatMiniCard(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accent.copy(alpha = 0.12f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

