package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DailyConsistencyPoint
import com.example.data.model.SubjectArea
import com.example.data.model.SubjectProgressSlice
import kotlin.math.roundToInt

@Composable
fun subjectColorFor(subject: SubjectArea): Color = when (subject) {
    SubjectArea.MATEMATICA -> Color(0xFF3B82F6)
    SubjectArea.BIOLOGIA -> Color(0xFF10B981)
    SubjectArea.QUIMICA -> Color(0xFFA855F7)
    SubjectArea.FISICA -> Color(0xFF06B6D4)
    SubjectArea.COMUNICACION -> Color(0xFFF59E0B)
}

fun formatDurationShort(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val hours = safe / 3600L
    val mins = (safe % 3600L) / 60L
    val secs = safe % 60L
    return when {
        hours > 0L -> "${hours}h ${mins}m"
        mins > 0L -> "${mins} min"
        else -> "${secs} s"
    }
}

/**
 * Interactive Recharts-style vertical BarChart showing dedicated study time per subject
 * with dashed reference gridlines, Y-axis ticks, animated bars, and tap-to-inspect tooltip.
 */
@Composable
fun SubjectTimeBarChart(
    slices: List<SubjectProgressSlice>,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    var selectedIndex by remember { mutableIntStateOf(0) }
    var animateIn by remember { mutableStateOf(false) }
    LaunchedEffect(slices) { animateIn = true }

    val progress by animateFloatAsState(
        targetValue = if (animateIn) 1f else 0f,
        animationSpec = if (reduceMotion) tween(0) else tween(750, easing = FastOutSlowInEasing),
        label = "subject_bar_anim"
    )

    val orderedSlices = remember(slices) {
        if (slices.isNotEmpty()) slices else SubjectArea.entries.map { SubjectProgressSlice(it, 0L, 0f) }
    }
    val maxMinutes = remember(orderedSlices) {
        val rawMax = orderedSlices.maxOfOrNull { it.totalSeconds / 60f } ?: 0f
        maxOf(10f, kotlin.math.ceil((rawMax / 5f).toDouble()).toFloat() * 5f)
    }
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val selectedSlice = orderedSlices.getOrNull(selectedIndex.coerceIn(0, orderedSlices.lastIndex))

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Active Tooltip Banner (Recharts-style hover/tap readout)
        selectedSlice?.let { slice ->
            val color = subjectColorFor(slice.subject)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = color.copy(alpha = 0.13f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Text(
                            text = slice.subject.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "${formatDurationShort(slice.totalSeconds)} · ${(slice.shareRatio * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = color
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            // Y-axis tick column
            Column(
                modifier = Modifier
                    .height(148.dp)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text("${maxMinutes.roundToInt()}m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${(maxMinutes / 2f).roundToInt()}m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("0m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Column(modifier = Modifier.weight(1f)) {
                val barColors = orderedSlices.map { subjectColorFor(it.subject) }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .pointerInput(orderedSlices) {
                            detectTapGestures { offset ->
                                if (orderedSlices.isNotEmpty()) {
                                    val slot = size.width.toFloat() / orderedSlices.size.toFloat()
                                    val tapped = (offset.x / slot).toInt().coerceIn(0, orderedSlices.lastIndex)
                                    selectedIndex = tapped
                                }
                            }
                        }
                ) {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    listOf(0f, 0.5f, 1f).forEach { fraction ->
                        val y = size.height * fraction
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = if (fraction < 1f) dash else null
                        )
                    }

                    val slotWidth = size.width / orderedSlices.size.coerceAtLeast(1)
                    val barWidth = (slotWidth * 0.48f).coerceAtMost(44.dp.toPx())
                    val minVisibleHeight = 6.dp.toPx()

                    orderedSlices.forEachIndexed { idx, slice ->
                        val mins = slice.totalSeconds / 60f
                        val normalized = (mins / maxMinutes).coerceIn(0f, 1f) * progress
                        val barHeight = maxOf(minVisibleHeight, size.height * normalized)
                        val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                        val top = size.height - barHeight
                        val baseColor = barColors[idx]
                        val isSelected = idx == selectedIndex

                        if (isSelected) {
                            drawRoundRect(
                                color = baseColor.copy(alpha = 0.12f),
                                topLeft = Offset(idx * slotWidth + 4.dp.toPx(), 0f),
                                size = Size(slotWidth - 8.dp.toPx(), size.height),
                                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                            )
                        }

                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(baseColor, baseColor.copy(alpha = 0.72f)),
                                startY = top,
                                endY = size.height
                            ),
                            topLeft = Offset(left, top),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    orderedSlices.forEachIndexed { idx, slice ->
                        Text(
                            text = slice.subject.shortName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (idx == selectedIndex) FontWeight.Bold else FontWeight.Normal,
                            color = if (idx == selectedIndex) {
                                subjectColorFor(slice.subject)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedIndex = idx },
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive Recharts-style smooth AreaChart showing the student's 7-day study consistency.
 */
@Composable
fun WeeklyConsistencyAreaChart(
    days: List<DailyConsistencyPoint>,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    var selectedDayIndex by remember(days) {
        mutableIntStateOf((days.size - 1).coerceAtLeast(0))
    }
    var animateIn by remember { mutableStateOf(false) }
    LaunchedEffect(days) { animateIn = true }

    val progress by animateFloatAsState(
        targetValue = if (animateIn) 1f else 0f,
        animationSpec = if (reduceMotion) tween(0) else tween(800, easing = FastOutSlowInEasing),
        label = "area_chart_anim"
    )

    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val maxMins = remember(days) {
        val peak = days.maxOfOrNull { it.totalMinutes } ?: 0f
        maxOf(15f, kotlin.math.ceil((peak / 5f).toDouble()).toFloat() * 5f)
    }

    val selectedDay = days.getOrNull(selectedDayIndex.coerceIn(0, (days.size - 1).coerceAtLeast(0)))

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        selectedDay?.let { point ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${point.shortDayLabel} (${point.dateKey})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${point.totalMinutes.roundToInt()} min totales",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (days.isNotEmpty()) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp)
                    .pointerInput(days) {
                        detectTapGestures { offset ->
                            if (days.size > 1) {
                                val stepX = size.width.toFloat() / (days.size - 1).toFloat()
                                selectedDayIndex = (offset.x / stepX).roundToInt().coerceIn(0, days.lastIndex)
                            }
                        }
                    }
            ) {
                val padX = 14.dp.toPx()
                val padTop = 10.dp.toPx()
                val padBottom = 10.dp.toPx()
                val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                val usableH = (size.height - padTop - padBottom).coerceAtLeast(1f)

                val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                listOf(0f, 0.5f, 1f).forEach { f ->
                    val y = padTop + usableH * f
                    drawLine(
                        color = gridColor,
                        start = Offset(padX, y),
                        end = Offset(size.width - padX, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = if (f < 1f) dash else null
                    )
                }

                val points = days.mapIndexed { idx, day ->
                    val x = if (days.size == 1) size.width / 2f else padX + usableW * (idx.toFloat() / (days.size - 1).toFloat())
                    val ratio = (day.totalMinutes / maxMins).coerceIn(0f, 1f) * progress
                    val y = padTop + usableH * (1f - ratio)
                    Offset(x, y)
                }

                if (points.size >= 2) {
                    val strokePath = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 0 until points.lastIndex) {
                            val p0 = points[i]
                            val p1 = points[i + 1]
                            val midX = (p0.x + p1.x) / 2f
                            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(strokePath)
                        lineTo(points.last().x, padTop + usableH)
                        lineTo(points.first().x, padTop + usableH)
                        close()
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                lineColor.copy(alpha = 0.34f),
                                lineColor.copy(alpha = 0.03f)
                            ),
                            startY = padTop,
                            endY = padTop + usableH
                        )
                    )

                    drawPath(
                        path = strokePath,
                        color = lineColor,
                        style = Stroke(
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                points.forEachIndexed { idx, pt ->
                    val isSel = idx == selectedDayIndex
                    if (isSel) {
                        drawCircle(
                            color = lineColor.copy(alpha = 0.22f),
                            radius = 9.dp.toPx(),
                            center = pt
                        )
                    }
                    drawCircle(
                        color = lineColor,
                        radius = if (isSel) 5.dp.toPx() else 3.5.dp.toPx(),
                        center = pt
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                days.forEachIndexed { idx, point ->
                    Text(
                        text = point.shortDayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (idx == selectedDayIndex) FontWeight.Bold else FontWeight.Normal,
                        color = if (idx == selectedDayIndex) lineColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedDayIndex = idx }
                    )
                }
            }
        }
    }
}

/**
 * Recharts-style DonutChart visualizing study balance across Matemática, CyT, Física & Comunicación.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubjectDistributionDonutChart(
    slices: List<SubjectProgressSlice>,
    totalSeconds: Long,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    var animateIn by remember { mutableStateOf(false) }
    LaunchedEffect(slices) { animateIn = true }

    val sweepProgress by animateFloatAsState(
        targetValue = if (animateIn) 1f else 0f,
        animationSpec = if (reduceMotion) tween(0) else tween(800, easing = FastOutSlowInEasing),
        label = "donut_anim"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    val sliceColors = slices.map { subjectColorFor(it.subject) }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(124.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeW = 16.dp.toPx()
                val arcSize = Size(size.width - strokeW, size.height - strokeW)
                val topLeft = Offset(strokeW / 2f, strokeW / 2f)

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW)
                )

                if (totalSeconds > 0L) {
                    var startAngle = -90f
                    slices.forEachIndexed { idx, slice ->
                        val sweep = 360f * slice.shareRatio * sweepProgress
                        if (sweep > 0.5f) {
                            drawArc(
                                color = sliceColors[idx],
                                startAngle = startAngle,
                                sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                            startAngle += sweep
                        }
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = formatDurationShort(totalSeconds),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Total",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slices.forEach { slice ->
                val color = subjectColorFor(slice.subject)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                    Column {
                        Text(
                            text = slice.subject.shortName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${formatDurationShort(slice.totalSeconds)} (${(slice.shareRatio * 100f).roundToInt()}%)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
