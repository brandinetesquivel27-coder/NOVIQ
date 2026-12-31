package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import kotlinx.coroutines.delay
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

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

private data class DrawerNavEntry(
    val destination: DrawerDestination,
    val label: String,
    val icon: ImageVector,
    val testTag: String,
    val guestLockedTitle: String? = null
)

private val DrawerNavEntries = listOf(
    DrawerNavEntry(DrawerDestination.CHAT, "Chat con Noviq", Icons.Outlined.Forum, "drawer_nav_chat"),
    DrawerNavEntry(DrawerDestination.VOICE, "Voz en vivo", Icons.Outlined.RecordVoiceOver, "drawer_nav_voice", "Voz en vivo"),
    DrawerNavEntry(DrawerDestination.MOTIVATION, "Motivación del día", Icons.Outlined.FavoriteBorder, "drawer_nav_motivation", "Motivación del día"),
    DrawerNavEntry(DrawerDestination.WHITEBOARD, "Pizarra interactiva", Icons.Outlined.Draw, "drawer_nav_whiteboard"),
    DrawerNavEntry(DrawerDestination.REINFORCEMENT, "Refuerzo de materia", Icons.Outlined.TrackChanges, "drawer_nav_reinforcement", "Refuerzo de materia"),
    DrawerNavEntry(DrawerDestination.STUDY_TOOLS, "Herramientas de estudio", Icons.Outlined.Style, "drawer_nav_study_tools", "Herramientas de estudio"),
    DrawerNavEntry(DrawerDestination.LIBRARY, "Biblioteca", Icons.Outlined.AutoStories, "drawer_nav_library", "Biblioteca"),
    DrawerNavEntry(DrawerDestination.IMAGES, "Esquemas e imágenes", Icons.Outlined.Image, "drawer_nav_images", "Esquemas e imágenes"),
    DrawerNavEntry(DrawerDestination.MEMORY, "Memoria de estudio", Icons.Outlined.Psychology, "drawer_nav_memory"),
    DrawerNavEntry(DrawerDestination.PROGRESS, "Logros y progreso", Icons.Outlined.EmojiEvents, "drawer_nav_progress", "Logros y progreso"),
    DrawerNavEntry(DrawerDestination.SETTINGS, "Configuración y estilo", Icons.Outlined.Settings, "drawer_nav_settings")
)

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
    val haptics = LocalNoviqHaptics.current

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

    // Subtle frosted translucency when Liquid Glass is active so the ambient scene breathes through.
    val sheetContainerColor = when {
        glass.enabled && isDark -> Color(0xFF071329).copy(alpha = 0.68f)
        glass.enabled -> Color(0xFFF3F8FF).copy(alpha = 0.74f)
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
                    Modifier
                        .background(
                            Brush.linearGradient(
                                colors = if (isDark) {
                                    listOf(
                                        Color(0xFF143A7A).copy(alpha = 0.36f),
                                        Color(0xFF061024).copy(alpha = 0.14f),
                                        Color(0xFF0F2D63).copy(alpha = 0.30f)
                                    )
                                } else {
                                    listOf(
                                        Color(0xFFDBEAFE).copy(alpha = 0.50f),
                                        Color.White.copy(alpha = 0.18f),
                                        Color(0xFFE0F2FE).copy(alpha = 0.44f)
                                    )
                                }
                            )
                        )
                        .border(
                            width = 0.8.dp,
                            brush = Brush.verticalGradient(
                                if (isDark) {
                                    listOf(
                                        Color.White.copy(alpha = 0.24f),
                                        Color(0xFF7DD3FC).copy(alpha = 0.22f),
                                        Color.White.copy(alpha = 0.10f)
                                    )
                                } else {
                                    listOf(
                                        Color.White.copy(alpha = 0.85f),
                                        Color(0xFF93C5FD).copy(alpha = 0.40f),
                                        Color.White.copy(alpha = 0.65f)
                                    )
                                }
                            ),
                            shape = drawerShape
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
                        haptics.confirm()
                        onNewChat()
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = if (glass.enabled) {
                        ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (isDark) {
                                Color(0xFF1D66E8).copy(alpha = 0.36f)
                            } else {
                                Color(0xFFDBEAFE).copy(alpha = 0.86f)
                            },
                            contentColor = if (isDark) Color.White else Color(0xFF0A162E)
                        )
                    } else {
                        ButtonDefaults.filledTonalButtonColors()
                    },
                    border = if (glass.enabled) {
                        BorderStroke(
                            1.dp,
                            if (isDark) Color(0xFF7DD3FC).copy(alpha = 0.42f) else Color.White.copy(alpha = 0.90f)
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

                // Scrollable navigation list with a fluid sliding pill indicator + haptics
                val navScrollState = rememberScrollState()
                val itemBounds = remember { mutableStateMapOf<DrawerDestination, Pair<Float, Float>>() }
                var indicatorInitialized by remember { mutableStateOf(false) }
                val activeBounds = itemBounds[currentDestination]
                val targetY = activeBounds?.first ?: 0f
                val targetH = activeBounds?.second ?: 0f

                LaunchedEffect(targetH) {
                    if (targetH > 4f) indicatorInitialized = true
                }

                val indicatorY by animateFloatAsState(
                    targetValue = targetY,
                    animationSpec = if (reduceMotion || !indicatorInitialized) {
                        tween(0)
                    } else {
                        spring(dampingRatio = 0.74f, stiffness = 340f)
                    },
                    label = "drawer_nav_indicator_y"
                )
                val indicatorH by animateFloatAsState(
                    targetValue = targetH,
                    animationSpec = if (reduceMotion || !indicatorInitialized) {
                        tween(0)
                    } else {
                        spring(dampingRatio = 0.80f, stiffness = 380f)
                    },
                    label = "drawer_nav_indicator_h"
                )
                val indicatorStretch = if (indicatorInitialized && !reduceMotion) {
                    kotlin.math.abs(targetY - indicatorY).coerceAtMost(26f)
                } else 0f

                val pillFillColor = when {
                    glass.enabled && isDark -> Color(0xFF1D66E8).copy(alpha = 0.36f)
                    glass.enabled -> Color(0xFFDBEAFE).copy(alpha = 0.88f)
                    else -> MaterialTheme.colorScheme.secondaryContainer
                }
                val pillBorderColor = when {
                    glass.enabled && isDark -> Color(0xFF7DD3FC).copy(alpha = 0.45f)
                    glass.enabled -> Color.White.copy(alpha = 0.90f)
                    else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                }
                val accentBarColor = if (glass.enabled && isDark) Color(0xFF7DD3FC) else MaterialTheme.colorScheme.primary

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(navScrollState)
                        .drawBehind {
                            if (indicatorInitialized && indicatorH > 4f) {
                                val top = (indicatorY - indicatorStretch * 0.22f).coerceAtLeast(0f)
                                val height = indicatorH + indicatorStretch * 0.44f
                                val radius = 14.dp.toPx()
                                drawRoundRect(
                                    color = pillFillColor,
                                    topLeft = Offset(0f, top),
                                    size = Size(size.width, height),
                                    cornerRadius = CornerRadius(radius, radius)
                                )
                                drawRoundRect(
                                    color = pillBorderColor,
                                    topLeft = Offset(0f, top),
                                    size = Size(size.width, height),
                                    cornerRadius = CornerRadius(radius, radius),
                                    style = Stroke(width = 1.dp.toPx())
                                )
                                // Crisp liquid left accent indicator pill
                                val barW = 3.2.dp.toPx()
                                val barH = (height * 0.50f).coerceAtLeast(12.dp.toPx())
                                drawRoundRect(
                                    color = accentBarColor,
                                    topLeft = Offset(4.dp.toPx(), top + (height - barH) / 2f),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                                )
                            }
                        },
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    DrawerNavEntries.forEach { entry ->
                        DrawerShortcutItem(
                            label = entry.label,
                            icon = entry.icon,
                            selected = currentDestination == entry.destination,
                            testTag = entry.testTag,
                            modifier = Modifier.onGloballyPositioned { coords ->
                                itemBounds[entry.destination] = coords.positionInParent().y to coords.size.height.toFloat()
                            },
                            onClick = {
                                haptics.pageFlip()
                                if (isGuest && entry.guestLockedTitle != null) {
                                    guestLockedFeatureTitle = entry.guestLockedTitle
                                } else {
                                    onNavigate(entry.destination)
                                }
                            }
                        )
                    }
                }

                HorizontalDivider(
                    color = if (glass.enabled) {
                        if (isDark) Color.White.copy(alpha = 0.14f) else Color(0xFF93C5FD).copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    }
                )

                DrawerLiveDateFooter(
                    isDark = isDark,
                    glassEnabled = glass.enabled,
                    reduceMotion = reduceMotion
                )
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
                                        Color.White.copy(alpha = 0.10f),
                                        Color(0xFF7DD3FC).copy(alpha = 0.50f),
                                        Color.White.copy(alpha = 0.16f)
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
        }
    }
}

/**
 * Device-synchronized date footer with a smooth lyric-style glowing sweep across the line
 * and gentle line transitions as the date changes.
 */
@Composable
private fun DrawerLiveDateFooter(
    isDark: Boolean,
    glassEnabled: Boolean,
    reduceMotion: Boolean
) {
    val locale = remember { Locale.forLanguageTag("es-419") }
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val calendar = remember(nowMillis) {
        Calendar.getInstance().apply { timeInMillis = nowMillis }
    }
    val yearText = calendar.get(Calendar.YEAR).toString()
    val dayMonthText = remember(nowMillis) {
        val raw = SimpleDateFormat("EEEE · d 'de' MMMM", locale).format(Date(nowMillis))
        raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    }

    val baseColor = when {
        glassEnabled && isDark -> Color.White.copy(alpha = 0.56f)
        glassEnabled -> Color(0xFF0A162E).copy(alpha = 0.52f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f)
    }
    val highlightColor = when {
        isDark -> Color(0xFF93E5FF)
        else -> MaterialTheme.colorScheme.primary
    }

    val sweepFraction = if (reduceMotion) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "drawer_date_lyric_sweep")
        val value by transition.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "drawer_date_lyric_progress"
        )
        value
    }

    val lyricBrush = remember(sweepFraction, baseColor, highlightColor, reduceMotion) {
        if (reduceMotion) {
            Brush.horizontalGradient(listOf(highlightColor, highlightColor))
        } else {
            val s0 = (sweepFraction - 0.24f).coerceIn(0f, 1f)
            val s1 = sweepFraction.coerceIn(0f, 1f)
            val s2 = (sweepFraction + 0.24f).coerceIn(0f, 1f)
            if (s0 >= s2) {
                Brush.horizontalGradient(listOf(baseColor, baseColor))
            } else {
                Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0f to baseColor,
                        s0 to baseColor,
                        s1 to highlightColor,
                        s2 to baseColor,
                        1f to baseColor
                    )
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("drawer_footer_year"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        AnimatedContent(
            targetState = dayMonthText,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    (slideInVertically(tween(360, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(320))) togetherWith
                        (slideOutVertically(tween(260, easing = FastOutSlowInEasing)) { -it / 2 } + fadeOut(tween(220)))
                }
            },
            label = "drawer_footer_day_transition"
        ) { formattedDay ->
            Text(
                text = formattedDay,
                style = MaterialTheme.typography.labelMedium.merge(
                    TextStyle(
                        brush = lyricBrush,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.2.sp
                    )
                ),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        AnimatedContent(
            targetState = yearText,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    (slideInVertically(tween(420, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(340))) togetherWith
                        (slideOutVertically(tween(280, easing = FastOutSlowInEasing)) { -it / 2 } + fadeOut(tween(220)))
                }
            },
            label = "drawer_footer_year_transition"
        ) { year ->
            Text(
                text = year,
                style = MaterialTheme.typography.labelLarge.merge(
                    TextStyle(
                        brush = lyricBrush,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.4.sp
                    )
                ),
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DrawerShortcutItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlassConfig.current
    val isDark = LocalIsDarkTheme.current
    val colors = NavigationDrawerItemDefaults.colors(
        selectedContainerColor = Color.Transparent,
        unselectedContainerColor = Color.Transparent,
        selectedIconColor = if (glass.enabled && isDark) Color(0xFF93E5FF) else MaterialTheme.colorScheme.primary,
        selectedTextColor = if (glass.enabled && isDark) Color.White else if (glass.enabled) Color(0xFF0A162E) else MaterialTheme.colorScheme.onSecondaryContainer,
        unselectedIconColor = if (glass.enabled && isDark) Color(0xFFBFDBFE).copy(alpha = 0.90f) else if (glass.enabled) Color(0xFF1E3A8A) else MaterialTheme.colorScheme.onSurfaceVariant,
        unselectedTextColor = if (glass.enabled && isDark) Color.White.copy(alpha = 0.90f) else if (glass.enabled) Color(0xFF0F172A) else MaterialTheme.colorScheme.onSurface
    )
    NavigationDrawerItem(
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp)) },
        selected = selected,
        colors = colors,
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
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
