package com.harsh.wakelock.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.harsh.wakelock.model.AlarmConfig
import com.harsh.wakelock.permissions.PermissionManager
import com.harsh.wakelock.permissions.PermissionStatus
import com.harsh.wakelock.ui.components.SecondaryActionButton
import com.harsh.wakelock.ui.components.WakeLockCard
import com.harsh.wakelock.ui.theme.AmberWarning
import com.harsh.wakelock.ui.theme.EmeraldSuccess
import com.harsh.wakelock.ui.theme.NavyBackground
import com.harsh.wakelock.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmSettingsScreen(
    config: AlarmConfig,
    permissionStatus: PermissionStatus,
    onToggleTestMode: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onRingtoneSelected: (String) -> Unit,
    onRefreshPermissions: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefreshPermissions() }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefreshPermissions() }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val uri: Uri? = result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            onRingtoneSelected(uri?.toString() ?: "")
        }
    }

    Scaffold(
        containerColor = NavyBackground,
        topBar = {
            TopAppBar(
                title = { Text("Alarm Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NavyBackground,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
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
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "SOUND & VIBRATION",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Vibrate While Ringing", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Continuous vibration pattern during alarm",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = config.vibrationEnabled,
                            onCheckedChange = onToggleVibration
                        )
                    }

                    SecondaryActionButton(
                        text = if (config.ringtoneUri.isBlank()) "SELECT ALARM RINGTONE (DEFAULT)" else "CHANGE ALARM RINGTONE",
                        onClick = {
                            val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                                putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Select Alarm Sound")
                                if (config.ringtoneUri.isNotBlank()) {
                                    putExtra(
                                        RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
                                        Uri.parse(config.ringtoneUri)
                                    )
                                }
                            }
                            ringtonePickerLauncher.launch(intent)
                        }
                    )
                }
            }

            WakeLockCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Fast Test Mode", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Uses 30s snooze and 60s re-check instead of 5m / 20m for quick end-to-end testing.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = config.testModeEnabled,
                        onCheckedChange = onToggleTestMode
                    )
                }
            }

            WakeLockCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "ANDROID PERMISSIONS",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )

                    PermissionRow(
                        title = "Camera (Live Screen Photo)",
                        granted = permissionStatus.cameraGranted,
                        onGrantClick = {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    )

                    PermissionRow(
                        title = "Notifications (Alarm Alerts)",
                        granted = permissionStatus.notificationsGranted,
                        onGrantClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    )

                    PermissionRow(
                        title = "Exact Alarms (Android 12+)",
                        granted = permissionStatus.exactAlarmsGranted,
                        onGrantClick = {
                            context.startActivity(PermissionManager.createExactAlarmSettingsIntent(context))
                        }
                    )

                    PermissionRow(
                        title = "Full-Screen Alarm Intent (Android 14+)",
                        granted = permissionStatus.fullScreenIntentGranted,
                        onGrantClick = {
                            context.startActivity(PermissionManager.createFullScreenIntentSettingsIntent(context))
                        }
                    )

                    PermissionRow(
                        title = "Battery Optimization Unrestricted",
                        granted = permissionStatus.batteryOptimizationIgnored,
                        onGrantClick = {
                            context.startActivity(PermissionManager.createBatteryOptimizationSettingsIntent())
                        }
                    )
                }
            }

            WakeLockCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Android Platform Notes",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "• On-device ML Kit verification checks for computer/monitor/laptop features and screen text; it is not infallible.\n" +
                            "• Android does not allow any app to survive Force Stop, Uninstall, or revoked permissions.\n" +
                            "• Some OEM battery savers may delay alarms unless battery optimization is set to Unrestricted.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    granted: Boolean,
    onGrantClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = if (granted) "Granted" else "Action needed",
                style = MaterialTheme.typography.bodyMedium,
                color = if (granted) EmeraldSuccess else AmberWarning
            )
        }
        if (!granted) {
            TextButton(onClick = onGrantClick) {
                Text("Grant")
            }
        }
    }
}

