package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.example.core.haptics.LocalNoviqHaptics
import com.example.data.model.StudySession
import com.example.data.model.SubjectArea
import com.example.data.model.UiState
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val MAX_SEARCH_QUERY_LEN = 120

enum class HistoryGroupMode(
    val label: String,
    val icon: ImageVector
) {
    BY_COURSE("Por curso", Icons.Rounded.MenuBook),
    BY_TIME("Por hora", Icons.Rounded.Schedule),
    BY_FREQUENCY("Por frecuencia", Icons.Rounded.TrendingUp)
}

private data class SessionSection(
    val key: String,
    val title: String,
    val sessions: List<StudySession>
)

/**
 * Full-width, top-to-bottom Liquid Glass chat history panel.
 * Opens smoothly from top to bottom with an animated history icon, expandable search ("lupita"),
 * and a collapsible grouping/sorting menu (Por curso, Por hora, Por frecuencia) replacing static
 * subject filter chips.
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

    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var groupMode by remember { mutableStateOf(HistoryGroupMode.BY_COURSE) }
    var showSortMenu by remember { mutableStateOf(false) }
    val collapsedSections = remember { mutableStateMapOf<String, Boolean>() }
    val searchFocusRequester = remember { FocusRequester() }
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dragOffsetY = remember { Animatable(0f) }
    val dismissThresholdPx = with(density) { 88.dp.toPx() }
    val dragProgress = ((-dragOffsetY.value) / with(density) { 260.dp.toPx() }).coerceIn(0f, 1f)

    LaunchedEffect(visible) {
        if (visible) {
            dragOffsetY.snapTo(0f)
        } else {
            showSortMenu = false
            searchExpanded = false
            searchQuery = ""
        }
    }

    LaunchedEffect(searchExpanded) {
        if (searchExpanded) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    val allSessions = (sessionsState as? UiState.Success)?.data.orEmpty()
    val matchingSessions = remember(allSessions, searchQuery) {
        val normalizedQuery = normalizeForSearch(searchQuery)
        val tokens = normalizedQuery.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) {
            allSessions
        } else {
            allSessions.filter { session ->
                val sessionSubject = resolveSessionSubject(session.subject)
                val haystack = normalizeForSearch(
                    "${session.title} ${session.lastPreview} ${sessionSubject.displayName} ${sessionSubject.shortName}"
                )
                tokens.all { token -> haystack.contains(token) }
            }
        }
    }

    val sections = remember(matchingSessions, groupMode) {
        buildSessionSections(matchingSessions, groupMode)
    }

    if (visible) {
        BackHandler(onBack = {
            if (searchExpanded) {
                searchExpanded = false
                searchQuery = ""
            } else {
                onDismiss()
            }
        })
    }

    val bottomCornerRadius by animateDpAsState(
        targetValue = if (visible && dragProgress < 0.04f) 0.dp else 32.dp,
        animationSpec = if (reduceMotion) tween(0) else spring(
            dampingRatio = 0.85f,
            stiffness = 260f
        ),
        label = "history_panel_corner_radius"
    )
    val panelShape = RoundedCornerShape(
        bottomStart = bottomCornerRadius.coerceAtLeast(0.dp),
        bottomEnd = bottomCornerRadius.coerceAtLeast(0.dp)
    )
    val sheetBaseColor = when {
        glass.enabled && isDark -> Color(0xFF071329).copy(alpha = 0.82f)
        glass.enabled -> Color(0xFFF3F8FF).copy(alpha = 0.88f)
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
        Brush.horizontalGradient(
            colors = if (isDark) {
                listOf(
                    Color.White.copy(alpha = 0.18f),
                    Color(0xFF7DD3FC).copy(alpha = 0.42f),
                    Color.White.copy(alpha = 0.18f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.90f),
                    Color(0xFF60A5FA).copy(alpha = 0.46f),
                    Color.White.copy(alpha = 0.90f)
                )
            }
        )
    } else {
        Brush.horizontalGradient(
            listOf(
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f),
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f)
            )
        )
    }

    // Animated icon rotation when the panel opens
    val historyIconRotation by animateFloatAsState(
        targetValue = if (visible) -360f else 0f,
        animationSpec = if (reduceMotion) tween(0) else spring(
            dampingRatio = 0.68f,
            stiffness = 220f
        ),
        label = "history_panel_icon_spin"
    )
    val historyIconScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.72f,
        animationSpec = if (reduceMotion) tween(0) else spring(
            dampingRatio = 0.62f,
            stiffness = 280f
        ),
        label = "history_panel_icon_scale"
    )

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(if (reduceMotion) 0 else 280, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(if (reduceMotion) 0 else 260, easing = FastOutSlowInEasing))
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
                slideInVertically(
                    initialOffsetY = { -it },
                    animationSpec = spring(
                        dampingRatio = 0.80f,
                        stiffness = 240f
                    )
                ) + scaleIn(
                    initialScale = 0.94f,
                    transformOrigin = TransformOrigin(0.5f, 0f),
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = 260f
                    )
                ) + fadeIn(tween(260, easing = FastOutSlowInEasing))
            },
            exit = if (reduceMotion) {
                fadeOut(tween(0))
            } else {
                slideOutVertically(
                    targetOffsetY = { -it },
                    animationSpec = tween(
                        durationMillis = 360,
                        easing = CubicBezierEasing(0.32f, 0f, 0.2f, 1f)
                    )
                ) + scaleOut(
                    targetScale = 0.92f,
                    transformOrigin = TransformOrigin(0.5f, 0f),
                    animationSpec = tween(300, easing = FastOutSlowInEasing)
                ) + fadeOut(tween(260, easing = FastOutSlowInEasing))
            },
            modifier = Modifier.fillMaxSize()
        ) {
            Surface(
                shape = panelShape,
                color = sheetBaseColor,
                contentColor = sheetContentColor,
                tonalElevation = if (glass.enabled) 0.dp else 6.dp,
                shadowElevation = if (glass.enabled) 24.dp else 14.dp,
                border = if (bottomCornerRadius > 0.dp) BorderStroke(1.dp, glassRimBrush) else null,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = dragOffsetY.value
                        val dragScale = 1f - dragProgress * 0.05f
                        scaleX = dragScale
                        scaleY = dragScale
                        transformOrigin = TransformOrigin(0.5f, 0f)
                        alpha = 1f - dragProgress * 0.22f
                    }
                    .clip(panelShape)
                    .then(
                        if (glass.enabled) {
                            Modifier.background(
                                Brush.verticalGradient(
                                    colors = if (isDark) {
                                        listOf(
                                            Color(0xFF153B80).copy(alpha = 0.42f),
                                            Color(0xFF071329).copy(alpha = 0.20f),
                                            Color(0xFF0D2856).copy(alpha = 0.38f)
                                        )
                                    } else {
                                        listOf(
                                            Color(0xFFDBEAFE).copy(alpha = 0.62f),
                                            Color.White.copy(alpha = 0.26f),
                                            Color(0xFFE0F2FE).copy(alpha = 0.54f)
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
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        // Top Header with animated history icon, expandable search ("lupita"), and close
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
                                        BorderStroke(
                                            1.dp,
                                            if (isDark) Color(0xFF7DD3FC).copy(alpha = 0.42f) else Color(0xFF93C5FD).copy(alpha = 0.6f)
                                        )
                                    } else null,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .graphicsLayer {
                                            scaleX = historyIconScale
                                            scaleY = historyIconScale
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.History,
                                            contentDescription = null,
                                            tint = if (glass.enabled && isDark) Color(0xFF93E5FF) else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .size(21.dp)
                                                .rotate(historyIconRotation)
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

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        haptics.tap()
                                        if (searchExpanded) {
                                            searchExpanded = false
                                            searchQuery = ""
                                        } else {
                                            searchExpanded = true
                                        }
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("history_search_toggle_button")
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = when {
                                            searchExpanded && glass.enabled && isDark -> Color(0xFF1D66E8).copy(alpha = 0.45f)
                                            searchExpanded -> MaterialTheme.colorScheme.primaryContainer
                                            glass.enabled && isDark -> Color.White.copy(alpha = 0.08f)
                                            glass.enabled -> Color.White.copy(alpha = 0.64f)
                                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                        },
                                        border = if (glass.enabled) {
                                            BorderStroke(
                                                1.dp,
                                                if (isDark) Color.White.copy(alpha = if (searchExpanded) 0.36f else 0.18f)
                                                else Color(0xFF93C5FD).copy(alpha = 0.55f)
                                            )
                                        } else null,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            AnimatedContent(
                                                targetState = searchExpanded,
                                                transitionSpec = {
                                                    (fadeIn(tween(150)) + scaleIn(initialScale = 0.7f)) togetherWith
                                                        (fadeOut(tween(120)) + scaleOut(targetScale = 0.7f))
                                                },
                                                label = "history_search_icon_morph"
                                            ) { expanded ->
                                                Icon(
                                                    imageVector = if (expanded) Icons.Rounded.Close else Icons.Rounded.Search,
                                                    contentDescription = if (expanded) "Cerrar búsqueda" else "Buscar en historial",
                                                    tint = if (glass.enabled && isDark) Color(0xFF93E5FF) else MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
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
                        }

                        // Expandable Liquid Glass Search Bar ("lupita")
                        AnimatedVisibility(
                            visible = searchExpanded,
                            enter = if (reduceMotion) {
                                fadeIn(tween(0))
                            } else {
                                expandVertically(
                                    animationSpec = spring(dampingRatio = 0.80f, stiffness = 360f)
                                ) + fadeIn(tween(180))
                            },
                            exit = if (reduceMotion) {
                                fadeOut(tween(0))
                            } else {
                                shrinkVertically(tween(180)) + fadeOut(tween(130))
                            }
                        ) {
                            Column {
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (glass.enabled) {
                                        if (isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.74f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (glass.enabled) {
                                            if (isDark) Color(0xFF7DD3FC).copy(alpha = 0.36f) else Color(0xFF93C5FD).copy(alpha = 0.62f)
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
                                                text = "Buscar por tema o materia...",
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
                                            focusedBorderColor = Color.Transparent,
                                            unfocusedBorderColor = Color.Transparent,
                                            focusedContainerColor = Color.Transparent,
                                            unfocusedContainerColor = Color.Transparent,
                                            focusedTextColor = sheetContentColor,
                                            unfocusedTextColor = sheetContentColor
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(searchFocusRequester)
                                            .testTag("history_search_input")
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // Action row: New Chat + compact dropdown organizer (Por curso / Por hora / Por frecuencia)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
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
                                    BorderStroke(1.dp, Color.White.copy(alpha = if (isDark) 0.30f else 0.45f))
                                } else null,
                                modifier = Modifier
                                    .weight(1f)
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
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Box {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (glass.enabled) {
                                        if (isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.76f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (glass.enabled) {
                                            if (isDark) Color(0xFF7DD3FC).copy(alpha = 0.34f) else Color(0xFF93C5FD).copy(alpha = 0.58f)
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            haptics.tap()
                                            showSortMenu = true
                                        }
                                        .testTag("history_group_dropdown_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = groupMode.icon,
                                            contentDescription = null,
                                            tint = if (glass.enabled && isDark) Color(0xFF93E5FF) else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Text(
                                            text = groupMode.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = sheetContentColor,
                                            maxLines = 1
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = "Elegir orden del historial",
                                            tint = subtleTextColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = showSortMenu,
                                    onDismissRequest = { showSortMenu = false },
                                    containerColor = if (glass.enabled && isDark) {
                                        Color(0xFF0C1E3E).copy(alpha = 0.96f)
                                    } else if (glass.enabled) {
                                        Color(0xFFF5F9FF).copy(alpha = 0.98f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    modifier = Modifier.testTag("history_group_dropdown_menu")
                                ) {
                                    HistoryGroupMode.entries.forEach { mode ->
                                        val isSelected = mode == groupMode
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = mode.label,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected && glass.enabled && isDark) {
                                                        Color(0xFF93E5FF)
                                                    } else if (isSelected) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        sheetContentColor
                                                    }
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = mode.icon,
                                                    contentDescription = null,
                                                    tint = if (isSelected && glass.enabled && isDark) {
                                                        Color(0xFF93E5FF)
                                                    } else if (isSelected) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        subtleTextColor
                                                    },
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            trailingIcon = if (isSelected) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = if (glass.enabled && isDark) Color(0xFF93E5FF) else MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                }
                                            } else null,
                                            onClick = {
                                                haptics.pageFlip()
                                                groupMode = mode
                                                collapsedSections.clear()
                                                showSortMenu = false
                                            },
                                            modifier = Modifier.testTag("history_group_option_${mode.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(
                            color = if (glass.enabled) {
                                if (isDark) Color.White.copy(alpha = 0.14f) else Color(0xFF93C5FD).copy(alpha = 0.42f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            }
                        )
                        Spacer(Modifier.height(8.dp))

                        // Segmented / grouped sessions list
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

                            sections.isEmpty() -> {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (glass.enabled) {
                                                if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFDBEAFE).copy(alpha = 0.72f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant
                                            },
                                            border = if (glass.enabled) {
                                                BorderStroke(
                                                    1.dp,
                                                    if (isDark) Color(0xFF7DD3FC).copy(alpha = 0.28f) else Color(0xFF93C5FD).copy(alpha = 0.50f)
                                                )
                                            } else null,
                                            modifier = Modifier.size(62.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (allSessions.isEmpty()) Icons.Rounded.AutoAwesome else Icons.Rounded.Search,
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
                                            fontWeight = FontWeight.Medium,
                                            color = subtleTextColor,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }

                            else -> {
                                LazyColumn(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    contentPadding = PaddingValues(vertical = 4.dp, horizontal = 2.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    sections.forEach { section ->
                                        val isCollapsed = collapsedSections[section.key] == true
                                        item(key = "header_${section.key}") {
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (glass.enabled) {
                                                    if (isDark) Color(0xFF1D66E8).copy(alpha = 0.16f) else Color(0xFFDBEAFE).copy(alpha = 0.58f)
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        haptics.tap()
                                                        collapsedSections[section.key] = !isCollapsed
                                                    }
                                                    .testTag("history_section_${section.key}")
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Text(
                                                            text = section.title,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (glass.enabled && isDark) Color(0xFF93E5FF) else MaterialTheme.colorScheme.primary
                                                        )
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = if (glass.enabled && isDark) {
                                                                Color.White.copy(alpha = 0.10f)
                                                            } else {
                                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                                            }
                                                        ) {
                                                            Text(
                                                                text = section.sessions.size.toString(),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = sheetContentColor,
                                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                    Icon(
                                                        imageVector = if (isCollapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                                                        contentDescription = if (isCollapsed) "Expandir grupo" else "Contraer grupo",
                                                        tint = subtleTextColor,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }

                                        if (!isCollapsed) {
                                            items(section.sessions, key = { it.id }) { session ->
                                                HistorySessionCard(
                                                    session = session,
                                                    isActive = session.id == activeSessionId,
                                                    glassEnabled = glass.enabled,
                                                    isDark = isDark,
                                                    sheetContentColor = sheetContentColor,
                                                    subtleTextColor = subtleTextColor,
                                                    onSelect = {
                                                        haptics.tap()
                                                        onSelectSession(session)
                                                    },
                                                    onDelete = {
                                                        haptics.tap()
                                                        onDeleteSession(session.id)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Subtle bottom pull-up pill to glide back up naturally
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .pointerInput(visible) {
                                    detectVerticalDragGestures(
                                        onDragCancel = {
                                            coroutineScope.launch {
                                                dragOffsetY.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = spring(
                                                        dampingRatio = 0.72f,
                                                        stiffness = 320f
                                                    )
                                                )
                                            }
                                        },
                                        onDragEnd = {
                                            coroutineScope.launch {
                                                if (dragOffsetY.value <= -dismissThresholdPx) {
                                                    haptics.tap()
                                                    onDismiss()
                                                } else {
                                                    dragOffsetY.animateTo(
                                                        targetValue = 0f,
                                                        animationSpec = spring(
                                                            dampingRatio = 0.72f,
                                                            stiffness = 320f
                                                        )
                                                    )
                                                }
                                            }
                                        },
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            coroutineScope.launch {
                                                val next = (dragOffsetY.value + dragAmount).coerceAtMost(24f)
                                                dragOffsetY.snapTo(next)
                                            }
                                        }
                                    )
                                }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        haptics.tap()
                                        onDismiss()
                                    }
                                )
                                .padding(vertical = 12.dp)
                                .testTag("history_drawer_drag_handle"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(48.dp)
                                    .height(4.5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (glass.enabled && isDark) Color.White.copy(alpha = 0.34f)
                                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.34f)
                                    )
                            )
                        }
                    }

                    // Shimmering bottom glass lip highlight
                    if (glass.enabled) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(1.4.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = if (isDark) {
                                            listOf(
                                                Color.Transparent,
                                                Color(0xFF7DD3FC).copy(alpha = 0.56f),
                                                Color.Transparent
                                            )
                                        } else {
                                            listOf(
                                                Color.Transparent,
                                                Color(0xFF60A5FA).copy(alpha = 0.45f),
                                                Color.Transparent
                                            )
                                        }
                                    )
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistorySessionCard(
    session: StudySession,
    isActive: Boolean,
    glassEnabled: Boolean,
    isDark: Boolean,
    sheetContentColor: Color,
    subtleTextColor: Color,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    val sessionSubject = remember(session.subject) {
        resolveSessionSubject(session.subject)
    }
    val dateLabel = remember(session.updatedAt, session.createdAt) {
        val ts = session.updatedAt ?: session.createdAt
        formatSessionTimestamp(ts?.toDate()?.time ?: 0L)
    }
    val cardBg = when {
        glassEnabled && isActive && isDark -> Color(0xFF1D66E8).copy(alpha = 0.36f)
        glassEnabled && isActive -> Color(0xFFDBEAFE).copy(alpha = 0.88f)
        glassEnabled && isDark -> Color.White.copy(alpha = 0.08f)
        glassEnabled -> Color.White.copy(alpha = 0.68f)
        isActive -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        else -> MaterialTheme.colorScheme.surface
    }
    val cardBorderColor = when {
        isActive -> if (glassEnabled && isDark) Color(0xFF7DD3FC).copy(alpha = 0.62f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        glassEnabled && isDark -> Color.White.copy(alpha = 0.16f)
        glassEnabled -> Color(0xFF93C5FD).copy(alpha = 0.42f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onSelect)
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
                        color = if (glassEnabled && isDark) {
                            Color(0xFF38BDF8).copy(alpha = 0.20f)
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        }
                    ) {
                        Text(
                            text = sessionSubject.shortName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (glassEnabled && isDark) Color(0xFF93E5FF) else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (dateLabel.isNotBlank()) {
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = subtleTextColor,
                            maxLines = 1
                        )
                    }
                    if (session.messageCount > 0L) {
                        Text(
                            text = "· ${session.messageCount} msj",
                            style = MaterialTheme.typography.labelSmall,
                            color = subtleTextColor,
                            maxLines = 1
                        )
                    }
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
                onClick = onDelete,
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

private fun buildSessionSections(
    sessions: List<StudySession>,
    mode: HistoryGroupMode
): List<SessionSection> {
    if (sessions.isEmpty()) return emptyList()
    return when (mode) {
        HistoryGroupMode.BY_COURSE -> {
            sessions
                .groupBy { resolveSessionSubject(it.subject) }
                .entries
                .sortedByDescending { entry ->
                    entry.value.maxOfOrNull { (it.updatedAt ?: it.createdAt)?.toDate()?.time ?: 0L } ?: 0L
                }
                .map { (subject, items) ->
                    SessionSection(
                        key = "course_${subject.name.lowercase()}",
                        title = subject.displayName,
                        sessions = items.sortedByDescending { (it.updatedAt ?: it.createdAt)?.toDate()?.time ?: 0L }
                    )
                }
        }

        HistoryGroupMode.BY_TIME -> {
            val todayStart = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val yesterdayStart = todayStart - 86_400_000L
            val weekStart = todayStart - 6 * 86_400_000L

            val orderedBuckets = listOf(
                "time_today" to "Hoy",
                "time_yesterday" to "Ayer",
                "time_week" to "Esta semana",
                "time_older" to "Anteriores"
            )
            val grouped = sessions.groupBy { session ->
                val ts = (session.updatedAt ?: session.createdAt)?.toDate()?.time ?: 0L
                when {
                    ts >= todayStart -> "time_today"
                    ts >= yesterdayStart -> "time_yesterday"
                    ts >= weekStart -> "time_week"
                    else -> "time_older"
                }
            }
            orderedBuckets.mapNotNull { (key, title) ->
                val list = grouped[key]
                if (list.isNullOrEmpty()) null else SessionSection(
                    key = key,
                    title = title,
                    sessions = list.sortedByDescending { (it.updatedAt ?: it.createdAt)?.toDate()?.time ?: 0L }
                )
            }
        }

        HistoryGroupMode.BY_FREQUENCY -> {
            val orderedBuckets = listOf(
                "freq_high" to "Más frecuentes",
                "freq_mid" to "Uso habitual",
                "freq_low" to "Conversaciones breves"
            )
            val grouped = sessions.groupBy { session ->
                when {
                    session.messageCount >= 8L -> "freq_high"
                    session.messageCount >= 3L -> "freq_mid"
                    else -> "freq_low"
                }
            }
            orderedBuckets.mapNotNull { (key, title) ->
                val list = grouped[key]
                if (list.isNullOrEmpty()) null else SessionSection(
                    key = key,
                    title = title,
                    sessions = list.sortedWith(
                        compareByDescending<StudySession> { it.messageCount }
                            .thenByDescending { (it.updatedAt ?: it.createdAt)?.toDate()?.time ?: 0L }
                    )
                )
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
