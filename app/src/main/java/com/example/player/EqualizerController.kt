package com.example.player

import android.media.audiofx.Equalizer

class EqualizerController {
    private var equalizer: Equalizer? = null
    private var attachedSessionId: Int = 0
    private var lastBassDb: Float = 0f
    private var lastMidDb: Float = 0f
    private var lastTrebleDb: Float = 0f

    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId == 0) return
        if (attachedSessionId == audioSessionId && equalizer != null) {
            applyGains(lastBassDb, lastMidDb, lastTrebleDb)
            return
        }
        release()
        runCatching {
            val eq = Equalizer(0, audioSessionId)
            eq.enabled = true
            equalizer = eq
            attachedSessionId = audioSessionId
            applyGains(lastBassDb, lastMidDb, lastTrebleDb)
        }
    }

    fun applyGains(bassDb: Float, midDb: Float, trebleDb: Float) {
        lastBassDb = bassDb
        lastMidDb = midDb
        lastTrebleDb = trebleDb
        val eq = equalizer ?: return
        runCatching {
            val numBands = eq.numberOfBands.toInt()
            if (numBands <= 0) return
            val range = eq.bandLevelRange
            val minMb = range[0].toFloat()
            val maxMb = range[1].toFloat()

            for (band in 0 until numBands) {
                val centerHz = eq.getCenterFreq(band.toShort()) / 1000
                val targetDb = when {
                    centerHz <= 320 -> bassDb
                    centerHz <= 2400 -> midDb
                    else -> trebleDb
                }
                val targetMb = (targetDb * 100f).coerceIn(minMb, maxMb).toInt().toShort()
                eq.setBandLevel(band.toShort(), targetMb)
            }
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        equalizer = null
        attachedSessionId = 0
    }
}
