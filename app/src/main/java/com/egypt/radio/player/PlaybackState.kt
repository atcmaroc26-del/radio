package com.egypt.radio.player

/**
 * Player-visible state machine.
 *
 * `Error` deliberately carries the station so the UI can offer "Retry", while
 * AUTO_RETRYING covers the short reconnects that happen on mobile networks
 * (stations drop stream connections regularly; that is not a user-facing error).
 */
sealed interface PlaybackState {
    data object Idle : PlaybackState
    data object Buffering : PlaybackState
    data object Playing : PlaybackState
    data object Paused : PlaybackState
    data class AutoRetrying(val attempt: Int, val maxAttempts: Int) : PlaybackState
    data class Error(val message: String, val canRetry: Boolean = true) : PlaybackState
}
