package com.example.data.remote

import android.graphics.Bitmap
import android.util.Log
import androidx.core.graphics.scale
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException as AiQuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.TextPart
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private const val TAG = "StudyImageGenerator"
private const val PRIMARY_IMAGE_MODEL = "gemini-nano-banana-2.1"
private const val PRO_IMAGE_MODEL = "gemini-3-pro-image"
private const val FAST_IMAGE_MODEL = "gemini-3.1-flash-lite-image"
private const val PRIMARY_IMAGE_TIMEOUT_MS = 45_000L
private const val FALLBACK_IMAGE_TIMEOUT_MS = 40_000L

class StudyImageGenerator {

    private val primaryImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_IMAGE_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private val proImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRO_IMAGE_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private val fastFallbackImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FAST_IMAGE_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    suspend fun generateStudyDiagram(prompt: String): Bitmap = withContext(Dispatchers.IO) {
        val cleanPrompt = prompt.trim()
        require(cleanPrompt.isNotEmpty()) { "Describe el diagrama o esquema que quieres crear." }

        val educationalPrompt =
            "Crea un esquema o diagrama educativo limpio, moderno y muy legible en español para un estudiante de secundaria sobre: $cleanPrompt. " +
                "Usa fondo limpio, etiquetas claras, flechas ordenadas y estilo didáctico sin ruido visual."

        return@withContext executeImageGeneration(
            buildContent = { text(educationalPrompt) },
            timeoutMessage = "La creación del esquema tardó más de lo esperado. Intenta con una descripción más breve."
        )
    }

    suspend fun editStudyDiagram(sourceBitmap: Bitmap, instruction: String): Bitmap = withContext(Dispatchers.IO) {
        val cleanInstruction = instruction.trim()
        require(cleanInstruction.isNotEmpty()) { "Indica qué cambio quieres hacer en el esquema o imagen." }

        val scaled = downscaleIfNeeded(sourceBitmap)
        return@withContext executeImageGeneration(
            buildContent = {
                image(scaled)
                text("Edita este esquema o imagen educativa siguiendo esta instrucción en español: $cleanInstruction")
            },
            timeoutMessage = "La edición tardó más de lo esperado. Verifica tu conexión e inténtalo de nuevo."
        )
    }

    private suspend fun executeImageGeneration(
        buildContent: com.google.firebase.ai.type.Content.Builder.() -> Unit,
        timeoutMessage: String
    ): Bitmap {
        val inputContent = content(init = buildContent)
        var lastError: Exception? = null

        val attempts = listOf(
            PRIMARY_IMAGE_MODEL to (primaryImageModel to PRIMARY_IMAGE_TIMEOUT_MS),
            PRO_IMAGE_MODEL to (proImageModel to FALLBACK_IMAGE_TIMEOUT_MS),
            FAST_IMAGE_MODEL to (fastFallbackImageModel to FALLBACK_IMAGE_TIMEOUT_MS)
        )

        for ((modelName, modelAndTimeout) in attempts) {
            val (model, timeoutMs) = modelAndTimeout
            try {
                val response = withTimeout(timeoutMs) {
                    model.generateContent(inputContent)
                }
                extractBitmapOrNull(response)?.let { return it }
                extractTextNote(response)?.let { note ->
                    lastError = IllegalStateException(note)
                }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Image model ($modelName) timed out; trying next", e)
                lastError = e
            } catch (e: CancellationException) {
                throw e
            } catch (e: AiQuotaExceededException) {
                Log.w(TAG, "Image model ($modelName) quota exceeded; trying next", e)
                lastError = e
            } catch (e: Exception) {
                if (isAttestationError(e)) {
                    Log.e(TAG, "App Check error during image generation", e)
                    throw IllegalStateException(humanizeImageError(e), e)
                }
                Log.w(TAG, "Image model ($modelName) failed; trying next", e)
                lastError = e
            }
        }

        val finalError = lastError
        if (finalError is TimeoutCancellationException) {
            throw IllegalStateException(timeoutMessage)
        }
        throw IllegalStateException(
            finalError?.let(::humanizeImageError)
                ?: "No se pudo generar el esquema visual. Verifica la configuración del servicio o intenta con otra descripción."
        )
    }

    private fun extractBitmapOrNull(response: GenerateContentResponse): Bitmap? {
        for (candidate in response.candidates) {
            val part = candidate.content.parts.filterIsInstance<ImagePart>().firstOrNull()
            if (part != null) return part.image
        }
        return null
    }

    private fun extractTextNote(response: GenerateContentResponse): String? {
        return response.candidates
            .flatMap { it.content.parts }
            .filterIsInstance<TextPart>()
            .joinToString(" ") { it.text }
            .trim()
            .takeIf { it.isNotBlank() }
    }

    private fun isAttestationError(e: Exception): Boolean {
        val msg = e.message.orEmpty().lowercase()
        return msg.contains("app check") ||
            msg.contains("appcheck") ||
            msg.contains("attestation") ||
            msg.contains("token is invalid")
    }

    private fun humanizeImageError(e: Exception): String {
        val raw = (e.localizedMessage ?: e.message.orEmpty()).trim()
        val lower = raw.lowercase()
        return when {
            lower.contains("billing") || lower.contains("blaze") || lower.contains("pay-as-you-go") ->
                "La generación de imágenes requiere el plan Blaze (facturación activa) en Firebase para completar esta solicitud."
            lower.contains("quota") || lower.contains("429") ->
                "El generador de esquemas está ocupado en este momento. Intenta en unos segundos."
            isAttestationError(e) ->
                "App Check rechazó la verificación para generar esquemas en este dispositivo."
            lower.contains("403") || lower.contains("forbidden") || lower.contains("permission") ->
                "Acceso denegado (403) al modelo de imagen. Suele requerir plan Blaze o permisos del modelo en Firebase."
            raw.isNotBlank() -> raw
            else -> "No se pudo completar la creación del esquema. Intenta nuevamente."
        }
    }

    private fun downscaleIfNeeded(bitmap: Bitmap): Bitmap {
        val maxDim = 1280
        if (bitmap.width <= maxDim && bitmap.height <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height)
        val w = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val h = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return bitmap.scale(w, h)
    }
}
