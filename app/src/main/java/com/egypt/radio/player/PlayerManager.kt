package com.egypt.radio.player

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.egypt.radio.data.model.RadioStation
import com.egypt.radio.data.repository.RadioRepository
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlayerManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: RadioRepository
) {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private val controller: MediaController?
        get() = if (controllerFuture?.isDone == true) try { controllerFuture?.get() } catch (e: Exception) { null } else null

    private val _currentStation = MutableStateFlow<RadioStation?>(null)
    val currentStation = _currentStation.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying = _isPlaying.asStateFlow()

    private val _isBuffering = MutableStateFlow(false)
    val isBuffering = _isBuffering.asStateFlow()

    private val _sleepTimerRemaining = MutableStateFlow<Int?>(null)
    val sleepTimerRemaining = _sleepTimerRemaining.asStateFlow()

    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private var fadeJob: Job? = null
    private var sleepTimerJob: Job? = null

    init {
        initializeController()
    }

    private fun initializeController() {
        val sessionToken = SessionToken(context, ComponentName(context, PlayerService::class.java))
        controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture?.addListener({
            controller?.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    _isPlaying.value = isPlaying
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    _isBuffering.value = playbackState == Player.STATE_BUFFERING
                }

                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    mediaItem?.mediaId?.let { id ->
                        scope.launch {
                            val stations = repository.allStations.first()
                            val station = stations.find { it.id == id }
                            _currentStation.value = station
                        }
                    }
                }
            })
        }, MoreExecutors.directExecutor())
    }

    fun playStation(station: RadioStation) {
        _currentStation.value = station
        scope.launch {
            repository.updateLastPlayed(station.id)
        }

        val mediaItem = MediaItem.Builder()
            .setMediaId(station.id)
            .setUri(station.streamUrl)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(station.name)
                    .setSubtitle(station.category)
                    .setArtworkUri(android.net.Uri.parse(station.logoUrl))
                    .build()
            )
            .build()

        controller?.setMediaItem(mediaItem)
        controller?.prepare()
        startFadeIn()
    }

    private fun startFadeIn() {
        fadeJob?.cancel()
        controller?.volume = 0f
        controller?.play()
        fadeJob = scope.launch {
            var volume = 0f
            while (volume < 1f) {
                volume += 0.05f
                controller?.volume = volume.coerceAtMost(1f)
                delay(100)
            }
        }
    }

    fun togglePlayPause() {
        if (controller?.isPlaying == true) {
            startFadeOut { controller?.pause() }
        } else {
            startFadeIn()
        }
    }

    private fun startFadeOut(onComplete: () -> Unit) {
        fadeJob?.cancel()
        fadeJob = scope.launch {
            var volume = controller?.volume ?: 1f
            while (volume > 0f) {
                volume -= 0.1f
                controller?.volume = volume.coerceAtLeast(0f)
                delay(50)
            }
            onComplete()
        }
    }

    fun startSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes == 0) {
            _sleepTimerRemaining.value = null
            return
        }
        
        sleepTimerJob = scope.launch {
            var remaining = minutes * 60
            while (remaining > 0) {
                _sleepTimerRemaining.value = remaining / 60 + if (remaining % 60 > 0) 1 else 0
                delay(1000)
                remaining--
            }
            _sleepTimerRemaining.value = null
            startFadeOut { stop() }
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        _sleepTimerRemaining.value = null
    }

    fun stop() {
        controller?.stop()
        _currentStation.value = null
    }
}
