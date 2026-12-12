package com.egypt.radio.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * FM tuning ruler: a row of minute ticks with labelled majors, plus a red
 * needle marking the current station's frequency.
 *
 * This is the visual anchor of the player. Stations in the catalogue rarely
 * carry a real FM frequency, so a stable pseudo-frequency is derived from the
 * station id - the same station always lands on the same point of the dial,
 * which makes the ruler feel like a memory rather than a random animation.
 *
 * Dragging it snaps to the nearest station on the dial and fires [onTune].
 */
@Composable
fun TuneRuler(
    stationFrequency: Float,
    stations: List<Float>,
    accent: Color,
    tickColor: Color,
    labelColor: Color,
    needleColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 76.dp,
    onTune: ((Float) -> Unit)? = null
) {
    val measurer = rememberTextMeasurer()

    // Frequency shown under the needle. Animates so switching station sweeps.
    val position = remember { Animatable(stationFrequency) }
    LaunchedEffect(stationFrequency) {
        position.animateTo(
            stationFrequency,
            spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessLow)
        )
    }

    var dragOffset by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .pointerInput(stations, onTune) {
                val canTune = onTune != null && stations.isNotEmpty()
                if (!canTune) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { dragOffset = 0f },
                    onDragEnd = {
                        // Moving the ruler left = tuning up the dial.
                        val steps = (-dragOffset / (12.dp.toPx())).roundToInt()
                        if (steps != 0) {
                            val sorted = stations.sorted()
                            val current = sorted.minByOrNull { abs(it - position.value) } ?: sorted.first()
                            val idx = (sorted.indexOf(current) + steps)
                                .coerceIn(0, sorted.lastIndex)
                            onTune?.invoke(sorted[idx])
                        }
                        dragOffset = 0f
                    },
                    onHorizontalDrag = { _, amount -> dragOffset += amount }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(height)) {
            val minorStep = 9.dp.toPx()
            val majorEvery = 5
            val midY = size.height * 0.46f
            val minorH = 9.dp.toPx()
            val majorH = 17.dp.toPx()
            val needleX = size.width / 2f

            // Ticks scroll with the dial; the needle stays parked in the middle.
            val shift = (-position.value * 12.dp.toPx()) - dragOffset
            val count = (size.width / minorStep).roundToInt() + 8
            val centreIndex = (position.value * 12).roundToInt()

            for (i in 0 until count) {
                val idx = centreIndex - count / 2 + i
                val x = needleX + (idx - centreIndex) * minorStep + shift
                if (x < -minorStep || x > size.width + minorStep) continue
                val isMajor = idx % majorEvery == 0
                val h = if (isMajor) majorH else minorH
                drawLine(
                    color = tickColor,
                    start = Offset(x, midY - h / 2f),
                    end = Offset(x, midY + h / 2f),
                    strokeWidth = if (isMajor) 1.4.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
                if (isMajor) {
                    drawMajorLabel(
                        measurer = measurer,
                        text = formatFrequency(idx / 12f),
                        centreX = x,
                        topY = midY + majorH / 2f + 6.dp.toPx(),
                        color = labelColor
                    )
                }
            }

            // Needle: a red hairline plus a small knob, drawn last so it sits on top.
            drawLine(
                color = needleColor,
                start = Offset(needleX, midY - majorH * 0.75f),
                end = Offset(needleX, midY + majorH * 0.55f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = needleColor,
                radius = 2.6.dp.toPx(),
                center = Offset(needleX, midY - majorH * 0.75f)
            )
            drawRoundRect(
                color = accent.copy(alpha = 0.10f),
                topLeft = Offset(needleX - 14.dp.toPx(), midY - majorH * 0.9f),
                size = Size(28.dp.toPx(), majorH * 1.6f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx())
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMajorLabel(
    measurer: TextMeasurer,
    text: String,
    centreX: Float,
    topY: Float,
    color: Color
) {
    val style = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        color = color
    )
    val laid = measurer.measure(text, style)
    drawText(
        textLayoutResult = laid,
        topLeft = Offset(centreX - laid.size.width / 2f, topY)
    )
}

/** 88.0 → "88", 88.4 → "88.5" — labels stay short on the ruler. */
private fun formatFrequency(f: Float): String {
    val rounded = (f * 2).roundToInt() / 2f
    return if (rounded % 1f == 0f) rounded.toInt().toString() else rounded.toString()
}

/**
 * Stable pseudo-frequency for a station: 87.5 - 108.0 in 0.1 steps.
 * Derived from the id so it never changes between launches.
 */
fun pseudoFrequencyFor(id: String): Float {
    val hash = id.fold(7) { acc, c -> acc * 31 + c.code }
    val steps = abs(hash) % 205          // 87.5 .. 108.0 in 0.1 steps
    return 87.5f + steps / 10f
}

/** Dotted "signal" divider used between blocks. */
@Composable
fun SignalDots(
    color: Color,
    modifier: Modifier = Modifier,
    active: Boolean = true
) {
    Canvas(modifier = modifier.fillMaxWidth().height(10.dp)) {
        val gap = 6.dp.toPx()
        val r = 1.4.dp.toPx()
        var x = 0f
        var i = 0
        while (x < size.width) {
            // A soft bump in the middle reads as a live signal without animation.
            val t = x / max(size.width, 1f)
            val bump = (1f - abs(t - 0.5f) * 2f)
            val rr = r * (if (active) 0.6f + bump else 0.5f)
            drawCircle(
                color = color.copy(alpha = if (active) 0.25f + bump * 0.55f else 0.25f),
                radius = rr,
                center = Offset(x + r, size.height / 2f)
            )
            x += gap
            i++
        }
    }
}
