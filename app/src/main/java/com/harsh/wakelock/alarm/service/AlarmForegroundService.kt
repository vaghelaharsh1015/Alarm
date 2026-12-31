package com.harsh.wakelock.alarm.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.ServiceCompat
import com.harsh.wakelock.alarm.scheduler.AlarmScheduler
import com.harsh.wakelock.alarm.scheduler.AlarmTimeCalculator
import com.harsh.wakelock.data.AlarmPreferencesRepository
import com.harsh.wakelock.model.TimingProviderFactory
import com.harsh.wakelock.notification.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Foreground service that manages continuous alarm audio playback, audio focus,
 * vibration, wake lock, and phase transitions for the Smart Anti-Sleep Alarm.
 */
class AlarmForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var repository: AlarmPreferencesRepository
    private lateinit var scheduler: AlarmScheduler

    private var mediaPlayer: MediaPlayer? = null
    private var audioManager: AudioManager? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var vibrator: Vibrator? = null
    private var isRinging = false

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        if (focusChange == AudioManager.AUDIOFOCUS_GAIN && isRinging) {
            mediaPlayer?.setVolume(1.0f, 1.0f)
        }
    }

    override fun onCreate() {
        super.onCreate()
        repository = AlarmPreferencesRepository(applicationContext)
        scheduler = AlarmScheduler(applicationContext)
        audioManager = getSystemService(AudioManager::class.java)
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        NotificationHelper.ensureChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START_RINGING

        when (action) {
            ACTION_START_RINGING -> {
                val initialNotification = NotificationHelper.buildRingingNotification(
                    context = this,
                    alarmTimeFormatted = "Now",
                    cycleCount = 0
                )
                startAsForeground(initialNotification)

                serviceScope.launch {
                    handleStartRinging()
                }
            }

            ACTION_SNOOZE_5_MIN -> {
                serviceScope.launch {
                    handleSnoozeFiveMin()
                }
            }

            ACTION_VERIFICATION_PASSED -> {
                serviceScope.launch {
                    handleVerificationPassed()
                }
            }

            ACTION_CANCEL_ALARM -> {
                serviceScope.launch {
                    handleCancelAlarm()
                }
            }
        }

        return START_STICKY
    }

    private suspend fun handleStartRinging() {
        repository.transitionToRinging()
        val config = repository.getSnapshot()

        val formattedTime = AlarmTimeCalculator.formatAlarmTime(config.hour, config.minute)
        val notification = NotificationHelper.buildRingingNotification(
            context = this,
            alarmTimeFormatted = formattedTime,
            cycleCount = config.cycleCount
        )
        startAsForeground(notification)

        acquireWakeLock()
        startAlarmAudio(config.ringtoneUri)
        if (config.vibrationEnabled) {
            startVibration()
        }
        isRinging = true
    }

    private suspend fun handleSnoozeFiveMin() {
        stopAlarmAudioAndVibration()
        releaseWakeLock()

        val config = repository.getSnapshot()
        val timing = TimingProviderFactory.forConfig(config.testModeEnabled)
        val deadline = System.currentTimeMillis() + timing.snoozeVerificationDurationMillis

        repository.transitionToFiveMinVerification(deadline)
        scheduler.scheduleVerificationDeadline(deadline)

        val label = if (config.testModeEnabled) "Test Verification Window" else "5-Min Verification Window"
        val statusNotification = NotificationHelper.buildStatusNotification(
            context = this,
            title = label,
            message = "Capture a live photo of your computer screen before the timer expires."
        )
        startAsForeground(statusNotification)
    }

    private suspend fun handleVerificationPassed() {
        stopAlarmAudioAndVibration()
        releaseWakeLock()
        scheduler.cancelVerificationDeadline()

        val config = repository.getSnapshot()
        val timing = TimingProviderFactory.forConfig(config.testModeEnabled)
        val now = System.currentTimeMillis()
        val nextTrigger = now + timing.recheckCycleDurationMillis

        repository.transitionToTwentyMinCountdown(
            deadlineEpochMillis = nextTrigger,
            verifiedAtMillis = now
        )
        scheduler.scheduleCycleRecheck(nextTrigger)

        stopForegroundService()
    }

    private suspend fun handleCancelAlarm() {
        stopAlarmAudioAndVibration()
        releaseWakeLock()
        scheduler.cancelAllScheduled()
        repository.cancelAllAlarms()
        stopForegroundService()
    }

    private fun startAsForeground(notification: android.app.Notification) {
        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        ServiceCompat.startForeground(
            this,
            NotificationHelper.ALARM_NOTIFICATION_ID,
            notification,
            serviceType
        )
    }

    private fun stopForegroundService() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startAlarmAudio(customRingtoneUri: String) {
        if (mediaPlayer?.isPlaying == true) return

        val alarmAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(alarmAttributes)
            .setOnAudioFocusChangeListener(audioFocusChangeListener)
            .build()
        audioFocusRequest = focusRequest
        audioManager?.requestAudioFocus(focusRequest)

        val uri: Uri = if (customRingtoneUri.isNotBlank()) {
            Uri.parse(customRingtoneUri)
        } else {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }

        try {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(alarmAttributes)
                setDataSource(applicationContext, uri)
                isLooping = true
                prepare()
                start()
            }
        } catch (_: Exception) {
            try {
                val fallbackUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                mediaPlayer?.release()
                mediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(alarmAttributes)
                    setDataSource(applicationContext, fallbackUri)
                    isLooping = true
                    prepare()
                    start()
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun startVibration() {
        val pattern = longArrayOf(0, 600, 400, 600, 400)
        vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
    }

    private fun stopAlarmAudioAndVibration() {
        isRinging = false
        try {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }

        audioFocusRequest?.let { req ->
            audioManager?.abandonAudioFocusRequest(req)
        }
        audioFocusRequest = null

        try {
            vibrator?.cancel()
        } catch (_: Exception) {
        }
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(PowerManager::class.java) ?: return
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "WakeLock:AlarmRingingLock"
        ).apply {
            acquire(15 * 60 * 1000L)
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {
        } finally {
            wakeLock = null
        }
    }

    override fun onDestroy() {
        stopAlarmAudioAndVibration()
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START_RINGING = "com.harsh.wakelock.service.START_RINGING"
        const val ACTION_SNOOZE_5_MIN = "com.harsh.wakelock.service.SNOOZE_5_MIN"
        const val ACTION_VERIFICATION_PASSED = "com.harsh.wakelock.service.VERIFICATION_PASSED"
        const val ACTION_CANCEL_ALARM = "com.harsh.wakelock.service.CANCEL_ALARM"
        const val EXTRA_TRIGGER_REASON = "extra_trigger_reason"

        fun startSnoozeFiveMin(context: Context) {
            val intent = Intent(context, AlarmForegroundService::class.java).apply {
                action = ACTION_SNOOZE_5_MIN
            }
            context.startService(intent)
        }

        fun notifyVerificationPassed(context: Context) {
            val intent = Intent(context, AlarmForegroundService::class.java).apply {
                action = ACTION_VERIFICATION_PASSED
            }
            context.startService(intent)
        }

        fun cancelAlarm(context: Context) {
            val intent = Intent(context, AlarmForegroundService::class.java).apply {
                action = ACTION_CANCEL_ALARM
            }
            context.startService(intent)
        }
    }
}

