package com.egypt.radio.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.egypt.radio.MainActivity
import com.egypt.radio.R
import com.egypt.radio.RadioApp
import dagger.hilt.android.EntryPointAccessors

/**
 * Home-screen widget: a compact "radio" with the station name, a signal strip
 * and working transport keys.
 *
 * Design is the concept the user supplied - white display, blue control panel,
 * rounded corners - but rendered with RemoteViews so it can live on the
 * launcher. RemoteViews only supports static resources, so the widget is a set
 * of small hand-written drawables rather than Compose.
 */
class RadioWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { id ->
            appWidgetManager.updateAppWidget(id, buildViews(context))
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_TOGGLE -> {
                withPlayerManager(context) { it.togglePlayPause() }
                refreshAll(context)
            }
            ACTION_NEXT -> {
                withPlayerManager(context) { it.next() }
                refreshAll(context)
            }
            ACTION_PREVIOUS -> {
                withPlayerManager(context) { it.previous() }
                refreshAll(context)
            }
            ACTION_OPEN -> {
                val launch = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(EXTRA_OPEN_PLAYER, true)
                }
                context.startActivity(launch)
            }
            else -> refreshAll(context)
        }
    }

    /**
     * Hilt is initialised in [RadioApp]; EntryPointAccessors gives the widget
     * process-independent access to the same singleton the UI uses, so a tap on
     * the widget drives the very same player (and its MediaSession).
     */
    private fun withPlayerManager(context: Context, block: (com.egypt.radio.player.PlayerManager) -> Unit) {
        val app = context.applicationContext
        val entryPoint = EntryPointAccessors.fromApplication(
            app,
            WidgetEntryPoint::class.java
        )
        block(entryPoint.playerManager())
    }

    companion object {
        const val ACTION_TOGGLE = "com.egypt.radio.widget.TOGGLE"
        const val ACTION_NEXT = "com.egypt.radio.widget.NEXT"
        const val ACTION_PREVIOUS = "com.egypt.radio.widget.PREVIOUS"
        const val ACTION_OPEN = "com.egypt.radio.widget.OPEN"
        const val EXTRA_OPEN_PLAYER = "open_player"

        /** Called from the player whenever the station or playback state changes. */
        fun notifyChanged(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, RadioWidgetProvider::class.java))
            if (ids.isEmpty()) return
            ids.forEach { manager.updateAppWidget(it, buildViews(context)) }
        }

        private fun refreshAll(context: Context) = notifyChanged(context)

        fun buildViews(context: Context): RemoteViews {
            val state = RadioWidgetState.read(context)
            val views = RemoteViews(context.packageName, R.layout.widget_radio)

            val isArabic = context.resources.configuration.layoutDirection ==
                android.view.View.LAYOUT_DIRECTION_RTL
            val name = if (isArabic && state.nameArabic.isNotBlank()) state.nameArabic else state.name
            views.setTextViewText(
                R.id.widget_station_name,
                name.ifBlank { context.getString(R.string.widget_idle) }
            )
            views.setTextViewText(
                R.id.widget_state_label,
                when {
                    state.isBuffering -> context.getString(R.string.buffering)
                    state.isPlaying -> context.getString(R.string.playing_live)
                    else -> context.getString(R.string.paused)
                }
            )
            views.setImageViewResource(
                R.id.widget_play,
                if (state.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
            )

            views.setOnClickPendingIntent(R.id.widget_play, pending(context, ACTION_TOGGLE, 1))
            views.setOnClickPendingIntent(R.id.widget_prev, pending(context, ACTION_PREVIOUS, 2))
            views.setOnClickPendingIntent(R.id.widget_next, pending(context, ACTION_NEXT, 3))
            views.setOnClickPendingIntent(R.id.widget_display, pending(context, ACTION_OPEN, 4))
            views.setOnClickPendingIntent(R.id.widget_root, pending(context, ACTION_OPEN, 4))
            return views
        }

        private fun pending(context: Context, action: String, code: Int): PendingIntent {
            val intent = Intent(context, RadioWidgetProvider::class.java).apply { this.action = action }
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            return PendingIntent.getBroadcast(context, code, intent, flags)
        }
    }
}
