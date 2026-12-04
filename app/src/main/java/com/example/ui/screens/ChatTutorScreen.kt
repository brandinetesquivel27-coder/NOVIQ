package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.delay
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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Draw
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
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.foundation.border
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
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
import com.example.R
import com.example.core.audio.NoviqAudioFeedback
import com.example.core.haptics.LocalNoviqHaptics
import com.example.data.model.DailyUsage
import com.example.data.model.MessageSender
import com.example.data.model.PedagogicalMode
import com.example.data.model.StudyMessage
import com.example.data.model.SubjectArea
import com.example.data.model.UiState
import com.example.data.remote.DynamicWelcomeContent
import com.example.data.repository.AssistantEngineMode
import com.example.data.repository.IconMonochromeStyle
import com.example.data.repository.VisualVariant
import com.example.data.repository.VoiceProfile
import com.example.ui.components.BreathingNoviqLogo
import com.example.ui.components.ExpressiveFloatingPillBar
import com.example.ui.components.HorizontalScrollFadeRow
import com.example.ui.components.InteractiveSubjectBoardSheet
import com.example.ui.components.NoviqLogoBadge
import com.example.ui.components.ProgressiveBlurScrim
import com.example.ui.components.QuotaLimitBanner
import com.example.ui.components.QuotaStatusPill
import com.example.ui.components.SoftReliefSurface
import com.example.ui.components.StudyRichText
import com.example.ui.components.UsageStatisticsSheet
import com.example.ui.components.WaterDropRippleIndicator
import com.example.ui.components.progressiveEdgeMask
import com.example.ui.viewmodel.TutorViewModel
import com.example.voice.HeyNoviqWakeState
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatTutorScreen(
    viewModel: TutorViewModel,
    visualVariant: VisualVariant,
    iconStyle: IconMonochromeStyle,
    voiceProfile: VoiceProfile,
    voiceSpeechRate: Float,
    voiceName: String = "",
    reduceMotion: Boolean,
    assistantEngineMode: AssistantEngineMode = AssistantEngineMode.FAST_LITE,
    responseRippleSoundEnabled: Boolean = false,
    onOpenDrawer: () -> Unit,
    onOpenVoiceMode: () -> Unit,
    onCreateDiagramFromChat: (String) -> Unit = {},
    onOpenReinforcement: () -> Unit = {},
    onOpenStudentTools: () -> Unit = {},
    onSummarizeMessage: (String) -> Unit = {},
    onSaveConceptToFlashcards: (String, SubjectArea) -> Unit = { _, _ -> },
    onSignInRequested: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptics = LocalNoviqHaptics.current
    val uiScope = rememberCoroutineScope()

    val selectedSubject by viewModel.selectedSubject.collectAsStateWithLifecycle()
    val selectedMode by viewModel.selectedPedagogicalMode.collectAsStateWithLifecycle()
    val deepReasoningEnabled by viewModel.deepReasoningEnabled.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val pendingUserMessage by viewModel.pendingUserMessage.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val isSending by viewModel.isSending.collectAsStateWithLifecycle()
    val attachedImage by viewModel.attachedImage.collectAsStateWithLifecycle()
    val todayUsage by viewModel.todayUsage.collectAsStateWithLifecycle()
    val bannerError by viewModel.bannerError.collectAsStateWithLifecycle()
    val canRetryLastMessage by viewModel.canRetryLastMessage.collectAsStateWithLifecycle()
    val limitNotice by viewModel.limitReachedNotice.collectAsStateWithLifecycle()
    val guestDeepReasoningNotice by viewModel.guestDeepReasoningNotice.collectAsStateWithLifecycle()
    val libraryNotice by viewModel.libraryNotice.collectAsStateWithLifecycle()
    val dynamicWelcome by viewModel.dynamicWelcome.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()

    var inputText by remember { mutableStateOf("") }
    var baseInputBeforeDictation by remember { mutableStateOf("") }
    var showMediaSheet by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var copiedNotice by remember { mutableStateOf(false) }
    var isDictating by remember { mutableStateOf(false) }
    var micAmplitude by remember { mutableFloatStateOf(0f) }
    var selectedConceptTerm by remember { mutableStateOf<String?>(null) }
    var showUsageSheet by remember { mutableStateOf(false) }
    var showSubjectBoardSheet by remember { mutableStateOf(false) }
    var showStudyToolsSheet by remember { mutableStateOf(false) }
    var pomodoroTotalSeconds by remember { mutableIntStateOf(25 * 60) }
    var pomodoroRemainingSeconds by remember { mutableIntStateOf(25 * 60) }
    var pomodoroRunning by remember { mutableStateOf(false) }

    LaunchedEffect(pomodoroRunning) {
        while (pomodoroRunning && pomodoroRemainingSeconds > 0) {
            delay(1_000L)
            pomodoroRemainingSeconds -= 1
            if (pomodoroRemainingSeconds <= 0) {
                pomodoroRunning = false
                haptics.confirm()
                NoviqAudioFeedback.playGentleWaterDropChime()
            }
        }
    }

    LaunchedEffect(copiedNotice) {
        if (copiedNotice) {
            kotlinx.coroutines.delay(2000)
            copiedNotice = false
        }
    }

    LaunchedEffect(libraryNotice) {
        if (libraryNotice != null) {
            kotlinx.coroutines.delay(2200)
            viewModel.clearLibraryNotice()
        }
    }

    val hasStreamingText = !streamingReply.isNullOrBlank()
    LaunchedEffect(hasStreamingText, responseRippleSoundEnabled) {
        if (hasStreamingText && responseRippleSoundEnabled) {
            NoviqAudioFeedback.playGentleWaterDropChime()
        }
    }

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

    LaunchedEffect(ttsReady, voiceProfile, voiceSpeechRate, voiceName) {
        if (ttsReady && tts != null) {
            delay(150L)
            runCatching {
                tts.setSpeechRate(voiceSpeechRate)
                tts.setPitch(voiceProfile.pitch)
                val voices = runCatching { tts.voices }.getOrNull().orEmpty()
                val selectedVoice = if (voiceName.isNotBlank()) {
                    voices.firstOrNull { it.name == voiceName }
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

    val speechRecognizer = remember(context) {
        runCatching {
            if (SpeechRecognizer.isRecognitionAvailable(context)) {
                SpeechRecognizer.createSpeechRecognizer(context)
            } else {
                null
            }
        }.getOrNull()
    }

    LaunchedEffect(isDictating) {
        HeyNoviqWakeState.setInAppMicBusy(isDictating)
    }

    DisposableEffect(tts, speechRecognizer) {
        onDispose {
            HeyNoviqWakeState.setInAppMicBusy(false)
            runCatching { tts?.stop() }
            runCatching { tts?.shutdown() }
            runCatching { speechRecognizer?.destroy() }
        }
    }

    fun beginDictation() {
        val recognizer = speechRecognizer ?: return
        baseInputBeforeDictation = inputText.trim()
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isDictating = true
                micAmplitude = 0.2f
                uiScope.launch { NoviqAudioFeedback.playDictationCue(starting = true) }
            }

            override fun onBeginningOfSpeech() {}

            override fun onRmsChanged(rmsdB: Float) {
                micAmplitude = ((rmsdB + 2f) / 12f).coerceIn(0.08f, 1f)
            }

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                isDictating = false
                micAmplitude = 0f
                uiScope.launch { NoviqAudioFeedback.playDictationCue(starting = false) }
            }

            override fun onError(error: Int) {
                isDictating = false
                micAmplitude = 0f
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (partial.isNotBlank()) {
                    inputText = if (baseInputBeforeDictation.isBlank()) {
                        partial
                    } else {
                        "$baseInputBeforeDictation $partial"
                    }
                }
            }

            override fun onResults(results: Bundle?) {
                isDictating = false
                micAmplitude = 0f
                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (spoken.isNotBlank()) {
                    inputText = if (baseInputBeforeDictation.isBlank()) {
                        spoken
                    } else {
                        "$baseInputBeforeDictation $spoken"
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
        if (granted) {
            beginDictation()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            decodeUriToBitmap(context, uri)?.let { viewModel.attachImage(it) }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            decodeUriToBitmap(context, uri)?.let { viewModel.attachImage(it) }
        }
        pendingCameraUri = null
    }

    fun launchCameraCapture() {
        val cameraDir = File(context.cacheDir, "camera").apply { mkdirs() }
        val photoFile = File(cameraDir, "noviq_capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        )
        pendingCameraUri = uri
        takePictureLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        }
    }

    val listState = rememberLazyListState()
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(messages.size, pendingUserMessage, streamingReply) {
        val totalItems = messages.size +
            (if (pendingUserMessage != null) 1 else 0) +
            (if (streamingReply != null || isSending) 1 else 0)
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    fun triggerSend() {
        if (isSending || todayUsage.isTextLimitReached) return
        if (inputText.isBlank() && attachedImage == null) return
        haptics.confirm()
        val textToSend = inputText
        inputText = ""
        viewModel.sendMessage(textToSend)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            // Notices + Main Conversation Thread framed by top/bottom progressive blur
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Reserve space beneath floating M3 Expressive header while letting thread scroll smoothly under blur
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
                                        TextButton(onClick = { viewModel.retryLastMessage() }) {
                                            Text(
                                                text = "Reintentar",
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                    }
                                    IconButton(onClick = { viewModel.dismissError() }) {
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

                    // Main Conversation Thread or Dynamic Generative Neon Welcome
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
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
                            visualVariant = visualVariant,
                            iconStyle = iconStyle,
                            reduceMotion = reduceMotion,
                            onRefreshWelcome = { viewModel.refreshDynamicWelcome() },
                            onSelectSubject = { viewModel.selectSubject(it) },
                            onTopicSelected = { topic -> viewModel.sendMessage(topic) },
                            onCreateDiagram = {
                                val seedTopic = dynamicWelcome.suggestions.firstOrNull()
                                    ?: selectedSubject.sampleTopics.firstOrNull()
                                    ?: selectedSubject.displayName
                                onCreateDiagramFromChat("Esquema educativo claro para secundaria sobre: $seedTopic")
                            },
                            onOpenVoiceMode = onOpenVoiceMode,
                            onOpenSubjectBoard = { showSubjectBoardSheet = true },
                            onOpenReinforcement = onOpenReinforcement
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(top = 82.dp, bottom = 22.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .progressiveEdgeMask(topFadeDp = 36.dp, bottomFadeDp = 24.dp)
                                .testTag("chat_messages_list")
                        ) {
                            items(messages, key = { it.id.ifBlank { it.hashCode().toString() } }) { message ->
                                Box(modifier = if (reduceMotion) Modifier else Modifier.animateItem()) {
                                    MessageBubble(
                                        message = message,
                                        onCopy = {
                                            clipboard.setText(AnnotatedString(message.content))
                                            copiedNotice = true
                                        },
                                        onSpeak = {
                                            if (ttsReady && tts != null) {
                                                runCatching {
                                                    tts.speak(
                                                        message.content.replace("*", ""),
                                                        TextToSpeech.QUEUE_FLUSH,
                                                        null,
                                                        "chat_msg_${message.id}"
                                                    )
                                                }
                                            }
                                        },
                                        onSaveToLibrary = {
                                            viewModel.saveMessageToLibrary(message)
                                        },
                                        onConceptClicked = { term ->
                                            selectedConceptTerm = term
                                        },
                                        onCreateDiagram = {
                                            val compactTopic = message.content
                                                .lineSequence()
                                                .firstOrNull { it.isNotBlank() }
                                                ?.replace("*", "")
                                                ?.replace("#", "")
                                                ?.trim()
                                                ?.take(120)
                                                ?: selectedSubject.displayName
                                            onCreateDiagramFromChat(
                                                "Esquema visual educativo (${selectedSubject.displayName}): $compactTopic"
                                            )
                                        },
                                        onSummarize = {
                                            onSummarizeMessage(message.content)
                                        }
                                    )
                                }
                            }

                            pendingUserMessage?.let { optimisticPrompt ->
                                item(key = "pending_user_bubble") {
                                    Box(modifier = if (reduceMotion) Modifier else Modifier.animateItem()) {
                                        MessageBubble(
                                            message = StudyMessage(
                                                id = "pending_user",
                                                sender = MessageSender.USER.name,
                                                content = optimisticPrompt,
                                                pedagogicalMode = selectedMode.name
                                            ),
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
                                            text = streamingReply ?: "Pensando para guiarte paso a paso…",
                                            reduceMotion = reduceMotion,
                                            onConceptClicked = { selectedConceptTerm = it }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                }
                }

                // Floating M3 Expressive Pill Header
                ExpressiveFloatingPillBar(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(top = 8.dp, start = 2.dp, end = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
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
                                    .testTag("open_drawer_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Menu,
                                    contentDescription = "Abrir menú lateral e historial",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            NoviqLogoBadge(
                                variant = visualVariant,
                                iconStyle = iconStyle,
                                isSelected = isSending,
                                reduceMotion = reduceMotion,
                                size = 34.dp,
                                cornerRadius = 10.dp
                            )
                            Column(modifier = Modifier.padding(start = 6.dp)) {
                                Text(
                                    text = "Noviq",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val engineBadge = when {
                                    !viewModel.isGuestMode && (deepReasoningEnabled || assistantEngineMode == AssistantEngineMode.DEEP_ARGON) ->
                                        "3.8 Flash + Decision"
                                    else -> "3.5 Flash Lite"
                                }
                                Text(
                                    text = "${selectedSubject.shortName} · $engineBadge",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        val activeQuotaMode = DailyUsage.modeFromEngine(assistantEngineMode.name, deepReasoningEnabled)
                        val usedPct = todayUsage.displayedUsedPercent()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            QuotaStatusPill(
                                label = "Uso",
                                usedPercent = usedPct,
                                isWarning = usedPct >= 85 || !todayUsage.isModeAvailable(activeQuotaMode),
                                onClick = { showUsageSheet = true }
                            )
                            IconButton(
                                onClick = {
                                    haptics.tap()
                                    viewModel.startNewSession()
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("new_session_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddComment,
                                    contentDescription = "Nuevo chat",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Discrete Pedagogical Quick Access Chips
            val modeChipsScroll = rememberScrollState()
            HorizontalScrollFadeRow(
                scrollState = modeChipsScroll,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(modeChipsScroll),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = showSubjectBoardSheet,
                        onClick = {
                            haptics.tap()
                            showSubjectBoardSheet = true
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Draw,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text("Pizarra", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                        },
                        modifier = Modifier.testTag("open_subject_board_chip")
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            haptics.tap()
                            onOpenReinforcement()
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.TrackChanges,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text("Refuerzo", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                        },
                        modifier = Modifier.testTag("open_reinforcement_chip")
                    )
                    val pomodoroLabel = if (pomodoroRunning || pomodoroRemainingSeconds < pomodoroTotalSeconds) {
                        val mins = pomodoroRemainingSeconds / 60
                        val secs = pomodoroRemainingSeconds % 60
                        String.format(Locale.forLanguageTag("es-419"), "%02d:%02d", mins, secs)
                    } else {
                        "Enfoque"
                    }
                    FilterChip(
                        selected = showStudyToolsSheet || pomodoroRunning,
                        onClick = {
                            haptics.tap()
                            showStudyToolsSheet = true
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(pomodoroLabel, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                        },
                        modifier = Modifier.testTag("open_study_tools_chip")
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            haptics.tap()
                            onOpenStudentTools()
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Style,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text("Resúmenes y Fichas", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                        },
                        modifier = Modifier.testTag("open_student_tools_page_chip")
                    )
                    listOf(
                        PedagogicalMode.STEP_BY_STEP,
                        PedagogicalMode.GUIDED_LEARNING,
                        PedagogicalMode.HINT,
                        PedagogicalMode.REASONING_CHECK
                    ).forEach { mode ->
                        val icon = when (mode) {
                            PedagogicalMode.STEP_BY_STEP -> Icons.Rounded.School
                            PedagogicalMode.GUIDED_LEARNING -> Icons.AutoMirrored.Rounded.MenuBook
                            PedagogicalMode.HINT -> Icons.Rounded.Lightbulb
                            else -> Icons.Rounded.Psychology
                        }
                        val isSelected = selectedMode == mode
                        val chipScale by animateFloatAsState(
                            targetValue = if (isSelected && !reduceMotion) 1.04f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "mode_chip_scale"
                        )
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                haptics.tap()
                                viewModel.selectPedagogicalMode(mode)
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(mode.label, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                            },
                            modifier = Modifier
                                .scale(chipScale)
                                .testTag("mode_chip_${mode.name.lowercase()}")
                        )
                    }
                    FilterChip(
                        selected = !viewModel.isGuestMode && deepReasoningEnabled,
                        onClick = {
                            haptics.tap()
                            viewModel.toggleDeepReasoning()
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (viewModel.isGuestMode) Icons.Rounded.Lock else Icons.Rounded.TravelExplore,
                                contentDescription = if (viewModel.isGuestMode) "Bloqueado en modo invitado" else null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = if (viewModel.isGuestMode) "Profundo · Cuenta" else "Deep Research",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        modifier = Modifier.testTag("deep_reasoning_chip")
                    )
                }
            }

            // Attached Image Preview
            AnimatedVisibility(
                visible = attachedImage != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                attachedImage?.let { bmp ->
                    SoftReliefSurface(
                        shape = RoundedCornerShape(16.dp),
                        elevation = 2.dp,
                        showTexture = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Imagen de ejercicio adjunta",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ejercicio adjunto listo",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Noviq analizará tu foto paso a paso",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { viewModel.clearAttachment() }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Quitar imagen adjunta"
                                )
                            }
                        }
                    }
                }
            }

            // Clean 3D Composer: Tools (+), Camera, Animated Mic & Animated Send
            val canSend = !isSending && !todayUsage.isTextLimitReached && (inputText.isNotBlank() || attachedImage != null)
            val sendButtonState = when {
                isSending -> SendButtonVisualState.SENDING
                canSend -> SendButtonVisualState.READY
                else -> SendButtonVisualState.IDLE
            }
            val sendContainerColor by animateColorAsState(
                targetValue = when (sendButtonState) {
                    SendButtonVisualState.READY -> MaterialTheme.colorScheme.primary
                    SendButtonVisualState.SENDING -> MaterialTheme.colorScheme.primaryContainer
                    SendButtonVisualState.IDLE -> MaterialTheme.colorScheme.surfaceVariant
                },
                animationSpec = if (reduceMotion) tween(0) else tween(220),
                label = "send_container_color"
            )
            val sendScale by animateFloatAsState(
                targetValue = if (sendButtonState == SendButtonVisualState.READY && !reduceMotion) 1.06f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "send_scale"
            )

            val glowPhase = if (reduceMotion) {
                0.35f
            } else {
                val glowTransition = rememberInfiniteTransition(label = "composer_glow")
                val anim by glowTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(3200, easing = androidx.compose.animation.core.LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "composer_glow_sweep"
                )
                anim
            }
            val glowColors = listOf(
                MaterialTheme.colorScheme.primary,
                Color(0xFF38BDF8),
                MaterialTheme.colorScheme.tertiary,
                Color(0xFFA855F7),
                MaterialTheme.colorScheme.primary
            )
            val isComposerActive = inputText.isNotBlank() || isDictating || attachedImage != null

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .drawBehind {
                        val shift = glowPhase * size.width
                        val haloBrush = Brush.linearGradient(
                            colors = glowColors,
                            start = Offset(-size.width * 0.5f + shift, 0f),
                            end = Offset(size.width * 1.2f + shift, size.height)
                        )
                        val r = 28.dp.toPx()
                        drawRoundRect(
                            brush = haloBrush,
                            cornerRadius = CornerRadius(r, r),
                            alpha = if (isComposerActive) 0.24f else 0.12f,
                            style = Stroke(width = if (isComposerActive) 8.dp.toPx() else 5.dp.toPx())
                        )
                    }
                    .border(
                        width = if (isComposerActive) 1.7.dp else 1.15.dp,
                        brush = Brush.linearGradient(
                            colors = glowColors.map { it.copy(alpha = if (isComposerActive) 0.92f else 0.58f) },
                            start = Offset(-200f + glowPhase * 600f, 0f),
                            end = Offset(500f + glowPhase * 600f, 180f)
                        ),
                        shape = RoundedCornerShape(28.dp)
                    )
            ) {
                SoftReliefSurface(
                    shape = RoundedCornerShape(28.dp),
                    elevation = 0.dp,
                    showTexture = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize()
                ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = {
                            haptics.tap()
                            showMediaSheet = true
                        },
                        enabled = !isSending && !todayUsage.isTextLimitReached,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("attach_image_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Herramientas, cámara o adjuntar ejercicio",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    AnimatedDictateMicButton(
                        isDictating = isDictating,
                        amplitude = micAmplitude,
                        reduceMotion = reduceMotion,
                        enabled = !isSending && !todayUsage.isTextLimitReached,
                        onClick = {
                            haptics.tap()
                            if (speechRecognizer == null) {
                                onOpenVoiceMode()
                            } else if (isDictating) {
                                speechRecognizer.stopListening()
                                isDictating = false
                                micAmplitude = 0f
                                uiScope.launch { NoviqAudioFeedback.playDictationCue(starting = false) }
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    beginDictation()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        }
                    )

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(
                                text = when {
                                    todayUsage.isTextLimitReached -> "Límite diario completado"
                                    isDictating -> "Escuchando tu voz…"
                                    else -> stringResource(R.string.chat_input_hint)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        enabled = !todayUsage.isTextLimitReached,
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { triggerSend() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            disabledBorderColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_input_field")
                    )

                    Surface(
                        shape = CircleShape,
                        color = sendContainerColor,
                        modifier = Modifier
                            .padding(end = 2.dp, bottom = 2.dp)
                            .scale(sendScale)
                            .size(48.dp)
                    ) {
                        IconButton(
                            onClick = { triggerSend() },
                            enabled = canSend,
                            modifier = Modifier.testTag("send_message_button")
                        ) {
                            AnimatedContent(
                                targetState = sendButtonState,
                                transitionSpec = {
                                    if (reduceMotion) {
                                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                    } else {
                                        (fadeIn(tween(180)) + scaleIn(initialScale = 0.72f)) togetherWith
                                            (fadeOut(tween(140)) + scaleOut(targetScale = 0.72f))
                                    }
                                },
                                label = "send_icon_morph"
                            ) { state ->
                                when (state) {
                                    SendButtonVisualState.SENDING -> CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.2.dp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )

                                    SendButtonVisualState.READY -> Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Enviar consulta a Noviq",
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )

                                    SendButtonVisualState.IDLE -> Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = "Escribe para enviar",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }

    if (showMediaSheet) {
        ModalBottomSheet(onDismissRequest = { showMediaSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top quick tiles inspired by reference sheet (Fotos, Cámara, Voz)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                haptics.tap()
                                showMediaSheet = false
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Fotos",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                haptics.tap()
                                showMediaSheet = false
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    launchCameraCapture()
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Cámara",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                haptics.tap()
                                showMediaSheet = false
                                onOpenVoiceMode()
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RecordVoiceOver,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Voz",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Clean tool rows matching reference bottom sheet
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.tap()
                            showMediaSheet = false
                            showSubjectBoardSheet = true
                        }
                        .testTag("sheet_subject_board_button")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Draw, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Pizarra interactiva (${selectedSubject.shortName})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Gráficas, pirámides 3D, célula, vectores y organizadores visuales", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.tap()
                            showMediaSheet = false
                            val seed = inputText.ifBlank {
                                dynamicWelcome.suggestions.firstOrNull() ?: selectedSubject.displayName
                            }
                            onCreateDiagramFromChat("Esquema educativo claro sobre: $seed")
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Esquemas e imágenes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Buscar imágenes y esquemas en Google", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selectedMode == PedagogicalMode.GUIDED_LEARNING) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    },
                    contentColor = if (selectedMode == PedagogicalMode.GUIDED_LEARNING) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.tap()
                            viewModel.selectPedagogicalMode(PedagogicalMode.GUIDED_LEARNING)
                            showMediaSheet = false
                        }
                        .testTag("sheet_guided_learning_button")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Aprendizaje guiado", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Preguntas socráticas paso a paso para dominar el tema", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                val deepActive = !viewModel.isGuestMode && deepReasoningEnabled
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (deepActive) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    },
                    contentColor = if (deepActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.tap()
                            viewModel.toggleDeepReasoning()
                            showMediaSheet = false
                        }
                        .testTag("sheet_deep_research_button")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (viewModel.isGuestMode) Icons.Rounded.Lock else Icons.Rounded.TravelExplore,
                            contentDescription = if (viewModel.isGuestMode) "Bloqueado en modo invitado" else null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (viewModel.isGuestMode) "Deep Research (Solo con cuenta)" else "Deep Research",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (viewModel.isGuestMode) {
                                    "Bloqueado en Modo Invitado · Inicia sesión con Google para usar Gemini 3.8 Flash + Gemini Decision"
                                } else {
                                    "Gemini 3.8 Flash + Gemini Decision · Investigación profunda con síntesis y fuentes"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.tap()
                            showMediaSheet = false
                            onOpenReinforcement()
                        }
                        .testTag("sheet_reinforcement_button")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.TrackChanges, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Refuerzo de materia", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Ejercicios guiados con diagnóstico de errores", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.tap()
                            showMediaSheet = false
                            showStudyToolsSheet = true
                        }
                        .testTag("sheet_study_tools_button")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Pomodoro y formulario rápido", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Temporizador de estudio y fórmulas clave de ${selectedSubject.shortName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.tap()
                            showMediaSheet = false
                            onOpenStudentTools()
                        }
                        .testTag("sheet_full_study_tools_button")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Style, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Herramientas de estudio", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Resúmenes y esquemas, tareas con recordatorios y fichas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.tap()
                            showMediaSheet = false
                            showUsageSheet = true
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.DataUsage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Estadísticas de uso", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Ciclo 6 h · Lite 1h 15m · Auto 1h 40m · Profundo 2h 45m", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    if (showStudyToolsSheet) {
        val studyToolsSheetState = androidx.compose.material3.rememberModalBottomSheetState(
            skipPartiallyExpanded = true
        )
        ModalBottomSheet(
            onDismissRequest = { showStudyToolsSheet = false },
            sheetState = studyToolsSheetState
        ) {
            val formattedClock = remember(pomodoroRemainingSeconds) {
                val mins = pomodoroRemainingSeconds / 60
                val secs = pomodoroRemainingSeconds % 60
                String.format(Locale.forLanguageTag("es-419"), "%02d:%02d", mins, secs)
            }
            val quickFormulas = remember(selectedSubject) {
                when (selectedSubject) {
                    SubjectArea.MATEMATICA -> listOf(
                        "Fórmula general cuadrática" to "x = (-b ± √(b² - 4ac)) / (2a)",
                        "Teorema de Pitágoras" to "a² + b² = c² (en triángulo rectángulo)",
                        "Pendiente entre dos puntos" to "m = (y₂ - y₁) / (x₂ - x₁)"
                    )
                    SubjectArea.FISICA -> listOf(
                        "MRUV — Posición y aceleración" to "d = v₀·t + ½·a·t²  |  v_f = v₀ + a·t",
                        "Segunda Ley de Newton" to "F = m · a  (en Newtons)",
                        "Energía cinética y potencial" to "Ec = ½·m·v²  |  Ep = m·g·h"
                    )
                    SubjectArea.CIENCIA_TECNOLOGIA -> listOf(
                        "Escala de pH" to "pH = -log₁₀[H⁺]  (<7 ácido, 7 neutro, >7 básico)",
                        "Molaridad de disolución" to "M = n (moles de soluto) / V (litros)",
                        "Ley de Ohm eléctrica" to "V = I · R  (Voltios = Amperios × Ohmios)"
                    )
                    SubjectArea.COMUNICACION -> listOf(
                        "Estructura de ensayo argumentativo" to "Tesis clara + 2 o 3 argumentos con respaldo + conclusión",
                        "Tildación general" to "Agudas (n, s, vocal), graves (no n/s/vocal), esdrújulas siempre",
                        "Figuras literarias clave" to "Metáfora, símil (como), hipérbole, anáfora y personificación"
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Herramientas de estudio",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                SoftReliefSurface(
                    shape = RoundedCornerShape(20.dp),
                    elevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Temporizador Pomodoro",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            listOf(
                                "Enfoque 25m" to (25 * 60),
                                "Repaso 15m" to (15 * 60),
                                "Descanso 5m" to (5 * 60)
                            ).forEach { (label, seconds) ->
                                FilterChip(
                                    selected = pomodoroTotalSeconds == seconds,
                                    onClick = {
                                        haptics.tap()
                                        pomodoroRunning = false
                                        pomodoroTotalSeconds = seconds
                                        pomodoroRemainingSeconds = seconds
                                    },
                                    label = { Text(label, maxLines = 1, softWrap = false) }
                                )
                            }
                        }
                        Text(
                            text = formattedClock,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    haptics.tap()
                                    if (pomodoroRemainingSeconds <= 0) {
                                        pomodoroRemainingSeconds = pomodoroTotalSeconds
                                    }
                                    pomodoroRunning = !pomodoroRunning
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pomodoro_toggle_button")
                            ) {
                                Icon(
                                    imageVector = if (pomodoroRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (pomodoroRunning) "Pausar" else "Iniciar")
                            }
                            OutlinedButton(
                                onClick = {
                                    haptics.tap()
                                    pomodoroRunning = false
                                    pomodoroRemainingSeconds = pomodoroTotalSeconds
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("pomodoro_reset_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Reiniciar temporizador",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Reiniciar")
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Functions,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Formulario rápido (${selectedSubject.shortName})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                quickFormulas.forEachIndexed { index, (title, formula) ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.tap()
                                inputText = "Explícame paso a paso y dame un ejercicio con: $title ($formula)"
                                showStudyToolsSheet = false
                            }
                            .testTag("quick_formula_card_$index")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = formula,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showSubjectBoardSheet) {
        InteractiveSubjectBoardSheet(
            initialSubject = selectedSubject,
            studentGradeLevel = userProfile?.gradeLevel ?: "3° Secundaria",
            reduceMotion = reduceMotion,
            onDismiss = { showSubjectBoardSheet = false },
            onExplainInChat = { subject, prompt ->
                viewModel.selectSubject(subject)
                viewModel.sendMessage(prompt)
            }
        )
    }

    selectedConceptTerm?.let { term ->
        ModalBottomSheet(onDismissRequest = { selectedConceptTerm = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Explorar concepto: $term",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "¿Cómo quieres profundizar en '$term' dentro de ${selectedSubject.displayName}?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                androidx.compose.material3.Button(
                    onClick = {
                        selectedConceptTerm = null
                        viewModel.sendMessage(
                            "Explícame de forma breve, clara y con un ejemplo sencillo qué es '$term' en ${selectedSubject.displayName}."
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Explicar con Noviq")
                }
                androidx.compose.material3.OutlinedButton(
                    onClick = {
                        selectedConceptTerm = null
                        onCreateDiagramFromChat(term)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Buscar esquema visual de '$term'")
                }
                androidx.compose.material3.OutlinedButton(
                    onClick = {
                        selectedConceptTerm = null
                        onSaveConceptToFlashcards(term, selectedSubject)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_concept_to_flashcards_button")
                ) {
                    Icon(Icons.Rounded.Style, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Guardar en Glosario / Fichas")
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showUsageSheet) {
        val activeQuotaMode = DailyUsage.modeFromEngine(assistantEngineMode.name, !viewModel.isGuestMode && deepReasoningEnabled)
        UsageStatisticsSheet(
            todayUsage = todayUsage,
            activeMode = activeQuotaMode,
            reduceMotion = reduceMotion,
            onDismiss = { showUsageSheet = false }
        )
    }

    guestDeepReasoningNotice?.let { notice ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissGuestDeepReasoningNotice() },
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
                    text = notice,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.dismissGuestDeepReasoningNotice()
                        onSignInRequested()
                    },
                    modifier = Modifier.testTag("guest_lock_sign_in_button")
                ) {
                    Text("Iniciar sesión con Google")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.dismissGuestDeepReasoningNotice() },
                    modifier = Modifier.testTag("guest_lock_dismiss_button")
                ) {
                    Text("Seguir con 3.5 Flash Lite")
                }
            },
            modifier = Modifier.testTag("guest_deep_reasoning_lock_dialog")
        )
    }
}

@Composable
private fun AnimatedDictateMicButton(
    isDictating: Boolean,
    amplitude: Float,
    reduceMotion: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val pulse = if (isDictating && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "mic_dictation_pulse")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "mic_pulse_progress"
        )
        value
    } else {
        0f
    }

    val micScale by animateFloatAsState(
        targetValue = if (isDictating && !reduceMotion) (1.06f + amplitude * 0.14f) else 1f,
        animationSpec = tween(140),
        label = "mic_icon_scale"
    )
    val micBg by animateColorAsState(
        targetValue = if (isDictating) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            Color.Transparent
        },
        animationSpec = tween(180),
        label = "mic_bg_color"
    )
    val ringColor = MaterialTheme.colorScheme.error

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(48.dp)
    ) {
        if (isDictating) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r1 = (size.minDimension / 2f) * (0.72f + pulse * 0.18f + amplitude * 0.10f)
                val r2 = (size.minDimension / 2f) * (0.86f + pulse * 0.12f)
                drawCircle(
                    color = ringColor.copy(alpha = 0.24f + amplitude * 0.20f),
                    radius = r1
                )
                drawCircle(
                    color = ringColor.copy(alpha = 0.48f - pulse * 0.25f),
                    radius = r2,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = micBg,
            modifier = Modifier
                .size(44.dp)
                .scale(micScale)
        ) {
            IconButton(
                onClick = onClick,
                enabled = enabled,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("dictate_input_button")
            ) {
                Icon(
                    imageVector = if (isDictating) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = if (isDictating) "Detener dictado" else "Dictar duda por voz",
                    tint = if (isDictating) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private enum class SendButtonVisualState {
    IDLE,
    READY,
    SENDING
}

@Composable
private fun StudyWelcomeZone(
    dynamicWelcome: DynamicWelcomeContent,
    selectedSubject: SubjectArea,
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
    val welcomeSubjectScroll = rememberScrollState()
    var isMarqueePaused by remember { mutableStateOf(false) }

    LaunchedEffect(welcomeSubjectScroll.maxValue, reduceMotion, isMarqueePaused) {
        if (reduceMotion || isMarqueePaused || welcomeSubjectScroll.maxValue <= 8) return@LaunchedEffect
        var forward = true
        while (true) {
            if (welcomeSubjectScroll.isScrollInProgress) {
                kotlinx.coroutines.delay(900L)
                continue
            }
            kotlinx.coroutines.delay(1450L)
            val target = if (forward) welcomeSubjectScroll.maxValue else 0
            welcomeSubjectScroll.animateScrollTo(
                value = target,
                animationSpec = tween(durationMillis = 3600, easing = FastOutSlowInEasing)
            )
            forward = !forward
        }
    }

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
            .progressiveEdgeMask(topFadeDp = 24.dp, bottomFadeDp = 16.dp)
            .verticalScroll(rememberScrollState())
            .padding(top = 74.dp, bottom = 14.dp),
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
                size = 74.dp,
                cornerRadius = 22.dp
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
                    Text(
                        text = welcome.greeting,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = welcome.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        AnimatedVisibility(
            visible = showWelcomeSubjects,
            enter = fadeIn(tween(320)) + slideInVertically(
                initialOffsetY = { if (reduceMotion) 0 else it / 3 },
                animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
            )
        ) {
            HorizontalScrollFadeRow(
                scrollState = welcomeSubjectScroll,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(welcomeSubjectScroll)
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                ) {
                    SubjectArea.entries.forEach { subject ->
                        val selected = selectedSubject == subject
                        val pillScale by animateFloatAsState(
                            targetValue = if (selected && !reduceMotion) 1.06f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "welcome_subject_scale"
                        )
                        FilterChip(
                            selected = selected,
                            onClick = {
                                haptics.tap()
                                isMarqueePaused = true
                                onSelectSubject(subject)
                            },
                            label = {
                                Text(
                                    text = subject.displayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            modifier = Modifier
                                .scale(pillScale)
                                .testTag("subject_chip_${subject.name.lowercase()}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: StudyMessage,
    onCopy: () -> Unit,
    onSpeak: () -> Unit,
    onSaveToLibrary: () -> Unit,
    onConceptClicked: (String) -> Unit,
    onCreateDiagram: () -> Unit,
    onSummarize: () -> Unit = {}
) {
    val isUser = MessageSender.fromRaw(message.sender) == MessageSender.USER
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
                .widthIn(max = 580.dp)
                .animateContentSize()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isUser) "Tú" else "Noviq · ${PedagogicalMode.fromRaw(message.pedagogicalMode).label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isUser) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        fontWeight = FontWeight.Bold
                    )
                    if (!isUser) {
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
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                } else {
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
private fun StreamingTutorBubble(
    text: String,
    reduceMotion: Boolean,
    onConceptClicked: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        SoftReliefSurface(
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomEnd = 22.dp, bottomStart = 6.dp),
            elevation = 3.dp,
            modifier = Modifier
                .widthIn(max = 580.dp)
                .animateContentSize()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WaterDropRippleIndicator(
                        isActive = true,
                        reduceMotion = reduceMotion,
                        size = 32.dp
                    )
                    Text(
                        text = "Noviq está razonando…",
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
