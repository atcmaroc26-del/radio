package com.egypt.radio.widget

import com.egypt.radio.player.PlayerManager
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Exposes the app-wide player singleton to the widget's receiver. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun playerManager(): PlayerManager
}
