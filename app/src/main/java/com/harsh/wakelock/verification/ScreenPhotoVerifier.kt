package com.harsh.wakelock.verification

import java.io.File

/**
 * Outcome of on-device verification for a live-captured photo of a computer/laptop screen.
 */
sealed interface VerificationResult {
    val detectedLabels: List<String>
    val detectedTextLines: Int

    data class Verified(
        val confidenceScore: Float,
        val summary: String,
        override val detectedLabels: List<String>,
        override val detectedTextLines: Int
    ) : VerificationResult

    data class Uncertain(
        val reason: String,
        override val detectedLabels: List<String>,
        override val detectedTextLines: Int
    ) : VerificationResult

    data class Rejected(
        val reason: String,
        override val detectedLabels: List<String>,
        override val detectedTextLines: Int
    ) : VerificationResult
}

/**
 * Abstraction for verifying that a freshly captured image shows a computer or laptop screen.
 * Kept separate from UI so more advanced on-device models can be swapped in later.
 */
interface ScreenPhotoVerifier {
    suspend fun verifyScreenPhoto(imageFile: File): VerificationResult
}

