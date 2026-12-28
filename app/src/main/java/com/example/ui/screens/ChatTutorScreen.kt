package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Functions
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
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.ScreenShare
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Summarize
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import androidx.compose.foundation.border
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.core.audio.NoviqAudioFeedback
import com.example.core.haptics.LocalNoviqHaptics
import com.example.data.model.AcademicTrack
import com.example.data.model.DailyUsage
import com.example.data.model.MessageSender
import com.example.data.model.PedagogicalMode
import com.example.data.model.StudyMessage
import com.example.data.model.SubjectArea
import com.example.data.model.UiState
import com.example.data.remote.DynamicWelcomeContent
import com.example.data.repository.AssistantEngineMode
import com.example.data.repository.GeminiLiveVoice
import com.example.data.repository.IconMonochromeStyle
import com.example.data.repository.MotionLevel
import com.example.data.repository.VisualVariant
import com.example.data.repository.VoiceProfile
import com.example.ui.components.BreathingNoviqLogo
import com.example.ui.components.ExpressiveFloatingPillBar
import com.example.ui.components.ExpressiveMotion
import com.example.ui.components.HorizontalScrollFadeRow
import com.example.ui.components.InteractiveSubjectBoardSheet
import com.example.ui.components.LyricRevealText
import com.example.ui.components.NoviqAnimatedDialog
import com.example.ui.components.NoviqAnimatedOverlayDialog
import com.example.ui.components.NoviqFluidLoader
import com.example.ui.components.NoviqLogoBadge
import com.example.ui.components.NoviqSheetDefaults
import com.example.ui.components.ProgressiveBlurScrim
import com.example.ui.components.QuotaLimitBanner
import com.example.ui.components.QuotaStatusPill
import com.example.ui.components.SoftReliefSurface
import com.example.ui.components.StudyRichText
import com.example.ui.components.SvgDiagramCard
import com.example.ui.components.SvgGeneratingBanner
import com.example.ui.components.UsageStatisticsSheet
import com.example.ui.components.WaterDropRippleIndicator
import com.example.ui.components.noviqTactileClickable
import com.example.ui.components.progressiveEdgeMask
import com.example.ui.components.rememberRetainedValue
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.viewmodel.TutorViewModel
import com.example.voice.GeminiTtsEngine
import com.example.voice.HeyNoviqWakeState
import java.io.File
import java.util.Locale

@androidx.compose.runtime.Stable
private class ChatTutorScreenArgs(
    val viewModel: TutorViewModel,
    val visualVariant: VisualVariant,
    val iconStyle: IconMonochromeStyle,
    val voiceProfile: VoiceProfile,
    val voiceSpeechRate: Float,
    val voiceName: String,
    val liveVoicePreset: GeminiLiveVoice,
    val liveVoiceSpeechRate: Float,
    val reduceMotion: Boolean,
    val assistantEngineMode: AssistantEngineMode,
    val responseRippleSoundEnabled: Boolean,
    val studentDisplayName: String,
    val studentPhotoUrl: String?,
    val studentGradeLevel: String,
    val onOpenDrawer: () -> Unit,
    val onOpenHistory: () -> Unit,
    val onOpenVoiceMode: () -> Unit,
    val onCreateDiagramFromChat: (String) -> Unit,
    val onOpenReinforcement: () -> Unit,
    val onOpenStudentTools: () -> Unit,
    val onSummarizeMessage: (String) -> Unit,
    val onSaveConceptToFlashcards: (String, SubjectArea) -> Unit,
    val onSignInRequested: () -> Unit
)

@androidx.compose.runtime.Stable
private class ChatTutorLocalState {
    var inputText by mutableStateOf("")
    var inputEnteredViaVoice by mutableStateOf(false)
    var baseInputBeforeDictation by mutableStateOf("")
    var showMediaSheet by mutableStateOf(false)
    var showScreenShareSheet by mutableStateOf(false)
    var screenShareNotesText by mutableStateOf("")
    var pendingCameraUri by mutableStateOf<Uri?>(null)
    var copiedNotice by mutableStateOf(false)
    var isDictating by mutableStateOf(false)
    var micAmplitude by mutableFloatStateOf(0f)
    var selectedConceptTerm by mutableStateOf<String?>(null)
    var showUsageSheet by mutableStateOf(false)
    var showSubjectBoardSheet by mutableStateOf(false)
    var showStudyToolsSheet by mutableStateOf(false)
    var showStarterPreview by mutableStateOf(false)
    var inlineEditingMessageId by mutableStateOf<String?>(null)
    var inlineEditDraft by mutableStateOf("")
    var pomodoroTotalSeconds by mutableIntStateOf(25 * 60)
    var pomodoroRemainingSeconds by mutableIntStateOf(25 * 60)
    var pomodoroRunning by mutableStateOf(false)
}

@androidx.compose.runtime.Stable
private class ChatTutorMediaActions(
    val onMicClick: () -> Unit,
    val onPickPhoto: () -> Unit,
    val onLaunchCamera: () -> Unit,
    val onPickDocument: () -> Unit,
    val onPickScreenshot: () -> Unit,
    val onCaptureCurrentView: () -> Unit,
    val onSpeakMessage: (String, String) -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatTutorScreen(
    viewModel: TutorViewModel,
    visualVariant: VisualVariant,
    iconStyle: IconMonochromeStyle,
    voiceProfile: VoiceProfile,
    voiceSpeechRate: Float,
    voiceName: String = "",
    liveVoicePreset: GeminiLiveVoice = GeminiLiveVoice.KORE,
    liveVoiceSpeechRate: Float = 1.0f,
    reduceMotion: Boolean,
    assistantEngineMode: AssistantEngineMode = AssistantEngineMode.FAST_LITE,
    responseRippleSoundEnabled: Boolean = false,
    studentDisplayName: String = "Estudiante",
    studentPhotoUrl: String? = null,
    studentGradeLevel: String = "3° Secundaria",
    onOpenDrawer: () -> Unit,
    onOpenHistory: () -> Unit = {},
    onOpenVoiceMode: () -> Unit,
    onCreateDiagramFromChat: (String) -> Unit = {},
    onOpenReinforcement: () -> Unit = {},
    onOpenStudentTools: () -> Unit = {},
    onSummarizeMessage: (String) -> Unit = {},
    onSaveConceptToFlashcards: (String, SubjectArea) -> Unit = { _, _ -> },
    onSignInRequested: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val args = ChatTutorScreenArgs(
        viewModel = viewModel,
        visualVariant = visualVariant,
        iconStyle = iconStyle,
        voiceProfile = voiceProfile,
        voiceSpeechRate = voiceSpeechRate,
        voiceName = voiceName,
        liveVoicePreset = liveVoicePreset,
        liveVoiceSpeechRate = liveVoiceSpeechRate,
        reduceMotion = reduceMotion,
        assistantEngineMode = assistantEngineMode,
        responseRippleSoundEnabled = responseRippleSoundEnabled,
        studentDisplayName = studentDisplayName,
        studentPhotoUrl = studentPhotoUrl,
        studentGradeLevel = studentGradeLevel,
        onOpenDrawer = onOpenDrawer,
        onOpenHistory = onOpenHistory,
        onOpenVoiceMode = onOpenVoiceMode,
        onCreateDiagramFromChat = onCreateDiagramFromChat,
        onOpenReinforcement = onOpenReinforcement,
        onOpenStudentTools = onOpenStudentTools,
        onSummarizeMessage = onSummarizeMessage,
        onSaveConceptToFlashcards = onSaveConceptToFlashcards,
        onSignInRequested = onSignInRequested
    )
    ChatTutorScreenImpl(args = args, modifier = modifier)
}

@Composable
private fun ChatTutorScreenImpl(
    args: ChatTutorScreenArgs,
    modifier: Modifier = Modifier
) {
    val local = remember { ChatTutorLocalState() }
    val media = rememberChatTutorMedia(args = args, local = local)
    ChatTutorEffectsHost(args = args, local = local)
    ChatTutorMainStage(
        args = args,
        local = local,
        media = media,
        modifier = modifier
    )
    ChatTutorModalsStage(
        args = args,
        local = local,
        media = media
    )
}

@Composable
private fun ChatTutorEffectsHost(
    args: ChatTutorScreenArgs,
    local: ChatTutorLocalState
) {
    val haptics = LocalNoviqHaptics.current
    val libraryNotice by args.viewModel.libraryNotice.collectAsStateWithLifecycle()
    val streamingReply by args.viewModel.streamingReply.collectAsStateWithLifecycle()

    LaunchedEffect(local.pomodoroRunning) {
        while (local.pomodoroRunning && local.pomodoroRemainingSeconds > 0) {
            delay(1_000L)
            local.pomodoroRemainingSeconds -= 1
            if (local.pomodoroRemainingSeconds <= 0) {
                local.pomodoroRunning = false
                haptics.confirm()
                NoviqAudioFeedback.playGentleWaterDropChime()
            }
        }
    }

    LaunchedEffect(local.copiedNotice) {
        if (local.copiedNotice) {
            delay(2000)
            local.copiedNotice = false
        }
    }

    LaunchedEffect(libraryNotice) {
        if (libraryNotice != null) {
            delay(2200)
            args.viewModel.clearLibraryNotice()
        }
    }

    val hasStreamingText = !streamingReply.isNullOrBlank()
    LaunchedEffect(hasStreamingText, args.responseRippleSoundEnabled) {
        if (hasStreamingText && args.responseRippleSoundEnabled) {
            NoviqAudioFeedback.playGentleWaterDropChime()
        }
    }

    LaunchedEffect(local.isDictating) {
        HeyNoviqWakeState.setInAppMicBusy(local.isDictating)
    }
}

@Composable
private fun rememberChatTutorMedia(
    args: ChatTutorScreenArgs,
    local: ChatTutorLocalState
): ChatTutorMediaActions {
    val context = LocalContext.current
    val hostView = LocalView.current
    val uiScope = rememberCoroutineScope()
    val voiceAutoReadEvent by args.viewModel.voiceAutoReadEvent.collectAsStateWithLifecycle()

    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember(context) {
        var instance: TextToSpeech? = null
        runCatching {
            instance = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    runCatching {
                        val locales = listOf(
                            Locale.forLanguageTag("es-419"),
                            Locale.forLanguageTag("es-PE"),
                            Locale.forLanguageTag("es-MX"),
                            Locale.forLanguageTag("es-ES"),
                            Locale.forLanguageTag("es")
                        )
                        for (loc in locales) {
                            val res = instance?.setLanguage(loc)
                            if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                                break
                            }
                        }
                        ttsReady = true
                    }
                }
            }
        }
        instance
    }

    LaunchedEffect(ttsReady, args.voiceProfile, args.voiceSpeechRate, args.voiceName) {
        if (ttsReady && tts != null) {
            delay(150L)
            runCatching {
                tts.setSpeechRate(args.voiceSpeechRate)
                tts.setPitch(args.voiceProfile.pitch)
                val voices = runCatching { tts.voices }.getOrNull().orEmpty()
                val selectedVoice = if (args.voiceName.isNotBlank()) {
                    voices.firstOrNull { it.name == args.voiceName }
                } else {
                    voices.filter { it.locale?.language?.equals("es", ignoreCase = true) == true }
                        .sortedWith(
                            compareByDescending<android.speech.tts.Voice> { !it.isNetworkConnectionRequired }
                                .thenByDescending { it.quality }
                        )
                        .firstOrNull()
                }
                if (selectedVoice != null) {
                    runCatching { tts.voice = selectedVoice }
                }
            }
        }
    }

    var activeSpeakingMessageId by remember { mutableStateOf<String?>(null) }
    val geminiTtsEngine = remember(context, tts) {
        GeminiTtsEngine(
            context = context.applicationContext,
            onDone = { activeSpeakingMessageId = null },
            onFallbackNeeded = { cleanText ->
                if (tts != null) {
                    runCatching {
                        tts.speak(
                            cleanText,
                            TextToSpeech.QUEUE_FLUSH,
                            null,
                            "chat_fallback_${System.currentTimeMillis()}"
                        )
                    }
                }
            }
        )
    }

    LaunchedEffect(voiceAutoReadEvent, ttsReady, args.liveVoicePreset, args.liveVoiceSpeechRate) {
        val event = voiceAutoReadEvent ?: return@LaunchedEffect
        val cleaned = event.text.replace("*", "")
        geminiTtsEngine.speak(
            rawText = cleaned,
            voicePreset = args.liveVoicePreset,
            speechRate = args.liveVoiceSpeechRate
        )
        args.viewModel.consumeVoiceAutoReadEvent()
    }

    val speechRecognizer = remember(context) {
        runCatching {
            if (SpeechRecognizer.isRecognitionAvailable(context)) {
                SpeechRecognizer.createSpeechRecognizer(context)
            } else {
                null
            }
        }.getOrNull()
    }

    DisposableEffect(tts, geminiTtsEngine, speechRecognizer) {
        onDispose {
            HeyNoviqWakeState.setInAppMicBusy(false)
            geminiTtsEngine.release()
            runCatching { tts?.stop() }
            runCatching { tts?.shutdown() }
            runCatching { speechRecognizer?.destroy() }
        }
    }

    fun beginDictation() {
        val recognizer = speechRecognizer ?: return
        local.baseInputBeforeDictation = local.inputText.trim()
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                local.isDictating = true
                local.micAmplitude = 0.2f
                uiScope.launch { NoviqAudioFeedback.playDictationCue(starting = true) }
            }

            override fun onBeginningOfSpeech() {}

            override fun onRmsChanged(rmsdB: Float) {
                local.micAmplitude = ((rmsdB + 2f) / 12f).coerceIn(0.08f, 1f)
            }

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                local.isDictating = false
                local.micAmplitude = 0f
                uiScope.launch { NoviqAudioFeedback.playDictationCue(starting = false) }
            }

            override fun onError(error: Int) {
                local.isDictating = false
                local.micAmplitude = 0f
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotBlank()) {
                    local.inputEnteredViaVoice = true
                    local.inputText = if (local.baseInputBeforeDictation.isBlank()) {
                        partial
                    } else {
                        "${local.baseInputBeforeDictation} $partial"
                    }
                }
            }

            override fun onResults(results: Bundle?) {
                local.isDictating = false
                local.micAmplitude = 0f
                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (spoken.isNotBlank()) {
                    local.inputEnteredViaVoice = true
                    local.inputText = if (local.baseInputBeforeDictation.isBlank()) {
                        spoken
                    } else {
                        "${local.baseInputBeforeDictation} $spoken"
                    }
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val deviceLocale = Locale.getDefault()
        val speechLocaleTag = if (deviceLocale.language.equals("es", ignoreCase = true)) {
            deviceLocale.toLanguageTag()
        } else {
            "es-ES"
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, speechLocaleTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "es")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        runCatching { recognizer.startListening(intent) }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) beginDictation()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            decodeUriToBitmap(context, uri)?.let { args.viewModel.attachImage(it, "Foto adjunta") }
        }
    }

    val screenShotPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            decodeUriToBitmap(context, uri)?.let {
                args.viewModel.attachImage(it, "Pantalla compartida (captura)")
            }
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val displayName = resolveChatDocumentDisplayName(context, uri)
            val mimeType = context.contentResolver.getType(uri).orEmpty()
            if (mimeType.startsWith("image/")) {
                decodeUriToBitmap(context, uri)?.let { args.viewModel.attachImage(it, "Archivo: $displayName") }
            } else {
                val snippet = readChatDocumentSnippet(context, uri)
                args.viewModel.attachDocumentContext(
                    label = displayName,
                    summary = snippet.ifBlank { "Archivo compartido ($displayName, tipo $mimeType)." }
                )
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = local.pendingCameraUri
        if (success && uri != null) {
            decodeUriToBitmap(context, uri)?.let { args.viewModel.attachImage(it, "Foto de cámara") }
        }
        local.pendingCameraUri = null
    }

    fun launchCameraCapture() {
        runCatching {
            val cameraDir = File(context.cacheDir, "camera").apply { mkdirs() }
            val photoFile = File(cameraDir, "noviq_capture_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                photoFile
            )
            local.pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        }.onFailure {
            local.pendingCameraUri = null
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCameraCapture()
    }

    return remember(tts, geminiTtsEngine, speechRecognizer, context, hostView, args.viewModel, args.liveVoicePreset, args.liveVoiceSpeechRate) {
        ChatTutorMediaActions(
            onMicClick = {
                if (speechRecognizer == null) {
                    args.onOpenVoiceMode()
                } else if (local.isDictating) {
                    speechRecognizer.stopListening()
                    local.isDictating = false
                    local.micAmplitude = 0f
                    uiScope.launch { NoviqAudioFeedback.playDictationCue(starting = false) }
                } else {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) beginDictation() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
            onPickPhoto = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onLaunchCamera = {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) launchCameraCapture() else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            },
            onPickDocument = {
                documentPickerLauncher.launch(arrayOf("application/pdf", "text/*", "image/*"))
            },
            onPickScreenshot = {
                screenShotPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onCaptureCurrentView = {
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
                    args.viewModel.attachImage(captured, "Pantalla compartida de la app")
                }
            },
            onSpeakMessage = { id, content ->
                if (activeSpeakingMessageId == id && geminiTtsEngine.isSpeaking) {
                    geminiTtsEngine.stop()
                    runCatching { tts?.stop() }
                    activeSpeakingMessageId = null
                } else {
                    activeSpeakingMessageId = id
                    runCatching { tts?.stop() }
                    geminiTtsEngine.speak(
                        rawText = content,
                        voicePreset = args.liveVoicePreset,
                        speechRate = args.liveVoiceSpeechRate
                    )
                }
            }
        )
    }
}

@Composable
private fun ChatTutorMainStage(
    args: ChatTutorScreenArgs,
    local: ChatTutorLocalState,
    media: ChatTutorMediaActions,
    modifier: Modifier = Modifier
) {
    val messagesState by args.viewModel.messagesState.collectAsStateWithLifecycle()
    val pendingUserMessage by args.viewModel.pendingUserMessage.collectAsStateWithLifecycle()
    val streamingReply by args.viewModel.streamingReply.collectAsStateWithLifecycle()
    val isSending by args.viewModel.isSending.collectAsStateWithLifecycle()
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val hasConversationContent = messages.isNotEmpty() || pendingUserMessage != null || streamingReply != null || isSending
    val edgeScrimAlpha by animateFloatAsState(
        targetValue = if (hasConversationContent) 1f else 0f,
        animationSpec = if (args.reduceMotion) tween(0) else tween(320),
        label = "chat_edge_scrim_alpha"
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        ProgressiveBlurScrim(
            isTop = true,
            height = 104.dp,
            alphaMultiplier = edgeScrimAlpha,
            modifier = Modifier.align(Alignment.TopCenter)
        )
        ProgressiveBlurScrim(
            isTop = false,
            height = 72.dp,
            alphaMultiplier = edgeScrimAlpha * 0.85f,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            ChatTutorThreadHost(
                args = args,
                local = local,
                media = media,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
            ChatTutorBottomDock(
                args = args,
                local = local,
                media = media
            )
        }
    }
}

@Composable
private fun ChatTutorThreadHost(
    args: ChatTutorScreenArgs,
    local: ChatTutorLocalState,
    media: ChatTutorMediaActions,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            ChatTutorNoticesHost(args = args, local = local)
            ChatTutorConversationHost(
                args = args,
                local = local,
                media = media,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        }
        ChatTutorFloatingHeaderHost(
            args = args,
            local = local,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

@Composable
private fun ChatTutorFloatingHeaderHost(
    args: ChatTutorScreenArgs,
    local: ChatTutorLocalState,
    modifier: Modifier = Modifier
) {
    val selectedSubject by args.viewModel.selectedSubject.collectAsStateWithLifecycle()
    val deepReasoningEnabled by args.viewModel.deepReasoningEnabled.collectAsStateWithLifecycle()
    val isSending by args.viewModel.isSending.collectAsStateWithLifecycle()
    val todayUsage by args.viewModel.todayUsage.collectAsStateWithLifecycle()
    ChatTutorHeaderBar(
        visualVariant = args.visualVariant,
        iconStyle = args.iconStyle,
        selectedSubject = selectedSubject,
        assistantEngineMode = args.assistantEngineMode,
        deepReasoningEnabled = deepReasoningEnabled,
        isGuestMode = args.viewModel.isGuestMode,
        isSending = isSending,
        todayUsage = todayUsage,
        reduceMotion = args.reduceMotion,
        onOpenDrawer = args.onOpenDrawer,
        onOpenUsageSheet = { local.showUsageSheet = true },
        onOpenHistory = args.onOpenHistory,
        modifier = modifier
    )
}

@Composable
private fun ChatTutorNoticesHost(
    args: ChatTutorScreenArgs,
    local: ChatTutorLocalState
) {
    val deepReasoningEnabled by args.viewModel.deepReasoningEnabled.collectAsStateWithLifecycle()
    val todayUsage by args.viewModel.todayUsage.collectAsStateWithLifecycle()
    val limitNotice by args.viewModel.limitReachedNotice.collectAsStateWithLifecycle()
    val bannerError by args.viewModel.bannerError.collectAsStateWithLifecycle()
    val canRetryLastMessage by args.viewModel.canRetryLastMessage.collectAsStateWithLifecycle()
    val libraryNotice by args.viewModel.libraryNotice.collectAsStateWithLifecycle()
    ChatTutorNotices(
        assistantEngineMode = args.assistantEngineMode,
        deepReasoningEnabled = deepReasoningEnabled,
        todayUsage = todayUsage,
        limitNotice = limitNotice,
        bannerError = bannerError,
        canRetryLastMessage = canRetryLastMessage,
        copiedNotice = local.copiedNotice,
        libraryNotice = libraryNotice,
        onRetryLastMessage = { args.viewModel.retryLastMessage() },
        onDismissError = { args.viewModel.dismissError() },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ChatTutorConversationHost(
    args: ChatTutorScreenArgs,
    local: ChatTutorLocalState,
    media: ChatTutorMediaActions,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()
    val selectedSubject by args.viewModel.selectedSubject.collectAsStateWithLifecycle()
    val selectedMode by args.viewModel.selectedPedagogicalMode.collectAsStateWithLifecycle()
    val messagesState by args.viewModel.messagesState.collectAsStateWithLifecycle()
    val pendingUserMessage by args.viewModel.pendingUserMessage.collectAsStateWithLifecycle()
    val streamingReply by args.viewModel.streamingReply.collectAsStateWithLifecycle()
    val generatingSvgMessageIds by args.viewModel.generatingSvgMessageIds.collectAsStateWithLifecycle()
    val newlyGeneratedSvgIds by args.viewModel.newlyGeneratedSvgIds.collectAsStateWithLifecycle()
    val isSending by args.viewModel.isSending.collectAsStateWithLifecycle()
    val dynamicWelcome by args.viewModel.dynamicWelcome.collectAsStateWithLifecycle()
    val userProfile by args.viewModel.userProfile.collectAsStateWithLifecycle()

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val resolvedStudentName = (userProfile?.displayName?.takeIf { it.isNotBlank() } ?: args.studentDisplayName)
        .trim()
        .ifBlank { "Estudiante" }
    val resolvedStudentGrade = (userProfile?.gradeLevel?.takeIf { it.isNotBlank() } ?: args.studentGradeLevel)
        .trim()
        .ifBlank { "3° Secundaria" }

    LaunchedEffect(messages.size, pendingUserMessage, streamingReply) {
        val totalItems = messages.size +
            (if (pendingUserMessage != null) 1 else 0) +
            (if (streamingReply != null || isSending) 1 else 0)
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    ChatTutorConversationArea(
        listState = listState,
        messages = messages,
        pendingUserMessage = pendingUserMessage,
        streamingReply = streamingReply,
        isSending = isSending,
        dynamicWelcome = dynamicWelcome,
        selectedSubject = selectedSubject,
        selectedMode = selectedMode,
        resolvedStudentName = resolvedStudentName,
        studentPhotoUrl = args.studentPhotoUrl,
        resolvedStudentGrade = resolvedStudentGrade,
        visualVariant = args.visualVariant,
        iconStyle = args.iconStyle,
        reduceMotion = args.reduceMotion,
        inlineEditingMessageId = local.inlineEditingMessageId,
        inlineEditDraft = local.inlineEditDraft,
        generatingSvgMessageIds = generatingSvgMessageIds,
        newlyGeneratedSvgIds = newlyGeneratedSvgIds,
        onInlineDraftChange = { local.inlineEditDraft = it },
        onStartInlineEdit = { id, content ->
            local.inlineEditingMessageId = id
            local.inlineEditDraft = content
        },
        onConfirmInlineEdit = { id ->
            val updated = local.inlineEditDraft.trim()
            if (updated.isNotBlank()) {
                local.inlineEditingMessageId = null
                args.viewModel.editUserMessage(id, updated)
            }
        },
        onCancelInlineEdit = {
            local.inlineEditingMessageId = null
            local.inlineEditDraft = ""
        },
        onCopy = { content ->
            clipboard.setText(AnnotatedString(content))
            local.copiedNotice = true
        },
        onSpeak = media.onSpeakMessage,
        onSaveToLibrary = { args.viewModel.saveMessageToLibrary(it) },
        onConceptClicked = { local.selectedConceptTerm = it },
        onCreateDiagram = args.onCreateDiagramFromChat,
        onSummarize = args.onSummarizeMessage,
        onRefreshWelcome = { args.viewModel.refreshDynamicWelcome() },
        onSelectSubject = { args.viewModel.selectSubject(it) },
        onTopicSelected = { args.viewModel.sendMessage(it) },
        onOpenVoiceMode = args.onOpenVoiceMode,
        onOpenSubjectBoard = { local.showSubjectBoardSheet = true },
        onOpenReinforcement = args.onOpenReinforcement,
        modifier = modifier
    )
}

@Composable
private fun ChatTutorBottomDock(
    args: ChatTutorScreenArgs,
    local: ChatTutorLocalState,
    media: ChatTutorMediaActions
) {
    val haptics = LocalNoviqHaptics.current
    val selectedSubject by args.viewModel.selectedSubject.collectAsStateWithLifecycle()
    val selectedMode by args.viewModel.selectedPedagogicalMode.collectAsStateWithLifecycle()
    val deepReasoningEnabled by args.viewModel.deepReasoningEnabled.collectAsStateWithLifecycle()
    val isSending by args.viewModel.isSending.collectAsStateWithLifecycle()
    val attachedImage by args.viewModel.attachedImage.collectAsStateWithLifecycle()
    val attachedContextLabel by args.viewModel.attachedContextLabel.collectAsStateWithLifecycle()
    val todayUsage by args.viewModel.todayUsage.collectAsStateWithLifecycle()

    fun triggerSend() {
        if (isSending || todayUsage.isTextLimitReached) return
        if (local.inputText.isBlank() && attachedImage == null && attachedContextLabel.isNullOrBlank()) return
        haptics.confirm()
        local.showStarterPreview = false
        val textToSend = local.inputText
        val wasVoice = local.inputEnteredViaVoice
        local.inputText = ""
        local.inputEnteredViaVoice = false
        args.viewModel.sendMessage(textToSend, wasVoiceInput = wasVoice)
    }

    ChatTutorStarterPreview(
        visible = local.showStarterPreview && !isSending && !todayUsage.isTextLimitReached && local.inputText.isBlank(),
        selectedSubject = selectedSubject,
        reduceMotion = args.reduceMotion,
        onDismiss = { local.showStarterPreview = false },
        onPickPrompt = { prompt ->
            local.showStarterPreview = false
            local.inputText = ""
            local.inputEnteredViaVoice = false
            args.viewModel.sendMessage(prompt, wasVoiceInput = false)
        }
    )

    ChatTutorQuickAccessBar(
        selectedMode = selectedMode,
        deepReasoningEnabled = deepReasoningEnabled,
        isGuestMode = args.viewModel.isGuestMode,
        showSubjectBoardSheet = local.showSubjectBoardSheet,
        showStudyToolsSheet = local.showStudyToolsSheet,
        pomodoroRunning = local.pomodoroRunning,
        pomodoroRemainingSeconds = local.pomodoroRemainingSeconds,
        pomodoroTotalSeconds = local.pomodoroTotalSeconds,
        reduceMotion = args.reduceMotion,
        onOpenSubjectBoard = { local.showSubjectBoardSheet = true },
        onOpenReinforcement = args.onOpenReinforcement,
        onOpenStudyTools = { local.showStudyToolsSheet = true },
        onOpenStudentTools = args.onOpenStudentTools,
        onSelectMode = { args.viewModel.selectPedagogicalMode(it) },
        onToggleDeepReasoning = { args.viewModel.toggleDeepReasoning() }
    )

    ChatTutorComposerSection(
        inputText = local.inputText,
        attachedImage = attachedImage,
        attachedContextLabel = attachedContextLabel,
        isSending = isSending,
        isTextLimitReached = todayUsage.isTextLimitReached,
        isDictating = local.isDictating,
        micAmplitude = local.micAmplitude,
        showStarterPreview = local.showStarterPreview,
        reduceMotion = args.reduceMotion,
        onClearAttachment = { args.viewModel.clearAttachment() },
        onInputChange = { newValue ->
            local.inputText = newValue
            if (newValue.isNotEmpty()) local.showStarterPreview = false
            if (newValue.isBlank() || !local.isDictating) local.inputEnteredViaVoice = false
        },
        onOpenMediaSheet = { local.showMediaSheet = true },
        onMicClick = media.onMicClick,
        onTriggerSend = { triggerSend() },
        onToggleStarterPreview = { local.showStarterPreview = !local.showStarterPreview }
    )
}

@Composable
private fun ChatTutorModalsStage(
    args: ChatTutorScreenArgs,
    local: ChatTutorLocalState,
    media: ChatTutorMediaActions
) {
    val selectedSubject by args.viewModel.selectedSubject.collectAsStateWithLifecycle()
    val selectedMode by args.viewModel.selectedPedagogicalMode.collectAsStateWithLifecycle()
    val deepReasoningEnabled by args.viewModel.deepReasoningEnabled.collectAsStateWithLifecycle()
    val dynamicWelcome by args.viewModel.dynamicWelcome.collectAsStateWithLifecycle()
    val todayUsage by args.viewModel.todayUsage.collectAsStateWithLifecycle()
    val userProfile by args.viewModel.userProfile.collectAsStateWithLifecycle()
    val guestDeepReasoningNotice by args.viewModel.guestDeepReasoningNotice.collectAsStateWithLifecycle()

    if (local.showMediaSheet) {
        ChatTutorMediaToolsSheet(
            selectedSubject = selectedSubject,
            selectedMode = selectedMode,
            isGuestMode = args.viewModel.isGuestMode,
            deepReasoningEnabled = deepReasoningEnabled,
            onDismiss = { local.showMediaSheet = false },
            onPickPhoto = media.onPickPhoto,
            onLaunchCamera = media.onLaunchCamera,
            onOpenVoiceMode = args.onOpenVoiceMode,
            onPickDocument = media.onPickDocument,
            onOpenScreenShare = { local.showScreenShareSheet = true },
            onOpenSubjectBoard = { local.showSubjectBoardSheet = true },
            onCreateDiagram = {
                val seed = local.inputText.ifBlank {
                    dynamicWelcome.suggestions.firstOrNull() ?: selectedSubject.displayName
                }
                args.onCreateDiagramFromChat("Esquema educativo claro sobre: $seed")
            },
            onSelectAdaptiveLearning = { args.viewModel.selectPedagogicalMode(PedagogicalMode.ADAPTIVE_LEARNING) },
            onSelectGuidedLearning = { args.viewModel.selectPedagogicalMode(PedagogicalMode.GUIDED_LEARNING) },
            onToggleDeepReasoning = { args.viewModel.toggleDeepReasoning() },
            onOpenReinforcement = args.onOpenReinforcement,
            onOpenStudyTools = { local.showStudyToolsSheet = true },
            onOpenStudentTools = args.onOpenStudentTools,
            onOpenUsageSheet = { local.showUsageSheet = true }
        )
    }

    if (local.showStudyToolsSheet) {
        ChatTutorStudyToolsSheet(
            selectedSubject = selectedSubject,
            pomodoroTotalSeconds = local.pomodoroTotalSeconds,
            pomodoroRemainingSeconds = local.pomodoroRemainingSeconds,
            pomodoroRunning = local.pomodoroRunning,
            onDismiss = { local.showStudyToolsSheet = false },
            onSelectDuration = { seconds ->
                local.pomodoroRunning = false
                local.pomodoroTotalSeconds = seconds
                local.pomodoroRemainingSeconds = seconds
            },
            onToggleRunning = {
                if (local.pomodoroRemainingSeconds <= 0) {
                    local.pomodoroRemainingSeconds = local.pomodoroTotalSeconds
                }
                local.pomodoroRunning = !local.pomodoroRunning
            },
            onReset = {
                local.pomodoroRunning = false
                local.pomodoroRemainingSeconds = local.pomodoroTotalSeconds
            },
            onInsertFormulaPrompt = { prompt -> local.inputText = prompt }
        )
    }

    if (local.showSubjectBoardSheet) {
        InteractiveSubjectBoardSheet(
            initialSubject = selectedSubject,
            studentGradeLevel = userProfile?.gradeLevel ?: "3° Secundaria",
            reduceMotion = args.reduceMotion,
            onDismiss = { local.showSubjectBoardSheet = false },
            onExplainInChat = { subject, prompt ->
                args.viewModel.selectSubject(subject)
                args.viewModel.sendMessage(prompt)
            }
        )
    }

    local.selectedConceptTerm?.let { term ->
        ChatTutorConceptSheet(
            term = term,
            selectedSubject = selectedSubject,
            onDismiss = { local.selectedConceptTerm = null },
            onExplain = { prompt -> args.viewModel.sendMessage(prompt) },
            onCreateDiagram = args.onCreateDiagramFromChat,
            onSaveToFlashcards = args.onSaveConceptToFlashcards
        )
    }

    if (local.showUsageSheet) {
        val activeQuotaMode = DailyUsage.modeFromEngine(
            args.assistantEngineMode.name,
            !args.viewModel.isGuestMode && deepReasoningEnabled
        )
        UsageStatisticsSheet(
            todayUsage = todayUsage,
            activeMode = activeQuotaMode,
            reduceMotion = args.reduceMotion,
            onDismiss = { local.showUsageSheet = false }
        )
    }

    if (local.showScreenShareSheet) {
        ChatTutorScreenShareSheet(
            selectedSubject = selectedSubject,
            notesText = local.screenShareNotesText,
            onNotesChange = { local.screenShareNotesText = it },
            onDismiss = { local.showScreenShareSheet = false },
            onPickScreenshot = media.onPickScreenshot,
            onCaptureCurrentView = media.onCaptureCurrentView,
            onAttachRenderedNotes = { bmp ->
                args.viewModel.attachImage(bmp, "Pantalla compartida")
            }
        )
    }

    ChatTutorGuestLockDialog(
        notice = guestDeepReasoningNotice,
        reduceMotion = args.reduceMotion,
        onDismiss = { args.viewModel.dismissGuestDeepReasoningNotice() },
        onSignIn = {
            args.viewModel.dismissGuestDeepReasoningNotice()
            args.onSignInRequested()
        }
    )
}

@Composable
private fun ChatTutorNotices(
    assistantEngineMode: AssistantEngineMode,
    deepReasoningEnabled: Boolean,
    todayUsage: DailyUsage,
    limitNotice: String?,
    bannerError: String?,
    canRetryLastMessage: Boolean,
    copiedNotice: Boolean,
    libraryNotice: String?,
    onRetryLastMessage: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        val activeQuotaMode = DailyUsage.modeFromEngine(assistantEngineMode.name, deepReasoningEnabled)
        AnimatedVisibility(
            visible = limitNotice != null || !todayUsage.isModeAvailable(activeQuotaMode),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
            modifier = Modifier.padding(top = 74.dp)
        ) {
            Column {
                Spacer(modifier = Modifier.height(4.dp))
                QuotaLimitBanner(
                    message = limitNotice ?: todayUsage.friendlyLimitMessageFor(activeQuotaMode)
                )
            }
        }

        AnimatedVisibility(
            visible = bannerError != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
            modifier = Modifier.padding(
                top = if (limitNotice != null || !todayUsage.isModeAvailable(activeQuotaMode)) 4.dp else 74.dp
            )
        ) {
            Column {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = bannerError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        if (canRetryLastMessage) {
                            TextButton(onClick = onRetryLastMessage) {
                                Text(
                                    text = "Reintentar",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                        IconButton(onClick = onDismissError) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Cerrar aviso",
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = copiedNotice || libraryNotice != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 74.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.padding(top = 6.dp)
            ) {
                Text(
                    text = libraryNotice ?: "Explicación copiada al portapapeles",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun ChatTutorConversationArea(
    listState: androidx.compose.foundation.lazy.LazyListState,
    messages: List<StudyMessage>,
    pendingUserMessage: String?,
    streamingReply: String?,
    isSending: Boolean,
    dynamicWelcome: DynamicWelcomeContent,
    selectedSubject: SubjectArea,
    selectedMode: PedagogicalMode,
    resolvedStudentName: String,
    studentPhotoUrl: String?,
    resolvedStudentGrade: String,
    visualVariant: VisualVariant,
    iconStyle: IconMonochromeStyle,
    reduceMotion: Boolean,
    inlineEditingMessageId: String?,
    inlineEditDraft: String,
    generatingSvgMessageIds: Set<String>,
    newlyGeneratedSvgIds: Set<String>,
    onInlineDraftChange: (String) -> Unit,
    onStartInlineEdit: (String, String) -> Unit,
    onConfirmInlineEdit: (String) -> Unit,
    onCancelInlineEdit: () -> Unit,
    onCopy: (String) -> Unit,
    onSpeak: (String, String) -> Unit,
    onSaveToLibrary: (StudyMessage) -> Unit,
    onConceptClicked: (String) -> Unit,
    onCreateDiagram: (String) -> Unit,
    onSummarize: (String) -> Unit,
    onRefreshWelcome: () -> Unit,
    onSelectSubject: (SubjectArea) -> Unit,
    onTopicSelected: (String) -> Unit,
    onOpenVoiceMode: () -> Unit,
    onOpenSubjectBoard: () -> Unit,
    onOpenReinforcement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        val showEmpty = messages.isEmpty() && pendingUserMessage == null && streamingReply == null && !isSending
        AnimatedContent(
            targetState = showEmpty,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    fadeIn(tween(260)) togetherWith fadeOut(tween(180))
                }
            },
            label = "chat_empty_transition"
        ) { empty ->
            if (empty) {
                StudyWelcomeZone(
                    dynamicWelcome = dynamicWelcome,
                    selectedSubject = selectedSubject,
                    studentGradeLevel = resolvedStudentGrade,
                    visualVariant = visualVariant,
                    iconStyle = iconStyle,
                    reduceMotion = reduceMotion,
                    onRefreshWelcome = onRefreshWelcome,
                    onSelectSubject = onSelectSubject,
                    onTopicSelected = onTopicSelected,
                    onCreateDiagram = {
                        val seedTopic = dynamicWelcome.suggestions.firstOrNull()
                            ?: selectedSubject.sampleTopics.firstOrNull()
                            ?: selectedSubject.displayName
                        onCreateDiagram("Esquema educativo claro para secundaria sobre: $seedTopic")
                    },
                    onOpenVoiceMode = onOpenVoiceMode,
                    onOpenSubjectBoard = onOpenSubjectBoard,
                    onOpenReinforcement = onOpenReinforcement
                )
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(top = 86.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .progressiveEdgeMask(topFadeDp = 56.dp, bottomFadeDp = 44.dp)
                        .testTag("chat_messages_list")
                ) {
                    items(messages, key = { it.id.ifBlank { it.hashCode().toString() } }) { message ->
                        Box(modifier = if (reduceMotion) Modifier else Modifier.animateItem()) {
                            MessageBubble(
                                message = message,
                                studentDisplayName = resolvedStudentName,
                                studentPhotoUrl = studentPhotoUrl,
                                studentGradeLevel = resolvedStudentGrade,
                                isInlineEditing = inlineEditingMessageId == message.id,
                                inlineDraftText = if (inlineEditingMessageId == message.id) inlineEditDraft else "",
                                onInlineDraftChange = onInlineDraftChange,
                                onConfirmInlineEdit = { onConfirmInlineEdit(message.id) },
                                onCancelInlineEdit = onCancelInlineEdit,
                                isGeneratingSvg = message.id in generatingSvgMessageIds,
                                animateSvgReveal = message.id in newlyGeneratedSvgIds,
                                reduceMotion = reduceMotion,
                                onCopy = { onCopy(message.content) },
                                onSpeak = { onSpeak(message.id, message.content) },
                                onEdit = { onStartInlineEdit(message.id, message.content) },
                                onSaveToLibrary = { onSaveToLibrary(message) },
                                onConceptClicked = onConceptClicked,
                                onCreateDiagram = {
                                    val compactTopic = message.content
                                        .lineSequence()
                                        .firstOrNull { it.isNotBlank() }
                                        ?.replace("*", "")
                                        ?.replace("#", "")
                                        ?.trim()
                                        ?.take(120)
                                        ?: selectedSubject.displayName
                                    onCreateDiagram(
                                        "Esquema visual educativo (${selectedSubject.displayName}): $compactTopic"
                                    )
                                },
                                onSummarize = { onSummarize(message.content) }
                            )
                        }
                    }

                    pendingUserMessage?.let { optimisticPrompt ->
                        item(key = "pending_user_bubble") {
                            CompactToExpandSendBubble(
                                reduceMotion = reduceMotion,
                                modifier = if (reduceMotion) Modifier else Modifier.animateItem()
                            ) {
                                MessageBubble(
                                    message = StudyMessage(
                                        id = "pending_user",
                                        sender = MessageSender.USER.name,
                                        content = optimisticPrompt,
                                        pedagogicalMode = selectedMode.name
                                    ),
                                    studentDisplayName = resolvedStudentName,
                                    studentPhotoUrl = studentPhotoUrl,
                                    studentGradeLevel = resolvedStudentGrade,
                                    reduceMotion = reduceMotion,
                                    onCopy = {},
                                    onSpeak = {},
                                    onSaveToLibrary = {},
                                    onConceptClicked = {},
                                    onCreateDiagram = {},
                                    onSummarize = {}
                                )
                            }
                        }
                    }

                    if (streamingReply != null || isSending) {
                        item(key = "streaming_bubble") {
                            Box(modifier = if (reduceMotion) Modifier else Modifier.animateItem()) {
                                StreamingTutorBubble(
                                    text = streamingReply ?: "",
                                    reduceMotion = reduceMotion,
                                    onConceptClicked = onConceptClicked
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
private fun ChatTutorGuestLockDialog(
    notice: String?,
    reduceMotion: Boolean,
    onDismiss: () -> Unit,
    onSignIn: () -> Unit
) {
    val retainedGuestNotice = rememberRetainedValue(notice).orEmpty()
    NoviqAnimatedDialog(
        visible = notice != null,
        onDismissRequest = onDismiss,
        reduceMotion = reduceMotion,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Razonamiento Profundo bloqueado",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = retainedGuestNotice,
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onSignIn,
                modifier = Modifier.testTag("guest_lock_sign_in_button")
            ) {
                Text("Iniciar sesión con Google")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("guest_lock_dismiss_button")
            ) {
                Text("Seguir con modo Rápido")
            }
        },
        modifier = Modifier.testTag("guest_deep_reasoning_lock_dialog")
    )
}


@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudyWelcomeZone(
    dynamicWelcome: DynamicWelcomeContent,
    selectedSubject: SubjectArea,
    studentGradeLevel: String = "3° Secundaria",
    visualVariant: VisualVariant,
    iconStyle: IconMonochromeStyle,
    reduceMotion: Boolean,
    @Suppress("UNUSED_PARAMETER") onRefreshWelcome: () -> Unit,
    onSelectSubject: (SubjectArea) -> Unit,
    @Suppress("UNUSED_PARAMETER") onTopicSelected: (String) -> Unit,
    @Suppress("UNUSED_PARAMETER") onCreateDiagram: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenVoiceMode: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenSubjectBoard: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onOpenReinforcement: () -> Unit = {}
) {
    val haptics = LocalNoviqHaptics.current

    var showWelcomeLogo by remember { mutableStateOf(reduceMotion) }
    var showWelcomeText by remember { mutableStateOf(reduceMotion) }
    var showWelcomeSubjects by remember { mutableStateOf(reduceMotion) }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            showWelcomeLogo = true
            showWelcomeText = true
            showWelcomeSubjects = true
        } else {
            showWelcomeLogo = true
            kotlinx.coroutines.delay(90L)
            showWelcomeText = true
            kotlinx.coroutines.delay(90L)
            showWelcomeSubjects = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .progressiveEdgeMask(topFadeDp = 30.dp, bottomFadeDp = 24.dp)
            .verticalScroll(rememberScrollState())
            .padding(top = 80.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedVisibility(
            visible = showWelcomeLogo,
            enter = fadeIn(tween(340)) + scaleIn(
                initialScale = if (reduceMotion) 1f else 0.85f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
            )
        ) {
            BreathingNoviqLogo(
                variant = visualVariant,
                iconStyle = iconStyle,
                reduceMotion = reduceMotion,
                size = 76.dp,
                cornerRadius = 26.dp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        AnimatedVisibility(
            visible = showWelcomeText,
            enter = fadeIn(tween(320)) + slideInVertically(
                initialOffsetY = { if (reduceMotion) 0 else it / 4 },
                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
            )
        ) {
            AnimatedContent(
                targetState = dynamicWelcome,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        (fadeIn(tween(340)) + slideInVertically { it / 6 }) togetherWith fadeOut(tween(180))
                    }
                },
                label = "dynamic_welcome_text"
            ) { welcome ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    LyricRevealText(
                        text = welcome.greeting,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                        delayMillis = 0
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LyricRevealText(
                        text = welcome.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        delayMillis = 120
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Expandable circular icon subject selector filtered by Peruvian curriculum grade
        AnimatedVisibility(
            visible = showWelcomeSubjects,
            enter = fadeIn(tween(320)) + slideInVertically(
                initialOffsetY = { if (reduceMotion) 0 else it / 3 },
                animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
            )
        ) {
            val availableSubjects = remember(studentGradeLevel) {
                SubjectArea.availableForGrade(studentGradeLevel)
            }
            val isDarkCard = LocalIsDarkTheme.current
            val glassEnabled = LocalLiquidGlassConfig.current.enabled

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(horizontal = 12.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    availableSubjects.forEach { subject ->
                        val selected = selectedSubject == subject
                        val icon = when (subject) {
                            SubjectArea.MATEMATICA -> Icons.Rounded.Calculate
                            SubjectArea.BIOLOGIA -> Icons.Rounded.Biotech
                            SubjectArea.QUIMICA -> Icons.Rounded.Science
                            SubjectArea.FISICA -> Icons.Rounded.Bolt
                            SubjectArea.COMUNICACION -> Icons.AutoMirrored.Rounded.MenuBook
                        }
                        val cardColor by animateColorAsState(
                            targetValue = when {
                                glassEnabled && selected && isDarkCard -> Color(0xFF1D66E8).copy(alpha = 0.42f)
                                glassEnabled && selected -> Color(0xFFD8E8FF).copy(alpha = 0.90f)
                                glassEnabled && isDarkCard -> Color.White.copy(alpha = 0.12f)
                                glassEnabled -> Color.White.copy(alpha = 0.68f)
                                selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f)
                                else -> MaterialTheme.colorScheme.surface
                            },
                            animationSpec = if (reduceMotion) tween(0) else tween(260),
                            label = "subject_card_bg_${subject.name}"
                        )
                        val borderColor by animateColorAsState(
                            targetValue = when {
                                glassEnabled && selected && isDarkCard -> Color(0xFF7DD3FC).copy(alpha = 0.80f)
                                glassEnabled && selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
                                glassEnabled && isDarkCard -> Color.White.copy(alpha = 0.24f)
                                glassEnabled -> Color.White.copy(alpha = 0.90f)
                                selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.70f)
                            },
                            animationSpec = if (reduceMotion) tween(0) else tween(260),
                            label = "subject_card_border_${subject.name}"
                        )
                        val iconBg by animateColorAsState(
                            targetValue = when {
                                glassEnabled && selected && isDarkCard -> Color(0xFF7DD3FC).copy(alpha = 0.92f)
                                glassEnabled && selected -> MaterialTheme.colorScheme.primary
                                glassEnabled && isDarkCard -> Color(0xFF1D66E8).copy(alpha = 0.34f)
                                glassEnabled -> Color(0xFFDBEAFE).copy(alpha = 0.90f)
                                selected -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            },
                            animationSpec = if (reduceMotion) tween(0) else tween(260),
                            label = "subject_icon_bg_${subject.name}"
                        )
                        val iconTint by animateColorAsState(
                            targetValue = when {
                                glassEnabled && selected && isDarkCard -> Color(0xFF041028)
                                glassEnabled && selected -> Color.White
                                glassEnabled && isDarkCard -> Color(0xFF93E5FF)
                                glassEnabled -> MaterialTheme.colorScheme.primary
                                selected -> MaterialTheme.colorScheme.onPrimary
                                else -> MaterialTheme.colorScheme.primary
                            },
                            animationSpec = if (reduceMotion) tween(0) else tween(260),
                            label = "subject_icon_tint_${subject.name}"
                        )
                        val chipScale by animateFloatAsState(
                            targetValue = if (selected && !reduceMotion) 1.04f else 1f,
                            animationSpec = spring(dampingRatio = 0.74f, stiffness = 340f),
                            label = "subject_chip_scale_${subject.name}"
                        )

                        Surface(
                            shape = CircleShape,
                            color = cardColor,
                            border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
                            tonalElevation = if (glassEnabled) 0.dp else if (selected) 3.dp else 1.dp,
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .height(50.dp)
                                .graphicsLayer {
                                    scaleX = chipScale
                                    scaleY = chipScale
                                }
                                .animateContentSize(
                                    animationSpec = if (reduceMotion) tween(0) else spring(
                                        dampingRatio = 0.78f,
                                        stiffness = 340f
                                    )
                                )
                                .clip(CircleShape)
                                .minimumInteractiveComponentSize()
                                .noviqTactileClickable(
                                    reduceMotion = reduceMotion,
                                    pressedScale = 0.94f,
                                    onClick = {
                                        haptics.tap()
                                        onSelectSubject(subject)
                                    }
                                )
                                .testTag("subject_chip_${subject.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .then(
                                        if (selected) {
                                            Modifier.padding(start = 6.dp, end = 16.dp)
                                        } else {
                                            Modifier.width(50.dp)
                                        }
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = iconBg,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = subject.displayName,
                                            tint = iconTint,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                AnimatedVisibility(
                                    visible = selected,
                                    enter = if (reduceMotion) fadeIn(tween(0)) else (
                                        fadeIn(tween(200)) + expandHorizontally(
                                            animationSpec = spring(dampingRatio = 0.82f, stiffness = 340f)
                                        )
                                    ),
                                    exit = if (reduceMotion) fadeOut(tween(0)) else (
                                        fadeOut(tween(120)) + shrinkHorizontally(
                                            animationSpec = tween(140)
                                        )
                                    )
                                ) {
                                    Text(
                                        text = subject.shortName,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            glassEnabled && isDarkCard -> Color.White
                                            glassEnabled -> Color(0xFF0A162E)
                                            else -> MaterialTheme.colorScheme.onPrimaryContainer
                                        },
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(start = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    text = "${selectedSubject.displayName} · $studentGradeLevel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: StudyMessage,
    studentDisplayName: String = "Estudiante",
    studentPhotoUrl: String? = null,
    studentGradeLevel: String = "3° Secundaria",
    isInlineEditing: Boolean = false,
    inlineDraftText: String = "",
    onInlineDraftChange: (String) -> Unit = {},
    onConfirmInlineEdit: () -> Unit = {},
    onCancelInlineEdit: () -> Unit = {},
    isGeneratingSvg: Boolean = false,
    animateSvgReveal: Boolean = false,
    reduceMotion: Boolean = false,
    onCopy: () -> Unit,
    onSpeak: () -> Unit,
    onEdit: () -> Unit = {},
    onSaveToLibrary: () -> Unit,
    onConceptClicked: (String) -> Unit,
    onCreateDiagram: () -> Unit,
    onSummarize: () -> Unit = {}
) {
    val isUser = MessageSender.fromRaw(message.sender) == MessageSender.USER
    val isUni = AcademicTrack.isUniAdmission(studentGradeLevel)
    val shortStudentName = studentDisplayName.trim().substringBefore(" ").ifBlank { "Estudiante" }
    val gradeBadge = AcademicTrack.compactBadgeLabel(studentGradeLevel)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        val bubbleShape = RoundedCornerShape(
            topStart = 22.dp,
            topEnd = 22.dp,
            bottomStart = if (isUser) 22.dp else 6.dp,
            bottomEnd = if (isUser) 6.dp else 22.dp
        )
        SoftReliefSurface(
            shape = bubbleShape,
            containerColor = if (isUser) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            },
            elevation = if (isUser) 1.dp else 3.dp,
            showTexture = !isUser,
            modifier = Modifier
                .then(
                    if (isUser) {
                        Modifier
                            .widthIn(min = 104.dp, max = if (isInlineEditing) 340.dp else 296.dp)
                            .testTag("user_bubble_${message.id}")
                    } else {
                        Modifier.widthIn(max = 580.dp)
                    }
                )
                .animateContentSize()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = if (isUser) 12.dp else 14.dp, vertical = if (isUser) 10.dp else 14.dp),
                verticalArrangement = Arrangement.spacedBy(if (isUser) 6.dp else 8.dp)
            ) {
                Row(
                    modifier = if (isUser) Modifier else Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.spacedBy(8.dp) else Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isUser) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = shortStudentName.take(1).uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    if (!studentPhotoUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = studentPhotoUrl,
                                            contentDescription = "Foto de $shortStudentName",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = shortStudentName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                            ) {
                                Text(
                                    text = gradeBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    } else {
                        val tutorTitlePrefix = if (isUni) "Catedrático" else "Noviq"
                        Text(
                            text = "$tutorTitlePrefix · ${PedagogicalMode.fromRaw(message.pedagogicalMode).label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (isUser && message.id != "pending_user" && !isInlineEditing) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            if (message.isEdited) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                                    modifier = Modifier.padding(end = 2.dp)
                                ) {
                                    Text(
                                        text = "Editado",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = onCopy,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("copy_user_message_${message.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copiar mensaje",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            IconButton(
                                onClick = onEdit,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("edit_user_message_${message.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Editar mensaje",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    } else if (!isUser) {
                        Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                            IconButton(
                                onClick = onSaveToLibrary,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BookmarkAdd,
                                    contentDescription = "Guardar en Biblioteca",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = onSpeak,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Escuchar explicación",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = onCopy,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copiar texto",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (message.hasImageAttachment && isUser) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                    ) {
                        Text(
                            text = "Imagen de ejercicio adjunta",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (isUser) {
                    if (isInlineEditing) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = inlineDraftText,
                                onValueChange = onInlineDraftChange,
                                minLines = 1,
                                maxLines = 6,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("inline_edit_field_${message.id}")
                            )
                            Text(
                                text = "Si solo corriges ortografía sin cambiar la pregunta, no consume cupo.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = onCancelInlineEdit,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("cancel_inline_edit_${message.id}")
                                ) {
                                    Text("Cancelar", color = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                                Spacer(Modifier.width(4.dp))
                                Button(
                                    onClick = onConfirmInlineEdit,
                                    enabled = inlineDraftText.isNotBlank(),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("confirm_inline_edit_${message.id}")
                                ) {
                                    Text("Guardar")
                                }
                            }
                        }
                    } else {
                        Text(
                            text = message.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                } else {
                    if (message.visualGuideSvg.isNotBlank()) {
                        SvgDiagramCard(
                            svgMarkup = message.visualGuideSvg,
                            caption = message.visualGuideCaption.ifBlank { "Esquema SVG educativo" },
                            animateReveal = animateSvgReveal,
                            reduceMotion = reduceMotion
                        )
                    } else if (isGeneratingSvg) {
                        SvgGeneratingBanner(reduceMotion = reduceMotion)
                    } else if (message.visualGuidePath.isNotBlank()) {
                        VisualExplanationCard(
                            imagePath = message.visualGuidePath,
                            caption = message.visualGuideCaption.ifBlank { "Guía visual educativa" }
                        )
                    }

                    StudyRichText(
                        markdown = message.content,
                        textColor = MaterialTheme.colorScheme.onSurface,
                        accentColor = MaterialTheme.colorScheme.primary,
                        onConceptClicked = onConceptClicked
                    )
                }

                if (!isUser) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)
                    ) {
                        TextButton(
                            onClick = onSummarize,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("message_summarize_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Summarize,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Resumir",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        TextButton(
                            onClick = onCreateDiagram,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Buscar esquema",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VisualExplanationCard(
    imagePath: String,
    caption: String
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = imagePath) {
        value = withContext(Dispatchers.IO) {
            runCatching { BitmapFactory.decodeFile(imagePath) }.getOrNull()
        }
    }
    var showFullPreview by remember { mutableStateOf(false) }

    bitmap?.let { bmp ->
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showFullPreview = true }
                .testTag("visual_guide_image_card")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = caption,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Toca para ampliar",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        NoviqAnimatedOverlayDialog(
            visible = showFullPreview,
            onDismissRequest = { showFullPreview = false }
        ) { transitionState ->
            val glassEnabled = LocalLiquidGlassConfig.current.enabled
            val isDark = LocalIsDarkTheme.current
            AnimatedVisibility(
                visibleState = transitionState,
                enter = fadeIn(tween(240, easing = ExpressiveMotion.EmphasizedDecelerate)) +
                    scaleIn(initialScale = 0.90f, animationSpec = tween(260, easing = ExpressiveMotion.EmphasizedDecelerate)),
                exit = fadeOut(tween(180, easing = ExpressiveMotion.EmphasizedAccelerate)) +
                    scaleOut(targetScale = 0.92f, animationSpec = tween(180, easing = ExpressiveMotion.EmphasizedAccelerate)),
                modifier = Modifier
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(20.dp)
            ) {
                SoftReliefSurface(
                    shape = RoundedCornerShape(26.dp),
                    containerColor = when {
                        glassEnabled && isDark -> Color(0xFF0A1833).copy(alpha = 0.92f)
                        glassEnabled -> Color(0xFFF5F9FF).copy(alpha = 0.96f)
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = caption,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 520.dp)
                                .clip(RoundedCornerShape(18.dp))
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = caption,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { showFullPreview = false }) {
                                Text("Cerrar")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactToExpandSendBubble(
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var expanded by remember(reduceMotion) { mutableStateOf(reduceMotion) }
    LaunchedEffect(reduceMotion) {
        if (!reduceMotion) expanded = true
    }
    if (reduceMotion) {
        Box(modifier = modifier) { content() }
    } else {
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(190, easing = ExpressiveMotion.EmphasizedDecelerate)) +
                scaleIn(
                    initialScale = 0.68f,
                    transformOrigin = TransformOrigin(0.95f, 0.92f),
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 560f)
                ) +
                expandVertically(
                    expandFrom = Alignment.Bottom,
                    animationSpec = spring(dampingRatio = 0.80f, stiffness = 520f)
                ),
            modifier = modifier
        ) {
            content()
        }
    }
}

@Composable
private fun StreamingTutorBubble(
    text: String,
    reduceMotion: Boolean,
    onConceptClicked: (String) -> Unit
) {
    val hasStreamContent = text.isNotBlank() && text != "Pensando para guiarte paso a paso…"
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary

    val wavePhase = if (reduceMotion) {
        0.5f
    } else {
        val inf = rememberInfiniteTransition(label = "stream_wave_dot")
        val p by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1050, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "wave_dot_phase"
        )
        p
    }

    // Morph sound-wave ripples into a focused luminous dot before expanding to full answer
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = if (reduceMotion) {
                    tween(0)
                } else {
                    spring(dampingRatio = 0.78f, stiffness = 360f)
                }
            ),
        horizontalArrangement = Arrangement.Start
    ) {
        AnimatedContent(
            targetState = hasStreamContent,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else {
                    (scaleIn(
                        initialScale = 0.14f,
                        transformOrigin = TransformOrigin(0.06f, 0.25f),
                        animationSpec = spring(dampingRatio = 0.74f, stiffness = 340f)
                    ) + fadeIn(tween(260, easing = ExpressiveMotion.EmphasizedDecelerate))) togetherWith
                        (scaleOut(
                            targetScale = 0.22f,
                            transformOrigin = TransformOrigin(0.2f, 0.5f),
                            animationSpec = tween(160)
                        ) + fadeOut(tween(150)))
                }
            },
            label = "stream_wave_to_expand"
        ) { expanded ->
            if (!expanded) {
                SoftReliefSurface(
                    shape = CircleShape,
                    elevation = 2.dp,
                    modifier = Modifier.padding(vertical = 2.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(34.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            WaterDropRippleIndicator(
                                isActive = true,
                                reduceMotion = reduceMotion,
                                size = 34.dp
                            )
                            // Central luminous dot that the waves converge into before expanding
                            Canvas(modifier = Modifier.size(14.dp)) {
                                val dotScale = if (reduceMotion) 1f else 0.72f + 0.52f * wavePhase
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            primary,
                                            tertiary.copy(alpha = 0.65f),
                                            Color.Transparent
                                        )
                                    ),
                                    radius = size.minDimension * 0.5f * dotScale
                                )
                            }
                        }
                        // Soft rhythmic sound-wave bars shrinking gracefully toward the dot pulse
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val heights = listOf(0.45f, 0.9f, 0.65f, 1.0f, 0.5f)
                            heights.forEachIndexed { idx, base ->
                                val phaseOffset = kotlin.math.sin(wavePhase * Math.PI + idx * 0.75).toFloat()
                                val barH = (6f + (10f * base) * (0.45f + 0.55f * kotlin.math.abs(phaseOffset))).dp
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(barH)
                                        .clip(CircleShape)
                                        .background(
                                            if (idx % 2 == 0) primary else tertiary.copy(alpha = 0.85f)
                                        )
                                )
                            }
                        }
                        Text(
                            text = "Pensando…",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            } else {
                SoftReliefSurface(
                    shape = RoundedCornerShape(topStart = 8.dp, topEnd = 26.dp, bottomEnd = 26.dp, bottomStart = 26.dp),
                    elevation = 3.dp,
                    modifier = Modifier
                        .widthIn(max = 580.dp)
                        .animateContentSize(
                            animationSpec = if (reduceMotion) {
                                tween(0)
                            } else {
                                spring(dampingRatio = 0.82f, stiffness = 380f)
                            }
                        )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(22.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                WaterDropRippleIndicator(
                                    isActive = true,
                                    reduceMotion = reduceMotion,
                                    size = 22.dp
                                )
                            }
                            Text(
                                text = "Noviq está escribiendo…",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        StudyRichText(
                            markdown = text,
                            textColor = MaterialTheme.colorScheme.onSurface,
                            accentColor = MaterialTheme.colorScheme.primary,
                            onConceptClicked = onConceptClicked
                        )
                    }
                }
            }
        }
    }
}

private fun decodeUriToBitmap(context: Context, uri: Uri): Bitmap? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.isMutableRequired = true
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
    } catch (_: Exception) {
        null
    }
}

private fun resolveChatDocumentDisplayName(context: Context, uri: Uri): String {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else null
        }
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment.orEmpty().ifBlank { "Archivo compartido" }
}

private fun readChatDocumentSnippet(context: Context, uri: Uri): String {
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

