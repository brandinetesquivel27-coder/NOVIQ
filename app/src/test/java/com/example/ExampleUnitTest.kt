package com.example

import com.example.data.model.DailyUsage
import com.example.data.model.QuotaUsageMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `unified quota tracks 1 to 100 percent and 6h active window`() {
        val t0 = 1_700_000_000_000L
        val usage = DailyUsage(
            windowStartMillis = t0,
            usedPercent = 40L,
            maxPercent = 100L
        )

        assertEquals(40, usage.displayedUsedPercent(t0 + 60_000L))
        assertEquals(60, usage.displayedRemainingPercent(t0 + 60_000L))
        assertTrue(usage.isModeAvailable(QuotaUsageMode.FAST, t0 + 60_000L))
        assertTrue(usage.isModeAvailable(QuotaUsageMode.AUTO, t0 + 60_000L))
        assertTrue(usage.isModeAvailable(QuotaUsageMode.DEEP, t0 + 60_000L))
        assertFalse(usage.isSixHourWindowExpired(t0 + 5L * 60L * 60L * 1000L))
        assertTrue(usage.isSixHourWindowExpired(t0 + DailyUsage.SIX_HOUR_WINDOW_MS))
    }

    @Test
    fun `mode-specific recharge durations match 1h15m fast, 1h40m auto, 2h45m deep`() {
        val t0 = 1_700_000_000_000L
        val exhaustedAt = t0 + 3_600_000L
        val usage = DailyUsage(
            windowStartMillis = t0,
            usedPercent = 100L,
            maxPercent = 100L,
            cooldownStartMillis = exhaustedAt
        )

        // Immediately upon reaching 100%, all modes are recharging.
        assertFalse(usage.isModeAvailable(QuotaUsageMode.FAST, exhaustedAt + 1_000L))
        assertFalse(usage.isModeAvailable(QuotaUsageMode.VOICE, exhaustedAt + 1_000L))
        assertFalse(usage.isModeAvailable(QuotaUsageMode.AUTO, exhaustedAt + 1_000L))
        assertFalse(usage.isModeAvailable(QuotaUsageMode.DEEP, exhaustedAt + 1_000L))

        // At 1h 15m (75 min): FAST & VOICE recharge completes, AUTO and DEEP still wait.
        val afterFastRecharge = exhaustedAt + (75L * 60L * 1000L)
        assertTrue(usage.isModeAvailable(QuotaUsageMode.FAST, afterFastRecharge))
        assertTrue(usage.isModeAvailable(QuotaUsageMode.VOICE, afterFastRecharge))
        assertFalse(usage.isModeAvailable(QuotaUsageMode.AUTO, afterFastRecharge))
        assertFalse(usage.isModeAvailable(QuotaUsageMode.DEEP, afterFastRecharge))
        assertEquals(0, usage.displayedUsedPercent(afterFastRecharge))

        // At 1h 40m (100 min): AUTO recharge completes, DEEP still waits 65 min.
        val afterAutoRecharge = exhaustedAt + (100L * 60L * 1000L)
        assertTrue(usage.isModeAvailable(QuotaUsageMode.AUTO, afterAutoRecharge))
        assertFalse(usage.isModeAvailable(QuotaUsageMode.DEEP, afterAutoRecharge))

        // At 2h 45m (165 min): DEEP recharge completes.
        val afterDeepRecharge = exhaustedAt + (165L * 60L * 1000L)
        assertTrue(usage.isModeAvailable(QuotaUsageMode.DEEP, afterDeepRecharge))
    }

    @Test
    fun `six hour window expiry triggers recharge even under 100 percent`() {
        val t0 = 1_700_000_000_000L
        val afterSixHours = t0 + DailyUsage.SIX_HOUR_WINDOW_MS + 10_000L
        val usage = DailyUsage(
            windowStartMillis = t0,
            usedPercent = 35L,
            maxPercent = 100L
        )

        assertTrue(usage.isInRechargePhase(afterSixHours))
        assertFalse(usage.isModeAvailable(QuotaUsageMode.FAST, afterSixHours))
        assertFalse(usage.isModeAvailable(QuotaUsageMode.AUTO, afterSixHours))
        assertFalse(usage.isModeAvailable(QuotaUsageMode.DEEP, afterSixHours))

        val afterFastWindowRecharge = t0 + DailyUsage.SIX_HOUR_WINDOW_MS + QuotaUsageMode.FAST.rechargeMillis
        assertTrue(usage.isModeAvailable(QuotaUsageMode.FAST, afterFastWindowRecharge))
        assertFalse(usage.isModeAvailable(QuotaUsageMode.DEEP, afterFastWindowRecharge))
    }
}
