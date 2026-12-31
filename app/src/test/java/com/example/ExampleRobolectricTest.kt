package com.example

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.audio.NoviqRingtonesCatalog
import com.example.core.crash.NoviqCrashGuard
import com.example.core.icons.LauncherIconManager
import com.example.core.notifications.StudyNotificationManager
import com.example.core.wallpapers.NoviqWallpaperDesign
import com.example.data.auth.AuthDiagnosticError
import com.example.data.auth.GoogleOAuthCallbackResult
import com.example.data.auth.buildGoogleOAuthSessionSpec
import com.example.data.auth.parseGoogleOAuthCallbackUrl
import com.example.data.auth.resolveFirebaseProjectId
import com.example.data.auth.resolveGoogleWebClientId
import com.example.data.model.AutoModelTier
import com.example.data.model.DailyUsage
import com.example.data.model.PedagogicalMode
import com.example.data.model.QuotaUsageMode
import com.example.data.model.SessionMode
import com.example.data.model.StudyDayStats
import com.example.data.model.SubjectArea
import com.example.data.remote.DynamicWelcomeContent
import com.example.data.remote.TutorGateway
import com.example.data.remote.TutorRequest
import com.example.data.repository.AppPreferences
import com.example.data.repository.BackupRepository
import com.example.data.repository.BundledFontStyle
import com.example.data.repository.CalendarCellShape
import com.example.data.repository.CalendarColorTheme
import com.example.data.repository.CalendarDetailMode
import com.example.data.repository.FontDownloadManager
import com.example.data.repository.GeminiLiveVoice
import com.example.data.repository.IconMonochromeStyle
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.ProgressRepository
import com.example.data.repository.QuotaRepository
import com.example.data.repository.StudyLanguage
import com.example.data.repository.StudySessionRepository
import com.example.data.repository.ThemeMode
import com.example.data.repository.UpdateCheckRepository
import com.example.data.repository.UpdateCheckResult
import com.example.data.repository.VisualVariant
import com.example.data.repository.WallpaperCategory
import com.example.data.repository.WallpaperPreset
import com.example.ui.components.ExpressiveFloatingPillBar
import com.example.ui.components.GoogleBrandPill
import com.example.ui.components.InteractiveSubjectBoard
import com.example.ui.components.NoviqWallpapersSection
import com.example.ui.components.PreloadedWallpaperCanvas
import com.example.ui.components.ProgressCalendarCard
import com.example.ui.components.SoftReliefSurface
import com.example.ui.components.UsageStatisticsCard
import com.example.data.model.StudySummaryFormat
import com.example.data.model.StudyTaskCategory
import com.example.data.repository.StudentToolsRepository
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatTutorScreen
import com.example.ui.screens.NoviqOnboardingScreen
import com.example.ui.screens.SettingsAboutSheet
import com.example.ui.screens.SettingsRingtonesSheet
import com.example.ui.screens.SettingsUpdatesSheet
import com.example.ui.screens.StudentStudyToolsScreen
import com.example.ui.screens.SubjectReinforcementScreen
import com.example.ui.screens.VoiceAudioWaveVisualizer
import com.example.ui.theme.NoviqTheme
import com.example.ui.viewmodel.ReinforcementViewModel
import com.example.ui.viewmodel.SettingsViewModel
import com.example.ui.viewmodel.StudentToolsViewModel
import com.example.ui.viewmodel.TutorViewModel
import com.example.ui.viewmodel.VoiceViewModel
import com.example.voice.HeyNoviqHotwordMatcher
import com.example.voice.VoiceCallState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Noviq", appName)
        assertEquals("Google", context.getString(R.string.powered_by_google))
        assertEquals("17.6.5", BuildConfig.VERSION_NAME)
        assertEquals(21, BuildConfig.VERSION_CODE)
    }

    @Test
    fun `dark mode forces pure white text and light mode forces pure black text`() {
        var darkOnSurface: Color? = null
        var lightOnSurface: Color? = null
        var darkSurfaceContentColor: Color? = null
        var lightPillContentColor: Color? = null

        composeTestRule.setContent {
            NoviqTheme(
                themeMode = ThemeMode.DARK,
                dynamicColor = false,
                reduceMotion = true,
                fontStyleId = BundledFontStyle.NOVIQ_MODERNO.id
            ) {
                darkOnSurface = MaterialTheme.colorScheme.onSurface
                SoftReliefSurface {
                    darkSurfaceContentColor = LocalContentColor.current
                    Text("Dark Check")
                }
            }
            NoviqTheme(
                themeMode = ThemeMode.LIGHT,
                dynamicColor = false,
                reduceMotion = true,
                fontStyleId = BundledFontStyle.EDITORIAL_SERIF.id
            ) {
                lightOnSurface = MaterialTheme.colorScheme.onSurface
                ExpressiveFloatingPillBar {
                    lightPillContentColor = LocalContentColor.current
                    Text("Light Check")
                }
            }
        }

        composeTestRule.waitForIdle()
        assertEquals(Color.White, darkOnSurface)
        assertEquals(Color.Black, lightOnSurface)
        assertEquals(Color.White, darkSurfaceContentColor)
        assertEquals(Color.Black, lightPillContentColor)
    }

    @Test
    fun `google brand pill displays only Google without Gemini text`() {
        composeTestRule.setContent {
            NoviqTheme(
                themeMode = ThemeMode.DARK,
                reduceMotion = true
            ) {
                GoogleBrandPill()
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Google").assertIsDisplayed()
        composeTestRule.onNodeWithText("Powered by Google Gemini", substring = true).assertDoesNotExist()
    }

    @Test
    fun `distinct origami wallpapers render cleanly in dark and light modes`() {
        composeTestRule.setContent {
            NoviqTheme(
                themeMode = ThemeMode.DARK,
                reduceMotion = true
            ) {
                PreloadedWallpaperCanvas(
                    preset = WallpaperPreset.ANIMAL_ANDEAN_FOX,
                    phase = 0.25f,
                    isDark = true,
                    baseBackground = Color(0xFF0B1020),
                    isThumbnail = false,
                    modifier = Modifier.size(180.dp)
                )
                PreloadedWallpaperCanvas(
                    preset = WallpaperPreset.ANIMAL_COSMIC_WHALE,
                    phase = 0.65f,
                    isDark = false,
                    baseBackground = Color(0xFFF6F8FF),
                    isThumbnail = true,
                    modifier = Modifier.size(96.dp)
                )
            }
        }

        composeTestRule.waitForIdle()
    }

    @Test
    fun `central usage statistics card renders dynamic bar and lite auto deep cooldown rows`() {
        val now = System.currentTimeMillis()
        val usage = DailyUsage(
            windowStartMillis = now - 60_000L,
            usedPercent = 54L,
            maxPercent = 100L
        )

        composeTestRule.setContent {
            NoviqTheme(
                themeMode = ThemeMode.DARK,
                reduceMotion = true
            ) {
                UsageStatisticsCard(
                    todayUsage = usage,
                    reduceMotion = true,
                    showDailyWeeklyTotals = true
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("usage_statistics_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("unified_quota_progress_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("usage_statistics_percent_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("usage_mode_row_fast").assertIsDisplayed()
        composeTestRule.onNodeWithTag("usage_mode_row_auto").assertIsDisplayed()
        composeTestRule.onNodeWithTag("usage_mode_row_deep").assertIsDisplayed()
        composeTestRule.onNodeWithText("54%").assertIsDisplayed()
    }

    @Test
    fun `launcher icon manager maps all 16 icon styles to distinct activity aliases`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val classes = IconMonochromeStyle.entries.map { style ->
            LauncherIconManager.componentNameFor(context, style).className
        }.toSet()
        assertEquals(16, classes.size)
        assertEquals(IconMonochromeStyle.AUTOMATICO, AppPreferences().iconStyle)
        assertEquals(IconMonochromeStyle.AUTOMATICO, IconMonochromeStyle.fromRaw(null))
        assertTrue(classes.contains("com.example.LauncherAutomatico"))
        assertTrue(classes.contains("com.example.Launcher3D"))
        assertTrue(classes.contains("com.example.LauncherCenitDark"))
        assertTrue(classes.contains("com.example.LauncherCristal"))
        assertTrue(classes.contains("com.example.LauncherSimple"))
        assertTrue(classes.contains("com.example.LauncherLiquidGlass"))
        assertTrue(classes.contains("com.example.LauncherNegroPuro"))
        assertTrue(classes.contains("com.example.LauncherBlancoPuro"))
    }

    @Test
    fun `universe wallpaper category exposes 14 planetary presets and renders cleanly`() {
        val universePresets = WallpaperPreset.byCategory(WallpaperCategory.UNIVERSO)
        assertEquals(14, universePresets.size)
        assertEquals(44, WallpaperPreset.entries.size)

        composeTestRule.setContent {
            NoviqTheme(themeMode = ThemeMode.DARK, reduceMotion = true) {
                universePresets.forEach { preset ->
                    PreloadedWallpaperCanvas(
                        preset = preset,
                        phase = 0.4f,
                        isDark = true,
                        baseBackground = Color(0xFF060916),
                        isThumbnail = false,
                        modifier = Modifier.size(120.dp)
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
    }

    @Test
    fun `voice audio wave visualizer, guided and adaptive learning, live voices, and weekly summary work cleanly`() {
        assertEquals("Aprendizaje guiado", PedagogicalMode.GUIDED_LEARNING.label)
        assertEquals("Aprendizaje adaptable", PedagogicalMode.ADAPTIVE_LEARNING.label)
        assertEquals(5, GeminiLiveVoice.entries.size)
        val summary = StudyNotificationManager.buildWeeklySummaryBody(
            summary = null,
            totalSessions = 4,
            totalMessages = 18L
        )
        assertTrue(summary.contains("18 respuestas"))
        assertTrue(summary.contains("4 chats"))

        composeTestRule.setContent {
            NoviqTheme(themeMode = ThemeMode.DARK, reduceMotion = false) {
                VoiceAudioWaveVisualizer(
                    callState = VoiceCallState.SPEAKING,
                    amplitude = 0.72f,
                    reduceMotion = false
                )
            }
        }

        composeTestRule.waitForIdle()
    }

    @Test
    fun `hey noviq hotword matcher and luminous wake halo work cleanly`() {
        assertTrue(HeyNoviqHotwordMatcher.matches("Hey Noviq, ¿me ayudas con física?"))
        assertTrue(HeyNoviqHotwordMatcher.matches("oye noviq abre voz"))
        assertTrue(HeyNoviqHotwordMatcher.matches("hey novik"))
        assertTrue(HeyNoviqHotwordMatcher.matches("hey novic"))
        assertTrue(HeyNoviqHotwordMatcher.matches("ok noviq"))
        assertFalse(HeyNoviqHotwordMatcher.matches("hola como estas"))
        assertFalse(HeyNoviqHotwordMatcher.matches(""))

        com.example.voice.HeyNoviqWakeState.setServiceRunning(false)
        assertFalse(com.example.voice.HeyNoviqWakeState.isServiceRunning.value)
        com.example.voice.HeyNoviqWakeState.setInAppMicBusy(true)
        assertTrue(com.example.voice.HeyNoviqWakeState.isInAppMicBusy.value)
        com.example.voice.HeyNoviqWakeState.setInAppMicBusy(false)
        assertFalse(com.example.voice.HeyNoviqWakeState.isInAppMicBusy.value)

        composeTestRule.setContent {
            NoviqTheme(themeMode = ThemeMode.DARK, reduceMotion = false) {
                HeyNoviqLuminousWakeHalo(
                    visible = true,
                    reduceMotion = false
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hey_noviq_luminous_halo").assertIsDisplayed()
    }

    @Test
    fun `guest mode repositories work with null firestore and noviq crash guard persists recovery info`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        NoviqCrashGuard.clear(context)
        assertNull(NoviqCrashGuard.peekLastCrash(context))

        NoviqCrashGuard.recordCrash(context, IllegalStateException("FirebaseInitTestFailure"))
        val recorded = NoviqCrashGuard.peekLastCrash(context)
        assertNotNull(recorded)
        assertTrue(recorded!!.summary.contains("IllegalStateException"))
        assertTrue(recorded.detail.contains("Noviq v17.6.5"))
        NoviqCrashGuard.clear(context)
        assertNull(NoviqCrashGuard.peekLastCrash(context))

        val sessionRepo = StudySessionRepository(db = null, auth = null)
        val quotaRepo = QuotaRepository(db = null, auth = null)
        val progressRepo = ProgressRepository(db = null, auth = null)
        val guestId = "guest_local_user"

        val sessionId = sessionRepo.createSession(
            userId = guestId,
            subject = SubjectArea.FISICA,
            mode = SessionMode.TEXT,
            title = "MRUV invitado"
        ).getOrThrow()

        val sessions = sessionRepo.observeSessions(guestId).first()
        assertEquals(1, sessions.size)
        assertEquals(sessionId, sessions.first().id)

        val consumed = quotaRepo.consumeTextTurn(guestId, QuotaUsageMode.FAST).getOrThrow()
        assertEquals(QuotaUsageMode.FAST.costPercent, consumed.usedPercent)

        progressRepo.recordStudyActivity(
            userId = guestId,
            subject = SubjectArea.FISICA,
            additionalSeconds = 120L,
            messagesDelta = 2L
        )
        val stats = progressRepo.observeStudyStats(guestId).first()
        assertEquals(1, stats.size)
        assertEquals(120L, stats.first().physicsSeconds)
    }

    @Test
    fun `interactive subject board switches across all 4 subjects and emits chat prompt`() {
        var capturedSubject: SubjectArea? = null
        var capturedPrompt: String = ""

        composeTestRule.setContent {
            NoviqTheme(themeMode = ThemeMode.DARK, reduceMotion = true) {
                InteractiveSubjectBoard(
                    initialSubject = SubjectArea.MATEMATICA,
                    studentGradeLevel = "Admisión UNI / Preuniversitario",
                    reduceMotion = true,
                    onExplainInChat = { subject, prompt ->
                        capturedSubject = subject
                        capturedPrompt = prompt
                    }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("interactive_subject_board").assertIsDisplayed()
        composeTestRule.onNodeWithTag("math_branch_algebra").assertIsDisplayed()

        composeTestRule.onNodeWithTag("whiteboard_subject_biologia").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("whiteboard_subject_quimica").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("whiteboard_subject_fisica").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("physics_division_classical").assertIsDisplayed()

        composeTestRule.onNodeWithTag("whiteboard_subject_comunicacion").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("comm_branch_lenguaje").assertIsDisplayed()
        composeTestRule.onNodeWithTag("whiteboard_send_to_chat_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(SubjectArea.COMUNICACION, capturedSubject)
        assertTrue(capturedPrompt.isNotBlank())
    }

    @Test
    fun `reinforcement flow diagnoses wrong attempts and reaches topic wrap up`() {
        val fakeGateway = object : TutorGateway {
            override fun streamTutorResponse(request: TutorRequest): Flow<String> = flowOf("Ok")
            override suspend fun generateVoiceReply(request: TutorRequest): String = "Ok"
            override suspend fun generateDynamicWelcome(
                studentName: String,
                subject: SubjectArea,
                timePeriod: String
            ): DynamicWelcomeContent = DynamicWelcomeContent("Hola", "Sub", listOf("Tema 1"))
        }
        val vm = ReinforcementViewModel(
            tutorGateway = fakeGateway,
            progressRepository = ProgressRepository(db = null, auth = null),
            currentUserId = "guest_local_user",
            initialSubject = SubjectArea.MATEMATICA
        )
        var chatTriggeredPrompt: String? = null

        composeTestRule.setContent {
            NoviqTheme(themeMode = ThemeMode.DARK, reduceMotion = true) {
                SubjectReinforcementScreen(
                    viewModel = vm,
                    activeSubject = SubjectArea.MATEMATICA,
                    reduceMotion = true,
                    onOpenDrawer = {},
                    onPracticeInChat = { _, prompt -> chatTriggeredPrompt = prompt }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("subject_reinforcement_screen").assertIsDisplayed()

        // Start Matemática reinforcement session from the 4-subject setup hub
        composeTestRule.onNodeWithTag("reinforcement_start_matematica").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Wait up to 3s for batch generation to populate the first exercise
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            vm.uiState.value.currentExercise != null
        }
        composeTestRule.waitForIdle()

        val firstExercise = vm.uiState.value.currentExercise!!
        val wrongIndex = (firstExercise.correctIndex + 1) % firstExercise.options.size

        // Q1 wrong answer triggers ErrorDiagnosticCard
        composeTestRule.onNodeWithTag("reinforcement_option_$wrongIndex").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("reinforcement_error_diagnostic_card"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("reinforcement_error_diagnostic_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reinforcement_next_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Complete remaining exercises in the 10-question block
        val remaining = (vm.uiState.value.targetQuestionCount - 1).coerceAtLeast(1)
        repeat(remaining) {
            composeTestRule.waitUntil(timeoutMillis = 3_000L) {
                vm.uiState.value.currentExercise != null || vm.uiState.value.blockCompleted
            }
            if (!vm.uiState.value.blockCompleted) {
                val ex = vm.uiState.value.currentExercise!!
                composeTestRule.onNodeWithTag("reinforcement_option_${ex.correctIndex}")
                    .performScrollTo()
                    .performClick()
                composeTestRule.waitForIdle()
                composeTestRule.onNodeWithTag("reinforcement_next_button").performScrollTo().performClick()
                composeTestRule.waitForIdle()
            }
        }

        composeTestRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("reinforcement_topic_wrapup_card"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("reinforcement_topic_wrapup_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("wrapup_practice_in_chat_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertNotNull(chatTriggeredPrompt)
        assertTrue(chatTriggeredPrompt!!.contains("Matemática"))
    }

    @Test
    fun `noviq wallpapers section toggles lock and home previews cleanly`() {
        composeTestRule.setContent {
            NoviqTheme(themeMode = ThemeMode.DARK, reduceMotion = true) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    NoviqWallpapersSection(onDownloadNotice = {})
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("noviq_wallpapers_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("noviq_wallpaper_phone_mockup").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("noviq_wallpaper_download_button").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("noviq_wallpaper_preview_home").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("noviq_wallpaper_phone_mockup").performScrollTo()
        composeTestRule.onNodeWithText("Consultar a Noviq…").assertIsDisplayed()

        composeTestRule.onNodeWithTag("noviq_wallpaper_card_${NoviqWallpaperDesign.ORBITA_CIENCIA.id}")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("noviq_wallpaper_preview_lock").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("noviq_wallpaper_phone_mockup").performScrollTo()
        composeTestRule.onNodeWithText("09:41").assertIsDisplayed()
    }

    @Test
    fun `settings updates sheet displays Onyx 17_6_2 hero banner and highlights`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsRepo = PreferencesRepository(context)
        val sessionRepo = StudySessionRepository(db = null, auth = null)
        val settingsVm = SettingsViewModel(
            appContext = context,
            preferencesRepository = prefsRepo,
            sessionRepository = sessionRepo,
            backupRepository = BackupRepository(context, prefsRepo, sessionRepo),
            updateCheckRepository = UpdateCheckRepository(),
            fontDownloadManager = FontDownloadManager(context),
            currentUserId = "guest_local_user",
            userEmail = null
        )

        composeTestRule.setContent {
            NoviqTheme(themeMode = ThemeMode.DARK, reduceMotion = true) {
                SettingsUpdatesSheet(
                    prefs = AppPreferences(),
                    updateState = UpdateCheckResult.Idle,
                    viewModel = settingsVm
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("updates_onyx_hero_banner").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Noviq v17.6.5").assertIsDisplayed()
        composeTestRule.onNodeWithText("Guías visuales Nano Banana 2 Lite").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("official_web_link_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Página Web: https://noviq-app-officialweb.ai.studio").assertIsDisplayed()
        composeTestRule.onNodeWithTag("github_repo_input").assertDoesNotExist()
        composeTestRule.onNodeWithTag("official_web_url_input").assertDoesNotExist()
    }

    @Test
    fun `settings about sheet displays complete team roster Google and GitHub`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsRepo = PreferencesRepository(context)
        val sessionRepo = StudySessionRepository(db = null, auth = null)
        val settingsVm = SettingsViewModel(
            appContext = context,
            preferencesRepository = prefsRepo,
            sessionRepository = sessionRepo,
            backupRepository = BackupRepository(context, prefsRepo, sessionRepo),
            updateCheckRepository = UpdateCheckRepository(),
            fontDownloadManager = FontDownloadManager(context),
            currentUserId = "guest_local_user",
            userEmail = null
        )

        composeTestRule.setContent {
            NoviqTheme(themeMode = ThemeMode.DARK, reduceMotion = true) {
                SettingsAboutSheet(
                    prefs = AppPreferences(),
                    viewModel = settingsVm
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Google", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("GitHub").assertIsDisplayed()
        composeTestRule.onNodeWithTag("about_team_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("BNT X").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Apple 2").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("FranuRJ").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("CarolMA").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Gelin").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `official web url and github releases parser behave accurately`() {
        assertEquals("https://noviq-app-officialweb.ai.studio", AppPreferences.DEFAULT_EXTERNAL_WEB_URL)
        assertEquals("TU_USUARIO/TU_REPO", AppPreferences.DEFAULT_GITHUB_REPO)

        val repo = UpdateCheckRepository()
        assertEquals("octocat/noviq-onyx", repo.extractGithubSlug("https://github.com/octocat/noviq-onyx"))
        assertEquals("octocat/noviq-onyx", repo.extractGithubSlug("octocat/noviq-onyx/releases"))

        val newerReleaseJson = """
            {
              "tag_name": "v18.0.0",
              "name": "Noviq v18.0.0",
              "published_at": "2026-12-09T14:30:00Z",
              "body": "Mejoras de estabilidad y pizarras.",
              "html_url": "https://github.com/octocat/noviq-onyx/releases/tag/v18.0.0",
              "assets": [
                {
                  "name": "noviq-release.apk",
                  "size": 26214400,
                  "browser_download_url": "https://github.com/octocat/noviq-onyx/releases/download/v18.0.0/noviq-release.apk"
                }
              ]
            }
        """.trimIndent()
        val parsedNew = repo.parseGithubReleaseJson(
            body = newerReleaseJson,
            fallbackUrl = "https://github.com/octocat/noviq-onyx/releases/latest"
        )
        assertTrue(parsedNew is UpdateCheckResult.UpdateAvailable)
        val avail = parsedNew as UpdateCheckResult.UpdateAvailable
        assertEquals("v18.0.0", avail.latestVersionName)
        assertEquals("Noviq v18.0.0", avail.releaseTitle)
        assertEquals("25.0 MB", avail.packageSizeLabel)
        assertTrue(avail.publishedDateLabel.contains("2026"))
        assertEquals(
            "https://github.com/octocat/noviq-onyx/releases/download/v18.0.0/noviq-release.apk",
            avail.downloadUrl
        )

        val sameReleaseJson = """
            {
              "tag_name": "v17.6.5",
              "html_url": "https://github.com/octocat/noviq-onyx/releases/tag/v17.6.5",
              "assets": []
            }
        """.trimIndent()
        val parsedSame = repo.parseGithubReleaseJson(
            body = sameReleaseJson,
            fallbackUrl = "https://github.com/octocat/noviq-onyx/releases/latest"
        )
        assertTrue(parsedSame is UpdateCheckResult.UpToDate)
    }

    @Test
    fun `ai errors in chat and voice never deduct usage quota`() = runBlocking {
        val failingGateway = object : TutorGateway {
            override fun streamTutorResponse(request: TutorRequest): Flow<String> = flow {
                throw IllegalStateException("Firebase App check token is invalid")
            }

            override suspend fun generateVoiceReply(request: TutorRequest): String {
                throw IllegalStateException("Firebase App check token is invalid")
            }

            override suspend fun generateDynamicWelcome(
                studentName: String,
                subject: SubjectArea,
                timePeriod: String
            ): DynamicWelcomeContent = DynamicWelcomeContent("Hola", "Sub", listOf("Tema 1"))
        }

        val sessionRepo = StudySessionRepository(db = null, auth = null)
        val quotaRepo = QuotaRepository(db = null, auth = null)
        val progressRepo = ProgressRepository(db = null, auth = null)
        val guestId = "guest_quota_error_guard"

        val tutorVm = TutorViewModel(
            sessionRepository = sessionRepo,
            quotaRepository = quotaRepo,
            progressRepository = progressRepo,
            tutorGateway = failingGateway,
            currentUserId = guestId,
            initialDisplayName = "Estudiante"
        )
        tutorVm.sendMessage("Explícame derivadas paso a paso")

        val deadline = System.currentTimeMillis() + 3_000L
        while (tutorVm.isSending.value && System.currentTimeMillis() < deadline) {
            delay(40L)
        }
        assertNotNull(tutorVm.bannerError.value)
        assertEquals(0L, quotaRepo.observeTodayUsage(guestId).first().usedPercent)

        val voiceVm = VoiceViewModel(
            sessionRepository = sessionRepo,
            quotaRepository = quotaRepo,
            progressRepository = progressRepo,
            tutorGateway = failingGateway,
            currentUserId = guestId,
            initialDisplayName = "Estudiante"
        )
        voiceVm.processSpokenPrompt("Hola Noviq", onSpeakReply = {})
        val voiceDeadline = System.currentTimeMillis() + 3_000L
        while (voiceVm.callState.value == VoiceCallState.THINKING && System.currentTimeMillis() < voiceDeadline) {
            delay(40L)
        }
        assertEquals(VoiceCallState.ERROR, voiceVm.callState.value)
        assertEquals(0L, quotaRepo.observeTodayUsage(guestId).first().usedPercent)
    }

    @Test
    fun `ringtones catalog has 6 tracks with Over The Horizon star track and 3 featured tracks with covers`() {
        val tracks = NoviqRingtonesCatalog.tracks
        assertEquals(6, tracks.size)
        assertTrue(tracks.any { it.id.startsWith("pixel_") })

        val star = tracks.first()
        assertTrue(star.isStarTrack)
        assertTrue(star.isFeatured)
        assertEquals("Over The Horizon", star.title)
        assertEquals("BASSCUBE", star.author)
        assertEquals("Over The Horizon.mp3", star.fileName)
        assertNotNull(star.coverResId)

        val orange = tracks.firstOrNull { it.id == "orange_spyair" }
        assertNotNull(orange)
        assertTrue(orange!!.isFeatured)
        assertEquals("Orange", orange.title)
        assertEquals("SPYAIR", orange.author)
        assertNotNull(orange.coverResId)

        val luzRoja = tracks.firstOrNull { it.id == "luz_roja_bxkq" }
        assertNotNull(luzRoja)
        assertTrue(luzRoja!!.isFeatured)
        assertEquals("Luz Roja", luzRoja.title)
        assertEquals("bxkq", luzRoja.author)
        assertNotNull(luzRoja.coverResId)

        val beyondSea = tracks.firstOrNull { it.id == "beyond_the_sea_clear_sky" }
        assertNotNull(beyondSea)
        assertTrue(beyondSea!!.isFeatured)
        assertEquals("Beyond the Sea is Freedom", beyondSea.title)
        assertEquals("Clear Sky", beyondSea.author)
        assertNotNull(beyondSea.coverResId)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsRepo = PreferencesRepository(context)
        val sessionRepo = StudySessionRepository(db = null, auth = null)
        val settingsVm = SettingsViewModel(
            appContext = context,
            preferencesRepository = prefsRepo,
            sessionRepository = sessionRepo,
            backupRepository = BackupRepository(context, prefsRepo, sessionRepo),
            updateCheckRepository = UpdateCheckRepository(),
            fontDownloadManager = FontDownloadManager(context),
            currentUserId = "guest_local_user",
            userEmail = null
        )

        composeTestRule.setContent {
            NoviqTheme(themeMode = ThemeMode.DARK, reduceMotion = true) {
                SettingsRingtonesSheet(
                    reduceMotion = true,
                    viewModel = settingsVm
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ringtone_item_over_the_horizon").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ringtone_star_badge_over_the_horizon", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("ringtone_featured_badge_orange_spyair", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("1. Over The Horizon").assertIsDisplayed()
        composeTestRule.onNodeWithText("2. Orange").assertIsDisplayed()
        composeTestRule.onNodeWithText("BASSCUBE", substring = true).assertIsDisplayed()

        // Verify clicking play activates the media player card and doesn't throw MediaPlayer state errors
        composeTestRule.onNodeWithTag("ringtone_play_over_the_horizon").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ringtone_media_player").assertIsDisplayed()
    }

    @Test
    fun `progress calendar supports customization controls and month navigation`() {
        var latestShape = CalendarCellShape.ROUNDED_SQUARE
        var latestTheme = CalendarColorTheme.ONYX_NEON
        val sampleDays = mapOf(
            "2026-12-01" to StudyDayStats(
                userId = "u1",
                dateKey = "2026-12-01",
                mathSeconds = 900L,
                messagesCount = 4L
            )
        )

        composeTestRule.setContent {
            NoviqTheme(themeMode = ThemeMode.DARK, reduceMotion = true) {
                ProgressCalendarCard(
                    dayStatsByDate = sampleDays,
                    currentStreakDays = 3,
                    bestStreakDays = 5,
                    cellShape = latestShape,
                    colorTheme = latestTheme,
                    detailMode = CalendarDetailMode.MINUTES,
                    reduceMotion = true,
                    onChangeCellShape = { latestShape = it },
                    onChangeColorTheme = { latestTheme = it },
                    onChangeDetailMode = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("progress_calendar_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("calendar_month_year_header").assertIsDisplayed()
        composeTestRule.onNodeWithTag("calendar_customize_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calendar_customizer_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("calendar_shape_diamond").performClick()
        composeTestRule.onNodeWithTag("calendar_theme_streak_fire").performClick()
        composeTestRule.waitForIdle()
        assertEquals(CalendarCellShape.DIAMOND, latestShape)
        assertEquals(CalendarColorTheme.STREAK_FIRE, latestTheme)
    }

    @Test
    fun `onboarding guide navigates smoothly to Todo listo Noviq esta listo para usarse`() {
        var finished = false
        composeTestRule.setContent {
            NoviqTheme(themeMode = ThemeMode.DARK, reduceMotion = true) {
                NoviqOnboardingScreen(
                    studentName = "Lucía",
                    visualVariant = VisualVariant.SOFT_AURORA,
                    iconStyle = IconMonochromeStyle.CRISTAL,
                    reduceMotion = true,
                    onFinishOnboarding = { finished = true }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("noviq_onboarding_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("onboarding_skip_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("onboarding_ready_title").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Todo listo, Noviq está listo para usarse").assertIsDisplayed()
        composeTestRule.onNodeWithTag("onboarding_back_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("onboarding_finish_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(finished)
    }

    @Test
    fun `gemini live 4 voice presets and google client id resolve cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val clientId = resolveGoogleWebClientId(context)
        assertTrue(clientId.isNotBlank())
        assertTrue(clientId.endsWith(".apps.googleusercontent.com"))

        val apiVoices = GeminiLiveVoice.entries.map { it.apiVoiceName }.toSet()
        assertEquals(setOf("Kore", "Zephyr", "Puck", "Charon", "Aoede"), apiVoices)
    }

    @Test
    fun `high contrast theme scales typography and sets accessible colors`() {
        var darkBg: Color? = null
        var lightBg: Color? = null
        var scaledBodySize = 0f

        composeTestRule.setContent {
            NoviqTheme(
                themeMode = ThemeMode.DARK,
                dynamicColor = false,
                reduceMotion = true,
                fontScale = 1.3f,
                highContrastEnabled = true
            ) {
                darkBg = MaterialTheme.colorScheme.background
                scaledBodySize = MaterialTheme.typography.bodyLarge.fontSize.value
            }
            NoviqTheme(
                themeMode = ThemeMode.LIGHT,
                dynamicColor = false,
                reduceMotion = true,
                fontScale = 1.0f,
                highContrastEnabled = true
            ) {
                lightBg = MaterialTheme.colorScheme.background
            }
        }

        composeTestRule.waitForIdle()
        assertEquals(Color.Black, darkBg)
        assertEquals(Color.White, lightBg)
        assertTrue(scaledBodySize > 20f)
    }

    @Test
    fun `welcome auth screen renders latam spanish and expanded accessibility controls`() {
        var highContrastSelected = false
        var selectedScale = 1.0f

        composeTestRule.setContent {
            NoviqTheme(themeMode = ThemeMode.DARK, reduceMotion = true) {
                AuthScreen(
                    visualVariant = VisualVariant.MINIMAL_GRAPHITE,
                    iconStyle = IconMonochromeStyle.CENIT_DARK,
                    reduceMotion = true,
                    studyLanguage = StudyLanguage.ES_LATAM,
                    highContrastEnabled = highContrastSelected,
                    fontScale = selectedScale,
                    activeAccount = null,
                    onAuthSuccess = {},
                    onEnterStudySpace = {},
                    onToggleHighContrast = { highContrastSelected = it },
                    onSelectFontScale = { selectedScale = it },
                    onSignedOut = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        // Screen 1 shows ONLY "Empezar", NO guest button
        composeTestRule.onNodeWithTag("welcome_start_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("enter_as_guest_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("welcome_start_button").performClick()
        composeTestRule.waitForIdle()

        // Step 1: Grado y Sección (Secundaria)
        composeTestRule.onNodeWithTag("wizard_grade_3").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("wizard_next_button").performClick()
        composeTestRule.waitForIdle()

        // Step 2: 3 languages
        composeTestRule.onNodeWithTag("welcome_lang_es_latam").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("welcome_lang_pt_br").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("welcome_lang_en").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("wizard_next_button").performClick()
        composeTestRule.waitForIdle()

        // Step 3: Accessibility controls
        composeTestRule.onNodeWithTag("welcome_accessibility_panel").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("a11y_high_contrast_switch").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("a11y_scale_grande").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(highContrastSelected)
        assertEquals(1.15f, selectedScale)
    }

    @Test
    fun `chat tutor screen opens pomodoro and quick formula study tools sheet`() {
        val fakeGateway = object : TutorGateway {
            override fun streamTutorResponse(request: TutorRequest): Flow<String> = flowOf("Ok")
            override suspend fun generateVoiceReply(request: TutorRequest): String = "Ok"
            override suspend fun generateDynamicWelcome(
                studentName: String,
                subject: SubjectArea,
                timePeriod: String
            ): DynamicWelcomeContent = DynamicWelcomeContent("Hola", "Sub", listOf("Tema 1"))
        }
        val tutorVm = TutorViewModel(
            sessionRepository = StudySessionRepository(db = null, auth = null),
            quotaRepository = QuotaRepository(db = null, auth = null),
            progressRepository = ProgressRepository(db = null, auth = null),
            tutorGateway = fakeGateway,
            currentUserId = "guest_local_user",
            initialDisplayName = "Estudiante"
        )

        composeTestRule.setContent {
            NoviqTheme(themeMode = ThemeMode.DARK, reduceMotion = true) {
                ChatTutorScreen(
                    viewModel = tutorVm,
                    visualVariant = VisualVariant.SOFT_AURORA,
                    iconStyle = IconMonochromeStyle.CRISTAL,
                    voiceProfile = com.example.data.repository.VoiceProfile.SERENA,
                    voiceSpeechRate = 1.0f,
                    reduceMotion = true,
                    onOpenDrawer = {},
                    onOpenVoiceMode = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("open_study_tools_chip").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pomodoro_toggle_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("pomodoro_reset_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_formula_card_0").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_input_field").assertIsDisplayed()
    }

    @Test
    fun `auth diagnostics and guest store share data across instances cleanly`() = runBlocking {
        val diag = AuthDiagnosticError(
            code = "GMS_10 (DEVELOPER_ERROR)",
            title = "Error de Google Sign-In (10)",
            message = "Falta huella SHA-1 en Firebase.",
            technicalDetail = "ApiException: 10"
        )
        val formatted = diag.toFormattedDetail()
        assertTrue(formatted.contains("GMS_10 (DEVELOPER_ERROR)"))
        assertTrue(formatted.contains("Detalle técnico: ApiException: 10"))

        val repoA = StudySessionRepository(db = null, auth = null)
        val repoB = StudySessionRepository(db = null, auth = null)
        val guestSessionId = repoA.createSession(
            userId = "guest_local_user",
            subject = SubjectArea.MATEMATICA,
            mode = SessionMode.TEXT,
            title = "Álgebra Invitado"
        ).getOrThrow()

        val sessionsFromB = repoB.observeSessions("guest_local_user").first()
        assertTrue(sessionsFromB.any { it.id == guestSessionId && it.title == "Álgebra Invitado" })

        val connectRes = repoB.connectAuthenticatedAccount(
            userId = "user_google_123",
            googleDisplayName = "Ana Pérez"
        )
        assertTrue(connectRes.isSuccess)
        assertEquals(false, connectRes.getOrNull())

        val progressA = ProgressRepository(db = null, auth = null)
        val progressB = ProgressRepository(db = null, auth = null)
        progressA.recordStudyActivity(
            userId = "guest_local_user",
            subject = SubjectArea.FISICA,
            additionalSeconds = 45L,
            messagesDelta = 1L
        )
        val guestStatsBeforeMigrate = progressB.observeStudyStats("guest_local_user").first()
        assertTrue(guestStatsBeforeMigrate.any { it.physicsSeconds >= 45L })
        progressB.migrateGuestProgressToUser("user_google_123")
    }

    @Test
    fun `auth screen displays google sign in and guest entry buttons cleanly`() {
        composeTestRule.setContent {
            NoviqTheme(themeMode = ThemeMode.DARK, reduceMotion = true) {
                AuthScreen(
                    visualVariant = VisualVariant.MINIMAL_GRAPHITE,
                    iconStyle = IconMonochromeStyle.CENIT_DARK,
                    reduceMotion = true,
                    activeAccount = null,
                    onAuthSuccess = {},
                    onEnterStudySpace = {},
                    onSignedOut = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        // Screen 0 hides Google Sign-In and Guest button
        composeTestRule.onNodeWithTag("welcome_start_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_sign_in_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("enter_as_guest_button").assertDoesNotExist()

        // Advance Step 0 -> 1 -> 2 -> 3 -> 4
        composeTestRule.onNodeWithTag("welcome_start_button").performClick()
        composeTestRule.waitForIdle()
        repeat(3) {
            composeTestRule.onNodeWithTag("wizard_next_button").performClick()
            composeTestRule.waitForIdle()
        }

        // Step 4 reveals Google Sign-In and Guest entry
        composeTestRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("enter_as_guest_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("enter_as_guest_button").performClick()
        composeTestRule.waitForIdle()

        // Guest security explanation dialog is displayed with confirmation
        composeTestRule.onNodeWithTag("guest_notice_confirm_button").performClick()
        composeTestRule.waitForIdle()

        // Step 5 shows confirmation screen
        composeTestRule.onNodeWithTag("wizard_configured_title").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("welcome_finish_button").assertIsDisplayed()
    }

    @Test
    fun `web google oauth session spec and callback parser avoid package cert hash and extract id token`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val clientId = resolveGoogleWebClientId(context)
        val projectId = resolveFirebaseProjectId(context)
        assertTrue(clientId.endsWith(".apps.googleusercontent.com"))
        assertTrue(projectId.isNotBlank())

        val spec = buildGoogleOAuthSessionSpec(
            context = context,
            state = "noviq_state_123",
            nonce = "noviq_nonce_456"
        ).getOrThrow()
        assertTrue(spec.authorizationUrl.startsWith("https://accounts.google.com/o/oauth2/v2/auth"))
        assertTrue(spec.authorizationUrl.contains("response_type=id_token"))
        assertTrue(spec.authorizationUrl.contains(clientId))
        assertEquals("https://$projectId.firebaseapp.com/__/auth/handler", spec.redirectUriPrefix)

        val okCallback = parseGoogleOAuthCallbackUrl(
            rawUrl = "${spec.redirectUriPrefix}#state=noviq_state_123&id_token=eyJhbGciOiJSUzI1NiJ9.payload.sig&token_type=Bearer",
            redirectUriPrefix = spec.redirectUriPrefix,
            expectedState = "noviq_state_123"
        )
        assertTrue(okCallback is GoogleOAuthCallbackResult.IdTokenSuccess)
        assertEquals(
            "eyJhbGciOiJSUzI1NiJ9.payload.sig",
            (okCallback as GoogleOAuthCallbackResult.IdTokenSuccess).idToken
        )

        val cancelledCallback = parseGoogleOAuthCallbackUrl(
            rawUrl = "${spec.redirectUriPrefix}?error=access_denied&state=noviq_state_123",
            redirectUriPrefix = spec.redirectUriPrefix,
            expectedState = "noviq_state_123"
        )
        assertTrue(cancelledCallback is GoogleOAuthCallbackResult.CancelledByUser)

        val badStateCallback = parseGoogleOAuthCallbackUrl(
            rawUrl = "${spec.redirectUriPrefix}#state=tampered&id_token=abc",
            redirectUriPrefix = spec.redirectUriPrefix,
            expectedState = "noviq_state_123"
        )
        assertTrue(badStateCallback is GoogleOAuthCallbackResult.Failed)
    }

    @Test
    fun `guest locks deep reasoning on gemini 3_5 flash lite while signed in account activates gemini 3_8 flash and decision`() = runBlocking {
        assertEquals("gemini-3.5-flash-lite", AutoModelTier.AUTO_PRO_FLASH.modelId)
        assertEquals("gemini-3.5-flash-lite", AutoModelTier.AUTO_ECO_LITE.modelId)
        assertEquals("gemini-3.8-flash", AutoModelTier.AUTO_DEEP_REASONING.modelId)

        val capturedRequests = mutableListOf<TutorRequest>()
        val recordingGateway = object : TutorGateway {
            override fun streamTutorResponse(request: TutorRequest): Flow<String> {
                capturedRequests.add(request)
                return flowOf("Respuesta paso a paso")
            }

            override suspend fun generateVoiceReply(request: TutorRequest): String = "Ok"
            override suspend fun generateDynamicWelcome(
                studentName: String,
                subject: SubjectArea,
                timePeriod: String
            ): DynamicWelcomeContent = DynamicWelcomeContent("Hola", "Sub", listOf("Tema 1"))
        }

        val sessionRepo = StudySessionRepository(db = null, auth = null)
        val quotaRepo = QuotaRepository(db = null, auth = null)
        val progressRepo = ProgressRepository(db = null, auth = null)

        // 1. Guest Mode: Deep Reasoning locked, always routes to AUTO_ECO_LITE (gemini-3.5-flash-lite)
        val guestVm = TutorViewModel(
            sessionRepository = sessionRepo,
            quotaRepository = quotaRepo,
            progressRepository = progressRepo,
            tutorGateway = recordingGateway,
            currentUserId = "guest_local_user",
            initialDisplayName = "Invitado"
        )
        assertTrue(guestVm.isGuestMode)
        assertFalse(guestVm.deepReasoningEnabled.value)

        guestVm.toggleDeepReasoning()
        assertFalse(guestVm.deepReasoningEnabled.value)
        assertNotNull(guestVm.guestDeepReasoningNotice.value)
        guestVm.dismissGuestDeepReasoningNotice()
        assertNull(guestVm.guestDeepReasoningNotice.value)

        guestVm.sendMessage("Resuelve x + 2 = 5")
        val guestDeadline = System.currentTimeMillis() + 3_000L
        while (guestVm.isSending.value && System.currentTimeMillis() < guestDeadline) {
            delay(30L)
        }
        val guestReq = capturedRequests.last()
        assertEquals(AutoModelTier.AUTO_ECO_LITE, guestReq.preferredModelTier)
        assertFalse(guestReq.deepResearchEnabled)

        // Ensure guest quota rejects direct DEEP mode calls
        val guestDeepQuotaRes = quotaRepo.consumeTextTurn("guest_local_user", QuotaUsageMode.DEEP)
        assertTrue(guestDeepQuotaRes.isFailure)

        // 2. Signed-in Account: Defaults to FAST_LITE (Gemini 3.5 Flash Lite), and unlocks DEEP_ARGON on toggle
        val accountVm = TutorViewModel(
            sessionRepository = sessionRepo,
            quotaRepository = quotaRepo,
            progressRepository = progressRepo,
            tutorGateway = recordingGateway,
            currentUserId = "google_uid_onyx_1",
            initialDisplayName = "Estudiante"
        )
        assertFalse(accountVm.isGuestMode)
        assertFalse(accountVm.deepReasoningEnabled.value)

        accountVm.sendMessage("Resume la ley de Ohm")
        val fastDeadline = System.currentTimeMillis() + 3_000L
        while (accountVm.isSending.value && System.currentTimeMillis() < fastDeadline) {
            delay(30L)
        }
        val fastAcctReq = capturedRequests.last()
        assertEquals(AutoModelTier.AUTO_ECO_LITE, fastAcctReq.preferredModelTier)
        assertFalse(fastAcctReq.deepResearchEnabled)

        accountVm.toggleDeepReasoning()
        assertTrue(accountVm.deepReasoningEnabled.value)

        accountVm.sendMessage("Demuestra el teorema de Pitágoras")
        val acctDeadline = System.currentTimeMillis() + 3_000L
        while (accountVm.isSending.value && System.currentTimeMillis() < acctDeadline) {
            delay(30L)
        }
        val acctReq = capturedRequests.last()
        assertEquals(AutoModelTier.AUTO_DEEP_REASONING, acctReq.preferredModelTier)
        assertTrue(acctReq.deepResearchEnabled)
    }

    @Test
    fun `settings updates sheet shows Tu Noviq esta actualizado on UpToDate and themed release card on UpdateAvailable`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsRepo = PreferencesRepository(context)
        val sessionRepo = StudySessionRepository(db = null, auth = null)
        val settingsVm = SettingsViewModel(
            appContext = context,
            preferencesRepository = prefsRepo,
            sessionRepository = sessionRepo,
            backupRepository = BackupRepository(context, prefsRepo, sessionRepo),
            updateCheckRepository = UpdateCheckRepository(),
            fontDownloadManager = FontDownloadManager(context),
            currentUserId = "guest_local_user",
            userEmail = null
        )

        val currentUpdateState = androidx.compose.runtime.mutableStateOf<UpdateCheckResult>(
            UpdateCheckResult.UpToDate(
                currentVersionName = "17.6.5",
                currentVersionCode = 21
            )
        )

        composeTestRule.setContent {
            NoviqTheme(themeMode = ThemeMode.DARK, reduceMotion = true) {
                SettingsUpdatesSheet(
                    prefs = AppPreferences(),
                    updateState = currentUpdateState.value,
                    viewModel = settingsVm
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("update_status_uptodate").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Tu Noviq está actualizado").assertIsDisplayed()

        composeTestRule.runOnUiThread {
            currentUpdateState.value = UpdateCheckResult.UpdateAvailable(
                latestVersionName = "18.0.0 Nova",
                latestVersionCode = 22,
                downloadUrl = "https://noviq-app-officialweb.ai.studio",
                releaseNotes = "- Modo examen renovado\n- Fichas de estudio mejoradas",
                highlights = listOf("Modo examen renovado", "Fichas de estudio mejoradas"),
                releaseTitle = "Noviq 18.0.0 Nova",
                publishedDateLabel = "9 dic 2026",
                packageSizeLabel = "25.0 MB"
            )
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("update_available_themed_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("update_metadata_chips").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("download_new_update_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Modo examen renovado", substring = true).assertIsDisplayed()
    }

    @Test
    fun `student tools repository and viewmodel manage summaries tasks and flashcards cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val toolsRepo = StudentToolsRepository(context)
        val sessionRepo = StudySessionRepository(db = null, auth = null)
        val fakeGateway = object : TutorGateway {
            override fun streamTutorResponse(request: TutorRequest): Flow<String> = flowOf("Ok")
            override suspend fun generateVoiceReply(request: TutorRequest): String = "Ok"
            override suspend fun generateDynamicWelcome(
                studentName: String,
                subject: SubjectArea,
                timePeriod: String
            ): DynamicWelcomeContent = DynamicWelcomeContent("Hola", "Sub", listOf("Tema 1"))
        }
        val uid = "student_tools_vm_test_${System.currentTimeMillis()}"
        val vm = StudentToolsViewModel(
            toolsRepository = toolsRepo,
            sessionRepository = sessionRepo,
            tutorGateway = fakeGateway,
            currentUserId = uid,
            studentName = "Mateo"
        )

        vm.generateSummary(
            sourceOverride = "MRUV: Movimiento rectilíneo con aceleración constante. Fórmula: d = v0*t + 0.5*a*t^2.",
            subjectOverride = SubjectArea.FISICA,
            formatOverride = StudySummaryFormat.EXAM_GUIDE
        )
        val deadline = System.currentTimeMillis() + 3_000L
        while (vm.activeSummary.value == null && System.currentTimeMillis() < deadline) {
            delay(20L)
        }
        val summary = vm.activeSummary.value
        assertNotNull(summary)
        vm.saveSummaryToLibrary(summary!!)
        vm.extractFlashcardsFromSummary(summary)
        delay(80L)
        assertTrue(sessionRepo.observeLibraryItems(uid).first().isNotEmpty())
        assertTrue(toolsRepo.observeState(uid).first().flashcards.isNotEmpty())

        vm.addTask(
            title = "Resolver 5 ejercicios de MRUV",
            subject = SubjectArea.FISICA,
            category = StudyTaskCategory.HOMEWORK,
            dueLabel = "Mañana",
            reminderEnabled = false
        )
        delay(80L)
        val addedTask = toolsRepo.observeState(uid).first().tasks.firstOrNull()
        assertNotNull(addedTask)
        assertFalse(addedTask!!.isCompleted)
        vm.toggleTaskCompleted(addedTask.id)
        delay(80L)
        assertTrue(toolsRepo.observeState(uid).first().tasks.first().isCompleted)

        vm.quickSaveConceptFromChat("Aceleración", SubjectArea.FISICA)
        delay(80L)
        val card = toolsRepo.observeState(uid).first().flashcards.first { it.term == "Aceleración" }
        assertFalse(card.isMastered)
        vm.toggleFlashcardMastered(card.id)
        delay(80L)
        assertTrue(toolsRepo.observeState(uid).first().flashcards.first { it.id == card.id }.isMastered)
    }

    @Test
    fun `student study tools screen navigates across summaries tasks and flashcards tabs cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val toolsRepo = StudentToolsRepository(context)
        val sessionRepo = StudySessionRepository(db = null, auth = null)
        val fakeGateway = object : TutorGateway {
            override fun streamTutorResponse(request: TutorRequest): Flow<String> = flowOf("Ok")
            override suspend fun generateVoiceReply(request: TutorRequest): String = "Ok"
            override suspend fun generateDynamicWelcome(
                studentName: String,
                subject: SubjectArea,
                timePeriod: String
            ): DynamicWelcomeContent = DynamicWelcomeContent("Hola", "Sub", listOf("Tema 1"))
        }
        val uid = "student_tools_ui_test_${System.currentTimeMillis()}"
        val vm = StudentToolsViewModel(
            toolsRepository = toolsRepo,
            sessionRepository = sessionRepo,
            tutorGateway = fakeGateway,
            currentUserId = uid,
            studentName = "Sofía"
        )

        composeTestRule.setContent {
            NoviqTheme(themeMode = ThemeMode.DARK, reduceMotion = true) {
                StudentStudyToolsScreen(
                    viewModel = vm,
                    reduceMotion = true,
                    onOpenDrawer = {},
                    onPracticeInChat = { _, _ -> }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("summary_input_field")
            .performScrollTo()
            .performTextInput("Teorema de Pitágoras: en todo triángulo rectángulo a^2 + b^2 = c^2.")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("generate_summary_button")
            .performScrollTo()
            .performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            vm.activeSummary.value != null
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("summary_result_card"))
        composeTestRule.onNodeWithTag("summary_result_card").assertIsDisplayed()
        composeTestRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("summary_to_flashcards_button"))
        composeTestRule.onNodeWithTag("summary_to_flashcards_button").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            vm.flashcards.value.isNotEmpty()
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("tools_tab_tasks").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("add_task_fab_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("task_title_input").performTextInput("Repasar triángulos notables")
        composeTestRule.onNodeWithTag("confirm_add_task_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            vm.tasks.value.any { it.title.contains("Repasar triángulos notables") }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Repasar triángulos notables").assertIsDisplayed()

        composeTestRule.onNodeWithTag("tools_tab_flashcards").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("flashcard_deck_card"))
        composeTestRule.onNodeWithTag("flashcard_deck_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("flashcard_deck_card").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("flashcard_mastered_button"))
        composeTestRule.onNodeWithTag("flashcard_mastered_button").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun `special calendar event manager matches holidays and leaves ordinary dates null`() {
        val piDay = com.example.core.calendar.SpecialCalendarEventManager.activeEventForDate(3, 14)
        assertNotNull(piDay)
        assertEquals("pi_day", piDay?.id)

        val patrias = com.example.core.calendar.SpecialCalendarEventManager.activeEventForDate(7, 28)
        assertNotNull(patrias)
        assertEquals("fiestas_patrias", patrias?.id)

        val christmas = com.example.core.calendar.SpecialCalendarEventManager.activeEventForDate(12, 25)
        assertNotNull(christmas)
        assertEquals("christmas", christmas?.id)

        assertNull(com.example.core.calendar.SpecialCalendarEventManager.activeEventForDate(5, 11))
    }

    @Test
    fun `ultra dark mode forces pure black AMOLED background`() {
        var ultraDarkBg: Color? = null
        composeTestRule.setContent {
            NoviqTheme(
                themeMode = ThemeMode.ULTRA_DARK,
                dynamicColor = false,
                reduceMotion = true,
                specialEventOverride = null
            ) {
                ultraDarkBg = MaterialTheme.colorScheme.background
            }
        }
        composeTestRule.waitForIdle()
        assertEquals(Color.Black, ultraDarkBg)
    }

    @Test
    fun `filterStudySessions searches accent insensitively across title subject and preview`() {
        val sessions = listOf(
            com.example.data.model.StudySession(
                id = "s1",
                title = "Ecuación cuadrática y parábola",
                subject = SubjectArea.MATEMATICA.name,
                lastPreview = "Discriminante mayor que cero"
            ),
            com.example.data.model.StudySession(
                id = "s2",
                title = "Célula eucariota y mitocondria",
                subject = SubjectArea.BIOLOGIA.name,
                lastPreview = "Respiración celular"
            )
        )
        val matchAccents = com.example.ui.components.filterStudySessions(sessions, "ecuacion parabola")
        assertEquals(1, matchAccents.size)
        assertEquals("s1", matchAccents.first().id)

        val matchSubject = com.example.ui.components.filterStudySessions(sessions, "biologia mitocondria")
        assertEquals(1, matchSubject.size)
        assertEquals("s2", matchSubject.first().id)

        assertEquals(2, com.example.ui.components.filterStudySessions(sessions, "").size)
    }

    @Test
    fun `quota status pill renders animated mini progress bar`() {
        composeTestRule.setContent {
            NoviqTheme(themeMode = ThemeMode.DARK, reduceMotion = true) {
                com.example.ui.components.QuotaStatusPill(
                    label = "Uso",
                    usedPercent = 42,
                    isWarning = false
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("quota_status_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quota_pill_mini_bar").assertIsDisplayed()
        composeTestRule.onNodeWithText("Uso · 42%").assertIsDisplayed()
    }

    @Test
    fun `motivation of the day locks one daily phrase, removes anime, speaks and transitions to come back later`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var aiCalls = 0
        val fakeGateway = object : TutorGateway {
            override fun streamTutorResponse(request: TutorRequest): Flow<String> = flowOf("Ok")
            override suspend fun generateVoiceReply(request: TutorRequest): String = "Ok"
            override suspend fun generateDynamicWelcome(
                studentName: String,
                subject: SubjectArea,
                timePeriod: String
            ): DynamicWelcomeContent = DynamicWelcomeContent("Hola", "Sub", listOf("Tema"))

            override suspend fun generateMotivationalMessage(
                studentName: String,
                mood: com.example.data.remote.MotivationMood,
                streakDays: Int,
                todayMinutes: Int,
                totalMessages: Long,
                studyLanguage: StudyLanguage
            ): com.example.data.remote.MotivationalMessageResult {
                aiCalls++
                return com.example.data.remote.MotivationalMessageResult(
                    phrase = "Mateo, hoy cada minuto suma para tu meta ✨⚡",
                    encouragementTip = "Repasa 15 minutos con calma.",
                    companionCue = "Voz Noviq",
                    resolvedMood = com.example.data.remote.MotivationMood.ON_STREAK,
                    isAiGenerated = true
                )
            }
        }

        val dailyStore = com.example.data.repository.DailyMotivationStore(context)
        val fixedDayMillis = 1765929600000L // fixed calendar date
        val uid = "test_daily_voice_user_${System.currentTimeMillis()}"
        val vmFirstEntry = com.example.ui.viewmodel.MotivationViewModel(
            tutorGateway = fakeGateway,
            progressRepository = ProgressRepository(db = null, auth = null),
            currentUserId = uid,
            studentName = "Mateo",
            dailyStore = dailyStore,
            initialLanguage = StudyLanguage.ES_LATAM,
            nowProvider = { fixedDayMillis }
        )

        composeTestRule.setContent {
            NoviqTheme(themeMode = ThemeMode.DARK, reduceMotion = true) {
                com.example.ui.screens.MotivationScreen(
                    viewModel = vmFirstEntry,
                    reduceMotion = true,
                    onOpenDrawer = {},
                    onBackToStudyChat = {}
                )
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            vmFirstEntry.uiState.value.speechPhase == com.example.ui.viewmodel.MotivationSpeechPhase.REVEALING_AND_SPEAKING ||
                vmFirstEntry.uiState.value.speechPhase == com.example.ui.viewmodel.MotivationSpeechPhase.DONE_COME_BACK_LATER
        }
        composeTestRule.waitForIdle()
        assertEquals(1, aiCalls)

        // Anime scene and manual companion selector must NOT exist
        composeTestRule.onNodeWithTag("motivation_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("anime_motivation_scene").assertDoesNotExist()
        composeTestRule.onNodeWithTag("motivation_companion_sora").assertDoesNotExist()
        composeTestRule.onNodeWithTag("motivation_pose_chip").assertDoesNotExist()

        // Max 1 emoji allowed in daily phrase
        val storedPhrase = vmFirstEntry.uiState.value.currentMessage.phrase
        assertTrue(storedPhrase.contains("Mateo, hoy cada minuto suma"))
        assertFalse(storedPhrase.contains("✨⚡"))

        // Complete voice playback -> dissolve -> "Vuelve más tarde para más motivación"
        composeTestRule.runOnUiThread {
            vmFirstEntry.onSpeechPlaybackFinished()
            vmFirstEntry.finalizeDissolvedState()
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("motivation_come_back_later").assertIsDisplayed()
        composeTestRule.onNodeWithText("Vuelve más tarde para más motivación").assertIsDisplayed()
        composeTestRule.onNodeWithTag("motivation_back_to_chat_button").assertIsDisplayed()

        // Re-entering on the exact same YYYY-MM-DD date loads DONE_COME_BACK_LATER without calling AI again
        val vmSecondEntry = com.example.ui.viewmodel.MotivationViewModel(
            tutorGateway = fakeGateway,
            progressRepository = ProgressRepository(db = null, auth = null),
            currentUserId = uid,
            studentName = "Mateo",
            dailyStore = dailyStore,
            initialLanguage = StudyLanguage.ES_LATAM,
            nowProvider = { fixedDayMillis + 3_600_000L }
        )
        assertEquals(1, aiCalls)
        assertEquals(
            com.example.ui.viewmodel.MotivationSpeechPhase.DONE_COME_BACK_LATER,
            vmSecondEntry.uiState.value.speechPhase
        )
        assertTrue(vmSecondEntry.uiState.value.isDailyLocked)
    }

    @Test
    fun `standalone whiteboard supports strictly 3 subjects, offline solver, calculator, and AI procedure check`() {
        assertEquals(
            setOf(
                com.example.data.model.PizarraSubject.MATEMATICA,
                com.example.data.model.PizarraSubject.FISICA,
                com.example.data.model.PizarraSubject.QUIMICA,
                com.example.data.model.PizarraSubject.BIOLOGIA
            ),
            com.example.data.model.PizarraSubject.entries.toSet()
        )
        assertEquals("27", com.example.ui.components.whiteboard.NoviqCalculatorEvaluator.evaluate("sqrt(144) + 5 * 3").getOrNull())
        assertEquals("14", com.example.ui.components.whiteboard.NoviqCalculatorEvaluator.evaluate("2^3 + 6").getOrNull())

        val fakeGateway = object : TutorGateway {
            override fun streamTutorResponse(request: TutorRequest): Flow<String> = flowOf("Ok")
            override suspend fun generateVoiceReply(request: TutorRequest): String = "Ok"
            override suspend fun generateDynamicWelcome(
                studentName: String,
                subject: SubjectArea,
                timePeriod: String
            ): DynamicWelcomeContent = DynamicWelcomeContent("Hola", "Sub", listOf("Tema"))
        }
        val vm = com.example.ui.viewmodel.WhiteboardViewModel(tutorGateway = fakeGateway)
        vm.syncPreferences(
            AppPreferences(
                pizarraSelectedSubjects = com.example.data.model.PizarraSubject.entries.toSet(),
                pizarraMasteryMap = mapOf(
                    com.example.data.model.PizarraSubject.MATEMATICA to com.example.data.model.SubjectMasteryLevel.VETERANO,
                    com.example.data.model.PizarraSubject.FISICA to com.example.data.model.SubjectMasteryLevel.PRINCIPIANTE,
                    com.example.data.model.PizarraSubject.QUIMICA to com.example.data.model.SubjectMasteryLevel.NOVATO
                ),
                studentGrade = "Admisión UNI / Preuniversitario",
                studyLanguage = StudyLanguage.ES_LATAM
            )
        )

        composeTestRule.setContent {
            NoviqTheme(themeMode = ThemeMode.DARK, reduceMotion = true) {
                com.example.ui.screens.WhiteboardScreen(
                    viewModel = vm,
                    reduceMotion = true,
                    onOpenDrawer = {},
                    onExplainInChat = { _, _ -> }
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("whiteboard_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pizarra_subject_matematica").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pizarra_subject_fisica").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pizarra_subject_quimica").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pizarra_subject_biologia").assertIsDisplayed()
        composeTestRule.onNodeWithText("Veterano", substring = true).assertIsDisplayed()

        // Toggle local non-AI calculator
        composeTestRule.onNodeWithTag("whiteboard_calculator_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasScrollToIndexAction()).performScrollToIndex(1)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("whiteboard_calculator_panel").assertIsDisplayed()
        composeTestRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("calc_key_7"))
        composeTestRule.onNodeWithTag("calc_key_7").performClick()
        composeTestRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("calc_key_+"))
        composeTestRule.onNodeWithTag("calc_key_+").performClick()
        composeTestRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("calc_key_8"))
        composeTestRule.onNodeWithTag("calc_key_8").performClick()
        composeTestRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("calc_key_equals"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calc_key_equals").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        composeTestRule.waitForIdle()
        assertEquals("expr=${vm.uiState.value.calcExpression}, err=${vm.uiState.value.calcError}", "15", vm.uiState.value.calcResult)
        composeTestRule.onNode(hasScrollToIndexAction()).performScrollToIndex(1)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("calculator_result_text").assertIsDisplayed()

        // Direct formula substitution ("Resolver")
        composeTestRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("whiteboard_solve_button"))
        composeTestRule.onNodeWithTag("whiteboard_solve_button").performClick()
        composeTestRule.waitForIdle()
        assertNotNull(vm.uiState.value.solverResult)
        composeTestRule.onNode(hasScrollToIndexAction())
            .performScrollToIndex(3)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("whiteboard_solver_result_card").assertExists()

        // Generate AI problem & verify step-by-step procedure checker
        composeTestRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("whiteboard_ai_problem_button"))
        composeTestRule.onNodeWithTag("whiteboard_ai_problem_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            vm.uiState.value.aiExercise != null
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("whiteboard_ai_exercise_box"))
        composeTestRule.onNodeWithTag("whiteboard_ai_exercise_box").assertIsDisplayed()
        composeTestRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("whiteboard_procedure_input"))
        composeTestRule.onNodeWithTag("whiteboard_procedure_input")
            .performTextInput("Paso 1: 2x = 12\nPaso 2: x = 6")
        composeTestRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("whiteboard_check_procedure_button"))
        composeTestRule.onNodeWithTag("whiteboard_check_procedure_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            vm.uiState.value.procedureCheckResult != null
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("whiteboard_procedure_result_card").assertExists()
    }

    @Test
    fun `customization screen opens book style detail pages, exposes whiteboard shortcut and mastery settings`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsRepo = PreferencesRepository(context)
        val sessionRepo = StudySessionRepository(db = null, auth = null)
        val settingsVm = SettingsViewModel(
            appContext = context,
            preferencesRepository = prefsRepo,
            sessionRepository = sessionRepo,
            backupRepository = BackupRepository(context, prefsRepo, sessionRepo),
            updateCheckRepository = UpdateCheckRepository(),
            fontDownloadManager = FontDownloadManager(context),
            currentUserId = "guest_local_user",
            userEmail = null
        )

        composeTestRule.setContent {
            NoviqTheme(themeMode = ThemeMode.DARK, reduceMotion = true) {
                com.example.ui.screens.CustomizationScreen(
                    viewModel = settingsVm,
                    userEmail = null,
                    todayUsage = DailyUsage(),
                    sessionsState = com.example.data.model.UiState.Success(emptyList()),
                    libraryCount = 0,
                    savedImagesCount = 0,
                    onAskNoviq = {},
                    onNewChat = {},
                    onOpenLibrary = {},
                    onOpenImages = {},
                    onSignedOut = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        // Focus Music shortcut must be removed; Whiteboard shortcut must exist
        composeTestRule.onNodeWithTag("settings_focus_music").assertDoesNotExist()
        composeTestRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("sign_out_button"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_whiteboard").assertIsDisplayed()

        // Open Language & Pizarra mastery book page
        composeTestRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("settings_language_profile"))
        composeTestRule.onNodeWithTag("settings_language_profile").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_book_detail_container").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_lang_en").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_pizarra_subject_fisica").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_mastery_matematica_veterano").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Return via book back pill button
        composeTestRule.onNodeWithTag("settings_book_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_book_detail_container").assertDoesNotExist()
    }

    @Test
    fun `smart message edit preserves quota on typo fixes and regenerates on meaning changes`() {
        assertFalse(TutorViewModel.hasMeaningChanged("Que es la fotosintesis?", "¿Qué es la fotosíntesis?"))
        assertTrue(TutorViewModel.hasMeaningChanged("Resuelve x + 2 = 5", "Resuelve x + 7 = 5"))
        assertTrue(TutorViewModel.hasMeaningChanged("Explica la mitosis", "Explica la meiosis"))

        var gatewayCalls = 0
        val countingGateway = object : TutorGateway {
            override fun streamTutorResponse(request: TutorRequest): Flow<String> {
                gatewayCalls++
                return flowOf("Respuesta #$gatewayCalls para: ${request.userPrompt}")
            }

            override suspend fun generateVoiceReply(request: TutorRequest): String = "Ok"
            override suspend fun generateDynamicWelcome(
                studentName: String,
                subject: SubjectArea,
                timePeriod: String
            ): DynamicWelcomeContent = DynamicWelcomeContent("Hola", "Sub", listOf("Tema"))

            override suspend fun generateMotivationalMessage(
                studentName: String,
                mood: com.example.data.remote.MotivationMood,
                streakDays: Int,
                todayMinutes: Int,
                totalMessages: Long,
                studyLanguage: StudyLanguage
            ) = com.example.data.remote.MotivationalMessageResult(
                phrase = "Ánimo.",
                encouragementTip = "Tip",
                companionCue = "Cue",
                resolvedMood = com.example.data.remote.MotivationMood.ON_STREAK
            )
        }

        val sessionRepo = StudySessionRepository(db = null, auth = null)
        val quotaRepo = QuotaRepository(db = null, auth = null)
        val progressRepo = ProgressRepository(db = null, auth = null)
        val vm = TutorViewModel(
            sessionRepository = sessionRepo,
            quotaRepository = quotaRepo,
            progressRepository = progressRepo,
            tutorGateway = countingGateway,
            currentUserId = "guest_local_user",
            initialDisplayName = "Invitado"
        )

        vm.sendMessage("Que es la fotosintesis?", wasVoiceInput = false)
        val deadline1 = System.currentTimeMillis() + 3000L
        while ((vm.isSending.value || gatewayCalls < 1) && System.currentTimeMillis() < deadline1) {
            Thread.sleep(20)
        }
        assertEquals(1, gatewayCalls)
        val usageAfterFirst = runBlocking { vm.todayUsage.first { it.textTurnsUsed >= 1L }.textTurnsUsed }
        assertEquals(1L, usageAfterFirst)
        assertNull(vm.voiceAutoReadEvent.value) // Typed prompt must stay silent

        val messages1 = runBlocking {
            (vm.messagesState.first {
                it is com.example.data.model.UiState.Success && it.data.isNotEmpty()
            } as com.example.data.model.UiState.Success).data
        }
        val userMsgId = messages1.first { it.sender == com.example.data.model.MessageSender.USER.name }.id

        // Minor spelling/punctuation edit -> NO AI regeneration, NO quota consumption
        vm.editUserMessage(userMsgId, "¿Qué es la fotosíntesis?")
        Thread.sleep(100)
        assertEquals(1, gatewayCalls)
        assertEquals(usageAfterFirst, runBlocking { vm.todayUsage.first().textTurnsUsed })
        val messages2 = runBlocking {
            (vm.messagesState.first {
                it is com.example.data.model.UiState.Success && it.data.any { msg -> msg.id == userMsgId && msg.isEdited }
            } as com.example.data.model.UiState.Success).data
        }
        val updatedUserMsg = messages2.first { it.id == userMsgId }
        assertEquals("¿Qué es la fotosíntesis?", updatedUserMsg.content)
        assertTrue(updatedUserMsg.isEdited)

        // Semantic change -> regenerates AI reply & consumes quota
        vm.editUserMessage(userMsgId, "Explícame la respiración celular y su ecuación química")
        val deadline2 = System.currentTimeMillis() + 3000L
        while ((vm.isSending.value || gatewayCalls < 2) && System.currentTimeMillis() < deadline2) {
            Thread.sleep(20)
        }
        assertEquals(2, gatewayCalls)
        assertEquals(2L, runBlocking { vm.todayUsage.first { it.textTurnsUsed >= 2L }.textTurnsUsed })

        // Voice-dictated prompt -> DOES emit voiceAutoReadEvent
        vm.sendMessage("¿Cómo balanceo esta ecuación?", wasVoiceInput = true)
        val deadline3 = System.currentTimeMillis() + 3000L
        while ((vm.isSending.value || gatewayCalls < 3 || vm.voiceAutoReadEvent.value == null) && System.currentTimeMillis() < deadline3) {
            Thread.sleep(20)
        }
        assertNotNull(vm.voiceAutoReadEvent.value)
        vm.consumeVoiceAutoReadEvent()
        assertNull(vm.voiceAutoReadEvent.value)
    }

    @Test
    fun `official animated noviq vector isotipo renders cleanly in hero, badge, and breathing home logo`() {
        composeTestRule.setContent {
            NoviqTheme(themeMode = ThemeMode.DARK, reduceMotion = false) {
                com.example.ui.components.NoviqOriginalEmblemVector(
                    color = Color.White,
                    accentColor = Color(0xFF38BDF8),
                    animateEntrance = true,
                    animateLoop = true,
                    isThinking = true,
                    enableGlowAura = true,
                    enableShimmerSweep = true,
                    modifier = Modifier.size(120.dp)
                )
                com.example.ui.components.BreathingNoviqLogo(
                    variant = VisualVariant.SOFT_AURORA,
                    iconStyle = IconMonochromeStyle.CRISTAL,
                    reduceMotion = false,
                    isThinking = true,
                    size = 74.dp,
                    cornerRadius = 22.dp
                )
            }
            NoviqTheme(themeMode = ThemeMode.LIGHT, reduceMotion = true) {
                com.example.ui.components.NoviqLogoBadge(
                    variant = VisualVariant.MINIMAL_GRAPHITE,
                    iconStyle = IconMonochromeStyle.CENIT_BLANCO,
                    isSelected = false,
                    reduceMotion = true,
                    animateEntrance = true
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("noviq_bottom_dock").assertDoesNotExist()
    }

    @Test
    fun `signed in chat reply persists user and tutor messages promptly without auto image errors`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val gateway = object : TutorGateway {
            override fun streamTutorResponse(request: TutorRequest): Flow<String> = flowOf(
                "Explicación clara de la molécula de agua y enlaces covalentes."
            )

            override suspend fun generateVoiceReply(request: TutorRequest): String = "Ok"

            override suspend fun generateDynamicWelcome(
                studentName: String,
                subject: SubjectArea,
                timePeriod: String
            ): DynamicWelcomeContent = DynamicWelcomeContent("Hola", "Sub", listOf("Tema"))
        }

        val sessionRepo = StudySessionRepository(db = null, auth = null)
        val quotaRepo = QuotaRepository(db = null, auth = null)
        val progressRepo = ProgressRepository(db = null, auth = null)
        val userId = "google_user_fast_chat_test"
        val vm = TutorViewModel(
            sessionRepository = sessionRepo,
            quotaRepository = quotaRepo,
            progressRepository = progressRepo,
            tutorGateway = gateway,
            currentUserId = userId,
            initialDisplayName = "Lucía",
            appContext = context
        )

        vm.selectSubject(SubjectArea.QUIMICA)
        vm.sendMessage("Explícame el enlace covalente y la estructura de la molécula de agua")

        val deadline = System.currentTimeMillis() + 3_000L
        while ((vm.isSending.value || vm.activeSessionId.value == null) && System.currentTimeMillis() < deadline) {
            delay(20L)
        }
        assertFalse(vm.isSending.value)
        assertNull(vm.bannerError.value)
        val sessionId = vm.activeSessionId.value!!
        val messages = sessionRepo.observeMessages(userId, sessionId).first()
        val userMsg = messages.firstOrNull { it.sender == com.example.data.model.MessageSender.USER.name }
        val tutorMsg = messages.firstOrNull { it.sender == com.example.data.model.MessageSender.TUTOR.name }
        assertNotNull(userMsg)
        assertNotNull(tutorMsg)
        assertTrue(tutorMsg!!.content.contains("molécula de agua"))
        assertEquals("", tutorMsg.visualGuideError)
    }

    @Test
    fun `guest chat reply persists cleanly without errors`() = runBlocking {
        val gateway = object : TutorGateway {
            override fun streamTutorResponse(request: TutorRequest): Flow<String> = flowOf(
                "Guía paso a paso de enlace covalente."
            )

            override suspend fun generateVoiceReply(request: TutorRequest): String = "Ok"

            override suspend fun generateDynamicWelcome(
                studentName: String,
                subject: SubjectArea,
                timePeriod: String
            ): DynamicWelcomeContent = DynamicWelcomeContent("Hola", "Sub", listOf("Tema"))
        }

        val sessionRepo = StudySessionRepository(db = null, auth = null)
        val quotaRepo = QuotaRepository(db = null, auth = null)
        val progressRepo = ProgressRepository(db = null, auth = null)
        val vm = TutorViewModel(
            sessionRepository = sessionRepo,
            quotaRepository = quotaRepo,
            progressRepository = progressRepo,
            tutorGateway = gateway,
            currentUserId = "guest_local_user",
            initialDisplayName = "Invitado"
        )

        vm.selectSubject(SubjectArea.QUIMICA)
        vm.sendMessage("Explícame el enlace covalente y la estructura de la molécula de agua")

        val deadline = System.currentTimeMillis() + 3_000L
        while ((vm.isSending.value || vm.activeSessionId.value == null) && System.currentTimeMillis() < deadline) {
            delay(20L)
        }
        assertFalse(vm.isSending.value)
        assertNull(vm.bannerError.value)
        val msgs = sessionRepo.observeMessages("guest_local_user", vm.activeSessionId.value!!).first()
        assertTrue(msgs.any { it.sender == com.example.data.model.MessageSender.USER.name })
        assertTrue(msgs.any { it.sender == com.example.data.model.MessageSender.TUTOR.name && it.content.contains("enlace covalente") })
    }

    @Test
    fun `svg sanitizer strips unsafe tags and handlers while keeping schematic primitives`() {
        val raw = """
            ```svg
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 280">
              <script>alert('xss')</script>
              <foreignObject width="100" height="50"><div>bad</div></foreignObject>
              <image href="https://evil.example/x.png" width="10" height="10"/>
              <rect x="0" y="0" width="400" height="280" rx="16" fill="#F8FAFC" onclick="steal()"/>
              <polygon points="80,220 300,220 80,80" fill="#DBEAFE" stroke="#2563EB" stroke-width="2.5"/>
              <text x="150" y="135" fill="#1E293B" font-size="14">c</text>
            </svg>
            ```
        """.trimIndent()
        val clean = com.example.ui.components.SvgSanitizer.sanitize(raw)
        assertNotNull(clean)
        assertFalse(clean!!.contains("<script", ignoreCase = true))
        assertFalse(clean.contains("foreignObject", ignoreCase = true))
        assertFalse(clean.contains("onclick", ignoreCase = true))
        assertFalse(clean.contains("evil.example", ignoreCase = true))
        assertTrue(clean.contains("<polygon"))
        assertTrue(clean.contains("<text"))

        val doc = com.example.ui.components.SvgParser.parse(clean)
        assertNotNull(doc)
        assertEquals(400f, doc!!.viewBox.width, 0.1f)
        assertEquals(3, doc.nodes.size)
    }

    @Test
    fun `auto svg diagram attaches asynchronously and charges extra quota only when needed`() = runBlocking {
        val sampleSvg = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 280">
              <rect x="0" y="0" width="400" height="280" rx="16" fill="#F8FAFC"/>
              <polygon points="90,220 300,220 90,80" fill="#DBEAFE" stroke="#2563EB" stroke-width="2.5"/>
              <text x="195" y="242" text-anchor="middle" fill="#1E293B" font-size="14">a</text>
            </svg>
        """.trimIndent()

        var returnNeeded = true
        val gateway = object : TutorGateway {
            override fun streamTutorResponse(request: TutorRequest): Flow<String> = flowOf(
                "El teorema de Pitágoras relaciona los catetos con la hipotenusa."
            )
            override suspend fun generateVoiceReply(request: TutorRequest): String = "Ok"
            override suspend fun generateDynamicWelcome(
                studentName: String,
                subject: SubjectArea,
                timePeriod: String
            ): DynamicWelcomeContent = DynamicWelcomeContent("Hola", "Sub", listOf("Tema"))
            override suspend fun generateSvgDiagramIfNeeded(
                subject: SubjectArea,
                userPrompt: String,
                explanationSummary: String,
                deepMode: Boolean
            ): com.example.data.remote.SvgDiagramResult = if (returnNeeded) {
                com.example.data.remote.SvgDiagramResult(
                    needed = true,
                    svg = sampleSvg,
                    caption = "Triángulo rectángulo",
                    isComplex = false
                )
            } else {
                com.example.data.remote.SvgDiagramResult(needed = false)
            }
        }

        val sessionRepo = StudySessionRepository(db = null, auth = null)
        val quotaRepo = QuotaRepository(db = null, auth = null)
        val progressRepo = ProgressRepository(db = null, auth = null)
        val userId = "svg_quota_user"
        val vm = TutorViewModel(
            sessionRepository = sessionRepo,
            quotaRepository = quotaRepo,
            progressRepository = progressRepo,
            tutorGateway = gateway,
            currentUserId = userId,
            initialDisplayName = "Sofía"
        )

        // 1. Turn where AI decides SVG is needed: FAST (2%) + SVG simple (2%) = 4%
        vm.sendMessage("Explícame el teorema de Pitágoras con un triángulo rectángulo")
        val deadline1 = System.currentTimeMillis() + 3_000L
        while ((vm.isSending.value || vm.activeSessionId.value == null || vm.generatingSvgMessageIds.value.isNotEmpty()) && System.currentTimeMillis() < deadline1) {
            delay(20L)
        }
        delay(120L)
        val sessionId = vm.activeSessionId.value!!
        val msgs1 = sessionRepo.observeMessages(userId, sessionId).first()
        val tutor1 = msgs1.first { it.sender == com.example.data.model.MessageSender.TUTOR.name }
        assertTrue(tutor1.visualGuideSvg.contains("<polygon"))
        assertTrue(tutor1.visualGuideCaption.contains("(+2%)"))
        val usageAfterSvg = quotaRepo.observeTodayUsage(userId).first()
        assertEquals(4L, usageAfterSvg.usedPercent)

        // 2. Turn where AI decides SVG is NOT needed: only FAST (2%) added -> 6% total
        returnNeeded = false
        vm.sendMessage("¿Qué significa la palabra metáfora en un poema?")
        val deadline2 = System.currentTimeMillis() + 3_000L
        while ((vm.isSending.value || vm.generatingSvgMessageIds.value.isNotEmpty()) && System.currentTimeMillis() < deadline2) {
            delay(20L)
        }
        delay(120L)
        val msgs2 = sessionRepo.observeMessages(userId, sessionId).first()
        val tutor2 = msgs2.last { it.sender == com.example.data.model.MessageSender.TUTOR.name }
        assertEquals("", tutor2.visualGuideSvg)
        val usageAfterNoSvg = quotaRepo.observeTodayUsage(userId).first()
        assertEquals(6L, usageAfterNoSvg.usedPercent)
    }

    @Test
    fun `svg diagram card opens zoom dialog on click and closes cleanly`() {
        val sampleSvg = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 280">
              <rect x="0" y="0" width="400" height="280" rx="16" fill="#F8FAFC"/>
              <circle cx="200" cy="140" r="60" fill="#DBEAFE" stroke="#2563EB" stroke-width="3"/>
              <text x="200" y="145" text-anchor="middle" fill="#1E293B" font-size="14">O</text>
            </svg>
        """.trimIndent()

        composeTestRule.setContent {
            NoviqTheme(
                themeMode = ThemeMode.LIGHT,
                dynamicColor = false,
                reduceMotion = true,
                specialEventOverride = null
            ) {
                com.example.ui.components.SvgDiagramCard(
                    svgMarkup = sampleSvg,
                    caption = "Esquema SVG · Circunferencia (+2%)",
                    animateReveal = false,
                    reduceMotion = true
                )
            }
        }

        composeTestRule.onNodeWithTag("svg_diagram_card").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("svg_zoom_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("svg_zoom_in_button").performClick()
        composeTestRule.onNodeWithText("150%").assertIsDisplayed()
        composeTestRule.onNodeWithTag("svg_zoom_reset_button").performClick()
        composeTestRule.onNodeWithText("100%").assertIsDisplayed()
        composeTestRule.onNodeWithTag("svg_zoom_close_button").performClick()
        composeTestRule.onNodeWithTag("svg_zoom_dialog").assertDoesNotExist()
    }

    @Test
    fun `assistant mode labels hide internal model names and expose clean tiers`() {
        val labels = com.example.data.repository.AssistantEngineMode.entries.map { it.label }
        assertEquals(listOf("Rápido", "Automático", "Profundo"), labels)
        val combined = com.example.data.repository.AssistantEngineMode.entries.joinToString(" ") {
            "${it.label} ${it.subtitle}"
        }
        assertFalse(combined.contains("Flash", ignoreCase = true))
        assertFalse(combined.contains("3.5"))
        assertFalse(combined.contains("3.8"))
        assertFalse(combined.contains("Decision", ignoreCase = true))
        assertFalse(combined.contains("Argon", ignoreCase = true))
    }

    @Test
    fun `glassmorphism presets count is six and live day classifies wmo weather accurately`() {
        assertEquals(6, com.example.data.repository.GlassmorphismPreset.entries.size)
        assertTrue(
            com.example.data.repository.BackgroundStyle.entries.contains(
                com.example.data.repository.BackgroundStyle.LIVE_DAY
            )
        )
        assertEquals(
            com.example.data.remote.LiveWeatherCondition.CLEAR,
            com.example.data.remote.LiveDayWeatherRepository.classifyWmoWeather(
                weatherCode = 0,
                cloudCover = 10,
                precipitationMm = 0f
            )
        )
        assertEquals(
            com.example.data.remote.LiveWeatherCondition.CLOUDY,
            com.example.data.remote.LiveDayWeatherRepository.classifyWmoWeather(
                weatherCode = 3,
                cloudCover = 78,
                precipitationMm = 0f
            )
        )
        assertEquals(
            com.example.data.remote.LiveWeatherCondition.RAINY,
            com.example.data.remote.LiveDayWeatherRepository.classifyWmoWeather(
                weatherCode = 61,
                cloudCover = 90,
                precipitationMm = 1.4f
            )
        )
    }

    @Test
    fun `academic track maps secondary grades and admission uni to catedratico persona`() {
        assertTrue(
            com.example.data.model.AcademicTrack.ALL_GRADE_OPTIONS.contains(
                "Admisión UNI / Universitario"
            )
        )
        assertFalse(com.example.data.model.AcademicTrack.isUniAdmission("4° Secundaria"))
        assertTrue(com.example.data.model.AcademicTrack.isUniAdmission("Admisión UNI / Universitario"))
        assertEquals(
            "Tutor Noviq",
            com.example.data.model.AcademicTrack.personaTitle("4° Secundaria")
        )
        assertEquals(
            "Catedrático",
            com.example.data.model.AcademicTrack.personaTitle("Admisión UNI / Universitario")
        )
        assertEquals(
            "UNI · Catedrático",
            com.example.data.model.AcademicTrack.compactBadgeLabel("Admisión UNI / Universitario")
        )
    }

    @Test
    fun `memory repository extracts study topics, ignores casual greetings, pins and filters`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = com.example.data.repository.MemoryRepository(context = context, db = null, auth = null)
        val uid = "mem_test_user"

        // Casual greeting must be ignored
        val casual = repo.extractAndSaveFromTurn(
            userId = uid,
            subject = SubjectArea.MATEMATICA,
            userPrompt = "Hola como estas",
            tutorReply = "¡Hola! Muy bien, listo para ayudarte.",
            sessionId = "s_casual"
        )
        assertNull(casual)

        // Meaningful study turn must be persisted
        val saved = repo.extractAndSaveFromTurn(
            userId = uid,
            subject = SubjectArea.FISICA,
            userPrompt = "Explícame la segunda ley de Newton en un plano inclinado",
            tutorReply = "Descomponemos el peso en componentes paralelo y perpendicular al plano.",
            sessionId = "s_phys"
        )
        assertNotNull(saved)
        assertTrue(saved!!.topic.contains("Newton", ignoreCase = true))

        repo.togglePin(uid, saved.id)
        val afterPin = repo.currentMemoriesSnapshot(uid).first { it.id == saved.id }
        assertTrue(afterPin.isPinned)

        val filtered = com.example.data.repository.MemoryRepository.filterMemories(
            items = repo.currentMemoriesSnapshot(uid),
            query = "plano inclinado",
            subjectFilter = SubjectArea.FISICA
        )
        assertEquals(1, filtered.size)

        repo.deleteMemory(uid, saved.id)
        assertTrue(repo.currentMemoriesSnapshot(uid).none { it.id == saved.id })
    }

    @Test
    fun `offline sync manager enqueues pending ops and reconciles timestamps`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val syncManager = com.example.data.repository.OfflineFirstSyncManager(context = context, auth = null)

        assertEquals(
            320L,
            com.example.data.repository.OfflineFirstSyncManager.reconcileUpdatedAt(180L, 320L)
        )

        syncManager.refreshInitialStatus("guest_local_user")
        assertEquals(com.example.data.model.SyncStatus.LOCAL_ONLY, syncManager.syncStatus.value)

        syncManager.enqueueSyncOperation("google_uid_test", "memory_upsert")
        assertTrue(syncManager.pendingCount("google_uid_test") >= 1)
        assertTrue(syncManager.syncStatus.value != com.example.data.model.SyncStatus.LOCAL_ONLY)
    }

    @Test
    fun `tutor view model maps unexpected english gateway exception to friendly spanish banner`() = runBlocking {
        val failingGateway = object : TutorGateway {
            override fun streamTutorResponse(request: TutorRequest): Flow<String> = kotlinx.coroutines.flow.flow {
                throw IllegalStateException("Something unexpected happened.")
            }
            override suspend fun generateVoiceReply(request: TutorRequest): String = "Ok"
            override suspend fun generateDynamicWelcome(
                studentName: String,
                subject: SubjectArea,
                timePeriod: String
            ): DynamicWelcomeContent = DynamicWelcomeContent("Hola", "Sub", listOf("Tema"))
        }

        val vm = TutorViewModel(
            sessionRepository = StudySessionRepository(db = null, auth = null),
            quotaRepository = QuotaRepository(db = null, auth = null),
            progressRepository = ProgressRepository(db = null, auth = null),
            tutorGateway = failingGateway,
            currentUserId = "guest_local_user",
            initialDisplayName = "Mateo"
        )

        vm.sendMessage("Hola Noviq, ¿cómo estás hoy?")
        val deadline = System.currentTimeMillis() + 3_000L
        while (vm.isSending.value && System.currentTimeMillis() < deadline) {
            delay(20L)
        }
        delay(60L)
        val err = vm.bannerError.value.orEmpty()
        assertTrue(err.isNotBlank())
        assertFalse(err.contains("Something unexpected happened", ignoreCase = true))
    }

    @Test
    fun `memory screen displays items and dispatches continue, pin, and delete callbacks`() {
        var pinnedId: String? = null
        var deletedId: String? = null
        var continuedId: String? = null

        val sample = com.example.data.model.TutorMemoryItem(
            id = "m_1",
            userId = "u_1",
            topic = "Integrales por sustitución",
            summary = "Cambio de variable u = g(x) para simplificar el integrando.",
            subject = SubjectArea.MATEMATICA.name,
            masteryHint = "Fórmula y procedimiento clave",
            isPinned = false,
            updatedAtMillis = System.currentTimeMillis()
        )

        composeTestRule.setContent {
            NoviqTheme(
                themeMode = ThemeMode.LIGHT,
                dynamicColor = false,
                reduceMotion = true,
                specialEventOverride = null
            ) {
                com.example.ui.screens.MemoryScreen(
                    memories = listOf(sample),
                    syncStatus = com.example.data.model.SyncStatus.SYNCED,
                    reduceMotion = true,
                    onOpenDrawer = {},
                    onTogglePin = { pinnedId = it },
                    onDeleteMemory = { deletedId = it },
                    onSaveManualMemory = { _, _, _ -> },
                    onContinueInChat = { continuedId = it.id }
                )
            }
        }

        composeTestRule.onNodeWithTag("memory_card_m_1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Integrales por sustitución").assertIsDisplayed()
        composeTestRule.onNodeWithTag("memory_pin_m_1").performClick()
        assertEquals("m_1", pinnedId)
        composeTestRule.onNodeWithTag("memory_continue_m_1").performClick()
        assertEquals("m_1", continuedId)
        composeTestRule.onNodeWithTag("memory_delete_m_1").performClick()
        assertEquals("m_1", deletedId)
    }

    @Test
    fun `math, science, and language backdrop themes plus universe live sky summary work cleanly`() {
        assertEquals(7, com.example.data.repository.MathBackdropStyle.entries.size)
        assertEquals(4, com.example.data.repository.ScienceBackdropStyle.entries.size)
        assertEquals(3, com.example.data.repository.LanguageBackdropStyle.entries.size)
        assertTrue(com.example.data.repository.BackgroundStyle.entries.contains(com.example.data.repository.BackgroundStyle.LANGUAGE))
        val sky = com.example.ui.components.currentLiveNightSkySummary()
        assertTrue(sky.isNotBlank())
        assertTrue(sky.contains("Cielo en vivo"))
    }

    @Test
    fun `whiteboard expression engine evaluates polynomials, trig, derivatives, integrals, and equations`() {
        val fx = com.example.ui.components.whiteboard.WhiteboardExpressionEngine.evaluateAt("2x^2 - 5x + 2", 3.0)
        assertNotNull(fx)
        assertEquals(5.0, fx!!, 1e-4)

        val xSin = com.example.ui.components.whiteboard.WhiteboardExpressionEngine.evaluateAt("xsin(x)", 0.5)
        assertNotNull(xSin)
        assertEquals(0.5 * kotlin.math.sin(0.5), xSin!!, 1e-4)

        val deriv = com.example.ui.components.whiteboard.WhiteboardExpressionEngine.derivativeAt("x^2", 3.0)
        assertNotNull(deriv)
        assertEquals(6.0, deriv!!, 1e-2)

        val integral = com.example.ui.components.whiteboard.WhiteboardExpressionEngine.integralSimpson("x", 0.0, 4.0)
        assertNotNull(integral)
        assertEquals(8.0, integral!!, 1e-3)

        val solved = com.example.ui.components.whiteboard.WhiteboardExpressionEngine.analyzeOrSolve("2x - 6 = 0")
        assertTrue(solved.isSuccess)
        val analysis = solved.getOrThrow()
        assertTrue(analysis.isEquation)
        assertEquals(1, analysis.equationRoots.size)
        assertEquals(3.0, analysis.equationRoots.first(), 1e-2)
    }

    @Test
    fun `whiteboard interactive lab card toggles between plotter and freehand canvas`() {
        composeTestRule.setContent {
            NoviqTheme(themeMode = ThemeMode.DARK, dynamicColor = false, reduceMotion = true) {
                com.example.ui.components.whiteboard.WhiteboardInteractiveLabCard(
                    accentColor = Color(0xFF38BDF8),
                    reduceMotion = true,
                    onSendExpressionToChat = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("whiteboard_interactive_lab_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("whiteboard_fx_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("whiteboard_fx_canvas").assertIsDisplayed()

        composeTestRule.onNodeWithTag("whiteboard_lab_mode_freehand").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("whiteboard_freehand_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("whiteboard_canvas_undo").assertIsDisplayed()
    }

    @Test
    fun `chat tutor idle sparkles button toggles subject-aware quick starter preview`() {
        val gateway = object : TutorGateway {
            override fun streamTutorResponse(request: TutorRequest): Flow<String> = kotlinx.coroutines.flow.flowOf("Respuesta")
            override suspend fun generateVoiceReply(request: TutorRequest): String = "Ok"
            override suspend fun generateDynamicWelcome(
                studentName: String,
                subject: SubjectArea,
                timePeriod: String
            ): DynamicWelcomeContent = DynamicWelcomeContent("Hola", "Sub", listOf("Tema"))
        }
        val vm = TutorViewModel(
            sessionRepository = StudySessionRepository(db = null, auth = null),
            quotaRepository = QuotaRepository(db = null, auth = null),
            progressRepository = ProgressRepository(db = null, auth = null),
            tutorGateway = gateway,
            currentUserId = "guest_local_user",
            initialDisplayName = "Sofía"
        )

        composeTestRule.setContent {
            NoviqTheme(themeMode = ThemeMode.DARK, dynamicColor = false, reduceMotion = true) {
                ChatTutorScreen(
                    viewModel = vm,
                    visualVariant = VisualVariant.CLASSIC_NIGHT,
                    iconStyle = IconMonochromeStyle.CRISTAL,
                    voiceProfile = com.example.data.repository.VoiceProfile.SERENA,
                    voiceSpeechRate = 1.0f,
                    reduceMotion = true,
                    onOpenDrawer = {},
                    onOpenVoiceMode = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("send_message_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sparkles_starter_preview_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("starter_suggestion_0").assertIsDisplayed()
    }

    @Test
    fun `peruvian curriculum filters subjects and pizarra by grade level`() {
        val first = SubjectArea.availableForGrade("1° Secundaria")
        assertEquals(listOf(SubjectArea.MATEMATICA, SubjectArea.BIOLOGIA, SubjectArea.COMUNICACION), first)

        val second = SubjectArea.availableForGrade("2° Secundaria")
        assertEquals(listOf(SubjectArea.MATEMATICA, SubjectArea.BIOLOGIA, SubjectArea.COMUNICACION), second)

        val third = SubjectArea.availableForGrade("3° Secundaria")
        assertEquals(listOf(SubjectArea.MATEMATICA, SubjectArea.QUIMICA, SubjectArea.COMUNICACION), third)

        val fourth = SubjectArea.availableForGrade("4° Secundaria")
        assertEquals(listOf(SubjectArea.MATEMATICA, SubjectArea.BIOLOGIA, SubjectArea.COMUNICACION), fourth)

        val fifth = SubjectArea.availableForGrade("5° Secundaria")
        assertEquals(listOf(SubjectArea.MATEMATICA, SubjectArea.FISICA, SubjectArea.COMUNICACION), fifth)

        val preUni = SubjectArea.availableForGrade("Admisión UNI / Preuniversitario")
        assertEquals(5, preUni.size)
        assertTrue(preUni.containsAll(SubjectArea.entries))

        assertEquals(SubjectArea.BIOLOGIA, SubjectArea.fromRaw("CIENCIA_TECNOLOGIA"))

        val pizarra3 = com.example.data.model.PizarraSubject.availableForGrade("3° Secundaria")
        assertTrue(pizarra3.contains(com.example.data.model.PizarraSubject.QUIMICA))
        assertFalse(pizarra3.contains(com.example.data.model.PizarraSubject.BIOLOGIA))
        assertFalse(pizarra3.contains(com.example.data.model.PizarraSubject.FISICA))

        val pizarra5 = com.example.data.model.PizarraSubject.availableForGrade("5° Secundaria")
        assertTrue(pizarra5.contains(com.example.data.model.PizarraSubject.FISICA))
        assertFalse(pizarra5.contains(com.example.data.model.PizarraSubject.QUIMICA))
    }

    @Test
    fun `whiteboard solver catalog covers matematica fisica quimica and biologia`() {
        val math = com.example.ui.components.whiteboard.WhiteboardSolverCatalog.presetsFor(com.example.data.model.PizarraSubject.MATEMATICA)
        val phys = com.example.ui.components.whiteboard.WhiteboardSolverCatalog.presetsFor(com.example.data.model.PizarraSubject.FISICA)
        val chem = com.example.ui.components.whiteboard.WhiteboardSolverCatalog.presetsFor(com.example.data.model.PizarraSubject.QUIMICA)
        val bio = com.example.ui.components.whiteboard.WhiteboardSolverCatalog.presetsFor(com.example.data.model.PizarraSubject.BIOLOGIA)
        assertTrue(math.size >= 4)
        assertTrue(phys.size >= 3)
        assertTrue(chem.size >= 3)
        assertTrue(bio.size >= 4)
    }
}
