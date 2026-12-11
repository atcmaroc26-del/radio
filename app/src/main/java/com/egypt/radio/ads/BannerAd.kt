package com.egypt.radio.ads

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView

/**
 * Anchored adaptive banner. Uses Google's test unit in debug builds, and the
 * unit id supplied via BuildConfig in release — no hardcoded live IDs.
 */
@Composable
fun BannerAd(modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { context ->
            AdView(context).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = AdsManager.bannerUnitId
                loadAd(AdsManager.buildRequest())
            }
        },
        update = { /* no-op: the view reloads on its own lifecycle */ }
    )
}
