package com.egypt.radio.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.egypt.radio.R
import com.egypt.radio.data.model.RadioStation
import kotlin.math.abs
import kotlin.math.sin

/**
 * Floating "now playing" bar.
 *
 * Design notes: rounded glass dock that hovers over the content, a tinted
 * halo behind the artwork, and a live 3-bar equaliser that stops when paused.
 * Swiping right skips to the next station (mirrored in RTL).
 */
@Composable
fun MiniPlayer(
    station: RadioStation,
    isPlaying: Boolean,
    isBuffering: Boolean,
    onTogglePlay: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onNext: (() -> Unit)? = null
) {
    val view = LocalView.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val displayName = if (isRtl && station.arabicName.isNotEmpty()) station.arabicName else station.name
    val accent = MaterialTheme.colorScheme.primary
    val context = LocalContext.current

    val scale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.985f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "mini_scale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .scale(scale)
            .shadow(22.dp, RoundedCornerShape(26.dp), spotColor = accent.copy(alpha = 0.5f))
    ) {
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            tint = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            // Accent wash across the top edge.
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(accent.copy(alpha = 0.16f), Color.Transparent)
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .pointerInput(onNext, isRtl) {
                        if (onNext == null) return@pointerInput
                        var dragged = 0f
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                // Swipe "forward" (right in LTR, left in RTL) → next.
                                val forward = if (isRtl) dragged < -70f else dragged > 70f
                                if (forward) {
                                    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                    onNext()
                                }
                                dragged = 0f
                            },
                            onHorizontalDrag = { _, amount -> dragged += amount }
                        )
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        onClick()
                    }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(contentAlignment = Alignment.Center) {
                    SoftGlow(
                        color = accent,
                        modifier = Modifier.size(60.dp),
                        intensity = if (isPlaying) 0.5f else 0.25f
                    )
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(station.logoUrl.ifBlank { null })
                            .crossfade(true)
                            .build(),
                        contentDescription = null,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(Color.White.copy(alpha = 0.9f)),
                        contentScale = ContentScale.Fit,
                        error = {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                )
                            }
                        }
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 14.dp)
                ) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isPlaying && !isBuffering) {
                            MiniEqualizerBars(
                                color = accent,
                                modifier = Modifier.width(14.dp),
                                playing = true
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        // The label must describe the *actual* transport state:
                        // showing "Playing live" next to a play button is a lie.
                        Text(
                            text = when {
                                isBuffering -> stringResource(R.string.buffering)
                                isPlaying -> stringResource(R.string.playing_live)
                                else -> stringResource(R.string.paused)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isBuffering) accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                            maxLines = 1
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(accent, accent.copy(red = accent.red * 0.75f, green = accent.green * 0.75f, blue = accent.blue * 0.75f))
                            )
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            onTogglePlay()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = Color.White
                        )
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(
                                if (isPlaying) R.string.cd_pause else R.string.cd_play
                            ),
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }
    }
}

/** Small equaliser used inside the mini player (kept for API compatibility). */
@Composable
fun EqualizerBars() {
    MiniEqualizerBars(
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.width(14.dp),
        playing = true
    )
}

/** Legacy 3-bar canvas retained so older call sites still compile. */
@Composable
internal fun LegacyEqualizerBars(color: Color, height: androidx.compose.ui.unit.Dp = 12.dp) {
    val bars = intArrayOf(0, 0, 0)
    Canvas(modifier = Modifier.height(height).width(14.dp)) {
        val gap = size.width * 0.18f
        val w = (size.width - gap * (bars.size - 1)) / bars.size
        repeat(bars.size) { i ->
            val h = size.height * (0.3f + abs(sin(i.toDouble())).toFloat() * 0.5f)
            drawRoundRect(
                color = color,
                topLeft = Offset(i * (w + gap), size.height - h),
                size = Size(w, h),
                cornerRadius = CornerRadius(w / 2f)
            )
        }
    }
}
