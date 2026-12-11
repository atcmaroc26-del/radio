package com.egypt.radio.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.egypt.radio.data.local.DataStoreManager
import com.egypt.radio.data.local.ThemeState
import com.egypt.radio.data.model.Playlist
import com.egypt.radio.data.model.RadioStation
import com.egypt.radio.data.repository.RadioRepository
import com.egypt.radio.player.EqualizerManager
import com.egypt.radio.player.PlayerManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: RadioRepository,
    private val playerManager: PlayerManager,
    private val equalizerManager: EqualizerManager,
    private val dataStoreManager: DataStoreManager
) : ViewModel() {

    val allStations: StateFlow<List<RadioStation>> = repository.allStations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteStations: StateFlow<List<RadioStation>> = repository.favoriteStations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<Playlist>> = repository.allPlaylists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val themeState: StateFlow<ThemeState> = dataStoreManager.themeState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeState.DARK)

    val languageCode: StateFlow<String> = dataStoreManager.languageCode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "en")

    val usageCount: StateFlow<Int> = dataStoreManager.usageCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val hasReviewed: StateFlow<Boolean> = dataStoreManager.hasReviewed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val recentlyPlayed: StateFlow<List<RadioStation>> = repository.recentlyPlayed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val equalizerSettings = dataStoreManager.equalizerSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DataStoreManager.EqualizerSettings(false, listOf(0,0,0,0,0), -1, 0, 0, 0))

    val currentStation = playerManager.currentStation
    val isPlaying = playerManager.isPlaying
    val isBuffering = playerManager.isBuffering
    val sleepTimerRemaining = playerManager.sleepTimerRemaining

    init {
        viewModelScope.launch {
            repository.initializeDatabase()
        }
    }

    fun onStationClick(station: RadioStation) {
        playerManager.playStation(station)
    }

    fun toggleFavorite(stationId: String) {
        viewModelScope.launch {
            repository.toggleFavorite(stationId)
        }
    }

    fun togglePlayPause() {
        playerManager.togglePlayPause()
    }

    // Equalizer controls
    fun setEqEnabled(enabled: Boolean) = equalizerManager.setEnabled(enabled)
    fun setEqBandLevel(band: Int, level: Int) = equalizerManager.setBandLevel(band, level)
    fun setEqPreset(preset: Int) = equalizerManager.setPreset(preset)
    fun setBassBoost(strength: Int) = equalizerManager.setBassBoost(strength)
    fun setVirtualizer(strength: Int) = equalizerManager.setVirtualizer(strength)
    fun setLoudness(gain: Int) = equalizerManager.setLoudness(gain)

    fun createPlaylist(name: String) {
        viewModelScope.launch {
            repository.createPlaylist(name)
        }
    }

    fun updatePlaylist(playlist: Playlist) {
        viewModelScope.launch {
            repository.updatePlaylist(playlist)
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
        }
    }

    fun addStationToPlaylist(playlistId: String, stationId: String) {
        viewModelScope.launch {
            repository.addStationToPlaylist(playlistId, stationId)
        }
    }

    fun removeStationFromPlaylist(playlistId: String, stationId: String) {
        viewModelScope.launch {
            repository.removeStationFromPlaylist(playlistId, stationId)
        }
    }

    fun getStationsInPlaylist(playlistId: String): Flow<List<RadioStation>> {
        return repository.getStationsInPlaylist(playlistId)
    }

    suspend fun getPlaylistById(id: String): Playlist? {
        return repository.getPlaylistById(id)
    }

    fun setTheme(state: ThemeState) {
        viewModelScope.launch {
            dataStoreManager.saveThemeState(state)
        }
    }

    fun setLanguage(code: String) {
        viewModelScope.launch {
            dataStoreManager.saveLanguageCode(code)
        }
    }

    fun setSleepTimer(minutes: Int) {
        playerManager.startSleepTimer(minutes)
    }

    fun incrementUsageCount() {
        viewModelScope.launch {
            dataStoreManager.incrementUsageCount()
        }
    }

    fun setHasReviewed(reviewed: Boolean) {
        viewModelScope.launch {
            dataStoreManager.setHasReviewed(reviewed)
        }
    }
}
