package com.example.core.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Generates a gentle, low-volume synthesized water-drop chime using Android's AudioTrack
 * when optional response ripple sound feedback is enabled. Zero external audio assets needed.
 */
object NoviqAudioFeedback {

    suspend fun playGentleWaterDropChime() = withContext(Dispatchers.Default) {
        runCatching {
            val sampleRate = 22_050
            val durationSec = 0.24
            val numSamples = (sampleRate * durationSec).toInt()
            val pcm = ShortArray(numSamples)

            // Soft upward pitch sweep like a calm water droplet (520 Hz -> 880 Hz)
            var phase = 0.0
            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val progress = i.toDouble() / numSamples
                val freq = 520.0 + (360.0 * progress * progress)
                phase += (2.0 * PI * freq) / sampleRate
                val attack = (t / 0.012).coerceIn(0.0, 1.0)
                val decay = exp(-t * 14.0)
                val sample = sin(phase) * attack * decay * 0.22
                pcm[i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }

            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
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
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            kotlinx.coroutines.delay(280L)
            track.stop()
            track.release()
        }
    }
}
