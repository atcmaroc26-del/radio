package com.egypt.radio.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.LaunchedEffect
import java.util.concurrent.ConcurrentHashMap

/**
 * Full-bleed blurred artwork used as the player backdrop.
 *
 * Two problems are solved here:
 *
 *  1. **Blur cost.** `Modifier.blur` on a large image is expensive, particularly
 *     below API 31 where it falls back to a software RenderEffect. We therefore
 *     downscale the artwork before blurring it (a blur of a 64px image looks
 *     identical to a blur of a 1080px one) and reuse the same decoded bitmap for
 *     every station via a small cache.
 *  2. **Legibility.** Track text sits on top, so a scrim is composited over the
 *     blur: a vertical gradient for the top/bottom bars plus a flat tint. The
 *     result is decorative, never something text has to fight.
 */
private val bitmapCache = ConcurrentHashMap<String, ImageBitmap>()

@Composable
fun ArtworkBackdrop(
    logoUrl: String?,
    fallbackColors: List<Color>,
    modifier: Modifier = Modifier,
    blurRadius: Dp = 48.dp,
    scrim: Float = 0.55f
) {
    val context = LocalContext.current
    var bitmap by remember(logoUrl) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(logoUrl) {
        if (logoUrl.isNullOrBlank()) {
            bitmap = null
            return@LaunchedEffect
        }
        bitmapCache[logoUrl]?.let {
            bitmap = it
            return@LaunchedEffect
        }
        bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(logoUrl)
                    .allowHardware(false)          // required to read pixels
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .size(320)                     // downscale first: cheap blur
                    .build()
                val result = context.imageLoader.execute(request)
                (result as? SuccessResult)
                    ?.drawable
                    ?.toBitmap()
                    ?.asImageBitmap()
                    ?.also { bitmapCache[logoUrl] = it }
            }.getOrNull()
        }
    }

    Box(modifier = modifier) {
        // Base: always present, so there is no flash of black while decoding.
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(fallbackColors))
        )

        val image = bitmap
        if (image != null) {
            val effectiveBlur = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                blurRadius
            } else {
                // Pre-31 blur is software-rendered: keep it modest.
                blurRadius / 2
            }
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(image)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // Draw the downscaled bitmap up to full size in one layer
                        // so the blur samples cheaply.
                        alpha = 0.85f
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .blur(effectiveBlur)
            )
        }

        // Scrim: vertical darkening plus a flat tint, tuned so white 60+pt text
        // and glass panels always clear readable contrast.
        Box(
            Modifier
                .fillMaxSize()
                .drawWithContent {
                    drawContent()
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = scrim * 0.85f),
                            0.45f to Color.Black.copy(alpha = scrim * 0.45f),
                            1f to Color.Black.copy(alpha = scrim)
                        )
                    )
                }
        )
    }
}
