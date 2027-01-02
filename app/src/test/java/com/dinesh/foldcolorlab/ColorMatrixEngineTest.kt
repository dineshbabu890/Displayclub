package com.dinesh.foldcolorlab

import com.dinesh.foldcolorlab.color.ColorCalibrationParams
import com.dinesh.foldcolorlab.color.ColorMatrix4x4
import com.dinesh.foldcolorlab.color.ColorMatrixEngine
import com.dinesh.foldcolorlab.color.LuminanceMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorMatrixEngineTest {

    @Test
    fun defaultParamsProduceExactIdentity() {
        val matrix = ColorMatrixEngine.compose(ColorCalibrationParams())
        assertMatrixEquals(ColorMatrix4x4.IDENTITY, matrix, 1e-6f)
    }

    @Test
    fun d65TemperatureIsExactIdentity() {
        val (r, g, b) = ColorMatrixEngine.temperatureGains(6500f, coolAmplification = 2.5f)
        assertEquals(1f, r, 1e-6f)
        assertEquals(1f, g, 1e-6f)
        assertEquals(1f, b, 1e-6f)

        val tempMat = ColorMatrixEngine.temperatureMatrix(6500f, 2.5f)
        assertMatrixEquals(ColorMatrix4x4.IDENTITY, tempMat, 1e-6f)
    }

    @Test
    fun coolTemperatureAmplifiesCleanBlueDeviation() {
        val (r1, g1, b1) = ColorMatrixEngine.temperatureGains(8500f, coolAmplification = 1.0f)
        val (r2, g2, b2) = ColorMatrixEngine.temperatureGains(8500f, coolAmplification = 2.5f)
        // Blue stays normalized at 1.0 while amplified cool pulls R/G lower for crisp cool white
        assertEquals(1f, b1, 1e-4f)
        assertEquals(1f, b2, 1e-4f)
        assertTrue("Expected amplified cool R ($r2) < unamplified R ($r1)", r2 < r1)
        assertTrue("Expected amplified cool G ($g2) <= unamplified G ($g1)", g2 <= g1)
    }

    @Test
    fun warmTemperatureReducesBlueBelowRed() {
        val (r, g, b) = ColorMatrixEngine.temperatureGains(3500f)
        assertEquals(1f, r, 1e-4f)
        assertTrue(g < r)
        assertTrue(b < g)
    }

    @Test
    fun blackFloorLockPreservesPureBlackEvenWithContrastAndOffsets() {
        val params = ColorCalibrationParams(
            colorTemperatureK = 5000f,
            redGain = 1.1f,
            greenGain = 0.95f,
            blueGain = 0.9f,
            rFromG = 0.05f,
            saturation = 1.3f,
            contrast = 1.25f,
            lockBlackFloor = true,
            redOffset = 0.15f,
            greenOffset = 0.15f,
            blueOffset = 0.15f
        )
        val matrix = ColorMatrixEngine.compose(params)
        val (outR, outG, outB) = matrix.transformRgb(0f, 0f, 0f)
        assertEquals(0f, outR, 1e-6f)
        assertEquals(0f, outG, 1e-6f)
        assertEquals(0f, outB, 1e-6f)
    }

    @Test
    fun unlockedBlackFloorShiftsBlack() {
        val params = ColorCalibrationParams(
            lockBlackFloor = false,
            redOffset = 0.05f,
            greenOffset = 0.02f,
            blueOffset = 0.0f
        )
        val matrix = ColorMatrixEngine.compose(params)
        val (outR, outG, outB) = matrix.transformRgb(0f, 0f, 0f)
        assertEquals(0.05f, outR, 1e-6f)
        assertEquals(0.02f, outG, 1e-6f)
        assertEquals(0f, outB, 1e-6f)
    }

    @Test
    fun saturationModesAtZeroProduceMatchingGrayscaleWeights() {
        val rec = ColorMatrixEngine.saturationMatrix(0f, LuminanceMode.REC_709)
        val (rr, rg, rb) = rec.transformRgb(1f, 0f, 0f)
        assertEquals(0.2126f, rr, 1e-5f)
        assertEquals(0.2126f, rg, 1e-5f)
        assertEquals(0.2126f, rb, 1e-5f)

        val eq = ColorMatrixEngine.saturationMatrix(0f, LuminanceMode.EQUAL)
        val (er, eg, eb) = eq.transformRgb(1f, 0f, 0f)
        assertEquals(1f / 3f, er, 1e-5f)
        assertEquals(1f / 3f, eg, 1e-5f)
        assertEquals(1f / 3f, eb, 1e-5f)
    }

    @Test
    fun matrixMultiplicationOrderAppliesGainBeforeMixer() {
        val params = ColorCalibrationParams(
            redGain = 0.5f,
            greenGain = 1.0f,
            blueGain = 1.0f,
            gFromR = 0.4f
        )
        val matrix = ColorMatrixEngine.compose(params)
        // Input (1, 0, 0) -> after gain (0.5, 0, 0) -> after mixer (0.5, 0.2, 0)
        val (r, g, b) = matrix.transformRgb(1f, 0f, 0f)
        assertEquals(0.5f, r, 1e-5f)
        assertEquals(0.2f, g, 1e-5f)
        assertEquals(0f, b, 1e-5f)
    }

    @Test
    fun coolTemperatureIsMonotonicAndMagentaFree() {
        var prevR = 1f
        var prevG = 1f
        for (k in 6500..10000 step 100) {
            val (r, g, b) = ColorMatrixEngine.temperatureGains(k.toFloat(), coolAmplification = 2.5f)
            assertEquals("Blue must stay normalized at ${k}K", 1f, b, 1e-6f)
            assertTrue("Green dipped below red (magenta tint) at ${k}K: R=$r G=$g", g >= r - 1e-6f)
            assertTrue("Red not monotonic at ${k}K: $r > $prevR", r <= prevR + 1e-6f)
            assertTrue("Green not monotonic at ${k}K: $g > $prevG", g <= prevG + 1e-6f)
            prevR = r
            prevG = g
        }
    }

    @Test
    fun neutralReferencePresetsHaveNoRoseTintAndPreserveBlack() {
        val exactNeutralIds = setOf(
            com.dinesh.foldcolorlab.data.StarterPresets.ID_ULTRA_REALISTIC,
            com.dinesh.foldcolorlab.data.StarterPresets.ID_V2_REFERENCE_NATURAL,
            com.dinesh.foldcolorlab.data.StarterPresets.ID_REAL_VIVID,
            com.dinesh.foldcolorlab.data.StarterPresets.ID_NATURAL_VIVID,
            com.dinesh.foldcolorlab.data.StarterPresets.ID_APPLE_NATURAL_PREMIUM,
            com.dinesh.foldcolorlab.data.StarterPresets.ID_PHOTO_PRO
        )
        val presets = com.dinesh.foldcolorlab.data.StarterPresets.createAll().filter { it.id in exactNeutralIds }
        assertEquals(6, presets.size)
        for (preset in presets) {
            val mat = ColorMatrixEngine.compose(preset.params)
            val (br, bg, bb) = mat.transformRgb(0f, 0f, 0f)
            assertEquals("${preset.name} lifted black R", 0f, br, 1e-6f)
            assertEquals("${preset.name} lifted black G", 0f, bg, 1e-6f)
            assertEquals("${preset.name} lifted black B", 0f, bb, 1e-6f)

            val (wr, wg, wb) = mat.transformRgb(1f, 1f, 1f)
            assertEquals("${preset.name} white R != 1.0", 1f, wr, 1e-4f)
            assertEquals("${preset.name} white G != 1.0", 1f, wg, 1e-4f)
            assertEquals("${preset.name} white B != 1.0", 1f, wb, 1e-4f)
            assertEquals("${preset.name} luminance mode must be Rec.709", LuminanceMode.REC_709, preset.params.luminanceMode)
        }
    }

    private fun assertMatrixEquals(expected: ColorMatrix4x4, actual: ColorMatrix4x4, delta: Float) {
        for (i in 0 until 16) {
            assertEquals("Mismatch at index $i", expected.m[i], actual.m[i], delta)
        }
    }

    @Test
    fun contrastModesHaveExplicitBlackFloorSemantics() {
        val locked = ColorMatrixEngine.contrastMatrix(1.2f, lockBlackFloor = true)
        val unlocked = ColorMatrixEngine.contrastMatrix(1.2f, lockBlackFloor = false)
        assertEquals(0f, locked.transformRgb(0f, 0f, 0f).first, 1e-6f)
        assertEquals(0f, locked.transformRgb(0f, 0f, 0f).second, 1e-6f)
        assertEquals(0f, locked.transformRgb(0f, 0f, 0f).third, 1e-6f)
        assertEquals(-0.1f, unlocked.transformRgb(0f, 0f, 0f).first, 1e-6f)
        assertEquals(0.5f, unlocked.transformRgb(0.5f, 0.5f, 0.5f).first, 1e-6f)
    }

    @Test
    fun naturalStepPresetsAreSafeNeutralAndTargetNaturalMode() {
        val stepIds = listOf(
            com.dinesh.foldcolorlab.data.StarterPresets.ID_NATURAL_STEP_0,
            com.dinesh.foldcolorlab.data.StarterPresets.ID_NATURAL_STEP_1,
            com.dinesh.foldcolorlab.data.StarterPresets.ID_NATURAL_STEP_2
        )
        val presets = com.dinesh.foldcolorlab.data.StarterPresets.createAll().filter { it.id in stepIds }
        assertEquals(3, presets.size)

        for (preset in presets) {
            assertEquals("${preset.name} must target Natural mode (3)", 3, preset.recommendedScreenMode)
            assertEquals("${preset.name} must set Vividness 0", 0, preset.recommendedVividness)
            assertEquals("${preset.name} must use Rec.709", LuminanceMode.REC_709, preset.params.luminanceMode)
            assertTrue("${preset.name} must lock black floor", preset.params.lockBlackFloor)

            val mat = ColorMatrixEngine.compose(preset.params)
            val (br, bg, bb) = mat.transformRgb(0f, 0f, 0f)
            assertEquals("${preset.name} black R", 0f, br, 1e-6f)
            assertEquals("${preset.name} black G", 0f, bg, 1e-6f)
            assertEquals("${preset.name} black B", 0f, bb, 1e-6f)

            val (wr, wg, wb) = mat.transformRgb(1f, 1f, 1f)
            assertEquals("${preset.name} white R", 1f, wr, 1e-4f)
            assertEquals("${preset.name} white G", 1f, wg, 1e-4f)
            assertEquals("${preset.name} white B", 1f, wb, 1e-4f)

            val validation = com.dinesh.foldcolorlab.color.AntiBlackoutGuard.evaluate(
                matrix = mat,
                params = preset.params,
                expertOverride = false
            )
            assertTrue(
                "${preset.name} must be Safe without confirmation, got $validation",
                validation is com.dinesh.foldcolorlab.color.AntiBlackoutGuard.ValidationResult.Safe
            )
        }
    }

}
