package com.egypt.radio.widget

import android.content.Context
import com.egypt.radio.data.model.RadioStation

/**
 * Bridges the in-app player to the home-screen widget.
 *
 * Two things happen on every change: the snapshot is written so the widget can
 * be rendered synchronously, and an update broadcast is sent so the launcher
 * repaints immediately (without waiting for the 30-minute system refresh).
 */
object WidgetSync {

    fun publish(
        context: Context,
        station: RadioStation?,
        isPlaying: Boolean,
        isBuffering: Boolean
    ) {
        RadioWidgetState.save(
            context = context.applicationContext,
            name = station?.name.orEmpty(),
            nameArabic = station?.arabicName.orEmpty(),
            logoUrl = station?.logoUrl.orEmpty(),
            isPlaying = isPlaying,
            isBuffering = isBuffering
        )
        RadioWidgetProvider.notifyChanged(context.applicationContext)
    }
}
