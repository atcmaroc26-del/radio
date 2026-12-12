package com.egypt.radio.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sin

/**
 * Animated level meter, used where a live signal needs to be visible.
 *
 * In the switchboard skin this is a row of uniform vertical ticks whose heights
 * are modulated - deliberately mechanical, matching the tuning ruler. One
 * Canvas for the whole strip.
 */
@Composable
fun Waveform(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    barCount: Int = 41,
    height: Dp = 64.dp,
    barWidth: Dp = 3.dp,
    gap: Dp = 4.dp
) {
    val phases = remember(barCount) {
        List(barCount) { index -> ((index * 7919) % 997) / 997f }
    }

    val transition = rememberInfiniteTransition(label = "wave")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_t"
    )

    Canvas(modifier = modifier.fillMaxWidth().height(height)) {
        val stride = (barWidth + gap).toPx()
        val totalWidth = stride * (barCount - 1) + barWidth.toPx()
        val startX = (size.width - totalWidth) / 2f
        val midY = size.height / 2f

        phases.forEachIndexed { i, random ->
            val progress = i / barCount.toFloat()
            val envelope = (1f - abs(progress - 0.5f) * 1.5f).coerceIn(0.2f, 1f)
            val amplitude = if (isPlaying) {
                val a = sin(t * 1.7f + i * 0.55f + random * 6.28f)
                val b = sin(t * 0.9f - i * 0.31f + random * 3.14f) * 0.55f
                ((abs(a + b) * 0.5f) + 0.16f).coerceIn(0.08f, 1f)
            } else {
                0.14f + random * 0.06f
            }
            val barHeight = (size.height * envelope * amplitude).coerceAtLeast(barWidth.toPx())
            drawRoundRect(
                color = color,
                topLeft = Offset(startX + i * stride, midY - barHeight / 2f),
                size = Size(barWidth.toPx(), barHeight),
                cornerRadius = CornerRadius(barWidth.toPx() / 2f)
            )
        }
    }
}

/** Compact 3-bar equaliser used in the mini player. */
@Composable
fun MiniEqualizerBars(color: Color, modifier: Modifier = Modifier, playing: Boolean = true) {
    val transition = rememberInfiniteTransition(label = "mini_eq")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "mini_eq_t"
    )

    Canvas(modifier = modifier.height(12.dp).fillMaxWidth()) {
        val bars = 3
        val gap = size.width * 0.2f
        val w = (size.width - gap * (bars - 1)) / bars
        repeat(bars) { i ->
            val phase = (t + i * 0.33f) % 1f
            val h = if (playing) {
                size.height * (0.25f + abs(sin(phase * Math.PI)).toFloat() * 0.75f)
            } else {
                size.height * 0.3f
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(i * (w + gap), size.height - h),
                size = Size(w, h),
                cornerRadius = CornerRadius(w / 2f)
            )
        }
    }
}
