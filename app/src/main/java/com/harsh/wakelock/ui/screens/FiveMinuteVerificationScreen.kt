package com.harsh.wakelock.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.harsh.wakelock.alarm.scheduler.AlarmTimeCalculator
import com.harsh.wakelock.model.AlarmConfig
import com.harsh.wakelock.model.TimingProviderFactory
import com.harsh.wakelock.ui.components.CancelAlarmConfirmationDialog
import com.harsh.wakelock.ui.components.CountdownRing
import com.harsh.wakelock.ui.components.PrimaryActionButton
import com.harsh.wakelock.ui.components.StatusPill
import com.harsh.wakelock.ui.components.WakeLockCard
import com.harsh.wakelock.ui.theme.AmberWarning
import com.harsh.wakelock.ui.theme.NavyBackground
import com.harsh.wakelock.ui.theme.TextSecondary

@Composable
fun FiveMinuteVerificationScreen(
    config: AlarmConfig,
    nowMillis: Long,
    onOpenCamera: () -> Unit,
    onCancelAlarm: () -> Unit
) {
    var showCancelDialog by remember { mutableStateOf(false) }

    val totalMillis = TimingProviderFactory.forConfig(config.testModeEnabled)
        .snoozeVerificationDurationMillis.toFloat().coerceAtLeast(1f)
    val remainingMillis = (config.phaseDeadlineEpochMillis - nowMillis).coerceAtLeast(0L)
    val progress = (remainingMillis / totalMillis).coerceIn(0f, 1f)

    Scaffold(containerColor = NavyBackground) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                StatusPill(
                    label = "VERIFICATION WINDOW",
                    accentColor = AmberWarning
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Alarm Temporarily Silenced",
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center
                )
            }

            CountdownRing(
                progress = progress,
                timeText = AlarmTimeCalculator.formatCountdown(remainingMillis),
                subtitle = "Remaining to verify",
                accentColor = AmberWarning
            )

            WakeLockCard(borderColor = AmberWarning.copy(alpha = 0.4f)) {
                Text(
                    text = "Take a live photo of your computer or laptop screen before the timer reaches 00:00, or the continuous alarm will ring again.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PrimaryActionButton(
                    text = "OPEN CAMERA & CAPTURE SCREEN",
                    onClick = onOpenCamera,
                    containerColor = AmberWarning,
                    contentColor = NavyBackground
                )

                TextButton(onClick = { showCancelDialog = true }) {
                    Text(
                        text = "Cancel Alarm Cycle",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }

    if (showCancelDialog) {
        CancelAlarmConfirmationDialog(
            requireConfirmationPhrase = true,
            onConfirmCancel = {
                showCancelDialog = false
                onCancelAlarm()
            },
            onDismiss = { showCancelDialog = false }
        )
    }
}

