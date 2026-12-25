package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// NEGM NEWS — Authoritative Broadsheet Palette (#FFFFFF • #111111 • #B3121F)
val NegmObsidian = Color(0xFF111111)          // Clean Dark Background
val NegmCarbonSurface = Color(0xFF181818)     // Dark Card Surface
val NegmElevatedCharcoal = Color(0xFF222222)  // Elevated Dark Surface
val NegmSurfaceHighest = Color(0xFF2B2B2B)    // Highest Dark Surface
val NegmBorderDark = Color(0xFF2E2E2E)        // Clean Dark Hairline Rule

// Brand & Editorial Accents (Single Signature Broadsheet Red)
val NegmCrimson = Color(0xFFB3121F)           // Official NEGM NEWS Broadsheet Red
val NegmCrimsonDeep = Color(0xFF8C0D17)       // Deep Press Red
val NegmCrimsonSoft = Color(0x1FB3121F)
val NegmSapphire = Color(0xFF111111)          // Neutral Ink (no blue clutter on Home)
val NegmCyanAccent = Color(0xFF00E5FF)        // Legacy token for non-Home tool screens
val NegmGoldAccent = Color(0xFFB8860B)        // Legacy token for non-Home tool screens
val NegmGold = Color(0xFFFDE68A)
val NegmFacebookBlue = Color(0xFF1877F2)
val NegmLiveEmerald = Color(0xFF10B981)

// Dark Text
val NegmWhite = Color(0xFFFFFFFF)
val NegmAshGray = Color(0xFFB8B8B8)
val NegmMutedSlate = Color(0xFF888888)

// NEGM NEWS — Pure White Newspaper Default Light Palette
val NegmLightBackground = Color(0xFFFFFFFF)   // Pure Crisp White
val NegmLightSurface = Color(0xFFFFFFFF)      // Flat Pure White Card
val NegmLightSurfaceVariant = Color(0xFFF4F4F4) // Subtle Paper Tint
val NegmLightBorder = Color(0xFFE5E5E5)       // Thin Hairline Divider
val NegmLightTextPrimary = Color(0xFF111111)  // High-Contrast Ink Black
val NegmLightTextSecondary = Color(0xFF555555)

// Legacy Neon Tokens (kept for compatibility with studio/reels tools)
val NegmNeonCrimson = Color(0xFFB3121F)
val NegmNeonCyan = Color(0xFF00E5FF)
val NegmNeonGold = Color(0xFFFFD600)
val NegmNeonEmerald = Color(0xFF00E676)
val NegmNeonFacebook = Color(0xFF298DFF)
val NegmNeonViolet = Color(0xFFB388FF)

/** Signature editorial desk accent (strict single broadsheet red). */
fun editorialCategoryAccent(categoryId: String): Color = when (categoryId.lowercase()) {
    "breaking", "accidents" -> NegmCrimsonDeep
    else -> NegmCrimson
}
