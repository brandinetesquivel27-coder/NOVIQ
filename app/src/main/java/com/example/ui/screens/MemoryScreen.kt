package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.haptics.LocalNoviqHaptics
import com.example.data.model.SubjectArea
import com.example.data.model.SyncStatus
import com.example.data.model.TutorMemoryItem
import com.example.data.repository.MemoryRepository
import com.example.ui.components.ExpressiveFloatingPillBar
import com.example.ui.components.NoviqAnimatedDialog
import com.example.ui.components.NoviqSheetDefaults
import com.example.ui.components.SoftReliefSurface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MemoryScreen(
    memories: List<TutorMemoryItem>,
    syncStatus: SyncStatus,
    reduceMotion: Boolean,
    onOpenDrawer: () -> Unit,
    onTogglePin: (String) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onSaveManualMemory: (topic: String, summary: String, subject: SubjectArea) -> Unit,
    onContinueInChat: (TutorMemoryItem) -> Unit,
    onRetrySync: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptics = LocalNoviqHaptics.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedSubjectFilterName by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val selectedSubjectFilter = selectedSubjectFilterName?.let { raw ->
        SubjectArea.entries.firstOrNull { it.name == raw }
    }
    val filteredMemories = remember(memories, searchQuery, selectedSubjectFilter) {
        MemoryRepository.filterMemories(
            items = memories,
            query = searchQuery,
            subjectFilter = selectedSubjectFilter
        )
    }

    var draftTopic by remember { mutableStateOf("") }
    var draftSummary by remember { mutableStateOf("") }
    var draftSubject by remember { mutableStateOf(SubjectArea.MATEMATICA) }

    NoviqAnimatedDialog(
        visible = showAddDialog,
        onDismissRequest = { showAddDialog = false },
        reduceMotion = reduceMotion,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Psychology,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text("Guardar en Memoria", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Anota un tema clave, fórmula o meta para que Noviq la recuerde automáticamente en tus próximas sesiones.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SubjectArea.entries.forEach { subj ->
                        FilterChip(
                            selected = draftSubject == subj,
                            onClick = {
                                haptics.tick()
                                draftSubject = subj
                            },
                            label = { Text(subj.shortName, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = draftTopic,
                    onValueChange = { if (it.length <= 80) draftTopic = it },
                    label = { Text("Tema o fórmula") },
                    placeholder = { Text("Ej. Integración por partes / MRUV") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("memory_topic_input")
                )
                OutlinedTextField(
                    value = draftSummary,
                    onValueChange = { if (it.length <= 280) draftSummary = it },
                    label = { Text("Resumen o lo que quieres recordar") },
                    placeholder = { Text("Ej. Repasar fórmula de distancia con velocidad inicial") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("memory_summary_input")
                )
            }
        },
        confirmButton = {
            Button(
                enabled = draftTopic.trim().length >= 3,
                onClick = {
                    haptics.confirm()
                    onSaveManualMemory(
                        draftTopic.trim(),
                        draftSummary.trim().ifBlank { draftTopic.trim() },
                        draftSubject
                    )
                    draftTopic = ""
                    draftSummary = ""
                    showAddDialog = false
                },
                modifier = Modifier.testTag("memory_save_confirm")
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = { showAddDialog = false }) {
                Text("Cancelar")
            }
        }
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ExpressiveFloatingPillBar(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = {
                        haptics.tap()
                        onOpenDrawer()
                    },
                    modifier = Modifier.testTag("memory_open_drawer_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "Abrir menú"
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Memoria de Estudio",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    MemorySyncBadge(
                        syncStatus = syncStatus,
                        onRetrySync = onRetrySync
                    )
                }
                FilledTonalButton(
                    onClick = {
                        haptics.tap()
                        showAddDialog = true
                    },
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("memory_add_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Anotar", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = NoviqSheetDefaults.tileColor(),
            border = NoviqSheetDefaults.tileBorder(),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "Buscar temas, fórmulas o metas recordadas…",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Buscar memoria",
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Limpiar búsqueda",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("memory_search_field")
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedSubjectFilter == null,
                onClick = {
                    haptics.tick()
                    selectedSubjectFilterName = null
                },
                label = { Text("Todas (${memories.size})") },
                modifier = Modifier.testTag("memory_filter_all")
            )
            SubjectArea.entries.forEach { subj ->
                FilterChip(
                    selected = selectedSubjectFilter == subj,
                    onClick = {
                        haptics.tick()
                        selectedSubjectFilterName = if (selectedSubjectFilter == subj) null else subj.name
                    },
                    label = { Text(subj.shortName) },
                    modifier = Modifier.testTag("memory_filter_${subj.name.lowercase()}")
                )
            }
        }

        if (filteredMemories.isEmpty()) {
            SoftReliefSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Psychology,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Text(
                        text = if (memories.isEmpty()) {
                            "Tu Memoria de Estudio está lista"
                        } else {
                            "Sin coincidencias para tu búsqueda"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (memories.isEmpty()) {
                            "Cada vez que resuelvas ejercicios o exploremos conceptos de Matemática, Física, Ciencia o Comunicación, Noviq recordará aquí los temas clave (ignorando saludos simples) para continuar donde lo dejaste."
                        } else {
                            "Prueba con otro término o limpia el filtro de materia."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filteredMemories, key = { it.id }) { item ->
                    MemoryItemCard(
                        item = item,
                        onTogglePin = {
                            haptics.tick()
                            onTogglePin(item.id)
                        },
                        onDelete = {
                            haptics.tap()
                            onDeleteMemory(item.id)
                        },
                        onContinueInChat = {
                            haptics.tap()
                            onContinueInChat(item)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MemorySyncBadge(
    syncStatus: SyncStatus,
    onRetrySync: () -> Unit
) {
    val icon = when (syncStatus) {
        SyncStatus.SYNCED -> Icons.Rounded.CloudDone
        SyncStatus.SYNCING, SyncStatus.RETRYING -> Icons.Rounded.Sync
        SyncStatus.PENDING -> Icons.Rounded.CloudOff
        SyncStatus.LOCAL_ONLY -> Icons.Rounded.CloudQueue
    }
    val tint = when (syncStatus) {
        SyncStatus.SYNCED -> Color(0xFF16A34A)
        SyncStatus.SYNCING -> MaterialTheme.colorScheme.primary
        SyncStatus.RETRYING, SyncStatus.PENDING -> Color(0xFFF59E0B)
        SyncStatus.LOCAL_ONLY -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(enabled = syncStatus == SyncStatus.PENDING || syncStatus == SyncStatus.RETRYING) {
                onRetrySync()
            }
            .testTag("memory_sync_badge")
    ) {
        Icon(
            imageVector = icon,
            contentDescription = syncStatus.label,
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = syncStatus.label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MemoryItemCard(
    item: TutorMemoryItem,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
    onContinueInChat: () -> Unit
) {
    val subject = SubjectArea.fromRaw(item.subject)
    val dateLabel = remember(item.updatedAtMillis) {
        if (item.updatedAtMillis > 0L) {
            SimpleDateFormat("dd MMM · HH:mm", Locale.forLanguageTag("es-PE")).format(Date(item.updatedAtMillis))
        } else {
            "Reciente"
        }
    }

    SoftReliefSurface(
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("memory_card_${item.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                    ) {
                        Text(
                            text = subject.shortName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("memory_pin_${item.id}")
                    ) {
                        Icon(
                            imageVector = if (item.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                            contentDescription = if (item.isPinned) "Desfijar recuerdo" else "Fijar recuerdo",
                            tint = if (item.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("memory_delete_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Eliminar recuerdo",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = item.topic,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = item.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (item.masteryHint.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                        color = Color.Transparent,
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Text(
                            text = item.masteryHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    Spacer(Modifier.width(4.dp))
                }
                TextButton(
                    onClick = onContinueInChat,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("memory_continue_${item.id}")
                ) {
                    Text("Continuar en chat", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
