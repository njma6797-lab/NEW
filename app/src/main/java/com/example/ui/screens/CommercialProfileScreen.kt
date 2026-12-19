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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.model.VERIFIED_JOURNALIST_NAME
import com.example.ui.components.NegmNewsImage
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.VerifiedJournalistBadge
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalNegmStrings
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmCyanAccent
import com.example.ui.theme.NegmGoldAccent
import com.example.ui.theme.NegmLiveEmerald
import com.example.ui.theme.NegmSapphire
import com.example.ui.theme.NegmWhite
import com.example.util.DateFormatters

@Composable
fun MutedCommercialVideoBannerCard(
    autoPlay: Boolean = true,
    isEnglish: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFF060910),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, NegmGoldAccent.copy(alpha = 0.72f)),
        shadowElevation = 4.dp,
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
                        val videoUri = Uri.parse("android.resource://${ctx.packageName}/${R.raw.negm_commercial_banner}")
                        setVideoURI(videoUri)
                        setOnPreparedListener { mp ->
                            mp.isLooping = true
                            mp.setVolume(0f, 0f)
                            if (autoPlay) {
                                runCatching { start() }
                            }
                        }
                        setOnErrorListener { _, _, _ -> true }
                    }
                },
                update = { view ->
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
    onOpenArticle: (NewsArticle) -> Unit = {},
    onShareChannel: () -> Unit = {},
    onOpenStudioTools: () -> Unit = {},
    onContactOwner: () -> Unit = {}
) {
    val lang = LocalAppLanguage.current
    val strings = LocalNegmStrings.current
    val isEn = strings.isEnglish
    val ownerStories = publishedNews.take(15)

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
                    isEnglish = isEn
                )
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
