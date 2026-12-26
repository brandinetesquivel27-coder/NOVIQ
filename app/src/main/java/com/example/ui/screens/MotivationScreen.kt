package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.haptics.LocalNoviqHaptics
import com.example.core.i18n.NoviqCopy
import com.example.data.repository.VoiceProfile
import com.example.ui.components.ExpressiveFloatingPillBar
import com.example.ui.components.ExpressiveMotion
import com.example.ui.components.NoviqFluidLoader
import com.example.ui.components.NoviqHighlightedTitle
import com.example.ui.components.ProgressiveBlurScrim
import com.example.ui.components.SoftReliefSurface
import com.example.ui.components.expressivePressScale
import com.example.ui.viewmodel.MotivationSpeechPhase
import com.example.ui.viewmodel.MotivationViewModel
import com.example.voice.VoiceTutorController
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MotivationScreen(
    viewModel: MotivationViewModel,
    reduceMotion: Boolean,
    onOpenDrawer: () -> Unit,
    onBackToStudyChat: () -> Unit,
    voiceSpeechRate: Float = 1.0f,
    voiceProfile: VoiceProfile = VoiceProfile.SERENA,
    voiceName: String = "",
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = LocalNoviqHaptics.current
    val primary = MaterialTheme.colorScheme.primary
    val copy = remember(uiState.studyLanguage) { NoviqCopy.forLanguage(uiState.studyLanguage) }

    var ttsFinishedSignal by remember(uiState.assignedDateKey, uiState.currentMessage.phrase) {
        mutableStateOf(false)
    }
    var revealedChars by remember(uiState.assignedDateKey, uiState.currentMessage.phrase) {
        mutableIntStateOf(if (reduceMotion) uiState.currentMessage.phrase.length else 0)
    }
    val dissolveProgress = remember(uiState.assignedDateKey, uiState.currentMessage.phrase) {
        Animatable(0f)
    }

    val latestViewModel by rememberUpdatedState(viewModel)
    val voiceController = remember(context) {
        VoiceTutorController(
            context = context,
            onPartialTranscript = {},
            onFinalTranscript = {},
            onListeningStateChanged = {},
            onAmplitudeChanged = {},
            onSpeakingStarted = { latestViewModel.onSpeechStarted() },
            onSpeakingFinished = { ttsFinishedSignal = true },
            onSpeechError = { ttsFinishedSignal = true }
        )
    }

    LaunchedEffect(uiState.studyLanguage, voiceSpeechRate, voiceProfile, voiceName) {
        voiceController.setStudyLanguage(uiState.studyLanguage)
        voiceController.setVoiceConfig(
            rate = voiceSpeechRate,
            pitch = voiceProfile.pitch,
            voiceName = voiceName
        )
    }

    DisposableEffect(voiceController) {
        onDispose {
            voiceController.stopSpeaking()
            voiceController.release()
        }
    }

    // Staggered character reveal + automatic voice playback + safe fallback duration
    LaunchedEffect(uiState.speechPhase, uiState.currentMessage.phrase, reduceMotion) {
        if (uiState.speechPhase == MotivationSpeechPhase.REVEALING_AND_SPEAKING) {
            val phrase = uiState.currentMessage.phrase
            ttsFinishedSignal = false
            voiceController.setStudyLanguage(uiState.studyLanguage)
            voiceController.setVoiceConfig(
                rate = voiceSpeechRate,
                pitch = voiceProfile.pitch,
                voiceName = voiceName
            )
            runCatching { voiceController.speak(phrase) }
                .onFailure { ttsFinishedSignal = true }

            if (reduceMotion) {
                revealedChars = phrase.length
                delay(700L)
            } else {
                revealedChars = 0
                val stepDelay = 20L
                for (i in 1..phrase.length) {
                    revealedChars = i
                    delay(stepDelay)
                }
                delay(1800L)
            }

            // Wait gently for TTS to finish if it is still speaking, capped to 8s fallback
            var waited = 0L
            val maxWait = if (reduceMotion) 600L else 8000L
            while (!ttsFinishedSignal && waited < maxWait) {
                delay(150L)
                waited += 150L
            }
            haptics.confirm()
            viewModel.onSpeechPlaybackFinished()
        }
    }

    // Smooth letter dissolve animation before showing "Vuelve más tarde para más motivación"
    LaunchedEffect(uiState.speechPhase, reduceMotion) {
        if (uiState.speechPhase == MotivationSpeechPhase.DISSOLVING) {
            dissolveProgress.snapTo(0f)
            dissolveProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = if (reduceMotion) 180 else 950,
                    easing = FastOutSlowInEasing
                )
            )
            viewModel.finalizeDissolvedState()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("motivation_screen"),
        contentAlignment = Alignment.Center
    ) {
        // M3 Expressive + Pixel geometric animated backdrop (zero anime character, zero music)
        MotivationGeometricBackdrop(
            isSpeaking = uiState.isSpeakingAudio || uiState.speechPhase == MotivationSpeechPhase.REVEALING_AND_SPEAKING,
            isDone = uiState.speechPhase == MotivationSpeechPhase.DONE_COME_BACK_LATER,
            reduceMotion = reduceMotion,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 96.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedContent(
                targetState = uiState.speechPhase,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        (fadeIn(tween(420, easing = ExpressiveMotion.EmphasizedDecelerate)) +
                            scaleIn(
                                initialScale = 0.94f,
                                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
                            )) togetherWith
                            (fadeOut(tween(260)) + scaleOut(targetScale = 1.03f, animationSpec = tween(240)))
                    }
                },
                label = "motivation_phase_transition"
            ) { phase ->
                when (phase) {
                    MotivationSpeechPhase.LOADING -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp)
                                .testTag("motivation_loading_state"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            NoviqFluidLoader(reduceMotion = reduceMotion, size = 44.dp)
                            Text(
                                text = copy.motivationLoadingLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    MotivationSpeechPhase.REVEALING_AND_SPEAKING,
                    MotivationSpeechPhase.DISSOLVING -> {
                        val phrase = uiState.currentMessage.phrase
                        val safeReveal = revealedChars.coerceIn(0, phrase.length)
                        val textColor = MaterialTheme.colorScheme.onBackground
                        val animatedText = remember(phrase, safeReveal, dissolveProgress.value, phase, textColor) {
                            buildAnimatedMotivationText(
                                fullText = phrase,
                                visibleLength = safeReveal,
                                dissolveProgress = if (phase == MotivationSpeechPhase.DISSOLVING) dissolveProgress.value else 0f,
                                baseColor = textColor
                            )
                        }
                        val displayStyle = if (phrase.length > 96) {
                            MaterialTheme.typography.headlineSmall.copy(lineHeight = 34.sp)
                        } else {
                            MaterialTheme.typography.headlineMedium.copy(lineHeight = 40.sp)
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(22.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = primary.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
                                modifier = Modifier.testTag("motivation_voice_indicator")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = copy.motivationReadingLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = primary
                                    )
                                }
                            }

                            Text(
                                text = animatedText,
                                style = displayStyle,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        if (phase == MotivationSpeechPhase.DISSOLVING) {
                                            alpha = (1f - dissolveProgress.value).coerceIn(0f, 1f)
                                            translationY = -28f * dissolveProgress.value
                                            val sc = 1f + (0.03f * dissolveProgress.value)
                                            scaleX = sc
                                            scaleY = sc
                                        }
                                    }
                                    .testTag("motivation_phrase_text")
                            )
                        }
                    }

                    MotivationSpeechPhase.DONE_COME_BACK_LATER -> {
                        SoftReliefSurface(
                            shape = RoundedCornerShape(32.dp),
                            elevation = 4.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("motivation_done_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = primary.copy(alpha = 0.16f),
                                    modifier = Modifier.size(56.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = primary,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = copy.motivationComeBackLaterTitle,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("motivation_come_back_later")
                                )

                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Schedule,
                                            contentDescription = null,
                                            tint = primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "${copy.motivationComeBackLaterSubtitle} ${uiState.nextAvailabilityRemaining}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }

                                val chatBtnInteraction = remember { MutableInteractionSource() }
                                val chatBtnPressed by chatBtnInteraction.collectIsPressedAsState()
                                Button(
                                    onClick = {
                                        haptics.confirm()
                                        onBackToStudyChat()
                                    },
                                    interactionSource = chatBtnInteraction,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(containerColor = primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .expressivePressScale(
                                            pressed = chatBtnPressed,
                                            reduceMotion = reduceMotion
                                        )
                                        .testTag("motivation_back_to_chat_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Forum,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = copy.motivationContinueChat,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top & Bottom Integrated Atmospheric Blur + Floating Header Pill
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            haptics.tap()
                            onOpenDrawer()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("motivation_open_drawer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "Abrir menú lateral",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    NoviqHighlightedTitle(title = copy.motivationTitle)
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = primary.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${uiState.streakDays}d",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = primary
                        )
                    }
                }
            }
        }
    }
}

private fun buildAnimatedMotivationText(
    fullText: String,
    visibleLength: Int,
    dissolveProgress: Float,
    baseColor: Color
): AnnotatedString {
    val shown = fullText.take(visibleLength)
    if (dissolveProgress <= 0f) return AnnotatedString(shown)
    return buildAnnotatedString {
        shown.forEachIndexed { idx, ch ->
            val ratio = (idx.toFloat() / shown.length.coerceAtLeast(1).toFloat())
            val charAlpha = (1f - (dissolveProgress * 1.35f - ratio * 0.35f)).coerceIn(0f, 1f)
            if (baseColor == Color.Unspecified) {
                pushStyle(SpanStyle(color = Color.White.copy(alpha = charAlpha)))
            } else {
                pushStyle(SpanStyle(color = baseColor.copy(alpha = charAlpha)))
            }
            append(ch)
            pop()
        }
    }
}

@Composable
private fun MotivationGeometricBackdrop(
    isSpeaking: Boolean,
    isDone: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val phase = if (reduceMotion) {
        0.35f
    } else {
        val transition = rememberInfiniteTransition(label = "motivation_geo_backdrop")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(if (isSpeaking) 4800 else 8600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "geo_phase"
        )
        anim
    }

    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.48f
        val baseR = size.minDimension * 0.32f
        val activeAlpha = if (isDone) 0.14f else if (isSpeaking) 0.28f else 0.20f

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primary.copy(alpha = activeAlpha),
                    tertiary.copy(alpha = activeAlpha * 0.45f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = baseR * 1.85f
            ),
            center = Offset(cx, cy),
            radius = baseR * 1.85f
        )

        for (ring in 0..2) {
            val pulse = if (reduceMotion) 1f else 1f + 0.05f * sin(phase * 2f * PI.toFloat() + ring * 1.4f)
            val radius = baseR * (0.78f + ring * 0.34f) * pulse
            drawCircle(
                color = (if (ring % 2 == 0) primary else tertiary).copy(alpha = 0.24f - ring * 0.05f),
                radius = radius,
                center = Offset(cx, cy),
                style = Stroke(width = (2.4f - ring * 0.5f).dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Orbiting Pixel-style geometric diamonds & rounded pill arcs
        for (i in 0 until 6) {
            val angle = phase * 2f * PI.toFloat() + (i * (PI.toFloat() / 3f))
            val r = baseR * (1.05f + (i % 2) * 0.24f)
            val px = cx + cos(angle) * r
            val py = cy + sin(angle) * r
            val sparkSize = (8 + (i % 3) * 3).dp.toPx()
            rotate(degrees = (phase * 180f + i * 45f), pivot = Offset(px, py)) {
                drawRect(
                    color = (if (i % 2 == 0) primary else Color(0xFF38BDF8)).copy(alpha = 0.38f),
                    topLeft = Offset(px - sparkSize / 2f, py - sparkSize / 2f),
                    size = Size(sparkSize, sparkSize)
                )
            }
        }
    }
}
