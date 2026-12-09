package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.data.local.UserPreferences
import com.example.data.model.AuthUserSession
import com.example.data.model.NewsCategory
import com.example.data.model.OWNER_EMAIL
import com.example.data.remote.GoogleAuthManager
import com.example.ui.components.NegmBrandLogo
import com.example.ui.components.SectionHeaderRow
import com.example.ui.navigation.NegmRoutes
import com.example.ui.theme.ArabicFontOption
import com.example.ui.theme.FontScaleOption
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmLiveEmerald
import com.example.ui.theme.NegmWhite

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    session: AuthUserSession?,
    preferences: UserPreferences,
    categories: List<NewsCategory>,
    isFirebaseConfigured: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSelectFontScale: (FontScaleOption) -> Unit,
    onSelectFontStyle: (ArabicFontOption) -> Unit = {},
    onToggleNotifications: (Boolean) -> Unit,
    onToggleFavoriteCategory: (String) -> Unit,
    onSignOut: () -> Unit,
    onAuthFeedback: (String) -> Unit,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isSigningIn by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        onToggleNotifications(granted)
        if (!granted) {
            onAuthFeedback("تم رفض إذن الإشعارات من إعدادات النظام.")
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .testTag("settings_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Google Sign-In / Profile Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (session == null) {
                            Text(
                                text = "تسجيل الدخول الاختياري وحساب القارئ",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "التطبيق يعمل 100% أونلاين ودون تسجيل دخول إلزامي. يمكنك تسجيل الدخول اختيارياً عبر Google لمزامنة محفوظاتك، التعليقات، أو دخول لوحة المالك.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    isSigningIn = true
                                    GoogleAuthManager.signInInteractive(
                                        context = context,
                                        scope = scope,
                                        onAuthSuccess = {
                                            isSigningIn = false
                                            onAuthFeedback("مرحباً بك في NEGM NEWS")
                                        },
                                        onAuthError = { err ->
                                            isSigningIn = false
                                            onAuthFeedback(err)
                                        },
                                        onAuthCancelled = {
                                            isSigningIn = false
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
                                    Text("تسجيل الدخول عبر Google", color = NegmWhite, fontWeight = FontWeight.Bold)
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
                                            .size(52.dp)
                                            .clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Surface(
                                        color = NegmCrimson,
                                        shape = CircleShape,
                                        modifier = Modifier.size(52.dp)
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
                                    if (session.isAdminVerified) {
                                        Spacer(Modifier.height(4.dp))
                                        Surface(
                                            color = NegmLiveEmerald.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "المالك والمسؤول الموثق",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NegmLiveEmerald,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "الملف الشخصي")
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onNavigate(NegmRoutes.PROFILE) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("الملف الشخصي")
                                }
                                OutlinedButton(
                                    onClick = onSignOut,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sign_out_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("تسجيل الخروج")
                                }
                            }
                        }

                        if (!isFirebaseConfigured) {
                            Text(
                                text = "ملاحظة: ملف google-services.json غير مضمّن في هذه النسخة، لذا تعمل المزايا المحلية بدون مصادقة سحابية.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Owner Dashboard button (shown ONLY when server-verified admin session is active)
            if (session?.isAdminVerified == true) {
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
                                        text = "لوحة تحكم المالك",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = NegmWhite
                                    )
                                    Text(
                                        text = "إدارة الأخبار، العلامة المائية، العاجل، والإشعارات",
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

            // Appearance & Reading Preferences
            item {
                SectionHeaderRow(title = "المظهر وتفضيلات القراءة")
                Spacer(Modifier.height(6.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.DarkMode, contentDescription = null, tint = NegmCrimson)
                                Text("الوضع الليلي الداكن", style = MaterialTheme.typography.titleSmall)
                            }
                            Switch(
                                checked = preferences.darkTheme,
                                onCheckedChange = onToggleDarkTheme,
                                modifier = Modifier.testTag("dark_mode_switch")
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.FontDownload, contentDescription = null, tint = NegmCrimson)
                                Column {
                                    Text("نوع الخط العربي", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "اختر من خطوط القاهرة، الرقعة، النسخ، الأميري، والكوفي",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Text(
                                    text = "نجم نيوز • الصحفي الموثق Mohamed negm — تغطية إخبارية عاجلة مباشر على مدار الساعة",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = preferences.fontStyle.fontFamily),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                ArabicFontOption.entries.forEach { fontOpt ->
                                    FilterChip(
                                        selected = preferences.fontStyle == fontOpt,
                                        onClick = { onSelectFontStyle(fontOpt) },
                                        label = {
                                            Text(
                                                text = fontOpt.arabicName,
                                                fontFamily = fontOpt.fontFamily
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NegmCrimson,
                                            selectedLabelColor = NegmWhite
                                        ),
                                        modifier = Modifier.testTag("font_style_chip_${fontOpt.name}")
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.FormatSize, contentDescription = null, tint = NegmCrimson)
                                Text("حجم الخط", style = MaterialTheme.typography.titleSmall)
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FontScaleOption.entries.forEach { opt ->
                                    FilterChip(
                                        selected = preferences.fontScale == opt,
                                        onClick = { onSelectFontScale(opt) },
                                        label = { Text(opt.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NegmCrimson,
                                            selectedLabelColor = NegmWhite
                                        )
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.Sync, contentDescription = null, tint = NegmLiveEmerald)
                                Column {
                                    Text("المزامنة التلقائية أونلاين", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "جلب أخبار الواقع تلقائياً كل 15 دقيقة",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text("كل 15 دقيقة", style = MaterialTheme.typography.labelLarge, color = NegmLiveEmerald)
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.Notifications, contentDescription = null, tint = NegmCrimson)
                                Text("تنبيهات الأخبار العاجلة", style = MaterialTheme.typography.titleSmall)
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
                                }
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
                                Text("اللغة والاتجاه", style = MaterialTheme.typography.titleSmall)
                            }
                            Text(preferences.languageLabel, style = MaterialTheme.typography.labelLarge, color = NegmCrimson)
                        }
                    }
                }
            }

            // Favorite Categories
            item {
                SectionHeaderRow(title = "الأقسام المفضلة")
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
                            label = { Text(cat.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NegmCrimson,
                                selectedLabelColor = NegmWhite
                            )
                        )
                    }
                }
            }

            // About, Contact, Legal, Version
            item {
                SectionHeaderRow(title = "عن نجم نيوز والقانونية")
                Spacer(Modifier.height(6.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column {
                        SettingsLinkRow("إعدادات الإشعارات التفصيلية", Icons.Default.Notifications) {
                            onNavigate(NegmRoutes.NOTIFICATIONS)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsLinkRow("من نحن", Icons.Default.Info) {
                            onNavigate(NegmRoutes.ABOUT)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsLinkRow("تواصل معنا", Icons.Default.Mail) {
                            onNavigate(NegmRoutes.CONTACT)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsLinkRow("سياسة الخصوصية", Icons.Default.Policy) {
                            onNavigate(NegmRoutes.PRIVACY)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsLinkRow("شروط الاستخدام", Icons.Default.VerifiedUser) {
                            onNavigate(NegmRoutes.TERMS)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("إصدار التطبيق", style = MaterialTheme.typography.bodyMedium)
                            Text("v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.labelLarge, color = NegmCrimson)
                        }
                    }
                }
            }
        }
    }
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
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, contentDescription = null, tint = NegmCrimson)
            Text(title, style = MaterialTheme.typography.bodyMedium)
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
                        Text("أنت تتصفح كزائر حالياً", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("انتقل إلى الإعدادات لتسجيل الدخول بحساب Google ومزامنة محفوظاتك.", style = MaterialTheme.typography.bodySmall)
                        Button(
                            onClick = onNavigateToSettings,
                            colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson)
                        ) {
                            Text("فتح الإعدادات وتسجيل الدخول", color = NegmWhite)
                        }
                    }
                }
            } else {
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
                            text = if (session.isAdminVerified) "الصلاحية: مالك المنصة (Admin)" else "الصلاحية: قارئ مشترك",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (session.isAdminVerified) NegmLiveEmerald else NegmCrimson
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
                            Text("الأخبار المحفوظة", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text("${preferences.favoriteCategories.size}", style = MaterialTheme.typography.headlineSmall, color = NegmCrimson, fontWeight = FontWeight.Bold)
                            Text("الأقسام المفضلة", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (session.isAdminVerified) {
                    Button(
                        onClick = onNavigateToAdmin,
                        colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("الدخول إلى لوحة تحكم المالك", color = NegmWhite, fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
                    Text("تسجيل الخروج")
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
