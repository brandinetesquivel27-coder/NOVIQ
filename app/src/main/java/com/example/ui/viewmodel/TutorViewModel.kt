package com.example.ui.viewmodel

import android.content.Context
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
import com.example.data.model.TutorMemoryItem
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.remote.DynamicWelcomeContent
import com.example.data.remote.TutorGateway
import com.example.data.remote.TutorRequest
import com.example.data.repository.MemoryRepository
import com.example.data.repository.OfflineFirstSyncManager
import com.example.data.repository.ProgressRepository
import com.example.data.repository.QuotaExceededException
import com.example.data.repository.QuotaRepository
import com.example.data.repository.StudySessionRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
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
import java.text.Normalizer
import java.util.Calendar

private const val TAG = "TutorViewModel"

data class VoiceAutoReadEvent(
    val id: String,
    val text: String
)

private data class FailedChatAttempt(
    val prompt: String,
    val mode: PedagogicalMode,
    val image: Bitmap?,
    val wasVoiceInput: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class TutorViewModel(
    private val sessionRepository: StudySessionRepository,
    private val quotaRepository: QuotaRepository,
    private val progressRepository: ProgressRepository,
    private val tutorGateway: TutorGateway,
    private val currentUserId: String,
    private val initialDisplayName: String,
    private val appContext: Context? = null,
    private val memoryRepository: MemoryRepository? = null,
    private val syncManager: OfflineFirstSyncManager? = null
) : ViewModel() {

    val isGuestMode: Boolean = currentUserId == "guest_local_user"

    val tutorMemories: StateFlow<List<TutorMemoryItem>> =
        (memoryRepository?.observeMemories(currentUserId) ?: flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedSubject = MutableStateFlow(SubjectArea.MATEMATICA)
    val selectedSubject: StateFlow<SubjectArea> = _selectedSubject.asStateFlow()

    private val _selectedPedagogicalMode = MutableStateFlow(PedagogicalMode.STEP_BY_STEP)
    val selectedPedagogicalMode: StateFlow<PedagogicalMode> = _selectedPedagogicalMode.asStateFlow()

    private val _deepReasoningEnabled = MutableStateFlow(false)
    val deepReasoningEnabled: StateFlow<Boolean> = _deepReasoningEnabled.asStateFlow()

    private val _guestDeepReasoningNotice = MutableStateFlow<String?>(null)
    val guestDeepReasoningNotice: StateFlow<String?> = _guestDeepReasoningNotice.asStateFlow()

    private val _activeSessionId = MutableStateFlow<String?>(null)
    val activeSessionId: StateFlow<String?> = _activeSessionId.asStateFlow()

    private val _attachedImage = MutableStateFlow<Bitmap?>(null)
    val attachedImage: StateFlow<Bitmap?> = _attachedImage.asStateFlow()

    private val _attachedDocumentContext = MutableStateFlow<Pair<String, String>?>(null)
    val attachedDocumentContext: StateFlow<Pair<String, String>?> = _attachedDocumentContext.asStateFlow()

    private val _attachedContextLabel = MutableStateFlow<String?>(null)
    val attachedContextLabel: StateFlow<String?> = _attachedContextLabel.asStateFlow()

    private val _pendingUserMessage = MutableStateFlow<String?>(null)
    val pendingUserMessage: StateFlow<String?> = _pendingUserMessage.asStateFlow()

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _generatingSvgMessageIds = MutableStateFlow<Set<String>>(emptySet())
    val generatingSvgMessageIds: StateFlow<Set<String>> = _generatingSvgMessageIds.asStateFlow()

    private val _newlyGeneratedSvgIds = MutableStateFlow<Set<String>>(emptySet())
    val newlyGeneratedSvgIds: StateFlow<Set<String>> = _newlyGeneratedSvgIds.asStateFlow()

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

    private val _voiceAutoReadEvent = MutableStateFlow<VoiceAutoReadEvent?>(null)
    val voiceAutoReadEvent: StateFlow<VoiceAutoReadEvent?> = _voiceAutoReadEvent.asStateFlow()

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
    @Volatile
    private var currentAutoSvgEnabled = true

    fun syncPreferences(prefs: com.example.data.repository.AppPreferences) {
        val wasDeepArgon = currentEngineMode == com.example.data.repository.AssistantEngineMode.DEEP_ARGON
        if (isGuestMode) {
            _deepReasoningEnabled.value = false
            currentEngineMode = if (prefs.assistantEngineMode == com.example.data.repository.AssistantEngineMode.DEEP_ARGON) {
                com.example.data.repository.AssistantEngineMode.FAST_LITE
            } else {
                prefs.assistantEngineMode
            }
        } else {
            currentEngineMode = prefs.assistantEngineMode
            if (!wasDeepArgon && prefs.assistantEngineMode == com.example.data.repository.AssistantEngineMode.DEEP_ARGON) {
                _deepReasoningEnabled.value = true
            }
        }
        currentStudyLanguage = prefs.studyLanguage
        currentIncludeSources = prefs.showSourcesAndLinks
        currentAutoSvgEnabled = prefs.autoSvgEnabled
        if (!_selectedSubject.value.isAvailableForGrade(prefs.studentGrade)) {
            _selectedSubject.value = SubjectArea.MATEMATICA
        }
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
            val connectResult = sessionRepository.connectAuthenticatedAccount(
                userId = currentUserId,
                googleDisplayName = initialDisplayName
            )
            if (currentUserId != "guest_local_user" && connectResult.getOrNull() == false) {
                progressRepository.migrateGuestProgressToUser(currentUserId)
            }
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
        if (isGuestMode) {
            _deepReasoningEnabled.value = false
            _guestDeepReasoningNotice.value =
                "El modo Razonamiento Profundo está bloqueado en Modo Invitado. Inicia sesión con Google para desbloquearlo y activarlo automáticamente."
            return
        }
        _deepReasoningEnabled.value = !_deepReasoningEnabled.value
    }

    fun dismissGuestDeepReasoningNotice() {
        _guestDeepReasoningNotice.value = null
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

    fun attachImage(bitmap: Bitmap, label: String? = null) {
        _attachedImage.value = bitmap
        _attachedContextLabel.value = label
    }

    fun attachDocumentContext(label: String, summary: String) {
        _attachedDocumentContext.value = label to summary
        _attachedContextLabel.value = label
    }

    fun clearAttachment() {
        _attachedImage.value = null
        _attachedDocumentContext.value = null
        _attachedContextLabel.value = null
    }

    fun consumeVoiceAutoReadEvent() {
        _voiceAutoReadEvent.value = null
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
        sendMessage(attempt.prompt, attempt.mode, attempt.wasVoiceInput)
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

    fun toggleMemoryPin(memoryId: String) {
        viewModelScope.launch {
            memoryRepository?.togglePin(currentUserId, memoryId)
        }
    }

    fun deleteMemoryItem(memoryId: String) {
        viewModelScope.launch {
            memoryRepository?.deleteMemory(currentUserId, memoryId)
        }
    }

    fun saveManualMemory(topic: String, summary: String, subject: SubjectArea, isPinned: Boolean = true) {
        viewModelScope.launch {
            memoryRepository?.upsertMemory(
                userId = currentUserId,
                topic = topic,
                summary = summary,
                subject = subject,
                isPinned = isPinned
            )
            syncManager?.enqueueSyncOperation(currentUserId, "memory_upsert")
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

    fun sendMessage(
        rawPrompt: String,
        overrideMode: PedagogicalMode? = null,
        wasVoiceInput: Boolean = false
    ) {
        val prompt = rawPrompt.trim()
        val imageToSend = _attachedImage.value
        val docToSend = _attachedDocumentContext.value
        if ((prompt.isEmpty() && imageToSend == null && docToSend == null) || _isSending.value) return

        val effectiveDeepReasoning = !isGuestMode && _deepReasoningEnabled.value
        val effectiveEngine = if (isGuestMode && currentEngineMode == com.example.data.repository.AssistantEngineMode.DEEP_ARGON) {
            com.example.data.repository.AssistantEngineMode.FAST_LITE
        } else {
            currentEngineMode
        }
        val quotaMode = DailyUsage.modeFromEngine(effectiveEngine.name, effectiveDeepReasoning)
        val currentUsage = todayUsage.value
        if (!currentUsage.isModeAvailable(quotaMode)) {
            _limitReachedNotice.value = currentUsage.friendlyLimitMessageFor(quotaMode)
            return
        }

        val effectiveMode = overrideMode ?: _selectedPedagogicalMode.value
        val subject = _selectedSubject.value
        val displayPrompt = when {
            prompt.isNotBlank() -> prompt
            docToSend != null -> "Analiza el archivo \"${docToSend.first}\" y guíame paso a paso."
            else -> "Ayúdame paso a paso con esta imagen de mi ejercicio."
        }
        val aiPrompt = if (docToSend != null) {
            "[Archivo compartido: ${docToSend.first}]\n${docToSend.second}\n\nConsulta: $displayPrompt"
        } else {
            displayPrompt
        }
        lastFailedAttempt = FailedChatAttempt(displayPrompt, effectiveMode, imageToSend, wasVoiceInput)

        viewModelScope.launch {
            _isSending.value = true
            _bannerError.value = null
            _canRetryLastMessage.value = false
            _limitReachedNotice.value = null
            _attachedImage.value = null
            _attachedDocumentContext.value = null
            _attachedContextLabel.value = null
            _pendingUserMessage.value = displayPrompt

            try {
                // 1. Ensure an active StudySession exists in Firestore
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

                // 2. Build request immediately and persist USER message in parallel with AI streaming
                val preferredTier = when {
                    isGuestMode -> AutoModelTier.AUTO_ECO_LITE
                    effectiveDeepReasoning && currentUsage.isModeAvailable(com.example.data.model.QuotaUsageMode.DEEP) -> AutoModelTier.AUTO_DEEP_REASONING
                    effectiveEngine == com.example.data.repository.AssistantEngineMode.DEEP_ARGON && currentUsage.generalUsageRatio() < 0.90f -> AutoModelTier.AUTO_DEEP_REASONING
                    effectiveEngine == com.example.data.repository.AssistantEngineMode.AUTO_REASONING -> AutoModelTier.AUTO_PRO_FLASH
                    else -> AutoModelTier.AUTO_ECO_LITE
                }
                val profile = userProfile.value
                val request = TutorRequest(
                    subject = subject,
                    pedagogicalMode = effectiveMode,
                    userPrompt = aiPrompt,
                    studentName = profile?.displayName ?: initialDisplayName,
                    gradeLevel = profile?.gradeLevel ?: "3° Secundaria",
                    history = existingMessages,
                    attachedImage = imageToSend,
                    preferredModelTier = preferredTier,
                    studyLanguage = currentStudyLanguage,
                    includeSources = currentIncludeSources,
                    deepResearchEnabled = effectiveDeepReasoning,
                    tutorMemories = tutorMemories.value
                )

                var finalReply = ""
                val userMsgResult = coroutineScope {
                    val userMsgDeferred = async {
                        sessionRepository.appendMessage(
                            userId = currentUserId,
                            sessionId = sessionId,
                            sender = MessageSender.USER,
                            content = displayPrompt,
                            pedagogicalMode = effectiveMode,
                            hasImageAttachment = imageToSend != null,
                            wasVoiceInput = wasVoiceInput,
                            updatedTitle = if (isFirstTurnInSession) displayPrompt.take(48) else null,
                            updatedSubject = subject
                        ).also { result ->
                            if (result.isSuccess) {
                                _pendingUserMessage.value = null
                            }
                        }
                    }

                    tutorGateway.streamTutorResponse(request).collect { partial ->
                        finalReply = partial
                        _streamingReply.value = partial
                    }

                    userMsgDeferred.await()
                }

                if (userMsgResult.isFailure) {
                    _bannerError.value = "No se pudo guardar tu mensaje."
                    _canRetryLastMessage.value = true
                    return@launch
                }
                _pendingUserMessage.value = null

                // 3. Persist the tutor reply immediately, then update quota/progress and evaluate optional SVG schema asynchronously
                if (finalReply.isNotBlank()) {
                    val savedReply = sessionRepository.appendMessageWithId(
                        userId = currentUserId,
                        sessionId = sessionId,
                        sender = MessageSender.TUTOR,
                        content = finalReply,
                        pedagogicalMode = effectiveMode,
                        wasVoiceInput = wasVoiceInput
                    )
                    if (savedReply.isFailure) {
                        Log.e(TAG, "Failed to persist tutor reply", savedReply.exceptionOrNull())
                        _bannerError.value = "Noviq generó la respuesta, pero no se pudo guardar en el chat. Revisa tu conexión e inténtalo de nuevo."
                        _canRetryLastMessage.value = true
                        return@launch
                    }
                    val tutorMessageId = savedReply.getOrThrow()

                    if (wasVoiceInput) {
                        _voiceAutoReadEvent.value = VoiceAutoReadEvent(
                            id = "voice_reply_${System.currentTimeMillis()}",
                            text = finalReply
                        )
                    }
                    lastFailedAttempt = null

                    val canOfferSvg = !wasVoiceInput &&
                        currentAutoSvgEnabled &&
                        isSvgSupportedSubject(subject) &&
                        mightBenefitFromSvgCheck(displayPrompt) &&
                        currentUsage.displayedRemainingPercent() >= (quotaMode.costPercent + DailyUsage.SVG_DIAGRAM_EXTRA_COST_STANDARD).toInt()

                    viewModelScope.launch {
                        quotaRepository.consumeTextTurn(currentUserId, quotaMode).onFailure { err ->
                            if (err is QuotaExceededException) {
                                _limitReachedNotice.value = err.message
                            }
                        }
                        progressRepository.recordStudyActivity(
                            userId = currentUserId,
                            subject = subject,
                            additionalSeconds = 20L,
                            messagesDelta = 1L
                        )
                        memoryRepository?.extractAndSaveFromTurn(
                            userId = currentUserId,
                            subject = subject,
                            userPrompt = displayPrompt,
                            tutorReply = finalReply,
                            sessionId = sessionId
                        )
                        syncManager?.enqueueSyncOperation(currentUserId, "chat_turn")
                        if (canOfferSvg) {
                            runAutoSvgDiagramAttachment(
                                sessionId = sessionId,
                                tutorMessageId = tutorMessageId,
                                subject = subject,
                                userPrompt = displayPrompt,
                                explanationSummary = finalReply.take(460),
                                quotaMode = quotaMode
                            )
                        }
                    }
                } else {
                    _bannerError.value = "Noviq no recibió respuesta. No se gastó tu cupo; intenta nuevamente."
                    _canRetryLastMessage.value = true
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error during tutoring exchange", e)
                _bannerError.value = friendlyTutorError(e)
                _canRetryLastMessage.value = true
            } finally {
                _pendingUserMessage.value = null
                _streamingReply.value = null
                _isSending.value = false
            }
        }
    }

    /**
     * Edits a previous student message.
     * - If the edit keeps the original meaning (e.g. typo/punctuation/minor wording fixes),
     *   updates the user message in place WITHOUT regenerating AI response or deducting quota.
     * - If the edit changes the question/meaning, regenerates Noviq's reply for that turn
     *   and consumes quota once the updated response completes.
     */
    fun editUserMessage(messageId: String, newRawPrompt: String) {
        val editedPrompt = newRawPrompt.trim()
        val sessionId = _activeSessionId.value ?: return
        if (editedPrompt.isBlank() || _isSending.value) return

        val messages = (messagesState.value as? UiState.Success)?.data.orEmpty()
        val targetIdx = messages.indexOfFirst {
            it.id == messageId && MessageSender.fromRaw(it.sender) == MessageSender.USER
        }
        if (targetIdx < 0) return
        val originalMessage = messages[targetIdx]
        if (editedPrompt == originalMessage.content.trim()) return

        val meaningChanged = hasMeaningChanged(originalMessage.content, editedPrompt)
        if (!meaningChanged) {
            viewModelScope.launch {
                sessionRepository.updateUserMessageContent(
                    userId = currentUserId,
                    sessionId = sessionId,
                    messageId = messageId,
                    newContent = editedPrompt,
                    markEdited = true
                ).onSuccess {
                    _libraryNotice.value = "Mensaje corregido sin regenerar ni consumir cupo."
                }.onFailure {
                    _bannerError.value = "No se pudo actualizar tu mensaje."
                }
            }
            return
        }

        val effectiveDeepReasoning = !isGuestMode && _deepReasoningEnabled.value
        val effectiveEngine = if (isGuestMode && currentEngineMode == com.example.data.repository.AssistantEngineMode.DEEP_ARGON) {
            com.example.data.repository.AssistantEngineMode.FAST_LITE
        } else {
            currentEngineMode
        }
        val quotaMode = DailyUsage.modeFromEngine(effectiveEngine.name, effectiveDeepReasoning)
        val currentUsage = todayUsage.value
        if (!currentUsage.isModeAvailable(quotaMode)) {
            _limitReachedNotice.value = currentUsage.friendlyLimitMessageFor(quotaMode)
            return
        }

        val effectiveMode = _selectedPedagogicalMode.value
        val subject = _selectedSubject.value
        val historyBeforeEdit = messages.take(targetIdx)

        viewModelScope.launch {
            _isSending.value = true
            _bannerError.value = null
            _canRetryLastMessage.value = false
            _limitReachedNotice.value = null

            try {
                val updateRes = sessionRepository.updateUserMessageContent(
                    userId = currentUserId,
                    sessionId = sessionId,
                    messageId = messageId,
                    newContent = editedPrompt,
                    markEdited = true
                )
                if (updateRes.isFailure) {
                    _bannerError.value = "No se pudo editar tu mensaje."
                    return@launch
                }

                val preferredTier = when {
                    isGuestMode -> AutoModelTier.AUTO_ECO_LITE
                    effectiveDeepReasoning && currentUsage.isModeAvailable(com.example.data.model.QuotaUsageMode.DEEP) -> AutoModelTier.AUTO_DEEP_REASONING
                    effectiveEngine == com.example.data.repository.AssistantEngineMode.DEEP_ARGON && currentUsage.generalUsageRatio() < 0.90f -> AutoModelTier.AUTO_DEEP_REASONING
                    effectiveEngine == com.example.data.repository.AssistantEngineMode.AUTO_REASONING -> AutoModelTier.AUTO_PRO_FLASH
                    else -> AutoModelTier.AUTO_ECO_LITE
                }
                val profile = userProfile.value
                val request = TutorRequest(
                    subject = subject,
                    pedagogicalMode = effectiveMode,
                    userPrompt = editedPrompt,
                    studentName = profile?.displayName ?: initialDisplayName,
                    gradeLevel = profile?.gradeLevel ?: "3° Secundaria",
                    history = historyBeforeEdit,
                    attachedImage = null,
                    preferredModelTier = preferredTier,
                    studyLanguage = currentStudyLanguage,
                    includeSources = currentIncludeSources,
                    deepResearchEnabled = effectiveDeepReasoning,
                    tutorMemories = tutorMemories.value
                )

                var finalReply = ""
                tutorGateway.streamTutorResponse(request).collect { partial ->
                    finalReply = partial
                    _streamingReply.value = partial
                }

                if (finalReply.isNotBlank()) {
                    val savedReply = sessionRepository.replaceOrAppendTutorReplyWithId(
                        userId = currentUserId,
                        sessionId = sessionId,
                        userMessageId = messageId,
                        content = finalReply,
                        pedagogicalMode = effectiveMode
                    )
                    if (savedReply.isFailure) {
                        Log.e(TAG, "Failed to save edited tutor reply", savedReply.exceptionOrNull())
                        _bannerError.value = "Noviq generó la nueva explicación, pero no se pudo guardar en el chat."
                        return@launch
                    }

                    val tutorMessageId = savedReply.getOrThrow()
                    val canOfferSvg = currentAutoSvgEnabled &&
                        isSvgSupportedSubject(subject) &&
                        mightBenefitFromSvgCheck(editedPrompt) &&
                        currentUsage.displayedRemainingPercent() >= (quotaMode.costPercent + DailyUsage.SVG_DIAGRAM_EXTRA_COST_STANDARD).toInt()

                    viewModelScope.launch {
                        quotaRepository.consumeTextTurn(currentUserId, quotaMode).onFailure { err ->
                            if (err is QuotaExceededException) {
                                _limitReachedNotice.value = err.message
                            }
                        }
                        progressRepository.recordStudyActivity(
                            userId = currentUserId,
                            subject = subject,
                            additionalSeconds = 15L,
                            messagesDelta = 1L
                        )
                        memoryRepository?.extractAndSaveFromTurn(
                            userId = currentUserId,
                            subject = subject,
                            userPrompt = editedPrompt,
                            tutorReply = finalReply,
                            sessionId = sessionId
                        )
                        syncManager?.enqueueSyncOperation(currentUserId, "chat_edit")
                        if (canOfferSvg) {
                            runAutoSvgDiagramAttachment(
                                sessionId = sessionId,
                                tutorMessageId = tutorMessageId,
                                subject = subject,
                                userPrompt = editedPrompt,
                                explanationSummary = finalReply.take(460),
                                quotaMode = quotaMode
                            )
                        }
                    }
                } else {
                    _bannerError.value = "Noviq no recibió nueva respuesta. No se descontó tu cupo."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error regenerating edited tutor turn", e)
                _bannerError.value = friendlyTutorError(e)
            } finally {
                _streamingReply.value = null
                _isSending.value = false
            }
        }
    }

    private suspend fun runAutoSvgDiagramAttachment(
        sessionId: String,
        tutorMessageId: String,
        subject: SubjectArea,
        userPrompt: String,
        explanationSummary: String,
        quotaMode: com.example.data.model.QuotaUsageMode
    ) {
        if (!currentAutoSvgEnabled || !isSvgSupportedSubject(subject)) return
        _generatingSvgMessageIds.value = _generatingSvgMessageIds.value + tutorMessageId
        try {
            val isDeep = quotaMode == com.example.data.model.QuotaUsageMode.DEEP
            val result = tutorGateway.generateSvgDiagramIfNeeded(
                subject = subject,
                userPrompt = userPrompt,
                explanationSummary = explanationSummary,
                deepMode = isDeep
            )
            if (result.needed && result.svg.isNotBlank()) {
                val extraCost = if (isDeep || result.isComplex) {
                    DailyUsage.SVG_DIAGRAM_EXTRA_COST_DEEP
                } else {
                    DailyUsage.SVG_DIAGRAM_EXTRA_COST_STANDARD
                }
                val captionBase = result.caption.ifBlank { "Referencia visual" }
                val caption = "Esquema SVG · $captionBase (+${extraCost}%)"
                sessionRepository.updateMessageVisualGuide(
                    userId = currentUserId,
                    sessionId = sessionId,
                    messageId = tutorMessageId,
                    visualGuideCaption = caption,
                    visualGuideSvg = result.svg
                ).onSuccess {
                    _newlyGeneratedSvgIds.value = _newlyGeneratedSvgIds.value + tutorMessageId
                    quotaRepository.consumeExtraPercent(
                        userId = currentUserId,
                        extraPercent = extraCost,
                        mode = quotaMode
                    ).onFailure { err ->
                        if (err is QuotaExceededException) {
                            _limitReachedNotice.value = err.message
                        }
                    }
                }.onFailure { err ->
                    Log.w(TAG, "Failed to attach SVG diagram to message $tutorMessageId", err)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Unexpected error while generating SVG diagram", e)
        } finally {
            _generatingSvgMessageIds.value = _generatingSvgMessageIds.value - tutorMessageId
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

    companion object {
        private fun friendlyTutorError(error: Exception): String {
            val raw = (error.localizedMessage ?: error.message).orEmpty()
            val lower = raw.lowercase()
            return when {
                "app check" in lower || "attestation" in lower || "something unexpected" in lower ->
                    "No pudimos validar la sesión con el servicio de IA. Revisa tu conexión e inténtalo nuevamente (no se descontó tu cupo)."
                "network" in lower || "timeout" in lower || "unable to resolve" in lower || "unavailable" in lower ->
                    "Sin conexión estable por ahora. Toca Reintentar en unos segundos; tu cupo no se descontó."
                "quota" in lower || "resource_exhausted" in lower || "429" in lower ->
                    "El servicio está atendiendo muchas consultas en este momento. Intenta de nuevo en unos segundos."
                raw.isBlank() || lower.contains("exception") ->
                    "Ocurrió un inconveniente temporal al responder. Toca Reintentar; no se descontó tu cupo."
                else -> raw
            }
        }

        private val TRIVIAL_CHAT_PHRASES = setOf(
            "hola", "holi", "buenos dias", "buenas tardes", "buenas noches",
            "gracias", "muchas gracias", "ok", "okay", "vale", "listo",
            "perfecto", "genial", "entiendo", "entendido", "si", "no", "claro"
        )

        fun isSvgSupportedSubject(subject: SubjectArea): Boolean =
            subject == SubjectArea.MATEMATICA || subject == SubjectArea.FISICA

        fun mightBenefitFromSvgCheck(prompt: String): Boolean {
            val clean = stripAccentsLower(prompt).trim()
                .replace(Regex("[^a-z0-9\\s]"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            if (clean.length < 10) return false
            return clean !in TRIVIAL_CHAT_PHRASES
        }

        fun hasMeaningChanged(original: String, edited: String): Boolean {
            val cleanOrig = normalizeForMeaningCheck(original)
            val cleanEdit = normalizeForMeaningCheck(edited)
            if (cleanOrig == cleanEdit) return false

            val mathTokensOrig = Regex("[0-9]+(?:[.,][0-9]+)?|[+\\-*/=^%<>]").findAll(original).map { it.value }.toList()
            val mathTokensEdit = Regex("[0-9]+(?:[.,][0-9]+)?|[+\\-*/=^%<>]").findAll(edited).map { it.value }.toList()
            if (mathTokensOrig != mathTokensEdit) return true

            val polarityWords = setOf("no", "nunca", "jamas", "sin", "tampoco", "ni", "menos", "mayor", "menor", "antes", "despues")
            val wordsOrig = cleanOrig.split(' ').filter { it.isNotBlank() }
            val wordsEdit = cleanEdit.split(' ').filter { it.isNotBlank() }
            if (wordsOrig.filter { it in polarityWords } != wordsEdit.filter { it in polarityWords }) return true

            val setOrig = wordsOrig.toSet()
            val setEdit = wordsEdit.toSet()
            val unionSize = (setOrig union setEdit).size.coerceAtLeast(1)
            val jaccard = (setOrig intersect setEdit).size.toFloat() / unionSize.toFloat()
            val charSim = levenshteinSimilarity(cleanOrig, cleanEdit)

            // Small spelling, typo, or punctuation fixes leave character similarity >= 0.86 and shared vocabulary high
            return !(charSim >= 0.86f && jaccard >= 0.65f)
        }

        private fun normalizeForMeaningCheck(input: String): String {
            val noAccents = stripAccentsLower(input)
            return Regex("[^a-z0-9\\s]").replace(noAccents, " ").replace(Regex("\\s+"), " ").trim()
        }

        private fun levenshteinSimilarity(a: String, b: String): Float {
            if (a == b) return 1f
            val maxLen = maxOf(a.length, b.length)
            if (maxLen == 0) return 1f
            val dp = IntArray(b.length + 1) { it }
            for (i in 1..a.length) {
                var prevDiag = dp[0]
                dp[0] = i
                for (j in 1..b.length) {
                    val temp = dp[j]
                    val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                    dp[j] = minOf(
                        dp[j] + 1,
                        dp[j - 1] + 1,
                        prevDiag + cost
                    )
                    prevDiag = temp
                }
            }
            return 1f - (dp[b.length].toFloat() / maxLen.toFloat())
        }

        private fun stripAccentsLower(input: String): String {
            val normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
            return Regex("\\p{InCombiningDiacriticalMarks}+").replace(normalized, "").lowercase()
        }
    }
}
