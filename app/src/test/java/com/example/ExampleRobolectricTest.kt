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
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.crash.NoviqCrashGuard
import com.example.core.icons.LauncherIconManager
import com.example.core.notifications.StudyNotificationManager
import com.example.core.wallpapers.NoviqWallpaperDesign
import com.example.data.model.DailyUsage
import com.example.data.model.PedagogicalMode
import com.example.data.model.QuotaUsageMode
import com.example.data.model.SessionMode
import com.example.data.model.SubjectArea
import com.example.data.remote.DynamicWelcomeContent
import com.example.data.remote.TutorGateway
import com.example.data.remote.TutorRequest
import com.example.data.repository.AppPreferences
import com.example.data.repository.BackupRepository
import com.example.data.repository.BundledFontStyle
import com.example.data.repository.FontDownloadManager
import com.example.data.repository.GeminiLiveVoice
import com.example.data.repository.IconMonochromeStyle
import com.example.data.repository.PreferencesRepository
import com.example.data.repository.ProgressRepository
import com.example.data.repository.QuotaRepository
import com.example.data.repository.StudySessionRepository
import com.example.data.repository.ThemeMode
import com.example.data.repository.UpdateCheckRepository
import com.example.data.repository.UpdateCheckResult
import com.example.data.repository.WallpaperCategory
import com.example.data.repository.WallpaperPreset
import com.example.ui.components.ExpressiveFloatingPillBar
import com.example.ui.components.GoogleBrandPill
import com.example.ui.components.InteractiveSubjectBoard
import com.example.ui.components.NoviqWallpapersSection
import com.example.ui.components.PreloadedWallpaperCanvas
import com.example.ui.components.SoftReliefSurface
import com.example.ui.components.UsageStatisticsCard
import com.example.ui.screens.SettingsAboutSheet
import com.example.ui.screens.SettingsUpdatesSheet
import com.example.ui.screens.SubjectReinforcementScreen
import com.example.ui.screens.VoiceAudioWaveVisualizer
import com.example.ui.theme.NoviqTheme
import com.example.ui.viewmodel.ReinforcementViewModel
import com.example.ui.viewmodel.SettingsViewModel
import com.example.voice.HeyNoviqHotwordMatcher
import com.example.voice.VoiceCallState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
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
        assertEquals("17.6.2 Onyx", BuildConfig.VERSION_NAME)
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
        assertTrue(recorded.detail.contains("Noviq v17.6.2 Onyx"))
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
        composeTestRule.onNodeWithTag("math_board_functions_tab").assertIsDisplayed()

        composeTestRule.onNodeWithTag("whiteboard_subject_ciencia_tecnologia").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("science_board_cell_tab").assertIsDisplayed()

        composeTestRule.onNodeWithTag("whiteboard_subject_fisica").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("physics_board_kinematics_tab").assertIsDisplayed()

        composeTestRule.onNodeWithTag("whiteboard_subject_comunicacion").performClick()
        composeTestRule.waitForIdle()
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

        // Q1 wrong answer (option 1 instead of 0) triggers ErrorDiagnosticCard
        composeTestRule.onNodeWithTag("reinforcement_option_1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("reinforcement_error_diagnostic_card"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("reinforcement_error_diagnostic_card").assertIsDisplayed()

        // Correct Q1 (option 0) then advance
        composeTestRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("reinforcement_question_card"))
        composeTestRule.onNodeWithTag("reinforcement_option_0").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("reinforcement_next_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Q2 correct index is 1
        composeTestRule.onNodeWithTag("reinforcement_option_1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("reinforcement_next_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Q3 correct index is 1
        composeTestRule.onNodeWithTag("reinforcement_option_1").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("reinforcement_next_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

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
        composeTestRule.onNodeWithText("Noviq v17.6.2 Onyx").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pizarra interactiva por materia").performScrollTo().assertIsDisplayed()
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
        composeTestRule.onNodeWithText("Google").assertIsDisplayed()
        composeTestRule.onNodeWithText("GitHub").assertIsDisplayed()
        composeTestRule.onNodeWithTag("about_team_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("BNT X").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Apple 2").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("FranuRJ").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("CarolMA").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Gelin").performScrollTo().assertIsDisplayed()
    }
}

