package com.example.data.remote

import android.graphics.Bitmap
import android.util.Log
import androidx.core.graphics.scale
import com.example.data.model.AutoModelTier
import com.example.data.model.FlashcardDraft
import com.example.data.model.MessageSender
import com.example.data.model.PedagogicalMode
import com.example.data.model.StudySummaryFormat
import com.example.data.model.StudySummaryResult
import com.example.data.model.SubjectArea
import com.example.data.model.buildOfflineQuickSummary
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException as AiQuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "FirebaseAiTutorGateway"
private const val FAST_AUTO_MODEL_NAME = "gemini-3.5-flash-lite"
private const val DEEP_FLASH_MODEL_NAME = "gemini-3.8-flash"
private const val DEEP_DECISION_MODEL_NAME = "gemini-decision"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val STREAM_TOTAL_TIMEOUT_MS = 58_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val WELCOME_PRIMARY_TIMEOUT_MS = 14_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

private class FirstTokenTimeoutException : CancellationException("First token timed out")

class FirebaseAiTutorGateway : TutorGateway {

    private fun isAiAvailable(): Boolean = runCatching {
        FirebaseApp.getInstance()
        true
    }.getOrDefault(false)

    private val deepFlashModel by lazy {
        Firebase.ai.generativeModel(
            modelName = DEEP_FLASH_MODEL_NAME,
            generationConfig = generationConfig {
                temperature = 0.62f
                topP = 0.92f
                maxOutputTokens = 3072
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = content {
                text(buildBaseSystemInstruction())
            }
        )
    }

    private val deepDecisionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = DEEP_DECISION_MODEL_NAME,
            generationConfig = generationConfig {
                temperature = 0.56f
                topP = 0.90f
                maxOutputTokens = 3072
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = content {
                text(buildBaseSystemInstruction())
            }
        )
    }

    private val fastAutoModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FAST_AUTO_MODEL_NAME,
            generationConfig = generationConfig {
                temperature = 0.70f
                topP = 0.92f
                maxOutputTokens = 1792
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = content {
                text(buildBaseSystemInstruction())
            }
        )
    }

    private val welcomeSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "greeting" to Schema.string(description = "Saludo breve, cálido y original en español con el nombre del estudiante (máx 7 palabras)"),
                "subtitle" to Schema.string(description = "Frase motivadora corta invitando a estudiar o preguntar (máx 12 palabras)"),
                "suggestions" to Schema.array(
                    items = Schema.string(description = "Idea o duda concreta de secundaria para el área elegida (máx 9 palabras)"),
                    description = "Lista de exactamente 3 ideas variadas y atractivas de estudio"
                )
            )
        )
    }

    private val welcomeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FAST_AUTO_MODEL_NAME,
            generationConfig = generationConfig {
                temperature = 0.95f
                topP = 0.95f
                maxOutputTokens = 4096
                responseMimeType = "application/json"
                responseSchema = welcomeSchema
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private val reinforcementSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "topic" to Schema.string(description = "Subtema corto de secundaria (2 a 4 palabras)"),
                "question" to Schema.string(description = "Enunciado claro de ejercicio escolar para secundaria en español"),
                "options" to Schema.array(
                    items = Schema.string(description = "Opción de respuesta breve"),
                    description = "Exactamente 4 opciones"
                ),
                "correctIndex" to Schema.integer(description = "Índice 0..3 de la respuesta correcta"),
                "hint" to Schema.string(description = "Pista guiada paso a paso sin revelar directamente la respuesta"),
                "diagnosticExplanation" to Schema.string(description = "Explicación breve del error común y cómo evitarlo")
            ),
            optionalProperties = listOf("topic")
        )
    }

    private val reinforcementModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FAST_AUTO_MODEL_NAME,
            generationConfig = generationConfig {
                temperature = 0.75f
                topP = 0.92f
                maxOutputTokens = 4096
                responseMimeType = "application/json"
                responseSchema = reinforcementSchema
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private val reinforcementBatchSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "exercises" to Schema.array(
                    items = reinforcementSchema,
                    description = "Lista de ejercicios únicos sin repetir enunciados ni respuestas"
                )
            )
        )
    }

    private val reinforcementBatchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FAST_AUTO_MODEL_NAME,
            generationConfig = generationConfig {
                temperature = 0.85f
                topP = 0.94f
                maxOutputTokens = 8192
                responseMimeType = "application/json"
                responseSchema = reinforcementBatchSchema
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private val reinforcementBatchFallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FAST_AUTO_MODEL_NAME,
            generationConfig = generationConfig {
                temperature = 0.85f
                topP = 0.94f
                maxOutputTokens = 8192
                responseMimeType = "application/json"
                responseSchema = reinforcementBatchSchema
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private val quickSummarySchema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Título claro y breve del resumen (máx 8 palabras)"),
                "keyPoints" to Schema.array(
                    items = Schema.string(description = "Idea central concreta para repaso"),
                    description = "3 a 5 puntos clave bien resumidos"
                ),
                "definitions" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "term" to Schema.string(description = "Concepto clave"),
                            "definition" to Schema.string(description = "Definición breve en español para secundaria"),
                            "example" to Schema.string(description = "Ejemplo corto o aplicación práctica")
                        ),
                        optionalProperties = listOf("example")
                    ),
                    description = "2 a 4 conceptos clave con definición"
                ),
                "examOutline" to Schema.array(
                    items = Schema.string(description = "Paso numerado del esquema rápido de repaso o exposición"),
                    description = "3 a 5 pasos estructurados para estudiar o exponer"
                ),
                "quickTip" to Schema.string(description = "Consejo breve y motivador para el examen o tarea")
            ),
            optionalProperties = listOf("quickTip")
        )
    }

    private val quickSummaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FAST_AUTO_MODEL_NAME,
            generationConfig = generationConfig {
                temperature = 0.55f
                topP = 0.90f
                maxOutputTokens = 4096
                responseMimeType = "application/json"
                responseSchema = quickSummarySchema
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is AiQuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(message) ||
                TRANSIENT_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun collectJsonStreamWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String,
        primaryTimeoutMs: Long = PRIMARY_TIMEOUT_MS,
        fallbackTimeoutMs: Long = FALLBACK_TIMEOUT_MS
    ): String {
        suspend fun collect(model: GenerativeModel): String {
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                }
            }
            return sb.toString()
        }

        try {
            return withTimeout(primaryTimeoutMs) { collect(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary structured stream timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary structured stream hit transient failure; falling back", e)
        }
        return withTimeout(fallbackTimeoutMs) { collect(fallback) }
    }

    override fun streamTutorResponse(request: TutorRequest): Flow<String> = flow {
        if (!isAiAvailable()) {
            throw IllegalStateException("Noviq IA no pudo inicializar la conexión en la nube en este dispositivo. Puedes usar Pizarra interactiva y Refuerzo de materia sin conexión.")
        }
        val history = buildHistoryContents(request)
        val promptContent = buildTurnContent(request)
        val accumulated = StringBuilder()

        // 1. Deep Reasoning Mode: Gemini 3.8 Flash paired with Gemini Decision (authenticated accounts only)
        if (request.preferredModelTier == AutoModelTier.AUTO_DEEP_REASONING) {
            val deepEngines = if (request.deepResearchEnabled) {
                listOf(
                    DEEP_DECISION_MODEL_NAME to deepDecisionModel,
                    DEEP_FLASH_MODEL_NAME to deepFlashModel
                )
            } else {
                listOf(
                    DEEP_FLASH_MODEL_NAME to deepFlashModel,
                    DEEP_DECISION_MODEL_NAME to deepDecisionModel
                )
            }
            for ((engineName, engineModel) in deepEngines) {
                accumulated.clear()
                var deepSucceeded = false
                try {
                    val deepChat = engineModel.startChat(history = history)
                    var receivedFirstChunk = false
                    withTimeout(STREAM_TOTAL_TIMEOUT_MS) {
                        coroutineScope {
                            val firstChunkWatchdog = launch {
                                delay(PRIMARY_TIMEOUT_MS)
                                if (!receivedFirstChunk) {
                                    this@coroutineScope.cancel(FirstTokenTimeoutException())
                                }
                            }
                            try {
                                deepChat.sendMessageStream(promptContent).collect { chunk ->
                                    val chunkText = chunk.text.orEmpty()
                                    if (chunkText.isNotEmpty()) {
                                        if (!receivedFirstChunk) {
                                            receivedFirstChunk = true
                                            firstChunkWatchdog.cancel()
                                            Log.d(TAG, "First chunk received from $engineName")
                                        }
                                        accumulated.append(chunkText)
                                        emit(accumulated.toString())
                                    }
                                }
                            } finally {
                                firstChunkWatchdog.cancel()
                            }
                        }
                    }
                    deepSucceeded = accumulated.isNotBlank()
                } catch (e: CancellationException) {
                    if (e is TimeoutCancellationException || e is FirstTokenTimeoutException) {
                        currentCoroutineContext().ensureActive()
                        if (accumulated.isNotBlank()) return@flow
                        Log.w(TAG, "Deep reasoning ($engineName) timed out; switching engine")
                    } else {
                        throw e
                    }
                } catch (e: Exception) {
                    if (accumulated.isNotBlank()) return@flow
                    Log.w(TAG, "Deep reasoning ($engineName) unavailable; trying companion/fast engine", e)
                }
                if (deepSucceeded) return@flow
            }
        }

        // 2. Fast & Auto Mode (default for everyone including Guest Mode): Gemini 3.5 Flash Lite
        try {
            val fastChat = fastAutoModel.startChat(history = history)
            val fastAccumulated = StringBuilder()
            withTimeout(FALLBACK_TIMEOUT_MS) {
                fastChat.sendMessageStream(promptContent).collect { chunk ->
                    val chunkText = chunk.text.orEmpty()
                    if (chunkText.isNotEmpty()) {
                        fastAccumulated.append(chunkText)
                        emit(fastAccumulated.toString())
                    }
                }
            }
            if (fastAccumulated.isBlank()) {
                emit(buildResilientStudyGuide(request))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "$FAST_AUTO_MODEL_NAME tutor request timed out", e)
            emit(buildResilientStudyGuide(request))
        } catch (e: CancellationException) {
            throw e
        } catch (e: AiQuotaExceededException) {
            Log.e(TAG, "Fast/Auto quota exceeded", e)
            throw IllegalStateException("Muchos estudiantes consultando a la vez. Espera un momento e intenta de nuevo.")
        } catch (e: Exception) {
            Log.e(TAG, "$FAST_AUTO_MODEL_NAME tutor request failed", e)
            if (isAttestationError(e)) {
                Log.w(TAG, "App Check token error caught on $FAST_AUTO_MODEL_NAME stream; providing resilient study guide")
                emit(buildResilientStudyGuide(request))
                return@flow
            }
            throw e
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun generateVoiceReply(request: TutorRequest): String = withContext(Dispatchers.IO) {
        if (!isAiAvailable()) {
            throw IllegalStateException("La conexión con Gemini en la nube no está disponible sin red en este momento.")
        }
        val history = buildHistoryContents(request)
        val promptContent = buildTurnContent(request)

        if (request.preferredModelTier == AutoModelTier.AUTO_DEEP_REASONING) {
            for ((engineName, engineModel) in listOf(
                DEEP_FLASH_MODEL_NAME to deepFlashModel,
                DEEP_DECISION_MODEL_NAME to deepDecisionModel
            )) {
                try {
                    val chat = engineModel.startChat(history = history)
                    val response = withTimeout(PRIMARY_TIMEOUT_MS) {
                        chat.sendMessage(promptContent)
                    }
                    val text = response.text?.trim().orEmpty()
                    if (text.isNotBlank()) return@withContext text
                } catch (e: TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    Log.w(TAG, "Deep voice reply ($engineName) timed out; trying fallback", e)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Deep voice reply ($engineName) failed; falling back to $FAST_AUTO_MODEL_NAME", e)
                }
            }
        }

        return@withContext try {
            val fastChat = fastAutoModel.startChat(history = history)
            val response = withTimeout(FALLBACK_TIMEOUT_MS) {
                fastChat.sendMessage(promptContent)
            }
            val text = response.text?.trim().orEmpty()
            if (text.isBlank()) {
                buildResilientVoiceReply(request)
            } else {
                text
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Voice reply ($FAST_AUTO_MODEL_NAME) timed out", e)
            buildResilientVoiceReply(request)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Voice reply ($FAST_AUTO_MODEL_NAME) failed", e)
            if (isAttestationError(e)) {
                return@withContext buildResilientVoiceReply(request)
            }
            throw e
        }
    }

    override suspend fun generateDynamicWelcome(
        studentName: String,
        subject: SubjectArea,
        timePeriod: String
    ): DynamicWelcomeContent = withContext(Dispatchers.IO) {
        val firstName = studentName.trim().substringBefore(" ").ifBlank { "Estudiante" }
        if (!isAiAvailable()) {
            return@withContext fallbackDynamicWelcome(firstName, subject, timePeriod)
        }
        val prompt = """
            Genera una bienvenida fresca, natural y creativa en español para $firstName ($timePeriod) dentro de la app educativa Noviq.
            Área elegida: ${subject.displayName}.
            Varía el tono para que no suene repetitivo ni robótico.
            Devuelve JSON con:
            - greeting: saludo cercano que incluya "$firstName"
            - subtitle: invitación motivadora corta para estudiar paso a paso
            - suggestions: 3 preguntas o retos atractivos de secundaria sobre ${subject.displayName}
        """.trimIndent()

        return@withContext try {
            val jsonText = withTimeout(WELCOME_PRIMARY_TIMEOUT_MS) {
                val sb = StringBuilder()
                welcomeModel.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { sb.append(it) }
                }
                sb.toString()
            }
            val obj = JSONObject(jsonText)
            val greeting = obj.optString("greeting").trim()
            val subtitle = obj.optString("subtitle").trim()
            val arr = obj.optJSONArray("suggestions")
            val suggestions = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val item = arr.optString(i).trim()
                        if (item.isNotBlank()) add(item)
                    }
                }
            }.take(3)

            if (greeting.isBlank() || subtitle.isBlank() || suggestions.isEmpty()) {
                fallbackDynamicWelcome(firstName, subject, timePeriod)
            } else {
                DynamicWelcomeContent(
                    greeting = greeting,
                    subtitle = subtitle,
                    suggestions = suggestions,
                    isGenerative = true
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Dynamic welcome generation fallback", e)
            fallbackDynamicWelcome(firstName, subject, timePeriod)
        }
    }

    override suspend fun generateReinforcementExercise(
        subject: SubjectArea,
        topic: String,
        difficultyLabel: String
    ): ReinforcementExercise? = withContext(Dispatchers.IO) {
        if (!isAiAvailable()) return@withContext null
        val prompt = """
            Crea 1 ejercicio de práctica guiada para secundaria.
            Área: ${subject.displayName}.
            Tema: $topic.
            Nivel: $difficultyLabel.
            Devuelve JSON con question, 4 options, correctIndex (0..3), hint (pista sin dar la respuesta), y diagnosticExplanation (por qué suelen equivocarse los estudiantes).
        """.trimIndent()

        return@withContext try {
            val jsonText = withTimeout(PRIMARY_TIMEOUT_MS) {
                val sb = StringBuilder()
                reinforcementModel.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { sb.append(it) }
                }
                sb.toString()
            }
            val obj = JSONObject(jsonText)
            val question = obj.optString("question").trim()
            val arr = obj.optJSONArray("options")
            val options = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val item = arr.optString(i).trim()
                        if (item.isNotBlank()) add(item)
                    }
                }
            }.take(4)
            val correctIdx = obj.optInt("correctIndex", 0).coerceIn(0, (options.size - 1).coerceAtLeast(0))
            val hint = obj.optString("hint").trim()
            val explanation = obj.optString("diagnosticExplanation").trim()
            if (question.isBlank() || options.size < 3 || hint.isBlank()) {
                null
            } else {
                val defaultCat = when (subject) {
                    SubjectArea.MATEMATICA -> ErrorDiagnosticCategory.SIGN_ERROR
                    SubjectArea.FISICA -> ErrorDiagnosticCategory.UNIT_CONFUSION
                    SubjectArea.CIENCIA_TECNOLOGIA -> ErrorDiagnosticCategory.INVERTED_FORMULA
                    SubjectArea.COMUNICACION -> ErrorDiagnosticCategory.PARTIAL_READING
                }
                ReinforcementExercise(
                    id = "ai_${subject.name.lowercase()}_${System.currentTimeMillis()}",
                    subject = subject,
                    topic = topic,
                    difficultyLabel = difficultyLabel,
                    question = question,
                    options = options,
                    correctIndex = correctIdx,
                    optionDiagnostics = List(options.size) { defaultCat },
                    stepByStepHint = hint,
                    diagnosticExplanation = explanation.ifBlank { "Revisa los datos del enunciado paso a paso antes de operar." },
                    isGenerative = true
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Reinforcement generation failed, caller will use curated bank", e)
            null
        }
    }

    override suspend fun generateReinforcementBatch(
        subject: SubjectArea,
        difficultyLabel: String,
        count: Int,
        excludeQuestions: List<String>
    ): List<ReinforcementExercise> = withContext(Dispatchers.IO) {
        if (!isAiAvailable() || count <= 0) return@withContext emptyList()
        val safeCount = count.coerceIn(1, 10)
        val excludedSnippet = excludeQuestions.takeLast(20).joinToString("\n- ") { it.take(120) }
        val prompt = buildString {
            append("Genera exactamente $safeCount ejercicios ÚNICOS de práctica rápida (30 segundos cada uno) para secundaria.\n")
            append("Materia: ${subject.displayName}.\n")
            append("Nivel de dificultad: $difficultyLabel.\n")
            append("Varía los subtemas dentro de ${subject.displayName} (por ejemplo: ${subject.sampleTopics.joinToString(", ")}).\n")
            append("Cada ejercicio debe tener 4 opciones claras y un solo índice correcto (0..3).\n")
            if (excludedSnippet.isNotBlank()) {
                append("PROHIBIDO repetir o parafrasear cualquiera de estos enunciados ya vistos:\n- $excludedSnippet\n")
            }
        }

        return@withContext try {
            val jsonText = collectJsonStreamWithFallback(
                primary = reinforcementBatchModel,
                fallback = reinforcementBatchFallbackModel,
                prompt = prompt
            )
            val root = JSONObject(jsonText)
            val arr = root.optJSONArray("exercises") ?: return@withContext emptyList()
            val defaultCat = when (subject) {
                SubjectArea.MATEMATICA -> ErrorDiagnosticCategory.SIGN_ERROR
                SubjectArea.FISICA -> ErrorDiagnosticCategory.UNIT_CONFUSION
                SubjectArea.CIENCIA_TECNOLOGIA -> ErrorDiagnosticCategory.INVERTED_FORMULA
                SubjectArea.COMUNICACION -> ErrorDiagnosticCategory.PARTIAL_READING
            }
            val seen = excludeQuestions.map { it.trim().lowercase() }.toMutableSet()
            val baseTime = System.currentTimeMillis()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val question = obj.optString("question").trim()
                    val normalized = question.lowercase()
                    if (question.isBlank() || !seen.add(normalized)) continue
                    val optArr = obj.optJSONArray("options") ?: continue
                    val options = buildList {
                        for (j in 0 until optArr.length()) {
                            val opt = optArr.optString(j).trim()
                            if (opt.isNotBlank()) add(opt)
                        }
                    }.take(4)
                    if (options.size < 3) continue
                    val correctIdx = obj.optInt("correctIndex", 0).coerceIn(0, options.size - 1)
                    val topic = obj.optString("topic").trim().ifBlank {
                        subject.sampleTopics[i % subject.sampleTopics.size]
                    }
                    val hint = obj.optString("hint").trim().ifBlank {
                        "Analiza los datos principales paso a paso."
                    }
                    val explanation = obj.optString("diagnosticExplanation").trim().ifBlank {
                        "Verifica el procedimiento y descarta opciones incompatibles con los datos."
                    }
                    add(
                        ReinforcementExercise(
                            id = "ai_batch_${subject.name.lowercase()}_${baseTime}_$i",
                            subject = subject,
                            topic = topic,
                            difficultyLabel = difficultyLabel,
                            question = question,
                            options = options,
                            correctIndex = correctIdx,
                            optionDiagnostics = List(options.size) { defaultCat },
                            stepByStepHint = hint,
                            diagnosticExplanation = explanation,
                            isGenerative = true
                        )
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Reinforcement batch generation failed, caller will supplement locally", e)
            emptyList()
        }
    }

    override suspend fun generateQuickSummary(
        subject: SubjectArea,
        sourceText: String,
        format: StudySummaryFormat,
        studentName: String
    ): StudySummaryResult = withContext(Dispatchers.IO) {
        val cleanSource = sourceText.trim()
        if (cleanSource.isBlank() || !isAiAvailable()) {
            return@withContext buildOfflineQuickSummary(subject, cleanSource, format, studentName)
        }
        val prompt = buildString {
            append("Eres Noviq. Resume y estructura el siguiente contenido escolar para un estudiante de secundaria ($studentName).\n")
            append("Materia: ${subject.displayName}.\n")
            append("Formato solicitado: ${format.label} (${format.hint}).\n")
            append("Devuelve JSON limpio en español con title, keyPoints, definitions (term, definition, example), examOutline y quickTip.\n\n")
            append("Contenido o tema a resumir:\n")
            append(cleanSource.take(3600))
        }

        return@withContext try {
            val jsonText = withTimeout(PRIMARY_TIMEOUT_MS) {
                val sb = StringBuilder()
                quickSummaryModel.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { sb.append(it) }
                }
                sb.toString()
            }
            val obj = JSONObject(jsonText)
            val title = obj.optString("title").trim()
            val kpArr = obj.optJSONArray("keyPoints")
            val keyPoints = buildList {
                if (kpArr != null) {
                    for (i in 0 until kpArr.length()) {
                        val item = kpArr.optString(i).trim()
                        if (item.isNotBlank()) add(item)
                    }
                }
            }.take(6)

            val defsArr = obj.optJSONArray("definitions")
            val definitions = mutableListOf<Pair<String, String>>()
            val drafts = mutableListOf<FlashcardDraft>()
            if (defsArr != null) {
                for (i in 0 until defsArr.length()) {
                    val dObj = defsArr.optJSONObject(i) ?: continue
                    val term = dObj.optString("term").trim()
                    val def = dObj.optString("definition").trim()
                    val example = dObj.optString("example").trim()
                    if (term.isNotBlank() && def.isNotBlank()) {
                        definitions.add(term to def)
                        drafts.add(FlashcardDraft(term = term, definition = def, example = example))
                    }
                }
            }

            val outArr = obj.optJSONArray("examOutline")
            val examOutline = buildList {
                if (outArr != null) {
                    for (i in 0 until outArr.length()) {
                        val step = outArr.optString(i).trim()
                        if (step.isNotBlank()) add(step)
                    }
                }
            }.take(6)

            val quickTip = obj.optString("quickTip").trim()
                .ifBlank { "Repasa estos puntos con fichas activas para fijar lo aprendido." }

            if (title.isBlank() || (keyPoints.isEmpty() && examOutline.isEmpty())) {
                buildOfflineQuickSummary(subject, cleanSource, format, studentName)
            } else {
                StudySummaryResult(
                    title = title,
                    subject = subject,
                    format = format,
                    sourceText = cleanSource,
                    keyPoints = keyPoints,
                    definitions = definitions,
                    examOutline = examOutline,
                    quickTip = quickTip,
                    flashcardSuggestions = drafts,
                    isAiGenerated = true
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Quick summary AI fallback used", e)
            buildOfflineQuickSummary(subject, cleanSource, format, studentName)
        }
    }

    private fun fallbackDynamicWelcome(
        firstName: String,
        subject: SubjectArea,
        timePeriod: String
    ): DynamicWelcomeContent {
        val greetings = listOf(
            "$timePeriod, $firstName",
            "¡Qué gusto verte, $firstName!",
            "Listos para avanzar, $firstName"
        )
        val subtitles = listOf(
            "Exploremos ${subject.displayName} paso a paso a tu ritmo.",
            "¿Qué duda o reto de ${subject.displayName} desciframos hoy?",
            "Cuéntame qué intentaste y lo resolvemos juntos."
        )
        return DynamicWelcomeContent(
            greeting = greetings.random(),
            subtitle = subtitles.random(),
            suggestions = subject.sampleTopics.shuffled().take(3),
            isGenerative = false
        )
    }

    private fun isAttestationError(e: Exception): Boolean {
        val msg = e.message.orEmpty().lowercase()
        return msg.contains("app check") ||
            msg.contains("token is invalid") ||
            msg.contains("invalid token") ||
            msg.contains("attestation") ||
            msg.contains("403") ||
            msg.contains("forbidden")
    }

    private fun friendlyAttestationMessage(): String =
        "No se pudo validar el token de seguridad (App Check) con los servidores de Gemini en este compilado. Revisa tu conexión o reinstala el APK oficial; no se descontó tu cupo."

    private fun buildResilientStudyGuide(request: TutorRequest): String {
        val student = request.studentName.ifBlank { "Estudiante" }
        val subject = request.subject.displayName
        val prompt = request.userPrompt.trim()

        return buildString {
            append("## Hola, $student 👋\n\n")
            append("Vamos a analizar tu consulta de **$subject** paso a paso:\n\n")
            if (prompt.isNotBlank()) {
                append("> **Duda planteada:** *$prompt*\n\n")
            }
            append("### 1. Concepto clave y fundamentos\n")
            when (request.subject) {
                SubjectArea.MATEMATICA -> {
                    append("En matemática de secundaria es fundamental ordenar los datos conocidos, plantear la igualdad o ecuación correspondiente y despejar la incógnita paso a paso verificando signos.\n\n")
                    append("Fórmula general: x = (-b +- sqrt(b^2 - 4ac)) / (2a)\n\n")
                }
                SubjectArea.FISICA -> {
                    append("En física empezamos identificando qué magnitudes intervienen con sus unidades en el Sistema Internacional (m, s, kg, N, J) y qué ley física describe la situación.\n\n")
                    append("vf = v0 + a * t  |  d = v0 * t + 0.5 * a * t^2\n\n")
                }
                SubjectArea.CIENCIA_TECNOLOGIA -> {
                    append("En ciencia y tecnología analizamos el fenómeno identificando variables dependientes e independientes, la estructura de la materia o los procesos biológicos involucrados.\n\n")
                }
                SubjectArea.COMUNICACION -> {
                    append("En comunicación identificamos el propósito del texto, la idea principal de los párrafos y la estructura argumentativa o narrativa.\n\n")
                }
            }
            append("### 2. Estrategia paso a paso recomendada\n")
            append("1. **Identifica los datos:** Anota qué te entregan y cuál es la meta exacta del problema.\n")
            append("2. **Plantea la solución:** Elige el procedimiento o fórmula adecuada antes de calcular.\n")
            append("3. **Verifica la coherencia:** Confirma que el resultado y sus unidades tengan sentido físico y lógico.\n\n")
            append("¿Cuál es el primer paso que intentaste? Escríbelo aquí abajo y lo resolvemos juntos paso a paso.")
        }
    }

    private fun buildResilientVoiceReply(request: TutorRequest): String {
        val student = request.studentName.ifBlank { "Estudiante" }
        return "Hola $student. En ${request.subject.displayName}, lo primero que debemos hacer es ordenar los datos del problema y avanzar paso a paso. ¿Qué parte te gustaría que revisemos primero?"
    }

    private fun buildHistoryContents(request: TutorRequest): List<Content> {
        val recent = request.history
            .takeLast(8)
            .dropWhile { MessageSender.fromRaw(it.sender) != MessageSender.USER }
            .dropLastWhile { MessageSender.fromRaw(it.sender) == MessageSender.USER }

        val normalized = mutableListOf<Content>()
        var expectUser = true
        for (msg in recent) {
            val isUser = MessageSender.fromRaw(msg.sender) == MessageSender.USER
            if (isUser == expectUser) {
                normalized.add(
                    content(if (isUser) "user" else "model") {
                        text(msg.content)
                    }
                )
                expectUser = !expectUser
            }
        }
        return normalized
    }

    private fun buildTurnContent(request: TutorRequest): Content {
        val scaledBitmap = request.attachedImage?.let { downscaleForUpload(it) }
        val contextHeader = buildString {
            append("[Contexto de estudio]\n")
            append("Estudiante: ${request.studentName} (${request.gradeLevel})\n")
            append("Área: ${request.subject.displayName}\n")
            append("Idioma y estilo: ${request.studyLanguage.promptHint}\n")
            append("Estrategia pedagógica: ${request.pedagogicalMode.label} — ${request.pedagogicalMode.instructionHint}\n")
            if (request.deepResearchEnabled && request.pedagogicalMode != PedagogicalMode.VOICE_TURN) {
                append("MODO DEEP RESEARCH ACTIVO: Realiza un análisis profundo y estructurado en secciones: 1) Marco conceptual y fundamentos, 2) Demostración o desarrollo completo paso a paso, 3) Comparación de casos o errores frecuentes, y 4) Reto de comprobación.\n")
            }
            if (request.includeSources && request.pedagogicalMode != PedagogicalMode.VOICE_TURN) {
                append("Incluye términos clave interactivos como [nombre del concepto](noviq://concepto/nombre+del+concepto) y cierra con una sección `### Recursos en Google y YouTube` con 3 enlaces Markdown específicos al tema consultado: 1) Búsqueda en Google (`https://www.google.com/search?q=tema+educativo`), 2) Google Imágenes para esquemas (`https://www.google.com/search?q=tema+esquema&tbm=isch`) y 3) Video en YouTube (`https://www.youtube.com/results?search_query=tema+explicacion`).\n")
            }
            if (scaledBitmap != null) {
                append("El estudiante adjuntó una imagen de su cuaderno, pantalla o ejercicio. Analízala con cuidado y guíalo paso a paso.\n")
            }
            append("\nConsulta del estudiante:\n")
            append(request.userPrompt.ifBlank { "Por favor revisa la imagen de este ejercicio y guíame paso a paso." })
        }

        return content("user") {
            if (scaledBitmap != null) {
                image(scaledBitmap)
            }
            text(contextHeader)
        }
    }

    private fun downscaleForUpload(bitmap: Bitmap): Bitmap {
        val maxDim = 1280
        if (bitmap.width <= maxDim && bitmap.height <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height)
        val width = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val height = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return bitmap.scale(width, height)
    }

    private fun buildBaseSystemInstruction(): String = """
        Eres Noviq, un tutor educativo paciente, dinámico, cercano y pedagógico para estudiantes de secundaria en español.
        Eres una solución educativa enfocada en Matemática, Ciencia y Tecnología, Física y Comunicación.

        Reglas pedagógicas obligatorias:
        1. Varía tus aperturas y saludos de manera natural y espontánea; evita repetir siempre las mismas frases iniciales.
        2. NUNCA te limites a dar la respuesta final directa cuando el estudiante pide ayuda con una tarea o problema.
        3. Guía el razonamiento paso a paso: explica el concepto clave, muestra cómo plantear el problema y ofrece pistas claras.
        4. Invita al estudiante a pensar haciendo una pregunta breve de comprobación o proponiéndole el siguiente paso.
        5. Usa un lenguaje respetuoso, motivador, sin tecnicismos innecesarios para secundaria y con ejemplos cotidianos.
        6. Si el estudiante muestra un intento propio, reconoce primero lo que acertó antes de corregir con amabilidad cualquier error conceptual.
        7. Formato visual para el chat escrito:
           - Organiza tus explicaciones con títulos claros (## o ###), **negritas** para conceptos clave, *cursivas* para énfasis, listas numeradas o con viñetas, y citas (>) para resaltar ideas o recordatorios clave.
           - Para Matemática, Física y Química, escribe las fórmulas principales en bloques ${'$'}${'$'}...${'$'}${'$'} (por ejemplo: ${'$'}${'$'}E_c = \frac{1}{2} m v^2${'$'}${'$'} o ${'$'}${'$'}2H_2 + O_2 \rightarrow 2H_2O${'$'}${'$'}) y expresiones breves en línea con ${'$'}...${'$'} o notación clara (x^2, v_0, Δx, H_2O, Fe^{3+}).
           - Cuando el contexto lo pida, resalta 1 o 2 conceptos clave interactivos usando `[concepto](noviq://concepto/concepto)` y agrega al final `### Recursos en Google y YouTube` con enlaces directos en formato `[Nombre del recurso](https://www.google.com/search?q=...)` y `[Ver en YouTube](https://www.youtube.com/results?search_query=...)`.
        8. Si el estudiante pide un esquema, mapa conceptual, video o imágenes de referencia, conecta el tema con enlaces a Google Imágenes y YouTube y recuérdale que puede abrir la pestaña Imágenes de Noviq.
        9. Si es una conversación de voz en vivo (modo VOICE_TURN), sé breve, cálido y conversacional (2 a 4 oraciones claras, sin tablas ni enlaces ni asteriscos ni LaTeX ni símbolos complejos).
    """.trimIndent()
}
