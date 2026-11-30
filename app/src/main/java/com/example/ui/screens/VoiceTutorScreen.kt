package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.audio.NoviqAudioFeedback
import com.example.core.haptics.LocalNoviqHaptics
import com.example.data.model.MessageSender
import com.example.data.model.QuotaUsageMode
import com.example.data.model.SubjectArea
import com.example.data.repository.VoiceProfile
import com.example.ui.components.QuotaLimitBanner
import com.example.ui.components.QuotaStatusPill
import com.example.ui.components.WaterDropRippleIndicator
import com.example.ui.viewmodel.VoiceViewModel
import com.example.voice.VoiceCallState
import com.example.voice.VoiceTutorController

@Composable
fun VoiceTutorScreen(
    viewModel: VoiceViewModel,
    voiceSpeechRate: Float,
    voiceProfile: VoiceProfile = VoiceProfile.SERENA,
    voiceName: String = "",
    reduceMotion: Boolean,
    responseRippleSoundEnabled: Boolean = false,
    onOpenDrawer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalNoviqHaptics.current

    val callState by viewModel.callState.collectAsStateWithLifecycle()
    val selectedSubject by viewModel.selectedSubject.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val turns by viewModel.turns.collectAsStateWithLifecycle()
    val amplitude by viewModel.amplitude.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val todayUsage by viewModel.todayUsage.collectAsStateWithLifecycle()

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var fallbackText by remember { mutableStateOf("") }

    val voiceController = remember(context) {
        lateinit var controller: VoiceTutorController
        controller = VoiceTutorController(
            context = context,
            onPartialTranscript = { viewModel.onPartialTranscript(it) },
            onFinalTranscript = { finalText ->
                viewModel.processSpokenPrompt(finalText) { reply ->
                    controller.speak(reply)
                }
            },
            onListeningStateChanged = { listening ->
                if (listening) viewModel.onListeningStarted() else viewModel.onListeningStopped()
            },
            onAmplitudeChanged = { viewModel.onAmplitudeChanged(it) },
            onSpeakingStarted = { viewModel.onSpeakingStarted() },
            onSpeakingFinished = { viewModel.onSpeakingFinished() },
            onSpeechError = { msg -> viewModel.onSpeechError(msg) }
        )
        controller
    }

    LaunchedEffect(voiceSpeechRate, voiceProfile, voiceName) {
        voiceController.setVoiceConfig(
            rate = voiceSpeechRate,
            pitch = voiceProfile.pitch,
            voiceName = voiceName
        )
    }

    DisposableEffect(voiceController) {
        onDispose {
            voiceController.release()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) {
            if (viewModel.checkVoiceLimitBeforeListening()) {
                voiceController.startListening()
            }
        } else {
            viewModel.onSpeechError("Necesitamos acceso al micrófono para conversar por voz. También puedes escribir abajo si lo prefieres.")
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(turns.size) {
        if (turns.isNotEmpty()) {
            listState.animateScrollToItem(turns.size - 1)
        }
    }

    val effectiveState = if (!todayUsage.isModeAvailable(QuotaUsageMode.VOICE)) {
        VoiceCallState.LIMIT_REACHED
    } else {
        callState
    }

    LaunchedEffect(effectiveState, responseRippleSoundEnabled) {
        if (effectiveState == VoiceCallState.SPEAKING && responseRippleSoundEnabled) {
            NoviqAudioFeedback.playGentleWaterDropChime()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header with Hamburger Menu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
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
                            .testTag("voice_open_drawer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "Abrir menú lateral"
                        )
                    }
                    Column {
                        Text(
                            text = "Voz en vivo",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${voiceProfile.label} · ${todayUsage.recommendedVoiceTier.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val usedPct = todayUsage.displayedUsedPercent()
                QuotaStatusPill(
                    label = "Uso",
                    usedPercent = usedPct,
                    isWarning = usedPct >= 85 || !todayUsage.isModeAvailable(QuotaUsageMode.VOICE)
                )
            }

            // Subject Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SubjectArea.entries.forEach { subject ->
                    val selected = selectedSubject == subject
                    val chipScale by animateFloatAsState(
                        targetValue = if (selected && !reduceMotion) 1.04f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "voice_subject_chip_scale"
                    )
                    FilterChip(
                        selected = selected,
                        onClick = {
                            haptics.tap()
                            viewModel.selectSubject(subject)
                        },
                        label = { Text(subject.displayName, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.scale(chipScale)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Voice Orb & State Indicator
            VoiceStudyOrb(
                callState = effectiveState,
                amplitude = amplitude,
                reduceMotion = reduceMotion
            )

            Spacer(modifier = Modifier.height(8.dp))

            val stateContainerColor by animateColorAsState(
                targetValue = when (effectiveState) {
                    VoiceCallState.LISTENING -> MaterialTheme.colorScheme.primaryContainer
                    VoiceCallState.THINKING -> MaterialTheme.colorScheme.secondaryContainer
                    VoiceCallState.SPEAKING -> MaterialTheme.colorScheme.tertiaryContainer
                    VoiceCallState.LIMIT_REACHED -> MaterialTheme.colorScheme.errorContainer
                    VoiceCallState.ERROR -> MaterialTheme.colorScheme.errorContainer
                    VoiceCallState.IDLE -> MaterialTheme.colorScheme.surfaceVariant
                },
                animationSpec = if (reduceMotion) tween(0) else tween(260),
                label = "voice_state_container"
            )
            val stateContentColor by animateColorAsState(
                targetValue = when (effectiveState) {
                    VoiceCallState.LISTENING -> MaterialTheme.colorScheme.onPrimaryContainer
                    VoiceCallState.THINKING -> MaterialTheme.colorScheme.onSecondaryContainer
                    VoiceCallState.SPEAKING -> MaterialTheme.colorScheme.onTertiaryContainer
                    VoiceCallState.LIMIT_REACHED,
                    VoiceCallState.ERROR -> MaterialTheme.colorScheme.onErrorContainer
                    VoiceCallState.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = if (reduceMotion) tween(0) else tween(260),
                label = "voice_state_content"
            )

            Surface(
                shape = RoundedCornerShape(50),
                color = stateContainerColor,
                contentColor = stateContentColor
            ) {
                AnimatedContent(
                    targetState = effectiveState.label,
                    transitionSpec = {
                        if (reduceMotion) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else {
                            fadeIn(tween(180)) togetherWith fadeOut(tween(150))
                        }
                    },
                    label = "voice_state_label"
                ) { stateLabel ->
                    Text(
                        text = stateLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 7.dp)
                            .testTag("voice_state_badge")
                    )
                }
            }

            if (partialTranscript.isNotBlank()) {
                Text(
                    text = "“$partialTranscript”",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp, start = 16.dp, end = 16.dp)
                )
            }

            AnimatedVisibility(
                visible = effectiveState == VoiceCallState.LIMIT_REACHED || statusMessage != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column {
                    if (effectiveState == VoiceCallState.LIMIT_REACHED) {
                        Spacer(modifier = Modifier.height(10.dp))
                        QuotaLimitBanner(
                            message = statusMessage ?: todayUsage.friendlyVoiceLimitMessage()
                        )
                    } else if (statusMessage != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = statusMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            // Transcript History
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                if (turns.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Toca el micrófono para preguntarle en voz alta a Noviq sobre ${selectedSubject.displayName}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(turns) { turn ->
                            val isUser = turn.sender == MessageSender.USER
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isUser) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                    } else {
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = if (isUser) "Tu voz" else "Noviq",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = turn.text,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Optional typed turn fallback if speech recognizer isn't available on emulator
            if (!voiceController.isRecognitionAvailable && effectiveState != VoiceCallState.LIMIT_REACHED) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = fallbackText,
                        onValueChange = { fallbackText = it },
                        placeholder = { Text("Simular turno de voz…", style = MaterialTheme.typography.bodySmall) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val prompt = fallbackText.trim()
                            if (prompt.isNotBlank()) {
                                fallbackText = ""
                                viewModel.processSpokenPrompt(prompt) { reply ->
                                    voiceController.speak(reply)
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Enviar turno de voz"
                        )
                    }
                }
            }

            // Call Control Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = {
                        haptics.tap()
                        voiceController.stopSpeaking()
                        viewModel.onSpeakingFinished()
                    },
                    enabled = effectiveState == VoiceCallState.SPEAKING,
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("voice_mute_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeOff,
                        contentDescription = "Silenciar voz de Noviq"
                    )
                }

                // Main Talk / Stop Mic Button
                val micScale by animateFloatAsState(
                    targetValue = if (effectiveState == VoiceCallState.LISTENING && !reduceMotion) 1.08f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "voice_mic_scale"
                )
                val micContainerColor by animateColorAsState(
                    targetValue = when (effectiveState) {
                        VoiceCallState.LISTENING -> MaterialTheme.colorScheme.error
                        VoiceCallState.LIMIT_REACHED -> MaterialTheme.colorScheme.surfaceVariant
                        else -> MaterialTheme.colorScheme.primary
                    },
                    animationSpec = if (reduceMotion) tween(0) else tween(240),
                    label = "voice_mic_color"
                )
                Surface(
                    shape = CircleShape,
                    color = micContainerColor,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .size(72.dp)
                        .scale(micScale)
                ) {
                    IconButton(
                        onClick = {
                            haptics.confirm()
                            when (effectiveState) {
                                VoiceCallState.LISTENING -> {
                                    voiceController.stopListening()
                                }
                                VoiceCallState.SPEAKING -> {
                                    voiceController.stopSpeaking()
                                    if (viewModel.checkVoiceLimitBeforeListening()) {
                                        voiceController.startListening()
                                    }
                                }
                                VoiceCallState.THINKING,
                                VoiceCallState.LIMIT_REACHED -> Unit
                                else -> {
                                    if (!hasAudioPermission) {
                                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    } else if (viewModel.checkVoiceLimitBeforeListening()) {
                                        voiceController.startListening()
                                    }
                                }
                            }
                        },
                        enabled = effectiveState != VoiceCallState.THINKING &&
                            effectiveState != VoiceCallState.LIMIT_REACHED,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("voice_mic_button")
                    ) {
                        Icon(
                            imageVector = if (effectiveState == VoiceCallState.LISTENING) {
                                Icons.Rounded.Stop
                            } else {
                                Icons.Rounded.Mic
                            },
                            contentDescription = if (effectiveState == VoiceCallState.LISTENING) {
                                "Detener micrófono"
                            } else {
                                "Hablar con Noviq"
                            },
                            tint = if (effectiveState == VoiceCallState.LIMIT_REACHED) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                Color.White
                            },
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                FilledTonalIconButton(
                    onClick = {
                        voiceController.stopListening()
                        voiceController.stopSpeaking()
                        viewModel.clearConversation()
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("voice_reset_button")
                ) {
                    Icon(
                        imageVector = if (turns.isEmpty()) Icons.Rounded.Refresh else Icons.Rounded.CallEnd,
                        contentDescription = "Reiniciar llamada de estudio"
                    )
                }
            }
        }
    }
}

@Composable
private fun VoiceStudyOrb(
    callState: VoiceCallState,
    amplitude: Float,
    reduceMotion: Boolean
) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val error = MaterialTheme.colorScheme.error

    val pulse = if (reduceMotion || callState == VoiceCallState.IDLE || callState == VoiceCallState.LIMIT_REACHED) {
        0.15f
    } else {
        val transition = rememberInfiniteTransition(label = "voice_orb")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "orb_pulse"
        )
        anim
    }

    val ringColor = when (callState) {
        VoiceCallState.LISTENING -> primary
        VoiceCallState.SPEAKING -> tertiary
        VoiceCallState.THINKING -> primary.copy(alpha = 0.7f)
        VoiceCallState.LIMIT_REACHED,
        VoiceCallState.ERROR -> error
        VoiceCallState.IDLE -> primary.copy(alpha = 0.4f)
    }

    Box(
        modifier = Modifier.size(148.dp),
        contentAlignment = Alignment.Center
    ) {
        if (callState == VoiceCallState.THINKING || callState == VoiceCallState.SPEAKING) {
            WaterDropRippleIndicator(
                isActive = true,
                reduceMotion = reduceMotion,
                size = 148.dp
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val baseRadius = size.minDimension * 0.30f
                val dynamicBoost = if (callState == VoiceCallState.LISTENING) {
                    amplitude * size.minDimension * 0.14f
                } else {
                    pulse * size.minDimension * 0.08f
                }

                drawCircle(
                    color = ringColor.copy(alpha = 0.14f),
                    radius = baseRadius + dynamicBoost + 18f
                )
                drawCircle(
                    color = ringColor.copy(alpha = 0.45f),
                    radius = baseRadius + dynamicBoost * 0.6f + 6f,
                    style = Stroke(width = 4f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ringColor, ringColor.copy(alpha = 0.72f))
                    ),
                    radius = baseRadius
                )
            }
        }
    }
}
