package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.FlashcardDraft
import com.example.data.model.FlashcardItem
import com.example.data.model.StudentToolsState
import com.example.data.model.StudySummaryFormat
import com.example.data.model.StudySummaryResult
import com.example.data.model.StudyTaskCategory
import com.example.data.model.StudyTaskFilter
import com.example.data.model.StudyTaskItem
import com.example.data.model.SubjectArea
import com.example.data.remote.TutorGateway
import com.example.data.repository.StudentToolsRepository
import com.example.data.repository.StudySessionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class StudentToolsTab(val label: String) {
    SUMMARIES("Resúmenes"),
    TASKS("Tareas"),
    FLASHCARDS("Fichas")
}

class StudentToolsViewModel(
    private val toolsRepository: StudentToolsRepository,
    private val sessionRepository: StudySessionRepository,
    private val tutorGateway: TutorGateway,
    private val currentUserId: String,
    private val studentName: String = "Estudiante"
) : ViewModel() {

    private val toolsState: StateFlow<StudentToolsState> = toolsRepository
        .observeState(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StudentToolsState())

    val tasks: StateFlow<List<StudyTaskItem>> = toolsState
        .map { it.tasks }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val flashcards: StateFlow<List<FlashcardItem>> = toolsState
        .map { it.flashcards }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val savedSummaries: StateFlow<List<StudySummaryResult>> = toolsState
        .map { it.summaries }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _selectedTab = MutableStateFlow(StudentToolsTab.SUMMARIES)
    val selectedTab: StateFlow<StudentToolsTab> = _selectedTab.asStateFlow()

    private val _summaryInputText = MutableStateFlow("")
    val summaryInputText: StateFlow<String> = _summaryInputText.asStateFlow()

    private val _summarySubject = MutableStateFlow(SubjectArea.MATEMATICA)
    val summarySubject: StateFlow<SubjectArea> = _summarySubject.asStateFlow()

    private val _summaryFormat = MutableStateFlow(StudySummaryFormat.KEY_POINTS)
    val summaryFormat: StateFlow<StudySummaryFormat> = _summaryFormat.asStateFlow()

    private val _isGeneratingSummary = MutableStateFlow(false)
    val isGeneratingSummary: StateFlow<Boolean> = _isGeneratingSummary.asStateFlow()

    private val _activeSummary = MutableStateFlow<StudySummaryResult?>(null)
    val activeSummary: StateFlow<StudySummaryResult?> = _activeSummary.asStateFlow()

    private val _taskFilter = MutableStateFlow(StudyTaskFilter.ALL)
    val taskFilter: StateFlow<StudyTaskFilter> = _taskFilter.asStateFlow()

    private val _flashcardSubjectFilter = MutableStateFlow<SubjectArea?>(null)
    val flashcardSubjectFilter: StateFlow<SubjectArea?> = _flashcardSubjectFilter.asStateFlow()

    private val _flashcardSearchQuery = MutableStateFlow("")
    val flashcardSearchQuery: StateFlow<String> = _flashcardSearchQuery.asStateFlow()

    private val _statusNotice = MutableStateFlow<String?>(null)
    val statusNotice: StateFlow<String?> = _statusNotice.asStateFlow()

    fun selectTab(tab: StudentToolsTab) {
        _selectedTab.value = tab
    }

    fun updateSummaryInput(text: String) {
        _summaryInputText.value = text
    }

    fun selectSummarySubject(subject: SubjectArea) {
        _summarySubject.value = subject
    }

    fun selectSummaryFormat(format: StudySummaryFormat) {
        _summaryFormat.value = format
    }

    fun generateSummary(
        sourceOverride: String? = null,
        subjectOverride: SubjectArea? = null,
        formatOverride: StudySummaryFormat? = null
    ) {
        val text = (sourceOverride ?: _summaryInputText.value).trim()
        if (text.isBlank()) {
            _statusNotice.value = "Escribe o pega un texto, tema o apunte para resumirlo."
            return
        }
        val subject = subjectOverride ?: _summarySubject.value
        val format = formatOverride ?: _summaryFormat.value
        _summarySubject.value = subject
        _summaryFormat.value = format
        if (sourceOverride != null) {
            _summaryInputText.value = sourceOverride
        }

        if (_isGeneratingSummary.value) return
        viewModelScope.launch {
            _isGeneratingSummary.value = true
            runCatching {
                tutorGateway.generateQuickSummary(
                    subject = subject,
                    sourceText = text,
                    format = format,
                    studentName = studentName
                )
            }.onSuccess { result ->
                _activeSummary.value = result
                toolsRepository.saveSummary(currentUserId, result)
            }.onFailure { err ->
                _statusNotice.value = err.message ?: "No se pudo generar el resumen en este momento."
            }
            _isGeneratingSummary.value = false
        }
    }

    fun summarizeChatMessage(content: String, subject: SubjectArea) {
        _selectedTab.value = StudentToolsTab.SUMMARIES
        generateSummary(
            sourceOverride = content,
            subjectOverride = subject,
            formatOverride = StudySummaryFormat.KEY_POINTS
        )
    }

    fun selectSavedSummary(summary: StudySummaryResult) {
        _activeSummary.value = summary
        _summarySubject.value = summary.subject
        _summaryFormat.value = summary.format
    }

    fun deleteSavedSummary(summaryId: String) {
        viewModelScope.launch {
            toolsRepository.deleteSummary(currentUserId, summaryId)
            if (_activeSummary.value?.id == summaryId) {
                _activeSummary.value = null
            }
        }
    }

    fun saveSummaryToLibrary(summary: StudySummaryResult) {
        val formattedBody = buildString {
            append("## ${summary.title}\n\n")
            if (summary.keyPoints.isNotEmpty()) {
                append("### Puntos clave\n")
                summary.keyPoints.forEach { append("- $it\n") }
                append("\n")
            }
            if (summary.definitions.isNotEmpty()) {
                append("### Conceptos y definiciones\n")
                summary.definitions.forEach { (term, def) ->
                    append("- **$term:** $def\n")
                }
                append("\n")
            }
            if (summary.examOutline.isNotEmpty()) {
                append("### Esquema rápido de repaso\n")
                summary.examOutline.forEach { append("- $it\n") }
                append("\n")
            }
            if (summary.quickTip.isNotBlank()) {
                append("> ${summary.quickTip}")
            }
        }

        viewModelScope.launch {
            sessionRepository.saveToLibrary(
                userId = currentUserId,
                title = summary.title,
                content = formattedBody,
                subject = summary.subject,
                sourceSessionId = ""
            ).onSuccess {
                _statusNotice.value = "Resumen guardado en tu Biblioteca."
            }.onFailure {
                _statusNotice.value = "No se pudo guardar en Biblioteca."
            }
        }
    }

    fun extractFlashcardsFromSummary(summary: StudySummaryResult) {
        val drafts = if (summary.flashcardSuggestions.isNotEmpty()) {
            summary.flashcardSuggestions
        } else {
            summary.definitions.map { (term, def) ->
                FlashcardDraft(term = term, definition = def)
            }
        }
        if (drafts.isEmpty()) {
            _statusNotice.value = "Este resumen no contenía definiciones para convertir en fichas."
            return
        }
        viewModelScope.launch {
            val added = toolsRepository.addFlashcardsBatch(
                userId = currentUserId,
                drafts = drafts,
                subject = summary.subject
            )
            _statusNotice.value = if (added > 0) {
                "Se crearon $added fichas nuevas en tu glosario."
            } else {
                "Esos conceptos ya estaban en tu mazo de fichas."
            }
        }
    }

    fun setTaskFilter(filter: StudyTaskFilter) {
        _taskFilter.value = filter
    }

    fun addTask(
        title: String,
        subject: SubjectArea,
        category: StudyTaskCategory,
        dueLabel: String,
        notes: String = "",
        reminderEnabled: Boolean = false
    ) {
        if (title.isBlank()) {
            _statusNotice.value = "Escribe el título de tu tarea o reto."
            return
        }
        viewModelScope.launch {
            toolsRepository.addTask(
                userId = currentUserId,
                title = title,
                subject = subject,
                category = category,
                dueLabel = dueLabel,
                notes = notes,
                reminderEnabled = reminderEnabled
            )
            _statusNotice.value = if (reminderEnabled) {
                "Tarea guardada con recordatorio de estudio."
            } else {
                "Tarea añadida a tu organizador."
            }
        }
    }

    fun toggleTaskCompleted(taskId: String) {
        viewModelScope.launch {
            toolsRepository.toggleTaskCompleted(currentUserId, taskId)
        }
    }

    fun toggleTaskReminder(taskId: String, enabled: Boolean) {
        viewModelScope.launch {
            toolsRepository.toggleTaskReminder(currentUserId, taskId, enabled)
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            toolsRepository.deleteTask(currentUserId, taskId)
        }
    }

    fun setFlashcardSubjectFilter(subject: SubjectArea?) {
        _flashcardSubjectFilter.value = subject
    }

    fun setFlashcardSearchQuery(query: String) {
        _flashcardSearchQuery.value = query
    }

    fun addFlashcard(
        term: String,
        definition: String,
        example: String = "",
        subject: SubjectArea
    ) {
        if (term.isBlank() || definition.isBlank()) {
            _statusNotice.value = "Completa el concepto y su definición para crear la ficha."
            return
        }
        viewModelScope.launch {
            toolsRepository.addFlashcard(
                userId = currentUserId,
                term = term,
                definition = definition,
                example = example,
                subject = subject
            )
            _statusNotice.value = "Ficha añadida al glosario."
        }
    }

    fun quickSaveConceptFromChat(term: String, subject: SubjectArea) {
        val cleanTerm = term.trim()
        if (cleanTerm.isBlank()) return
        viewModelScope.launch {
            toolsRepository.addFlashcard(
                userId = currentUserId,
                term = cleanTerm,
                definition = "Concepto clave de ${subject.displayName} guardado desde el chat para repaso activo.",
                example = "Repasar con Noviq en ${subject.shortName}",
                subject = subject
            )
            _selectedTab.value = StudentToolsTab.FLASHCARDS
            _statusNotice.value = "'$cleanTerm' guardado en tu glosario y fichas."
        }
    }

    fun toggleFlashcardMastered(cardId: String) {
        viewModelScope.launch {
            toolsRepository.toggleFlashcardMastered(currentUserId, cardId)
        }
    }

    fun recordFlashcardReview(cardId: String) {
        viewModelScope.launch {
            toolsRepository.recordFlashcardReview(currentUserId, cardId)
        }
    }

    fun deleteFlashcard(cardId: String) {
        viewModelScope.launch {
            toolsRepository.deleteFlashcard(currentUserId, cardId)
        }
    }

    fun showNotice(message: String) {
        _statusNotice.value = message
    }

    fun clearStatusNotice() {
        _statusNotice.value = null
    }
}
