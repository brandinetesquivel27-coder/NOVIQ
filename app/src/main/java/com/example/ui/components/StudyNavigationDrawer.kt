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
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.data.model.UiState
import com.example.data.repository.IconMonochromeStyle
import com.example.data.repository.VisualVariant
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig

enum class DrawerDestination {
    CHAT,
    VOICE,
    REINFORCEMENT,
    STUDY_TOOLS,
    LIBRARY,
    IMAGES,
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
    onNewChat: () -> Unit,
    onSelectSession: (StudySession) -> Unit,
    onDeleteSession: (String) -> Unit,
    onNavigate: (DrawerDestination) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val glass = LocalLiquidGlassConfig.current
    val haptics = LocalNoviqHaptics.current
    val sheetContainerColor = if (glass.enabled) {
        MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.90f else 0.94f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    ModalDrawerSheet(
        drawerContainerColor = sheetContainerColor,
        modifier = Modifier.width(312.dp)
    ) {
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
                                text = "17.6.4",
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
                onClick = { onNavigate(DrawerDestination.VOICE) }
            )
            DrawerShortcutItem(
                label = "Refuerzo de materia",
                icon = Icons.Outlined.TrackChanges,
                selected = currentDestination == DrawerDestination.REINFORCEMENT,
                testTag = "drawer_nav_reinforcement",
                onClick = { onNavigate(DrawerDestination.REINFORCEMENT) }
            )
            DrawerShortcutItem(
                label = "Herramientas de estudio",
                icon = Icons.Outlined.Style,
                selected = currentDestination == DrawerDestination.STUDY_TOOLS,
                testTag = "drawer_nav_study_tools",
                onClick = { onNavigate(DrawerDestination.STUDY_TOOLS) }
            )
            DrawerShortcutItem(
                label = "Biblioteca",
                icon = Icons.Outlined.AutoStories,
                selected = currentDestination == DrawerDestination.LIBRARY,
                testTag = "drawer_nav_library",
                onClick = { onNavigate(DrawerDestination.LIBRARY) }
            )
            DrawerShortcutItem(
                label = "Esquemas e imágenes",
                icon = Icons.Outlined.Image,
                selected = currentDestination == DrawerDestination.IMAGES,
                testTag = "drawer_nav_images",
                onClick = { onNavigate(DrawerDestination.IMAGES) }
            )
            DrawerShortcutItem(
                label = "Logros y progreso",
                icon = Icons.Outlined.EmojiEvents,
                selected = currentDestination == DrawerDestination.PROGRESS,
                testTag = "drawer_nav_progress",
                onClick = { onNavigate(DrawerDestination.PROGRESS) }
            )
            DrawerShortcutItem(
                label = "Configuración y estilo",
                icon = Icons.Outlined.Settings,
                selected = currentDestination == DrawerDestination.SETTINGS,
                testTag = "drawer_nav_settings",
                onClick = { onNavigate(DrawerDestination.SETTINGS) }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

            Text(
                text = "Historial de chats",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            // Ordered Chat History List
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (sessionsState) {
                    UiState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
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
                        if (sessionsState.data.isEmpty()) {
                            Text(
                                text = "Tus conversaciones recientes aparecerán aquí.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(vertical = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(sessionsState.data, key = { it.id }) { session ->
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
    NavigationDrawerItem(
        label = { Text(label, style = MaterialTheme.typography.labelLarge) },
        icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp)) },
        selected = selected,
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
