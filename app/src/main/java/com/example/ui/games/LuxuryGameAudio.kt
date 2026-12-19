package com.example.ui.games

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Pure code-generated luxury audio engine (zero copyrighted audio assets).
 * Synthesizes soft crystalline taps, satin whooshes, water splashes, chimes,
 * and calm ambient loops using PCM AudioTrack with graceful fallback.
 */
class LuxuryGameAudio {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var musicJob: Job? = null

    @Volatile
    var sfxEnabled: Boolean = true

    @Volatile
    var musicEnabled: Boolean = false
        private set

    fun setMusic(enabled: Boolean, theme: AmbientTheme) {
        musicEnabled = enabled
        musicJob?.cancel()
        musicJob = null
        if (!enabled) return

        val notes = when (theme) {
            AmbientTheme.OBSIDIAN_ARROWS -> doubleArrayOf(220.0, 261.63, 329.63, 392.0, 493.88, 329.63, 293.66, 220.0)
            AmbientTheme.MOUNTAIN_LAKE -> doubleArrayOf(196.0, 246.94, 293.66, 392.0, 440.0, 392.0, 293.66, 246.94)
        }
        musicJob = scope.launch {
            var idx = 0
            while (isActive && musicEnabled) {
                val freq = notes[idx % notes.size]
                idx++
                playSamples(generateSoftChime(freq, durationMs = 780, volume = 0.08f, harmonic = 0.16f))
                delay(if (theme == AmbientTheme.OBSIDIAN_ARROWS) 920L else 840L)
            }
        }
    }

    fun playTap() {
        if (!sfxEnabled) return
        scope.launch {
            playSamples(generateTone(freqStart = 540.0, freqEnd = 410.0, durationMs = 65, volume = 0.22f))
        }
    }

    fun playSlideEscape() {
        if (!sfxEnabled) return
        scope.launch {
            playSamples(generateTone(freqStart = 420.0, freqEnd = 960.0, durationMs = 170, volume = 0.19f))
            delay(40L)
            playSamples(generateSoftChime(freq = 784.0, durationMs = 200, volume = 0.16f, harmonic = 0.25f))
        }
    }

    fun playBump() {
        if (!sfxEnabled) return
        scope.launch {
            playSamples(generateTone(freqStart = 175.0, freqEnd = 82.0, durationMs = 150, volume = 0.28f))
        }
    }

    fun playRotate() {
        if (!sfxEnabled) return
        scope.launch {
            playSamples(generateTone(freqStart = 360.0, freqEnd = 520.0, durationMs = 95, volume = 0.18f))
        }
    }

    fun playUnlock() {
        if (!sfxEnabled) return
        scope.launch {
            playSamples(generateSoftChime(freq = 659.25, durationMs = 150, volume = 0.18f, harmonic = 0.3f))
            delay(75L)
            playSamples(generateSoftChime(freq = 987.77, durationMs = 220, volume = 0.20f, harmonic = 0.25f))
        }
    }

    fun playJump() {
        if (!sfxEnabled) return
        scope.launch {
            playSamples(generateTone(freqStart = 280.0, freqEnd = 620.0, durationMs = 115, volume = 0.18f))
        }
    }

    fun playSplash() {
        if (!sfxEnabled) return
        scope.launch {
            playSamples(generateSplash(durationMs = 220, volume = 0.22f))
        }
    }

    fun playPickup() {
        if (!sfxEnabled) return
        scope.launch {
            playSamples(generateSoftChime(freq = 880.0, durationMs = 140, volume = 0.17f, harmonic = 0.22f))
        }
    }

    fun playCoopGate() {
        if (!sfxEnabled) return
        scope.launch {
            playSamples(generateSoftChime(freq = 523.25, durationMs = 160, volume = 0.20f, harmonic = 0.3f))
            delay(90L)
            playSamples(generateSoftChime(freq = 659.25, durationMs = 190, volume = 0.20f, harmonic = 0.3f))
        }
    }

    fun playVictory() {
        if (!sfxEnabled) return
        scope.launch {
            val chord = doubleArrayOf(523.25, 659.25, 783.99, 1046.5)
            chord.forEach { f ->
                playSamples(generateSoftChime(freq = f, durationMs = 260, volume = 0.20f, harmonic = 0.22f))
                delay(110L)
            }
        }
    }

    fun playFail() {
        if (!sfxEnabled) return
        scope.launch {
            val notes = doubleArrayOf(311.13, 261.63, 207.65)
            notes.forEach { f ->
                playSamples(generateSoftChime(freq = f, durationMs = 240, volume = 0.18f, harmonic = 0.12f))
                delay(120L)
            }
        }
    }

    fun release() {
        musicEnabled = false
        musicJob?.cancel()
        musicJob = null
    }

    enum class AmbientTheme {
        OBSIDIAN_ARROWS,
        MOUNTAIN_LAKE
    }

    companion object {
        private const val SAMPLE_RATE = 22050

        private fun generateTone(freqStart: Double, freqEnd: Double, durationMs: Int, volume: Float): ShortArray {
            val count = (SAMPLE_RATE * durationMs / 1000).coerceAtLeast(1)
            val out = ShortArray(count)
            var phase = 0.0
            for (i in 0 until count) {
                val t = i.toDouble() / count
                val freq = freqStart + (freqEnd - freqStart) * t
                phase += 2.0 * PI * freq / SAMPLE_RATE
                val env = (1.0 - t) * (if (i < 160) i / 160.0 else 1.0)
                val sample = sin(phase) * env * volume
                out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            return out
        }

        private fun generateSoftChime(freq: Double, durationMs: Int, volume: Float, harmonic: Float): ShortArray {
            val count = (SAMPLE_RATE * durationMs / 1000).coerceAtLeast(1)
            val out = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / count
                val timeSec = i.toDouble() / SAMPLE_RATE
                val attack = (i / 280.0).coerceAtMost(1.0)
                val decay = exp(-t * 4.2)
                val wave = sin(2.0 * PI * freq * timeSec) + harmonic * sin(2.0 * PI * freq * 2.0 * timeSec)
                val sample = (wave / (1.0 + harmonic)) * attack * decay * volume
                out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            return out
        }

        private fun generateSplash(durationMs: Int, volume: Float): ShortArray {
            val count = (SAMPLE_RATE * durationMs / 1000).coerceAtLeast(1)
            val out = ShortArray(count)
            var seed = 0x5DEECE66DL
            var lp = 0.0
            for (i in 0 until count) {
                seed = (seed * 1103515245L + 12345L) and 0x7FFFFFFFL
                val white = ((seed / 0x7FFFFFFF.toDouble()) * 2.0) - 1.0
                lp = lp * 0.72 + white * 0.28
                val t = i.toDouble() / count
                val env = (1.0 - t) * exp(-t * 2.5)
                val sample = lp * env * volume
                out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            return out
        }

        private fun playSamples(pcm: ShortArray) {
            runCatching {
                val bufferBytes = pcm.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferBytes.coerceAtLeast(AudioTrack.getMinBufferSize(
                        SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
                    )))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep(((pcm.size * 1000L) / SAMPLE_RATE) + 35L)
                track.stop()
                track.release()
            }
        }
    }
}
