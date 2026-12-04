package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.haptics.LocalNoviqHaptics
import com.example.data.model.SubjectArea
import com.example.ui.components.ExpressiveFloatingPillBar
import com.example.ui.components.NoviqHighlightedTitle
import com.example.ui.components.ProgressiveBlurScrim
import com.example.ui.components.progressiveEdgeMask
import com.example.ui.viewmodel.StudentToolsTab
import com.example.ui.viewmodel.StudentToolsViewModel
import kotlinx.coroutines.delay

@Composable
fun StudentStudyToolsScreen(
    viewModel: StudentToolsViewModel,
    reduceMotion: Boolean,
    onOpenDrawer: () -> Unit,
    onPracticeInChat: (SubjectArea, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalNoviqHaptics.current

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val statusNotice by viewModel.statusNotice.collectAsStateWithLifecycle()

    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val taskFilter by viewModel.taskFilter.collectAsStateWithLifecycle()

    val flashcards by viewModel.flashcards.collectAsStateWithLifecycle()
    val flashcardSubjectFilter by viewModel.flashcardSubjectFilter.collectAsStateWithLifecycle()
    val flashcardSearchQuery by viewModel.flashcardSearchQuery.collectAsStateWithLifecycle()

    val summaryInput by viewModel.summaryInputText.collectAsStateWithLifecycle()
    val summarySubject by viewModel.summarySubject.collectAsStateWithLifecycle()
    val summaryFormat by viewModel.summaryFormat.collectAsStateWithLifecycle()
    val isGeneratingSummary by viewModel.isGeneratingSummary.collectAsStateWithLifecycle()
    val activeSummary by viewModel.activeSummary.collectAsStateWithLifecycle()
    val savedSummaries by viewModel.savedSummaries.collectAsStateWithLifecycle()

    LaunchedEffect(statusNotice) {
        if (statusNotice != null) {
            delay(2800L)
            viewModel.clearStatusNotice()
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        ProgressiveBlurScrim(
            isTop = true,
            height = 84.dp,
            modifier = Modifier.align(Alignment.TopCenter)
        )
        ProgressiveBlurScrim(
            isTop = false,
            height = 36.dp,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            ExpressiveFloatingPillBar(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = {
                            haptics.tap()
                            onOpenDrawer()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("tools_open_drawer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "Abrir menú lateral"
                        )
                    }
                    NoviqHighlightedTitle(
                        title = "Herramientas de estudio",
                        subtitle = "Resúmenes, tareas y fichas activas",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("student_tools_segmented_bar")
            ) {
                StudentToolsTab.entries.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = selectedTab == tab,
                        onClick = {
                            haptics.tap()
                            viewModel.selectTab(tab)
                        },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = StudentToolsTab.entries.size
                        ),
                        label = {
                            Text(
                                text = tab.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag("tools_tab_${tab.name.lowercase()}")
                    )
                }
            }

            AnimatedVisibility(
                visible = statusNotice != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
                modifier = Modifier.padding(top = 8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = statusNotice.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { viewModel.clearStatusNotice() },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Cerrar aviso",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        (fadeIn(tween(240)) + scaleIn(
                            initialScale = 0.98f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        )) togetherWith fadeOut(tween(150))
                    }
                },
                label = "student_tools_tab_transition",
                modifier = Modifier
                    .weight(1f)
                    .progressiveEdgeMask(topFadeDp = 12.dp, bottomFadeDp = 24.dp)
            ) { tab ->
                when (tab) {
                    StudentToolsTab.SUMMARIES -> QuickSummariesTabContent(
                        inputText = summaryInput,
                        selectedSubject = summarySubject,
                        selectedFormat = summaryFormat,
                        isGenerating = isGeneratingSummary,
                        activeSummary = activeSummary,
                        savedSummaries = savedSummaries,
                        reduceMotion = reduceMotion,
                        onInputChange = viewModel::updateSummaryInput,
                        onSelectSubject = viewModel::selectSummarySubject,
                        onSelectFormat = viewModel::selectSummaryFormat,
                        onGenerateSummary = { viewModel.generateSummary() },
                        onSaveToLibrary = viewModel::saveSummaryToLibrary,
                        onExtractFlashcards = viewModel::extractFlashcardsFromSummary,
                        onPracticeInChat = onPracticeInChat,
                        onSelectSavedSummary = viewModel::selectSavedSummary,
                        onDeleteSavedSummary = viewModel::deleteSavedSummary
                    )

                    StudentToolsTab.TASKS -> StudyTasksTabContent(
                        tasks = tasks,
                        activeFilter = taskFilter,
                        reduceMotion = reduceMotion,
                        onSelectFilter = viewModel::setTaskFilter,
                        onAddTask = viewModel::addTask,
                        onToggleCompleted = viewModel::toggleTaskCompleted,
                        onToggleReminder = viewModel::toggleTaskReminder,
                        onDeleteTask = viewModel::deleteTask,
                        onReminderNotificationResult = viewModel::showNotice
                    )

                    StudentToolsTab.FLASHCARDS -> FlashcardsGlossaryTabContent(
                        flashcards = flashcards,
                        subjectFilter = flashcardSubjectFilter,
                        searchQuery = flashcardSearchQuery,
                        reduceMotion = reduceMotion,
                        onSelectSubjectFilter = viewModel::setFlashcardSubjectFilter,
                        onSearchQueryChange = viewModel::setFlashcardSearchQuery,
                        onAddFlashcard = viewModel::addFlashcard,
                        onToggleMastered = viewModel::toggleFlashcardMastered,
                        onRecordReview = viewModel::recordFlashcardReview,
                        onDeleteFlashcard = viewModel::deleteFlashcard,
                        onPracticeInChat = onPracticeInChat
                    )
                }
            }
        }
    }
}
