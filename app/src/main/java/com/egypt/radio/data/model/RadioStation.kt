package com.egypt.radio.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A radio station.
 *
 * [isCurated] marks stations that ship with the app. Curated stations are never
 * re-inserted over a user's edits (favourites / play counts survive upgrades).
 * [isUserAdded] marks stations the user added manually by stream URL.
 */
@Entity(tableName = "radio_stations")
data class RadioStation(
    @PrimaryKey val id: String,
    val name: String,
    val arabicName: String = "",
    val streamUrl: String,
    val logoUrl: String = "",
    val category: String = "",
    val arabicCategory: String = "",
    val tags: String = "",
    val isFavorite: Boolean = false,
    val lastPlayedTimestamp: Long = 0,
    val playCount: Int = 0,
    val isCurated: Boolean = true,
    val isUserAdded: Boolean = false
)
