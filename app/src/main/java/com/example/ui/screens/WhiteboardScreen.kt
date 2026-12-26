package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.haptics.LocalNoviqHaptics
import com.example.core.i18n.NoviqCopy
import com.example.data.model.PizarraSubject
import com.example.data.model.SubjectArea
import com.example.data.model.SubjectMasteryLevel
import com.example.ui.components.ExpressiveFloatingPillBar
import com.example.ui.components.NoviqFluidLoader
import com.example.ui.components.NoviqHighlightedTitle
import com.example.ui.components.ProgressiveBlurScrim
import com.example.ui.components.SmoothStaggerReveal
import com.example.ui.components.SoftReliefSurface
import com.example.ui.components.progressiveEdgeMask
import com.example.ui.components.whiteboard.FormulaBadge
import com.example.ui.components.whiteboard.GradeLevel
import com.example.ui.components.whiteboard.MathWhiteboardPane
import com.example.ui.components.whiteboard.PhysicsWhiteboardPane
import com.example.ui.components.whiteboard.ScienceBiologyPane
import com.example.ui.components.whiteboard.ScienceChemistryPane
import com.example.ui.components.whiteboard.WhiteboardChipSelector
import com.example.ui.components.whiteboard.WhiteboardExpressionEngine
import com.example.ui.components.whiteboard.WhiteboardInteractiveLabCard
import com.example.ui.components.whiteboard.WhiteboardSolverCatalog
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.viewmodel.WhiteboardViewModel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WhiteboardScreen(
    viewModel: WhiteboardViewModel,
    reduceMotion: Boolean,
    onOpenDrawer: () -> Unit,
    onExplainInChat: (SubjectArea, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val haptics = LocalNoviqHaptics.current
    val copy = remember(uiState.studyLanguage) { NoviqCopy.forLanguage(uiState.studyLanguage) }

    val subjectPrimary by animateColorAsState(
        targetValue = Color(uiState.selectedSubject.primaryHex),
        animationSpec = tween(if (reduceMotion) 0 else 420),
        label = "pizarra_subject_primary"
    )
    val subjectSecondary by animateColorAsState(
        targetValue = Color(uiState.selectedSubject.secondaryHex),
        animationSpec = tween(if (reduceMotion) 0 else 420),
        label = "pizarra_subject_secondary"
    )

    var showHints by remember(uiState.aiExercise?.problemStatement) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("whiteboard_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        // Custom subject atmospheric lighting backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        subjectPrimary.copy(alpha = 0.22f),
                        subjectSecondary.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.18f),
                    radius = size.maxDimension * 0.62f
                ),
                center = Offset(size.width * 0.5f, size.height * 0.18f),
                radius = size.maxDimension * 0.62f
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(top = 92.dp, bottom = 58.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .progressiveEdgeMask(topFadeDp = 96.dp, bottomFadeDp = 42.dp)
                .testTag("whiteboard_list")
        ) {
            // 1. Subject Identity Hero Card + Strict 3-Subject Selector (Mat, Fís, Quím)
            item {
                SmoothStaggerReveal(delayMillis = 0, reduceMotion = reduceMotion) {
                    SoftReliefSurface(
                        shape = RoundedCornerShape(28.dp),
                        elevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("whiteboard_hero_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                BiodynamicSubjectEmblem(
                                    subject = uiState.selectedSubject,
                                    primaryColor = subjectPrimary,
                                    secondaryColor = subjectSecondary,
                                    reduceMotion = reduceMotion,
                                    modifier = Modifier.size(64.dp)
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = uiState.selectedSubject.displayName,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = subjectPrimary,
                                        modifier = Modifier.testTag("whiteboard_active_subject_title")
                                    )
                                    Text(
                                        text = uiState.selectedSubject.summaryTopics,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = subjectPrimary.copy(alpha = 0.16f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.School,
                                                    contentDescription = null,
                                                    tint = subjectPrimary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = uiState.studentGradeLevel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = subjectPrimary
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = subjectSecondary.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = "Dominio: ${uiState.activeMastery.label}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = subjectSecondary,
                                                modifier = Modifier
                                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                                                    .testTag("whiteboard_mastery_badge")
                                            )
                                        }
                                    }
                                }
                            }

                            // Strictly the active subset of [MATEMATICA, FISICA, QUIMICA]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                uiState.enabledSubjects.forEach { subj ->
                                    val selected = subj == uiState.selectedSubject
                                    val icon = when (subj) {
                                        PizarraSubject.MATEMATICA -> Icons.Rounded.Functions
                                        PizarraSubject.BIOLOGIA -> Icons.Rounded.Biotech
                                        PizarraSubject.QUIMICA -> Icons.Rounded.Science
                                        PizarraSubject.FISICA -> Icons.Rounded.Speed
                                    }
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            haptics.tap()
                                            viewModel.selectSubject(subj)
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = subj.displayName,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Color(subj.primaryHex).copy(alpha = 0.20f),
                                            selectedLabelColor = Color(subj.primaryHex),
                                            selectedLeadingIconColor = Color(subj.primaryHex)
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("pizarra_subject_${subj.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Non-AI Offline Basic/Scientific Calculator Panel (Collapsible)
            item {
                AnimatedVisibility(
                    visible = uiState.isCalculatorOpen,
                    enter = fadeIn(tween(220)) + expandVertically(),
                    exit = fadeOut(tween(180)) + shrinkVertically()
                ) {
                    OfflineBasicCalculatorCard(
                        expression = uiState.calcExpression,
                        result = uiState.calcResult,
                        error = uiState.calcError,
                        accentColor = subjectPrimary,
                        onAppend = { token ->
                            haptics.tap()
                            viewModel.appendCalcToken(token)
                        },
                        onExpressionChange = { viewModel.updateCalcExpression(it) },
                        onBackspace = {
                            haptics.tap()
                            viewModel.backspaceCalc()
                        },
                        onClear = {
                            haptics.tap()
                            viewModel.clearCalc()
                        },
                        onEvaluate = {
                            haptics.confirm()
                            viewModel.evaluateCalc()
                        },
                        onClose = { viewModel.toggleCalculator(false) }
                    )
                }
            }

            // 3. Direct Formula Substitution & Offline Step-by-Step Solver ("Resolver")
            item {
                SmoothStaggerReveal(delayMillis = 45, reduceMotion = reduceMotion) {
                    SoftReliefSurface(
                        shape = RoundedCornerShape(26.dp),
                        elevation = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("whiteboard_formula_solver_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Resolución directa de fórmulas",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = subjectPrimary
                            )

                            WhiteboardChipSelector(
                                items = uiState.availablePresets,
                                selected = uiState.activePreset,
                                labelOf = { it.title },
                                onSelected = { viewModel.selectPreset(it.id) },
                                tagOf = { "solver_preset_${it.id}" }
                            )

                            FormulaBadge(
                                text = uiState.activePreset.formulaExpression,
                                containerColor = subjectPrimary.copy(alpha = 0.14f)
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                uiState.activePreset.fields.forEach { field ->
                                    OutlinedTextField(
                                        value = uiState.fieldValues[field.key].orEmpty(),
                                        onValueChange = { viewModel.updateFieldValue(field.key, it) },
                                        label = {
                                            Text(
                                                text = if (field.unit.isNotBlank()) "${field.label} (${field.unit})" else field.label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .widthIn(min = 135.dp, max = 210.dp)
                                            .testTag("solver_input_${field.key}")
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    haptics.confirm()
                                    viewModel.solveCurrentPreset()
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = subjectPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("whiteboard_solve_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(copy.whiteboardSolveButton, fontWeight = FontWeight.Bold)
                            }

                            uiState.solverResult?.let { res ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = subjectPrimary.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, subjectPrimary.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("whiteboard_solver_result_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Sustitución: ${res.substitutedExpression}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        res.steps.forEach { step ->
                                            Text(
                                                text = step,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = subjectPrimary.copy(alpha = 0.22f)
                                        ) {
                                            Text(
                                                text = res.finalAnswer,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Interactive STEM Canvas Pane per Subject (Graphing, Pendulum, Balancing)
            item {
                SmoothStaggerReveal(delayMillis = 80, reduceMotion = reduceMotion) {
                    SoftReliefSurface(
                        shape = RoundedCornerShape(26.dp),
                        elevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("whiteboard_interactive_canvas_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AnimatedContent(
                                targetState = uiState.selectedSubject,
                                transitionSpec = {
                                    fadeIn(tween(240)) togetherWith fadeOut(tween(180))
                                },
                                label = "pizarra_interactive_pane"
                            ) { subj ->
                                when (subj) {
                                    PizarraSubject.MATEMATICA -> MathWhiteboardPane(
                                        studentGradeLevel = uiState.studentGradeLevel,
                                        onPromptChanged = { viewModel.updateActivePanePrompt(it) }
                                    )
                                    PizarraSubject.BIOLOGIA -> ScienceBiologyPane(
                                        grade = GradeLevel.fromRaw(uiState.studentGradeLevel),
                                        reduceMotion = reduceMotion,
                                        onPromptChanged = { viewModel.updateActivePanePrompt(it) }
                                    )
                                    PizarraSubject.QUIMICA -> ScienceChemistryPane(
                                        grade = GradeLevel.fromRaw(uiState.studentGradeLevel),
                                        reduceMotion = reduceMotion,
                                        onPromptChanged = { viewModel.updateActivePanePrompt(it) }
                                    )
                                    PizarraSubject.FISICA -> PhysicsWhiteboardPane(
                                        studentGradeLevel = uiState.studentGradeLevel,
                                        reduceMotion = reduceMotion,
                                        onPromptChanged = { viewModel.updateActivePanePrompt(it) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4b. Interactive Function Plotter f(x) + Freehand Sketch Canvas
            item {
                SmoothStaggerReveal(delayMillis = 95, reduceMotion = reduceMotion) {
                    WhiteboardInteractiveLabCard(
                        accentColor = subjectPrimary,
                        reduceMotion = reduceMotion,
                        onSendExpressionToChat = { prompt ->
                            onExplainInChat(uiState.selectedSubject.toSubjectArea(), prompt)
                        }
                    )
                }
            }

            // 5. Gemini AI Practice Generator + Step-by-Step Procedure Error Checker
            item {
                SmoothStaggerReveal(delayMillis = 110, reduceMotion = reduceMotion) {
                    SoftReliefSurface(
                        shape = RoundedCornerShape(26.dp),
                        elevation = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("whiteboard_ai_practice_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Práctica adaptada (${uiState.activeMastery.label})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = subjectSecondary
                                    )
                                    Text(
                                        text = uiState.activeMastery.badgeDescription,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FilledTonalButton(
                                    onClick = {
                                        haptics.tap()
                                        viewModel.generateAiExercise()
                                    },
                                    enabled = !uiState.isGeneratingExercise,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("whiteboard_ai_problem_button")
                                ) {
                                    if (uiState.isGeneratingExercise) {
                                        NoviqFluidLoader(reduceMotion = reduceMotion, size = 16.dp)
                                    } else {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text(copy.whiteboardAiProblemButton, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }

                            uiState.aiExercise?.let { exercise ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = subjectSecondary.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, subjectSecondary.copy(alpha = 0.34f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("whiteboard_ai_exercise_box")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${exercise.title} · ${exercise.topic}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = subjectSecondary
                                        )
                                        Text(
                                            text = exercise.problemStatement,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (exercise.hints.isNotEmpty()) {
                                            TextButton(
                                                onClick = { showHints = !showHints },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Text(if (showHints) "Ocultar pistas" else "Ver pistas (${exercise.hints.size})")
                                            }
                                            AnimatedVisibility(visible = showHints) {
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    exercise.hints.forEachIndexed { idx, hint ->
                                                        Text(
                                                            text = "Pista ${idx + 1}: $hint",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = uiState.studentProcedureInput,
                                onValueChange = { viewModel.updateStudentProcedure(it) },
                                label = { Text("Escribe tu procedimiento paso a paso (1 paso por línea)") },
                                placeholder = { Text("Paso 1: ...\nPaso 2: ...\nRespuesta: ...") },
                                minLines = 3,
                                maxLines = 6,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("whiteboard_procedure_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        haptics.confirm()
                                        viewModel.checkStudentProcedure()
                                    },
                                    enabled = uiState.studentProcedureInput.isNotBlank() && !uiState.isCheckingProcedure,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(containerColor = subjectSecondary),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("whiteboard_check_procedure_button")
                                ) {
                                    if (uiState.isCheckingProcedure) {
                                        NoviqFluidLoader(reduceMotion = reduceMotion, size = 16.dp)
                                    } else {
                                        Icon(Icons.AutoMirrored.Rounded.FactCheck, contentDescription = null, modifier = Modifier.size(17.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text(copy.whiteboardCheckProcedureButton, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }

                                OutlinedButton(
                                    onClick = {
                                        haptics.tap()
                                        val topicPrompt = uiState.aiExercise?.problemStatement
                                            ?: uiState.activePanePrompt.ifBlank { uiState.activePreset.title }
                                        onExplainInChat(uiState.selectedSubject.toSubjectArea(), topicPrompt)
                                    },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("whiteboard_send_to_chat_button")
                                ) {
                                    Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(copy.whiteboardSendToChatButton, maxLines = 1)
                                }
                            }

                            uiState.procedureCheckResult?.let { check ->
                                val statusColor = if (check.isCorrect) Color(0xFF10B981) else MaterialTheme.colorScheme.error
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = statusColor.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.42f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("whiteboard_procedure_result_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (check.isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                                contentDescription = null,
                                                tint = statusColor
                                            )
                                            Text(
                                                text = if (check.isCorrect) {
                                                    "Procedimiento válido"
                                                } else if (check.errorStepNumber != null) {
                                                    "Error en el paso #${check.errorStepNumber}"
                                                } else {
                                                    "Revisa un paso del procedimiento"
                                                },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = statusColor
                                            )
                                        }
                                        Text(
                                            text = check.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (check.errorLineExcerpt.isNotBlank()) {
                                            Text(
                                                text = "Línea observada: «${check.errorLineExcerpt}»",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontFamily = FontFamily.Monospace,
                                                color = statusColor
                                            )
                                        }
                                        if (check.correctionTip.isNotBlank()) {
                                            Text(
                                                text = "Cómo corregirlo: ${check.correctionTip}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (check.acceptedApproachNote.isNotBlank()) {
                                            Text(
                                                text = check.acceptedApproachNote,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Frosted top atmospheric fade placed right beneath the floating Pizarra pill so scrolled content dissolves cleanly
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(106.dp)
                .background(
                    Brush.verticalGradient(
                        0.0f to MaterialTheme.colorScheme.background.copy(alpha = if (LocalIsDarkTheme.current) 0.90f else 0.92f),
                        0.55f to MaterialTheme.colorScheme.background.copy(alpha = if (LocalIsDarkTheme.current) 0.56f else 0.62f),
                        0.82f to MaterialTheme.colorScheme.background.copy(alpha = if (LocalIsDarkTheme.current) 0.16f else 0.18f),
                        1.0f to Color.Transparent
                    )
                )
        )
        ProgressiveBlurScrim(
            isTop = true,
            height = 98.dp,
            alphaMultiplier = 0.85f,
            modifier = Modifier.align(Alignment.TopCenter)
        )
        ProgressiveBlurScrim(
            isTop = false,
            height = 58.dp,
            alphaMultiplier = 0.95f,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
        ExpressiveFloatingPillBar(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 780.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            haptics.tap()
                            onOpenDrawer()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("whiteboard_open_drawer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "Abrir menú lateral",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    NoviqHighlightedTitle(title = copy.whiteboardTitle)
                }

                FilledTonalButton(
                    onClick = {
                        haptics.tap()
                        viewModel.toggleCalculator()
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (uiState.isCalculatorOpen) {
                            subjectPrimary.copy(alpha = 0.24f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("whiteboard_calculator_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Calculate,
                        contentDescription = copy.whiteboardCalculatorLabel,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = copy.whiteboardCalculatorLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun BiodynamicSubjectEmblem(
    subject: PizarraSubject,
    primaryColor: Color,
    secondaryColor: Color,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val phase = if (reduceMotion) {
        0.25f
    } else {
        val transition = rememberInfiniteTransition(label = "biodynamic_subject_emblem")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(5200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "emblem_phase"
        )
        anim
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = primaryColor.copy(alpha = 0.14f),
        border = BorderStroke(1.2.dp, primaryColor.copy(alpha = 0.40f)),
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension * 0.42f
            val angleRad = phase * 2f * PI.toFloat()

            when (subject) {
                PizarraSubject.MATEMATICA -> {
                    // Axes + animated sine wave + rotating geometric prism
                    drawLine(
                        color = primaryColor.copy(alpha = 0.45f),
                        start = Offset(0f, cy),
                        end = Offset(size.width, cy),
                        strokeWidth = 1.5.dp.toPx()
                    )
                    drawLine(
                        color = primaryColor.copy(alpha = 0.45f),
                        start = Offset(cx, 0f),
                        end = Offset(cx, size.height),
                        strokeWidth = 1.5.dp.toPx()
                    )
                    val wavePath = Path()
                    val steps = 20
                    for (i in 0..steps) {
                        val t = i.toFloat() / steps
                        val x = t * size.width
                        val y = cy - sin(t * 2f * PI.toFloat() + angleRad) * (r * 0.72f)
                        if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                    }
                    drawPath(
                        path = wavePath,
                        color = primaryColor,
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawCircle(
                        color = secondaryColor,
                        radius = 3.5.dp.toPx(),
                        center = Offset(cx + cos(angleRad) * r * 0.55f, cy - sin(angleRad) * r * 0.55f)
                    )
                }

                PizarraSubject.FISICA -> {
                    // Harmonic swinging pendulum + vector arc
                    val swing = sin(angleRad) * 0.65f
                    val pivot = Offset(cx, 4.dp.toPx())
                    val bobX = cx + sin(swing) * (r * 1.5f)
                    val bobY = 4.dp.toPx() + cos(swing) * (r * 1.5f)
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.30f),
                        radius = r * 0.9f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                    drawLine(
                        color = secondaryColor,
                        start = pivot,
                        end = Offset(bobX, bobY),
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(color = primaryColor, radius = 6.dp.toPx(), center = Offset(bobX, bobY))
                }

                PizarraSubject.BIOLOGIA -> {
                    // Animated DNA double helix
                    val strandA = Path()
                    val strandB = Path()
                    val samples = 18
                    for (i in 0..samples) {
                        val u = i / samples.toFloat()
                        val py = size.height * (0.08f + u * 0.84f)
                        val ox = sin(u * 2.4f * PI.toFloat() + angleRad) * (r * 0.62f)
                        if (i == 0) {
                            strandA.moveTo(cx + ox, py)
                            strandB.moveTo(cx - ox, py)
                        } else {
                            strandA.lineTo(cx + ox, py)
                            strandB.lineTo(cx - ox, py)
                        }
                        if (i % 3 == 0) {
                            drawLine(
                                color = secondaryColor.copy(alpha = 0.65f),
                                start = Offset(cx + ox, py),
                                end = Offset(cx - ox, py),
                                strokeWidth = 1.6.dp.toPx()
                            )
                        }
                    }
                    drawPath(strandA, color = primaryColor, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(strandB, color = secondaryColor, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
                }

                PizarraSubject.QUIMICA -> {
                    // Atom orbitals rotating cleanly
                    drawCircle(color = secondaryColor, radius = 5.dp.toPx(), center = Offset(cx, cy))
                    for (orbit in 0..2) {
                        rotate(degrees = orbit * 60f + phase * 90f, pivot = Offset(cx, cy)) {
                            drawOval(
                                color = primaryColor.copy(alpha = 0.72f),
                                topLeft = Offset(cx - r, cy - r * 0.44f),
                                size = androidx.compose.ui.geometry.Size(r * 2f, r * 0.88f),
                                style = Stroke(width = 1.8.dp.toPx())
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class SmartCalcPreset(
    val id: String,
    val subject: String,
    val label: String,
    val formulaHint: String,
    val vars: List<Pair<String, String>>,
    val eval: (Map<String, Double>) -> String
)

private fun calcDisplayLabel(token: String): String = when (token) {
    "sqrt(" -> "√"
    "sin(" -> "sen"
    "cos(" -> "cos"
    "tan(" -> "tan"
    "log(" -> "log"
    "ln(" -> "ln"
    "pi" -> "π"
    else -> token
}

@Composable
private fun NeumorphicKey(
    onClick: () -> Unit,
    isDark: Boolean,
    baseColor: Color,
    isAccent: Boolean = false,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    shapeRadiusDp: Float = 16f,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 600f),
        label = "neu_key_scale"
    )
    val liftDp by animateDpAsState(
        targetValue = if (pressed) 1.dp else 4.dp,
        animationSpec = tween(80),
        label = "neu_key_lift"
    )
    val pressShiftY by animateDpAsState(
        targetValue = if (pressed) 1.5.dp else 0.dp,
        animationSpec = tween(80),
        label = "neu_key_shift"
    )
    val glowProgress by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (pressed) 65 else 220,
            easing = FastOutSlowInEasing
        ),
        label = "neu_key_glow"
    )

    val lightShadow = if (isDark) Color(0xFF283E62).copy(alpha = if (pressed) 0.12f else 0.48f) else Color.White.copy(alpha = if (pressed) 0.35f else 0.92f)
    val darkShadow = if (isDark) Color(0xFF040914).copy(alpha = if (pressed) 0.30f else 0.78f) else Color(0xFFA3B4CE).copy(alpha = if (pressed) 0.20f else 0.60f)
    val fill = when {
        isAccent -> accentColor.copy(alpha = if (pressed) 0.88f else 0.96f)
        pressed -> if (isDark) Color(0xFF102038) else Color(0xFFD6E3F2)
        else -> baseColor
    }
    val illuminationColor = when {
        isAccent -> Color(0xFF38BDF8)
        isDark -> Color(0xFF38BDF8)
        else -> Color(0xFF0284C7)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = pressShiftY.toPx()
            }
            .drawBehind {
                val r = shapeRadiusDp.dp.toPx()
                val off = liftDp.toPx()

                // Ambient illumination bloom halo around the key
                if (glowProgress > 0.01f) {
                    val spread = 3.dp.toPx() * glowProgress
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                illuminationColor.copy(alpha = (if (isDark) 0.45f else 0.25f) * glowProgress),
                                illuminationColor.copy(alpha = (if (isDark) 0.16f else 0.08f) * glowProgress),
                                Color.Transparent
                            ),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = (size.maxDimension * 0.70f) + spread
                        ),
                        topLeft = Offset(-spread, -spread),
                        size = androidx.compose.ui.geometry.Size(size.width + spread * 2f, size.height + spread * 2f),
                        cornerRadius = CornerRadius(r + spread, r + spread)
                    )
                }

                // Bottom-right dark neumorphic shadow
                drawRoundRect(
                    color = darkShadow,
                    topLeft = Offset(off * 0.85f, off),
                    size = size,
                    cornerRadius = CornerRadius(r, r)
                )
                // Top-left bright neumorphic highlight
                drawRoundRect(
                    color = lightShadow,
                    topLeft = Offset(-off * 0.65f, -off * 0.75f),
                    size = size,
                    cornerRadius = CornerRadius(r, r)
                )
                // Key body surface
                drawRoundRect(
                    color = fill,
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = CornerRadius(r, r)
                )

                // Internal tactile backlight illumination (núcleo retroiluminado activo)
                if (glowProgress > 0.01f) {
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                illuminationColor.copy(alpha = (if (isDark) 0.40f else 0.22f) * glowProgress),
                                illuminationColor.copy(alpha = (if (isDark) 0.12f else 0.06f) * glowProgress),
                                Color.Transparent
                            ),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = size.maxDimension * 0.65f
                        ),
                        topLeft = Offset.Zero,
                        size = size,
                        cornerRadius = CornerRadius(r, r)
                    )
                }

                // Subtle top-left bevel sheen
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isAccent) 0.28f else if (isDark) 0.10f else 0.55f),
                            Color.Transparent
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    ),
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = 1.dp.toPx())
                )

                // Illuminated neon border stroke pulse on press
                if (glowProgress > 0.01f) {
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                illuminationColor.copy(alpha = (if (isDark) 0.85f else 0.65f) * glowProgress),
                                illuminationColor.copy(alpha = (if (isDark) 0.25f else 0.15f) * glowProgress),
                                illuminationColor.copy(alpha = (if (isDark) 0.75f else 0.50f) * glowProgress)
                            ),
                            start = Offset.Zero,
                            end = Offset(size.width, size.height)
                        ),
                        topLeft = Offset.Zero,
                        size = size,
                        cornerRadius = CornerRadius(r, r),
                        style = Stroke(width = 1.35.dp.toPx())
                    )
                }
            }
            .clip(RoundedCornerShape(shapeRadiusDp.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        content()
    }
}

@Composable
private fun OfflineBasicCalculatorCard(
    expression: String,
    result: String,
    error: String?,
    accentColor: Color,
    onAppend: (String) -> Unit,
    onExpressionChange: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onEvaluate: () -> Unit,
    onClose: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val haptics = LocalNoviqHaptics.current
    val neuSurface = if (isDark) Color(0xFF13223B) else Color(0xFFE6EEF8)
    val neuKey = if (isDark) Color(0xFF162845) else Color(0xFFEAF1FA)
    val neuLight = if (isDark) Color(0xFF284068).copy(alpha = 0.42f) else Color.White.copy(alpha = 0.90f)
    val neuDark = if (isDark) Color(0xFF050B16).copy(alpha = 0.85f) else Color(0xFFA6B7CF).copy(alpha = 0.65f)
    val keyTextColor = if (isDark) Color(0xFFE8F1FF) else Color(0xFF1A2942)

    var calcTab by remember { mutableStateOf(0) } // 0 = Calculadora, 1 = Fórmulas
    val smartPresets = remember {
        listOf(
            SmartCalcPreset("lin", "Mate", "ax + b = c", "x = (c - b) / a", listOf("a" to "2", "b" to "5", "c" to "17")) { v ->
                val a = v["a"] ?: 1.0
                if (kotlin.math.abs(a) < 1e-9) "a ≠ 0" else "x = ${WhiteboardExpressionEngine.formatValue(((v["c"] ?: 0.0) - (v["b"] ?: 0.0)) / a)}"
            },
            SmartCalcPreset("pit", "Mate", "Pitágoras", "c = √(a² + b²)", listOf("a" to "3", "b" to "4")) { v ->
                val a = v["a"] ?: 3.0; val b = v["b"] ?: 4.0
                "c = ${WhiteboardExpressionEngine.formatValue(kotlin.math.sqrt(a * a + b * b))}"
            },
            SmartCalcPreset("mru", "Física", "MRU v = d/t", "d = v · t", listOf("v" to "12", "t" to "5")) { v ->
                "d = ${WhiteboardExpressionEngine.formatValue((v["v"] ?: 0.0) * (v["t"] ?: 0.0))} m"
            },
            SmartCalcPreset("fnew", "Física", "Newton F=m·a", "F = m · a", listOf("m" to "8", "a" to "3.5")) { v ->
                "F = ${WhiteboardExpressionEngine.formatValue((v["m"] ?: 0.0) * (v["a"] ?: 0.0))} N"
            },
            SmartCalcPreset("ohm", "Física", "Ohm V=I·R", "V = I · R", listOf("I" to "2.5", "R" to "20")) { v ->
                "V = ${WhiteboardExpressionEngine.formatValue((v["I"] ?: 0.0) * (v["R"] ?: 0.0))} V"
            },
            SmartCalcPreset("mol", "Química", "Moles n=m/M", "n = m / M", listOf("m" to "36", "M" to "18")) { v ->
                val mm = (v["M"] ?: 1.0).coerceAtLeast(1e-6)
                "n = ${WhiteboardExpressionEngine.formatValue((v["m"] ?: 0.0) / mm)} mol"
            },
            SmartCalcPreset("gas", "Química", "PV = nRT", "P = nRT / V", listOf("n" to "2", "T" to "300", "V" to "24.63")) { v ->
                val vol = (v["V"] ?: 1.0).coerceAtLeast(1e-6)
                "P = ${WhiteboardExpressionEngine.formatValue(((v["n"] ?: 0.0) * 0.0821 * (v["T"] ?: 0.0)) / vol)} atm"
            },
            SmartCalcPreset("ph", "Química", "pH = -log[H⁺]", "pH = -log₁₀[H⁺]", listOf("H" to "0.001")) { v ->
                val h = (v["H"] ?: 0.001).coerceAtLeast(1e-14)
                val ph = (-kotlin.math.log10(h)).coerceIn(0.0, 14.0)
                "pH = ${WhiteboardExpressionEngine.formatValue(ph)}"
            }
        )
    }
    var selectedPresetIdx by remember { mutableStateOf(0) }
    val activePreset = smartPresets[selectedPresetIdx]
    val varInputs = remember(selectedPresetIdx) {
        mutableStateMapOf<String, String>().apply {
            activePreset.vars.forEach { (k, def) -> put(k, def) }
        }
    }
    val smartEquationPreview = remember(expression) {
        if (expression.contains('=') && expression.contains('x', ignoreCase = true)) {
            WhiteboardExpressionEngine.analyzeOrSolve(expression).getOrNull()?.equationSummary
        } else null
    }

    // Neumorphic container (scoped exclusively to the Calculator)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(4.dp)
            .drawBehind {
                val r = 28.dp.toPx()
                drawRoundRect(
                    color = neuDark,
                    topLeft = Offset(6.dp.toPx(), 7.dp.toPx()),
                    size = size,
                    cornerRadius = CornerRadius(r, r)
                )
                drawRoundRect(
                    color = neuLight,
                    topLeft = Offset(-4.dp.toPx(), -4.dp.toPx()),
                    size = size,
                    cornerRadius = CornerRadius(r, r)
                )
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            neuSurface,
                            if (isDark) Color(0xFF0E1B31) else Color(0xFFDDE7F4)
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    ),
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = CornerRadius(r, r)
                )
            }
            .testTag("whiteboard_calculator_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Calculadora inteligente",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor
                    )
                    Text(
                        text = "Matemática · Física · Química · Neumórfica",
                        style = MaterialTheme.typography.labelSmall,
                        color = keyTextColor.copy(alpha = 0.65f)
                    )
                }
                NeumorphicKey(
                    onClick = { haptics.tap(); onClose() },
                    isDark = isDark,
                    baseColor = neuKey,
                    shapeRadiusDp = 50f,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Cerrar calculadora",
                        tint = keyTextColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Mode switch: Neumorphic segmented pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(0 to "Teclado", 1 to "Fórmulas").forEach { (idx, label) ->
                    val active = calcTab == idx
                    NeumorphicKey(
                        onClick = { haptics.tap(); calcTab = idx },
                        isDark = isDark,
                        baseColor = neuKey,
                        isAccent = active,
                        accentColor = accentColor,
                        shapeRadiusDp = 50f,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("calc_tab_$idx")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (active) Color.White else keyTextColor
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = calcTab,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                label = "calc_tab_content"
            ) { tab ->
                if (tab == 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        // Recessed Neumorphic display
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isDark) Color(0xFF0A1426) else Color(0xFFD5E0EF),
                            border = BorderStroke(
                                1.dp,
                                if (isDark) Color.Black.copy(alpha = 0.45f) else Color(0xFFAEBFD6).copy(alpha = 0.7f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                OutlinedTextField(
                                    value = expression,
                                    onValueChange = onExpressionChange,
                                    placeholder = { Text("Ej: sqrt(144)+5^2  ó  2x-6=0", color = keyTextColor.copy(alpha = 0.45f)) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("calculator_expression_input")
                                )
                                val displayOut = smartEquationPreview ?: error ?: if (result.isNotBlank()) "= $result" else ""
                                if (displayOut.isNotBlank()) {
                                    Text(
                                        text = displayOut,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (error != null && smartEquationPreview == null) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            accentColor
                                        },
                                        modifier = Modifier
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                            .testTag("calculator_result_text")
                                    )
                                }
                            }
                        }

                        // Scientific row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("sin(", "cos(", "tan(", "log(", "x").forEach { token ->
                                NeumorphicKey(
                                    onClick = { haptics.tap(); onAppend(token) },
                                    isDark = isDark,
                                    baseColor = neuKey,
                                    shapeRadiusDp = 14f,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("calc_sci_$token")
                                ) {
                                    Text(
                                        text = calcDisplayLabel(token),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = accentColor,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Main keypad (fixed '(' blank key!)
                        val rows = listOf(
                            listOf("7", "8", "9", "÷", "("),
                            listOf("4", "5", "6", "×", ")"),
                            listOf("1", "2", "3", "-", "^"),
                            listOf("0", ".", "+", "sqrt(", "pi")
                        )
                        rows.forEach { rowTokens ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowTokens.forEach { token ->
                                    val isOperator = token in listOf("÷", "×", "-", "+", "^", "(", ")", "sqrt(", "pi")
                                    NeumorphicKey(
                                        onClick = { haptics.tap(); onAppend(token) },
                                        isDark = isDark,
                                        baseColor = neuKey,
                                        shapeRadiusDp = 16f,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("calc_key_$token")
                                    ) {
                                        Text(
                                            text = calcDisplayLabel(token),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isOperator) accentColor else keyTextColor,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NeumorphicKey(
                                onClick = { haptics.tap(); onClear() },
                                isDark = isDark,
                                baseColor = neuKey,
                                shapeRadiusDp = 50f,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("calc_key_clear")
                            ) {
                                Text("C", fontWeight = FontWeight.ExtraBold, color = Color(0xFFEF4444))
                            }
                            NeumorphicKey(
                                onClick = { haptics.tap(); onBackspace() },
                                isDark = isDark,
                                baseColor = neuKey,
                                shapeRadiusDp = 50f,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("calc_key_backspace")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = "Borrar último carácter",
                                    tint = keyTextColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            NeumorphicKey(
                                onClick = { haptics.tap(); onAppend("=") },
                                isDark = isDark,
                                baseColor = neuKey,
                                shapeRadiusDp = 50f,
                                modifier = Modifier
                                    .weight(0.75f)
                                    .height(48.dp)
                                    .testTag("calc_key_eq_sign")
                            ) {
                                Text("=", fontWeight = FontWeight.Bold, color = accentColor)
                            }
                            NeumorphicKey(
                                onClick = {
                                    haptics.confirm()
                                    if (expression.contains('=') && expression.contains('x', ignoreCase = true)) {
                                        // Equation handled live in smartEquationPreview
                                    } else {
                                        onEvaluate()
                                    }
                                },
                                isDark = isDark,
                                baseColor = neuKey,
                                isAccent = true,
                                accentColor = accentColor,
                                shapeRadiusDp = 50f,
                                modifier = Modifier
                                    .weight(1.35f)
                                    .height(48.dp)
                                    .testTag("calc_key_equals")
                            ) {
                                Text(
                                    "Calcular",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            smartPresets.forEachIndexed { idx, preset ->
                                val selected = idx == selectedPresetIdx
                                NeumorphicKey(
                                    onClick = { haptics.tap(); selectedPresetIdx = idx },
                                    isDark = isDark,
                                    baseColor = neuKey,
                                    isAccent = selected,
                                    accentColor = accentColor,
                                    shapeRadiusDp = 50f,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("calc_preset_${preset.id}")
                                ) {
                                    Text(
                                        text = "${preset.subject} · ${preset.label}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else keyTextColor,
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        FormulaBadge(
                            text = activePreset.formulaHint,
                            containerColor = accentColor.copy(alpha = 0.16f),
                            contentColor = keyTextColor
                        )

                        activePreset.vars.forEach { (varKey, defVal) ->
                            OutlinedTextField(
                                value = varInputs[varKey] ?: defVal,
                                onValueChange = { varInputs[varKey] = it },
                                label = { Text("Variable $varKey") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        val evaluatedText = remember(selectedPresetIdx, varInputs.toMap()) {
                            val numericMap = activePreset.vars.associate { (k, def) ->
                                val parsed = (varInputs[k] ?: def).replace(",", ".").toDoubleOrNull() ?: def.toDoubleOrNull() ?: 1.0
                                k to parsed
                            }
                            activePreset.eval(numericMap)
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isDark) Color(0xFF0A1426) else Color(0xFFD5E0EF),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Resultado: $evaluatedText",
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                color = accentColor,
                                modifier = Modifier
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("calc_smart_formula_result")
                            )
                        }
                    }
                }
            }
        }
    }
}
