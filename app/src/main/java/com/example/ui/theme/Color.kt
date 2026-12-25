package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// NEGM NEWS — International News Agency Palette
// Navy #0A1F44 • White #FFFFFF • Light Gray #F2F3F5 • Ink #111111 • Red #C8102E
val NegmNavy = Color(0xFF0A1F44)              // Primary Masthead & Agency Navy
val NegmNavyLight = Color(0xFF163263)         // Subtle Navy Surface / Dark Accent
val NegmObsidian = Color(0xFF0B0F17)          // Deep Clean Dark Background
val NegmCarbonSurface = Color(0xFF131926)     // Dark Card Surface
val NegmElevatedCharcoal = Color(0xFF1C2434)  // Elevated Dark Surface
val NegmSurfaceHighest = Color(0xFF263044)    // Highest Dark Surface
val NegmBorderDark = Color(0xFF2B3548)        // Clean Dark Hairline Rule

// Brand & Editorial Accents (Breaking & Active Section Red ONLY)
val NegmCrimson = Color(0xFFC8102E)           // Official NEGM NEWS Agency Red (#C8102E)
val NegmCrimsonDeep = Color(0xFF9C0B23)       // Deep Press Red
val NegmCrimsonSoft = Color(0x1FC8102E)
val NegmSapphire = NegmNavy                   // Agency Navy Secondary
val NegmCyanAccent = Color(0xFF00E5FF)        // Legacy token for non-Home tool screens
val NegmGoldAccent = Color(0xFFB8860B)        // Legacy token for non-Home tool screens
val NegmGold = Color(0xFFFDE68A)
val NegmFacebookBlue = Color(0xFF1877F2)
val NegmLiveEmerald = Color(0xFF10B981)

// Dark Text
val NegmWhite = Color(0xFFFFFFFF)
val NegmAshGray = Color(0xFFC4CAD4)
val NegmMutedSlate = Color(0xFF8C96A8)

// NEGM NEWS — Pure White Default Light Palette
val NegmLightBackground = Color(0xFFFFFFFF)   // Pure Crisp White
val NegmLightSurface = Color(0xFFFFFFFF)      // Flat Pure White Card
val NegmLightSurfaceVariant = Color(0xFFF2F3F5) // Required Neutral Light Gray (#F2F3F5)
val NegmLightBorder = Color(0xFFE1E4E8)       // Crisp Hairline Divider
val NegmLightTextPrimary = Color(0xFF111111)  // High-Contrast Ink Black (#111111)
val NegmLightTextSecondary = Color(0xFF4B5563)

// Legacy Neon Tokens (kept for compatibility with studio/reels tools)
val NegmNeonCrimson = Color(0xFFC8102E)
val NegmNeonCyan = Color(0xFF00E5FF)
val NegmNeonGold = Color(0xFFFFD600)
val NegmNeonEmerald = Color(0xFF00E676)
val NegmNeonFacebook = Color(0xFF298DFF)
val NegmNeonViolet = Color(0xFFB388FF)

/** Signature editorial desk accent (strict single agency red for breaking & active selection). */
fun editorialCategoryAccent(categoryId: String): Color = when (categoryId.lowercase()) {
    "breaking", "accidents" -> NegmCrimson
    else -> NegmNavy
}
