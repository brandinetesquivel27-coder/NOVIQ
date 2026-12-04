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
    GUIDED_LEARNING(
        label = "Aprendizaje guiado",
        instructionHint = "Descompón el tema en etapas socráticas cortas, confirma qué comprende el estudiante en cada paso y adapta tus pistas antes de avanzar."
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
        displayName = "Noviq Automático (3.5 Flash Lite)",
        modelId = "gemini-3.5-flash-lite",
        description = "Motor Gemini 3.5 Flash Lite disponible para todos, incluido Modo Invitado."
    ),
    AUTO_ECO_LITE(
        displayName = "Noviq Rápido (3.5 Flash Lite)",
        modelId = "gemini-3.5-flash-lite",
        description = "Respuestas ágiles con Gemini 3.5 Flash Lite para todos los estudiantes."
    ),
    AUTO_DEEP_REASONING(
        displayName = "Razonamiento Profundo (3.8 Flash + Decision)",
        modelId = "gemini-3.8-flash",
        description = "Motores Gemini 3.8 Flash y Gemini Decision exclusivos para cuentas verificadas."
    )
}

enum class QuotaUsageMode(
    val label: String,
    val costPercent: Long,
    val rechargeMillis: Long,
    val rechargeLabel: String
) {
    FAST(
        label = "Rápido",
        costPercent = 2L,
        rechargeMillis = 75L * 60L * 1000L, // 1 hora con 15 minutos
        rechargeLabel = "1 h 15 min"
    ),
    AUTO(
        label = "Automático",
        costPercent = 3L,
        rechargeMillis = 100L * 60L * 1000L, // 1 hora con 40 minutos
        rechargeLabel = "1 h 40 min"
    ),
    DEEP(
        label = "Profundo",
        costPercent = 5L,
        rechargeMillis = 165L * 60L * 1000L, // 2 horas con 45 minutos
        rechargeLabel = "2 h 45 min"
    ),
    VOICE(
        label = "Voz",
        costPercent = 2L,
        rechargeMillis = 75L * 60L * 1000L, // 1 hora con 15 minutos (modo rápido)
        rechargeLabel = "1 h 15 min"
    )
}

@Keep
@IgnoreExtraProperties
data class DailyUsage(
    @DocumentId val id: String = "unified",
    val userId: String = "",
    val windowStartMillis: Long = 0L,
    val usedPercent: Long = 0L,
    val maxPercent: Long = DEFAULT_MAX_PERCENT,
    val cooldownStartMillis: Long = 0L,
    val fastBlockedUntilMillis: Long = 0L,
    val autoBlockedUntilMillis: Long = 0L,
    val deepBlockedUntilMillis: Long = 0L,
    val dateKey: String = "",
    val dailyUsedPercent: Long = 0L,
    val dailyLimitPercent: Long = DEFAULT_DAILY_LIMIT_PERCENT,
    val weekKey: String = "",
    val weeklyUsedPercent: Long = 0L,
    val weeklyLimitPercent: Long = DEFAULT_WEEKLY_LIMIT_PERCENT,
    val textTurnsUsed: Long = 0L,
    val voiceTurnsUsed: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectiveCycleEndMillis(): Long {
        if (cooldownStartMillis > 0L) return cooldownStartMillis
        if (windowStartMillis <= 0L || usedPercent <= 0L) return 0L
        return windowStartMillis + SIX_HOUR_WINDOW_MS
    }

    fun isSixHourWindowExpired(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (windowStartMillis <= 0L || usedPercent <= 0L) return false
        return (nowMillis - windowStartMillis) >= SIX_HOUR_WINDOW_MS
    }

    fun isInRechargePhase(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (usedPercent <= 0L && fastBlockedUntilMillis <= nowMillis && autoBlockedUntilMillis <= nowMillis && deepBlockedUntilMillis <= nowMillis) {
            return false
        }
        return usedPercent >= maxPercent || isSixHourWindowExpired(nowMillis)
    }

    fun effectiveBlockedUntilFor(mode: QuotaUsageMode, nowMillis: Long = System.currentTimeMillis()): Long {
        val explicitBlock = when (mode) {
            QuotaUsageMode.FAST, QuotaUsageMode.VOICE -> fastBlockedUntilMillis
            QuotaUsageMode.AUTO -> autoBlockedUntilMillis
            QuotaUsageMode.DEEP -> deepBlockedUntilMillis
        }
        val cycleBoundaryBlock = if (usedPercent >= maxPercent) {
            val start = if (cooldownStartMillis > 0L) cooldownStartMillis else windowStartMillis
            if (start > 0L) start + mode.rechargeMillis else 0L
        } else if (isSixHourWindowExpired(nowMillis)) {
            val end = windowStartMillis + SIX_HOUR_WINDOW_MS
            end + mode.rechargeMillis
        } else {
            0L
        }
        return maxOf(explicitBlock, cycleBoundaryBlock)
    }

    fun remainingRechargeMillisFor(mode: QuotaUsageMode, nowMillis: Long = System.currentTimeMillis()): Long {
        val blockedUntil = effectiveBlockedUntilFor(mode, nowMillis)
        return (blockedUntil - nowMillis).coerceAtLeast(0L)
    }

    fun isDailyLimitReached(): Boolean = dailyUsedPercent >= dailyLimitPercent

    fun isWeeklyLimitReached(): Boolean = weeklyUsedPercent >= weeklyLimitPercent

    fun isModeAvailable(mode: QuotaUsageMode, nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (isDailyLimitReached() || isWeeklyLimitReached()) return false
        val blockedRem = remainingRechargeMillisFor(mode, nowMillis)
        if (blockedRem > 0L) return false
        if (isInRechargePhase(nowMillis)) {
            // Once the recharge time for this specific mode finishes, it can start a new 6h cycle.
            return true
        }
        return usedPercent < maxPercent
    }

    /**
     * Displayed percentage on the 1% - 100% general usage bar.
     * Shows 0 when completely untouched or freshly recharged; otherwise 1..100%.
     */
    fun displayedUsedPercent(nowMillis: Long = System.currentTimeMillis()): Int {
        if (usedPercent <= 0L) return 0
        if (isInRechargePhase(nowMillis) && remainingRechargeMillisFor(QuotaUsageMode.FAST, nowMillis) == 0L) {
            // Fast mode already recharged and ready for a fresh cycle
            return 0
        }
        return usedPercent.coerceIn(1L, maxPercent).toInt()
    }

    fun displayedRemainingPercent(nowMillis: Long = System.currentTimeMillis()): Int {
        return (maxPercent.toInt() - displayedUsedPercent(nowMillis)).coerceIn(0, maxPercent.toInt())
    }

    fun generalUsageRatio(nowMillis: Long = System.currentTimeMillis()): Float {
        return (displayedUsedPercent(nowMillis).toFloat() / maxPercent.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    }

    val remainingPercent: Int
        get() = displayedRemainingPercent()

    val usedPercentInt: Int
        get() = displayedUsedPercent()

    val remainingTextMessages: Int
        get() = (remainingPercent / QuotaUsageMode.FAST.costPercent.toInt()).coerceAtLeast(0)

    val remainingVoiceTurns: Int
        get() = (remainingPercent / QuotaUsageMode.VOICE.costPercent.toInt()).coerceAtLeast(0)

    val isTextLimitReached: Boolean
        get() = !isModeAvailable(QuotaUsageMode.FAST)

    val isVoiceLimitReached: Boolean
        get() = !isModeAvailable(QuotaUsageMode.VOICE)

    val textUsageRatio: Float
        get() = generalUsageRatio()

    val voiceUsageRatio: Float
        get() = generalUsageRatio()

    val recommendedTextTier: AutoModelTier
        get() = if (generalUsageRatio() >= 0.78f) AutoModelTier.AUTO_ECO_LITE else AutoModelTier.AUTO_PRO_FLASH

    val recommendedVoiceTier: AutoModelTier
        get() = if (generalUsageRatio() >= 0.78f) AutoModelTier.AUTO_ECO_LITE else AutoModelTier.AUTO_PRO_FLASH

    fun remainingActiveWindowMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        if (windowStartMillis <= 0L || usedPercent <= 0L || usedPercent >= maxPercent) return 0L
        val target = windowStartMillis + SIX_HOUR_WINDOW_MS
        return (target - nowMillis).coerceAtLeast(0L)
    }

    fun formatDurationShort(millis: Long): String {
        if (millis <= 0L) return "Listo ahora"
        val totalMinutes = ((millis + 59_999L) / 60_000L).coerceAtLeast(1L)
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        return when {
            hours > 0L && mins > 0L -> "$hours h $mins min"
            hours > 0L -> "$hours h"
            else -> "$mins min"
        }
    }

    fun formatWindowCountdown(nowMillis: Long = System.currentTimeMillis()): String {
        if (usedPercent <= 0L) {
            return "Ventana de 6 h al 0% (lista)"
        }
        val fastRem = remainingRechargeMillisFor(QuotaUsageMode.FAST, nowMillis)
        val autoRem = remainingRechargeMillisFor(QuotaUsageMode.AUTO, nowMillis)
        val deepRem = remainingRechargeMillisFor(QuotaUsageMode.DEEP, nowMillis)
        if (isInRechargePhase(nowMillis)) {
            return when {
                fastRem > 0L -> "Recarga Rápido en ${formatDurationShort(fastRem)}"
                autoRem > 0L -> "Rápido listo · Auto en ${formatDurationShort(autoRem)}"
                deepRem > 0L -> "Auto listo · Profundo en ${formatDurationShort(deepRem)}"
                else -> "Recarga completa disponible"
            }
        }
        val activeRem = remainingActiveWindowMillis(nowMillis)
        return "Ventana 6 h: ${formatDurationShort(activeRem)}"
    }

    fun friendlyLimitMessageFor(mode: QuotaUsageMode, nowMillis: Long = System.currentTimeMillis()): String {
        if (isWeeklyLimitReached()) {
            return "Alcanzaste tu límite semanal de energía Noviq ($weeklyLimitPercent%). Se renueva al iniciar la próxima semana."
        }
        if (isDailyLimitReached()) {
            return "Alcanzaste tu límite diario de energía Noviq ($dailyLimitPercent%). Tu cupo diario se renueva mañana."
        }
        val rem = remainingRechargeMillisFor(mode, nowMillis)
        if (rem > 0L) {
            val fastReadyHint = if (mode != QuotaUsageMode.FAST && isModeAvailable(QuotaUsageMode.FAST, nowMillis)) {
                " Mientras tanto, ya puedes usar Modo Rápido."
            } else {
                ""
            }
            return "Modo ${mode.label} en recarga (${mode.rechargeLabel}). Disponible en ${formatDurationShort(rem)}.$fastReadyHint"
        }
        return ""
    }

    fun friendlyTextLimitMessage(nowMillis: Long = System.currentTimeMillis()): String =
        friendlyLimitMessageFor(QuotaUsageMode.FAST, nowMillis)

    fun friendlyVoiceLimitMessage(nowMillis: Long = System.currentTimeMillis()): String =
        friendlyLimitMessageFor(QuotaUsageMode.VOICE, nowMillis)

    companion object {
        const val SIX_HOUR_WINDOW_MS = 6L * 60L * 60L * 1000L
        const val FIVE_HOUR_WINDOW_MS = SIX_HOUR_WINDOW_MS
        const val DEFAULT_MAX_PERCENT = 100L
        const val DEFAULT_DAILY_LIMIT_PERCENT = 400L
        const val DEFAULT_WEEKLY_LIMIT_PERCENT = 2400L

        fun modeFromEngine(
            engineModeName: String,
            deepReasoningOverride: Boolean = false
        ): QuotaUsageMode = when {
            deepReasoningOverride -> QuotaUsageMode.DEEP
            engineModeName == "DEEP_ARGON" -> QuotaUsageMode.DEEP
            engineModeName == "AUTO_REASONING" -> QuotaUsageMode.AUTO
            else -> QuotaUsageMode.FAST
        }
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
    val badges: List<AchievementBadge> = emptyList(),
    val dayStatsByDate: Map<String, StudyDayStats> = emptyMap()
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
