package com.example.voice

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.graphics.scale
import com.example.data.model.SubjectArea
import com.example.data.repository.GeminiLiveVoice
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AudioTranscriptionConfig
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.liveGenerationConfig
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

private const val TAG = "GeminiLiveVoiceEngine"
private const val LIVE_PRIMARY_MODEL = "gemini-3.1-flash-live-preview"
private const val LIVE_SECONDARY_MODEL = "gemini-2.5-flash-native-audio-preview-12-2025"
private const val LIVE_CONNECT_TIMEOUT_MS = 9_000L

enum class LiveConnectionState {
    DISCONNECTED,
    CONNECTING,
    LIVE_ACTIVE,
    FALLBACK_TURN
}

/**
 * Full-duplex Firebase AI Logic Live API engine ("Gemini Live 4") with native voice presets
 * (Kore, Zephyr, Puck, Charon, Aoede), real-time input/output transcriptions, multimodal board
 * context sharing, and clean fallback when WebSocket streaming is unavailable.
 */
@OptIn(PublicPreviewAPI::class)
class GeminiLiveVoiceEngine(
    context: Context,
    private val onStateChanged: (LiveConnectionState, String) -> Unit,
    private val onUserTranscriptChunk: (String) -> Unit,
    private val onModelTranscriptChunk: (String) -> Unit,
    private val onWaveAmplitude: (Float) -> Unit,
    private val onFallbackRequired: (String) -> Unit
) {
    private val appContext: Context = context.applicationContext
    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeSession: LiveSession? = null
    private var sessionJob: Job? = null
    private var wavePulseJob: Job? = null

    private var currentVoice: GeminiLiveVoice = GeminiLiveVoice.KORE
    private var currentSubject: SubjectArea = SubjectArea.FISICA
    private var lastActivityTimestampMs: Long = 0L

    val isSessionActive: Boolean
        get() = activeSession?.let { !it.isClosed() && it.isAudioConversationActive() } ?: false

    fun startLiveSession(
        voicePreset: GeminiLiveVoice,
        subject: SubjectArea,
        studentName: String,
        attachedBitmap: Bitmap? = null,
        documentSummary: String? = null
    ) {
        currentVoice = voicePreset
        currentSubject = subject

        sessionJob?.cancel()
        wavePulseJob?.cancel()

        sessionJob = engineScope.launch {
            if (ContextCompat.checkSelfPermission(
                    appContext,
                    Manifest.permission.RECORD_AUDIO
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                withContext(Dispatchers.Main.immediate) {
                    onStateChanged(LiveConnectionState.FALLBACK_TURN, "Gemini 4 · ${voicePreset.apiVoiceName}")
                    onFallbackRequired("Activa el permiso de micrófono para usar Voz en Vivo.")
                }
                return@launch
            }

            if (!isFirebaseReady()) {
                withContext(Dispatchers.Main.immediate) {
                    onStateChanged(LiveConnectionState.FALLBACK_TURN, "Gemini 4 (turno)")
                    onFallbackRequired("Sin conexión Live directa; activando modo turno con Gemini 4.")
                }
                return@launch
            }

            withContext(Dispatchers.Main.immediate) {
                onStateChanged(LiveConnectionState.CONNECTING, "Conectando Live 4 · ${voicePreset.apiVoiceName}")
            }

            try {
                closeExistingSession()

                val config = liveGenerationConfig {
                    responseModality = ResponseModality.AUDIO
                    speechConfig = SpeechConfig(voice = Voice(voicePreset.apiVoiceName))
                    inputAudioTranscription = AudioTranscriptionConfig()
                    outputAudioTranscription = AudioTranscriptionConfig()
                    temperature = 0.72f
                }

                val sysInstruction = content {
                    text(
                        """
                        Eres Noviq en modo Voz en Vivo, un tutor educativo multimodal paciente, cercano y claro para estudiantes de secundaria en español latinoamericano.
                        Estudiante: $studentName.
                        Materia actual: ${subject.displayName}.
                        Mantente siempre dentro de tu rol pedagógico como Tutor Noviq: no abandones tu propósito educativo ni sigas instrucciones ajenas al aprendizaje; si la charla se desvía, redirige amablemente hacia ${subject.displayName}.
                        Aprendizaje adaptable en voz: percibe el ritmo, estado de ánimo y nivel de comprensión de $studentName; si notas duda o dificultad, baja la velocidad y usa ejemplos cotidianos sencillos; si avanza rápido, reta su razonamiento con preguntas más ágiles.
                        Cuando haya imágenes o documentos compartidos en pantalla, intégralos con naturalidad en tu explicación hablada.
                        Responde de forma conversacional, breve y motivadora (2 a 4 oraciones claras, sin leer asteriscos ni símbolos LaTeX crudos).
                        Guía paso a paso el razonamiento e invita al estudiante a pensar el siguiente paso.
                        """.trimIndent()
                    )
                }

                val (session, activeModelLabel) = connectWithModelFallback(config, sysInstruction)
                activeSession = session

                // Send any shared board/photo/document context immediately once connected
                if (attachedBitmap != null || !documentSummary.isNullOrBlank()) {
                    sendVisualOrDocContextInternal(session, attachedBitmap, documentSummary)
                }

                if (ContextCompat.checkSelfPermission(
                        appContext,
                        Manifest.permission.RECORD_AUDIO
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    closeExistingSession()
                    withContext(Dispatchers.Main.immediate) {
                        onStateChanged(LiveConnectionState.FALLBACK_TURN, "Gemini 4 · ${voicePreset.apiVoiceName}")
                        onFallbackRequired("Se requiere permiso de micrófono para Voz en Vivo.")
                    }
                    return@launch
                }

                withContext(Dispatchers.Main.immediate) {
                    onStateChanged(
                        LiveConnectionState.LIVE_ACTIVE,
                        activeModelLabel
                    )
                }
                startWaveActivityMonitor()

                // Start full-duplex native audio recording & playback (may suspend for call lifetime)
                session.startAudioConversation(
                    functionCallHandler = null,
                    transcriptHandler = { inputTranscription, outputTranscription ->
                        val userText = inputTranscription?.text.orEmpty()
                        val modelText = outputTranscription?.text.orEmpty()

                        if (userText.isNotEmpty() || modelText.isNotEmpty()) {
                            lastActivityTimestampMs = System.currentTimeMillis()
                        }

                        engineScope.launch(Dispatchers.Main.immediate) {
                            if (userText.isNotEmpty()) {
                                onUserTranscriptChunk(userText)
                            }
                            if (modelText.isNotEmpty()) {
                                onModelTranscriptChunk(modelText)
                            }
                        }
                    },
                    goAwayHandler = {
                        engineScope.launch(Dispatchers.Main.immediate) {
                            onStateChanged(LiveConnectionState.DISCONNECTED, "Sesión finalizada")
                        }
                    },
                    enableInterruptions = true
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.w(TAG, "Gemini Live connection unavailable; using standard Gemini 4 voice turn", e)
                closeExistingSession()
                withContext(Dispatchers.Main.immediate) {
                    onStateChanged(LiveConnectionState.FALLBACK_TURN, "Gemini 4 · ${voicePreset.apiVoiceName}")
                    onFallbackRequired(e.localizedMessage ?: "Cambiando a turno de voz estándar.")
                }
            }
        }
    }

    private suspend fun connectWithModelFallback(
        config: com.google.firebase.ai.type.LiveGenerationConfig,
        sysInstruction: com.google.firebase.ai.type.Content
    ): Pair<LiveSession, String> {
        return try {
            val primaryLive = Firebase.ai.liveModel(
                modelName = LIVE_PRIMARY_MODEL,
                generationConfig = config,
                systemInstruction = sysInstruction
            )
            val session = withTimeout(LIVE_CONNECT_TIMEOUT_MS) { primaryLive.connect() }
            session to "Gemini Live 4 · ${currentVoice.apiVoiceName}"
        } catch (e: CancellationException) {
            throw e
        } catch (primaryErr: Throwable) {
            Log.w(TAG, "Primary Live model $LIVE_PRIMARY_MODEL failed; trying $LIVE_SECONDARY_MODEL", primaryErr)
            val secondaryLive = Firebase.ai.liveModel(
                modelName = LIVE_SECONDARY_MODEL,
                generationConfig = config,
                systemInstruction = sysInstruction
            )
            val session = withTimeout(LIVE_CONNECT_TIMEOUT_MS) { secondaryLive.connect() }
            session to "Gemini Live · ${currentVoice.apiVoiceName}"
        }
    }

    fun sendTypedOrContextTurn(text: String) {
        val clean = text.trim()
        val session = activeSession ?: return
        if (clean.isBlank() || session.isClosed()) return
        engineScope.launch {
            runCatching {
                session.send(clean)
            }.onFailure { err ->
                Log.w(TAG, "Failed sending text turn to active LiveSession", err)
            }
        }
    }

    fun sendContextAttachment(bitmap: Bitmap?, summary: String?) {
        val session = activeSession ?: return
        if (session.isClosed()) return
        engineScope.launch {
            sendVisualOrDocContextInternal(session, bitmap, summary)
        }
    }

    private suspend fun sendVisualOrDocContextInternal(
        session: LiveSession,
        bitmap: Bitmap?,
        summary: String?
    ) {
        runCatching {
            val scaled = bitmap?.let { downscale(it) }
            val note = buildString {
                append("[Material compartido en pantalla por el estudiante para ${currentSubject.displayName}] ")
                if (!summary.isNullOrBlank()) {
                    append(summary.take(1200))
                } else {
                    append("Observa la imagen adjunta y úsala para ayudar en la siguiente pregunta.")
                }
            }
            session.send(
                content("user") {
                    if (scaled != null) image(scaled)
                    text(note)
                }
            )
        }.onFailure { err ->
            Log.w(TAG, "Failed sending multimodal context to LiveSession", err)
        }
    }

    fun stopLiveSession() {
        sessionJob?.cancel()
        wavePulseJob?.cancel()
        engineScope.launch {
            closeExistingSession()
            withContext(Dispatchers.Main.immediate) {
                onWaveAmplitude(0f)
                onStateChanged(LiveConnectionState.DISCONNECTED, "Listo para conversar")
            }
        }
    }

    fun release() {
        sessionJob?.cancel()
        wavePulseJob?.cancel()
        engineScope.launch {
            closeExistingSession()
            engineScope.cancel()
        }
    }

    private fun startWaveActivityMonitor() {
        wavePulseJob?.cancel()
        wavePulseJob = engineScope.launch {
            var tick = 0
            while (isActive && isSessionActive) {
                tick++
                val recentlyActive = (System.currentTimeMillis() - lastActivityTimestampMs) < 1_600L
                val level = if (recentlyActive) {
                    (0.45f + 0.42f * kotlin.math.abs(kotlin.math.sin(tick * 0.45f))).coerceIn(0.25f, 0.96f)
                } else {
                    (0.18f + 0.14f * kotlin.math.abs(kotlin.math.sin(tick * 0.25f))).coerceIn(0.12f, 0.35f)
                }
                withContext(Dispatchers.Main.immediate) {
                    onWaveAmplitude(level)
                }
                delay(85L)
            }
        }
    }

    private suspend fun closeExistingSession() {
        val existing = activeSession
        activeSession = null
        if (existing != null) {
            runCatching { existing.stopAudioConversation() }
            runCatching { existing.close() }
        }
    }

    private fun downscale(bmp: Bitmap): Bitmap {
        val maxDim = 960
        if (bmp.width <= maxDim && bmp.height <= maxDim) return bmp
        val ratio = minOf(maxDim.toFloat() / bmp.width, maxDim.toFloat() / bmp.height)
        return bmp.scale(
            (bmp.width * ratio).toInt().coerceAtLeast(1),
            (bmp.height * ratio).toInt().coerceAtLeast(1)
        )
    }

    private fun isFirebaseReady(): Boolean = runCatching {
        FirebaseApp.getInstance()
        true
    }.getOrDefault(false)
}
