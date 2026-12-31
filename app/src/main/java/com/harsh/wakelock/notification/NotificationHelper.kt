package com.harsh.wakelock.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.harsh.wakelock.MainActivity
import com.harsh.wakelock.R

/**
 * Manages notification channels and builds high-priority full-screen alarm notifications
 * as well as ongoing verification/countdown notifications.
 */
object NotificationHelper {

    const val ALARM_RINGING_CHANNEL_ID = "wakelock_alarm_ringing"
    const val ALARM_STATUS_CHANNEL_ID = "wakelock_alarm_status"
    const val ALARM_NOTIFICATION_ID = 1001
    const val EXTRA_FROM_ALARM_NOTIFICATION = "extra_from_alarm_notification"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val ringingChannel = NotificationChannel(
            ALARM_RINGING_CHANNEL_ID,
            "Anti-Sleep Alarm Ringing",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "High-priority alerts when your anti-sleep alarm is ringing."
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setBypassDnd(true)
            setSound(null, null)
            enableVibration(false)
        }

        val statusChannel = NotificationChannel(
            ALARM_STATUS_CHANNEL_ID,
            "Verification & Cycle Status",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows 5-minute verification window and 20-minute cycle countdown."
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setSound(null, null)
        }

        manager.createNotificationChannel(ringingChannel)
        manager.createNotificationChannel(statusChannel)
    }

    fun buildRingingNotification(
        context: Context,
        alarmTimeFormatted: String,
        cycleCount: Int
    ): Notification {
        ensureChannels(context)

        val fullScreenIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_FROM_ALARM_NOTIFICATION, true)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            2001,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val subtitle = if (cycleCount > 0) {
            "20-min check #$cycleCount • Tap Snooze (5m) & capture your computer screen"
        } else {
            "Alarm ($alarmTimeFormatted) • Tap Snooze (5m) & verify your computer screen"
        }

        return NotificationCompat.Builder(context, ALARM_RINGING_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("WakeLock Alarm Ringing")
            .setContentText(subtitle)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .build()
    }

    fun buildStatusNotification(
        context: Context,
        title: String,
        message: String
    ): Notification {
        ensureChannels(context)

        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_FROM_ALARM_NOTIFICATION, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            2002,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, ALARM_STATUS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    fun canUseFullScreenIntent(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            context.getSystemService(NotificationManager::class.java)?.canUseFullScreenIntent() ?: false
        } else {
            true
        }
    }
}

