package com.example.data.model

import java.util.UUID

enum class StudySummaryFormat(
    val label: String,
    val hint: String
) {
    KEY_POINTS(
        label = "Puntos clave",
        hint = "Ideas centrales y definiciones esenciales para repasar rápido"
    ),
    DEFINITIONS(
        label = "Glosario y conceptos",
        hint = "Términos clave con definición corta y ejemplos aplicables"
    ),
    EXAM_GUIDE(
        label = "Guía de examen / exposición",
        hint = "Esquema paso a paso con preguntas de repaso y consejos"
    );

    companion object {
        fun fromRaw(raw: String?): StudySummaryFormat =
            entries.firstOrNull { it.name == raw } ?: KEY_POINTS
    }
}

data class FlashcardDraft(
    val term: String,
    val definition: String,
    val example: String = ""
)

data class StudySummaryResult(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val subject: SubjectArea,
    val format: StudySummaryFormat,
    val sourceText: String,
    val keyPoints: List<String>,
    val definitions: List<Pair<String, String>>,
    val examOutline: List<String>,
    val quickTip: String,
    val flashcardSuggestions: List<FlashcardDraft> = emptyList(),
    val createdAtMillis: Long = System.currentTimeMillis(),
    val isAiGenerated: Boolean = false
)

enum class StudyTaskCategory(val label: String) {
    HOMEWORK("Tarea"),
    EXAM("Examen"),
    PRESENTATION("Exposición"),
    CHALLENGE("Reto");

    companion object {
        fun fromRaw(raw: String?): StudyTaskCategory =
            entries.firstOrNull { it.name == raw } ?: HOMEWORK
    }
}

enum class StudyTaskFilter(val label: String) {
    ALL("Todas"),
    PENDING("Pendientes"),
    COMPLETED("Completadas")
}

data class StudyTaskItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val subject: SubjectArea,
    val category: StudyTaskCategory = StudyTaskCategory.HOMEWORK,
    val dueLabel: String = "Hoy",
    val notes: String = "",
    val reminderEnabled: Boolean = false,
    val isCompleted: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class FlashcardItem(
    val id: String = UUID.randomUUID().toString(),
    val term: String,
    val definition: String,
    val example: String = "",
    val subject: SubjectArea = SubjectArea.MATEMATICA,
    val isMastered: Boolean = false,
    val reviewCount: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class StudentToolsState(
    val tasks: List<StudyTaskItem> = emptyList(),
    val flashcards: List<FlashcardItem> = emptyList(),
    val summaries: List<StudySummaryResult> = emptyList()
)

fun buildOfflineQuickSummary(
    subject: SubjectArea,
    sourceText: String,
    format: StudySummaryFormat,
    studentName: String = "Estudiante"
): StudySummaryResult {
    val cleanSource = sourceText.trim()
    val sentences = cleanSource
        .replace("\r", "\n")
        .split(Regex("[\\n.;!?]+"))
        .map { it.replace(Regex("^[#*\\->\\s]+"), "").trim() }
        .filter { it.length >= 6 }

    val rawTitle = sentences.firstOrNull()
        ?.take(58)
        ?.ifBlank { "Resumen de ${subject.displayName}" }
        ?: "Resumen de ${subject.displayName}"

    val keyPoints = if (sentences.isNotEmpty()) {
        sentences.take(5).map { sentence ->
            if (sentence.length > 130) sentence.take(127) + "…" else sentence
        }
    } else {
        listOf(
            "Tema central de ${subject.displayName}: ${cleanSource.take(90).ifBlank { subject.description }}",
            "Identifica los datos o conceptos clave antes de responder.",
            "Relaciona el procedimiento con un ejemplo sencillo del cuaderno."
        )
    }

    val extractedDefs = buildList {
        sentences.forEach { sentence ->
            val colonIdx = sentence.indexOf(':')
            if (colonIdx in 2..36 && colonIdx < sentence.lastIndex - 3) {
                val term = sentence.substring(0, colonIdx).trim()
                val def = sentence.substring(colonIdx + 1).trim()
                if (term.isNotBlank() && def.isNotBlank()) {
                    add(term to def)
                }
            }
        }
        if (isEmpty()) {
            val baseTerm = rawTitle.split(" ").take(3).joinToString(" ").ifBlank { subject.shortName }
            add(baseTerm to (sentences.getOrNull(1) ?: "Concepto principal trabajado en ${subject.displayName}."))
        }
    }.take(4)

    val examOutline = when (format) {
        StudySummaryFormat.KEY_POINTS -> listOf(
            "1. Idea central: ${keyPoints.firstOrNull().orEmpty()}",
            "2. Desarrollo clave: ${keyPoints.getOrNull(1) ?: "Conecta fórmulas o argumentos con ejemplos."}",
            "3. Verificación rápida: explica el tema en voz alta en 30 segundos."
        )
        StudySummaryFormat.DEFINITIONS -> listOf(
            "1. Domina el vocabulario esencial (${extractedDefs.joinToString { it.first }}).",
            "2. Asocia cada término con un ejemplo práctico de ${subject.shortName}.",
            "3. Convierte estas definiciones en fichas de repaso activo."
        )
        StudySummaryFormat.EXAM_GUIDE -> listOf(
            "1. Introducción: define '$rawTitle' con tus propias palabras.",
            "2. Núcleo del tema: repasa los ${keyPoints.size} puntos clave y sus pasos.",
            "3. Cierre y práctica: resuelve 2 ejercicios o preguntas tipo examen sin mirar apuntes."
        )
    }

    val drafts = extractedDefs.map { (term, def) ->
        FlashcardDraft(
            term = term,
            definition = def,
            example = "Aplicación en ${subject.displayName}"
        )
    }

    val firstName = studentName.trim().substringBefore(" ").ifBlank { "Estudiante" }

    return StudySummaryResult(
        title = rawTitle,
        subject = subject,
        format = format,
        sourceText = cleanSource,
        keyPoints = keyPoints,
        definitions = extractedDefs,
        examOutline = examOutline,
        quickTip = "$firstName, repasa este esquema con 2 rondas de fichas para fijarlo mejor en memoria.",
        flashcardSuggestions = drafts,
        isAiGenerated = false
    )
}
