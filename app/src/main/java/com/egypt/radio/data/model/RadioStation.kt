package com.egypt.radio.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "radio_stations")
data class RadioStation(
    @PrimaryKey val id: String,
    val name: String,
    val arabicName: String = "",
    val streamUrl: String,
    val logoUrl: String,
    val category: String,
    val arabicCategory: String = "",
    val isFavorite: Boolean = false,
    val lastPlayedTimestamp: Long = 0
)
