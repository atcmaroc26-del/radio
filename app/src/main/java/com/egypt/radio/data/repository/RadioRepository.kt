package com.egypt.radio.data.repository

import com.egypt.radio.data.local.RadioDao
import com.egypt.radio.data.model.Playlist
import com.egypt.radio.data.model.PlaylistStationCrossRef
import com.egypt.radio.data.model.RadioStation
import com.egypt.radio.data.model.Station
import com.egypt.radio.data.remote.RadioBrowserApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single source of truth for stations, playlists and the public directory.
 *
 * Data-safety notes:
 *  * [initializeDatabase] only *adds* missing curated stations. It never deletes
 *    or overwrites rows, so favourites and play history survive upgrades.
 *  * Searches are user-triggered only; nothing is sent in the background and no
 *    device identifier is attached (see PRIVACY.md).
 */
@Singleton
class RadioRepository @Inject constructor(
    private val radioDao: RadioDao,
    private val api: RadioBrowserApi
) {
    val allStations: Flow<List<RadioStation>> = radioDao.getAllStations()
    val favoriteStations: Flow<List<RadioStation>> = radioDao.getFavoriteStationsAZ()
    val favoriteStationsAZ: Flow<List<RadioStation>> = radioDao.getFavoriteStationsAZ()
    val favoriteStationsRecent: Flow<List<RadioStation>> = radioDao.getFavoriteStations()
    val favoriteStationsMostPlayed: Flow<List<RadioStation>> = radioDao.getFavoriteStationsMostPlayed()
    val allPlaylists: Flow<List<Playlist>> = radioDao.getAllPlaylists()
    val recentlyPlayed: Flow<List<RadioStation>> = radioDao.getRecentlyPlayed()
    val mostPlayed: Flow<List<RadioStation>> = radioDao.getMostPlayed()

    private val directoryCache = linkedMapOf<String, List<Station>>()

    // ------------------------------------------------------------------ seeding
    suspend fun initializeDatabase() {
        // INSERT OR IGNORE: existing rows (favourites, play counts) are kept.
        radioDao.insertStations(SeedStations.stations)
        // Artwork is refreshed separately, so curated stations that shipped
        // before logo support gain their image without losing user state.
        SeedStations.stations.forEach { station ->
            if (station.logoUrl.isNotBlank()) {
                radioDao.updateLogoUrl(station.id, station.logoUrl)
            }
        }
    }

    // ------------------------------------------------------------------ favourites
    suspend fun toggleFavorite(station: RadioStation) {
        val existing = radioDao.getStationById(station.id)
        if (existing == null) {
            radioDao.upsertStation(station.copy(isFavorite = true))
        } else {
            radioDao.updateFavoriteStatus(station.id, !existing.isFavorite)
        }
    }

    suspend fun toggleFavorite(stationId: String) {
        val existing = radioDao.getStationById(stationId) ?: return
        radioDao.updateFavoriteStatus(stationId, !existing.isFavorite)
    }

    suspend fun updateLastPlayed(stationId: String) {
        radioDao.updateLastPlayed(stationId, System.currentTimeMillis())
    }

    suspend fun getStation(id: String): RadioStation? = radioDao.getStationById(id)
    fun observeStation(id: String): Flow<RadioStation?> = radioDao.observeStation(id)

    // ------------------------------------------------------------------ custom stations
    /** Adds a station the user typed in. Returns null when the URL is unusable. */
    suspend fun addCustomStation(
        name: String,
        streamUrl: String,
        category: String = "My Stations",
        id: String? = null
    ): RadioStation? {
        val cleanName = name.trim()
        val cleanUrl = streamUrl.trim()
        if (cleanName.isEmpty()) return null
        if (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://")) return null

        val station = RadioStation(
            id = id ?: ("user_" + UUID.randomUUID().toString()),
            name = cleanName,
            streamUrl = cleanUrl,
            category = category.ifBlank { "My Stations" },
            isCurated = false,
            isUserAdded = true
        )
        radioDao.upsertStation(station)
        return station
    }

    suspend fun deleteCustomStation(id: String) = radioDao.deleteUserStation(id)

    // ------------------------------------------------------------------ playlists
    suspend fun createPlaylist(name: String, description: String = ""): Playlist {
        val playlist = Playlist(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            description = description
        )
        radioDao.insertPlaylist(playlist)
        return playlist
    }

    suspend fun updatePlaylist(playlist: Playlist) = radioDao.updatePlaylist(playlist)

    suspend fun renamePlaylist(playlistId: String, newName: String) {
        val playlist = radioDao.getPlaylistById(playlistId) ?: return
        if (newName.isBlank()) return
        radioDao.updatePlaylist(playlist.copy(name = newName.trim()))
    }

    suspend fun deletePlaylist(playlistId: String) {
        val playlist = radioDao.getPlaylistById(playlistId) ?: return
        radioDao.deletePlaylist(playlist)
    }

    suspend fun addStationToPlaylist(playlistId: String, stationId: String): Boolean {
        val station = radioDao.getStationById(stationId) ?: return false
        val currentStations = radioDao.getStationsInPlaylist(playlistId).first()
        if (currentStations.any { it.id == stationId }) return false
        radioDao.addStationToPlaylist(
            PlaylistStationCrossRef(playlistId, stationId, currentStations.size)
        )
        return true
    }

    suspend fun addStationToPlaylist(playlistId: String, station: RadioStation): Boolean {
        radioDao.upsertStation(station)
        return addStationToPlaylist(playlistId, station.id)
    }

    suspend fun removeStationFromPlaylist(playlistId: String, stationId: String) {
        radioDao.removeStationFromPlaylist(playlistId, stationId)
    }

    /**
     * Moves a station inside a playlist by [delta] positions (negative = earlier).
     * Positions are re-written densely so ordering stays stable after removals.
     */
    suspend fun moveStation(playlistId: String, stationId: String, delta: Int) {
        val stations = radioDao.getStationsInPlaylist(playlistId).first().toMutableList()
        val from = stations.indexOfFirst { it.id == stationId }
        if (from < 0) return
        val to = (from + delta).coerceIn(0, stations.lastIndex)
        if (from == to) return
        stations.add(to, stations.removeAt(from))
        stations.forEachIndexed { index, station ->
            radioDao.updatePosition(playlistId, station.id, index)
        }
    }

    fun getStationsInPlaylist(playlistId: String): Flow<List<RadioStation>> =
        radioDao.getStationsInPlaylist(playlistId)

    suspend fun getPlaylistById(id: String): Playlist? = radioDao.getPlaylistById(id)
    fun observePlaylist(id: String): Flow<Playlist?> = radioDao.observePlaylist(id)

    // ------------------------------------------------------------------ directory
    /**
     * Curated Egyptian stations from the public Radio Browser directory.
     * Cached in memory per session; failures return an empty list rather than
     * throwing, so the UI can show a friendly retry affordance.
     */
    suspend fun browseEgyptianStations(forceRefresh: Boolean = false): Result<List<Station>> {
        if (!forceRefresh) directoryCache[CACHE_EGYPT]?.let { return Result.success(it) }
        return runCatching {
            val list = api.getEgyptStations().takeIf { it.isSuccessful }?.body().orEmpty()
            if (list.isNotEmpty()) directoryCache[CACHE_EGYPT] = list
            list
        }
    }

    /** Public directory search (only runs when the user explicitly searches). */
    suspend fun searchDirectory(query: String): List<Station> {
        val trimmed = query.trim()
        if (trimmed.length < 2) return emptyList()
        val key = "q:${trimmed.lowercase()}"
        directoryCache[key]?.let { return it }
        val result = runCatching {
            api.searchStations(trimmed).takeIf { it.isSuccessful }?.body().orEmpty()
        }.getOrDefault(emptyList())
        if (result.isNotEmpty()) directoryCache[key] = result
        return result
    }

    /** Anonymous "this stream was played" ping, as requested by Radio Browser. */
    suspend fun registerDirectoryClick(stationUuid: String) {
        if (stationUuid.isBlank()) return
        runCatching { api.registerClick(stationUuid) }
    }

    fun clearDirectoryCache() = directoryCache.clear()

    private companion object {
        const val CACHE_EGYPT = "eg"
    }
}
