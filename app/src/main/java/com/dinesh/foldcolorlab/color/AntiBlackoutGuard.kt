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
    const val CLIPPING_CONFIRMATION_THRESHOLD = 0.05f
    const val SEVERE_GAMUT_EXCURSION_THRESHOLD = 0.15f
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
                val safeMatrix = createVerifiedSafeFallback(matrix)
                return ValidationResult.Rejected(
                    reason = "Channel luminance below safe floor (< 0.20): " +
                        "R=${fmt(outR)} G=${fmt(outG)} B=${fmt(outB)} Y=${fmt(whiteLum)}. " +
                        "A verified safe fallback is used; enable Expert Override only when intentional.",
                    clampedFallback = safeMatrix
                )
            }
        }

        // Gamut clipping is part of the safety decision, not merely a UI diagnostic.
        // A user can still preview a clipped transform, but it must use the same
        // confirmation/revert path as other extreme transformations.
        val clipping = analyzeClipping(matrix)
        if (clipping.isSevere) {
            val reason = "Severe colour-gamut excursion detected " +
                "(overflow=${fmt(clipping.maxOverflow)}, underflow=${fmt(clipping.maxUnderflow)}, " +
                "black shift=${fmt(clipping.blackLevelShift)})."
            if (!expertOverride) {
                return ValidationResult.Rejected(
                    reason = "$reason Matrix was not applied. Reduce the adjustment or enable Expert Override.",
                    clampedFallback = ColorMatrix4x4.IDENTITY
                )
            }
            return ValidationResult.RequiresConfirmation(
                matrix = matrix,
                whiteLuminance = whiteLum,
                reason = "$reason Expert Override is enabled; confirm within the safety countdown to keep it."
            )
        }
        if (clipping.requiresConfirmation) {
            val clippingReason = buildString {
                append("Colour gamut / black-floor excursion detected")
                if (clipping.hasHighlightClipping) append(" (highlights exceed 1.0)")
                if (clipping.hasShadowClipping) append(" (negative channel output)")
                if (clipping.hasBlackLevelShift) append(" (black is shifted away from zero)")
                append(". Confirm only if this look is intentional.")
            }
            return ValidationResult.RequiresConfirmation(matrix, whiteLum, clippingReason)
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

    /** Clamp a dark transform, then verify the result; use identity if clamping
     * would introduce out-of-gamut values or a shifted black floor. */
    private fun createVerifiedSafeFallback(matrix: ColorMatrix4x4): ColorMatrix4x4 {
        val candidate = clampToSafeFloor(matrix)
        val (r, g, b) = candidate.transformRgb(1f, 1f, 1f)
        val candidateClip = analyzeClipping(candidate)
        val channelsAboveFloor = r >= MIN_SAFE_LUMINANCE &&
            g >= MIN_SAFE_LUMINANCE && b >= MIN_SAFE_LUMINANCE
        return if (candidate.isFinite() && channelsAboveFloor && candidateClip.isClean) {
            candidate
        } else {
            ColorMatrix4x4.IDENTITY
        }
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
        val hasShadowClipping: Boolean,
        val maxOverflow: Float = (maxChannelOutput - 1f).coerceAtLeast(0f),
        val maxUnderflow: Float = (-minChannelOutput).coerceAtLeast(0f),
        val blackLevelShift: Float = 0f
    ) {
        val hasBlackLevelShift: Boolean
            get() = blackLevelShift > 0.01f
        val isClean: Boolean
            get() = !hasHighlightClipping && !hasShadowClipping && !hasBlackLevelShift
        val requiresConfirmation: Boolean
            get() = maxOverflow >= CLIPPING_CONFIRMATION_THRESHOLD ||
                maxUnderflow >= CLIPPING_CONFIRMATION_THRESHOLD ||
                blackLevelShift >= CLIPPING_CONFIRMATION_THRESHOLD
        val isSevere: Boolean
            get() = maxOverflow >= SEVERE_GAMUT_EXCURSION_THRESHOLD ||
                maxUnderflow >= SEVERE_GAMUT_EXCURSION_THRESHOLD ||
                blackLevelShift >= SEVERE_GAMUT_EXCURSION_THRESHOLD
    }

    /**
     * Checks all 8 vertices of the RGB unit cube (black, white, RGB and CMY)
     * for gamut / highlight clipping (> 1.0), negative underflow (< 0.0),
     * and non-zero black output. For an affine matrix, channel extrema occur
     * at the vertices of the input cube.
     */
    fun analyzeClipping(matrix: ColorMatrix4x4, tolerance: Float = 0.01f): ClippingReport {
        val testPoints = listOf(
            Triple(0f, 0f, 0f), // include black to catch positive/negative offsets
            Triple(1f, 1f, 1f),
            Triple(1f, 0f, 0f),
            Triple(0f, 1f, 0f),
            Triple(0f, 0f, 1f),
            Triple(0f, 1f, 1f),
            Triple(1f, 0f, 1f),
            Triple(1f, 1f, 0f)
        )
        var maxOut = Float.NEGATIVE_INFINITY
        var minOut = Float.POSITIVE_INFINITY
        val black = matrix.transformRgb(0f, 0f, 0f)
        for ((r, g, b) in testPoints) {
            val (nr, ng, nb) = matrix.transformRgb(r, g, b)
            maxOut = maxOf(maxOut, nr, ng, nb)
            minOut = minOf(minOut, nr, ng, nb)
        }
        val blackShift = maxOf(kotlin.math.abs(black.first), kotlin.math.abs(black.second), kotlin.math.abs(black.third))
        val overflow = (maxOut - 1f).coerceAtLeast(0f)
        val underflow = (-minOut).coerceAtLeast(0f)
        return ClippingReport(
            maxChannelOutput = maxOut,
            minChannelOutput = minOut,
            hasHighlightClipping = overflow > tolerance,
            hasShadowClipping = underflow > tolerance,
            maxOverflow = overflow,
            maxUnderflow = underflow,
            blackLevelShift = blackShift
        )
    }

    private fun fmt(v: Float): String = "%.2f".format(v)
}
