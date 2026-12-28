package com.example

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.audio.NoviqAudioFeedback
import com.example.core.calendar.SpecialCalendarEventManager
import com.example.core.crash.NoviqCrashGuard
import com.example.core.crash.NoviqStartupRecoveryDialog
import com.example.core.firebase.configureAppCheck
import com.example.core.haptics.LocalNoviqHaptics
import com.example.core.icons.LauncherIconManager
import com.example.data.auth.authStateFlow
import com.example.data.auth.findActivity
import com.example.data.model.DailyUsage
import com.example.data.model.StudySession
import com.example.data.model.SubjectArea
import com.example.data.model.SyncStatus
import com.example.data.model.TutorMemoryItem
import com.example.data.model.UiState
import com.example.data.remote.FirebaseAiTutorGateway
import com.example.data.remote.LiveDayWeatherRepository
import com.example.data.remote.LiveDayWeatherState
import com.example.data.remote.StudyImageGenerator
import com.example.data.repository.AppPreferences
import com.example.data.repository.AssistantEngineMode
import com.example.data.repository.BackgroundStyle
import com.example.data.repository.BackupRepository
import com.example.data.repository.FontDownloadManager
import com.example.data.repository.MemoryRepository
import com.example.data.repository.MotionLevel
import com.example.data.repository.OfflineFirstSyncManager
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.ProgressRepository
import com.example.data.repository.QuotaRepository
import com.example.data.repository.StudentToolsRepository
import com.example.data.repository.StudyImageStorage
import com.example.data.repository.StudySessionRepository
import com.example.data.repository.UpdateCheckRepository
import com.example.ui.components.AmbientStudyBackground
import com.example.ui.components.DrawerDestination
import com.example.ui.components.NoviqSplashMorphOverlay
import com.example.ui.components.StudyDrawerContent
import com.example.ui.screens.ActiveStudentAccount
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatTutorScreen
import com.example.ui.screens.CustomizationScreen
import com.example.ui.screens.LibraryAndImagesScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.MotivationScreen
import com.example.ui.screens.NoviqOnboardingScreen
import com.example.ui.screens.ProgressAchievementsScreen
import com.example.ui.screens.SettingsSheetType
import com.example.ui.screens.StudentStudyToolsScreen
import com.example.ui.screens.StudyHubSection
import com.example.ui.screens.SubjectReinforcementScreen
import com.example.ui.screens.VoiceTutorScreen
import com.example.ui.screens.WhiteboardScreen
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.NoviqTheme
import com.example.ui.viewmodel.ImagesViewModel
import com.example.ui.viewmodel.MotivationViewModel
import com.example.ui.viewmodel.ProgressViewModel
import com.example.ui.viewmodel.ReinforcementViewModel
import com.example.ui.viewmodel.SettingsViewModel
import com.example.ui.viewmodel.StudentToolsViewModel
import com.example.ui.viewmodel.TutorViewModel
import com.example.ui.viewmodel.VoiceViewModel
import com.example.ui.viewmodel.WhiteboardViewModel
import com.example.voice.HeyNoviqHotwordMatcher
import com.example.voice.HeyNoviqWakeService
import com.example.voice.HeyNoviqWakeState
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class AppFlowStage {
    AUTH_WELCOME,
    ONBOARDING_GUIDE,
    STUDY_SHELL
}

private enum class NoviqDestination {
    TUTOR,
    WHITEBOARD,
    VOICE,
    MOTIVATION,
    REINFORCEMENT,
    STUDY_TOOLS,
    LIBRARY,
    MEMORY,
    PROGRESS,
    SETTINGS
}

private enum class AuthQuickEntry {
    ASK_NOVIQ,
    NEW_CHAT,
    LIBRARY,
    IMAGES,
    LIMITS,
    ACTIVITY
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch Intent before any UI or ViewModels.
        configureAppCheck(this, intent)
        handleWakeIntent(intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                @Suppress("DEPRECATION")
                window.isStatusBarContrastEnforced = false
            }
        }
        setContent {
            NoviqRootApp()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWakeIntent(intent)
    }

    private fun handleWakeIntent(intent: Intent?) {
        val incoming = intent ?: return
        val isVoiceWake = incoming.getBooleanExtra(HeyNoviqWakeState.EXTRA_OPEN_VOICE_WAKE, false) ||
            incoming.action == Intent.ACTION_VOICE_COMMAND ||
            incoming.action == "android.speech.action.VOICE_SEARCH_HANDS_FREE"

        if (isVoiceWake) {
            val wakeTs = incoming.getLongExtra(
                HeyNoviqWakeState.EXTRA_WAKE_TIMESTAMP,
                System.currentTimeMillis()
            )
            incoming.removeExtra(HeyNoviqWakeState.EXTRA_OPEN_VOICE_WAKE)
            HeyNoviqWakeState.emitWakeSignal(wakeTs)
        }
    }
}

@Composable
private fun NoviqRootApp() {
    val context = LocalContext.current
    val preferencesRepository = remember(context) {
        PreferencesRepository(context.applicationContext)
    }
    val preferences by preferencesRepository.preferences.collectAsStateWithLifecycle(
        initialValue = AppPreferences()
    )

    val auth = remember { runCatching { Firebase.auth }.getOrNull() }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(
        initialValue = auth?.currentUser
    )

    val cachedAuth = remember {
        if (auth?.currentUser != null) {
            val u = auth.currentUser!!
            ActiveStudentAccount(
                uid = u.uid,
                displayName = u.displayName?.takeIf { it.isNotBlank() } ?: "Estudiante",
                email = u.email,
                photoUrl = u.photoUrl?.toString()
            )
        } else {
            null
        }
    }
    var localGoogleAccount by remember { mutableStateOf<ActiveStudentAccount?>(cachedAuth) }

    var showLaunchSplash by rememberSaveable { mutableStateOf(true) }
    var isGuestMode by rememberSaveable { mutableStateOf(false) }
    var hasEnteredStudySpace by rememberSaveable {
        mutableStateOf(auth?.currentUser != null)
    }
    var showOnboardingGuide by rememberSaveable { mutableStateOf(false) }
    var pendingQuickEntry by rememberSaveable { mutableStateOf<AuthQuickEntry?>(null) }
    var pendingCrashReport by remember { mutableStateOf(NoviqCrashGuard.peekLastCrash(context)) }

    val activeAccount = if (isGuestMode && currentUser == null) {
        ActiveStudentAccount(
            uid = "guest_local_user",
            displayName = "Estudiante Invitado",
            email = null,
            photoUrl = null
        )
    } else {
        currentUser?.let { user ->
            ActiveStudentAccount(
                uid = user.uid,
                displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Estudiante",
                email = user.email,
                photoUrl = user.photoUrl?.toString()
            )
        } ?: localGoogleAccount
    }

    val isSignedInOrGuest = currentUser != null || localGoogleAccount != null || isGuestMode
    val flowStage = when {
        !isSignedInOrGuest || !hasEnteredStudySpace || !preferences.welcomeSetupCompleted -> AppFlowStage.AUTH_WELCOME
        showOnboardingGuide -> AppFlowStage.ONBOARDING_GUIDE
        else -> AppFlowStage.STUDY_SHELL
    }
    val showStudyShell = flowStage == AppFlowStage.STUDY_SHELL
    val rootScope = rememberCoroutineScope()
    var wakeGlowActive by remember { mutableStateOf(false) }
    var isExitingApp by remember { mutableStateOf(false) }
    val exitProgress by animateFloatAsState(
        targetValue = if (isExitingApp) 1f else 0f,
        animationSpec = if (preferences.reduceMotion) tween(0) else tween(260, easing = FastOutSlowInEasing),
        label = "noviq_app_exit_progress"
    )

    LaunchedEffect(isExitingApp) {
        if (isExitingApp) {
            delay(if (preferences.reduceMotion) 10L else 270L)
            (context as? Activity)?.finish()
        }
    }

    if (!showStudyShell) {
        BackHandler(enabled = !isExitingApp) {
            isExitingApp = true
        }
    }

    LaunchedEffect(preferences.heyNoviqHotwordEnabled) {
        if (!preferences.heyNoviqHotwordEnabled) {
            HeyNoviqWakeService.stop(context.applicationContext)
        }
    }

    // Root AuthStateListener observer (onAuthStateChanged equivalent):
    // The instant FirebaseAuth exposes a valid user, close welcome/login and navigate into Noviq.
    LaunchedEffect(currentUser, preferences.onboardingCompleted) {
        val signedInUser = currentUser
        if (signedInUser != null) {
            val resolvedAccount = ActiveStudentAccount(
                uid = signedInUser.uid,
                displayName = signedInUser.displayName?.takeIf { it.isNotBlank() } ?: "Estudiante",
                email = signedInUser.email,
                photoUrl = signedInUser.photoUrl?.toString()
            )
            localGoogleAccount = resolvedAccount
            context.getSharedPreferences("noviq_auth_state", Context.MODE_PRIVATE).edit()
                .putString("uid", resolvedAccount.uid)
                .putString("name", resolvedAccount.displayName)
                .putString("email", resolvedAccount.email)
                .putString("photo", resolvedAccount.photoUrl)
                .apply()
            isGuestMode = false
            pendingQuickEntry = null
            showOnboardingGuide = !preferences.onboardingCompleted
            hasEnteredStudySpace = true
        }
    }

    LaunchedEffect(currentUser?.uid) {
        if (currentUser != null) {
            preferencesRepository.setAssistantEngineMode(AssistantEngineMode.FAST_LITE)
        }
    }

    val activeSpecialEvent = SpecialCalendarEventManager.activeEventToday()
    LaunchedEffect(preferences.iconStyle, activeSpecialEvent) {
        LauncherIconManager.syncForCalendarState(
            context = context.applicationContext,
            userSavedStyle = preferences.iconStyle,
            activeEvent = activeSpecialEvent
        )
    }

    LaunchedEffect(Unit) {
        HeyNoviqWakeState.wakeTriggerFlow.collect {
            if (currentUser != null) {
                hasEnteredStudySpace = true
                showLaunchSplash = false
            }
            wakeGlowActive = true
            delay(2600L)
            wakeGlowActive = false
        }
    }

    NoviqTheme(
        themeMode = preferences.themeMode,
        dynamicColor = preferences.useDynamicColor,
        visualVariant = preferences.visualVariant,
        liquidGlassEnabled = preferences.liquidGlassEnabled,
        liquidGlassBlur = preferences.liquidGlassBlur,
        animatedTextEnabled = preferences.animatedTextEnabled,
        motionLevel = preferences.motionLevel,
        animationSpeed = preferences.animationSpeed,
        reduceMotion = preferences.reduceMotion,
        hapticFeedbackEnabled = preferences.hapticFeedbackEnabled,
        fontStyleId = preferences.fontStyleId,
        customFontPath = preferences.customFontPath,
        fontScale = preferences.fontScale,
        highContrastEnabled = preferences.highContrastEnabled
    ) {
        val useDarkBars = LocalIsDarkTheme.current
        DisposableEffect(context, useDarkBars) {
            val hostActivity = context.findActivity() as? ComponentActivity
            if (hostActivity != null) {
                val barStyle = if (useDarkBars) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                hostActivity.enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    hostActivity.window.isNavigationBarContrastEnforced = false
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                        @Suppress("DEPRECATION")
                        hostActivity.window.isStatusBarContrastEnforced = false
                    }
                }
            }
            onDispose {}
        }

        val liveDayWeatherRepo = remember(context) {
            LiveDayWeatherRepository(context.applicationContext)
        }
        var liveDayWeather by remember {
            mutableStateOf(liveDayWeatherRepo.loadCachedOrFallback())
        }
        LaunchedEffect(preferences.backgroundStyle) {
            if (preferences.backgroundStyle == BackgroundStyle.LIVE_DAY) {
                liveDayWeather = liveDayWeatherRepo.fetchCurrentWeatherIfStale()
            }
        }

        val isSetupOrWelcomeStage = flowStage != AppFlowStage.STUDY_SHELL
        val welcomeBackdropBlurDp by androidx.compose.animation.core.animateDpAsState(
            targetValue = if (isSetupOrWelcomeStage) 28.dp else 0.dp,
            animationSpec = if (preferences.reduceMotion) tween(0) else tween(720, easing = FastOutSlowInEasing),
            label = "welcome_backdrop_blur"
        )
        val welcomeFrostedVeilAlpha by animateFloatAsState(
            targetValue = if (isSetupOrWelcomeStage) 1f else 0f,
            animationSpec = if (preferences.reduceMotion) tween(0) else tween(720, easing = FastOutSlowInEasing),
            label = "welcome_frosted_veil_alpha"
        )

        AmbientStudyBackground(
            backgroundStyle = preferences.backgroundStyle,
            wallpaperPreset = preferences.wallpaperPreset,
            glassmorphismPreset = preferences.glassmorphismPreset,
            mathBackdropStyle = preferences.mathBackdropStyle,
            scienceBackdropStyle = preferences.scienceBackdropStyle,
            languageBackdropStyle = preferences.languageBackdropStyle,
            liveDayWeather = liveDayWeather,
            customBackgroundPath = preferences.customBackgroundPath,
            customImageGlassEnabled = preferences.customImageGlassEnabled,
            backdropBlurDp = welcomeBackdropBlurDp,
            frostedVeilAlpha = welcomeFrostedVeilAlpha,
            motionLevel = preferences.motionLevel,
            reduceMotion = preferences.reduceMotion
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = (1f - exitProgress).coerceIn(0f, 1f)
                        val scale = 1f - (0.06f * exitProgress)
                        scaleX = scale
                        scaleY = scale
                        translationY = 44f * exitProgress
                    }
            ) {
                AnimatedContent(
                    targetState = flowStage,
                    transitionSpec = {
                        if (preferences.reduceMotion) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else if (initialState == AppFlowStage.ONBOARDING_GUIDE && targetState == AppFlowStage.STUDY_SHELL) {
                            val enter = scaleIn(
                                initialScale = 0.94f,
                                animationSpec = spring(
                                    dampingRatio = 0.88f,
                                    stiffness = 260f
                                )
                            ) + fadeIn(tween(420, easing = FastOutSlowInEasing))
                            val exit = scaleOut(
                                targetScale = 1.04f,
                                animationSpec = tween(280, easing = FastOutSlowInEasing)
                            ) + fadeOut(tween(260, easing = FastOutSlowInEasing))
                            enter togetherWith exit
                        } else {
                            val forward = targetState.ordinal >= initialState.ordinal
                            val enter = slideInHorizontally(
                                initialOffsetX = { if (forward) it / 5 else -it / 5 },
                                animationSpec = spring(
                                    dampingRatio = 0.86f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ) + fadeIn(tween(340, easing = FastOutSlowInEasing)) + scaleIn(initialScale = 0.96f)
                            val exit = slideOutHorizontally(
                                targetOffsetX = { if (forward) -it / 6 else it / 6 },
                                animationSpec = tween(240, easing = FastOutSlowInEasing)
                            ) + fadeOut(tween(210))
                            enter togetherWith exit
                        }
                    },
                    label = "auth_onboarding_root_transition"
                ) { stage ->
                    val user = currentUser
                    when (stage) {
                        AppFlowStage.AUTH_WELCOME -> {
                            AuthScreen(
                                visualVariant = preferences.visualVariant,
                                iconStyle = preferences.iconStyle,
                                reduceMotion = preferences.reduceMotion,
                                studyLanguage = preferences.studyLanguage,
                                themeMode = preferences.themeMode,
                                hapticFeedbackEnabled = preferences.hapticFeedbackEnabled,
                                fontScale = preferences.fontScale,
                                highContrastEnabled = preferences.highContrastEnabled,
                                fontStyleId = preferences.fontStyleId,
                                initialGrade = preferences.studentGrade,
                                initialSection = preferences.studentSection,
                                welcomeSetupCompleted = preferences.welcomeSetupCompleted,
                                activeAccount = activeAccount,
                                onAuthSuccess = { account ->
                                    localGoogleAccount = account
                                    context.getSharedPreferences("noviq_auth_state", Context.MODE_PRIVATE).edit()
                                        .putString("uid", account.uid)
                                        .putString("name", account.displayName)
                                        .putString("email", account.email)
                                        .putString("photo", account.photoUrl)
                                        .apply()
                                    isGuestMode = false
                                    pendingQuickEntry = null
                                    hasEnteredStudySpace = true
                                    showOnboardingGuide = !preferences.onboardingCompleted
                                    rootScope.launch {
                                        preferencesRepository.setAssistantEngineMode(
                                            AssistantEngineMode.FAST_LITE
                                        )
                                    }
                                },
                                onEnterStudySpace = {
                                    pendingQuickEntry = null
                                    hasEnteredStudySpace = true
                                    showOnboardingGuide = !preferences.onboardingCompleted
                                },
                                onEnterAsGuest = {
                                    isGuestMode = true
                                    pendingQuickEntry = null
                                    hasEnteredStudySpace = true
                                    showOnboardingGuide = !preferences.onboardingCompleted
                                    rootScope.launch {
                                        preferencesRepository.setAssistantEngineMode(
                                            com.example.data.repository.AssistantEngineMode.FAST_LITE
                                        )
                                    }
                                },
                                onSaveGradeAndSection = { grade, section ->
                                    rootScope.launch {
                                        preferencesRepository.setStudentGradeAndSection(grade, section)
                                    }
                                },
                                onCompleteWelcomeSetup = {
                                    rootScope.launch {
                                        preferencesRepository.setWelcomeSetupCompleted(true)
                                    }
                                },
                                onSelectStudyLanguage = { lang ->
                                    rootScope.launch { preferencesRepository.setStudyLanguage(lang) }
                                },
                                onSelectThemeMode = { mode ->
                                    rootScope.launch { preferencesRepository.setThemeMode(mode) }
                                },
                                onToggleHapticFeedback = { enabled ->
                                    rootScope.launch { preferencesRepository.setHapticFeedbackEnabled(enabled) }
                                },
                                onToggleReduceMotion = { reduced ->
                                    rootScope.launch {
                                        preferencesRepository.setMotionLevel(
                                            if (reduced) MotionLevel.REDUCED else MotionLevel.FULL
                                        )
                                    }
                                },
                                onSelectFontScale = { scale ->
                                    rootScope.launch { preferencesRepository.setFontScale(scale) }
                                },
                                onToggleHighContrast = { enabled ->
                                    rootScope.launch { preferencesRepository.setHighContrastEnabled(enabled) }
                                },
                                onSelectFontStyleId = { styleId ->
                                    rootScope.launch { preferencesRepository.setFontStyleId(styleId) }
                                },
                                onAskNoviq = {
                                    pendingQuickEntry = AuthQuickEntry.ASK_NOVIQ
                                    hasEnteredStudySpace = true
                                    showOnboardingGuide = false
                                    rootScope.launch { preferencesRepository.setWelcomeSetupCompleted(true) }
                                },
                                onNewChat = {
                                    pendingQuickEntry = AuthQuickEntry.NEW_CHAT
                                    hasEnteredStudySpace = true
                                    showOnboardingGuide = false
                                    rootScope.launch { preferencesRepository.setWelcomeSetupCompleted(true) }
                                },
                                onOpenLibrary = {
                                    pendingQuickEntry = AuthQuickEntry.LIBRARY
                                    hasEnteredStudySpace = true
                                    showOnboardingGuide = false
                                    rootScope.launch { preferencesRepository.setWelcomeSetupCompleted(true) }
                                },
                                onOpenImages = {
                                    pendingQuickEntry = AuthQuickEntry.IMAGES
                                    hasEnteredStudySpace = true
                                    showOnboardingGuide = false
                                    rootScope.launch { preferencesRepository.setWelcomeSetupCompleted(true) }
                                },
                                onOpenLimits = {
                                    pendingQuickEntry = AuthQuickEntry.LIMITS
                                    hasEnteredStudySpace = true
                                    showOnboardingGuide = false
                                    rootScope.launch { preferencesRepository.setWelcomeSetupCompleted(true) }
                                },
                                onOpenActivity = {
                                    pendingQuickEntry = AuthQuickEntry.ACTIVITY
                                    hasEnteredStudySpace = true
                                    showOnboardingGuide = false
                                    rootScope.launch { preferencesRepository.setWelcomeSetupCompleted(true) }
                                },
                                onSignedOut = {
                                    localGoogleAccount = null
                                    context.getSharedPreferences("noviq_auth_state", Context.MODE_PRIVATE).edit().clear().apply()
                                    isGuestMode = false
                                    pendingQuickEntry = null
                                    showOnboardingGuide = false
                                    hasEnteredStudySpace = false
                                },
                                useAmbientParentBackground = true
                            )
                        }

                        AppFlowStage.ONBOARDING_GUIDE -> {
                            val studentName = activeAccount?.displayName?.takeIf { it.isNotBlank() }
                                ?: user?.displayName?.takeIf { it.isNotBlank() }
                                ?: if (isGuestMode) "Estudiante Invitado" else "Estudiante"
                            NoviqOnboardingScreen(
                                studentName = studentName,
                                visualVariant = preferences.visualVariant,
                                iconStyle = preferences.iconStyle,
                                reduceMotion = preferences.reduceMotion,
                                studyLanguage = preferences.studyLanguage,
                                onFinishOnboarding = {
                                    rootScope.launch { preferencesRepository.setOnboardingCompleted(true) }
                                    showOnboardingGuide = false
                                }
                            )
                        }

                        AppFlowStage.STUDY_SHELL -> {
                            val account = activeAccount
                            val effectiveUid = account?.uid ?: user?.uid ?: "guest_local_user"
                            val effectiveDisplayName = account?.displayName ?: user?.displayName?.takeIf { it.isNotBlank() } ?: "Estudiante"
                            val effectiveEmail = account?.email ?: user?.email
                            val effectivePhotoUrl = account?.photoUrl ?: user?.photoUrl?.toString()
                            key(effectiveUid) {
                                AuthenticatedNoviqShell(
                                    currentUserId = effectiveUid,
                                    userDisplayName = effectiveDisplayName,
                                    userEmail = effectiveEmail,
                                    userPhotoUrl = effectivePhotoUrl,
                                    preferences = preferences,
                                    preferencesRepository = preferencesRepository,
                                    initialQuickEntry = pendingQuickEntry,
                                    onConsumeQuickEntry = { pendingQuickEntry = null },
                                    onSignedOut = {
                                        localGoogleAccount = null
                                        context.getSharedPreferences("noviq_auth_state", Context.MODE_PRIVATE).edit().clear().apply()
                                        isGuestMode = false
                                        pendingQuickEntry = null
                                        showOnboardingGuide = false
                                        hasEnteredStudySpace = false
                                    },
                                    onSignInRequested = {
                                        isGuestMode = false
                                        localGoogleAccount = null
                                        pendingQuickEntry = null
                                        showOnboardingGuide = false
                                        hasEnteredStudySpace = false
                                    },
                                    onRequestExitApp = { isExitingApp = true }
                                )
                            }
                        }
                    }
                }

                NoviqSplashMorphOverlay(
                    visible = showLaunchSplash,
                    visualVariant = preferences.visualVariant,
                    iconStyle = preferences.iconStyle,
                    reduceMotion = preferences.reduceMotion,
                    onSplashFinished = { showLaunchSplash = false }
                )

                HeyNoviqLuminousWakeHalo(
                    visible = wakeGlowActive,
                    reduceMotion = preferences.reduceMotion
                )

                NoviqStartupRecoveryDialog(
                    report = pendingCrashReport,
                    onContinueSafeGuest = {
                        NoviqCrashGuard.clear(context)
                        pendingCrashReport = null
                        isGuestMode = true
                        pendingQuickEntry = null
                        hasEnteredStudySpace = true
                        showLaunchSplash = false
                    },
                    onRetry = {
                        NoviqCrashGuard.clear(context)
                        pendingCrashReport = null
                    },
                    onDismiss = {
                        NoviqCrashGuard.clear(context)
                        pendingCrashReport = null
                    }
                )
            }
        }
    }
}

private fun obtainFirestoreSafely(app: android.content.Context): FirebaseFirestore? {
    if (runCatching { FirebaseApp.getApps(app).isEmpty() }.getOrDefault(true)) {
        return null
    }
    val databaseId = runCatching {
        app.getString(R.string.firestore_database_id).trim()
    }.getOrDefault("")
    return runCatching {
        if (databaseId.isNotEmpty() && databaseId != "(default)") {
            FirebaseFirestore.getInstance(databaseId)
        } else {
            null
        }
    }.getOrNull()
}

@Composable
private fun AuthenticatedNoviqShell(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?,
    userPhotoUrl: String?,
    preferences: AppPreferences,
    preferencesRepository: PreferencesRepository,
    initialQuickEntry: AuthQuickEntry?,
    onConsumeQuickEntry: () -> Unit,
    onSignedOut: () -> Unit,
    onSignInRequested: () -> Unit,
    onRequestExitApp: () -> Unit
) {
    val hostContext = LocalContext.current
    val tutorGateway = remember { FirebaseAiTutorGateway() }
    val imageGenerator = remember { StudyImageGenerator() }
    val syncManager = remember(hostContext) { OfflineFirstSyncManager(hostContext.applicationContext) }
    val memoryRepository = remember(hostContext) {
        MemoryRepository(hostContext.applicationContext, obtainFirestoreSafely(hostContext.applicationContext))
    }

    val tutorViewModel: TutorViewModel = viewModel(
        key = "tutor_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = obtainFirestoreSafely(app)
                TutorViewModel(
                    sessionRepository = StudySessionRepository(db),
                    quotaRepository = QuotaRepository(db),
                    progressRepository = ProgressRepository(db),
                    tutorGateway = tutorGateway,
                    currentUserId = currentUserId,
                    initialDisplayName = userDisplayName,
                    appContext = app.applicationContext,
                    memoryRepository = memoryRepository,
                    syncManager = syncManager
                )
            }
        }
    )

    LaunchedEffect(preferences) {
        tutorViewModel.syncPreferences(preferences)
    }

    LaunchedEffect(currentUserId) {
        syncManager.refreshInitialStatus(currentUserId)
    }

    val voiceViewModel: VoiceViewModel = viewModel(
        key = "voice_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = obtainFirestoreSafely(app)
                VoiceViewModel(
                    sessionRepository = StudySessionRepository(db),
                    quotaRepository = QuotaRepository(db),
                    progressRepository = ProgressRepository(db),
                    tutorGateway = tutorGateway,
                    currentUserId = currentUserId,
                    initialDisplayName = userDisplayName
                )
            }
        }
    )

    val settingsViewModel: SettingsViewModel = viewModel(
        key = "settings_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = obtainFirestoreSafely(app)
                val sessionRepo = StudySessionRepository(db)
                SettingsViewModel(
                    appContext = app.applicationContext,
                    preferencesRepository = preferencesRepository,
                    sessionRepository = sessionRepo,
                    backupRepository = BackupRepository(
                        context = app.applicationContext,
                        preferencesRepository = preferencesRepository,
                        sessionRepository = sessionRepo,
                        studentToolsRepository = StudentToolsRepository(app.applicationContext)
                    ),
                    updateCheckRepository = UpdateCheckRepository(),
                    fontDownloadManager = FontDownloadManager(app.applicationContext),
                    currentUserId = currentUserId,
                    userEmail = userEmail
                )
            }
        }
    )

    val imagesViewModel: ImagesViewModel = viewModel(
        key = "images_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = obtainFirestoreSafely(app)
                ImagesViewModel(
                    imageGenerator = imageGenerator,
                    imageStorage = StudyImageStorage(app.applicationContext),
                    quotaRepository = QuotaRepository(db),
                    progressRepository = ProgressRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val progressViewModel: ProgressViewModel = viewModel(
        key = "progress_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = obtainFirestoreSafely(app)
                ProgressViewModel(
                    progressRepository = ProgressRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val reinforcementViewModel: ReinforcementViewModel = viewModel(
        key = "reinforcement_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = obtainFirestoreSafely(app)
                ReinforcementViewModel(
                    tutorGateway = tutorGateway,
                    progressRepository = ProgressRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val studentToolsViewModel: StudentToolsViewModel = viewModel(
        key = "tools_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = obtainFirestoreSafely(app)
                StudentToolsViewModel(
                    toolsRepository = StudentToolsRepository(app.applicationContext),
                    sessionRepository = StudySessionRepository(db),
                    tutorGateway = tutorGateway,
                    currentUserId = currentUserId,
                    studentName = userDisplayName
                )
            }
        }
    )

    val motivationViewModel: MotivationViewModel = viewModel(
        key = "motivation_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = obtainFirestoreSafely(app)
                MotivationViewModel(
                    tutorGateway = tutorGateway,
                    progressRepository = ProgressRepository(db),
                    currentUserId = currentUserId,
                    studentName = userDisplayName,
                    dailyStore = com.example.data.repository.DailyMotivationStore(app.applicationContext),
                    initialLanguage = preferences.studyLanguage
                )
            }
        }
    )

    val whiteboardViewModel: WhiteboardViewModel = viewModel(
        key = "whiteboard_$currentUserId",
        factory = viewModelFactory {
            initializer {
                WhiteboardViewModel(tutorGateway = tutorGateway)
            }
        }
    )

    LaunchedEffect(preferences) {
        whiteboardViewModel.syncPreferences(preferences)
        motivationViewModel.setStudyLanguage(preferences.studyLanguage)
    }

    val sessionsState by tutorViewModel.sessionsState.collectAsStateWithLifecycle()
    val activeSessionId by tutorViewModel.activeSessionId.collectAsStateWithLifecycle()
    val todayUsage by tutorViewModel.todayUsage.collectAsStateWithLifecycle()
    val libraryState by tutorViewModel.libraryItemsState.collectAsStateWithLifecycle()
    val savedImages by imagesViewModel.savedImages.collectAsStateWithLifecycle()
    val userProfile by tutorViewModel.userProfile.collectAsStateWithLifecycle()
    val tutorMemories by tutorViewModel.tutorMemories.collectAsStateWithLifecycle()
    val syncStatus by syncManager.syncStatus.collectAsStateWithLifecycle()
    val activeTutorSubject by tutorViewModel.selectedSubject.collectAsStateWithLifecycle()
    val activeVoiceSubject by voiceViewModel.selectedSubject.collectAsStateWithLifecycle()
    var manualSyncTrigger by remember { mutableStateOf(0) }

    var selectedTab by rememberSaveable { mutableStateOf(NoviqDestination.TUTOR) }
    var selectedHubSection by rememberSaveable { mutableStateOf(StudyHubSection.LIBRARY) }
    var pendingSettingsSheet by rememberSaveable { mutableStateOf<SettingsSheetType?>(null) }
    var autoListenOnWake by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        HeyNoviqWakeState.wakeTriggerFlow.collect {
            autoListenOnWake = true
            selectedTab = NoviqDestination.VOICE
        }
    }

    LaunchedEffect(initialQuickEntry) {
        when (initialQuickEntry) {
            AuthQuickEntry.ASK_NOVIQ -> {
                tutorViewModel.startNewSession(SubjectArea.MATEMATICA)
                tutorViewModel.sendMessage(
                    "Hola Noviq, explícame brevemente cómo puedo aprovechar el chat paso a paso, el modo de voz, la biblioteca y las imágenes para estudiar mejor."
                )
                selectedTab = NoviqDestination.TUTOR
                onConsumeQuickEntry()
            }
            AuthQuickEntry.NEW_CHAT -> {
                tutorViewModel.startNewSession()
                selectedTab = NoviqDestination.TUTOR
                onConsumeQuickEntry()
            }
            AuthQuickEntry.LIBRARY -> {
                selectedHubSection = StudyHubSection.LIBRARY
                selectedTab = NoviqDestination.LIBRARY
                onConsumeQuickEntry()
            }
            AuthQuickEntry.IMAGES -> {
                selectedHubSection = StudyHubSection.IMAGES
                selectedTab = NoviqDestination.LIBRARY
                onConsumeQuickEntry()
            }
            AuthQuickEntry.LIMITS -> {
                pendingSettingsSheet = SettingsSheetType.LIMITS
                selectedTab = NoviqDestination.SETTINGS
                onConsumeQuickEntry()
            }
            AuthQuickEntry.ACTIVITY -> {
                pendingSettingsSheet = SettingsSheetType.ACTIVITY
                selectedTab = NoviqDestination.SETTINGS
                onConsumeQuickEntry()
            }
            null -> Unit
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(
        lifecycleOwner,
        currentUserId,
        userDisplayName,
        preferences.studentGrade,
        preferences.studentSection,
        activeTutorSubject,
        manualSyncTrigger
    ) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val db = obtainFirestoreSafely(hostContext.applicationContext)
            syncManager.syncWithCloud(
                userId = currentUserId,
                displayName = userProfile?.displayName ?: userDisplayName,
                gradeLevel = preferences.studentGrade,
                section = preferences.studentSection,
                preferredSubject = activeTutorSubject,
                sessionRepository = StudySessionRepository(db),
                progressRepository = ProgressRepository(db),
                memoryRepository = memoryRepository
            )
        }
    }

    LaunchedEffect(lifecycleOwner, selectedTab, activeTutorSubject, activeVoiceSubject) {
        val studySubject = when (selectedTab) {
            NoviqDestination.TUTOR,
            NoviqDestination.WHITEBOARD,
            NoviqDestination.REINFORCEMENT,
            NoviqDestination.STUDY_TOOLS,
            NoviqDestination.LIBRARY,
            NoviqDestination.MEMORY -> activeTutorSubject
            NoviqDestination.VOICE -> activeVoiceSubject
            NoviqDestination.MOTIVATION, NoviqDestination.PROGRESS, NoviqDestination.SETTINGS -> null
        }
        if (studySubject != null) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    delay(20_000L)
                    progressViewModel.recordStudySeconds(studySubject, 20L)
                }
            }
        }
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val drawerScope = rememberCoroutineScope()
    var showHistoryDrawer by remember { mutableStateOf(false) }

    if (drawerState.isOpen) {
        BackHandler {
            drawerScope.launch { drawerState.close() }
        }
    } else if (selectedTab != NoviqDestination.TUTOR) {
        BackHandler {
            selectedTab = NoviqDestination.TUTOR
        }
    } else {
        BackHandler {
            onRequestExitApp()
        }
    }

    val drawerDestination = when (selectedTab) {
        NoviqDestination.TUTOR -> DrawerDestination.CHAT
        NoviqDestination.VOICE -> DrawerDestination.VOICE
        NoviqDestination.MOTIVATION -> DrawerDestination.MOTIVATION
        NoviqDestination.WHITEBOARD -> DrawerDestination.WHITEBOARD
        NoviqDestination.REINFORCEMENT -> DrawerDestination.REINFORCEMENT
        NoviqDestination.STUDY_TOOLS -> DrawerDestination.STUDY_TOOLS
        NoviqDestination.LIBRARY -> if (selectedHubSection == StudyHubSection.IMAGES) {
            DrawerDestination.IMAGES
        } else {
            DrawerDestination.LIBRARY
        }
        NoviqDestination.MEMORY -> DrawerDestination.MEMORY
        NoviqDestination.PROGRESS -> DrawerDestination.PROGRESS
        NoviqDestination.SETTINGS -> DrawerDestination.SETTINGS
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = com.example.ui.components.NoviqSheetDefaults.scrimColor(),
        drawerContent = {
            StudyDrawerContent(
                studentName = userProfile?.displayName ?: userDisplayName,
                studentEmail = userEmail,
                studentPhotoUrl = userPhotoUrl,
                visualVariant = preferences.visualVariant,
                iconStyle = preferences.iconStyle,
                reduceMotion = preferences.reduceMotion,
                sessionsState = sessionsState,
                activeSessionId = activeSessionId,
                currentDestination = drawerDestination,
                syncStatus = syncStatus,
                onRetrySync = { manualSyncTrigger++ },
                onNewChat = {
                    tutorViewModel.startNewSession()
                    selectedTab = NoviqDestination.TUTOR
                    drawerScope.launch { drawerState.close() }
                },
                onSelectSession = { session ->
                    tutorViewModel.selectSession(session)
                    selectedTab = NoviqDestination.TUTOR
                    drawerScope.launch { drawerState.close() }
                },
                onDeleteSession = { id ->
                    tutorViewModel.deleteSession(id)
                },
                onNavigate = { dest ->
                    when (dest) {
                        DrawerDestination.CHAT -> selectedTab = NoviqDestination.TUTOR
                        DrawerDestination.VOICE -> selectedTab = NoviqDestination.VOICE
                        DrawerDestination.MOTIVATION -> selectedTab = NoviqDestination.MOTIVATION
                        DrawerDestination.WHITEBOARD -> selectedTab = NoviqDestination.WHITEBOARD
                        DrawerDestination.REINFORCEMENT -> selectedTab = NoviqDestination.REINFORCEMENT
                        DrawerDestination.STUDY_TOOLS -> selectedTab = NoviqDestination.STUDY_TOOLS
                        DrawerDestination.LIBRARY -> {
                            selectedHubSection = StudyHubSection.LIBRARY
                            selectedTab = NoviqDestination.LIBRARY
                        }
                        DrawerDestination.IMAGES -> {
                            selectedHubSection = StudyHubSection.IMAGES
                            selectedTab = NoviqDestination.LIBRARY
                        }
                        DrawerDestination.MEMORY -> selectedTab = NoviqDestination.MEMORY
                        DrawerDestination.PROGRESS -> selectedTab = NoviqDestination.PROGRESS
                        DrawerDestination.SETTINGS -> selectedTab = NoviqDestination.SETTINGS
                    }
                    drawerScope.launch { drawerState.close() }
                },
                onSignInRequested = onSignInRequested
            )
        }
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                DestinationContent(
                    selectedTab = selectedTab,
                    selectedHubSection = selectedHubSection,
                    pendingSettingsSheet = pendingSettingsSheet,
                    autoListenOnWake = autoListenOnWake,
                    onConsumeAutoListen = { autoListenOnWake = false },
                    onConsumeSettingsSheet = { pendingSettingsSheet = null },
                    onOpenBillingSettings = {
                        pendingSettingsSheet = SettingsSheetType.SOURCES_BILLING
                        selectedTab = NoviqDestination.SETTINGS
                    },
                    tutorViewModel = tutorViewModel,
                    voiceViewModel = voiceViewModel,
                    settingsViewModel = settingsViewModel,
                    imagesViewModel = imagesViewModel,
                    progressViewModel = progressViewModel,
                    reinforcementViewModel = reinforcementViewModel,
                    studentToolsViewModel = studentToolsViewModel,
                    motivationViewModel = motivationViewModel,
                    whiteboardViewModel = whiteboardViewModel,
                    preferences = preferences,
                    preferencesRepository = preferencesRepository,
                    studentDisplayName = userProfile?.displayName ?: userDisplayName,
                    userEmail = userEmail,
                    userPhotoUrl = userPhotoUrl,
                    todayUsage = todayUsage,
                    sessionsState = sessionsState,
                    tutorMemories = tutorMemories,
                    syncStatus = syncStatus,
                    onRetrySync = { manualSyncTrigger++ },
                    libraryCount = (libraryState as? UiState.Success)?.data?.size ?: 0,
                    savedImagesCount = savedImages.size,
                    onOpenDrawer = { drawerScope.launch { drawerState.open() } },
                    onOpenHistory = { showHistoryDrawer = true },
                    onSelectTab = { selectedTab = it },
                    onSelectHubSection = { selectedHubSection = it },
                    onSignedOut = onSignedOut,
                    onSignInRequested = onSignInRequested
                )

                HeyNoviqWakeOverlay(
                    visible = preferences.heyNoviqHotwordEnabled && selectedTab != NoviqDestination.VOICE,
                    reduceMotion = preferences.reduceMotion,
                    onActivateNoviqVoice = {
                        HeyNoviqWakeState.emitWakeSignal()
                        autoListenOnWake = true
                        selectedTab = NoviqDestination.VOICE
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )

                com.example.ui.components.ChatHistoryRightDrawer(
                    visible = showHistoryDrawer,
                    sessionsState = sessionsState,
                    activeSessionId = activeSessionId,
                    reduceMotion = preferences.reduceMotion,
                    onSelectSession = { session ->
                        tutorViewModel.selectSession(session)
                        selectedTab = NoviqDestination.TUTOR
                        showHistoryDrawer = false
                    },
                    onDeleteSession = { id ->
                        tutorViewModel.deleteSession(id)
                    },
                    onNewChat = {
                        tutorViewModel.startNewSession()
                        selectedTab = NoviqDestination.TUTOR
                        showHistoryDrawer = false
                    },
                    onDismiss = { showHistoryDrawer = false }
                )
            }
        }
    }
}

@Composable
private fun DestinationContent(
    selectedTab: NoviqDestination,
    selectedHubSection: StudyHubSection,
    pendingSettingsSheet: SettingsSheetType?,
    autoListenOnWake: Boolean,
    onConsumeAutoListen: () -> Unit,
    onConsumeSettingsSheet: () -> Unit,
    onOpenBillingSettings: () -> Unit,
    tutorViewModel: TutorViewModel,
    voiceViewModel: VoiceViewModel,
    settingsViewModel: SettingsViewModel,
    imagesViewModel: ImagesViewModel,
    progressViewModel: ProgressViewModel,
    reinforcementViewModel: ReinforcementViewModel,
    studentToolsViewModel: StudentToolsViewModel,
    motivationViewModel: MotivationViewModel,
    whiteboardViewModel: WhiteboardViewModel,
    preferences: AppPreferences,
    preferencesRepository: PreferencesRepository,
    studentDisplayName: String,
    userEmail: String?,
    userPhotoUrl: String?,
    todayUsage: DailyUsage,
    sessionsState: UiState<List<StudySession>>,
    tutorMemories: List<TutorMemoryItem>,
    syncStatus: SyncStatus,
    onRetrySync: () -> Unit,
    libraryCount: Int,
    savedImagesCount: Int,
    onOpenDrawer: () -> Unit,
    onOpenHistory: () -> Unit,
    onSelectTab: (NoviqDestination) -> Unit,
    onSelectHubSection: (StudyHubSection) -> Unit,
    onSignedOut: () -> Unit,
    onSignInRequested: () -> Unit
) {
    val activeTutorSubject by tutorViewModel.selectedSubject.collectAsStateWithLifecycle()
    val destScope = rememberCoroutineScope()

    AnimatedContent(
        targetState = selectedTab,
        transitionSpec = {
            com.example.ui.components.ExpressiveMotion.liquidDropHorizontal<NoviqDestination>(
                forward = targetState.ordinal >= initialState.ordinal,
                reduceMotion = preferences.reduceMotion,
                speed = preferences.animationSpeed
            )
        },
        label = "tab_content_transition"
    ) { tab ->
        when (tab) {
            NoviqDestination.TUTOR -> ChatTutorScreen(
                viewModel = tutorViewModel,
                visualVariant = preferences.visualVariant,
                iconStyle = preferences.iconStyle,
                voiceProfile = preferences.voiceProfile,
                voiceSpeechRate = preferences.voiceSpeechRate,
                voiceName = preferences.voiceName,
                liveVoicePreset = preferences.liveVoicePreset,
                liveVoiceSpeechRate = preferences.liveVoiceSpeechRate,
                reduceMotion = preferences.reduceMotion,
                assistantEngineMode = preferences.assistantEngineMode,
                responseRippleSoundEnabled = preferences.responseRippleSoundEnabled,
                studentDisplayName = studentDisplayName,
                studentPhotoUrl = userPhotoUrl,
                studentGradeLevel = preferences.studentGrade,
                onOpenDrawer = onOpenDrawer,
                onOpenHistory = onOpenHistory,
                onOpenVoiceMode = { onSelectTab(NoviqDestination.VOICE) },
                onCreateDiagramFromChat = { topicPrompt ->
                    imagesViewModel.generateFromChatTopic(
                        topicPrompt = topicPrompt,
                        subject = tutorViewModel.selectedSubject.value
                    )
                    onSelectHubSection(StudyHubSection.IMAGES)
                    onSelectTab(NoviqDestination.LIBRARY)
                },
                onOpenReinforcement = {
                    reinforcementViewModel.exitToSubjectSetup()
                    reinforcementViewModel.selectSubject(activeTutorSubject)
                    onSelectTab(NoviqDestination.REINFORCEMENT)
                },
                onOpenStudentTools = {
                    studentToolsViewModel.selectSummarySubject(activeTutorSubject)
                    onSelectTab(NoviqDestination.STUDY_TOOLS)
                },
                onSummarizeMessage = { content ->
                    studentToolsViewModel.summarizeChatMessage(content, activeTutorSubject)
                    onSelectTab(NoviqDestination.STUDY_TOOLS)
                },
                onSaveConceptToFlashcards = { term, subject ->
                    studentToolsViewModel.quickSaveConceptFromChat(term, subject)
                    onSelectTab(NoviqDestination.STUDY_TOOLS)
                },
                onSignInRequested = onSignInRequested
            )

            NoviqDestination.WHITEBOARD -> WhiteboardScreen(
                viewModel = whiteboardViewModel,
                reduceMotion = preferences.reduceMotion,
                onOpenDrawer = onOpenDrawer,
                onExplainInChat = { subject, prompt ->
                    tutorViewModel.selectSubject(subject)
                    tutorViewModel.sendMessage(prompt)
                    onSelectTab(NoviqDestination.TUTOR)
                }
            )

            NoviqDestination.VOICE -> VoiceTutorScreen(
                viewModel = voiceViewModel,
                voiceSpeechRate = preferences.voiceSpeechRate,
                voiceProfile = preferences.voiceProfile,
                voiceName = preferences.voiceName,
                liveVoicePreset = preferences.liveVoicePreset,
                liveVoiceSpeechRate = preferences.liveVoiceSpeechRate,
                liveVoiceName = preferences.liveVoiceName,
                onSelectLiveVoicePreset = { settingsViewModel.setLiveVoicePreset(it) },
                liveCaptionsEnabled = preferences.liveCaptionsEnabled,
                onToggleCaptions = { settingsViewModel.setLiveCaptionsEnabled(it) },
                reduceMotion = preferences.reduceMotion,
                responseRippleSoundEnabled = preferences.responseRippleSoundEnabled,
                autoListenOnWake = autoListenOnWake,
                onConsumeAutoListen = onConsumeAutoListen,
                onOpenDrawer = onOpenDrawer,
                onEndVoiceSession = { onSelectTab(NoviqDestination.TUTOR) }
            )

            NoviqDestination.MOTIVATION -> MotivationScreen(
                viewModel = motivationViewModel,
                reduceMotion = preferences.reduceMotion,
                onOpenDrawer = onOpenDrawer,
                onBackToStudyChat = { onSelectTab(NoviqDestination.TUTOR) },
                voiceSpeechRate = preferences.voiceSpeechRate,
                voiceProfile = preferences.voiceProfile,
                voiceName = preferences.voiceName
            )

            NoviqDestination.REINFORCEMENT -> SubjectReinforcementScreen(
                viewModel = reinforcementViewModel,
                activeSubject = activeTutorSubject,
                reduceMotion = preferences.reduceMotion,
                onOpenDrawer = onOpenDrawer,
                onPracticeInChat = { subject, prompt ->
                    tutorViewModel.selectSubject(subject)
                    tutorViewModel.sendMessage(prompt)
                    onSelectTab(NoviqDestination.TUTOR)
                }
            )

            NoviqDestination.STUDY_TOOLS -> StudentStudyToolsScreen(
                viewModel = studentToolsViewModel,
                reduceMotion = preferences.reduceMotion,
                onOpenDrawer = onOpenDrawer,
                onPracticeInChat = { subject, prompt ->
                    tutorViewModel.selectSubject(subject)
                    tutorViewModel.sendMessage(prompt)
                    onSelectTab(NoviqDestination.TUTOR)
                }
            )

            NoviqDestination.LIBRARY -> LibraryAndImagesScreen(
                tutorViewModel = tutorViewModel,
                imagesViewModel = imagesViewModel,
                initialSection = selectedHubSection,
                reduceMotion = preferences.reduceMotion,
                aiBillingActive = preferences.aiBillingActive,
                onOpenDrawer = onOpenDrawer,
                onSectionChanged = onSelectHubSection,
                onStartGuidedTopic = { subject, prompt ->
                    tutorViewModel.startNewSession(subject)
                    tutorViewModel.sendMessage(prompt)
                    onSelectTab(NoviqDestination.TUTOR)
                },
                onAnalyzeImageInChat = { bmp, prompt ->
                    tutorViewModel.attachImage(bmp)
                    tutorViewModel.sendMessage("Explícame paso a paso este esquema: $prompt")
                    onSelectTab(NoviqDestination.TUTOR)
                },
                onOpenBillingSettings = onOpenBillingSettings,
                onOpenReinforcement = { subject ->
                    reinforcementViewModel.exitToSubjectSetup()
                    reinforcementViewModel.selectSubject(subject)
                    onSelectTab(NoviqDestination.REINFORCEMENT)
                }
            )

            NoviqDestination.MEMORY -> MemoryScreen(
                memories = tutorMemories,
                syncStatus = syncStatus,
                reduceMotion = preferences.reduceMotion,
                onOpenDrawer = onOpenDrawer,
                onTogglePin = { id -> tutorViewModel.toggleMemoryPin(id) },
                onDeleteMemory = { id -> tutorViewModel.deleteMemoryItem(id) },
                onSaveManualMemory = { topic, summary, subject ->
                    tutorViewModel.saveManualMemory(topic, summary, subject, isPinned = true)
                },
                onContinueInChat = { item ->
                    val subj = SubjectArea.fromRaw(item.subject)
                    tutorViewModel.startNewSession(subj)
                    tutorViewModel.sendMessage(
                        "Continuemos repasando este tema guardado en mi Memoria: \"${item.topic}\". Contexto: ${item.summary}"
                    )
                    onSelectTab(NoviqDestination.TUTOR)
                },
                onRetrySync = onRetrySync
            )

            NoviqDestination.PROGRESS -> ProgressAchievementsScreen(
                viewModel = progressViewModel,
                todayUsage = todayUsage,
                reduceMotion = preferences.reduceMotion,
                onOpenDrawer = onOpenDrawer,
                calendarCellShape = preferences.calendarCellShape,
                calendarColorTheme = preferences.calendarColorTheme,
                calendarDetailMode = preferences.calendarDetailMode,
                onChangeCalendarCellShape = { shape ->
                    destScope.launch { preferencesRepository.setCalendarCellShape(shape) }
                },
                onChangeCalendarColorTheme = { theme ->
                    destScope.launch { preferencesRepository.setCalendarColorTheme(theme) }
                },
                onChangeCalendarDetailMode = { mode ->
                    destScope.launch { preferencesRepository.setCalendarDetailMode(mode) }
                }
            )

            NoviqDestination.SETTINGS -> CustomizationScreen(
                viewModel = settingsViewModel,
                userEmail = userEmail,
                userPhotoUrl = userPhotoUrl,
                todayUsage = todayUsage,
                sessionsState = sessionsState,
                libraryCount = libraryCount,
                savedImagesCount = savedImagesCount,
                initialSheet = pendingSettingsSheet,
                onConsumeInitialSheet = onConsumeSettingsSheet,
                onOpenDrawer = onOpenDrawer,
                onAskNoviq = {
                    tutorViewModel.startNewSession(SubjectArea.MATEMATICA)
                    tutorViewModel.sendMessage(
                        "Hola Noviq, explícame brevemente cómo puedo aprovechar el chat paso a paso, el modo de voz, la biblioteca y las imágenes para estudiar mejor."
                    )
                    onSelectTab(NoviqDestination.TUTOR)
                },
                onNewChat = {
                    tutorViewModel.startNewSession()
                    onSelectTab(NoviqDestination.TUTOR)
                },
                onOpenLibrary = {
                    onSelectHubSection(StudyHubSection.LIBRARY)
                    onSelectTab(NoviqDestination.LIBRARY)
                },
                onOpenImages = {
                    onSelectHubSection(StudyHubSection.IMAGES)
                    onSelectTab(NoviqDestination.LIBRARY)
                },
                onOpenProgress = {
                    onSelectTab(NoviqDestination.PROGRESS)
                },
                onOpenStudentTools = {
                    onSelectTab(NoviqDestination.STUDY_TOOLS)
                },
                onOpenMotivation = {
                    onSelectTab(NoviqDestination.MOTIVATION)
                },
                onOpenWhiteboard = {
                    onSelectTab(NoviqDestination.WHITEBOARD)
                },
                onSignedOut = onSignedOut
            )
        }
    }
}

@Composable
fun HeyNoviqLuminousWakeHalo(
    visible: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)),
        exit = fadeOut(tween(520)),
        modifier = modifier.fillMaxSize()
    ) {
        val phase = if (reduceMotion) {
            0.35f
        } else {
            val transition = rememberInfiniteTransition(label = "hey_noviq_wake_halo")
            val anim by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1600, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "halo_sweep"
            )
            anim
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("hey_noviq_luminous_halo")
        ) {
            val shift = phase * size.width
            val neonBrush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF4285F4),
                    Color(0xFF38BDF8),
                    Color(0xFFA855F7),
                    Color(0xFF34A853),
                    Color(0xFFFBBC05),
                    Color(0xFF4285F4)
                ),
                start = Offset(-size.width + shift, 0f),
                end = Offset(size.width + shift, size.height)
            )
            val corner = 28.dp.toPx()
            drawRoundRect(
                brush = neonBrush,
                cornerRadius = CornerRadius(corner, corner),
                alpha = 0.28f,
                style = Stroke(width = 18.dp.toPx())
            )
            drawRoundRect(
                brush = neonBrush,
                cornerRadius = CornerRadius(corner, corner),
                alpha = 0.92f,
                style = Stroke(width = 5.dp.toPx())
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF38BDF8).copy(alpha = 0.24f),
                        Color(0xFFA855F7).copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.96f),
                    radius = size.width * 0.72f
                ),
                center = Offset(size.width * 0.5f, size.height * 0.96f),
                radius = size.width * 0.72f
            )
        }
    }
}

@Composable
private fun HeyNoviqWakeOverlay(
    visible: Boolean,
    reduceMotion: Boolean,
    onActivateNoviqVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val serviceRunning by HeyNoviqWakeState.isServiceRunning.collectAsStateWithLifecycle()
    var isHotwordListening by remember { mutableStateOf(false) }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            HeyNoviqWakeService.startIfPermitted(context.applicationContext)
            isHotwordListening = true
        }
    }

    val hotwordRecognizer = remember(context) {
        runCatching {
            if (SpeechRecognizer.isRecognitionAvailable(context)) {
                SpeechRecognizer.createSpeechRecognizer(context)
            } else {
                null
            }
        }.getOrNull()
    }

    LaunchedEffect(isHotwordListening) {
        HeyNoviqWakeState.setInAppMicBusy(isHotwordListening)
    }

    DisposableEffect(hotwordRecognizer, visible, isHotwordListening) {
        if (!visible || !isHotwordListening || hotwordRecognizer == null) {
            onDispose { }
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                hotwordRecognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {}
                    override fun onError(error: Int) {
                        isHotwordListening = false
                    }
                    override fun onPartialResults(partialResults: Bundle?) {
                        val matches = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            .orEmpty()
                        if (matches.any { HeyNoviqHotwordMatcher.matches(it) }) {
                            isHotwordListening = false
                            runCatching { hotwordRecognizer.stopListening() }
                            scope.launch { NoviqAudioFeedback.playDictationCue(starting = true) }
                            onActivateNoviqVoice()
                        }
                    }
                    override fun onResults(results: Bundle?) {
                        isHotwordListening = false
                        val matches = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            .orEmpty()
                        if (matches.any { HeyNoviqHotwordMatcher.matches(it) }) {
                            scope.launch { NoviqAudioFeedback.playDictationCue(starting = true) }
                            onActivateNoviqVoice()
                        }
                    }
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-419")
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                }
                runCatching { hotwordRecognizer.startListening(intent) }
            } else {
                isHotwordListening = false
            }
            onDispose {
                runCatching { hotwordRecognizer.stopListening() }
            }
        }
    }

    DisposableEffect(hotwordRecognizer) {
        onDispose {
            HeyNoviqWakeState.setInAppMicBusy(false)
            runCatching { hotwordRecognizer?.destroy() }
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        val phase = if (reduceMotion) {
            0.3f
        } else {
            val transition = rememberInfiniteTransition(label = "hey_noviq_glow")
            val anim by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(2200, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "glow_sweep"
            )
            anim
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shadowElevation = 0.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier
                    .padding(bottom = 4.dp)
                    .clickable {
                        val hasMic = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (isHotwordListening || serviceRunning) {
                            isHotwordListening = false
                            scope.launch { NoviqAudioFeedback.playDictationCue(starting = true) }
                            onActivateNoviqVoice()
                        } else if (!hasMic) {
                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else if (hotwordRecognizer != null) {
                            isHotwordListening = true
                        } else {
                            scope.launch { NoviqAudioFeedback.playDictationCue(starting = true) }
                            onActivateNoviqVoice()
                        }
                    }
                    .testTag("hey_noviq_wake_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isHotwordListening || serviceRunning) Icons.Rounded.GraphicEq else Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = when {
                            isHotwordListening -> "Escuchando «Hey Noviq» (se apaga en silencio)…"
                            serviceRunning -> "Hey Noviq activo · Detectando voz"
                            else -> "Hey Noviq · Toca para hablar o di el comando"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Luminous Google Pixel / Gemini style bottom edge glow bar
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            ) {
                val shift = phase * size.width
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF4285F4),
                            Color(0xFF38BDF8),
                            Color(0xFFA855F7),
                            Color(0xFF34A853),
                            Color(0xFFFBBC05),
                            Color(0xFF4285F4)
                        ),
                        startX = -size.width + shift,
                        endX = size.width + shift
                    ),
                    topLeft = Offset.Zero,
                    size = size
                )
            }
        }
    }
}
