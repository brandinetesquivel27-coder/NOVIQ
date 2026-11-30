package com.example

import android.content.Context
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.icons.LauncherIconManager
import com.example.core.notifications.StudyNotificationManager
import com.example.data.model.DailyUsage
import com.example.data.model.PedagogicalMode
import com.example.data.repository.BundledFontStyle
import com.example.data.repository.GeminiLiveVoice
import com.example.data.repository.IconMonochromeStyle
import com.example.data.repository.ThemeMode
import com.example.data.repository.WallpaperCategory
import com.example.data.repository.WallpaperPreset
import com.example.ui.components.ExpressiveFloatingPillBar
import com.example.ui.components.GoogleBrandPill
import com.example.ui.components.PreloadedWallpaperCanvas
import com.example.ui.components.SoftReliefSurface
import com.example.ui.components.UsageStatisticsCard
import com.example.ui.screens.VoiceAudioWaveVisualizer
import com.example.ui.theme.NoviqTheme
import com.example.voice.HeyNoviqHotwordMatcher
import com.example.voice.VoiceCallState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

        // Verify wake state transitions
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
}
