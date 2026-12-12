package com.egypt.radio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Frosted-glass surface: a translucent fill plus a 1px inner highlight border.
 * Real backdrop blur needs API 31+ and an extra render pass, so this fakes the
 * look with layered translucency — cheap, works on every device we support,
 * and reads as "glass" over the artwork-derived gradients.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    tint: Color = MaterialTheme.colorScheme.surface,
    highlight: Color = Color.White,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminanceSign() < 0.5f
    // Near-opaque rather than translucent: this surface floats over scrolling
    // content, and at 40-60% alpha the row underneath showed straight through
    // the mini player. Only a hint of transparency is kept for the "glass" read.
    // Cards are flat olive panels in the Sonic skin: no gradient, no glass.
    // A single solid fill reads crisper against the blurred artwork.
    val fillTop = tint.copy(alpha = if (isDark) 1f else 0.97f)
    val fillBottom = fillTop
    val borderColor = if (isDark) {
        highlight.copy(alpha = 0.16f)
    } else {
        Color.White.copy(alpha = 0.85f)
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(fillTop, fillBottom)))
            .border(1.dp, borderColor, shape)
    ) {
        content()
    }
}

/** Perceived brightness of a colour, 0..1 (Rec. 709 weights). */
fun Color.luminanceSign(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue

/**
 * Soft coloured glow used behind artwork/controls. Built from three stacked
 * circles at decreasing alpha instead of a blur filter, so it costs nothing on
 * low-end GPUs.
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
                .background(color.copy(alpha = intensity * 0.28f), RoundedCornerShape(percent = 50))
        )
        Box(
            Modifier
                .matchParentSize()
                .padding(18.dp)
                .background(color.copy(alpha = intensity * 0.45f), RoundedCornerShape(percent = 50))
        )
    }
}
