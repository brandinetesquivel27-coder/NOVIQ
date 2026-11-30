package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AutoModelTier
import com.example.data.model.DailyUsage
import com.example.data.model.LibraryItem
import com.example.data.model.MessageSender
import com.example.data.model.PedagogicalMode
import com.example.data.model.SessionMode
import com.example.data.model.StudyMessage
import com.example.data.model.StudySession
import com.example.data.model.SubjectArea
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.remote.DynamicWelcomeContent
import com.example.data.remote.TutorGateway
import com.example.data.remote.TutorRequest
import com.example.data.repository.ProgressRepository
import com.example.data.repository.QuotaExceededException
import com.example.data.repository.QuotaRepository
import com.example.data.repository.StudySessionRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

private const val TAG = "TutorViewModel"

private data class FailedChatAttempt(
    val prompt: String,
    val mode: PedagogicalMode,
    val image: Bitmap?
)

@OptIn(ExperimentalCoroutinesApi::class)
class TutorViewModel(
    private val sessionRepository: StudySessionRepository,
    private val quotaRepository: QuotaRepository,
    private val progressRepository: ProgressRepository,
    private val tutorGateway: TutorGateway,
    private val currentUserId: String,
    private val initialDisplayName: String
) : ViewModel() {

    private val _selectedSubject = MutableStateFlow(SubjectArea.MATEMATICA)
    val selectedSubject: StateFlow<SubjectArea> = _selectedSubject.asStateFlow()

    private val _selectedPedagogicalMode = MutableStateFlow(PedagogicalMode.STEP_BY_STEP)
    val selectedPedagogicalMode: StateFlow<PedagogicalMode> = _selectedPedagogicalMode.asStateFlow()

    private val _deepReasoningEnabled = MutableStateFlow(false)
    val deepReasoningEnabled: StateFlow<Boolean> = _deepReasoningEnabled.asStateFlow()

    private val _activeSessionId = MutableStateFlow<String?>(null)
    val activeSessionId: StateFlow<String?> = _activeSessionId.asStateFlow()

    private val _attachedImage = MutableStateFlow<Bitmap?>(null)
    val attachedImage: StateFlow<Bitmap?> = _attachedImage.asStateFlow()

    private val _pendingUserMessage = MutableStateFlow<String?>(null)
    val pendingUserMessage: StateFlow<String?> = _pendingUserMessage.asStateFlow()

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _bannerError = MutableStateFlow<String?>(null)
    val bannerError: StateFlow<String?> = _bannerError.asStateFlow()

    private val _canRetryLastMessage = MutableStateFlow(false)
    val canRetryLastMessage: StateFlow<Boolean> = _canRetryLastMessage.asStateFlow()

    private val _limitReachedNotice = MutableStateFlow<String?>(null)
    val limitReachedNotice: StateFlow<String?> = _limitReachedNotice.asStateFlow()

    private val _libraryNotice = MutableStateFlow<String?>(null)
    val libraryNotice: StateFlow<String?> = _libraryNotice.asStateFlow()

    private val _dynamicWelcome = MutableStateFlow(
        initialSeedWelcome(initialDisplayName, SubjectArea.MATEMATICA)
    )
    val dynamicWelcome: StateFlow<DynamicWelcomeContent> = _dynamicWelcome.asStateFlow()

    private var welcomeJob: Job? = null
    private var lastFailedAttempt: FailedChatAttempt? = null

    @Volatile
    private var currentEngineMode = com.example.data.repository.AssistantEngineMode.FAST_LITE
    @Volatile
    private var currentStudyLanguage = com.example.data.repository.StudyLanguage.ES_LATAM
    @Volatile
    private var currentIncludeSources = true

    fun syncPreferences(prefs: com.example.data.repository.AppPreferences) {
        currentEngineMode = prefs.assistantEngineMode
        currentStudyLanguage = prefs.studyLanguage
        currentIncludeSources = prefs.showSourcesAndLinks
    }

    val userProfile: StateFlow<UserProfile?> = sessionRepository.observeUserProfile(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing profile", firestoreError ?: error)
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
            Log.w(TAG, "Error observing quota", firestoreError ?: error)
            emit(DailyUsage(userId = currentUserId, dateKey = quotaRepository.todayDateKey(), weekKey = quotaRepository.currentWeekKey()))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = DailyUsage(userId = currentUserId, dateKey = quotaRepository.todayDateKey(), weekKey = quotaRepository.currentWeekKey())
        )

    val sessionsState: StateFlow<UiState<List<StudySession>>> = sessionRepository.observeSessions(currentUserId)
        .map<List<StudySession>, UiState<List<StudySession>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing sessions", root)
            emit(UiState.Error(root.message ?: "No se pudieron cargar tus sesiones."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UiState.Loading
        )

    val libraryItemsState: StateFlow<UiState<List<LibraryItem>>> = sessionRepository.observeLibraryItems(currentUserId)
        .map<List<LibraryItem>, UiState<List<LibraryItem>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing library", root)
            emit(UiState.Error(root.message ?: "No se pudo cargar tu biblioteca."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UiState.Loading
        )

    val messagesState: StateFlow<UiState<List<StudyMessage>>> = _activeSessionId
        .flatMapLatest { sessionId ->
            if (sessionId.isNullOrBlank()) {
                flowOf<UiState<List<StudyMessage>>>(UiState.Success(emptyList()))
            } else {
                sessionRepository.observeMessages(currentUserId, sessionId)
                    .map<List<StudyMessage>, UiState<List<StudyMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val root = firestoreError ?: error
                        Log.w(TAG, "Error observing messages", root)
                        emit(UiState.Error(root.message ?: "No se pudieron cargar los mensajes."))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UiState.Success(emptyList())
        )

    init {
        viewModelScope.launch {
            sessionRepository.ensureUserProfile(
                userId = currentUserId,
                displayName = initialDisplayName
            )
        }
        refreshDynamicWelcome()
    }

    fun refreshDynamicWelcome() {
        val subject = _selectedSubject.value
        val name = userProfile.value?.displayName ?: initialDisplayName
        val timePeriod = currentTimePeriodLabel()
        _dynamicWelcome.value = initialSeedWelcome(name, subject)

        welcomeJob?.cancel()
        welcomeJob = viewModelScope.launch {
            try {
                val generated = tutorGateway.generateDynamicWelcome(
                    studentName = name,
                    subject = subject,
                    timePeriod = timePeriod
                )
                _dynamicWelcome.value = generated
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Dynamic welcome refresh skipped", e)
            }
        }
    }

    fun selectSubject(subject: SubjectArea) {
        if (_selectedSubject.value != subject) {
            _selectedSubject.value = subject
            if (_activeSessionId.value == null) {
                refreshDynamicWelcome()
            }
        }
    }

    fun selectPedagogicalMode(mode: PedagogicalMode) {
        _selectedPedagogicalMode.value = mode
    }

    fun toggleDeepReasoning() {
        _deepReasoningEnabled.value = !_deepReasoningEnabled.value
    }

    fun selectSession(session: StudySession) {
        _activeSessionId.value = session.id
        _selectedSubject.value = SubjectArea.fromRaw(session.subject)
        _bannerError.value = null
        _canRetryLastMessage.value = false
    }

    fun startNewSession(subject: SubjectArea? = null) {
        _activeSessionId.value = null
        _pendingUserMessage.value = null
        _streamingReply.value = null
        _bannerError.value = null
        _canRetryLastMessage.value = false
        if (subject != null) {
            _selectedSubject.value = subject
        }
        refreshDynamicWelcome()
    }

    fun attachImage(bitmap: Bitmap) {
        _attachedImage.value = bitmap
    }

    fun clearAttachment() {
        _attachedImage.value = null
    }

    fun dismissError() {
        _bannerError.value = null
        _canRetryLastMessage.value = false
        _limitReachedNotice.value = null
    }

    fun clearLibraryNotice() {
        _libraryNotice.value = null
    }

    fun retryLastMessage() {
        val attempt = lastFailedAttempt ?: return
        _bannerError.value = null
        _canRetryLastMessage.value = false
        if (attempt.image != null) {
            _attachedImage.value = attempt.image
        }
        sendMessage(attempt.prompt, attempt.mode)
    }

    fun saveMessageToLibrary(message: StudyMessage) {
        viewModelScope.launch {
            val previewTitle = message.content
                .lineSequence()
                .firstOrNull { it.isNotBlank() }
                ?.replace("*", "")
                ?.replace("#", "")
                ?.trim()
                ?.take(72)
                ?: "Apunte de ${_selectedSubject.value.shortName}"
            val result = sessionRepository.saveToLibrary(
                userId = currentUserId,
                title = previewTitle,
                content = message.content,
                subject = _selectedSubject.value,
                sourceSessionId = _activeSessionId.value.orEmpty()
            )
            _libraryNotice.value = if (result.isSuccess) {
                "Guardado en tu Biblioteca."
            } else {
                "No se pudo guardar en tu Biblioteca."
            }
        }
    }

    fun saveCustomNoteToLibrary(title: String, content: String, subject: SubjectArea) {
        viewModelScope.launch {
            val result = sessionRepository.saveToLibrary(
                userId = currentUserId,
                title = title,
                content = content,
                subject = subject,
                sourceSessionId = ""
            )
            _libraryNotice.value = if (result.isSuccess) {
                "Recurso guardado en tu Biblioteca."
            } else {
                "No se pudo guardar el recurso."
            }
        }
    }

    fun deleteLibraryItem(itemId: String) {
        viewModelScope.launch {
            val result = sessionRepository.deleteLibraryItem(currentUserId, itemId)
            result.onFailure {
                _libraryNotice.value = "No se pudo eliminar el elemento."
            }
        }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            val result = sessionRepository.deleteSession(currentUserId, sessionId)
            result.onFailure {
                _bannerError.value = "No se pudo eliminar la sesión. Intenta de nuevo."
            }
            if (_activeSessionId.value == sessionId) {
                _activeSessionId.value = null
            }
        }
    }

    fun sendMessage(rawPrompt: String, overrideMode: PedagogicalMode? = null) {
        val prompt = rawPrompt.trim()
        val imageToSend = _attachedImage.value
        if ((prompt.isEmpty() && imageToSend == null) || _isSending.value) return

        val quotaMode = DailyUsage.modeFromEngine(currentEngineMode.name, _deepReasoningEnabled.value)
        val currentUsage = todayUsage.value
        if (!currentUsage.isModeAvailable(quotaMode)) {
            _limitReachedNotice.value = currentUsage.friendlyLimitMessageFor(quotaMode)
            return
        }

        val effectiveMode = overrideMode ?: _selectedPedagogicalMode.value
        val subject = _selectedSubject.value
        val displayPrompt = if (prompt.isNotBlank()) prompt else "Ayúdame paso a paso con esta imagen de mi ejercicio."
        lastFailedAttempt = FailedChatAttempt(displayPrompt, effectiveMode, imageToSend)

        viewModelScope.launch {
            _isSending.value = true
            _bannerError.value = null
            _canRetryLastMessage.value = false
            _limitReachedNotice.value = null
            _attachedImage.value = null
            _pendingUserMessage.value = displayPrompt

            try {
                // 1. Reserve per-user unified percentage quota (6h window + mode-specific recharge)
                val quotaResult = quotaRepository.consumeTextTurn(currentUserId, quotaMode)
                if (quotaResult.isFailure) {
                    val error = quotaResult.exceptionOrNull()
                    if (error is QuotaExceededException) {
                        _limitReachedNotice.value = error.message
                    } else {
                        _bannerError.value = error?.localizedMessage ?: "No se pudo verificar tu cupo de estudio."
                        _canRetryLastMessage.value = true
                    }
                    return@launch
                }
                val updatedUsage = quotaResult.getOrDefault(currentUsage)

                // 2. Ensure an active StudySession exists in Firestore
                var sessionId = _activeSessionId.value
                var isFirstTurnInSession = false
                if (sessionId.isNullOrBlank()) {
                    val created = sessionRepository.createSession(
                        userId = currentUserId,
                        title = displayPrompt.take(48),
                        subject = subject,
                        mode = SessionMode.TEXT
                    )
                    if (created.isFailure) {
                        _bannerError.value = "No se pudo crear la sesión de estudio."
                        _canRetryLastMessage.value = true
                        return@launch
                    }
                    sessionId = created.getOrThrow()
                    _activeSessionId.value = sessionId
                    isFirstTurnInSession = true
                }

                val existingMessages = (messagesState.value as? UiState.Success)?.data.orEmpty()

                // 3. Persist the student's message
                val userMsgResult = sessionRepository.appendMessage(
                    userId = currentUserId,
                    sessionId = sessionId,
                    sender = MessageSender.USER,
                    content = displayPrompt,
                    pedagogicalMode = effectiveMode,
                    hasImageAttachment = imageToSend != null,
                    updatedTitle = if (isFirstTurnInSession) displayPrompt.take(48) else null,
                    updatedSubject = subject
                )
                if (userMsgResult.isFailure) {
                    _bannerError.value = "No se pudo guardar tu mensaje."
                    _canRetryLastMessage.value = true
                    return@launch
                }
                _pendingUserMessage.value = null

                // 4. Stream Noviq's pedagogical response respecting Fast Lite vs Auto Reasoning vs Deep Argon
                val preferredTier = when {
                    _deepReasoningEnabled.value && updatedUsage.isModeAvailable(com.example.data.model.QuotaUsageMode.DEEP) -> AutoModelTier.AUTO_DEEP_REASONING
                    currentEngineMode == com.example.data.repository.AssistantEngineMode.FAST_LITE -> AutoModelTier.AUTO_ECO_LITE
                    currentEngineMode == com.example.data.repository.AssistantEngineMode.DEEP_ARGON && updatedUsage.generalUsageRatio() < 0.90f -> AutoModelTier.AUTO_DEEP_REASONING
                    else -> updatedUsage.recommendedTextTier
                }
                val profile = userProfile.value
                val request = TutorRequest(
                    subject = subject,
                    pedagogicalMode = effectiveMode,
                    userPrompt = displayPrompt,
                    studentName = profile?.displayName ?: initialDisplayName,
                    gradeLevel = profile?.gradeLevel ?: "Secundaria",
                    history = existingMessages,
                    attachedImage = imageToSend,
                    preferredModelTier = preferredTier,
                    studyLanguage = currentStudyLanguage,
                    includeSources = currentIncludeSources,
                    deepResearchEnabled = _deepReasoningEnabled.value
                )

                var finalReply = ""
                tutorGateway.streamTutorResponse(request).collect { partial ->
                    finalReply = partial
                    _streamingReply.value = partial
                }

                // 5. Persist Noviq's response and update study progress metrics
                if (finalReply.isNotBlank()) {
                    sessionRepository.appendMessage(
                        userId = currentUserId,
                        sessionId = sessionId,
                        sender = MessageSender.TUTOR,
                        content = finalReply,
                        pedagogicalMode = effectiveMode
                    )
                    progressRepository.recordStudyActivity(
                        userId = currentUserId,
                        subject = subject,
                        additionalSeconds = 20L,
                        messagesDelta = 1L
                    )
                    lastFailedAttempt = null
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error during tutoring exchange", e)
                _bannerError.value = e.localizedMessage
                    ?: "No pudimos conectar con Noviq. Revisa tu conexión e inténtalo otra vez."
                _canRetryLastMessage.value = true
            } finally {
                _pendingUserMessage.value = null
                _streamingReply.value = null
                _isSending.value = false
            }
        }
    }

    private fun currentTimePeriodLabel(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hour < 12 -> "Buenos días"
            hour < 19 -> "Buenas tardes"
            else -> "Buenas noches"
        }
    }

    private fun initialSeedWelcome(name: String, subject: SubjectArea): DynamicWelcomeContent {
        val firstName = name.trim().substringBefore(" ").ifBlank { "Estudiante" }
        val period = currentTimePeriodLabel()
        return DynamicWelcomeContent(
            greeting = "$period, $firstName",
            subtitle = "Exploremos ${subject.displayName} con pistas claras y a tu ritmo.",
            suggestions = subject.sampleTopics.shuffled().take(3),
            isGenerative = false
        )
    }
}
