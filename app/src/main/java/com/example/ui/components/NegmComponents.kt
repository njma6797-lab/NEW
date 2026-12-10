package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
import com.example.data.model.VERIFIED_JOURNALIST_NAME
import com.example.data.model.localizedName
import com.example.data.remote.GoogleAuthManager
import com.example.ui.navigation.NegmRoutes
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalImageQualityMode
import com.example.ui.theme.LocalNegmStrings
import com.example.ui.theme.LocalShowSummariesInFeed
import com.example.ui.theme.NegmCrimson
import com.example.ui.theme.NegmCrimsonDeep
import com.example.ui.theme.NegmGoldAccent
import com.example.ui.theme.NegmLiveEmerald
import com.example.ui.theme.NegmWhite
import com.example.util.DateFormatters
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun NegmStarEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 26.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val outerR = this.size.minDimension * 0.48f
        val innerR = outerR * 0.42f
        val path = Path()
        for (i in 0 until 16) {
            val angle = Math.toRadians((i * 22.5) - 90.0)
            val r = if (i % 2 == 0) outerR else innerR
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path = path, color = NegmCrimson)
        drawPath(path = path, color = NegmWhite, style = Stroke(width = 1.6f))
    }
}

@Composable
fun NegmBrandLogo(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 32.dp else 36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0E1319))
                .border(1.dp, NegmCrimson.copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            NegmStarEmblem(size = if (compact) 20.dp else 22.dp)
        }
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "NEGM",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "NEWS",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = NegmCrimson
                )
            }
            if (!compact) {
                Text(
                    text = LocalNegmStrings.current.brandSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun NegmTopAppBar(
    pageTitle: String? = null,
    showBack: Boolean = false,
    session: AuthUserSession? = null,
    onMenuClick: (() -> Unit)? = null,
    onBackClick: () -> Unit = {},
    onLogoClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onAccountClick: () -> Unit = {},
    unreadNotificationsCount: Int = 0
) {
    val strings = LocalNegmStrings.current
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (showBack) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("top_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = if (strings.isEnglish) "Back" else "رجوع",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    } else if (onMenuClick != null) {
                        IconButton(
                            onClick = onMenuClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("top_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = if (strings.isEnglish) "Menu" else "القائمة",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    NegmBrandLogo(
                        compact = pageTitle != null,
                        modifier = Modifier
                            .clickable(onClick = onLogoClick)
                            .padding(vertical = 4.dp)
                            .testTag("brand_logo_header")
                    )
                    if (!pageTitle.isNullOrBlank()) {
                        Spacer(Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(20.dp)
                                .background(MaterialTheme.colorScheme.outline)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = pageTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onSearchClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("top_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = strings.searchTitle,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Box {
                        IconButton(
                            onClick = onNotificationsClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("top_notifications_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = strings.notificationsTitle,
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (unreadNotificationsCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 10.dp, end = 10.dp)
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(NegmCrimson)
                            )
                        }
                    }

                    // Prominent optional Sign-In / Profile button
                    if (session == null) {
                        Surface(
                            color = NegmCrimson.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, NegmCrimson.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .clickable(onClick = onAccountClick)
                                .testTag("top_account_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    horizontal = if (pageTitle == null) 10.dp else 8.dp,
                                    vertical = 6.dp
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountCircle,
                                    contentDescription = strings.signInWithGoogle,
                                    tint = NegmCrimson,
                                    modifier = Modifier.size(18.dp)
                                )
                                if (pageTitle == null) {
                                    Text(
                                        text = strings.signInBtnShort,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = NegmCrimson
                                    )
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(onClick = onAccountClick)
                                .padding(4.dp)
                                .testTag("top_account_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (session.photoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = session.photoUrl,
                                    contentDescription = "حسابي: ${session.displayName}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, if (session.isAdminVerified) NegmLiveEmerald else NegmCrimson, CircleShape)
                                )
                            } else {
                                Surface(
                                    color = if (session.isAdminVerified) NegmLiveEmerald else NegmCrimson,
                                    shape = CircleShape,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = "الملف الشخصي",
                                            tint = NegmWhite,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            if (session.isAdminVerified) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(NegmLiveEmerald)
                                        .border(1.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
        }
    }
}

@Composable
fun BreakingNewsTicker(
    items: List<BreakingNewsItem>,
    enabled: Boolean,
    onItemClick: (BreakingNewsItem) -> Unit
) {
    AnimatedVisibility(
        visible = enabled && items.isNotEmpty(),
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        val pulseTransition = rememberInfiniteTransition(label = "pulse")
        val dotAlpha by pulseTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(750, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dotAlpha"
        )

        Surface(
            color = NegmCrimson,
            contentColor = NegmWhite,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("breaking_news_ticker")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = NegmCrimsonDeep,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, NegmWhite.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(NegmWhite.copy(alpha = dotAlpha))
                        )
                        Text(
                            text = LocalNegmStrings.current.breakingLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = NegmWhite
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .basicMarquee(
                            iterations = Int.MAX_VALUE,
                            velocity = 44.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { index, item ->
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
                        if (index < items.lastIndex) {
                            Text(
                                text = "  ◆  ",
                                style = MaterialTheme.typography.labelLarge,
                                color = NegmWhite.copy(alpha = 0.7f)
                            )
                        }
                    }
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
    val testTag: String
)

@Composable
fun NegmBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {
    val strings = LocalNegmStrings.current
    val tabs = listOf(
        BottomNavTab(NegmRoutes.HOME, strings.navHome, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
        BottomNavTab(NegmRoutes.LIVE, strings.navLive, Icons.Filled.LiveTv, Icons.Outlined.LiveTv, "nav_live"),
        BottomNavTab(NegmRoutes.CATEGORIES, strings.navCategories, Icons.Filled.Category, Icons.Outlined.Category, "nav_categories"),
        BottomNavTab(NegmRoutes.BOOKMARKS, strings.navBookmarks, Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder, "nav_bookmarks"),
        BottomNavTab(NegmRoutes.SETTINGS, strings.navSettings, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
    )

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        modifier = Modifier.navigationBarsPadding()
    ) {
        tabs.forEach { tab ->
            val selected = currentRoute == tab.route
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(tab.route) },
                icon = {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = NegmWhite,
                    selectedTextColor = NegmCrimson,
                    indicatorColor = NegmCrimson,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag(tab.testTag)
            )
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
            .allowHardware(true)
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
                    NegmStarEmblem(size = 11.dp)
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
fun NewsHeroCard(
    article: NewsArticle,
    isBookmarked: Boolean,
    onClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    onShareClick: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val strings = LocalNegmStrings.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("hero_news_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
            ) {
                NegmNewsImage(
                    imageUrl = article.imageUrl,
                    contentDescription = article.title,
                    modifier = Modifier.fillMaxSize(),
                    showWatermarkChip = true
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.72f to Color(0x180B0D11),
                                1.0f to Color(0x990B0D11)
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (article.breaking) {
                        Surface(color = NegmCrimson, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = strings.breakingLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = NegmWhite,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Surface(
                        color = Color(0xCC14171F),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(0.5.dp, NegmWhite.copy(alpha = 0.2f))
                    ) {
                        Text(
                            text = article.categoryName,
                            style = MaterialTheme.typography.labelMedium,
                            color = NegmWhite,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (LocalShowSummariesInFeed.current && article.summary.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = article.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(10.dp))
                VerifiedJournalistBadge(
                    journalistName = article.verifiedJournalistDisplay(),
                    compact = false,
                    modifier = Modifier.testTag("hero_verified_journalist")
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = article.sourceName,
                            style = MaterialTheme.typography.labelMedium,
                            color = NegmCrimson
                        )
                        Text(
                            text = DateFormatters.formatDateTime(article.effectivePublishedMs(), lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row {
                        IconButton(
                            onClick = onBookmarkClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("hero_bookmark_btn")
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = strings.save,
                                tint = if (isBookmarked) NegmCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onShareClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("hero_share_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = strings.share,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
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
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val strings = LocalNegmStrings.current
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NegmNewsImage(
                imageUrl = article.imageUrl,
                contentDescription = article.title,
                showWatermarkChip = false,
                modifier = Modifier
                    .size(width = 112.dp, height = 96.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (article.breaking) {
                        Text(
                            text = strings.breakingLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = NegmCrimson,
                            fontWeight = FontWeight.Bold
                        )
                        Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = article.categoryName,
                        style = MaterialTheme.typography.labelSmall,
                        color = NegmCrimson,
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
                Spacer(Modifier.height(4.dp))
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (LocalShowSummariesInFeed.current && article.summary.isNotBlank() && article.summary != article.title) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = article.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(4.dp))
                VerifiedJournalistBadge(
                    journalistName = article.verifiedJournalistDisplay(),
                    compact = true
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = article.sourceName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (article.viewsCount > 0L) {
                            Icon(
                                imageVector = Icons.Default.Visibility,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${article.viewsCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row {
                        IconButton(
                            onClick = onBookmarkClick,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "حفظ",
                                tint = if (isBookmarked) NegmCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onShareClick,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "مشاركة",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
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
    Card(
        modifier = Modifier
            .width(240.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Column {
            NegmNewsImage(
                imageUrl = article.imageUrl,
                contentDescription = article.title,
                showWatermarkChip = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
            )
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = article.categoryName,
                    style = MaterialTheme.typography.labelSmall,
                    color = NegmCrimson
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(5.dp))
                VerifiedJournalistBadge(
                    journalistName = article.verifiedJournalistDisplay(),
                    compact = true
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${article.sourceName} • ${DateFormatters.formatRelative(article.effectivePublishedMs(), lang)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
                    .width(4.dp)
                    .height(20.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(NegmCrimson)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!badge.isNullOrBlank()) {
                Surface(
                    color = NegmCrimson.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = NegmCrimson,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
        if (onMoreClick != null) {
            Text(
                text = strings.readMore,
                style = MaterialTheme.typography.labelLarge,
                color = NegmCrimson,
                modifier = Modifier
                    .clickable(onClick = onMoreClick)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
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
    onOpenAccount: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val strings = LocalNegmStrings.current
    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .width(305.dp)
            .testTag("editorial_navigation_drawer")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                        text = if (strings.isEnglish) "LIVE 15m" else "مباشر 15د",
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
                    .padding(bottom = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = session?.displayName ?: strings.signInWithGoogle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = session?.email ?: (if (strings.isEnglish) "Tap for optional sign-in & cloud sync" else "اضغط للدخول الاختياري ومزامنة المحفوظات"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    VerifiedJournalistBadge(journalistName = VERIFIED_JOURNALIST_NAME, compact = true)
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
                colors = drawerItemColors
            )

            if (session?.isAdminVerified == true) {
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


