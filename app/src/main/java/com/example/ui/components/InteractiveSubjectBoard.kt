package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.haptics.LocalNoviqHaptics
import com.example.data.model.SubjectArea
import com.example.ui.components.whiteboard.CommunicationWhiteboardPane
import com.example.ui.components.whiteboard.GradeLevel
import com.example.ui.components.whiteboard.MathWhiteboardPane
import com.example.ui.components.whiteboard.PhysicsWhiteboardPane
import com.example.ui.components.whiteboard.ScienceBiologyPane
import com.example.ui.components.whiteboard.ScienceChemistryPane
import com.example.ui.components.whiteboard.WhiteboardInteractiveLabCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InteractiveSubjectBoardSheet(
    initialSubject: SubjectArea,
    studentGradeLevel: String = "3° Secundaria",
    reduceMotion: Boolean,
    onDismiss: () -> Unit,
    onExplainInChat: (SubjectArea, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = NoviqSheetDefaults.shape,
        containerColor = NoviqSheetDefaults.containerColor(),
        contentColor = NoviqSheetDefaults.contentColor(),
        scrimColor = NoviqSheetDefaults.scrimColor(),
        dragHandle = { NoviqSheetDefaults.DragHandle() }
    ) {
        InteractiveSubjectBoard(
            initialSubject = initialSubject,
            studentGradeLevel = studentGradeLevel,
            reduceMotion = reduceMotion,
            onClose = onDismiss,
            onExplainInChat = { subject, prompt ->
                onDismiss()
                onExplainInChat(subject, prompt)
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        )
    }
}

@Composable
fun InteractiveSubjectBoard(
    initialSubject: SubjectArea,
    studentGradeLevel: String = "3° Secundaria",
    reduceMotion: Boolean,
    onExplainInChat: (SubjectArea, String) -> Unit,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null
) {
    val haptics = LocalNoviqHaptics.current
    var activeSubject by rememberSaveable { mutableStateOf(initialSubject) }
    var currentPromptToSend by remember { mutableStateOf("") }

    LaunchedEffect(initialSubject) {
        activeSubject = initialSubject
    }

    val subjectScroll = rememberScrollState()

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .testTag("interactive_subject_board"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            NoviqHighlightedTitle(
                title = "Pizarra interactiva",
                subtitle = "Ramas, subtemas y simulaciones · $studentGradeLevel",
                modifier = Modifier.weight(1f)
            )
            if (onClose != null) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("whiteboard_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cerrar pizarra"
                    )
                }
            }
        }

        HorizontalScrollFadeRow(scrollState = subjectScroll) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(subjectScroll),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SubjectArea.availableForGrade(studentGradeLevel).forEach { subject ->
                    val icon = when (subject) {
                        SubjectArea.MATEMATICA -> Icons.Rounded.Calculate
                        SubjectArea.BIOLOGIA -> Icons.Rounded.Biotech
                        SubjectArea.QUIMICA -> Icons.Rounded.Science
                        SubjectArea.FISICA -> Icons.Rounded.Bolt
                        SubjectArea.COMUNICACION -> Icons.AutoMirrored.Rounded.MenuBook
                    }
                    FilterChip(
                        selected = activeSubject == subject,
                        onClick = {
                            haptics.tap()
                            activeSubject = subject
                        },
                        leadingIcon = {
                            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(subject.shortName, maxLines = 1, softWrap = false) },
                        modifier = Modifier.testTag("whiteboard_subject_${subject.name.lowercase()}")
                    )
                }
            }
        }

        AnimatedContent(
            targetState = activeSubject,
            label = "whiteboard_subject_content"
        ) { subject ->
            when (subject) {
                SubjectArea.MATEMATICA -> MathWhiteboardPane(
                    studentGradeLevel = studentGradeLevel,
                    onPromptChanged = { currentPromptToSend = it }
                )

                SubjectArea.BIOLOGIA -> ScienceBiologyPane(
                    grade = GradeLevel.fromRaw(studentGradeLevel),
                    reduceMotion = reduceMotion,
                    onPromptChanged = { currentPromptToSend = it }
                )

                SubjectArea.QUIMICA -> ScienceChemistryPane(
                    grade = GradeLevel.fromRaw(studentGradeLevel),
                    reduceMotion = reduceMotion,
                    onPromptChanged = { currentPromptToSend = it }
                )

                SubjectArea.FISICA -> PhysicsWhiteboardPane(
                    studentGradeLevel = studentGradeLevel,
                    reduceMotion = reduceMotion,
                    onPromptChanged = { currentPromptToSend = it }
                )

                SubjectArea.COMUNICACION -> CommunicationWhiteboardPane(
                    studentGradeLevel = studentGradeLevel,
                    onPromptChanged = { currentPromptToSend = it }
                )
            }
        }

        WhiteboardInteractiveLabCard(
            accentColor = MaterialTheme.colorScheme.primary,
            reduceMotion = reduceMotion,
            onSendExpressionToChat = { prompt ->
                onExplainInChat(activeSubject, prompt)
            }
        )

        Button(
            onClick = {
                haptics.confirm()
                val prompt = currentPromptToSend.ifBlank {
                    "Hola Noviq, ayúdame paso a paso con esta pizarra de ${activeSubject.displayName} ($studentGradeLevel)."
                }
                onExplainInChat(activeSubject, prompt)
            },
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("whiteboard_send_to_chat_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Send,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Explicar en el chat con Noviq",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
