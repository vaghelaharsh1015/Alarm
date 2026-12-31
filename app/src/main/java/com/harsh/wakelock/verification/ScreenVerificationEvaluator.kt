package com.harsh.wakelock.verification

/**
 * Pure, testable evaluation logic combining ML Kit image labels, OCR text lines,
 * and basic image luminance/contrast statistics.
 */
object ScreenVerificationEvaluator {

    data class DetectedLabel(
        val text: String,
        val confidence: Float
    )

    data class ImageStats(
        val averageLuminance: Float,
        val luminanceStdDev: Float
    )

    private val STRONG_SCREEN_LABELS = setOf(
        "computer",
        "laptop",
        "monitor",
        "computer monitor",
        "desktop computer",
        "personal computer",
        "display device",
        "screen",
        "television",
        "tablet computer",
        "netbook"
    )

    private val SUPPORTING_TECH_LABELS = setOf(
        "keyboard",
        "computer keyboard",
        "mouse",
        "desk",
        "office",
        "office equipment",
        "electronics",
        "electronic device",
        "hardware",
        "gadget",
        "table",
        "workspace"
    )

    private val UNRELATED_OR_SLEEP_LABELS = setOf(
        "pillow",
        "bed",
        "bedding",
        "blanket",
        "mattress",
        "cushion",
        "sleeping",
        "face",
        "selfie",
        "skin",
        "hand",
        "finger",
        "wall",
        "ceiling",
        "floor",
        "carpet",
        "curtain",
        "food",
        "plant",
        "tree",
        "sky",
        "animal",
        "cat",
        "dog"
    )

    fun evaluate(
        labels: List<DetectedLabel>,
        meaningfulTextLines: Int,
        stats: ImageStats
    ): VerificationResult {
        val labelNames = labels
            .sortedByDescending { it.confidence }
            .map { "${it.text} (${(it.confidence * 100).toInt()}%)" }

        if (stats.averageLuminance < 14f) {
            return VerificationResult.Rejected(
                reason = "Photo is too dark to verify a lit computer screen. Turn on your screen and capture in adequate light.",
                detectedLabels = labelNames,
                detectedTextLines = meaningfulTextLines
            )
        }
        if (stats.luminanceStdDev < 8f) {
            return VerificationResult.Rejected(
                reason = "Image appears blank or obstructed. Aim directly at your computer screen.",
                detectedLabels = labelNames,
                detectedTextLines = meaningfulTextLines
            )
        }

        val normalized = labels.map { it.text.trim().lowercase() to it.confidence }
        val bestScreenMatch = normalized
            .filter { (name, _) -> name in STRONG_SCREEN_LABELS }
            .maxByOrNull { it.second }

        val hasSupportingTech = normalized.any { (name, conf) ->
            name in SUPPORTING_TECH_LABELS && conf >= 0.45f
        }

        val strongUnrelated = normalized.firstOrNull { (name, conf) ->
            name in UNRELATED_OR_SLEEP_LABELS && conf >= 0.55f
        }

        if (bestScreenMatch != null) {
            val (label, conf) = bestScreenMatch
            if (conf >= 0.72f || (conf >= 0.52f && (hasSupportingTech || meaningfulTextLines >= 2))) {
                return VerificationResult.Verified(
                    confidenceScore = conf,
                    summary = "Detected $label with on-device verification ($meaningfulTextLines text lines).",
                    detectedLabels = labelNames,
                    detectedTextLines = meaningfulTextLines
                )
            }
            if (conf >= 0.40f) {
                return VerificationResult.Uncertain(
                    reason = "Possible screen detected ($label), but confidence is low. Frame the full monitor or laptop clearly and retake.",
                    detectedLabels = labelNames,
                    detectedTextLines = meaningfulTextLines
                )
            }
        }

        if (strongUnrelated != null && meaningfulTextLines < 4) {
            return VerificationResult.Rejected(
                reason = "Detected '${strongUnrelated.first}' instead of a computer screen. Capture a live photo of your computer or laptop.",
                detectedLabels = labelNames,
                detectedTextLines = meaningfulTextLines
            )
        }

        if (meaningfulTextLines >= 5 && (hasSupportingTech || stats.averageLuminance >= 45f)) {
            return VerificationResult.Uncertain(
                reason = "Text was detected, but the computer monitor or laptop frame wasn't clearly recognized. Step back slightly so the screen bezel/keyboard is visible.",
                detectedLabels = labelNames,
                detectedTextLines = meaningfulTextLines
            )
        }

        return VerificationResult.Rejected(
            reason = "No computer or laptop screen detected. Point the camera at an active computer screen and try again.",
            detectedLabels = labelNames,
            detectedTextLines = meaningfulTextLines
        )
    }
}

