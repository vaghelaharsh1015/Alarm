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
import com.harsh.wakelock.ui.components.SecondaryActionButton
import com.harsh.wakelock.ui.components.StatusPill
import com.harsh.wakelock.ui.components.WakeLockCard
import com.harsh.wakelock.ui.theme.CoralDanger
import com.harsh.wakelock.ui.theme.EmeraldSuccess
import com.harsh.wakelock.ui.theme.NavyBackground
import com.harsh.wakelock.ui.theme.TextSecondary

@Composable
fun TwentyMinuteCountdownScreen(
    config: AlarmConfig,
    nowMillis: Long,
    onCancelAlarm: () -> Unit,
    onGoHome: () -> Unit
) {
    var showCancelDialog by remember { mutableStateOf(false) }

    val totalMillis = TimingProviderFactory.forConfig(config.testModeEnabled)
        .recheckCycleDurationMillis.toFloat().coerceAtLeast(1f)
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
                    label = "AWAKE VERIFIED • CYCLE #${config.cycleCount}",
                    accentColor = EmeraldSuccess
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Stay Awake Countdown",
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center
                )
            }

            CountdownRing(
                progress = progress,
                timeText = AlarmTimeCalculator.formatCountdown(remainingMillis),
                subtitle = "Until next screen check",
                accentColor = EmeraldSuccess
            )

            WakeLockCard(borderColor = EmeraldSuccess.copy(alpha = 0.4f)) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Next Alarm: ${AlarmTimeCalculator.formatEpochTime(config.phaseDeadlineEpochMillis)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = EmeraldSuccess
                    )
                    Text(
                        text = "When this countdown finishes, the alarm will ring again and require a fresh live photo of your computer screen.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryActionButton(
                    text = "BACK TO HOME",
                    onClick = onGoHome
                )
                SecondaryActionButton(
                    text = "CANCEL ANTI-SLEEP CYCLE",
                    onClick = { showCancelDialog = true },
                    borderColor = CoralDanger.copy(alpha = 0.6f),
                    contentColor = CoralDanger
                )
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

