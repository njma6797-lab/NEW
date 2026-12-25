package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.ContactMail
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AuthUserSession
import com.example.data.model.canPublishAsOwner
import com.example.ui.navigation.NegmRoutes
import com.example.ui.theme.LocalNegmStrings
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmNavy
import com.example.ui.theme.NegmWhite

/**
 * Organized "المزيد" hub page required by NEGM NEWS agency architecture:
 * - الخدمات (الطقس، العملات، الذهب، مواقيت الصلاة، المباريات)
 * - تفاعل (استطلاع، مسابقة، تصويت، ابعت خبرك)
 * - خلاصتي والنشرات
 * - الإعدادات، الحساب، عن نجم نيوز، سياسة التحرير، التصحيحات، تواصل
 * - لوحة التحكم (للمدير فقط)
 */
@Composable
fun MoreHubScreen(
    session: AuthUserSession?,
    unreadNotificationsCount: Int,
    onNavigate: (String) -> Unit,
    onOpenAccount: () -> Unit
) {
    val strings = LocalNegmStrings.current
    val isEn = strings.isEnglish

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .testTag("more_hub_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isEn) "More • NEGM NEWS" else "المزيد • نجم نيوز",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (isEn) {
                            "Services, community polls, your feed, settings, and editorial policies"
                        } else {
                            "الخدمات الحية، التفاعل، خلاصتي، النشرات، الإعدادات وسياسة التحرير"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Services Section
            item {
                MoreSectionCard(
                    title = if (isEn) "Live Services" else "الخدمات الحية",
                    rows = listOf(
                        MoreRowItem(
                            title = if (isEn) "Weather" else "حالة الطقس",
                            subtitle = if (isEn) "Live forecast by city (°C/°F)" else "درجات الحرارة والتوقعات المباشرة حسب المدينة",
                            icon = Icons.Default.Cloud,
                            testTag = "more_service_weather",
                            onClick = { onNavigate(NegmRoutes.SERVICES) }
                        ),
                        MoreRowItem(
                            title = if (isEn) "Currency Rates" else "أسعار العملات",
                            subtitle = if (isEn) "USD, EUR, SAR vs EGP live rates" else "الدولار واليورو والريال مقابل الجنيه",
                            icon = Icons.Default.CurrencyExchange,
                            testTag = "more_service_fx",
                            onClick = { onNavigate(NegmRoutes.SERVICES) }
                        ),
                        MoreRowItem(
                            title = if (isEn) "Gold Prices" else "أسعار الذهب",
                            subtitle = if (isEn) "24K, 21K & global ounce prices" else "عيار 24 و21 وسعر الأونصة عالمياً",
                            icon = Icons.Default.WorkspacePremium,
                            testTag = "more_service_gold",
                            onClick = { onNavigate(NegmRoutes.SERVICES) }
                        ),
                        MoreRowItem(
                            title = if (isEn) "Prayer Times" else "مواقيت الصلاة",
                            subtitle = if (isEn) "Daily times for your selected city" else "المواقيت اليومية حسب مدينتك",
                            icon = Icons.Default.Schedule,
                            testTag = "more_service_prayer",
                            onClick = { onNavigate(NegmRoutes.SERVICES) }
                        ),
                        MoreRowItem(
                            title = if (isEn) "Live Matches" else "المباريات والنتائج",
                            subtitle = if (isEn) "Live scoreboard updates" else "نتائج المباريات الحية",
                            icon = Icons.Default.SportsSoccer,
                            testTag = "more_service_matches",
                            onClick = { onNavigate(NegmRoutes.SERVICES) }
                        )
                    )
                )
            }

            // Interaction Section
            item {
                MoreSectionCard(
                    title = if (isEn) "Community & Interaction" else "تفاعل",
                    rows = listOf(
                        MoreRowItem(
                            title = if (isEn) "Daily Poll" else "استطلاع الرأي",
                            subtitle = if (isEn) "Share your view on today's headlines" else "شارك برأيك في أبرز قضية اليوم",
                            icon = Icons.Default.Poll,
                            testTag = "more_community_poll",
                            onClick = { onNavigate(NegmRoutes.MY_FEED) }
                        ),
                        MoreRowItem(
                            title = if (isEn) "Weekly News Quiz" else "المسابقة الإخبارية",
                            subtitle = if (isEn) "Test your knowledge of current events" else "اختبر معلوماتك في أحداث الأسبوع",
                            icon = Icons.Default.Quiz,
                            testTag = "more_community_quiz",
                            onClick = { onNavigate(NegmRoutes.MY_FEED) }
                        ),
                        MoreRowItem(
                            title = if (isEn) "Topic Voting" else "التصويت على المواضيع",
                            subtitle = if (isEn) "Pick what we investigate next" else "اختر الملف الذي نغطيه تالياً",
                            icon = Icons.Default.Forum,
                            testTag = "more_community_vote",
                            onClick = { onNavigate(NegmRoutes.MY_FEED) }
                        ),
                        MoreRowItem(
                            title = if (isEn) "Send Your News Tip" else "ابعت خبرك",
                            subtitle = if (isEn) "Submit a verified tip to the newsroom" else "أرسل بلاغاً أو خبراً لغرفة التحرير",
                            icon = Icons.Default.Campaign,
                            testTag = "more_community_tip",
                            onClick = { onNavigate(NegmRoutes.MY_FEED) }
                        )
                    )
                )
            }

            // Personalized Reading Section
            item {
                MoreSectionCard(
                    title = if (isEn) "Reading & Sections" else "خلاصتي والنشرات",
                    rows = listOf(
                        MoreRowItem(
                            title = if (isEn) "My Feed" else "خلاصتي",
                            subtitle = if (isEn) "Topics, journalists & countries you follow" else "الأقسام والمواضيع والكتّاب الذين تتابعهم",
                            icon = Icons.Default.DynamicFeed,
                            testTag = "more_my_feed",
                            onClick = { onNavigate(NegmRoutes.MY_FEED) }
                        ),
                        MoreRowItem(
                            title = if (isEn) "News Digests" else "النشرات",
                            subtitle = if (isEn) "Morning, evening & weekly briefings" else "نشرة الصباح والمساء والملخص الأسبوعي",
                            icon = Icons.Default.MailOutline,
                            testTag = "more_digests",
                            onClick = { onNavigate(NegmRoutes.INBOX) }
                        ),
                        MoreRowItem(
                            title = if (isEn) "Notifications" else "الإشعارات",
                            subtitle = if (isEn) "Breaking news & alert history" else "تنبيهات العاجل وسجل الإشعارات",
                            icon = Icons.Default.Notifications,
                            badgeCount = unreadNotificationsCount,
                            testTag = "more_notifications",
                            onClick = { onNavigate(NegmRoutes.NOTIFICATIONS) }
                        ),
                        MoreRowItem(
                            title = if (isEn) "All Sections" else "كل الأقسام",
                            subtitle = if (isEn) "Browse Egypt, World, Economy, Tech & more" else "تصفح جميع أقسام وكالة نجم نيوز",
                            icon = Icons.Default.Category,
                            testTag = "more_categories",
                            onClick = { onNavigate(NegmRoutes.CATEGORIES) }
                        ),
                        MoreRowItem(
                            title = if (isEn) "World Desk" else "العالم",
                            subtitle = if (isEn) "International news by region" else "التغطية الدولية حسب المنطقة",
                            icon = Icons.Default.Public,
                            testTag = "more_world",
                            onClick = { onNavigate(NegmRoutes.categoryDetail("world")) }
                        ),
                        MoreRowItem(
                            title = if (isEn) "Saved Stories" else "المحفوظات",
                            subtitle = if (isEn) "Offline reading list" else "اقرأ أخبارك المحفوظة بدون إنترنت",
                            icon = Icons.Default.Bookmark,
                            testTag = "more_bookmarks",
                            onClick = { onNavigate(NegmRoutes.BOOKMARKS) }
                        ),
                        MoreRowItem(
                            title = if (isEn) "Archive" else "الأرشيف",
                            subtitle = if (isEn) "Past editions and stories by date" else "الأخبار السابقة مرتبة بالتاريخ",
                            icon = Icons.Default.History,
                            testTag = "more_archive",
                            onClick = { onNavigate(NegmRoutes.ARCHIVE) }
                        )
                    )
                )
            }

            // System & Policies Section
            item {
                MoreSectionCard(
                    title = if (isEn) "Account, Settings & Policies" else "الإعدادات والحساب والسياسات",
                    rows = listOf(
                        MoreRowItem(
                            title = if (isEn) "Settings" else "الإعدادات",
                            subtitle = if (isEn) "Fonts, language, theme, alerts & data" else "الخطوط، اللغة، المظهر، الإشعارات والبيانات",
                            icon = Icons.Default.Settings,
                            testTag = "more_settings",
                            onClick = { onNavigate(NegmRoutes.SETTINGS) }
                        ),
                        MoreRowItem(
                            title = if (session != null) (session.displayName.ifBlank { if (isEn) "Account" else "الحساب" }) else (if (isEn) "Account & Sign In" else "الحساب وتسجيل الدخول"),
                            subtitle = session?.email ?: (if (isEn) "Sync saved stories across devices" else "مزامنة المحفوظات والإعدادات"),
                            icon = Icons.Default.AccountCircle,
                            testTag = "more_account",
                            onClick = onOpenAccount
                        ),
                        MoreRowItem(
                            title = if (isEn) "About NEGM NEWS" else "من نحن",
                            subtitle = if (isEn) "Independent international news agency" else "وكالة أنباء دولية مستقلة",
                            icon = Icons.Default.Info,
                            testTag = "more_about",
                            onClick = { onNavigate(NegmRoutes.ABOUT) }
                        ),
                        MoreRowItem(
                            title = if (isEn) "Editorial Policy" else "سياسة التحرير",
                            subtitle = if (isEn) "Verification standards & ethics" else "معايير التحقق والاستقلالية الصحفية",
                            icon = Icons.Default.AutoStories,
                            testTag = "more_editorial_policy",
                            onClick = { onNavigate(NegmRoutes.EDITORIAL_POLICY) }
                        ),
                        MoreRowItem(
                            title = if (isEn) "Corrections Policy" else "التصحيحات",
                            subtitle = if (isEn) "How we correct published reports" else "آلية التصحيح والتحديث بشفافية",
                            icon = Icons.Default.FactCheck,
                            testTag = "more_corrections",
                            onClick = { onNavigate(NegmRoutes.EDITORIAL_POLICY) }
                        ),
                        MoreRowItem(
                            title = if (isEn) "Contact Us" else "تواصل معنا",
                            subtitle = if (isEn) "Newsroom tips, press & inquiries" else "التواصل مع هيئة التحرير",
                            icon = Icons.Default.ContactMail,
                            testTag = "more_contact",
                            onClick = { onNavigate(NegmRoutes.CONTACT) }
                        )
                    )
                )
            }

            // Owner-only Admin Console
            if (session.canPublishAsOwner()) {
                item {
                    MoreSectionCard(
                        title = if (isEn) "Owner Administration" else "إدارة المالك",
                        rows = listOf(
                            MoreRowItem(
                                title = if (isEn) "Control Dashboard" else "لوحة التحكم",
                                subtitle = if (isEn) "Publish, schedule & manage newsroom" else "إضافة وتعديل وجدولة الأخبار (للمدير فقط)",
                                icon = Icons.Default.AdminPanelSettings,
                                testTag = "more_admin_dashboard",
                                onClick = { onNavigate(NegmRoutes.ADMIN) }
                            )
                        )
                    )
                }
            }
        }
    }
}

private data class MoreRowItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val badgeCount: Int = 0,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
private fun MoreSectionCard(
    title: String,
    rows: List<MoreRowItem>
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = NegmNavy,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            rows.forEachIndexed { idx, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = row.onClick)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag(row.testTag),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = row.icon,
                        contentDescription = row.title,
                        tint = NegmNavy,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = row.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = row.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (row.badgeCount > 0) {
                        Surface(
                            color = NegmCrimson,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = if (row.badgeCount > 99) "99+" else row.badgeCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = NegmWhite,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (idx < rows.lastIndex) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}
