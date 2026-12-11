package com.egypt.radio.player

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.util.Log
import com.egypt.radio.data.local.DataStoreManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EqualizerManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dataStoreManager: DataStoreManager
) {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private var currentSettings: DataStoreManager.EqualizerSettings? = null
    private val mutex = Mutex()

    fun attachEffects(audioSessionId: Int) {
        try {
            release()
            
            equalizer = Equalizer(0, audioSessionId)
            bassBoost = BassBoost(0, audioSessionId)
            virtualizer = Virtualizer(0, audioSessionId)
            loudnessEnhancer = LoudnessEnhancer(audioSessionId)

            // Restore settings from DataStore
            scope.launch {
                mutex.withLock {
                    val settings = dataStoreManager.equalizerSettings.first()
                    currentSettings = settings
                    applySettings(settings)
                }
            }
        } catch (e: Exception) {
            Log.e("EqualizerManager", "Error attaching effects", e)
        }
    }

    private fun applySettings(settings: DataStoreManager.EqualizerSettings) {
        val isEnabled = settings.enabled
        
        equalizer?.let { eq ->
            eq.enabled = isEnabled
            if (isEnabled) {
                if (settings.preset != -1 && settings.preset < eq.numberOfPresets) {
                    eq.usePreset(settings.preset.toShort())
                } else {
                    settings.bandLevels.forEachIndexed { index, level ->
                        if (index < eq.numberOfBands) {
                            eq.setBandLevel(index.toShort(), level.toShort())
                        }
                    }
                }
            }
        }
        
        bassBoost?.let {
            it.enabled = isEnabled
            it.setStrength(settings.bassBoost.toShort())
        }
        
        virtualizer?.let {
            it.enabled = isEnabled
            it.setStrength(settings.virtualizer.toShort())
        }
        
        loudnessEnhancer?.let {
            it.enabled = isEnabled
            it.setTargetGain(settings.loudness)
        }
    }

    fun setBandLevel(band: Int, level: Int) {
        equalizer?.setBandLevel(band.toShort(), level.toShort())
        updateAndSave { it.copy(bandLevels = it.bandLevels.toMutableList().apply { set(band, level) }, preset = -1) }
    }

    fun setPreset(presetIndex: Int) {
        equalizer?.usePreset(presetIndex.toShort())
        val bands = (0 until (equalizer?.numberOfBands?.toInt() ?: 5)).map {
            equalizer?.getBandLevel(it.toShort())?.toInt() ?: 0
        }
        updateAndSave { it.copy(preset = presetIndex, bandLevels = bands) }
    }

    fun setBassBoost(strength: Int) {
        bassBoost?.setStrength(strength.toShort())
        updateAndSave { it.copy(bassBoost = strength) }
    }

    fun setVirtualizer(strength: Int) {
        virtualizer?.setStrength(strength.toShort())
        updateAndSave { it.copy(virtualizer = strength) }
    }

    fun setLoudness(gain: Int) {
        loudnessEnhancer?.setTargetGain(gain)
        updateAndSave { it.copy(loudness = gain) }
    }

    fun setEnabled(enabled: Boolean) {
        equalizer?.enabled = enabled
        bassBoost?.enabled = enabled
        virtualizer?.enabled = enabled
        loudnessEnhancer?.enabled = enabled
        updateAndSave { it.copy(enabled = enabled) }
    }

    private fun updateAndSave(update: (DataStoreManager.EqualizerSettings) -> DataStoreManager.EqualizerSettings) {
        scope.launch {
            mutex.withLock {
                val settings = currentSettings ?: dataStoreManager.equalizerSettings.first()
                val newSettings = update(settings)
                currentSettings = newSettings
                dataStoreManager.saveEqualizerSettings(newSettings)
            }
        }
    }

    fun release() {
        equalizer?.release()
        bassBoost?.release()
        virtualizer?.release()
        loudnessEnhancer?.release()
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
    }
}
