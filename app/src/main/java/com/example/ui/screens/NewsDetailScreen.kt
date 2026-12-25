package com.example.ui.screens

import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.derivedStateOf
import com.example.data.local.NegmLocalExtrasStore
import com.example.ui.components.ArticlePowerToolsCard
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ArticleComment
import com.example.data.model.AuthUserSession
import com.example.data.model.NewsArticle
import com.example.ui.components.EmptyNewsState
import com.example.ui.components.NegmNewsImage
import com.example.ui.components.NewsHorizontalCard
import com.example.ui.components.PulsingBreakingBadge
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.VerifiedJournalistBadge
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalNegmStrings
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmCyanAccent
import com.example.ui.theme.NegmFacebookBlue
import com.example.ui.theme.NegmGoldAccent
import com.example.ui.theme.NegmLiveEmerald
import com.example.ui.theme.NegmSapphire
import com.example.ui.theme.NegmWhite
import com.example.util.DateFormatters
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewsDetailScreen(
    article: NewsArticle?,
    relatedArticles: List<NewsArticle>,
    comments: List<ArticleComment>,
    commentsEnabled: Boolean,
    isBookmarked: Boolean,
    session: AuthUserSession?,
    isEnrichingFullContent: Boolean = false,
    isOwnerStaff: Boolean = false,
    autoListenRequested: Boolean = false,
    onConsumeAutoListen: () -> Unit = {},
    onOpenAiAssistant: ((NewsArticle) -> Unit)? = null,
    onFacebookPost: ((NewsArticle) -> Unit)? = null,
    onRecordView: (String) -> Unit,
    onToggleBookmark: (NewsArticle) -> Unit,
    onShareArticle: (NewsArticle) -> Unit,
    onCopyLink: (NewsArticle) -> Unit,
    onSubmitComment: (newsId: String, text: String, parentCommentId: String, onDone: () -> Unit) -> Unit,
    onEditComment: (commentId: String, newText: String, onDone: () -> Unit) -> Unit = { _, _, cb -> cb() },
    onToggleCommentLike: (commentId: String) -> Unit = {},
    onDeleteComment: (commentId: String) -> Unit,
    onOpenArticle: (NewsArticle) -> Unit,
    onOpenCategory: (String) -> Unit,
    onNavigateToLogin: () -> Unit,
    printingEnabled: Boolean = true,
    defaultSpeechRate: Float = 1.0f,
    keepScreenOnReading: Boolean = false,
    showReadingTime: Boolean = true,
    onWhatsAppShare: ((NewsArticle) -> Unit)? = null,
    onPinShortcut: ((NewsArticle) -> Unit)? = null,
    onPrintArticle: ((NewsArticle) -> Unit)? = null,
    onOpenOwnerProfile: (() -> Unit)? = null,
    followedTopics: Set<String> = emptySet(),
    followedJournalists: Set<String> = emptySet(),
    onToggleFollowTopic: ((String) -> Unit)? = null,
    onToggleFollowJournalist: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val lang = LocalAppLanguage.current
    val strings = LocalNegmStrings.current
    var showFullSourceNotice by remember { mutableStateOf(false) }
    var commentDraft by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<ArticleComment?>(null) }
    var editingCommentId by remember { mutableStateOf<String?>(null) }
    var editingText by remember { mutableStateOf("") }
    var fontMultiplier by remember { mutableFloatStateOf(1.0f) }
    var speechSpeed by remember(defaultSpeechRate) { mutableFloatStateOf(defaultSpeechRate.coerceIn(0.75f, 2.0f)) }
    var ttsReady by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var ttsInstance by remember { mutableStateOf<TextToSpeech?>(null) }
    var activeLastUtteranceId by remember { mutableStateOf<String?>(null) }
    var pendingAutoSpeak by remember { mutableStateOf(false) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    val startAnchorSpeech: (NewsArticle, Float) -> Unit = { targetArticle, rate ->
        val tts = ttsInstance
        if (tts == null || !ttsReady) {
            pendingAutoSpeak = true
            Toast.makeText(
                context,
                if (strings.isEnglish) "Preparing voice engine..." else "جاري تجهيز محرك القراءة الصوتية...",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            val isEnglishStory = targetArticle.languageCode == "en"
            resolveAndSetTtsLanguage(tts, isEnglishStory)
            runCatching { tts.setSpeechRate(rate) }
            val script = buildAnchorBriefingScript(targetArticle, isEnglishStory)
            val lastId = speakChunkedScript(tts, script, "negm_${targetArticle.id}")
            if (lastId != null) {
                activeLastUtteranceId = lastId
                isSpeaking = true
            } else {
                isSpeaking = false
                Toast.makeText(
                    context,
                    if (strings.isEnglish) "Unable to start speech engine on this device." else "تعذّر تشغيل القراءة الصوتية على هذا الجهاز.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    DisposableEffect(context) {
        var localTts: TextToSpeech? = null
        runCatching {
            localTts = TextToSpeech(context) { status ->
                mainHandler.post {
                    ttsReady = (status == TextToSpeech.SUCCESS)
                }
            }.apply {
                setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        mainHandler.post { isSpeaking = true }
                    }
                    override fun onDone(utteranceId: String?) {
                        mainHandler.post {
                            if (activeLastUtteranceId == null || utteranceId == activeLastUtteranceId) {
                                isSpeaking = false
                                activeLastUtteranceId = null
                            }
                        }
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        mainHandler.post {
                            isSpeaking = false
                            activeLastUtteranceId = null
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
            isSpeaking = false
            activeLastUtteranceId = null
        }
    }

    DisposableEffect(context, keepScreenOnReading) {
        val window = generateSequence(context) { (it as? ContextWrapper)?.baseContext }
            .filterIsInstance<Activity>()
            .firstOrNull()?.window
        if (keepScreenOnReading) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (keepScreenOnReading) {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    LaunchedEffect(article?.id) {
        if (article != null) {
            onRecordView(article.id)
        }
    }

    LaunchedEffect(ttsReady, autoListenRequested, pendingAutoSpeak, article?.id) {
        if (ttsReady && (autoListenRequested || pendingAutoSpeak) && article != null) {
            pendingAutoSpeak = false
            startAnchorSpeech(article, speechSpeed)
            if (autoListenRequested) onConsumeAutoListen()
        }
    }

    if (article == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            EmptyNewsState(
                title = if (strings.isEnglish) "Article unavailable" else "الخبر غير متوفر",
                subtitle = if (strings.isEnglish) "This article may have been removed or the link is incomplete." else "قد يكون الخبر قد أُزيل أو أن الرابط غير مكتمل."
            )
        }
        return
    }

    val extrasStore = remember(context) { NegmLocalExtrasStore(context) }
    val detailListState = rememberLazyListState()
    var distractionFree by remember { mutableStateOf(false) }
    val readingProgress by remember {
        derivedStateOf {
            val total = detailListState.layoutInfo.totalItemsCount.coerceAtLeast(1)
            ((detailListState.firstVisibleItemIndex + 1).toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Reading Progress Bar (#51)
            LinearProgressIndicator(
                progress = { readingProgress },
                modifier = Modifier.fillMaxWidth().height(3.dp).testTag("detail_reading_progress")
            )
            LazyColumn(
                state = detailListState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp)
                    .align(Alignment.CenterHorizontally)
                    .testTag("news_detail_screen"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            // Immersive Cover Image with Overlaid Category, Breaking & Views
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(274.dp)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    NegmNewsImage(
                        imageUrl = article.imageUrl,
                        contentDescription = article.title,
                        showWatermarkChip = true,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color(0x66070C17),
                                    0.4f to Color.Transparent,
                                    1.0f to Color(0x88070C17)
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (article.breaking) {
                                PulsingBreakingBadge(label = strings.breakingLabel)
                            }
                            Surface(
                                color = Color(0xCC0B0E14),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(0.8.dp, NegmCrimson.copy(alpha = 0.72f)),
                                modifier = Modifier.clickable { onOpenCategory(article.categoryId) }
                            ) {
                                Text(
                                    text = article.categoryName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = NegmWhite,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Surface(
                            color = Color(0xCC0F172A),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Visibility,
                                    contentDescription = strings.viewsSuffix,
                                    tint = NegmGoldAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "${article.viewsCount} ${strings.viewsSuffix}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NegmWhite
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (strings.isEnglish) {
                        "Photo: ${article.sourceName.ifBlank { "NEGM NEWS" }}"
                    } else {
                        "مصدر الصورة: ${article.sourceName.ifBlank { "نجم نيوز" }}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                        .testTag("detail_photo_source_caption")
                )
            }

            // Title & Meta
            item {
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(10.dp))
                VerifiedJournalistBadge(
                    journalistName = article.verifiedJournalistDisplay(),
                    compact = false,
                    modifier = Modifier
                        .let { m -> if (onOpenOwnerProfile != null) m.clickable(onClick = onOpenOwnerProfile) else m }
                        .testTag("detail_verified_journalist")
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${strings.sourcePrefix}${article.sourceName}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = NegmCrimson
                    )
                    Text(
                        text = DateFormatters.formatDateTime(article.effectivePublishedMs(), lang),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (onToggleFollowTopic != null || onToggleFollowJournalist != null) {
                    val topicLabel = article.categoryName.ifBlank { article.categoryId }
                    val journalistLabel = article.verifiedJournalistDisplay().ifBlank { article.sourceName }
                    val isTopicFollowed = topicLabel in followedTopics
                    val isJournalistFollowed = journalistLabel in followedJournalists
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (onToggleFollowTopic != null && topicLabel.isNotBlank()) {
                            FilterChip(
                                selected = isTopicFollowed,
                                onClick = { onToggleFollowTopic(topicLabel) },
                                label = {
                                    Text(
                                        if (strings.isEnglish) {
                                            if (isTopicFollowed) "Following $topicLabel" else "+ Follow $topicLabel"
                                        } else {
                                            if (isTopicFollowed) "تتابع: $topicLabel" else "+ متابعة $topicLabel"
                                        }
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NegmCrimson,
                                    selectedLabelColor = NegmWhite
                                ),
                                modifier = Modifier.testTag("detail_follow_topic_chip")
                            )
                        }
                        if (onToggleFollowJournalist != null && journalistLabel.isNotBlank()) {
                            FilterChip(
                                selected = isJournalistFollowed,
                                onClick = { onToggleFollowJournalist(journalistLabel) },
                                label = {
                                    Text(
                                        if (strings.isEnglish) {
                                            if (isJournalistFollowed) "Following $journalistLabel" else "+ Follow $journalistLabel"
                                        } else {
                                            if (isJournalistFollowed) "تتابع: $journalistLabel" else "+ متابعة الكاتب"
                                        }
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NegmCrimson,
                                    selectedLabelColor = NegmWhite
                                ),
                                modifier = Modifier.testTag("detail_follow_journalist_chip")
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = NegmSapphire.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.8.dp, NegmCyanAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onCopyLink(article) }
                        .testTag("detail_permalink_copy_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = strings.copyLink,
                            tint = NegmCyanAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${if (strings.isEnglish) "Permalink (Tap to Copy): " else "الرابط الثابت (اضغط للنسخ): "}${article.permanentLink()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NegmCyanAccent,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Action Toolbar: Share (with watermarked image), Copy Link, Save
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onShareArticle(article) },
                            colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("detail_share_btn")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.share, color = NegmWhite, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onToggleBookmark(article) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (isBookmarked) NegmCrimson else MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("detail_save_btn")
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = null,
                                tint = if (isBookmarked) NegmCrimson else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isBookmarked) strings.saved else strings.save, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onCopyLink(article) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("detail_copy_link_btn")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = strings.copyLink, modifier = Modifier.size(18.dp))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onWhatsAppShare != null) {
                            Button(
                                onClick = { onWhatsAppShare(article) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("detail_whatsapp_btn")
                            ) {
                                Icon(Icons.Default.Chat, contentDescription = null, tint = NegmWhite, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(strings.shareWhatsApp, color = NegmWhite, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                        if (onPinShortcut != null) {
                            OutlinedButton(
                                onClick = { onPinShortcut(article) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("detail_pin_shortcut_btn")
                            ) {
                                Icon(Icons.Default.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.pinShortcut, maxLines = 1)
                            }
                        }
                        if (printingEnabled && onPrintArticle != null) {
                            OutlinedButton(
                                onClick = { onPrintArticle(article) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("detail_print_btn")
                            ) {
                                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.printArticle, maxLines = 1)
                            }
                        }
                    }

                    if (isOwnerStaff && onFacebookPost != null) {
                        Button(
                            onClick = { onFacebookPost(article) },
                            colors = ButtonDefaults.buttonColors(containerColor = NegmFacebookBlue),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("detail_owner_fb_post_btn")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = NegmWhite, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (strings.isEnglish)
                                    "Owner: Post Story + Image to Facebook"
                                else
                                    "للمالك فقط • نشر بوست بالخبر والصورة على فيسبوك",
                                color = NegmWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Reader Experience Bar: Reading time, Offline badge, Audio Briefing (TTS), Font A-/A+
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (showReadingTime) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = NegmCrimson,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (strings.isEnglish) "${article.readingMinutes()} min read" else "${article.readingMinutes()} د قراءة",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (isBookmarked) {
                                    Surface(
                                        color = NegmLiveEmerald.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(Icons.Default.CloudDone, contentDescription = null, tint = NegmLiveEmerald, modifier = Modifier.size(12.dp))
                                            Text(
                                                text = if (strings.isEnglish) "Offline" else "متاح دون إنترنت",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NegmLiveEmerald,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                            val detailPct = kotlin.math.round(fontMultiplier * 100f).toInt()
                            val canDecDetail = fontMultiplier > 0.855f
                            val canIncDetail = fontMultiplier < 1.445f
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.testTag("detail_font_control")
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable(enabled = canDecDetail) {
                                            fontMultiplier = (fontMultiplier - 0.1f).coerceAtLeast(0.85f)
                                        }
                                        .semantics {
                                            contentDescription = if (strings.isEnglish) "Decrease article text size" else "تصغير حجم نص الخبر"
                                        }
                                        .testTag("detail_font_decrease_btn")
                                ) {
                                    Text(
                                        text = "A-",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (canDecDetail) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, NegmGoldAccent.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { fontMultiplier = 1.0f }
                                        .semantics {
                                            contentDescription = if (strings.isEnglish) "Reset article text size" else "إعادة حجم نص الخبر للافتراضي"
                                        }
                                        .testTag("detail_font_scale_label")
                                ) {
                                    Text(
                                        text = "$detailPct%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = NegmGoldAccent,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable(enabled = canIncDetail) {
                                            fontMultiplier = (fontMultiplier + 0.1f).coerceAtMost(1.45f)
                                        }
                                        .semantics {
                                            contentDescription = if (strings.isEnglish) "Increase article text size" else "تكبير حجم نص الخبر"
                                        }
                                        .testTag("detail_font_increase_btn")
                                ) {
                                    Text(
                                        text = "A+",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (canIncDetail) NegmCrimson else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        // Broadcast Anchor Audio Studio (Speed + Equalizer)
                        OutlinedButton(
                            onClick = {
                                if (isSpeaking) {
                                    runCatching { ttsInstance?.stop() }
                                    isSpeaking = false
                                    activeLastUtteranceId = null
                                } else {
                                    startAnchorSpeech(article, speechSpeed)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.2.dp,
                                if (isSpeaking) NegmCrimson else NegmGoldAccent.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("detail_tts_btn")
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = if (isSpeaking) NegmCrimson else NegmGoldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isSpeaking) {
                                    if (strings.isEnglish) "Stop Anchor Broadcast" else "إيقاف النشرة الصوتية للمذيع"
                                } else {
                                    if (strings.isEnglish) "Listen • Anchor Audio Briefing" else "استمع للنشرة الصوتية • أسلوب المذيع"
                                },
                                fontWeight = FontWeight.Bold,
                                color = if (isSpeaking) NegmCrimson else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf(1.0f to "1.0x", 1.25f to "1.25x", 1.5f to "1.5x").forEach { (rate, label) ->
                                    val selected = speechSpeed == rate
                                    Surface(
                                        color = if (selected) NegmCrimson else MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, if (selected) NegmCrimson else MaterialTheme.colorScheme.outline),
                                        modifier = Modifier
                                            .clickable {
                                                speechSpeed = rate
                                                if (isSpeaking) {
                                                    startAnchorSpeech(article, rate)
                                                }
                                            }
                                            .testTag("tts_speed_$label")
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) NegmWhite else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            if (isSpeaking) {
                                AnchorEqualizerBars()
                            }
                        }

                        if (onOpenAiAssistant != null) {
                            Button(
                                onClick = { onOpenAiAssistant(article) },
                                colors = ButtonDefaults.buttonColors(containerColor = NegmSapphire),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("detail_ai_analyze_btn")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = NegmGoldAccent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (strings.isEnglish) {
                                        "NEGM AI: Instant Summary & Deep Analysis"
                                    } else {
                                        "تحليل وتلخيص نجم AI ✨ (أهم النقاط)"
                                    },
                                    color = NegmWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (isEnrichingFullContent) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(
                            color = NegmCrimson,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = if (strings.isEnglish) "Fetching full story paragraphs from source..." else "جاري جلب النص الكامل والفقرات من المصدر...",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Editorial Takeaway ("Why This Story Matters")
            item {
                val isEnStory = strings.isEnglish || article.languageCode == "en"
                val takeawayText = remember(article.id, article.summary, article.content, isEnStory) {
                    buildWhyStoryMatters(article, isEnStory)
                }
                Surface(
                    color = NegmGoldAccent.copy(alpha = 0.11f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, NegmGoldAccent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detail_why_matters_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.TipsAndUpdates,
                                contentDescription = null,
                                tint = NegmGoldAccent,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = if (isEnStory) "Why This Story Matters" else "لماذا يهمك هذا الخبر؟",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = NegmGoldAccent
                            )
                        }
                        Text(
                            text = takeawayText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Summary & Full Multi-Paragraph Content
            item {
                val baseBody = MaterialTheme.typography.bodyLarge
                val scaledBody = baseBody.copy(
                    fontSize = baseBody.fontSize * fontMultiplier,
                    lineHeight = baseBody.lineHeight * fontMultiplier
                )
                val paragraphs = article.paragraphs()
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (article.summary.isNotBlank()) {
                            Surface(
                                color = NegmSapphire.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(0.8.dp, NegmCyanAccent.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = article.summary,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        }
                        if (paragraphs.isNotEmpty()) {
                            paragraphs.forEach { para ->
                                Text(
                                    text = para,
                                    style = scaledBody,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        } else {
                            Text(
                                text = article.content,
                                style = scaledBody,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Original Source Link & Attribution
            if (article.sourceUrl.isNotBlank()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
                                Text(
                                    text = "${strings.sourcePrefix}${article.sourceName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (showFullSourceNotice) {
                                        if (strings.isEnglish) "Hide" else "إخفاء"
                                    } else {
                                        strings.readMore
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NegmCrimson,
                                    modifier = Modifier.clickable { showFullSourceNotice = !showFullSourceNotice }
                                )
                            }
                            if (showFullSourceNotice) {
                                Text(
                                    text = if (strings.isEnglish) {
                                        "NEGM NEWS publishes editorial summaries and links readers directly to the verified source agency."
                                    } else {
                                        "تلتزم نجم نيوز بنشر ملخصات أصلية وتوجيه القارئ مباشرةً إلى رابط المصدر الموثوق للاطلاع على التغطية الكاملة."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = {
                                    runCatching { uriHandler.openUri(article.sourceUrl) }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, NegmCrimson),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_original_source_btn")
                            ) {
                                Icon(Icons.Default.OpenInNew, contentDescription = null, tint = NegmCrimson)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.openOriginalSource, color = NegmCrimson, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Additional Gallery Images
            if (article.additionalImages.isNotEmpty()) {
                item {
                    SectionHeaderRow(title = if (strings.isEnglish) "More Photos" else "صور إضافية")
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(article.additionalImages) { extraImg ->
                            NegmNewsImage(
                                imageUrl = extraImg,
                                contentDescription = article.title,
                                showWatermarkChip = true,
                                modifier = Modifier
                                    .size(width = 220.dp, height = 140.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                    }
                }
            }

            // Keywords / Tags
            if (article.tags.isNotEmpty()) {
                item {
                    SectionHeaderRow(title = if (strings.isEnglish) "Topics & Tags" else "الكلمات المفتاحية")
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        article.tags.forEach { tag ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Interactive Comments (available across ALL articles — cloud & live wire)
            if (commentsEnabled) {
                val topLevelComments = comments.filter { it.parentCommentId.isBlank() }
                val repliesByParent = comments.filter { it.parentCommentId.isNotBlank() }
                    .groupBy { it.parentCommentId }

                item {
                    SectionHeaderRow(
                        title = strings.commentsTitle,
                        badge = "${comments.size}",
                        modifier = Modifier.testTag("detail_comments_section_header")
                    )
                    Spacer(Modifier.height(8.dp))
                    if (session != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            replyTarget?.let { target ->
                                Surface(
                                    color = NegmCrimson.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, NegmCrimson.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (strings.isEnglish) "Replying to ${target.authorName}" else "الرد على: ${target.authorName}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = NegmCrimson
                                        )
                                        IconButton(
                                            onClick = { replyTarget = null },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp), tint = NegmCrimson)
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = commentDraft,
                                    onValueChange = { commentDraft = it },
                                    placeholder = {
                                        Text(if (replyTarget != null) strings.replyHint else strings.addCommentHint)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("detail_comment_input"),
                                    singleLine = false,
                                    maxLines = 3
                                )
                                IconButton(
                                    onClick = {
                                        if (commentDraft.isNotBlank()) {
                                            onSubmitComment(article.id, commentDraft, replyTarget?.id.orEmpty()) {
                                                commentDraft = ""
                                                replyTarget = null
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("detail_send_comment_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.commentsTitle, tint = NegmCrimson)
                                }
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = onNavigateToLogin,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("detail_login_to_comment_btn")
                        ) {
                            Text(strings.signInToComment)
                        }
                    }
                }

                if (topLevelComments.isEmpty()) {
                    item {
                        Text(
                            text = if (strings.isEnglish) {
                                "Be the first to share your view on this story."
                            } else {
                                "كن أول من يشارك برأيه وتعليقه حول هذا الخبر."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(topLevelComments, key = { "cmt_${it.id}" }) { comment ->
                        val replies = repliesByParent[comment.id].orEmpty()
                            .sortedBy { it.createdAt?.toDate()?.time ?: 0L }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            InteractiveCommentCard(
                                comment = comment,
                                session = session,
                                isEditing = editingCommentId == comment.id,
                                editingText = editingText,
                                onEditingTextChange = { editingText = it },
                                onStartEdit = {
                                    editingCommentId = comment.id
                                    editingText = comment.text
                                },
                                onCancelEdit = { editingCommentId = null },
                                onSaveEdit = {
                                    onEditComment(comment.id, editingText) {
                                        editingCommentId = null
                                    }
                                },
                                onToggleLike = { onToggleCommentLike(comment.id) },
                                onReplyClick = {
                                    if (session != null) replyTarget = comment
                                    else onNavigateToLogin()
                                },
                                onDeleteClick = { onDeleteComment(comment.id) },
                                allowReply = true
                            )

                            replies.forEach { reply ->
                                Box(modifier = Modifier.padding(start = 24.dp)) {
                                    InteractiveCommentCard(
                                        comment = reply,
                                        session = session,
                                        isEditing = editingCommentId == reply.id,
                                        editingText = editingText,
                                        onEditingTextChange = { editingText = it },
                                        onStartEdit = {
                                            editingCommentId = reply.id
                                            editingText = reply.text
                                        },
                                        onCancelEdit = { editingCommentId = null },
                                        onSaveEdit = {
                                            onEditComment(reply.id, editingText) {
                                                editingCommentId = null
                                            }
                                        },
                                        onToggleLike = { onToggleCommentLike(reply.id) },
                                        onReplyClick = {},
                                        onDeleteClick = { onDeleteComment(reply.id) },
                                        allowReply = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Article Power Tools Suite (Batch 3: AI 3-bullet summary, Translate, Timeline, Corrections, Glossary, Reactions, Highlights, Notes, PNG Cards, Report Error, Read Later, Next Story)
            item(key = "power_tools_${article.id}") {
                ArticlePowerToolsCard(
                    article = article,
                    extrasStore = extrasStore,
                    onReportError = { details ->
                        Toast.makeText(
                            context,
                            if (strings.isEnglish) "Correction report logged for editors." else "تم تسجيل بلاغ التصحيح لمراجعة التحرير.",
                            Toast.LENGTH_SHORT
                        ).show()
                        extrasStore.submitUserTip("بلاغ تصحيح: ${article.title}", details, article.sourceName, "")
                    },
                    onOpenNextArticle = relatedArticles.firstOrNull()?.let { nextArt -> { onOpenArticle(nextArt) } },
                    onMachineTranslated = { tr ->
                        Toast.makeText(
                            context,
                            if (strings.isEnglish) "Machine translation ready (labeled)." else "تم تجهيز الترجمة الآلية بنجاح.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }

            // Related Articles
            if (relatedArticles.isNotEmpty()) {
                item {
                    SectionHeaderRow(title = strings.relatedNewsTitle)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(relatedArticles, key = { "rel_${it.id}" }) { rel ->
                            NewsHorizontalCard(
                                article = rel,
                                onClick = { onOpenArticle(rel) }
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun InteractiveCommentCard(
    comment: ArticleComment,
    session: AuthUserSession?,
    isEditing: Boolean,
    editingText: String,
    onEditingTextChange: (String) -> Unit,
    onStartEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onSaveEdit: () -> Unit,
    onToggleLike: () -> Unit,
    onReplyClick: () -> Unit,
    onDeleteClick: () -> Unit,
    allowReply: Boolean
) {
    val lang = LocalAppLanguage.current
    val strings = LocalNegmStrings.current
    val likedByMe = session?.uid != null && session.uid in comment.likedByUids
    val isAuthor = session?.uid == comment.userId
    val canDelete = session?.isAdminVerified == true || isAuthor

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("comment_card_${comment.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = comment.authorName,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = NegmCrimson
                )
                Text(
                    text = DateFormatters.formatRelative(comment.createdAt?.toDate()?.time ?: 0L, lang),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isEditing) {
                OutlinedTextField(
                    value = editingText,
                    onValueChange = onEditingTextChange,
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 4
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onSaveEdit) {
                        Text(if (strings.isEnglish) "Save" else "حفظ", color = NegmCrimson)
                    }
                    TextButton(onClick = onCancelEdit) {
                        Text(if (strings.isEnglish) "Cancel" else "إلغاء")
                    }
                }
            } else {
                Text(
                    text = comment.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clickable(onClick = onToggleLike)
                            .padding(vertical = 4.dp, horizontal = 4.dp)
                            .testTag("comment_like_btn_${comment.id}")
                    ) {
                        Icon(
                            imageVector = if (likedByMe) Icons.Default.ThumbUp else Icons.Outlined.ThumbUp,
                            contentDescription = if (strings.isEnglish) "Like" else "إعجاب",
                            tint = if (likedByMe) NegmCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${comment.likesCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (likedByMe) NegmCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (allowReply) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clickable(onClick = onReplyClick)
                                .padding(vertical = 4.dp, horizontal = 4.dp)
                                .testTag("comment_reply_btn_${comment.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChatBubbleOutline,
                                contentDescription = if (strings.isEnglish) "Reply" else "رد",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (strings.isEnglish) "Reply" else "رد",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row {
                    if (isAuthor && !isEditing) {
                        IconButton(
                            onClick = onStartEdit,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = if (strings.isEnglish) "Edit" else "تعديل",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (canDelete) {
                        IconButton(
                            onClick = onDeleteClick,
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("comment_delete_btn_${comment.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = if (strings.isEnglish) "Delete" else "حذف التعليق",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnchorEqualizerBars() {
    val transition = rememberInfiniteTransition(label = "anchor_eq")
    val bar1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(340), RepeatMode.Reverse),
        label = "eq1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "eq2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(290), RepeatMode.Reverse),
        label = "eq3"
    )
    val bar4 by transition.animateFloat(
        initialValue = 0.8f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(390), RepeatMode.Reverse),
        label = "eq4"
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier
            .height(20.dp)
            .testTag("anchor_equalizer_bars")
    ) {
        listOf(bar1, bar2, bar3, bar4).forEach { ratio ->
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height((18f * ratio).coerceAtLeast(4f).dp)
                    .background(NegmCrimson, RoundedCornerShape(2.dp))
            )
        }
    }
}

internal fun resolveAndSetTtsLanguage(tts: TextToSpeech, isEnglishStory: Boolean): Boolean {
    val candidates = if (isEnglishStory) {
        listOfNotNull(
            Locale.US,
            Locale.UK,
            Locale.ENGLISH,
            runCatching { tts.defaultVoice?.locale }.getOrNull(),
            Locale.getDefault()
        )
    } else {
        listOfNotNull(
            Locale("ar", "EG"),
            Locale("ar", "SA"),
            Locale("ar", "AE"),
            Locale("ar"),
            runCatching { tts.defaultVoice?.locale }.getOrNull(),
            Locale.US,
            Locale.getDefault()
        )
    }
    for (loc in candidates.distinct()) {
        val avail = runCatching { tts.isLanguageAvailable(loc) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        if (avail >= TextToSpeech.LANG_AVAILABLE) {
            runCatching { tts.language = loc }
            return true
        }
    }
    runCatching { tts.language = if (isEnglishStory) Locale.US else Locale("ar") }
    return false
}

internal fun speakChunkedScript(
    tts: TextToSpeech,
    script: String,
    utterancePrefix: String
): String? {
    val clean = script.trim()
    if (clean.isEmpty()) return null
    val chunks = mutableListOf<String>()
    var remaining = clean
    val maxLen = 2800
    while (remaining.isNotEmpty()) {
        if (remaining.length <= maxLen) {
            chunks.add(remaining)
            break
        }
        val window = remaining.substring(0, maxLen)
        val splitIdx = maxOf(
            window.lastIndexOf('.'),
            window.lastIndexOf('؟'),
            window.lastIndexOf('!'),
            window.lastIndexOf('\n'),
            window.lastIndexOf(' ')
        ).let { if (it > maxLen / 3) it + 1 else maxLen }
        chunks.add(remaining.substring(0, splitIdx).trim())
        remaining = remaining.substring(splitIdx).trim()
    }
    var lastUtteranceId: String? = null
    chunks.forEachIndexed { idx, chunk ->
        if (chunk.isNotBlank()) {
            val uid = "${utterancePrefix}_$idx"
            val queueMode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val code = runCatching { tts.speak(chunk, queueMode, null, uid) }.getOrDefault(TextToSpeech.ERROR)
            if (code == TextToSpeech.SUCCESS) {
                lastUtteranceId = uid
            }
        }
    }
    return lastUtteranceId
}

internal fun buildAnchorBriefingScript(article: NewsArticle, isEnglish: Boolean): String {
    val cleanTitle = article.title.trim()
    val cleanSummary = article.summary.trim()
    val cleanContent = article.content.trim()
    val bodyPart = buildString {
        if (cleanSummary.isNotBlank() && cleanSummary != cleanTitle) {
            append(cleanSummary)
            append(". ")
        }
        if (cleanContent.isNotBlank() && cleanContent != cleanSummary) {
            append(cleanContent)
        }
    }.trim()
    return if (isEnglish) {
        "NEGM NEWS Anchor Desk. Story in ${article.categoryName.ifBlank { "World" }}. $cleanTitle. $bodyPart"
    } else {
        "نشرة نجم نيوز الصوتية. من قسم ${article.categoryName.ifBlank { "الأخبار" }}. $cleanTitle. $bodyPart"
    }.take(9000)
}

internal fun buildWhyStoryMatters(article: NewsArticle, isEnglish: Boolean): String {
    val baseSentence = article.summary.trim()
        .takeIf { it.length >= 35 && it != article.title.trim() }
        ?: article.content.trim()
            .split(Regex("[.\n؟!]"))
            .map { it.trim() }
            .firstOrNull { it.length >= 35 && it != article.title.trim() }
        ?: article.title.trim()
    val catName = article.categoryName.ifBlank { if (isEnglish) "Global Affairs" else "الشأن العام" }
    val source = article.sourceName.ifBlank { "NEGM NEWS" }
    return if (isEnglish) {
        "In $catName ($source): $baseSentence"
    } else {
        "في $catName عبر $source: $baseSentence"
    }
}
