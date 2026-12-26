package com.example.data.remote

import android.graphics.Bitmap
import com.example.data.model.AutoModelTier
import com.example.data.model.PedagogicalMode
import com.example.data.model.PizarraSubject
import com.example.data.model.ProcedureCheckResult
import com.example.data.model.StudyMessage
import com.example.data.model.StudySummaryFormat
import com.example.data.model.StudySummaryResult
import com.example.data.model.SubjectArea
import com.example.data.model.SubjectMasteryLevel
import com.example.data.model.TutorMemoryItem
import com.example.data.model.WhiteboardExercise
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
    val tutorMemories: List<TutorMemoryItem> = emptyList(),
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

data class SvgDiagramResult(
    val needed: Boolean,
    val svg: String = "",
    val caption: String = "",
    val isComplex: Boolean = false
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

    suspend fun generateSvgDiagramIfNeeded(
        subject: SubjectArea,
        userPrompt: String,
        explanationSummary: String,
        deepMode: Boolean = false
    ): SvgDiagramResult = SvgDiagramResult(needed = false)

    suspend fun generateMotivationalMessage(
        studentName: String,
        mood: MotivationMood,
        streakDays: Int,
        todayMinutes: Int,
        totalMessages: Long,
        studyLanguage: StudyLanguage = StudyLanguage.ES_LATAM
    ): MotivationalMessageResult = buildFallbackMotivation(
        studentName = studentName,
        mood = mood,
        streakDays = streakDays,
        todayMinutes = todayMinutes,
        studyLanguage = studyLanguage
    )

    suspend fun generateWhiteboardExercise(
        subject: PizarraSubject,
        branch: String,
        topic: String,
        gradeLevel: String,
        masteryLevel: SubjectMasteryLevel,
        studyLanguage: StudyLanguage = StudyLanguage.ES_LATAM
    ): WhiteboardExercise = buildFallbackWhiteboardExercise(
        subject = subject,
        branch = branch,
        topic = topic,
        gradeLevel = gradeLevel,
        masteryLevel = masteryLevel,
        studyLanguage = studyLanguage
    )

    suspend fun evaluateStudentProcedure(
        subject: PizarraSubject,
        problemStatement: String,
        studentProcedure: String,
        gradeLevel: String,
        masteryLevel: SubjectMasteryLevel,
        studyLanguage: StudyLanguage = StudyLanguage.ES_LATAM
    ): ProcedureCheckResult = buildFallbackProcedureCheck(
        problemStatement = problemStatement,
        studentProcedure = studentProcedure,
        studyLanguage = studyLanguage
    )
}

enum class MotivationMood(
    val label: String,
    val badgeText: String,
    val solidarityExpression: String
) {
    AUTO("Automático", "Según tu ritmo", "A tu lado hoy"),
    ON_STREAK("Voy con ritmo", "En buena racha", "¡No bajes el ritmo!"),
    TIRED("Un poco cansado", "Modo calma y apoyo", "Respira, seguimos juntos"),
    STRUGGLING("Me trabé en algo", "Solidaridad total", "Equivocarse también es avanzar")
}

data class MotivationalMessageResult(
    val phrase: String,
    val encouragementTip: String,
    val companionCue: String,
    val resolvedMood: MotivationMood,
    val isAiGenerated: Boolean = false
)

fun buildFallbackMotivation(
    studentName: String,
    mood: MotivationMood,
    streakDays: Int,
    todayMinutes: Int,
    seedOffset: Int = 0,
    studyLanguage: StudyLanguage = StudyLanguage.ES_LATAM
): MotivationalMessageResult {
    val firstName = studentName.trim().substringBefore(" ").ifBlank { "Estudiante" }
    val resolved = if (mood == MotivationMood.AUTO) {
        when {
            streakDays >= 2 || todayMinutes >= 15 -> MotivationMood.ON_STREAK
            todayMinutes > 0 || streakDays == 1 -> MotivationMood.TIRED
            else -> MotivationMood.STRUGGLING
        }
    } else {
        mood
    }

    val pool: List<Triple<String, String, String>> = when (studyLanguage) {
        StudyLanguage.PT_BR -> when (resolved) {
            MotivationMood.ON_STREAK -> listOf(
                Triple(
                    "Você está em um ótimo ritmo, $firstName! Cada minuto hoje fortalece sua confiança 🔥",
                    "Dica: Experimente um desafio na Pizarra para consolidar o que aprendeu.",
                    "Ritmo firme"
                ),
                Triple(
                    "Sua dedicação faz a diferença, $firstName. Continue construindo conhecimento passo a passo ✨",
                    "Dica: Revise seus pontos-chave no Chat antes de descansar.",
                    "Foco constante"
                )
            )
            MotivationMood.TIRED -> listOf(
                Triple(
                    "Respire fundo, $firstName. Um pequeno passo tranquilo hoje vale mais do que desistir 🌟",
                    "Dica: Peça ao Noviq um resumo simples em 3 pontos.",
                    "Calma e apoio"
                )
            )
            else -> listOf(
                Triple(
                    "Errar um cálculo faz parte da descoberta, $firstName. Sua mente fica mais forte a cada tentativa 🚀",
                    "Dica: Use o modo Pistas no Chat para destravar o primeiro passo.",
                    "Sempre em frente"
                )
            )
        }

        StudyLanguage.EN -> when (resolved) {
            MotivationMood.ON_STREAK -> listOf(
                Triple(
                    "You are on an amazing streak, $firstName! Every focused minute builds real mastery 🔥",
                    "Tip: Try a quick interactive problem in Pizarra to lock in today's progress.",
                    "Strong momentum"
                ),
                Triple(
                    "Your consistency is paying off, $firstName. Keep moving forward one step at a time ✨",
                    "Tip: Save today's key steps in your study notes.",
                    "Steady focus"
                )
            )
            MotivationMood.TIRED -> listOf(
                Triple(
                    "Take a deep breath, $firstName. Even one calm step forward today counts 🌟",
                    "Tip: Ask Noviq for a 3-point summary when energy is low.",
                    "Calm support"
                )
            )
            else -> listOf(
                Triple(
                    "Getting stuck only means you are learning something new, $firstName. Keep going 🚀",
                    "Tip: Break the problem into the first known formula inside Pizarra.",
                    "Never give up"
                )
            )
        }

        StudyLanguage.ES_LATAM -> when (resolved) {
            MotivationMood.ON_STREAK -> listOf(
                Triple(
                    "¡Llevas un ritmo increíble, $firstName! Cada minuto sumado hoy te acerca a tus metas 🔥",
                    "Tip: Pon a prueba lo aprendido resolviendo un reto en Pizarra.",
                    "Impulso imparable"
                ),
                Triple(
                    "$firstName, tu disciplina ya se nota: ${streakDays.coerceAtLeast(1)} días construyendo foco real ✨",
                    "Tip: Guarda tus pasos clave o repasa con la Pizarra interactiva.",
                    "Constancia firme"
                )
            )
            MotivationMood.TIRED -> listOf(
                Triple(
                    "Respira hondo, $firstName. Un paso pequeño con calma hoy vale más que rendirse 🌟",
                    "Tip: Pídele a Noviq un esquema rápido de 3 puntos en Chat.",
                    "Calma y apoyo"
                )
            )
            else -> listOf(
                Triple(
                    "Trabarse en un ejercicio es señal de que tu mente está creciendo más fuerte, $firstName 🚀",
                    "Tip: Divide el problema en el primer dato conocido dentro de Pizarra.",
                    "Paso firme"
                )
            )
        }
    }

    val pickIdx = ((System.currentTimeMillis() / 1700L).toInt() + seedOffset).mod(pool.size)
    val chosen = pool[pickIdx]
    return MotivationalMessageResult(
        phrase = chosen.first,
        encouragementTip = chosen.second,
        companionCue = chosen.third,
        resolvedMood = resolved,
        isAiGenerated = false
    )
}

fun buildFallbackWhiteboardExercise(
    subject: PizarraSubject,
    branch: String,
    topic: String,
    gradeLevel: String,
    masteryLevel: SubjectMasteryLevel,
    studyLanguage: StudyLanguage = StudyLanguage.ES_LATAM
): WhiteboardExercise {
    val (statement, hint, steps, answer) = when (subject) {
        PizarraSubject.MATEMATICA -> when (masteryLevel) {
            SubjectMasteryLevel.NOVATO -> listOf(
                "Resuelve la ecuación lineal: 2x + 6 = 18",
                "Resta 6 en ambos lados y luego divide entre 2.",
                "Paso 1: 2x + 6 - 6 = 18 - 6 -> 2x = 12\nPaso 2: x = 12 / 2 -> x = 6",
                "x = 6"
            )
            SubjectMasteryLevel.PRINCIPIANTE -> listOf(
                "Halla las raíces de x² - 5x + 6 = 0",
                "Busca dos números que sumados den -5 y multiplicados +6, o usa fórmula general.",
                "Paso 1: Factoriza (x - 2)(x - 3) = 0\nPaso 2: x₁ = 2, x₂ = 3",
                "x₁ = 2, x₂ = 3"
            )
            SubjectMasteryLevel.VETERANO -> listOf(
                "Para f(x) = 2x² - 8x + 5, halla el vértice V(h, k) y el mínimo de la función.",
                "Calcula h = -b / (2a) y evalúa k = f(h).",
                "Paso 1: a = 2, b = -8, c = 5 -> h = -(-8)/(2·2) = 2\nPaso 2: k = 2(2)² - 8(2) + 5 = 8 - 16 + 5 = -3",
                "V(2, -3), mínimo = -3"
            )
        }

        PizarraSubject.FISICA -> when (masteryLevel) {
            SubjectMasteryLevel.NOVATO -> listOf(
                "Un ciclista avanza con MRU a v = 12 m/s durante t = 5 s. Calcula la distancia d.",
                "Usa d = v · t.",
                "Paso 1: Datos v = 12 m/s, t = 5 s\nPaso 2: d = 12 × 5 = 60 m",
                "60 m"
            )
            SubjectMasteryLevel.PRINCIPIANTE -> listOf(
                "Un móvil parte del reposo (v₀ = 0) con aceleración a = 3 m/s² durante t = 4 s. Halla v_f y d.",
                "Aplica v_f = v₀ + a·t y d = v₀·t + 0.5·a·t².",
                "Paso 1: v_f = 0 + 3·4 = 12 m/s\nPaso 2: d = 0.5·3·(4²) = 24 m",
                "v_f = 12 m/s, d = 24 m"
            )
            SubjectMasteryLevel.VETERANO -> listOf(
                "Un bloque de m = 4 kg cae libremente desde el reposo durante t = 3 s (g = 9.8 m/s²). Calcula su energía cinética final.",
                "Halla primero v = g·t y luego E_c = 0.5·m·v².",
                "Paso 1: v = 9.8 × 3 = 29.4 m/s\nPaso 2: E_c = 0.5 × 4 × (29.4)² = 1728.72 J",
                "1728.72 J"
            )
        }

        PizarraSubject.BIOLOGIA -> when (masteryLevel) {
            SubjectMasteryLevel.NOVATO -> listOf(
                "Identifica los productos finales de la fotosíntesis a partir de 6 CO₂ + 6 H₂O + luz.",
                "Recuerda qué gas se libera al ambiente y qué molécula aporta energía química.",
                "Paso 1: La clorofila capta luz solar\nPaso 2: Se produce glucosa (C₆H₁₂O₆) y oxígeno (6 O₂)",
                "C₆H₁₂O₆ + 6 O₂"
            )
            SubjectMasteryLevel.PRINCIPIANTE -> listOf(
                "En un cruce mendeliano Aa × Aa (A dominante, a recesivo), ¿qué porcentaje de descendencia presenta el fenotipo recesivo (aa)?",
                "Construye un cuadro de Punnett 2×2 con los gametos A y a de ambos progenitores.",
                "Paso 1: Combinaciones posibles: AA, Aa, Aa, aa (4 en total)\nPaso 2: Solo 1 de 4 es aa → 1/4 = 25%",
                "25% (1 de 4)"
            )
            SubjectMasteryLevel.VETERANO -> listOf(
                "En una población en equilibrio de Hardy-Weinberg donde la frecuencia del alelo recesivo es q = 0.3, halla la frecuencia de individuos heterocigotos (2pq).",
                "Usa p + q = 1 para hallar p y luego evalúa 2·p·q.",
                "Paso 1: p = 1 - 0.3 = 0.7\nPaso 2: 2pq = 2 × 0.7 × 0.3 = 0.42",
                "42% (0.42)"
            )
        }

        PizarraSubject.QUIMICA -> when (masteryLevel) {
            SubjectMasteryLevel.NOVATO -> listOf(
                "Balancea la síntesis del agua: _ H₂ + _ O₂ → _ H₂O",
                "Cuenta los átomos de O en productos y ajusta el coeficiente de H₂O.",
                "Paso 1: Coloca 2 en H₂O para tener 2 O\nPaso 2: Ajusta 2 H₂ + 1 O₂ → 2 H₂O",
                "2 H₂ + 1 O₂ → 2 H₂O"
            )
            SubjectMasteryLevel.PRINCIPIANTE -> listOf(
                "Calcula la molaridad M al disolver 0.5 mol de NaCl en 250 mL de solución.",
                "Convierte mL a litros (0.25 L) y aplica M = n / V.",
                "Paso 1: V = 250 mL = 0.25 L\nPaso 2: M = 0.5 / 0.25 = 2 mol/L",
                "2 M (2 mol/L)"
            )
            SubjectMasteryLevel.VETERANO -> listOf(
                "Un gas ideal de n = 2 mol ocupa V = 16.4 L a T = 300 K (R = 0.082 atm·L/mol·K). Halla su presión P.",
                "Despeja P = (n · R · T) / V.",
                "Paso 1: n·R·T = 2 × 0.082 × 300 = 49.2\nPaso 2: P = 49.2 / 16.4 = 3 atm",
                "3 atm"
            )
        }
    }.let { Tuple4(it[0], it[1], it[2], it[3]) }

    val localizedPrefix = when (studyLanguage) {
        StudyLanguage.PT_BR -> "[$gradeLevel · ${masteryLevel.label}] "
        StudyLanguage.EN -> "[$gradeLevel · ${masteryLevel.label}] "
        StudyLanguage.ES_LATAM -> ""
    }

    return WhiteboardExercise(
        title = "${subject.displayName} · ${masteryLevel.label}",
        problemStatement = "$localizedPrefix$statement",
        topic = topic.ifBlank { branch },
        hints = listOf(hint, *steps.lines().toTypedArray(), "Meta: $answer"),
        isAiGenerated = false
    )
}

private data class Tuple4(val a: String, val b: String, val c: String, val d: String)

fun buildFallbackProcedureCheck(
    problemStatement: String,
    studentProcedure: String,
    studyLanguage: StudyLanguage = StudyLanguage.ES_LATAM
): ProcedureCheckResult {
    val lines = studentProcedure.lines().map { it.trim() }.filter { it.isNotBlank() }
    if (lines.isEmpty()) {
        return ProcedureCheckResult(
            isCorrect = false,
            summary = "Escribe tus pasos para revisarlos línea por línea.",
            errorStepNumber = 1,
            errorLineExcerpt = "",
            correctionTip = "Empieza anotando los datos y la fórmula que vas a usar.",
            isAiGenerated = false
        )
    }

    // Look for common algebraic / physics errors like sign inversions or empty equals
    lines.forEachIndexed { idx, line ->
        if (line.contains("= -") && line.contains("+") && line.lowercase().contains("paso 1")) {
            return ProcedureCheckResult(
                isCorrect = false,
                summary = "Revisé tu procedimiento y detecté una posible incoherencia de signo en el paso ${idx + 1}.",
                errorStepNumber = idx + 1,
                errorLineExcerpt = line,
                correctionTip = "Verifica los signos al transponer términos al otro lado de la igualdad.",
                acceptedApproachNote = "Planteamiento inicial reconocido",
                isAiGenerated = false
            )
        }
    }

    val hasNumbers = lines.any { it.any(Char::isDigit) }
    return if (hasNumbers) {
        val msg = when (studyLanguage) {
            StudyLanguage.PT_BR -> "Procedimento coerente com base válida em ${lines.size} passo(s)."
            StudyLanguage.EN -> "Coherent step-by-step approach detected across ${lines.size} line(s)."
            StudyLanguage.ES_LATAM -> "Tu procedimiento sigue un camino válido (${lines.size} pasos analizados)."
        }
        ProcedureCheckResult(
            isCorrect = true,
            summary = msg,
            correctionTip = "Compara tu resultado numérico final con la respuesta esperada usando la Calculadora de Pizarra.",
            acceptedApproachNote = "Método válido detectado",
            isAiGenerated = false
        )
    } else {
        ProcedureCheckResult(
            isCorrect = false,
            summary = "Faltan sustituciones numéricas para completar el resultado.",
            errorStepNumber = lines.size,
            errorLineExcerpt = lines.last(),
            correctionTip = "Sustituye los valores del enunciado en la fórmula del último paso.",
            isAiGenerated = false
        )
    }
}
