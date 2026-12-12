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
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.egypt.radio.data.local.ThemeState

// ---------------------------------------------------------------------------
// Light is the canonical skin: white cards on a #F2F2F2 desk with blue keys.
// Dark keeps the same shapes and hierarchy, inverting the paper.
// ---------------------------------------------------------------------------
private val LightColors = lightColorScheme(
    primary = Blue600,
    onPrimary = Color.White,
    primaryContainer = Blue100,
    onPrimaryContainer = Blue800,

    secondary = Blue700,
    onSecondary = Color.White,
    secondaryContainer = Blue050,
    onSecondaryContainer = Blue800,

    tertiary = NeedleRed,
    onTertiary = Color.White,

    background = Desk,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = DeskSunken,
    onSurfaceVariant = InkMuted,

    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Paper,
    surfaceContainerHigh = Paper,
    surfaceContainerHighest = DeskSunken,

    outline = Color(0xFFD6D6D9),
    outlineVariant = Color(0xFFE7E7E9),
    error = NeedleRed,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF5B7BFF),
    onPrimary = Color(0xFF00124D),
    primaryContainer = Color(0xFF10225E),
    onPrimaryContainer = Color(0xFFD6DEFF),

    secondary = Color(0xFF8FA4FF),
    onSecondary = Color(0xFF00124D),
    secondaryContainer = Color(0xFF1A2340),
    onSecondaryContainer = Color(0xFFD6DEFF),

    tertiary = NeedleRed,
    onTertiary = Color.White,

    background = Color(0xFF0D0D10),
    onBackground = Color(0xFFF3F3F5),
    surface = Color(0xFF17171B),
    onSurface = Color(0xFFF3F3F5),
    surfaceVariant = Color(0xFF232329),
    onSurfaceVariant = Color(0xFFA9A9B2),

    surfaceContainerLowest = Color(0xFF0A0A0C),
    surfaceContainerLow = Color(0xFF141418),
    surfaceContainer = Color(0xFF17171B),
    surfaceContainerHigh = Color(0xFF1D1D22),
    surfaceContainerHighest = Color(0xFF26262C),

    outline = Color(0xFF3A3A42),
    outlineVariant = Color(0xFF2A2A31),
    error = Color(0xFFFF6B85),
    onError = Color(0xFF3B0010)
)

/**
 * Accent colour owned by the screen rather than the theme - the player sets it
 * from the station's artwork. Defaults to the brand blue.
 */
val LocalDynamicPrimary = staticCompositionLocalOf { Blue600 }

@Composable
fun RadioTheme(
    themeState: ThemeState = ThemeState.LIGHT,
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
        targetValue = dynamicColor ?: base.primary,
        animationSpec = tween(600),
        label = "dynamic_primary"
    )

    val scheme = base.copy(primary = animatedPrimary)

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
