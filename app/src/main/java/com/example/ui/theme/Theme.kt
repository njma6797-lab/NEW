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
    primaryContainer = Color(0xFFFFE0DA),
    onPrimaryContainer = Color(0xFF4A0A00),
    secondary = NegmSapphire,
    onSecondary = NegmWhite,
    secondaryContainer = NegmLightSurfaceVariant,
    onSecondaryContainer = NegmLightTextPrimary,
    tertiary = Color(0xFF0284C7),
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
    surfaceContainerHigh = Color(0xFFDFE6F2),
    outline = NegmLightBorder,
    outlineVariant = NegmLightBorder,
    error = Color(0xFFDC2626),
    onError = NegmWhite
)

val NegmShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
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
    appLanguage: AppLanguage = AppLanguage.AR,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        darkTheme && amoledBlack -> NegmAmoledDarkColorScheme
        darkTheme -> NegmDarkColorScheme
        else -> NegmLightColorScheme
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
        LocalShowSummariesInFeed provides showSummariesInFeed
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
