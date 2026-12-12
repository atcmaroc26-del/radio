package com.egypt.radio.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.util.Log
import com.egypt.radio.data.local.DataStoreManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Wraps Android's platform audio effects for the live playback session.
 *
 * Play-safe contract:
 *  * every effect is created inside a try/catch — devices without a given
 *    effect simply keep the raw audio instead of crashing,
 *  * [release] is idempotent and is called on stream switch and on service
 *    destroy, so an effect is never attached to a dead audio session,
 *  * clamping keeps slider values inside the hardware-supported range.
 */
@Singleton
class EqualizerManager @Inject constructor(
    private val dataStoreManager: DataStoreManager
) {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private var currentSettings: DataStoreManager.EqualizerSettings? = null
    private val mutex = Mutex()

    var isSupported: Boolean = false
        private set

    fun attachEffects(audioSessionId: Int) {
        if (audioSessionId == 0) return
        release()
        try {
            equalizer = runCatching { Equalizer(0, audioSessionId) }.getOrNull()
            bassBoost = runCatching { BassBoost(0, audioSessionId) }.getOrNull()
            virtualizer = runCatching { Virtualizer(0, audioSessionId) }.getOrNull()
            loudnessEnhancer =
                runCatching { LoudnessEnhancer(audioSessionId) }.getOrNull()
            isSupported = equalizer != null
        } catch (e: Exception) {
            Log.w(TAG, "Audio effects unavailable on this device", e)
            isSupported = false
        }

        scope.launch {
            mutex.withLock {
                val settings = dataStoreManager.equalizerSettings.first()
                currentSettings = settings
                applySettings(settings)
            }
        }
    }

    private fun applySettings(settings: DataStoreManager.EqualizerSettings) {
        val enabled = settings.enabled

        equalizer?.let { eq ->
            runCatching {
                eq.enabled = enabled
                if (enabled) {
                    if (settings.preset >= 0 && settings.preset < eq.numberOfPresets) {
                        eq.usePreset(settings.preset.toShort())
                    } else {
                        settings.bandLevels.forEachIndexed { index, level ->
                            if (index < eq.numberOfBands) {
                                val range = eq.bandLevelRange
                                eq.setBandLevel(
                                    index.toShort(),
                                    level.coerceIn(range[0].toInt(), range[1].toInt()).toShort()
                                )
                            }
                        }
                    }
                }
            }
        }

        bassBoost?.let { effect ->
            runCatching {
                effect.enabled = enabled
                effect.setStrength(
                    settings.bassBoost.coerceIn(0, MAX_EFFECT_STRENGTH)
                        .toShort()
                )
            }
        }

        virtualizer?.let { effect ->
            runCatching {
                effect.enabled = enabled
                effect.setStrength(
                    settings.virtualizer.coerceIn(0, MAX_EFFECT_STRENGTH)
                        .toShort()
                )
            }
        }

        loudnessEnhancer?.let { effect ->
            runCatching {
                effect.enabled = enabled
                effect.setTargetGain(settings.loudness.coerceIn(0, MAX_LOUDNESS_GAIN_MB))
            }
        }
    }

    fun setBandLevel(band: Int, level: Int) {
        equalizer?.let { eq ->
            runCatching {
                if (band < eq.numberOfBands) {
                    val range = eq.bandLevelRange
                    eq.setBandLevel(
                        band.toShort(),
                        level.coerceIn(range[0].toInt(), range[1].toInt()).toShort()
                    )
                }
            }
        }
        updateAndSave { current ->
            val levels = current.bandLevels.toMutableList()
            if (band in levels.indices) levels[band] = level
            current.copy(bandLevels = levels, preset = -1)
        }
    }

    fun setPreset(presetIndex: Int) {
        equalizer?.let { eq -> runCatching { eq.usePreset(presetIndex.toShort()) } }
        val bands = (0 until (equalizer?.numberOfBands?.toInt() ?: 5)).map { index ->
            runCatching { equalizer?.getBandLevel(index.toShort())?.toInt() ?: 0 }
                .getOrDefault(0)
        }
        updateAndSave { it.copy(preset = presetIndex, bandLevels = bands) }
    }

    fun setBassBoost(strength: Int) {
        bassBoost?.let { effect ->
            runCatching {
                effect.setStrength(strength.coerceIn(0, MAX_EFFECT_STRENGTH).toShort())
            }
        }
        updateAndSave { it.copy(bassBoost = strength) }
    }

    fun setVirtualizer(strength: Int) {
        virtualizer?.let { effect ->
            runCatching {
                effect.setStrength(strength.coerceIn(0, MAX_EFFECT_STRENGTH).toShort())
            }
        }
        updateAndSave { it.copy(virtualizer = strength) }
    }

    fun setLoudness(gain: Int) {
        loudnessEnhancer?.let { effect ->
            runCatching { effect.setTargetGain(gain.coerceIn(0, MAX_LOUDNESS_GAIN_MB)) }
        }
        updateAndSave { it.copy(loudness = gain) }
    }

    fun setEnabled(enabled: Boolean) {
        runCatching { equalizer?.enabled = enabled }
        runCatching { bassBoost?.enabled = enabled }
        runCatching { virtualizer?.enabled = enabled }
        runCatching { loudnessEnhancer?.enabled = enabled }
        updateAndSave { it.copy(enabled = enabled) }
    }

    private fun updateAndSave(
        update: (DataStoreManager.EqualizerSettings) -> DataStoreManager.EqualizerSettings
    ) {
        scope.launch {
            mutex.withLock {
                val settings = currentSettings ?: dataStoreManager.equalizerSettings.first()
                val newSettings = update(settings)
                currentSettings = newSettings
                dataStoreManager.saveEqualizerSettings(newSettings)
            }
        }
    }

    @Synchronized
    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
        isSupported = false
    }

    private companion object {
        const val TAG = "EqualizerManager"
        const val MAX_LOUDNESS_GAIN_MB = 1000
        /** Documented ceiling for BassBoost/Virtualizer strength (0..1000). */
        const val MAX_EFFECT_STRENGTH = 1000
    }
}
