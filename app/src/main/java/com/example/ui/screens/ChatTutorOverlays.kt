package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.automirrored.rounded.ScreenShare
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.haptics.LocalNoviqHaptics
import com.example.data.model.DailyUsage
import com.example.data.model.PedagogicalMode
import com.example.data.model.SubjectArea
import com.example.data.repository.AssistantEngineMode
import com.example.data.repository.IconMonochromeStyle
import com.example.data.repository.VisualVariant
import com.example.ui.components.ExpressiveFloatingPillBar
import com.example.ui.components.HorizontalScrollFadeRow
import com.example.ui.components.NoviqFluidLoader
import com.example.ui.components.NoviqLogoBadge
import com.example.ui.components.NoviqSheetDefaults
import com.example.ui.components.QuotaStatusPill
import com.example.ui.components.SoftReliefSurface
import com.example.ui.components.noviqTactileClickable
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import java.util.Locale

private enum class ComposerSendVisualState {
    IDLE,
    READY,
    SENDING
}

@Composable
internal fun ChatTutorHeaderBar(
    visualVariant: VisualVariant,
    iconStyle: IconMonochromeStyle,
    selectedSubject: SubjectArea,
    assistantEngineMode: AssistantEngineMode,
    deepReasoningEnabled: Boolean,
    isGuestMode: Boolean,
    isSending: Boolean,
    todayUsage: DailyUsage,
    reduceMotion: Boolean,
    onOpenDrawer: () -> Unit,
    onOpenUsageSheet: () -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalNoviqHaptics.current
    ExpressiveFloatingPillBar(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, start = 2.dp, end = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = {
                        haptics.tap()
                        onOpenDrawer()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("open_drawer_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "Abrir menú lateral e historial",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                NoviqLogoBadge(
                    variant = visualVariant,
                    iconStyle = iconStyle,
                    isSelected = isSending,
                    reduceMotion = reduceMotion,
                    size = 34.dp,
                    cornerRadius = 10.dp
                )
                Column(modifier = Modifier.padding(start = 6.dp)) {
                    Text(
                        text = "Noviq",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val engineBadge = when {
                        !isGuestMode && (deepReasoningEnabled || assistantEngineMode == AssistantEngineMode.DEEP_ARGON) ->
                            "Profundo"
                        assistantEngineMode == AssistantEngineMode.AUTO_REASONING ->
                            "Automático"
                        else -> "Rápido"
                    }
                    Text(
                        text = "${selectedSubject.shortName} · $engineBadge",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            val activeQuotaMode = DailyUsage.modeFromEngine(assistantEngineMode.name, deepReasoningEnabled)
            val usedPct = todayUsage.displayedUsedPercent()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                QuotaStatusPill(
                    label = "Uso",
                    usedPercent = usedPct,
                    isWarning = usedPct >= 85 || !todayUsage.isModeAvailable(activeQuotaMode),
                    onClick = onOpenUsageSheet
                )
                var historySpinCount by remember { mutableIntStateOf(0) }
                val historyIconRotation by animateFloatAsState(
                    targetValue = historySpinCount * -360f,
                    animationSpec = if (reduceMotion) tween(0) else spring(
                        dampingRatio = 0.66f,
                        stiffness = 260f
                    ),
                    label = "header_history_icon_spin"
                )
                IconButton(
                    onClick = {
                        haptics.tap()
                        historySpinCount++
                        onOpenHistory()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("open_history_drawer_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = "Abrir historial de chats",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.graphicsLayer { rotationZ = historyIconRotation }
                    )
                }
            }
        }
    }
}

@Composable
internal fun ChatTutorStarterPreview(
    visible: Boolean,
    selectedSubject: SubjectArea,
    reduceMotion: Boolean,
    onDismiss: () -> Unit,
    onPickPrompt: (String) -> Unit
) {
    val haptics = LocalNoviqHaptics.current
    val starterSuggestions = remember(selectedSubject) {
        when (selectedSubject) {
            SubjectArea.MATEMATICA -> listOf(
                "Resuelve 2x² - 5x + 2 = 0 paso a paso",
                "Explica el teorema de Pitágoras con ejemplo",
                "Halla la derivada y tangente de f(x) = x³ - 3x"
            )
            SubjectArea.BIOLOGIA -> listOf(
                "Diferencia célula procariota y eucariota",
                "Explica la mitosis y la meiosis paso a paso",
                "Resuelve un cruce monohíbrido de Mendel"
            )
            SubjectArea.QUIMICA -> listOf(
                "Balancea la ecuación CH₄ + O₂ → CO₂ + H₂O",
                "Explica enlace iónico y covalente con ejemplos",
                "Calcula la molaridad y el pH de una disolución"
            )
            SubjectArea.FISICA -> listOf(
                "Calcula velocidad y distancia en MRUV paso a paso",
                "Diagrama de fuerzas en un plano inclinado",
                "Resuelve un circuito en paralelo con Ley de Ohm"
            )
            SubjectArea.COMUNICACION -> listOf(
                "Analiza tesis y argumentos de un texto corto",
                "Diferencia metáfora, símil e hipérbole",
                "Mejora la cohesión de mi párrafo académico"
            )
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = if (reduceMotion) fadeIn(tween(0)) else (
            fadeIn(tween(220)) +
                expandVertically(animationSpec = spring(dampingRatio = 0.80f, stiffness = 340f)) +
                scaleIn(initialScale = 0.94f, animationSpec = tween(220))
            ),
        exit = if (reduceMotion) fadeOut(tween(0)) else (
            fadeOut(tween(150)) + shrinkVertically()
            )
    ) {
        SoftReliefSurface(
            shape = RoundedCornerShape(22.dp),
            elevation = 3.dp,
            showTexture = false,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
                .testTag("sparkles_starter_preview_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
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
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Vistazo previo · ${selectedSubject.shortName}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_starter_preview_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cerrar sugerencias rápidas",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                starterSuggestions.forEachIndexed { idx, prompt ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .noviqTactileClickable(
                                reduceMotion = reduceMotion,
                                onClick = {
                                    haptics.confirm()
                                    onPickPrompt(prompt)
                                }
                            )
                            .testTag("starter_suggestion_$idx")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ChatTutorQuickAccessBar(
    selectedMode: PedagogicalMode,
    deepReasoningEnabled: Boolean,
    isGuestMode: Boolean,
    showSubjectBoardSheet: Boolean,
    showStudyToolsSheet: Boolean,
    pomodoroRunning: Boolean,
    pomodoroRemainingSeconds: Int,
    pomodoroTotalSeconds: Int,
    reduceMotion: Boolean,
    onOpenSubjectBoard: () -> Unit,
    onOpenReinforcement: () -> Unit,
    onOpenStudyTools: () -> Unit,
    onOpenStudentTools: () -> Unit,
    onSelectMode: (PedagogicalMode) -> Unit,
    onToggleDeepReasoning: () -> Unit
) {
    val haptics = LocalNoviqHaptics.current
    val modeChipsScroll = rememberScrollState()
    val quickChipBounds = remember { mutableStateMapOf<String, Pair<Float, Float>>() }
    var quickBarViewportWidthPx by remember { mutableFloatStateOf(0f) }
    val activeQuickKey = when {
        showSubjectBoardSheet -> "pizarra"
        showStudyToolsSheet -> "enfoque"
        !isGuestMode && deepReasoningEnabled -> "deep"
        else -> "mode_${selectedMode.name.lowercase()}"
    }
    val density = LocalDensity.current
    val quickContentPadDp = 14.dp
    val quickContentPadPx = with(density) { quickContentPadDp.toPx() }
    var quickCenterInitialized by remember { mutableStateOf(false) }
    val activeQuickBounds = quickChipBounds[activeQuickKey]
    LaunchedEffect(activeQuickKey, activeQuickBounds, quickBarViewportWidthPx, modeChipsScroll.maxValue) {
        val b = quickChipBounds[activeQuickKey]
        if (b != null && quickBarViewportWidthPx > 0f && modeChipsScroll.maxValue > 0) {
            // b.first is measured relative to the unpadded inner Row, so add the leading padding
            // once to get the true scroll-space coordinate.
            val chipCenterInScroll = quickContentPadPx + b.first + b.second / 2f
            val targetScroll = (chipCenterInScroll - quickBarViewportWidthPx / 2f)
                .toInt()
                .coerceIn(0, modeChipsScroll.maxValue)
            if (!quickCenterInitialized || reduceMotion) {
                modeChipsScroll.scrollTo(targetScroll)
                quickCenterInitialized = true
            } else {
                modeChipsScroll.animateScrollTo(
                    value = targetScroll,
                    animationSpec = spring(
                        dampingRatio = 0.80f,
                        stiffness = 340f
                    )
                )
            }
        }
    }
    var quickDropInitialized by remember { mutableStateOf(false) }
    val quickTargetX = activeQuickBounds?.first ?: 0f
    val quickTargetW = activeQuickBounds?.second ?: 0f
    LaunchedEffect(quickTargetW) {
        if (quickTargetW > 4f) quickDropInitialized = true
    }
    val quickDropX by animateFloatAsState(
        targetValue = quickTargetX,
        animationSpec = if (reduceMotion || !quickDropInitialized) tween(0) else spring(dampingRatio = 0.76f, stiffness = 360f),
        label = "quick_drop_x"
    )
    val quickDropW by animateFloatAsState(
        targetValue = quickTargetW,
        animationSpec = if (reduceMotion || !quickDropInitialized) tween(0) else spring(dampingRatio = 0.78f, stiffness = 380f),
        label = "quick_drop_w"
    )
    val quickDropStretch = if (quickDropInitialized) kotlin.math.abs(quickTargetX - quickDropX) else 0f
    val quickDropAccent = MaterialTheme.colorScheme.primary

    val isDarkSurface = LocalIsDarkTheme.current
    val glassEnabled = LocalLiquidGlassConfig.current.enabled
    val quickBarBg = when {
        glassEnabled && isDarkSurface -> Color(0xFF0B1C3D).copy(alpha = 0.44f)
        glassEnabled -> Color.White.copy(alpha = 0.64f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f)
    }
    val quickBarRim = if (glassEnabled) {
        Brush.linearGradient(
            colors = if (isDarkSurface) {
                listOf(
                    Color.White.copy(alpha = 0.28f),
                    Color(0xFF7DD3FC).copy(alpha = 0.16f),
                    Color.White.copy(alpha = 0.08f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.90f),
                    Color(0xFF93C5FD).copy(alpha = 0.36f),
                    Color.White.copy(alpha = 0.62f)
                )
            }
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )
        )
    }
    val chipColors = if (glassEnabled) {
        FilterChipDefaults.filterChipColors(
            containerColor = if (isDarkSurface) {
                Color.White.copy(alpha = 0.10f)
            } else {
                Color.White.copy(alpha = 0.72f)
            },
            selectedContainerColor = if (isDarkSurface) {
                Color(0xFF1D66E8).copy(alpha = 0.48f)
            } else {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
            },
            labelColor = if (isDarkSurface) Color.White else Color(0xFF0A162E),
            iconColor = if (isDarkSurface) Color(0xFF93E5FF) else MaterialTheme.colorScheme.primary,
            selectedLabelColor = if (isDarkSurface) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = if (isDarkSurface) Color(0xFF93E5FF) else MaterialTheme.colorScheme.primary
        )
    } else {
        FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surface,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            labelColor = MaterialTheme.colorScheme.onSurface,
            iconColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.primary
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .clip(CircleShape)
            .background(quickBarBg, CircleShape)
            .border(1.dp, quickBarRim, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        HorizontalScrollFadeRow(
            scrollState = modeChipsScroll,
            fadeColor = when {
                glassEnabled && isDarkSurface -> Color(0xFF081633)
                glassEnabled -> Color.White
                else -> MaterialTheme.colorScheme.surfaceContainerLow
            },
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .padding(horizontal = 8.dp, vertical = 2.dp)
                .onGloballyPositioned { coords ->
                    quickBarViewportWidthPx = coords.size.width.toFloat()
                }
        ) {
            // Separate scrollable padded Box from the inner Row so FilterChip.positionInParent().x
            // shares the EXACT same origin as Row's drawBehind (no double-counted padding or scroll offset).
            Box(
                modifier = Modifier
                    .horizontalScroll(modeChipsScroll)
                    .padding(horizontal = quickContentPadDp)
            ) {
                Row(
                    modifier = Modifier.drawBehind {
                        if (quickDropW > 4f && quickDropInitialized) {
                            val stretch = (quickDropStretch * 0.22f).coerceAtMost(20.dp.toPx())
                            val w = quickDropW + stretch
                            val x = quickDropX - stretch / 2f
                            val h = 34.dp.toPx().coerceAtMost(size.height)
                            val topY = (size.height - h) / 2f
                            drawRoundRect(
                                color = quickDropAccent.copy(alpha = if (isDarkSurface) 0.30f else 0.16f),
                                topLeft = Offset(x, topY),
                                size = Size(w, h),
                                cornerRadius = CornerRadius(h / 2f, h / 2f)
                            )
                        }
                    },
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                FilterChip(
                    selected = showSubjectBoardSheet,
                    onClick = {
                        haptics.tap()
                        onOpenSubjectBoard()
                    },
                    shape = CircleShape,
                    colors = chipColors,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Draw,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text("Pizarra", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                    },
                    modifier = Modifier
                        .onGloballyPositioned { c ->
                            quickChipBounds["pizarra"] = c.positionInParent().x to c.size.width.toFloat()
                        }
                        .testTag("open_subject_board_chip")
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        haptics.tap()
                        onOpenReinforcement()
                    },
                    shape = CircleShape,
                    colors = chipColors,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.TrackChanges,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text("Refuerzo", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                    },
                    modifier = Modifier
                        .onGloballyPositioned { c ->
                            quickChipBounds["refuerzo"] = c.positionInParent().x to c.size.width.toFloat()
                        }
                        .testTag("open_reinforcement_chip")
                )
                val pomodoroLabel = if (pomodoroRunning || pomodoroRemainingSeconds < pomodoroTotalSeconds) {
                    val mins = pomodoroRemainingSeconds / 60
                    val secs = pomodoroRemainingSeconds % 60
                    String.format(Locale.forLanguageTag("es-419"), "%02d:%02d", mins, secs)
                } else {
                    "Enfoque"
                }
                FilterChip(
                    selected = showStudyToolsSheet || pomodoroRunning,
                    onClick = {
                        haptics.tap()
                        onOpenStudyTools()
                    },
                    shape = CircleShape,
                    colors = chipColors,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(pomodoroLabel, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                    },
                    modifier = Modifier
                        .onGloballyPositioned { c ->
                            quickChipBounds["enfoque"] = c.positionInParent().x to c.size.width.toFloat()
                        }
                        .testTag("open_study_tools_chip")
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        haptics.tap()
                        onOpenStudentTools()
                    },
                    shape = CircleShape,
                    colors = chipColors,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Style,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text("Resúmenes", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                    },
                    modifier = Modifier
                        .onGloballyPositioned { c ->
                            quickChipBounds["resumenes"] = c.positionInParent().x to c.size.width.toFloat()
                        }
                        .testTag("open_student_tools_page_chip")
                )
                listOf(
                    PedagogicalMode.ADAPTIVE_LEARNING,
                    PedagogicalMode.STEP_BY_STEP,
                    PedagogicalMode.GUIDED_LEARNING,
                    PedagogicalMode.HINT,
                    PedagogicalMode.REASONING_CHECK
                ).forEach { mode ->
                    val icon = when (mode) {
                        PedagogicalMode.ADAPTIVE_LEARNING -> Icons.Rounded.AutoAwesome
                        PedagogicalMode.STEP_BY_STEP -> Icons.Rounded.School
                        PedagogicalMode.GUIDED_LEARNING -> Icons.AutoMirrored.Rounded.MenuBook
                        PedagogicalMode.HINT -> Icons.Rounded.Lightbulb
                        else -> Icons.Rounded.Psychology
                    }
                    val isSelected = selectedMode == mode
                    val chipScale by animateFloatAsState(
                        targetValue = if (isSelected && !reduceMotion) 1.05f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "mode_chip_scale"
                    )
                    val modeKey = "mode_${mode.name.lowercase()}"
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            haptics.tap()
                            onSelectMode(mode)
                        },
                        shape = CircleShape,
                        colors = chipColors,
                        leadingIcon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(mode.label, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                        },
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = chipScale
                                scaleY = chipScale
                            }
                            .onGloballyPositioned { c ->
                                quickChipBounds[modeKey] = c.positionInParent().x to c.size.width.toFloat()
                            }
                            .testTag("mode_chip_${mode.name.lowercase()}")
                    )
                }
                FilterChip(
                    selected = !isGuestMode && deepReasoningEnabled,
                    onClick = {
                        haptics.tap()
                        onToggleDeepReasoning()
                    },
                    shape = CircleShape,
                    colors = chipColors,
                    leadingIcon = {
                        Icon(
                            imageVector = if (isGuestMode) Icons.Rounded.Lock else Icons.Rounded.TravelExplore,
                            contentDescription = if (isGuestMode) "Bloqueado en modo invitado" else null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = if (isGuestMode) "Profundo · Cuenta" else "Deep Research",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    modifier = Modifier
                        .onGloballyPositioned { c ->
                            quickChipBounds["deep"] = c.positionInParent().x to c.size.width.toFloat()
                        }
                        .testTag("deep_reasoning_chip")
                )
            }
            }
        }
    }
}

@Composable
internal fun ChatTutorComposerSection(
    inputText: String,
    attachedImage: Bitmap?,
    attachedContextLabel: String?,
    isSending: Boolean,
    isTextLimitReached: Boolean,
    isDictating: Boolean,
    micAmplitude: Float,
    showStarterPreview: Boolean,
    reduceMotion: Boolean,
    onClearAttachment: () -> Unit,
    onInputChange: (String) -> Unit,
    onOpenMediaSheet: () -> Unit,
    onMicClick: () -> Unit,
    onTriggerSend: () -> Unit,
    onToggleStarterPreview: () -> Unit
) {
    val haptics = LocalNoviqHaptics.current

    AnimatedVisibility(
        visible = attachedImage != null || !attachedContextLabel.isNullOrBlank(),
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        SoftReliefSurface(
            shape = RoundedCornerShape(16.dp),
            elevation = 2.dp,
            showTexture = false,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (attachedImage != null) {
                    Image(
                        bitmap = attachedImage.asImageBitmap(),
                        contentDescription = "Imagen o pantalla adjunta",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = attachedContextLabel ?: "Ejercicio adjunto listo",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (attachedImage != null) {
                            "Noviq analizará tu imagen paso a paso"
                        } else {
                            "Archivo compartido listo para analizar"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onClearAttachment) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Quitar material adjunto"
                    )
                }
            }
        }
    }

    val canSend = !isSending && !isTextLimitReached && (inputText.isNotBlank() || attachedImage != null || !attachedContextLabel.isNullOrBlank())
    val canClickComposerAction = !isSending && !isTextLimitReached
    val sendButtonState = when {
        isSending -> ComposerSendVisualState.SENDING
        canSend -> ComposerSendVisualState.READY
        else -> ComposerSendVisualState.IDLE
    }
    val isDarkComposer = LocalIsDarkTheme.current
    val sparklesGlassActive = sendButtonState == ComposerSendVisualState.IDLE && showStarterPreview
    val sendContainerColor by animateColorAsState(
        targetValue = when (sendButtonState) {
            ComposerSendVisualState.READY -> MaterialTheme.colorScheme.primary
            ComposerSendVisualState.SENDING -> MaterialTheme.colorScheme.primaryContainer
            ComposerSendVisualState.IDLE -> if (showStarterPreview) {
                // Active state: transparent frosted glassmorphism (Liquid Glass)
                if (isDarkComposer) Color(0xFFBAE6FD).copy(alpha = 0.14f) else Color.White.copy(alpha = 0.42f)
            } else {
                // Inactive state: medium-blue pill tone
                if (isDarkComposer) Color(0xFF1F5499).copy(alpha = 0.90f) else Color(0xFF3B82F6).copy(alpha = 0.88f)
            }
        },
        animationSpec = if (reduceMotion) tween(0) else tween(240, easing = FastOutSlowInEasing),
        label = "send_container_color"
    )
    val sparklesIconTint by animateColorAsState(
        targetValue = when {
            showStarterPreview && isDarkComposer -> Color(0xFFE0F7FF)
            showStarterPreview -> Color(0xFF0284C7)
            isDarkComposer -> Color(0xFFE0F2FE)
            else -> Color.White
        },
        animationSpec = if (reduceMotion) tween(0) else tween(220),
        label = "sparkles_icon_tint"
    )
    val sendScale by animateFloatAsState(
        targetValue = if ((sendButtonState == ComposerSendVisualState.READY || showStarterPreview) && !reduceMotion) 1.07f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 360f),
        label = "send_scale"
    )
    val sparklesHaloAlpha by animateFloatAsState(
        targetValue = if (sparklesGlassActive) 1f else 0f,
        animationSpec = if (reduceMotion) tween(0) else tween(280, easing = FastOutSlowInEasing),
        label = "sparkles_glass_halo"
    )
    val glowPhase = if (reduceMotion) {
        0.35f
    } else {
        val glowTransition = rememberInfiniteTransition(label = "composer_glow")
        val anim by glowTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(3200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "composer_glow_sweep"
        )
        anim
    }
    val glowColors = listOf(
        MaterialTheme.colorScheme.primary,
        Color(0xFF38BDF8),
        MaterialTheme.colorScheme.tertiary,
        Color(0xFFA855F7),
        MaterialTheme.colorScheme.primary
    )
    val isComposerActive = inputText.isNotBlank() || isDictating || attachedImage != null || !attachedContextLabel.isNullOrBlank()
    val composerCorner = 38.dp
    val isMultiLineComposer = inputText.contains('\n') || inputText.length > 44
    val composerShape = RoundedCornerShape(composerCorner)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .drawBehind {
                val shift = glowPhase * size.width
                val haloBrush = Brush.linearGradient(
                    colors = glowColors,
                    start = Offset(-size.width * 0.5f + shift, 0f),
                    end = Offset(size.width * 1.2f + shift, size.height)
                )
                val r = minOf(size.height / 2f, composerCorner.toPx())
                drawRoundRect(
                    brush = haloBrush,
                    cornerRadius = CornerRadius(r, r),
                    alpha = if (isComposerActive) 0.28f else 0.14f,
                    style = Stroke(width = if (isComposerActive) 8.5.dp.toPx() else 5.dp.toPx())
                )
            }
            .border(
                width = if (isComposerActive) 1.8.dp else 1.2.dp,
                brush = Brush.linearGradient(
                    colors = glowColors.map { it.copy(alpha = if (isComposerActive) 0.92f else 0.56f) },
                    start = Offset(-200f + glowPhase * 600f, 0f),
                    end = Offset(500f + glowPhase * 600f, 180f)
                ),
                shape = composerShape
            )
    ) {
        SoftReliefSurface(
            shape = composerShape,
            elevation = 0.dp,
            showTexture = false,
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = 0.86f,
                        stiffness = 280f
                    )
                )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = if (isMultiLineComposer) Alignment.Bottom else Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = {
                        haptics.tap()
                        onOpenMediaSheet()
                    },
                    enabled = !isSending && !isTextLimitReached,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("attach_image_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Herramientas, cámara o adjuntar ejercicio",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                ChatDictateMicButton(
                    isDictating = isDictating,
                    amplitude = micAmplitude,
                    reduceMotion = reduceMotion,
                    enabled = !isSending && !isTextLimitReached,
                    onClick = {
                        haptics.tap()
                        onMicClick()
                    }
                )

                OutlinedTextField(
                    value = inputText,
                    onValueChange = onInputChange,
                    placeholder = {
                        if (isDictating) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ChatVoiceWaveBars(
                                    amplitude = micAmplitude,
                                    reduceMotion = reduceMotion,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Escuchando tu voz…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Text(
                                text = if (isTextLimitReached) {
                                    "Límite diario completado"
                                } else {
                                    stringResource(R.string.chat_input_hint)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    enabled = !isTextLimitReached,
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onTriggerSend() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        disabledBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_field")
                )

                val sparklesBorderBrush = when {
                    sendButtonState == ComposerSendVisualState.IDLE && showStarterPreview -> Brush.linearGradient(
                        colors = if (isDarkComposer) {
                            listOf(
                                Color.White.copy(alpha = 0.88f),
                                Color(0xFF7DD3FC).copy(alpha = 0.62f),
                                Color.White.copy(alpha = 0.24f),
                                Color(0xFF38BDF8).copy(alpha = 0.56f)
                            )
                        } else {
                            listOf(
                                Color.White.copy(alpha = 0.96f),
                                Color(0xFF38BDF8).copy(alpha = 0.58f),
                                Color.White.copy(alpha = 0.65f),
                                Color(0xFF60A5FA).copy(alpha = 0.48f)
                            )
                        }
                    )
                    sendButtonState == ComposerSendVisualState.IDLE -> Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF93C5FD).copy(alpha = if (isDarkComposer) 0.46f else 0.65f),
                            Color(0xFF60A5FA).copy(alpha = if (isDarkComposer) 0.24f else 0.40f)
                        )
                    )
                    else -> null
                }
                val sparklesSheenBrush = if (sparklesGlassActive) {
                    Brush.linearGradient(
                        colors = if (isDarkComposer) {
                            listOf(
                                Color.White.copy(alpha = 0.34f),
                                Color(0xFF7DD3FC).copy(alpha = 0.08f),
                                Color.Transparent,
                                Color(0xFF38BDF8).copy(alpha = 0.18f)
                            )
                        } else {
                            listOf(
                                Color.White.copy(alpha = 0.72f),
                                Color(0xFFE0F2FE).copy(alpha = 0.28f),
                                Color.White.copy(alpha = 0.16f),
                                Color(0xFFBAE6FD).copy(alpha = 0.34f)
                            )
                        },
                        start = Offset.Zero,
                        end = Offset(120f, 120f)
                    )
                } else null

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .padding(end = 2.dp, bottom = 2.dp)
                        .size(48.dp)
                        .scale(sendScale)
                        .drawBehind {
                            if (sparklesHaloAlpha > 0.01f) {
                                val haloColor = if (isDarkComposer) Color(0xFF38BDF8) else Color(0xFF60A5FA)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            haloColor.copy(alpha = 0.42f * sparklesHaloAlpha),
                                            haloColor.copy(alpha = 0.12f * sparklesHaloAlpha),
                                            Color.Transparent
                                        )
                                    ),
                                    radius = size.minDimension * 0.64f
                                )
                            }
                        }
                ) {
                    Surface(
                        shape = CircleShape,
                        color = sendContainerColor,
                        border = sparklesBorderBrush?.let {
                            BorderStroke(
                                width = if (sparklesGlassActive) 1.35.dp else 1.dp,
                                brush = it
                            )
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .then(
                                if (sparklesSheenBrush != null) {
                                    Modifier.background(sparklesSheenBrush, CircleShape)
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        IconButton(
                            onClick = {
                                if (canSend) {
                                    onTriggerSend()
                                } else if (canClickComposerAction) {
                                    haptics.tap()
                                    onToggleStarterPreview()
                                }
                            },
                            enabled = canClickComposerAction,
                            modifier = Modifier.testTag("send_message_button")
                        ) {
                            AnimatedContent(
                                targetState = sendButtonState,
                                transitionSpec = {
                                    if (reduceMotion) {
                                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                    } else {
                                        (fadeIn(tween(180)) + scaleIn(initialScale = 0.72f)) togetherWith
                                            (fadeOut(tween(140)) + scaleOut(targetScale = 0.72f))
                                    }
                                },
                                label = "send_icon_morph"
                            ) { state ->
                                when (state) {
                                    ComposerSendVisualState.SENDING -> NoviqFluidLoader(
                                        reduceMotion = reduceMotion,
                                        size = 22.dp
                                    )
                                    ComposerSendVisualState.READY -> Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Enviar consulta a Noviq",
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                    ComposerSendVisualState.IDLE -> Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = "Vista previa de sugerencias rápidas",
                                        tint = sparklesIconTint,
                                        modifier = Modifier.size(20.dp)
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

@Composable
private fun ChatDictateMicButton(
    isDictating: Boolean,
    amplitude: Float,
    reduceMotion: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val pulse = if (isDictating && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "mic_dictation_pulse")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "mic_pulse_progress"
        )
        value
    } else {
        0f
    }
    val micScale by animateFloatAsState(
        targetValue = if (isDictating && !reduceMotion) (1.06f + amplitude * 0.14f) else 1f,
        animationSpec = tween(140),
        label = "mic_icon_scale"
    )
    val micBg by animateColorAsState(
        targetValue = if (isDictating) MaterialTheme.colorScheme.errorContainer else Color.Transparent,
        animationSpec = tween(180),
        label = "mic_bg_color"
    )
    val ringColor = MaterialTheme.colorScheme.error

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(48.dp)
    ) {
        if (isDictating) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r1 = (size.minDimension / 2f) * (0.72f + pulse * 0.18f + amplitude * 0.10f)
                val r2 = (size.minDimension / 2f) * (0.86f + pulse * 0.12f)
                drawCircle(
                    color = ringColor.copy(alpha = 0.24f + amplitude * 0.20f),
                    radius = r1
                )
                drawCircle(
                    color = ringColor.copy(alpha = 0.48f - pulse * 0.25f),
                    radius = r2,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
        Surface(
            shape = CircleShape,
            color = micBg,
            modifier = Modifier
                .size(44.dp)
                .scale(micScale)
        ) {
            IconButton(
                onClick = onClick,
                enabled = enabled,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("dictate_input_button")
            ) {
                Icon(
                    imageVector = if (isDictating) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = if (isDictating) "Detener dictado" else "Dictar duda por voz",
                    tint = if (isDictating) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ChatVoiceWaveBars(
    amplitude: Float,
    reduceMotion: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    val phase = if (reduceMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "composer_voice_wave")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        )
        p
    }
    val level = amplitude.coerceIn(0.18f, 1f)
    Row(
        modifier = modifier.height(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
    ) {
        for (i in 0 until 5) {
            val wave = if (reduceMotion) {
                0.45f + (i % 2) * 0.35f
            } else {
                0.35f + 0.65f * kotlin.math.abs(kotlin.math.sin(phase + i * 0.9f))
            }
            val barH = (5f + 14f * wave * level).dp
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(barH)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatTutorMediaToolsSheet(
    selectedSubject: SubjectArea,
    selectedMode: PedagogicalMode,
    isGuestMode: Boolean,
    deepReasoningEnabled: Boolean,
    onDismiss: () -> Unit,
    onPickPhoto: () -> Unit,
    onLaunchCamera: () -> Unit,
    onOpenVoiceMode: () -> Unit,
    onPickDocument: () -> Unit,
    onOpenScreenShare: () -> Unit,
    onOpenSubjectBoard: () -> Unit,
    onCreateDiagram: () -> Unit,
    onSelectAdaptiveLearning: () -> Unit,
    onSelectGuidedLearning: () -> Unit,
    onToggleDeepReasoning: () -> Unit,
    onOpenReinforcement: () -> Unit,
    onOpenStudyTools: () -> Unit,
    onOpenStudentTools: () -> Unit,
    onOpenUsageSheet: () -> Unit
) {
    val haptics = LocalNoviqHaptics.current
    val tileBg = NoviqSheetDefaults.tileColor()
    val tileBorder = NoviqSheetDefaults.tileBorder()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = NoviqSheetDefaults.shape,
        containerColor = NoviqSheetDefaults.containerColor(),
        contentColor = NoviqSheetDefaults.contentColor(),
        scrimColor = NoviqSheetDefaults.scrimColor(),
        dragHandle = { NoviqSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MediaQuickTile("Fotos", Icons.Rounded.PhotoLibrary, tileBg, tileBorder, Modifier.weight(1f)) {
                    haptics.tap(); onDismiss(); onPickPhoto()
                }
                MediaQuickTile("Cámara", Icons.Rounded.PhotoCamera, tileBg, tileBorder, Modifier.weight(1f)) {
                    haptics.tap(); onDismiss(); onLaunchCamera()
                }
                MediaQuickTile("Voz", Icons.Rounded.RecordVoiceOver, tileBg, tileBorder, Modifier.weight(1f)) {
                    haptics.tap(); onDismiss(); onOpenVoiceMode()
                }
            }

            MediaToolRow(
                icon = Icons.Rounded.AttachFile,
                title = "Archivos",
                subtitle = "Adjunta PDF, guías o documentos locales",
                color = tileBg,
                border = tileBorder,
                testTag = "chat_sheet_files_button"
            ) { haptics.tap(); onDismiss(); onPickDocument() }

            MediaToolRow(
                icon = Icons.AutoMirrored.Rounded.ScreenShare,
                title = "Compartir pantalla",
                subtitle = "Envía una captura o vista actual para revisarla juntos",
                color = tileBg,
                border = tileBorder,
                testTag = "chat_sheet_share_screen_button"
            ) { haptics.tap(); onDismiss(); onOpenScreenShare() }

            MediaToolRow(
                icon = Icons.Rounded.Draw,
                title = "Pizarra interactiva (${selectedSubject.shortName})",
                subtitle = "Gráficas, pirámides 3D, célula, vectores y organizadores visuales",
                color = tileBg,
                border = tileBorder,
                testTag = "sheet_subject_board_button"
            ) { haptics.tap(); onDismiss(); onOpenSubjectBoard() }

            MediaToolRow(
                icon = Icons.Rounded.Image,
                title = "Esquemas e imágenes",
                subtitle = "Buscar imágenes y esquemas en Google",
                color = tileBg,
                border = tileBorder
            ) { haptics.tap(); onDismiss(); onCreateDiagram() }

            val adaptiveSelected = selectedMode == PedagogicalMode.ADAPTIVE_LEARNING
            MediaToolRow(
                icon = Icons.Rounded.AutoAwesome,
                title = "Aprendizaje adaptable",
                subtitle = "Se ajusta a tu ritmo, estilo personal y si comprendes el tema",
                color = NoviqSheetDefaults.tileColor(selected = adaptiveSelected),
                border = NoviqSheetDefaults.tileBorder(selected = adaptiveSelected),
                contentColor = if (adaptiveSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                testTag = "sheet_adaptive_learning_button"
            ) { haptics.tap(); onSelectAdaptiveLearning(); onDismiss() }

            val guidedSelected = selectedMode == PedagogicalMode.GUIDED_LEARNING
            MediaToolRow(
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                title = "Aprendizaje guiado",
                subtitle = "Preguntas socráticas paso a paso para dominar el tema",
                color = NoviqSheetDefaults.tileColor(selected = guidedSelected),
                border = NoviqSheetDefaults.tileBorder(selected = guidedSelected),
                contentColor = if (guidedSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                testTag = "sheet_guided_learning_button"
            ) { haptics.tap(); onSelectGuidedLearning(); onDismiss() }

            val deepActive = !isGuestMode && deepReasoningEnabled
            MediaToolRow(
                icon = if (isGuestMode) Icons.Rounded.Lock else Icons.Rounded.TravelExplore,
                title = if (isGuestMode) "Deep Research (Solo con cuenta)" else "Deep Research",
                subtitle = if (isGuestMode) {
                    "Bloqueado en Modo Invitado · Inicia sesión con Google para usar el modo Profundo"
                } else {
                    "Modo Profundo · Investigación y análisis detallado paso a paso con fuentes"
                },
                iconContentDescription = if (isGuestMode) "Bloqueado en modo invitado" else null,
                color = if (deepActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                contentColor = if (deepActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                testTag = "sheet_deep_research_button"
            ) { haptics.tap(); onToggleDeepReasoning(); onDismiss() }

            MediaToolRow(
                icon = Icons.Rounded.TrackChanges,
                title = "Refuerzo de materia",
                subtitle = "Ejercicios guiados con diagnóstico de errores",
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                testTag = "sheet_reinforcement_button"
            ) { haptics.tap(); onDismiss(); onOpenReinforcement() }

            MediaToolRow(
                icon = Icons.Rounded.Timer,
                title = "Pomodoro y formulario rápido",
                subtitle = "Temporizador de estudio y fórmulas clave de ${selectedSubject.shortName}",
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                testTag = "sheet_study_tools_button"
            ) { haptics.tap(); onDismiss(); onOpenStudyTools() }

            MediaToolRow(
                icon = Icons.Rounded.Style,
                title = "Herramientas de estudio",
                subtitle = "Resúmenes y esquemas, tareas con recordatorios y fichas",
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                testTag = "sheet_full_study_tools_button"
            ) { haptics.tap(); onDismiss(); onOpenStudentTools() }

            MediaToolRow(
                icon = Icons.Rounded.DataUsage,
                title = "Estadísticas de uso",
                subtitle = "Ciclo 6 h · Lite 1h 15m · Auto 1h 40m · Profundo 2h 45m",
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) { haptics.tap(); onDismiss(); onOpenUsageSheet() }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun MediaQuickTile(
    label: String,
    icon: ImageVector,
    color: Color,
    border: BorderStroke?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = color,
        border = border,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun MediaToolRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    color: Color,
    border: BorderStroke? = null,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    iconContentDescription: String? = null,
    testTag: String? = null,
    onClick: () -> Unit
) {
    val base = Modifier.fillMaxWidth().clickable(onClick = onClick)
    val mod = if (testTag != null) base.testTag(testTag) else base
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = color,
        border = border,
        contentColor = contentColor,
        modifier = mod
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(imageVector = icon, contentDescription = iconContentDescription, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatTutorStudyToolsSheet(
    selectedSubject: SubjectArea,
    pomodoroTotalSeconds: Int,
    pomodoroRemainingSeconds: Int,
    pomodoroRunning: Boolean,
    onDismiss: () -> Unit,
    onSelectDuration: (Int) -> Unit,
    onToggleRunning: () -> Unit,
    onReset: () -> Unit,
    onInsertFormulaPrompt: (String) -> Unit
) {
    val haptics = LocalNoviqHaptics.current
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
        val formattedClock = remember(pomodoroRemainingSeconds) {
            val mins = pomodoroRemainingSeconds / 60
            val secs = pomodoroRemainingSeconds % 60
            String.format(Locale.forLanguageTag("es-419"), "%02d:%02d", mins, secs)
        }
        val quickFormulas = remember(selectedSubject) {
            when (selectedSubject) {
                SubjectArea.MATEMATICA -> listOf(
                    "Fórmula general cuadrática" to "x = (-b ± √(b² - 4ac)) / (2a)",
                    "Teorema de Pitágoras" to "a² + b² = c² (en triángulo rectángulo)",
                    "Pendiente entre dos puntos" to "m = (y₂ - y₁) / (x₂ - x₁)"
                )
                SubjectArea.FISICA -> listOf(
                    "MRUV — Posición y aceleración" to "d = v₀·t + ½·a·t²  |  v_f = v₀ + a·t",
                    "Segunda Ley de Newton" to "F = m · a  (en Newtons)",
                    "Energía cinética y potencial" to "Ec = ½·m·v²  |  Ep = m·g·h"
                )
                SubjectArea.BIOLOGIA -> listOf(
                    "Respiración celular (ATP)" to "C₆H₁₂O₆ + 6O₂ → 6CO₂ + 6H₂O + ~36–38 ATP",
                    "Equilibrio Hardy-Weinberg" to "p² + 2pq + q² = 1  (con p + q = 1)",
                    "Índice de Masa Corporal (IMC)" to "IMC = masa (kg) / estatura² (m²)"
                )
                SubjectArea.QUIMICA -> listOf(
                    "Escala de pH" to "pH = -log₁₀[H⁺]  (<7 ácido, 7 neutro, >7 básico)",
                    "Molaridad de disolución" to "M = n (moles de soluto) / V (litros)",
                    "Ley de gases ideales" to "P · V = n · R · T  (R = 0.082 atm·L/mol·K)"
                )
                SubjectArea.COMUNICACION -> listOf(
                    "Estructura de ensayo argumentativo" to "Tesis clara + 2 o 3 argumentos con respaldo + conclusión",
                    "Tildación general" to "Agudas (n, s, vocal), graves (no n/s/vocal), esdrújulas siempre",
                    "Figuras literarias clave" to "Metáfora, símil (como), hipérbole, anáfora y personificación"
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Herramientas de estudio", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }

            SoftReliefSurface(
                shape = RoundedCornerShape(20.dp),
                elevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Temporizador Pomodoro",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        listOf(
                            "Enfoque 25m" to (25 * 60),
                            "Repaso 15m" to (15 * 60),
                            "Descanso 5m" to (5 * 60)
                        ).forEach { (label, seconds) ->
                            FilterChip(
                                selected = pomodoroTotalSeconds == seconds,
                                onClick = {
                                    haptics.tap()
                                    onSelectDuration(seconds)
                                },
                                label = { Text(label, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                    Text(
                        text = formattedClock,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                haptics.tap()
                                onToggleRunning()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pomodoro_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (pomodoroRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (pomodoroRunning) "Pausar" else "Iniciar")
                        }
                        OutlinedButton(
                            onClick = {
                                haptics.tap()
                                onReset()
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("pomodoro_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Reiniciar temporizador",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Reiniciar")
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Functions, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "Formulario rápido (${selectedSubject.shortName})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            quickFormulas.forEachIndexed { index, (title, formula) ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.tap()
                            onInsertFormulaPrompt("Explícame paso a paso y dame un ejercicio con: $title ($formula)")
                            onDismiss()
                        }
                        .testTag("quick_formula_card_$index")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = formula,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatTutorConceptSheet(
    term: String,
    selectedSubject: SubjectArea,
    onDismiss: () -> Unit,
    onExplain: (String) -> Unit,
    onCreateDiagram: (String) -> Unit,
    onSaveToFlashcards: (String, SubjectArea) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = NoviqSheetDefaults.shape,
        containerColor = NoviqSheetDefaults.containerColor(),
        contentColor = NoviqSheetDefaults.contentColor(),
        scrimColor = NoviqSheetDefaults.scrimColor(),
        dragHandle = { NoviqSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Explorar concepto: $term", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Text(
                text = "¿Cómo quieres profundizar en '$term' dentro de ${selectedSubject.displayName}?",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = {
                    onDismiss()
                    onExplain("Explícame de forma breve, clara y con un ejemplo sencillo qué es '$term' en ${selectedSubject.displayName}.")
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Explicar con Noviq")
            }
            OutlinedButton(
                onClick = {
                    onDismiss()
                    onCreateDiagram(term)
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Buscar esquema visual de '$term'")
            }
            OutlinedButton(
                onClick = {
                    onDismiss()
                    onSaveToFlashcards(term, selectedSubject)
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_concept_to_flashcards_button")
            ) {
                Icon(Icons.Rounded.Style, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Guardar en Glosario / Fichas")
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatTutorScreenShareSheet(
    selectedSubject: SubjectArea,
    notesText: String,
    onNotesChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onPickScreenshot: () -> Unit,
    onCaptureCurrentView: () -> Unit,
    onAttachRenderedNotes: (Bitmap) -> Unit
) {
    val haptics = LocalNoviqHaptics.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = NoviqSheetDefaults.shape,
        containerColor = NoviqSheetDefaults.containerColor(),
        contentColor = NoviqSheetDefaults.contentColor(),
        scrimColor = NoviqSheetDefaults.scrimColor(),
        dragHandle = { NoviqSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .testTag("chat_screen_share_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ScreenShare, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Compartir pantalla con Noviq", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Text(
                text = "Comparte una captura de tu pantalla o el texto que estás viendo en otra app para que Noviq lo analice contigo (independiente de la Pizarra).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        haptics.tap()
                        onDismiss()
                        onPickScreenshot()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_pick_screenshot_button")
                ) {
                    Text("Subir captura", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = {
                        onCaptureCurrentView()
                        haptics.confirm()
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_capture_current_screen_button")
                ) {
                    Text("Capturar vista", maxLines = 1)
                }
            }
            OutlinedTextField(
                value = notesText,
                onValueChange = onNotesChange,
                placeholder = {
                    Text(
                        "O pega el contenido o enunciado que ves en pantalla…",
                        style = MaterialTheme.typography.bodySmall
                    )
                },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = {
                        val content = notesText.trim().ifBlank {
                            "Pantalla compartida · ${selectedSubject.displayName}"
                        }
                        val bmp = renderChatScreenShareBitmap(
                            subjectName = "Pantalla · ${selectedSubject.displayName}",
                            screenText = content
                        )
                        onAttachRenderedNotes(bmp)
                        onNotesChange("")
                        onDismiss()
                        haptics.confirm()
                    },
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Adjuntar pantalla")
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

private fun renderChatScreenShareBitmap(subjectName: String, screenText: String): Bitmap {
    val bmp = Bitmap.createBitmap(720, 420, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    canvas.drawColor(android.graphics.Color.rgb(15, 23, 42))

    val headerPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(56, 189, 248)
        textSize = 28f
        isFakeBoldText = true
    }
    canvas.drawText("Noviq · $subjectName", 36f, 58f, headerPaint)

    val linePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(90, 56, 189, 248)
        strokeWidth = 2f
    }
    canvas.drawLine(36f, 76f, 684f, 76f, linePaint)

    val bodyPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 26f
    }
    val words = screenText.split(Regex("\\s+"))
    val lines = mutableListOf<String>()
    var current = StringBuilder()
    for (word in words) {
        val candidate = if (current.isEmpty()) word else "$current $word"
        if (bodyPaint.measureText(candidate) <= 640f) {
            current = StringBuilder(candidate)
        } else {
            lines.add(current.toString())
            current = StringBuilder(word)
        }
    }
    if (current.isNotEmpty()) lines.add(current.toString())

    var y = 128f
    lines.take(8).forEach { line ->
        canvas.drawText(line, 36f, y, bodyPaint)
        y += 38f
    }
    return bmp
}
