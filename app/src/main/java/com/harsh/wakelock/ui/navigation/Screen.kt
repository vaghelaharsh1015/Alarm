package com.harsh.wakelock.ui.navigation

/**
 * All 8 required screens of the WakeLock Smart Anti-Sleep Alarm app.
 */
sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object SetAlarm : Screen("set_alarm")
    data object ActiveAlarm : Screen("active_alarm")
    data object FiveMinVerification : Screen("five_min_verification")
    data object Camera : Screen("camera")
    data object PhotoVerificationResult : Screen("photo_verification_result")
    data object TwentyMinCountdown : Screen("twenty_min_countdown")
    data object Settings : Screen("settings")
}

