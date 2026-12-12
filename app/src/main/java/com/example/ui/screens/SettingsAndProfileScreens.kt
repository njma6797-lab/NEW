package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.FormatLineSpacing
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import com.example.data.model.VERIFIED_JOURNALIST_NAME
import com.example.data.model.canPublishAsOwner
import com.example.data.model.hasNewerUpdate
import com.example.data.model.localizedName
import com.example.data.remote.GoogleAuthManager
import com.example.ui.components.ApkFingerprintCopyCard
import com.example.ui.components.NegmBrandLogo
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.VerifiedJournalistBadge
import com.example.ui.navigation.NegmRoutes
import com.example.ui.theme.ArabicFontOption
import com.example.ui.theme.FontScaleOption
import com.example.ui.theme.LineSpacingOption
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalNegmStrings
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmFacebookBlue
import com.example.ui.theme.NegmLiveEmerald
import com.example.ui.theme.NegmWhite
import com.example.util.DateFormatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
    onSelectAppLanguage: (AppLanguage) -> Unit = {},
    onSendTestRichNotification: () -> Unit = {},
    onToggleFavoriteCategory: (String) -> Unit,
    onSignOut: () -> Unit,
    onAuthFeedback: (String) -> Unit,
    onNavigate: (String) -> Unit,
    appSettings: AppSettings = AppSettings(),
    onDownloadAppUpdate: (String) -> Unit = {}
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
    var cacheSizeBytes by remember { mutableLongStateOf(0L) }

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
            // 1. Account & Cloud Sync Card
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
                                    "يمكنك قراءة كافة الأخبار أونلاين دون تسجيل دخول. سجّل الدخول بحساب Google أو أنشئ حساباً عادياً اختيارياً لمزامنة المحفوظات والتعليقات (النشر للمالك فقط).",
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
                                                    Text(if (strings.isEnglish) "Create Account" else "إنشاء حساب عادي")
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
                                                "الحساب العادي مخصص لحفظ الأخبار والتعليقات فقط — النشر للمالك فقط.",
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
                        }
                    }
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

            // Owner Dashboard button (shown ONLY when verified Owner njma6797@gmail.com is signed in)
            if (session.canPublishAsOwner()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigate(NegmRoutes.ADMIN) }
                            .testTag("open_admin_dashboard_card"),
                        colors = CardDefaults.cardColors(containerColor = NegmCrimson),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = NegmWhite, modifier = Modifier.size(28.dp))
                                Column {
                                    Text(
                                        text = strings.adminDashboardTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = NegmWhite
                                    )
                                    Text(
                                        text = if (strings.isEnglish)
                                            "News, watermarking, breaking ticker, comments & analytics"
                                        else
                                            "إدارة الأخبار، التعليقات، العلامة المائية، العاجل، والإحصائيات",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NegmWhite.copy(alpha = 0.9f)
                                    )
                                }
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = NegmWhite)
                        }
                    }
                }
            }

            // 2. Reading & Arabic Font Studio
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
                                            "Choose from 8 editorial fonts (Cairo, Ruqah, Naskh, Amiri, Kufi, Tajawal)"
                                        else
                                            "اختر من 8 خطوط عربية أصلية (القاهرة، الرقعة، النسخ، الأميري، الكوفي، تجوال)",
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

            // 3. Image Quality, Online Sync & Cache Control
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

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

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

            // 4. Favorite Categories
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
            }

            // 5. About, Share, Contact, Legal, Version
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
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "NEGM NEWS | نجم نيوز — 24/7 Live Breaking News:\nhttps://negmnews.duckdns.org/"
                                )
                            }
                            context.startActivity(Intent.createChooser(shareIntent, strings.share))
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
fun ProfileScreen(
    session: AuthUserSession?,
    bookmarksCount: Int,
    preferences: UserPreferences,
    onSignOut: () -> Unit,
    onNavigateToAdmin: () -> Unit,
    onNavigateToBookmarks: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val strings = LocalNegmStrings.current
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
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
                                "انتقل إلى الإعدادات لتسجيل الدخول بحساب Google أو إنشاء حساب عادي اختياري ومزامنة محفوظاتك.",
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
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (session.photoUrl.isNotBlank()) {
                            AsyncImage(
                                model = session.photoUrl,
                                contentDescription = session.displayName,
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Text(session.displayName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text(session.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = if (isOwner) {
                                if (strings.isEnglish) "Role: Platform Owner (Publishing Allowed)" else "الصلاحية: مالك المنصة (مصرّح بالنشر)"
                            } else {
                                if (strings.isEnglish) "Role: Reader Account (Publishing Owner-Only)" else "الصلاحية: حساب قارئ (النشر للمالك فقط)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isOwner) NegmLiveEmerald else NegmCrimson
                        )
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
