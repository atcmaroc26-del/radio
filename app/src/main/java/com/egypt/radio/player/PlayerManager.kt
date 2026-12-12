package com.egypt.radio.player

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.egypt.radio.data.local.DataStoreManager
import com.egypt.radio.data.model.RadioStation
import com.egypt.radio.data.repository.RadioRepository
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * Owns the MediaController, the playback queue and the sleep timer.
 *
 * Why a queue instead of a single MediaItem: the notification, lockscreen,
 * Bluetooth controls and Android Auto all drive next/previous through the
 * MediaSession. The previous single-item implementation made those buttons do
 * nothing and had to fake next/previous in the UI.
 */
@Singleton
class PlayerManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: RadioRepository,
    private val dataStoreManager: DataStoreManager
) {
    private var controllerFuture: ListenableFuture<MediaController>? = null

    private val controllerNow: MediaController?
        get() = try {
            if (controllerFuture?.isDone == true) controllerFuture?.get() else null
        } catch (e: Exception) {
            null
        }

    private val _currentStation = MutableStateFlow<RadioStation?>(null)
    val currentStation: StateFlow<RadioStation?> = _currentStation.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isBuffering = MutableStateFlow(false)
    val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()

    private val _playbackState = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _sleepTimerRemaining = MutableStateFlow<Int?>(null)
    val sleepTimerRemaining: StateFlow<Int?> = _sleepTimerRemaining.asStateFlow()

    var lastFailedStation: RadioStation? = null
        private set

    private val scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
    private var fadeJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var reconnectJob: Job? = null

    private var currentQueue: List<RadioStation> = emptyList()
    private var reconnectAttempt = 0
    private var listenersAttached = false

    init {
        scope.launch { ensureController() }
    }

    private suspend fun ensureController(): MediaController? {
        controllerNow?.let { return it }
        val future = controllerFuture ?: MediaController.Builder(
            context,
            SessionToken(context, ComponentName(context, PlayerService::class.java))
        ).buildAsync().also { controllerFuture = it }

        return suspendCancellableCoroutine { continuation ->
            future.addListener({
                val controller = runCatching { future.get() }.getOrNull()
                if (controller != null) {
                    attachListeners(controller)
                }
                if (continuation.isActive) continuation.resume(controller)
            }, MoreExecutors.directExecutor())
        }
    }

    private fun attachListeners(controller: MediaController) {
        if (listenersAttached) return
        listenersAttached = true
        controller.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _isPlaying.value = isPlaying
                if (isPlaying) {
                    _playbackState.value = PlaybackState.Playing
                    reconnectAttempt = 0
                } else if (_playbackState.value is PlaybackState.Playing) {
                    _playbackState.value = PlaybackState.Paused
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                _isBuffering.value = playbackState == Player.STATE_BUFFERING
                when (playbackState) {
                    Player.STATE_BUFFERING -> {
                        if (_playbackState.value !is PlaybackState.Error) {
                            _playbackState.value = PlaybackState.Buffering
                        }
                    }
                    Player.STATE_ENDED -> _playbackState.value = PlaybackState.Paused
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                lastFailedStation = _currentStation.value
                if (isRecoverable(error)) {
                    scheduleReconnect()
                } else {
                    reconnectAttempt = 0
                    android.util.Log.w(TAG, "Playback failed: ${error.errorCodeName}", error)
                    _playbackState.value =
                        PlaybackState.Error(error.errorCodeName, canRetry = true)
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val id = mediaItem?.mediaId ?: return
                scope.launch {
                    val station = repository.getStation(id)
                    if (station != null) _currentStation.value = station
                }
            }
        })
    }

    private fun isRecoverable(error: PlaybackException): Boolean = when (error.errorCode) {
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
        PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
        PlaybackException.ERROR_CODE_TIMEOUT,
        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> true
        else -> false
    }

    private fun scheduleReconnect() {
        val station = _currentStation.value ?: return
        if (reconnectAttempt >= MAX_RECONNECT_ATTEMPTS) {
            reconnectAttempt = 0
            _playbackState.value = PlaybackState.Error("Stream unavailable", canRetry = true)
            return
        }
        reconnectAttempt++
        _playbackState.value = PlaybackState.AutoRetrying(reconnectAttempt, MAX_RECONNECT_ATTEMPTS)
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(1_500L * reconnectAttempt) // 1.5s, 3s, 4.5s
            if (_currentStation.value?.id == station.id) {
                playStation(station, currentQueue, registerPlay = false)
            }
        }
    }

    fun playStation(
        station: RadioStation,
        queue: List<RadioStation> = emptyList(),
        registerPlay: Boolean = true
    ) {
        reconnectJob?.cancel()
        _currentStation.value = station
        _playbackState.value = PlaybackState.Buffering
        lastFailedStation = null

        if (registerPlay) {
            scope.launch {
                repository.updateLastPlayed(station.id)
                dataStoreManager.saveLastStationId(station.id)
            }
        }

        scope.launch {
            val controller = ensureController() ?: run {
                _playbackState.value = PlaybackState.Error("Player unavailable", canRetry = true)
                return@launch
            }

            val effectiveQueue = when {
                queue.isNotEmpty() && queue.any { it.id == station.id } -> queue
                else -> {
                    val all = repository.allStations.first()
                    if (all.any { it.id == station.id }) all else listOf(station)
                }
            }
            currentQueue = effectiveQueue

            val items = effectiveQueue.map { it.toMediaItem() }
            val index = effectiveQueue.indexOfFirst { it.id == station.id }.coerceAtLeast(0)

            controller.setMediaItems(items, index, 0L)
            controller.prepare()
            startFadeIn(controller)
        }
    }

    private fun RadioStation.toMediaItem(): MediaItem = MediaItem.Builder()
        .setMediaId(id)
        .setUri(streamUrl)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(name)
                .setArtist(arabicName.ifBlank { category })
                .setArtworkUri(logoUrl.takeIf { it.isNotBlank() }?.let { android.net.Uri.parse(it) })
                .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
                .setIsBrowsable(false)
                .setIsPlayable(true)
                .build()
        )
        .build()

    /**
     * Plays a random station from the current queue, avoiding an immediate
     * repeat of the one that is playing.
     */
    fun shufflePlay() {
        val pool = currentQueue.filter { it.id != _currentStation.value?.id }
        if (pool.isEmpty()) {
            next()
            return
        }
        playStation(pool.random(), currentQueue)
    }

    fun next() {
        val controller = controllerNow ?: return
        when {
            controller.hasNextMediaItem() -> controller.seekToNextMediaItem()
            currentQueue.isNotEmpty() -> playStation(currentQueue.first(), currentQueue)
        }
    }

    fun previous() {
        val controller = controllerNow ?: return
        when {
            controller.hasPreviousMediaItem() -> controller.seekToPreviousMediaItem()
            currentQueue.isNotEmpty() -> playStation(currentQueue.last(), currentQueue)
        }
    }

    fun retry() {
        val station = lastFailedStation ?: _currentStation.value ?: return
        reconnectAttempt = 0
        playStation(station, currentQueue, registerPlay = false)
    }

    private fun startFadeIn(controller: MediaController) {
        fadeJob?.cancel()
        controller.volume = 0f
        controller.play()
        fadeJob = scope.launch {
            var volume = 0f
            while (volume < 1f) {
                volume += 0.05f
                controller.volume = volume.coerceAtMost(1f)
                delay(80)
            }
        }
    }

    fun togglePlayPause() {
        val controller = controllerNow ?: return
        if (controller.isPlaying) {
            fadeOut { controller.pause() }
        } else if (_playbackState.value is PlaybackState.Error) {
            retry()
        } else {
            startFadeIn(controller)
        }
    }

    fun pause() {
        controllerNow?.let { controller -> fadeOut { controller.pause() } }
    }

    private fun fadeOut(onComplete: () -> Unit) {
        fadeJob?.cancel()
        val controller = controllerNow ?: return onComplete()
        fadeJob = scope.launch {
            var volume = controller.volume
            while (volume > 0f) {
                volume -= 0.1f
                controller.volume = volume.coerceAtLeast(0f)
                delay(40)
            }
            onComplete()
        }
    }

    // ------------------------------------------------------------------ sleep timer
    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _sleepTimerRemaining.value = null
            return
        }
        sleepTimerJob = scope.launch {
            var remainingSeconds = minutes * 60
            while (remainingSeconds > 0) {
                _sleepTimerRemaining.value =
                    remainingSeconds / 60 + if (remainingSeconds % 60 > 0) 1 else 0
                delay(1_000)
                remainingSeconds--
            }
            _sleepTimerRemaining.value = null
            // Fade out then pause so the user can pick it up tomorrow.
            pause()
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        _sleepTimerRemaining.value = null
    }

    fun stop() {
        reconnectJob?.cancel()
        fadeJob?.cancel()
        controllerNow?.let { controller ->
            controller.stop()
            controller.clearMediaItems()
        }
        currentQueue = emptyList()
        _currentStation.value = null
        _playbackState.value = PlaybackState.Idle
        scope.launch { dataStoreManager.clearLastStation() }
    }

    private companion object {
        const val TAG = "PlayerManager"
        const val MAX_RECONNECT_ATTEMPTS = 3
    }
}
