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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val NegmDarkColorScheme = darkColorScheme(
    primary = NegmCrimson,
    onPrimary = NegmWhite,
    primaryContainer = NegmCrimsonDeep,
    onPrimaryContainer = NegmWhite,
    secondary = NegmGoldAccent,
    onSecondary = NegmObsidian,
    secondaryContainer = NegmElevatedCharcoal,
    onSecondaryContainer = NegmWhite,
    tertiary = NegmLiveEmerald,
    onTertiary = NegmWhite,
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
    error = Color(0xFFFF5252),
    onError = NegmWhite
)

private val NegmLightColorScheme = lightColorScheme(
    primary = NegmCrimson,
    onPrimary = NegmWhite,
    primaryContainer = Color(0xFFFFDAD9),
    onPrimaryContainer = Color(0xFF410004),
    secondary = Color(0xFFB45309),
    onSecondary = NegmWhite,
    secondaryContainer = NegmLightSurfaceVariant,
    onSecondaryContainer = NegmLightTextPrimary,
    tertiary = Color(0xFF047857),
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
    surfaceContainerHigh = Color(0xFFE2E6EF),
    outline = NegmLightBorder,
    outlineVariant = NegmLightBorder,
    error = Color(0xFFBA1A1A),
    onError = NegmWhite
)

val NegmShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun NEGMNEWSTheme(
    darkTheme: Boolean = true,
    fontScale: FontScaleOption = FontScaleOption.MEDIUM,
    fontOption: ArabicFontOption = ArabicFontOption.CAIRO,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) NegmDarkColorScheme else NegmLightColorScheme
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

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = negmTypography(fontScale.factor, fontOption),
            shapes = NegmShapes,
            content = content
        )
    }
}
