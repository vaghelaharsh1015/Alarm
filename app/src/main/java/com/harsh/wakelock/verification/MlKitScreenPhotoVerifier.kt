package com.harsh.wakelock.verification

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.sqrt

/**
 * On-device ScreenPhotoVerifier powered by ML Kit Image Labeling, ML Kit Text Recognition,
 * and basic image luminance/contrast validation. No images leave the device.
 */
class MlKitScreenPhotoVerifier(
    private val context: Context
) : ScreenPhotoVerifier {

    private val labeler by lazy {
        ImageLabeling.getClient(
            ImageLabelerOptions.Builder()
                .setConfidenceThreshold(0.35f)
                .build()
        )
    }

    private val textRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    override suspend fun verifyScreenPhoto(imageFile: File): VerificationResult =
        withContext(Dispatchers.IO) {
            if (!imageFile.exists() || imageFile.length() == 0L) {
                return@withContext VerificationResult.Rejected(
                    reason = "Captured image file is missing or empty. Please capture a new photo.",
                    detectedLabels = emptyList(),
                    detectedTextLines = 0
                )
            }

            val stats = computeImageStats(imageFile)
            val inputImage = InputImage.fromFilePath(context, Uri.fromFile(imageFile))

            val labels = labeler.process(inputImage).await().map {
                ScreenVerificationEvaluator.DetectedLabel(
                    text = it.text,
                    confidence = it.confidence
                )
            }

            val recognizedText = textRecognizer.process(inputImage).await()
            val meaningfulLines = recognizedText.textBlocks
                .flatMap { it.lines }
                .count { it.text.trim().length >= 3 }

            ScreenVerificationEvaluator.evaluate(
                labels = labels,
                meaningfulTextLines = meaningfulLines,
                stats = stats
            )
        }

    private fun computeImageStats(file: File): ScreenVerificationEvaluator.ImageStats {
        val options = BitmapFactory.Options().apply {
            inSampleSize = 16
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bitmap = BitmapFactory.decodeFile(file.absolutePath, options)
            ?: return ScreenVerificationEvaluator.ImageStats(0f, 0f)

        return try {
            val width = bitmap.width
            val height = bitmap.height
            val total = width * height
            if (total == 0) {
                return ScreenVerificationEvaluator.ImageStats(0f, 0f)
            }

            val pixels = IntArray(total)
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

            var sum = 0.0
            val lumaValues = DoubleArray(total)
            for (i in pixels.indices) {
                val p = pixels[i]
                val luma = 0.299 * Color.red(p) + 0.587 * Color.green(p) + 0.114 * Color.blue(p)
                lumaValues[i] = luma
                sum += luma
            }
            val mean = sum / total
            var sqDiffSum = 0.0
            for (luma in lumaValues) {
                val diff = luma - mean
                sqDiffSum += diff * diff
            }
            val stdDev = sqrt(sqDiffSum / total)
            ScreenVerificationEvaluator.ImageStats(
                averageLuminance = mean.toFloat(),
                luminanceStdDev = stdDev.toFloat()
            )
        } finally {
            bitmap.recycle()
        }
    }
}

