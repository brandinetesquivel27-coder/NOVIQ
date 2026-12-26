package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.haptics.LocalNoviqHaptics
import com.example.data.model.DailyUsage
import com.example.data.model.QuotaUsageMode
import kotlinx.coroutines.delay

@Composable
fun QuotaStatusPill(
    label: String,
    usedPercent: Int,
    isWarning: Boolean,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptics = LocalNoviqHaptics.current
    val clampedPercent = usedPercent.coerceIn(0, 100)
    val animatedFill by animateFloatAsState(
        targetValue = clampedPercent / 100f,
        animationSpec = tween(durationMillis = 480),
        label = "quota_pill_mini_fill"
    )
    val containerColor = if (isWarning) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.88f)
    }
    val contentColor = if (isWarning) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    val fillColor = if (isWarning) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .then(
                if (onClick != null) {
                    Modifier.clickable {
                        haptics.tap()
                        onClick()
                    }
                } else {
                    Modifier
                }
            )
            .testTag("quota_status_pill"),
        shape = RoundedCornerShape(50),
        color = containerColor,
        contentColor = contentColor
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (isWarning) Icons.Rounded.HourglassTop else Icons.Rounded.Bolt,
                    contentDescription = "Estadísticas de uso",
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = "$label · $clampedPercent%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .width(54.dp)
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(contentColor.copy(alpha = 0.18f))
                    .testTag("quota_pill_mini_bar")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFill.coerceIn(0.03f, 1f))
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(fillColor)
                )
            }
        }
    }
}

/**
 * Central 'Usage Statistics' component displaying an expressive dynamic wavy progress bar
 * tracking the combined 6-hour daily quota (1%–100%), with live cooldown timers and
 * availability indicators for Lite, Automatic, and Deep reasoning modes.
 */
@Composable
fun UsageStatisticsCard(
    todayUsage: DailyUsage,
    activeMode: QuotaUsageMode = QuotaUsageMode.FAST,
    compact: Boolean = false,
    reduceMotion: Boolean = false,
    showDailyWeeklyTotals: Boolean = false,
    modifier: Modifier = Modifier
) {
    var nowMillis by remember(todayUsage) { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(todayUsage) {
        while (true) {
            delay(15_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val usedPct = todayUsage.displayedUsedPercent(nowMillis)
    val remainingPct = todayUsage.displayedRemainingPercent(nowMillis)
    val isWarning = usedPct >= 85 || !todayUsage.isModeAvailable(activeMode, nowMillis)
    val inRecharge = todayUsage.isInRechargePhase(nowMillis)

    SoftReliefSurface(
        shape = RoundedCornerShape(if (compact) 18.dp else 24.dp),
        elevation = if (compact) 3.dp else 5.dp,
        showTexture = !compact,
        modifier = modifier
            .fillMaxWidth()
            .testTag("usage_statistics_card")
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (compact) 14.dp else 18.dp,
                vertical = if (compact) 12.dp else 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
        ) {
            // Header row: Title + animated percentage pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isWarning) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        modifier = Modifier.size(if (compact) 28.dp else 34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (inRecharge) Icons.Rounded.HourglassTop else Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = if (isWarning) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                },
                                modifier = Modifier.size(if (compact) 16.dp else 18.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Estadísticas de uso",
                            style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Cuota combinada · Ventana de 6 horas",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isWarning) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    }
                ) {
                    AnimatedContent(
                        targetState = usedPct,
                        transitionSpec = {
                            if (reduceMotion) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                            }
                        },
                        label = "usage_percent_badge"
                    ) { pct ->
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isWarning) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                                .testTag("usage_statistics_percent_badge")
                        )
                    }
                }
            }

            // Dynamic M3 Expressive Wavy Progress Bar (1% - 100%)
            ExpressiveWavyLinearProgressBar(
                progress = (usedPct / 100f).coerceIn(0f, 1f),
                isWarning = isWarning,
                animateWave = !reduceMotion && usedPct in 1..99,
                reduceMotion = reduceMotion,
                height = if (compact) 12.dp else 16.dp,
                modifier = Modifier.testTag("unified_quota_progress_bar")
            )

            // Combined 6h countdown + remaining capacity
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = todayUsage.formatWindowCountdown(nowMillis),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "$remainingPct% disponible",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (!compact) {
                // Specific cooldown logic cards for Lite, Automatic, and Deep reasoning modes
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Disponibilidad y enfriamiento por modo",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    ReasoningModeCooldownRow(
                        title = "Rápido (Chat y Voz)",
                        subtitle = "Respuesta inmediata · -${QuotaUsageMode.FAST.costPercent}% por turno",
                        rechargeLabel = "1 h 15 min",
                        icon = Icons.Rounded.Speed,
                        mode = QuotaUsageMode.FAST,
                        isSelectedMode = activeMode == QuotaUsageMode.FAST || activeMode == QuotaUsageMode.VOICE,
                        todayUsage = todayUsage,
                        nowMillis = nowMillis,
                        reduceMotion = reduceMotion
                    )
                    ReasoningModeCooldownRow(
                        title = "Automático",
                        subtitle = "Balance inteligente · -${QuotaUsageMode.AUTO.costPercent}% por turno",
                        rechargeLabel = "1 h 40 min",
                        icon = Icons.Rounded.AutoAwesome,
                        mode = QuotaUsageMode.AUTO,
                        isSelectedMode = activeMode == QuotaUsageMode.AUTO,
                        todayUsage = todayUsage,
                        nowMillis = nowMillis,
                        reduceMotion = reduceMotion
                    )
                    ReasoningModeCooldownRow(
                        title = "Profundo",
                        subtitle = "Análisis avanzado paso a paso · -${QuotaUsageMode.DEEP.costPercent}% por turno",
                        rechargeLabel = "2 h 45 min",
                        icon = Icons.Rounded.Psychology,
                        mode = QuotaUsageMode.DEEP,
                        isSelectedMode = activeMode == QuotaUsageMode.DEEP,
                        todayUsage = todayUsage,
                        nowMillis = nowMillis,
                        reduceMotion = reduceMotion
                    )
                }
            }

            if (showDailyWeeklyTotals) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactEnergySummaryTile(
                        label = "Energía diaria",
                        used = todayUsage.dailyUsedPercent.toInt(),
                        limit = todayUsage.dailyLimitPercent.toInt(),
                        modifier = Modifier.weight(1f)
                    )
                    CompactEnergySummaryTile(
                        label = "Energía semanal",
                        used = todayUsage.weeklyUsedPercent.toInt(),
                        limit = todayUsage.weeklyLimitPercent.toInt(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ReasoningModeCooldownRow(
    title: String,
    subtitle: String,
    rechargeLabel: String,
    icon: ImageVector,
    mode: QuotaUsageMode,
    isSelectedMode: Boolean,
    todayUsage: DailyUsage,
    nowMillis: Long,
    reduceMotion: Boolean
) {
    val available = todayUsage.isModeAvailable(mode, nowMillis)
    val remainingMs = todayUsage.remainingRechargeMillisFor(mode, nowMillis)
    val cooldownProgress = if (available || remainingMs <= 0L) {
        1f
    } else {
        (1f - remainingMs.toFloat() / mode.rechargeMillis.toFloat()).coerceIn(0.05f, 1f)
    }
    val animatedCooldown by animateFloatAsState(
        targetValue = cooldownProgress,
        animationSpec = if (reduceMotion) tween(0) else ExpressiveMotion.spatialDefault(),
        label = "cooldown_progress_${mode.name}"
    )

    val containerColor = when {
        !available -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
        isSelectedMode -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.82f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.60f)
    }
    val contentColor = when {
        !available -> MaterialTheme.colorScheme.onErrorContainer
        isSelectedMode -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = if (isSelectedMode && available) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("usage_mode_row_${mode.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (available) MaterialTheme.colorScheme.primary else contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (available) {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    } else {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (available) Icons.Rounded.CheckCircle else Icons.Rounded.HourglassTop,
                            contentDescription = null,
                            tint = if (available) MaterialTheme.colorScheme.primary else contentColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (available) {
                                "Recarga $rechargeLabel"
                            } else {
                                todayUsage.formatDurationShort(remainingMs)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = contentColor
                        )
                    }
                }
            }

            if (!available && remainingMs > 0L) {
                LinearProgressIndicator(
                    progress = { animatedCooldown },
                    strokeCap = StrokeCap.Round,
                    color = MaterialTheme.colorScheme.error,
                    trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                )
            }
        }
    }
}

@Composable
private fun CompactEnergySummaryTile(
    label: String,
    used: Int,
    limit: Int,
    modifier: Modifier = Modifier
) {
    val safeLimit = limit.coerceAtLeast(1)
    val ratio = (used.toFloat() / safeLimit.toFloat()).coerceIn(0f, 1f)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "$used% / $limit%",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            LinearProgressIndicator(
                progress = { ratio },
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
            )
        }
    }
}

/**
 * Compatibility wrapper preserving existing call sites and Robolectric tags while
 * delegating directly to the central M3 Expressive [UsageStatisticsCard].
 */
@Composable
fun UnifiedQuotaPercentageBar(
    todayUsage: DailyUsage,
    activeMode: QuotaUsageMode = QuotaUsageMode.FAST,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    UsageStatisticsCard(
        todayUsage = todayUsage,
        activeMode = activeMode,
        compact = compact,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsageStatisticsSheet(
    todayUsage: DailyUsage,
    activeMode: QuotaUsageMode,
    reduceMotion: Boolean,
    onDismiss: () -> Unit
) {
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NoviqHighlightedTitle(
                title = "Centro de Uso Noviq",
                subtitle = "Ciclo combinado de 6 horas y tiempos de recarga."
            )
            UsageStatisticsCard(
                todayUsage = todayUsage,
                activeMode = activeMode,
                compact = false,
                reduceMotion = reduceMotion,
                showDailyWeeklyTotals = true
            )
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
fun QuotaLimitBanner(
    message: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.90f)
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.HourglassTop,
                contentDescription = "Recarga de cuota en curso",
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(22.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Recarga de energía Noviq",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        }
    }
}
