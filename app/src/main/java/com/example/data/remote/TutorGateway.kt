package com.example.data.remote

import android.graphics.Bitmap
import com.example.data.model.AutoModelTier
import com.example.data.model.PedagogicalMode
import com.example.data.model.StudyMessage
import com.example.data.model.SubjectArea
import kotlinx.coroutines.flow.Flow

data class TutorRequest(
    val subject: SubjectArea,
    val pedagogicalMode: PedagogicalMode,
    val userPrompt: String,
    val studentName: String,
    val gradeLevel: String,
    val history: List<StudyMessage> = emptyList(),
    val attachedImage: Bitmap? = null,
    val preferredModelTier: AutoModelTier = AutoModelTier.AUTO_PRO_FLASH
)

data class DynamicWelcomeContent(
    val greeting: String,
    val subtitle: String,
    val suggestions: List<String>,
    val isGenerative: Boolean = true
)

/**
 * Clean modular gateway abstraction for tutoring requests.
 * Requests are mediated through Firebase AI Logic + App Check attestation
 * with automatic quota-aware model scaling and zero client-side API keys.
 */
interface TutorGateway {
    fun streamTutorResponse(request: TutorRequest): Flow<String>
    suspend fun generateVoiceReply(request: TutorRequest): String
    suspend fun generateDynamicWelcome(
        studentName: String,
        subject: SubjectArea,
        timePeriod: String
    ): DynamicWelcomeContent
}
