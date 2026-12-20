package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight procedural PCM synthesizer mirroring the crisp tones from the web game
 * without bundling any external audio assets.
 */
class SoundEffectsPlayer {

    private enum class Wave { SINE, TRIANGLE, SAWTOOTH }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sampleRate = 22050

    fun playPickup(enabled: Boolean) {
        if (!enabled) return
        playToneAsync(freqHz = 320.0, durationMs = 60, wave = Wave.TRIANGLE, volume = 0.22f)
    }

    fun playPlace(enabled: Boolean) {
        if (!enabled) return
        playToneAsync(freqHz = 440.0, durationMs = 80, wave = Wave.SINE, volume = 0.26f)
    }

    fun playLineClear(enabled: Boolean, linesCleared: Int) {
        if (!enabled) return
        val baseFreq = 580.0 + linesCleared * 90.0
        scope.launch {
            playToneBlocking(freqHz = baseFreq, durationMs = 130, wave = Wave.TRIANGLE, volume = 0.28f)
            if (linesCleared >= 2) {
                playToneBlocking(freqHz = baseFreq * 1.25, durationMs = 140, wave = Wave.TRIANGLE, volume = 0.26f)
            }
            if (linesCleared >= 3) {
                playToneBlocking(freqHz = baseFreq * 1.5, durationMs = 190, wave = Wave.SINE, volume = 0.28f)
            }
        }
    }

    fun playGameOver(enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            playToneBlocking(freqHz = 260.0, durationMs = 160, wave = Wave.SAWTOOTH, volume = 0.16f)
            playToneBlocking(freqHz = 200.0, durationMs = 280, wave = Wave.SAWTOOTH, volume = 0.18f)
        }
    }

    fun playNewBest(enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            playToneBlocking(freqHz = 523.25, durationMs = 95, wave = Wave.TRIANGLE, volume = 0.22f)
            playToneBlocking(freqHz = 659.25, durationMs = 95, wave = Wave.TRIANGLE, volume = 0.22f)
            playToneBlocking(freqHz = 783.99, durationMs = 160, wave = Wave.SINE, volume = 0.26f)
        }
    }

    fun playLevelUp(enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            playToneBlocking(freqHz = 440.0, durationMs = 90, wave = Wave.TRIANGLE, volume = 0.24f)
            playToneBlocking(freqHz = 554.37, durationMs = 90, wave = Wave.TRIANGLE, volume = 0.24f)
            playToneBlocking(freqHz = 659.25, durationMs = 100, wave = Wave.TRIANGLE, volume = 0.26f)
            playToneBlocking(freqHz = 880.0, durationMs = 210, wave = Wave.SINE, volume = 0.28f)
        }
    }

    fun playHazardSpawn(enabled: Boolean) {
        if (!enabled) return
        playToneAsync(freqHz = 185.0, durationMs = 110, wave = Wave.SAWTOOTH, volume = 0.14f)
    }

    fun playThemeUnlock(enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            playToneBlocking(freqHz = 523.25, durationMs = 75, wave = Wave.TRIANGLE, volume = 0.24f)
            playToneBlocking(freqHz = 659.25, durationMs = 75, wave = Wave.TRIANGLE, volume = 0.24f)
            playToneBlocking(freqHz = 783.99, durationMs = 80, wave = Wave.TRIANGLE, volume = 0.26f)
            playToneBlocking(freqHz = 1046.50, durationMs = 190, wave = Wave.SINE, volume = 0.28f)
        }
    }

    private fun playToneAsync(
        freqHz: Double,
        durationMs: Int,
        wave: Wave,
        volume: Float
    ) {
        scope.launch {
            playToneBlocking(freqHz, durationMs, wave, volume)
        }
    }

    private fun playToneBlocking(
        freqHz: Double,
        durationMs: Int,
        wave: Wave,
        volume: Float
    ) {
        val sampleCount = (sampleRate * (durationMs / 1000.0)).toInt().coerceAtLeast(1)
        val pcm = ShortArray(sampleCount)

        for (i in 0 until sampleCount) {
            val t = i.toDouble() / sampleRate
            val progress = i.toDouble() / sampleCount
            val phase = (freqHz * t) % 1.0
            val rawSample = when (wave) {
                Wave.SINE -> sin(2.0 * PI * phase)
                Wave.TRIANGLE -> 2.0 * abs(2.0 * phase - 1.0) - 1.0
                Wave.SAWTOOTH -> 2.0 * phase - 1.0
            }
            // Fast attack + smooth exponential decay matching Web Audio exponentialRampToValueAtTime
            val attack = (i / (sampleRate * 0.004)).coerceAtMost(1.0)
            val decay = exp(-progress * 4.2)
            val envelope = attack * decay * volume
            val value = (rawSample * envelope * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            pcm[i] = value.toShort()
        }

        val bufferSizeBytes = pcm.size * 2
        var track: AudioTrack? = null
        try {
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSizeBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((durationMs + 25).toLong())
        } catch (_: Exception) {
            // AudioTrack may be unavailable in headless environments/tests
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Exception) {
                // Ignore release errors
            }
        }
    }

    fun release() {
        scope.cancel()
    }
}
