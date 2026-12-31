package com.harsh.wakelock.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.harsh.wakelock.ui.PhotoVerificationUiState
import com.harsh.wakelock.ui.components.PrimaryActionButton
import com.harsh.wakelock.ui.components.SecondaryActionButton
import com.harsh.wakelock.ui.components.WakeLockCard
import com.harsh.wakelock.ui.theme.AmberWarning
import com.harsh.wakelock.ui.theme.CoralDanger
import com.harsh.wakelock.ui.theme.CyanPrimary
import com.harsh.wakelock.ui.theme.EmeraldSuccess
import com.harsh.wakelock.ui.theme.NavyBackground
import com.harsh.wakelock.ui.theme.TextSecondary
import com.harsh.wakelock.verification.VerificationResult
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoVerificationResultScreen(
    photoState: PhotoVerificationUiState,
    onConfirmAndVerify: () -> Unit,
    onRetakePhoto: () -> Unit,
    onVerificationSuccessProceed: () -> Unit
) {
    Scaffold(
        containerColor = NavyBackground,
        topBar = {
            TopAppBar(
                title = { Text("Photo Verification") },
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val imageFile: File? = when (photoState) {
                is PhotoVerificationUiState.PendingConfirmation -> photoState.file
                is PhotoVerificationUiState.Verifying -> photoState.file
                is PhotoVerificationUiState.Completed -> photoState.file
                PhotoVerificationUiState.Idle -> null
            }

            if (imageFile != null && imageFile.exists()) {
                val bitmap = remember(imageFile.absolutePath) {
                    BitmapFactory.decodeFile(imageFile.absolutePath)?.asImageBitmap()
                }
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Captured Live Photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .clip(RoundedCornerShape(22.dp))
                    )
                }
            }

            when (photoState) {
                PhotoVerificationUiState.Idle -> {
                    WakeLockCard {
                        Text(
                            text = "No captured photo available. Please capture a fresh live photo of your computer screen.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextSecondary
                        )
                    }
                    PrimaryActionButton(
                        text = "OPEN CAMERA",
                        onClick = onRetakePhoto
                    )
                }

                is PhotoVerificationUiState.PendingConfirmation -> {
                    WakeLockCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Confirm Captured Photo",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Make sure your computer or laptop screen is clearly visible. All verification runs locally on your device and temporary photos are deleted afterward.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }

                    PrimaryActionButton(
                        text = "VERIFY THIS PHOTO",
                        onClick = onConfirmAndVerify
                    )
                    SecondaryActionButton(
                        text = "RETAKE PHOTO",
                        onClick = onRetakePhoto
                    )
                }

                is PhotoVerificationUiState.Verifying -> {
                    WakeLockCard {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = CyanPrimary)
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "Analyzing photo on-device...",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Checking for computer screen, monitor, or laptop UI.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                is PhotoVerificationUiState.Completed -> {
                    when (val result = photoState.result) {
                        is VerificationResult.Verified -> {
                            WakeLockCard(borderColor = EmeraldSuccess.copy(alpha = 0.6f)) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Verified",
                                        tint = EmeraldSuccess,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Text(
                                        text = "Computer Screen Verified",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = EmeraldSuccess
                                    )
                                    Text(
                                        text = result.summary,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = TextSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                    DetectedDetailsRow(
                                        labels = result.detectedLabels,
                                        textLines = result.detectedTextLines
                                    )
                                }
                            }

                            PrimaryActionButton(
                                text = "START 20-MINUTE COUNTDOWN",
                                onClick = onVerificationSuccessProceed,
                                containerColor = EmeraldSuccess,
                                contentColor = NavyBackground
                            )
                        }

                        is VerificationResult.Uncertain -> {
                            WakeLockCard(borderColor = AmberWarning.copy(alpha = 0.6f)) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.HelpOutline,
                                        contentDescription = "Uncertain",
                                        tint = AmberWarning,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Text(
                                        text = "Verification Uncertain",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = AmberWarning
                                    )
                                    Text(
                                        text = result.reason,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = TextSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                    DetectedDetailsRow(
                                        labels = result.detectedLabels,
                                        textLines = result.detectedTextLines
                                    )
                                }
                            }

                            PrimaryActionButton(
                                text = "CAPTURE ANOTHER PHOTO",
                                onClick = onRetakePhoto,
                                containerColor = AmberWarning,
                                contentColor = NavyBackground
                            )
                        }

                        is VerificationResult.Rejected -> {
                            WakeLockCard(borderColor = CoralDanger.copy(alpha = 0.6f)) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ErrorOutline,
                                        contentDescription = "Rejected",
                                        tint = CoralDanger,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Text(
                                        text = "Photo Rejected",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = CoralDanger
                                    )
                                    Text(
                                        text = result.reason,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = TextSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                    DetectedDetailsRow(
                                        labels = result.detectedLabels,
                                        textLines = result.detectedTextLines
                                    )
                                }
                            }

                            PrimaryActionButton(
                                text = "TRY AGAIN WITH LIVE CAMERA",
                                onClick = onRetakePhoto,
                                containerColor = CoralDanger,
                                contentColor = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetectedDetailsRow(
    labels: List<String>,
    textLines: Int
) {
    val labelSummary = if (labels.isEmpty()) "None" else labels.take(4).joinToString(", ")
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "On-device signals • Labels: $labelSummary • Text lines: $textLines",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

