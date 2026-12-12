package com.egypt.radio.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.egypt.radio.data.local.ThemeState
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// Dark: the "Sonic" skin - near-black olive ground, flat olive cards and one
// chartreuse accent. Colours sampled from the supplied reference.
// ---------------------------------------------------------------------------
private val DarkColors = darkColorScheme(
    primary = Lime400,
    onPrimary = Color(0xFF14180A),
    primaryContainer = Color(0xFF2C3506),
    onPrimaryContainer = Lime300,

    secondary = Color(0xFFB9C48D),
    onSecondary = Color(0xFF1A1E09),
    secondaryContainer = Color(0xFF2A3012),
    onSecondaryContainer = Color(0xFFE4EBC8),

    tertiary = Emerald500,
    onTertiary = Color(0xFF00201B),
    tertiaryContainer = Color(0xFF00382F),
    onTertiaryContainer = Emerald200,

    background = Moss950,
    onBackground = Color(0xFFF4F7E8),
    surface = OliveCard,
    onSurface = Color(0xFFEDF2DC),
    surfaceVariant = OliveCardHigh,
    onSurfaceVariant = Color(0xFFA9B18F),
    surfaceContainerLowest = Moss900,
    surfaceContainerLow = Moss850,
    surfaceContainer = OliveCard,
    surfaceContainerHigh = OliveCardHigh,
    surfaceContainerHighest = OliveLine,

    outline = Color(0xFF5A6340),
    outlineVariant = OliveLine,
    error = Color(0xFFFF8A80),
    onError = Color(0xFF3B0600)
)

// ---------------------------------------------------------------------------
// Light: warm paper, terracotta accent. (Legacy - the app ships dark.)
// ---------------------------------------------------------------------------
private val LightColors = lightColorScheme(
    primary = Terracotta600,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDCD3),
    onPrimaryContainer = Color(0xFF3B0A00),

    secondary = Emerald700,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC6EFE6),
    onSecondaryContainer = Color(0xFF00201B),

    tertiary = Color(0xFF8A6300),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFECBE),
    onTertiaryContainer = Color(0xFF2A1B00),

    background = Paper50,
    onBackground = InkOnPaper,
    surface = Color(0xFFFFFCF8),
    onSurface = InkOnPaper,
    surfaceVariant = Paper200,
    onSurfaceVariant = Color(0xFF5C554C),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Paper50,
    surfaceContainer = Paper100,
    surfaceContainerHigh = Color(0xFFEDE6DC),
    surfaceContainerHighest = Color(0xFFE4DCD0),

    outline = Color(0xFFB5AC9F),
    outlineVariant = Color(0xFFDCD3C6),
    error = Color(0xFFB3261E),
    onError = Color.White
)

val LocalDynamicPrimary = staticCompositionLocalOf { Amber400 }

/**
 * Keeps artwork-derived colours legible as a *background*: hue is preserved,
 * brightness is clamped per theme and saturation capped, so white or black
 * text always clears roughly WCAG AA.
 */
private fun Color.ensureContrast(isDarkTheme: Boolean): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.RGBToHSV(red.toArgb255(), green.toArgb255(), blue.toArgb255(), hsv)
    hsv[2] = if (isDarkTheme) hsv[2].coerceIn(0.62f, 0.85f) else hsv[2].coerceIn(0.22f, 0.42f)
    hsv[1] = hsv[1].coerceIn(0.18f, 0.80f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

private fun Float.toArgb255(): Int = (coerceIn(0f, 1f) * 255f).roundToInt()

/** Comfortable deep-tone for gradients derived from the accent. */
fun Color.deepTone(factor: Float = 0.45f): Color = Color(
    red = red * factor,
    green = green * factor,
    blue = blue * factor,
    alpha = alpha
)

@Composable
fun RadioTheme(
    themeState: ThemeState = ThemeState.DARK,
    dynamicColor: Color? = null,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeState) {
        ThemeState.DARK -> true
        ThemeState.LIGHT -> false
        ThemeState.SYSTEM -> isSystemInDarkTheme()
    }

    val base = if (darkTheme) DarkColors else LightColors

    val animatedPrimary by animateColorAsState(
        // The theme's own accent is used verbatim; only artwork-derived colours
        // get their brightness clamped for legibility.
        targetValue = dynamicColor?.ensureContrast(darkTheme) ?: base.primary,
        animationSpec = tween(900),
        label = "dynamic_primary"
    )

    val scheme = base.copy(
        primary = animatedPrimary,
        // Keep the skin's own ink on the accent; only clamp derived colours.
        onPrimary = if (dynamicColor == null) {
            base.onPrimary
        } else if (animatedPrimary.luminance() > 0.55f) {
            Color(0xFF14180A)
        } else {
            Color.White
        },
        onSurface = base.onSurface,
        onBackground = base.onBackground
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalDynamicPrimary provides animatedPrimary) {
        MaterialTheme(
            colorScheme = scheme,
            typography = AppTypography,
            content = content
        )
    }
}

private fun Color.luminance(): Float {
    fun channel(c: Float): Float =
        if (c <= 0.03928f) c / 12.92f
        else Math.pow(((c + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
    return 0.2126f * channel(red) + 0.7152f * channel(green) + 0.0722f * channel(blue)
}
