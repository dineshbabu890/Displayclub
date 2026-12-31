package com.dinesh.foldcolorlab

import com.dinesh.foldcolorlab.data.ColorProfile
import com.dinesh.foldcolorlab.data.ProfileJsonCodec
import com.dinesh.foldcolorlab.data.ProfileMigration
import com.dinesh.foldcolorlab.data.StarterPresets
import com.dinesh.foldcolorlab.data.AppPreferences
import com.dinesh.foldcolorlab.data.SamsungSettingsSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileJsonCodecTest {

    @Test
    fun exportAndImportRoundTripPreservesAllPresets() {
        val original = StarterPresets.createAll()
        val json = ProfileJsonCodec.exportProfiles(original)
        val decoded = ProfileJsonCodec.importProfiles(json)
        assertTrue(decoded.isSuccess)
        val list = decoded.getOrThrow()
        assertEquals(original.size, list.size)
        for (i in original.indices) {
            assertEquals(original[i].id, list[i].id)
            assertEquals(original[i].name, list[i].name)
            assertEquals(original[i].category, list[i].category)
            assertEquals(original[i].recommendedVividness, list[i].recommendedVividness)
            assertEquals(original[i].target, list[i].target)
            assertEquals(original[i].params, list[i].params)
        }
        val names = list.map { it.name }.toSet()
        assertTrue(names.contains("Pure Reference"))
        assertTrue(names.contains("Reference Natural v2"))
        assertTrue(names.contains("RealVivid v2"))
        assertTrue(names.contains("Soft Neutral v2"))
        assertTrue(names.contains("Natural Vivid v2"))
    }

    @Test
    fun preferencesRoundTripPreservesSamsungBaselineSnapshot() {
        val prefs = AppPreferences(
            samsungBaseline = SamsungSettingsSnapshot(
                screenMode = 3,
                screenModeAutomatic = 0,
                vividnessIntensity = 1,
                vividnessKeyUsed = "vividness_intensity",
                tempCustom = 1,
                tempRed = 2,
                tempGreen = -1,
                tempBlue = 0
            )
        )
        val decoded = ProfileJsonCodec.decodePreferences(ProfileJsonCodec.encodePreferences(prefs)).getOrThrow()
        assertEquals(prefs, decoded)
    }

    @Test
    fun rejectsEmptyJson() {
        val res = ProfileJsonCodec.importProfiles("   ")
        assertTrue(res.isFailure)
    }

    @Test
    fun rejectsUnsupportedSchemaVersion() {
        val bad = """{"schemaVersion": 99, "profiles": []}"""
        val res = ProfileJsonCodec.importProfiles(bad)
        assertTrue(res.isFailure)
    }
    @Test
    fun presetMigrationPreservesModifiedExistingProfilesAndAddsOnlyMissingPresets() {
        val starter = StarterPresets.createAll()
        val originalPreset = starter.first { it.id == StarterPresets.ID_NATURAL_VIVID }
        val editedPreset = originalPreset.copy(
            name = "My Natural Vivid",
            isFavorite = false,
            params = originalPreset.params.copy(saturation = 0.91f)
        )
        val custom = ColorProfile(name = "My Custom Profile", isPreset = false)
        val existing = listOf(editedPreset, custom)

        val merged = ProfileMigration.mergePreservingExisting(existing, starter)

        assertEquals("Edited preset name must survive migration", "My Natural Vivid",
            merged.first { it.id == editedPreset.id }.name)
        assertEquals("Edited preset parameters must survive migration", 0.91f,
            merged.first { it.id == editedPreset.id }.params.saturation, 1e-6f)
        assertTrue("Custom profile must survive migration", merged.any { it.id == custom.id })
        assertTrue("Missing starter presets must be added", starter.all { preset -> merged.any { it.id == preset.id } })
        assertEquals("No duplicate profile IDs after migration", merged.size, merged.map { it.id }.toSet().size)
    }

}
