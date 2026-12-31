package com.harsh.wakelock

import android.app.KeyguardManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.harsh.wakelock.model.AlarmPhase
import com.harsh.wakelock.ui.AlarmViewModel
import com.harsh.wakelock.ui.navigation.WakeLockApp
import com.harsh.wakelock.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

    private val viewModel: AlarmViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val config by viewModel.alarmConfig.collectAsStateWithLifecycle()

            LaunchedEffect(config.phase) {
                updateLockScreenFlags(config.phase == AlarmPhase.RINGING)
            }

            MyApplicationTheme {
                WakeLockApp(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissions()
    }

    private fun updateLockScreenFlags(showOverLockscreen: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(showOverLockscreen)
            setTurnScreenOn(showOverLockscreen)
            if (showOverLockscreen) {
                getSystemService(KeyguardManager::class.java)
                    ?.requestDismissKeyguard(this, null)
            }
        } else {
            @Suppress("DEPRECATION")
            if (showOverLockscreen) {
                window.addFlags(
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                )
            } else {
                window.clearFlags(
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                )
            }
        }
    }
}
