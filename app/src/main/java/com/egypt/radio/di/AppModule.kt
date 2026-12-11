package com.egypt.radio.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.egypt.radio.data.local.AppDatabase

import com.egypt.radio.data.local.RadioDao
import com.egypt.radio.data.remote.RadioBrowserApi
import com.egypt.radio.data.remote.RetrofitClient
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    /** v6 → v7: stations gained tags, play counts and provenance flags. */
    private val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE radio_stations ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE radio_stations ADD COLUMN playCount INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE radio_stations ADD COLUMN isCurated INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE radio_stations ADD COLUMN isUserAdded INTEGER NOT NULL DEFAULT 0")
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(context, AppDatabase::class.java, "radio_db")
            .addMigrations(MIGRATION_6_7)
            // Only reached if the user downgrades from a future schema; keeps
            // the app usable instead of crashing on launch.
            .fallbackToDestructiveMigrationOnDowngrade()
            .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
            .build()
    }

    @Provides
    fun provideRadioDao(database: AppDatabase): RadioDao = database.radioDao()

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = RetrofitClient.okHttpClient

    @Provides
    @Singleton
    fun provideRadioBrowserApi(): RadioBrowserApi = RetrofitClient.api
}
