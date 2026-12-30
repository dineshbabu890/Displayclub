package com.dinesh.foldcolorlab.color

import kotlin.math.abs

/**
 * Safety guard preventing blacked-out or degenerate matrices from locking the user out
 * of their display.
 */
object AntiBlackoutGuard {

    const val MIN_SAFE_LUMINANCE = 0.20f
    const val EXTREME_LUMINANCE_THRESHOLD = 0.45f
    const val EXTREME_MIXER_THRESHOLD = 0.35f
    const val REVERT_COUNTDOWN_SECONDS = 10

    sealed class ValidationResult {
        data class Safe(val matrix: ColorMatrix4x4, val whiteLuminance: Float) : ValidationResult()
        data class RequiresConfirmation(
            val matrix: ColorMatrix4x4,
            val whiteLuminance: Float,
            val reason: String
        ) : ValidationResult()
        data class Rejected(val reason: String, val clampedFallback: ColorMatrix4x4) : ValidationResult()
    }

    fun evaluate(
        matrix: ColorMatrix4x4,
        params: ColorCalibrationParams,
        expertOverride: Boolean = false
    ): ValidationResult {
        if (params.isStockBypass) {
            return ValidationResult.Safe(ColorMatrix4x4.IDENTITY, 1f)
        }

        if (!matrix.isFinite()) {
            return ValidationResult.Rejected(
                reason = "Matrix contains NaN or Infinity.",
                clampedFallback = ColorMatrix4x4.IDENTITY
            )
        }

        val allZeroUpper = (0 until 3).all { row ->
            (0 until 3).all { col -> abs(matrix[row, col]) < 1e-5f }
        }
        if (allZeroUpper) {
            return ValidationResult.Rejected(
                reason = "All-zero matrix rejected to prevent blackout.",
                clampedFallback = ColorMatrix4x4.IDENTITY
            )
        }

        val (outR, outG, outB) = matrix.transformRgb(1f, 1f, 1f)
        val whiteLum = 0.2126f * outR + 0.7152f * outG + 0.0722f * outB

        if (!expertOverride) {
            if (whiteLum < MIN_SAFE_LUMINANCE ||
                outR < MIN_SAFE_LUMINANCE ||
                outG < MIN_SAFE_LUMINANCE ||
                outB < MIN_SAFE_LUMINANCE
            ) {
                val safeMatrix = clampToSafeFloor(matrix)
                return ValidationResult.Rejected(
                    reason = "Channel luminance below safe floor (< 0.20): " +
                        "R=${fmt(outR)} G=${fmt(outG)} B=${fmt(outB)} Y=${fmt(whiteLum)}. " +
                        "Enable Expert Override to force.",
                    clampedFallback = safeMatrix
                )
            }
        }

        val extremeReason = detectExtremeReason(params, matrix, whiteLum)
        if (extremeReason != null) {
            return ValidationResult.RequiresConfirmation(
                matrix = matrix,
                whiteLuminance = whiteLum,
                reason = extremeReason
            )
        }

        return ValidationResult.Safe(matrix, whiteLum)
    }

    private fun detectExtremeReason(
        params: ColorCalibrationParams,
        matrix: ColorMatrix4x4,
        whiteLum: Float
    ): String? {
        if (params.useRawMatrix) return "Raw 4x4 matrix applied"
        if (!params.lockBlackFloor && (
                abs(params.redOffset) > 0.05f ||
                    abs(params.greenOffset) > 0.05f ||
                    abs(params.blueOffset) > 0.05f
                )
        ) {
            return "Black-floor offset unlocked and shifted"
        }
        if (whiteLum < EXTREME_LUMINANCE_THRESHOLD) {
            return "Very dim white luminance (${fmt(whiteLum)})"
        }
        val maxCross = listOf(
            params.rFromG, params.rFromB,
            params.gFromR, params.gFromB,
            params.bFromR, params.bFromG
        ).maxOfOrNull { abs(it) } ?: 0f
        if (maxCross > EXTREME_MIXER_THRESHOLD) {
            return "Strong cross-channel mixer crosstalk (${fmt(maxCross)})"
        }
        // Check diagonal inversion / extreme negative shifts
        if (matrix[0, 0] < 0f || matrix[1, 1] < 0f || matrix[2, 2] < 0f) {
            return "Negative diagonal channel inversion detected"
        }
        return null
    }

    fun clampToSafeFloor(matrix: ColorMatrix4x4): ColorMatrix4x4 {
        val out = matrix.m.copyOf()
        for (i in out.indices) {
            if (!out[i].isFinite()) out[i] = if (i % 5 == 0) 1f else 0f
        }
        for (row in 0 until 3) {
            val rowSum = out[0 * 4 + row] + out[1 * 4 + row] + out[2 * 4 + row] + out[3 * 4 + row]
            if (rowSum < MIN_SAFE_LUMINANCE) {
                val needed = MIN_SAFE_LUMINANCE - rowSum
                out[row * 4 + row] += needed
            }
        }
        out[15] = 1f
        return ColorMatrix4x4(out)
    }

    data class ClippingReport(
        val maxChannelOutput: Float,
        val minChannelOutput: Float,
        val hasHighlightClipping: Boolean,
        val hasShadowClipping: Boolean
    ) {
        val isClean: Boolean get() = !hasHighlightClipping && !hasShadowClipping
    }

    /**
     * Checks white and the 6 RGB/CMY unit cube corners for gamut / highlight clipping
     * (> 1.0) or negative out-of-gamut underflow (< 0.0).
     */
    fun analyzeClipping(matrix: ColorMatrix4x4, tolerance: Float = 0.01f): ClippingReport {
        val testPoints = listOf(
            Triple(1f, 1f, 1f),
            Triple(1f, 0f, 0f),
            Triple(0f, 1f, 0f),
            Triple(0f, 0f, 1f),
            Triple(0f, 1f, 1f),
            Triple(1f, 0f, 1f),
            Triple(1f, 1f, 0f)
        )
        var maxOut = 0f
        var minOut = 1f
        for ((r, g, b) in testPoints) {
            val (nr, ng, nb) = matrix.transformRgb(r, g, b)
            maxOut = maxOf(maxOut, nr, ng, nb)
            minOut = minOf(minOut, nr, ng, nb)
        }
        return ClippingReport(
            maxChannelOutput = maxOut,
            minChannelOutput = minOut,
            hasHighlightClipping = maxOut > 1f + tolerance,
            hasShadowClipping = minOut < -tolerance
        )
    }

    private fun fmt(v: Float): String = "%.2f".format(v)
}
