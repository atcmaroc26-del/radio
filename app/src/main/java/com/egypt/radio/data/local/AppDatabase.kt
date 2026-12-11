package com.egypt.radio.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.egypt.radio.data.model.Playlist
import com.egypt.radio.data.model.PlaylistStationCrossRef
import com.egypt.radio.data.model.RadioStation

@Database(
    entities = [RadioStation::class, Playlist::class, PlaylistStationCrossRef::class],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun radioDao(): RadioDao
}
