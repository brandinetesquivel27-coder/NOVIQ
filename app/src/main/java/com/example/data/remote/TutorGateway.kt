package com.example.data.remote

import android.graphics.Bitmap
import com.example.data.model.AutoModelTier
import com.example.data.model.PedagogicalMode
import com.example.data.model.StudyMessage
import com.example.data.model.StudySummaryFormat
import com.example.data.model.StudySummaryResult
import com.example.data.model.SubjectArea
import com.example.data.model.buildOfflineQuickSummary
import com.example.data.repository.StudyLanguage
import kotlinx.coroutines.flow.Flow

data class TutorRequest(
    val subject: SubjectArea,
    val pedagogicalMode: PedagogicalMode,
    val userPrompt: String,
    val studentName: String,
    val gradeLevel: String,
    val history: List<StudyMessage> = emptyList(),
    val attachedImage: Bitmap? = null,
    val preferredModelTier: AutoModelTier = AutoModelTier.AUTO_ECO_LITE,
    val studyLanguage: StudyLanguage = StudyLanguage.ES_LATAM,
    val includeSources: Boolean = true,
    val deepResearchEnabled: Boolean = false
)

data class DynamicWelcomeContent(
    val greeting: String,
    val subtitle: String,
    val suggestions: List<String>,
    val isGenerative: Boolean = true
)

enum class ErrorDiagnosticCategory(val label: String) {
    SIGN_ERROR("Error de signos"),
    INVERTED_FORMULA("Fórmula invertida"),
    UNIT_CONFUSION("Confusión de unidades"),
    PARTIAL_READING("Lectura parcial")
}

data class ReinforcementExercise(
    val id: String,
    val subject: SubjectArea,
    val topic: String,
    val difficultyLabel: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val optionDiagnostics: List<ErrorDiagnosticCategory>,
    val stepByStepHint: String,
    val diagnosticExplanation: String,
    val takeAwayRules: List<String> = emptyList(),
    val isGenerative: Boolean = false
)

interface TutorGateway {
    fun streamTutorResponse(request: TutorRequest): Flow<String>
    suspend fun generateVoiceReply(request: TutorRequest): String
    suspend fun generateDynamicWelcome(
        studentName: String,
        subject: SubjectArea,
        timePeriod: String
    ): DynamicWelcomeContent

    suspend fun generateReinforcementExercise(
        subject: SubjectArea,
        topic: String,
        difficultyLabel: String = "Intermedio"
    ): ReinforcementExercise? = null

    suspend fun generateReinforcementBatch(
        subject: SubjectArea,
        difficultyLabel: String = "Intermedio",
        count: Int = 6,
        excludeQuestions: List<String> = emptyList()
    ): List<ReinforcementExercise> = emptyList()

    suspend fun generateQuickSummary(
        subject: SubjectArea,
        sourceText: String,
        format: StudySummaryFormat,
        studentName: String = "Estudiante"
    ): StudySummaryResult = buildOfflineQuickSummary(
        subject = subject,
        sourceText = sourceText,
        format = format,
        studentName = studentName
    )
}
