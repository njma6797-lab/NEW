package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppNotification
import com.example.data.model.AppSettings
import com.example.data.model.ArticleComment
import com.example.data.model.ArticleStatus
import com.example.data.model.AuthUserSession
import com.example.data.model.BreakingNewsItem
import com.example.data.model.CategoryAnalyticsPoint
import com.example.data.model.ContactMessage
import com.example.data.model.ModeratorAccess
import com.example.data.model.NewsArticle
import com.example.data.model.NewsCategory
import com.example.data.model.OWNER_EMAIL
import com.example.data.model.UpgradeRequest
import com.example.data.model.canPublishAsOwner
import com.example.ui.components.CategoryAnalyticsChartCard
import com.example.ui.components.EmptyNewsState
import com.example.ui.components.NegmUserAvatar
import com.example.ui.components.SectionHeaderRow
import com.example.ui.theme.NegmCrimson
import com.example.data.local.UserPreferences
import com.example.ui.components.FacebookAutoPublishControlCard
import com.example.ui.theme.NegmFacebookBlue
import com.example.ui.theme.NegmGold
import com.example.ui.theme.NegmLiveEmerald
import com.example.ui.theme.NegmWhite
import com.example.util.DateFormatters
import com.example.data.model.AnalyticsSummary
import android.net.Uri
import com.example.ui.components.NegmVideoReportPlayer
import com.example.ui.components.VideoCacheCleanupCard
import com.example.worker.FacebookBusinessAccount
import com.example.worker.FacebookPageEngagement
import com.example.worker.FacebookTargetGroup
import com.example.worker.ManagedFacebookPage

@Composable
fun AdminDashboardScreen(
    session: AuthUserSession?,
    allNews: List<NewsArticle>,
    categoryAnalytics: List<CategoryAnalyticsPoint> = emptyList(),
    breakingItems: List<BreakingNewsItem>,
    categories: List<NewsCategory>,
    allComments: List<ArticleComment> = emptyList(),
    moderators: List<ModeratorAccess> = emptyList(),
    contactMessages: List<ContactMessage>,
    appSettings: AppSettings,
    isSyncingToCloud: Boolean,
    onSyncWireToCloud: () -> Unit,
    onAddNews: () -> Unit,
    onEditNews: (String) -> Unit,
    onDeleteNews: (String) -> Unit,
    onChangeStatus: (NewsArticle, ArticleStatus) -> Unit,
    onTogglePinned: (NewsArticle) -> Unit,
    onToggleBreaking: (NewsArticle) -> Unit,
    onFacebookPost: (NewsArticle) -> Unit = {},
    onQuickPublishBreaking: (String, String, Boolean) -> Unit = { _, _, _ -> },
    onSaveBreakingItem: (String?, String, String, Boolean, Long) -> Unit,
    onDeleteBreakingItem: (String) -> Unit,
    onSaveCategory: (String, String, Long, Boolean) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onSendNotification: (String, String, String, String, String) -> Unit,
    onModerateCommentStatus: (String, String) -> Unit = { _, _ -> },
    onDeleteComment: (String) -> Unit = {},
    onAddModerator: (String, String, String) -> Unit = { _, _, _ -> },
    onToggleModeratorActive: (String, Boolean) -> Unit = { _, _ -> },
    onDeleteModerator: (String) -> Unit = {},
    onDeleteContactMessage: (String) -> Unit,
    onSaveAppSettings: (Boolean, Boolean, String) -> Unit,
    onExportPublishedCsv: () -> Unit = {},
    onPublishAppUpdate: (Int, String, String, String) -> Unit = { _, _, _, _ -> },
    onUpdateOwnerLiveBroadcast: (Boolean, String, String) -> Unit = { _, _, _ -> },
    upgradeRequests: List<UpgradeRequest> = emptyList(),
    onReviewUpgradeRequest: (UpgradeRequest, Boolean, String) -> Unit = { _, _, _ -> },
    preferences: UserPreferences = UserPreferences(),
    managedFacebookPages: List<ManagedFacebookPage> = emptyList(),
    fbBusinessAccounts: List<FacebookBusinessAccount> = emptyList(),
    fbPageEngagement: FacebookPageEngagement? = null,
    isFetchingFbPages: Boolean = false,
    isLoadingFbInsights: Boolean = false,
    isSyncingFbMetadata: Boolean = false,
    isCleaningFbPosts: Boolean = false,
    isPublishingFbVideo: Boolean = false,
    onToggleFbAutoPublish: (Boolean) -> Unit = {},
    onSaveFbAutoPublishTarget: (String, String, String) -> Unit = { _, _, _ -> },
    onSelectFbAutoPublishInterval: (Int) -> Unit = {},
    onFetchManagedFbPages: (String) -> Unit = {},
    onSelectManagedFbPage: (ManagedFacebookPage) -> Unit = {},
    onPublishNextFbAutoPostNow: () -> Unit = {},
    onResetFbAutoPublishQueue: () -> Unit = {},
    onFetchFbInsights: (String, String) -> Unit = { _, _ -> },
    onSyncFbWebsiteMetadata: (String, String) -> Unit = { _, _ -> },
    onCleanupFbPosts: (String, String) -> Unit = { _, _ -> },
    onPublishLatestFbVideo: () -> Unit = {},
    onAddFbTargetGroup: (String, String) -> Unit = { _, _ -> },
    onRemoveFbTargetGroup: (String) -> Unit = {},
    onPublishToFbGroup: (FacebookTargetGroup) -> Unit = {},
    onPublishRealMp4ToFb: (Uri, String) -> Unit = { _, _ -> },
    onFeedback: (String) -> Unit = {},
    cloudAnalyticsSummary: AnalyticsSummary? = null,
    cloudHealthStatus: String = "",
    isCheckingCloudHealth: Boolean = false,
    onVerifyAndSyncFirebase: () -> Unit = {},
    isSendingOneClickAlert: Boolean = false,
    onOneClickBroadcastAlert: () -> Unit = {},
    suppressedDuplicateCount: Int = 0,
    onToggleAutoDedup: (Boolean) -> Unit = {},
    onChangeAutoDedupMode: (String) -> Unit = {},
    onToggleAutoCloudBroadcast2Min: (Boolean) -> Unit = {},
    notifications: List<AppNotification> = emptyList()
) {
    val ownerSession = session?.takeIf { it.canPublishAsOwner() }
    if (ownerSession == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            EmptyNewsState(
                title = "وصول مقيد — النشر للمالك فقط",
                subtitle = "النشر ولوحة التحكم متاحان حصرياً للمالك الموثق ($OWNER_EMAIL)."
            )
        }
        return
    }

    val pendingUpgradesCount = upgradeRequests.count { it.status == "pending" }
    val tabs = listOf(
        "الأخبار",
        if (pendingUpgradesCount > 0) "المشرفون (${moderators.size}) • طلبات ($pendingUpgradesCount)" else "المشرفون (${moderators.size})",
        "الشريط العاجل",
        "الأقسام",
        "الإشعارات",
        "التعليقات (${allComments.size})",
        "الرسائل (${contactMessages.size})",
        "الإعدادات",
        if (preferences.fbAutoPublishEnabled) "نشر فيسبوك • نشط" else "نشر فيسبوك (2 د)"
    )
    var selectedTab by remember { mutableIntStateOf(0) }
    var commentStatusFilter by remember { mutableStateOf("all") }

    val totalViews = categoryAnalytics.sumOf { it.readsCount }.takeIf { it > 0L } ?: allNews.sumOf { it.viewsCount }
    val totalInteractions = categoryAnalytics.sumOf { it.interactionsCount }
    val publishedCount = allNews.count { it.status == ArticleStatus.PUBLISHED.wireValue }
    val draftsCount = allNews.count { it.status == ArticleStatus.DRAFT.wireValue }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 900.dp)
                .testTag("admin_dashboard_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "لوحة تحكم المالك",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = NegmGold.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "OWNER",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = NegmGold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = "الحساب الموثق: ${ownerSession.email}",
                            style = MaterialTheme.typography.labelMedium,
                            color = NegmLiveEmerald
                        )
                    }
                    Button(
                        onClick = onAddNews,
                        colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("admin_add_news_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = NegmWhite)
                        Spacer(Modifier.width(4.dp))
                        Text("إضافة خبر", color = NegmWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Stats row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminStatCard("المنشورة", "$publishedCount", Modifier.weight(1f))
                    AdminStatCard("القراءات", "$totalViews", Modifier.weight(1f))
                    AdminStatCard("التفاعلات", "$totalInteractions", Modifier.weight(1f))
                    AdminStatCard("المسودات", "$draftsCount", Modifier.weight(1f))
                }
            }

            // Quick 1-Tap Breaking Dispatch Studio
            item {
                QuickBreakingStudioCard(onPublish = onQuickPublishBreaking)
            }

            // One-Click Instant Broadcast Push Notification Alert + Dedicated Push History Tab
            item {
                var selectedBroadcastTab by remember { mutableStateOf(0) } // 0 = Send, 1 = History
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.2.dp, NegmCrimson.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_one_click_broadcast_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedBroadcastTab == 0,
                                onClick = { selectedBroadcastTab = 0 },
                                label = { Text("إرسال فوري", fontWeight = FontWeight.Bold) },
                                modifier = Modifier.testTag("admin_push_tab_send")
                            )
                            FilterChip(
                                selected = selectedBroadcastTab == 1,
                                onClick = { selectedBroadcastTab = 1 },
                                label = { Text("سجل الإشعارات (${notifications.size})", fontWeight = FontWeight.Bold) },
                                modifier = Modifier.testTag("admin_push_tab_history")
                            )
                        }
                        if (selectedBroadcastTab == 0) {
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
                                    Icon(
                                        imageVector = Icons.Default.NotificationsActive,
                                        contentDescription = null,
                                        tint = NegmCrimson,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "إشعار فوري بضغطة واحدة",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "يرسل أحدث خبر عاجل فوراً لجميع القراء المشتركين",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = onOneClickBroadcastAlert,
                                    enabled = !isSendingOneClickAlert,
                                    colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier.testTag("admin_one_click_broadcast_btn")
                                ) {
                                    if (isSendingOneClickAlert) {
                                        CircularProgressIndicator(Modifier.size(16.dp), color = NegmWhite, strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Default.FlashOn, contentDescription = null, tint = NegmWhite, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("إرسال فوري", color = NegmWhite, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        } else {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.testTag("admin_push_history_list")
                            ) {
                                if (notifications.isEmpty()) {
                                    Text(
                                        text = "لا توجد إشعارات مرسلة مسجّلة في السحابة حتى الآن.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    notifications.take(25).forEach { log ->
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(0.8.dp, NegmCrimson.copy(alpha = 0.45f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    text = log.title,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = "${log.categoryId.ifBlank { "breaking" }} • ${log.targetTopic.ifBlank { "breaking_news" }}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = NegmCrimson
                                                    )
                                                    Text(
                                                        text = log.createdAt?.toDate()?.time?.let { DateFormatters.formatDateTime(it) } ?: "الآن",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

            // Automatic Headline Deduplication Shield (zero manual clicks)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.1.dp,
                        if (preferences.autoDedupEnabled) NegmLiveEmerald.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_auto_dedup_shield_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "درع منع تكرار العناوين المماثلة (تلقائي)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (preferences.autoDedupEnabled) NegmLiveEmerald else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (preferences.autoDedupEnabled) {
                                        "يعمل باستمرار دون تدخل يدوي • تم إخفاء $suppressedDuplicateCount عنوان مكرر/مشابه تلقائياً"
                                    } else {
                                        "التصفية التلقائية متوقفة مؤقتاً"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preferences.autoDedupEnabled,
                                onCheckedChange = onToggleAutoDedup,
                                modifier = Modifier.testTag("admin_auto_dedup_switch")
                            )
                        }
                        if (preferences.autoDedupEnabled) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    "strict" to "صارم",
                                    "balanced" to "متوازن",
                                    "smart" to "ذكي"
                                ).forEach { (key, label) ->
                                    FilterChip(
                                        selected = preferences.autoDedupMode == key,
                                        onClick = { onChangeAutoDedupMode(key) },
                                        label = { Text(label, fontWeight = FontWeight.Bold) },
                                        modifier = Modifier.testTag("admin_dedup_mode_$key")
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "بث سحابي تلقائي كل دقيقتين للمشتركين",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "يرسل أحدث خبر عاجل مختلف تلقائياً كل دقيقتين عبر إشعارات السحابة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preferences.autoCloudBroadcast2MinEnabled,
                                onCheckedChange = onToggleAutoCloudBroadcast2Min,
                                modifier = Modifier.testTag("admin_cloud_broadcast_2min_switch")
                            )
                        }
                    }
                }
            }

            // Prominent Facebook 15-Minute Auto-Publish Quick Access Banner
            item {
                val fbConfigured = preferences.fbAutoPublishPageId.isNotBlank() && preferences.fbAutoPublishPageToken.isNotBlank()
                val fbActive = preferences.fbAutoPublishEnabled && fbConfigured
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (fbActive) NegmLiveEmerald.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(
                        1.1.dp,
                        if (fbActive) NegmLiveEmerald.copy(alpha = 0.72f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_fb_auto_status_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Public,
                                contentDescription = null,
                                tint = if (fbActive) NegmLiveEmerald else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "فيسبوك تلقائي • خبرين كل ${preferences.fbAutoPublishIntervalMinutes} د",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (fbActive) {
                                        "نشط • ${preferences.fbAutoPublishPageName.ifBlank { "NEGM NEWS" }} • النشرة القادمة #${preferences.fbAutoPublishEditionNumber.toString().padStart(3, '0')}"
                                    } else if (fbConfigured) {
                                        "الصفحة جاهزة — اضغط للتفعيل أو النشر الفوري"
                                    } else {
                                        "أضف Access Token واختر صفحتك لتفعيل الأخبار المرقّمة"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { selectedTab = 8 },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("admin_open_fb_auto_tab_btn")
                        ) {
                            Text(
                                text = if (fbActive) "إدارة" else "إعداد",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Live Firebase Real-Time Sync Status (News, Comments & Analytics)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, NegmLiveEmerald.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_firebase_sync_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "اتصال Firebase والمزامنة السحابية الفورية",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = NegmLiveEmerald
                                )
                                Text(
                                    text = if (cloudAnalyticsSummary != null) {
                                        "متزامن الآن • المقالات: ${cloudAnalyticsSummary.totalArticles} • القراءات: ${cloudAnalyticsSummary.totalViews} • التعليقات: ${cloudAnalyticsSummary.totalComments}"
                                    } else {
                                        "الأخبار والتعليقات والتحليلات مربوطة بالقاعدة السحابية بين التطبيق والموقع"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (cloudHealthStatus.isNotBlank()) {
                            Text(
                                text = cloudHealthStatus,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        OutlinedButton(
                            onClick = onVerifyAndSyncFirebase,
                            enabled = !isCheckingCloudHealth,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NegmLiveEmerald),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_verify_firebase_sync_btn")
                        ) {
                            if (isCheckingCloudHealth) {
                                CircularProgressIndicator(Modifier.size(16.dp), color = NegmLiveEmerald, strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("جاري فحص الاتصال ومزامنة التحليلات...", color = NegmLiveEmerald)
                            } else {
                                Icon(Icons.Default.CloudSync, contentDescription = null, tint = NegmLiveEmerald, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("فحص Firebase ومزامنة التحليلات سحابياً الآن", color = NegmLiveEmerald, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Cloud RSS Wire Sync & CSV Export Actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onSyncWireToCloud,
                        enabled = !isSyncingToCloud,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NegmCrimson),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_sync_wire_cloud_btn")
                    ) {
                        if (isSyncingToCloud) {
                            CircularProgressIndicator(Modifier.size(18.dp), color = NegmCrimson, strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("جاري جلب ومزامنة أخبار الوكالات إلى Firebase...", color = NegmCrimson)
                        } else {
                            Icon(Icons.Default.CloudSync, contentDescription = null, tint = NegmCrimson)
                            Spacer(Modifier.width(8.dp))
                            Text("مزامنة أخبار الوكالات الرسمية إلى السحابة (Firebase)", color = NegmCrimson, fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedButton(
                        onClick = onExportPublishedCsv,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NegmLiveEmerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_export_csv_btn")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = NegmLiveEmerald)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "تصدير قائمة الأخبار المنشورة إلى ملف CSV (Excel)",
                            color = NegmLiveEmerald,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Section Switcher
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("admin_tabs_row")
                ) {
                    items(tabs.size) { index ->
                        FilterChip(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            label = { Text(tabs[index]) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NegmCrimson,
                                selectedLabelColor = NegmWhite
                            ),
                            modifier = Modifier.testTag("admin_tab_$index")
                        )
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    item {
                        CategoryAnalyticsChartCard(data = categoryAnalytics)
                    }
                    if (allNews.isNotEmpty()) {
                        item {
                            TopReadLeaderboardCard(
                                topArticles = allNews.sortedByDescending { it.viewsCount }.take(5),
                                onFacebookPost = onFacebookPost
                            )
                        }
                    }
                    item { SectionHeaderRow(title = "إدارة الأخبار (${allNews.size})") }
                    if (allNews.isEmpty()) {
                        item {
                            EmptyNewsState(
                                title = "لا توجد أخبار سحابية بعد",
                                subtitle = "أضف خبراً تحريرياً جديداً أو اضغط على زر المزامنة السحابية أعلاه لنشر أحدث أخبار الوكالات في Firebase.",
                                actionLabel = "إضافة خبر جديد",
                                onActionClick = onAddNews
                            )
                        }
                    } else {
                        items(allNews, key = { "adm_${it.id}" }) { article ->
                            AdminArticleRow(
                                article = article,
                                onEdit = { onEditNews(article.id) },
                                onDelete = { onDeleteNews(article.id) },
                                onTogglePublish = {
                                    val next = if (article.status == ArticleStatus.PUBLISHED.wireValue)
                                        ArticleStatus.PAUSED else ArticleStatus.PUBLISHED
                                    onChangeStatus(article, next)
                                },
                                onTogglePin = { onTogglePinned(article) },
                                onToggleBreaking = { onToggleBreaking(article) },
                                onFacebookPost = { onFacebookPost(article) }
                            )
                        }
                    }
                }

                1 -> {
                    item {
                        ModeratorsManagementSection(
                            isPrimaryOwner = session.canPublishAsOwner(),
                            currentEmail = session?.email.orEmpty(),
                            moderators = moderators,
                            upgradeRequests = upgradeRequests,
                            onAddModerator = onAddModerator,
                            onToggleActive = onToggleModeratorActive,
                            onDeleteModerator = onDeleteModerator,
                            onReviewUpgradeRequest = onReviewUpgradeRequest
                        )
                    }
                }

                2 -> {
                    item {
                        BreakingNewsAdminSection(
                            breakingItems = breakingItems,
                            onSave = onSaveBreakingItem,
                            onDelete = onDeleteBreakingItem
                        )
                    }
                }

                3 -> {
                    item {
                        CategoriesAdminSection(
                            categories = categories,
                            onSaveCategory = onSaveCategory,
                            onDeleteCategory = onDeleteCategory
                        )
                    }
                }

                4 -> {
                    item {
                        NotificationsBroadcastSection(
                            categories = categories,
                            onSend = onSendNotification
                        )
                    }
                }

                5 -> {
                    item {
                        SectionHeaderRow(title = "إدارة ومراجعة التعليقات", badge = "${allComments.size}")
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("all" to "الكل", "approved" to "منشور", "hidden" to "مخفي").forEach { (key, label) ->
                                FilterChip(
                                    selected = commentStatusFilter == key,
                                    onClick = { commentStatusFilter = key },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NegmCrimson,
                                        selectedLabelColor = NegmWhite
                                    )
                                )
                            }
                        }
                    }
                    val filteredComments = if (commentStatusFilter == "all") allComments
                    else allComments.filter { it.status == commentStatusFilter }
                    if (filteredComments.isEmpty()) {
                        item {
                            EmptyNewsState(
                                title = "لا توجد تعليقات مطابقة",
                                subtitle = "ستظهر هنا جميع تعليقات وردود القراء للموافقة أو الإخفاء أو الحذف."
                            )
                        }
                    } else {
                        items(filteredComments, key = { "adm_cmt_${it.id}" }) { comment ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                shape = RoundedCornerShape(12.dp)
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
                                        Text(
                                            text = comment.authorName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = NegmCrimson
                                        )
                                        Surface(
                                            color = if (comment.status == "approved") NegmLiveEmerald.copy(alpha = 0.2f)
                                            else MaterialTheme.colorScheme.errorContainer,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = if (comment.status == "approved") "منشور" else "مخفي",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (comment.status == "approved") NegmLiveEmerald else MaterialTheme.colorScheme.error,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (comment.newsTitle.isNotBlank()) {
                                        Text(
                                            text = "الخبر: ${comment.newsTitle}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                    Text(comment.text, style = MaterialTheme.typography.bodyMedium)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${comment.likesCount} إعجاب • ${DateFormatters.formatDateTime(comment.createdAt?.toDate()?.time ?: 0L)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row {
                                            IconButton(
                                                onClick = {
                                                    val next = if (comment.status == "approved") "hidden" else "approved"
                                                    onModerateCommentStatus(comment.id, next)
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = if (comment.status == "approved") Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                    contentDescription = "إظهار/إخفاء",
                                                    tint = NegmCrimson
                                                )
                                            }
                                            IconButton(onClick = { onDeleteComment(comment.id) }) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "حذف التعليق",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                6 -> {
                    item { SectionHeaderRow(title = "رسائل القرّاء الواردة", badge = "${contactMessages.size}") }
                    if (contactMessages.isEmpty()) {
                        item {
                            EmptyNewsState(
                                title = "صندوق الرسائل فارغ",
                                subtitle = "ستظهر هنا أي رسائل يرسلها القرّاء من صفحة تواصل معنا."
                            )
                        }
                    } else {
                        items(contactMessages, key = { "msg_${it.id}" }) { msg ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(msg.subject, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = "${msg.senderName} • ${msg.senderEmail}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NegmCrimson
                                            )
                                        }
                                        IconButton(onClick = { onDeleteContactMessage(msg.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف الرسالة", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                    Text(msg.message, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = DateFormatters.formatDateTime(msg.createdAt?.toDate()?.time ?: 0L),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                7 -> {
                    item {
                        FacebookAutoPublishControlCard(
                            preferences = preferences,
                            sampleArticle = allNews.firstOrNull { it.status == ArticleStatus.PUBLISHED.wireValue } ?: allNews.firstOrNull(),
                            managedPages = managedFacebookPages,
                            businessAccounts = fbBusinessAccounts,
                            pageEngagement = fbPageEngagement,
                            isFetchingPages = isFetchingFbPages,
                            isLoadingInsights = isLoadingFbInsights,
                            isSyncingMetadata = isSyncingFbMetadata,
                            isCleaningPosts = isCleaningFbPosts,
                            isPublishingVideo = isPublishingFbVideo,
                            onToggleEnabled = onToggleFbAutoPublish,
                            onSaveTarget = onSaveFbAutoPublishTarget,
                            onSelectIntervalMinutes = onSelectFbAutoPublishInterval,
                            onFetchPages = onFetchManagedFbPages,
                            onSelectManagedPage = onSelectManagedFbPage,
                            onPublishNextNow = onPublishNextFbAutoPostNow,
                            onResetQueue = onResetFbAutoPublishQueue,
                            onFetchInsights = onFetchFbInsights,
                            onSyncWebsiteMetadata = onSyncFbWebsiteMetadata,
                            onCleanupDuplicatePosts = onCleanupFbPosts,
                            onPublishLatestVideo = onPublishLatestFbVideo,
                            onAddTargetGroup = onAddFbTargetGroup,
                            onRemoveTargetGroup = onRemoveFbTargetGroup,
                            onPublishToGroup = onPublishToFbGroup,
                            onPublishRealMp4 = onPublishRealMp4ToFb
                        )
                    }
                    item {
                        VideoCacheCleanupCard(onFeedback = onFeedback)
                    }
                    item {
                        NegmVideoReportPlayer(
                            videoUri = null,
                            headline = allNews.firstOrNull { it.status == ArticleStatus.PUBLISHED.wireValue }?.title
                                ?: "تقرير فيديو حصري — نجم نيوز",
                            breakingLabel = "استوديو الفيديو MP4",
                            allowFilePick = true,
                            onVideoPicked = { uri ->
                                onFeedback("تم تحميل مقطع MP4 حقيقي بالعلامة المائية والشريط العاجل — جاهز للمعاينة.")
                            }
                        )
                    }
                    item {
                        PlatformSettingsAdminSection(
                            appSettings = appSettings,
                            allNews = allNews,
                            onSaveSettings = onSaveAppSettings,
                            onPublishAppUpdate = onPublishAppUpdate,
                            onUpdateOwnerLiveBroadcast = onUpdateOwnerLiveBroadcast
                        )
                    }
                }

                8 -> {
                    item {
                        FacebookAutoPublishControlCard(
                            preferences = preferences,
                            sampleArticle = allNews.firstOrNull { it.status == ArticleStatus.PUBLISHED.wireValue } ?: allNews.firstOrNull(),
                            managedPages = managedFacebookPages,
                            businessAccounts = fbBusinessAccounts,
                            pageEngagement = fbPageEngagement,
                            isFetchingPages = isFetchingFbPages,
                            isLoadingInsights = isLoadingFbInsights,
                            isSyncingMetadata = isSyncingFbMetadata,
                            isCleaningPosts = isCleaningFbPosts,
                            isPublishingVideo = isPublishingFbVideo,
                            onToggleEnabled = onToggleFbAutoPublish,
                            onSaveTarget = onSaveFbAutoPublishTarget,
                            onSelectIntervalMinutes = onSelectFbAutoPublishInterval,
                            onFetchPages = onFetchManagedFbPages,
                            onSelectManagedPage = onSelectManagedFbPage,
                            onPublishNextNow = onPublishNextFbAutoPostNow,
                            onResetQueue = onResetFbAutoPublishQueue,
                            onFetchInsights = onFetchFbInsights,
                            onSyncWebsiteMetadata = onSyncFbWebsiteMetadata,
                            onCleanupDuplicatePosts = onCleanupFbPosts,
                            onPublishLatestVideo = onPublishLatestFbVideo,
                            onAddTargetGroup = onAddFbTargetGroup,
                            onRemoveTargetGroup = onRemoveFbTargetGroup,
                            onPublishToGroup = onPublishToFbGroup,
                            onPublishRealMp4 = onPublishRealMp4ToFb
                        )
                    }
                    item {
                        VideoCacheCleanupCard(onFeedback = onFeedback)
                    }
                    item {
                        NegmVideoReportPlayer(
                            videoUri = null,
                            headline = allNews.firstOrNull { it.status == ArticleStatus.PUBLISHED.wireValue }?.title
                                ?: "تقرير فيديو حصري — نجم نيوز",
                            breakingLabel = "استوديو الفيديو MP4",
                            allowFilePick = true,
                            onVideoPicked = { uri ->
                                onFeedback("تم تحميل مقطع MP4 حقيقي بالعلامة المائية والشريط العاجل — جاهز للمعاينة.")
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickBreakingStudioCard(
    onPublish: (String, String, Boolean) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var headline by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var notifyAll by remember { mutableStateOf(true) }

    Card(
        colors = CardDefaults.cardColors(containerColor = NegmCrimson.copy(alpha = 0.08f)),
        border = BorderStroke(1.dp, NegmCrimson.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.testTag("admin_quick_breaking_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    Icon(Icons.Default.Bolt, contentDescription = null, tint = NegmCrimson)
                    Column {
                        Text(
                            text = "غرفة العاجل السريع (بضغطة واحدة)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "نشر خبر عاجل + تثبيت بالشريط + إرسال إشعار فوري",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedButton(
                    onClick = { expanded = !expanded },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(if (expanded) "إخفاء" else "فتح الاستوديو", color = NegmCrimson)
                }
            }

            if (expanded) {
                OutlinedTextField(
                    value = headline,
                    onValueChange = { headline = it },
                    label = { Text("عنوان الخبر العاجل الفوري") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("تفاصيل مختصرة للخبر (اختياري)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Checkbox(checked = notifyAll, onCheckedChange = { notifyAll = it })
                    Text("إرسال إشعار عاجل لجميع المشتركين فوراً", style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = {
                        if (headline.trim().length >= 3) {
                            onPublish(headline, summary, notifyAll)
                            headline = ""
                            summary = ""
                            expanded = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = null, tint = NegmWhite)
                    Spacer(Modifier.width(6.dp))
                    Text("إطلاق العاجل الآن", color = NegmWhite, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TopReadLeaderboardCard(
    topArticles: List<NewsArticle>,
    onFacebookPost: (NewsArticle) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.TrendingUp, contentDescription = null, tint = NegmCrimson)
                Text(
                    text = "الأخبار الأكثر تفاعلاً وقراءة الآن",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            topArticles.forEachIndexed { idx, art ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = if (idx == 0) NegmCrimson else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "#${idx + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (idx == 0) NegmWhite else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = art.title,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${art.viewsCount} مشاهدة • ${art.categoryName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onFacebookPost(art) }) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "نشر بوست فيسبوك بالصورة",
                            tint = NegmFacebookBlue
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeratorsManagementSection(
    isPrimaryOwner: Boolean,
    currentEmail: String,
    moderators: List<ModeratorAccess>,
    upgradeRequests: List<UpgradeRequest>,
    onAddModerator: (String, String, String) -> Unit,
    onToggleActive: (String, Boolean) -> Unit,
    onDeleteModerator: (String) -> Unit,
    onReviewUpgradeRequest: (UpgradeRequest, Boolean, String) -> Unit
) {
    var modEmail by remember { mutableStateOf("") }
    var modName by remember { mutableStateOf("") }
    var modRole by remember { mutableStateOf("moderator") }

    Column(
        modifier = Modifier.testTag("admin_moderators_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isPrimaryOwner && upgradeRequests.isNotEmpty()) {
            val pendingCount = upgradeRequests.count { it.status == "pending" }
            SectionHeaderRow(
                title = "طلبات الترقية والانضمام للفريق",
                badge = if (pendingCount > 0) "$pendingCount بانتظار المراجعة" else "${upgradeRequests.size}"
            )
            upgradeRequests.forEach { req ->
                var noteDraft by remember(req.userId, req.reviewNote) { mutableStateOf(req.reviewNote) }
                val isPending = req.status == "pending"
                val statusColor = when (req.status) {
                    "approved" -> NegmLiveEmerald
                    "rejected" -> NegmCrimson
                    else -> NegmGold
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("admin_upgrade_card_${req.userId}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NegmUserAvatar(
                                photoUrl = "",
                                customAvatarDataUrl = req.avatarDataUrl,
                                displayName = req.displayName,
                                size = 44.dp,
                                cornerRadius = 12.dp,
                                borderColor = statusColor
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = req.displayName.ifBlank { req.userEmail },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = req.userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NegmCrimson
                                )
                            }
                            Surface(
                                color = statusColor.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "${req.roleLabel(false)} • ${req.statusLabel(false)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = req.reason,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (req.portfolioUrl.isNotBlank()) {
                            Text(
                                text = "رابط الأعمال: ${req.portfolioUrl}",
                                style = MaterialTheme.typography.labelSmall,
                                color = NegmFacebookBlue
                            )
                        }
                        OutlinedTextField(
                            value = noteDraft,
                            onValueChange = { noteDraft = it.take(500) },
                            label = { Text("ملاحظة المالك للمتقدم (اختياري)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onReviewUpgradeRequest(req, true, noteDraft) },
                                colors = ButtonDefaults.buttonColors(containerColor = NegmLiveEmerald),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_upgrade_approve_${req.userId}")
                            ) {
                                Text(
                                    text = if (isPending) "موافقة وترقية" else "تأكيد الموافقة",
                                    color = NegmWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedButton(
                                onClick = { onReviewUpgradeRequest(req, false, noteDraft) },
                                border = BorderStroke(1.dp, NegmCrimson),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_upgrade_reject_${req.userId}")
                            ) {
                                Text("رفض الطلب", color = NegmCrimson, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        SectionHeaderRow(title = "فريق التحرير والمشرفون", badge = "${moderators.size}")

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.Verified, contentDescription = null, tint = NegmGold)
                Column(modifier = Modifier.weight(1f)) {
                    Text("المالك الرئيسي للمنصة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(OWNER_EMAIL, style = MaterialTheme.typography.bodySmall, color = NegmCrimson)
                    if (!isPrimaryOwner) {
                        Text(
                            text = "حسابك الحالي ($currentEmail) بصلاحية مشرف معتمد — إضافة أو حذف المشرفين متاح للمالك الرئيسي فقط.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (isPrimaryOwner) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, NegmCrimson.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("admin_add_moderator_card")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, tint = NegmCrimson)
                        Text("إضافة مشرف أو محرر جديد", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    OutlinedTextField(
                        value = modEmail,
                        onValueChange = { modEmail = it },
                        label = { Text("بريد Google الخاص بالمشرف (Gmail)") },
                        placeholder = { Text("editor@gmail.com") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("moderator_email_input"),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = modName,
                        onValueChange = { modName = it },
                        label = { Text("اسم المشرف الظاهر في غرفة التحرير") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("moderator_name_input"),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = modRole == "moderator",
                            onClick = { modRole = "moderator" },
                            label = { Text("مشرف عام (Moderator)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NegmCrimson,
                                selectedLabelColor = NegmWhite
                            )
                        )
                        FilterChip(
                            selected = modRole == "editor",
                            onClick = { modRole = "editor" },
                            label = { Text("محرر أخبار (Editor)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NegmCrimson,
                                selectedLabelColor = NegmWhite
                            )
                        )
                    }
                    Button(
                        onClick = {
                            if (modEmail.trim().contains("@")) {
                                onAddModerator(modEmail, modName, modRole)
                                modEmail = ""
                                modName = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("moderator_add_submit_btn")
                    ) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = NegmWhite)
                        Spacer(Modifier.width(6.dp))
                        Text("منح صلاحية الإشراف وتفعيل الدخول", color = NegmWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (moderators.isEmpty()) {
                EmptyNewsState(
                    title = "لا يوجد مشرفون مضافون بعد",
                    subtitle = "أضف بريد Google لأي عضو فريق لمنحه صلاحية النشر والتعديل ومراجعة التعليقات فور دخوله للتطبيق."
                )
            } else {
                moderators.forEach { mod ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("moderator_row_${mod.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = mod.displayName.ifBlank { mod.email },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = mod.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NegmCrimson
                                )
                                Text(
                                    text = "${if (mod.role == "editor") "محرر أخبار" else "مشرف عام"} • ${if (mod.active) "نشط" else "موقوف"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (mod.active) NegmLiveEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(
                                    checked = mod.active,
                                    onCheckedChange = { checked -> onToggleActive(mod.id.ifBlank { mod.email }, checked) }
                                )
                                IconButton(onClick = { onDeleteModerator(mod.id.ifBlank { mod.email }) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "إزالة المشرف", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = NegmCrimson, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AdminArticleRow(
    article: NewsArticle,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTogglePublish: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleBreaking: () -> Unit,
    onFacebookPost: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = if (article.status == ArticleStatus.PUBLISHED.wireValue) NegmLiveEmerald.copy(alpha = 0.2f)
                    else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "${article.statusEnum().arabicLabel} • ${article.categoryName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (article.status == ArticleStatus.PUBLISHED.wireValue) NegmLiveEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = "${article.viewsCount} مشاهدة",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(article.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "تعديل", tint = MaterialTheme.colorScheme.onSurface)
                    }
                    IconButton(onClick = onTogglePublish) {
                        Icon(
                            imageVector = if (article.status == ArticleStatus.PUBLISHED.wireValue) Icons.Default.PauseCircle else Icons.Default.PlayArrow,
                            contentDescription = "إيقاف/نشر",
                            tint = NegmCrimson
                        )
                    }
                    IconButton(onClick = onTogglePin) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = "تثبيت",
                            tint = if (article.pinned) NegmCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onToggleBreaking) {
                        Icon(
                            imageVector = Icons.Default.FlashOn,
                            contentDescription = "عاجل",
                            tint = if (article.breaking) NegmCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onFacebookPost) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "نشر بوست فيسبوك",
                            tint = NegmFacebookBlue
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun BreakingNewsAdminSection(
    breakingItems: List<BreakingNewsItem>,
    onSave: (String?, String, String, Boolean, Long) -> Unit,
    onDelete: (String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var linkedNewsId by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeaderRow(title = "إدارة شريط الأخبار العاجلة")
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("نص الخبر العاجل") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = linkedNewsId,
            onValueChange = { linkedNewsId = it },
            label = { Text("معرّف الخبر المرتبط (اختياري)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Button(
            onClick = {
                if (title.trim().length >= 3) {
                    onSave(null, title, linkedNewsId, true, 1L)
                    title = ""
                    linkedNewsId = ""
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("نشر في الشريط العاجل", color = NegmWhite, fontWeight = FontWeight.Bold)
        }

        breakingItems.forEach { item ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (item.active) "نشط في الشريط" else "متوقف",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (item.active) NegmLiveEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = item.active,
                        onCheckedChange = { active -> onSave(item.id, item.title, item.newsId, active, item.priority) }
                    )
                    IconButton(onClick = { onDelete(item.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoriesAdminSection(
    categories: List<NewsCategory>,
    onSaveCategory: (String, String, Long, Boolean) -> Unit,
    onDeleteCategory: (String) -> Unit
) {
    var catId by remember { mutableStateOf("") }
    var catName by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeaderRow(title = "إدارة الأقسام")
        OutlinedTextField(
            value = catId,
            onValueChange = { catId = it },
            label = { Text("معرّف القسم بالإنجليزية (مثل: science)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = catName,
            onValueChange = { catName = it },
            label = { Text("اسم القسم بالعربية") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Button(
            onClick = {
                if (catName.isNotBlank()) {
                    onSaveCategory(catId.ifBlank { catName }, catName, (categories.size + 1).toLong(), true)
                    catId = ""
                    catName = ""
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("حفظ / إضافة قسم", color = NegmWhite, fontWeight = FontWeight.Bold)
        }

        categories.forEach { cat ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(cat.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("ID: ${cat.id}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDeleteCategory(cat.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationsBroadcastSection(
    categories: List<NewsCategory>,
    onSend: (String, String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var newsId by remember { mutableStateOf("") }
    var selectedTopic by remember { mutableStateOf("breaking_news") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeaderRow(title = "إرسال إشعار للمستخدمين")
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("عنوان الإشعار") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = body,
            onValueChange = { body = it },
            label = { Text("ملخص الخبر / نص الإشعار") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = newsId,
            onValueChange = { newsId = it },
            label = { Text("معرّف الخبر لفتحه عند الضغط (اختياري)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = selectedTopic == "breaking_news",
                    onClick = { selectedTopic = "breaking_news" },
                    label = { Text("عاجل للجميع") }
                )
            }
            items(categories) { cat ->
                val topic = "cat_${cat.id}"
                FilterChip(
                    selected = selectedTopic == topic,
                    onClick = { selectedTopic = topic },
                    label = { Text(cat.name) }
                )
            }
        }
        Button(
            onClick = {
                if (title.trim().length >= 2 && body.trim().length >= 2) {
                    onSend(title, body, newsId, selectedTopic.removePrefix("cat_"), selectedTopic)
                    title = ""
                    body = ""
                    newsId = ""
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Campaign, contentDescription = null, tint = NegmWhite)
            Spacer(Modifier.width(8.dp))
            Text("إرسال الإشعار الآن", color = NegmWhite, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PlatformSettingsAdminSection(
    appSettings: AppSettings,
    allNews: List<NewsArticle>,
    onSaveSettings: (Boolean, Boolean, String) -> Unit,
    onPublishAppUpdate: (Int, String, String, String) -> Unit,
    onUpdateOwnerLiveBroadcast: (Boolean, String, String) -> Unit
) {
    val uriHandler = LocalUriHandler.current
    var commentsEnabled by remember(appSettings) { mutableStateOf(appSettings.commentsEnabled) }
    var tickerEnabled by remember(appSettings) { mutableStateOf(appSettings.breakingTickerEnabled) }
    var aboutSummary by remember(appSettings) { mutableStateOf(appSettings.aboutSummary) }

    var liveActive by remember(appSettings) { mutableStateOf(appSettings.ownerLiveActive) }
    var liveTitle by remember(appSettings) {
        mutableStateOf(appSettings.ownerLiveTitle.ifBlank { "بث مباشر خاص • المالك | نجم نيوز" })
    }
    var liveUrl by remember(appSettings) { mutableStateOf(appSettings.ownerLiveUrl) }

    var updateVersionCode by remember(appSettings) {
        mutableStateOf((appSettings.latestAppVersionCode.coerceAtLeast(1) + 1).toString())
    }
    var updateVersionName by remember(appSettings) {
        mutableStateOf(
            if (appSettings.latestAppVersionName.isNotBlank() && appSettings.latestAppVersionName != "1.0")
                appSettings.latestAppVersionName else "1.1"
        )
    }
    var updateNotes by remember(appSettings) {
        mutableStateOf(
            appSettings.latestAppUpdateNotes.ifBlank {
                "تحديث جديد لتحسين البث المباشر وجودة استوديو النشر والأداء العام."
            }
        )
    }
    var updateDownloadUrl by remember(appSettings) {
        mutableStateOf(
            appSettings.latestAppDownloadUrl.ifBlank { "https://negmnews.web.app/" }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionHeaderRow(title = "بث المالك المباشر (بث مبثوث)")
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (liveActive) NegmCrimson.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
            ),
            border = BorderStroke(1.dp, if (liveActive) NegmCrimson else MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.testTag("admin_owner_live_card")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            Icons.Default.LiveTv,
                            contentDescription = null,
                            tint = if (liveActive) NegmCrimson else NegmGold
                        )
                        Column {
                            Text(
                                text = if (liveActive) "البث المباشر نشط الآن (ON AIR)" else "تجهيز بث مباشر للمالك",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "يظهر في صدارة شاشة البث المباشر 24/7 وعلى الموقع",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = liveActive,
                        onCheckedChange = { liveActive = it },
                        modifier = Modifier.testTag("owner_live_active_switch")
                    )
                }

                OutlinedTextField(
                    value = liveTitle,
                    onValueChange = { liveTitle = it },
                    label = { Text("عنوان البث المباشر") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = liveUrl,
                    onValueChange = { liveUrl = it },
                    label = { Text("رابط البث (YouTube Live / HLS .m3u8 / MP4 / صفحة البث)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { runCatching { uriHandler.openUri("https://studio.youtube.com/") } },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("استوديو يوتيوب", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = {
                            onUpdateOwnerLiveBroadcast(liveActive, liveTitle, liveUrl)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (liveActive) NegmCrimson else NegmLiveEmerald
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("owner_live_save_btn")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = NegmWhite, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (liveActive) "نشر البث الآن" else "حفظ الحالة",
                            color = NegmWhite,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        SectionHeaderRow(title = "إصدار تحديث جديد وإشعار المستخدمين باللوجو")
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, NegmLiveEmerald.copy(alpha = 0.55f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.testTag("admin_app_update_card")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = NegmLiveEmerald)
                    Text(
                        text = "إرسال إشعار تحديث التطبيق مع شعار NEGM NEWS وزر التنزيل",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = updateVersionCode,
                        onValueChange = { updateVersionCode = it.filter { ch -> ch.isDigit() } },
                        label = { Text("رقم الإصدار (Code)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = updateVersionName,
                        onValueChange = { updateVersionName = it },
                        label = { Text("اسم النسخة (مثال 1.2)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = updateNotes,
                    onValueChange = { updateNotes = it },
                    label = { Text("ملاحظات التحديث للمستخدمين") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = updateDownloadUrl,
                    onValueChange = { updateDownloadUrl = it },
                    label = { Text("رابط تنزيل التحديث (APK / صفحة التحميل)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val code = updateVersionCode.toIntOrNull()?.coerceAtLeast(1) ?: 2
                        onPublishAppUpdate(code, updateVersionName, updateNotes, updateDownloadUrl)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NegmLiveEmerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("publish_app_update_btn")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, tint = NegmWhite)
                    Spacer(Modifier.width(8.dp))
                    Text("نشر وإرسال إشعار التحديث للجميع", color = NegmWhite, fontWeight = FontWeight.Bold)
                }
            }
        }

        SectionHeaderRow(title = "إحصائيات المنصة والتحكم العام")
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("إجمالي الأخبار المسجلة: ${allNews.size}", style = MaterialTheme.typography.titleSmall)
                Text("إجمالي المشاهدات: ${allNews.sumOf { it.viewsCount }}", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تفعيل التعليقات على الأخبار")
                    Switch(checked = commentsEnabled, onCheckedChange = { commentsEnabled = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("إظهار شريط الأخبار العاجلة أسفل التطبيق")
                    Switch(checked = tickerEnabled, onCheckedChange = { tickerEnabled = it })
                }
                OutlinedTextField(
                    value = aboutSummary,
                    onValueChange = { aboutSummary = it },
                    label = { Text("نبذة عن نجم نيوز (صفحة من نحن)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { onSaveSettings(commentsEnabled, tickerEnabled, aboutSummary) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("حفظ إعدادات المنصة")
                }
            }
        }
    }
}

