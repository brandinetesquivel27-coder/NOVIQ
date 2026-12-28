package com.example.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.PlaybackParams
import android.os.Build
import android.util.Log
import com.example.data.repository.GeminiLiveVoice
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.Locale

private const val TTS_TAG = "GeminiTtsEngine"
private const val TTS_PRIMARY_MODEL = "gemini-3.8-flash-tts"
private const val TTS_FALLBACK_MODEL = "gemini-3.1-flash-tts-preview"
private const val TTS_REQUEST_TIMEOUT_MS = 18_000L
private const val DEFAULT_PCM_SAMPLE_RATE = 24_000
private const val MAX_TTS_CHARS = 950

/**
 * Generates and plays authentic Google Gemini prebuilt voices (Kore, Zephyr, Puck, Charon, Aoede)
 * via Firebase AI Logic TTS so Chat readout, Voice previews, and Live fallback share the exact
 * same vocal identity as Gemini Live.
 */
class GeminiTtsEngine(
    context: Context,
    private val onStart: () -> Unit = {},
    private val onDone: () -> Unit = {},
    private val onFallbackNeeded: (String) -> Unit = {}
) {
    private val appContext: Context = context.applicationContext
    private val audioManager: AudioManager? =
        appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var activeTrack: AudioTrack? = null
    private var playJob: Job? = null

    @Volatile
    var isSpeaking: Boolean = false
        private set

    fun speak(
        rawText: String,
        voicePreset: GeminiLiveVoice = GeminiLiveVoice.KORE,
        speechRate: Float = 1.0f
    ) {
        val cleanText = cleanTextForGeminiTts(rawText)
        if (cleanText.isBlank()) {
            notifyDone()
            return
        }
        stop()

        if (!isFirebaseReady()) {
            onFallbackNeeded(cleanText)
            return
        }

        playJob = scope.launch {
            try {
                val audioPart = synthesizeWithFailover(cleanText, voicePreset)
                if (audioPart == null || audioPart.inlineData.isEmpty()) {
                    withContext(Dispatchers.Main.immediate) {
                        onFallbackNeeded(cleanText)
                    }
                    return@launch
                }

                val sampleRate = parseSampleRateFromMime(audioPart.mimeType)
                val pcmBytes = stripWavHeaderIfPresent(audioPart.inlineData)
                if (pcmBytes.isEmpty()) {
                    withContext(Dispatchers.Main.immediate) {
                        onFallbackNeeded(cleanText)
                    }
                    return@launch
                }

                playPcmAudio(
                    pcmBytes = pcmBytes,
                    sampleRate = sampleRate,
                    speechRate = speechRate.coerceIn(0.75f, 1.45f)
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.w(TTS_TAG, "Gemini TTS failed; delegating to local TTS fallback", e)
                withContext(Dispatchers.Main.immediate) {
                    isSpeaking = false
                    onFallbackNeeded(cleanText)
                }
            }
        }
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
        releaseActiveTrack()
        if (isSpeaking) {
            isSpeaking = false
            scope.launch(Dispatchers.Main.immediate) {
                onDone()
            }
        }
    }

    fun release() {
        playJob?.cancel()
        playJob = null
        releaseActiveTrack()
        isSpeaking = false
        scope.cancel()
    }

    @OptIn(PublicPreviewAPI::class)
    private suspend fun synthesizeWithFailover(
        text: String,
        voicePreset: GeminiLiveVoice
    ): InlineDataPart? {
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.AUDIO)
            speechConfig = SpeechConfig(
                voice = Voice(voicePreset.apiVoiceName),
                languageCode = "es-419"
            )
            temperature = 0.4f
        }
        val prompt = "Lee exactamente en español latinoamericano natural, con ritmo claro y cálido de tutor educativo, sin añadir comentarios extra: $text"
        val models = listOf(TTS_PRIMARY_MODEL, TTS_FALLBACK_MODEL)
        var lastError: Throwable? = null
        for (modelName in models) {
            try {
                val model = Firebase.ai.generativeModel(
                    modelName = modelName,
                    generationConfig = config
                )
                val response = withTimeout(TTS_REQUEST_TIMEOUT_MS) {
                    model.generateContent(prompt)
                }
                val inlinePart = response.candidates
                    .firstOrNull()
                    ?.content
                    ?.parts
                    ?.filterIsInstance<InlineDataPart>()
                    ?.firstOrNull { it.mimeType.startsWith("audio/", ignoreCase = true) }
                if (inlinePart != null && inlinePart.inlineData.isNotEmpty()) {
                    return inlinePart
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.w(TTS_TAG, "TTS model $modelName failed", e)
                lastError = e
            }
        }
        if (lastError != null) throw lastError
        return null
    }

    private suspend fun playPcmAudio(
        pcmBytes: ByteArray,
        sampleRate: Int,
        speechRate: Float
    ) {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(sampleRate / 2)

        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        val track = AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(format)
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        activeTrack = track

        // Ensure speaker volume isn't stuck on earpiece mode if coming from a previous Live call
        runCatching {
            if (audioManager?.mode == AudioManager.MODE_IN_COMMUNICATION) {
                audioManager.mode = AudioManager.MODE_NORMAL
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && kotlin.math.abs(speechRate - 1.0f) > 0.03f) {
            runCatching {
                val params = PlaybackParams().setSpeed(speechRate)
                track.playbackParams = params
            }
        }

        try {
            track.play()
            isSpeaking = true
            withContext(Dispatchers.Main.immediate) { onStart() }

            var offset = 0
            val chunkSize = 4096
            while (scope.isActive && offset < pcmBytes.size) {
                val currentTrack = activeTrack ?: break
                val toWrite = minOf(chunkSize, pcmBytes.size - offset)
                val written = currentTrack.write(pcmBytes, offset, toWrite)
                if (written <= 0) break
                offset += written
            }

            val totalFrames = pcmBytes.size / 2
            val effectiveDurationMs = ((totalFrames * 1000L) / sampleRate / speechRate).toLong()
            val waitedStart = System.currentTimeMillis()
            while (scope.isActive && activeTrack != null) {
                val headFrames = runCatching { activeTrack?.playbackHeadPosition ?: totalFrames }.getOrDefault(totalFrames)
                if (headFrames >= totalFrames - 240) break
                if (System.currentTimeMillis() - waitedStart > effectiveDurationMs + 1_200L) break
                delay(40L)
            }
        } finally {
            releaseActiveTrack()
            isSpeaking = false
            withContext(Dispatchers.Main.immediate) { onDone() }
        }
    }

    private fun releaseActiveTrack() {
        val track = activeTrack
        activeTrack = null
        if (track != null) {
            runCatching { track.pause() }
            runCatching { track.flush() }
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }

    private fun parseSampleRateFromMime(mimeType: String): Int {
        val match = Regex("rate=(\\d{4,6})", RegexOption.IGNORE_CASE).find(mimeType)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(8_000, 48_000)
            ?: DEFAULT_PCM_SAMPLE_RATE
    }

    private fun stripWavHeaderIfPresent(bytes: ByteArray): ByteArray {
        if (bytes.size > 44 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte()
        ) {
            // Scan for "data" subchunk to avoid assuming fixed 44-byte header
            var idx = 12
            while (idx + 8 <= bytes.size) {
                val isData = bytes[idx] == 'd'.code.toByte() &&
                    bytes[idx + 1] == 'a'.code.toByte() &&
                    bytes[idx + 2] == 't'.code.toByte() &&
                    bytes[idx + 3] == 'a'.code.toByte()
                if (isData) {
                    val dataStart = idx + 8
                    return if (dataStart < bytes.size) bytes.copyOfRange(dataStart, bytes.size) else ByteArray(0)
                }
                val chunkSize = ((bytes[idx + 4].toInt() and 0xFF)) or
                    ((bytes[idx + 5].toInt() and 0xFF) shl 8) or
                    ((bytes[idx + 6].toInt() and 0xFF) shl 16) or
                    ((bytes[idx + 7].toInt() and 0xFF) shl 24)
                if (chunkSize <= 0 || idx + 8 + chunkSize > bytes.size) break
                idx += 8 + chunkSize
            }
            return bytes.copyOfRange(44, bytes.size)
        }
        return bytes
    }

    private fun cleanTextForGeminiTts(text: String): String {
        val cleaned = text
            .replace(Regex("```[\\s\\S]*?```"), " ")
            .replace(Regex("\\*\\*|__|`|#"), "")
            .replace(Regex("\\$\\$?[^$]+\\$\\$?"), "fórmula matemática")
            .replace(Regex("\\[([^]]+)]\\([^)]+\\)"), "$1")
            .replace(Regex("\\s+"), " ")
            .trim()
        return if (cleaned.length <= MAX_TTS_CHARS) {
            cleaned
        } else {
            cleaned.take(MAX_TTS_CHARS).substringBeforeLast('.').ifBlank { cleaned.take(MAX_TTS_CHARS) }
        }
    }

    private fun notifyDone() {
        isSpeaking = false
        scope.launch(Dispatchers.Main.immediate) { onDone() }
    }

    private fun isFirebaseReady(): Boolean = runCatching {
        FirebaseApp.getInstance()
        true
    }.getOrDefault(false)

    companion object {
        fun labelFor(locale: Locale = Locale.forLanguageTag("es-419")): String =
            if (locale.language.equals("es", ignoreCase = true)) "Google Gemini TTS" else "Gemini TTS"
    }
}
