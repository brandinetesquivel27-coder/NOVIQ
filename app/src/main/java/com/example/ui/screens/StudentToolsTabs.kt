package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.haptics.LocalNoviqHaptics
import com.example.core.notifications.StudyNotificationManager
import com.example.data.model.FlashcardItem
import com.example.data.model.StudySummaryFormat
import com.example.data.model.StudySummaryResult
import com.example.data.model.StudyTaskCategory
import com.example.data.model.StudyTaskFilter
import com.example.data.model.StudyTaskItem
import com.example.data.model.SubjectArea
import com.example.ui.components.ExpressiveWavyLinearProgressBar
import com.example.ui.components.HorizontalScrollFadeRow
import com.example.ui.components.NoviqAnimatedDialog
import com.example.ui.components.SoftReliefSurface

@Composable
internal fun QuickSummariesTabContent(
    inputText: String,
    selectedSubject: SubjectArea,
    selectedFormat: StudySummaryFormat,
    isGenerating: Boolean,
    activeSummary: StudySummaryResult?,
    savedSummaries: List<StudySummaryResult>,
    reduceMotion: Boolean,
    onInputChange: (String) -> Unit,
    onSelectSubject: (SubjectArea) -> Unit,
    onSelectFormat: (StudySummaryFormat) -> Unit,
    onGenerateSummary: () -> Unit,
    onSaveToLibrary: (StudySummaryResult) -> Unit,
    onExtractFlashcards: (StudySummaryResult) -> Unit,
    onPracticeInChat: (SubjectArea, String) -> Unit,
    onSelectSavedSummary: (StudySummaryResult) -> Unit,
    onDeleteSavedSummary: (String) -> Unit
) {
    val haptics = LocalNoviqHaptics.current
    val subjectScroll = rememberScrollState()
    val formatScroll = rememberScrollState()

    LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SoftReliefSurface(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Summarize,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Resúmenes y esquemas rápidos",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Pega tus apuntes, un tema de clase o una lectura para obtener puntos clave, definiciones y un esquema de repaso.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalScrollFadeRow(scrollState = subjectScroll) {
                        Row(
                            modifier = Modifier.horizontalScroll(subjectScroll),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SubjectArea.entries.forEach { subject ->
                                FilterChip(
                                    selected = selectedSubject == subject,
                                    onClick = {
                                        haptics.tap()
                                        onSelectSubject(subject)
                                    },
                                    label = { Text(subject.shortName, maxLines = 1, softWrap = false) }
                                )
                            }
                        }
                    }

                    HorizontalScrollFadeRow(scrollState = formatScroll) {
                        Row(
                            modifier = Modifier.horizontalScroll(formatScroll),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StudySummaryFormat.entries.forEach { format ->
                                FilterChip(
                                    selected = selectedFormat == format,
                                    onClick = {
                                        haptics.tap()
                                        onSelectFormat(format)
                                    },
                                    label = { Text(format.label, maxLines = 1, softWrap = false) }
                                )
                            }
                        }
                    }

                    val subjectExamples = remember(selectedSubject) {
                        summaryExamplesForSubject(selectedSubject)
                    }
                    val examplesScroll = rememberScrollState()
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Ejemplos dinámicos (${selectedSubject.shortName}) · Toca para probar:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        HorizontalScrollFadeRow(scrollState = examplesScroll) {
                            Row(
                                modifier = Modifier.horizontalScroll(examplesScroll),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                subjectExamples.forEachIndexed { idx, example ->
                                    FilterChip(
                                        selected = inputText.trim() == example.sampleNotes.trim(),
                                        onClick = {
                                            haptics.tap()
                                            onInputChange(example.sampleNotes)
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = example.label,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        },
                                        modifier = Modifier.testTag("summary_example_chip_${selectedSubject.name.lowercase()}_$idx")
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = onInputChange,
                        placeholder = {
                            Text("Pega aquí tus apuntes o escribe el tema (ej. Leyes de Newton, célula eucariota)…")
                        },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("summary_input_field")
                    )

                    Button(
                        onClick = {
                            haptics.confirm()
                            onGenerateSummary()
                        },
                        enabled = !isGenerating && inputText.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("generate_summary_button")
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Generando resumen y esquema…")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Generar resumen y esquema")
                        }
                    }
                }
            }
        }

        if (activeSummary != null) {
            item(key = "active_summary_${activeSummary.id}") {
                AnimatedVisibility(
                    visible = true,
                    enter = if (reduceMotion) fadeIn(tween(0)) else fadeIn(tween(240)) + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    SummaryResultCard(
                        summary = activeSummary,
                        onSaveToLibrary = { onSaveToLibrary(activeSummary) },
                        onExtractFlashcards = { onExtractFlashcards(activeSummary) },
                        onPracticeInChat = {
                            onPracticeInChat(
                                activeSummary.subject,
                                "Repasemos juntos con preguntas cortas este tema que resumí: ${activeSummary.title}"
                            )
                        }
                    )
                }
            }
        }

        if (savedSummaries.isNotEmpty()) {
            item {
                Text(
                    text = "Resúmenes recientes (${savedSummaries.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(savedSummaries, key = { it.id }) { item ->
                SoftReliefSurface(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.tap()
                            onSelectSavedSummary(item)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.subject.shortName} · ${item.format.label} · ${item.keyPoints.size} puntos",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onDeleteSavedSummary(item.id) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Eliminar resumen",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SummaryResultCard(
    summary: StudySummaryResult,
    onSaveToLibrary: () -> Unit,
    onExtractFlashcards: () -> Unit,
    onPracticeInChat: () -> Unit
) {
    SoftReliefSurface(
        shape = RoundedCornerShape(22.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("summary_result_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = summary.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${summary.subject.shortName} · ${if (summary.isAiGenerated) "IA" else "Estructurado"}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (summary.keyPoints.isNotEmpty()) {
                Text(
                    text = "Puntos clave",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                summary.keyPoints.forEach { point ->
                    Text(
                        text = "• $point",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (summary.definitions.isNotEmpty()) {
                Text(
                    text = "Conceptos y definiciones",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                summary.definitions.forEach { (term, def) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Text(
                                text = term,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = def,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (summary.examOutline.isNotEmpty()) {
                Text(
                    text = "Esquema rápido de repaso",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                summary.examOutline.forEach { step ->
                    Text(
                        text = step,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (summary.quickTip.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = summary.quickTip,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSaveToLibrary,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("summary_save_library_button")
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Guardar en Biblioteca", maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                    onClick = onExtractFlashcards,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("summary_to_flashcards_button")
                ) {
                    Icon(Icons.Rounded.Style, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Crear fichas", maxLines = 1, softWrap = false)
                }
                Button(
                    onClick = onPracticeInChat,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("summary_practice_chat_button")
                ) {
                    Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Practicar en Chat", maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
internal fun StudyTasksTabContent(
    tasks: List<StudyTaskItem>,
    activeFilter: StudyTaskFilter,
    reduceMotion: Boolean,
    onSelectFilter: (StudyTaskFilter) -> Unit,
    onAddTask: (String, SubjectArea, StudyTaskCategory, String, String, Boolean) -> Unit,
    onToggleCompleted: (String) -> Unit,
    onToggleReminder: (String, Boolean) -> Unit,
    onDeleteTask: (String) -> Unit,
    onReminderNotificationResult: (String) -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalNoviqHaptics.current
    var showAddDialog by remember { mutableStateOf(false) }
    var pendingNotificationTask by remember { mutableStateOf<StudyTaskItem?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val task = pendingNotificationTask
        pendingNotificationTask = null
        if (granted && task != null) {
            onToggleReminder(task.id, true)
            val sent = StudyNotificationManager.showStudyTaskReminderNotification(
                context = context,
                taskTitle = task.title,
                subjectName = task.subject.displayName,
                dueLabel = task.dueLabel
            )
            onReminderNotificationResult(
                if (sent) "Recordatorio enviado para '${task.title}'."
                else "Recordatorio activado para '${task.title}'."
            )
        } else {
            onReminderNotificationResult("Activa el permiso de notificaciones para recibir avisos.")
        }
    }

    val totalCount = tasks.size
    val completedCount = tasks.count { it.isCompleted }
    val pendingCount = totalCount - completedCount
    val completionRatio = if (totalCount > 0) completedCount.toFloat() / totalCount.toFloat() else 0f

    val filteredTasks = remember(tasks, activeFilter) {
        when (activeFilter) {
            StudyTaskFilter.ALL -> tasks
            StudyTaskFilter.PENDING -> tasks.filterNot { it.isCompleted }
            StudyTaskFilter.COMPLETED -> tasks.filter { it.isCompleted }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SoftReliefSurface(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Organizador de estudio",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$pendingCount pendientes · $completedCount completadas",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = {
                                haptics.tap()
                                showAddDialog = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("add_task_fab_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Nueva tarea")
                        }
                    }

                    ExpressiveWavyLinearProgressBar(
                        progress = completionRatio,
                        animateWave = pendingCount > 0,
                        reduceMotion = reduceMotion
                    )

                    val filterScroll = rememberScrollState()
                    HorizontalScrollFadeRow(scrollState = filterScroll) {
                        Row(
                            modifier = Modifier.horizontalScroll(filterScroll),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StudyTaskFilter.entries.forEach { filter ->
                                FilterChip(
                                    selected = activeFilter == filter,
                                    onClick = {
                                        haptics.tap()
                                        onSelectFilter(filter)
                                    },
                                    label = { Text(filter.label, maxLines = 1, softWrap = false) }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (filteredTasks.isEmpty()) {
            item {
                SoftReliefSurface(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TaskAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = if (totalCount == 0) {
                                "Aún no tienes tareas registradas"
                            } else {
                                "No hay tareas en esta vista"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Agrega tus exámenes, exposiciones o ejercicios pendientes y activa un recordatorio cuando lo necesites.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(filteredTasks, key = { it.id }) { task ->
                val cardBg by animateColorAsState(
                    targetValue = if (task.isCompleted) {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    animationSpec = tween(if (reduceMotion) 0 else 200),
                    label = "task_card_bg"
                )

                SoftReliefSurface(
                    shape = RoundedCornerShape(18.dp),
                    containerColor = cardBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_item_${task.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = {
                                haptics.confirm()
                                onToggleCompleted(task.id)
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("task_toggle_${task.id}")
                        ) {
                            Icon(
                                imageVector = if (task.isCompleted) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.RadioButtonUnchecked
                                },
                                contentDescription = if (task.isCompleted) "Marcar como pendiente" else "Marcar como completada",
                                tint = if (task.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                            )
                            Text(
                                text = "${task.category.label} · ${task.subject.shortName} · ${task.dueLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (task.notes.isNotBlank()) {
                                Text(
                                    text = task.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                haptics.tap()
                                if (StudyNotificationManager.hasNotificationPermission(context)) {
                                    val nextState = !task.reminderEnabled
                                    onToggleReminder(task.id, nextState)
                                    if (nextState) {
                                        StudyNotificationManager.showStudyTaskReminderNotification(
                                            context = context,
                                            taskTitle = task.title,
                                            subjectName = task.subject.displayName,
                                            dueLabel = task.dueLabel
                                        )
                                        onReminderNotificationResult("Recordatorio enviado para '${task.title}'.")
                                    } else {
                                        onReminderNotificationResult("Recordatorio desactivado.")
                                    }
                                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    pendingNotificationTask = task
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = if (task.reminderEnabled) {
                                    Icons.Rounded.NotificationsActive
                                } else {
                                    Icons.Rounded.NotificationsNone
                                },
                                contentDescription = "Enviar recordatorio",
                                tint = if (task.reminderEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(
                            onClick = { onDeleteTask(task.id) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Eliminar tarea",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    AddStudyTaskDialog(
        visible = showAddDialog,
        onDismiss = { showAddDialog = false },
        onConfirm = { title, subject, category, dueLabel, notes, reminder ->
            showAddDialog = false
            onAddTask(title, subject, category, dueLabel, notes, reminder)
            if (reminder && StudyNotificationManager.hasNotificationPermission(context)) {
                StudyNotificationManager.showStudyTaskReminderNotification(
                    context = context,
                    taskTitle = title,
                    subjectName = subject.displayName,
                    dueLabel = dueLabel
                )
            }
        }
    )
}

@Composable
private fun AddStudyTaskDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, SubjectArea, StudyTaskCategory, String, String, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf(SubjectArea.MATEMATICA) }
    var category by remember { mutableStateOf(StudyTaskCategory.HOMEWORK) }
    var dueLabel by remember { mutableStateOf("Hoy") }
    var notes by remember { mutableStateOf("") }
    var reminderEnabled by remember { mutableStateOf(false) }

    NoviqAnimatedDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = { Text("Nueva tarea de estudio", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título (ej. Guía de ecuaciones)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_title_input")
                )

                Text("Materia", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SubjectArea.entries.forEach { item ->
                        FilterChip(
                            selected = subject == item,
                            onClick = { subject = item },
                            label = { Text(item.shortName, maxLines = 1, softWrap = false) }
                        )
                    }
                }

                Text("Tipo", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StudyTaskCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label, maxLines = 1, softWrap = false) }
                        )
                    }
                }

                Text("Para cuándo", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Hoy", "Mañana", "Esta semana").forEach { quickDue ->
                        FilterChip(
                            selected = dueLabel == quickDue,
                            onClick = { dueLabel = quickDue },
                            label = { Text(quickDue, maxLines = 1, softWrap = false) }
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notas o páginas (opcional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Activar aviso de recordatorio",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { reminderEnabled = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, subject, category, dueLabel, notes, reminderEnabled) },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("confirm_add_task_button")
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
        modifier = Modifier.testTag("add_task_dialog")
    )
}

@Composable
internal fun FlashcardsGlossaryTabContent(
    flashcards: List<FlashcardItem>,
    subjectFilter: SubjectArea?,
    searchQuery: String,
    reduceMotion: Boolean,
    onSelectSubjectFilter: (SubjectArea?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onAddFlashcard: (String, String, String, SubjectArea) -> Unit,
    onToggleMastered: (String) -> Unit,
    onRecordReview: (String) -> Unit,
    onDeleteFlashcard: (String) -> Unit,
    onPracticeInChat: (SubjectArea, String) -> Unit
) {
    val haptics = LocalNoviqHaptics.current
    val density = LocalDensity.current.density
    var showAddDialog by remember { mutableStateOf(false) }
    var currentDeckIndex by remember { mutableIntStateOf(0) }
    var isFlipped by remember { mutableStateOf(false) }

    val filteredCards = remember(flashcards, subjectFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        flashcards.filter { card ->
            val subjectOk = subjectFilter == null || card.subject == subjectFilter
            val searchOk = q.isBlank() ||
                card.term.lowercase().contains(q) ||
                card.definition.lowercase().contains(q)
            subjectOk && searchOk
        }
    }

    val safeIndex = if (filteredCards.isEmpty()) 0 else currentDeckIndex.coerceIn(0, filteredCards.lastIndex)
    val activeCard = filteredCards.getOrNull(safeIndex)
    val masteredCount = flashcards.count { it.isMastered }

    val flipRotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = if (reduceMotion) {
            tween(0)
        } else {
            spring(dampingRatio = 0.78f, stiffness = 360f)
        },
        label = "flashcard_flip_rotation"
    )

    LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SoftReliefSurface(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Glosario y fichas de repaso",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$masteredCount de ${flashcards.size} dominadas",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = {
                                haptics.tap()
                                showAddDialog = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("add_flashcard_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Nueva ficha")
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Buscar concepto o definición…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Limpiar búsqueda")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    val flashcardFilterScroll = rememberScrollState()
                    HorizontalScrollFadeRow(scrollState = flashcardFilterScroll) {
                        Row(
                            modifier = Modifier.horizontalScroll(flashcardFilterScroll),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = subjectFilter == null,
                                onClick = {
                                    currentDeckIndex = 0
                                    isFlipped = false
                                    onSelectSubjectFilter(null)
                                },
                                label = { Text("Todas", maxLines = 1, softWrap = false) }
                            )
                            SubjectArea.entries.forEach { area ->
                                FilterChip(
                                    selected = subjectFilter == area,
                                    onClick = {
                                        currentDeckIndex = 0
                                        isFlipped = false
                                        onSelectSubjectFilter(area)
                                    },
                                    label = { Text(area.shortName, maxLines = 1, softWrap = false) }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (activeCard == null) {
            item {
                SoftReliefSurface(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Style,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = if (flashcards.isEmpty()) {
                                "Tu glosario está listo para empezar"
                            } else {
                                "Sin coincidencias en este filtro"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Crea fichas nuevas, extrae conceptos desde Resúmenes o toca cualquier término resaltado en el chat para guardarlo aquí.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            item {
                val showBackFace = flipRotation > 90f
                SoftReliefSurface(
                    shape = RoundedCornerShape(24.dp),
                    containerColor = if (showBackFace) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            rotationY = if (reduceMotion) 0f else flipRotation
                            cameraDistance = 12f * density
                        }
                        .clickable {
                            haptics.tap()
                            val nextFlipped = !isFlipped
                            isFlipped = nextFlipped
                            if (nextFlipped) {
                                onRecordReview(activeCard.id)
                            }
                        }
                        .testTag("flashcard_deck_card")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                if (!reduceMotion && showBackFace) {
                                    rotationY = 180f
                                }
                            }
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${activeCard.subject.shortName} · ${if (showBackFace) "DEFINICIÓN" else "CONCEPTO"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Flip,
                                    contentDescription = "Voltear ficha",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            Spacer(Modifier.height(6.dp))

                            if (!showBackFace) {
                                Text(
                                    text = activeCard.term,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Toca la ficha para ver su definición",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = activeCard.definition,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center
                                )
                                if (activeCard.example.isNotBlank()) {
                                    Text(
                                        text = "Ejemplo: ${activeCard.example}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            Spacer(Modifier.height(6.dp))
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            haptics.tap()
                            isFlipped = false
                            currentDeckIndex = if (safeIndex > 0) safeIndex - 1 else filteredCards.lastIndex
                        },
                        enabled = filteredCards.size > 1,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Anterior")
                    }

                    Text(
                        text = "${safeIndex + 1} / ${filteredCards.size}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedButton(
                        onClick = {
                            haptics.tap()
                            isFlipped = false
                            currentDeckIndex = (safeIndex + 1) % filteredCards.size
                        },
                        enabled = filteredCards.size > 1,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Siguiente")
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            haptics.confirm()
                            onToggleMastered(activeCard.id)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("flashcard_mastered_button")
                    ) {
                        Icon(
                            imageVector = if (activeCard.isMastered) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (activeCard.isMastered) "Dominada" else "Marcar dominada")
                    }
                    Button(
                        onClick = {
                            onPracticeInChat(
                                activeCard.subject,
                                "Hazme una pregunta corta para comprobar si domino el concepto '${activeCard.term}' (${activeCard.definition})."
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Practicar")
                    }
                }
            }

            item {
                Text(
                    text = "Lista del glosario (${filteredCards.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            items(filteredCards, key = { it.id }) { card ->
                SoftReliefSurface(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val idx = filteredCards.indexOfFirst { it.id == card.id }
                            if (idx >= 0) {
                                currentDeckIndex = idx
                                isFlipped = false
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = card.term,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (card.isMastered) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Dominada",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            Text(
                                text = card.definition,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${card.subject.shortName} · ${card.reviewCount} repasos",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { onDeleteFlashcard(card.id) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Eliminar ficha",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    AddFlashcardDialog(
        visible = showAddDialog,
        onDismiss = { showAddDialog = false },
        onConfirm = { term, def, example, subject ->
            showAddDialog = false
            onAddFlashcard(term, def, example, subject)
        }
    )
}

@Composable
private fun AddFlashcardDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, SubjectArea) -> Unit
) {
    var term by remember { mutableStateOf("") }
    var definition by remember { mutableStateOf("") }
    var example by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf(SubjectArea.MATEMATICA) }

    NoviqAnimatedDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = { Text("Nueva ficha de glosario", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = term,
                    onValueChange = { term = it },
                    label = { Text("Concepto o fórmula") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("flashcard_term_input")
                )
                OutlinedTextField(
                    value = definition,
                    onValueChange = { definition = it },
                    label = { Text("Definición clara") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("flashcard_definition_input")
                )
                OutlinedTextField(
                    value = example,
                    onValueChange = { example = it },
                    label = { Text("Ejemplo corto (opcional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("flashcard_example_input")
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SubjectArea.entries.forEach { area ->
                        FilterChip(
                            selected = subject == area,
                            onClick = { subject = area },
                            label = { Text(area.shortName, maxLines = 1, softWrap = false) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(term, definition, example, subject) },
                enabled = term.isNotBlank() && definition.isNotBlank(),
                modifier = Modifier.testTag("confirm_add_flashcard_button")
            ) {
                Text("Guardar ficha")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
        modifier = Modifier.testTag("add_flashcard_dialog")
    )
}

internal data class SubjectSummaryExample(
    val label: String,
    val sampleNotes: String
)

internal fun summaryExamplesForSubject(subject: SubjectArea): List<SubjectSummaryExample> = when (subject) {
    SubjectArea.MATEMATICA -> listOf(
        SubjectSummaryExample(
            label = "Ecuación cuadrática",
            sampleNotes = "Una ecuación cuadrática tiene forma ax² + bx + c = 0 con a ≠ 0. El discriminante Δ = b² - 4ac indica si hay 2 raíces reales (Δ > 0), 1 raíz doble (Δ = 0) o raíces complejas (Δ < 0). Fórmula general: x = (-b ± √Δ) / 2a."
        ),
        SubjectSummaryExample(
            label = "Teorema de Pitágoras",
            sampleNotes = "En todo triángulo rectángulo el cuadrado de la hipotenusa c es igual a la suma de los cuadrados de los catetos a y b: c² = a² + b². Las razones trigonométricas básicas son seno = opuesto/hipotenusa, coseno = adyacente/hipotenusa y tangente = opuesto/adyacente."
        ),
        SubjectSummaryExample(
            label = "Funciones lineales",
            sampleNotes = "Una función lineal f(x) = mx + b representa una recta donde m es la pendiente (tasa de cambio Δy/Δx) y b es el intercepto con el eje Y. Si m > 0 es creciente y si m < 0 es decreciente."
        )
    )
    SubjectArea.FISICA -> listOf(
        SubjectSummaryExample(
            label = "Leyes de Newton",
            sampleNotes = "1ra Ley (Inercia): un cuerpo mantiene su reposo o MRU si la fuerza neta es cero. 2da Ley: ΣF = m·a, la aceleración es proporcional a la fuerza neta e inversa a la masa. 3ra Ley: toda acción genera una reacción de igual magnitud y dirección opuesta."
        ),
        SubjectSummaryExample(
            label = "MRUV y caída libre",
            sampleNotes = "En el MRUV la aceleración es constante: v = v₀ + a·t, d = v₀·t + ½a·t² y v² = v₀² + 2a·d. En caída libre vertical actúa g ≈ 9.8 m/s² hacia abajo."
        ),
        SubjectSummaryExample(
            label = "Energía mecánica",
            sampleNotes = "La energía cinética Ec = ½mv² depende de la rapidez, y la energía potencial gravitatoria Ep = mgh de la altura. Sin rozamiento la energía mecánica total Em = Ec + Ep se conserva constante."
        )
    )
    SubjectArea.BIOLOGIA -> listOf(
        SubjectSummaryExample(
            label = "Célula eucariota",
            sampleNotes = "La célula eucariota posee núcleo definido rodeado por membrana nuclear donde guarda el ADN, mitocondrias para respiración celular y ATP, ribosomas para síntesis de proteínas y retículo endoplasmático."
        ),
        SubjectSummaryExample(
            label = "Fotosíntesis",
            sampleNotes = "Proceso anabólico en cloroplastos donde plantas y algas usan luz solar, CO₂ y H₂O para producir glucosa (C₆H₁₂O₆) y liberar O₂. Tiene fase luminosa en tilacoides y ciclo de Calvin en el estroma."
        ),
        SubjectSummaryExample(
            label = "Genética mendeliana",
            sampleNotes = "Los alelos dominantes (A) enmascaran a los recesivos (a) en heterocigotos (Aa). En el cruce Aa × Aa la proporción genotípica es 1 AA : 2 Aa : 1 aa y la fenotípica 3 : 1."
        )
    )
    SubjectArea.QUIMICA -> listOf(
        SubjectSummaryExample(
            label = "Enlace químico",
            sampleNotes = "El enlace iónico transfiere electrones entre metal y no metal formando iones; el enlace covalente comparte pares de electrones entre no metales (H₂O, CO₂) para completar la regla del octeto."
        ),
        SubjectSummaryExample(
            label = "Molaridad y dilución",
            sampleNotes = "La molaridad M = n / V mide moles de soluto por litro de disolución. Al diluir una solución se conserva la cantidad de soluto: C₁·V₁ = C₂·V₂."
        ),
        SubjectSummaryExample(
            label = "Gases ideales",
            sampleNotes = "La ecuación de estado P·V = n·R·T relaciona presión (atm), volumen (L), moles (mol) y temperatura absoluta (K) usando R = 0.0821 atm·L/mol·K."
        )
    )
    SubjectArea.COMUNICACION -> listOf(
        SubjectSummaryExample(
            label = "Texto argumentativo",
            sampleNotes = "El texto argumentativo busca defender una tesis mediante razones y evidencias. Se estructura en introducción con tesis, cuerpo argumentativo (ejemplos, citas, contraargumentos) y conclusión que sintetiza la postura."
        ),
        SubjectSummaryExample(
            label = "Figuras literarias",
            sampleNotes = "La metáfora identifica dos elementos sin nexo ('tus ojos son luceros'); el símil compara usando 'como' o 'cual'; la hipérbole exagera una idea y la personificación atribuye cualidades humanas a objetos."
        ),
        SubjectSummaryExample(
            label = "Reglas de tildación",
            sampleNotes = "Las agudas llevan tilde si terminan en n, s o vocal; las graves si no terminan en n, s o vocal; las esdrújulas y sobresdrújulas siempre llevan tilde. La tilde diacrítica distingue monosílabos como tú/tu o él/el."
        )
    )
}

