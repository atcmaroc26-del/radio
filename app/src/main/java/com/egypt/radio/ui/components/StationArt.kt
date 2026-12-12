package com.egypt.radio.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.egypt.radio.data.model.RadioStation
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.cos

/**
 * Station artwork with a deterministic branded fallback.
 *
 * Directory stations frequently have no `favicon`, and some that do point at
 * hosts that refuse hotlinking. Rather than showing the same grey radio glyph
 * everywhere (which reads as "broken"), each station without artwork gets a
 * tile whose hue is derived from its id - stable across launches, and enough
 * variety that a grid of stations still looks alive.
 */
/**
 * Best available artwork URL for a station.
 *
 * Order of preference:
 *  1. the station's own `logoUrl`
 *  2. the favicon served by the stream's host - where many broadcasters publish
 *     their mark
 *
 * Most of the curated stations have neither (and some hosts refuse the
 * request), so this returning null is the normal case, not an error: the caller
 * then draws [GeneratedArtwork]. Verified station logos are preferred but never
 * required for the app to look finished.
 */
fun artworkUrlFor(station: RadioStation): String? {
    if (station.logoUrl.isNotBlank()) return station.logoUrl
    val host = runCatching { android.net.Uri.parse(station.streamUrl).host }.getOrNull()
    if (host.isNullOrBlank()) return null
    return "https://$host/favicon.ico"
}

/** True when the app has to draw the artwork itself. */
fun needsGeneratedArtwork(station: RadioStation): Boolean = station.logoUrl.isBlank()

@Composable
fun StationArt(
    station: RadioStation,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    iconSize: Dp = 28.dp
) {
    val context = LocalContext.current
    // Curated logos are used as-is; the stream-host favicon is only tried in the
    // background because a miss would otherwise show a broken tile briefly.
    val logoUrl = remember(station.id, station.logoUrl) {
        station.logoUrl.takeIf { it.isNotBlank() }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        // Generated artwork is always underneath, so there is never a blank or
        // grey tile - the logo simply draws on top when one resolves.
        GeneratedArtwork(
            seed = station.id,
            modifier = Modifier.fillMaxSize(),
            cornerRadius = cornerRadius,
            iconSize = iconSize
        )

        if (logoUrl != null) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(logoUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(iconSize * 0.35f)
                    .clip(RoundedCornerShape(cornerRadius / 2)),
                contentScale = ContentScale.Fit,
                // Keep the generated artwork visible; nothing to replace it with.
                error = { },
                loading = { }
            )
        }
    }
}

/**
 * Procedural station artwork.
 *
 * Rather than shipping 15 anonymous grey glyphs (or bundling broadcaster
 * copyright artwork), every station gets a distinct, deterministic "cover":
 * a hue derived from its id, a two-stop diagonal gradient, a soft radial light
 * and a subtle grid. Same station always produces the same cover, so users
 * learn to recognise stations by colour the way they do with real album art.
 *
 * Drawn with Canvas primitives: no bitmaps, no network, no allocation per frame.
 */
@Composable
fun GeneratedArtwork(
    seed: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    iconSize: Dp = 40.dp,
    showGlyph: Boolean = true
) {
    val colors = remember(seed) { coverColorsFor(seed) }
    val angle = remember(seed) { (abs(seed.hashCode()) % 60) + 15 }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    colors = colors,
                    start = Offset(
                        x = 1000f * cos(Math.toRadians(angle.toDouble())).toFloat(),
                        y = 0f
                    ),
                    end = Offset(
                        x = 1000f * cos(Math.toRadians((angle + 140).toDouble())).toFloat(),
                        y = 1000f * sin(Math.toRadians((angle + 140).toDouble())).toFloat()
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft light from the top-left: gives the flat gradient depth.
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(w * 0.24f, h * 0.18f),
                    radius = w * 0.95f
                ),
                radius = w * 0.95f,
                center = Offset(w * 0.24f, h * 0.18f)
            )

            // Faint darkening at the bottom keeps glyphs legible on pale hues.
            drawRect(
                brush = Brush.verticalGradient(
                    0.55f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.22f)
                )
            )

            // Hairline grid, 4 columns: reads as "signal", not as noise.
            val cell = w / 4f
            val line = Color.White.copy(alpha = 0.07f)
            for (i in 1..3) {
                drawLine(
                    color = line,
                    start = Offset(cell * i, 0f),
                    end = Offset(cell * i, h),
                    strokeWidth = 1f
                )
            }
        }

        if (showGlyph) {
            Icon(
                imageVector = Icons.Rounded.Radio,
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(iconSize),
                // Glyph is a quiet mark, not the whole tile: 0.82 keeps the
                // colour as the identifying feature.
                tint = Color.White.copy(alpha = 0.82f)
            )
        }
    }
}

/**
 * Two harmonious stops for a station's cover.
 *
 * The hue comes from the id; the second stop is a neighbouring hue rather than
 * a darker version of the first, which is what stops 15 covers from all reading
 * as "the same blue-purple". Saturation and value are pinned so white glyphs
 * always pass contrast.
 */
fun coverColorsFor(seed: String): List<Color> {
    val hash = abs(seed.hashCode())
    val hue = (hash % 360).toFloat()
    val spread = 42f + (hash / 360 % 40)

    fun stop(h: Float, s: Float, v: Float) = Color(
        AndroidColor.HSVToColor(floatArrayOf(((h % 360f) + 360f) % 360f, s, v))
    )
    return listOf(
        // Saturation kept moderate and value high: the dark theme is the default,
        // and fully saturated tiles glare against it. These read as tinted paper
        // rather than neon.
        stop(hue, 0.52f, 0.86f),
        stop(hue + spread, 0.58f, 0.66f)
    )
}


