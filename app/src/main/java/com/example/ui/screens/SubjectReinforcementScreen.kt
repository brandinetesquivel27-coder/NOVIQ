package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.haptics.LocalNoviqHaptics
import com.example.data.model.SubjectArea
import com.example.data.remote.ErrorDiagnosticCategory
import com.example.data.remote.ReinforcementExercise
import com.example.ui.components.ExpressiveFloatingPillBar
import com.example.ui.components.ExpressiveWavyLinearProgressBar
import com.example.ui.components.HorizontalScrollFadeRow
import com.example.ui.components.NoviqHighlightedTitle
import com.example.ui.components.SoftReliefSurface
import com.example.ui.components.StudyRichText
import com.example.ui.viewmodel.ReinforcementUiState
import com.example.ui.viewmodel.ReinforcementViewModel
import kotlin.math.roundToInt

private val difficultyOptions = listOf("Básico", "Intermedio", "Avanzado")
private val questionPresets = listOf(10, 25, 50, 100, 200)

@Composable
fun SubjectReinforcementScreen(
    viewModel: ReinforcementViewModel,
    activeSubject: SubjectArea,
    reduceMotion: Boolean,
    onOpenDrawer: () -> Unit,
    onPracticeInChat: (SubjectArea, String) -> Unit,
    modifier: Modifier = Modifier
) {
    @Suppress("UNUSED_VARIABLE")
    val unusedActiveSubject = activeSubject
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalNoviqHaptics.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("subject_reinforcement_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedContent(
            targetState = state.hasStartedSession,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    (fadeIn(tween(260)) + scaleIn(
                        initialScale = 0.96f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                    )) togetherWith fadeOut(tween(170))
                }
            },
            label = "reinforcement_mode_transition",
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) { inSession ->
            if (!inSession) {
                ReinforcementSetupHub(
                    state = state,
                    onOpenDrawer = {
                        haptics.tap()
                        onOpenDrawer()
                    },
                    onSelectDifficulty = {
                        haptics.tap()
                        viewModel.setDifficulty(it)
                    },
                    onChangeCount = { subj, count ->
                        viewModel.setQuestionCountForSubject(subj, count)
                    },
                    onStartSubject = { subj ->
                        haptics.confirm()
                        viewModel.startReinforcementSession(subj)
                    }
                )
            } else {
                ReinforcementActiveQuiz(
                    state = state,
                    reduceMotion = reduceMotion,
                    takeAwayRules = viewModel.activeTakeAwayRules(),
                    onOpenDrawer = {
                        haptics.tap()
                        onOpenDrawer()
                    },
                    onBackToSetup = {
                        haptics.tap()
                        viewModel.exitToSubjectSetup()
                    },
                    onSelectOption = { idx ->
                        haptics.tap()
                        viewModel.selectOption(idx)
                    },
                    onToggleHint = {
                        haptics.tap()
                        viewModel.toggleHint()
                    },
                    onGenerateAi = {
                        haptics.tap()
                        viewModel.requestAiChallenge()
                    },
                    onNext = {
                        haptics.confirm()
                        viewModel.nextExerciseOrFinish()
                    },
                    onRestart = {
                        haptics.tap()
                        viewModel.restartBlock()
                    },
                    onPracticeInChat = { prompt ->
                        haptics.confirm()
                        onPracticeInChat(state.selectedSubject, prompt)
                    }
                )
            }
        }
    }
}

@Composable
private fun ReinforcementSetupHub(
    state: ReinforcementUiState,
    onOpenDrawer: () -> Unit,
    onSelectDifficulty: (String) -> Unit,
    onChangeCount: (SubjectArea, Int) -> Unit,
    onStartSubject: (SubjectArea) -> Unit
) {
    val orderedSubjects = listOf(
        SubjectArea.MATEMATICA,
        SubjectArea.FISICA,
        SubjectArea.CIENCIA_TECNOLOGIA,
        SubjectArea.COMUNICACION
    )

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "setup_header") {
            ExpressiveFloatingPillBar(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier.testTag("reinforcement_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "Abrir menú"
                        )
                    }
                    NoviqHighlightedTitle(
                        title = "Refuerzo de materia",
                        subtitle = "Preguntas únicas con IA · 30 s por pregunta",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item(key = "setup_difficulty_card") {
            SoftReliefSurface(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Nivel de dificultad",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        difficultyOptions.forEach { level ->
                            FilterChip(
                                selected = state.selectedDifficulty == level,
                                onClick = { onSelectDifficulty(level) },
                                label = { Text(level, maxLines = 1, softWrap = false) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("difficulty_chip_${level.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        items(orderedSubjects, key = { it.name }) { subject ->
            val count = state.perSubjectQuestionCounts[subject] ?: ReinforcementViewModel.MIN_QUESTIONS
            val icon = when (subject) {
                SubjectArea.MATEMATICA -> Icons.Rounded.Calculate
                SubjectArea.FISICA -> Icons.Rounded.Bolt
                SubjectArea.CIENCIA_TECNOLOGIA -> Icons.Rounded.Science
                SubjectArea.COMUNICACION -> Icons.AutoMirrored.Rounded.MenuBook
            }
            val summary = when (subject) {
                SubjectArea.MATEMATICA -> "Ecuaciones, parábolas, geometría y razonamiento numérico."
                SubjectArea.FISICA -> "MRU, MRUV, leyes de Newton, vectores y conversiones SI."
                SubjectArea.CIENCIA_TECNOLOGIA -> "Biología celular, química, estructura atómica e indagación."
                SubjectArea.COMUNICACION -> "Comprensión lectora, tesis, conectores lógicos y ortografía."
            }

            SoftReliefSurface(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = subject.displayName,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = subject.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Número de preguntas",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                        ) {
                            Text(
                                text = "$count preguntas · 30 s c/u",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Slider(
                        value = count.toFloat(),
                        onValueChange = { onChangeCount(subject, it.roundToInt()) },
                        valueRange = ReinforcementViewModel.MIN_QUESTIONS.toFloat()..ReinforcementViewModel.MAX_QUESTIONS.toFloat(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    val chipScroll = rememberScrollState()
                    HorizontalScrollFadeRow(scrollState = chipScroll) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(chipScroll),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            questionPresets.forEach { preset ->
                                FilterChip(
                                    selected = count == preset,
                                    onClick = { onChangeCount(subject, preset) },
                                    label = { Text("$preset", maxLines = 1, softWrap = false) }
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { onStartSubject(subject) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reinforcement_start_${subject.name.lowercase()}")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Empezar ${subject.shortName}", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReinforcementActiveQuiz(
    state: ReinforcementUiState,
    reduceMotion: Boolean,
    takeAwayRules: List<String>,
    onOpenDrawer: () -> Unit,
    onBackToSetup: () -> Unit,
    onSelectOption: (Int) -> Unit,
    onToggleHint: () -> Unit,
    onGenerateAi: () -> Unit,
    onNext: () -> Unit,
    onRestart: () -> Unit,
    onPracticeInChat: (String) -> Unit
) {
    val isUrgent = state.remainingSeconds <= 7 && !state.isAnswerSubmitted && !state.blockCompleted
    val timerContainer by animateColorAsState(
        targetValue = if (isUrgent || state.isTimedOut) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
        },
        label = "timer_container_color"
    )
    val timerContent by animateColorAsState(
        targetValue = if (isUrgent || state.isTimedOut) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onPrimaryContainer
        },
        label = "timer_content_color"
    )

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "quiz_header") {
            ExpressiveFloatingPillBar(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier.testTag("reinforcement_menu_button")
                    ) {
                        Icon(imageVector = Icons.Rounded.Menu, contentDescription = "Abrir menú")
                    }
                    NoviqHighlightedTitle(
                        title = state.selectedSubject.displayName,
                        subtitle = "${state.selectedDifficulty} · ${state.targetQuestionCount} preguntas",
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = timerContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = "Tiempo restante",
                                tint = timerContent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${state.remainingSeconds} s",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = timerContent,
                                modifier = Modifier.testTag("reinforcement_timer_text")
                            )
                        }
                    }
                }
            }
        }

        item(key = "quiz_progress") {
            val progress = if (state.blockCompleted) {
                1f
            } else {
                (state.currentIndex.toFloat() + if (state.isAnswerSubmitted) 1f else 0.25f) /
                    state.targetQuestionCount.coerceAtLeast(1).toFloat()
            }
            Column(
                modifier = Modifier.animateItem(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onBackToSetup, contentPadding = PaddingValues(horizontal = 6.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Elegir materia")
                    }
                    Text(
                        text = if (state.blockCompleted) {
                            "Completado · ${state.correctCount}/${state.targetQuestionCount}"
                        } else {
                            "Pregunta ${state.currentIndex + 1} de ${state.targetQuestionCount} · Aciertos: ${state.correctCount}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                ExpressiveWavyLinearProgressBar(
                    progress = progress,
                    reduceMotion = reduceMotion
                )
            }
        }

        if (state.statusNotice != null) {
            item(key = "quiz_notice") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                ) {
                    Text(
                        text = state.statusNotice.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        if (state.blockCompleted) {
            item(key = "quiz_wrapup") {
                TopicWrapUpCard(
                    subject = state.selectedSubject,
                    correctCount = state.correctCount,
                    totalCount = state.targetQuestionCount,
                    gradeOnTwenty = state.gradeOnTwenty,
                    wrongAttempts = state.wrongAttemptsCount,
                    takeAwayRules = takeAwayRules,
                    onRestart = onRestart,
                    onBackToSetup = onBackToSetup,
                    onPracticeInChat = {
                        onPracticeInChat(
                            "Acabo de completar mi práctica de ${state.selectedSubject.displayName} (${state.correctCount}/${state.targetQuestionCount}, nota ${state.gradeOnTwenty}/20). Quiero seguir practicando ejercicios similares paso a paso."
                        )
                    },
                    modifier = Modifier.animateItem()
                )
            }
        } else {
            val exercise = state.currentExercise
            if (exercise == null && state.isLoadingBatch) {
                item(key = "quiz_loading_batch") {
                    SoftReliefSurface(
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = "Generando preguntas únicas de ${state.selectedSubject.displayName}…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (exercise != null) {
                item(key = "question_${exercise.id}_${state.currentIndex}") {
                    ReinforcementQuestionCard(
                        exercise = exercise,
                        selectedOptionIndex = state.selectedOptionIndex,
                        isSubmitted = state.isAnswerSubmitted,
                        isCorrect = state.isCorrect,
                        isTimedOut = state.isTimedOut,
                        showHint = state.showHint,
                        isGeneratingAi = state.isGeneratingAiExercise,
                        onSelectOption = onSelectOption,
                        onToggleHint = onToggleHint,
                        onGenerateAi = onGenerateAi,
                        onNext = onNext,
                        modifier = Modifier.animateItem()
                    )
                }

                if (state.isAnswerSubmitted && !state.isCorrect) {
                    val chosenIdx = state.selectedOptionIndex ?: 0
                    val category = exercise.optionDiagnostics.getOrElse(chosenIdx) {
                        ErrorDiagnosticCategory.PARTIAL_READING
                    }
                    item(key = "diagnostic_${exercise.id}_${state.currentIndex}") {
                        AnimatedVisibility(visible = true, enter = fadeIn()) {
                            ErrorDiagnosticCard(
                                category = category,
                                explanation = exercise.diagnosticExplanation,
                                hint = exercise.stepByStepHint,
                                onAskNoviq = {
                                    onPracticeInChat(
                                        "En refuerzo de ${state.selectedSubject.displayName} necesito ayuda con este ejercicio: ${exercise.question}. ¿Me ayudas a entenderlo paso a paso?"
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReinforcementQuestionCard(
    exercise: ReinforcementExercise,
    selectedOptionIndex: Int?,
    isSubmitted: Boolean,
    isCorrect: Boolean,
    isTimedOut: Boolean,
    showHint: Boolean,
    isGeneratingAi: Boolean,
    onSelectOption: (Int) -> Unit,
    onToggleHint: () -> Unit,
    onGenerateAi: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    SoftReliefSurface(
        shape = RoundedCornerShape(24.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("reinforcement_question_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = exercise.topic,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (exercise.isGenerative) {
                    Text(
                        text = "Única con IA",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            StudyRichText(
                markdown = exercise.question,
                textColor = MaterialTheme.colorScheme.onSurface,
                accentColor = MaterialTheme.colorScheme.primary
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                exercise.options.forEachIndexed { idx, option ->
                    val isSelected = selectedOptionIndex == idx
                    val isOptionCorrect = (isSubmitted || isTimedOut) && idx == exercise.correctIndex
                    val isOptionWrong = isSubmitted && !isCorrect && isSelected && idx != exercise.correctIndex
                    val bgColor = when {
                        isOptionCorrect -> MaterialTheme.colorScheme.primaryContainer
                        isOptionWrong -> MaterialTheme.colorScheme.errorContainer
                        isSelected -> MaterialTheme.colorScheme.secondaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f)
                    }
                    val borderColor = when {
                        isOptionCorrect -> MaterialTheme.colorScheme.primary
                        isOptionWrong -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = bgColor,
                        border = BorderStroke(if (isOptionCorrect || isOptionWrong) 1.5.dp else 0.85.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isSubmitted && !isTimedOut) { onSelectOption(idx) }
                            .testTag("reinforcement_option_$idx")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "${('A' + idx)})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = option,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            if (isOptionCorrect) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Respuesta correcta",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else if (isOptionWrong) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = "Revisar diagnóstico",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (showHint) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        StudyRichText(
                            markdown = "**Pista guiada:** ${exercise.stepByStepHint}",
                            textColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleHint,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("reinforcement_hint_button")
                ) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (showHint) "Ocultar pista" else "Ver pista", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                OutlinedButton(
                    onClick = onGenerateAi,
                    enabled = !isGeneratingAi,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("reinforcement_ai_challenge_button")
                ) {
                    if (isGeneratingAi) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("Cambiar pregunta", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (isSubmitted || isTimedOut) {
                Button(
                    onClick = onNext,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("reinforcement_next_button")
                ) {
                    Text("Siguiente pregunta", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun ErrorDiagnosticCard(
    category: ErrorDiagnosticCategory,
    explanation: String,
    hint: String,
    onAskNoviq: () -> Unit
) {
    SoftReliefSurface(
        shape = RoundedCornerShape(22.dp),
        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reinforcement_error_diagnostic_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = "Diagnóstico de error",
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "Diagnóstico: ${category.label}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            StudyRichText(
                markdown = explanation,
                textColor = MaterialTheme.colorScheme.onErrorContainer,
                accentColor = MaterialTheme.colorScheme.primary
            )

            Text(
                text = "Pista: $hint",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.88f)
            )

            OutlinedButton(
                onClick = onAskNoviq,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("diagnostic_ask_noviq_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Explicar este error con Noviq")
            }
        }
    }
}

@Composable
private fun TopicWrapUpCard(
    subject: SubjectArea,
    correctCount: Int,
    totalCount: Int,
    gradeOnTwenty: Int,
    wrongAttempts: Int,
    takeAwayRules: List<String>,
    onRestart: () -> Unit,
    onBackToSetup: () -> Unit,
    onPracticeInChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val masteryPct = ((correctCount.toFloat() / totalCount.coerceAtLeast(1).toFloat()) * 100f).toInt()
    SoftReliefSurface(
        shape = RoundedCornerShape(24.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("reinforcement_topic_wrapup_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
                Column {
                    Text(
                        text = "Calificativo · ${subject.displayName}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Nota: $gradeOnTwenty/20 · $correctCount/$totalCount aciertos ($masteryPct% · $wrongAttempts fallos)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "3 reglas clave para recordar:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    takeAwayRules.forEachIndexed { idx, rule ->
                        Text(
                            text = "${idx + 1}. $rule",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Button(
                onClick = onPracticeInChat,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("wrapup_practice_in_chat_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Practicar en chat con Noviq", fontWeight = FontWeight.Bold)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRestart,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("wrapup_restart_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Repetir", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onBackToSetup,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Otras materias", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
