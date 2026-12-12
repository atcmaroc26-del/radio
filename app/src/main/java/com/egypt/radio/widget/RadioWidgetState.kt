package com.egypt.radio.widget

import android.content.Context
import android.content.SharedPreferences

/**
 * Small synchronous cache for the widget.
 *
 * App widgets are drawn by the launcher process, so the RemoteViews must be
 * built from data that is available immediately. `PlayerManager` exposes
 * StateFlows, which are not synchronously readable from a broadcast receiver,
 * so every meaningful change is mirrored here (SharedPreferences is cheap and
 * committed synchronously) and the widget renders from this snapshot.
 */
object RadioWidgetState {
    private const val PREFS = "radio_widget_state"

    private const val KEY_NAME = "station_name"
    private const val KEY_NAME_AR = "station_name_ar"
    private const val KEY_LOGO = "station_logo"
    private const val KEY_PLAYING = "is_playing"
    private const val KEY_BUFFERING = "is_buffering"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    data class Snapshot(
        val name: String,
        val nameArabic: String,
        val logoUrl: String,
        val isPlaying: Boolean,
        val isBuffering: Boolean
    )

    fun save(
        context: Context,
        name: String,
        nameArabic: String,
        logoUrl: String,
        isPlaying: Boolean,
        isBuffering: Boolean
    ) {
        prefs(context).edit()
            .putString(KEY_NAME, name)
            .putString(KEY_NAME_AR, nameArabic)
            .putString(KEY_LOGO, logoUrl)
            .putBoolean(KEY_PLAYING, isPlaying)
            .putBoolean(KEY_BUFFERING, isBuffering)
            .apply()
    }

    fun read(context: Context): Snapshot {
        val p = prefs(context)
        return Snapshot(
            name = p.getString(KEY_NAME, "") ?: "",
            nameArabic = p.getString(KEY_NAME_AR, "") ?: "",
            logoUrl = p.getString(KEY_LOGO, "") ?: "",
            isPlaying = p.getBoolean(KEY_PLAYING, false),
            isBuffering = p.getBoolean(KEY_BUFFERING, false)
        )
    }
}
