package com.example.ui.screens

import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.model.NewsArticle
import com.example.data.model.SponsorRequest
import com.example.data.model.VERIFIED_JOURNALIST_NAME
import com.example.ui.components.NegmNewsImage
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.VerifiedJournalistBadge
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalNegmStrings
import com.example.ui.theme.LocalNeonEffectsEnabled
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmCyanAccent
import com.example.ui.theme.NegmGoldAccent
import com.example.ui.theme.NegmLiveEmerald
import com.example.ui.theme.NegmNeonCrimson
import com.example.ui.theme.NegmNeonCyan
import com.example.ui.theme.NegmNeonEmerald
import com.example.ui.theme.NegmNeonGold
import com.example.ui.theme.NegmSapphire
import com.example.ui.theme.NegmWhite
import com.example.util.DateFormatters

@Composable
fun MutedCommercialVideoBannerCard(
    autoPlay: Boolean = true,
    isEnglish: Boolean = false,
    bannerVideoUrl: String = "",
    modifier: Modifier = Modifier
) {
    val neonOn = LocalNeonEffectsEnabled.current
    val remoteUrl = bannerVideoUrl.trim().takeIf {
        it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
    }
    Surface(
        color = Color(0xFF060910),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (neonOn) 1.6.dp else 1.2.dp, if (neonOn) NegmNeonGold else NegmGoldAccent.copy(alpha = 0.72f)),
        shadowElevation = if (neonOn) 8.dp else 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("commercial_muted_video_banner")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(16.dp))
        ) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        val fallbackUri = Uri.parse("android.resource://${ctx.packageName}/${R.raw.negm_commercial_banner}")
                        val targetUri = if (remoteUrl != null) Uri.parse(remoteUrl) else fallbackUri
                        tag = targetUri.toString()
                        setVideoURI(targetUri)
                        setOnPreparedListener { mp ->
                            mp.isLooping = true
                            mp.setVolume(0f, 0f)
                            if (autoPlay) {
                                runCatching { start() }
                            }
                        }
                        setOnErrorListener { _, _, _ ->
                            if (tag != fallbackUri.toString()) {
                                tag = fallbackUri.toString()
                                runCatching {
                                    setVideoURI(fallbackUri)
                                    if (autoPlay) start()
                                }
                            }
                            true
                        }
                    }
                },
                update = { view ->
                    val fallbackUri = Uri.parse("android.resource://${view.context.packageName}/${R.raw.negm_commercial_banner}")
                    val targetUri = if (remoteUrl != null) Uri.parse(remoteUrl) else fallbackUri
                    if (view.tag != targetUri.toString()) {
                        view.tag = targetUri.toString()
                        runCatching { view.setVideoURI(targetUri) }
                    }
                    if (autoPlay && !view.isPlaying) {
                        runCatching { view.start() }
                    } else if (!autoPlay && view.isPlaying) {
                        runCatching { view.pause() }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x9905070B),
                                Color.Transparent,
                                Color(0xC005070B)
                            )
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = NegmCrimson,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (isEnglish) "COMMERCIAL NETWORK" else "القناة التجارية الرسمية",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = NegmWhite,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Surface(
                    color = Color(0xCC0B1220),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.8.dp, NegmGoldAccent.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VolumeOff,
                            contentDescription = if (isEnglish) "Muted" else "صامت تلقائياً",
                            tint = NegmGoldAccent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isEnglish) "Muted Auto-Loop • 100M+" else "صوت مكتوم تلقائياً • 100M+",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = NegmWhite
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (isEnglish) {
                        "NEGM NEWS • 100,000,000+ Followers & Global Reach"
                    } else {
                        "NEGM NEWS • 100,000,000+ متابع ومشاهد"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = NegmWhite
                )
                Text(
                    text = if (isEnglish) {
                        "Owner & Verified Broadcaster: $VERIFIED_JOURNALIST_NAME"
                    } else {
                        "المالك والإعلامي الموثق: $VERIFIED_JOURNALIST_NAME ✓"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = NegmGoldAccent,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun CommercialProfileScreen(
    publishedNews: List<NewsArticle>,
    autoPlayBanner: Boolean = true,
    bannerVideoUrl: String = "",
    isOwner: Boolean = false,
    sponsorRequests: List<SponsorRequest> = emptyList(),
    onSubmitSponsorRequest: (companyName: String, contactInfo: String, packageType: String, budget: String, message: String, onSuccess: () -> Unit) -> Unit = { _, _, _, _, _, _ -> },
    onUpdateSponsorStatus: (requestId: String, status: String) -> Unit = { _, _ -> },
    onUpdateBannerVideoUrl: (String) -> Unit = {},
    onOpenArticle: (NewsArticle) -> Unit = {},
    onShareChannel: () -> Unit = {},
    onOpenStudioTools: () -> Unit = {},
    onContactOwner: () -> Unit = {}
) {
    val lang = LocalAppLanguage.current
    val strings = LocalNegmStrings.current
    val isEn = strings.isEnglish
    val neonOn = LocalNeonEffectsEnabled.current
    val ownerStories = publishedNews.take(15)
    var companyInput by remember { mutableStateOf("") }
    var contactInput by remember { mutableStateOf("") }
    var selectedPkg by remember { mutableStateOf("banner") }
    var budgetInput by remember { mutableStateOf("") }
    var messageInput by remember { mutableStateOf("") }
    var bannerUrlDraft by remember(bannerVideoUrl) { mutableStateOf(bannerVideoUrl) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .testTag("commercial_profile_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.2.dp, NegmGoldAccent.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_negm_official_logo),
                                contentDescription = "NEGM NEWS",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, NegmGoldAccent, CircleShape)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (isEn) "NEGM NEWS Commercial Network" else "شبكة نجم نيوز التجارية",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = strings.verifiedOwnerTag,
                                        tint = NegmCyanAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                VerifiedJournalistBadge(
                                    journalistName = if (isEn) "$VERIFIED_JOURNALIST_NAME • Verified Owner" else "$VERIFIED_JOURNALIST_NAME • المالك الرسمي الموثق"
                                )
                                Text(
                                    text = if (isEn) "100,000,000+ Followers & Global Viewers" else "100,000,000+ متابع ومشاهد عبر المنصات",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = NegmGoldAccent,
                                    modifier = Modifier.testTag("commercial_100m_badge")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CommercialStatPill(
                                title = "100M+",
                                subtitle = if (isEn) "Audience" else "مشترك ومشاهد",
                                accent = NegmCrimson,
                                modifier = Modifier.weight(1f)
                            )
                            CommercialStatPill(
                                title = "24/7",
                                subtitle = if (isEn) "Live Desk" else "بث إخباري",
                                accent = NegmLiveEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            CommercialStatPill(
                                title = "${publishedNews.size}+",
                                subtitle = if (isEn) "Published" else "خبر منشور",
                                accent = NegmGoldAccent,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onContactOwner,
                                colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("commercial_sponsor_cta_btn")
                            ) {
                                Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isEn) "Sponsor & Ads" else "احجز حملتك الإعلانية",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = onShareChannel,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("commercial_share_channel_btn")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = strings.share, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.share)
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenStudioTools,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("commercial_open_studio_tools_btn")
                        ) {
                            Icon(Icons.Default.MovieCreation, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isEn) "Open 15s Video Splitter & Invoice Registry" else "فتح تقسيم الفيديو 15ث وسجل الفواتير",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            item {
                MutedCommercialVideoBannerCard(
                    autoPlay = autoPlayBanner,
                    isEnglish = isEn,
                    bannerVideoUrl = bannerVideoUrl
                )
            }

            if (isOwner) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(if (neonOn) 1.4.dp else 1.dp, if (neonOn) NegmNeonCyan else NegmCyanAccent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (isEn) "Owner: Remote Promo Video URL" else "تحكم المالك: رابط فيديو البنر الصامت",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (neonOn) NegmNeonCyan else NegmCyanAccent
                            )
                            OutlinedTextField(
                                value = bannerUrlDraft,
                                onValueChange = { bannerUrlDraft = it },
                                label = { Text(if (isEn) "Direct MP4 HTTPS URL (leave blank for bundled)" else "رابط فيديو MP4 مباشر (اتركه فارغاً للافتراضي)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("commercial_banner_url_input")
                            )
                            Button(
                                onClick = { onUpdateBannerVideoUrl(bannerUrlDraft.trim()) },
                                colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("commercial_save_banner_btn")
                            ) {
                                Text(
                                    text = if (isEn) "Save Commercial Banner URL" else "حفظ رابط فيديو البنر",
                                    color = NegmWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(if (neonOn) 1.4.dp else 1.dp, if (neonOn) NegmNeonCrimson else NegmCrimson.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("commercial_sponsor_form_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeaderRow(
                            title = if (isEn) "Book Sponsorship / Ad Campaign" else "احجز رعاية أو حملة إعلانية",
                            badge = "100M+"
                        )
                        OutlinedTextField(
                            value = companyInput,
                            onValueChange = { companyInput = it },
                            label = { Text(if (isEn) "Company / Brand Name" else "اسم الشركة أو العلامة التجارية") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("commercial_sponsor_company_input")
                        )
                        OutlinedTextField(
                            value = contactInput,
                            onValueChange = { contactInput = it },
                            label = { Text(if (isEn) "Phone / WhatsApp / Email" else "رقم الواتساب أو البريد الإلكتروني") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("commercial_sponsor_contact_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "banner" to (if (isEn) "Banner" else "بانر"),
                                "video" to (if (isEn) "Video Ad" else "فيديو"),
                                "ticker" to (if (isEn) "Ticker" else "شريط عاجل"),
                                "full_takeover" to (if (isEn) "Full" else "حملة شاملة")
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = selectedPkg == key,
                                    onClick = { selectedPkg = key },
                                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = if (neonOn) NegmNeonCrimson else NegmCrimson,
                                        selectedLabelColor = NegmWhite
                                    ),
                                    modifier = Modifier.testTag("commercial_sponsor_pkg_$key")
                                )
                            }
                        }
                        OutlinedTextField(
                            value = budgetInput,
                            onValueChange = { budgetInput = it },
                            label = { Text(if (isEn) "Estimated Budget (optional)" else "الميزانية التقديرية (اختياري)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("commercial_sponsor_budget_input")
                        )
                        OutlinedTextField(
                            value = messageInput,
                            onValueChange = { messageInput = it },
                            label = { Text(if (isEn) "Campaign Details" else "تفاصيل الحملة المطلوبة") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("commercial_sponsor_message_input")
                        )
                        Button(
                            onClick = {
                                onSubmitSponsorRequest(
                                    companyInput.trim(),
                                    contactInput.trim(),
                                    selectedPkg,
                                    budgetInput.trim(),
                                    messageInput.trim()
                                ) {
                                    companyInput = ""
                                    contactInput = ""
                                    budgetInput = ""
                                    messageInput = ""
                                }
                            },
                            enabled = companyInput.trim().length >= 2 && contactInput.trim().length >= 4,
                            colors = ButtonDefaults.buttonColors(containerColor = if (neonOn) NegmNeonCrimson else NegmCrimson),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("commercial_submit_sponsor_btn")
                        ) {
                            Icon(Icons.Default.Campaign, contentDescription = null, tint = NegmWhite, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isEn) "Submit Sponsorship Request" else "إرسال طلب الحملة الإعلانية",
                                color = NegmWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (isOwner && sponsorRequests.isNotEmpty()) {
                item {
                    SectionHeaderRow(
                        title = if (isEn) "Sponsor Requests Queue" else "طلبات الرعاية الواردة",
                        badge = "${sponsorRequests.size}"
                    )
                }
                items(sponsorRequests, key = { "sp_${it.id}" }) { req ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, if (req.status == "approved") NegmNeonEmerald else NegmGoldAccent.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(req.companyName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Surface(
                                    color = (if (req.status == "approved") NegmNeonEmerald else NegmGoldAccent).copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = req.status.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (req.status == "approved") NegmNeonEmerald else NegmGoldAccent,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text("${req.contactInfo} • ${req.packageType} • ${req.budget}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (req.message.isNotBlank()) {
                                Text(req.message, style = MaterialTheme.typography.bodySmall)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onUpdateSponsorStatus(req.id, "contacted") }) {
                                    Text(if (isEn) "Contacted" else "تم التواصل")
                                }
                                Button(
                                    onClick = { onUpdateSponsorStatus(req.id, "approved") },
                                    colors = ButtonDefaults.buttonColors(containerColor = NegmLiveEmerald)
                                ) {
                                    Text(if (isEn) "Approve" else "قبول", color = NegmWhite)
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionHeaderRow(
                    title = if (isEn) "Owner Published Stories ($VERIFIED_JOURNALIST_NAME)" else "أخبار المالك ($VERIFIED_JOURNALIST_NAME)",
                    badge = "${ownerStories.size}"
                )
            }

            items(ownerStories, key = { "comm_${it.id}" }) { article ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenArticle(article) }
                        .testTag("commercial_story_card_${article.id}"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = NegmCrimson.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = article.categoryName.ifBlank { strings.navLatest },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NegmCrimson,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "$VERIFIED_JOURNALIST_NAME ✓",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NegmGoldAccent,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = article.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = AmiriFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = DateFormatters.formatRelative(article.effectivePublishedMs(), lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        NegmNewsImage(
                            imageUrl = article.imageUrl,
                            contentDescription = article.title,
                            showWatermarkChip = false,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommercialStatPill(
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accent.copy(alpha = 0.12f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.9.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
