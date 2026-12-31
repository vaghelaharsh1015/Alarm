package com.harsh.wakelock.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.harsh.wakelock.alarm.scheduler.AlarmTimeCalculator
import com.harsh.wakelock.camera.LiveCameraPreview
import com.harsh.wakelock.camera.captureLivePhoto
import com.harsh.wakelock.model.AlarmConfig
import com.harsh.wakelock.ui.components.PrimaryActionButton
import com.harsh.wakelock.ui.components.StatusPill
import com.harsh.wakelock.ui.components.WakeLockCard
import com.harsh.wakelock.ui.theme.AmberWarning
import com.harsh.wakelock.ui.theme.CoralDanger
import com.harsh.wakelock.ui.theme.CyanPrimary
import com.harsh.wakelock.ui.theme.NavyBackground
import com.harsh.wakelock.ui.theme.TextSecondary
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraScreen(
    config: AlarmConfig,
    nowMillis: Long,
    onPhotoCaptured: (File) -> Unit,
    onBack: () -> Unit,
    onPermissionUpdated: () -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        onPermissionUpdated()
    }

    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var isCapturing by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val remainingMillis = (config.phaseDeadlineEpochMillis - nowMillis).coerceAtLeast(0L)

    Scaffold(
        containerColor = NavyBackground,
        topBar = {
            TopAppBar(
                title = { Text("Live Screen Capture") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    if (config.phaseDeadlineEpochMillis > 0L) {
                        StatusPill(
                            label = AlarmTimeCalculator.formatCountdown(remainingMillis),
                            accentColor = AmberWarning,
                            modifier = Modifier.padding(end = 12.dp)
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
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!hasCameraPermission) {
                Spacer(modifier = Modifier.weight(1f))
                WakeLockCard {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = null,
                            tint = CyanPrimary,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "Camera Permission Required",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "WakeLock needs live camera access to verify your computer screen. Gallery uploads are disabled.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        PrimaryActionButton(
                            text = "GRANT CAMERA PERMISSION",
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.Black)
                ) {
                    LiveCameraPreview(
                        modifier = Modifier.fillMaxSize(),
                        onImageCaptureReady = { imageCapture = it },
                        onCameraError = { cameraError = it }
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp)
                            .border(
                                BorderStroke(2.dp, CyanPrimary.copy(alpha = 0.7f)),
                                RoundedCornerShape(18.dp)
                            )
                    )

                    Surface(
                        color = NavyBackground.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(14.dp)
                    ) {
                        Text(
                            text = "Frame your computer or laptop screen inside the guide. Live camera only.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                cameraError?.let { errorMsg ->
                    Text(
                        text = errorMsg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CoralDanger,
                        textAlign = TextAlign.Center
                    )
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    PrimaryActionButton(
                        text = if (isCapturing) "CAPTURING..." else "CAPTURE PHOTO",
                        enabled = !isCapturing && imageCapture != null,
                        onClick = {
                            val capture = imageCapture ?: return@PrimaryActionButton
                            isCapturing = true
                            cameraError = null
                            captureLivePhoto(
                                context = context,
                                imageCapture = capture,
                                onCaptured = { file ->
                                    isCapturing = false
                                    onPhotoCaptured(file)
                                },
                                onError = { err ->
                                    isCapturing = false
                                    cameraError = err
                                }
                            )
                        }
                    )
                }
            }
        }
    }
}

