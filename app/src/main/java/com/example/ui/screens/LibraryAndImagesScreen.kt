package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.LibraryItem
import com.example.data.model.SavedStudyImage
import com.example.data.model.SubjectArea
import com.example.data.model.UiState
import com.example.ui.components.GeminiAttributionPill
import com.example.ui.components.SoftReliefSurface
import com.example.ui.components.StudyRichText
import com.example.ui.viewmodel.ImageGenUiState
import com.example.ui.viewmodel.ImagesViewModel
import com.example.ui.viewmodel.TutorViewModel

enum class StudyHubSection(val label: String) {
    LIBRARY("Biblioteca"),
    IMAGES("Imágenes"),
    SUBJECTS("Áreas")
}

private data class CuratedFormulaCard(
    val title: String,
    val subject: SubjectArea,
    val summary: String
)

private val curatedStudyResources = listOf(
    CuratedFormulaCard(
        title = "Ecuación cuadrática y discriminante",
        subject = SubjectArea.MATEMATICA,
        summary = "x = (-b ± √(b² - 4ac)) / (2a). Si Δ > 0 hay 2 soluciones reales; si Δ = 0 hay 1; si Δ < 0 no hay soluciones reales."
    ),
    CuratedFormulaCard(
        title = "Cinemática básica (MRU y MRUV)",
        subject = SubjectArea.FISICA,
        summary = "MRU: d = v · t. MRUV: v = v₀ + a · t, d = v₀·t + ½·a·t², v² = v₀² + 2·a·d."
    ),
    CuratedFormulaCard(
        title = "Pasos del método científico",
        subject = SubjectArea.CIENCIA_TECNOLOGIA,
        summary = "1) Observación, 2) Pregunta de indagación, 3) Hipótesis (variables independiente y dependiente), 4) Experimentación, 5) Análisis y conclusiones."
    ),
    CuratedFormulaCard(
        title = "Estructura de un texto argumentativo",
        subject = SubjectArea.COMUNICACION,
        summary = "Introducción con tesis clara -> Argumentos respaldados con evidencias y conectores lógicos -> Conclusión que reafirma la postura."
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryAndImagesScreen(
    tutorViewModel: TutorViewModel,
    imagesViewModel: ImagesViewModel,
    initialSection: StudyHubSection,
    reduceMotion: Boolean,
    onOpenDrawer: () -> Unit = {},
    onSectionChanged: (StudyHubSection) -> Unit,
    onStartGuidedTopic: (SubjectArea, String) -> Unit,
    onAnalyzeImageInChat: (Bitmap, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val libraryState by tutorViewModel.libraryItemsState.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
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
                    Text(
                        text = "Biblioteca y Esquemas",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                GeminiAttributionPill()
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
                    if (reduceMotion) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                    }
                },
                label = "study_hub_content",
                modifier = Modifier.weight(1f)
            ) { section ->
                when (section) {
                    StudyHubSection.LIBRARY -> LibrarySectionContent(
                        libraryState = libraryState,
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
                        reduceMotion = reduceMotion,
                        onAnalyzeImageInChat = onAnalyzeImageInChat
                    )

                    StudyHubSection.SUBJECTS -> SubjectsScreen(
                        onStartGuidedTopic = onStartGuidedTopic
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibrarySectionContent(
    libraryState: UiState<List<LibraryItem>>,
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
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                        text = "Apuntes guardados de tus chats y fichas clave para repasar.",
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
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Text(
                        text = libraryState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            is UiState.Success -> {
                if (libraryState.data.isEmpty()) {
                    item {
                        SoftReliefSurface(
                            shape = RoundedCornerShape(20.dp),
                            elevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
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
                            shape = RoundedCornerShape(20.dp),
                            elevation = 3.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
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
                                    IconButton(
                                        onClick = { onDeleteItem(item.id) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Eliminar apunte",
                                            modifier = Modifier.size(18.dp)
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
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = subject.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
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

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Guías rápidas de secundaria",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(curatedStudyResources) { guide ->
            SoftReliefSurface(
                shape = RoundedCornerShape(20.dp),
                elevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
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
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = guide.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = guide.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = guide.subject.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        TextButton(onClick = { onStudyItem(guide.subject, "${guide.title}: ${guide.summary}") }) {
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
        ModalBottomSheet(onDismissRequest = { showAddSheet = false }) {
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SubjectArea.entries.forEach { subj ->
                        AssistChip(
                            onClick = { noteSubject = subj },
                            label = { Text(subj.shortName) },
                            leadingIcon = if (noteSubject == subj) {
                                { Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null
                        )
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
private fun ImagesSectionContent(
    viewModel: ImagesViewModel,
    reduceMotion: Boolean,
    onAnalyzeImageInChat: (Bitmap, String) -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val savedImages by viewModel.savedImages.collectAsStateWithLifecycle()
    val sourceForEdit by viewModel.sourceImageForEdit.collectAsStateWithLifecycle()
    val promptText by viewModel.activePrompt.collectAsStateWithLifecycle()

    var previewImage by remember { mutableStateOf<SavedStudyImage?>(null) }

    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val bmp = decodeImageUri(context, uri)
            if (bmp != null) {
                viewModel.setSourceImageForEdit(bmp)
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Estudio de Imágenes",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    GeminiAttributionPill()
                }
                Text(
                    text = "Crea esquemas visuales de estudio o edita diagramas a partir de una imagen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            SoftReliefSurface(
                shape = RoundedCornerShape(24.dp),
                elevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AnimatedVisibility(visible = sourceForEdit != null) {
                        sourceForEdit?.let { bmp ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Imagen base para editar",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Modo edición activo",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Describe qué cambiar o añadir en esta imagen.",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    IconButton(onClick = { viewModel.setSourceImageForEdit(null) }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Quitar imagen base")
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = promptText,
                        onValueChange = { viewModel.updatePrompt(it) },
                        label = {
                            Text(
                                if (sourceForEdit != null) {
                                    "Instrucción para editar la imagen"
                                } else {
                                    "Describe el diagrama o esquema que deseas crear"
                                }
                            )
                        },
                        placeholder = {
                            Text("Ej. Esquema claro de la célula vegetal con sus partes")
                        },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("image_prompt_field")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "Esquema de célula eucariota con partes claras",
                            "Diagrama de fuerzas en plano inclinado (Física)",
                            "Ciclo del agua ilustrado para secundaria"
                        ).forEach { idea ->
                            AssistChip(
                                onClick = { viewModel.updatePrompt(idea) },
                                label = { Text(idea, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                pickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = uiState !is ImageGenUiState.Loading,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Editar foto")
                        }

                        Button(
                            onClick = { viewModel.generateOrEdit(promptText) },
                            enabled = promptText.isNotBlank() && uiState !is ImageGenUiState.Loading,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("generate_image_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (sourceForEdit != null) "Aplicar edición" else "Crear imagen")
                        }
                    }
                }
            }
        }

        // Result / Loading / Error state
        item {
            when (val state = uiState) {
                ImageGenUiState.Idle -> Unit
                ImageGenUiState.Loading -> {
                    SoftReliefSurface(
                        shape = RoundedCornerShape(22.dp),
                        elevation = 3.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = "Creando tu recurso visual con Gemini (puede tomar entre 20 y 60 s)…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is ImageGenUiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No se pudo completar: ${state.message}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            if (promptText.isNotBlank()) {
                                TextButton(onClick = { viewModel.generateOrEdit(promptText) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Reintentar",
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                is ImageGenUiState.Success -> {
                    SoftReliefSurface(
                        shape = RoundedCornerShape(22.dp),
                        elevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Imagen creada",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Image(
                                bitmap = state.bitmap.asImageBitmap(),
                                contentDescription = state.prompt,
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                            )
                            Text(
                                text = state.prompt,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { viewModel.setSourceImageForEdit(state.bitmap) }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Editar")
                                }
                                TextButton(onClick = { onAnalyzeImageInChat(state.bitmap, state.prompt) }) {
                                    Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Analizar en chat")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Imágenes guardadas (${savedImages.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (savedImages.isEmpty()) {
            item {
                SoftReliefSurface(
                    shape = RoundedCornerShape(20.dp),
                    elevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Aquí verás tus diagramas e ilustraciones de estudio generadas o editadas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(savedImages, key = { it.id }) { saved ->
                val bmp = remember(saved.filePath) { viewModel.decodeSavedBitmap(saved.filePath) }
                if (bmp != null) {
                    SoftReliefSurface(
                        shape = RoundedCornerShape(20.dp),
                        elevation = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { previewImage = saved }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = saved.prompt,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = saved.prompt,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(
                                        onClick = { viewModel.setSourceImageForEdit(bmp) },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Editar", style = MaterialTheme.typography.labelMedium)
                                    }
                                    TextButton(
                                        onClick = { onAnalyzeImageInChat(bmp, saved.prompt) },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                    ) {
                                        Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Analizar", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                            IconButton(onClick = { viewModel.deleteSavedImage(saved.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar imagen")
                            }
                        }
                    }
                }
            }
        }
    }

    previewImage?.let { item ->
        val fullBmp = remember(item.filePath) { viewModel.decodeSavedBitmap(item.filePath) }
        if (fullBmp != null) {
            Dialog(onDismissRequest = { previewImage = null }) {
                SoftReliefSurface(
                    shape = RoundedCornerShape(24.dp),
                    elevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            bitmap = fullBmp.asImageBitmap(),
                            contentDescription = item.prompt,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(16.dp))
                        )
                        Text(item.prompt, style = MaterialTheme.typography.bodySmall)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = {
                                onAnalyzeImageInChat(fullBmp, item.prompt)
                                previewImage = null
                            }) {
                                Text("Analizar en chat")
                            }
                            TextButton(onClick = {
                                viewModel.setSourceImageForEdit(fullBmp)
                                previewImage = null
                            }) {
                                Text("Editar")
                            }
                            TextButton(onClick = { previewImage = null }) {
                                Text("Cerrar")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun decodeImageUri(context: android.content.Context, uri: Uri): Bitmap? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.isMutableRequired = true
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
    } catch (_: Exception) {
        null
    }
}
