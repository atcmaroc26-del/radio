package com.egypt.radio.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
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
 * Animated "live" waveform.
 *
 * Each bar is driven by a travelling sine with a per-bar offset and random
 * phase, so the motion looks organic rather than a row of identical bouncing
 * boxes. One [Canvas] draw call for the whole thing — far cheaper than N
 * composables, and it degrades to a static, faded line when paused.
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
        List(barCount) { index ->
            // Deterministic pseudo-random phase so it is stable across recompositions.
            (((index * 7919) % 997) / 997f)
        }
    }

    val transition = rememberInfiniteTransition(label = "wave")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_t"
    )

    val fade by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "wave_fade"
    )

    Box(modifier = modifier.fillMaxWidth().height(height)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(height)) {
            val totalBars = barCount
            val stride = (barWidth + gap).toPx()
            val startX = (size.width - (stride * (totalBars - 1) + barWidth.toPx())) / 2f
            val midY = size.height / 2f
            val maxBar = size.height

            phases.forEachIndexed { i, random ->
                val progress = i / totalBars.toFloat()

                // Envelope: taller in the middle, taper to the edges.
                val envelope = (1f - abs(progress - 0.5f) * 1.55f).coerceIn(0.18f, 1f)

                val amplitude = if (isPlaying) {
                    // Two overlapping sines + the per-bar phase = organic motion.
                    val a = sin(t * 1.7f + i * 0.55f + random * 6.28f)
                    val b = sin(t * 0.9f - i * 0.31f + random * 3.14f) * 0.55f
                    ((abs(a + b) * 0.5f) + 0.16f).coerceIn(0.08f, 1f)
                } else {
                    0.12f + random * 0.05f
                }

                val barHeight = (maxBar * envelope * amplitude).coerceAtLeast(barWidth.toPx())
                val x = startX + i * stride
                val top = midY - barHeight / 2f

                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            color.copy(alpha = if (isPlaying) fade else 0.35f),
                            color.copy(alpha = if (isPlaying) fade * 0.55f else 0.18f)
                        ),
                        startY = top,
                        endY = top + barHeight
                    ),
                    topLeft = Offset(x, top),
                    size = Size(barWidth.toPx(), barHeight),
                    cornerRadius = CornerRadius(barWidth.toPx() / 2f)
                )
            }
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
        val gap = size.width * 0.18f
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
