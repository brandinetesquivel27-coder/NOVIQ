package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.haptics.LocalNoviqHaptics
import com.example.data.model.StudySession
import com.example.data.model.SubjectArea
import com.example.data.model.UiState
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val MAX_SEARCH_QUERY_LEN = 120

/**
 * Right-side slide-over chat history drawer styled with Noviq's Liquid Glass theme.
 * Dedicated to browsing, accent-insensitive searching by topic or subject, filtering by
 * SubjectArea, creating a new chat, and deleting past conversations.
 */
@Composable
fun ChatHistoryRightDrawer(
    visible: Boolean,
    sessionsState: UiState<List<StudySession>>,
    activeSessionId: String?,
    reduceMotion: Boolean,
    onSelectSession: (StudySession) -> Unit,
    onDeleteSession: (String) -> Unit,
    onNewChat: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalNoviqHaptics.current
    val glass = LocalLiquidGlassConfig.current
    val isDark = LocalIsDarkTheme.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedSubjectFilter by remember { mutableStateOf<SubjectArea?>(null) }

    val allSessions = (sessionsState as? UiState.Success)?.data.orEmpty()
    val filteredSessions = remember(allSessions, searchQuery, selectedSubjectFilter) {
        val normalizedQuery = normalizeForSearch(searchQuery)
        val tokens = normalizedQuery.split(Regex("\\s+")).filter { it.isNotBlank() }
        allSessions.filter { session ->
            val sessionSubject = resolveSessionSubject(session.subject)
            val matchesSubject = selectedSubjectFilter == null || sessionSubject == selectedSubjectFilter
            val matchesQuery = if (tokens.isEmpty()) {
                true
            } else {
                val haystack = normalizeForSearch(
                    "${session.title} ${session.lastPreview} ${sessionSubject.displayName} ${sessionSubject.shortName}"
                )
                tokens.all { token -> haystack.contains(token) }
            }
            matchesSubject && matchesQuery
        }
    }

    if (visible) {
        BackHandler(onBack = onDismiss)
    }

    val drawerShape = RoundedCornerShape(topStart = 30.dp, bottomStart = 30.dp)
    val sheetBaseColor = when {
        glass.enabled && isDark -> Color(0xFF071329).copy(alpha = 0.84f)
        glass.enabled -> Color(0xFFF3F8FF).copy(alpha = 0.86f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val sheetContentColor = when {
        glass.enabled && isDark -> Color.White
        glass.enabled -> Color(0xFF0A162E)
        else -> MaterialTheme.colorScheme.onSurface
    }
    val subtleTextColor = when {
        glass.enabled && isDark -> Color(0xFFCBD5E1)
        glass.enabled -> Color(0xFF334155)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val glassRimBrush = if (glass.enabled) {
        Brush.verticalGradient(
            colors = if (isDark) {
                listOf(
                    Color.White.copy(alpha = 0.28f),
                    Color(0xFF7DD3FC).copy(alpha = 0.34f),
                    Color.White.copy(alpha = 0.14f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.90f),
                    Color(0xFF60A5FA).copy(alpha = 0.42f),
                    Color.White.copy(alpha = 0.72f)
                )
            }
        )
    } else {
        Brush.verticalGradient(
            listOf(
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(if (reduceMotion) 0 else 200)),
            exit = fadeOut(tween(if (reduceMotion) 0 else 180))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(NoviqSheetDefaults.scrimColor())
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = if (reduceMotion) {
                fadeIn(tween(0))
            } else {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(tween(180))
            },
            exit = if (reduceMotion) {
                fadeOut(tween(0))
            } else {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(220)
                ) + fadeOut(tween(160))
            },
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Surface(
                shape = drawerShape,
                color = sheetBaseColor,
                contentColor = sheetContentColor,
                tonalElevation = if (glass.enabled) 0.dp else 6.dp,
                shadowElevation = if (glass.enabled) 18.dp else 12.dp,
                border = BorderStroke(1.dp, glassRimBrush),
                modifier = Modifier
                    .widthIn(min = 300.dp, max = 380.dp)
                    .fillMaxWidth(0.88f)
                    .fillMaxHeight()
                    .clip(drawerShape)
                    .then(
                        if (glass.enabled) {
                            Modifier.background(
                                Brush.verticalGradient(
                                    colors = if (isDark) {
                                        listOf(
                                            Color(0xFF143570).copy(alpha = 0.42f),
                                            Color(0xFF071329).copy(alpha = 0.14f),
                                            Color(0xFF0D2856).copy(alpha = 0.36f)
                                        )
                                    } else {
                                        listOf(
                                            Color(0xFFDBEAFE).copy(alpha = 0.60f),
                                            Color.White.copy(alpha = 0.22f),
                                            Color(0xFFE0F2FE).copy(alpha = 0.50f)
                                        )
                                    }
                                )
                            )
                        } else {
                            Modifier
                        }
                    )
                    .testTag("chat_history_right_drawer")
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Subtle shimmering glass edge highlight along the inner left border
                    if (glass.enabled) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .width(1.6.dp)
                                .fillMaxHeight()
                                .background(
                                    Brush.verticalGradient(
                                        colors = if (isDark) {
                                            listOf(
                                                Color.White.copy(alpha = 0.12f),
                                                Color(0xFF7DD3FC).copy(alpha = 0.52f),
                                                Color.White.copy(alpha = 0.18f)
                                            )
                                        } else {
                                            listOf(
                                                Color.White.copy(alpha = 0.72f),
                                                Color(0xFF60A5FA).copy(alpha = 0.48f),
                                                Color.White.copy(alpha = 0.72f)
                                            )
                                        }
                                    )
                                )
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        // Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (glass.enabled) {
                                        if (isDark) Color(0xFF1D66E8).copy(alpha = 0.38f) else Color(0xFFDBEAFE).copy(alpha = 0.90f)
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    },
                                    border = if (glass.enabled) {
                                        BorderStroke(1.dp, if (isDark) Color(0xFF7DD3FC).copy(alpha = 0.38f) else Color(0xFF93C5FD).copy(alpha = 0.6f))
                                    } else null,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.History,
                                            contentDescription = null,
                                            tint = if (glass.enabled && isDark) Color(0xFF93E5FF) else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "Historial de chats",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = sheetContentColor
                                    )
                                    Text(
                                        text = "${allSessions.size} ${if (allSessions.size == 1) "conversación" else "conversaciones"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = subtleTextColor
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    haptics.tap()
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("close_history_drawer_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Cerrar historial",
                                    tint = subtleTextColor
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // Prominent Liquid Glass New Chat Action
                        Button(
                            onClick = {
                                haptics.confirm()
                                onNewChat()
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = if (glass.enabled) {
                                ButtonDefaults.buttonColors(
                                    containerColor = if (isDark) Color(0xFF1D66E8).copy(alpha = 0.72f) else MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White
                                )
                            } else {
                                ButtonDefaults.buttonColors()
                            },
                            border = if (glass.enabled) {
                                BorderStroke(1.dp, Color.White.copy(alpha = if (isDark) 0.28f else 0.45f))
                            } else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("history_drawer_new_chat_button")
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
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        // Frosted Search Bar ("Buscar por tema o materia")
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (glass.enabled) {
                                if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.72f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (glass.enabled) {
                                    if (isDark) Color.White.copy(alpha = 0.22f) else Color(0xFF93C5FD).copy(alpha = 0.52f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it.take(MAX_SEARCH_QUERY_LEN) },
                                singleLine = true,
                                shape = RoundedCornerShape(50),
                                placeholder = {
                                    Text(
                                        text = "Buscar por tema o materia",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = subtleTextColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = if (glass.enabled && isDark) Color(0xFF93E5FF) else MaterialTheme.colorScheme.primary
                                    )
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { searchQuery = "" },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Limpiar búsqueda",
                                                tint = subtleTextColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = if (glass.enabled && isDark) Color(0xFF7DD3FC).copy(alpha = 0.55f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedTextColor = sheetContentColor,
                                    unfocusedTextColor = sheetContentColor
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("history_search_input")
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        // Subject Filter Chips with smooth edge fade
                        val chipScroll = rememberScrollState()
                        val chipColors = if (glass.enabled) {
                            FilterChipDefaults.filterChipColors(
                                containerColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.66f),
                                selectedContainerColor = if (isDark) Color(0xFF1D66E8).copy(alpha = 0.50f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                                labelColor = sheetContentColor,
                                selectedLabelColor = if (isDark) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        } else {
                            FilterChipDefaults.filterChipColors()
                        }
                        HorizontalScrollFadeRow(
                            scrollState = chipScroll,
                            fadeColor = sheetBaseColor.copy(alpha = 1f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .horizontalScroll(chipScroll)
                                    .padding(horizontal = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = selectedSubjectFilter == null,
                                    onClick = {
                                        haptics.tap()
                                        selectedSubjectFilter = null
                                    },
                                    shape = CircleShape,
                                    colors = chipColors,
                                    label = { Text("Todas", style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                                    modifier = Modifier.testTag("history_filter_all")
                                )
                                SubjectArea.entries.forEach { subject ->
                                    FilterChip(
                                        selected = selectedSubjectFilter == subject,
                                        onClick = {
                                            haptics.tap()
                                            selectedSubjectFilter = if (selectedSubjectFilter == subject) null else subject
                                        },
                                        shape = CircleShape,
                                        colors = chipColors,
                                        label = {
                                            Text(
                                                text = subject.shortName,
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        },
                                        modifier = Modifier.testTag("history_filter_${subject.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(
                            color = if (glass.enabled) {
                                if (isDark) Color.White.copy(alpha = 0.14f) else Color(0xFF93C5FD).copy(alpha = 0.42f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            }
                        )
                        Spacer(Modifier.height(8.dp))

                        // Sessions List
                        when {
                            sessionsState is UiState.Loading -> {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    NoviqFluidLoader(modifier = Modifier.size(30.dp))
                                }
                            }

                            filteredSessions.isEmpty() -> {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (glass.enabled) {
                                                if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFDBEAFE).copy(alpha = 0.72f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant
                                            },
                                            modifier = Modifier.size(56.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Search,
                                                    contentDescription = null,
                                                    tint = if (glass.enabled && isDark) Color(0xFF93E5FF) else MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (allSessions.isEmpty()) {
                                                "Aún no tienes conversaciones guardadas."
                                            } else {
                                                "No hay chats que coincidan con tu búsqueda."
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = subtleTextColor
                                        )
                                    }
                                }
                            }

                            else -> {
                                LazyColumn(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    contentPadding = PaddingValues(vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(filteredSessions, key = { it.id }) { session ->
                                        val isActive = session.id == activeSessionId
                                        val sessionSubject = remember(session.subject) {
                                            resolveSessionSubject(session.subject)
                                        }
                                        val dateLabel = remember(session.updatedAt, session.createdAt) {
                                            val ts = session.updatedAt ?: session.createdAt
                                            formatSessionTimestamp(ts?.toDate()?.time ?: 0L)
                                        }
                                        val cardBg = when {
                                            glass.enabled && isActive && isDark -> Color(0xFF1D66E8).copy(alpha = 0.34f)
                                            glass.enabled && isActive -> Color(0xFFDBEAFE).copy(alpha = 0.88f)
                                            glass.enabled && isDark -> Color.White.copy(alpha = 0.08f)
                                            glass.enabled -> Color.White.copy(alpha = 0.68f)
                                            isActive -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                            else -> MaterialTheme.colorScheme.surface
                                        }
                                        val cardBorderColor = when {
                                            isActive -> if (glass.enabled && isDark) Color(0xFF7DD3FC).copy(alpha = 0.6f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                            glass.enabled && isDark -> Color.White.copy(alpha = 0.16f)
                                            glass.enabled -> Color(0xFF93C5FD).copy(alpha = 0.42f)
                                            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = cardBg,
                                            border = BorderStroke(1.dp, cardBorderColor),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable {
                                                    haptics.tap()
                                                    onSelectSession(session)
                                                }
                                                .testTag("history_session_item_${session.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Surface(
                                                            shape = RoundedCornerShape(8.dp),
                                                            color = if (glass.enabled && isDark) {
                                                                Color(0xFF38BDF8).copy(alpha = 0.20f)
                                                            } else {
                                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                                            }
                                                        ) {
                                                            Text(
                                                                text = sessionSubject.shortName,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (glass.enabled && isDark) Color(0xFF93E5FF) else MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                        Text(
                                                            text = dateLabel,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = subtleTextColor,
                                                            maxLines = 1
                                                        )
                                                    }
                                                    Text(
                                                        text = session.title.ifBlank { "Conversación de ${sessionSubject.shortName}" },
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                                                        color = sheetContentColor,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (session.lastPreview.isNotBlank()) {
                                                        Text(
                                                            text = session.lastPreview,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = subtleTextColor,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = {
                                                        haptics.tap()
                                                        onDeleteSession(session.id)
                                                    },
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("history_delete_${session.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteOutline,
                                                        contentDescription = "Eliminar conversación",
                                                        tint = subtleTextColor,
                                                        modifier = Modifier.size(19.dp)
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
}

private fun normalizeForSearch(raw: String): String {
    val clean = Normalizer.normalize(raw.take(MAX_SEARCH_QUERY_LEN).trim(), Normalizer.Form.NFD)
    return Regex("\\p{InCombiningDiacriticalMarks}+").replace(clean, "").lowercase(Locale.forLanguageTag("es-419"))
}

private fun resolveSessionSubject(raw: String): SubjectArea =
    SubjectArea.entries.firstOrNull {
        it.name.equals(raw, ignoreCase = true) ||
            it.displayName.equals(raw, ignoreCase = true) ||
            it.shortName.equals(raw, ignoreCase = true)
    } ?: SubjectArea.MATEMATICA

private fun formatSessionTimestamp(timestampMillis: Long): String {
    if (timestampMillis <= 0L) return ""
    val now = System.currentTimeMillis()
    val diffMs = (now - timestampMillis).coerceAtLeast(0L)
    val minutes = diffMs / 60_000L
    val hours = minutes / 60L
    val days = hours / 24L
    return when {
        minutes < 2 -> "Ahora"
        minutes < 60 -> "Hace $minutes min"
        hours < 24 -> "Hace $hours h"
        days < 7 -> "Hace $days d"
        else -> SimpleDateFormat("dd MMM", Locale.forLanguageTag("es-419")).format(Date(timestampMillis))
    }
}
