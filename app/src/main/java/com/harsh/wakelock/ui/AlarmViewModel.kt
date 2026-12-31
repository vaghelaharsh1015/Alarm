package com.harsh.wakelock.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.harsh.wakelock.alarm.scheduler.AlarmScheduler
import com.harsh.wakelock.alarm.scheduler.AlarmTimeCalculator
import com.harsh.wakelock.alarm.service.AlarmForegroundService
import com.harsh.wakelock.camera.CaptureFileManager
import com.harsh.wakelock.data.AlarmPreferencesRepository
import com.harsh.wakelock.model.AlarmConfig
import com.harsh.wakelock.model.AlarmPhase
import com.harsh.wakelock.permissions.PermissionManager
import com.harsh.wakelock.permissions.PermissionStatus
import com.harsh.wakelock.verification.MlKitScreenPhotoVerifier
import com.harsh.wakelock.verification.ScreenPhotoVerifier
import com.harsh.wakelock.verification.VerificationResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

sealed interface PhotoVerificationUiState {
    data object Idle : PhotoVerificationUiState
    data class PendingConfirmation(val file: File) : PhotoVerificationUiState
    data class Verifying(val file: File) : PhotoVerificationUiState
    data class Completed(val file: File, val result: VerificationResult) : PhotoVerificationUiState
}

class AlarmViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = AlarmPreferencesRepository(appContext)
    private val scheduler = AlarmScheduler(appContext)
    private val verifier: ScreenPhotoVerifier = MlKitScreenPhotoVerifier(appContext)

    val alarmConfig: StateFlow<AlarmConfig> = repository.alarmConfigFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AlarmConfig()
    )

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    private val _permissionStatus = MutableStateFlow(PermissionManager.getStatus(appContext))
    val permissionStatus: StateFlow<PermissionStatus> = _permissionStatus.asStateFlow()

    private val _photoState = MutableStateFlow<PhotoVerificationUiState>(PhotoVerificationUiState.Idle)
    val photoState: StateFlow<PhotoVerificationUiState> = _photoState.asStateFlow()

    private val _confirmationMessage = MutableStateFlow<String?>(null)
    val confirmationMessage: StateFlow<String?> = _confirmationMessage.asStateFlow()

    init {
        viewModelScope.launch {
            while (isActive) {
                _nowMillis.value = System.currentTimeMillis()
                delay(500L)
            }
        }
    }

    fun refreshPermissions() {
        _permissionStatus.value = PermissionManager.getStatus(appContext)
    }

    fun clearConfirmationMessage() {
        _confirmationMessage.value = null
    }

    fun setAndScheduleAlarm(hour: Int, minute: Int) {
        viewModelScope.launch {
            val triggerMillis = AlarmTimeCalculator.calculateNextTriggerMillis(hour, minute)
            scheduler.cancelAllScheduled()
            repository.saveScheduledAlarm(hour, minute, triggerMillis)
            scheduler.scheduleMainAlarm(triggerMillis)
            _confirmationMessage.value =
                "Alarm set for ${AlarmTimeCalculator.formatAlarmTime(hour, minute)}"
        }
    }

    fun toggleAlarmEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val current = alarmConfig.value
            if (enabled) {
                val triggerMillis = AlarmTimeCalculator.calculateNextTriggerMillis(
                    current.hour,
                    current.minute
                )
                repository.setAlarmEnabled(true, triggerMillis)
                scheduler.scheduleMainAlarm(triggerMillis)
                _confirmationMessage.value =
                    "Alarm enabled for ${AlarmTimeCalculator.formatAlarmTime(current.hour, current.minute)}"
            } else {
                scheduler.cancelAllScheduled()
                repository.setAlarmEnabled(false, 0L)
                _confirmationMessage.value = "Alarm disabled"
            }
        }
    }

    fun cancelAlarm() {
        viewModelScope.launch {
            clearCapturedPhoto()
            scheduler.cancelAllScheduled()
            repository.cancelAllAlarms()
            if (alarmConfig.value.phase != AlarmPhase.IDLE) {
                AlarmForegroundService.cancelAlarm(appContext)
            } else {
                appContext.stopService(Intent(appContext, AlarmForegroundService::class.java))
            }
            _confirmationMessage.value = "Alarm cancelled"
        }
    }

    fun snoozeFiveMinutes() {
        clearCapturedPhoto()
        AlarmForegroundService.startSnoozeFiveMin(appContext)
    }

    fun onPhotoCaptured(file: File) {
        deleteCurrentTempFileIfAny()
        _photoState.value = PhotoVerificationUiState.PendingConfirmation(file)
    }

    fun confirmAndVerifyCapturedPhoto() {
        val currentFile = when (val state = _photoState.value) {
            is PhotoVerificationUiState.PendingConfirmation -> state.file
            else -> return
        }
        viewModelScope.launch {
            _photoState.value = PhotoVerificationUiState.Verifying(currentFile)
            val result = try {
                verifier.verifyScreenPhoto(currentFile)
            } catch (e: Exception) {
                VerificationResult.Rejected(
                    reason = e.localizedMessage ?: "Verification failed. Please capture a new photo.",
                    detectedLabels = emptyList(),
                    detectedTextLines = 0
                )
            }
            _photoState.value = PhotoVerificationUiState.Completed(currentFile, result)
        }
    }

    fun retakePhoto() {
        clearCapturedPhoto()
    }

    fun completeVerificationAndStartTwentyMinCycle() {
        clearCapturedPhoto()
        AlarmForegroundService.notifyVerificationPassed(appContext)
    }

    fun clearCapturedPhoto() {
        deleteCurrentTempFileIfAny()
        _photoState.value = PhotoVerificationUiState.Idle
    }

    fun updateSettings(
        testModeEnabled: Boolean? = null,
        vibrationEnabled: Boolean? = null,
        ringtoneUri: String? = null
    ) {
        viewModelScope.launch {
            repository.updateSettings(
                testModeEnabled = testModeEnabled,
                vibrationEnabled = vibrationEnabled,
                ringtoneUri = ringtoneUri
            )
        }
    }

    private fun deleteCurrentTempFileIfAny() {
        val file = when (val state = _photoState.value) {
            is PhotoVerificationUiState.PendingConfirmation -> state.file
            is PhotoVerificationUiState.Verifying -> state.file
            is PhotoVerificationUiState.Completed -> state.file
            PhotoVerificationUiState.Idle -> null
        }
        CaptureFileManager.deleteFileQuietly(file)
    }

    override fun onCleared() {
        deleteCurrentTempFileIfAny()
        CaptureFileManager.clearAllTempCaptures(appContext)
        super.onCleared()
    }
}

