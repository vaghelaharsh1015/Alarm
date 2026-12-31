package com.harsh.wakelock.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.harsh.wakelock.model.AlarmConfig
import com.harsh.wakelock.model.AlarmPhase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.alarmDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "wakelock_alarm_prefs"
)

/**
 * DataStore-backed repository for persisting alarm schedule, active phase, and user settings.
 */
class AlarmPreferencesRepository(private val context: Context) {

    private object Keys {
        val HOUR = intPreferencesKey("alarm_hour")
        val MINUTE = intPreferencesKey("alarm_minute")
        val IS_ENABLED = booleanPreferencesKey("alarm_enabled")
        val NEXT_TRIGGER_MILLIS = longPreferencesKey("next_trigger_millis")
        val PHASE = stringPreferencesKey("alarm_phase")
        val PHASE_DEADLINE_MILLIS = longPreferencesKey("phase_deadline_millis")
        val CYCLE_COUNT = intPreferencesKey("cycle_count")
        val LAST_VERIFIED_MILLIS = longPreferencesKey("last_verified_millis")
        val TEST_MODE_ENABLED = booleanPreferencesKey("test_mode_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val RINGTONE_URI = stringPreferencesKey("ringtone_uri")
    }

    val alarmConfigFlow: Flow<AlarmConfig> = context.alarmDataStore.data.map { prefs ->
        prefs.toAlarmConfig()
    }

    suspend fun getSnapshot(): AlarmConfig {
        return context.alarmDataStore.data.first().toAlarmConfig()
    }

    suspend fun saveScheduledAlarm(
        hour: Int,
        minute: Int,
        nextTriggerEpochMillis: Long
    ) {
        context.alarmDataStore.edit { prefs ->
            prefs[Keys.HOUR] = hour
            prefs[Keys.MINUTE] = minute
            prefs[Keys.IS_ENABLED] = true
            prefs[Keys.NEXT_TRIGGER_MILLIS] = nextTriggerEpochMillis
            prefs[Keys.PHASE] = AlarmPhase.IDLE.name
            prefs[Keys.PHASE_DEADLINE_MILLIS] = 0L
            prefs[Keys.CYCLE_COUNT] = 0
        }
    }

    suspend fun setAlarmEnabled(
        enabled: Boolean,
        nextTriggerEpochMillis: Long
    ) {
        context.alarmDataStore.edit { prefs ->
            prefs[Keys.IS_ENABLED] = enabled
            prefs[Keys.NEXT_TRIGGER_MILLIS] = if (enabled) nextTriggerEpochMillis else 0L
            if (!enabled) {
                prefs[Keys.PHASE] = AlarmPhase.IDLE.name
                prefs[Keys.PHASE_DEADLINE_MILLIS] = 0L
                prefs[Keys.CYCLE_COUNT] = 0
            }
        }
    }

    suspend fun transitionToRinging() {
        context.alarmDataStore.edit { prefs ->
            prefs[Keys.PHASE] = AlarmPhase.RINGING.name
            prefs[Keys.PHASE_DEADLINE_MILLIS] = 0L
        }
    }

    suspend fun transitionToFiveMinVerification(deadlineEpochMillis: Long) {
        context.alarmDataStore.edit { prefs ->
            prefs[Keys.PHASE] = AlarmPhase.FIVE_MIN_VERIFICATION.name
            prefs[Keys.PHASE_DEADLINE_MILLIS] = deadlineEpochMillis
        }
    }

    suspend fun transitionToTwentyMinCountdown(
        deadlineEpochMillis: Long,
        verifiedAtMillis: Long
    ) {
        context.alarmDataStore.edit { prefs ->
            val currentCycle = prefs[Keys.CYCLE_COUNT] ?: 0
            prefs[Keys.PHASE] = AlarmPhase.TWENTY_MIN_COUNTDOWN.name
            prefs[Keys.PHASE_DEADLINE_MILLIS] = deadlineEpochMillis
            prefs[Keys.LAST_VERIFIED_MILLIS] = verifiedAtMillis
            prefs[Keys.CYCLE_COUNT] = currentCycle + 1
        }
    }

    suspend fun cancelAllAlarms() {
        context.alarmDataStore.edit { prefs ->
            prefs[Keys.IS_ENABLED] = false
            prefs[Keys.NEXT_TRIGGER_MILLIS] = 0L
            prefs[Keys.PHASE] = AlarmPhase.IDLE.name
            prefs[Keys.PHASE_DEADLINE_MILLIS] = 0L
            prefs[Keys.CYCLE_COUNT] = 0
        }
    }

    suspend fun updateSettings(
        testModeEnabled: Boolean? = null,
        vibrationEnabled: Boolean? = null,
        ringtoneUri: String? = null
    ) {
        context.alarmDataStore.edit { prefs ->
            testModeEnabled?.let { prefs[Keys.TEST_MODE_ENABLED] = it }
            vibrationEnabled?.let { prefs[Keys.VIBRATION_ENABLED] = it }
            ringtoneUri?.let { prefs[Keys.RINGTONE_URI] = it }
        }
    }

    private fun Preferences.toAlarmConfig(): AlarmConfig {
        return AlarmConfig(
            hour = this[Keys.HOUR] ?: 7,
            minute = this[Keys.MINUTE] ?: 0,
            isEnabled = this[Keys.IS_ENABLED] ?: false,
            nextTriggerEpochMillis = this[Keys.NEXT_TRIGGER_MILLIS] ?: 0L,
            phase = AlarmPhase.fromName(this[Keys.PHASE]),
            phaseDeadlineEpochMillis = this[Keys.PHASE_DEADLINE_MILLIS] ?: 0L,
            cycleCount = this[Keys.CYCLE_COUNT] ?: 0,
            lastVerifiedEpochMillis = this[Keys.LAST_VERIFIED_MILLIS] ?: 0L,
            testModeEnabled = this[Keys.TEST_MODE_ENABLED] ?: false,
            vibrationEnabled = this[Keys.VIBRATION_ENABLED] ?: true,
            ringtoneUri = this[Keys.RINGTONE_URI] ?: ""
        )
    }
}

