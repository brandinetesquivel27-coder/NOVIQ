package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.firebase.configureAppCheck
import com.example.data.auth.authStateFlow
import com.example.data.model.DailyUsage
import com.example.data.model.StudySession
import com.example.data.model.SubjectArea
import com.example.data.model.UiState
import com.example.data.remote.FirebaseAiTutorGateway
import com.example.data.remote.StudyImageGenerator
import com.example.data.repository.AppPreferences
import com.example.data.repository.BackupRepository
import com.example.data.repository.FontDownloadManager
import com.example.data.repository.MotionLevel
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.ProgressRepository
import com.example.data.repository.QuotaRepository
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
import com.example.ui.screens.ProgressAchievementsScreen
import com.example.ui.screens.SettingsSheetType
import com.example.ui.screens.StudyHubSection
import com.example.ui.screens.VoiceTutorScreen
import com.example.ui.theme.NoviqTheme
import com.example.ui.viewmodel.ImagesViewModel
import com.example.ui.viewmodel.ProgressViewModel
import com.example.ui.viewmodel.SettingsViewModel
import com.example.ui.viewmodel.TutorViewModel
import com.example.ui.viewmodel.VoiceViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class NoviqDestination {
    TUTOR,
    VOICE,
    LIBRARY,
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

        enableEdgeToEdge()
        setContent {
            NoviqRootApp()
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

    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(
        initialValue = auth.currentUser
    )

    var showLaunchSplash by rememberSaveable { mutableStateOf(true) }
    var hasEnteredStudySpace by rememberSaveable {
        mutableStateOf(auth.currentUser != null)
    }
    var pendingQuickEntry by rememberSaveable { mutableStateOf<AuthQuickEntry?>(null) }

    val activeAccount = currentUser?.let { user ->
        ActiveStudentAccount(
            uid = user.uid,
            displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Estudiante",
            email = user.email,
            photoUrl = user.photoUrl?.toString()
        )
    }

    val showStudyShell = currentUser != null && hasEnteredStudySpace
    val rootScope = rememberCoroutineScope()

    NoviqTheme(
        themeMode = preferences.themeMode,
        dynamicColor = preferences.useDynamicColor,
        visualVariant = preferences.visualVariant,
        liquidGlassEnabled = preferences.liquidGlassEnabled,
        liquidGlassBlur = preferences.liquidGlassBlur,
        motionLevel = preferences.motionLevel,
        animationSpeed = preferences.animationSpeed,
        reduceMotion = preferences.reduceMotion,
        hapticFeedbackEnabled = preferences.hapticFeedbackEnabled,
        fontStyleId = preferences.fontStyleId,
        customFontPath = preferences.customFontPath
    ) {
        AmbientStudyBackground(
            backgroundStyle = preferences.backgroundStyle,
            wallpaperPreset = preferences.wallpaperPreset,
            customBackgroundPath = preferences.customBackgroundPath,
            motionLevel = preferences.motionLevel,
            reduceMotion = preferences.reduceMotion
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = showStudyShell,
                    transitionSpec = {
                        if (preferences.reduceMotion) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else {
                            (fadeIn(tween(280)) + scaleIn(initialScale = 0.97f)) togetherWith fadeOut(tween(200))
                        }
                    },
                    label = "auth_root_transition"
                ) { inStudySpace ->
                    val user = currentUser
                    if (!inStudySpace || user == null) {
                        AuthScreen(
                            visualVariant = preferences.visualVariant,
                            iconStyle = preferences.iconStyle,
                            reduceMotion = preferences.reduceMotion,
                            studyLanguage = preferences.studyLanguage,
                            themeMode = preferences.themeMode,
                            hapticFeedbackEnabled = preferences.hapticFeedbackEnabled,
                            activeAccount = activeAccount,
                            onAuthSuccess = {
                                if (auth.currentUser != null) {
                                    hasEnteredStudySpace = false
                                }
                            },
                            onEnterStudySpace = {
                                pendingQuickEntry = null
                                hasEnteredStudySpace = true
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
                            onAskNoviq = {
                                pendingQuickEntry = AuthQuickEntry.ASK_NOVIQ
                                hasEnteredStudySpace = true
                            },
                            onNewChat = {
                                pendingQuickEntry = AuthQuickEntry.NEW_CHAT
                                hasEnteredStudySpace = true
                            },
                            onOpenLibrary = {
                                pendingQuickEntry = AuthQuickEntry.LIBRARY
                                hasEnteredStudySpace = true
                            },
                            onOpenImages = {
                                pendingQuickEntry = AuthQuickEntry.IMAGES
                                hasEnteredStudySpace = true
                            },
                            onOpenLimits = {
                                pendingQuickEntry = AuthQuickEntry.LIMITS
                                hasEnteredStudySpace = true
                            },
                            onOpenActivity = {
                                pendingQuickEntry = AuthQuickEntry.ACTIVITY
                                hasEnteredStudySpace = true
                            },
                            onSignedOut = {
                                pendingQuickEntry = null
                                hasEnteredStudySpace = false
                            }
                        )
                    } else {
                        key(user.uid) {
                            AuthenticatedNoviqShell(
                                currentUserId = user.uid,
                                userDisplayName = user.displayName ?: "Estudiante",
                                userEmail = user.email,
                                userPhotoUrl = user.photoUrl?.toString(),
                                preferences = preferences,
                                preferencesRepository = preferencesRepository,
                                initialQuickEntry = pendingQuickEntry,
                                onConsumeQuickEntry = { pendingQuickEntry = null },
                                onSignedOut = {
                                    pendingQuickEntry = null
                                    hasEnteredStudySpace = false
                                }
                            )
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
            }
        }
    }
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
    onSignedOut: () -> Unit
) {
    val tutorGateway = remember { FirebaseAiTutorGateway() }
    val imageGenerator = remember { StudyImageGenerator() }

    val tutorViewModel: TutorViewModel = viewModel(
        key = "tutor_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                TutorViewModel(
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

    LaunchedEffect(preferences) {
        tutorViewModel.syncPreferences(preferences)
    }

    val voiceViewModel: VoiceViewModel = viewModel(
        key = "voice_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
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
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val sessionRepo = StudySessionRepository(db)
                SettingsViewModel(
                    preferencesRepository = preferencesRepository,
                    sessionRepository = sessionRepo,
                    backupRepository = BackupRepository(
                        context = app.applicationContext,
                        preferencesRepository = preferencesRepository,
                        sessionRepository = sessionRepo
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
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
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
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ProgressViewModel(
                    progressRepository = ProgressRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val sessionsState by tutorViewModel.sessionsState.collectAsStateWithLifecycle()
    val activeSessionId by tutorViewModel.activeSessionId.collectAsStateWithLifecycle()
    val todayUsage by tutorViewModel.todayUsage.collectAsStateWithLifecycle()
    val libraryState by tutorViewModel.libraryItemsState.collectAsStateWithLifecycle()
    val savedImages by imagesViewModel.savedImages.collectAsStateWithLifecycle()
    val userProfile by tutorViewModel.userProfile.collectAsStateWithLifecycle()
    val activeTutorSubject by tutorViewModel.selectedSubject.collectAsStateWithLifecycle()
    val activeVoiceSubject by voiceViewModel.selectedSubject.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableStateOf(NoviqDestination.TUTOR) }
    var selectedHubSection by rememberSaveable { mutableStateOf(StudyHubSection.LIBRARY) }
    var pendingSettingsSheet by rememberSaveable { mutableStateOf<SettingsSheetType?>(null) }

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
    LaunchedEffect(lifecycleOwner, selectedTab, activeTutorSubject, activeVoiceSubject) {
        val studySubject = when (selectedTab) {
            NoviqDestination.TUTOR -> activeTutorSubject
            NoviqDestination.VOICE -> activeVoiceSubject
            NoviqDestination.LIBRARY -> activeTutorSubject
            NoviqDestination.PROGRESS, NoviqDestination.SETTINGS -> null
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

    if (drawerState.isOpen) {
        BackHandler {
            drawerScope.launch { drawerState.close() }
        }
    } else if (selectedTab != NoviqDestination.TUTOR) {
        BackHandler {
            selectedTab = NoviqDestination.TUTOR
        }
    }

    val drawerDestination = when (selectedTab) {
        NoviqDestination.TUTOR -> DrawerDestination.CHAT
        NoviqDestination.VOICE -> DrawerDestination.VOICE
        NoviqDestination.LIBRARY -> if (selectedHubSection == StudyHubSection.IMAGES) {
            DrawerDestination.IMAGES
        } else {
            DrawerDestination.LIBRARY
        }
        NoviqDestination.PROGRESS -> DrawerDestination.PROGRESS
        NoviqDestination.SETTINGS -> DrawerDestination.SETTINGS
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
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
                        DrawerDestination.LIBRARY -> {
                            selectedHubSection = StudyHubSection.LIBRARY
                            selectedTab = NoviqDestination.LIBRARY
                        }
                        DrawerDestination.IMAGES -> {
                            selectedHubSection = StudyHubSection.IMAGES
                            selectedTab = NoviqDestination.LIBRARY
                        }
                        DrawerDestination.PROGRESS -> selectedTab = NoviqDestination.PROGRESS
                        DrawerDestination.SETTINGS -> selectedTab = NoviqDestination.SETTINGS
                    }
                    drawerScope.launch { drawerState.close() }
                }
            )
        }
    ) {
        Scaffold(
            containerColor = Color.Transparent,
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
                    preferences = preferences,
                    userEmail = userEmail,
                    userPhotoUrl = userPhotoUrl,
                    todayUsage = todayUsage,
                    sessionsState = sessionsState,
                    libraryCount = (libraryState as? UiState.Success)?.data?.size ?: 0,
                    savedImagesCount = savedImages.size,
                    onOpenDrawer = { drawerScope.launch { drawerState.open() } },
                    onSelectTab = { selectedTab = it },
                    onSelectHubSection = { selectedHubSection = it },
                    onSignedOut = onSignedOut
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
    onConsumeSettingsSheet: () -> Unit,
    onOpenBillingSettings: () -> Unit,
    tutorViewModel: TutorViewModel,
    voiceViewModel: VoiceViewModel,
    settingsViewModel: SettingsViewModel,
    imagesViewModel: ImagesViewModel,
    progressViewModel: ProgressViewModel,
    preferences: AppPreferences,
    userEmail: String?,
    userPhotoUrl: String?,
    todayUsage: DailyUsage,
    sessionsState: UiState<List<StudySession>>,
    libraryCount: Int,
    savedImagesCount: Int,
    onOpenDrawer: () -> Unit,
    onSelectTab: (NoviqDestination) -> Unit,
    onSelectHubSection: (StudyHubSection) -> Unit,
    onSignedOut: () -> Unit
) {
    AnimatedContent(
        targetState = selectedTab,
        transitionSpec = {
            if (preferences.reduceMotion) {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            } else {
                val forward = targetState.ordinal >= initialState.ordinal
                val slideIn = slideInHorizontally(
                    initialOffsetX = { if (forward) it / 12 else -it / 12 },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(tween(240))
                val slideOut = slideOutHorizontally(
                    targetOffsetX = { if (forward) -it / 14 else it / 14 },
                    animationSpec = tween(180)
                ) + fadeOut(tween(180))
                slideIn togetherWith slideOut
            }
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
                reduceMotion = preferences.reduceMotion,
                assistantEngineMode = preferences.assistantEngineMode,
                responseRippleSoundEnabled = preferences.responseRippleSoundEnabled,
                onOpenDrawer = onOpenDrawer,
                onOpenVoiceMode = { onSelectTab(NoviqDestination.VOICE) },
                onCreateDiagramFromChat = { topicPrompt ->
                    imagesViewModel.generateFromChatTopic(
                        topicPrompt = topicPrompt,
                        subject = tutorViewModel.selectedSubject.value,
                        aiBillingActive = preferences.aiBillingActive
                    )
                    onSelectHubSection(StudyHubSection.IMAGES)
                    onSelectTab(NoviqDestination.LIBRARY)
                }
            )

            NoviqDestination.VOICE -> VoiceTutorScreen(
                viewModel = voiceViewModel,
                voiceSpeechRate = preferences.voiceSpeechRate,
                voiceProfile = preferences.voiceProfile,
                voiceName = preferences.voiceName,
                reduceMotion = preferences.reduceMotion,
                responseRippleSoundEnabled = preferences.responseRippleSoundEnabled,
                onOpenDrawer = onOpenDrawer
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
                onOpenBillingSettings = onOpenBillingSettings
            )

            NoviqDestination.PROGRESS -> ProgressAchievementsScreen(
                viewModel = progressViewModel,
                todayUsage = todayUsage,
                reduceMotion = preferences.reduceMotion,
                onOpenDrawer = onOpenDrawer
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
                onSignedOut = onSignedOut
            )
        }
    }
}
