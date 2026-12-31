package com.harsh.wakelock.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.harsh.wakelock.alarm.scheduler.AlarmTimeCalculator
import com.harsh.wakelock.model.AlarmConfig
import com.harsh.wakelock.model.AlarmPhase
import com.harsh.wakelock.permissions.PermissionStatus
import com.harsh.wakelock.ui.components.CancelAlarmConfirmationDialog
import com.harsh.wakelock.ui.components.PrimaryActionButton
import com.harsh.wakelock.ui.components.SecondaryActionButton
import com.harsh.wakelock.ui.components.StatusPill
import com.harsh.wakelock.ui.components.WakeLockCard
import com.harsh.wakelock.ui.theme.AmberWarning
import com.harsh.wakelock.ui.theme.CoralDanger
import com.harsh.wakelock.ui.theme.CyanPrimary
import com.harsh.wakelock.ui.theme.EmeraldSuccess
import com.harsh.wakelock.ui.theme.NavyBackground
import com.harsh.wakelock.ui.theme.NavySurfaceElevated
import com.harsh.wakelock.ui.theme.TextMuted
import com.harsh.wakelock.ui.theme.TextSecondary
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    config: AlarmConfig,
    nowMillis: Long,
    permissionStatus: PermissionStatus,
    onOpenSetAlarm: () -> Unit,
    onToggleAlarm: (Boolean) -> Unit,
    onCancelAlarm: () -> Unit,
    onOpenSettings: () -> Unit,
    onResumeActivePhase: () -> Unit
) {
    var showCancelDialog by remember { mutableStateOf(false) }

    val nowDt = remember(nowMillis) {
        LocalDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), ZoneId.systemDefault())
    }
    val currentTimeText = remember(nowDt) {
        nowDt.format(DateTimeFormatter.ofPattern("hh:mm:ss a", Locale.getDefault()))
    }
    val currentDateText = remember(nowDt) {
        nowDt.format(DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy", Locale.getDefault()))
    }

    val (statusLabel, statusColor) = when (config.phase) {
        AlarmPhase.RINGING -> "ALARM RINGING" to CoralDanger
        AlarmPhase.FIVE_MIN_VERIFICATION -> "5-MIN SCREEN CHECK" to AmberWarning
        AlarmPhase.TWENTY_MIN_COUNTDOWN -> "20-MIN AWAKE CYCLE" to EmeraldSuccess
        AlarmPhase.IDLE -> if (config.isEnabled) "ARMED & SCHEDULED" to CyanPrimary else "INACTIVE" to TextMuted
    }

    Scaffold(
        containerColor = NavyBackground,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Alarm,
                            contentDescription = null,
                            tint = CyanPrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "WakeLock",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Alarm Settings",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NavyBackground,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            WakeLockCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    StatusPill(label = statusLabel, accentColor = statusColor)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = currentTimeText,
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = currentDateText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary
                    )
                }
            }

            if (!permissionStatus.allCriticalGranted || !permissionStatus.fullScreenIntentGranted) {
                WakeLockCard(
                    containerColor = NavySurfaceElevated,
                    borderColor = AmberWarning.copy(alpha = 0.5f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = AmberWarning,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Permissions Needed for Reliable Alarms",
                                style = MaterialTheme.typography.titleMedium,
                                color = AmberWarning
                            )
                            Text(
                                text = "Camera, Notifications, Exact Alarms, or Full-Screen Intent need attention in Settings.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Open Settings",
                                tint = AmberWarning
                            )
                        }
                    }
                }
            }

            WakeLockCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "NEXT SCHEDULED ALARM",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = AlarmTimeCalculator.formatAlarmTime(config.hour, config.minute),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Switch(
                            checked = config.isEnabled,
                            onCheckedChange = onToggleAlarm,
                            enabled = config.phase == AlarmPhase.IDLE,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NavyBackground,
                                checkedTrackColor = CyanPrimary
                            )
                        )
                    }

                    val scheduleDetail = when {
                        config.phase != AlarmPhase.IDLE ->
                            "Active anti-sleep cycle in progress (Cycle #${config.cycleCount})."
                        config.isEnabled && config.nextTriggerEpochMillis > 0L ->
                            "Triggers at ${AlarmTimeCalculator.formatEpochTime(config.nextTriggerEpochMillis)}"
                        else -> "Alarm is currently off. Tap Set Alarm to schedule."
                    }
                    Text(
                        text = scheduleDetail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )

                    if (config.testModeEnabled) {
                        Text(
                            text = "Test Mode Enabled: 30s snooze / 60s re-check cycle",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AmberWarning
                        )
                    }
                }
            }

            WakeLockCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = null,
                            tint = CyanPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Live Screen Verification Protocol",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = "1. Alarm rings continuously until you tap Snooze for 5 Minutes.\n" +
                            "2. Capture a live photo of your computer screen within 5 minutes.\n" +
                            "3. Once verified on-device, enjoy a 20-minute break before the next check.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            if (config.phase != AlarmPhase.IDLE) {
                PrimaryActionButton(
                    text = "OPEN ACTIVE ALARM FLOW",
                    onClick = onResumeActivePhase,
                    containerColor = statusColor,
                    contentColor = NavyBackground
                )
            } else {
                PrimaryActionButton(
                    text = "SET ALARM",
                    onClick = onOpenSetAlarm
                )
            }

            if (config.isEnabled || config.phase != AlarmPhase.IDLE) {
                SecondaryActionButton(
                    text = "CLOSE / CANCEL ALARM",
                    onClick = { showCancelDialog = true },
                    borderColor = CoralDanger.copy(alpha = 0.6f),
                    contentColor = CoralDanger
                )
            }
        }
    }

    if (showCancelDialog) {
        CancelAlarmConfirmationDialog(
            requireConfirmationPhrase = config.phase != AlarmPhase.IDLE,
            onConfirmCancel = {
                showCancelDialog = false
                onCancelAlarm()
            },
            onDismiss = { showCancelDialog = false }
        )
    }
}

