package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.audio.NoviqRingtonePlayer
import com.example.core.audio.NoviqRingtoneStorage
import com.example.core.audio.NoviqRingtoneTrack
import com.example.core.audio.NoviqRingtonesCatalog
import com.example.core.audio.RingtonePlaybackState
import com.example.core.haptics.LocalNoviqHaptics
import com.example.ui.components.SoftReliefSurface
import com.example.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SettingsRingtonesSheet(
    reduceMotion: Boolean,
    viewModel: SettingsViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalNoviqHaptics.current

    val player = remember(context) { NoviqRingtonePlayer(context, scope) }
    val playbackState by player.state.collectAsStateWithLifecycle()

    DisposableEffect(player) {
        onDispose { player.release() }
    }

    var downloadedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var downloadingId by remember { mutableStateOf<String?>(null) }
    var downloadFeedback by remember { mutableStateOf<String?>(null) }

    fun triggerDownload(track: NoviqRingtoneTrack) {
        if (downloadingId != null) return
        haptics.tap()
        downloadingId = track.id
        scope.launch {
            val res = NoviqRingtoneStorage.saveRingtoneToDevice(context, track)
            downloadingId = null
            res.fold(
                onSuccess = { msg ->
                    downloadedIds = downloadedIds + track.id
                    downloadFeedback = msg
                    viewModel.postNotice(msg)
                    haptics.confirm()
                },
                onFailure = { err ->
                    val errMsg = err.localizedMessage ?: "No se pudo guardar ${track.title}."
                    downloadFeedback = errMsg
                    viewModel.postNotice(errMsg)
                }
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag("ringtones_sheet_container"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Tonos de Noviq",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "10 tonos listos para escuchar y guardar en tu dispositivo",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${NoviqRingtonesCatalog.tracks.size} pistas",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = downloadFeedback != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = downloadFeedback.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Dynamic Color-Adaptive Media Player (activates immediately when listening)
        AnimatedVisibility(
            visible = playbackState.activeTrack != null,
            enter = fadeIn(tween(260)) + expandVertically(tween(280)),
            exit = fadeOut(tween(180)) + shrinkVertically(tween(200))
        ) {
            playbackState.activeTrack?.let { active ->
                NoviqRingtoneMediaPlayerCard(
                    track = active,
                    playbackState = playbackState,
                    isDownloading = downloadingId == active.id,
                    isDownloaded = downloadedIds.contains(active.id),
                    reduceMotion = reduceMotion,
                    onTogglePlayPause = {
                        haptics.tap()
                        player.togglePlayPause()
                    },
                    onSeekFraction = { player.seekToFraction(it) },
                    onNext = {
                        haptics.tap()
                        player.playNext()
                    },
                    onPrevious = {
                        haptics.tap()
                        player.playPrevious()
                    },
                    onDownload = { triggerDownload(active) }
                )
            }
        }

        // 10 Ringtone Rows
        NoviqRingtonesCatalog.tracks.forEachIndexed { index, track ->
            val isActive = playbackState.activeTrack?.id == track.id
            val isTrackPlaying = isActive && playbackState.isPlaying
            val primaryWaveColor = track.waveColors.first()
            val isDownloaded = downloadedIds.contains(track.id)
            val isDownloading = downloadingId == track.id

            val borderColor by animateColorAsState(
                targetValue = if (isActive) primaryWaveColor.copy(alpha = 0.85f)
                else if (track.isStarTrack) primaryWaveColor.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                animationSpec = tween(250),
                label = "track_border_${track.id}"
            )

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isActive) {
                    primaryWaveColor.copy(alpha = 0.14f)
                } else if (track.isStarTrack) {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                },
                border = BorderStroke(if (isActive) 1.5.dp else 1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable {
                        haptics.tap()
                        player.playOrToggle(track)
                    }
                    .testTag("ringtone_item_${track.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RingtoneCoverArt(
                        track = track,
                        size = 54.dp,
                        isPlaying = isTrackPlaying,
                        reduceMotion = reduceMotion
                    )

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${index + 1}. ${track.title}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (track.isStarTrack) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = primaryWaveColor.copy(alpha = 0.22f),
                                    border = BorderStroke(0.8.dp, primaryWaveColor.copy(alpha = 0.65f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = primaryWaveColor,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = "Pista estrella",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryWaveColor
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = "${track.author} · ${track.durationHintLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isActive) primaryWaveColor else MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = track.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FilledTonalIconButton(
                        onClick = {
                            haptics.tap()
                            player.playOrToggle(track)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("ringtone_play_${track.id}")
                    ) {
                        Icon(
                            imageVector = if (isTrackPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isTrackPlaying) "Pausar ${track.title}" else "Reproducir ${track.title}",
                            tint = primaryWaveColor
                        )
                    }

                    IconButton(
                        onClick = { triggerDownload(track) },
                        enabled = !isDownloading,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("ringtone_download_${track.id}")
                    ) {
                        if (isDownloading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = primaryWaveColor
                            )
                        } else {
                            Icon(
                                imageVector = if (isDownloaded) Icons.Rounded.CheckCircle else Icons.Rounded.Download,
                                contentDescription = "Descargar ${track.title}",
                                tint = if (isDownloaded) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun NoviqRingtoneMediaPlayerCard(
    track: NoviqRingtoneTrack,
    playbackState: RingtonePlaybackState,
    isDownloading: Boolean,
    isDownloaded: Boolean,
    reduceMotion: Boolean,
    onTogglePlayPause: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onDownload: () -> Unit
) {
    val accent1 by animateColorAsState(
        targetValue = track.waveColors.getOrElse(0) { Color(0xFF38BDF8) },
        animationSpec = tween(380),
        label = "player_accent_1"
    )
    val accent2 by animateColorAsState(
        targetValue = track.waveColors.getOrElse(1) { Color(0xFF818CF8) },
        animationSpec = tween(380),
        label = "player_accent_2"
    )
    val accent3 by animateColorAsState(
        targetValue = track.waveColors.getOrElse(2) { accent1 },
        animationSpec = tween(380),
        label = "player_accent_3"
    )

    val phase = if (reduceMotion || !playbackState.isPlaying) {
        0.25f
    } else {
        val inf = rememberInfiniteTransition(label = "ringtone_wave_player")
        val p by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1700, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        )
        p
    }

    val animatedProgress by animateFloatAsState(
        targetValue = playbackState.progressFraction,
        animationSpec = tween(60, easing = LinearEasing),
        label = "scrubber_progress"
    )

    SoftReliefSurface(
        shape = RoundedCornerShape(24.dp),
        elevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ringtone_media_player")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            accent1.copy(alpha = 0.22f),
                            accent2.copy(alpha = 0.16f),
                            accent3.copy(alpha = 0.12f)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Header Row: Cover + Title/Author + Live badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    RingtoneCoverArt(
                        track = track,
                        size = 66.dp,
                        isPlaying = playbackState.isPlaying,
                        reduceMotion = reduceMotion
                    )

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = accent1,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (playbackState.isPlaying) "Reproduciendo ahora" else "En pausa",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent1
                            )
                        }
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.author,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Color-Adaptive Sound Wave Visualizer
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("ringtone_color_waves")
                ) {
                    val w = size.width
                    val h = size.height
                    val centerY = h / 2f
                    val energy = if (playbackState.isPlaying) 1f else 0.18f

                    // Soft radial glow behind waveform
                    drawRect(
                        brush = Brush.horizontalGradient(
                            listOf(
                                accent1.copy(alpha = 0.12f * energy),
                                accent2.copy(alpha = 0.18f * energy),
                                accent3.copy(alpha = 0.12f * energy)
                            )
                        ),
                        size = size
                    )

                    // Adaptive equalizer bars
                    val barCount = 32
                    val step = w / barCount
                    val barWidth = (step * 0.44f).coerceAtLeast(3f)
                    for (i in 0 until barCount) {
                        val norm = i.toFloat() / barCount.toFloat()
                        val mod = abs(sin((norm * 4.5f + phase * 2f) * PI).toFloat()) *
                            (0.55f + 0.45f * cos((norm * 2.2f - phase) * PI).toFloat())
                        val barH = (h * (0.14f + 0.68f * mod * energy)).coerceIn(4f, h * 0.88f)
                        val x = i * step + (step - barWidth) / 2f
                        val barColor = when (i % 3) {
                            0 -> accent1
                            1 -> accent2
                            else -> accent3
                        }
                        drawRoundRect(
                            color = barColor.copy(alpha = if (playbackState.isPlaying) 0.55f else 0.25f),
                            topLeft = Offset(x, centerY - barH / 2f),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                        )
                    }

                    // Intertwined harmonic neon waves adapting to track cover colors
                    val waveSpecs = listOf(
                        Triple(accent1, 0.34f, 0f),
                        Triple(accent2, 0.28f, 1.9f),
                        Triple(accent3, 0.22f, 3.6f)
                    )
                    waveSpecs.forEachIndexed { idx, (color, ampRatio, offsetPhase) ->
                        val path = Path()
                        val points = 72
                        for (p in 0..points) {
                            val t = p.toFloat() / points.toFloat()
                            val x = t * w
                            val envelope = sin(t * PI).toFloat()
                            val y = centerY + sin((t * (2.6f + idx * 0.7f) + phase * 2f) * PI + offsetPhase).toFloat() *
                                (h * ampRatio * energy * envelope)
                            if (p == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(
                            path = path,
                            color = color.copy(alpha = if (playbackState.isPlaying) 0.92f else 0.45f),
                            style = Stroke(width = (2.4f - idx * 0.4f).dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                // Animated M3 Expressive Wavy Scrubber Slider + Timestamps
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    WavyAnimatedProgressSlider(
                        progress = animatedProgress,
                        isPlaying = playbackState.isPlaying,
                        phase = phase,
                        primaryColor = accent1,
                        secondaryColor = accent2,
                        onSeekFraction = onSeekFraction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(30.dp)
                            .testTag("ringtone_wavy_slider")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatMillisLabel(playbackState.positionMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatMillisLabel(playbackState.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Controls Row: Prev | Play/Pause | Next + Download CTA
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = onPrevious,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Tono anterior")
                        }

                        Surface(
                            shape = CircleShape,
                            color = accent1,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onTogglePlayPause)
                                .testTag("ringtone_player_play_pause")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (playbackState.isPlaying) "Pausar" else "Reproducir",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onNext,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Siguiente tono")
                        }
                    }

                    Button(
                        onClick = onDownload,
                        enabled = !isDownloading,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent2,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.testTag("ringtone_player_download")
                    ) {
                        if (isDownloading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Icon(
                                imageVector = if (isDownloaded) Icons.Rounded.CheckCircle else Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isDownloaded) "Descargado" else "Descargar",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WavyAnimatedProgressSlider(
    progress: Float,
    isPlaying: Boolean,
    phase: Float,
    primaryColor: Color,
    secondaryColor: Color,
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeAmpPx by animateFloatAsState(
        targetValue = if (isPlaying) 4.2f else 0.8f,
        animationSpec = tween(280, easing = FastOutSlowInEasing),
        label = "wavy_amp"
    )

    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    onSeekFraction(frac)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val frac = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    onSeekFraction(frac)
                }
            }
    ) {
        val w = size.width
        val cy = size.height / 2f
        val pad = 8.dp.toPx()
        val usableW = (w - pad * 2f).coerceAtLeast(1f)
        val clamped = progress.coerceIn(0f, 1f)
        val thumbX = pad + usableW * clamped

        // Remaining track (clean straight rounded track)
        drawLine(
            color = secondaryColor.copy(alpha = 0.25f),
            start = Offset(thumbX, cy),
            end = Offset(w - pad, cy),
            strokeWidth = 3.5.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Elapsed track (M3 Expressive animated wavy squiggle)
        if (thumbX > pad + 2f) {
            val path = Path()
            val span = thumbX - pad
            val steps = (span / 3f).toInt().coerceIn(12, 120)
            for (i in 0..steps) {
                val frac = i.toFloat() / steps.toFloat()
                val x = pad + span * frac
                val waveOffset = sin(((x / 22.dp.toPx()) - phase * 2f) * PI).toFloat() * activeAmpPx.dp.toPx() * 0.45f
                val y = cy + waveOffset
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                brush = Brush.horizontalGradient(listOf(primaryColor, secondaryColor)),
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Glowing thumb handle
        drawCircle(
            color = primaryColor.copy(alpha = 0.28f),
            radius = 10.dp.toPx(),
            center = Offset(thumbX, cy)
        )
        drawCircle(
            color = Color.White,
            radius = 6.5.dp.toPx(),
            center = Offset(thumbX, cy)
        )
        drawCircle(
            color = primaryColor,
            radius = 4.5.dp.toPx(),
            center = Offset(thumbX, cy)
        )
    }
}

@Composable
fun RingtoneCoverArt(
    track: NoviqRingtoneTrack,
    size: Dp,
    isPlaying: Boolean,
    reduceMotion: Boolean
) {
    val c1 = track.waveColors.getOrElse(0) { Color(0xFF38BDF8) }
    val c2 = track.waveColors.getOrElse(1) { Color(0xFF818CF8) }
    val c3 = track.waveColors.getOrElse(2) { Color(0xFFC084FC) }

    val pulse = if (reduceMotion || !isPlaying) {
        1f
    } else {
        val inf = rememberInfiniteTransition(label = "cover_pulse_${track.id}")
        val v by inf.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(750, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "cover_scale"
        )
        v
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (track.coverResId != null) {
            Image(
                painter = painterResource(id = track.coverResId),
                contentDescription = "Portada de ${track.title} por ${track.author}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(c1, c2, c3.copy(alpha = 0.85f)),
                        start = Offset.Zero,
                        end = Offset(this.size.width, this.size.height)
                    )
                )
                val cx = this.size.width / 2f
                val cy = this.size.height / 2f
                val r = this.size.minDimension * 0.34f * pulse
                // Stylized concentric sonic vinyl / orb rings
                drawCircle(
                    color = Color.White.copy(alpha = 0.22f),
                    radius = r * 1.18f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.8.dp.toPx())
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.35f),
                    radius = r * 0.72f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color(0xFF090D18).copy(alpha = 0.85f),
                    radius = r * 0.28f,
                    center = Offset(cx, cy)
                )
                // Seed-specific subtle diagonal beam
                val angle = (track.coverSeed * 37) % 180
                val rad = angle * (PI / 180.0)
                drawLine(
                    color = Color.White.copy(alpha = 0.32f),
                    start = Offset(cx - (cos(rad) * r).toFloat(), cy - (sin(rad) * r).toFloat()),
                    end = Offset(cx + (cos(rad) * r).toFloat(), cy + (sin(rad) * r).toFloat()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

private fun formatMillisLabel(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    return "%d:%02d".format(mins, secs)
}
