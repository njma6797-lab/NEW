package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// NEGM NEWS — 360° Ultra-Neon Broadcast Obsidian Palette
val NegmObsidian = Color(0xFF05070D)          // Deep Space Obsidian Background
val NegmCarbonSurface = Color(0xFF0B101E)     // Midnight Broadcast Glass Surface
val NegmElevatedCharcoal = Color(0xFF11182C)  // Neon Editorial Desk Card
val NegmSurfaceHighest = Color(0xFF1A243E)    // Elevated Glass Layer
val NegmBorderDark = Color(0xFF233252)        // Crisp Electric Hairline Rule

// Brand & Editorial Accents (Authoritative Broadcast Crimson, Navy & Brass)
val NegmCrimson = Color(0xFFFF1744)           // Electric Broadcast Crimson
val NegmCrimsonDeep = Color(0xFFAD0B2C)       // Deep Studio Laser Red
val NegmCrimsonSoft = Color(0x33FF1744)
val NegmSapphire = Color(0xFF1E3A8A)          // Network Navy Blue
val NegmCyanAccent = Color(0xFF00E5FF)        // Electric Cyber Cyan
val NegmGoldAccent = Color(0xFFFFC400)        // Broadcast Hyper Gold
val NegmGold = Color(0xFFFFE57F)
val NegmFacebookBlue = Color(0xFF1877F2)
val NegmLiveEmerald = Color(0xFF00E676)

// Dark Text
val NegmWhite = Color(0xFFF8FAFC)
val NegmAshGray = Color(0xFFAEBCD3)
val NegmMutedSlate = Color(0xFF6B7F9E)

// NEGM NEWS — Warm Broadsheet Newsprint Light Palette
val NegmLightBackground = Color(0xFFF4F6FA)   // Crisp Ice Editorial Sheet
val NegmLightSurface = Color(0xFFFFFFFF)      // Clean Editorial Card
val NegmLightSurfaceVariant = Color(0xFFE8EDF5) // Cool Archival Tint
val NegmLightBorder = Color(0xFFCFD8E6)       // Crisp Editorial Rule
val NegmLightTextPrimary = Color(0xFF0D1320)  // Deep Editorial Ink
val NegmLightTextSecondary = Color(0xFF475569)

// Neon Broadcast Lighting Accents (crisp newsroom edge glows)
val NegmNeonCrimson = Color(0xFFFF1744)
val NegmNeonCyan = Color(0xFF00E5FF)
val NegmNeonGold = Color(0xFFFFD600)
val NegmNeonEmerald = Color(0xFF00E676)
val NegmNeonFacebook = Color(0xFF298DFF)
val NegmNeonViolet = Color(0xFFB388FF)

/** Signature editorial desk color per news section (Youm7 / BBC / Reuters style). */
fun editorialCategoryAccent(categoryId: String): Color = when (categoryId.lowercase()) {
    "breaking" -> NegmCrimson
    "politics" -> Color(0xFF2563EB)
    "world" -> Color(0xFF0EA5E9)
    "economy" -> NegmLiveEmerald
    "local" -> NegmGoldAccent
    "tech" -> NegmNeonViolet
    "sports" -> Color(0xFF10B981)
    "art" -> Color(0xFFF43F5E)
    "accidents" -> NegmCrimsonDeep
    "variety" -> Color(0xFFF59E0B)
    else -> NegmCrimson
}
