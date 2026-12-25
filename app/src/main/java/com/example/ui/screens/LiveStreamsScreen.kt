package com.example.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.runtime.rememberCoroutineScope
import com.example.util.ShareHelper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.AppLanguage
import com.example.data.model.LiveTvChannel
import com.example.data.model.NewsVideoItem
import com.example.ui.components.EmptyNewsState
import com.example.ui.components.NegmNewsImage
import com.example.ui.components.SectionHeaderRow
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalNegmStrings
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmCyanAccent
import com.example.ui.theme.NegmGoldAccent
import com.example.ui.theme.NegmLiveEmerald
import com.example.ui.theme.NegmSapphire
import com.example.ui.theme.NegmWhite
import com.example.util.DateFormatters
import java.util.Locale

private val ALLOWED_LIVE_HOSTS = setOf(
    "youtube.com",
    "www.youtube.com",
    "m.youtube.com",
    "youtube-nocookie.com",
    "www.youtube-nocookie.com",
    "youtu.be",
    "googlevideo.com",
    "ytimg.com",
    "i.ytimg.com",
    "ggpht.com",
    "gstatic.com",
    "accounts.google.com",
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

internal const val NEGM_EMBED_ORIGIN = "https://negmnews.app"

internal fun resolveMobileWatchUrl(rawUrl: String): String {
    val clean = rawUrl.trim()
    val parsed = runCatching { Uri.parse(clean) }.getOrNull() ?: return clean
    val host = parsed.host?.lowercase().orEmpty()
    val path = parsed.path.orEmpty()

    if (host.contains("youtube.com") || host.contains("youtube-nocookie.com")) {
        if (path.startsWith("/embed/live_stream")) {
            val channelId = parsed.getQueryParameter("channel")
            if (!channelId.isNullOrBlank()) {
                return "https://m.youtube.com/channel/$channelId/live"
            }
        }
        if (path.startsWith("/embed/")) {
            val vid = path.removePrefix("/embed/").substringBefore("/").substringBefore("?")
            if (vid.isNotBlank() && vid != "live_stream") {
                return "https://m.youtube.com/watch?v=$vid"
            }
        }
        if (host == "www.youtube.com" || host == "youtube.com") {
            return clean
                .replace("https://www.youtube.com", "https://m.youtube.com")
                .replace("https://youtube.com", "https://m.youtube.com")
        }
    }
    return clean
}

internal fun appendEmbedOriginParams(rawEmbedUrl: String): String {
    val base = rawEmbedUrl.trim()
    val separator = if (base.contains("?")) "&" else "?"
    val sb = StringBuilder(base)
    fun ensureParam(key: String, value: String) {
        if (!base.contains("$key=")) {
            sb.append(if (sb.indexOf("?") >= 0 && !sb.endsWith("?")) "&" else separator)
            sb.append(key).append("=").append(value)
        }
    }
    ensureParam("autoplay", "1")
    ensureParam("playsinline", "1")
    ensureParam("rel", "0")
    ensureParam("modestbranding", "1")
    ensureParam("enablejsapi", "1")
    ensureParam("origin", "https%3A%2F%2Fnegmnews.app")
    ensureParam("widget_referrer", "https%3A%2F%2Fnegmnews.app")
    return sb.toString()
}

internal fun normalizeOwnerLiveEmbedUrl(rawUrl: String): String {
    val clean = rawUrl.trim()
    val parsed = runCatching { Uri.parse(clean) }.getOrNull() ?: return clean
    val host = parsed.host?.lowercase().orEmpty()
    val path = parsed.path.orEmpty()
    if (host.contains("youtube.com") || host.contains("youtu.be")) {
        if (path.startsWith("/embed/")) return clean
        if (host.contains("youtu.be")) {
            val vid = path.trim('/').substringBefore("?")
            if (vid.isNotBlank()) return "https://www.youtube.com/embed/$vid?autoplay=1"
        }
        val watchV = parsed.getQueryParameter("v")
        if (!watchV.isNullOrBlank()) {
            return "https://www.youtube.com/embed/$watchV?autoplay=1"
        }
        val liveMatch = Regex("^/live/([A-Za-z0-9_-]+)").find(path)
        if (liveMatch != null) {
            return "https://www.youtube.com/embed/${liveMatch.groupValues[1]}?autoplay=1"
        }
    }
    return clean
}

internal fun buildInAppStreamHtml(rawUrl: String): String? {
    val clean = rawUrl.trim()
    val lower = clean.lowercase()
    if (lower.endsWith(".m3u8") || lower.endsWith(".mp4") || lower.contains(".m3u8?") || lower.contains(".mp4?")) {
        val safeSrc = clean.replace("\\", "\\\\").replace("\"", "\\\"")
        return """
            <!DOCTYPE html>
            <html lang="ar">
            <head>
                <meta charset="utf-8" />
                <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
                <style>
                    * { box-sizing: border-box; margin: 0; padding: 0; }
                    html, body { width: 100%; height: 100%; background: #0B0D11; overflow: hidden; }
                    video { width: 100%; height: 100%; object-fit: contain; background: #0B0D11; }
                </style>
            </head>
            <body>
                <video src="$safeSrc" controls autoplay playsinline></video>
            </body>
            </html>
        """.trimIndent()
    }
    val isYouTubeEmbed = clean.contains("youtube.com/embed/") || clean.contains("youtube-nocookie.com/embed/")
    if (!isYouTubeEmbed) return null

    val embedSrc = appendEmbedOriginParams(clean)
    val fallbackWatch = resolveMobileWatchUrl(clean)
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")

    return """
        <!DOCTYPE html>
        <html lang="ar">
        <head>
            <meta charset="utf-8" />
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
            <meta name="referrer" content="strict-origin-when-cross-origin" />
            <style>
                * { box-sizing: border-box; margin: 0; padding: 0; }
                html, body { width: 100%; height: 100%; background: #0B0D11; overflow: hidden; }
                iframe { width: 100%; height: 100%; border: 0; display: block; background: #0B0D11; }
            </style>
        </head>
        <body>
            <iframe
                id="negm_yt_player"
                src="$embedSrc"
                allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share; fullscreen"
                allowfullscreen
                referrerpolicy="strict-origin-when-cross-origin">
            </iframe>
            <script>
                (function() {
                    var switched = false;
                    var fallbackUrl = "$fallbackWatch";
                    function switchToDirectPlayer() {
                        if (switched) return;
                        switched = true;
                        window.location.replace(fallbackUrl);
                    }
                    window.addEventListener("message", function(event) {
                        if (!event || !event.data) return;
                        try {
                            var payload = typeof event.data === "string" ? JSON.parse(event.data) : event.data;
                            if (payload && payload.event === "onError") {
                                switchToDirectPlayer();
                            }
                        } catch (e) {}
                    }, false);
                    var frame = document.getElementById("negm_yt_player");
                    if (frame) {
                        frame.addEventListener("load", function() {
                            try {
                                frame.contentWindow.postMessage(JSON.stringify({ event: "listening", id: 1 }), "*");
                            } catch (e) {}
                        });
                    }
                })();
            </script>
        </body>
        </html>
    """.trimIndent()
}

fun buildLiveTvCatalog(language: AppLanguage): List<LiveTvChannel> {
    val arabicChannels = listOf(
        LiveTvChannel(
            id = "alarabiya",
            nameAr = "العربية مباشر",
            nameEn = "Al Arabiya 24/7",
            networkTag = "Al Arabiya",
            languageCode = "ar",
            streamUrl = "https://www.youtube.com/embed/live_stream?channel=UCahpxixMCwoANAftn6IxkTg&autoplay=1",
            externalUrl = "https://m.youtube.com/@AlArabiya/live",
            youtubeChannelId = "UCahpxixMCwoANAftn6IxkTg"
        ),
        LiveTvChannel(
            id = "alhadath",
            nameAr = "الحدث مباشر",
            nameEn = "Al Hadath 24/7",
            networkTag = "Al Hadath",
            languageCode = "ar",
            streamUrl = "https://www.youtube.com/embed/live_stream?channel=UCrj5BGAhtWxDfqbza9T9hqA&autoplay=1",
            externalUrl = "https://m.youtube.com/@AlHadath/live",
            youtubeChannelId = "UCrj5BGAhtWxDfqbza9T9hqA"
        ),
        LiveTvChannel(
            id = "aljazeera_ar",
            nameAr = "الجزيرة مباشر",
            nameEn = "Al Jazeera Arabic",
            networkTag = "Al Jazeera",
            languageCode = "ar",
            streamUrl = "https://www.youtube.com/embed/live_stream?channel=UCfiwzLy-8yKzIbsmZTzxDgw&autoplay=1",
            externalUrl = "https://m.youtube.com/@aljazeera/live",
            youtubeChannelId = "UCfiwzLy-8yKzIbsmZTzxDgw"
        ),
        LiveTvChannel(
            id = "skynews_arabia",
            nameAr = "سكاي نيوز عربية",
            nameEn = "Sky News Arabia",
            networkTag = "Sky News AR",
            languageCode = "ar",
            streamUrl = "https://www.youtube.com/embed/live_stream?channel=UCIJXOvggjKtCagMfxvcCzAA&autoplay=1",
            externalUrl = "https://m.youtube.com/@SkyNewsArabia/live",
            youtubeChannelId = "UCIJXOvggjKtCagMfxvcCzAA"
        ),
        LiveTvChannel(
            id = "alqahera_news",
            nameAr = "القاهرة الإخبارية",
            nameEn = "Al Qahera News",
            networkTag = "Al Qahera",
            languageCode = "ar",
            streamUrl = "https://m.youtube.com/@AlQaheranewstv/live",
            externalUrl = "https://m.youtube.com/@AlQaheranewstv/live"
        ),
        LiveTvChannel(
            id = "bbc_arabic",
            nameAr = "BBC عربي",
            nameEn = "BBC News Arabic",
            networkTag = "BBC Arabic",
            languageCode = "ar",
            streamUrl = "https://www.youtube.com/embed/live_stream?channel=UCelk6aHijZq-GJBBB9YpReA&autoplay=1",
            externalUrl = "https://m.youtube.com/@BBCAra/live",
            youtubeChannelId = "UCelk6aHijZq-GJBBB9YpReA"
        ),
        LiveTvChannel(
            id = "france24_ar",
            nameAr = "فرانس 24 عربي",
            nameEn = "France 24 Arabic",
            networkTag = "France 24 AR",
            languageCode = "ar",
            streamUrl = "https://m.youtube.com/@France24_ar/live",
            externalUrl = "https://m.youtube.com/@France24_ar/live"
        ),
        LiveTvChannel(
            id = "dw_ar",
            nameAr = "DW عربية",
            nameEn = "DW Arabic",
            networkTag = "DW AR",
            languageCode = "ar",
            streamUrl = "https://m.youtube.com/@dwarabic/live",
            externalUrl = "https://m.youtube.com/@dwarabic/live"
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
            externalUrl = "https://m.youtube.com/@aljazeeraenglish/live",
            youtubeChannelId = "UCNye-wNBqNL5ZzHSJj3l8Bg"
        ),
        LiveTvChannel(
            id = "france24_en",
            nameAr = "فرانس 24 إنجليزي",
            nameEn = "FRANCE 24 English",
            networkTag = "F24 EN",
            languageCode = "en",
            streamUrl = "https://www.youtube.com/embed/live_stream?channel=UCQfwfsi5VrQ8yKZ-UWmAEFg&autoplay=1",
            externalUrl = "https://m.youtube.com/@FRANCE24English/live",
            youtubeChannelId = "UCQfwfsi5VrQ8yKZ-UWmAEFg"
        ),
        LiveTvChannel(
            id = "dw_en",
            nameAr = "DW News English",
            nameEn = "DW News Live",
            networkTag = "DW EN",
            languageCode = "en",
            streamUrl = "https://www.youtube.com/embed/live_stream?channel=UCknLrEdhRCp1aegoMqRaCZg&autoplay=1",
            externalUrl = "https://m.youtube.com/@dwnews/live",
            youtubeChannelId = "UCknLrEdhRCp1aegoMqRaCZg"
        ),
        LiveTvChannel(
            id = "skynews_en",
            nameAr = "Sky News UK Live",
            nameEn = "Sky News 24/7",
            networkTag = "Sky News",
            languageCode = "en",
            streamUrl = "https://www.youtube.com/embed/live_stream?channel=UCoMdktPbSTixAyNGwb-UYkQ&autoplay=1",
            externalUrl = "https://m.youtube.com/@SkyNews/live",
            youtubeChannelId = "UCoMdktPbSTixAyNGwb-UYkQ"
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
    onRefreshVideos: () -> Unit,
    isOwnerStaff: Boolean = false,
    ownerLiveActive: Boolean = false,
    ownerLiveTitle: String = "",
    ownerLiveUrl: String = "",
    onCreateReelPoster: ((NewsVideoItem) -> Unit)? = null,
    onCopyVideoLink: ((NewsVideoItem) -> Unit)? = null,
    onShareVideo: ((NewsVideoItem) -> Unit)? = null,
    onOpenReels: () -> Unit = {},
    publishedCount: Int = 0
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lang = LocalAppLanguage.current
    val strings = LocalNegmStrings.current
    val baseChannels = remember(lang) { buildLiveTvCatalog(lang) }
    val ownerChannel = remember(ownerLiveActive, ownerLiveTitle, ownerLiveUrl, lang) {
        if (ownerLiveActive && ownerLiveUrl.isNotBlank()) {
            LiveTvChannel(
                id = "owner_live",
                nameAr = ownerLiveTitle.ifBlank { "البث المباشر الخاص • المالك" },
                nameEn = ownerLiveTitle.ifBlank { "Owner Live Broadcast" },
                networkTag = "NEGM LIVE",
                languageCode = lang.code,
                streamUrl = normalizeOwnerLiveEmbedUrl(ownerLiveUrl),
                externalUrl = ownerLiveUrl.trim()
            )
        } else null
    }
    val channels = remember(baseChannels, ownerChannel) {
        if (ownerChannel != null) listOf(ownerChannel) + baseChannels else baseChannels
    }

    var selectedChannel by remember(channels) { mutableStateOf(channels.first()) }
    var activeVideoItem by remember { mutableStateOf<NewsVideoItem?>(null) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var videoFilter by remember { mutableStateOf("all") }
    var isReelsMode by remember { mutableStateOf(false) }
    var useDirectInAppPlayer by remember { mutableStateOf(false) }
    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    val filteredVideos = remember(liveVideos, videoFilter) {
        when (videoFilter) {
            "promo" -> liveVideos.filter { it.isPromoOrSpotlight() }.ifEmpty { liveVideos }
            "ar" -> liveVideos.filter { it.languageCode == "ar" }
            "en" -> liveVideos.filter { it.languageCode == "en" }
            else -> liveVideos
        }
    }

    val activeStreamTitle = activeVideoItem?.title
        ?: if (lang == AppLanguage.EN) selectedChannel.nameEn else selectedChannel.nameAr
    val activeSourceLabel = activeVideoItem?.channelName ?: selectedChannel.networkTag
    val activeEmbedUrl = activeVideoItem?.embedUrl ?: selectedChannel.streamUrl
    val activeDirectUrl = activeVideoItem?.watchUrl?.let { resolveMobileWatchUrl(it) }
        ?: selectedChannel.externalUrl.ifBlank { resolveMobileWatchUrl(selectedChannel.streamUrl) }
    val effectivePlayerUrl = if (useDirectInAppPlayer) activeDirectUrl else activeEmbedUrl

    // Full-screen in-app video dialog when user taps fullscreen inside the player
    val fsView = customFullscreenView
    if (fsView != null) {
        BackHandler {
            runCatching { customViewCallback?.onCustomViewHidden() }
            customFullscreenView = null
            customViewCallback = null
        }
        Dialog(
            onDismissRequest = {
                runCatching { customViewCallback?.onCustomViewHidden() }
                customFullscreenView = null
                customViewCallback = null
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                AndroidView(
                    factory = { ctx ->
                        FrameLayout(ctx).apply {
                            (fsView.parent as? ViewGroup)?.removeView(fsView)
                            addView(
                                fsView,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = {
                        runCatching { customViewCallback?.onCustomViewHidden() }
                        customFullscreenView = null
                        customViewCallback = null
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .background(Color.Black.copy(alpha = 0.65f), CircleShape)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق ملء الشاشة", tint = NegmWhite)
                }
            }
        }
    }

    if (isReelsMode && filteredVideos.isNotEmpty()) {
        BackHandler { isReelsMode = false }
        VerticalSnapReelsOverlay(
            videos = filteredVideos,
            isOwnerStaff = isOwnerStaff,
            lang = lang,
            onClose = { isReelsMode = false },
            onCopyVideoLink = { vid ->
                if (onCopyVideoLink != null) onCopyVideoLink(vid)
                else ShareHelper.copyPlainText(context, vid.title, vid.watchUrl)
            },
            onShareVideo = { vid ->
                if (onShareVideo != null) onShareVideo(vid)
                else ShareHelper.shareVideoLink(context, vid, lang == AppLanguage.EN)
            },
            onCreateReelPoster = onCreateReelPoster,
            onShowFullscreen = { view, cb ->
                customFullscreenView = view
                customViewCallback = cb
            },
            onHideFullscreen = {
                customFullscreenView = null
                customViewCallback = null
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 900.dp)
                .testTag("live_streams_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 0. Newsroom Desk • Reels • Live Broadcast Hub (moved from Home)
            item(key = "live_newsroom_hub") {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (lang == AppLanguage.EN) "NEGM Newsroom & Reels" else "غرفة الأخبار والريلز",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (lang == AppLanguage.EN) {
                                    "24/7 Live Desk • $publishedCount stories published"
                                } else {
                                    "بث مباشر متواصل • $publishedCount خبر منشور"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = onOpenReels,
                            colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("live_open_reels_btn")
                        ) {
                            Text(
                                text = if (lang == AppLanguage.EN) "Open Reels" else "فتح الريلز",
                                color = NegmWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 1. FIRST: Broadcast Header + Mode Tabs
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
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
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Text(
                            text = strings.live247Subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (ownerChannel != null) {
                item {
                    Surface(
                        color = NegmCrimson.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, NegmCrimson),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                activeVideoItem = null
                                selectedChannel = ownerChannel
                                reloadNonce++
                            }
                            .testTag("owner_live_featured_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(color = NegmCrimson, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = if (lang == AppLanguage.EN) "ON AIR • OWNER LIVE" else "بث مبثوث • المالك",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = NegmWhite,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = ownerChannel.nameAr,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 2. SECOND: Instant Channel Zapper Strip ABOVE the player for rapid channel switching
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                selectedContainerColor = NegmSapphire,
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

                    if (selectedTab == 0) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(channels, key = { it.id }) { ch ->
                                val isSelected = activeVideoItem == null && selectedChannel.id == ch.id
                                val chTitle = if (lang == AppLanguage.EN) ch.nameEn else ch.nameAr
                                Surface(
                                    color = if (isSelected) Color.Transparent else MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) NegmCyanAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .then(
                                            if (isSelected) {
                                                Modifier.background(
                                                    Brush.horizontalGradient(listOf(NegmSapphire, NegmCyanAccent))
                                                )
                                            } else Modifier
                                        )
                                        .clickable {
                                            activeVideoItem = null
                                            selectedChannel = ch
                                            useDirectInAppPlayer = false
                                            reloadNonce++
                                        }
                                        .testTag("live_channel_card_${ch.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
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
            }

            // 3. THIRD: Cinema Theater Player Card (100% Inside the App)
            // Shown immediately on Live Channels tab, or on Video Bulletins tab once a report is tapped
            if (selectedTab == 0 || activeVideoItem != null) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("live_player_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                                    .background(Color(0xFF0A0C10))
                            ) {
                                LiveStreamWebView(
                                    url = effectivePlayerUrl,
                                    reloadNonce = reloadNonce,
                                    preferEmbedWrapper = !useDirectInAppPlayer,
                                    onShowCustomView = { view, cb ->
                                        customFullscreenView = view
                                        customViewCallback = cb
                                    },
                                    onHideCustomView = {
                                        customFullscreenView = null
                                        customViewCallback = null
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    color = if (activeVideoItem == null) NegmCrimson else NegmLiveEmerald,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = if (activeVideoItem == null) {
                                            if (lang == AppLanguage.EN) "LIVE IN-APP • ${selectedChannel.networkTag}" else "بث مباشر داخل التطبيق • ${selectedChannel.networkTag}"
                                        } else {
                                            if (lang == AppLanguage.EN) "IN-APP VIDEO" else "فيديو داخل التطبيق"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = NegmWhite,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = activeStreamTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = activeSourceLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = NegmCyanAccent
                                )
                                activeVideoItem?.let { currentVideo ->
                                    Text(
                                        text = currentVideo.resolvedDescription(lang == AppLanguage.EN),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("live_player_video_description")
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { reloadNonce++ },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("live_reload_btn")
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.reloadStream, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Button(
                                        onClick = {
                                            useDirectInAppPlayer = !useDirectInAppPlayer
                                            reloadNonce++
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NegmSapphire),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1.2f)
                                            .testTag("live_switch_in_app_mode_btn")
                                    ) {
                                        Icon(Icons.Default.Tv, contentDescription = null, tint = NegmWhite, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (useDirectInAppPlayer) {
                                                if (lang == AppLanguage.EN) "Embedded Player" else "المشغل المدمج السريع"
                                            } else {
                                                if (lang == AppLanguage.EN) "Direct In-App Stream" else "تشغيل البث المباشر الكامل"
                                            },
                                            color = NegmWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                activeVideoItem?.let { currentVideo ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                if (onCopyVideoLink != null) {
                                                    onCopyVideoLink(currentVideo)
                                                } else {
                                                    ShareHelper.copyPlainText(context, currentVideo.title, currentVideo.watchUrl)
                                                }
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("live_video_copy_link_btn")
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (lang == AppLanguage.EN) "Copy Link" else "نسخ الرابط", maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                if (onShareVideo != null) {
                                                    onShareVideo(currentVideo)
                                                } else {
                                                    ShareHelper.shareVideoLink(context, currentVideo, lang == AppLanguage.EN)
                                                }
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("live_video_share_btn")
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(strings.share, maxLines = 1)
                                        }
                                        if (isOwnerStaff && onCreateReelPoster != null) {
                                            Button(
                                                onClick = { onCreateReelPoster(currentVideo) },
                                                colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .weight(1.4f)
                                                    .testTag("live_player_owner_publish_btn")
                                            ) {
                                                Icon(Icons.Default.Share, contentDescription = null, tint = NegmWhite, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = if (lang == AppLanguage.EN) "Owner: FB / TikTok" else "نشر المالك (FB / تيك توك)",
                                                    color = NegmWhite,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                } ?: Spacer(Modifier.height(6.dp))
                            }
                        }
                    }
                }
            }

            // 4. FOURTH: Multi-Network Reels 9:16 & Video Bulletins Showcase
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeaderRow(
                            title = if (isReelsMode) {
                                if (lang == AppLanguage.EN) "Reels & Promos 9:16" else "ريلز وإعلانات إخبارية 9:16"
                            } else {
                                strings.videoBulletinsTab
                            },
                            badge = "${filteredVideos.size}",
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = isReelsMode,
                                onClick = { isReelsMode = !isReelsMode },
                                label = {
                                    Text(
                                        text = if (lang == AppLanguage.EN) "Reels 9:16" else "وضع ريلز",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NegmCrimson,
                                    selectedLabelColor = NegmWhite
                                ),
                                modifier = Modifier.testTag("live_reels_mode_toggle")
                            )
                            OutlinedButton(
                                onClick = onRefreshVideos,
                                enabled = !isLoadingVideos,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("live_refresh_videos_btn")
                            ) {
                                if (isLoadingVideos) {
                                    CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = NegmCyanAccent)
                                } else {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp), tint = NegmCyanAccent)
                                }
                                Spacer(Modifier.width(4.dp))
                                Text(strings.refresh, style = MaterialTheme.typography.labelMedium, color = NegmCyanAccent)
                            }
                        }
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("live_video_filter_row")
                    ) {
                        val filters = listOf(
                            "all" to (if (lang == AppLanguage.EN) "All Channels" else "جميع الشبكات"),
                            "promo" to (if (lang == AppLanguage.EN) "Promos & Live Clips" else "برومو وإعلانات ومقتطفات"),
                            "ar" to (if (lang == AppLanguage.EN) "Arabic Networks" else "القنوات العربية"),
                            "en" to (if (lang == AppLanguage.EN) "Global Networks" else "الشبكات العالمية")
                        )
                        items(filters, key = { it.first }) { (key, label) ->
                            FilterChip(
                                selected = videoFilter == key,
                                onClick = { videoFilter = key },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NegmCyanAccent.copy(alpha = 0.22f),
                                    selectedLabelColor = NegmCyanAccent
                                ),
                                modifier = Modifier.testTag("live_video_filter_$key")
                            )
                        }
                    }
                }
            }

            if (isLoadingVideos && filteredVideos.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = NegmCyanAccent)
                    }
                }
            } else if (filteredVideos.isEmpty()) {
                item {
                    EmptyNewsState(
                        title = if (lang == AppLanguage.EN) "No video reports loaded yet" else "لم يتم تحميل التقارير المصورة بعد",
                        subtitle = if (lang == AppLanguage.EN) {
                            "Tap Refresh to sync latest video bulletins from Al Arabiya, Al Hadath, Al Jazeera, Sky News, BBC, France 24, and DW."
                        } else {
                            "اضغط على تحديث لجلب أحدث نشرات الفيديو من العربية والحدث والجزيرة وسكاي نيوز وBBC وDW."
                        },
                        actionLabel = strings.refresh,
                        onActionClick = onRefreshVideos
                    )
                }
            } else {
                items(filteredVideos, key = { it.id }) { video ->
                    val playingThis = activeVideoItem?.id == video.id
                    val isPromo = video.isPromoOrSpotlight()
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                activeVideoItem = video
                                useDirectInAppPlayer = false
                                reloadNonce++
                            }
                            .testTag("live_video_item_${video.videoId}"),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (playingThis) NegmSapphire.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (playingThis) NegmCrimson else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                        )
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (isReelsMode) 280.dp else 182.dp)
                            ) {
                                NegmNewsImage(
                                    imageUrl = video.thumbnailUrl,
                                    contentDescription = video.title,
                                    showWatermarkChip = false,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0.0f to Color.Transparent,
                                                1.0f to Color(0xCC070C17)
                                            )
                                        )
                                )
                                Surface(
                                    color = if (playingThis) NegmCyanAccent else NegmCrimson,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(50.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (playingThis) Icons.Default.PlayCircleFilled else Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            tint = NegmWhite,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                                Surface(
                                    color = Color(0xCC0F172A),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = video.channelName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NegmGoldAccent,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                if (isPromo || isReelsMode) {
                                    Surface(
                                        color = NegmCrimson.copy(alpha = 0.9f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(10.dp)
                                    ) {
                                        Text(
                                            text = if (isPromo) {
                                                if (lang == AppLanguage.EN) "PROMO • REEL" else "برومو • ريلز"
                                            } else {
                                                "REELS 9:16"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NegmWhite,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = video.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = video.resolvedDescription(lang == AppLanguage.EN),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = DateFormatters.formatRelative(video.publishedEpochMs, lang),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = {
                                                if (onCopyVideoLink != null) {
                                                    onCopyVideoLink(video)
                                                } else {
                                                    ShareHelper.copyPlainText(context, video.title, video.watchUrl)
                                                }
                                            },
                                            modifier = Modifier
                                                .size(32.dp)
                                                .testTag("video_copy_link_btn_${video.videoId}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ContentCopy,
                                                contentDescription = if (lang == AppLanguage.EN) "Copy video link" else "نسخ رابط الفيديو",
                                                tint = NegmCyanAccent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        if (isOwnerStaff && onCreateReelPoster != null) {
                                            Surface(
                                                color = NegmCrimson.copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(0.8.dp, NegmCrimson.copy(alpha = 0.55f)),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { onCreateReelPoster(video) }
                                                    .testTag("video_reel_poster_btn_${video.videoId}")
                                            ) {
                                                Text(
                                                    text = if (lang == AppLanguage.EN) "Owner: FB / TikTok 9:16" else "نشر المالك • فيسبوك / تيك توك",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = NegmCrimson,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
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
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun LiveStreamWebView(
    url: String,
    reloadNonce: Int,
    preferEmbedWrapper: Boolean,
    onShowCustomView: (View, WebChromeClient.CustomViewCallback) -> Unit,
    onHideCustomView: () -> Unit,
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
                setBackgroundColor(android.graphics.Color.parseColor("#0B0D11"))
                runCatching {
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                }
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    allowFileAccess = false
                    allowContentAccess = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    cacheMode = WebSettings.LOAD_DEFAULT
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    userAgentString =
                        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                        if (view != null && callback != null) {
                            onShowCustomView(view, callback)
                        }
                    }

                    override fun onHideCustomView() {
                        onHideCustomView()
                    }
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        val reqUri = request?.url ?: return false
                        val scheme = reqUri.scheme?.lowercase()
                        val host = reqUri.host?.lowercase().orEmpty()
                        // Strictly block external app redirects (intent://, vnd.youtube://) so video stays in-app
                        if (scheme != "https") return true
                        val allowed = ALLOWED_LIVE_HOSTS.any { h -> host == h || host.endsWith(".$h") } ||
                            url.startsWith("https://")
                        return !allowed
                    }

                    override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
                        runCatching {
                            view?.stopLoading()
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                loadTargetIntoWebView(view ?: return true, url, preferEmbedWrapper)
                            }
                        }
                        return true
                    }
                }
                loadTargetIntoWebView(this, url, preferEmbedWrapper)
            }
        },
        update = { webView ->
            val currentTag = webView.tag as? String
            val desiredTag = "$url#$preferEmbedWrapper#$reloadNonce"
            if (currentTag != desiredTag) {
                webView.tag = desiredTag
                loadTargetIntoWebView(webView, url, preferEmbedWrapper)
            }
        },
        modifier = modifier
    )
}

private fun loadTargetIntoWebView(
    webView: WebView,
    url: String,
    preferEmbedWrapper: Boolean
) {
    val parsed = runCatching { Uri.parse(url) }.getOrNull()
    val host = parsed?.host?.lowercase().orEmpty()
    val isHttps = parsed?.scheme == "https" && host.isNotBlank()
    if (!isHttps) return

    val htmlWrapper = if (preferEmbedWrapper) buildInAppStreamHtml(url) else null
    if (htmlWrapper != null) {
        webView.loadDataWithBaseURL(
            "$NEGM_EMBED_ORIGIN/",
            htmlWrapper,
            "text/html",
            "utf-8",
            null
        )
    } else {
        webView.loadUrl(
            url,
            mapOf("Referer" to "https://m.youtube.com/")
        )
    }
}

@Composable
private fun VerticalSnapReelsOverlay(
    videos: List<NewsVideoItem>,
    isOwnerStaff: Boolean,
    lang: AppLanguage,
    onClose: () -> Unit,
    onCopyVideoLink: (NewsVideoItem) -> Unit,
    onShareVideo: (NewsVideoItem) -> Unit,
    onCreateReelPoster: ((NewsVideoItem) -> Unit)?,
    onShowFullscreen: (View, WebChromeClient.CustomViewCallback) -> Unit,
    onHideFullscreen: () -> Unit
) {
    val context = LocalContext.current
    val pagerState = rememberPagerState(pageCount = { videos.size })
    var playingVideoId by remember { mutableStateOf<String?>(null) }
    var speakingVideoId by remember { mutableStateOf<String?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    var ttsInstance by remember { mutableStateOf<TextToSpeech?>(null) }
    var activeReelUtteranceId by remember { mutableStateOf<String?>(null) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    DisposableEffect(context) {
        var localTts: TextToSpeech? = null
        runCatching {
            localTts = TextToSpeech(context) { status ->
                mainHandler.post {
                    ttsReady = (status == TextToSpeech.SUCCESS)
                }
            }.apply {
                setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        mainHandler.post {
                            if (activeReelUtteranceId == null || utteranceId == activeReelUtteranceId) {
                                speakingVideoId = null
                                activeReelUtteranceId = null
                            }
                        }
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        mainHandler.post {
                            speakingVideoId = null
                            activeReelUtteranceId = null
                        }
                    }
                })
            }
            ttsInstance = localTts
        }
        onDispose {
            runCatching {
                localTts?.stop()
                localTts?.shutdown()
            }
            ttsInstance = null
            ttsReady = false
            speakingVideoId = null
            activeReelUtteranceId = null
        }
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .testTag("vertical_snap_reels_overlay")
        ) {
            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val video = videos[page]
                val isPlayingHere = playingVideoId == video.id
                val isSpeakingHere = speakingVideoId == video.id
                val isPromo = video.isPromoOrSpotlight()

                Box(modifier = Modifier.fillMaxSize()) {
                    if (isPlayingHere) {
                        LiveStreamWebView(
                            url = video.embedUrl.ifBlank { resolveMobileWatchUrl(video.watchUrl) },
                            reloadNonce = page + 100,
                            preferEmbedWrapper = true,
                            onShowCustomView = onShowFullscreen,
                            onHideCustomView = onHideFullscreen,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .fillMaxWidth()
                                .aspectRatio(9f / 16f)
                        )
                    } else {
                        NegmNewsImage(
                            imageUrl = video.thumbnailUrl,
                            contentDescription = video.title,
                            showWatermarkChip = false,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color(0xAA070C17),
                                    0.35f to Color.Transparent,
                                    0.65f to Color.Transparent,
                                    1.0f to Color(0xEE070C17)
                                )
                            )
                    )

                    if (!isPlayingHere) {
                        Surface(
                            color = NegmCrimson.copy(alpha = 0.92f),
                            shape = CircleShape,
                            shadowElevation = 8.dp,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(72.dp)
                                .clickable { playingVideoId = video.id }
                                .testTag("reel_play_btn_${video.videoId}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = if (lang == AppLanguage.EN) "Play Reel" else "تشغيل الريل",
                                    tint = NegmWhite,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }
                    }

                    // Bottom Metadata Scrim
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(start = 16.dp, end = 86.dp, bottom = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(color = NegmCrimson, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = if (isPromo) "PROMO • 9:16" else "REELS 9:16",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = NegmWhite,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Surface(color = Color(0xCC0F172A), shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = video.channelName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = NegmGoldAccent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = video.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = NegmWhite,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = video.resolvedDescription(lang == AppLanguage.EN),
                            style = MaterialTheme.typography.bodySmall,
                            color = NegmWhite.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = DateFormatters.formatRelative(video.publishedEpochMs, lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = NegmCyanAccent
                        )
                    }

                    // Right-side Reels Action Rail
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .navigationBarsPadding()
                            .padding(end = 12.dp, bottom = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ReelRailActionButton(
                            icon = if (isSpeakingHere) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            label = if (lang == AppLanguage.EN) "Voice" else "استمع",
                            tint = if (isSpeakingHere) NegmCrimson else NegmWhite,
                            enabled = true,
                            testTag = "reel_tts_btn_${video.videoId}",
                            onClick = {
                                val tts = ttsInstance
                                if (isSpeakingHere) {
                                    runCatching { tts?.stop() }
                                    speakingVideoId = null
                                    activeReelUtteranceId = null
                                } else if (tts == null || !ttsReady) {
                                    Toast.makeText(
                                        context,
                                        if (lang == AppLanguage.EN) "Voice engine initializing..." else "جاري تجهيز القراءة الصوتية...",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    resolveAndSetTtsLanguage(tts, video.languageCode == "en")
                                    val script = "${video.channelName}. ${video.title}. ${video.resolvedDescription(video.languageCode == "en")}"
                                    val uid = speakChunkedScript(tts, script, "reel_${video.id}")
                                    if (uid != null) {
                                        activeReelUtteranceId = uid
                                        speakingVideoId = video.id
                                    }
                                }
                            }
                        )
                        ReelRailActionButton(
                            icon = Icons.Default.ContentCopy,
                            label = if (lang == AppLanguage.EN) "Copy" else "نسخ",
                            testTag = "reel_copy_btn_${video.videoId}",
                            onClick = { onCopyVideoLink(video) }
                        )
                        ReelRailActionButton(
                            icon = Icons.Default.Share,
                            label = if (lang == AppLanguage.EN) "Share" else "مشاركة",
                            testTag = "reel_share_btn_${video.videoId}",
                            onClick = { onShareVideo(video) }
                        )
                        if (isOwnerStaff && onCreateReelPoster != null) {
                            ReelRailActionButton(
                                icon = Icons.Default.MovieCreation,
                                label = if (lang == AppLanguage.EN) "Studio" else "نشر MP4",
                                tint = NegmGoldAccent,
                                testTag = "reel_studio_btn_${video.videoId}",
                                onClick = {
                                    onClose()
                                    onCreateReelPoster(video)
                                }
                            )
                        }
                    }
                }
            }

            // Floating Top Header over Pager
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color(0xCC0F172A),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NegmGoldAccent.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "NEGM REELS • ${pagerState.currentPage + 1}/${videos.size}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = NegmWhite,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(44.dp)
                        .background(Color(0xCC0F172A), CircleShape)
                        .testTag("close_vertical_reels_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = if (lang == AppLanguage.EN) "Close Reels" else "إغلاق الريلز",
                        tint = NegmWhite
                    )
                }
            }
        }
    }
}

@Composable
private fun ReelRailActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = NegmWhite,
    enabled: Boolean = true,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
    ) {
        Surface(
            color = Color(0xB30F172A),
            shape = CircleShape,
            border = BorderStroke(1.dp, NegmWhite.copy(alpha = 0.25f)),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = NegmWhite,
            fontWeight = FontWeight.Bold
        )
    }
}

