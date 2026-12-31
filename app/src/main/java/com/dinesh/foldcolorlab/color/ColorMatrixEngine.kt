package com.dinesh.foldcolorlab.color

import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow

/**
 * Single-pass atomic compositor color matrix generator.
 * Composition order (column vector v_out = M * v_in):
 *   M_final = M_offset * M_contrast * M_sat * M_mixer * M_rgbGain * M_temp
 */
object ColorMatrixEngine {

    const val D65_KELVIN = 6500f
    const val MIN_KELVIN = 1000f
    const val MAX_KELVIN = 10000f

    fun compose(params: ColorCalibrationParams): ColorMatrix4x4 {
        if (params.isStockBypass) return ColorMatrix4x4.IDENTITY
        if (params.useRawMatrix && params.rawMatrix != null && params.rawMatrix.size == 16) {
            return ColorMatrix4x4.fromListOrIdentity(params.rawMatrix)
        }

        val mTemp = temperatureMatrix(params.colorTemperatureK, params.coolAmplification)
        val mGain = rgbGainMatrix(params.redGain, params.greenGain, params.blueGain)
        val mMixer = crossChannelMixerMatrix(
            rFromG = params.rFromG,
            rFromB = params.rFromB,
            gFromR = params.gFromR,
            gFromB = params.gFromB,
            bFromR = params.bFromR,
            bFromG = params.bFromG
        )
        val mSat = saturationMatrix(params.saturation, params.luminanceMode)
        val mContrast = contrastMatrix(params.contrast, params.lockBlackFloor)
        val mOffset = if (params.lockBlackFloor) {
            ColorMatrix4x4.IDENTITY
        } else {
            offsetMatrix(params.redOffset, params.greenOffset, params.blueOffset)
        }

        return mOffset
            .multiply(mContrast)
            .multiply(mSat)
            .multiply(mMixer)
            .multiply(mGain)
            .multiply(mTemp)
    }

    /**
     * Color temperature white-balance gains normalized so D65 (6500 K) is exact (1, 1, 1).
     *
     * Warm side (<= 6500 K): Tanner Helland blackbody approximation normalized at 6500 K.
     * Cool side (> 6500 K): Smooth monotonic curve anchored to D65 with NO piecewise kink at
     * 6600 K, guaranteeing R <= G <= B == 1.0 so cool whites stay clean blue with zero magenta tint.
     */
    fun temperatureGains(kelvin: Float, coolAmplification: Float = 2.5f): Triple<Float, Float, Float> {
        val clamped = kelvin.coerceIn(MIN_KELVIN, MAX_KELVIN)
        if (clamped == D65_KELVIN) return Triple(1f, 1f, 1f)

        if (clamped > D65_KELVIN) {
            // Smooth normalized fraction 0..1 across 6500K..10000K (sub-linear so small steps feel gentle)
            val t = ((clamped - D65_KELVIN) / (MAX_KELVIN - D65_KELVIN)).coerceIn(0f, 1f)
            val amp = coolAmplification.coerceIn(1f, 3.5f)
            // Anchor monotonic Planckian-like cool shift: at 10000K, red drops ~0.18*amp*0.55 and green ~0.09*amp*0.55
            val redDrop = (0.14f * t * amp).coerceIn(0f, 0.45f)
            val greenDrop = (0.065f * t * amp).coerceIn(0f, 0.28f)
            val r = (1f - redDrop).coerceIn(0.20f, 1f)
            val g = (1f - greenDrop).coerceIn(r, 1f)
            return Triple(r, g, 1f)
        }

        val (rawR, rawG, rawB) = tannerHellandRgb(clamped)
        val (d65R, d65G, d65B) = tannerHellandRgb(D65_KELVIN)

        val r = rawR / d65R
        val g = rawG / d65G
        val b = rawB / d65B

        val maxChannel = max(r, max(g, b)).coerceAtLeast(0.0001f)
        return Triple(r / maxChannel, g / maxChannel, b / maxChannel)
    }

    private fun tannerHellandRgb(kelvin: Float): Triple<Float, Float, Float> {
        val temp = kelvin / 100.0

        val r = if (temp <= 66.0) {
            255.0
        } else {
            (329.698727446 * (temp - 60.0).pow(-0.1332047592)).coerceIn(0.0, 255.0)
        }

        val g = if (temp <= 66.0) {
            (99.4708025861 * ln(temp) - 161.1195681661).coerceIn(0.0, 255.0)
        } else {
            (288.1221695283 * (temp - 60.0).pow(-0.0755148492)).coerceIn(0.0, 255.0)
        }

        val b = when {
            temp >= 66.0 -> 255.0
            temp <= 19.0 -> 0.0
            else -> (138.5177312231 * ln(temp - 10.0) - 305.0447927307).coerceIn(0.0, 255.0)
        }

        return Triple((r / 255.0).toFloat(), (g / 255.0).toFloat(), (b / 255.0).toFloat())
    }

    fun temperatureMatrix(kelvin: Float, coolAmplification: Float = 2.5f): ColorMatrix4x4 {
        val (r, g, b) = temperatureGains(kelvin, coolAmplification)
        return rgbGainMatrix(r, g, b)
    }

    fun rgbGainMatrix(r: Float, g: Float, b: Float): ColorMatrix4x4 =
        ColorMatrix4x4.fromRowMajor(
            floatArrayOf(
                r, 0f, 0f, 0f,
                0f, g, 0f, 0f,
                0f, 0f, b, 0f,
                0f, 0f, 0f, 1f
            )
        )

    fun crossChannelMixerMatrix(
        rFromG: Float = 0f,
        rFromB: Float = 0f,
        gFromR: Float = 0f,
        gFromB: Float = 0f,
        bFromR: Float = 0f,
        bFromG: Float = 0f
    ): ColorMatrix4x4 = ColorMatrix4x4.fromRowMajor(
        floatArrayOf(
            1f, rFromG, rFromB, 0f,
            gFromR, 1f, gFromB, 0f,
            bFromR, bFromG, 1f, 0f,
            0f, 0f, 0f, 1f
        )
    )

    fun saturationMatrix(saturation: Float, mode: LuminanceMode): ColorMatrix4x4 {
        val s = saturation.coerceIn(0f, 2f)
        if (s == 1f) return ColorMatrix4x4.IDENTITY
        val inv = 1f - s
        val lr = inv * mode.r
        val lg = inv * mode.g
        val lb = inv * mode.b

        return ColorMatrix4x4.fromRowMajor(
            floatArrayOf(
                lr + s, lg, lb, 0f,
                lr, lg + s, lb, 0f,
                lr, lg, lb + s, 0f,
                0f, 0f, 0f, 1f
            )
        )
    }

    /**
     * When [lockBlackFloor] is true, uses zero-pivot scaling so pure #000000 stays strictly (0,0,0).
     * When unlocked, pivots around midpoint 0.5.
     */
    fun contrastMatrix(contrast: Float, lockBlackFloor: Boolean): ColorMatrix4x4 {
        val c = contrast.coerceIn(0.25f, 2f)
        if (c == 1f) return ColorMatrix4x4.IDENTITY
        val shift = if (lockBlackFloor) 0f else 0.5f * (1f - c)
        return ColorMatrix4x4.fromRowMajor(
            floatArrayOf(
                c, 0f, 0f, shift,
                0f, c, 0f, shift,
                0f, 0f, c, shift,
                0f, 0f, 0f, 1f
            )
        )
    }

    fun offsetMatrix(redOffset: Float, greenOffset: Float, blueOffset: Float): ColorMatrix4x4 =
        ColorMatrix4x4.fromRowMajor(
            floatArrayOf(
                1f, 0f, 0f, redOffset,
                0f, 1f, 0f, greenOffset,
                0f, 0f, 1f, blueOffset,
                0f, 0f, 0f, 1f
            )
        )

    /** Gentle 10% warm shift used for the 2-second MAT4 vs MAT3X4 format self-test. */
    val SELF_TEST_WARM_MATRIX: ColorMatrix4x4 = rgbGainMatrix(1.0f, 0.94f, 0.86f)
}
