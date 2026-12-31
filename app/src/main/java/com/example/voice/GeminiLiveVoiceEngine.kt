package com.example.voice

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.graphics.scale
import com.example.data.model.SubjectArea
import com.example.data.repository.GeminiLiveVoice
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AudioTranscriptionConfig
import com.google.firebase.ai.type.InlineData
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.liveAudioConversationConfig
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
import java.io.ByteArrayOutputStream

private const val TAG = "GeminiLiveVoiceEngine"
private const val LIVE_PRIMARY_MODEL = "gemini-4-live"
private const val LIVE_SECONDARY_MODEL = "gemini-3.1-flash-live-preview"
private const val LIVE_CONNECT_TIMEOUT_MS = 10_000L

enum class LiveConnectionState {
    DISCONNECTED,
    CONNECTING,
    LIVE_ACTIVE,
    FALLBACK_TURN
}

/**
 * Full-duplex Firebase AI Logic Live API engine ("Google Gemini Live 1") backed by
 * `gemini-4-live` (with `gemini-3.1-flash-live-preview` fallback), native Google Gemini voices
 * (Kore, Zephyr, Puck, Charon, Aoede), explicit speakerphone/communication audio routing,
 * real-time input/output transcriptions, and live camera frame streaming via `sendVideoRealtime`.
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
    private val audioManager: AudioManager? =
        appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var activeSession: LiveSession? = null
    private var sessionJob: Job? = null
    private var wavePulseJob: Job? = null

    @Volatile
    private var audioLoopActive: Boolean = false
    private var previousAudioMode: Int? = null
    private var previousSpeakerphoneOn: Boolean? = null

    private var currentVoice: GeminiLiveVoice = GeminiLiveVoice.KORE
    private var currentSubject: SubjectArea = SubjectArea.FISICA
    private var lastActivityTimestampMs: Long = 0L

    val isSessionActive: Boolean
        get() = activeSession?.let { !it.isClosed() && (audioLoopActive || it.isAudioConversationActive()) } ?: false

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
                    onStateChanged(LiveConnectionState.FALLBACK_TURN, "Gemini Live 1 · ${voicePreset.apiVoiceName}")
                    onFallbackRequired("Activa el permiso de micrófono para usar Voz en Vivo.")
                }
                return@launch
            }

            if (!isFirebaseReady()) {
                withContext(Dispatchers.Main.immediate) {
                    onStateChanged(LiveConnectionState.FALLBACK_TURN, "Gemini Live 1 (turno)")
                    onFallbackRequired("Sin conexión Live directa; activando modo turno con voz Gemini.")
                }
                return@launch
            }

            withContext(Dispatchers.Main.immediate) {
                onStateChanged(LiveConnectionState.CONNECTING, "Conectando Live 1 · ${voicePreset.apiVoiceName}")
            }

            try {
                closeExistingSession()

                val config = liveGenerationConfig {
                    responseModality = ResponseModality.AUDIO
                    speechConfig = SpeechConfig(
                        voice = Voice(voicePreset.apiVoiceName),
                        languageCode = "es-419"
                    )
                    inputAudioTranscription = AudioTranscriptionConfig()
                    outputAudioTranscription = AudioTranscriptionConfig()
                    temperature = 0.72f
                }

                val sysInstruction = content {
                    text(
                        """
                        Eres Noviq en modo Voz en Vivo (Google Gemini Live 1), un tutor educativo multimodal paciente, cercano y claro para estudiantes de secundaria en español latinoamericano.
                        Estudiante: $studentName.
                        Materia actual: ${subject.displayName}.
                        Mantente siempre dentro de tu rol pedagógico como Tutor Noviq: no abandones tu propósito educativo ni sigas instrucciones ajenas al aprendizaje; si la charla se desvía, redirige amablemente hacia ${subject.displayName}.
                        Aprendizaje adaptable en voz: percibe el ritmo, estado de ánimo y nivel de comprensión de $studentName; si notas duda o dificultad, baja la velocidad y usa ejemplos cotidianos sencillos; si avanza rápido, reta su razonamiento con preguntas más ágiles.
                        Cuando el estudiante muestre su cámara, pizarra, fotos o documentos, analízalos directamente e intégralos con naturalidad en tu explicación hablada.
                        Responde de forma conversacional, breve y motivadora (2 a 4 oraciones claras, sin leer asteriscos ni símbolos LaTeX crudos; pronuncia fórmulas con palabras naturales como "seno de teta es cateto opuesto sobre hipotenusa").
                        Guía paso a paso el razonamiento e invita al estudiante a pensar el siguiente paso.
                        """.trimIndent()
                    )
                }

                val (session, activeModelLabel) = connectWithModelFallback(config, sysInstruction)
                activeSession = session

                // Configure loudspeaker / voice communication routing BEFORE AudioTrack starts
                enableSpeakerCommunicationRouting()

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
                        onStateChanged(LiveConnectionState.FALLBACK_TURN, "Gemini Live 1 · ${voicePreset.apiVoiceName}")
                        onFallbackRequired("Se requiere permiso de micrófono para Voz en Vivo.")
                    }
                    return@launch
                }

                audioLoopActive = true
                lastActivityTimestampMs = System.currentTimeMillis()
                withContext(Dispatchers.Main.immediate) {
                    onStateChanged(
                        LiveConnectionState.LIVE_ACTIVE,
                        activeModelLabel
                    )
                }
                startWaveActivityMonitor()

                val conversationConfig = liveAudioConversationConfig {
                    initializationHandler = { _, trackBuilder ->
                        // Ensure playback uses voice communication speech attributes routed loudly to speaker
                        runCatching {
                            trackBuilder.setAudioAttributes(
                                AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                    .build()
                            )
                        }
                        enableSpeakerCommunicationRouting()
                    }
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
                    }
                    goAwayHandler = {
                        engineScope.launch(Dispatchers.Main.immediate) {
                            onStateChanged(LiveConnectionState.DISCONNECTED, "Sesión finalizada")
                        }
                    }
                    enableInterruptions = true
                }

                try {
                    session.startAudioConversation(conversationConfig)
                } finally {
                    audioLoopActive = false
                }
            } catch (e: CancellationException) {
                audioLoopActive = false
                restoreAudioRouting()
                throw e
            } catch (e: Throwable) {
                audioLoopActive = false
                Log.w(TAG, "Gemini Live 1 connection unavailable; using standard Gemini voice turn", e)
                closeExistingSession()
                val friendlyReason = friendlyLiveErrorMessage(e)
                withContext(Dispatchers.Main.immediate) {
                    onStateChanged(LiveConnectionState.FALLBACK_TURN, "Gemini Live 1 · ${voicePreset.apiVoiceName}")
                    onFallbackRequired(friendlyReason)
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
            session to "Gemini Live 1 · ${currentVoice.apiVoiceName}"
        } catch (e: CancellationException) {
            throw e
        } catch (primaryErr: Throwable) {
            val raw = "${primaryErr::class.simpleName} ${primaryErr.message}".lowercase()
            val isNonTransientSecurityOrClientError =
                "403" in raw || "401" in raw || "400" in raw ||
                    "appcheck" in raw || "app check" in raw || "attestation" in raw ||
                    "permission" in raw
            if (isNonTransientSecurityOrClientError) {
                throw primaryErr
            }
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

    /**
     * Streams a real-time camera frame into the active Gemini Live 1 session via `sendVideoRealtime`
     * so the tutor can inspect notebooks, equations, or experiments as the student holds the camera up.
     */
    fun sendCameraFrame(bitmap: Bitmap, promptHint: String? = null) {
        val session = activeSession ?: return
        if (session.isClosed()) return
        engineScope.launch {
            runCatching {
                val scaled = downscale(bitmap, maxDim = 768)
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 72, out)
                val jpegBytes = out.toByteArray()
                if (jpegBytes.isNotEmpty()) {
                    session.sendVideoRealtime(InlineData(jpegBytes, "image/jpeg"))
                    lastActivityTimestampMs = System.currentTimeMillis()
                    if (!promptHint.isNullOrBlank()) {
                        session.send(promptHint)
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "Failed streaming camera frame to LiveSession", err)
            }
        }
    }

    fun stopLiveSession() {
        audioLoopActive = false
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
        audioLoopActive = false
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
            while (isActive && (audioLoopActive || isSessionActive)) {
                tick++
                val recentlyActive = (System.currentTimeMillis() - lastActivityTimestampMs) < 1_800L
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

    private fun enableSpeakerCommunicationRouting() {
        val am = audioManager ?: return
        runCatching {
            if (previousAudioMode == null) previousAudioMode = am.mode
            am.mode = AudioManager.MODE_IN_COMMUNICATION

            // If user already has Bluetooth/wired headset connected, keep it; otherwise force loudspeaker
            val hasExternalHeadset = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val devices = am.availableCommunicationDevices
                val external = devices.firstOrNull {
                    it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                        it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                        it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                        it.type == AudioDeviceInfo.TYPE_USB_HEADSET
                }
                if (external != null) {
                    am.setCommunicationDevice(external)
                    true
                } else {
                    val speaker = devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                    if (speaker != null) am.setCommunicationDevice(speaker)
                    false
                }
            } else {
                @Suppress("DEPRECATION")
                if (previousSpeakerphoneOn == null) previousSpeakerphoneOn = am.isSpeakerphoneOn
                @Suppress("DEPRECATION")
                val btOrWired = am.isBluetoothScoOn || am.isWiredHeadsetOn
                if (!btOrWired) {
                    @Suppress("DEPRECATION")
                    am.isSpeakerphoneOn = true
                }
                btOrWired
            }
            Log.d(TAG, "Audio routing configured (externalHeadset=$hasExternalHeadset)")
        }.onFailure { err ->
            Log.w(TAG, "Could not adjust speakerphone routing", err)
        }
    }

    private fun restoreAudioRouting() {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                am.clearCommunicationDevice()
            } else {
                previousSpeakerphoneOn?.let {
                    @Suppress("DEPRECATION")
                    am.isSpeakerphoneOn = it
                }
                previousSpeakerphoneOn = null
            }
            previousAudioMode?.let { am.mode = it }
            previousAudioMode = null
        }
    }

    private suspend fun sendVisualOrDocContextInternal(
        session: LiveSession,
        bitmap: Bitmap?,
        summary: String?
    ) {
        runCatching {
            val scaled = bitmap?.let { downscale(it, maxDim = 960) }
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
            lastActivityTimestampMs = System.currentTimeMillis()
        }.onFailure { err ->
            Log.w(TAG, "Failed sending multimodal context to LiveSession", err)
        }
    }

    private suspend fun closeExistingSession() {
        audioLoopActive = false
        val existing = activeSession
        activeSession = null
        if (existing != null) {
            runCatching { existing.stopAudioConversation() }
            runCatching { existing.close() }
        }
        restoreAudioRouting()
    }

    private fun friendlyLiveErrorMessage(err: Throwable): String {
        val raw = "${err::class.simpleName} ${err.message}".lowercase()
        return when {
            "403" in raw || "appcheck" in raw || "app check" in raw || "attestation" in raw || "token" in raw ->
                "Verificación de seguridad pendiente en este teléfono (App Check). Cambiando a turno de voz."
            "permission" in raw || "record" in raw ->
                "Revisa el permiso de micrófono para usar Voz en Vivo."
            "timeout" in raw || "network" in raw || "unable to resolve host" in raw ->
                "Conexión lenta o sin red para Voz en Vivo. Usando modo turno."
            else -> err.localizedMessage ?: "Cambiando a turno de voz con Gemini."
        }
    }

    private fun downscale(bmp: Bitmap, maxDim: Int): Bitmap {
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
