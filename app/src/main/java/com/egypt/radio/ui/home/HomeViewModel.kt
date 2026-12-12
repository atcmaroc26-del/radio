package com.egypt.radio.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.egypt.radio.data.local.DataStoreManager
import com.egypt.radio.data.local.ThemeState
import com.egypt.radio.data.model.Playlist
import com.egypt.radio.data.model.RadioStation
import com.egypt.radio.data.model.Station
import com.egypt.radio.data.repository.RadioRepository
import com.egypt.radio.player.EqualizerManager
import com.egypt.radio.player.PlaybackState
import com.egypt.radio.player.PlayerManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Sort orders offered on the Favourites screen. */
enum class LibrarySort { A_Z, RECENT, MOST_PLAYED }

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: RadioRepository,
    private val playerManager: PlayerManager,
    private val equalizerManager: EqualizerManager,
    private val dataStoreManager: DataStoreManager
) : ViewModel() {

    val allStations: StateFlow<List<RadioStation>> = repository.allStations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val sortState: StateFlow<LibrarySort> = dataStoreManager.librarySort
        .map { runCatching { LibrarySort.valueOf(it) }.getOrDefault(LibrarySort.A_Z) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibrarySort.A_Z)

    val librarySort: StateFlow<LibrarySort> = sortState

    val favoriteStations: StateFlow<List<RadioStation>> = sortState
        .flatMapLatest { sort ->
            when (sort) {
                LibrarySort.A_Z -> repository.favoriteStationsAZ
                LibrarySort.RECENT -> repository.favoriteStationsRecent
                LibrarySort.MOST_PLAYED -> repository.favoriteStationsMostPlayed
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentStations: StateFlow<List<RadioStation>> = repository.recentlyPlayed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playlists: StateFlow<List<Playlist>> = repository.allPlaylists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val themeState: StateFlow<ThemeState> = dataStoreManager.themeState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeState.DARK)

    val languageCode: StateFlow<String> = dataStoreManager.languageCode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "en")

    val usageCount: StateFlow<Int> = dataStoreManager.usageCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val hasReviewed: StateFlow<Boolean> = dataStoreManager.hasReviewed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val personalizedAdsAllowed: StateFlow<Boolean> = dataStoreManager.personalizedAdsAllowed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val recentlyPlayed: StateFlow<List<RadioStation>> = repository.recentlyPlayed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val equalizerSettings = dataStoreManager.equalizerSettings
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            DataStoreManager.EqualizerSettings(false, List(5) { 0 }, -1, 0, 0, 0)
        )

    val currentStation: StateFlow<RadioStation?> = playerManager.currentStation
    val isPlaying: StateFlow<Boolean> = playerManager.isPlaying
    val isBuffering: StateFlow<Boolean> = playerManager.isBuffering
    val playbackState: StateFlow<PlaybackState> = playerManager.playbackState
    val sleepTimerRemaining: StateFlow<Int?> = playerManager.sleepTimerRemaining

    /** "Continue where you left off" card on Home. */
    private val _resumeStation = MutableStateFlow<RadioStation?>(null)
    val resumeStation: StateFlow<RadioStation?> = _resumeStation.asStateFlow()

    // ---------------------------------------------------------------- directory
    private val _directory = MutableStateFlow<DirectoryUiState>(DirectoryUiState.Idle)
    val directory: StateFlow<DirectoryUiState> = _directory.asStateFlow()

    private val _searchResults = MutableStateFlow<List<Station>>(emptyList())
    val searchResults: StateFlow<List<Station>> = _searchResults.asStateFlow()

    init {
        viewModelScope.launch {
            repository.initializeDatabase()
            // Non-blocking resume hint (no autoplay — radio should never start
            // sound without the user asking for it).
            dataStoreManager.lastStationId.first()?.let { id ->
                _resumeStation.value = repository.getStation(id)
            }
        }
    }

    // ---------------------------------------------------------------- playback
    fun onStationClick(station: RadioStation, queue: List<RadioStation> = emptyList()) {
        // playStation persists "last played" + "last station" itself.
        playerManager.playStation(station, queue)
    }

    fun onDirectoryStationClick(station: Station) {
        viewModelScope.launch {
            val local = RadioStation(
                id = "dir_" + station.stationUuid,
                name = station.name.ifBlank { "Unknown station" },
                streamUrl = station.playableUrl,
                logoUrl = station.favicon,
                category = station.country.ifBlank { "Directory" },
                tags = station.tags,
                isCurated = false
            )
            if (station.playableUrl.isBlank()) return@launch
            // Persist first so the row exists locally and can be favourited.
            repository.addCustomStation(local.name, local.streamUrl, local.category, id = local.id)
            playerManager.playStation(local)
            repository.registerDirectoryClick(station.stationUuid)
        }
    }

    fun resumeLastStation() {
        _resumeStation.value?.let { station ->
            playerManager.playStation(station)
        }
    }

    fun dismissResume() {
        _resumeStation.value = null
        viewModelScope.launch { dataStoreManager.clearLastStation() }
    }

    fun toggleFavorite(stationId: String) {
        viewModelScope.launch { repository.toggleFavorite(stationId) }
    }

    fun toggleFavorite(station: RadioStation) {
        viewModelScope.launch { repository.toggleFavorite(station) }
    }

    fun togglePlayPause() = playerManager.togglePlayPause()
    fun pause() = playerManager.pause()
    fun next() = playerManager.next()
    fun shufflePlay() = playerManager.shufflePlay()
    fun previous() = playerManager.previous()
    fun retry() = playerManager.retry()
    fun stop() = playerManager.stop()

    // ---------------------------------------------------------------- equalizer
    val equalizerSupported: Boolean get() = equalizerManager.isSupported

    fun setEqEnabled(enabled: Boolean) = equalizerManager.setEnabled(enabled)
    fun setEqBandLevel(band: Int, level: Int) = equalizerManager.setBandLevel(band, level)
    fun setEqPreset(preset: Int) = equalizerManager.setPreset(preset)
    fun setBassBoost(strength: Int) = equalizerManager.setBassBoost(strength)
    fun setVirtualizer(strength: Int) = equalizerManager.setVirtualizer(strength)
    fun setLoudness(gain: Int) = equalizerManager.setLoudness(gain)

    fun resetEqualizer() {
        equalizerManager.setEnabled(true)
        repeat(5) { equalizerManager.setBandLevel(it, 0) }
        equalizerManager.setBassBoost(0)
        equalizerManager.setVirtualizer(0)
        equalizerManager.setLoudness(0)
    }

    // ---------------------------------------------------------------- playlists
    fun createPlaylist(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { repository.createPlaylist(name) }
    }

    fun updatePlaylist(playlist: Playlist) {
        viewModelScope.launch { repository.updatePlaylist(playlist) }
    }

    fun renamePlaylist(playlistId: String, name: String) {
        viewModelScope.launch { repository.renamePlaylist(playlistId, name) }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch { repository.deletePlaylist(playlistId) }
    }

    fun addStationToPlaylist(playlistId: String, stationId: String, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch { onResult(repository.addStationToPlaylist(playlistId, stationId)) }
    }

    fun removeStationFromPlaylist(playlistId: String, stationId: String) {
        viewModelScope.launch { repository.removeStationFromPlaylist(playlistId, stationId) }
    }

    fun moveStation(playlistId: String, stationId: String, delta: Int) {
        viewModelScope.launch { repository.moveStation(playlistId, stationId, delta) }
    }

    fun getStationsInPlaylist(playlistId: String): Flow<List<RadioStation>> =
        repository.getStationsInPlaylist(playlistId)

    fun observePlaylist(playlistId: String): Flow<Playlist?> = repository.observePlaylist(playlistId)

    suspend fun getPlaylistById(id: String): Playlist? = repository.getPlaylistById(id)

    // ---------------------------------------------------------------- custom stations
    fun addCustomStation(name: String, url: String, category: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val station = repository.addCustomStation(name, url, category)
            if (station != null) _resumeStation.value = null
            onDone(station != null)
        }
    }

    fun deleteCustomStation(id: String) {
        viewModelScope.launch { repository.deleteCustomStation(id) }
    }

    // ---------------------------------------------------------------- directory
    fun loadDirectory(forceRefresh: Boolean = false) {
        if (_directory.value is DirectoryUiState.Loading) return
        _directory.value = DirectoryUiState.Loading
        viewModelScope.launch {
            repository.browseEgyptianStations(forceRefresh).fold(
                onSuccess = { list ->
                    _directory.value = if (list.isEmpty()) {
                        DirectoryUiState.Empty
                    } else {
                        DirectoryUiState.Loaded(list)
                    }
                },
                onFailure = { error ->
                    _directory.value = DirectoryUiState.Error(
                        error.message ?: "Could not reach the station directory"
                    )
                }
            )
        }
    }

    fun searchDirectory(query: String) {
        if (query.trim().length < 2) {
            _searchResults.value = emptyList()
            return
        }
        viewModelScope.launch {
            _searchResults.value = repository.searchDirectory(query)
        }
    }

    // ---------------------------------------------------------------- preferences
    fun setTheme(state: ThemeState) {
        viewModelScope.launch { dataStoreManager.saveThemeState(state) }
    }

    fun setLanguage(code: String) {
        viewModelScope.launch { dataStoreManager.saveLanguageCode(code) }
    }

    fun setLibrarySort(sort: LibrarySort) {
        viewModelScope.launch { dataStoreManager.saveLibrarySort(sort.name) }
    }

    fun setSleepTimer(minutes: Int) {
        if (minutes <= 0) playerManager.cancelSleepTimer() else playerManager.startSleepTimer(minutes)
    }

    fun incrementUsageCount() {
        viewModelScope.launch { dataStoreManager.incrementUsageCount() }
    }

    fun setHasReviewed(reviewed: Boolean) {
        viewModelScope.launch { dataStoreManager.setHasReviewed(reviewed) }
    }

    fun saveAdsConsent(answered: Boolean, personalized: Boolean) {
        viewModelScope.launch { dataStoreManager.saveAdsConsent(answered, personalized) }
    }
}

sealed interface DirectoryUiState {
    data object Idle : DirectoryUiState
    data object Loading : DirectoryUiState
    data object Empty : DirectoryUiState
    data class Loaded(val stations: List<Station>) : DirectoryUiState
    data class Error(val message: String) : DirectoryUiState
}
