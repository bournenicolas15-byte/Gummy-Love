package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight procedural retro candy-arcade sound synthesizer using Android AudioTrack.
 * Generates cheerful pops, bouncy trampoline boings, and playful game-over melodies with zero assets.
 */
class ArcadeSoundPlayer {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    var enabled: Boolean = true

    fun playHeartCatch(combo: Int = 0) {
        if (!enabled) return
        val pitchShift = 1.0 + (combo.coerceAtMost(10) * 0.04)
        playToneAsync {
            synthesizeArpeggio(
                notesHz = listOf(587.33 * pitchShift, 880.0 * pitchShift),
                noteDurationSec = 0.065,
                volume = 0.35
            )
        }
    }

    fun playBounce() {
        if (!enabled) return
        playToneAsync {
            synthesizeSweep(
                startHz = 240.0,
                endHz = 620.0,
                durationSec = 0.14,
                volume = 0.32
            )
        }
    }

    fun playMenuTap() {
        if (!enabled) return
        playToneAsync {
            synthesizeSweep(
                startHz = 520.0,
                endHz = 780.0,
                durationSec = 0.055,
                volume = 0.25
            )
        }
    }

    fun playGameOver() {
        if (!enabled) return
        playToneAsync {
            synthesizeArpeggio(
                notesHz = listOf(440.0, 392.0, 349.23, 261.63),
                noteDurationSec = 0.11,
                volume = 0.34
            )
        }
    }

    fun release() {
        scope.cancel()
    }

    private fun playToneAsync(generator: () -> ShortArray) {
        scope.launch {
            runCatching {
                val samples = generator()
                val byteLength = samples.size * 2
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
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(byteLength.coerceAtLeast(1024))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(samples, 0, samples.size)
                track.play()
                val durationMs = (samples.size * 1000L) / sampleRate + 60L
                kotlinx.coroutines.delay(durationMs)
                track.stop()
                track.release()
            }
        }
    }

    private fun synthesizeSweep(
        startHz: Double,
        endHz: Double,
        durationSec: Double,
        volume: Double
    ): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = sin(PI * t) * exp(-1.8 * t)
            val sample = (sin(phase) * 0.8 + sin(phase * 2.0) * 0.2) * env * volume
            out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthesizeArpeggio(
        notesHz: List<Double>,
        noteDurationSec: Double,
        volume: Double
    ): ShortArray {
        val perNote = (sampleRate * noteDurationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(perNote * notesHz.size)
        notesHz.forEachIndexed { idx, freq ->
            val offset = idx * perNote
            for (i in 0 until perNote) {
                val t = i.toDouble() / perNote
                val phase = 2.0 * PI * freq * (i.toDouble() / sampleRate)
                val attack = (t / 0.08).coerceAtMost(1.0)
                val decay = exp(-3.5 * t)
                val sample = (sin(phase) * 0.75 + sin(phase * 2.0) * 0.25) * attack * decay * volume
                out[offset + i] = (sample * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }
        }
        return out
    }
}
