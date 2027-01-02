package com.dinesh.foldcolorlab

import com.dinesh.foldcolorlab.color.ColorCalibrationParams
import com.dinesh.foldcolorlab.root.HardwarePassport
import com.dinesh.foldcolorlab.root.SamsungDisplaySettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HardwarePassportTest {

    @Test
    fun noConflictsOnCleanVividBaseline() {
        val samsung = SamsungDisplaySettings(
            screenMode = 4,
            vividnessIntensity = 1,
            tempRed = 0,
            tempGreen = 0,
            tempBlue = 0,
            extraDimActive = 0
        )
        val conflicts = HardwarePassport.detectConflicts(
            samsung = samsung,
            params = ColorCalibrationParams(saturation = 0.96f),
            cmdColorDisplayEnabled = false
        )
        assertTrue(conflicts.isEmpty())
    }

    @Test
    fun detectsCompetingLayersAndExtraDim() {
        val samsung = SamsungDisplaySettings(
            screenMode = 3,
            vividnessIntensity = 1,
            tempRed = 2,
            tempGreen = 0,
            tempBlue = -1,
            extraDimActive = 1,
            extraDimLevel = 20
        )
        val conflicts = HardwarePassport.detectConflicts(
            samsung = samsung,
            params = ColorCalibrationParams(saturation = 0.96f),
            cmdColorDisplayEnabled = true
        )
        assertEquals(4, conflicts.size)
    }

    @Test
    fun stockBypassSuppressesMatrixOverlapWarnings() {
        val samsung = SamsungDisplaySettings(
            screenMode = 4,
            tempRed = 2,
            extraDimActive = 0
        )
        val conflicts = HardwarePassport.detectConflicts(
            samsung = samsung,
            params = ColorCalibrationParams(isStockBypass = true),
            cmdColorDisplayEnabled = true
        )
        assertTrue(conflicts.isEmpty())
    }

    @Test
    fun validatesPerAppPackageNamesStrictly() {
        assertTrue(com.dinesh.foldcolorlab.root.SamsungSettingsBackend.isValidPackageName("com.google.android.youtube"))
        assertTrue(com.dinesh.foldcolorlab.root.SamsungSettingsBackend.isValidPackageName("com.sec.android.gallery3d"))
        assertTrue(!com.dinesh.foldcolorlab.root.SamsungSettingsBackend.isValidPackageName("com.foo; rm -rf /"))
        assertTrue(!com.dinesh.foldcolorlab.root.SamsungSettingsBackend.isValidPackageName("invalid"))
        assertTrue(!com.dinesh.foldcolorlab.root.SamsungSettingsBackend.isValidPackageName(""))
    }
}
