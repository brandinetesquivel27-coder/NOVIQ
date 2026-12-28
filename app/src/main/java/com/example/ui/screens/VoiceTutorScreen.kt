package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ImageDecoder
import android.graphics.Paint as AndroidPaint
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.ScreenShare
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.audio.NoviqAudioFeedback
import com.example.core.haptics.LocalNoviqHaptics
import com.example.data.model.MessageSender
import com.example.data.model.QuotaUsageMode
import com.example.data.model.SubjectArea
import com.example.data.repository.GeminiLiveVoice
import com.example.data.repository.VoiceProfile
import com.example.ui.components.ExpressiveFloatingPillBar
import com.example.ui.components.HorizontalScrollFadeRow
import com.example.ui.components.InteractiveSubjectBoardSheet
import com.example.ui.components.LiveCameraCaptureOverlay
import com.example.ui.components.ProgressiveBlurScrim
import com.example.ui.components.QuotaLimitBanner
import com.example.ui.components.QuotaStatusPill
import com.example.ui.components.SoftReliefSurface
import com.example.ui.components.UsageStatisticsSheet
import com.example.ui.components.progressiveEdgeMask
import com.example.ui.viewmodel.VoiceTurnItem
import com.example.ui.viewmodel.VoiceViewModel
import com.example.voice.GeminiLiveVoiceEngine
import com.example.voice.HeyNoviqWakeState
import com.example.voice.LiveConnectionState
import com.example.voice.VoiceCallState
import com.example.voice.VoiceTutorController
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun VoiceTutorScreen(
    viewModel: VoiceViewModel,
    voiceSpeechRate: Float,
    voiceProfile: VoiceProfile = VoiceProfile.SERENA,
    voiceName: String = "",
    liveVoicePreset: GeminiLiveVoice = GeminiLiveVoice.KORE,
    liveVoiceSpeechRate: Float = 1.0f,
    liveVoiceName: String = "",
    onSelectLiveVoicePreset: (GeminiLiveVoice) -> Unit = {},
    liveCaptionsEnabled: Boolean = true,
    onToggleCaptions: (Boolean) -> Unit = {},
    reduceMotion: Boolean,
    responseRippleSoundEnabled: Boolean = false,
    autoListenOnWake: Boolean = false,
    onConsumeAutoListen: () -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    onEndVoiceSession: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hostView = LocalView.current
    val haptics = LocalNoviqHaptics.current
    val uiScope = rememberCoroutineScope()

    val callState by viewModel.callState.collectAsStateWithLifecycle()
    val liveConnectionState by viewModel.liveConnectionState.collectAsStateWithLifecycle()
    val liveEngineBadge by viewModel.liveEngineBadge.collectAsStateWithLifecycle()
    val selectedSubject by viewModel.selectedSubject.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val turns by viewModel.turns.collectAsStateWithLifecycle()
    val amplitude by viewModel.amplitude.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val todayUsage by viewModel.todayUsage.collectAsStateWithLifecycle()
    val attachedImage by viewModel.attachedImage.collectAsStateWithLifecycle()
    val attachedContextLabel by viewModel.attachedContextLabel.collectAsStateWithLifecycle()
    val attachedDocumentSummary by viewModel.attachedDocumentSummary.collectAsStateWithLifecycle()
    val isScreenShareActive by viewModel.isScreenShareActive.collectAsStateWithLifecycle()

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var screenNotesText by remember { mutableStateOf("") }
    var fallbackText by remember { mutableStateOf("") }
    var showUsageSheet by remember { mutableStateOf(false) }
    var showWhiteboardSheet by remember { mutableStateOf(false) }
    var showLiveCamera by remember { mutableStateOf(false) }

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

    val geminiLiveEngine = remember(context, viewModel, voiceController) {
        GeminiLiveVoiceEngine(
            context = context,
            onStateChanged = { liveState, badge ->
                viewModel.onLiveStateChanged(liveState, badge)
            },
            onUserTranscriptChunk = { chunk ->
                viewModel.onLiveUserTranscriptChunk(chunk)
            },
            onModelTranscriptChunk = { chunk ->
                viewModel.onLiveModelTranscriptChunk(chunk)
            },
            onWaveAmplitude = { amp ->
                viewModel.onAmplitudeChanged(amp)
            },
            onFallbackRequired = {
                if (viewModel.checkVoiceLimitBeforeListening()) {
                    voiceController.startListening()
                }
            }
        )
    }

    fun startPreferredVoiceConversation(voiceOverride: GeminiLiveVoice = liveVoicePreset) {
        if (!viewModel.checkVoiceLimitBeforeListening()) return
        voiceController.stopListening()
        voiceController.stopSpeaking()
        uiScope.launch { NoviqAudioFeedback.playDictationCue(starting = true) }
        geminiLiveEngine.startLiveSession(
            voicePreset = voiceOverride,
            subject = selectedSubject,
            studentName = viewModel.currentStudentDisplayName,
            attachedBitmap = attachedImage,
            documentSummary = attachedDocumentSummary
        )
    }

    LaunchedEffect(liveVoiceSpeechRate, liveVoicePreset, liveVoiceName, voiceSpeechRate, voiceProfile, voiceName) {
        voiceController.setVoiceConfig(
            rate = liveVoiceSpeechRate.takeIf { it > 0f } ?: voiceSpeechRate,
            pitch = liveVoicePreset.pitch,
            voiceName = liveVoiceName
        )
        voiceController.setGeminiVoicePreset(liveVoicePreset, enabled = true)
    }

    DisposableEffect(voiceController, geminiLiveEngine) {
        HeyNoviqWakeState.setInAppMicBusy(true)
        onDispose {
            HeyNoviqWakeState.setInAppMicBusy(false)
            geminiLiveEngine.release()
            voiceController.release()
        }
    }

    LaunchedEffect(attachedImage, attachedDocumentSummary) {
        if (liveConnectionState == LiveConnectionState.LIVE_ACTIVE &&
            (attachedImage != null || !attachedDocumentSummary.isNullOrBlank())
        ) {
            geminiLiveEngine.sendContextAttachment(attachedImage, attachedDocumentSummary)
        }
    }

    LaunchedEffect(autoListenOnWake, hasAudioPermission) {
        if (autoListenOnWake) {
            onConsumeAutoListen()
            if (hasAudioPermission && viewModel.checkVoiceLimitBeforeListening()) {
                startPreferredVoiceConversation()
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) {
            startPreferredVoiceConversation()
        } else {
            viewModel.onSpeechError("Necesitamos acceso al micrófono para conversar por voz. También puedes escribir abajo si lo prefieres.")
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            decodeVoiceBitmapFromUri(context, uri)?.let { bmp ->
                viewModel.attachImage(bmp, "Foto de cámara")
            }
        }
        pendingCameraUri = null
    }

    fun launchCameraCapture() {
        showLiveCamera = true
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showLiveCamera = true
        } else {
            viewModel.onSpeechError("Activa el permiso de cámara para abrir la vista en vivo y mostrar tu cuaderno.")
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            decodeVoiceBitmapFromUri(context, uri)?.let { bmp ->
                viewModel.attachImage(bmp, "Foto de galería")
            }
        }
    }

    val screenShotPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            decodeVoiceBitmapFromUri(context, uri)?.let { bmp ->
                viewModel.attachImage(bmp, "Pantalla compartida (captura)")
            }
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val displayName = resolveDocumentDisplayName(context, uri)
            val mimeType = context.contentResolver.getType(uri).orEmpty()
            if (mimeType.startsWith("image/")) {
                decodeVoiceBitmapFromUri(context, uri)?.let { bmp ->
                    viewModel.attachImage(bmp, "Archivo: $displayName")
                }
            } else {
                val snippet = readReadableTextSnippet(context, uri)
                viewModel.attachDocumentContext(
                    label = displayName,
                    summary = snippet.ifBlank { "Documento compartido ($displayName, tipo $mimeType)." }
                )
            }
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(turns.size) {
        if (turns.isNotEmpty() && !liveCaptionsEnabled) {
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

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        ProgressiveBlurScrim(
            isTop = true,
            height = 84.dp,
            modifier = Modifier.align(Alignment.TopCenter)
        )
        ProgressiveBlurScrim(
            isTop = false,
            height = 56.dp,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Floating M3 Expressive Header with Hamburger Menu & Clickable Usage Pill
            ExpressiveFloatingPillBar(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Voz en vivo",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when (liveConnectionState) {
                                    LiveConnectionState.LIVE_ACTIVE -> liveEngineBadge
                                    LiveConnectionState.CONNECTING -> "Conectando Gemini Live 1…"
                                    else -> "Gemini Live 1 · ${liveVoicePreset.apiVoiceName}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (liveConnectionState == LiveConnectionState.LIVE_ACTIVE) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = liveCaptionsEnabled,
                            onClick = {
                                haptics.tap()
                                onToggleCaptions(!liveCaptionsEnabled)
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Subtitles,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = if (liveCaptionsEnabled) "Subtítulos" else "Chat",
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            modifier = Modifier.testTag("voice_captions_toggle")
                        )

                        val usedPct = todayUsage.displayedUsedPercent()
                        QuotaStatusPill(
                            label = "Uso",
                            usedPercent = usedPct,
                            isWarning = usedPct >= 85 || !todayUsage.isModeAvailable(QuotaUsageMode.VOICE),
                            onClick = { showUsageSheet = true }
                        )
                    }
                }
            }

            // Gemini Live 1 Voice Preset Strip (Kore, Zephyr, Puck, Charon, Aoede)
            val voicePresetScroll = rememberScrollState()
            HorizontalScrollFadeRow(
                scrollState = voicePresetScroll,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(voicePresetScroll),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GeminiLiveVoice.entries.forEach { preset ->
                        val selected = liveVoicePreset == preset
                        FilterChip(
                            selected = selected,
                            onClick = {
                                haptics.tap()
                                onSelectLiveVoicePreset(preset)
                                if (liveConnectionState == LiveConnectionState.LIVE_ACTIVE && hasAudioPermission) {
                                    startPreferredVoiceConversation(voiceOverride = preset)
                                }
                            },
                            label = {
                                Text(
                                    text = "Voz ${preset.apiVoiceName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            modifier = Modifier.testTag("voice_preset_${preset.name.lowercase()}")
                        )
                    }
                }
            }

            // Subject Selector
            val voiceSubjectScroll = rememberScrollState()
            HorizontalScrollFadeRow(
                scrollState = voiceSubjectScroll,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(voiceSubjectScroll),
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
                            label = {
                                Text(
                                    text = subject.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            modifier = Modifier.scale(chipScale)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Fluid Multi-Harmonic Audio Wave Visualizer (replaces static circle orb)
            VoiceAudioWaveVisualizer(
                callState = effectiveState,
                amplitude = amplitude,
                reduceMotion = reduceMotion,
                modifier = Modifier.testTag("voice_audio_wave_visualizer")
            )

            Spacer(modifier = Modifier.height(6.dp))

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
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .testTag("voice_state_badge")
                    )
                }
            }

            // In-Call Multimodal Share Strip: Cámara (tomar foto), Fotos, Archivos, Compartir pantalla, Pizarra
            val shareStripScroll = rememberScrollState()
            HorizontalScrollFadeRow(
                scrollState = shareStripScroll,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(shareStripScroll),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = false,
                        onClick = {
                            haptics.tap()
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                launchCameraCapture()
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Cámara", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false) },
                        modifier = Modifier.testTag("voice_share_camera_button")
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            haptics.tap()
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Fotos", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false) },
                        modifier = Modifier.testTag("voice_share_photos_button")
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            haptics.tap()
                            documentPickerLauncher.launch(arrayOf("application/pdf", "text/*", "image/*"))
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Archivos", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false) },
                        modifier = Modifier.testTag("voice_share_files_button")
                    )
                    FilterChip(
                        selected = isScreenShareActive,
                        onClick = {
                            haptics.tap()
                            viewModel.toggleScreenShare()
                        },
                        leadingIcon = {
                            Icon(Icons.AutoMirrored.Rounded.ScreenShare, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Compartir pantalla", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false) },
                        modifier = Modifier.testTag("voice_share_screen_button")
                    )
                    FilterChip(
                        selected = showWhiteboardSheet,
                        onClick = {
                            haptics.tap()
                            showWhiteboardSheet = true
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Pizarra", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false) },
                        modifier = Modifier.testTag("voice_open_whiteboard_button")
                    )
                }
            }

            // Dedicated Screen Sharing Panel (separated cleanly from Interactive Whiteboard)
            AnimatedVisibility(
                visible = isScreenShareActive,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                SoftReliefSurface(
                    shape = RoundedCornerShape(16.dp),
                    elevation = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .testTag("voice_screen_share_panel")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Compartir pantalla del dispositivo con Noviq IA",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Comparte una captura de tu pantalla o el texto que estás viendo en otra app para que Noviq lo analice contigo.",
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
                                    screenShotPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("voice_pick_screenshot_button")
                            ) {
                                Text("Subir captura", maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = {
                                    val captured = runCatching {
                                        val w = hostView.width.coerceAtLeast(1)
                                        val h = hostView.height.coerceAtLeast(1)
                                        val raw = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                        val c = AndroidCanvas(raw)
                                        hostView.draw(c)
                                        val scale = (1080f / maxOf(w, h)).coerceAtMost(1f)
                                        if (scale < 1f) {
                                            Bitmap.createScaledBitmap(raw, (w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1), true)
                                        } else {
                                            raw
                                        }
                                    }.getOrNull()
                                    if (captured != null) {
                                        viewModel.attachImage(captured, "Pantalla compartida de la app")
                                        haptics.confirm()
                                    } else {
                                        viewModel.onSpeechError("Usa 'Subir captura' si tu pantalla actual no admite captura directa.")
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("voice_capture_current_screen_button")
                            ) {
                                Text("Capturar vista", maxLines = 1)
                            }
                        }
                        OutlinedTextField(
                            value = screenNotesText,
                            onValueChange = { screenNotesText = it },
                            placeholder = {
                                Text(
                                    "O pega el contenido/enunciado que ves en pantalla…",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    val textToShare = screenNotesText.trim().ifBlank {
                                        "Pantalla de estudio · ${selectedSubject.displayName}"
                                    }
                                    val boardBitmap = renderStudyBoardBitmap(
                                        subjectName = "Pantalla · ${selectedSubject.displayName}",
                                        boardText = textToShare
                                    )
                                    viewModel.attachImage(boardBitmap, "Pantalla compartida")
                                    haptics.confirm()
                                }
                            ) {
                                Text("Enviar contexto de pantalla")
                            }
                        }
                    }
                }
            }

            // Attached Image or Document Badge
            AnimatedVisibility(
                visible = attachedImage != null || !attachedContextLabel.isNullOrBlank(),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                SoftReliefSurface(
                    shape = RoundedCornerShape(14.dp),
                    elevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val bmp = attachedImage
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Material visual compartido",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = attachedContextLabel ?: "Material compartido",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Noviq lo usará en tu siguiente pregunta por voz",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { viewModel.clearAttachment() }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Quitar material compartido")
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = effectiveState == VoiceCallState.LIMIT_REACHED || statusMessage != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column {
                    if (effectiveState == VoiceCallState.LIMIT_REACHED) {
                        Spacer(modifier = Modifier.height(8.dp))
                        QuotaLimitBanner(
                            message = statusMessage ?: todayUsage.friendlyVoiceLimitMessage()
                        )
                    } else if (statusMessage != null) {
                        Spacer(modifier = Modifier.height(6.dp))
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
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            // Live Captions Stage (default) OR Transcript History when captions are toggled off
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                if (liveCaptionsEnabled) {
                    LiveCaptionsStage(
                        turns = turns,
                        partialTranscript = partialTranscript,
                        subject = selectedSubject,
                        callState = effectiveState,
                        reduceMotion = reduceMotion,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("voice_live_captions_stage")
                    )
                } else if (turns.isEmpty()) {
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
                        contentPadding = PaddingValues(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .progressiveEdgeMask(topFadeDp = 18.dp, bottomFadeDp = 18.dp)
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

            // Optional typed turn fallback / Live message injection bar
            if ((!voiceController.isRecognitionAvailable || liveConnectionState == LiveConnectionState.LIVE_ACTIVE) &&
                effectiveState != VoiceCallState.LIMIT_REACHED
            ) {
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
                        placeholder = {
                            Text(
                                text = if (liveConnectionState == LiveConnectionState.LIVE_ACTIVE) {
                                    "Enviar texto a Gemini Live 1…"
                                } else {
                                    "Simular turno de voz…"
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val prompt = fallbackText.trim()
                            if (prompt.isNotBlank()) {
                                fallbackText = ""
                                if (liveConnectionState == LiveConnectionState.LIVE_ACTIVE) {
                                    viewModel.onLiveUserTranscriptChunk(prompt)
                                    geminiLiveEngine.sendTypedOrContextTurn(prompt)
                                } else {
                                    viewModel.processSpokenPrompt(prompt) { reply ->
                                        voiceController.speak(reply)
                                    }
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

            // Call Control Bar: Mute, Mic, Reset, and Explicit Finalizar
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
                        geminiLiveEngine.stopLiveSession()
                        voiceController.stopSpeaking()
                        viewModel.onSpeakingFinished()
                    },
                    enabled = effectiveState == VoiceCallState.SPEAKING || liveConnectionState == LiveConnectionState.LIVE_ACTIVE,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("voice_mute_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = "Silenciar voz de Noviq"
                    )
                }

                FilledTonalIconButton(
                    onClick = {
                        haptics.tap()
                        geminiLiveEngine.stopLiveSession()
                        voiceController.stopListening()
                        voiceController.stopSpeaking()
                        viewModel.clearConversation()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("voice_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reiniciar conversación de voz"
                    )
                }

                // Main Talk / Stop Mic Button
                val isMicActive = effectiveState == VoiceCallState.LISTENING ||
                    liveConnectionState == LiveConnectionState.LIVE_ACTIVE
                val micScale by animateFloatAsState(
                    targetValue = if (isMicActive && !reduceMotion) 1.08f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "voice_mic_scale"
                )
                val micContainerColor by animateColorAsState(
                    targetValue = when {
                        isMicActive -> MaterialTheme.colorScheme.error
                        effectiveState == VoiceCallState.LIMIT_REACHED -> MaterialTheme.colorScheme.surfaceVariant
                        else -> MaterialTheme.colorScheme.primary
                    },
                    animationSpec = if (reduceMotion) tween(0) else tween(240),
                    label = "voice_mic_color"
                )
                val micIconTint by animateColorAsState(
                    targetValue = if (micContainerColor.luminance() > 0.45f) {
                        Color(0xFF0A0D14)
                    } else {
                        Color.White
                    },
                    animationSpec = if (reduceMotion) tween(0) else tween(200),
                    label = "voice_mic_icon_tint"
                )
                val micContrastRing = micIconTint.copy(
                    alpha = if (effectiveState == VoiceCallState.LIMIT_REACHED) 0.25f else 0.55f
                )
                Surface(
                    shape = CircleShape,
                    color = micContainerColor,
                    contentColor = micIconTint,
                    shadowElevation = 0.dp,
                    border = BorderStroke(2.2.dp, micContrastRing),
                    modifier = Modifier
                        .size(72.dp)
                        .scale(micScale)
                ) {
                    IconButton(
                        onClick = {
                            haptics.confirm()
                            when {
                                liveConnectionState == LiveConnectionState.LIVE_ACTIVE ||
                                    liveConnectionState == LiveConnectionState.CONNECTING -> {
                                    uiScope.launch { NoviqAudioFeedback.playDictationCue(starting = false) }
                                    geminiLiveEngine.stopLiveSession()
                                }
                                effectiveState == VoiceCallState.LISTENING -> {
                                    uiScope.launch { NoviqAudioFeedback.playDictationCue(starting = false) }
                                    voiceController.stopListening()
                                }
                                effectiveState == VoiceCallState.SPEAKING -> {
                                    voiceController.stopSpeaking()
                                    if (hasAudioPermission) {
                                        startPreferredVoiceConversation()
                                    } else {
                                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                                effectiveState == VoiceCallState.THINKING ||
                                    effectiveState == VoiceCallState.LIMIT_REACHED -> Unit
                                else -> {
                                    if (!hasAudioPermission) {
                                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    } else {
                                        startPreferredVoiceConversation()
                                    }
                                }
                            }
                        },
                        enabled = (effectiveState != VoiceCallState.THINKING || liveConnectionState == LiveConnectionState.CONNECTING) &&
                            effectiveState != VoiceCallState.LIMIT_REACHED,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("voice_mic_button")
                    ) {
                        Icon(
                            imageVector = if (isMicActive) {
                                Icons.Rounded.Stop
                            } else {
                                Icons.Rounded.Mic
                            },
                            contentDescription = if (isMicActive) {
                                "Detener micrófono"
                            } else {
                                "Hablar con Noviq"
                            },
                            tint = micIconTint,
                            modifier = Modifier.size(31.dp)
                        )
                    }
                }

                FilledTonalButton(
                    onClick = {
                        haptics.confirm()
                        geminiLiveEngine.stopLiveSession()
                        voiceController.stopListening()
                        voiceController.stopSpeaking()
                        viewModel.clearConversation()
                        onEndVoiceSession()
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("voice_end_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CallEnd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Finalizar", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showWhiteboardSheet) {
        InteractiveSubjectBoardSheet(
            initialSubject = selectedSubject,
            reduceMotion = reduceMotion,
            onDismiss = { showWhiteboardSheet = false },
            onExplainInChat = { subject, prompt ->
                showWhiteboardSheet = false
                viewModel.selectSubject(subject)
                val boardBitmap = renderStudyBoardBitmap(
                    subjectName = subject.displayName,
                    boardText = prompt
                )
                viewModel.attachImage(boardBitmap, "Pizarra interactiva (${subject.shortName})")
                if (liveConnectionState == LiveConnectionState.LIVE_ACTIVE) {
                    viewModel.onLiveUserTranscriptChunk(prompt)
                    geminiLiveEngine.sendTypedOrContextTurn(prompt)
                } else {
                    viewModel.processSpokenPrompt(prompt) { reply ->
                        voiceController.speak(reply)
                    }
                }
            }
        )
    }

    if (showUsageSheet) {
        UsageStatisticsSheet(
            todayUsage = todayUsage,
            activeMode = QuotaUsageMode.VOICE,
            reduceMotion = reduceMotion,
            onDismiss = { showUsageSheet = false }
        )
    }

    if (showLiveCamera) {
        LiveCameraCaptureOverlay(
            isLiveSessionActive = liveConnectionState == LiveConnectionState.LIVE_ACTIVE,
            subjectName = selectedSubject.shortName,
            onCaptured = { bmp, wasLive ->
                showLiveCamera = false
                viewModel.attachImage(
                    bmp,
                    if (wasLive) "Cámara en vivo (${selectedSubject.shortName})" else "Foto de cámara"
                )
                if (wasLive) {
                    geminiLiveEngine.sendCameraFrame(
                        bmp,
                        "Observa lo que te muestro con la cámara en ${selectedSubject.displayName} y explícame cómo resolverlo o analizarlo paso a paso."
                    )
                }
            },
            onPickFromGallery = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onDismiss = { showLiveCamera = false }
        )
    }
}

@Composable
private fun LiveCaptionsStage(
    turns: List<VoiceTurnItem>,
    partialTranscript: String,
    subject: SubjectArea,
    callState: VoiceCallState,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val activeSubtitle: Triple<String, String, Boolean>? = remember(turns, partialTranscript, callState) {
        when {
            partialTranscript.isNotBlank() -> Triple("Tú · en vivo", "“$partialTranscript”", true)
            callState == VoiceCallState.SPEAKING -> {
                val reply = turns.lastOrNull { it.sender == MessageSender.TUTOR }?.text
                reply?.let { Triple("Noviq · Hablando", it, false) }
            }
            callState == VoiceCallState.LISTENING -> {
                val userLine = turns.lastOrNull { it.sender == MessageSender.USER }?.text
                userLine?.let { Triple("Tú · en vivo", "“$it”", true) }
            }
            turns.isNotEmpty() -> {
                val last = turns.last()
                if (last.sender == MessageSender.TUTOR) {
                    Triple("Noviq", last.text, false)
                } else {
                    Triple("Tú", "“${last.text}”", true)
                }
            }
            else -> null
        }
    }

    Box(
        modifier = modifier.padding(horizontal = 4.dp, vertical = 6.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedContent(
            targetState = activeSubtitle,
            contentAlignment = Alignment.BottomCenter,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    (fadeIn(tween(200)) + slideInVertically(
                        initialOffsetY = { it / 3 },
                        animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)
                    )) togetherWith (fadeOut(tween(150)) + slideOutVertically { -it / 4 })
                }
            },
            label = "floating_video_subtitle",
            modifier = Modifier.fillMaxWidth()
        ) { subtitle ->
            if (subtitle == null) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xCC0C111E),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.testTag("voice_subtitle_idle_pill")
                    ) {
                        Text(
                            text = "Subtítulos en vivo listos · ${subject.shortName}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.90f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            } else {
                val (speakerLabel, captionText, isUserSpeaker) = subtitle
                val accentColor = if (isUserSpeaker) {
                    Color(0xFF38BDF8)
                } else {
                    MaterialTheme.colorScheme.primary
                }
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xE00A0F1C),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.42f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_floating_subtitle_pill")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accentColor.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = speakerLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = captionText,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Fluid multi-harmonic wave visualizer replacing the static circle orb.
 * Pre-allocates Paths outside Canvas draw loop for smooth 60/120 Hz rendering.
 */
@Composable
fun VoiceAudioWaveVisualizer(
    callState: VoiceCallState,
    amplitude: Float,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val secondary = MaterialTheme.colorScheme.secondary
    val error = MaterialTheme.colorScheme.error
    val neonCyan = Color(0xFF38BDF8)

    val phase = if (reduceMotion) {
        0.25f
    } else {
        val transition = rememberInfiniteTransition(label = "voice_wave_ribbon")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        )
        anim
    }

    val intensity by animateFloatAsState(
        targetValue = when (callState) {
            VoiceCallState.LISTENING -> (0.48f + amplitude * 0.52f).coerceIn(0.45f, 1f)
            VoiceCallState.SPEAKING -> 0.85f
            VoiceCallState.THINKING -> 0.62f
            VoiceCallState.LIMIT_REACHED, VoiceCallState.ERROR -> 0.25f
            VoiceCallState.IDLE -> 0.28f
        },
        animationSpec = if (reduceMotion) tween(0) else tween(220),
        label = "wave_intensity"
    )

    val wavePathA = remember { Path() }
    val wavePathB = remember { Path() }
    val wavePathC = remember { Path() }

    val mainColor = when (callState) {
        VoiceCallState.LISTENING -> neonCyan
        VoiceCallState.SPEAKING -> tertiary
        VoiceCallState.THINKING -> secondary
        VoiceCallState.LIMIT_REACHED, VoiceCallState.ERROR -> error
        VoiceCallState.IDLE -> primary
    }

        Canvas(
            modifier = modifier
                .fillMaxWidth()
                .height(132.dp)
        ) {
            val w = size.width
            val h = size.height
            val cy = h * 0.5f

            // Multi-layer Aurora Harmonic Glow Halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        mainColor.copy(alpha = 0.28f * intensity),
                        tertiary.copy(alpha = 0.16f * intensity),
                        primary.copy(alpha = 0.08f * intensity),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, cy),
                    radius = w * (0.38f + 0.06f * intensity)
                ),
                center = Offset(w * 0.5f, cy),
                radius = w * (0.38f + 0.06f * intensity)
            )
            val pulseRadius = (h * 0.28f + h * 0.16f * sin(phase * 2f * PI).toFloat()) * (0.75f + 0.35f * intensity)
            drawCircle(
                color = mainColor.copy(alpha = 0.22f * intensity),
                radius = pulseRadius,
                center = Offset(w * 0.5f, cy),
                style = Stroke(width = 1.6.dp.toPx())
            )

            val barCount = 30
            val barWidth = (w * 0.72f) / (barCount * 1.9f)
            val startX = w * 0.14f
            val barSpacing = (w * 0.72f) / barCount
            for (i in 0 until barCount) {
                val normX = i / barCount.toFloat()
                val envelope = sin(normX * PI).toFloat()
                val harmonic = abs(sin((normX * 5.0f + phase * 2f) * PI)).toFloat()
                val secondaryHarmonic = abs(sin((normX * 3.0f - phase * 1.5f) * PI)).toFloat()
                val barHeight = (10f + (h * 0.56f) * intensity * envelope * (0.28f + 0.45f * harmonic + 0.27f * secondaryHarmonic))
                val x = startX + i * barSpacing
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            neonCyan.copy(alpha = 0.28f + 0.24f * envelope),
                            mainColor.copy(alpha = 0.20f + 0.22f * envelope)
                        )
                    ),
                    topLeft = Offset(x, cy - barHeight / 2f),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }

            fun buildIntertwinedRibbon(
                path: Path,
                freq: Float,
                phaseDirection: Float,
                phaseShift: Float,
                ampScale: Float,
                weaveCarrier: Float
            ) {
                path.reset()
                val steps = 72
                for (step in 0..steps) {
                    val u = step / steps.toFloat()
                    val x = u * w
                    val envelope = sin(u * PI).toFloat()
                    val primaryAngle = (u * freq * 2f * PI + phase * phaseDirection * 2f * PI + phaseShift).toFloat()
                    val braidMod = sin((u * weaveCarrier + phase * phaseDirection) * PI).toFloat()
                    val y = cy + (sin(primaryAngle) * 0.76f + braidMod * 0.24f) * (h * 0.38f) * intensity * ampScale * envelope
                    if (step == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
            }

            buildIntertwinedRibbon(
                path = wavePathA,
                freq = 2.4f,
                phaseDirection = 1f,
                phaseShift = 0f,
                ampScale = 1.02f,
                weaveCarrier = 3.2f
            )
            buildIntertwinedRibbon(
                path = wavePathB,
                freq = 2.4f,
                phaseDirection = -1f,
                phaseShift = PI.toFloat(),
                ampScale = 0.90f,
                weaveCarrier = 2.6f
            )
            buildIntertwinedRibbon(
                path = wavePathC,
                freq = 3.4f,
                phaseDirection = 1.5f,
                phaseShift = (PI * 0.55).toFloat(),
                ampScale = 0.66f,
                weaveCarrier = 4.2f
            )

            // Soft aurora glow stroke underneath primary ribbon
            drawPath(
                path = wavePathA,
                brush = Brush.horizontalGradient(listOf(primary.copy(alpha = 0.22f), mainColor.copy(alpha = 0.34f), tertiary.copy(alpha = 0.22f))),
                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = wavePathC,
                brush = Brush.horizontalGradient(listOf(secondary.copy(alpha = 0.38f), tertiary.copy(alpha = 0.68f), secondary.copy(alpha = 0.38f))),
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = wavePathB,
                brush = Brush.horizontalGradient(listOf(tertiary.copy(alpha = 0.75f), primary.copy(alpha = 0.85f), neonCyan.copy(alpha = 0.75f))),
                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = wavePathA,
                brush = Brush.horizontalGradient(listOf(primary, mainColor, tertiary)),
                style = Stroke(width = 4.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Luminous harmonic nodes floating along braided waves
            for (nodeIdx in 1..5) {
                val u = nodeIdx / 6f
                val nx = u * w
                val ny = cy + sin((u * 2.4f * 2f * PI + phase * 2f * PI).toFloat()) * (h * 0.18f) * intensity
                drawCircle(
                    color = mainColor.copy(alpha = 0.44f * intensity),
                    radius = (3.2f + 2.4f * intensity).dp.toPx(),
                    center = Offset(nx, ny)
                )
            }
        }
    }

private fun decodeVoiceBitmapFromUri(context: Context, uri: Uri): Bitmap? {
    return runCatching {
        val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val maxSide = maxOf(info.size.width, info.size.height)
                if (maxSide > 1280) {
                    val ratio = 1280f / maxSide.toFloat()
                    decoder.setTargetSize(
                        (info.size.width * ratio).toInt().coerceAtLeast(1),
                        (info.size.height * ratio).toInt().coerceAtLeast(1)
                    )
                }
                decoder.isMutableRequired = true
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
        val maxDim = maxOf(raw.width, raw.height)
        if (maxDim > 1280) {
            val scale = 1280f / maxDim.toFloat()
            Bitmap.createScaledBitmap(
                raw,
                (raw.width * scale).toInt().coerceAtLeast(1),
                (raw.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            raw
        }
    }.getOrNull()
}

private fun resolveDocumentDisplayName(context: Context, uri: Uri): String {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else null
        }
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment.orEmpty().ifBlank { "Archivo compartido" }
}

private fun readReadableTextSnippet(context: Context, uri: Uri): String {
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val buffer = ByteArray(2048)
            val bytesRead = stream.read(buffer)
            val bytes = if (bytesRead > 0) buffer.copyOf(bytesRead) else ByteArray(0)
            val decoded = String(bytes, Charsets.UTF_8)
            val printable = decoded.count { it.isLetterOrDigit() || it.isWhitespace() || it in ".,;:+-=()/*" }
            if (decoded.isNotEmpty() && printable.toFloat() / decoded.length.toFloat() > 0.72f) {
                decoded.trim().take(1200)
            } else {
                ""
            }
        }.orEmpty()
    }.getOrDefault("")
}

private fun renderStudyBoardBitmap(subjectName: String, boardText: String): Bitmap {
    val bmp = Bitmap.createBitmap(720, 420, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    canvas.drawColor(android.graphics.Color.rgb(15, 23, 42))

    val headerPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(56, 189, 248)
        textSize = 28f
        isFakeBoldText = true
    }
    canvas.drawText("Pizarra Noviq · $subjectName", 36f, 58f, headerPaint)

    val linePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(90, 56, 189, 248)
        strokeWidth = 2f
    }
    canvas.drawLine(36f, 76f, 684f, 76f, linePaint)

    val bodyPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 26f
    }
    val words = boardText.split(Regex("\\s+"))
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
