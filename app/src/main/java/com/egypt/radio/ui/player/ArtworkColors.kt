package com.egypt.radio.ui.player

import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Extracts a palette colour from station artwork **off the main thread** and
 * caches it, so switching stations never blocks the UI (the old code called
 * `imageLoader.execute()` inside composition).
 */
private val paletteCache = LruCache<String, Color>(32)

@Composable
fun rememberArtworkColor(logoUrl: String?): Color {
    val context = LocalContext.current
    return produceState<Color>(
        initialValue = Color.Transparent,
        key1 = logoUrl
    ) {
        if (logoUrl.isNullOrBlank()) {
            value = Color.Transparent
            return@produceState
        }
        paletteCache.get(logoUrl)?.let {
            value = it
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(logoUrl)
                    .allowHardware(false)
                    .size(128)
                    .build()
                val result = context.imageLoader.execute(request)
                if (result is SuccessResult) {
                    val bitmap = result.drawable.toBitmap()
                    val palette = Palette.from(bitmap).generate()
                    val argb = palette.getVibrantColor(
                        palette.getMutedColor(
                            palette.getDominantColor(Color.Gray.toArgb())
                        )
                    )
                    Color(argb).also { paletteCache.put(logoUrl, it) }
                } else {
                    Color.Transparent
                }
            }.getOrDefault(Color.Transparent)
        }
    }.value
}
