package com.example.protocol

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Omnishare Adaptive Frame-Rate & Sweet-Spot Controller (Hill-Climbing PID + AIMD).
 *
 * Tracks the receiver's successfully processed frames per second (`rxProcessedFps`),
 * measures real-time effective goodput (`rxProcessedFps * chunkSize * decodeYield`),
 * and dynamically adjusts the animation speed of the QR code generator (`4..28 FPS`)
 * and chunk density (`64..512 B`) to lock onto the optimal "Sweet Spot" for reliable transmission.
 */
enum class AdaptiveFeedbackSource(val label: String) {
    BOTH_ACOUSTIC_AND_LOOPBACK("ACOUSTIC + LOOPBACK"),
    ACOUSTIC_BACKCHANNEL("ACOUSTIC CHIRP ACK"),
    LOCAL_LOOPBACK("LOOPBACK TELEMETRY")
}

data class ReceiverTelemetryFeedback(
    val recentFramesEmitted: Int,
    val recentFramesDecoded: Int,
    val recentCrcCorruptions: Int,
    val recentDuplicates: Int,
    val measuredRxProcessedFps: Float = 14.0f,
    val previousGoodputBps: Float = 1800f,
    val previousSweetSpotFps: Int = 18,
    val acousticSnrDb: Float = 18.0f,
    val simulatedBufferStressOffset: Int = 0
)

data class AdaptiveTuningDecision(
    val newTargetFps: Int,
    val newChunkSize: Int,
    val sweetSpotFps: Int,
    val sweetSpotConfidencePercent: Int,
    val rxProcessedFps: Float,
    val goodputBytesPerSec: Float,
    val pidProportional: Float,
    val pidIntegral: Float,
    val pidDerivative: Float,
    val decodeSuccessRatePercent: Float,
    val cameraBufferLoadPercent: Int,
    val duplicateRatioPercent: Float,
    val regimeBadge: String,
    val decisionLog: String,
    val didChunkSizeChange: Boolean
)

object AdaptiveLinkController {

    private val VALID_CHUNK_SIZES = listOf(64, 128, 256, 512)
    const val MIN_FPS = 4
    const val MAX_FPS = 28

    /**
     * Computes the camera frame-buffer load percentage (0..100%) from current FPS,
     * QR matrix density (chunk size), and decode drop/CRC lag.
     */
    fun estimateCameraBufferLoad(
        currentFps: Int,
        currentChunkSize: Int,
        decodeYieldFraction: Float,
        stressOffset: Int = 0
    ): Int {
        val densityFactor = when {
            currentChunkSize <= 64 -> 0.65f
            currentChunkSize <= 128 -> 0.85f
            currentChunkSize <= 256 -> 1.15f
            else -> 1.45f
        }
        val baseLoad = ((currentFps.toFloat() / MAX_FPS.toFloat()) * 68f * densityFactor)
        val dropPenalty = (1f - decodeYieldFraction.coerceIn(0f, 1f)) * 45f
        return (baseLoad + dropPenalty + stressOffset).roundToInt().coerceIn(8, 100)
    }

    /**
     * Evaluates an incoming window of receiver decode metrics using a Continuous Hill-Climbing PID
     * control loop + AIMD safety bounds to converge on the optimal Sweet-Spot FPS.
     */
    fun evaluateAndTune(
        currentFps: Int,
        currentChunkSize: Int,
        feedback: ReceiverTelemetryFeedback,
        allowChunkResizeNow: Boolean
    ): AdaptiveTuningDecision {
        val emitted = max(1, feedback.recentFramesEmitted)
        val rawSuccess = (feedback.recentFramesDecoded - feedback.recentCrcCorruptions).coerceAtLeast(0)
        val yieldFraction = (rawSuccess.toFloat() / emitted.toFloat()).coerceIn(0f, 1f)
        val yieldPercent = yieldFraction * 100f

        val dupRatioPercent = if (feedback.recentFramesDecoded <= 0) {
            0f
        } else {
            ((feedback.recentDuplicates.toFloat() / feedback.recentFramesDecoded.toFloat()) * 100f)
                .coerceIn(0f, 100f)
        }

        val bufferLoad = estimateCameraBufferLoad(
            currentFps = currentFps,
            currentChunkSize = currentChunkSize,
            decodeYieldFraction = yieldFraction,
            stressOffset = feedback.simulatedBufferStressOffset
        )

        // Effective receiver processed FPS & goodput (B/s)
        val rxProcessedFps = (currentFps * yieldFraction).coerceIn(1f, MAX_FPS.toFloat())
        val currentGoodputBps = rxProcessedFps * currentChunkSize * (1f - (dupRatioPercent / 200f))

        // Estimate theoretical Sweet-Spot FPS for the current chunk density & physical channel conditions
        val idealSweetSpotForDensity = when {
            feedback.simulatedBufferStressOffset > 25 -> 11
            currentChunkSize <= 64 -> 24
            currentChunkSize <= 128 -> 20
            currentChunkSize <= 256 -> 16
            else -> 13
        }

        // Hill-Climbing PID terms:
        // P (Proportional): normalized distance to maximum non-saturating FPS
        val targetBufferLoad = 58f
        val pidP = ((targetBufferLoad - bufferLoad.toFloat()) / 25f).coerceIn(-2.5f, 2.5f)
        // I (Integral stability): yield alignment bonus when yield >= 90%
        val pidI = ((yieldPercent - 86f) / 14f).coerceIn(-1.5f, 1.5f)
        // D (Derivative goodput gradient): change in goodput vs previous window
        val goodputDelta = currentGoodputBps - feedback.previousGoodputBps
        val pidD = (goodputDelta / (currentChunkSize * 4f).coerceAtLeast(128f)).coerceIn(-1.5f, 1.5f)

        var nextFps = currentFps
        var nextChunkSize = currentChunkSize
        val currentChunkIdx = VALID_CHUNK_SIZES.indexOf(currentChunkSize).coerceAtLeast(0)

        val regimeBadge: String
        val reason: String

        when {
            // Case 1: Camera Buffer Overload or High CRC32 Corruption -> Multiplicative Decrease toward Sweet Spot
            bufferLoad >= 82 || yieldPercent < 68f || feedback.recentCrcCorruptions >= 2 -> {
                nextFps = max(MIN_FPS, (currentFps * 0.76f).roundToInt())
                if (allowChunkResizeNow && currentChunkIdx > 0 && (bufferLoad >= 88 || yieldPercent < 58f)) {
                    nextChunkSize = VALID_CHUNK_SIZES[currentChunkIdx - 1]
                    regimeBadge = "CHUNK DOWNSHIFT"
                    reason = "Buffer load $bufferLoad% (yield ${"%.0f".format(yieldPercent)}%) → throttled to $nextFps FPS & ${nextChunkSize}B chunks"
                } else {
                    regimeBadge = "BUFFER THROTTLE (-FPS)"
                    reason = "Camera buffer load $bufferLoad% → backed off QR speed $currentFps → $nextFps FPS"
                }
            }

            // Case 2: Climbing toward Sweet Spot (High Decode Success & Healthy Buffer Margin)
            yieldPercent >= 88f && bufferLoad <= 64 -> {
                if (abs(currentFps - idealSweetSpotForDensity) <= 1 && bufferLoad in 44..64) {
                    nextFps = idealSweetSpotForDensity
                    regimeBadge = "SWEET SPOT LOCKED"
                    reason = "PID converged on Sweet Spot: $nextFps FPS (RX ${"%.1f".format(rxProcessedFps)} fps, ${"%.0f".format(yieldPercent)}% yield)"
                } else if (currentFps < 22) {
                    val step = if (pidP > 0.8f) 2 else 1
                    nextFps = min(MAX_FPS, currentFps + step)
                    regimeBadge = "HILL-CLIMBING (+FPS)"
                    reason = "RX processed ${"%.1f".format(rxProcessedFps)} fps (${"%.0f".format(yieldPercent)}% yield) → climbing $currentFps → $nextFps FPS"
                } else if (allowChunkResizeNow && currentChunkIdx < VALID_CHUNK_SIZES.lastIndex && bufferLoad <= 56) {
                    nextChunkSize = VALID_CHUNK_SIZES[currentChunkIdx + 1]
                    nextFps = 16
                    regimeBadge = "DENSITY UPSHIFT (+S)"
                    reason = "High optical SNR lock → stepped chunk size ${currentChunkSize}B → ${nextChunkSize}B @ $nextFps FPS"
                } else {
                    nextFps = min(MAX_FPS, currentFps + 1)
                    regimeBadge = "SWEET SPOT LOCKED"
                    reason = "Peak goodput lock at $nextFps FPS (${currentChunkSize}B chunks, buffer $bufferLoad%)"
                }
            }

            // Case 3: Elevated Duplicate Ratio near end of generation -> Hold Sweet-Spot Pace
            dupRatioPercent >= 45f -> {
                nextFps = currentFps.coerceIn(8, 20)
                regimeBadge = "SWEET SPOT PACING"
                reason = "Duplicate ratio ${"%.0f".format(dupRatioPercent)}% → holding $nextFps FPS for final ripple convergence"
            }

            // Case 4: Steady Sweet-Spot Equilibrium
            else -> {
                regimeBadge = "SWEET SPOT LOCKED"
                reason = "Sweet spot locked: RX ${"%.1f".format(rxProcessedFps)} fps (${"%.0f".format(yieldPercent)}% yield, buffer $bufferLoad%)"
            }
        }

        val updatedSweetSpot = if (yieldPercent >= 85f && bufferLoad <= 72) {
            ((feedback.previousSweetSpotFps + nextFps) / 2.0).roundToInt().coerceIn(MIN_FPS, MAX_FPS)
        } else {
            idealSweetSpotForDensity
        }

        val distanceToSweetSpot = abs(nextFps - updatedSweetSpot)
        val confidence = (100 - distanceToSweetSpot * 7 - (100 - yieldPercent.toInt()) / 2)
            .coerceIn(42, 99)

        return AdaptiveTuningDecision(
            newTargetFps = nextFps,
            newChunkSize = nextChunkSize,
            sweetSpotFps = updatedSweetSpot,
            sweetSpotConfidencePercent = confidence,
            rxProcessedFps = rxProcessedFps,
            goodputBytesPerSec = currentGoodputBps,
            pidProportional = pidP,
            pidIntegral = pidI,
            pidDerivative = pidD,
            decodeSuccessRatePercent = yieldPercent,
            cameraBufferLoadPercent = bufferLoad,
            duplicateRatioPercent = dupRatioPercent,
            regimeBadge = regimeBadge,
            decisionLog = reason,
            didChunkSizeChange = (nextChunkSize != currentChunkSize)
        )
    }
}
