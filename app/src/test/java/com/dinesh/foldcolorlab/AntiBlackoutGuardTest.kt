package com.dinesh.foldcolorlab

import com.dinesh.foldcolorlab.color.AntiBlackoutGuard
import com.dinesh.foldcolorlab.color.ColorCalibrationParams
import com.dinesh.foldcolorlab.color.ColorMatrix4x4
import com.dinesh.foldcolorlab.color.ColorMatrixEngine
import com.dinesh.foldcolorlab.color.PayloadMode
import com.dinesh.foldcolorlab.color.SurfaceFlingerPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AntiBlackoutGuardTest {

    @Test
    fun rejectsAllZeroMatrix() {
        val zero = ColorMatrix4x4(FloatArray(16) { 0f })
        val res = AntiBlackoutGuard.evaluate(zero, ColorCalibrationParams())
        assertTrue(res is AntiBlackoutGuard.ValidationResult.Rejected)
    }

    @Test
    fun rejectsNaNMatrix() {
        val arr = ColorMatrix4x4.IDENTITY.m.copyOf()
        arr[0] = Float.NaN
        val res = AntiBlackoutGuard.evaluate(ColorMatrix4x4(arr), ColorCalibrationParams())
        assertTrue(res is AntiBlackoutGuard.ValidationResult.Rejected)
    }

    @Test
    fun rejectsBelowLuminanceFloorWithoutExpertOverride() {
        val dark = ColorMatrixEngine.rgbGainMatrix(0.10f, 0.10f, 0.10f)
        val res = AntiBlackoutGuard.evaluate(dark, ColorCalibrationParams(), expertOverride = false)
        assertTrue(res is AntiBlackoutGuard.ValidationResult.Rejected)

        val overrideRes = AntiBlackoutGuard.evaluate(dark, ColorCalibrationParams(), expertOverride = true)
        assertTrue(overrideRes is AntiBlackoutGuard.ValidationResult.RequiresConfirmation)
    }

    @Test
    fun requiresConfirmationForRawMatrix() {
        val params = ColorCalibrationParams(
            useRawMatrix = true,
            rawMatrix = ColorMatrix4x4.IDENTITY.toFloatList()
        )
        val res = AntiBlackoutGuard.evaluate(ColorMatrix4x4.IDENTITY, params)
        assertTrue(res is AntiBlackoutGuard.ValidationResult.RequiresConfirmation)
    }

    @Test
    fun requiresConfirmationForStrongCrosstalk() {
        val params = ColorCalibrationParams(rFromG = 0.45f)
        val mat = ColorMatrixEngine.compose(params)
        val res = AntiBlackoutGuard.evaluate(mat, params)
        assertTrue(res is AntiBlackoutGuard.ValidationResult.RequiresConfirmation)
    }

    @Test
    fun payloadModesEmit16Or12ColMajorFloats() {
        val mat = ColorMatrix4x4.fromRowMajor(
            floatArrayOf(
                1f, 0f, 0f, 0.1f,
                0f, 2f, 0f, 0.2f,
                0f, 0f, 3f, 0.3f,
                0f, 0f, 0f, 1f
            )
        )
        val m4 = SurfaceFlingerPayload.toPayloadFloats(mat, PayloadMode.MAT4_16_COL_MAJOR)
        assertEquals(16, m4.size)
        assertEquals(0.1f, m4[12], 1e-6f)
        assertEquals(0.2f, m4[13], 1e-6f)
        assertEquals(0.3f, m4[14], 1e-6f)
        assertEquals(1f, m4[15], 1e-6f)

        val m34 = SurfaceFlingerPayload.toPayloadFloats(mat, PayloadMode.MAT3X4_12_COL_MAJOR)
        assertEquals(12, m34.size)
        assertEquals(0.1f, m34[9], 1e-6f)
        assertEquals(0.2f, m34[10], 1e-6f)
        assertEquals(0.3f, m34[11], 1e-6f)
    }

    @Test
    fun buildsBypassAndApplyServiceCallCommands() {
        val bypass = SurfaceFlingerPayload.buildServiceCallCommand(null, PayloadMode.MAT4_16_COL_MAJOR)
        assertEquals("su -c 'service call SurfaceFlinger 1015 i32 0'", bypass)

        val apply = SurfaceFlingerPayload.buildServiceCallCommand(ColorMatrix4x4.IDENTITY, PayloadMode.MAT3X4_12_COL_MAJOR)
        assertTrue(apply.startsWith("su -c 'service call SurfaceFlinger 1015 i32 1 f "))
    }

    @Test
    fun detectsHighlightAndShadowClippingForHighSaturation() {
        val clean = AntiBlackoutGuard.analyzeClipping(ColorMatrix4x4.IDENTITY)
        assertTrue(clean.isClean)

        val clippedMat = ColorMatrixEngine.compose(ColorCalibrationParams(saturation = 1.35f, contrast = 1.05f))
        val report = AntiBlackoutGuard.analyzeClipping(clippedMat)
        assertTrue("Expected highlight clipping", report.hasHighlightClipping)
        assertTrue("Expected shadow underflow", report.hasShadowClipping)
    }
}
