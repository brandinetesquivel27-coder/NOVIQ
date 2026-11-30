package com.example.voice

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.core.audio.NoviqAudioFeedback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.Normalizer

private const val TAG = "HeyNoviqWakeService"

/**
 * Matches spoken wake phrases for "Hey Noviq", including common Spanish/English
 * phonetic ASR transcriptions so detection works reliably across devices.
 */
object HeyNoviqHotwordMatcher {

    private val wakePhrases = listOf(
        "hey noviq",
        "hey novic",
        "hey novik",
        "hey nobik",
        "hey nobiq",
        "hey novick",
        "oye noviq",
        "oye novic",
        "oye novik",
        "ok noviq",
        "ok novic",
        "hola noviq"
    )

    fun matches(rawTranscript: String): Boolean {
        if (rawTranscript.isBlank()) return false
        val normalized = Normalizer.normalize(rawTranscript.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return wakePhrases.any { phrase -> normalized.contains(phrase) }
    }
}

/**
 * Shared reactive coordination between the wake service and the Compose UI.
 */
object HeyNoviqWakeState {
    const val EXTRA_OPEN_VOICE_WAKE = "com.example.EXTRA_OPEN_VOICE_WAKE"
    const val EXTRA_WAKE_TIMESTAMP = "com.example.EXTRA_WAKE_TIMESTAMP"

    private val _isServiceRunning = MutableStateFlow(false)
    val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

    private val _isInAppMicBusy = MutableStateFlow(false)
    val isInAppMicBusy: StateFlow<Boolean> = _isInAppMicBusy.asStateFlow()

    private val _wakeTriggerFlow = MutableSharedFlow<Long>(extraBufferCapacity = 4)
    val wakeTriggerFlow: SharedFlow<Long> = _wakeTriggerFlow.asSharedFlow()

    fun setServiceRunning(running: Boolean) {
        _isServiceRunning.value = running
    }

    fun setInAppMicBusy(busy: Boolean) {
        _isInAppMicBusy.value = busy
    }

    fun emitWakeSignal(timestamp: Long = System.currentTimeMillis()) {
        _wakeTriggerFlow.tryEmit(timestamp)
    }
}

/**
 * Voice Match service for "Hey Noviq":
 * Activates when invoked by voice or hands-free command.
 * Crucially, if no voice is detected (silence, speech timeout, or no match),
 * it shuts down automatically to prevent background battery drain.
 */
class HeyNoviqWakeService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    private var isStopping = false
    private var lastWakeMillis = 0L

    // Automatically shut down after 7 seconds if no voice activity is detected
    private val silenceWatchdogRunnable = Runnable {
        Log.d(TAG, "No voice detected within listening window - shutting off wake service")
        stopGracefully()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannels()
        HeyNoviqWakeState.setServiceRunning(true)

        serviceScope.launch {
            HeyNoviqWakeState.isInAppMicBusy.collect { busy ->
                if (busy) {
                    stopGracefully()
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopGracefully()
            return START_NOT_STICKY
        }

        val hasMic = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic || !SpeechRecognizer.isRecognitionAvailable(this)) {
            stopGracefully()
            return START_NOT_STICKY
        }

        val foregroundNotif = buildForegroundNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                FOREGROUND_NOTIFICATION_ID,
                foregroundNotif,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(FOREGROUND_NOTIFICATION_ID, foregroundNotif)
        }

        if (!HeyNoviqWakeState.isInAppMicBusy.value) {
            startHotwordCycle()
        } else {
            stopGracefully()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        isStopping = true
        mainHandler.removeCallbacks(silenceWatchdogRunnable)
        destroyRecognizer()
        HeyNoviqWakeState.setServiceRunning(false)
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun stopGracefully() {
        if (isStopping) return
        isStopping = true
        mainHandler.removeCallbacks(silenceWatchdogRunnable)
        destroyRecognizer()
        HeyNoviqWakeState.setServiceRunning(false)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun destroyRecognizer() {
        isListening = false
        runCatching {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }

    private fun startHotwordCycle() {
        if (isStopping || isListening || HeyNoviqWakeState.isInAppMicBusy.value) return
        val hasMic = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) {
            stopGracefully()
            return
        }

        try {
            if (speechRecognizer == null) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
                    setRecognitionListener(hotwordListener)
                }
            }
            val recognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-419")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            isListening = true
            speechRecognizer?.startListening(recognizerIntent)

            // Start safety watchdog: shuts down if no voice detected within 7 seconds
            mainHandler.removeCallbacks(silenceWatchdogRunnable)
            mainHandler.postDelayed(silenceWatchdogRunnable, 7000L)
        } catch (e: Exception) {
            Log.w(TAG, "Hotword listener start error", e)
            stopGracefully()
        }
    }

    private val hotwordListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}

        override fun onBeginningOfSpeech() {
            // Voice was detected: cancel the silence watchdog
            mainHandler.removeCallbacks(silenceWatchdogRunnable)
        }

        override fun onRmsChanged(rmsdB: Float) {
            if (rmsdB > 2.0f) {
                // Audio energy detected
                mainHandler.removeCallbacks(silenceWatchdogRunnable)
            }
        }

        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {
            isListening = false
            mainHandler.removeCallbacks(silenceWatchdogRunnable)
        }

        override fun onError(error: Int) {
            isListening = false
            mainHandler.removeCallbacks(silenceWatchdogRunnable)
            // Any speech error, timeout, or no match shuts off automatically
            Log.d(TAG, "SpeechRecognizer error ($error) - shutting off wake service")
            stopGracefully()
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            if (matches.any { HeyNoviqHotwordMatcher.matches(it) }) {
                handleHotwordDetected()
            }
        }

        override fun onResults(results: Bundle?) {
            isListening = false
            mainHandler.removeCallbacks(silenceWatchdogRunnable)
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            if (matches.any { HeyNoviqHotwordMatcher.matches(it) }) {
                handleHotwordDetected()
            } else {
                // Spoke something other than the command or no match -> shut down immediately!
                Log.d(TAG, "No wake match in results - shutting off wake service")
                stopGracefully()
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    private fun handleHotwordDetected() {
        val now = System.currentTimeMillis()
        if (now - lastWakeMillis < 2500L) {
            stopGracefully()
            return
        }
        lastWakeMillis = now

        isListening = false
        mainHandler.removeCallbacks(silenceWatchdogRunnable)
        runCatching { speechRecognizer?.cancel() }

        serviceScope.launch { NoviqAudioFeedback.playDictationCue(starting = true) }
        HeyNoviqWakeState.emitWakeSignal(now)
        launchVoiceWakeExperience(now)

        // Shut down the background service as app is now taking over
        stopGracefully()
    }

    private fun launchVoiceWakeExperience(timestamp: Long) {
        val wakeIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(HeyNoviqWakeState.EXTRA_OPEN_VOICE_WAKE, true)
            putExtra(HeyNoviqWakeState.EXTRA_WAKE_TIMESTAMP, timestamp)
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            WAKE_REQUEST_CODE,
            wakeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canPostNotif = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

        if (canPostNotif) {
            val wakeNotification = NotificationCompat.Builder(this, WAKE_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_noviq_fg_white)
                .setContentTitle("«Hey Noviq» activado")
                .setContentText("Toca para hablar con tu asistente de voz en vivo.")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()

            runCatching {
                NotificationManagerCompat.from(this).notify(WAKE_NOTIFICATION_ID, wakeNotification)
            }
        }

        runCatching { startActivity(wakeIntent) }
    }

    private fun buildForegroundNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            FOREGROUND_REQUEST_CODE,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, HeyNoviqWakeService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            STOP_REQUEST_CODE,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, SERVICE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_noviq_fg_white)
            .setContentTitle("Hey Noviq")
            .setContentText("Detectando voz para «Hey Noviq» (se apaga si no hay voz)")
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .addAction(0, "Apagar", stopPendingIntent)
            .build()
    }

    private fun ensureChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(SERVICE_CHANNEL_ID) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        SERVICE_CHANNEL_ID,
                        "Detección de «Hey Noviq»",
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        description = "Detección inteligente de voz para «Hey Noviq» que se apaga automáticamente en silencio."
                    }
                )
            }
            if (manager.getNotificationChannel(WAKE_CHANNEL_ID) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        WAKE_CHANNEL_ID,
                        "Activación por voz «Hey Noviq»",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Abre el asistente de voz de Noviq cuando dices «Hey Noviq»."
                    }
                )
            }
        }
    }

    companion object {
        private const val SERVICE_CHANNEL_ID = "noviq_hey_noviq_listener"
        private const val WAKE_CHANNEL_ID = "noviq_hey_noviq_wake"
        private const val FOREGROUND_NOTIFICATION_ID = 1609
        private const val WAKE_NOTIFICATION_ID = 1610
        private const val FOREGROUND_REQUEST_CODE = 21
        private const val WAKE_REQUEST_CODE = 22
        private const val STOP_REQUEST_CODE = 23
        private const val ACTION_STOP = "com.example.voice.ACTION_STOP_HEY_NOVIQ"

        fun startIfPermitted(context: Context): Boolean {
            val hasMic = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasMic || !SpeechRecognizer.isRecognitionAvailable(context)) return false
            return runCatching {
                val intent = Intent(context, HeyNoviqWakeService::class.java)
                ContextCompat.startForegroundService(context, intent)
                true
            }.getOrDefault(false)
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, HeyNoviqWakeService::class.java))
            }
        }
    }
}
