package com.example.core.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.repository.SoundPack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Generates synthesized audio chimes using Android's AudioTrack supporting Modern, Classical, and Relaxing sound packs.
 */
object NoviqAudioFeedback {

    private const val SAMPLE_RATE = 22_050

    suspend fun playGentleWaterDropChime(soundPack: SoundPack = SoundPack.MODERN) = withContext(Dispatchers.Default) {
        runCatching {
            val durationSec = when (soundPack) {
                SoundPack.MODERN -> 0.24
                SoundPack.CLASSICAL -> 0.32
                SoundPack.RELAXING -> 0.38
            }
            val numSamples = (SAMPLE_RATE * durationSec).toInt()
            val pcm = ShortArray(numSamples)

            val baseFreq = when (soundPack) {
                SoundPack.MODERN -> 520.0
                SoundPack.CLASSICAL -> 440.0
                SoundPack.RELAXING -> 329.63 // E4 soft pad
            }

            var phase = 0.0
            for (i in 0 until numSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val progress = i.toDouble() / numSamples
                val freq = baseFreq + (when (soundPack) {
                    SoundPack.MODERN -> 360.0 * progress * progress
                    SoundPack.CLASSICAL -> 220.0 * sin(progress * PI)
                    SoundPack.RELAXING -> 90.0 * sin(progress * PI * 0.5)
                })
                phase += (2.0 * PI * freq) / SAMPLE_RATE
                val attack = (t / 0.015).coerceIn(0.0, 1.0)
                val decay = exp(-t * when (soundPack) {
                    SoundPack.MODERN -> 14.0
                    SoundPack.CLASSICAL -> 10.0
                    SoundPack.RELAXING -> 7.5
                })
                val sample = sin(phase) * attack * decay * 0.20
                pcm[i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }
            playPcmBuffer(pcm, (durationSec * 1000).toLong())
        }
    }

    suspend fun playStartupRhythmicChime(soundPack: SoundPack = SoundPack.MODERN) = withContext(Dispatchers.Default) {
        runCatching {
            val totalSec = 0.60
            val numSamples = (SAMPLE_RATE * totalSec).toInt()
            val pcm = ShortArray(numSamples)

            val notes = when (soundPack) {
                SoundPack.MODERN -> listOf(
                    Triple(0.00, 0.16, 523.25), // C5
                    Triple(0.15, 0.32, 659.25), // E5
                    Triple(0.30, 0.60, 783.99)  // G5
                )
                SoundPack.CLASSICAL -> listOf(
                    Triple(0.00, 0.20, 440.00), // A4
                    Triple(0.18, 0.40, 554.37), // C#5
                    Triple(0.38, 0.60, 659.25)  // E5
                )
                SoundPack.RELAXING -> listOf(
                    Triple(0.00, 0.25, 329.63), // E4
                    Triple(0.22, 0.45, 392.00), // G4
                    Triple(0.42, 0.60, 493.88)  // B4
                )
            }

            for (i in 0 until numSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                var mixed = 0.0
                for ((start, end, freq) in notes) {
                    if (t in start..end) {
                        val localT = t - start
                        val attack = (localT / 0.012).coerceIn(0.0, 1.0)
                        val env = attack * exp(-localT * 11.0)
                        val wave = 0.80 * sin(2.0 * PI * freq * localT) +
                            0.20 * sin(2.0 * PI * (freq * 2.0) * localT) * exp(-localT * 18.0)
                        mixed += wave * env
                    }
                }
                val clamped = (mixed * 0.18).coerceIn(-0.95, 0.95)
                pcm[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
            }
            playPcmBuffer(pcm, 620L)
        }
    }

    suspend fun playDictationCue(starting: Boolean, soundPack: SoundPack = SoundPack.MODERN) = withContext(Dispatchers.Default) {
        runCatching {
            val durationSec = 0.18
            val numSamples = (SAMPLE_RATE * durationSec).toInt()
            val pcm = ShortArray(numSamples)
            val fStart = if (starting) 587.33 else 783.99
            val fEnd = if (starting) 880.00 else 523.25

            var phase = 0.0
            for (i in 0 until numSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val p = i.toDouble() / numSamples
                val freq = fStart + (fEnd - fStart) * p
                phase += (2.0 * PI * freq) / SAMPLE_RATE
                val attack = (t / 0.01).coerceIn(0.0, 1.0)
                val decay = exp(-t * 16.0)
                val sample = sin(phase) * attack * decay * 0.16
                pcm[i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }
            playPcmBuffer(pcm, 200L)
        }
    }

    suspend fun playPixelSparkTone() = withContext(Dispatchers.Default) {
        runCatching {
            val totalSec = 0.28
            val numSamples = (SAMPLE_RATE * totalSec).toInt()
            val pcm = ShortArray(numSamples)
            val notes = listOf(
                Triple(0.00, 0.14, 783.99), // G5
                Triple(0.11, 0.28, 1046.50) // C6
            )
            for (i in 0 until numSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                var mixed = 0.0
                for ((start, end, freq) in notes) {
                    if (t in start..end) {
                        val lt = t - start
                        val env = (lt / 0.008).coerceIn(0.0, 1.0) * exp(-lt * 16.0)
                        mixed += (0.82 * sin(2.0 * PI * freq * lt) + 0.18 * sin(2.0 * PI * freq * 1.5 * lt)) * env
                    }
                }
                pcm[i] = ((mixed * 0.16).coerceIn(-0.9, 0.9) * Short.MAX_VALUE).toInt().toShort()
            }
            playPcmBuffer(pcm, 290L)
        }
    }

    suspend fun playPageFlipCue() = withContext(Dispatchers.Default) {
        runCatching {
            val durationSec = 0.11
            val numSamples = (SAMPLE_RATE * durationSec).toInt()
            val pcm = ShortArray(numSamples)
            var phase = 0.0
            for (i in 0 until numSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val p = i.toDouble() / numSamples
                val freq = 360.0 + 260.0 * p
                phase += (2.0 * PI * freq) / SAMPLE_RATE
                val env = (t / 0.01).coerceIn(0.0, 1.0) * exp(-t * 24.0)
                pcm[i] = (sin(phase) * env * 0.12 * Short.MAX_VALUE).toInt().toShort()
            }
            playPcmBuffer(pcm, 120L)
        }
    }

    private suspend fun playPcmBuffer(pcm: ShortArray, holdMillis: Long) {
        val minBuffer = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuffer <= 0) return
        val bufferSize = maxOf(minBuffer, pcm.size * 2)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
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
            .setBufferSizeInBytes(bufferSize)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        track.write(pcm, 0, pcm.size)
        track.play()
        delay(holdMillis)
        track.stop()
        track.release()
    }
}
