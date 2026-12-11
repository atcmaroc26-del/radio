package com.egypt.radio.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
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

    // Equalizer Keys
    private val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
    private val EQ_BANDS = stringPreferencesKey("eq_bands") // Comma separated levels
    private val EQ_PRESET = intPreferencesKey("eq_preset")
    private val BASS_BOOST = intPreferencesKey("bass_boost")
    private val VIRTUALIZER = intPreferencesKey("virtualizer")
    private val LOUDNESS = intPreferencesKey("loudness")

    private val USAGE_COUNT = intPreferencesKey("usage_count")
    private val HAS_REVIEWED = booleanPreferencesKey("has_reviewed")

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

    val usageCount: Flow<Int> = context.dataStore.data
        .map { preferences ->
            preferences[USAGE_COUNT] ?: 0
        }

    val hasReviewed: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[HAS_REVIEWED] ?: false
        }

    // Equalizer Flow
    data class EqualizerSettings(
        val enabled: Boolean,
        val bandLevels: List<Int>,
        val preset: Int,
        val bassBoost: Int,
        val virtualizer: Int,
        val loudness: Int
    )

    val equalizerSettings: Flow<EqualizerSettings> = context.dataStore.data
        .map { preferences ->
            val bandsStr = preferences[EQ_BANDS] ?: "0,0,0,0,0"
            val bands = bandsStr.split(",").map { it.toIntOrNull() ?: 0 }
            EqualizerSettings(
                enabled = preferences[EQ_ENABLED] ?: false,
                bandLevels = bands,
                preset = preferences[EQ_PRESET] ?: -1,
                bassBoost = preferences[BASS_BOOST] ?: 0,
                virtualizer = preferences[VIRTUALIZER] ?: 0,
                loudness = preferences[LOUDNESS] ?: 0
            )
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

    suspend fun saveEqualizerSettings(settings: EqualizerSettings) {
        context.dataStore.edit { preferences ->
            preferences[EQ_ENABLED] = settings.enabled
            preferences[EQ_BANDS] = settings.bandLevels.joinToString(",")
            preferences[EQ_PRESET] = settings.preset
            preferences[BASS_BOOST] = settings.bassBoost
            preferences[VIRTUALIZER] = settings.virtualizer
            preferences[LOUDNESS] = settings.loudness
        }
    }

    suspend fun incrementUsageCount() {
        context.dataStore.edit { preferences ->
            val currentCount = preferences[USAGE_COUNT] ?: 0
            preferences[USAGE_COUNT] = currentCount + 1
        }
    }

    suspend fun setHasReviewed(reviewed: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[HAS_REVIEWED] = reviewed
        }
    }
}
