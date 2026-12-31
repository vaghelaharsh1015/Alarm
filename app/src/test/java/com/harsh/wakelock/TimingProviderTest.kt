package com.harsh.wakelock

import com.harsh.wakelock.model.FastTestTimingProvider
import com.harsh.wakelock.model.ProductionTimingProvider
import com.harsh.wakelock.model.TimingProviderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimingProviderTest {

    @Test
    fun `production timing uses 5 min snooze and 20 min cycle`() {
        val prod = TimingProviderFactory.forConfig(testModeEnabled = false)
        assertEquals(ProductionTimingProvider, prod)
        assertEquals(5 * 60 * 1000L, prod.snoozeVerificationDurationMillis)
        assertEquals(20 * 60 * 1000L, prod.recheckCycleDurationMillis)
    }

    @Test
    fun `test timing uses fast intervals`() {
        val test = TimingProviderFactory.forConfig(testModeEnabled = true)
        assertTrue(test is FastTestTimingProvider)
        assertEquals(30_000L, test.snoozeVerificationDurationMillis)
        assertEquals(60_000L, test.recheckCycleDurationMillis)
    }
}

