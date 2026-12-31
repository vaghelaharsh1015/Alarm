package com.harsh.wakelock.alarm.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.harsh.wakelock.alarm.scheduler.AlarmScheduler
import com.harsh.wakelock.alarm.scheduler.AlarmTimeCalculator
import com.harsh.wakelock.alarm.service.AlarmForegroundService
import com.harsh.wakelock.data.AlarmPreferencesRepository
import com.harsh.wakelock.model.AlarmPhase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Restores alarm schedules and active verification/cycle states after device reboot,
 * system time/timezone changes, or app updates.
 */
class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action !in HANDLED_ACTIONS) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                restoreAlarmState(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun restoreAlarmState(context: Context) {
        val repository = AlarmPreferencesRepository(context)
        val scheduler = AlarmScheduler(context)
        val config = repository.getSnapshot()
        val now = System.currentTimeMillis()

        when (config.phase) {
            AlarmPhase.RINGING -> {
                startRingingService(context, AlarmTriggerReceiver.ACTION_ALARM_TRIGGER)
            }

            AlarmPhase.FIVE_MIN_VERIFICATION -> {
                if (config.phaseDeadlineEpochMillis <= now) {
                    startRingingService(context, AlarmTriggerReceiver.ACTION_VERIFICATION_DEADLINE)
                } else {
                    scheduler.scheduleVerificationDeadline(config.phaseDeadlineEpochMillis)
                }
            }

            AlarmPhase.TWENTY_MIN_COUNTDOWN -> {
                if (config.phaseDeadlineEpochMillis <= now) {
                    startRingingService(context, AlarmTriggerReceiver.ACTION_CYCLE_TRIGGER)
                } else {
                    scheduler.scheduleCycleRecheck(config.phaseDeadlineEpochMillis)
                }
            }

            AlarmPhase.IDLE -> {
                if (config.isEnabled) {
                    val nextTrigger = if (config.nextTriggerEpochMillis > now) {
                        config.nextTriggerEpochMillis
                    } else {
                        AlarmTimeCalculator.calculateNextTriggerMillis(
                            hour = config.hour,
                            minute = config.minute,
                            nowMillis = now
                        )
                    }
                    repository.saveScheduledAlarm(
                        hour = config.hour,
                        minute = config.minute,
                        nextTriggerEpochMillis = nextTrigger
                    )
                    scheduler.scheduleMainAlarm(nextTrigger)
                }
            }
        }
    }

    private fun startRingingService(context: Context, reason: String) {
        val serviceIntent = Intent(context, AlarmForegroundService::class.java).apply {
            action = AlarmForegroundService.ACTION_START_RINGING
            putExtra(AlarmForegroundService.EXTRA_TRIGGER_REASON, reason)
        }
        ContextCompat.startForegroundService(context, serviceIntent)
    }

    companion object {
        private val HANDLED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.QUICKBOOT_POWERON",
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED
        )
    }
}

