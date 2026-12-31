package com.harsh.wakelock

import com.harsh.wakelock.alarm.scheduler.AlarmTimeCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class AlarmTimeCalculatorTest {

    private val zone = ZoneId.of("UTC")

    @Test
    fun `schedules same day when target time is in future`() {
        val now = LocalDateTime.of(2026, 12, 31, 7, 0).atZone(zone).toInstant().toEpochMilli()
        val trigger = AlarmTimeCalculator.calculateNextTriggerMillis(8, 30, now, zone)
        val expected = LocalDateTime.of(2026, 12, 31, 8, 30).atZone(zone).toInstant().toEpochMilli()
        assertEquals(expected, trigger)
    }

    @Test
    fun `rolls over to next day when target time has already passed`() {
        val now = LocalDateTime.of(2026, 12, 31, 9, 0).atZone(zone).toInstant().toEpochMilli()
        val trigger = AlarmTimeCalculator.calculateNextTriggerMillis(8, 30, now, zone)
        val expected = LocalDateTime.of(2027, 1, 1, 8, 30).atZone(zone).toInstant().toEpochMilli()
        assertEquals(expected, trigger)
        assertTrue(trigger > now)
    }

    @Test
    fun `formats countdown as mm ss`() {
        assertEquals("05:00", AlarmTimeCalculator.formatCountdown(5 * 60 * 1000L))
        assertEquals("00:45", AlarmTimeCalculator.formatCountdown(45_000L))
        assertEquals("00:00", AlarmTimeCalculator.formatCountdown(0L))
    }
}

