package com.example.ui.components.whiteboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp

private enum class ScienceDivision(val label: String) {
    CHEMISTRY("Química"),
    BIOLOGY("Biología")
}

@Composable
fun ScienceWhiteboardPane(
    studentGradeLevel: String,
    reduceMotion: Boolean,
    onPromptChanged: (String) -> Unit
) {
    var grade by remember { mutableStateOf(GradeLevel.fromRaw(studentGradeLevel)) }
    var division by remember { mutableStateOf(ScienceDivision.CHEMISTRY) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GradeLevelSelectorBar(
            selectedGrade = grade,
            onGradeChange = { grade = it }
        )

        WhiteboardChipSelector(
            items = ScienceDivision.entries,
            selected = division,
            labelOf = { it.label },
            onSelected = { division = it },
            tagOf = { "science_division_${it.name.lowercase()}" }
        )

        when (division) {
            ScienceDivision.CHEMISTRY -> ScienceChemistryPane(
                grade = grade,
                reduceMotion = reduceMotion,
                onPromptChanged = onPromptChanged
            )

            ScienceDivision.BIOLOGY -> ScienceBiologyPane(
                grade = grade,
                reduceMotion = reduceMotion,
                onPromptChanged = onPromptChanged
            )
        }
    }
}
