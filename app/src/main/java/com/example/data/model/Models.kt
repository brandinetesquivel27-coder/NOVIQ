package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class SubjectArea(
    val displayName: String,
    val shortName: String,
    val description: String,
    val sampleTopics: List<String>
) {
    MATEMATICA(
        displayName = "Matemática",
        shortName = "Matemática",
        description = "Álgebra, geometría, trigonometría, funciones y razonamiento lógico paso a paso.",
        sampleTopics = listOf(
            "Ecuaciones cuadráticas paso a paso",
            "Teorema de Pitágoras y triángulos notables",
            "Funciones lineales y gráficas",
            "Porcentajes, proporcionalidad y estadística"
        )
    ),
    CIENCIA_TECNOLOGIA(
        displayName = "Ciencia y Tecnología",
        shortName = "CyT",
        description = "Biología celular, química, ecología, método científico y soluciones tecnológicas.",
        sampleTopics = listOf(
            "La célula, genética y ADN",
            "Enlaces químicos y balanceo de ecuaciones",
            "Método científico y diseño experimental",
            "Energías renovables y ecosistemas"
        )
    ),
    FISICA(
        displayName = "Física",
        shortName = "Física",
        description = "Cinemática, leyes de Newton, trabajo, energía, electricidad y ondas.",
        sampleTopics = listOf(
            "MRU y MRUV con análisis de gráficas",
            "Leyes de Newton y diagramas de cuerpo libre",
            "Conservación de la energía mecánica",
            "Ley de Ohm y circuitos básicos"
        )
    ),
    COMUNICACION(
        displayName = "Comunicación",
        shortName = "Comunicación",
        description = "Comprensión lectora, argumentación, redacción académica y exposición oral.",
        sampleTopics = listOf(
            "Cómo redactar un texto argumentativo",
            "Identificar idea principal e inferencias",
            "Cohesión, conectores y ortografía",
            "Preparar una exposición académica"
        )
    );

    companion object {
        fun fromRaw(raw: String?): SubjectArea =
            entries.firstOrNull { it.name == raw } ?: MATEMATICA
    }
}

enum class PedagogicalMode(
    val label: String,
    val instructionHint: String
) {
    STEP_BY_STEP(
        label = "Paso a paso",
        instructionHint = "Explica el procedimiento por etapas numeradas y haz una pregunta corta de verificación al final."
    ),
    HINT(
        label = "Dame una pista",
        instructionHint = "No entregues la respuesta final todavía: ofrece solo la primera pista o pregunta guía para que el estudiante razone."
    ),
    REASONING_CHECK(
        label = "Revisa mi idea",
        instructionHint = "Evalúa con paciencia el razonamiento del estudiante, valida lo que hizo bien y señala con amabilidad dónde ajustar el paso."
    ),
    VOICE_TURN(
        label = "Voz en vivo",
        instructionHint = "Responde como en una llamada de estudio natural en español claro, en 2 a 4 oraciones breves y sin formato markdown complejo ni símbolos difíciles de pronunciar."
    ),
    GENERAL(
        label = "Guía general",
        instructionHint = "Guía al estudiante con claridad pedagógica y ejemplos cotidianos."
    );

    companion object {
        fun fromRaw(raw: String?): PedagogicalMode =
            entries.firstOrNull { it.name == raw } ?: STEP_BY_STEP
    }
}

enum class SessionMode {
    TEXT,
    VOICE;

    companion object {
        fun fromRaw(raw: String?): SessionMode =
            entries.firstOrNull { it.name == raw } ?: TEXT
    }
}

enum class MessageSender {
    USER,
    TUTOR;

    companion object {
        fun fromRaw(raw: String?): MessageSender =
            entries.firstOrNull { it.name == raw } ?: TUTOR
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Estudiante",
    val gradeLevel: String = "3° Secundaria",
    val preferredSubject: String = SubjectArea.MATEMATICA.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class AutoModelTier(
    val displayName: String,
    val modelId: String,
    val description: String
) {
    AUTO_PRO_FLASH(
        displayName = "Noviq Flash (Automático)",
        modelId = "gemini-3.8-flash",
        description = "Modelo principal multimodal para explicaciones paso a paso, fotos y fórmulas."
    ),
    AUTO_ECO_LITE(
        displayName = "Noviq Ligero (Escala automática)",
        modelId = "gemini-3.5-flash-lite",
        description = "Escalado automático para mantener fluidez y cuidar tus ventanas de 5 h, día y semana."
    ),
    AUTO_DEEP_REASONING(
        displayName = "Noviq Profundo (Argon)",
        modelId = "gemini-4-argon",
        description = "Razonamiento STEM profundo para problemas complejos, con respaldo automático a Flash."
    )
}

@Keep
@IgnoreExtraProperties
data class DailyUsage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val windowStartMillis: Long = 0L,
    val windowTextUsed: Long = 0L,
    val windowVoiceUsed: Long = 0L,
    val windowTextLimit: Long = DEFAULT_WINDOW_TEXT_LIMIT,
    val windowVoiceLimit: Long = DEFAULT_WINDOW_VOICE_LIMIT,
    val dateKey: String = "",
    val textMessagesUsed: Long = 0L,
    val voiceTurnsUsed: Long = 0L,
    val dailyTextLimit: Long = DEFAULT_DAILY_TEXT_LIMIT,
    val dailyVoiceLimit: Long = DEFAULT_DAILY_VOICE_LIMIT,
    val weekKey: String = "",
    val weeklyTextUsed: Long = 0L,
    val weeklyVoiceUsed: Long = 0L,
    val weeklyTextLimit: Long = DEFAULT_WEEKLY_TEXT_LIMIT,
    val weeklyVoiceLimit: Long = DEFAULT_WEEKLY_VOICE_LIMIT,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val remainingWindowText: Int
        get() = (windowTextLimit - windowTextUsed).coerceAtLeast(0L).toInt()

    val remainingWindowVoice: Int
        get() = (windowVoiceLimit - windowVoiceUsed).coerceAtLeast(0L).toInt()

    val remainingDailyText: Int
        get() = (dailyTextLimit - textMessagesUsed).coerceAtLeast(0L).toInt()

    val remainingDailyVoice: Int
        get() = (dailyVoiceLimit - voiceTurnsUsed).coerceAtLeast(0L).toInt()

    val remainingWeeklyText: Int
        get() = (weeklyTextLimit - weeklyTextUsed).coerceAtLeast(0L).toInt()

    val remainingWeeklyVoice: Int
        get() = (weeklyVoiceLimit - weeklyVoiceUsed).coerceAtLeast(0L).toInt()

    // Active bottleneck remaining values (minimum across 5h, daily, and weekly windows)
    val remainingTextMessages: Int
        get() = minOf(remainingWindowText, remainingDailyText, remainingWeeklyText)

    val remainingVoiceTurns: Int
        get() = minOf(remainingWindowVoice, remainingDailyVoice, remainingWeeklyVoice)

    val isWindowTextLimitReached: Boolean
        get() = windowTextUsed >= windowTextLimit

    val isWindowVoiceLimitReached: Boolean
        get() = windowVoiceUsed >= windowVoiceLimit

    val isDailyTextLimitReached: Boolean
        get() = textMessagesUsed >= dailyTextLimit

    val isDailyVoiceLimitReached: Boolean
        get() = voiceTurnsUsed >= dailyVoiceLimit

    val isWeeklyTextLimitReached: Boolean
        get() = weeklyTextUsed >= weeklyTextLimit

    val isWeeklyVoiceLimitReached: Boolean
        get() = weeklyVoiceUsed >= weeklyVoiceLimit

    val isTextLimitReached: Boolean
        get() = isWindowTextLimitReached || isDailyTextLimitReached || isWeeklyTextLimitReached

    val isVoiceLimitReached: Boolean
        get() = isWindowVoiceLimitReached || isDailyVoiceLimitReached || isWeeklyVoiceLimitReached

    val windowTextRatio: Float
        get() = (windowTextUsed.toFloat() / windowTextLimit.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    val dailyTextRatio: Float
        get() = (textMessagesUsed.toFloat() / dailyTextLimit.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    val weeklyTextRatio: Float
        get() = (weeklyTextUsed.toFloat() / weeklyTextLimit.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    val textUsageRatio: Float
        get() = maxOf(windowTextRatio, dailyTextRatio, weeklyTextRatio)

    val windowVoiceRatio: Float
        get() = (windowVoiceUsed.toFloat() / windowVoiceLimit.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    val dailyVoiceRatio: Float
        get() = (voiceTurnsUsed.toFloat() / dailyVoiceLimit.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    val weeklyVoiceRatio: Float
        get() = (weeklyVoiceUsed.toFloat() / weeklyVoiceLimit.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    val voiceUsageRatio: Float
        get() = maxOf(windowVoiceRatio, dailyVoiceRatio, weeklyVoiceRatio)

    /**
     * Automatically scales between standard Flash and Lite when any active window
     * (5-hour, daily, or weekly) reaches >= 75% usage so students get smooth replies.
     */
    val recommendedTextTier: AutoModelTier
        get() = if (textUsageRatio >= 0.75f) AutoModelTier.AUTO_ECO_LITE else AutoModelTier.AUTO_PRO_FLASH

    val recommendedVoiceTier: AutoModelTier
        get() = if (voiceUsageRatio >= 0.75f) AutoModelTier.AUTO_ECO_LITE else AutoModelTier.AUTO_PRO_FLASH

    fun remainingWindowRechargeMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        if (windowStartMillis <= 0L) return 0L
        val target = windowStartMillis + FIVE_HOUR_WINDOW_MS
        return (target - nowMillis).coerceAtLeast(0L)
    }

    fun formatWindowCountdown(nowMillis: Long = System.currentTimeMillis()): String {
        if (windowStartMillis <= 0L || (windowTextUsed == 0L && windowVoiceUsed == 0L)) {
            return "Bloque de 5 h completo"
        }
        val rem = remainingWindowRechargeMillis(nowMillis)
        if (rem <= 0L) return "Recarga disponible ahora"
        val totalMinutes = (rem / 60_000L).coerceAtLeast(1L)
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        return if (hours > 0L) {
            "Recarga en ${hours} h ${mins} min"
        } else {
            "Recarga en ${mins} min"
        }
    }

    fun friendlyTextLimitMessage(nowMillis: Long = System.currentTimeMillis()): String = when {
        isWeeklyTextLimitReached ->
            "Alcanzaste tu límite semanal de $weeklyTextLimit consultas escritas. Se renueva al iniciar la próxima semana."
        isDailyTextLimitReached ->
            "Alcanzaste tu límite diario de $dailyTextLimit consultas escritas. Tu cupo diario se renueva mañana."
        isWindowTextLimitReached ->
            "Completaste tu bloque de $windowTextLimit consultas en 5 horas. ${formatWindowCountdown(nowMillis)} automáticamente."
        else -> ""
    }

    fun friendlyVoiceLimitMessage(nowMillis: Long = System.currentTimeMillis()): String = when {
        isWeeklyVoiceLimitReached ->
            "Alcanzaste tu límite semanal de $weeklyVoiceLimit turnos de voz. Se renueva la próxima semana."
        isDailyVoiceLimitReached ->
            "Alcanzaste tu límite diario de $dailyVoiceLimit turnos de voz. Puedes seguir en el chat escrito o volver mañana."
        isWindowVoiceLimitReached ->
            "Completaste tu bloque de $windowVoiceLimit turnos de voz en 5 horas. ${formatWindowCountdown(nowMillis)} automáticamente."
        else -> ""
    }

    companion object {
        const val FIVE_HOUR_WINDOW_MS = 5L * 60L * 60L * 1000L
        const val DEFAULT_WINDOW_TEXT_LIMIT = 12L
        const val DEFAULT_WINDOW_VOICE_LIMIT = 6L
        const val DEFAULT_DAILY_TEXT_LIMIT = 30L
        const val DEFAULT_DAILY_VOICE_LIMIT = 15L
        const val DEFAULT_WEEKLY_TEXT_LIMIT = 140L
        const val DEFAULT_WEEKLY_VOICE_LIMIT = 70L
    }
}

@Keep
@IgnoreExtraProperties
data class StudyDayStats(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val mathSeconds: Long = 0L,
    val scienceSeconds: Long = 0L,
    val physicsSeconds: Long = 0L,
    val communicationSeconds: Long = 0L,
    val messagesCount: Long = 0L,
    val voiceTurnsCount: Long = 0L,
    val diagramsCreatedCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val totalSeconds: Long
        get() = mathSeconds + scienceSeconds + physicsSeconds + communicationSeconds

    fun secondsFor(subject: SubjectArea): Long = when (subject) {
        SubjectArea.MATEMATICA -> mathSeconds
        SubjectArea.CIENCIA_TECNOLOGIA -> scienceSeconds
        SubjectArea.FISICA -> physicsSeconds
        SubjectArea.COMUNICACION -> communicationSeconds
    }
}

data class SubjectProgressSlice(
    val subject: SubjectArea,
    val totalSeconds: Long,
    val shareRatio: Float
)

data class DailyConsistencyPoint(
    val dateKey: String,
    val shortDayLabel: String,
    val mathMinutes: Float,
    val scienceMinutes: Float,
    val physicsMinutes: Float,
    val communicationMinutes: Float
) {
    val totalMinutes: Float
        get() = mathMinutes + scienceMinutes + physicsMinutes + communicationMinutes
}

data class AchievementBadge(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean,
    val progressRatio: Float,
    val progressLabel: String
)

data class StudyProgressSummary(
    val totalStudySeconds: Long = 0L,
    val todayStudySeconds: Long = 0L,
    val currentStreakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val activeDaysCount: Int = 0,
    val totalMessages: Long = 0L,
    val totalVoiceTurns: Long = 0L,
    val totalDiagrams: Long = 0L,
    val subjectSlices: List<SubjectProgressSlice> = emptyList(),
    val last7Days: List<DailyConsistencyPoint> = emptyList(),
    val badges: List<AchievementBadge> = emptyList()
)

@Keep
@IgnoreExtraProperties
data class StudySession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "Nueva sesión",
    val subject: String = SubjectArea.MATEMATICA.name,
    val mode: String = SessionMode.TEXT.name,
    val messageCount: Long = 0L,
    val lastPreview: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sender: String = MessageSender.USER.name,
    val content: String = "",
    val pedagogicalMode: String = PedagogicalMode.STEP_BY_STEP.name,
    val hasImageAttachment: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LibraryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val subject: String = SubjectArea.MATEMATICA.name,
    val sourceSessionId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class SavedStudyImage(
    val id: String,
    val prompt: String,
    val filePath: String,
    val createdAtMillis: Long
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
