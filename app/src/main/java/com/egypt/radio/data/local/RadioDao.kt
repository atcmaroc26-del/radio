package com.egypt.radio.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.RewriteQueriesToDropUnusedColumns
import androidx.room.Update
import com.egypt.radio.data.model.Playlist
import com.egypt.radio.data.model.PlaylistStationCrossRef
import com.egypt.radio.data.model.RadioStation
import kotlinx.coroutines.flow.Flow

@Dao
interface RadioDao {

    // ------------------------------------------------------------------ stations
    @Query("SELECT * FROM radio_stations ORDER BY name COLLATE NOCASE ASC")
    fun getAllStations(): Flow<List<RadioStation>>

    @Query("SELECT * FROM radio_stations WHERE isFavorite = 1 ORDER BY name COLLATE NOCASE ASC")
    fun getFavoriteStationsAZ(): Flow<List<RadioStation>>

    @Query("SELECT * FROM radio_stations WHERE isFavorite = 1 ORDER BY playCount DESC, name COLLATE NOCASE ASC")
    fun getFavoriteStationsMostPlayed(): Flow<List<RadioStation>>

    @Query("SELECT * FROM radio_stations WHERE isFavorite = 1 ORDER BY lastPlayedTimestamp DESC")
    fun getFavoriteStations(): Flow<List<RadioStation>>

    @Query("SELECT * FROM radio_stations WHERE lastPlayedTimestamp > 0 ORDER BY lastPlayedTimestamp DESC LIMIT 20")
    fun getRecentlyPlayed(): Flow<List<RadioStation>>

    @Query("SELECT * FROM radio_stations WHERE playCount > 0 ORDER BY playCount DESC, lastPlayedTimestamp DESC LIMIT 20")
    fun getMostPlayed(): Flow<List<RadioStation>>

    /**
     * Seeding insert: an already-known station is never overwritten, except for
     * its artwork. Curated rows that shipped before we had logo URLs would
     * otherwise keep an empty logoUrl forever, so the artwork is refreshed on
     * every launch while favourites, play counts and user edits are preserved.
     */
    @Transaction
    suspend fun seedStations(stations: List<RadioStation>) {
        insertStationsIgnoring(stations)
        stations.forEach { station ->
            if (station.logoUrl.isNotBlank()) {
                updateLogoUrl(station.id, station.logoUrl)
            }
        }
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertStationsIgnoring(stations: List<RadioStation>)

    @Query("UPDATE radio_stations SET logoUrl = :logoUrl WHERE id = :id AND logoUrl != :logoUrl")
    suspend fun updateLogoUrl(id: String, logoUrl: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStation(station: RadioStation)

    @Update
    suspend fun updateStation(station: RadioStation)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStation(station: RadioStation)

    @Update
    suspend fun updateStation(station: RadioStation)

    @Query("UPDATE radio_stations SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun updateFavoriteStatus(id: String, isFavorite: Boolean)

    @Query("UPDATE radio_stations SET lastPlayedTimestamp = :timestamp, playCount = playCount + 1 WHERE id = :id")
    suspend fun updateLastPlayed(id: String, timestamp: Long)

    @Query("SELECT * FROM radio_stations WHERE id = :id")
    suspend fun getStationById(id: String): RadioStation?

    @Query("SELECT * FROM radio_stations WHERE id = :id")
    fun observeStation(id: String): Flow<RadioStation?>

    @Query("DELETE FROM radio_stations WHERE id = :id AND isUserAdded = 1")
    suspend fun deleteUserStation(id: String)

    // ------------------------------------------------------------------ playlists
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: Playlist)

    @Update
    suspend fun updatePlaylist(playlist: Playlist)

    @Delete
    suspend fun deletePlaylist(playlist: Playlist)

    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun getAllPlaylists(): Flow<List<Playlist>>

    @Query("SELECT * FROM playlists WHERE id = :id")
    suspend fun getPlaylistById(id: String): Playlist?

    @Query("SELECT * FROM playlists WHERE id = :id")
    fun observePlaylist(id: String): Flow<Playlist?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addStationToPlaylist(crossRef: PlaylistStationCrossRef)

    @Query("DELETE FROM playlist_station_cross_ref WHERE playlistId = :playlistId AND stationId = :stationId")
    suspend fun removeStationFromPlaylist(playlistId: String, stationId: String)

    @Query("SELECT COUNT(*) FROM playlist_station_cross_ref WHERE playlistId = :playlistId")
    suspend fun countStationsInPlaylist(playlistId: String): Int

    @Query("UPDATE playlist_station_cross_ref SET position = :position WHERE playlistId = :playlistId AND stationId = :stationId")
    suspend fun updatePosition(playlistId: String, stationId: String, position: Int)

    @RewriteQueriesToDropUnusedColumns
    @Query(
        """
        SELECT radio_stations.* FROM radio_stations
        INNER JOIN playlist_station_cross_ref ON radio_stations.id = playlist_station_cross_ref.stationId
        WHERE playlist_station_cross_ref.playlistId = :playlistId
        ORDER BY playlist_station_cross_ref.position ASC
        """
    )
    fun getStationsInPlaylist(playlistId: String): Flow<List<RadioStation>>

    @Query("SELECT COUNT(*) FROM playlist_station_cross_ref WHERE playlistId = :playlistId")
    fun getStationCountInPlaylist(playlistId: String): Flow<Int>
}
