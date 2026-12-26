package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.haptics.LocalNoviqHaptics
import com.example.data.model.StudyDayStats
import com.example.data.model.SubjectArea
import com.example.data.repository.CalendarCellShape
import com.example.data.repository.CalendarColorTheme
import com.example.data.repository.CalendarDetailMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val SpanishMonths = listOf(
    "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
    "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
)

private val WeekdayLabels = listOf("L", "M", "X", "J", "V", "S", "D")

private val DiamondShape: Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val c = w * 0.14f
    moveTo(w / 2f, c * 0.4f)
    lineTo(w - c * 0.4f, h / 2f)
    lineTo(w / 2f, h - c * 0.4f)
    lineTo(c * 0.4f, h / 2f)
    close()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressCalendarCard(
    dayStatsByDate: Map<String, StudyDayStats>,
    currentStreakDays: Int,
    bestStreakDays: Int,
    cellShape: CalendarCellShape,
    colorTheme: CalendarColorTheme,
    detailMode: CalendarDetailMode,
    reduceMotion: Boolean,
    onChangeCellShape: (CalendarCellShape) -> Unit,
    onChangeColorTheme: (CalendarColorTheme) -> Unit,
    onChangeDetailMode: (CalendarDetailMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalNoviqHaptics.current
    val todayCal = remember { Calendar.getInstance() }
    val todayYear = todayCal.get(Calendar.YEAR)
    val todayMonth = todayCal.get(Calendar.MONTH)
    val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)
    val todayKey = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(todayCal.time)
    }

    var displayedYear by remember { mutableIntStateOf(todayYear) }
    var displayedMonth by remember { mutableIntStateOf(todayMonth) }
    var navigationDirection by remember { mutableIntStateOf(1) }
    var selectedDateKey by remember { mutableStateOf(todayKey) }
    var showCustomizer by remember { mutableStateOf(false) }
    var showYearSelector by remember { mutableStateOf(false) }

    val availableYears = remember(todayYear) {
        (todayYear - 2..todayYear + 1).toList()
    }

    val shapeToUse: Shape = when (cellShape) {
        CalendarCellShape.CIRCLE -> CircleShape
        CalendarCellShape.CAPSULE -> RoundedCornerShape(50)
        CalendarCellShape.ROUNDED_SQUARE -> RoundedCornerShape(12.dp)
        CalendarCellShape.DIAMOND -> DiamondShape
    }

    val streakPulse = if (reduceMotion) {
        0.7f
    } else {
        val inf = rememberInfiniteTransition(label = "calendar_streak_pulse")
        val p by inf.animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1300, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "streak_glow"
        )
        p
    }

    SoftReliefSurface(
        shape = RoundedCornerShape(24.dp),
        elevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("progress_calendar_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Title + Streak Pill + Customize Toggle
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
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Calendario de progreso",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = Color(0xFFF97316),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Racha: $currentStreakDays d · Mejor: $bestStreakDays d",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                FilterChip(
                    selected = showCustomizer,
                    onClick = {
                        haptics.tap()
                        showCustomizer = !showCustomizer
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Personalizar") },
                    modifier = Modifier.testTag("calendar_customize_toggle")
                )
            }

            // Multi-style Customization Controls
            AnimatedVisibility(
                visible = showCustomizer,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calendar_customizer_panel")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Tema de color",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CalendarColorTheme.entries.forEach { theme ->
                                FilterChip(
                                    selected = colorTheme == theme,
                                    onClick = {
                                        haptics.tap()
                                        onChangeColorTheme(theme)
                                    },
                                    label = { Text(theme.label) },
                                    modifier = Modifier.testTag("calendar_theme_${theme.name.lowercase()}")
                                )
                            }
                        }

                        Text(
                            text = "Forma de los días",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CalendarCellShape.entries.forEach { shape ->
                                FilterChip(
                                    selected = cellShape == shape,
                                    onClick = {
                                        haptics.tap()
                                        onChangeCellShape(shape)
                                    },
                                    label = { Text(shape.label) },
                                    modifier = Modifier.testTag("calendar_shape_${shape.name.lowercase()}")
                                )
                            }
                        }

                        Text(
                            text = "Detalle diario",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CalendarDetailMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = detailMode == mode,
                                    onClick = {
                                        haptics.tap()
                                        onChangeDetailMode(mode)
                                    },
                                    label = { Text(mode.label) },
                                    modifier = Modifier.testTag("calendar_detail_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // Month & Year Header Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        haptics.tap()
                        navigationDirection = -1
                        if (displayedMonth == 0) {
                            displayedMonth = 11
                            displayedYear -= 1
                        } else {
                            displayedMonth -= 1
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("calendar_prev_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Mes anterior"
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            haptics.tap()
                            showYearSelector = !showYearSelector
                        }
                        .testTag("calendar_month_year_header")
                ) {
                    Text(
                        text = "${SpanishMonths[displayedMonth]} $displayedYear",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (displayedYear != todayYear || displayedMonth != todayMonth) {
                        IconButton(
                            onClick = {
                                haptics.tap()
                                navigationDirection = if (displayedYear * 12 + displayedMonth < todayYear * 12 + todayMonth) 1 else -1
                                displayedYear = todayYear
                                displayedMonth = todayMonth
                                selectedDateKey = todayKey
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("calendar_today_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Today,
                                contentDescription = "Ir a hoy",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            haptics.tap()
                            navigationDirection = 1
                            if (displayedMonth == 11) {
                                displayedMonth = 0
                                displayedYear += 1
                            } else {
                                displayedMonth += 1
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("calendar_next_month")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Mes siguiente"
                        )
                    }
                }
            }

            // Optional Year Selector Strip
            AnimatedVisibility(
                visible = showYearSelector,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableYears.forEach { yr ->
                        FilterChip(
                            selected = yr == displayedYear,
                            onClick = {
                                haptics.tap()
                                navigationDirection = if (yr >= displayedYear) 1 else -1
                                displayedYear = yr
                                showYearSelector = false
                            },
                            label = { Text("$yr") },
                            modifier = Modifier.testTag("calendar_year_$yr")
                        )
                    }
                }
            }

            // Weekday Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                WeekdayLabels.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Animated Month Grid
            val monthKey = displayedYear * 100 + displayedMonth
            AnimatedContent(
                targetState = monthKey,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        val enter = slideInHorizontally(
                            initialOffsetX = { if (navigationDirection >= 0) it / 8 else -it / 8 },
                            animationSpec = tween(240)
                        ) + fadeIn(tween(240))
                        val exit = slideOutHorizontally(
                            targetOffsetX = { if (navigationDirection >= 0) -it / 10 else it / 10 },
                            animationSpec = tween(180)
                        ) + fadeOut(tween(180))
                        enter togetherWith exit
                    }
                },
                label = "calendar_month_grid"
            ) { currentMonthKey ->
                val year = currentMonthKey / 100
                val month = currentMonthKey % 100
                val cells = remember(year, month) {
                    buildMonthCells(year, month)
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    cells.chunked(7).forEach { weekRow ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            weekRow.forEach { dayOfMonth ->
                                if (dayOfMonth == null) {
                                    Spacer(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                    )
                                } else {
                                    val dateKey = "%04d-%02d-%02d".format(year, month + 1, dayOfMonth)
                                    val stats = dayStatsByDate[dateKey]
                                    val isToday = year == todayYear && month == todayMonth && dayOfMonth == todayDay
                                    val isSelected = selectedDateKey == dateKey
                                    val isActive = isDayActive(stats)

                                    CalendarDayCell(
                                        dayNumber = dayOfMonth,
                                        stats = stats,
                                        isToday = isToday,
                                        isSelected = isSelected,
                                        isActive = isActive,
                                        shape = shapeToUse,
                                        colorTheme = colorTheme,
                                        detailMode = detailMode,
                                        streakPulse = streakPulse,
                                        reduceMotion = reduceMotion,
                                        onClick = {
                                            haptics.tap()
                                            selectedDateKey = dateKey
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("calendar_day_$dateKey")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Selected Day Interactive Summary Banner
            val selectedStats = dayStatsByDate[selectedDateKey]
            val selectedActive = isDayActive(selectedStats)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (selectedActive) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                },
                border = BorderStroke(
                    1.dp,
                    if (selectedActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calendar_selected_day_detail")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = formatReadableSpanishDate(selectedDateKey),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (selectedStats != null && selectedActive) {
                            val topSubject = dominantSubjectFor(selectedStats)
                            Text(
                                text = "${formatDurationShort(selectedStats.totalSeconds)} · ${selectedStats.messagesCount} chats · ${selectedStats.voiceTurnsCount} voz",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Área principal: ${topSubject.displayName}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Text(
                                text = "Sin sesiones registradas este día · Toca otro día o estudia hoy para sumar racha.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (selectedActive) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = "Día activo en racha",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    dayNumber: Int,
    stats: StudyDayStats?,
    isToday: Boolean,
    isSelected: Boolean,
    isActive: Boolean,
    shape: Shape,
    colorTheme: CalendarColorTheme,
    detailMode: CalendarDetailMode,
    streakPulse: Float,
    reduceMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var appeared by remember(dayNumber) { mutableStateOf(reduceMotion) }
    LaunchedEffect(dayNumber) {
        appeared = true
    }
    val cellScale by animateFloatAsState(
        targetValue = when {
            !appeared -> 0.72f
            isSelected -> 1.07f
            else -> 1f
        },
        animationSpec = if (reduceMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "day_cell_scale"
    )

    val intensity = ((stats?.totalSeconds ?: 0L).toFloat() / 1800f).coerceIn(0f, 1f)
    val baseActiveColor = when (colorTheme) {
        CalendarColorTheme.STREAK_FIRE -> Color(0xFFF97316)
        CalendarColorTheme.ONYX_NEON -> MaterialTheme.colorScheme.primary
        CalendarColorTheme.HEATMAP_EMERALD -> Color(0xFF10B981)
        CalendarColorTheme.SUBJECT_COLOR -> when (stats?.let(::dominantSubjectFor)) {
            SubjectArea.MATEMATICA -> Color(0xFF38BDF8)
            SubjectArea.BIOLOGIA -> Color(0xFF10B981)
            SubjectArea.QUIMICA -> Color(0xFFEC4899)
            SubjectArea.FISICA -> Color(0xFFF59E0B)
            SubjectArea.COMUNICACION -> Color(0xFFA855F7)
            null -> MaterialTheme.colorScheme.primary
        }
    }

    val containerColor by animateColorAsState(
        targetValue = when {
            isActive -> baseActiveColor.copy(alpha = (0.34f + intensity * 0.56f) * (0.85f + 0.15f * streakPulse))
            isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f)
        },
        animationSpec = tween(220),
        label = "day_bg_color"
    )

    val borderStroke = when {
        isSelected -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        isToday -> BorderStroke(1.5.dp, baseActiveColor)
        isActive -> BorderStroke(1.dp, baseActiveColor.copy(alpha = 0.55f))
        else -> null
    }

    Surface(
        shape = shape,
        color = containerColor,
        border = borderStroke,
        modifier = modifier
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = cellScale
                scaleY = cellScale
            }
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "$dayNumber",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isToday || isActive || isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                    color = if (isActive && intensity > 0.45f) Color.White else MaterialTheme.colorScheme.onSurface
                )

                if (isActive && detailMode != CalendarDetailMode.CLEAN) {
                    when (detailMode) {
                        CalendarDetailMode.MINUTES -> {
                            val mins = ((stats?.totalSeconds ?: 0L) / 60L).coerceAtLeast(1L)
                            Text(
                                text = "${mins}m",
                                fontSize = 9.sp,
                                lineHeight = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (intensity > 0.45f) Color.White.copy(alpha = 0.9f)
                                else MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Clip
                            )
                        }
                        CalendarDetailMode.BADGES -> {
                            Icon(
                                imageVector = if (colorTheme == CalendarColorTheme.STREAK_FIRE) {
                                    Icons.Rounded.LocalFireDepartment
                                } else {
                                    Icons.Rounded.Check
                                },
                                contentDescription = null,
                                tint = if (intensity > 0.45f) Color.White else baseActiveColor,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                        CalendarDetailMode.CLEAN -> Unit
                    }
                }
            }
        }
    }
}

private fun buildMonthCells(year: Int, monthZeroBased: Int): List<Int?> {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, monthZeroBased)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    // Convert Sunday=1..Saturday=7 into Monday=0..Sunday=6
    val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
    val leadingBlanks = when (dayOfWeek) {
        Calendar.MONDAY -> 0
        Calendar.TUESDAY -> 1
        Calendar.WEDNESDAY -> 2
        Calendar.THURSDAY -> 3
        Calendar.FRIDAY -> 4
        Calendar.SATURDAY -> 5
        else -> 6
    }
    val list = mutableListOf<Int?>()
    repeat(leadingBlanks) { list.add(null) }
    for (d in 1..maxDay) {
        list.add(d)
    }
    while (list.size % 7 != 0) {
        list.add(null)
    }
    return list
}

private fun isDayActive(stats: StudyDayStats?): Boolean {
    if (stats == null) return false
    return stats.totalSeconds > 0L ||
        stats.messagesCount > 0L ||
        stats.voiceTurnsCount > 0L ||
        stats.diagramsCreatedCount > 0L
}

private fun dominantSubjectFor(stats: StudyDayStats): SubjectArea {
    val pairs = listOf(
        SubjectArea.MATEMATICA to stats.mathSeconds,
        SubjectArea.BIOLOGIA to stats.scienceSeconds,
        SubjectArea.QUIMICA to stats.chemistrySeconds,
        SubjectArea.FISICA to stats.physicsSeconds,
        SubjectArea.COMUNICACION to stats.communicationSeconds
    )
    return pairs.maxByOrNull { it.second }?.first ?: SubjectArea.MATEMATICA
}

private fun formatReadableSpanishDate(dateKey: String): String {
    val parts = dateKey.split('-')
    if (parts.size != 3) return dateKey
    val yr = parts[0]
    val mo = (parts[1].toIntOrNull() ?: 1) - 1
    val dy = parts[2].toIntOrNull() ?: 1
    val monthName = SpanishMonths.getOrElse(mo) { "Mes" }
    return "$dy de $monthName de $yr"
}
