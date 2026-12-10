package com.example.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.local.AppLanguage
import com.example.data.model.LiveTvChannel
import com.example.data.model.NewsVideoItem
import com.example.ui.components.EmptyNewsState
import com.example.ui.components.NegmNewsImage
import com.example.ui.components.SectionHeaderRow
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalNegmStrings
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmLiveEmerald
import com.example.ui.theme.NegmWhite
import com.example.util.DateFormatters

private val ALLOWED_LIVE_HOSTS = setOf(
    "youtube.com",
    "www.youtube.com",
    "m.youtube.com",
    "youtube-nocookie.com",
    "www.youtube-nocookie.com",
    "youtu.be",
    "alarabiya.net",
    "www.alarabiya.net",
    "alhadath.net",
    "www.alhadath.net",
    "aljazeera.net",
    "www.aljazeera.net",
    "aljazeera.com",
    "www.aljazeera.com",
    "skynewsarabia.com",
    "www.skynewsarabia.com",
    "news.sky.com",
    "france24.com",
    "www.france24.com",
    "dw.com",
    "www.dw.com",
    "bbc.com",
    "www.bbc.com",
    "alqaheranews.net",
    "www.alqaheranews.net"
)

fun buildLiveTvCatalog(language: AppLanguage): List<LiveTvChannel> {
    val arabicChannels = listOf(
        LiveTvChannel(
            id = "alarabiya",
            nameAr = "العربية مباشر",
            nameEn = "Al Arabiya 24/7",
            networkTag = "Al Arabiya",
            languageCode = "ar",
            streamUrl = "https://www.youtube.com/embed/live_stream?channel=UCahpxixMCwoANAftn6IxkTg&autoplay=1",
            externalUrl = "https://www.youtube.com/@AlArabiya/live"
        ),
        LiveTvChannel(
            id = "alhadath",
            nameAr = "الحدث مباشر",
            nameEn = "Al Hadath 24/7",
            networkTag = "Al Hadath",
            languageCode = "ar",
            streamUrl = "https://www.youtube.com/embed/live_stream?channel=UCrj5BGAhtWxDfqbza9T9hqA&autoplay=1",
            externalUrl = "https://www.youtube.com/@AlHadath/live"
        ),
        LiveTvChannel(
            id = "aljazeera_ar",
            nameAr = "الجزيرة مباشر",
            nameEn = "Al Jazeera Arabic",
            networkTag = "Al Jazeera",
            languageCode = "ar",
            streamUrl = "https://www.youtube.com/@aljazeera/live",
            externalUrl = "https://www.aljazeera.net/live"
        ),
        LiveTvChannel(
            id = "skynews_arabia",
            nameAr = "سكاي نيوز عربية",
            nameEn = "Sky News Arabia",
            networkTag = "Sky News AR",
            languageCode = "ar",
            streamUrl = "https://www.youtube.com/@SkyNewsArabia/live",
            externalUrl = "https://www.skynewsarabia.com/live-stream"
        ),
        LiveTvChannel(
            id = "alqahera_news",
            nameAr = "القاهرة الإخبارية",
            nameEn = "Al Qahera News",
            networkTag = "Al Qahera",
            languageCode = "ar",
            streamUrl = "https://www.youtube.com/@AlQaheranewstv/live",
            externalUrl = "https://www.youtube.com/@AlQaheranewstv/live"
        ),
        LiveTvChannel(
            id = "bbc_arabic",
            nameAr = "BBC عربي",
            nameEn = "BBC News Arabic",
            networkTag = "BBC Arabic",
            languageCode = "ar",
            streamUrl = "https://www.youtube.com/embed/live_stream?channel=UCelk6aHijZq-GJBBB9YpReA&autoplay=1",
            externalUrl = "https://www.youtube.com/@BBCAra/live"
        ),
        LiveTvChannel(
            id = "france24_ar",
            nameAr = "فرانس 24 عربي",
            nameEn = "France 24 Arabic",
            networkTag = "France 24 AR",
            languageCode = "ar",
            streamUrl = "https://www.youtube.com/@France24_ar/live",
            externalUrl = "https://www.youtube.com/@France24_ar/live"
        ),
        LiveTvChannel(
            id = "dw_ar",
            nameAr = "DW عربية",
            nameEn = "DW Arabic",
            networkTag = "DW AR",
            languageCode = "ar",
            streamUrl = "https://www.youtube.com/@dwarabic/live",
            externalUrl = "https://www.youtube.com/@dwarabic/live"
        )
    )

    val englishChannels = listOf(
        LiveTvChannel(
            id = "aljazeera_en",
            nameAr = "الجزيرة الإنجليزية",
            nameEn = "Al Jazeera English",
            networkTag = "AJE 24/7",
            languageCode = "en",
            streamUrl = "https://www.youtube.com/embed/live_stream?channel=UCNye-wNBqNL5ZzHSJj3l8Bg&autoplay=1",
            externalUrl = "https://www.youtube.com/@aljazeeraenglish/live"
        ),
        LiveTvChannel(
            id = "france24_en",
            nameAr = "فرانس 24 إنجليزي",
            nameEn = "FRANCE 24 English",
            networkTag = "F24 EN",
            languageCode = "en",
            streamUrl = "https://www.youtube.com/embed/live_stream?channel=UCQfwfsi5VrQ8yKZ-UWmAEFg&autoplay=1",
            externalUrl = "https://www.youtube.com/@FRANCE24English/live"
        ),
        LiveTvChannel(
            id = "dw_en",
            nameAr = "DW News English",
            nameEn = "DW News Live",
            networkTag = "DW EN",
            languageCode = "en",
            streamUrl = "https://www.youtube.com/embed/live_stream?channel=UCknLrEdhRCp1aegoMqRaCZg&autoplay=1",
            externalUrl = "https://www.youtube.com/@dwnews/live"
        ),
        LiveTvChannel(
            id = "skynews_en",
            nameAr = "Sky News UK Live",
            nameEn = "Sky News 24/7",
            networkTag = "Sky News",
            languageCode = "en",
            streamUrl = "https://www.youtube.com/embed/live_stream?channel=UCoMdktPbSTixAyNGwb-UYkQ&autoplay=1",
            externalUrl = "https://www.youtube.com/@SkyNews/live"
        )
    )

    return if (language == AppLanguage.EN) {
        englishChannels + arabicChannels
    } else {
        arabicChannels + englishChannels
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LiveStreamsScreen(
    liveVideos: List<NewsVideoItem>,
    isLoadingVideos: Boolean,
    onRefreshVideos: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val strings = LocalNegmStrings.current
    val uriHandler = LocalUriHandler.current
    val channels = remember(lang) { buildLiveTvCatalog(lang) }

    var selectedChannel by remember(channels) { mutableStateOf(channels.first()) }
    var activeVideoItem by remember { mutableStateOf<NewsVideoItem?>(null) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var selectedTab by remember { mutableIntStateOf(0) }

    val activeStreamTitle = activeVideoItem?.title
        ?: if (lang == AppLanguage.EN) selectedChannel.nameEn else selectedChannel.nameAr
    val activeSourceLabel = activeVideoItem?.channelName ?: selectedChannel.networkTag
    val activeEmbedUrl = activeVideoItem?.embedUrl ?: selectedChannel.streamUrl
    val activeExternalUrl = activeVideoItem?.watchUrl ?: selectedChannel.externalUrl

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 900.dp)
                .testTag("live_streams_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(NegmCrimson)
                        )
                        Text(
                            text = strings.live247BannerTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = strings.live247Subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live Player Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("live_player_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            LiveStreamWebView(
                                url = activeEmbedUrl,
                                reloadNonce = reloadNonce,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                color = if (activeVideoItem == null) NegmCrimson else NegmLiveEmerald,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = if (activeVideoItem == null) {
                                        if (lang == AppLanguage.EN) "LIVE 24/7 • ${selectedChannel.networkTag}" else "بث مباشر 24/7 • ${selectedChannel.networkTag}"
                                    } else {
                                        if (lang == AppLanguage.EN) "VIDEO REPORT" else "تقرير مصور"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = NegmWhite,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = activeStreamTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeSourceLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = NegmCrimson
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { reloadNonce++ },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("live_reload_btn")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.reloadStream, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Button(
                                    onClick = { runCatching { uriHandler.openUri(activeExternalUrl) } },
                                    colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("live_open_external_btn")
                                ) {
                                    Icon(Icons.Default.OpenInNew, contentDescription = null, tint = NegmWhite, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.openExternalWatch, color = NegmWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            // Tab Switcher between Live TV Channels & Video Reports
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        leadingIcon = { Icon(Icons.Default.LiveTv, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("${strings.liveTvChannelsTab} (${channels.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NegmCrimson,
                            selectedLabelColor = NegmWhite,
                            selectedLeadingIconColor = NegmWhite
                        ),
                        modifier = Modifier.testTag("live_tab_channels")
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        leadingIcon = { Icon(Icons.Default.VideoLibrary, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("${strings.videoBulletinsTab} (${liveVideos.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NegmCrimson,
                            selectedLabelColor = NegmWhite,
                            selectedLeadingIconColor = NegmWhite
                        ),
                        modifier = Modifier.testTag("live_tab_videos")
                    )
                }
            }

            if (selectedTab == 0) {
                item {
                    SectionHeaderRow(title = strings.liveTvChannelsTab, badge = "${channels.size}")
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(channels, key = { it.id }) { ch ->
                            val isSelected = activeVideoItem == null && selectedChannel.id == ch.id
                            val chTitle = if (lang == AppLanguage.EN) ch.nameEn else ch.nameAr
                            Surface(
                                color = if (isSelected) NegmCrimson else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) NegmCrimson else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .clickable {
                                        activeVideoItem = null
                                        selectedChannel = ch
                                        reloadNonce++
                                    }
                                    .testTag("live_channel_card_${ch.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) NegmWhite else NegmCrimson)
                                    )
                                    Column {
                                        Text(
                                            text = chTitle,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) NegmWhite else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${ch.networkTag} • ${ch.languageCode.uppercase()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) NegmWhite.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Latest Video Reports Section (shown below channel strip in tab 0 too, or full list in tab 1)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeaderRow(
                        title = strings.videoBulletinsTab,
                        badge = "${liveVideos.size}",
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = onRefreshVideos,
                        enabled = !isLoadingVideos,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("live_refresh_videos_btn")
                    ) {
                        if (isLoadingVideos) {
                            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = NegmCrimson)
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp), tint = NegmCrimson)
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(strings.refresh, style = MaterialTheme.typography.labelMedium, color = NegmCrimson)
                    }
                }
            }

            if (isLoadingVideos && liveVideos.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = NegmCrimson)
                    }
                }
            } else if (liveVideos.isEmpty()) {
                item {
                    EmptyNewsState(
                        title = if (lang == AppLanguage.EN) "No video reports loaded yet" else "لم يتم تحميل التقارير المصورة بعد",
                        subtitle = if (lang == AppLanguage.EN) {
                            "Tap Refresh to sync latest video bulletins from Al Arabiya, Al Hadath, BBC, Al Jazeera, France 24, and DW."
                        } else {
                            "اضغط على تحديث لجلب أحدث نشرات الفيديو من العربية والحدث وBBC والجزيرة وDW."
                        },
                        actionLabel = strings.refresh,
                        onActionClick = onRefreshVideos
                    )
                }
            } else {
                items(liveVideos, key = { it.id }) { video ->
                    val playingThis = activeVideoItem?.id == video.id
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                activeVideoItem = video
                                reloadNonce++
                            }
                            .testTag("live_video_item_${video.videoId}"),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (playingThis) NegmCrimson.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (playingThis) NegmCrimson else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 128.dp, height = 82.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            ) {
                                NegmNewsImage(
                                    imageUrl = video.thumbnailUrl,
                                    contentDescription = video.title,
                                    showWatermarkChip = false,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    color = NegmCrimson.copy(alpha = 0.88f),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (playingThis) Icons.Default.PlayCircleFilled else Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            tint = NegmWhite,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = video.channelName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NegmCrimson,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Text(
                                    text = video.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = DateFormatters.formatRelative(video.publishedEpochMs, lang),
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

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun LiveStreamWebView(
    url: String,
    reloadNonce: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val webViewHolder = remember { arrayOfNulls<WebView>(1) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webViewHolder[0]?.stopLoading()
                webViewHolder[0]?.destroy()
            }
        }
    }

    AndroidView(
        factory = {
            WebView(context).apply {
                webViewHolder[0] = this
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    allowFileAccess = false
                    allowContentAccess = false
                    cacheMode = WebSettings.LOAD_DEFAULT
                    userAgentString =
                        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                }
                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        val reqUri = request?.url ?: return false
                        val scheme = reqUri.scheme?.lowercase()
                        val host = reqUri.host?.lowercase().orEmpty()
                        if (scheme != "https") return true
                        val allowed = ALLOWED_LIVE_HOSTS.any { h -> host == h || host.endsWith(".$h") }
                        return !allowed
                    }
                }
                loadUrl(url)
            }
        },
        update = { webView ->
            val currentTag = webView.tag as? String
            val desiredTag = "$url#$reloadNonce"
            if (currentTag != desiredTag) {
                webView.tag = desiredTag
                val parsed = runCatching { Uri.parse(url) }.getOrNull()
                val host = parsed?.host?.lowercase().orEmpty()
                if (parsed?.scheme == "https" && ALLOWED_LIVE_HOSTS.any { h -> host == h || host.endsWith(".$h") }) {
                    webView.loadUrl(url)
                }
            }
        },
        modifier = modifier
    )
}
