package com.harsh.wakelock.alarm.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.harsh.wakelock.alarm.service.AlarmForegroundService

/**
 * Receives exact alarm triggers from AlarmManager:
 * - Initial scheduled alarm trigger
 * - 5-minute verification deadline expiration
 * - 20-minute cycle re-trigger
 */
class AlarmTriggerReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action !in VALID_ACTIONS) return

        val serviceIntent = Intent(context, AlarmForegroundService::class.java).apply {
            this.action = AlarmForegroundService.ACTION_START_RINGING
            putExtra(AlarmForegroundService.EXTRA_TRIGGER_REASON, action)
        }
        ContextCompat.startForegroundService(context, serviceIntent)
    }

    companion object {
        const val ACTION_ALARM_TRIGGER = "com.harsh.wakelock.action.ALARM_TRIGGER"
        const val ACTION_VERIFICATION_DEADLINE = "com.harsh.wakelock.action.VERIFICATION_DEADLINE"
        const val ACTION_CYCLE_TRIGGER = "com.harsh.wakelock.action.CYCLE_TRIGGER"

        private val VALID_ACTIONS = setOf(
            ACTION_ALARM_TRIGGER,
            ACTION_VERIFICATION_DEADLINE,
            ACTION_CYCLE_TRIGGER
        )
    }
}
