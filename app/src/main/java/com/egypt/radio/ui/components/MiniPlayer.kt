package com.egypt.radio.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import com.egypt.radio.ui.theme.Radii

/**
 * Floating "now playing" bar: a white card on the desk, with the artwork as a
 * rounded thumbnail, the station name, a live state label, and a blue circular
 * play key. Mirrors the player's key language 1:1 at a smaller size.
 *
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
    onNext: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null
) {
    val view = LocalView.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val displayName = if (isRtl && station.arabicName.isNotEmpty()) station.arabicName else station.name
    val accent = MaterialTheme.colorScheme.primary

    val scale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.995f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "mini_scale"
    )

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .scale(scale),
        shape = RoundedCornerShape(Radii.card.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .pointerInput(onNext, isRtl) {
                    if (onNext == null) return@pointerInput
                    var dragged = 0f
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val forward = if (isRtl) dragged < -70f else dragged > 70f
                            if (forward) {
                                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                onNext.invoke()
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
                .padding(start = 12.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(station.logoUrl.ifBlank { null })
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentScale = ContentScale.Fit,
                error = {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = accent.copy(alpha = 0.7f)
                        )
                    }
                }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LiveStateLabel(
                        isBuffering = isBuffering,
                        isPlaying = isPlaying,
                        accent = accent
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(Radii.key.dp))
                    .background(accent)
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
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(
                            if (isPlaying) R.string.cd_pause else R.string.cd_play
                        ),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveStateLabel(isBuffering: Boolean, isPlaying: Boolean, accent: Color) {
    val label = when {
        isBuffering -> stringResource(R.string.buffering)
        isPlaying -> stringResource(R.string.playing_live)
        else -> stringResource(R.string.paused)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (isPlaying && !isBuffering) {
            MiniEqualizerBars(
                color = accent,
                modifier = Modifier.width(12.dp),
                playing = true
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1
            )
        } else {
            Box(
                Modifier
                    .size(6.dp)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f), CircleShape)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                maxLines = 1
            )
        }
    }
}

/** Kept for older call sites. */
@Composable
fun EqualizerBars() {
    MiniEqualizerBars(
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.width(14.dp),
        playing = true
    )
}
