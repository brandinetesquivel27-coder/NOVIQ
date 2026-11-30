package com.example.core.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Generates gentle synthesized audio chimes using Android's AudioTrack
 * (water-drop ripple, startup rhythmic "tan-tan-tan" triad, and dictation/wake cues).
 * Zero external audio assets needed.
 */
object NoviqAudioFeedback {

    private const val SAMPLE_RATE = 22_050

    suspend fun playGentleWaterDropChime() = withContext(Dispatchers.Default) {
        runCatching {
            val durationSec = 0.24
            val numSamples = (SAMPLE_RATE * durationSec).toInt()
            val pcm = ShortArray(numSamples)

            // Soft upward pitch sweep like a calm water droplet (520 Hz -> 880 Hz)
            var phase = 0.0
            for (i in 0 until numSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val progress = i.toDouble() / numSamples
                val freq = 520.0 + (360.0 * progress * progress)
                phase += (2.0 * PI * freq) / SAMPLE_RATE
                val attack = (t / 0.012).coerceIn(0.0, 1.0)
                val decay = exp(-t * 14.0)
                val sample = sin(phase) * attack * decay * 0.22
                pcm[i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }
            playPcmBuffer(pcm, 280L)
        }
    }

    /**
     * Rhythmic 3-beat startup sound ("tan - tan - tan") synchronized with the splash morph.
     */
    suspend fun playStartupRhythmicChime() = withContext(Dispatchers.Default) {
        runCatching {
            val totalSec = 0.56
            val numSamples = (SAMPLE_RATE * totalSec).toInt()
            val pcm = ShortArray(numSamples)

            // Three crisp warm marimba-like notes: C5 -> E5 -> G5
            val notes = listOf(
                Triple(0.00, 0.16, 523.25),
                Triple(0.15, 0.32, 659.25),
                Triple(0.30, 0.56, 783.99)
            )

            for (i in 0 until numSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                var mixed = 0.0
                for ((start, end, freq) in notes) {
                    if (t in start..end) {
                        val localT = t - start
                        val attack = (localT / 0.010).coerceIn(0.0, 1.0)
                        val decayRate = if (freq > 700.0) 8.5 else 15.0
                        val env = attack * exp(-localT * decayRate)
                        // Fundamental + gentle 2nd harmonic warmth
                        val wave = 0.78 * sin(2.0 * PI * freq * localT) +
                            0.22 * sin(2.0 * PI * (freq * 2.0) * localT) * exp(-localT * 22.0)
                        mixed += wave * env
                    }
                }
                val clamped = (mixed * 0.20).coerceIn(-0.95, 0.95)
                pcm[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
            }
            playPcmBuffer(pcm, 600L)
        }
    }

    /**
     * Crisp cue when starting/stopping voice dictation or waking "Hey Noviq".
     */
    suspend fun playDictationCue(starting: Boolean) = withContext(Dispatchers.Default) {
        runCatching {
            val durationSec = 0.16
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
                val decay = exp(-t * 18.0)
                val sample = sin(phase) * attack * decay * 0.18
                pcm[i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }
            playPcmBuffer(pcm, 190L)
        }
    }

    private suspend fun playPcmBuffer(pcm: ShortArray, holdMillis: Long) {
        val minBuffer = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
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
