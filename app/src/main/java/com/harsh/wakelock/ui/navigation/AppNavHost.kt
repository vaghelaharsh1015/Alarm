package com.harsh.wakelock.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.harsh.wakelock.model.AlarmPhase
import com.harsh.wakelock.ui.AlarmViewModel
import com.harsh.wakelock.ui.screens.ActiveAlarmScreen
import com.harsh.wakelock.ui.screens.AlarmSettingsScreen
import com.harsh.wakelock.ui.screens.CameraScreen
import com.harsh.wakelock.ui.screens.FiveMinuteVerificationScreen
import com.harsh.wakelock.ui.screens.HomeScreen
import com.harsh.wakelock.ui.screens.PhotoVerificationResultScreen
import com.harsh.wakelock.ui.screens.SetAlarmScreen
import com.harsh.wakelock.ui.screens.TwentyMinuteCountdownScreen
import com.harsh.wakelock.ui.theme.NavyBackground

@Composable
fun WakeLockApp(viewModel: AlarmViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val config by viewModel.alarmConfig.collectAsStateWithLifecycle()
    val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
    val permissionStatus by viewModel.permissionStatus.collectAsStateWithLifecycle()
    val photoState by viewModel.photoState.collectAsStateWithLifecycle()
    val confirmationMessage by viewModel.confirmationMessage.collectAsStateWithLifecycle()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    LaunchedEffect(confirmationMessage) {
        val msg = confirmationMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearConfirmationMessage()
    }

    LaunchedEffect(config.phase, currentRoute) {
        when (config.phase) {
            AlarmPhase.RINGING -> {
                if (currentRoute != Screen.ActiveAlarm.route) {
                    navController.navigate(Screen.ActiveAlarm.route) {
                        popUpTo(Screen.Home.route) { inclusive = false }
                        launchSingleTop = true
                    }
                }
            }

            AlarmPhase.FIVE_MIN_VERIFICATION -> {
                val allowedRoutes = setOf(
                    Screen.FiveMinVerification.route,
                    Screen.Camera.route,
                    Screen.PhotoVerificationResult.route
                )
                if (currentRoute !in allowedRoutes) {
                    navController.navigate(Screen.FiveMinVerification.route) {
                        popUpTo(Screen.Home.route) { inclusive = false }
                        launchSingleTop = true
                    }
                }
            }

            AlarmPhase.TWENTY_MIN_COUNTDOWN -> {
                val fromVerificationFlow = currentRoute in setOf(
                    Screen.ActiveAlarm.route,
                    Screen.FiveMinVerification.route,
                    Screen.Camera.route,
                    Screen.PhotoVerificationResult.route
                )
                if (fromVerificationFlow) {
                    navController.navigate(Screen.TwentyMinCountdown.route) {
                        popUpTo(Screen.Home.route) { inclusive = false }
                        launchSingleTop = true
                    }
                }
            }

            AlarmPhase.IDLE -> {
                val activeFlowRoutes = setOf(
                    Screen.ActiveAlarm.route,
                    Screen.FiveMinVerification.route,
                    Screen.Camera.route,
                    Screen.PhotoVerificationResult.route,
                    Screen.TwentyMinCountdown.route
                )
                if (currentRoute in activeFlowRoutes) {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
        }
    }

    Scaffold(
        containerColor = NavyBackground,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = Screen.Home.route,
                enterTransition = { fadeIn() },
                exitTransition = { fadeOut() }
            ) {
                composable(Screen.Home.route) {
                    HomeScreen(
                        config = config,
                        nowMillis = nowMillis,
                        permissionStatus = permissionStatus,
                        onOpenSetAlarm = { navController.navigate(Screen.SetAlarm.route) },
                        onToggleAlarm = { viewModel.toggleAlarmEnabled(it) },
                        onCancelAlarm = { viewModel.cancelAlarm() },
                        onOpenSettings = { navController.navigate(Screen.Settings.route) },
                        onResumeActivePhase = {
                            val target = when (config.phase) {
                                AlarmPhase.RINGING -> Screen.ActiveAlarm.route
                                AlarmPhase.FIVE_MIN_VERIFICATION -> Screen.FiveMinVerification.route
                                AlarmPhase.TWENTY_MIN_COUNTDOWN -> Screen.TwentyMinCountdown.route
                                AlarmPhase.IDLE -> Screen.Home.route
                            }
                            navController.navigate(target) { launchSingleTop = true }
                        }
                    )
                }

                composable(Screen.SetAlarm.route) {
                    SetAlarmScreen(
                        initialHour = config.hour,
                        initialMinute = config.minute,
                        onSetAlarm = { hour, minute ->
                            viewModel.setAndScheduleAlarm(hour, minute)
                            navController.popBackStack()
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Screen.ActiveAlarm.route) {
                    ActiveAlarmScreen(
                        config = config,
                        nowMillis = nowMillis,
                        onSnoozeFiveMinutes = { viewModel.snoozeFiveMinutes() },
                        onCancelAlarm = { viewModel.cancelAlarm() }
                    )
                }

                composable(Screen.FiveMinVerification.route) {
                    FiveMinuteVerificationScreen(
                        config = config,
                        nowMillis = nowMillis,
                        onOpenCamera = { navController.navigate(Screen.Camera.route) },
                        onCancelAlarm = { viewModel.cancelAlarm() }
                    )
                }

                composable(Screen.Camera.route) {
                    CameraScreen(
                        config = config,
                        nowMillis = nowMillis,
                        onPhotoCaptured = { file ->
                            viewModel.onPhotoCaptured(file)
                            navController.navigate(Screen.PhotoVerificationResult.route) {
                                launchSingleTop = true
                            }
                        },
                        onBack = { navController.popBackStack() },
                        onPermissionUpdated = { viewModel.refreshPermissions() }
                    )
                }

                composable(Screen.PhotoVerificationResult.route) {
                    PhotoVerificationResultScreen(
                        photoState = photoState,
                        onConfirmAndVerify = { viewModel.confirmAndVerifyCapturedPhoto() },
                        onRetakePhoto = {
                            viewModel.retakePhoto()
                            navController.popBackStack(Screen.Camera.route, inclusive = false)
                        },
                        onVerificationSuccessProceed = {
                            viewModel.completeVerificationAndStartTwentyMinCycle()
                        }
                    )
                }

                composable(Screen.TwentyMinCountdown.route) {
                    TwentyMinuteCountdownScreen(
                        config = config,
                        nowMillis = nowMillis,
                        onCancelAlarm = { viewModel.cancelAlarm() },
                        onGoHome = {
                            navController.navigate(Screen.Home.route) {
                                popUpTo(Screen.Home.route) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(Screen.Settings.route) {
                    AlarmSettingsScreen(
                        config = config,
                        permissionStatus = permissionStatus,
                        onToggleTestMode = { viewModel.updateSettings(testModeEnabled = it) },
                        onToggleVibration = { viewModel.updateSettings(vibrationEnabled = it) },
                        onRingtoneSelected = { viewModel.updateSettings(ringtoneUri = it) },
                        onRefreshPermissions = { viewModel.refreshPermissions() },
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}

