package com.harsh.wakelock.alarm.scheduler

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Pure time calculation helpers for scheduling alarms and formatting countdowns.
 */
object AlarmTimeCalculator {

    fun calculateNextTriggerMillis(
        hour: Int,
        minute: Int,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val nowDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), zoneId)
        var candidate = nowDateTime
            .withHour(hour.coerceIn(0, 23))
            .withMinute(minute.coerceIn(0, 59))
            .withSecond(0)
            .withNano(0)

        if (!candidate.isAfter(nowDateTime)) {
            candidate = candidate.plusDays(1)
        }

        return candidate.atZone(zoneId).toInstant().toEpochMilli()
    }

    fun formatAlarmTime(hour: Int, minute: Int): String {
        val period = if (hour >= 12) "PM" else "AM"
        val displayHour = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format(Locale.getDefault(), "%02d:%02d %s", displayHour, minute, period)
    }

    fun formatEpochTime(
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        if (epochMillis <= 0L) return "--:--"
        val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), zoneId)
        return dt.format(DateTimeFormatter.ofPattern("hh:mm a, EEE MMM d", Locale.getDefault()))
    }

    fun formatCountdown(remainingMillis: Long): String {
        val totalSeconds = (remainingMillis.coerceAtLeast(0L) + 999L) / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }
}

