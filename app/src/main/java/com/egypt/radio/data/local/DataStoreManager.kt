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

    // Ads consent (Google UMP). Until the user answers, only non-personalised
    // ads are requested — this is what keeps the app compliant with Play's
    // Families/EEA consent requirements.
    private val ADS_CONSENT_ANSWERED = booleanPreferencesKey("ads_consent_answered")
    private val ADS_PERSONALIZED = booleanPreferencesKey("ads_personalized")

    /** Library ordering: "A_Z" | "RECENT" | "MOST_PLAYED". */
    private val LIBRARY_SORT = stringPreferencesKey("library_sort")

    val lastStationId: Flow<String?> = context.dataStore.data
        .map { preferences ->
            preferences[LAST_STATION_ID]
        }

    val themeState: Flow<ThemeState> = context.dataStore.data
        .map { preferences ->
            val themeName = preferences[THEME_STATE] ?: ThemeState.LIGHT.name
            ThemeState.valueOf(themeName)
        }

    val languageCode: Flow<String> = context.dataStore.data
        .map { preferences -> preferences[LANGUAGE_CODE] ?: "en" }

    val usageCount: Flow<Int> = context.dataStore.data
        .map { preferences ->
            preferences[USAGE_COUNT] ?: 0
        }

    val hasReviewed: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[HAS_REVIEWED] ?: false
        }

    val adsConsentAnswered: Flow<Boolean> = context.dataStore.data
        .map { it[ADS_CONSENT_ANSWERED] ?: false }

    val personalizedAdsAllowed: Flow<Boolean> = context.dataStore.data
        .map { it[ADS_PERSONALIZED] ?: false }

    val librarySort: Flow<String> = context.dataStore.data
        .map { it[LIBRARY_SORT] ?: "A_Z" }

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
        // Mirror for the synchronous attachBaseContext() locale override.
        context.getSharedPreferences(BOOTSTRAP_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, code)
            .apply()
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

    suspend fun saveAdsConsent(answered: Boolean, personalized: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[ADS_CONSENT_ANSWERED] = answered
            preferences[ADS_PERSONALIZED] = personalized
        }
    }

    suspend fun saveLibrarySort(sort: String) {
        context.dataStore.edit { preferences -> preferences[LIBRARY_SORT] = sort }
    }

    suspend fun clearLastStation() {
        context.dataStore.edit { it.remove(LAST_STATION_ID) }
    }

    companion object {
        const val BOOTSTRAP_PREFS = "radio_bootstrap"
        const val KEY_LANGUAGE = "language_code"
    }
}
