package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.SubjectArea
import com.example.data.remote.ErrorDiagnosticCategory
import com.example.data.remote.ReinforcementExercise
import com.example.data.remote.TutorGateway
import com.example.data.repository.ProgressRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

data class ReinforcementUiState(
    val hasStartedSession: Boolean = false,
    val selectedSubject: SubjectArea = SubjectArea.MATEMATICA,
    val selectedDifficulty: String = "Intermedio",
    val perSubjectQuestionCounts: Map<SubjectArea, Int> = SubjectArea.entries.associateWith { 10 },
    val targetQuestionCount: Int = 10,
    val exercises: List<ReinforcementExercise> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val isAnswerSubmitted: Boolean = false,
    val isCorrect: Boolean = false,
    val showHint: Boolean = false,
    val correctCount: Int = 0,
    val wrongAttemptsCount: Int = 0,
    val remainingSeconds: Int = QUESTION_TIME_LIMIT_SECONDS,
    val isTimedOut: Boolean = false,
    val blockCompleted: Boolean = false,
    val isLoadingBatch: Boolean = false,
    val isGeneratingAiExercise: Boolean = false,
    val statusNotice: String? = null
) {
    val currentExercise: ReinforcementExercise?
        get() = exercises.getOrNull(currentIndex)

    val gradeOnTwenty: Int
        get() {
            val total = targetQuestionCount.coerceAtLeast(1)
            return ((correctCount.toFloat() / total.toFloat()) * 20f).roundToInt().coerceIn(0, 20)
        }

    companion object {
        const val QUESTION_TIME_LIMIT_SECONDS = 30
    }
}

class ReinforcementViewModel(
    private val tutorGateway: TutorGateway,
    private val progressRepository: ProgressRepository,
    private val currentUserId: String,
    initialSubject: SubjectArea = SubjectArea.MATEMATICA
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ReinforcementUiState(
            selectedSubject = initialSubject
        )
    )
    val uiState: StateFlow<ReinforcementUiState> = _uiState.asStateFlow()

    private val seenQuestionKeys = mutableSetOf<String>()
    private var timerJob: Job? = null
    private var batchJob: Job? = null

    fun selectSubject(subject: SubjectArea) {
        if (!_uiState.value.hasStartedSession) {
            _uiState.value = _uiState.value.copy(selectedSubject = subject)
        }
    }

    fun setDifficulty(difficulty: String) {
        _uiState.value = _uiState.value.copy(selectedDifficulty = difficulty)
    }

    fun setQuestionCountForSubject(subject: SubjectArea, count: Int) {
        val clamped = count.coerceIn(MIN_QUESTIONS, MAX_QUESTIONS)
        val updated = _uiState.value.perSubjectQuestionCounts.toMutableMap().apply {
            put(subject, clamped)
        }
        _uiState.value = _uiState.value.copy(perSubjectQuestionCounts = updated)
    }

    fun startReinforcementSession(subject: SubjectArea) {
        timerJob?.cancel()
        batchJob?.cancel()
        seenQuestionKeys.clear()

        val state = _uiState.value
        val goalCount = (state.perSubjectQuestionCounts[subject] ?: MIN_QUESTIONS)
            .coerceIn(MIN_QUESTIONS, MAX_QUESTIONS)
        val difficulty = state.selectedDifficulty

        _uiState.value = state.copy(
            hasStartedSession = true,
            selectedSubject = subject,
            targetQuestionCount = goalCount,
            exercises = emptyList(),
            currentIndex = 0,
            selectedOptionIndex = null,
            isAnswerSubmitted = false,
            isCorrect = false,
            showHint = false,
            correctCount = 0,
            wrongAttemptsCount = 0,
            remainingSeconds = ReinforcementUiState.QUESTION_TIME_LIMIT_SECONDS,
            isTimedOut = false,
            blockCompleted = false,
            isLoadingBatch = true,
            statusNotice = null
        )

        loadNextUniqueBatch(subject = subject, difficulty = difficulty, targetCount = goalCount, isInitial = true)
    }

    fun exitToSubjectSetup() {
        timerJob?.cancel()
        batchJob?.cancel()
        _uiState.value = _uiState.value.copy(
            hasStartedSession = false,
            isLoadingBatch = false,
            isTimedOut = false,
            blockCompleted = false,
            statusNotice = null
        )
    }

    fun restartBlock() {
        startReinforcementSession(_uiState.value.selectedSubject)
    }

    fun selectOption(index: Int) {
        val state = _uiState.value
        val ex = state.currentExercise ?: return
        if (index !in ex.options.indices) return
        if (state.isAnswerSubmitted || state.isTimedOut || state.blockCompleted) return

        timerJob?.cancel()
        val correct = index == ex.correctIndex
        _uiState.value = state.copy(
            selectedOptionIndex = index,
            isAnswerSubmitted = true,
            isCorrect = correct,
            correctCount = if (correct) state.correctCount + 1 else state.correctCount,
            wrongAttemptsCount = if (!correct) state.wrongAttemptsCount + 1 else state.wrongAttemptsCount,
            showHint = if (!correct) true else state.showHint,
            statusNotice = null
        )

        if (correct) {
            viewModelScope.launch {
                progressRepository.recordStudyActivity(
                    userId = currentUserId,
                    subject = state.selectedSubject,
                    additionalSeconds = 30L,
                    messagesDelta = 1L
                )
            }
        }
    }

    fun toggleHint() {
        _uiState.value = _uiState.value.copy(showHint = !_uiState.value.showHint)
    }

    fun nextExerciseOrFinish() {
        timerJob?.cancel()
        val state = _uiState.value
        val nextIdx = state.currentIndex + 1
        if (nextIdx >= state.targetQuestionCount) {
            _uiState.value = state.copy(
                blockCompleted = true,
                remainingSeconds = 0
            )
            viewModelScope.launch {
                progressRepository.recordStudyActivity(
                    userId = currentUserId,
                    subject = state.selectedSubject,
                    additionalSeconds = 45L
                )
            }
            return
        }

        val currentExercises = state.exercises
        _uiState.value = state.copy(
            currentIndex = nextIdx,
            selectedOptionIndex = null,
            isAnswerSubmitted = false,
            isCorrect = false,
            showHint = false,
            isTimedOut = false,
            remainingSeconds = ReinforcementUiState.QUESTION_TIME_LIMIT_SECONDS,
            statusNotice = null
        )

        if (nextIdx < currentExercises.size) {
            startQuestionCountdown()
        } else {
            _uiState.value = _uiState.value.copy(isLoadingBatch = true)
            loadNextUniqueBatch(
                subject = state.selectedSubject,
                difficulty = state.selectedDifficulty,
                targetCount = state.targetQuestionCount,
                isInitial = false
            )
        }

        // Prefetch smoothly ahead of time so 10..200 sessions never stall
        if (currentExercises.size < state.targetQuestionCount &&
            (currentExercises.size - 1 - nextIdx) <= 3 &&
            batchJob?.isActive != true
        ) {
            loadNextUniqueBatch(
                subject = state.selectedSubject,
                difficulty = state.selectedDifficulty,
                targetCount = state.targetQuestionCount,
                isInitial = false
            )
        }
    }

    fun requestAiChallenge() {
        val state = _uiState.value
        if (state.isGeneratingAiExercise || !state.hasStartedSession || state.blockCompleted) return
        val topic = state.selectedSubject.sampleTopics.random()

        _uiState.value = state.copy(isGeneratingAiExercise = true, statusNotice = null)
        viewModelScope.launch {
            val generated = runCatching {
                tutorGateway.generateReinforcementExercise(
                    subject = state.selectedSubject,
                    topic = topic,
                    difficultyLabel = state.selectedDifficulty
                )
            }.getOrNull()

            val current = _uiState.value
            val replacement = if (generated != null && seenQuestionKeys.add(generated.question.trim().lowercase())) {
                generated
            } else {
                generateUniqueProceduralExercises(
                    subject = current.selectedSubject,
                    difficulty = current.selectedDifficulty,
                    needed = 1,
                    startOrdinal = current.exercises.size + 100
                ).firstOrNull()
            }

            if (replacement != null && current.currentIndex in current.exercises.indices) {
                val updatedList = current.exercises.toMutableList()
                updatedList[current.currentIndex] = replacement
                _uiState.value = current.copy(
                    exercises = updatedList,
                    selectedOptionIndex = null,
                    isAnswerSubmitted = false,
                    isCorrect = false,
                    showHint = false,
                    isTimedOut = false,
                    remainingSeconds = ReinforcementUiState.QUESTION_TIME_LIMIT_SECONDS,
                    isGeneratingAiExercise = false,
                    statusNotice = if (replacement.isGenerative) {
                        "Pregunta única generada con IA para ${current.selectedSubject.shortName}."
                    } else {
                        "Nueva pregunta única lista."
                    }
                )
                startQuestionCountdown()
            } else {
                _uiState.value = current.copy(isGeneratingAiExercise = false)
            }
        }
    }

    private fun loadNextUniqueBatch(
        subject: SubjectArea,
        difficulty: String,
        targetCount: Int,
        isInitial: Boolean
    ) {
        if (batchJob?.isActive == true) return
        batchJob = viewModelScope.launch {
            val currentListSize = _uiState.value.exercises.size
            val remainingNeeded = (targetCount - currentListSize).coerceAtLeast(0)
            if (remainingNeeded == 0) {
                _uiState.value = _uiState.value.copy(isLoadingBatch = false)
                return@launch
            }

            val batchRequestSize = minOf(6, remainingNeeded)
            val aiBatch = runCatching {
                tutorGateway.generateReinforcementBatch(
                    subject = subject,
                    difficultyLabel = difficulty,
                    count = batchRequestSize,
                    excludeQuestions = seenQuestionKeys.toList()
                )
            }.getOrDefault(emptyList())

            val uniqueAdded = mutableListOf<ReinforcementExercise>()
            for (ex in aiBatch) {
                if (seenQuestionKeys.add(ex.question.trim().lowercase())) {
                    uniqueAdded.add(ex)
                }
            }

            if (uniqueAdded.size < batchRequestSize) {
                val shortfall = batchRequestSize - uniqueAdded.size
                uniqueAdded += generateUniqueProceduralExercises(
                    subject = subject,
                    difficulty = difficulty,
                    needed = shortfall,
                    startOrdinal = currentListSize + uniqueAdded.size + 1
                )
            }

            val latest = _uiState.value
            if (!latest.hasStartedSession || latest.selectedSubject != subject) return@launch

            val merged = (latest.exercises + uniqueAdded).take(targetCount)
            val wasWaitingForCurrent = isInitial || latest.currentIndex >= latest.exercises.size
            _uiState.value = latest.copy(
                exercises = merged,
                isLoadingBatch = false
            )
            if (wasWaitingForCurrent && latest.currentIndex in merged.indices && !latest.blockCompleted) {
                startQuestionCountdown()
            }
        }
    }

    private fun startQuestionCountdown() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var secs = ReinforcementUiState.QUESTION_TIME_LIMIT_SECONDS
            _uiState.value = _uiState.value.copy(remainingSeconds = secs, isTimedOut = false)
            while (secs > 0) {
                delay(1_000L)
                val state = _uiState.value
                if (!state.hasStartedSession || state.blockCompleted || state.isAnswerSubmitted) {
                    return@launch
                }
                secs -= 1
                _uiState.value = state.copy(remainingSeconds = secs)
            }

            val timeoutState = _uiState.value
            if (timeoutState.hasStartedSession && !timeoutState.blockCompleted && !timeoutState.isAnswerSubmitted) {
                _uiState.value = timeoutState.copy(
                    remainingSeconds = 0,
                    isTimedOut = true,
                    isAnswerSubmitted = true,
                    isCorrect = false,
                    showHint = true,
                    wrongAttemptsCount = timeoutState.wrongAttemptsCount + 1,
                    statusNotice = "¡Tiempo agotado (30 s)! Revisa la pista y pasa a la siguiente pregunta."
                )
            }
        }
    }

    private fun generateUniqueProceduralExercises(
        subject: SubjectArea,
        difficulty: String,
        needed: Int,
        startOrdinal: Int
    ): List<ReinforcementExercise> {
        val result = mutableListOf<ReinforcementExercise>()
        var attempt = 0

        // Mix curated bank on early questions if unseen
        for (item in curatedBankFor(subject).shuffled()) {
            if (result.size >= needed) break
            if (seenQuestionKeys.add(item.question.trim().lowercase())) {
                result.add(item.copy(difficultyLabel = difficulty))
            }
        }

        while (result.size < needed && attempt < needed * 8) {
            val seed = startOrdinal * 97 + attempt * 31 + Random.nextInt(1000)
            val ex = buildProceduralExercise(subject, difficulty, seed)
            if (seenQuestionKeys.add(ex.question.trim().lowercase())) {
                result.add(ex)
            }
            attempt++
        }
        return result
    }

    private fun buildProceduralExercise(
        subject: SubjectArea,
        difficulty: String,
        seed: Int
    ): ReinforcementExercise {
        val rng = Random(seed)
        val tierMult = when (difficulty) {
            "Básico" -> 1
            "Avanzado" -> 3
            else -> 2
        }
        return when (subject) {
            SubjectArea.MATEMATICA -> {
                when (seed % 3) {
                    0 -> {
                        val a = rng.nextInt(2, 5 + tierMult)
                        val x = rng.nextInt(2, 10 + tierMult * 3)
                        val b = rng.nextInt(1, 14)
                        val rhs = a * x + b
                        val opts = listOf("x = $x", "x = ${x + 2}", "x = ${x - 1}", "x = ${-x}").distinct().shuffled(rng)
                        ReinforcementExercise(
                            id = "proc_math_$seed",
                            subject = subject,
                            topic = "Ecuación lineal",
                            difficultyLabel = difficulty,
                            question = "Halla el valor de \$x\$ en:\n\n\$\$${a}x + $b = $rhs\$\$",
                            options = opts,
                            correctIndex = opts.indexOf("x = $x").coerceAtLeast(0),
                            optionDiagnostics = List(opts.size) { ErrorDiagnosticCategory.SIGN_ERROR },
                            stepByStepHint = "Resta $b en ambos miembros y luego divide entre $a.",
                            diagnosticExplanation = "Al despejar, $rhs - $b = ${rhs - b}, y al dividir entre $a resulta x = $x."
                        )
                    }
                    1 -> {
                        val a = rng.nextInt(1, 3 + tierMult)
                        val xv = rng.nextInt(-5, 6).let { if (it == 0) 2 else it }
                        val b = -2 * a * xv
                        val c = rng.nextInt(1, 12)
                        val signB = if (b >= 0) "+ $b" else "- ${-b}"
                        val correct = "x = $xv"
                        val opts = listOf(correct, "x = ${-xv}", "x = ${xv * 2}", "x = ${xv + 3}").distinct().shuffled(rng)
                        ReinforcementExercise(
                            id = "proc_math_$seed",
                            subject = subject,
                            topic = "Vértice parabólico",
                            difficultyLabel = difficulty,
                            question = "Calcula la coordenada \$x\$ del vértice de:\n\n\$\$f(x) = ${a}x^2 $signB x + $c\$\$",
                            options = opts,
                            correctIndex = opts.indexOf(correct).coerceAtLeast(0),
                            optionDiagnostics = List(opts.size) { ErrorDiagnosticCategory.INVERTED_FORMULA },
                            stepByStepHint = "Aplica \$x_v = -b / (2a)\$ respetando los signos.",
                            diagnosticExplanation = "Con a = $a y b = $b, se cumple -($b)/(2·$a) = $xv."
                        )
                    }
                    else -> {
                        val base = rng.nextInt(4, 14 + tierMult * 2) * 2
                        val height = rng.nextInt(3, 12 + tierMult * 2)
                        val area = (base * height) / 2
                        val correct = "$area cm²"
                        val opts = listOf(correct, "${base * height} cm²", "${area + base} cm²", "${base + height} cm²").distinct().shuffled(rng)
                        ReinforcementExercise(
                            id = "proc_math_$seed",
                            subject = subject,
                            topic = "Área triangular",
                            difficultyLabel = difficulty,
                            question = "Un triángulo tiene base \$b = $base\\text{ cm}\$ y altura \$h = $height\\text{ cm}\$. ¿Cuál es su área?",
                            options = opts,
                            correctIndex = opts.indexOf(correct).coerceAtLeast(0),
                            optionDiagnostics = List(opts.size) { ErrorDiagnosticCategory.INVERTED_FORMULA },
                            stepByStepHint = "Usa la fórmula \$A = \\frac{b \\cdot h}{2}\$.",
                            diagnosticExplanation = "Recuerda dividir el producto base por altura entre 2."
                        )
                    }
                }
            }

            SubjectArea.FISICA -> {
                when (seed % 3) {
                    0 -> {
                        val speedMs = rng.nextInt(4, 16 + tierMult * 4)
                        val time = rng.nextInt(3, 12)
                        val dist = speedMs * time
                        val correct = "$dist m"
                        val opts = listOf(correct, "${speedMs + time} m", "${dist * 2} m", "${(dist / 2).coerceAtLeast(1)} m").distinct().shuffled(rng)
                        ReinforcementExercise(
                            id = "proc_phy_$seed",
                            subject = subject,
                            topic = "MRU · Distancia",
                            difficultyLabel = difficulty,
                            question = "Un móvil en MRU viaja a rapidez constante de \$$speedMs\\text{ m/s}\$ durante \$$time\\text{ s}\$. ¿Qué distancia recorre?",
                            options = opts,
                            correctIndex = opts.indexOf(correct).coerceAtLeast(0),
                            optionDiagnostics = List(opts.size) { ErrorDiagnosticCategory.UNIT_CONFUSION },
                            stepByStepHint = "Multiplica rapidez por tiempo: \$d = v \\cdot t\$.",
                            diagnosticExplanation = "En MRU la distancia es el producto directo d = $speedMs × $time = $dist m."
                        )
                    }
                    1 -> {
                        val mass = rng.nextInt(2, 12 + tierMult * 3)
                        val acc = rng.nextInt(2, 8 + tierMult)
                        val force = mass * acc
                        val correct = "$force N"
                        val opts = listOf(correct, "${mass + acc} N", "${force + mass} N", "${(force / 2).coerceAtLeast(1)} N").distinct().shuffled(rng)
                        ReinforcementExercise(
                            id = "proc_phy_$seed",
                            subject = subject,
                            topic = "Segunda Ley de Newton",
                            difficultyLabel = difficulty,
                            question = "Una masa de \$$mass\\text{ kg}\$ adquiere una aceleración de \$$acc\\text{ m/s}^2\$. ¿Qué fuerza neta actúa sobre ella?",
                            options = opts,
                            correctIndex = opts.indexOf(correct).coerceAtLeast(0),
                            optionDiagnostics = List(opts.size) { ErrorDiagnosticCategory.INVERTED_FORMULA },
                            stepByStepHint = "Aplica \$F = m \\cdot a\$.",
                            diagnosticExplanation = "Multiplicando $mass kg × $acc m/s² resulta $force N."
                        )
                    }
                    else -> {
                        val factor = rng.nextInt(2, 9 + tierMult)
                        val kmh = factor * 36
                        val ms = factor * 10
                        val correct = "$ms m/s"
                        val opts = listOf(correct, "${kmh} m/s", "${ms * 3} m/s", "${factor * 5} m/s").distinct().shuffled(rng)
                        ReinforcementExercise(
                            id = "proc_phy_$seed",
                            subject = subject,
                            topic = "Conversión SI",
                            difficultyLabel = difficulty,
                            question = "Convierte una rapidez de \$$kmh\\text{ km/h}\$ al Sistema Internacional (\$\text{m/s}\$).",
                            options = opts,
                            correctIndex = opts.indexOf(correct).coerceAtLeast(0),
                            optionDiagnostics = List(opts.size) { ErrorDiagnosticCategory.UNIT_CONFUSION },
                            stepByStepHint = "Divide \$$kmh\$ entre \$3.6\$.",
                            diagnosticExplanation = "Dividir entre 3.6 transforma km/h en m/s: $kmh / 3.6 = $ms m/s."
                        )
                    }
                }
            }

            SubjectArea.BIOLOGIA -> {
                val scenarios = listOf(
                    Triple(
                        "¿Qué proceso permite a las plantas transformar CO₂ y agua en glucosa usando luz solar (#$seed)?",
                        "Fotosíntesis",
                        listOf("Fotosíntesis", "Fermentación", "Glucólisis", "Ósmosis")
                    ),
                    Triple(
                        "En un cruce mendeliano Aa × Aa (#$seed), ¿qué probabilidad hay de obtener el genotipo recesivo aa?",
                        "25%",
                        listOf("25%", "50%", "75%", "100%")
                    )
                )
                val pick = scenarios[seed % scenarios.size]
                val opts = pick.third.shuffled(rng)
                ReinforcementExercise(
                    id = "proc_bio_$seed",
                    subject = subject,
                    topic = "Biología celular y genética",
                    difficultyLabel = difficulty,
                    question = pick.first,
                    options = opts,
                    correctIndex = opts.indexOf(pick.second).coerceAtLeast(0),
                    optionDiagnostics = List(opts.size) { ErrorDiagnosticCategory.PARTIAL_READING },
                    stepByStepHint = "Relaciona la función biológica con el organelo o la proporción clásica de Punnett.",
                    diagnosticExplanation = "En Biología es clave distinguir el proceso energético y las proporciones genotípicas (1:2:1)."
                )
            }

            SubjectArea.QUIMICA -> {
                val z = rng.nextInt(3, 18)
                val neutrons = z + rng.nextInt(0, 4 + tierMult)
                val massNumber = z + neutrons
                val correct = "$massNumber"
                val opts = listOf(correct, "$neutrons", "$z", "${massNumber + 2}").distinct().shuffled(rng)
                ReinforcementExercise(
                    id = "proc_chem_$seed",
                    subject = subject,
                    topic = "Número másico (A)",
                    difficultyLabel = difficulty,
                    question = "Un átomo neutro tiene número atómico \$Z = $z\$ protones y \$$neutrons\$ neutrones en su núcleo (lote #$seed). ¿Cuál es su número másico \$A\$?",
                    options = opts,
                    correctIndex = opts.indexOf(correct).coerceAtLeast(0),
                    optionDiagnostics = List(opts.size) { ErrorDiagnosticCategory.INVERTED_FORMULA },
                    stepByStepHint = "El número másico es la suma de protones y neutrones: \$A = Z + N\$.",
                    diagnosticExplanation = "Sumando Z = $z protones + $neutrons neutrones se obtiene A = $massNumber."
                )
            }

            SubjectArea.COMUNICACION -> {
                val scenarios = listOf(
                    Triple(
                        "\"Aunque llovió intensamente (#$seed), el equipo escolar completó la feria científica.\"",
                        "Aunque",
                        listOf("Aunque", "Por lo tanto", "Es decir", "En consecuencia")
                    ),
                    Triple(
                        "\"Investigó diversas fuentes (#$seed); por consiguiente, su exposición fue muy sólida.\"",
                        "por consiguiente",
                        listOf("por consiguiente", "sin embargo", "no obstante", "a pesar de")
                    ),
                    Triple(
                        "\"Primero ordena las ideas (#$seed); finalmente, redacta la conclusión del ensayo.\"",
                        "finalmente",
                        listOf("finalmente", "pero", "sino", "aunque")
                    )
                )
                val pick = scenarios[seed % scenarios.size]
                val opts = pick.third.shuffled(rng)
                ReinforcementExercise(
                    id = "proc_comm_$seed",
                    subject = subject,
                    topic = "Conectores textuales",
                    difficultyLabel = difficulty,
                    question = "En el enunciado: ${pick.first} ¿Qué conector cumple el rol principal en la oración?",
                    options = opts,
                    correctIndex = opts.indexOf(pick.second).coerceAtLeast(0),
                    optionDiagnostics = List(opts.size) { ErrorDiagnosticCategory.PARTIAL_READING },
                    stepByStepHint = "Observa si las ideas expresan concesión, secuencia o consecuencia.",
                    diagnosticExplanation = "Identificar la relación lógica entre cláusulas evita confundir contraste con causa o cierre."
                )
            }
        }
    }

    fun activeTakeAwayRules(): List<String> = when (_uiState.value.selectedSubject) {
        SubjectArea.MATEMATICA -> listOf(
            "Al pasar un término al otro lado de la ecuación, invierte su signo.",
            "En ax² + bx + c = 0, el vértice tiene coordenada x = -b / (2a).",
            "Verifica siempre tu solución sustituyendo x en la ecuación original."
        )
        SubjectArea.BIOLOGIA -> listOf(
            "Distingue entre mitocondrias (energía ATP) y cloroplastos (fotosíntesis).",
            "En un cruce Aa × Aa, la proporción genotípica clásica es 1 AA : 2 Aa : 1 aa.",
            "Recuerda que el ADN guarda la información genética y el ARN participa en la síntesis proteica."
        )
        SubjectArea.QUIMICA -> listOf(
            "Balancea primero átomos metálicos/no metálicos antes de H y O.",
            "El número másico A suma protones (Z) y neutrones (N).",
            "En molaridad (M = n/V), convierte siempre el volumen a litros."
        )
        SubjectArea.FISICA -> listOf(
            "Convierte km/h a m/s dividiendo entre 3.6 antes de operar en el SI.",
            "En MRUV, distingue velocidad inicial v₀ de aceleración constante a.",
            "Aplica F = m · a verificando que m esté en kg y a en m/s²."
        )
        SubjectArea.COMUNICACION -> listOf(
            "Identifica la tesis del autor antes de analizar los argumentos de respaldo.",
            "Usa conectores lógicos según la relación exacta (contraste, causa o cierre).",
            "Diferencia hechos comprobables de opiniones o juicios de valor."
        )
    }

    override fun onCleared() {
        timerJob?.cancel()
        batchJob?.cancel()
        super.onCleared()
    }

    companion object {
        const val MIN_QUESTIONS = 10
        const val MAX_QUESTIONS = 200

        fun curatedBankFor(subject: SubjectArea): List<ReinforcementExercise> = when (subject) {
            SubjectArea.MATEMATICA -> listOf(
                ReinforcementExercise(
                    id = "math_1",
                    subject = SubjectArea.MATEMATICA,
                    topic = "Ecuaciones lineales",
                    difficultyLabel = "Básico",
                    question = "Resuelve paso a paso la ecuación:\n\n\$\$3x - 7 = 2x + 5\$\$",
                    options = listOf("x = 12", "x = -2", "x = 2", "x = -12"),
                    correctIndex = 0,
                    optionDiagnostics = List(4) { ErrorDiagnosticCategory.SIGN_ERROR },
                    stepByStepHint = "Agrupa las 'x' a la izquierda restando 2x, y suma 7 en ambos lados: 3x - 2x = 5 + 7.",
                    diagnosticExplanation = "El error más común es pasar -7 restando en vez de sumando (5 - 7 = -2)."
                ),
                ReinforcementExercise(
                    id = "math_2",
                    subject = SubjectArea.MATEMATICA,
                    topic = "Función cuadrática",
                    difficultyLabel = "Intermedio",
                    question = "¿En qué coordenada x se ubica el vértice de la parábola:\n\n\$\$f(x) = 2x^2 - 8x + 3\$\$",
                    options = listOf("x = -2", "x = 2", "x = 4", "x = -4"),
                    correctIndex = 1,
                    optionDiagnostics = List(4) { ErrorDiagnosticCategory.INVERTED_FORMULA },
                    stepByStepHint = "Usa la fórmula del vértice \$x_v = -b / (2a)\$ con \$a = 2\$ y \$b = -8\$.",
                    diagnosticExplanation = "Si olvidas el signo menos de \$-b\$ o no multiplicas \$2a = 4\$, obtienes -2 o 4."
                ),
                ReinforcementExercise(
                    id = "math_3",
                    subject = SubjectArea.MATEMATICA,
                    topic = "Geometría · Área y Pitágoras",
                    difficultyLabel = "Avanzado",
                    question = "Un triángulo rectángulo tiene base \$b = 8\\text{ cm}\$ y altura \$h = 6\\text{ cm}\$. ¿Cuál es su área y su hipotenusa?",
                    options = listOf(
                        "Área = 48 cm², hip = 10 cm",
                        "Área = 24 cm², hip = 10 cm",
                        "Área = 24 cm², hip = 14 cm",
                        "Área = 14 cm², hip = 10 cm"
                    ),
                    correctIndex = 1,
                    optionDiagnostics = List(4) { ErrorDiagnosticCategory.INVERTED_FORMULA },
                    stepByStepHint = "Área = \$(b·h)/2\$ y por Pitágoras \$c = \\sqrt{8^2 + 6^2}\$.",
                    diagnosticExplanation = "Multiplicar \$b·h\$ sin dividir entre 2 da el área de un rectángulo (48 cm²)."
                )
            )

            SubjectArea.BIOLOGIA -> listOf(
                ReinforcementExercise(
                    id = "bio_1",
                    subject = SubjectArea.BIOLOGIA,
                    topic = "Organelos celulares",
                    difficultyLabel = "Básico",
                    question = "¿Qué organelo convierte nutrientes y oxígeno en energía ATP mediante la respiración celular?",
                    options = listOf("Ribosoma", "Mitocondria", "Aparato de Golgi", "Lisosoma"),
                    correctIndex = 1,
                    optionDiagnostics = List(4) { ErrorDiagnosticCategory.PARTIAL_READING },
                    stepByStepHint = "Piensa en la 'central energética' de la célula eucariota.",
                    diagnosticExplanation = "No confundas síntesis de proteínas (ribosomas) con producción de ATP (mitocondria)."
                ),
                ReinforcementExercise(
                    id = "bio_2",
                    subject = SubjectArea.BIOLOGIA,
                    topic = "Genética Mendeliana",
                    difficultyLabel = "Intermedio",
                    question = "En un cruce entre dos heterocigotos \$Aa \\times Aa\$, ¿qué porcentaje de la descendencia tiene el genotipo \$Aa\$?",
                    options = listOf("25%", "50%", "75%", "0%"),
                    correctIndex = 1,
                    optionDiagnostics = List(4) { ErrorDiagnosticCategory.PARTIAL_READING },
                    stepByStepHint = "Dibuja el cuadro de Punnett 2×2: AA, Aa, Aa, aa.",
                    diagnosticExplanation = "De las 4 combinaciones posibles, 2 corresponden al heterocigoto Aa (50%)."
                )
            )

            SubjectArea.QUIMICA -> listOf(
                ReinforcementExercise(
                    id = "chem_1",
                    subject = SubjectArea.QUIMICA,
                    topic = "Balanceo de ecuaciones",
                    difficultyLabel = "Intermedio",
                    question = "Al balancear la formación de agua:\n\n\$\$a\\,H_2 + b\\,O_2 \\rightarrow c\\,H_2O\$\$\n\n¿Qué coeficientes enteros \$(a, b, c)\$ la equilibran?",
                    options = listOf("(1, 1, 1)", "(2, 1, 2)", "(2, 2, 2)", "(1, 2, 2)"),
                    correctIndex = 1,
                    optionDiagnostics = List(4) { ErrorDiagnosticCategory.INVERTED_FORMULA },
                    stepByStepHint = "A la izquierda \$O_2\$ aporta 2 átomos de oxígeno, así que necesitas 2 moléculas de \$H_2O\$ a la derecha.",
                    diagnosticExplanation = "Cada molécula de agua tiene 1 oxígeno; para igualar los 2 oxígenos de \$O_2\$ se requieren 2 \$H_2O\$ y 2 \$H_2\$."
                ),
                ReinforcementExercise(
                    id = "chem_2",
                    subject = SubjectArea.QUIMICA,
                    topic = "Molaridad y disoluciones",
                    difficultyLabel = "Avanzado",
                    question = "Si disuelves \$n = 0.5\\text{ mol}\$ de NaCl en \$V = 250\\text{ mL}\$ de agua, ¿cuál es la molaridad \$M = \\frac{n}{V}\$?",
                    options = listOf("0.5 M", "1.0 M", "2.0 M", "4.0 M"),
                    correctIndex = 2,
                    optionDiagnostics = List(4) { ErrorDiagnosticCategory.UNIT_CONFUSION },
                    stepByStepHint = "Convierte \$250\\text{ mL} = 0.25\\text{ L}\$ antes de dividir.",
                    diagnosticExplanation = "Al dividir \$0.5 / 0.25\$ se obtiene \$2.0\\text{ mol/L}\$."
                )
            )

            SubjectArea.FISICA -> listOf(
                ReinforcementExercise(
                    id = "phy_1",
                    subject = SubjectArea.FISICA,
                    topic = "Conversión y MRU",
                    difficultyLabel = "Básico",
                    question = "Un ciclista avanza a velocidad constante de \$72\\text{ km/h}\$. ¿Cuál es su rapidez en \$\\text{m/s}\$?",
                    options = listOf("20 m/s", "72 m/s", "259.2 m/s", "10 m/s"),
                    correctIndex = 0,
                    optionDiagnostics = List(4) { ErrorDiagnosticCategory.UNIT_CONFUSION },
                    stepByStepHint = "Para pasar de \$\\text{km/h}\$ a \$\\text{m/s}\$, divide exactamente entre \$3.6\$.",
                    diagnosticExplanation = "Multiplicar por 3.6 en lugar de dividir (259.2 m/s) es el error clásico invertido."
                ),
                ReinforcementExercise(
                    id = "phy_2",
                    subject = SubjectArea.FISICA,
                    topic = "MRUV · Distancia",
                    difficultyLabel = "Avanzado",
                    question = "Un móvil parte del reposo (\$v_0 = 0\$) con aceleración \$a = 4\\text{ m/s}^2\$. ¿Qué distancia recorre en \$t = 3\\text{ s}\$?",
                    options = listOf("12 m", "18 m", "36 m", "6 m"),
                    correctIndex = 1,
                    optionDiagnostics = List(4) { ErrorDiagnosticCategory.INVERTED_FORMULA },
                    stepByStepHint = "Recuerda el factor \$1/2\$ y el cuadrado del tiempo: \$\$d = v_0 t + \\frac{1}{2} a t^2\$\$",
                    diagnosticExplanation = "Olvidar el \$1/2\$ da \$36\\text{ m}\$, y olvidar elevar \$t\$ al cuadrado da \$12\\text{ m}\$."
                )
            )

            SubjectArea.COMUNICACION -> listOf(
                ReinforcementExercise(
                    id = "comm_1",
                    subject = SubjectArea.COMUNICACION,
                    topic = "Conectores lógicos",
                    difficultyLabel = "Básico",
                    question = "Completa con el conector adecuado:\n\"Estudió toda la tarde con esquemas visuales; ______, resolvió el examen con mucha seguridad.\"",
                    options = listOf("sin embargo", "por lo tanto", "aunque", "no obstante"),
                    correctIndex = 1,
                    optionDiagnostics = List(4) { ErrorDiagnosticCategory.PARTIAL_READING },
                    stepByStepHint = "La segunda oración es una consecuencia positiva de la primera.",
                    diagnosticExplanation = "'Sin embargo', 'aunque' y 'no obstante' introducen contraste."
                ),
                ReinforcementExercise(
                    id = "comm_2",
                    subject = SubjectArea.COMUNICACION,
                    topic = "Acentuación diacrítica",
                    difficultyLabel = "Avanzado",
                    question = "¿En qué oración la tilde diacrítica está usada de forma CORRECTA?",
                    options = listOf(
                        "Tú cuaderno está sobre la mesa.",
                        "Él me dijo que si vendría hoy.",
                        "Aún no termino el resumen, pero sí lo enviaré hoy.",
                        "Quiero mas tiempo para leer este texto."
                    ),
                    correctIndex = 2,
                    optionDiagnostics = List(4) { ErrorDiagnosticCategory.SIGN_ERROR },
                    stepByStepHint = "'Aún' lleva tilde cuando equivale a 'todavía', y 'sí' lleva tilde cuando afirma.",
                    diagnosticExplanation = "En 'tu cuaderno' es posesivo (sin tilde) y 'más' de cantidad siempre lleva tilde."
                )
            )
        }
    }
}
