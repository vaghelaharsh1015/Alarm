package com.harsh.wakelock.alarm.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.harsh.wakelock.MainActivity
import com.harsh.wakelock.alarm.receiver.AlarmTriggerReceiver

/**
 * Schedules exact wake-up alarms, 5-minute verification deadlines, and 20-minute cycle alarms
 * using Android's AlarmManager.
 */
class AlarmScheduler(private val context: Context) {

    private val alarmManager: AlarmManager?
        get() = context.getSystemService(AlarmManager::class.java)

    fun scheduleMainAlarm(triggerAtMillis: Long) {
        scheduleExact(
            triggerAtMillis = triggerAtMillis,
            action = AlarmTriggerReceiver.ACTION_ALARM_TRIGGER,
            requestCode = REQUEST_CODE_MAIN_ALARM,
            useAlarmClockWhenPossible = true
        )
    }

    fun scheduleVerificationDeadline(deadlineMillis: Long) {
        scheduleExact(
            triggerAtMillis = deadlineMillis,
            action = AlarmTriggerReceiver.ACTION_VERIFICATION_DEADLINE,
            requestCode = REQUEST_CODE_VERIFICATION_DEADLINE,
            useAlarmClockWhenPossible = false
        )
    }

    fun scheduleCycleRecheck(triggerAtMillis: Long) {
        scheduleExact(
            triggerAtMillis = triggerAtMillis,
            action = AlarmTriggerReceiver.ACTION_CYCLE_TRIGGER,
            requestCode = REQUEST_CODE_CYCLE_TRIGGER,
            useAlarmClockWhenPossible = true
        )
    }

    fun cancelAllScheduled() {
        val manager = alarmManager ?: return
        listOf(
            AlarmTriggerReceiver.ACTION_ALARM_TRIGGER to REQUEST_CODE_MAIN_ALARM,
            AlarmTriggerReceiver.ACTION_VERIFICATION_DEADLINE to REQUEST_CODE_VERIFICATION_DEADLINE,
            AlarmTriggerReceiver.ACTION_CYCLE_TRIGGER to REQUEST_CODE_CYCLE_TRIGGER
        ).forEach { (action, requestCode) ->
            val pendingIntent = buildReceiverPendingIntent(action, requestCode)
            manager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun cancelVerificationDeadline() {
        val manager = alarmManager ?: return
        val pendingIntent = buildReceiverPendingIntent(
            AlarmTriggerReceiver.ACTION_VERIFICATION_DEADLINE,
            REQUEST_CODE_VERIFICATION_DEADLINE
        )
        manager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun scheduleExact(
        triggerAtMillis: Long,
        action: String,
        requestCode: Int,
        useAlarmClockWhenPossible: Boolean
    ) {
        val manager = alarmManager ?: return
        val operation = buildReceiverPendingIntent(action, requestCode)

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            manager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canExact) {
            if (useAlarmClockWhenPossible) {
                val showIntent = PendingIntent.getActivity(
                    context,
                    REQUEST_CODE_SHOW_ALARM,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                manager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                    operation
                )
            } else {
                manager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    operation
                )
            }
        } else {
            manager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                operation
            )
        }
    }

    private fun buildReceiverPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, AlarmTriggerReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val REQUEST_CODE_MAIN_ALARM = 3001
        private const val REQUEST_CODE_VERIFICATION_DEADLINE = 3002
        private const val REQUEST_CODE_CYCLE_TRIGGER = 3003
        private const val REQUEST_CODE_SHOW_ALARM = 3004
    }
}

