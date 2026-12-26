package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.haptics.LocalNoviqHaptics
import com.example.data.model.StudySession
import com.example.data.model.SubjectArea
import com.example.data.model.SyncStatus
import com.example.data.model.UiState
import com.example.data.repository.IconMonochromeStyle
import com.example.data.repository.VisualVariant
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import java.text.Normalizer

enum class DrawerDestination {
    CHAT,
    VOICE,
    MOTIVATION,
    WHITEBOARD,
    REINFORCEMENT,
    STUDY_TOOLS,
    LIBRARY,
    IMAGES,
    MEMORY,
    PROGRESS,
    SETTINGS
}

@Composable
fun StudyDrawerContent(
    studentName: String,
    studentEmail: String?,
    studentPhotoUrl: String? = null,
    visualVariant: VisualVariant,
    iconStyle: IconMonochromeStyle,
    reduceMotion: Boolean,
    sessionsState: UiState<List<StudySession>>,
    activeSessionId: String?,
    currentDestination: DrawerDestination,
    syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
    onRetrySync: () -> Unit = {},
    onNewChat: () -> Unit,
    onSelectSession: (StudySession) -> Unit,
    onDeleteSession: (String) -> Unit,
    onNavigate: (DrawerDestination) -> Unit,
    onSignInRequested: () -> Unit
) {
    var guestLockedFeatureTitle by remember { mutableStateOf<String?>(null) }
    val retainedLockedFeature = rememberRetainedValue(guestLockedFeatureTitle) ?: ""
    val isGuest = studentEmail.isNullOrBlank()
    val isDark = LocalIsDarkTheme.current
    val glass = LocalLiquidGlassConfig.current

    NoviqAnimatedDialog(
        visible = guestLockedFeatureTitle != null,
        onDismissRequest = { guestLockedFeatureTitle = null },
        reduceMotion = reduceMotion,
        title = { Text("Función exclusiva de cuenta Google") },
        text = {
            Text(
                "Para acceder a '$retainedLockedFeature', así como al respaldo en la nube, herramientas de estudio, refuerzo y biblioteca, inicia sesión con tu cuenta de Google."
            )
        },
        confirmButton = {
            FilledTonalButton(
                onClick = {
                    guestLockedFeatureTitle = null
                    onSignInRequested()
                },
                colors = if (glass.enabled) {
                    ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (isDark) Color(0xFF1D66E8).copy(alpha = 0.45f) else Color(0xFFDBEAFE),
                        contentColor = if (isDark) Color.White else Color(0xFF0A162E)
                    )
                } else {
                    ButtonDefaults.filledTonalButtonColors()
                }
            ) {
                Text("Iniciar sesión con Google")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = { guestLockedFeatureTitle = null },
                border = if (glass.enabled) {
                    BorderStroke(
                        1.dp,
                        if (isDark) Color(0xFF7DD3FC).copy(alpha = 0.45f) else Color(0xFF93C5FD)
                    )
                } else {
                    ButtonDefaults.outlinedButtonBorder()
                }
            ) {
                Text("Cancelar")
            }
        }
    )
    val haptics = LocalNoviqHaptics.current
    val sheetContainerColor = when {
        glass.enabled && isDark -> Color(0xFF071329).copy(alpha = 0.94f)
        glass.enabled -> Color(0xFFF3F8FF).copy(alpha = 0.95f)
        else -> MaterialTheme.colorScheme.surface
    }
    val sheetContentColor = when {
        glass.enabled && isDark -> Color.White
        glass.enabled -> Color(0xFF0A162E)
        else -> MaterialTheme.colorScheme.onSurface
    }
    val drawerShape = RoundedCornerShape(topEnd = 30.dp, bottomEnd = 30.dp)

    ModalDrawerSheet(
        drawerContainerColor = sheetContainerColor,
        drawerContentColor = sheetContentColor,
        drawerShape = drawerShape,
        modifier = Modifier
            .width(312.dp)
            .clip(drawerShape)
            .then(
                if (glass.enabled) {
                    Modifier.background(
                        Brush.verticalGradient(
                            colors = if (isDark) {
                                listOf(
                                    Color(0xFF143570).copy(alpha = 0.34f),
                                    Color(0xFF071329).copy(alpha = 0.08f),
                                    Color(0xFF0D2856).copy(alpha = 0.28f)
                                )
                            } else {
                                listOf(
                                    Color(0xFFDBEAFE).copy(alpha = 0.56f),
                                    Color.White.copy(alpha = 0.14f),
                                    Color(0xFFE0F2FE).copy(alpha = 0.44f)
                                )
                            }
                        )
                    )
                } else {
                    Modifier
                }
            )
    ) {
        Box(modifier = Modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Active Student Account + Brand Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                NoviqLogoBadge(
                    variant = visualVariant,
                    iconStyle = iconStyle,
                    reduceMotion = reduceMotion,
                    size = 42.dp,
                    cornerRadius = 12.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = studentName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "17.6.5",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(
                        text = studentEmail ?: "Cuenta local · Modo invitado",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val syncIcon = when (syncStatus) {
                        SyncStatus.SYNCED -> Icons.Rounded.CloudDone
                        SyncStatus.SYNCING, SyncStatus.RETRYING -> Icons.Rounded.Sync
                        SyncStatus.PENDING -> Icons.Rounded.CloudOff
                        SyncStatus.LOCAL_ONLY -> Icons.Rounded.CloudQueue
                    }
                    val syncTint = when (syncStatus) {
                        SyncStatus.SYNCED -> Color(0xFF16A34A)
                        SyncStatus.SYNCING -> MaterialTheme.colorScheme.primary
                        SyncStatus.RETRYING, SyncStatus.PENDING -> Color(0xFFF59E0B)
                        SyncStatus.LOCAL_ONLY -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .clickable(enabled = syncStatus == SyncStatus.PENDING || syncStatus == SyncStatus.RETRYING) {
                                onRetrySync()
                            }
                            .testTag("drawer_sync_status_chip")
                    ) {
                        Icon(
                            imageVector = syncIcon,
                            contentDescription = syncStatus.label,
                            tint = syncTint,
                            modifier = Modifier.size(12.dp)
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
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = studentName.take(1).uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (!studentPhotoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = studentPhotoUrl,
                                contentDescription = "Avatar de $studentName",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }
                }
            }

            // New Chat Primary Action
            FilledTonalButton(
                onClick = {
                    haptics.tap()
                    onNewChat()
                },
                shape = RoundedCornerShape(16.dp),
                colors = if (glass.enabled) {
                    ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (isDark) {
                            Color(0xFF1D66E8).copy(alpha = 0.34f)
                        } else {
                            Color(0xFFDBEAFE).copy(alpha = 0.92f)
                        },
                        contentColor = if (isDark) Color.White else Color(0xFF0A162E)
                    )
                } else {
                    ButtonDefaults.filledTonalButtonColors()
                },
                border = if (glass.enabled) {
                    BorderStroke(
                        1.dp,
                        if (isDark) Color(0xFF7DD3FC).copy(alpha = 0.36f) else Color.White.copy(alpha = 0.90f)
                    )
                } else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("drawer_new_chat_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddComment,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Nuevo chat",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Unified Hamburger Navigation (replaces fixed bottom bar)
            DrawerShortcutItem(
                label = "Chat con Noviq",
                icon = Icons.Outlined.Forum,
                selected = currentDestination == DrawerDestination.CHAT,
                testTag = "drawer_nav_chat",
                onClick = { onNavigate(DrawerDestination.CHAT) }
            )
            DrawerShortcutItem(
                label = "Voz en vivo",
                icon = Icons.Outlined.RecordVoiceOver,
                selected = currentDestination == DrawerDestination.VOICE,
                testTag = "drawer_nav_voice",
                onClick = {
                    if (isGuest) guestLockedFeatureTitle = "Voz en vivo"
                    else onNavigate(DrawerDestination.VOICE)
                }
            )
            DrawerShortcutItem(
                label = "Motivación del día",
                icon = Icons.Outlined.FavoriteBorder,
                selected = currentDestination == DrawerDestination.MOTIVATION,
                testTag = "drawer_nav_motivation",
                onClick = {
                    if (isGuest) guestLockedFeatureTitle = "Motivación del día"
                    else onNavigate(DrawerDestination.MOTIVATION)
                }
            )
            DrawerShortcutItem(
                label = "Pizarra interactiva",
                icon = Icons.Outlined.Draw,
                selected = currentDestination == DrawerDestination.WHITEBOARD,
                testTag = "drawer_nav_whiteboard",
                onClick = { onNavigate(DrawerDestination.WHITEBOARD) }
            )
            DrawerShortcutItem(
                label = "Refuerzo de materia",
                icon = Icons.Outlined.TrackChanges,
                selected = currentDestination == DrawerDestination.REINFORCEMENT,
                testTag = "drawer_nav_reinforcement",
                onClick = {
                    if (isGuest) guestLockedFeatureTitle = "Refuerzo de materia"
                    else onNavigate(DrawerDestination.REINFORCEMENT)
                }
            )
            DrawerShortcutItem(
                label = "Herramientas de estudio",
                icon = Icons.Outlined.Style,
                selected = currentDestination == DrawerDestination.STUDY_TOOLS,
                testTag = "drawer_nav_study_tools",
                onClick = {
                    if (isGuest) guestLockedFeatureTitle = "Herramientas de estudio"
                    else onNavigate(DrawerDestination.STUDY_TOOLS)
                }
            )
            DrawerShortcutItem(
                label = "Biblioteca",
                icon = Icons.Outlined.AutoStories,
                selected = currentDestination == DrawerDestination.LIBRARY,
                testTag = "drawer_nav_library",
                onClick = {
                    if (isGuest) guestLockedFeatureTitle = "Biblioteca"
                    else onNavigate(DrawerDestination.LIBRARY)
                }
            )
            DrawerShortcutItem(
                label = "Esquemas e imágenes",
                icon = Icons.Outlined.Image,
                selected = currentDestination == DrawerDestination.IMAGES,
                testTag = "drawer_nav_images",
                onClick = {
                    if (isGuest) guestLockedFeatureTitle = "Esquemas e imágenes"
                    else onNavigate(DrawerDestination.IMAGES)
                }
            )
            DrawerShortcutItem(
                label = "Memoria de estudio",
                icon = Icons.Outlined.Psychology,
                selected = currentDestination == DrawerDestination.MEMORY,
                testTag = "drawer_nav_memory",
                onClick = { onNavigate(DrawerDestination.MEMORY) }
            )
            DrawerShortcutItem(
                label = "Logros y progreso",
                icon = Icons.Outlined.EmojiEvents,
                selected = currentDestination == DrawerDestination.PROGRESS,
                testTag = "drawer_nav_progress",
                onClick = {
                    if (isGuest) guestLockedFeatureTitle = "Logros y progreso"
                    else onNavigate(DrawerDestination.PROGRESS)
                }
            )
            DrawerShortcutItem(
                label = "Configuración y estilo",
                icon = Icons.Outlined.Settings,
                selected = currentDestination == DrawerDestination.SETTINGS,
                testTag = "drawer_nav_settings",
                onClick = { onNavigate(DrawerDestination.SETTINGS) }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

            var historySearchQuery by rememberSaveable { mutableStateOf("") }

            Text(
                text = "Historial de chats",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Surface(
                shape = RoundedCornerShape(50),
                color = NoviqSheetDefaults.tileColor(),
                border = NoviqSheetDefaults.tileBorder(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp)
            ) {
                OutlinedTextField(
                    value = historySearchQuery,
                    onValueChange = { historySearchQuery = it },
                    placeholder = {
                        Text(
                            text = "Buscar por tema o materia…",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Buscar historial",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (historySearchQuery.isNotBlank()) {
                            IconButton(
                                onClick = { historySearchQuery = "" },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Limpiar búsqueda",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall,
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("drawer_history_search_field")
                )
            }

            // Ordered Chat History List
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (sessionsState) {
                    UiState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            NoviqFluidLoader(modifier = Modifier.size(26.dp))
                        }
                    }

                    is UiState.Error -> {
                        Text(
                            text = sessionsState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }

                    is UiState.Success -> {
                        val filteredSessions = remember(sessionsState.data, historySearchQuery) {
                            filterStudySessions(sessionsState.data, historySearchQuery)
                        }
                        if (sessionsState.data.isEmpty()) {
                            Text(
                                text = "Tus conversaciones recientes aparecerán aquí.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        } else if (filteredSessions.isEmpty()) {
                            Text(
                                text = "No encontramos chats que coincidan con \"${historySearchQuery.trim()}\".",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                    .testTag("drawer_history_empty_search")
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(vertical = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(filteredSessions, key = { it.id }) { session ->
                                    val selected = session.id == activeSessionId
                                    val bg by animateColorAsState(
                                        targetValue = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                        },
                                        animationSpec = if (reduceMotion) tween(0) else tween(200),
                                        label = "drawer_session_bg"
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = bg,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                haptics.tap()
                                                onSelectSession(session)
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                                contentDescription = null,
                                                tint = if (selected) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = session.title,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${SubjectArea.fromRaw(session.subject).shortName} · ${session.messageCount} msgs",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDeleteSession(session.id) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Eliminar conversación",
                                                    modifier = Modifier.size(16.dp)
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
        }
        if (glass.enabled) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(1.2.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.verticalGradient(
                            colors = if (isDark) {
                                listOf(
                                    Color.White.copy(alpha = 0.08f),
                                    Color(0xFF7DD3FC).copy(alpha = 0.42f),
                                    Color.White.copy(alpha = 0.14f)
                                )
                            } else {
                                listOf(
                                    Color.White.copy(alpha = 0.65f),
                                    Color(0xFF60A5FA).copy(alpha = 0.45f),
                                    Color.White.copy(alpha = 0.65f)
                                )
                            }
                        )
                    )
            )
        }
        }
    }
}

@Composable
private fun DrawerShortcutItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val haptics = LocalNoviqHaptics.current
    val glass = LocalLiquidGlassConfig.current
    val isDark = LocalIsDarkTheme.current
    val colors = if (glass.enabled) {
        NavigationDrawerItemDefaults.colors(
            selectedContainerColor = if (isDark) {
                Color(0xFF1D66E8).copy(alpha = 0.36f)
            } else {
                Color(0xFFDBEAFE).copy(alpha = 0.90f)
            },
            unselectedContainerColor = Color.Transparent,
            selectedIconColor = if (isDark) Color(0xFF93E5FF) else MaterialTheme.colorScheme.primary,
            selectedTextColor = if (isDark) Color.White else Color(0xFF0A162E),
            unselectedIconColor = if (isDark) Color(0xFFBFDBFE).copy(alpha = 0.92f) else Color(0xFF1E3A8A),
            unselectedTextColor = if (isDark) Color.White.copy(alpha = 0.94f) else Color(0xFF0F172A)
        )
    } else {
        NavigationDrawerItemDefaults.colors()
    }
    NavigationDrawerItem(
        label = { Text(label, style = MaterialTheme.typography.labelLarge) },
        icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp)) },
        selected = selected,
        colors = colors,
        onClick = {
            haptics.tap()
            onClick()
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .height(44.dp)
            .testTag(testTag)
    )
}

fun filterStudySessions(
    sessions: List<StudySession>,
    rawQuery: String
): List<StudySession> {
    val cleanQuery = stripAccentsForSearch(rawQuery).trim()
    if (cleanQuery.isBlank()) return sessions
    val tokens = cleanQuery.split(Regex("\\s+")).filter { it.isNotBlank() }
    if (tokens.isEmpty()) return sessions
    return sessions.filter { session ->
        val subjectArea = SubjectArea.fromRaw(session.subject)
        val haystack = stripAccentsForSearch(
            "${session.title} ${subjectArea.displayName} ${subjectArea.shortName} ${session.lastPreview}"
        )
        tokens.all { token -> haystack.contains(token) }
    }
}

private fun stripAccentsForSearch(value: String): String {
    val normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
    return Regex("\\p{InCombiningDiacriticalMarks}+").replace(normalized, "").lowercase()
}

