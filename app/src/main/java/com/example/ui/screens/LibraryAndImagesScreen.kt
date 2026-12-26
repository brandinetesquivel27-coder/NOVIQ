package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.haptics.LocalNoviqHaptics
import com.example.data.model.LibraryItem
import com.example.data.model.SubjectArea
import com.example.data.model.UiState
import com.example.ui.components.ExpressiveFloatingPillBar
import com.example.ui.components.ExpressiveMotion
import com.example.ui.components.HorizontalScrollFadeRow
import com.example.ui.components.InteractiveSubjectBoardSheet
import com.example.ui.components.NoviqFluidLoader
import com.example.ui.components.NoviqShimmerBox
import com.example.ui.components.NoviqHighlightedTitle
import com.example.ui.components.ProgressiveBlurScrim
import com.example.ui.components.SoftReliefSurface
import com.example.ui.components.StudyRichText
import com.example.ui.components.progressiveEdgeMask
import com.example.ui.viewmodel.ImagesViewModel
import com.example.ui.viewmodel.TutorViewModel
import java.net.URLEncoder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class StudyHubSection(val label: String) {
    LIBRARY("Biblioteca"),
    IMAGES("Imágenes"),
    SUBJECTS("Áreas")
}

private data class CuratedFormulaCard(
    val title: String,
    val subject: SubjectArea,
    val summary: String,
    val referenceCaption: String
)

private val curatedStudyResources = listOf(
    CuratedFormulaCard(
        title = "Ecuación cuadrática y vértice",
        subject = SubjectArea.MATEMATICA,
        summary = "x = (-b ± √(b² - 4ac)) / (2a). Si Δ > 0 hay 2 raíces reales; vértice en x = -b / (2a).",
        referenceCaption = "Parábola y discriminante"
    ),
    CuratedFormulaCard(
        title = "Cinemática básica (MRU y MRUV)",
        subject = SubjectArea.FISICA,
        summary = "MRU: d = v · t. MRUV: v = v₀ + a · t, d = v₀·t + ½·a·t², v² = v₀² + 2·a·d.",
        referenceCaption = "Trayectoria y aceleración"
    ),
    CuratedFormulaCard(
        title = "Célula eucariota y genética",
        subject = SubjectArea.BIOLOGIA,
        summary = "Núcleo (ADN), mitocondria (ATP), cloroplasto (fotosíntesis). Cruce Aa × Aa → 1 AA : 2 Aa : 1 aa.",
        referenceCaption = "Esquema celular y Punnett"
    ),
    CuratedFormulaCard(
        title = "Molaridad, gases y pH",
        subject = SubjectArea.QUIMICA,
        summary = "n = m/M · M = n/V · C₁V₁ = C₂V₂ · PV = nRT (R = 0.0821) · pH = -log₁₀[H⁺].",
        referenceCaption = "Disoluciones y estequiometría"
    ),
    CuratedFormulaCard(
        title = "Texto argumentativo y conectores",
        subject = SubjectArea.COMUNICACION,
        summary = "Tesis clara -> Argumentos con evidencias y conectores lógicos -> Conclusión que reafirma la postura.",
        referenceCaption = "Mapa de tesis y argumentos"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryAndImagesScreen(
    tutorViewModel: TutorViewModel,
    imagesViewModel: ImagesViewModel,
    initialSection: StudyHubSection,
    reduceMotion: Boolean,
    aiBillingActive: Boolean = false,
    onOpenDrawer: () -> Unit = {},
    onSectionChanged: (StudyHubSection) -> Unit,
    onStartGuidedTopic: (SubjectArea, String) -> Unit,
    onAnalyzeImageInChat: (Bitmap, String) -> Unit = { _, _ -> },
    onOpenBillingSettings: () -> Unit = {},
    onOpenReinforcement: (SubjectArea) -> Unit = {},
    modifier: Modifier = Modifier
) {
    @Suppress("UNUSED_VARIABLE")
    val unusedBillingFlag = aiBillingActive
    @Suppress("UNUSED_VARIABLE")
    val unusedBillingCb = onOpenBillingSettings

    val libraryState by tutorViewModel.libraryItemsState.collectAsStateWithLifecycle()
    val userProfile by tutorViewModel.userProfile.collectAsStateWithLifecycle()
    var boardSubject by remember { mutableStateOf<SubjectArea?>(null) }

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
            height = 42.dp,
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
                        onClick = onOpenDrawer,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("library_open_drawer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "Abrir menú lateral"
                        )
                    }
                    NoviqHighlightedTitle(
                        title = "Biblioteca y Esquemas",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("study_hub_segmented_bar")
            ) {
                StudyHubSection.entries.forEachIndexed { index, section ->
                    SegmentedButton(
                        selected = initialSection == section,
                        onClick = { onSectionChanged(section) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = StudyHubSection.entries.size
                        ),
                        label = {
                            Text(
                                text = section.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag("hub_tab_${section.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            AnimatedContent(
                targetState = initialSection,
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    ExpressiveMotion.sharedAxisHorizontal<StudyHubSection>(
                        forward = forward,
                        reduceMotion = reduceMotion
                    )
                },
                label = "study_hub_content",
                modifier = Modifier
                    .weight(1f)
                    .progressiveEdgeMask(topFadeDp = 16.dp, bottomFadeDp = 24.dp)
            ) { section ->
                when (section) {
                    StudyHubSection.LIBRARY -> LibrarySectionContent(
                        libraryState = libraryState,
                        reduceMotion = reduceMotion,
                        onSaveCustomNote = { title, body, subject ->
                            tutorViewModel.saveCustomNoteToLibrary(title, body, subject)
                        },
                        onDeleteItem = { tutorViewModel.deleteLibraryItem(it) },
                        onStudyItem = { subject, content ->
                            onStartGuidedTopic(
                                subject,
                                "Repasemos juntos paso a paso este apunte de mi biblioteca: $content"
                            )
                        }
                    )

                    StudyHubSection.IMAGES -> ImagesSectionContent(
                        viewModel = imagesViewModel,
                        onOpenInteractiveBoard = { boardSubject = it }
                    )

                    StudyHubSection.SUBJECTS -> SubjectsScreen(
                        onStartGuidedTopic = onStartGuidedTopic,
                        onOpenSubjectBoard = { subject -> boardSubject = subject },
                        onOpenReinforcement = onOpenReinforcement
                    )
                }
            }
        }
    }

    boardSubject?.let { subject ->
        InteractiveSubjectBoardSheet(
            initialSubject = subject,
            studentGradeLevel = userProfile?.gradeLevel ?: "3° Secundaria",
            reduceMotion = reduceMotion,
            onDismiss = { boardSubject = null },
            onExplainInChat = { chosenSubject, prompt ->
                boardSubject = null
                onStartGuidedTopic(chosenSubject, prompt)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibrarySectionContent(
    libraryState: UiState<List<LibraryItem>>,
    reduceMotion: Boolean,
    onSaveCustomNote: (String, String, SubjectArea) -> Unit,
    onDeleteItem: (String) -> Unit,
    onStudyItem: (SubjectArea, String) -> Unit
) {
    var showAddSheet by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "lib_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tu Biblioteca",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Ejercicios, apuntes guardados y fichas visuales de referencia.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = { showAddSheet = true },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Nota")
                }
            }
        }

        when (libraryState) {
            UiState.Loading -> {
                item(key = "lib_loading") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                            .animateItem(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        NoviqFluidLoader(label = "Cargando biblioteca…", reduceMotion = reduceMotion)
                        NoviqShimmerBox(modifier = Modifier.fillMaxWidth().height(76.dp), reduceMotion = reduceMotion)
                        NoviqShimmerBox(modifier = Modifier.fillMaxWidth().height(76.dp), reduceMotion = reduceMotion)
                    }
                }
            }

            is UiState.Error -> {
                item(key = "lib_error") {
                    Text(
                        text = libraryState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.animateItem()
                    )
                }
            }

            is UiState.Success -> {
                if (libraryState.data.isEmpty()) {
                    item(key = "lib_empty") {
                        SoftReliefSurface(
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoStories,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Toca el ícono de marcador en cualquier respuesta de Noviq para guardarla aquí.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(libraryState.data, key = { it.id }) { item ->
                        val subject = SubjectArea.fromRaw(item.subject)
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
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SubjectReferenceThumbnail(
                                        subject = subject,
                                        reduceMotion = reduceMotion,
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Bookmark,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = subject.displayName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteItem(item.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Eliminar apunte",
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                StudyRichText(
                                    markdown = item.content.take(480),
                                    textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    accentColor = MaterialTheme.colorScheme.primary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(onClick = { onStudyItem(subject, item.content) }) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Repasar en chat")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "lib_guides_header") {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Ejercicios y guías referenciales",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.animateItem()
            )
        }

        items(curatedStudyResources, key = { it.title }) { guide ->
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SubjectReferenceThumbnail(
                            subject = guide.subject,
                            reduceMotion = reduceMotion,
                            modifier = Modifier.size(64.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = guide.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "${guide.subject.displayName} · ${guide.referenceCaption}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                    Text(
                        text = guide.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { onStudyItem(guide.subject, "${guide.title}: ${guide.summary}") }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Practicar con Noviq")
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        var noteTitle by remember { mutableStateOf("") }
        var noteBody by remember { mutableStateOf("") }
        var noteSubject by remember { mutableStateOf(SubjectArea.MATEMATICA) }
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            shape = com.example.ui.components.NoviqSheetDefaults.shape,
            containerColor = com.example.ui.components.NoviqSheetDefaults.containerColor(),
            contentColor = com.example.ui.components.NoviqSheetDefaults.contentColor(),
            scrimColor = com.example.ui.components.NoviqSheetDefaults.scrimColor(),
            dragHandle = { com.example.ui.components.NoviqSheetDefaults.DragHandle() }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Guardar apunte en Biblioteca", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = noteTitle,
                    onValueChange = { noteTitle = it },
                    label = { Text("Título del apunte") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = noteBody,
                    onValueChange = { noteBody = it },
                    label = { Text("Fórmula, resumen o idea clave") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                val noteSubjectScroll = rememberScrollState()
                HorizontalScrollFadeRow(
                    scrollState = noteSubjectScroll,
                    fadeColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(noteSubjectScroll),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SubjectArea.entries.forEach { subj ->
                            AssistChip(
                                onClick = { noteSubject = subj },
                                label = { Text(subj.shortName, maxLines = 1, softWrap = false) },
                                leadingIcon = if (noteSubject == subj) {
                                    { Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null
                            )
                        }
                    }
                }
                Button(
                    onClick = {
                        if (noteTitle.isNotBlank() && noteBody.isNotBlank()) {
                            onSaveCustomNote(noteTitle, noteBody, noteSubject)
                            showAddSheet = false
                        }
                    },
                    enabled = noteTitle.isNotBlank() && noteBody.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Guardar en mi Biblioteca")
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SubjectReferenceThumbnail(
    subject: SubjectArea,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.tertiary
    val container = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)
    val pulse = if (reduceMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "lib_thumb_motion")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(4200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "lib_thumb_phase"
        )
        anim
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = container,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.24f)),
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
            val w = size.width
            val h = size.height
            when (subject) {
                SubjectArea.MATEMATICA -> {
                    // Parabola + coordinate axes
                    drawLine(
                        color = accent.copy(alpha = 0.35f),
                        start = Offset(0f, h * 0.78f),
                        end = Offset(w, h * 0.78f),
                        strokeWidth = 1.5.dp.toPx()
                    )
                    drawLine(
                        color = accent.copy(alpha = 0.35f),
                        start = Offset(w * 0.5f, 0f),
                        end = Offset(w * 0.5f, h),
                        strokeWidth = 1.5.dp.toPx()
                    )
                    val path = Path()
                    for (i in 0..24) {
                        val t = (i / 24f) * 2f - 1f
                        val px = w * (0.5f + t * 0.42f)
                        val py = h * (0.76f - t * t * 0.58f)
                        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    drawPath(path, color = accent, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
                    drawCircle(color = secondary, radius = 3.dp.toPx(), center = Offset(w * 0.5f, h * 0.76f))
                }

                SubjectArea.FISICA -> {
                    // Harmonic wave + velocity vector
                    val wave = Path()
                    for (i in 0..28) {
                        val u = i / 28f
                        val px = u * w
                        val py = h * 0.52f + sin(u * 3f * PI.toFloat() + pulse) * (h * 0.24f)
                        if (i == 0) wave.moveTo(px, py) else wave.lineTo(px, py)
                    }
                    drawPath(wave, color = accent, style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
                    drawLine(
                        color = secondary,
                        start = Offset(w * 0.14f, h * 0.22f),
                        end = Offset(w * 0.86f, h * 0.22f),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(color = secondary, radius = 3.dp.toPx(), center = Offset(w * 0.86f, h * 0.22f))
                }

                SubjectArea.BIOLOGIA -> {
                    // Double helix strands
                    val strandA = Path()
                    val strandB = Path()
                    for (i in 0..24) {
                        val u = i / 24f
                        val py = h * (0.14f + u * 0.72f)
                        val ox = sin(u * 2.6f * PI.toFloat() + pulse) * (w * 0.24f)
                        if (i == 0) {
                            strandA.moveTo(w * 0.5f + ox, py)
                            strandB.moveTo(w * 0.5f - ox, py)
                        } else {
                            strandA.lineTo(w * 0.5f + ox, py)
                            strandB.lineTo(w * 0.5f - ox, py)
                        }
                        if (i % 4 == 0) {
                            drawLine(
                                color = secondary.copy(alpha = 0.6f),
                                start = Offset(w * 0.5f + ox, py),
                                end = Offset(w * 0.5f - ox, py),
                                strokeWidth = 1.3.dp.toPx()
                            )
                        }
                    }
                    drawPath(strandA, color = accent, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(strandB, color = secondary, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                }

                SubjectArea.QUIMICA -> {
                    // Nucleus + electron rings
                    val c = Offset(w * 0.5f, h * 0.5f)
                    drawCircle(color = accent, radius = w * 0.14f, center = c)
                    drawCircle(
                        color = accent.copy(alpha = 0.55f),
                        radius = w * 0.34f,
                        center = c,
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    drawCircle(
                        color = secondary.copy(alpha = 0.65f),
                        radius = w * 0.44f,
                        center = c,
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                    val ex = c.x + cos(pulse) * (w * 0.34f)
                    val ey = c.y + sin(pulse) * (w * 0.34f)
                    drawCircle(color = secondary, radius = 3.2.dp.toPx(), center = Offset(ex, ey))
                }

                SubjectArea.COMUNICACION -> {
                    // Concept map nodes
                    val top = Offset(w * 0.5f, h * 0.22f)
                    val left = Offset(w * 0.22f, h * 0.76f)
                    val right = Offset(w * 0.78f, h * 0.76f)
                    drawLine(accent.copy(alpha = 0.45f), top, left, strokeWidth = 1.8.dp.toPx())
                    drawLine(accent.copy(alpha = 0.45f), top, right, strokeWidth = 1.8.dp.toPx())
                    drawLine(secondary.copy(alpha = 0.45f), left, right, strokeWidth = 1.4.dp.toPx())
                    drawCircle(accent, radius = 5.5.dp.toPx(), center = top)
                    drawCircle(secondary, radius = 4.5.dp.toPx(), center = left)
                    drawCircle(secondary, radius = 4.5.dp.toPx(), center = right)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImagesSectionContent(
    viewModel: ImagesViewModel,
    onOpenInteractiveBoard: (SubjectArea) -> Unit
) {
    val uriHandler = LocalUriHandler.current
    val haptics = LocalNoviqHaptics.current
    val webSearchQuery by viewModel.webSearchQuery.collectAsStateWithLifecycle()

    LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "img_header") {
            Column(
                modifier = Modifier.animateItem(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Esquemas e Imágenes Web",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Busca esquemas, mapas conceptuales y gráficos educativos directamente en la web sin vistas previas saturadas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "img_search_box") {
            SoftReliefSurface(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Buscador web educativo",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = webSearchQuery,
                        onValueChange = { viewModel.updateWebSearchQuery(it) },
                        label = { Text("Tema o esquema (ej. célula vegetal, leyes de Mendel)") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("web_diagram_search_field")
                    )

                    val topicChipsScroll = rememberScrollState()
                    HorizontalScrollFadeRow(
                        scrollState = topicChipsScroll,
                        fadeColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(topicChipsScroll),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "Célula eucariota",
                                "Ciclo del agua",
                                "Tabla periódica",
                                "Plano inclinado física",
                                "Leyes de Mendel",
                                "Organizador gráfico comunicación"
                            ).forEach { topic ->
                                AssistChip(
                                    onClick = {
                                        haptics.tap()
                                        viewModel.updateWebSearchQuery(topic)
                                    },
                                    label = { Text(topic, maxLines = 1, softWrap = false) }
                                )
                            }
                        }
                    }

                    val activeQuery = webSearchQuery.trim().ifBlank { "esquema educativo secundaria" }
                    val enc = URLEncoder.encode(activeQuery, "UTF-8")

                    Button(
                        onClick = {
                            haptics.tap()
                            runCatching {
                                uriHandler.openUri("https://www.google.com/search?q=$enc&tbm=isch")
                            }
                        },
                        enabled = webSearchQuery.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("search_free_diagrams_button")
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Buscar imágenes en la web")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                haptics.tap()
                                runCatching {
                                    uriHandler.openUri("https://www.google.com/search?q=$enc")
                                }
                            },
                            enabled = webSearchQuery.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Búsqueda web", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = {
                                haptics.tap()
                                runCatching {
                                    uriHandler.openUri("https://www.youtube.com/results?search_query=$enc+explicacion")
                                }
                            },
                            enabled = webSearchQuery.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("YouTube", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        item(key = "img_whiteboard_shortcuts") {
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
                        text = "Esquemas interactivos integrados",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Abre directamente la pizarra de cada área para explorar gráficos, química, sistemas del cuerpo, genética y física sin salir de Noviq.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SubjectArea.entries.forEach { subject ->
                            OutlinedButton(
                                onClick = {
                                    haptics.tap()
                                    onOpenInteractiveBoard(subject)
                                },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(subject.shortName, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
    }
}
