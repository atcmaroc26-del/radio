package com.egypt.radio.data.local

import androidx.room.*
import com.egypt.radio.data.model.Playlist
import com.egypt.radio.data.model.PlaylistStationCrossRef
import com.egypt.radio.data.model.RadioStation
import kotlinx.coroutines.flow.Flow

@Dao
interface RadioDao {
    @Query("SELECT * FROM radio_stations")
    fun getAllStations(): Flow<List<RadioStation>>

    @Query("SELECT * FROM radio_stations WHERE isFavorite = 1")
    fun getFavoriteStations(): Flow<List<RadioStation>>

    @Query("SELECT * FROM radio_stations WHERE isFavorite = 1 ORDER BY name ASC")
    fun getFavoriteStationsAZ(): Flow<List<RadioStation>>

    @Query("SELECT * FROM radio_stations WHERE isFavorite = 1 ORDER BY lastPlayedTimestamp DESC")
    fun getFavoriteStationsMostPlayed(): Flow<List<RadioStation>>

    @Query("SELECT * FROM radio_stations ORDER BY lastPlayedTimestamp DESC LIMIT 10")
    fun getRecentlyPlayed(): Flow<List<RadioStation>>

    @Query("SELECT * FROM radio_stations ORDER BY lastPlayedTimestamp DESC")
    fun getMostPlayed(): Flow<List<RadioStation>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStations(stations: List<RadioStation>)

    @Query("UPDATE radio_stations SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun updateFavoriteStatus(id: String, isFavorite: Boolean)

    @Query("UPDATE radio_stations SET lastPlayedTimestamp = :timestamp WHERE id = :id")
    suspend fun updateLastPlayed(id: String, timestamp: Long)

    @Query("SELECT * FROM radio_stations WHERE id = :id")
    suspend fun getStationById(id: String): RadioStation?

    @Query("DELETE FROM radio_stations")
    suspend fun clearAllStations()

    // Playlist operations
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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addStationToPlaylist(crossRef: PlaylistStationCrossRef)

    @Query("DELETE FROM playlist_station_cross_ref WHERE playlistId = :playlistId AND stationId = :stationId")
    suspend fun removeStationFromPlaylist(playlistId: String, stationId: String)

    @Transaction
    @Query("""
        SELECT * FROM radio_stations 
        INNER JOIN playlist_station_cross_ref ON radio_stations.id = playlist_station_cross_ref.stationId 
        WHERE playlist_station_cross_ref.playlistId = :playlistId
        ORDER BY playlist_station_cross_ref.position ASC
    """)
    fun getStationsInPlaylist(playlistId: String): Flow<List<RadioStation>>

    @Query("SELECT COUNT(*) FROM playlist_station_cross_ref WHERE playlistId = :playlistId")
    fun getStationCountInPlaylist(playlistId: String): Flow<Int>
}
