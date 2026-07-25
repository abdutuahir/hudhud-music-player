package com.example.audio

import android.media.audiofx.Equalizer
import android.util.Log

class AudioEqualizerManager {
    private var equalizer: Equalizer? = null
    var isEnabled: Boolean = false
        private set

    var bassLevel: Float = 0f // -10 dB to +10 dB
        private set
    var midLevel: Float = 0f  // -10 dB to +10 dB
        private set
    var trebleLevel: Float = 0f // -10 dB to +10 dB
        private set

    fun attachToAudioSession(audioSessionId: Int) {
        if (audioSessionId <= 0) return
        try {
            release()
            val eq = Equalizer(0, audioSessionId)
            eq.enabled = isEnabled
            equalizer = eq
            applyBands()
        } catch (e: Exception) {
            Log.e("AudioEqualizerManager", "Error initializing Equalizer: ${e.message}")
        }
    }

    fun setEnabled(enabled: Boolean) {
        isEnabled = enabled
        try {
            equalizer?.enabled = enabled
            if (enabled) {
                applyBands()
            }
        } catch (e: Exception) {
            Log.e("AudioEqualizerManager", "Failed to toggle equalizer state: ${e.message}")
        }
    }

    fun setLevels(bass: Float, mid: Float, treble: Float) {
        bassLevel = bass.coerceIn(-10f, 10f)
        midLevel = mid.coerceIn(-10f, 10f)
        trebleLevel = treble.coerceIn(-10f, 10f)
        applyBands()
    }

    private fun applyBands() {
        val eq = equalizer ?: return
        try {
            val numBands = eq.numberOfBands
            val range = eq.bandLevelRange
            if (range.size < 2) return
            val minMilliBels = range[0].toInt()
            val maxMilliBels = range[1].toInt()

            for (i in 0 until numBands) {
                val centerFreqHz = eq.getCenterFreq(i.toShort()) / 1000
                val targetDb = when {
                    centerFreqHz < 350 -> bassLevel
                    centerFreqHz in 350..3500 -> midLevel
                    else -> trebleLevel
                }

                val targetMilliBels = (targetDb * 100).toInt().coerceIn(minMilliBels, maxMilliBels)
                eq.setBandLevel(i.toShort(), targetMilliBels.toShort())
            }
        } catch (e: Exception) {
            Log.e("AudioEqualizerManager", "Error setting band levels: ${e.message}")
        }
    }

    fun release() {
        try {
            equalizer?.release()
            equalizer = null
        } catch (e: Exception) {
            Log.e("AudioEqualizerManager", "Error releasing equalizer: ${e.message}")
        }
    }
}
