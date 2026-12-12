package com.egypt.radio.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.egypt.radio.data.model.RadioStation
import kotlin.math.abs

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
 *  1. the station's own `logoUrl` (curated entries, or a directory favicon)
 *  2. the favicon served by the stream's host, which is where most broadcasters
 *     publish their mark - a public, non-scraped resource
 * Missing artwork is handled by [StationArt]'s branded fallback.
 */
fun artworkUrlFor(station: RadioStation): String? {
    if (station.logoUrl.isNotBlank()) return station.logoUrl
    val host = runCatching {
        android.net.Uri.parse(station.streamUrl).host
    }.getOrNull() ?: return null
    if (host.isBlank()) return null
    return "https://$host/favicon.ico"
}

@Composable
fun StationArt(
    station: RadioStation,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    iconSize: Dp = 28.dp
) {
    val context = LocalContext.current
    val fallback = remember(station.id) { brandColorFor(station.id) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    listOf(
                        fallback.copy(alpha = 0.85f),
                        fallback.copy(alpha = 0.45f)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        val url = remember(station.id, station.logoUrl, station.streamUrl) { artworkUrlFor(station) }
        if (url != null) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(url)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
                error = { ArtGlyph(fallback = fallback, iconSize = iconSize) },
                loading = { ArtGlyph(fallback = fallback, iconSize = iconSize) }
            )
        } else {
            ArtGlyph(fallback = fallback, iconSize = iconSize)
        }
    }
}

@Composable
private fun ArtGlyph(fallback: Color, iconSize: Dp) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Icon(
            imageVector = Icons.Rounded.Radio,
            contentDescription = null,
            modifier = Modifier.size(iconSize),
            tint = Color.White.copy(alpha = 0.92f)
        )
    }
}

/**
 * Deterministic, pleasant hue per station id.
 * Kept in a mid-lightness band so white glyphs always read on top.
 */
fun brandColorFor(id: String): Color {
    val hash = id.fold(7) { acc, c -> acc * 31 + c.code }
    val hue = abs(hash) % 360
    return Color(
        AndroidColor.HSVToColor(
            floatArrayOf(hue.toFloat(), 0.62f, 0.78f)
        )
    )
}
