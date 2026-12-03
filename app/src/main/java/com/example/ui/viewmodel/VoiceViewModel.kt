package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.DailyUsage
import com.example.data.model.MessageSender
import com.example.data.model.PedagogicalMode
import com.example.data.model.QuotaUsageMode
import com.example.data.model.StudyMessage
import com.example.data.model.SubjectArea
import com.example.data.model.UserProfile
import com.example.data.remote.TutorGateway
import com.example.data.remote.TutorRequest
import com.example.data.repository.ProgressRepository
import com.example.data.repository.QuotaExceededException
import com.example.data.repository.QuotaRepository
import com.example.data.repository.StudySessionRepository
import com.example.voice.LiveConnectionState
import com.example.voice.VoiceCallState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "VoiceViewModel"

data class VoiceTurnItem(
    val sender: MessageSender,
    val text: String
)

class VoiceViewModel(
    private val sessionRepository: StudySessionRepository,
    private val quotaRepository: QuotaRepository,
    private val progressRepository: ProgressRepository,
    private val tutorGateway: TutorGateway,
    private val currentUserId: String,
    private val initialDisplayName: String
) : ViewModel() {

    private val _callState = MutableStateFlow(VoiceCallState.IDLE)
    val callState: StateFlow<VoiceCallState> = _callState.asStateFlow()

    private val _liveConnectionState = MutableStateFlow(LiveConnectionState.DISCONNECTED)
    val liveConnectionState: StateFlow<LiveConnectionState> = _liveConnectionState.asStateFlow()

    private val _liveEngineBadge = MutableStateFlow("Gemini Live 4")
    val liveEngineBadge: StateFlow<String> = _liveEngineBadge.asStateFlow()

    private val _selectedSubject = MutableStateFlow(SubjectArea.FISICA)
    val selectedSubject: StateFlow<SubjectArea> = _selectedSubject.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _turns = MutableStateFlow<List<VoiceTurnItem>>(emptyList())
    val turns: StateFlow<List<VoiceTurnItem>> = _turns.asStateFlow()

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _attachedImage = MutableStateFlow<Bitmap?>(null)
    val attachedImage: StateFlow<Bitmap?> = _attachedImage.asStateFlow()

    private val _attachedContextLabel = MutableStateFlow<String?>(null)
    val attachedContextLabel: StateFlow<String?> = _attachedContextLabel.asStateFlow()

    private val _attachedDocumentSummary = MutableStateFlow<String?>(null)
    val attachedDocumentSummary: StateFlow<String?> = _attachedDocumentSummary.asStateFlow()

    private val _isScreenShareActive = MutableStateFlow(false)
    val isScreenShareActive: StateFlow<Boolean> = _isScreenShareActive.asStateFlow()

    private var activeLiveTurnRecordedQuota = false

    val currentStudentDisplayName: String
        get() = userProfile.value?.displayName?.takeIf { it.isNotBlank() } ?: initialDisplayName

    private val userProfile: StateFlow<UserProfile?> = sessionRepository.observeUserProfile(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = null
        )

    val todayUsage: StateFlow<DailyUsage> = quotaRepository.observeTodayUsage(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(DailyUsage(userId = currentUserId, dateKey = quotaRepository.todayDateKey(), weekKey = quotaRepository.currentWeekKey()))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = DailyUsage(userId = currentUserId, dateKey = quotaRepository.todayDateKey(), weekKey = quotaRepository.currentWeekKey())
        )

    fun selectSubject(subject: SubjectArea) {
        _selectedSubject.value = subject
    }

    fun onLiveStateChanged(state: LiveConnectionState, badgeText: String) {
        _liveConnectionState.value = state
        _liveEngineBadge.value = badgeText
        when (state) {
            LiveConnectionState.CONNECTING -> {
                _statusMessage.value = null
                _callState.value = VoiceCallState.THINKING
            }
            LiveConnectionState.LIVE_ACTIVE -> {
                _statusMessage.value = null
                _callState.value = VoiceCallState.LISTENING
                activeLiveTurnRecordedQuota = false
            }
            LiveConnectionState.DISCONNECTED -> {
                _amplitude.value = 0f
                if (_callState.value != VoiceCallState.LIMIT_REACHED && _callState.value != VoiceCallState.ERROR) {
                    _callState.value = VoiceCallState.IDLE
                }
            }
            LiveConnectionState.FALLBACK_TURN -> Unit
        }
    }

    fun onLiveUserTranscriptChunk(chunk: String) {
        if (chunk.isBlank()) return
        _statusMessage.value = null
        _callState.value = VoiceCallState.LISTENING
        activeLiveTurnRecordedQuota = false

        val current = _turns.value
        val last = current.lastOrNull()
        val updated = if (last != null && last.sender == MessageSender.USER) {
            current.dropLast(1) + last.copy(text = mergeTranscriptText(last.text, chunk))
        } else {
            current + VoiceTurnItem(MessageSender.USER, chunk.trim())
        }
        _turns.value = updated
        _partialTranscript.value = updated.lastOrNull { it.sender == MessageSender.USER }?.text.orEmpty()
    }

    fun onLiveModelTranscriptChunk(chunk: String) {
        if (chunk.isBlank()) return
        _partialTranscript.value = ""
        _callState.value = VoiceCallState.SPEAKING

        val current = _turns.value
        val last = current.lastOrNull()
        _turns.value = if (last != null && last.sender == MessageSender.TUTOR) {
            current.dropLast(1) + last.copy(text = mergeTranscriptText(last.text, chunk))
        } else {
            current + VoiceTurnItem(MessageSender.TUTOR, chunk.trim())
        }

        if (!activeLiveTurnRecordedQuota) {
            activeLiveTurnRecordedQuota = true
            viewModelScope.launch {
                quotaRepository.consumeVoiceTurn(currentUserId, QuotaUsageMode.VOICE).onFailure { err ->
                    if (err is QuotaExceededException) {
                        _callState.value = VoiceCallState.LIMIT_REACHED
                        _statusMessage.value = err.message
                    }
                }
                progressRepository.recordStudyActivity(
                    userId = currentUserId,
                    subject = _selectedSubject.value,
                    additionalSeconds = 20L,
                    voiceTurnsDelta = 1L
                )
            }
        }
    }

    private fun mergeTranscriptText(existing: String, incoming: String): String {
        val inc = incoming.trim()
        if (inc.isEmpty()) return existing
        if (existing.isEmpty()) return inc
        if (inc.startsWith(existing)) return inc
        val needsSpace = !existing.endsWith(" ") &&
            !inc.startsWith(",") && !inc.startsWith(".") &&
            !inc.startsWith("!") && !inc.startsWith("?")
        return if (needsSpace) "$existing $inc" else "$existing$inc"
    }

    fun onListeningStarted() {
        _statusMessage.value = null
        _partialTranscript.value = ""
        _callState.value = VoiceCallState.LISTENING
    }

    fun onListeningStopped() {
        if (_callState.value == VoiceCallState.LISTENING && _liveConnectionState.value != LiveConnectionState.LIVE_ACTIVE) {
            _callState.value = VoiceCallState.IDLE
        }
        _amplitude.value = 0f
    }

    fun onPartialTranscript(text: String) {
        _partialTranscript.value = text
    }

    fun onAmplitudeChanged(value: Float) {
        _amplitude.value = value
    }

    fun onSpeechError(message: String) {
        _amplitude.value = 0f
        _statusMessage.value = message
        _callState.value = if (todayUsage.value.isVoiceLimitReached) {
            VoiceCallState.LIMIT_REACHED
        } else {
            VoiceCallState.ERROR
        }
    }

    fun onSpeakingStarted() {
        _callState.value = VoiceCallState.SPEAKING
    }

    fun onSpeakingFinished() {
        _callState.value = if (todayUsage.value.isVoiceLimitReached) {
            VoiceCallState.LIMIT_REACHED
        } else {
            VoiceCallState.IDLE
        }
    }

    fun attachImage(bitmap: Bitmap, label: String) {
        _attachedImage.value = bitmap
        _attachedContextLabel.value = label
        _attachedDocumentSummary.value = null
    }

    fun attachDocumentContext(label: String, summary: String?) {
        _attachedImage.value = null
        _attachedContextLabel.value = label
        _attachedDocumentSummary.value = summary
    }

    fun clearAttachment() {
        _attachedImage.value = null
        _attachedContextLabel.value = null
        _attachedDocumentSummary.value = null
    }

    fun toggleScreenShare() {
        _isScreenShareActive.value = !_isScreenShareActive.value
        if (!_isScreenShareActive.value && _attachedContextLabel.value?.startsWith("Pizarra") == true) {
            clearAttachment()
        }
    }

    fun clearConversation() {
        _turns.value = emptyList()
        _partialTranscript.value = ""
        _statusMessage.value = null
        activeLiveTurnRecordedQuota = false
        clearAttachment()
        _isScreenShareActive.value = false
        if (_callState.value != VoiceCallState.LIMIT_REACHED) {
            _callState.value = VoiceCallState.IDLE
        }
    }

    fun checkVoiceLimitBeforeListening(): Boolean {
        val usage = todayUsage.value
        return if (!usage.isModeAvailable(QuotaUsageMode.VOICE)) {
            _callState.value = VoiceCallState.LIMIT_REACHED
            _statusMessage.value = usage.friendlyLimitMessageFor(QuotaUsageMode.VOICE)
            false
        } else {
            true
        }
    }

    fun processSpokenPrompt(
        spokenText: String,
        onSpeakReply: (String) -> Unit
    ) {
        val cleanText = spokenText.trim()
        if (cleanText.isBlank()) return
        if (!checkVoiceLimitBeforeListening()) return

        _partialTranscript.value = ""
        _statusMessage.value = null
        _callState.value = VoiceCallState.THINKING

        viewModelScope.launch {
            try {
                val currentTurns = _turns.value
                val currentUsage = todayUsage.value
                _turns.value = currentTurns + VoiceTurnItem(MessageSender.USER, cleanText)

                val historyMessages = currentTurns.map {
                    StudyMessage(
                        userId = currentUserId,
                        sender = it.sender.name,
                        content = it.text,
                        pedagogicalMode = PedagogicalMode.VOICE_TURN.name
                    )
                }

                val profile = userProfile.value
                val subject = _selectedSubject.value
                val attachedImg = _attachedImage.value
                val docContext = _attachedDocumentSummary.value
                val effectivePrompt = if (!docContext.isNullOrBlank()) {
                    "$cleanText\n\n[Material compartido por el estudiante (${_attachedContextLabel.value.orEmpty()}): $docContext]"
                } else {
                    cleanText
                }
                val reply = tutorGateway.generateVoiceReply(
                    TutorRequest(
                        subject = subject,
                        pedagogicalMode = PedagogicalMode.VOICE_TURN,
                        userPrompt = effectivePrompt,
                        studentName = profile?.displayName ?: initialDisplayName,
                        gradeLevel = profile?.gradeLevel ?: "Secundaria",
                        history = historyMessages,
                        attachedImage = attachedImg,
                        preferredModelTier = currentUsage.recommendedVoiceTier
                    )
                )

                if (reply.isBlank()) {
                    throw IllegalStateException("No se recibió respuesta de voz. No se descontó tu cupo.")
                }

                // Consume quota ONLY after Gemini voice response succeeds
                quotaRepository.consumeVoiceTurn(currentUserId, QuotaUsageMode.VOICE).onFailure { err ->
                    if (err is QuotaExceededException) {
                        _callState.value = VoiceCallState.LIMIT_REACHED
                        _statusMessage.value = err.message
                    }
                }

                progressRepository.recordStudyActivity(
                    userId = currentUserId,
                    subject = subject,
                    additionalSeconds = 20L,
                    voiceTurnsDelta = 1L
                )

                _turns.value = _turns.value + VoiceTurnItem(MessageSender.TUTOR, reply)
                _callState.value = VoiceCallState.SPEAKING
                onSpeakReply(reply)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice turn failed", e)
                _callState.value = VoiceCallState.ERROR
                _statusMessage.value = e.localizedMessage
                    ?: "Hubo un problema al responder por voz. No se gastó tu cupo; inténtalo de nuevo."
            }
        }
    }
}
