package com.harsh.wakelock.model

/**
 * Represents the current lifecycle phase of the anti-sleep alarm.
 */
enum class AlarmPhase {
    /** Alarm is either off or scheduled for a future time, not currently ringing or in a cycle. */
    IDLE,

    /** Continuous alarm sound is playing until the user taps "SNOOZE FOR 5 MINUTES" or cancels. */
    RINGING,

    /** Alarm is temporarily silenced for 5 minutes while awaiting live computer-screen photo verification. */
    FIVE_MIN_VERIFICATION,

    /** Screen photo verified; alarm is stopped for 20 minutes before re-triggering. */
    TWENTY_MIN_COUNTDOWN;

    companion object {
        fun fromName(name: String?): AlarmPhase {
            return entries.firstOrNull { it.name == name } ?: IDLE
        }
    }
}

