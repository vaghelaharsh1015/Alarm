package com.harsh.wakelock.ui.screens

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
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.harsh.wakelock.alarm.scheduler.AlarmTimeCalculator
import com.harsh.wakelock.ui.components.PrimaryActionButton
import com.harsh.wakelock.ui.components.SecondaryActionButton
import com.harsh.wakelock.ui.components.WakeLockCard
import com.harsh.wakelock.ui.theme.CyanPrimary
import com.harsh.wakelock.ui.theme.NavyBackground
import com.harsh.wakelock.ui.theme.NavySurfaceElevated
import com.harsh.wakelock.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetAlarmScreen(
    initialHour: Int,
    initialMinute: Int,
    onSetAlarm: (Int, Int) -> Unit,
    onBack: () -> Unit
) {
    val timePickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = false
    )

    val previewMillis = AlarmTimeCalculator.calculateNextTriggerMillis(
        hour = timePickerState.hour,
        minute = timePickerState.minute
    )

    Scaffold(
        containerColor = NavyBackground,
        topBar = {
            TopAppBar(
                title = { Text("Set Alarm") },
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
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            WakeLockCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TimePicker(
                        state = timePickerState,
                        colors = TimePickerDefaults.colors(
                            clockDialColor = NavySurfaceElevated,
                            selectorColor = CyanPrimary,
                            periodSelectorSelectedContainerColor = CyanPrimary.copy(alpha = 0.25f),
                            periodSelectorSelectedContentColor = CyanPrimary,
                            timeSelectorSelectedContainerColor = CyanPrimary.copy(alpha = 0.25f),
                            timeSelectorSelectedContentColor = CyanPrimary
                        )
                    )
                }
            }

            WakeLockCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "SCHEDULED FOR",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = AlarmTimeCalculator.formatEpochTime(previewMillis),
                            style = MaterialTheme.typography.titleMedium,
                            color = CyanPrimary
                        )
                    }
                }
            }

            PrimaryActionButton(
                text = "SET ALARM",
                onClick = { onSetAlarm(timePickerState.hour, timePickerState.minute) }
            )

            SecondaryActionButton(
                text = "CLOSE",
                onClick = onBack
            )
        }
    }
}

