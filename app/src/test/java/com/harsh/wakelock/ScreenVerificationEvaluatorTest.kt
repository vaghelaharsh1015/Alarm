package com.harsh.wakelock

import com.harsh.wakelock.verification.ScreenVerificationEvaluator
import com.harsh.wakelock.verification.ScreenVerificationEvaluator.DetectedLabel
import com.harsh.wakelock.verification.ScreenVerificationEvaluator.ImageStats
import com.harsh.wakelock.verification.VerificationResult
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenVerificationEvaluatorTest {

    private val normalStats = ImageStats(averageLuminance = 110f, luminanceStdDev = 42f)

    @Test
    fun `verifies laptop with supporting text`() {
        val result = ScreenVerificationEvaluator.evaluate(
            labels = listOf(
                DetectedLabel("Laptop", 0.65f),
                DetectedLabel("Keyboard", 0.58f)
            ),
            meaningfulTextLines = 4,
            stats = normalStats
        )
        assertTrue(result is VerificationResult.Verified)
    }

    @Test
    fun `verifies high confidence computer monitor`() {
        val result = ScreenVerificationEvaluator.evaluate(
            labels = listOf(DetectedLabel("Computer monitor", 0.81f)),
            meaningfulTextLines = 1,
            stats = normalStats
        )
        assertTrue(result is VerificationResult.Verified)
    }

    @Test
    fun `rejects pitch dark or covered camera image`() {
        val result = ScreenVerificationEvaluator.evaluate(
            labels = listOf(DetectedLabel("Laptop", 0.90f)),
            meaningfulTextLines = 5,
            stats = ImageStats(averageLuminance = 6f, luminanceStdDev = 2f)
        )
        assertTrue(result is VerificationResult.Rejected)
    }

    @Test
    fun `rejects unrelated pillow or bed photo`() {
        val result = ScreenVerificationEvaluator.evaluate(
            labels = listOf(
                DetectedLabel("Pillow", 0.84f),
                DetectedLabel("Bed", 0.78f)
            ),
            meaningfulTextLines = 0,
            stats = normalStats
        )
        assertTrue(result is VerificationResult.Rejected)
    }

    @Test
    fun `returns uncertain when only low confidence screen label is present`() {
        val result = ScreenVerificationEvaluator.evaluate(
            labels = listOf(DetectedLabel("Monitor", 0.44f)),
            meaningfulTextLines = 1,
            stats = normalStats
        )
        assertTrue(result is VerificationResult.Uncertain)
    }
}

