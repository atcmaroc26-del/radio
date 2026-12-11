package com.egypt.radio.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "settings")

enum class ThemeState {
    DARK, LIGHT, SYSTEM
}

@Singleton
class DataStoreManager @Inject constructor(@ApplicationContext private val context: Context) {

    private val LAST_STATION_ID = stringPreferencesKey("last_station_id")
    private val THEME_STATE = stringPreferencesKey("theme_state")
    private val LANGUAGE_CODE = stringPreferencesKey("language_code")

    val lastStationId: Flow<String?> = context.dataStore.data
        .map { preferences ->
            preferences[LAST_STATION_ID]
        }

    val themeState: Flow<ThemeState> = context.dataStore.data
        .map { preferences ->
            val themeName = preferences[THEME_STATE] ?: ThemeState.DARK.name
            ThemeState.valueOf(themeName)
        }

    val languageCode: Flow<String> = context.dataStore.data
        .map { preferences ->
            preferences[LANGUAGE_CODE] ?: "en"
        }

    suspend fun saveLastStationId(id: String) {
        context.dataStore.edit { preferences ->
            preferences[LAST_STATION_ID] = id
        }
    }

    suspend fun saveThemeState(state: ThemeState) {
        context.dataStore.edit { preferences ->
            preferences[THEME_STATE] = state.name
        }
    }

    suspend fun saveLanguageCode(code: String) {
        context.dataStore.edit { preferences ->
            preferences[LANGUAGE_CODE] = code
        }
    }
}
