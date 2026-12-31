package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.data.model.AutoModelTier
import com.example.data.model.StudySession
import com.example.data.model.SubjectArea
import com.example.data.model.UiState
import com.example.data.remote.DynamicWelcomeContent
import com.example.data.remote.TutorGateway
import com.example.data.remote.TutorRequest
import com.example.data.repository.AssistantEngineMode
import com.example.data.repository.IconMonochromeStyle
import com.example.data.repository.ProgressRepository
import com.example.data.repository.QuotaRepository
import com.example.data.repository.StudySessionRepository
import com.example.data.repository.ThemeMode
import com.example.data.repository.VisualVariant
import com.example.ui.components.ChatHistoryRightDrawer
import com.example.ui.components.DrawerDestination
import com.example.ui.components.StudyDrawerContent
import com.example.ui.theme.NoviqTheme
import com.example.ui.viewmodel.TutorViewModel
import com.google.firebase.Timestamp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NoviqUpgradesRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `chat history panel groups by course time frequency and expands search on magnifying glass tap`() {
        val now = System.currentTimeMillis()
        val sessions = listOf(
            StudySession(
                id = "s_math",
                title = "Ecuaciones cuadráticas",
                subject = SubjectArea.MATEMATICA.name,
                messageCount = 10L,
                lastPreview = "Discriminante positivo",
                updatedAt = Timestamp(Date(now - 60_000L))
            ),
            StudySession(
                id = "s_phys",
                title = "MRUV y caída libre",
                subject = SubjectArea.FISICA.name,
                messageCount = 2L,
                lastPreview = "Aceleración constante",
                updatedAt = Timestamp(Date(now - 2 * 86_400_000L))
            )
        )

        composeTestRule.setContent {
            NoviqTheme(
                themeMode = ThemeMode.DARK,
                visualVariant = VisualVariant.SERENE_SKY,
                liquidGlassEnabled = true,
                reduceMotion = true
            ) {
                ChatHistoryRightDrawer(
                    visible = true,
                    sessionsState = UiState.Success(sessions),
                    activeSessionId = "s_math",
                    reduceMotion = true,
                    onSelectSession = {},
                    onDeleteSession = {},
                    onNewChat = {},
                    onDismiss = {}
                )
            }
        }

        // Old subject chips are removed
        assertTrue(composeTestRule.onAllNodesWithTag("history_filter_all").fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithTag("history_filter_biologia").fetchSemanticsNodes().isEmpty())

        // Only courses that actually have chats appear
        composeTestRule.onNodeWithTag("history_section_course_matematica").assertIsDisplayed()
        composeTestRule.onNodeWithTag("history_section_course_fisica").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithTag("history_section_course_biologia").fetchSemanticsNodes().isEmpty())

        // Search input starts collapsed and expands when tapping magnifying glass
        assertTrue(composeTestRule.onAllNodesWithTag("history_search_input").fetchSemanticsNodes().isEmpty())
        composeTestRule.onNodeWithTag("history_search_toggle_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("history_search_input").assertIsDisplayed()

        // Switch grouping mode via dropdown: Por hora
        composeTestRule.onNodeWithTag("history_group_dropdown_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("history_group_option_by_time").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("history_section_time_today").assertIsDisplayed()

        // Switch grouping mode via dropdown: Por frecuencia
        composeTestRule.onNodeWithTag("history_group_dropdown_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("history_group_option_by_frequency").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("history_section_freq_high").assertIsDisplayed()
        composeTestRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("history_section_freq_low"))
        composeTestRule.onNodeWithTag("history_section_freq_low").assertIsDisplayed()
    }

    @Test
    fun `study navigation drawer renders device year footer with liquid glass and handles navigation`() {
        val currentYear = Calendar.getInstance().get(Calendar.YEAR).toString()
        var navigated: DrawerDestination? = null

        composeTestRule.setContent {
            NoviqTheme(
                themeMode = ThemeMode.DARK,
                visualVariant = VisualVariant.SERENE_SKY,
                liquidGlassEnabled = true,
                reduceMotion = true
            ) {
                StudyDrawerContent(
                    studentName = "Camila",
                    studentEmail = "camila@example.com",
                    visualVariant = VisualVariant.SERENE_SKY,
                    iconStyle = IconMonochromeStyle.entries.first(),
                    reduceMotion = true,
                    sessionsState = UiState.Success(emptyList()),
                    activeSessionId = null,
                    currentDestination = DrawerDestination.CHAT,
                    onNewChat = {},
                    onSelectSession = {},
                    onDeleteSession = {},
                    onNavigate = { navigated = it },
                    onSignInRequested = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("drawer_footer_year").assertIsDisplayed()
        composeTestRule.onNodeWithText(currentYear).assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_nav_settings").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(DrawerDestination.SETTINGS, navigated)
    }

    @Test
    fun `signed in auto reasoning mode routes to AUTO_PRO_FLASH distinct from fast lite`() = runBlocking {
        val captured = mutableListOf<TutorRequest>()
        val gateway = object : TutorGateway {
            override fun streamTutorResponse(request: TutorRequest): Flow<String> {
                captured.add(request)
                return flowOf("Respuesta en modo automático")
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
            tutorGateway = gateway,
            currentUserId = "google_uid_auto_test",
            initialDisplayName = "Camila"
        )

        vm.syncPreferences(
            com.example.data.repository.AppPreferences(
                assistantEngineMode = AssistantEngineMode.AUTO_REASONING
            )
        )
        vm.sendMessage("Explica la segunda ley de Newton")
        val deadline = System.currentTimeMillis() + 3_000L
        while (vm.isSending.value && System.currentTimeMillis() < deadline) {
            delay(30L)
        }
        assertEquals(AutoModelTier.AUTO_PRO_FLASH, captured.last().preferredModelTier)
    }

    @Test
    fun `study rich text renders trigonometry pythagoras and chemistry formulas cleanly without raw latex`() {
        val d = "${'$'}${'$'}"
        val markdown = """
            Para entender las razones trigonométricas:
            $d\sin(\theta) = \frac{\text{Cateto Opuesto}}{\text{Hipotenusa}}$d
            
            Teorema de Pitágoras:
            ${d}a^2 + b^2 = c^2$d
            
            Reacción química:
            $d\ce{2H2 + O2 -> 2H2O}$d
        """.trimIndent()

        composeTestRule.setContent {
            NoviqTheme(
                themeMode = ThemeMode.DARK,
                visualVariant = VisualVariant.SERENE_SKY,
                liquidGlassEnabled = true,
                reduceMotion = true
            ) {
                com.example.ui.components.StudyRichText(
                    markdown = markdown
                )
            }
        }

        // Trigonometry badge and elements are displayed
        composeTestRule.onNodeWithText("Trigonometría").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cateto Opuesto").assertIsDisplayed()
        composeTestRule.onNodeWithText("Hipotenusa").assertIsDisplayed()

        // Chemistry badge is displayed
        composeTestRule.onNodeWithText("Química").assertIsDisplayed()
    }

    @Test
    fun `svg diagram card renders single and odd stroke dasharray without crashing`() {
        val svg = """
            <svg viewBox="0 0 200 120" xmlns="http://www.w3.org/2000/svg">
                <line x1="10" y1="20" x2="180" y2="20" stroke="#1D4ED8" stroke-width="2" stroke-dasharray="5" />
                <rect x="20" y="40" width="120" height="50" fill="none" stroke="#0EA5E9" stroke-width="2" stroke-dasharray="6,3,2" />
                <circle cx="160" cy="65" r="20" fill="none" stroke="#22C55E" stroke-width="2" stroke-dasharray="0" />
            </svg>
        """.trimIndent()

        composeTestRule.setContent {
            NoviqTheme(
                themeMode = ThemeMode.DARK,
                visualVariant = VisualVariant.SERENE_SKY,
                liquidGlassEnabled = true,
                reduceMotion = true
            ) {
                com.example.ui.components.SvgDiagramCard(
                    svgMarkup = svg,
                    caption = "Esquema con trazos",
                    animateReveal = false,
                    reduceMotion = true
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("svg_diagram_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Esquema con trazos").assertIsDisplayed()
    }
}
