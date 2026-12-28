package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.repository.GeminiLiveVoice
import com.example.data.repository.StudyLanguage
import java.util.Locale
import java.util.UUID

private const val TAG = "VoiceTutorController"

enum class VoiceCallState(val label: String) {
    IDLE("Listo para conversar"),
    LISTENING("Escuchando…"),
    THINKING("Pensando…"),
    SPEAKING("Hablando…"),
    LIMIT_REACHED("Límite diario alcanzado"),
    ERROR("No se pudo escuchar")
}

data class SpanishVoiceOption(
    val id: String,
    val displayLabel: String,
    val localeTag: String
)

class VoiceTutorController(
    private val context: Context,
    private val onPartialTranscript: (String) -> Unit,
    private val onFinalTranscript: (String) -> Unit,
    private val onListeningStateChanged: (Boolean) -> Unit,
    private val onAmplitudeChanged: (Float) -> Unit,
    private val onSpeakingStarted: () -> Unit,
    private val onSpeakingFinished: () -> Unit,
    private val onSpeechError: (String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var isTtsReady = false
    private var speechRate: Float = 1.0f
    private var speechPitch: Float = 1.0f
    private var preferredVoiceName: String = ""
    private var activeStudyLanguage: StudyLanguage = StudyLanguage.ES_LATAM
    private var cachedSelectedVoice: android.speech.tts.Voice? = null
    private var cachedVoiceKey: String = ""
    private var geminiVoicePreset: GeminiLiveVoice = GeminiLiveVoice.KORE
    private var useGeminiTts: Boolean = true
    private val geminiTtsEngine: GeminiTtsEngine = GeminiTtsEngine(
        context = context.applicationContext,
        onStart = { onSpeakingStarted() },
        onDone = { onSpeakingFinished() },
        onFallbackNeeded = { cleanText -> speakWithLocalTts(cleanText) }
    )

    val isRecognitionAvailable: Boolean
        get() = runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)

    init {
        initTextToSpeech()
    }

    private fun initTextToSpeech() {
        runCatching {
            textToSpeech = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val tts = textToSpeech ?: return@TextToSpeech
                    runCatching {
                        val preferredLocales = listOf(
                            Locale.forLanguageTag("es-PE"),
                            Locale.forLanguageTag("es-419"),
                            Locale.forLanguageTag("es-MX"),
                            Locale.forLanguageTag("es-ES"),
                            Locale.forLanguageTag("es")
                        )
                        for (locale in preferredLocales) {
                            val res = tts.setLanguage(locale)
                            if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                                break
                            }
                        }
                        applyTtsVoiceSettings(tts)
                        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                mainHandler.post { onSpeakingStarted() }
                            }

                            override fun onDone(utteranceId: String?) {
                                mainHandler.post { onSpeakingFinished() }
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                mainHandler.post { onSpeakingFinished() }
                            }

                            override fun onError(utteranceId: String?, errorCode: Int) {
                                mainHandler.post { onSpeakingFinished() }
                            }
                        })
                        isTtsReady = true
                    }.onFailure { err ->
                        Log.w(TAG, "TextToSpeech configuration failed", err)
                        isTtsReady = false
                    }
                } else {
                    Log.w(TAG, "TextToSpeech initialization failed with status: $status")
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "TextToSpeech engine unavailable on this device", err)
            textToSpeech = null
            isTtsReady = false
        }
    }

    private fun applyTtsVoiceSettings(tts: TextToSpeech) {
        runCatching {
            tts.setSpeechRate(speechRate)
            tts.setPitch(speechPitch)
            val langLocales = when (activeStudyLanguage) {
                StudyLanguage.ES_LATAM -> listOf(
                    Locale.forLanguageTag("es-419"),
                    Locale.forLanguageTag("es-PE"),
                    Locale.forLanguageTag("es-MX"),
                    Locale.forLanguageTag("es-ES"),
                    Locale.forLanguageTag("es")
                )
                StudyLanguage.PT_BR -> listOf(
                    Locale.forLanguageTag("pt-BR"),
                    Locale.forLanguageTag("pt-PT"),
                    Locale.forLanguageTag("pt")
                )
                StudyLanguage.EN -> listOf(
                    Locale.forLanguageTag("en-US"),
                    Locale.forLanguageTag("en-GB"),
                    Locale.forLanguageTag("en")
                )
            }
            for (loc in langLocales) {
                val res = tts.setLanguage(loc)
                if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                    break
                }
            }
            val langPrefix = when (activeStudyLanguage) {
                StudyLanguage.ES_LATAM -> "es"
                StudyLanguage.PT_BR -> "pt"
                StudyLanguage.EN -> "en"
            }
            val cacheKey = "${activeStudyLanguage.name}:${preferredVoiceName.ifBlank { "__auto__" }}"
            val cached = cachedSelectedVoice
            if (cached != null && cachedVoiceKey == cacheKey) {
                runCatching { tts.voice = cached }
                return
            }
            val voices = runCatching { tts.voices }.getOrNull().orEmpty()
            val selected = if (preferredVoiceName.isNotBlank() && activeStudyLanguage == StudyLanguage.ES_LATAM) {
                voices.firstOrNull { it.name == preferredVoiceName }
            } else {
                voices
                    .filter { it.locale?.language?.equals(langPrefix, ignoreCase = true) == true }
                    .sortedWith(
                        compareByDescending<android.speech.tts.Voice> { !it.isNetworkConnectionRequired }
                            .thenByDescending { it.quality }
                    )
                    .firstOrNull()
            }
            if (selected != null) {
                cachedSelectedVoice = selected
                cachedVoiceKey = cacheKey
                runCatching { tts.voice = selected }
            }
        }
    }

    fun setStudyLanguage(language: StudyLanguage) {
        if (activeStudyLanguage != language) {
            activeStudyLanguage = language
            cachedSelectedVoice = null
            cachedVoiceKey = ""
            textToSpeech?.let { applyTtsVoiceSettings(it) }
        }
    }

    fun setSpeechRate(rate: Float) {
        speechRate = rate.coerceIn(0.8f, 1.25f)
        runCatching { textToSpeech?.setSpeechRate(speechRate) }
    }

    fun setGeminiVoicePreset(preset: GeminiLiveVoice, enabled: Boolean = true) {
        geminiVoicePreset = preset
        useGeminiTts = enabled
    }

    fun setVoiceConfig(rate: Float, pitch: Float, voiceName: String) {
        speechRate = rate.coerceIn(0.8f, 1.25f)
        speechPitch = pitch.coerceIn(0.75f, 1.25f)
        if (preferredVoiceName != voiceName) {
            cachedSelectedVoice = null
            cachedVoiceKey = ""
        }
        preferredVoiceName = voiceName
        textToSpeech?.let { applyTtsVoiceSettings(it) }
    }

    fun availableSpanishVoiceOptions(): List<SpanishVoiceOption> {
        val tts = textToSpeech ?: return emptyList()
        val spanishVoices = runCatching {
            tts.voices
                ?.filter { it.locale?.language?.equals("es", ignoreCase = true) == true }
                ?.distinctBy { it.name }
                ?.sortedWith(
                    compareBy<android.speech.tts.Voice> { it.locale?.country.orEmpty() }
                        .thenByDescending { !it.isNetworkConnectionRequired }
                        .thenBy { it.name }
                )
                .orEmpty()
        }.getOrDefault(emptyList())

        val regionCounts = mutableMapOf<String, Int>()
        return spanishVoices.map { voice ->
            val regionLabel = spanishRegionLabel(voice.locale)
            val nextIdx = (regionCounts[regionLabel] ?: 0) + 1
            regionCounts[regionLabel] = nextIdx
            val qualityBadge = if (!voice.isNetworkConnectionRequired) "Local" else "HD"
            SpanishVoiceOption(
                id = voice.name,
                displayLabel = "$regionLabel · Voz $nextIdx ($qualityBadge)",
                localeTag = voice.locale?.toLanguageTag().orEmpty()
            )
        }
    }

    fun availableSpanishVoices(): List<String> =
        availableSpanishVoiceOptions().map { it.id }

    private fun spanishRegionLabel(locale: Locale?): String {
        return when (locale?.country?.uppercase(Locale.US)) {
            "PE" -> "Español (Perú)"
            "MX" -> "Español (México)"
            "ES" -> "Español (España)"
            "AR" -> "Español (Argentina)"
            "CO" -> "Español (Colombia)"
            "CL" -> "Español (Chile)"
            "US" -> "Español (EE. UU.)"
            "419" -> "Español (Latinoamérica)"
            else -> "Español"
        }
    }

    fun speakSample(sampleText: String = "Hola, soy Noviq. Estoy listo para estudiar contigo paso a paso.") {
        speak(sampleText)
    }

    fun startListening() {
        mainHandler.post {
            stopSpeaking()
            if (!isRecognitionAvailable) {
                onSpeechError("El reconocimiento de voz del sistema no está disponible en este dispositivo. Puedes escribir abajo para conversar con voz.")
                return@post
            }

            try {
                speechRecognizer?.destroy()
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(object : RecognitionListener {
                        override fun onReadyForSpeech(params: Bundle?) {
                            onListeningStateChanged(true)
                        }

                        override fun onBeginningOfSpeech() {}

                        override fun onRmsChanged(rmsdB: Float) {
                            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.05f, 1f)
                            onAmplitudeChanged(normalized)
                        }

                        override fun onBufferReceived(buffer: ByteArray?) {}

                        override fun onEndOfSpeech() {
                            onAmplitudeChanged(0f)
                            onListeningStateChanged(false)
                        }

                        override fun onError(error: Int) {
                            onAmplitudeChanged(0f)
                            onListeningStateChanged(false)
                            val msg = when (error) {
                                SpeechRecognizer.ERROR_AUDIO -> "No se pudo capturar audio del micrófono."
                                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Falta permiso de micrófono para usar el modo de voz."
                                SpeechRecognizer.ERROR_NETWORK,
                                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Sin conexión para reconocer tu voz."
                                SpeechRecognizer.ERROR_NO_MATCH,
                                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No escuché tu pregunta con claridad. Toca el micrófono e intenta otra vez."
                                else -> "El micrófono se detuvo (código $error). Toca para reintentar."
                            }
                            onSpeechError(msg)
                        }

                        override fun onResults(results: Bundle?) {
                            onAmplitudeChanged(0f)
                            onListeningStateChanged(false)
                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            val transcript = matches?.firstOrNull()?.trim().orEmpty()
                            if (transcript.isNotBlank()) {
                                onFinalTranscript(transcript)
                            } else {
                                onSpeechError("No logré entenderte. Intenta hablar un poco más cerca del micrófono.")
                            }
                        }

                        override fun onPartialResults(partialResults: Bundle?) {
                            val partial = partialResults
                                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                ?.firstOrNull()
                                ?.trim()
                                .orEmpty()
                            if (partial.isNotBlank()) {
                                onPartialTranscript(partial)
                            }
                        }

                        override fun onEvent(eventType: Int, params: Bundle?) {}
                    })
                }

                val deviceLocale = Locale.getDefault()
                val speechLocaleTag = if (deviceLocale.language.equals("es", ignoreCase = true)) {
                    deviceLocale.toLanguageTag()
                } else {
                    "es-ES"
                }

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, speechLocaleTag)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "es")
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1000L)
                    putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
                }
                speechRecognizer?.startListening(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start SpeechRecognizer", e)
                onListeningStateChanged(false)
                onSpeechError("No se pudo iniciar el micrófono en este dispositivo.")
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
            } catch (_: Exception) {
            }
            onAmplitudeChanged(0f)
            onListeningStateChanged(false)
        }
    }

    fun speak(rawText: String) {
        val cleanText = cleanForSpeech(rawText)
        if (cleanText.isBlank()) {
            onSpeakingFinished()
            return
        }
        if (useGeminiTts && preferredVoiceName.isBlank()) {
            runCatching { textToSpeech?.stop() }
            geminiTtsEngine.speak(
                rawText = cleanText,
                voicePreset = geminiVoicePreset,
                speechRate = speechRate
            )
            return
        }
        speakWithLocalTts(cleanText)
    }

    private fun speakWithLocalTts(cleanText: String) {
        val tts = textToSpeech
        if (cleanText.isBlank() || !isTtsReady || tts == null) {
            onSpeakingFinished()
            return
        }
        val utteranceId = UUID.randomUUID().toString()
        applyTtsVoiceSettings(tts)
        val spoken = runCatching {
            tts.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        }.getOrDefault(TextToSpeech.ERROR)
        if (spoken == TextToSpeech.ERROR) {
            onSpeakingFinished()
        }
    }

    fun stopSpeaking() {
        geminiTtsEngine.stop()
        runCatching { textToSpeech?.stop() }
    }

    fun release() {
        geminiTtsEngine.release()
        mainHandler.post {
            runCatching {
                speechRecognizer?.destroy()
                speechRecognizer = null
            }
            runCatching {
                textToSpeech?.stop()
                textToSpeech?.shutdown()
                textToSpeech = null
            }
        }
    }

    private fun cleanForSpeech(text: String): String {
        return text
            .replace(Regex("\\*\\*|__|`|#"), "")
            .replace(Regex("\\$\\$?[^$]+\\$\\$?"), "fórmula matemática")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
