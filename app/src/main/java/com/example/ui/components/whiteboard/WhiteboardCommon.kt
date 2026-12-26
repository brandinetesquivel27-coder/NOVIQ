package com.example.ui.components.whiteboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.haptics.LocalNoviqHaptics
import com.example.ui.components.HorizontalScrollFadeRow
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig

enum class GradeLevel(val shortLabel: String, val fullLabel: String, val levelNumber: Int) {
    FIRST("1° Sec", "1° Secundaria", 1),
    SECOND("2° Sec", "2° Secundaria", 2),
    THIRD("3° Sec", "3° Secundaria", 3),
    FOURTH("4° Sec", "4° Secundaria", 4),
    FIFTH("5° Sec", "5° Secundaria", 5);

    companion object {
        fun fromRaw(raw: String): GradeLevel {
            val normalized = raw.lowercase()
            return when {
                normalized.contains("1") -> FIRST
                normalized.contains("2") -> SECOND
                normalized.contains("4") -> FOURTH
                normalized.contains("5") -> FIFTH
                else -> THIRD
            }
        }
    }
}

@Composable
fun WhiteboardCard(
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Unspecified,
    content: @Composable ColumnScope.() -> Unit
) {
    val glassEnabled = LocalLiquidGlassConfig.current.enabled
    val isDark = LocalIsDarkTheme.current
    val resolvedBg = when {
        containerColor != Color.Unspecified -> containerColor
        glassEnabled && isDark -> Color(0xFF0E1D3B).copy(alpha = 0.42f)
        glassEnabled -> Color.White.copy(alpha = 0.68f)
        isDark -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.88f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val resolvedBorder = when {
        glassEnabled && isDark -> Color.White.copy(alpha = 0.18f)
        glassEnabled -> Color.White.copy(alpha = 0.85f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = resolvedBg,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, resolvedBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
fun FormulaBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    val glassEnabled = LocalLiquidGlassConfig.current.enabled
    val isDark = LocalIsDarkTheme.current
    val resolvedBg = when {
        containerColor != Color.Unspecified -> containerColor
        glassEnabled && isDark -> Color(0xFF1A325C).copy(alpha = 0.46f)
        glassEnabled -> Color.White.copy(alpha = 0.72f)
        else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    }
    val resolvedBorder = if (glassEnabled) {
        if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.82f)
    } else {
        Color.Transparent
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = resolvedBg,
        border = if (resolvedBorder != Color.Transparent) BorderStroke(0.8.dp, resolvedBorder) else null,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
fun GradeReadOnlyBadge(
    grade: GradeLevel,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val glassEnabled = LocalLiquidGlassConfig.current.enabled
    val bg = when {
        glassEnabled && isDark -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
        glassEnabled -> Color.White.copy(alpha = 0.72f)
        else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Nivel escolar: ${grade.fullLabel}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Cambiar en Ajustes",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun <T> WhiteboardChipSelector(
    items: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    tagOf: ((T) -> String)? = null
) {
    val haptics = LocalNoviqHaptics.current
    val scrollState = rememberScrollState()
    val chipPositions = androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateMapOf<Int, Pair<Float, Float>>()
    }
    var viewportWidthPx by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableFloatStateOf(0f)
    }

    val selectedIndex = items.indexOf(selected).coerceAtLeast(0)
    val selectedBounds = chipPositions[selectedIndex]

    androidx.compose.runtime.LaunchedEffect(selectedIndex, items.size, selectedBounds, viewportWidthPx) {
        val bounds = chipPositions[selectedIndex]
        if (bounds != null && viewportWidthPx > 0f) {
            val targetScroll = (bounds.first + bounds.second / 2f - viewportWidthPx / 2f)
                .toInt()
                .coerceIn(0, scrollState.maxValue)
            scrollState.animateScrollTo(
                value = targetScroll,
                animationSpec = androidx.compose.animation.core.spring(
                    dampingRatio = 0.82f,
                    stiffness = 340f
                )
            )
        }
    }

    val targetX = selectedBounds?.first ?: 0f
    val targetW = selectedBounds?.second ?: 0f
    val animX by androidx.compose.animation.core.animateFloatAsState(
        targetValue = targetX,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.68f,
            stiffness = 380f
        ),
        label = "chip_drop_x"
    )
    val animW by androidx.compose.animation.core.animateFloatAsState(
        targetValue = targetW,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.72f,
            stiffness = 400f
        ),
        label = "chip_drop_w"
    )
    val dropStretch = kotlin.math.abs(targetX - animX)
    val dropColor = MaterialTheme.colorScheme.primary

    HorizontalScrollFadeRow(
        scrollState = scrollState,
        modifier = modifier.onGloballyPositioned { coords ->
            viewportWidthPx = coords.size.width.toFloat()
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState)
                .drawBehind {
                    if (animW > 4f) {
                        val stretchExtra = (dropStretch * 0.22f).coerceAtMost(28.dp.toPx())
                        val drawW = animW + stretchExtra
                        val drawX = (animX - stretchExtra / 2f).coerceAtLeast(0f)
                        val verticalPad = 5.dp.toPx()
                        val pillH = (size.height - verticalPad * 2f).coerceAtLeast(18.dp.toPx())
                        val radius = pillH / 2f
                        drawRoundRect(
                            color = dropColor.copy(alpha = 0.16f),
                            topLeft = androidx.compose.ui.geometry.Offset(drawX, verticalPad),
                            size = androidx.compose.ui.geometry.Size(drawW, pillH),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius)
                        )
                    }
                },
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = item == selected
                val tag = tagOf?.invoke(item)
                val chipScale by androidx.compose.animation.core.animateFloatAsState(
                    targetValue = if (isSelected) 1.035f else 1f,
                    animationSpec = androidx.compose.animation.core.spring(
                        dampingRatio = 0.68f,
                        stiffness = 480f
                    ),
                    label = "wb_chip_scale_$index"
                )
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        haptics.tap()
                        onSelected(item)
                    },
                    label = {
                        Text(
                            text = labelOf(item),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = chipScale
                            scaleY = chipScale
                        }
                        .onGloballyPositioned { coords ->
                            val pos = coords.positionInParent().x
                            val width = coords.size.width.toFloat()
                            if (chipPositions[index]?.first != pos || chipPositions[index]?.second != width) {
                                chipPositions[index] = pos to width
                            }
                        }
                        .let { base -> if (tag != null) base.testTag(tag) else base }
                )
            }
        }
    }
}

@Composable
fun GradeLevelSelectorBar(
    selectedGrade: GradeLevel,
    onGradeChange: (GradeLevel) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Nivel escolar",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = selectedGrade.fullLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        WhiteboardChipSelector(
            items = GradeLevel.entries,
            selected = selectedGrade,
            labelOf = { it.shortLabel },
            onSelected = onGradeChange
        )
    }
}

@Composable
fun WhiteboardSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}
