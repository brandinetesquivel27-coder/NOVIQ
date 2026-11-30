package com.example

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.DailyUsage
import com.example.data.repository.BundledFontStyle
import com.example.data.repository.ThemeMode
import com.example.ui.components.UnifiedQuotaPercentageBar
import com.example.ui.theme.NoviqTheme
import org.junit.Assert.assertEquals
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
    }

    @Test
    fun `dark mode forces pure white text and light mode forces dark ink`() {
        var darkOnSurface: Color? = null
        var lightOnSurface: Color? = null

        composeTestRule.setContent {
            NoviqTheme(
                themeMode = ThemeMode.DARK,
                dynamicColor = false,
                reduceMotion = true,
                fontStyleId = BundledFontStyle.NOVIQ_MODERNO.id
            ) {
                darkOnSurface = MaterialTheme.colorScheme.onSurface
                Text("Dark Check")
            }
            NoviqTheme(
                themeMode = ThemeMode.LIGHT,
                dynamicColor = false,
                reduceMotion = true,
                fontStyleId = BundledFontStyle.EDITORIAL_SERIF.id
            ) {
                lightOnSurface = MaterialTheme.colorScheme.onSurface
                Text("Light Check")
            }
        }

        composeTestRule.waitForIdle()
        assertEquals(Color.White, darkOnSurface)
        assertEquals(Color(0xFF0A0D12), lightOnSurface)
    }

    @Test
    fun `unified quota percentage bar renders 1 to 100 percent and mode recharge hints`() {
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
                UnifiedQuotaPercentageBar(todayUsage = usage)
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("unified_quota_progress_bar").assertIsDisplayed()
        composeTestRule.onNodeWithText("54%").assertIsDisplayed()
        composeTestRule.onNodeWithText("Rápido 1 h 15 min").assertIsDisplayed()
        composeTestRule.onNodeWithText("Auto 1 h 40 min").assertIsDisplayed()
        composeTestRule.onNodeWithText("Profundo 2 h 45 min").assertIsDisplayed()
    }
}
