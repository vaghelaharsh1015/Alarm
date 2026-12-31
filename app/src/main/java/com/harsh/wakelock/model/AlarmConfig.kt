package com.harsh.wakelock.model

/**
 * Persisted configuration and runtime state of the Smart Anti-Sleep Alarm.
 */
data class AlarmConfig(
    val hour: Int = 7,
    val minute: Int = 0,
    val isEnabled: Boolean = false,
    val nextTriggerEpochMillis: Long = 0L,
    val phase: AlarmPhase = AlarmPhase.IDLE,
    val phaseDeadlineEpochMillis: Long = 0L,
    val cycleCount: Int = 0,
    val lastVerifiedEpochMillis: Long = 0L,
    val testModeEnabled: Boolean = false,
    val vibrationEnabled: Boolean = true,
    val ringtoneUri: String = ""
)

