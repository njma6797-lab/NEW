package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// NEGM NEWS — Flagship Obsidian Glass & Broadsheet Crimson Palette (Black • White • Single Crimson)
val NegmObsidian = Color(0xFF06070A)          // Deep Newsroom Obsidian Background
val NegmCarbonSurface = Color(0xFF0E1117)     // Elevated Smoked Glass Surface
val NegmElevatedCharcoal = Color(0xFF151922)  // Authoritative Editorial Desk Card
val NegmSurfaceHighest = Color(0xFF1E2430)    // Layered Glass Surface
val NegmBorderDark = Color(0xFF283040)        // Precision Hairline Rule

// Brand & Editorial Accents (Single Signature Broadcast Crimson + Crisp Neutrals)
val NegmCrimson = Color(0xFFE11D48)           // Signature Newsroom Crimson
val NegmCrimsonDeep = Color(0xFF9F1239)       // Deep Broadcast Burgundy
val NegmCrimsonSoft = Color(0x2EE11D48)
val NegmSapphire = Color(0xFF1E293B)          // Deep Neutral Slate (keeps crimson dominant)
val NegmCyanAccent = Color(0xFF00E5FF)        // Optional Neon Accent Token
val NegmGoldAccent = Color(0xFFD4A017)        // Subtle Editorial Brass
val NegmGold = Color(0xFFFDE68A)
val NegmFacebookBlue = Color(0xFF1877F2)
val NegmLiveEmerald = Color(0xFF10B981)

// Dark Text
val NegmWhite = Color(0xFFFAFAFC)
val NegmAshGray = Color(0xFFB4BDCB)
val NegmMutedSlate = Color(0xFF7B8596)

// NEGM NEWS — Crisp Broadsheet Newsprint Light Palette
val NegmLightBackground = Color(0xFFF5F6F8)   // Clean Broadsheet Off-White
val NegmLightSurface = Color(0xFFFFFFFF)      // Pure Crisp Editorial Card
val NegmLightSurfaceVariant = Color(0xFFECEEF2) // Refined Paper Tint
val NegmLightBorder = Color(0xFFD6DAE2)       // Clean Hairline Divider
val NegmLightTextPrimary = Color(0xFF0B0E14)  // High-Contrast Ink Black
val NegmLightTextSecondary = Color(0xFF475060)

// Neon Broadcast Lighting Accents (crisp newsroom edge glows)
val NegmNeonCrimson = Color(0xFFFF1744)
val NegmNeonCyan = Color(0xFF00E5FF)
val NegmNeonGold = Color(0xFFFFD600)
val NegmNeonEmerald = Color(0xFF00E676)
val NegmNeonFacebook = Color(0xFF298DFF)
val NegmNeonViolet = Color(0xFFB388FF)

/** Signature editorial desk accent (strict broadsheet crimson palette). */
fun editorialCategoryAccent(categoryId: String): Color = when (categoryId.lowercase()) {
    "breaking", "accidents" -> NegmCrimsonDeep
    else -> NegmCrimson
}
