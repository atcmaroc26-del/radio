package com.egypt.radio.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------------
// Brand — "Sonic" skin
//
// Near-black olive ground, chartreuse accent, olive-grey cards. Sampled from
// the reference design: the accent is the only high-chroma colour on screen,
// which is what makes it read as a light source rather than decoration.
// ---------------------------------------------------------------------------
val Lime300 = Color(0xFFE2FF6B)
val Lime400 = Color(0xFFCEF333)   // primary accent
val Lime500 = Color(0xFFB6DB1F)
val LimeDim = Color(0xFF9BB80F)

/** Card / panel surfaces - olive, never neutral grey. */
val OliveCard = Color(0xFF1E220B)
val OliveCardHigh = Color(0xFF262B12)
val OliveLine = Color(0xFF343A1C)

val Moss950 = Color(0xFF121603)   // page background
val Moss900 = Color(0xFF171B05)
val Moss850 = Color(0xFF1C2103)

/** Primary accent (legacy name kept: warm amber was the previous brand). */
val Amber400 = Lime400
val Amber500 = Color(0xFFFFA726)

/** Secondary accent: deep olive gold. */
val Terracotta400 = Color(0xFFE2725B)
val Terracotta600 = Color(0xFFB4523C)

/** Tertiary: teal (kept from the old palette so existing brand assets match). */
val Emerald500 = Color(0xFF00BFA5)
val Emerald700 = Color(0xFF00897B)

// ---------------------------------------------------------------------------
// Dark surfaces (layered, not flat #121212)
// ---------------------------------------------------------------------------
val Ink950 = Color(0xFF0B0A0C)
val Ink900 = Color(0xFF121114)
val Ink850 = Color(0xFF171619)
val Ink800 = Color(0xFF1D1C21)
val Ink700 = Color(0xFF2A2830)
val Ink600 = Color(0xFF3A3742)

// ---------------------------------------------------------------------------
// Light surfaces (warm paper)
// ---------------------------------------------------------------------------
val Paper50 = Color(0xFFFBF8F4)
val Paper100 = Color(0xFFF4EFE8)
val Paper200 = Color(0xFFE8E0D5)
val InkOnPaper = Color(0xFF1A1815)

// Legacy aliases (referenced by Theme.kt)
val DarkBackground = Moss950
val DarkSurface = Ink850
val LightBackground = Paper50
val LightSurface = Paper100
val Emerald200 = Color(0xFF64FFDA)
