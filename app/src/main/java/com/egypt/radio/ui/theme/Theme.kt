package com.egypt.radio.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.egypt.radio.data.local.ThemeState
import kotlin.math.roundToInt

private val DarkColorScheme = darkColorScheme(
    primary = Emerald500,
    secondary = DarkSurface,
    tertiary = Emerald200,
    background = DarkBackground,
    surface = DarkSurface,
    onPrimary = Color.Black,
    onSecondary = Color.White,
    onTertiary = Color.Black,
    onBackground = Color.White,
    onSurface = Color.White,
)

private val LightColorScheme = lightColorScheme(
    primary = Emerald700,
    secondary = LightSurface,
    tertiary = Emerald500,
    background = LightBackground,
    surface = LightSurface,
    onPrimary = Color.White,
    onSecondary = Color.Black,
    onTertiary = Color.White,
    onBackground = Color.Black,
    onSurface = Color.Black,
)

val LocalDynamicPrimary = staticCompositionLocalOf { Emerald500 }

/**
 * Ensures a colour used as a *background* always has readable foreground text.
 * Station artwork can be almost white or almost black, so a raw palette colour
 * used as `primary` used to produce invisible labels. We keep the hue but clamp
 * its luminance into a range that keeps WCAG AA contrast with white/black text.
 */
private fun Color.ensureContrast(isDarkTheme: Boolean): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.RGBToHSV(red.toArgb255(), green.toArgb255(), blue.toArgb255(), hsv)
    // Keep the hue from the artwork, but clamp brightness so that either white
    // or black text on this colour keeps a readable contrast ratio.
    hsv[2] = if (isDarkTheme) hsv[2].coerceIn(0.55f, 0.80f) else hsv[2].coerceIn(0.25f, 0.45f)
    hsv[1] = hsv[1].coerceIn(0.15f, 0.85f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

private fun Float.toArgb255(): Int = (coerceIn(0f, 1f) * 255f).roundToInt()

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

    val baseColorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val animatedPrimary by animateColorAsState(
        targetValue = (dynamicColor ?: baseColorScheme.primary).ensureContrast(darkTheme),
        animationSpec = tween(1000),
        label = "dynamic_primary"
    )

    val colorScheme = baseColorScheme.copy(
        primary = animatedPrimary,
        onPrimary = if (animatedPrimary.luminance() > 0.5f) Color.Black else Color.White,
        onSecondary = if (darkTheme) Color.White else Color.Black,
        onSurface = if (darkTheme) Color.White else Color.Black,
        onBackground = if (darkTheme) Color.White else Color.Black
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalDynamicPrimary provides animatedPrimary) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

private fun Color.luminance(): Float {
    fun channel(c: Float): Float =
        if (c <= 0.03928f) c / 12.92f else Math.pow(((c + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
    return 0.2126f * channel(red) + 0.7152f * channel(green) + 0.0722f * channel(blue)
}
