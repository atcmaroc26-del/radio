package com.egypt.radio.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Index

@Entity(tableName = "playlists")
data class Playlist(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_station_cross_ref",
    primaryKeys = ["playlistId", "stationId"],
    indices = [Index("stationId")]
)
data class PlaylistStationCrossRef(
    val playlistId: String,
    val stationId: String,
    val position: Int = 0
)
