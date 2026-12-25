package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.local.AppLanguage
import com.example.data.local.ImageQualityMode

val LocalImageQualityMode = staticCompositionLocalOf { ImageQualityMode.HIGH }
val LocalShowSummariesInFeed = staticCompositionLocalOf { true }
val LocalCompactFeedMode = staticCompositionLocalOf { false }
val LocalShowReadingTime = staticCompositionLocalOf { true }
val LocalNeonEffectsEnabled = staticCompositionLocalOf { false }
val LocalNeonAccentColor = staticCompositionLocalOf { NegmCrimson }
val LocalNeonGlowLevel = staticCompositionLocalOf { 0 }
val LocalReduceMotion = staticCompositionLocalOf { false }
val LocalTextAlignOption = staticCompositionLocalOf { TextAlignOption.START }
val LocalNumeralStyle = staticCompositionLocalOf { NumeralStyleOption.WESTERN }
val LocalWarmPaperMode = staticCompositionLocalOf { false }
val LocalHighContrastMode = staticCompositionLocalOf { false }

fun resolveNeonAccentColor(themeKey: String): Color = when (themeKey.lowercase()) {
    "cyan" -> NegmNeonCyan
    "gold" -> NegmNeonGold
    "emerald" -> NegmNeonEmerald
    else -> NegmNeonCrimson
}

private val NegmDarkColorScheme = darkColorScheme(
    primary = NegmCrimson,
    onPrimary = NegmWhite,
    primaryContainer = NegmCrimsonDeep,
    onPrimaryContainer = NegmWhite,
    secondary = NegmCyanAccent,
    onSecondary = NegmObsidian,
    secondaryContainer = NegmElevatedCharcoal,
    onSecondaryContainer = NegmWhite,
    tertiary = NegmGoldAccent,
    onTertiary = NegmObsidian,
    background = NegmObsidian,
    onBackground = NegmWhite,
    surface = NegmCarbonSurface,
    onSurface = NegmWhite,
    surfaceVariant = NegmElevatedCharcoal,
    onSurfaceVariant = NegmAshGray,
    surfaceContainerLowest = NegmObsidian,
    surfaceContainerLow = NegmCarbonSurface,
    surfaceContainer = NegmElevatedCharcoal,
    surfaceContainerHigh = NegmSurfaceHighest,
    outline = NegmBorderDark,
    outlineVariant = NegmBorderDark,
    error = Color(0xFFFF5A5F),
    onError = NegmWhite
)

private val NegmAmoledDarkColorScheme = darkColorScheme(
    primary = NegmCrimson,
    onPrimary = NegmWhite,
    primaryContainer = NegmCrimsonDeep,
    onPrimaryContainer = NegmWhite,
    secondary = NegmCyanAccent,
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF101726),
    onSecondaryContainer = NegmWhite,
    tertiary = NegmGoldAccent,
    onTertiary = Color.Black,
    background = Color.Black,
    onBackground = NegmWhite,
    surface = Color(0xFF090D16),
    onSurface = NegmWhite,
    surfaceVariant = Color(0xFF11192A),
    onSurfaceVariant = NegmAshGray,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF090D16),
    surfaceContainer = Color(0xFF11192A),
    surfaceContainerHigh = Color(0xFF1A253D),
    outline = Color(0xFF1E2B45),
    outlineVariant = Color(0xFF1E2B45),
    error = Color(0xFFFF5A5F),
    onError = NegmWhite
)

private val NegmLightColorScheme = lightColorScheme(
    primary = NegmCrimson,
    onPrimary = NegmWhite,
    primaryContainer = Color(0xFFFBE2E5),
    onPrimaryContainer = Color(0xFF560512),
    secondary = NegmSapphire,
    onSecondary = NegmWhite,
    secondaryContainer = NegmLightSurfaceVariant,
    onSecondaryContainer = NegmLightTextPrimary,
    tertiary = NegmGoldAccent,
    onTertiary = NegmWhite,
    background = NegmLightBackground,
    onBackground = NegmLightTextPrimary,
    surface = NegmLightSurface,
    onSurface = NegmLightTextPrimary,
    surfaceVariant = NegmLightSurfaceVariant,
    onSurfaceVariant = NegmLightTextSecondary,
    surfaceContainerLowest = NegmLightSurface,
    surfaceContainerLow = NegmLightBackground,
    surfaceContainer = NegmLightSurfaceVariant,
    surfaceContainerHigh = Color(0xFFE1DDD2),
    outline = NegmLightBorder,
    outlineVariant = NegmLightBorder,
    error = Color(0xFFB91C1C),
    onError = NegmWhite
)

private val NegmWarmPaperColorScheme = lightColorScheme(
    primary = Color(0xFF9E1B1F),
    onPrimary = NegmWhite,
    primaryContainer = Color(0xFFF3DDD6),
    onPrimaryContainer = Color(0xFF4B090C),
    secondary = Color(0xFF2C261F),
    onSecondary = Color(0xFFFBF6EC),
    background = Color(0xFFFBF6EC),
    onBackground = Color(0xFF1F1B16),
    surface = Color(0xFFF7F0E2),
    onSurface = Color(0xFF1F1B16),
    surfaceVariant = Color(0xFFEDE4D2),
    onSurfaceVariant = Color(0xFF5A5144),
    outline = Color(0xFFD9CEB8),
    outlineVariant = Color(0xFFD9CEB8),
    error = Color(0xFF9E1B1F),
    onError = NegmWhite
)

private val NegmHighContrastLightScheme = lightColorScheme(
    primary = Color(0xFF990000),
    onPrimary = Color.White,
    background = Color.White,
    onBackground = Color.Black,
    surface = Color.White,
    onSurface = Color.Black,
    surfaceVariant = Color(0xFFF0F0F0),
    onSurfaceVariant = Color(0xFF1A1A1A),
    outline = Color.Black,
    outlineVariant = Color.Black,
    error = Color(0xFF990000),
    onError = Color.White
)

private val NegmHighContrastDarkScheme = darkColorScheme(
    primary = Color(0xFFFF4D5A),
    onPrimary = Color.Black,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color.Black,
    onSurface = Color.White,
    surfaceVariant = Color(0xFF161616),
    onSurfaceVariant = Color.White,
    outline = Color.White,
    outlineVariant = Color.White,
    error = Color(0xFFFF4D5A),
    onError = Color.Black
)

val NegmShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp)
)

@Composable
fun NEGMNEWSTheme(
    darkTheme: Boolean = false,
    amoledBlack: Boolean = false,
    warmPaperMode: Boolean = false,
    highContrastMode: Boolean = false,
    reduceMotion: Boolean = false,
    fontScale: FontScaleOption = FontScaleOption.MEDIUM,
    headlineFontScale: FontScaleOption = fontScale,
    fontOption: ArabicFontOption = ArabicFontOption.IBM_PLEX_ARABIC,
    headlineFontOption: ArabicFontOption = ArabicFontOption.ALEXANDRIA,
    englishBodyFont: ArabicFontOption = ArabicFontOption.INTER,
    englishHeadlineFont: ArabicFontOption = ArabicFontOption.PLAYFAIR_DISPLAY,
    lineSpacing: LineSpacingOption = LineSpacingOption.COMFORT,
    fontWeightOption: FontWeightOption = FontWeightOption.NORMAL,
    textAlignOption: TextAlignOption = TextAlignOption.START,
    numeralStyle: NumeralStyleOption = NumeralStyleOption.WESTERN,
    imageQuality: ImageQualityMode = ImageQualityMode.HIGH,
    showSummariesInFeed: Boolean = true,
    compactFeedMode: Boolean = false,
    showReadingTime: Boolean = true,
    neonEffectsEnabled: Boolean = false,
    neonAccentTheme: String = "crimson",
    neonGlowLevel: Int = 0,
    appLanguage: AppLanguage = AppLanguage.AR,
    content: @Composable () -> Unit
) {
    val activeAccent = resolveNeonAccentColor(neonAccentTheme)
    val baseScheme = when {
        highContrastMode && darkTheme -> NegmHighContrastDarkScheme
        highContrastMode -> NegmHighContrastLightScheme
        darkTheme && amoledBlack -> NegmAmoledDarkColorScheme
        darkTheme -> NegmDarkColorScheme
        warmPaperMode -> NegmWarmPaperColorScheme
        else -> NegmLightColorScheme
    }
    val colorScheme = if (highContrastMode || neonAccentTheme.equals("crimson", ignoreCase = true)) {
        baseScheme
    } else {
        baseScheme.copy(
            primary = activeAccent,
            onPrimary = if (neonAccentTheme == "gold" || neonAccentTheme == "cyan" || neonAccentTheme == "emerald") NegmObsidian else NegmWhite
        )
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    val layoutDir = if (appLanguage == AppLanguage.EN) LayoutDirection.Ltr else LayoutDirection.Rtl
    val strings = negmStringsFor(appLanguage)
    val activeBodyFont = if (appLanguage == AppLanguage.EN && !fontOption.isEnglishFont) englishBodyFont else fontOption
    val activeHeadFont = if (appLanguage == AppLanguage.EN && !headlineFontOption.isEnglishFont) englishHeadlineFont else headlineFontOption

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDir,
        LocalAppLanguage provides appLanguage,
        LocalNegmStrings provides strings,
        LocalImageQualityMode provides imageQuality,
        LocalShowSummariesInFeed provides showSummariesInFeed,
        LocalCompactFeedMode provides compactFeedMode,
        LocalShowReadingTime provides showReadingTime,
        LocalNeonEffectsEnabled provides (neonEffectsEnabled && neonGlowLevel > 0),
        LocalNeonAccentColor provides activeAccent,
        LocalNeonGlowLevel provides (if (neonEffectsEnabled) neonGlowLevel.coerceIn(0, 2) else 0),
        LocalReduceMotion provides reduceMotion,
        LocalTextAlignOption provides textAlignOption,
        LocalNumeralStyle provides numeralStyle,
        LocalWarmPaperMode provides warmPaperMode,
        LocalHighContrastMode provides highContrastMode
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = negmTypography(
                scale = fontScale.factor,
                headlineScale = headlineFontScale.factor,
                fontOption = activeBodyFont,
                headlineFontOption = activeHeadFont,
                lineSpacing = lineSpacing,
                fontWeightOption = fontWeightOption
            ),
            shapes = NegmShapes,
            content = content
        )
    }
}
