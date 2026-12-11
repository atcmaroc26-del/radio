package com.egypt.radio.di

import android.content.Context
import androidx.room.Room
import com.egypt.radio.data.local.AppDatabase
import com.egypt.radio.data.local.RadioDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "radio_db"
        )
        .fallbackToDestructiveMigration()
        .build()
    }

    @Provides
    fun provideRadioDao(database: AppDatabase): RadioDao {
        return database.radioDao()
    }
}
