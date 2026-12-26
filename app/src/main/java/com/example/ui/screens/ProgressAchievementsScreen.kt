package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.haptics.LocalNoviqHaptics
import com.example.data.model.AchievementBadge
import com.example.data.model.DailyUsage
import com.example.data.model.StudyProgressSummary
import com.example.data.model.UiState
import com.example.data.repository.CalendarCellShape
import com.example.data.repository.CalendarColorTheme
import com.example.data.repository.CalendarDetailMode
import com.example.ui.components.ExpressiveFloatingPillBar
import com.example.ui.components.NoviqFluidLoader
import com.example.ui.components.NoviqHighlightedTitle
import com.example.ui.components.NoviqShimmerBox
import com.example.ui.components.ProgressCalendarCard
import com.example.ui.components.ProgressiveBlurScrim
import com.example.ui.components.SoftReliefSurface
import com.example.ui.components.SubjectDistributionDonutChart
import com.example.ui.components.SubjectTimeBarChart
import com.example.ui.components.UsageStatisticsCard
import com.example.ui.components.WeeklyConsistencyAreaChart
import com.example.ui.components.formatDurationShort
import com.example.ui.components.progressiveEdgeMask
import com.example.ui.viewmodel.ProgressViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressAchievementsScreen(
    viewModel: ProgressViewModel,
    todayUsage: DailyUsage,
    reduceMotion: Boolean,
    onOpenDrawer: () -> Unit,
    calendarCellShape: CalendarCellShape = CalendarCellShape.ROUNDED_SQUARE,
    calendarColorTheme: CalendarColorTheme = CalendarColorTheme.ONYX_NEON,
    calendarDetailMode: CalendarDetailMode = CalendarDetailMode.MINUTES,
    onChangeCalendarCellShape: (CalendarCellShape) -> Unit = {},
    onChangeCalendarColorTheme: (CalendarColorTheme) -> Unit = {},
    onChangeCalendarDetailMode: (CalendarDetailMode) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val progressState by viewModel.progressState.collectAsStateWithLifecycle()
    val haptics = LocalNoviqHaptics.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            contentPadding = PaddingValues(top = 86.dp, bottom = 44.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .progressiveEdgeMask(topFadeDp = 34.dp, bottomFadeDp = 32.dp)
                .testTag("progress_screen_list")
        ) {

            when (val state = progressState) {
                UiState.Loading -> {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            NoviqFluidLoader(label = "Calculando estadísticas de estudio…", reduceMotion = reduceMotion)
                            NoviqShimmerBox(modifier = Modifier.fillMaxWidth().height(92.dp), reduceMotion = reduceMotion)
                            NoviqShimmerBox(modifier = Modifier.fillMaxWidth().height(120.dp), reduceMotion = reduceMotion)
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    val summary = state.data
                    val unlockedCount = summary.badges.count { it.unlocked }

                    // 1. Hero KPI Summary Tiles
                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            maxItemsInEachRow = 2,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ProgressMetricTile(
                                icon = Icons.Rounded.LocalFireDepartment,
                                label = "Racha actual",
                                value = "${summary.currentStreakDays} días",
                                subtitle = "Mejor: ${summary.bestStreakDays} días",
                                modifier = Modifier
                                    .weight(1f)
                                    .widthIn(min = 145.dp)
                            )
                            ProgressMetricTile(
                                icon = Icons.Rounded.Schedule,
                                label = "Tiempo total",
                                value = formatDurationShort(summary.totalStudySeconds),
                                subtitle = "Hoy: ${formatDurationShort(summary.todayStudySeconds)}",
                                modifier = Modifier
                                    .weight(1f)
                                    .widthIn(min = 145.dp)
                            )
                            ProgressMetricTile(
                                icon = Icons.Rounded.School,
                                label = "Interacciones",
                                value = "${summary.totalMessages + summary.totalVoiceTurns}",
                                subtitle = "${summary.totalMessages} chats · ${summary.totalVoiceTurns} voz · ${summary.totalDiagrams} esquemas",
                                modifier = Modifier
                                    .weight(1f)
                                    .widthIn(min = 145.dp)
                            )
                            ProgressMetricTile(
                                icon = Icons.Rounded.EmojiEvents,
                                label = "Logros",
                                value = "$unlockedCount / ${summary.badges.size}",
                                subtitle = "${summary.activeDaysCount} días activos",
                                modifier = Modifier
                                    .weight(1f)
                                    .widthIn(min = 145.dp)
                            )
                        }
                    }

                    // 1b. Customizable Monthly & Yearly Streak Calendar
                    item {
                        ProgressCalendarCard(
                            dayStatsByDate = summary.dayStatsByDate,
                            currentStreakDays = summary.currentStreakDays,
                            bestStreakDays = summary.bestStreakDays,
                            cellShape = calendarCellShape,
                            colorTheme = calendarColorTheme,
                            detailMode = calendarDetailMode,
                            reduceMotion = reduceMotion,
                            onChangeCellShape = onChangeCalendarCellShape,
                            onChangeColorTheme = onChangeCalendarColorTheme,
                            onChangeDetailMode = onChangeCalendarDetailMode
                        )
                    }

                    // 2. Bar Chart: Time Dedicated per Subject
                    item {
                        SoftReliefSurface(
                            shape = RoundedCornerShape(24.dp),
                            elevation = 4.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Tiempo dedicado por materia",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Toca una barra para ver los minutos exactos y tu porcentaje en cada área.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                SubjectTimeBarChart(
                                    slices = summary.subjectSlices,
                                    reduceMotion = reduceMotion
                                )
                            }
                        }
                    }

                    // 3. Area Chart: Weekly Consistency (Last 7 Days)
                    item {
                        SoftReliefSurface(
                            shape = RoundedCornerShape(24.dp),
                            elevation = 4.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Constancia semanal (últimos 7 días)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Mantén sesiones cortas cada día para fortalecer tu hábito de estudio.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                WeeklyConsistencyAreaChart(
                                    days = summary.last7Days,
                                    reduceMotion = reduceMotion
                                )
                            }
                        }
                    }

                    // 4. Donut Chart: Balance across subjects
                    item {
                        SoftReliefSurface(
                            shape = RoundedCornerShape(24.dp),
                            elevation = 3.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Balance entre áreas",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                SubjectDistributionDonutChart(
                                    slices = summary.subjectSlices,
                                    totalSeconds = summary.totalStudySeconds,
                                    reduceMotion = reduceMotion
                                )
                            }
                        }
                    }

                    // 5. Rechargeable Quota Status Summary (5h / Daily / Weekly)
                    // 5. Central Usage Statistics Card (6h unified quota & Lite/Auto/Deep cooldowns)
                    item {
                        UsageStatisticsCard(
                            todayUsage = todayUsage,
                            reduceMotion = reduceMotion,
                            showDailyWeeklyTotals = true
                        )
                    }

                    // 6. Unlockable Achievements Section
                    item {
                        Text(
                            text = "Insignias y logros ($unlockedCount/${summary.badges.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            maxItemsInEachRow = 2,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            summary.badges.forEach { badge ->
                                AchievementBadgeCard(
                                    badge = badge,
                                    modifier = Modifier
                                        .weight(1f)
                                        .widthIn(min = 152.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top & Bottom Progressive Blur Scrims + Floating M3 Expressive Header Pill
        ProgressiveBlurScrim(
            isTop = true,
            height = 92.dp,
            modifier = Modifier.align(Alignment.TopCenter)
        )
        ProgressiveBlurScrim(
            isTop = false,
            height = 48.dp,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
        ExpressiveFloatingPillBar(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = {
                            haptics.tap()
                            onOpenDrawer()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("progress_open_drawer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "Abrir menú lateral"
                        )
                    }
                    NoviqHighlightedTitle(
                        title = "Logros y Progreso",
                        subtitle = "Constancia por materia y estadísticas de uso."
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgressMetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    SoftReliefSurface(
        shape = RoundedCornerShape(20.dp),
        elevation = 3.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AchievementBadgeCard(
    badge: AchievementBadge,
    modifier: Modifier = Modifier
) {
    val bg = if (badge.unlocked) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bg,
        border = if (badge.unlocked) {
            BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
        } else {
            null
        },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (badge.unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = if (badge.unlocked) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = if (badge.unlocked) "Logrado" else badge.progressLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (badge.unlocked) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            Text(
                text = badge.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = badge.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            LinearProgressIndicator(
                progress = { badge.progressRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
            )
        }
    }
}
