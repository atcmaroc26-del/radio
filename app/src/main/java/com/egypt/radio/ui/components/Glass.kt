package com.egypt.radio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * The app's card surface: a paper-white rounded rectangle with a soft, wide
 * shadow so it appears to float above the light grey desk.
 *
 * The name is historical (this used to be a frosted-glass effect). Every list
 * row, settings item and dock in the app goes through here, so changing this
 * one composable restyles the whole app consistently.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    tint: Color = MaterialTheme.colorScheme.surface,
    highlight: Color = Color.White,
    border: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminanceSign() < 0.5f
    Box(
        modifier = modifier
            .shadow(
                elevation = if (isDark) 0.dp else 6.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.06f),
                spotColor = Color.Black.copy(alpha = 0.10f)
            )
            .clip(shape)
            .background(tint)
    ) {
        content()
        if (border) {
            // Hairline used sparingly, e.g. on the sunken controls.
            Box(
                Modifier
                    .matchParentSize()
                    .background(Color.Transparent)
            )
        }
    }
}

/** Perceived brightness of a colour, 0..1 (Rec. 709 weights). */
fun Color.luminanceSign(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue

/**
 * Soft coloured halo. Kept because the mini player uses it behind artwork; in
 * the new skin it is a very low-alpha flat disc rather than a glow.
 */
@Composable
fun SoftGlow(
    color: Color,
    modifier: Modifier = Modifier,
    intensity: Float = 0.22f
) {
    Box(modifier = modifier) {
        Box(
            Modifier
                .matchParentSize()
                .background(color.copy(alpha = intensity * 0.16f), RoundedCornerShape(percent = 50))
        )
        Box(
            Modifier
                .matchParentSize()
                .padding(18.dp)
                .background(color.copy(alpha = intensity * 0.22f), RoundedCornerShape(percent = 50))
        )
    }
}
