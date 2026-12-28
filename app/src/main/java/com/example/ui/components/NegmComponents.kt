package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.hoverable
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import java.util.Locale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Public
import com.example.ui.theme.NegmNavy
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import coil.size.Size
import com.example.R
import com.example.data.local.ImageQualityMode
import com.example.data.model.AuthUserSession
import com.example.data.model.BreakingNewsItem
import com.example.data.model.NewsArticle
import com.example.data.model.NewsCategory
import com.example.data.model.OFFICIAL_FACEBOOK_HANDLE
import com.example.data.model.OFFICIAL_FACEBOOK_URL
import com.example.data.model.OFFICIAL_TIKTOK_URL
import com.example.data.model.PublishPlatform
import com.example.data.model.UserProfile
import com.example.data.model.VERIFIED_JOURNALIST_NAME
import com.example.data.model.canPublishAsOwner
import com.example.data.model.localizedName
import com.example.data.remote.AiAnalysisMode
import com.example.data.remote.GoogleAuthManager
import com.example.data.remote.NegmAiUiState
import com.example.ui.navigation.NegmRoutes
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalImageQualityMode
import com.example.ui.theme.LocalNegmStrings
import com.example.ui.theme.LocalNeonAccentColor
import com.example.ui.theme.LocalNeonEffectsEnabled
import com.example.ui.theme.LocalNeonGlowLevel
import com.example.ui.theme.LocalShowSummariesInFeed
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmCrimsonDeep
import com.example.ui.theme.NegmCyanAccent
import com.example.ui.theme.NegmFacebookBlue
import com.example.ui.theme.NegmGold
import com.example.ui.theme.NegmGoldAccent
import com.example.ui.theme.NegmLiveEmerald
import com.example.ui.theme.NegmNeonCrimson
import com.example.ui.theme.NegmNeonCyan
import com.example.ui.theme.NegmNeonEmerald
import com.example.ui.theme.NegmNeonGold
import com.example.ui.theme.NegmSapphire
import com.example.ui.theme.NegmWhite
import com.example.ui.viewmodel.FacebookPostStudioState
import com.example.ui.viewmodel.FloatingBubbleState
import com.example.ui.viewmodel.StudioMediaMode
import com.example.util.DateFormatters
import com.example.util.PosterAspectMode
import com.example.util.PosterStylePreset
import com.example.util.ShareHelper
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Reusable subtle bounce & neon glow micro-animation for pressed/clickable UI controls.
 * Uses an external [interactionSource] if provided, otherwise creates an internal one.
 */
fun Modifier.negmBounceGlow(
    glowColor: Color = NegmNeonCyan,
    cornerRadius: Dp = 12.dp,
    pressedScale: Float = 0.94f,
    interactionSource: MutableInteractionSource? = null
): Modifier = composed {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val isPressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = 460f),
        label = "negm_bounce_scale"
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (isPressed) 0.72f else 0f,
        animationSpec = tween(durationMillis = if (isPressed) 90 else 280),
        label = "negm_glow_alpha"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .then(
            if (glowAlpha > 0.02f) {
                Modifier
                    .shadow(
                        elevation = (10f * glowAlpha).dp,
                        shape = RoundedCornerShape(cornerRadius),
                        ambientColor = glowColor.copy(alpha = glowAlpha),
                        spotColor = glowColor.copy(alpha = glowAlpha)
                    )
                    .border(
                        width = 1.2.dp,
                        color = glowColor.copy(alpha = glowAlpha * 0.85f),
                        shape = RoundedCornerShape(cornerRadius)
                    )
            } else {
                Modifier
            }
        )
}

@Composable
fun NegmStarEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 26.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val outerR = this.size.minDimension * 0.48f
        val innerR = outerR * 0.40f
        val path = Path()
        for (i in 0 until 16) {
            val angle = Math.toRadians((i * 22.5) - 90.0)
            val r = if (i % 2 == 0) outerR else innerR
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(
            path = path,
            brush = Brush.linearGradient(
                colors = listOf(NegmGoldAccent, NegmCrimson, NegmCyanAccent)
            )
        )
        drawPath(path = path, color = NegmWhite.copy(alpha = 0.7f), style = Stroke(width = 1.4f))
        drawCircle(
            color = NegmWhite,
            radius = outerR * 0.15f
        )
    }
}

@Composable
fun NegmBrandLogo(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    iconOnly: Boolean = false
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (compact || iconOnly) 38.dp else 44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0A0C10))
                .border(
                    width = 1.2.dp,
                    color = NegmGoldAccent.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(10.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_negm_official_logo),
                contentDescription = "NEGM NEWS Official Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (!iconOnly) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "NEGM",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.0.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = NegmCrimson
                    ) {
                        Text(
                            text = "NEWS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            color = NegmWhite,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                        )
                    }
                }
                if (!compact) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(NegmCrimson)
                        )
                        Text(
                            text = LocalNegmStrings.current.brandSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = NegmGoldAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NegmTopAppBar(
    pageTitle: String? = null,
    showBack: Boolean = false,
    session: AuthUserSession? = null,
    userProfile: UserProfile? = null,
    onMenuClick: (() -> Unit)? = null,
    onBackClick: () -> Unit = {},
    onLogoClick: () -> Unit = {},
    onAiAssistantClick: (() -> Unit)? = null,
    onSearchClick: (() -> Unit)? = null,
    onNotificationsClick: (() -> Unit)? = null,
    onAccountClick: () -> Unit = {},
    unreadNotificationsCount: Int = 0,
    onDecreaseFontScale: (() -> Unit)? = null,
    onIncreaseFontScale: (() -> Unit)? = null,
    canDecreaseFontScale: Boolean = true,
    canIncreaseFontScale: Boolean = true,
    fontScaleLabel: String? = null,
    onResetFontScale: (() -> Unit)? = null,
    onToggleLanguage: (() -> Unit)? = null
) {
    val strings = LocalNegmStrings.current
    val neonOn = LocalNeonEffectsEnabled.current
    val activeAccent = LocalNeonAccentColor.current
    val glowLevel = LocalNeonGlowLevel.current
    val isHomeMasthead = pageTitle.isNullOrBlank() && !showBack

    Surface(
        color = NegmNavy,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            if (isHomeMasthead) {
                // International News Agency Top Bar (#0A1F44): Menu • Logo • Bell(badge) • AR/EN • Search
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onMenuClick != null) {
                        IconButton(
                            onClick = onMenuClick,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("top_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = if (strings.isEnglish) "Menu" else "القائمة",
                                tint = NegmWhite,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onLogoClick)
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                            .testTag("brand_logo_header")
                    ) {
                        Text(
                            text = if (strings.isEnglish) "NEGM NEWS" else "نجم نيوز",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = NegmWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .size(width = 4.dp, height = 16.dp)
                                .background(NegmCrimson, RoundedCornerShape(2.dp))
                        )
                    }

                    if (onNotificationsClick != null) {
                        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            IconButton(
                                onClick = onNotificationsClick,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("top_notifications_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = if (strings.isEnglish) {
                                        "Notifications ($unreadNotificationsCount unread)"
                                    } else {
                                        "الإشعارات ($unreadNotificationsCount غير مقروء)"
                                    },
                                    tint = NegmWhite,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            if (unreadNotificationsCount > 0) {
                                Surface(
                                    color = NegmCrimson,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 6.dp, end = 4.dp)
                                        .testTag("header_notifications_badge")
                                ) {
                                    Text(
                                        text = if (unreadNotificationsCount > 99) "99+" else unreadNotificationsCount.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = NegmWhite,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (onToggleLanguage != null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(onClick = onToggleLanguage)
                                .padding(horizontal = 6.dp, vertical = 10.dp)
                                .testTag("top_lang_toggle_btn")
                        ) {
                            Surface(
                                color = NegmWhite.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, NegmWhite.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = if (strings.isEnglish) "AR" else "EN",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = NegmWhite,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    if (onSearchClick != null) {
                        IconButton(
                            onClick = onSearchClick,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("top_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = strings.searchTitle,
                                tint = NegmWhite,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(NegmCrimson)
                )
            } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (showBack) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                if (neonOn) 1.2.dp else 0.9.dp,
                                if (neonOn) activeAccent.copy(alpha = 0.72f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                            )
                        ) {
                            IconButton(
                                onClick = onBackClick,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(44.dp)
                                    .testTag("top_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = if (strings.isEnglish) "Back" else "رجوع",
                                    tint = if (neonOn) activeAccent else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    } else if (onMenuClick != null) {
                        // Prominent futuristic neon 3-line menu trigger (≡)
                        Surface(
                            color = if (neonOn) activeAccent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                if (neonOn) 1.3.dp else 0.9.dp,
                                if (neonOn) activeAccent.copy(alpha = 0.85f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier.then(
                                if (neonOn && glowLevel >= 2) {
                                    Modifier.shadow(
                                        elevation = 10.dp,
                                        shape = RoundedCornerShape(14.dp),
                                        ambientColor = activeAccent,
                                        spotColor = activeAccent
                                    )
                                } else Modifier
                            )
                        ) {
                            IconButton(
                                onClick = onMenuClick,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(44.dp)
                                    .testTag("top_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Menu,
                                    contentDescription = if (strings.isEnglish) "Menu" else "القائمة",
                                    tint = if (neonOn) NegmWhite else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                    NegmBrandLogo(
                        compact = !pageTitle.isNullOrBlank(),
                        iconOnly = !pageTitle.isNullOrBlank(),
                        modifier = Modifier
                            .clickable(onClick = onLogoClick)
                            .padding(vertical = 2.dp)
                            .testTag("brand_logo_header")
                    )
                    if (!pageTitle.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(18.dp)
                                .background(NegmCrimson)
                        )
                        Text(
                            text = pageTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (onDecreaseFontScale != null && onIncreaseFontScale != null) {
                        val decreaseDesc = if (strings.isEnglish) "Decrease text size" else "تصغير حجم الخط"
                        val increaseDesc = if (strings.isEnglish) "Increase text size" else "تكبير حجم الخط"
                        val resetDesc = if (strings.isEnglish) "Reset text size to default" else "إعادة حجم الخط للافتراضي"
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)),
                            modifier = Modifier.testTag("header_font_control")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.height(40.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .fillMaxHeight()
                                        .clickable(
                                            enabled = canDecreaseFontScale,
                                            onClick = onDecreaseFontScale
                                        )
                                        .padding(horizontal = 8.dp)
                                        .semantics { contentDescription = decreaseDesc }
                                        .testTag("header_font_decrease_btn")
                                ) {
                                    Text(
                                        text = "A-",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (canDecreaseFontScale) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                                        }
                                    )
                                }
                                if (!fontScaleLabel.isNullOrBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(18.dp)
                                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .fillMaxHeight()
                                            .then(
                                                if (onResetFontScale != null) {
                                                    Modifier.clickable(onClick = onResetFontScale)
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .padding(horizontal = 6.dp)
                                            .semantics { contentDescription = resetDesc }
                                            .testTag("header_font_scale_label")
                                    ) {
                                        Text(
                                            text = fontScaleLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = NegmGoldAccent,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(18.dp)
                                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .fillMaxHeight()
                                        .clickable(
                                            enabled = canIncreaseFontScale,
                                            onClick = onIncreaseFontScale
                                        )
                                        .padding(horizontal = 8.dp)
                                        .semantics { contentDescription = increaseDesc }
                                        .testTag("header_font_increase_btn")
                                ) {
                                    Text(
                                        text = "A+",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (canIncreaseFontScale) {
                                            NegmCrimson
                                        } else {
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (onAiAssistantClick != null) {
                        Surface(
                            color = NegmGold.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(0.9.dp, NegmGoldAccent.copy(alpha = 0.7f))
                        ) {
                            IconButton(
                                onClick = onAiAssistantClick,
                                modifier = Modifier
                                    .size(38.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("top_ai_assistant_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = if (strings.isEnglish) "NEGM NEWS AI" else "مساعد نجم نيوز الذكي",
                                    tint = NegmGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    if (onSearchClick != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            IconButton(
                                onClick = onSearchClick,
                                modifier = Modifier
                                    .size(38.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("top_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = strings.searchTitle,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }

                    if (onNotificationsClick != null) {
                        Box {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                IconButton(
                                    onClick = onNotificationsClick,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("top_notifications_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Notifications,
                                        contentDescription = strings.notificationsTitle,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            if (unreadNotificationsCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 6.dp, end = 6.dp)
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(NegmCrimson)
                                        .border(1.5.dp, MaterialTheme.colorScheme.background, CircleShape)
                                )
                            }
                        }
                    }

                    if (session == null) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(0.9.dp, NegmGoldAccent.copy(alpha = 0.75f)),
                            modifier = Modifier
                                .clickable(onClick = onAccountClick)
                                .testTag("top_account_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    horizontal = if (pageTitle == null) 9.dp else 8.dp,
                                    vertical = 7.dp
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountCircle,
                                    contentDescription = strings.signInWithGoogle,
                                    tint = NegmGoldAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                if (pageTitle == null) {
                                    Text(
                                        text = strings.signInBtnShort,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    } else {
                        val effectiveAvatarName = userProfile?.displayName?.takeIf { it.isNotBlank() } ?: session.displayName
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(onClick = onAccountClick)
                                .padding(2.dp)
                                .testTag("top_account_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            NegmUserAvatar(
                                photoUrl = userProfile?.photoUrl?.takeIf { it.isNotBlank() } ?: session.photoUrl,
                                customAvatarDataUrl = userProfile?.customAvatarDataUrl.orEmpty(),
                                displayName = effectiveAvatarName,
                                size = 34.dp,
                                cornerRadius = 8.dp,
                                borderColor = if (session.canPublishAsOwner()) NegmLiveEmerald else NegmGoldAccent,
                                isOwnerHighlight = session.canPublishAsOwner()
                            )
                            if (session.canPublishAsOwner() || !userProfile?.verifiedRoleBadge.isNullOrBlank()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(if (session.canPublishAsOwner()) NegmLiveEmerald else NegmGold)
                                        .border(1.5.dp, MaterialTheme.colorScheme.background, CircleShape)
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
            }
        }
    }
}

@Composable
fun BreakingNewsTicker(
    items: List<BreakingNewsItem>,
    enabled: Boolean,
    techItems: List<BreakingNewsItem> = emptyList(),
    economyItems: List<BreakingNewsItem> = emptyList(),
    speedMode: String = "normal",
    onCycleSpeed: (() -> Unit)? = null,
    onItemClick: (BreakingNewsItem) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalNegmStrings.current
    val isEn = strings.isEnglish
    var selectedFilter by remember { mutableStateOf("all") }
    var audioUnmuted by remember { mutableStateOf(false) }
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }

    val displayedItems = remember(selectedFilter, items, techItems, economyItems) {
        when (selectedFilter) {
            "tech" -> techItems.ifEmpty { items }
            "economy" -> economyItems.ifEmpty { items }
            else -> items
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                ttsEngine?.stop()
                ttsEngine?.shutdown()
            }
            ttsEngine = null
        }
    }

    LaunchedEffect(audioUnmuted, selectedFilter, displayedItems.firstOrNull()?.title) {
        if (!audioUnmuted) {
            runCatching { ttsEngine?.stop() }
            return@LaunchedEffect
        }
        val speechText = displayedItems.take(3).joinToString(" . ") { it.title }
        if (speechText.isBlank()) return@LaunchedEffect
        val locale = if (isEn) Locale.US else Locale("ar", "EG")
        val speakNow: (TextToSpeech) -> Unit = { engine ->
            runCatching {
                engine.language = locale
                engine.setSpeechRate(0.95f)
                engine.speak(speechText, TextToSpeech.QUEUE_FLUSH, null, "negm_ticker_tts")
            }
        }
        val existing = ttsEngine
        if (existing != null) {
            speakNow(existing)
        } else {
            var created: TextToSpeech? = null
            created = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    created?.let(speakNow)
                }
            }
            ttsEngine = created
        }
    }

    AnimatedVisibility(
        visible = enabled && (items.isNotEmpty() || techItems.isNotEmpty() || economyItems.isNotEmpty()),
        enter = fadeIn(animationSpec = tween(360)),
        exit = fadeOut(animationSpec = tween(240))
    ) {
        val hoverInteraction = remember { MutableInteractionSource() }
        val isHovered by hoverInteraction.collectIsHoveredAsState()
        val pulseTransition = rememberInfiniteTransition(label = "pulse")
        val dotAlpha by pulseTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(750, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dotAlpha"
        )
        val neonGlowAlpha by pulseTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(
                animation = tween(1600, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "neonGlowAlpha"
        )
        val borderColor by animateColorAsState(
            targetValue = when {
                isHovered -> Color(0xFF00E5FF)
                selectedFilter == "tech" -> Color(0xFF00E5FF)
                selectedFilter == "economy" -> Color(0xFFF59E0B)
                else -> Color(0xFFFF2252)
            },
            animationSpec = tween(280),
            label = "tickerBorderColor"
        )

        val bannerBrush = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF23040A),
                NegmCrimson,
                if (isHovered || selectedFilter == "tech") Color(0xFF0A2E4D) else Color(0xFF8F0824),
                Color(0xFF23040A)
            )
        )

        Surface(
            color = Color.Transparent,
            contentColor = NegmWhite,
            border = BorderStroke(
                width = if (isHovered) 2.dp else 1.2.dp,
                color = borderColor.copy(alpha = if (isHovered) 1f else neonGlowAlpha)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .hoverable(hoverInteraction)
                .background(bannerBrush)
                .testTag("breaking_news_ticker")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .padding(start = 10.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color(0xFF060911),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, borderColor)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(Color(0xFFFF2252).copy(alpha = dotAlpha), CircleShape)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = strings.breakingLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = NegmWhite
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    val baseVelocityDp = when (speedMode) {
                        "slow" -> 26.dp
                        "fast" -> 82.dp
                        else -> 48.dp
                    }
                    val speedBadgeText = when (speedMode) {
                        "slow" -> "0.5×"
                        "fast" -> "2×"
                        else -> "1×"
                    }
                    val tickerSignature = remember(displayedItems, selectedFilter) {
                        "$selectedFilter|" + displayedItems.take(5).joinToString("|") { it.title }
                    }
                    AnimatedContent(
                        targetState = tickerSignature,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(320)) togetherWith fadeOut(animationSpec = tween(180))
                        },
                        label = "ticker_fade",
                        modifier = Modifier.weight(1f)
                    ) { _ ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .basicMarquee(
                                    iterations = Int.MAX_VALUE,
                                    velocity = if (isHovered) baseVelocityDp * 0.5f else baseVelocityDp
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            displayedItems.forEachIndexed { index, item ->
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = NegmWhite,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .clickable { onItemClick(item) }
                                        .padding(vertical = 8.dp, horizontal = 4.dp)
                                        .testTag("breaking_ticker_item_$index")
                                )
                                if (index < displayedItems.lastIndex) {
                                    Text(
                                        text = "  •  ",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = borderColor.copy(alpha = 0.9f)
                                    )
                                }
                            }
                        }
                    }
                    if (onCycleSpeed != null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clickable(onClick = onCycleSpeed)
                                .testTag("breaking_ticker_speed_toggle")
                        ) {
                            Surface(
                                color = if (speedMode == "fast") Color(0xFF00E5FF).copy(alpha = 0.24f) else Color.White.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (speedMode == "fast") Color(0xFF00E5FF) else Color.White.copy(alpha = 0.35f)
                                )
                            ) {
                                Text(
                                    text = speedBadgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = NegmWhite,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    // Audio Mute/Unmute Toggle directly inside the breaking news ticker bar
                    IconButton(
                        onClick = { audioUnmuted = !audioUnmuted },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("breaking_ticker_audio_toggle")
                    ) {
                        Icon(
                            imageVector = if (audioUnmuted) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = if (audioUnmuted) {
                                if (isEn) "Mute breaking news audio" else "كتم صوت الأخبار العاجلة"
                            } else {
                                if (isEn) "Unmute breaking news audio" else "تشغيل صوت الأخبار العاجلة"
                            },
                            tint = if (audioUnmuted) Color(0xFF00E5FF) else NegmWhite.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                // Compact inline category filter row: Breaking / Technology / Economy
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .background(Color.Black.copy(alpha = 0.28f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val filters = listOf(
                        "all" to (if (isEn) "All Breaking" else "الكل • عاجل"),
                        "tech" to (if (isEn) "Technology" else "تكنولوجيا"),
                        "economy" to (if (isEn) "Economy" else "اقتصاد")
                    )
                    filters.forEach { (id, label) ->
                        val active = selectedFilter == id
                        val chipAccent = when (id) {
                            "tech" -> Color(0xFF00E5FF)
                            "economy" -> Color(0xFFF59E0B)
                            else -> Color(0xFFFF2252)
                        }
                        Surface(
                            color = if (active) chipAccent.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (active) chipAccent else Color.White.copy(alpha = 0.24f)
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { selectedFilter = id }
                                .testTag("breaking_ticker_filter_$id")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (active) NegmWhite else NegmWhite.copy(alpha = 0.82f),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NegmAppUpdateBanner(
    versionName: String,
    updateNotes: String,
    onDownloadClick: () -> Unit,
    onDismissClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalNegmStrings.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.2.dp, NegmGoldAccent.copy(alpha = 0.85f)),
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("app_update_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(NegmCrimson.copy(alpha = 0.14f), NegmGoldAccent.copy(alpha = 0.08f))
                    )
                )
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0A0C10))
                    .border(1.2.dp, NegmGoldAccent, RoundedCornerShape(12.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_negm_official_logo),
                    contentDescription = "NEGM NEWS Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (strings.isEnglish) "New Update Ready" else "تحديث جديد متاح",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        color = NegmCrimson,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "v$versionName",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = NegmWhite,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = updateNotes.ifBlank {
                        if (strings.isEnglish) "Improved live broadcast, quality frames & speed."
                        else "تحسينات جديدة للبث المباشر والإطارات وسرعة الأداء."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Button(
                    onClick = onDownloadClick,
                    colors = ButtonDefaults.buttonColors(containerColor = NegmLiveEmerald),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("app_update_download_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        tint = NegmWhite,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (strings.isEnglish) "Download" else "تنزيل",
                        color = NegmWhite,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                if (onDismissClick != null) {
                    Text(
                        text = if (strings.isEnglish) "Later" else "لاحقاً",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clickable(onClick = onDismissClick)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("app_update_dismiss_btn")
                    )
                }
            }
        }
    }
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val isCenterHighlight: Boolean = false
)

@Composable
fun NegmBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    bookmarksCount: Int = 0
) {
    val strings = LocalNegmStrings.current
    // International News Agency Bottom Bar: الرئيسية • العالم • مباشر • المحفوظات • المزيد
    val worldRoute = NegmRoutes.categoryDetail("world")
    val tabs = listOf(
        BottomNavTab(NegmRoutes.HOME, strings.navHome, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
        BottomNavTab(worldRoute, if (strings.isEnglish) "World" else "العالم", Icons.Filled.Public, Icons.Outlined.Public, "nav_world"),
        BottomNavTab(NegmRoutes.LIVE, strings.navLive, Icons.Filled.LiveTv, Icons.Outlined.LiveTv, "nav_live"),
        BottomNavTab(NegmRoutes.BOOKMARKS, strings.navBookmarks, Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder, "nav_bookmarks"),
        BottomNavTab(NegmRoutes.MORE, if (strings.isEnglish) "More" else "المزيد", Icons.Filled.MoreHoriz, Icons.Outlined.MoreHoriz, "nav_more")
    )

    Surface(
        color = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    val tint = if (selected) NegmCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                    val showBadge = tab.route == NegmRoutes.BOOKMARKS && bookmarksCount > 0
                    val tabInteraction = remember { MutableInteractionSource() }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .negmBounceGlow(
                                glowColor = NegmCrimson,
                                cornerRadius = 10.dp,
                                pressedScale = 0.92f,
                                interactionSource = tabInteraction
                            )
                            .clickable(
                                interactionSource = tabInteraction,
                                indication = null
                            ) { onNavigate(tab.route) }
                            .semantics {
                                contentDescription = if (showBadge) {
                                    "${tab.label} ($bookmarksCount)"
                                } else tab.label
                            }
                            .testTag(tab.testTag)
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                                    .size(22.dp)
                            )
                            androidx.compose.animation.AnimatedVisibility(
                                visible = showBadge,
                                enter = scaleIn(spring(dampingRatio = 0.55f)) + fadeIn(),
                                exit = scaleOut() + fadeOut()
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .offset(x = 2.dp, y = (-4).dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(NegmCrimson)
                                        .padding(horizontal = 5.dp, vertical = 0.5.dp)
                                        .testTag("nav_bookmarks_badge")
                                ) {
                                    Text(
                                        text = if (bookmarksCount > 99) "99+" else bookmarksCount.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, lineHeight = 11.sp),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = NegmWhite,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = tint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NegmNewsImage(
    imageUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    showWatermarkChip: Boolean = true
) {
    val context = LocalContext.current
    val qualityMode = LocalImageQualityMode.current
    val imageRequest = remember(imageUrl, qualityMode) {
        val builder = ImageRequest.Builder(context)
            .data(imageUrl)
            .allowHardware(false)
            .crossfade(200)
        when (qualityMode) {
            ImageQualityMode.HIGH -> builder.size(Size.ORIGINAL)
            ImageQualityMode.BALANCED -> builder.size(960, 720)
            ImageQualityMode.DATA_SAVER -> builder.size(560, 420)
        }
        builder.build()
    }

    val shimmerTransition = rememberInfiniteTransition(label = "imgShimmer")
    val shimmerAlpha by shimmerTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(tween(850), RepeatMode.Reverse),
        label = "imgShimmerAlpha"
    )

    Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant)) {
        if (imageUrl.isBlank()) {
            Image(
                painter = painterResource(id = R.drawable.img_news_fallback),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            SubcomposeAsyncImage(
                model = imageRequest,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.High,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = shimmerAlpha))
                    )
                },
                error = {
                    Image(
                        painter = painterResource(id = R.drawable.img_news_fallback),
                        contentDescription = contentDescription,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            )
        }

        if (showWatermarkChip) {
            Surface(
                color = Color(0xD90E1117),
                shape = RoundedCornerShape(7.dp),
                border = BorderStroke(0.8.dp, NegmWhite.copy(alpha = 0.35f)),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_negm_official_logo),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(14.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                    Text(
                        text = "NEGM NEWS • نجم نيوز",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = NegmWhite
                    )
                }
            }
        }
    }
}

@Composable
fun VerifiedJournalistBadge(
    journalistName: String,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val strings = LocalNegmStrings.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Verified,
            contentDescription = strings.verifiedOwnerCompact,
            tint = NegmLiveEmerald,
            modifier = Modifier.size(if (compact) 14.dp else 17.dp)
        )
        Text(
            text = if (compact) journalistName else "${strings.verifiedJournalistPrefix}$journalistName",
            style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Surface(
            color = NegmLiveEmerald.copy(alpha = 0.14f),
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(0.6.dp, NegmGoldAccent.copy(alpha = 0.65f))
        ) {
            Text(
                text = if (compact) strings.verifiedOwnerCompact else strings.verifiedOwnerTag,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = NegmLiveEmerald,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = if (compact) 5.dp else 7.dp, vertical = 1.dp)
            )
        }
    }
}

@Composable
fun PulsingBreakingBadge(
    label: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val transition = rememberInfiniteTransition(label = "breaking_badge_glow")
    val haloAlpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
        label = "haloAlpha"
    )
    val badgeScale by transition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.045f,
        animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
        label = "badgeScale"
    )
    val dotScale by transition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "dotScale"
    )

    val corner = if (compact) 8.dp else 10.dp
    Surface(
        color = NegmCrimson,
        shape = RoundedCornerShape(corner),
        shadowElevation = if (compact) 4.dp else 8.dp,
        border = BorderStroke(
            width = if (compact) 1.dp else 1.4.dp,
            color = NegmWhite.copy(alpha = haloAlpha)
        ),
        modifier = modifier
            .scale(badgeScale)
            .shadow(
                elevation = if (compact) 6.dp else 12.dp,
                shape = RoundedCornerShape(corner),
                ambientColor = NegmCrimson.copy(alpha = haloAlpha),
                spotColor = NegmCrimson.copy(alpha = haloAlpha)
            )
            .testTag(if (compact) "breaking_badge_compact_pulsing" else "breaking_badge_pulsing")
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 10.dp,
                vertical = if (compact) 3.dp else 5.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 5.dp else 7.dp)
                    .scale(dotScale)
                    .clip(CircleShape)
                    .background(NegmWhite)
            )
            Text(
                text = label,
                style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = NegmWhite
            )
        }
    }
}

@Composable
fun NewsHeroCard(
    article: NewsArticle,
    isBookmarked: Boolean,
    onClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    onShareClick: () -> Unit,
    isOwnerStaff: Boolean = false,
    onFacebookPostClick: (() -> Unit)? = null,
    onCopyLinkClick: (() -> Unit)? = null,
    onWhatsAppShareClick: (() -> Unit)? = null,
    onOwnerClick: (() -> Unit)? = null
) {
    val lang = LocalAppLanguage.current
    val strings = LocalNegmStrings.current
    val neonOn = LocalNeonEffectsEnabled.current
    val activeAccent = LocalNeonAccentColor.current
    val glowLevel = LocalNeonGlowLevel.current
    val heroBorder = if (neonOn) {
        Brush.linearGradient(
            if (article.breaking || article.pinned) {
                listOf(activeAccent, NegmNeonGold, NegmNeonCyan)
            } else {
                listOf(activeAccent.copy(alpha = 0.72f), NegmNeonCyan.copy(alpha = 0.65f))
            }
        )
    } else {
        Brush.linearGradient(
            listOf(
                if (article.breaking) NegmCrimson.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline,
                if (article.breaking) NegmCrimson.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline
            )
        )
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (neonOn && glowLevel >= 1) {
                    Modifier.shadow(
                        elevation = if (glowLevel >= 2) 16.dp else 8.dp,
                        shape = RoundedCornerShape(22.dp),
                        ambientColor = if (article.breaking) activeAccent else NegmNeonCyan,
                        spotColor = activeAccent
                    )
                } else Modifier
            )
            .clickable(onClick = onClick)
            .testTag("hero_news_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        border = BorderStroke(if (neonOn) 1.4.dp else 1.dp, heroBorder)
    ) {
        Column {
            // Full-Bleed Immersive Magazine Cover
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(316.dp)
            ) {
                NegmNewsImage(
                    imageUrl = article.imageUrl,
                    contentDescription = article.title,
                    modifier = Modifier.fillMaxSize(),
                    showWatermarkChip = false
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color(0x52070C17),
                                0.35f to Color(0x1A070C17),
                                0.62f to Color(0xBD070C17),
                                1.0f to Color(0xF7070C17)
                            )
                        )
                )

                // Top-Start Category + Breaking Glass Pills & Top-End Quick Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        if (article.breaking) {
                            PulsingBreakingBadge(label = strings.breakingLabel)
                        }
                        Surface(
                            color = Color(0xCC0F172A),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.8.dp, NegmCyanAccent.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = article.categoryName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = NegmCyanAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (onWhatsAppShareClick != null) {
                            IconButton(
                                onClick = onWhatsAppShareClick,
                                modifier = Modifier.testTag("hero_whatsapp_btn")
                            ) {
                                Surface(
                                    color = Color(0xD915803D),
                                    shape = CircleShape,
                                    border = BorderStroke(0.9.dp, Color(0xFF4ADE80).copy(alpha = 0.75f)),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Chat,
                                            contentDescription = strings.shareWhatsApp,
                                            tint = NegmWhite,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (onCopyLinkClick != null) {
                            IconButton(
                                onClick = onCopyLinkClick,
                                modifier = Modifier.testTag("hero_copy_link_btn")
                            ) {
                                Surface(
                                    color = Color(0xC70F172A),
                                    shape = CircleShape,
                                    border = BorderStroke(0.9.dp, NegmCyanAccent.copy(alpha = 0.6f)),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = strings.copyLink,
                                            tint = NegmCyanAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                        IconButton(
                            onClick = onBookmarkClick,
                            modifier = Modifier.testTag("hero_bookmark_btn")
                        ) {
                            Surface(
                                color = Color(0xC70F172A),
                                shape = CircleShape,
                                border = BorderStroke(0.9.dp, NegmWhite.copy(alpha = 0.28f)),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                        contentDescription = strings.save,
                                        tint = if (isBookmarked) NegmGoldAccent else NegmWhite,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = onShareClick,
                            modifier = Modifier.testTag("hero_share_btn")
                        ) {
                            Surface(
                                color = Color(0xC70F172A),
                                shape = CircleShape,
                                border = BorderStroke(0.9.dp, NegmWhite.copy(alpha = 0.28f)),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = strings.share,
                                        tint = NegmWhite,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Overlay Editorial Broadcast Chyron
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(46.dp)
                                .background(NegmCrimson)
                        )
                        Text(
                            text = article.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = NegmWhite,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (LocalShowSummariesInFeed.current && article.summary.isNotBlank()) {
                        Text(
                            text = article.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                color = Color(0xCC0F172A),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(0.6.dp, NegmLiveEmerald.copy(alpha = 0.6f)),
                                modifier = if (onOwnerClick != null) {
                                    Modifier.clickable(onClick = onOwnerClick)
                                } else {
                                    Modifier
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                        .testTag("hero_verified_journalist"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = strings.verifiedOwnerCompact,
                                        tint = NegmLiveEmerald,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${strings.verifiedJournalistPrefix}${article.verifiedJournalistDisplay()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = NegmWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        color = NegmLiveEmerald.copy(alpha = 0.22f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = strings.verifiedOwnerTag,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = NegmLiveEmerald,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = DateFormatters.formatRelative(article.effectivePublishedMs(), lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = NegmGoldAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (isOwnerStaff && onFacebookPostClick != null) {
                Button(
                    onClick = onFacebookPostClick,
                    colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                    shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("owner_fb_post_btn_${article.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        tint = NegmWhite,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (strings.isEnglish)
                            "Owner Studio: Facebook & TikTok (Poster / MP4)"
                        else
                            "استوديو المالك • نشر فيسبوك أو تيك توك (بوستر / MP4)",
                        color = NegmWhite,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun NewsListCard(
    article: NewsArticle,
    isBookmarked: Boolean,
    onClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier,
    isOwnerStaff: Boolean = false,
    onFacebookPostClick: (() -> Unit)? = null,
    onCopyLinkClick: (() -> Unit)? = null,
    onWhatsAppShareClick: (() -> Unit)? = null,
    onOwnerClick: (() -> Unit)? = null
) {
    val lang = LocalAppLanguage.current
    val strings = LocalNegmStrings.current
    val neonOn = LocalNeonEffectsEnabled.current
    val activeAccent = LocalNeonAccentColor.current
    val isCompact = com.example.ui.theme.LocalCompactFeedMode.current
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(if (isCompact) 14.dp else 18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isCompact) 2.dp else 3.dp),
        border = BorderStroke(
            if (neonOn && (article.breaking || article.pinned)) 1.3.dp else 0.9.dp,
            when {
                neonOn && (article.breaking || article.pinned) -> activeAccent.copy(alpha = 0.78f)
                neonOn -> NegmNeonCyan.copy(alpha = 0.24f)
                article.breaking -> NegmCrimson.copy(alpha = 0.45f)
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)
            }
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Reversed Asymmetric Layout: Editorial Text First, Rounded Thumbnail Trailing
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (isCompact) 10.dp else 14.dp),
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 10.dp else 12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (article.breaking || article.pinned) {
                            PulsingBreakingBadge(label = strings.breakingLabel, compact = true)
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(NegmCyanAccent)
                            )
                        }
                        Text(
                            text = article.categoryName,
                            style = MaterialTheme.typography.labelSmall,
                            color = NegmCyanAccent,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = DateFormatters.formatRelative(article.effectivePublishedMs(), lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = article.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (LocalShowSummariesInFeed.current && article.summary.isNotBlank() && article.summary != article.title) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = article.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    VerifiedJournalistBadge(
                        journalistName = article.verifiedJournalistDisplay(),
                        compact = true,
                        modifier = if (onOwnerClick != null) {
                            Modifier.clickable(onClick = onOwnerClick)
                        } else {
                            Modifier
                        }
                    )
                }

                NegmNewsImage(
                    imageUrl = article.imageUrl,
                    contentDescription = article.title,
                    showWatermarkChip = false,
                    modifier = Modifier
                        .size(
                            width = if (isCompact) 82.dp else 106.dp,
                            height = if (isCompact) 82.dp else 106.dp
                        )
                        .clip(RoundedCornerShape(10.dp))
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 14.dp),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = article.sourceName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (article.viewsCount > 0L) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Visibility,
                                contentDescription = null,
                                tint = NegmGoldAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${article.viewsCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                val localCtx = androidx.compose.ui.platform.LocalContext.current
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (onWhatsAppShareClick != null) {
                        IconButton(
                            onClick = onWhatsAppShareClick,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("list_whatsapp_btn_${article.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Chat,
                                contentDescription = strings.shareWhatsApp,
                                tint = Color(0xFF16A34A),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (onCopyLinkClick != null) {
                        IconButton(
                            onClick = onCopyLinkClick,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("list_copy_link_btn_${article.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = strings.copyLink,
                                tint = NegmCyanAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            val snippet = com.example.util.ShareHelper.buildArticleShareText(
                                article = article,
                                isEnglish = lang == com.example.data.local.AppLanguage.EN
                            )
                            com.example.util.ShareHelper.copyPlainText(localCtx, article.title, snippet)
                            android.widget.Toast.makeText(
                                localCtx,
                                if (lang == com.example.data.local.AppLanguage.EN) {
                                    "Formatted snippet & link copied"
                                } else {
                                    "تم نسخ المقتطف المنسق ورابط الخبر"
                                },
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("list_snippet_btn_${article.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = if (lang == com.example.data.local.AppLanguage.EN) "Copy formatted snippet" else "نسخ مقتطف منسق",
                            tint = NegmGoldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onBookmarkClick,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = strings.save,
                            tint = if (isBookmarked) NegmGoldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onShareClick,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = strings.share,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (isOwnerStaff && onFacebookPostClick != null) {
                Surface(
                    color = NegmCrimson.copy(alpha = 0.12f),
                    border = BorderStroke(0.6.dp, NegmCrimson.copy(alpha = 0.42f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onFacebookPostClick)
                        .testTag("owner_fb_post_btn_${article.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            tint = NegmCrimson,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (strings.isEnglish)
                                "Owner: Publish to Facebook / TikTok"
                            else
                                "نشر للمالك • فيسبوك أو تيك توك (بوستر / MP4)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = NegmCrimson,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NewsHorizontalCard(
    article: NewsArticle,
    onClick: () -> Unit
) {
    val lang = LocalAppLanguage.current
    // Flagship Editorial Archive Card
    Card(
        modifier = Modifier
            .size(width = 238.dp, height = 214.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(
            0.9.dp,
            if (article.breaking) NegmCrimson.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline
        )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            NegmNewsImage(
                imageUrl = article.imageUrl,
                contentDescription = article.title,
                showWatermarkChip = false,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color(0x3D070C17),
                            0.45f to Color(0x22070C17),
                            1.0f to Color(0xF2070C17)
                        )
                    )
            )
            if (article.breaking) {
                PulsingBreakingBadge(
                    label = LocalNegmStrings.current.breakingLabel,
                    compact = true,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                )
            } else {
                Surface(
                    color = Color(0xCC0F172A),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.7.dp, NegmCyanAccent.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = article.categoryName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = NegmCyanAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = NegmWhite
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = article.sourceName,
                        style = MaterialTheme.typography.labelSmall,
                        color = NegmGoldAccent,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = DateFormatters.formatRelative(article.effectivePublishedMs(), lang),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFCBD5E1),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun OfflineStatusBanner(
    cachedCount: Int,
    lastSyncEpochMs: Long,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalNegmStrings.current
    val lang = LocalAppLanguage.current
    val isEn = strings.isEnglish
    val neonOn = LocalNeonEffectsEnabled.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (neonOn) 1.2.dp else 0.9.dp,
            color = if (neonOn) NegmNeonGold else NegmGoldAccent
        ),
        shadowElevation = if (neonOn) 4.dp else 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag("offline_status_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(NegmGoldAccent.copy(alpha = 0.12f))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = if (isEn) "Offline mode" else "وضع عدم الاتصال",
                tint = if (neonOn) NegmNeonGold else NegmGoldAccent,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isEn) {
                        "Offline Mode • $cachedCount cached stories ready"
                    } else {
                        "وضع عدم الاتصال • $cachedCount خبر محفوظ محلياً"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (lastSyncEpochMs > 0L) {
                    Text(
                        text = if (isEn) {
                            "Last sync: ${DateFormatters.formatRelative(lastSyncEpochMs, lang)}"
                        } else {
                            "آخر تحديث: ${DateFormatters.formatRelative(lastSyncEpochMs, lang)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            OutlinedButton(
                onClick = onRetryClick,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("offline_retry_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = if (isEn) "Retry connection" else "إعادة المحاولة",
                    tint = if (neonOn) NegmNeonCyan else NegmCyanAccent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (isEn) "Retry" else "إعادة",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (neonOn) NegmNeonCyan else NegmCyanAccent
                )
            }
        }
    }
}

@Composable
fun SectionHeaderRow(
    title: String,
    badge: String? = null,
    onMoreClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalNegmStrings.current
    val neonOn = LocalNeonEffectsEnabled.current
    val accentBarColor = if (neonOn) NegmNeonCrimson else NegmCrimson
    val badgeAccent = if (neonOn) NegmNeonCyan else NegmCyanAccent
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Box(
                modifier = Modifier
                    .width(if (neonOn) 5.dp else 4.dp)
                    .height(24.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        if (neonOn) {
                            Brush.verticalGradient(listOf(NegmNeonCrimson, NegmNeonGold))
                        } else {
                            Brush.verticalGradient(listOf(accentBarColor, accentBarColor))
                        }
                    )
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!badge.isNullOrBlank()) {
                Surface(
                    color = badgeAccent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(if (neonOn) 1.dp else 0.7.dp, badgeAccent.copy(alpha = if (neonOn) 0.72f else 0.4f))
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = badgeAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
        if (onMoreClick != null) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                modifier = Modifier.clickable(onClick = onMoreClick)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = strings.readMore,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = NegmCrimson
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = NegmCrimson,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SkeletonNewsLoader() {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "shimmerAlpha"
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha))
        )
        repeat(4) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha))
            )
        }
    }
}

@Composable
fun EmptyNewsState(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NegmStarEmblem(size = 36.dp)
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onActionClick != null) {
                Surface(
                    color = NegmCrimson,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.clickable(onClick = onActionClick)
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = NegmWhite,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun NegmEditorialDrawerSheet(
    currentRoute: String?,
    session: AuthUserSession?,
    categories: List<NewsCategory>,
    articleCountsByCategory: Map<String, Int>,
    todayCount: Int,
    onNavigateRoute: (String) -> Unit,
    onOpenAccount: () -> Unit,
    userProfile: UserProfile? = null,
    onOpenAiAssistant: () -> Unit = {},
    unreadNotificationsCount: Int = 0,
    onDecreaseFontScale: (() -> Unit)? = null,
    onIncreaseFontScale: (() -> Unit)? = null,
    canDecreaseFontScale: Boolean = true,
    canIncreaseFontScale: Boolean = true,
    onPinLiveWidget: (() -> Unit)? = null
) {
    val lang = LocalAppLanguage.current
    val strings = LocalNegmStrings.current
    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .width(310.dp)
            .testTag("editorial_navigation_drawer")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NegmBrandLogo()
                Surface(
                    color = NegmLiveEmerald.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (strings.isEnglish) "LIVE 24/7" else "مباشر 24/7",
                        style = MaterialTheme.typography.labelSmall,
                        color = NegmLiveEmerald,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenAccount)
                    .padding(bottom = 2.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (session != null) {
                        NegmUserAvatar(
                            photoUrl = userProfile?.photoUrl?.takeIf { it.isNotBlank() } ?: session.photoUrl,
                            customAvatarDataUrl = userProfile?.customAvatarDataUrl.orEmpty(),
                            displayName = userProfile?.displayName?.takeIf { it.isNotBlank() } ?: session.displayName,
                            size = 44.dp,
                            cornerRadius = 12.dp,
                            borderColor = if (session.canPublishAsOwner()) NegmLiveEmerald else NegmGoldAccent,
                            isOwnerHighlight = session.canPublishAsOwner()
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = userProfile?.displayName?.takeIf { it.isNotBlank() }
                                ?: session?.displayName
                                ?: strings.signInWithGoogle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = session?.email ?: (if (strings.isEnglish) "Tap for optional sign-in & cloud sync" else "اضغط لتسجيل الدخول ومزامنة محفوظاتك"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val badge = userProfile?.verifiedRoleBadge.orEmpty()
                        if (badge.isNotBlank()) {
                            val badgeText = when (badge.lowercase()) {
                                "editor" -> if (strings.isEnglish) "Verified Editor ✓" else "محرر معتمد ✓"
                                "moderator" -> if (strings.isEnglish) "Verified Moderator ✓" else "مشرف معتمد ✓"
                                "reporter" -> if (strings.isEnglish) "Verified Reporter ✓" else "مراسل معتمد ✓"
                                else -> badge
                            }
                            Surface(
                                color = NegmGold.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NegmGold,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        } else {
                            VerifiedJournalistBadge(journalistName = VERIFIED_JOURNALIST_NAME, compact = true)
                        }
                    }
                }
            }

            // Quick Utility Strip inside 3-Bar Side Drawer (Search, Alerts, Font Scale)
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onNavigateRoute(NegmRoutes.SEARCH) }
                                .testTag("drawer_search_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = strings.searchTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onNavigateRoute(NegmRoutes.NOTIFICATIONS) }
                                .testTag("drawer_notifications_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.Notifications, contentDescription = null, tint = NegmCrimson, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (strings.isEnglish) "Alerts" else "الإشعارات",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (unreadNotificationsCount > 0) {
                                    Spacer(Modifier.width(6.dp))
                                    Surface(
                                        color = NegmCrimson,
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.testTag("drawer_notifications_badge")
                                    ) {
                                        Text(
                                            text = if (unreadNotificationsCount > 99) "99+" else unreadNotificationsCount.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = NegmWhite,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (onDecreaseFontScale != null && onIncreaseFontScale != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (strings.isEnglish) "Reading Text Size" else "حجم خط القراءة",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.testTag("drawer_font_control")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .clickable(enabled = canDecreaseFontScale, onClick = onDecreaseFontScale)
                                            .padding(horizontal = 12.dp)
                                            .testTag("drawer_font_decrease_btn")
                                    ) {
                                        Text(
                                            text = "A-",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (canDecreaseFontScale) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(16.dp)
                                            .background(MaterialTheme.colorScheme.outline)
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .clickable(enabled = canIncreaseFontScale, onClick = onIncreaseFontScale)
                                            .padding(horizontal = 12.dp)
                                            .testTag("drawer_font_increase_btn")
                                    ) {
                                        Text(
                                            text = "A+",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (canIncreaseFontScale) NegmCrimson else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

            val drawerItemColors = NavigationDrawerItemDefaults.colors(
                selectedContainerColor = NegmCrimson.copy(alpha = 0.16f),
                selectedIconColor = NegmCrimson,
                selectedTextColor = NegmCrimson,
                unselectedContainerColor = Color.Transparent,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                color = NegmGold.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, NegmGoldAccent.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenAiAssistant)
                    .testTag("drawer_ai_assistant_item")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = NegmGold)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (strings.isEnglish) "NEGM NEWS Smart Desk (AI)" else "غرفة التحليل الذكي • نجم نيوز AI",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = NegmGold
                        )
                        Text(
                            text = if (strings.isEnglish) "Instant news summary & deep analysis" else "تلخيص فوري وتحليل عميق للأخبار",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Prominent NEGM_NES API Key Generator button + quick instructions in side drawer
            val drawerApiInteraction = remember { MutableInteractionSource() }
            Surface(
                color = NegmNeonCyan.copy(alpha = 0.11f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, NegmNeonCyan.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .negmBounceGlow(
                        glowColor = NegmNeonCyan,
                        cornerRadius = 12.dp,
                        pressedScale = 0.96f,
                        interactionSource = drawerApiInteraction
                    )
                    .clickable(
                        interactionSource = drawerApiInteraction,
                        indication = null
                    ) { onNavigateRoute(NegmRoutes.NEGM_API) }
                    .testTag("drawer_negm_api_generator_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Key, contentDescription = null, tint = NegmNeonCyan)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (strings.isEnglish) "Generate NEGM_NES API" else "توليد مفتاح NEGM_NES",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = NegmNeonCyan
                            )
                            Surface(
                                color = NegmLiveEmerald.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (strings.isEnglish) "FREE" else "مجاني",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = NegmLiveEmerald,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(
                            text = if (strings.isEnglish)
                                "1) Sign in  2) Tap Generate  3) Copy embed code into your site. Auto-watermarked with NEGM NEWS."
                            else
                                "١) سجّل دخولك  ٢) اضغط توليد المفتاح  ٣) انسخ كود التضمين في موقعك لتعرض الأخبار والصور مختومة تلقائياً.",
                            style = MaterialTheme.typography.labelSmall,
                            lineHeight = 16.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (onPinLiveWidget != null) {
                Surface(
                    color = NegmCrimson.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NegmCrimson.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onPinLiveWidget)
                        .testTag("drawer_pin_widget_item")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Widgets, contentDescription = null, tint = NegmCrimson)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (strings.isEnglish) "Home Screen Live Widget" else "أيقونة البث المباشر على الشاشة",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = NegmCrimson
                            )
                            Text(
                                text = if (strings.isEnglish) "Live clock + latest breaking ticker" else "ساعة حية + آخر خبر + شريط عاجل",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            NavigationDrawerItem(
                label = { Text(strings.navHome, fontWeight = FontWeight.Bold) },
                selected = currentRoute == NegmRoutes.HOME,
                onClick = { onNavigateRoute(NegmRoutes.HOME) },
                icon = { Icon(Icons.Default.Home, contentDescription = null) },
                colors = drawerItemColors
            )
            NavigationDrawerItem(
                label = { Text(strings.liveTvChannelsTab, fontWeight = FontWeight.SemiBold) },
                selected = currentRoute == NegmRoutes.LIVE,
                onClick = { onNavigateRoute(NegmRoutes.LIVE) },
                icon = { Icon(Icons.Default.LiveTv, contentDescription = null) },
                colors = drawerItemColors
            )
            NavigationDrawerItem(
                label = { Text(strings.breakingNewsTitle) },
                selected = currentRoute == NegmRoutes.BREAKING,
                onClick = { onNavigateRoute(NegmRoutes.BREAKING) },
                icon = { Icon(Icons.Default.FlashOn, contentDescription = null) },
                colors = drawerItemColors
            )
            NavigationDrawerItem(
                label = { Text(strings.latestNewsTitle) },
                selected = currentRoute == NegmRoutes.LATEST,
                onClick = { onNavigateRoute(NegmRoutes.LATEST) },
                icon = { Icon(Icons.Default.Newspaper, contentDescription = null) },
                colors = drawerItemColors
            )
            NavigationDrawerItem(
                label = { Text("${strings.todayTop50Title} ($todayCount)") },
                selected = currentRoute == NegmRoutes.TODAY,
                onClick = { onNavigateRoute(NegmRoutes.TODAY) },
                icon = { Icon(Icons.Default.Today, contentDescription = null) },
                colors = drawerItemColors
            )
            NavigationDrawerItem(
                label = { Text(strings.mostReadTitle) },
                selected = currentRoute == NegmRoutes.POPULAR,
                onClick = { onNavigateRoute(NegmRoutes.POPULAR) },
                icon = { Icon(Icons.Default.TrendingUp, contentDescription = null) },
                colors = drawerItemColors
            )
            NavigationDrawerItem(
                label = { Text(strings.navBookmarks) },
                selected = currentRoute == NegmRoutes.BOOKMARKS,
                onClick = { onNavigateRoute(NegmRoutes.BOOKMARKS) },
                icon = { Icon(Icons.Default.Bookmark, contentDescription = null) },
                colors = drawerItemColors
            )
            NavigationDrawerItem(
                label = { Text(strings.notificationsTitle) },
                selected = currentRoute == NegmRoutes.NOTIFICATIONS,
                onClick = { onNavigateRoute(NegmRoutes.NOTIFICATIONS) },
                icon = { Icon(Icons.Default.Notifications, contentDescription = null) },
                badge = if (unreadNotificationsCount > 0) {
                    {
                        Surface(
                            color = NegmCrimson,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = if (unreadNotificationsCount > 99) "99+" else unreadNotificationsCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = NegmWhite,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                } else null,
                colors = drawerItemColors
            )
            NavigationDrawerItem(
                label = {
                    Text(
                        text = if (strings.isEnglish) "Commercial Channel (100M+)" else "القناة التجارية 100M+",
                        fontWeight = FontWeight.Bold
                    )
                },
                selected = currentRoute == NegmRoutes.COMMERCIAL_PROFILE,
                onClick = { onNavigateRoute(NegmRoutes.COMMERCIAL_PROFILE) },
                icon = { Icon(Icons.Default.Campaign, contentDescription = null, tint = NegmGoldAccent) },
                colors = drawerItemColors,
                modifier = Modifier.testTag("drawer_commercial_channel_item")
            )
            NavigationDrawerItem(
                label = {
                    Text(
                        text = if (strings.isEnglish) "Studio: 15s Split & Invoices" else "تقسيم الفيديو 15ث والفواتير",
                        fontWeight = FontWeight.Bold
                    )
                },
                selected = currentRoute == NegmRoutes.STUDIO_TOOLS,
                onClick = { onNavigateRoute(NegmRoutes.STUDIO_TOOLS) },
                icon = { Icon(Icons.Default.MovieCreation, contentDescription = null, tint = NegmCrimson) },
                colors = drawerItemColors,
                modifier = Modifier.testTag("drawer_studio_tools_item")
            )

            if (session.canPublishAsOwner()) {
                NavigationDrawerItem(
                    label = { Text(strings.adminDashboardTitle, fontWeight = FontWeight.Bold) },
                    selected = currentRoute == NegmRoutes.ADMIN,
                    onClick = { onNavigateRoute(NegmRoutes.ADMIN) },
                    icon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = null) },
                    colors = drawerItemColors
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
            )
            Text(
                text = strings.categoriesTitle,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = NegmCrimson,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
            categories.forEach { cat ->
                val count = articleCountsByCategory[cat.id] ?: 0
                NavigationDrawerItem(
                    label = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(cat.localizedName(lang))
                            if (count > 0) {
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    selected = false,
                    onClick = { onNavigateRoute(NegmRoutes.categoryDetail(cat.id)) },
                    icon = { Icon(Icons.Default.Category, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    colors = drawerItemColors
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
            )
            NavigationDrawerItem(
                label = { Text(strings.settingsTitle) },
                selected = currentRoute == NegmRoutes.SETTINGS,
                onClick = { onNavigateRoute(NegmRoutes.SETTINGS) },
                icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                colors = drawerItemColors
            )
            NavigationDrawerItem(
                label = { Text(strings.aboutTitle) },
                selected = currentRoute == NegmRoutes.ABOUT,
                onClick = { onNavigateRoute(NegmRoutes.ABOUT) },
                icon = { Icon(Icons.Default.Info, contentDescription = null) },
                colors = drawerItemColors
            )
            NavigationDrawerItem(
                label = { Text(strings.contactTitle) },
                selected = currentRoute == NegmRoutes.CONTACT,
                onClick = { onNavigateRoute(NegmRoutes.CONTACT) },
                icon = { Icon(Icons.Default.Mail, contentDescription = null) },
                colors = drawerItemColors
            )
            val drawerUriHandler = LocalUriHandler.current
            NavigationDrawerItem(
                label = {
                    Text(
                        text = if (strings.isEnglish) "Facebook Page $OFFICIAL_FACEBOOK_HANDLE" else "صفحة فيسبوك الرسمية $OFFICIAL_FACEBOOK_HANDLE",
                        color = NegmFacebookBlue,
                        fontWeight = FontWeight.Bold
                    )
                },
                selected = false,
                onClick = { runCatching { drawerUriHandler.openUri(OFFICIAL_FACEBOOK_URL) } },
                icon = { Icon(Icons.Default.OpenInNew, contentDescription = null, tint = NegmFacebookBlue) },
                colors = drawerItemColors
            )
        }
    }
}

@Composable
fun ApkFingerprintCopyCard(
    onCopied: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    val strings = LocalNegmStrings.current
    val fingerprints = remember(context) { GoogleAuthManager.getApkSigningFingerprints(context) } ?: return

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("apk_fingerprint_copy_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (strings.isEnglish)
                    "Current APK Signing Fingerprints (${context.packageName}):"
                else
                    "بصمة التوقيع الحالية للتطبيق (${context.packageName}):",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "SHA-1: ${fingerprints.sha1Colon}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "SHA-256: ${fingerprints.sha256Colon}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(fingerprints.sha1Colon))
                        onCopied(if (strings.isEnglish) "SHA-1 copied (clean hex)" else "تم نسخ SHA-1 فقط بنجاح")
                    },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("copy_sha1_btn")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp), tint = NegmCrimson)
                    Spacer(Modifier.width(4.dp))
                    Text(if (strings.isEnglish) "Copy SHA-1" else "نسخ SHA-1", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(fingerprints.sha256Colon))
                        onCopied(if (strings.isEnglish) "SHA-256 copied (clean hex)" else "تم نسخ SHA-256 فقط بنجاح")
                    },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("copy_sha256_btn")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp), tint = NegmCrimson)
                    Spacer(Modifier.width(4.dp))
                    Text(if (strings.isEnglish) "Copy SHA-256" else "نسخ SHA-256", style = MaterialTheme.typography.labelSmall)
                }
            }
            OutlinedButton(
                onClick = {
                    runCatching {
                        uriHandler.openUri("https://console.firebase.google.com/project/gen-lang-client-0743326320/settings/general")
                    }
                },
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_firebase_console_btn")
            ) {
                Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp), tint = NegmCrimson)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (strings.isEnglish) "Open Firebase Console Settings" else "فتح إعدادات مشروع Firebase لإضافة البصمة",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
fun FacebookPostStudioDialog(
    state: FacebookPostStudioState,
    onHeadlineRegenerate: (String) -> Unit,
    onUpdateOptions: (PosterAspectMode?, PosterStylePreset?, PublishPlatform?) -> Unit = { _, _, _ -> },
    onMediaModeChange: (StudioMediaMode) -> Unit = {},
    onCaptionChange: (String) -> Unit,
    onCopyCaption: (String) -> Unit,
    onPublishFacebook: (android.net.Uri?, Boolean, String) -> Unit,
    onPublishTikTok: (android.net.Uri?, Boolean, String) -> Unit = { _, _, _ -> },
    onPublishWhatsApp: (android.net.Uri?, Boolean, String) -> Unit = { _, _, _ -> },
    onDismiss: () -> Unit
) {
    val article = state.article ?: return
    val context = LocalContext.current
    val strings = LocalNegmStrings.current
    val lang = LocalAppLanguage.current
    val uriHandler = LocalUriHandler.current
    var headlineInput by remember(article.id, state.headlineDraft) {
        mutableStateOf(state.headlineDraft.ifBlank { article.title })
    }
    val wantsVideo = state.mediaMode == StudioMediaMode.REAL_MP4_VIDEO
    val resolvedVideoUri = state.videoUri
    val activeMediaUri = if (wantsVideo && resolvedVideoUri != null) resolvedVideoUri else state.posterUri
    val activeIsVideo = wantsVideo && resolvedVideoUri != null
    val previewHeight = when (state.aspectMode) {
        PosterAspectMode.REELS_VERTICAL -> 330.dp
        PosterAspectMode.BROADCAST_WIDE -> 200.dp
        PosterAspectMode.FACEBOOK_SQUARE -> 255.dp
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .testTag("facebook_post_studio_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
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
                        Surface(
                            color = NegmCrimson,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LiveTv,
                                contentDescription = null,
                                tint = NegmWhite,
                                modifier = Modifier.padding(6.dp).size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = if (strings.isEnglish) {
                                    "NEGM Broadcast Studio • Facebook & TikTok"
                                } else {
                                    "استوديو البث والريلز • فيسبوك وتيك توك"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (strings.isEnglish) {
                                    "Real MP4 Reels & Editorial Posters • Publish to FB or TikTok"
                                } else {
                                    "تصدير فيديو MP4 حقيقي أو بوستر إخباري • نشر مباشر لفيسبوك أو تيك توك"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = NegmGoldAccent
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = if (strings.isEnglish) "Close" else "إغلاق")
                    }
                }

                // Media Output Mode Toggle: Real MP4 Video vs HD Broadcast Poster
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioMediaMode.entries.forEach { mode ->
                        val selected = state.mediaMode == mode
                        val accent = if (mode == StudioMediaMode.REAL_MP4_VIDEO) NegmCrimson else NegmGoldAccent
                        Surface(
                            color = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (selected) accent else MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onMediaModeChange(mode) }
                                .testTag("studio_media_mode_${mode.name}")
                        ) {
                            Text(
                                text = if (strings.isEnglish) mode.labelEn else mode.labelAr,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // Caption Tone Preset Toggle (Facebook vs TikTok Hashtags)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PublishPlatform.entries.forEach { platform ->
                        val selected = state.targetPlatform == platform
                        val label = when (platform) {
                            PublishPlatform.FACEBOOK -> if (strings.isEnglish) "Caption: Facebook" else "وصف فيسبوك"
                            PublishPlatform.TIKTOK -> if (strings.isEnglish) "Caption: TikTok Reels" else "وصف تيك توك ريلز"
                        }
                        val activeColor = if (platform == PublishPlatform.TIKTOK) NegmCrimson else NegmFacebookBlue
                        Surface(
                            color = if (selected) activeColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (selected) activeColor else MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onUpdateOptions(null, null, platform) }
                                .testTag("studio_platform_${platform.name}")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // Aspect Format Selector (1:1 Feed, 9:16 Reels/TikTok, 16:9 Broadcast)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PosterAspectMode.entries.forEach { mode ->
                        val selected = state.aspectMode == mode
                        Surface(
                            color = if (selected) NegmSapphire.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (selected) NegmCyanAccent else MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onUpdateOptions(mode, null, null) }
                                .testTag("studio_aspect_${mode.name}")
                        ) {
                            Text(
                                text = if (strings.isEnglish) mode.labelEn else mode.labelAr,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) NegmWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // Frame & Style Preset Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PosterStylePreset.entries.forEach { preset ->
                        val selected = state.stylePreset == preset
                        val accent = when (preset) {
                            PosterStylePreset.BROADCAST_CLASSIC -> NegmCyanAccent
                            PosterStylePreset.BREAKING_CRIMSON -> NegmCrimson
                            PosterStylePreset.ROYAL_GOLD -> NegmGoldAccent
                            PosterStylePreset.SPLIT_EDITORIAL -> NegmGoldAccent
                            PosterStylePreset.MAGAZINE_COVER -> NegmWhite
                            PosterStylePreset.DARK_STUDIO_GLASS -> NegmCyanAccent
                            PosterStylePreset.NEON_TICKER_PRO -> Color(0xFF22D3EE)
                            PosterStylePreset.ROYAL_EMERALD -> NegmLiveEmerald
                            PosterStylePreset.MASTHEAD_3D -> Color(0xFFF43F5E)
                            PosterStylePreset.URGENT_GOLD -> Color(0xFFF59E0B)
                            PosterStylePreset.CYBER_NEON_PULSE -> NegmNeonCyan
                            PosterStylePreset.BREAKING_LASER_RED -> NegmNeonCrimson
                            PosterStylePreset.MIDNIGHT_GOLD_LIVE -> NegmNeonGold
                        }
                        Surface(
                            color = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (selected) accent else MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onUpdateOptions(null, preset, null) }
                                .testTag("studio_style_${preset.name}")
                        ) {
                            Text(
                                text = if (strings.isEnglish) preset.labelEn else preset.labelAr,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // One-Tap Neon Social Card Templates for Facebook
                Surface(
                    color = Color(0xFF0A1022),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, NegmNeonCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_quick_neon_bar")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (strings.isEnglish) "⚡ One-Tap Neon Facebook Cards" else "⚡ قوالب نيون بضغطة واحدة لفيسبوك",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = NegmNeonCyan
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                Triple(
                                    PosterStylePreset.CYBER_NEON_PULSE,
                                    if (strings.isEnglish) "Cyber" else "سايبر",
                                    NegmNeonCyan to "studio_one_tap_cyber"
                                ),
                                Triple(
                                    PosterStylePreset.BREAKING_LASER_RED,
                                    if (strings.isEnglish) "Laser Red" else "ليزر عاجل",
                                    NegmNeonCrimson to "studio_one_tap_laser"
                                ),
                                Triple(
                                    PosterStylePreset.MIDNIGHT_GOLD_LIVE,
                                    if (strings.isEnglish) "Gold Live" else "ذهبي ليلي",
                                    NegmNeonGold to "studio_one_tap_gold"
                                )
                            ).forEach { (preset, lbl, colorAndTag) ->
                                val (clr, tag) = colorAndTag
                                val isActive = state.stylePreset == preset && state.aspectMode == PosterAspectMode.FACEBOOK_SQUARE
                                Surface(
                                    color = if (isActive) clr else clr.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(1.dp, clr),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            onMediaModeChange(StudioMediaMode.HD_POSTER)
                                            onUpdateOptions(
                                                PosterAspectMode.FACEBOOK_SQUARE,
                                                preset,
                                                PublishPlatform.FACEBOOK
                                            )
                                        }
                                        .testTag(tag)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp)
                                    ) {
                                        Text(
                                            text = lbl,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isActive) Color(0xFF05070D) else clr,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(previewHeight)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0A0C10))
                        .border(0.8.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.isGenerating) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(color = NegmCrimson)
                            Text(
                                text = if (strings.isEnglish) "Rendering broadcast frame..." else "جاري تصميم إطار البث الإخباري...",
                                style = MaterialTheme.typography.labelMedium,
                                color = NegmWhite
                            )
                        }
                    } else if (state.posterFile != null) {
                        val stamp = state.posterFile.lastModified()
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(state.posterFile)
                                .memoryCacheKey("${state.posterFile.absolutePath}_$stamp")
                                .diskCacheKey("${state.posterFile.absolutePath}_$stamp")
                                .build(),
                            contentDescription = article.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (wantsVideo) {
                            Surface(
                                color = if (state.isEncodingVideo) Color(0xCC0A0C10) else NegmLiveEmerald,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = when {
                                        state.isEncodingVideo && strings.isEnglish -> "Encoding real MP4 broadcast video..."
                                        state.isEncodingVideo -> "جاري تحويل الفيديو الحقيقي بصيغة MP4..."
                                        activeIsVideo && strings.isEnglish -> "Voiced MP4 News Reel Ready (H.264 + AAC)"
                                        activeIsVideo -> "فيديو MP4 ناطق جاهز للنشر (صوت + صورة + أيقونة بث)"
                                        else -> state.error ?: "HD Poster"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = NegmWhite,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    } else {
                        Text(
                            text = state.error ?: (if (strings.isEnglish) "Poster unavailable" else "تعذر توليد الصورة"),
                            style = MaterialTheme.typography.bodySmall,
                            color = NegmCrimson,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = headlineInput,
                    onValueChange = { headlineInput = it },
                    label = { Text(if (strings.isEnglish) "Broadcast Chyron Headline" else "عنوان البث الرئيسي على الشاشة") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onHeadlineRegenerate(headlineInput) },
                        enabled = !state.isGenerating && headlineInput.isNotBlank(),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = NegmCrimson)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (strings.isEnglish) "Refresh Studio" else "تحديث التصميم",
                            color = NegmCrimson,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val newCaption = if (state.targetPlatform == PublishPlatform.TIKTOK) {
                                ShareHelper.buildTikTokPostCaption(article, headlineInput, lang)
                            } else {
                                ShareHelper.buildFacebookPostCaption(article, headlineInput, lang)
                            }
                            onCaptionChange(newCaption)
                        },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, NegmGoldAccent),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fb_studio_viral_tags_btn")
                    ) {
                        Icon(Icons.Default.FlashOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = NegmGoldAccent)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (strings.isEnglish) "Viral Hashtags" else "هاشتاجات فيرال",
                            color = NegmGoldAccent,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                OutlinedTextField(
                    value = state.captionDraft,
                    onValueChange = onCaptionChange,
                    label = {
                        Text(
                            if (strings.isEnglish) "Caption + Hashtags (Auto-copied)"
                            else "الوصف الكامل + الهاشتاجات (يُنسخ تلقائياً)"
                        )
                    },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )

                // Utility row: Copy caption + Open FB Page + Open TikTok
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onCopyCaption(state.captionDraft) },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (strings.isEnglish) "Copy" else "نسخ النص", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { runCatching { uriHandler.openUri(OFFICIAL_FACEBOOK_URL) } },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, NegmFacebookBlue),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fb_studio_open_page_btn")
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null, tint = NegmFacebookBlue, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("N3gmNews", color = NegmFacebookBlue, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { runCatching { uriHandler.openUri(OFFICIAL_TIKTOK_URL) } },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, NegmGoldAccent),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null, tint = NegmGoldAccent, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("TikTok", color = NegmGoldAccent, maxLines = 1)
                    }
                }

                // Dual Direct Publish Buttons: ALWAYS show BOTH Facebook AND TikTok!
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onPublishFacebook(activeMediaUri, activeIsVideo, state.captionDraft) },
                        enabled = !state.isGenerating && !(wantsVideo && state.isEncodingVideo),
                        colors = ButtonDefaults.buttonColors(containerColor = NegmFacebookBlue),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fb_studio_publish_btn")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = NegmWhite, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (strings.isEnglish) "Post Facebook" else "نشر على فيسبوك",
                            color = NegmWhite,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = { onPublishTikTok(activeMediaUri, activeIsVideo, state.captionDraft) },
                        enabled = !state.isGenerating && !(wantsVideo && state.isEncodingVideo),
                        colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("studio_publish_tiktok_btn")
                    ) {
                        Icon(Icons.Default.LiveTv, contentDescription = null, tint = NegmWhite, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (strings.isEnglish) "Post TikTok" else "نشر على تيك توك",
                            color = NegmWhite,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Button(
                    onClick = { onPublishWhatsApp(activeMediaUri, activeIsVideo, state.captionDraft) },
                    enabled = !state.isGenerating && !(wantsVideo && state.isEncodingVideo),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_publish_whatsapp_btn")
                ) {
                    Icon(Icons.Default.Chat, contentDescription = null, tint = NegmWhite, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (strings.isEnglish) "Share Poster / Video Directly to WhatsApp" else "مشاركة البوستر / الفيديو مباشرة عبر واتساب",
                        color = NegmWhite,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun NegmFloatingNotificationBubble(
    bubbleState: FloatingBubbleState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!bubbleState.isVisible || bubbleState.article == null) return
    val strings = LocalNegmStrings.current
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    val pulseTransition = rememberInfiniteTransition(label = "bubble_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Box(
        modifier = modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX += dragAmount.x
                    offsetY += dragAmount.y
                }
            }
            .testTag("floating_news_bubble"),
        contentAlignment = Alignment.Center
    ) {
        if (bubbleState.unreadCount > 0) {
            Box(
                modifier = Modifier
                    .size(70.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(NegmCrimson.copy(alpha = 0.24f))
            )
        }
        Surface(
            shape = CircleShape,
            color = Color(0xFF0A0C10),
            border = BorderStroke(2.2.dp, NegmCrimson),
            shadowElevation = 10.dp,
            modifier = Modifier
                .size(62.dp)
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onClick)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_negm_official_logo),
                contentDescription = if (strings.isEnglish) "Open breaking news quick popup" else "فتح نافذة الخبر العاجل المصغرة",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (bubbleState.unreadCount > 0) {
            Surface(
                color = NegmCrimson,
                shape = CircleShape,
                border = BorderStroke(1.5.dp, NegmWhite),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(22.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = bubbleState.unreadCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = NegmWhite,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
fun NegmCenteredMiniAppPopup(
    bubbleState: FloatingBubbleState,
    isBookmarked: Boolean,
    onOpenFullStory: (NewsArticle) -> Unit,
    onToggleBookmark: (NewsArticle) -> Unit,
    onCopyLink: (NewsArticle) -> Unit,
    onShareArticle: (NewsArticle) -> Unit,
    onWatchLive: () -> Unit,
    onNextStory: () -> Unit,
    onMinimize: () -> Unit,
    onDismiss: () -> Unit
) {
    val article = bubbleState.article
    val strings = LocalNegmStrings.current
    val lang = LocalAppLanguage.current

    AnimatedVisibility(
        visible = bubbleState.isExpandedPopup && article != null,
        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.86f, animationSpec = spring()),
        exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.88f)
    ) {
        if (article != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xAA04060A))
                    .clickable(onClick = onMinimize)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.2.dp, NegmCrimson.copy(alpha = 0.75f)),
                    shadowElevation = 18.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp)
                        .clickable(enabled = false) {}
                        .testTag("centered_mini_app_popup")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        // Mini App Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(NegmCrimson.copy(alpha = 0.16f), NegmSapphire.copy(alpha = 0.16f))
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_negm_official_logo),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                )
                                Column {
                                    Text(
                                        text = "NEGM NEWS • MINI",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = NegmCrimson
                                    )
                                    Text(
                                        text = "${article.categoryName} • ${DateFormatters.formatRelative(article.effectivePublishedMs(), lang)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                IconButton(
                                    onClick = onNextStory,
                                    modifier = Modifier.testTag("mini_popup_next_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = if (strings.isEnglish) "Next story" else "الخبر التالي",
                                        tint = NegmCyanAccent
                                    )
                                }
                                IconButton(
                                    onClick = onMinimize,
                                    modifier = Modifier.testTag("mini_popup_minimize_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = if (strings.isEnglish) "Minimize" else "تصغير للدائرة"
                                    )
                                }
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.testTag("mini_popup_close_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = if (strings.isEnglish) "Dismiss" else "إغلاق"
                                    )
                                }
                            }
                        }

                        // Story Cover Image
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(185.dp)
                        ) {
                            NegmNewsImage(
                                imageUrl = article.imageUrl,
                                contentDescription = article.title,
                                showWatermarkChip = true,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (article.breaking) {
                                Surface(
                                    color = NegmCrimson,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = strings.breakingLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = NegmWhite,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        // Headline, Summary, Quick Actions
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = article.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (article.summary.isNotBlank() && article.summary != article.title) {
                                Text(
                                    text = article.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onToggleBookmark(article) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                        contentDescription = null,
                                        tint = if (isBookmarked) NegmCrimson else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isBookmarked) strings.saved else strings.save, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onCopyLink(article) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mini_popup_copy_btn")
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (strings.isEnglish) "Copy" else "نسخ", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onShareArticle(article) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.share, maxLines = 1)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onOpenFullStory(article) },
                                    colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1.35f)
                                        .testTag("mini_popup_open_full_btn")
                                ) {
                                    Text(
                                        text = if (strings.isEnglish) "Open Full Story" else "فتح الخبر بالكامل",
                                        color = NegmWhite,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                                OutlinedButton(
                                    onClick = onWatchLive,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, NegmCyanAccent),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mini_popup_live_btn")
                                ) {
                                    Icon(Icons.Default.LiveTv, contentDescription = null, tint = NegmCyanAccent, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (strings.isEnglish) "Live 24/7" else "بث 24/7",
                                        color = NegmCyanAccent,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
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

@Composable
fun NegmUserAvatar(
    photoUrl: String,
    customAvatarDataUrl: String,
    displayName: String,
    size: Dp = 44.dp,
    cornerRadius: Dp = 12.dp,
    borderColor: Color = NegmGoldAccent,
    isOwnerHighlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    val decodedBitmap: ImageBitmap? = remember(customAvatarDataUrl) {
        if (!customAvatarDataUrl.startsWith("data:image", ignoreCase = true)) {
            null
        } else {
            runCatching {
                val base64Part = customAvatarDataUrl.substringAfter(",", "")
                if (base64Part.isBlank()) null
                else {
                    val bytes = Base64.decode(base64Part, Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }

    val shape = RoundedCornerShape(cornerRadius)
    if (decodedBitmap != null) {
        Image(
            bitmap = decodedBitmap,
            contentDescription = displayName.ifBlank { "صورة الملف الشخصي" },
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(shape)
                .border(1.5.dp, borderColor, shape)
        )
    } else if (photoUrl.isNotBlank()) {
        AsyncImage(
            model = photoUrl,
            contentDescription = displayName.ifBlank { "صورة الملف الشخصي" },
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(shape)
                .border(1.5.dp, borderColor, shape)
        )
    } else {
        Surface(
            color = if (isOwnerHighlight) NegmLiveEmerald else NegmSapphire,
            shape = shape,
            border = BorderStroke(1.2.dp, borderColor),
            modifier = modifier.size(size)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = displayName.ifBlank { "الملف الشخصي" },
                    tint = NegmWhite,
                    modifier = Modifier.size(size * 0.56f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NegmAiAssistantSheet(
    uiState: NegmAiUiState,
    attachedArticle: NewsArticle?,
    analysisMode: AiAnalysisMode = AiAnalysisMode.INSTANT,
    onSelectAnalysisMode: (AiAnalysisMode) -> Unit = {},
    onAskPrompt: (String) -> Unit,
    onDetachArticle: () -> Unit,
    onCopyResponse: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalNegmStrings.current
    var promptInput by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val quickPrompts = if (attachedArticle != null) {
        if (strings.isEnglish) {
            listOf(
                "Summarize this story in 3 crisp bullet points",
                "Why does this news matter to readers right now?",
                "Analyze geopolitical & economic implications and what to watch next"
            )
        } else {
            listOf(
                "لخّص هذا الخبر في 3 نقاط سريعة وواضحة",
                "لماذا يهم القارئ هذا الخبر وما تأثيره المباشر؟",
                "قدّم تحليلاً عميقاً للخلفية والتداعيات وما المتوقع تالياً"
            )
        }
    } else {
        if (strings.isEnglish) {
            listOf(
                "Give me an executive briefing of today's top live headlines",
                "Highlight the most urgent breaking developments right now",
                "Deep analysis of today's major economic & political shifts"
            )
        } else {
            listOf(
                "أعطني موجزاً تحريرياً لأهم أخبار اليوم العاجلة",
                "ما أبرز التطورات المتسارعة الآن في المشهد العربي والعالمي؟",
                "تحليل عميق لأهم العناوين الاقتصادية والسياسية اليوم"
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("negm_ai_assistant_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    Surface(
                        color = NegmGold.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NegmGoldAccent.copy(alpha = 0.6f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = NegmGold,
                            modifier = Modifier.padding(8.dp).size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (strings.isEnglish) "NEGM NEWS Smart Desk" else "غرفة التحليل الذكي • نجم نيوز",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (strings.isEnglish) "Executive newsroom briefings & deep context" else "إيجاز تحريري فوري وتحليل عميق للخلفيات والأثر",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = if (strings.isEnglish) "Close" else "إغلاق"
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = analysisMode == AiAnalysisMode.INSTANT,
                    onClick = { onSelectAnalysisMode(AiAnalysisMode.INSTANT) },
                    label = { Text(if (strings.isEnglish) "⚡ Fast Briefing" else "⚡ موجز فوري") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NegmCrimson,
                        selectedLabelColor = NegmWhite
                    ),
                    modifier = Modifier.weight(1f).testTag("ai_mode_instant_chip")
                )
                FilterChip(
                    selected = analysisMode == AiAnalysisMode.DEEP,
                    onClick = { onSelectAnalysisMode(AiAnalysisMode.DEEP) },
                    label = { Text(if (strings.isEnglish) "✨ Deep Intelligence" else "✨ تحليل عميق فائق") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NegmGold,
                        selectedLabelColor = Color(0xFF0A0C10)
                    ),
                    modifier = Modifier.weight(1f).testTag("ai_mode_deep_chip")
                )
            }

            if (attachedArticle != null) {
                Surface(
                    color = NegmCrimson.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NegmCrimson.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (strings.isEnglish) "Analyzing Story:" else "الخبر قيد التحليل:",
                                style = MaterialTheme.typography.labelSmall,
                                color = NegmCrimson,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = attachedArticle.title,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onDetachArticle) {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                quickPrompts.forEachIndexed { idx, suggestion ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.9.dp, NegmGoldAccent.copy(alpha = 0.38f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = uiState !is NegmAiUiState.Loading) {
                                promptInput = suggestion
                                onAskPrompt(suggestion)
                            }
                            .testTag("ai_quick_prompt_$idx")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = NegmGoldAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = suggestion,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = promptInput,
                onValueChange = { promptInput = it },
                label = {
                    Text(
                        if (strings.isEnglish) "Ask NEGM NEWS Desk anything..." else "اسأل مساعد نجم نيوز عن أي خبر أو موضوع..."
                    )
                },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_assistant_input")
            )

            Button(
                onClick = { onAskPrompt(promptInput) },
                enabled = promptInput.trim().isNotEmpty() && uiState !is NegmAiUiState.Loading,
                colors = ButtonDefaults.buttonColors(containerColor = NegmCrimson),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_assistant_send_btn")
            ) {
                if (uiState is NegmAiUiState.Loading) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = NegmWhite, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (strings.isEnglish) "Analyzing..." else "جاري التحليل...",
                        color = NegmWhite,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = NegmWhite, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (strings.isEnglish) "Analyze & Answer" else "تحليل وإجابة فورية",
                        color = NegmWhite,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            when (uiState) {
                is NegmAiUiState.Streaming, is NegmAiUiState.Success -> {
                    val responseText = when (uiState) {
                        is NegmAiUiState.Streaming -> uiState.text
                        is NegmAiUiState.Success -> uiState.text
                        else -> ""
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, NegmGoldAccent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_assistant_response_box")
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
                                    text = if (strings.isEnglish) "NEGM Editorial Analysis" else "التحليل الذكي من نجم نيوز",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NegmGold,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(
                                    onClick = { onCopyResponse(responseText) },
                                    modifier = Modifier.testTag("ai_assistant_copy_btn")
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = strings.copyLink, modifier = Modifier.size(17.dp))
                                }
                            }
                            Text(
                                text = responseText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                is NegmAiUiState.Error -> {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = uiState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                else -> Unit
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

