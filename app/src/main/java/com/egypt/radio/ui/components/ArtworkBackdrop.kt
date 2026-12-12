package com.egypt.radio.ui.components

import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import java.util.concurrent.ConcurrentHashMap

/**
 * Hero artwork that bleeds into the page.
 *
 * The reference design's defining move is that the photo is not in a box: it
 * sits at the top, gets blurred, and dissolves into the background colour
 * through a long gradient. Everything else (blobs, nav, type) is arranged
 * around that.
 *
 * Performance notes:
 *  * the image is decoded at 320px, so the blur samples a small bitmap
 *  * decoded bitmaps are cached per URL, so returning to a station is free
 *  * `Modifier.blur` needs API 31 for a hardware render effect; below that it
 *    falls back to software, so the radius is halved
 */
private val bitmapCache = ConcurrentHashMap<String, ImageBitmap>()

@Composable
fun ArtworkBackdrop(
    logoUrl: String?,
    fallbackColors: List<Color>,
    modifier: Modifier = Modifier,
    blurRadius: Dp = 48.dp,
    scrim: Float = 0.55f,
    /** Where the artwork stops dissolving into the page, 0..1 of the height. */
    fadeEnd: Float = 0.62f,
    showBubbles: Boolean = true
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
                    .allowHardware(false)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .size(320)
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

    val pageColor = fallbackColors.lastOrNull() ?: Color.Black

    Box(modifier = modifier) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            fallbackColors.firstOrNull() ?: pageColor,
                            pageColor
                        )
                    )
                )
        )

        val image = bitmap
        if (image != null) {
            val effectiveBlur = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                blurRadius
            } else {
                blurRadius / 2
            }
            AsyncImage(
                model = ImageRequest.Builder(context).data(image).build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = 0.95f
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .blur(effectiveBlur)
            )
        }

        // Long, soft fade into the page. This is what makes the artwork feel
        // part of the screen instead of pasted onto it.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = scrim * 0.55f),
                        fadeEnd * 0.55f to Color.Transparent,
                        fadeEnd to pageColor.copy(alpha = 0.85f),
                        1f to pageColor
                    )
                )
        )

        if (showBubbles) {
            FloatingBubbles(modifier = Modifier.fillMaxSize())
        }
    }
}

/**
 * Frosted bubbles drifting over the artwork, as in the reference.
 *
 * Drawn on one Canvas rather than as N composables: each bubble is two circles
 * plus a rim highlight, so this stays cheap even while the blur is on screen.
 */
@Composable
fun FloatingBubbles(
    modifier: Modifier = Modifier,
    count: Int = 9,
    tint: Color = Color.White
) {
    val transition = rememberInfiniteTransition(label = "bubbles")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "drift"
    )

    Canvas(modifier = modifier) {
        repeat(count) { i ->
            // Deterministic layout: each bubble has its own x/phase/size.
            val seed = (i * 7919) % 997 / 997f
            val depth = 0.45f + seed * 0.55f            // bigger = closer
            val radius = size.minDimension * (0.045f + seed * 0.075f) * depth
            val baseX = size.width * (0.08f + ((i * 37) % 100) / 100f * 0.84f)

            // Vertical loop with a per-bubble phase offset.
            val phase = (drift + i * 0.137f) % 1f
            val centreY = size.height * (0.72f - phase * 0.62f)

            // Slight horizontal sway, so they do not look mechanical.
            val x = baseX + radius * 0.55f * kotlin.math.sin((drift * 6.28f) + i)

            drawBubble(center = Offset(x, centreY), radius = radius, tint = tint.copy(alpha = 0.10f + depth * 0.05f))
        }
    }
}

private fun DrawScope.drawBubble(center: Offset, radius: Float, tint: Color) {
    // Glassy fill.
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                tint.copy(alpha = tint.alpha * 1.4f),
                tint.copy(alpha = tint.alpha * 0.4f)
            ),
            center = Offset(center.x - radius * 0.3f, center.y - radius * 0.35f),
            radius = radius * 1.4f
        ),
        radius = radius,
        center = center
    )
    // Rim.
    drawCircle(
        color = Color.White.copy(alpha = 0.10f),
        radius = radius,
        center = center,
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = radius * 0.06f)
    )
    // Specular dot.
    drawCircle(
        color = Color.White.copy(alpha = 0.22f),
        radius = radius * 0.16f,
        center = Offset(center.x - radius * 0.34f, center.y - radius * 0.38f)
    )
}
