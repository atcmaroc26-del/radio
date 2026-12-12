package com.egypt.radio.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

// ---------------------------------------------------------------------------
// Palette
//
// A physical radio switchboard: paper-white cards floating on a light grey
// desk, electric blue as the only saturated colour, and one red accent for
// the tuning needle. Flat fills, colour used as information, no gradients.
// ---------------------------------------------------------------------------
val Blue600 = Color(0xFF0A3EF4)    // primary: buttons, active panel
val Blue700 = Color(0xFF1127EC)    // deep panel / pressed
val Blue800 = Color(0xFF0B1FC4)
val Blue100 = Color(0xFFE3E8FF)    // tints, chips
val Blue050 = Color(0xFFF0F3FF)

val NeedleRed = Color(0xFFD42045)

val Paper = Color(0xFFFFFFFF)      // cards
val Desk = Color(0xFFF2F2F2)       // page background
val DeskSunken = Color(0xFFE7E7E9) // wells, inactive keys

val Ink = Color(0xFF0B0B0C)        // primary text
val InkMuted = Color(0xFF7B7B7D)   // secondary text, inactive digits
val InkFaint = Color(0xFFB4B4B8)   // ticks, hairlines, placeholders

val SuccessGreen = Color(0xFF0F9D58)
val WarnAmber = Color(0xFFF5A623)

// ---------------------------------------------------------------------------
// Radii - the reference is a stack of rounded rectangles.
// ---------------------------------------------------------------------------
object Radii {
    const val card = 28f
    const val inner = 22f
    const val key = 18f
    const val pill = 100f
}

// ---------------------------------------------------------------------------
// Type
//
// The hero is the frequency readout: monospaced so the digits are tabular and
// the number never jitters while tuning.
// ---------------------------------------------------------------------------
val Mono = FontFamily.Monospace
val Sans = FontFamily.SansSerif

private val compactLineHeight = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both
)

val ReadoutStyle = TextStyle(
    fontFamily = Mono,
    fontWeight = FontWeight.Bold,
    fontSize = 62.sp,
    lineHeight = 66.sp,
    letterSpacing = (-3).sp,
    textAlign = TextAlign.Center,
    lineHeightStyle = compactLineHeight
)

val ScaleLabelStyle = TextStyle(
    fontFamily = Mono,
    fontWeight = FontWeight.Medium,
    fontSize = 11.sp,
    letterSpacing = 0.5.sp
)

val EyebrowStyle = TextStyle(
    fontFamily = Sans,
    fontWeight = FontWeight.SemiBold,
    fontSize = 11.sp,
    letterSpacing = 1.4.sp
)

/** Readout style scaled to a given size, keeping the tight tracking ratio. */
fun readoutStyle(size: TextUnit): TextStyle = ReadoutStyle.copy(
    fontSize = size,
    lineHeight = size * 1.06f,
    letterSpacing = size * -0.048f
)
