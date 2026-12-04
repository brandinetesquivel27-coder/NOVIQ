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
import androidx.compose.ui.test.performScrollToNode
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
        assertEquals("17.6.4 Onyx", BuildConfig.VERSION_NAME)
        assertEquals(20, BuildConfig.VERSION_CODE)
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
    fun `launcher icon manager maps all 8 icon styles to distinct activity aliases`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val classes = IconMonochromeStyle.entries.map { style ->
            LauncherIconManager.componentNameFor(context, style).className
        }.toSet()
        assertEquals(8, classes.size)
        assertTrue(classes.contains("com.example.LauncherClaro"))
        assertTrue(classes.contains("com.example.LauncherOscuro"))
        assertTrue(classes.contains("com.example.LauncherCristal"))
    }

    @Test
    fun `universe wallpaper category exposes 6 planetary presets and renders cleanly`() {
        val universePresets = WallpaperPreset.byCategory(WallpaperCategory.UNIVERSO)
        assertEquals(6, universePresets.size)
        assertEquals(36, WallpaperPreset.entries.size)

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
    fun `voice audio wave visualizer, guided learning, live voices, and weekly summary work cleanly`() {
        assertEquals("Aprendizaje guiado", PedagogicalMode.GUIDED_LEARNING.label)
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
        assertTrue(recorded.detail.contains("Noviq v17.6.4 Onyx"))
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

        composeTestRule.onNodeWithTag("whiteboard_subject_ciencia_tecnologia").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("science_division_chemistry").assertIsDisplayed()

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
        composeTestRule.onNodeWithText("Noviq v17.6.4 Onyx").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pizarra interactiva por materia").performScrollTo().assertIsDisplayed()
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
              "body": "Mejoras de estabilidad y pizarras.",
              "html_url": "https://github.com/octocat/noviq-onyx/releases/tag/v18.0.0",
              "assets": [
                {
                  "name": "noviq-release.apk",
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
        assertEquals(
            "https://github.com/octocat/noviq-onyx/releases/download/v18.0.0/noviq-release.apk",
            avail.downloadUrl
        )

        val sameReleaseJson = """
            {
              "tag_name": "v17.6.4",
              "html_url": "https://github.com/octocat/noviq-onyx/releases/tag/v17.6.4",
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
    fun `ringtones catalog has 10 tracks with Over The Horizon by BASSCUBE as star track`() {
        val tracks = NoviqRingtonesCatalog.tracks
        assertEquals(10, tracks.size)
        val star = tracks.first()
        assertTrue(star.isStarTrack)
        assertEquals("Over The Horizon", star.title)
        assertEquals("BASSCUBE", star.author)
        assertEquals("Over The Horizon.mp3", star.fileName)
        assertNotNull(star.coverResId)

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
        composeTestRule.onNodeWithText("1. Over The Horizon").assertIsDisplayed()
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
                    iconStyle = IconMonochromeStyle.OSCURO,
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
        composeTestRule.onNodeWithTag("welcome_language_row").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Español (Latinoamérica)", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("welcome_accessibility_row").performScrollTo().performClick()
        composeTestRule.waitForIdle()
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
                    iconStyle = IconMonochromeStyle.OSCURO,
                    reduceMotion = true,
                    activeAccount = null,
                    onAuthSuccess = {},
                    onEnterStudySpace = {},
                    onSignedOut = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("enter_as_guest_button").assertIsDisplayed()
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

        // 2. Signed-in Account: Deep Reasoning auto-activated, routes to AUTO_DEEP_REASONING (Gemini 3.8 Flash + Gemini Decision)
        val accountVm = TutorViewModel(
            sessionRepository = sessionRepo,
            quotaRepository = quotaRepo,
            progressRepository = progressRepo,
            tutorGateway = recordingGateway,
            currentUserId = "google_uid_onyx_1",
            initialDisplayName = "Estudiante"
        )
        assertFalse(accountVm.isGuestMode)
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
    fun `settings updates sheet shows Tu Novik esta actualizado on UpToDate and themed release card on UpdateAvailable`() {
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
                currentVersionName = "17.6.4 Onyx",
                currentVersionCode = 20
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
        composeTestRule.onNodeWithText("Tu Novik está actualizado").assertIsDisplayed()

        composeTestRule.runOnUiThread {
            currentUpdateState.value = UpdateCheckResult.UpdateAvailable(
                latestVersionName = "18.0.0 Nova",
                latestVersionCode = 21,
                downloadUrl = "https://noviq-app-officialweb.ai.studio",
                releaseNotes = "- Modo examen renovado\n- Fichas de estudio mejoradas",
                highlights = listOf("Modo examen renovado", "Fichas de estudio mejoradas")
            )
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("update_available_themed_card").performScrollTo().assertIsDisplayed()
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
}




