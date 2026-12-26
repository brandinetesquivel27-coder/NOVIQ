package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.PizarraSubject
import com.example.data.model.ProcedureCheckResult
import com.example.data.model.SubjectMasteryLevel
import com.example.data.model.WhiteboardExercise
import com.example.data.remote.TutorGateway
import com.example.data.remote.buildFallbackProcedureCheck
import com.example.data.remote.buildFallbackWhiteboardExercise
import com.example.data.repository.AppPreferences
import com.example.data.repository.StudyLanguage
import com.example.ui.components.whiteboard.FormulaSolverPreset
import com.example.ui.components.whiteboard.NoviqCalculatorEvaluator
import com.example.ui.components.whiteboard.SolverResult
import com.example.ui.components.whiteboard.WhiteboardSolverCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class WhiteboardUiState(
    val enabledSubjects: List<PizarraSubject> = PizarraSubject.entries,
    val selectedSubject: PizarraSubject = PizarraSubject.MATEMATICA,
    val studentGradeLevel: String = "3° Secundaria",
    val studyLanguage: StudyLanguage = StudyLanguage.ES_LATAM,
    val masteryMap: Map<PizarraSubject, SubjectMasteryLevel> = PizarraSubject.entries.associateWith { SubjectMasteryLevel.NOVATO },
    val activePanePrompt: String = "",
    val selectedPresetId: String = WhiteboardSolverCatalog.presetsFor(PizarraSubject.MATEMATICA).first().id,
    val fieldValues: Map<String, String> = defaultFieldsMap(WhiteboardSolverCatalog.presetsFor(PizarraSubject.MATEMATICA).first()),
    val solverResult: SolverResult? = null,
    val isCalculatorOpen: Boolean = false,
    val calcExpression: String = "",
    val calcResult: String = "",
    val calcError: String? = null,
    val aiExercise: WhiteboardExercise? = null,
    val isGeneratingExercise: Boolean = false,
    val studentProcedureInput: String = "",
    val isCheckingProcedure: Boolean = false,
    val procedureCheckResult: ProcedureCheckResult? = null
) {
    val activeMastery: SubjectMasteryLevel
        get() = masteryMap[selectedSubject] ?: SubjectMasteryLevel.NOVATO

    val availablePresets: List<FormulaSolverPreset>
        get() = WhiteboardSolverCatalog.presetsFor(selectedSubject)

    val activePreset: FormulaSolverPreset
        get() = availablePresets.firstOrNull { it.id == selectedPresetId } ?: availablePresets.first()
}

private fun defaultFieldsMap(preset: FormulaSolverPreset): Map<String, String> =
    preset.fields.associate { it.key to it.defaultValue }

class WhiteboardViewModel(
    private val tutorGateway: TutorGateway
) : ViewModel() {

    private val _uiState = MutableStateFlow(WhiteboardUiState())
    val uiState: StateFlow<WhiteboardUiState> = _uiState.asStateFlow()

    fun syncPreferences(preferences: AppPreferences) {
        val gradeAvailable = PizarraSubject.availableForGrade(preferences.studentGrade)
        val userFiltered = preferences.pizarraSelectedSubjects
            .filter { it in gradeAvailable }
            .sortedBy { it.ordinal }
        val enabled = userFiltered.ifEmpty { gradeAvailable }
        val currentSelected = _uiState.value.selectedSubject
        val nextSelected = if (currentSelected in enabled) currentSelected else enabled.first()
        val presetChanged = nextSelected != currentSelected
        val nextPreset = if (presetChanged) {
            WhiteboardSolverCatalog.presetsFor(nextSelected).first()
        } else {
            _uiState.value.activePreset
        }

        _uiState.value = _uiState.value.copy(
            enabledSubjects = enabled,
            selectedSubject = nextSelected,
            studentGradeLevel = preferences.studentGrade,
            studyLanguage = preferences.studyLanguage,
            masteryMap = preferences.pizarraMasteryMap,
            selectedPresetId = nextPreset.id,
            fieldValues = if (presetChanged) defaultFieldsMap(nextPreset) else _uiState.value.fieldValues,
            solverResult = if (presetChanged) null else _uiState.value.solverResult
        )
    }

    fun selectSubject(subject: PizarraSubject) {
        if (subject !in _uiState.value.enabledSubjects) return
        if (subject == _uiState.value.selectedSubject) return
        val firstPreset = WhiteboardSolverCatalog.presetsFor(subject).first()
        _uiState.value = _uiState.value.copy(
            selectedSubject = subject,
            selectedPresetId = firstPreset.id,
            fieldValues = defaultFieldsMap(firstPreset),
            solverResult = null,
            aiExercise = null,
            procedureCheckResult = null,
            studentProcedureInput = ""
        )
    }

    fun selectPreset(presetId: String) {
        val preset = _uiState.value.availablePresets.firstOrNull { it.id == presetId } ?: return
        _uiState.value = _uiState.value.copy(
            selectedPresetId = preset.id,
            fieldValues = defaultFieldsMap(preset),
            solverResult = null
        )
    }

    fun updateFieldValue(key: String, value: String) {
        val next = _uiState.value.fieldValues.toMutableMap().apply { put(key, value) }
        _uiState.value = _uiState.value.copy(fieldValues = next)
    }

    fun solveCurrentPreset() {
        val preset = _uiState.value.activePreset
        val parsed = preset.fields.associate { field ->
            val raw = _uiState.value.fieldValues[field.key]?.replace(",", ".")?.trim().orEmpty()
            val d = raw.toDoubleOrNull() ?: field.defaultValue.toDoubleOrNull() ?: 1.0
            field.key to d
        }
        val res = preset.solveFn(parsed)
        _uiState.value = _uiState.value.copy(solverResult = res)
    }

    fun updateActivePanePrompt(prompt: String) {
        _uiState.value = _uiState.value.copy(activePanePrompt = prompt)
    }

    // ==================== NON-AI BASIC CALCULATOR ====================
    fun toggleCalculator(open: Boolean? = null) {
        val target = open ?: !_uiState.value.isCalculatorOpen
        _uiState.value = _uiState.value.copy(isCalculatorOpen = target)
    }

    fun updateCalcExpression(raw: String) {
        _uiState.value = _uiState.value.copy(
            calcExpression = raw,
            calcError = null
        )
    }

    fun appendCalcToken(token: String) {
        _uiState.value = _uiState.value.copy(
            calcExpression = _uiState.value.calcExpression + token,
            calcError = null
        )
    }

    fun backspaceCalc() {
        val curr = _uiState.value.calcExpression
        if (curr.isNotEmpty()) {
            _uiState.value = _uiState.value.copy(
                calcExpression = curr.dropLast(1),
                calcError = null
            )
        }
    }

    fun clearCalc() {
        _uiState.value = _uiState.value.copy(
            calcExpression = "",
            calcResult = "",
            calcError = null
        )
    }

    fun evaluateCalc() {
        val expr = _uiState.value.calcExpression
        val evaluated = NoviqCalculatorEvaluator.evaluate(expr)
        evaluated.fold(
            onSuccess = { value ->
                _uiState.value = _uiState.value.copy(
                    calcResult = value,
                    calcError = null
                )
            },
            onFailure = { err ->
                _uiState.value = _uiState.value.copy(
                    calcResult = "",
                    calcError = err.message ?: "Error en operación"
                )
            }
        )
    }

    // ==================== AI EXERCISE + PROCEDURE REVIEWER ====================
    fun generateAiExercise() {
        if (_uiState.value.isGeneratingExercise) return
        val state = _uiState.value
        val topicHint = state.activePreset.title
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isGeneratingExercise = true,
                procedureCheckResult = null
            )
            val generated = runCatching {
                tutorGateway.generateWhiteboardExercise(
                    subject = state.selectedSubject,
                    branch = state.selectedSubject.displayName,
                    topic = topicHint,
                    gradeLevel = state.studentGradeLevel,
                    masteryLevel = state.activeMastery,
                    studyLanguage = state.studyLanguage
                )
            }.getOrElse {
                buildFallbackWhiteboardExercise(
                    subject = state.selectedSubject,
                    branch = state.selectedSubject.displayName,
                    topic = topicHint,
                    gradeLevel = state.studentGradeLevel,
                    masteryLevel = state.activeMastery,
                    studyLanguage = state.studyLanguage
                )
            }
            _uiState.value = _uiState.value.copy(
                aiExercise = generated,
                isGeneratingExercise = false
            )
        }
    }

    fun updateStudentProcedure(text: String) {
        _uiState.value = _uiState.value.copy(studentProcedureInput = text)
    }

    fun checkStudentProcedure() {
        val state = _uiState.value
        val procedure = state.studentProcedureInput.trim()
        if (procedure.isBlank() || state.isCheckingProcedure) return
        val statement = state.aiExercise?.problemStatement
            ?: state.solverResult?.let { "${it.formulaTitle}: ${it.substitutedExpression}" }
            ?: state.activePreset.title
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isCheckingProcedure = true)
            val checked = runCatching {
                tutorGateway.evaluateStudentProcedure(
                    subject = state.selectedSubject,
                    problemStatement = statement,
                    studentProcedure = procedure,
                    gradeLevel = state.studentGradeLevel,
                    masteryLevel = state.activeMastery,
                    studyLanguage = state.studyLanguage
                )
            }.getOrElse {
                buildFallbackProcedureCheck(
                    problemStatement = statement,
                    studentProcedure = procedure,
                    studyLanguage = state.studyLanguage
                )
            }
            _uiState.value = _uiState.value.copy(
                procedureCheckResult = checked,
                isCheckingProcedure = false
            )
        }
    }
}
