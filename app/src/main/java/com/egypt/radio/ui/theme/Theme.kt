package com.egypt.radio.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.egypt.radio.data.local.ThemeState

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
        targetValue = dynamicColor ?: baseColorScheme.primary,
        animationSpec = tween(1000),
        label = "dynamic_primary"
    )

    val colorScheme = baseColorScheme.copy(
        primary = animatedPrimary
    )
    
    val animatedBackground by animateColorAsState(
        targetValue = colorScheme.background,
        animationSpec = tween(durationMillis = 500),
        label = "theme_bg"
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalDynamicPrimary provides animatedPrimary) {
        MaterialTheme(
            colorScheme = colorScheme.copy(background = animatedBackground),
            typography = Typography,
            content = content
        )
    }
}
