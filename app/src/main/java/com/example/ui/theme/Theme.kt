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
val LocalNeonEffectsEnabled = staticCompositionLocalOf { true }
val LocalNeonAccentColor = staticCompositionLocalOf { NegmNeonCrimson }
val LocalNeonGlowLevel = staticCompositionLocalOf { 2 }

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

val NegmShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp)
)

@Composable
fun NEGMNEWSTheme(
    darkTheme: Boolean = true,
    amoledBlack: Boolean = false,
    fontScale: FontScaleOption = FontScaleOption.MEDIUM,
    fontOption: ArabicFontOption = ArabicFontOption.CAIRO,
    lineSpacing: LineSpacingOption = LineSpacingOption.COMFORT,
    imageQuality: ImageQualityMode = ImageQualityMode.HIGH,
    showSummariesInFeed: Boolean = true,
    compactFeedMode: Boolean = false,
    showReadingTime: Boolean = true,
    neonEffectsEnabled: Boolean = true,
    neonAccentTheme: String = "crimson",
    neonGlowLevel: Int = 2,
    appLanguage: AppLanguage = AppLanguage.AR,
    content: @Composable () -> Unit
) {
    val activeAccent = resolveNeonAccentColor(neonAccentTheme)
    val baseScheme = when {
        darkTheme && amoledBlack -> NegmAmoledDarkColorScheme
        darkTheme -> NegmDarkColorScheme
        else -> NegmLightColorScheme
    }
    val colorScheme = if (neonAccentTheme.equals("crimson", ignoreCase = true)) {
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
        LocalNeonGlowLevel provides (if (neonEffectsEnabled) neonGlowLevel.coerceIn(0, 2) else 0)
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = negmTypography(
                scale = fontScale.factor,
                fontOption = fontOption,
                lineSpacing = lineSpacing
            ),
            shapes = NegmShapes,
            content = content
        )
    }
}
