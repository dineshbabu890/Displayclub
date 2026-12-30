package com.dinesh.foldcolorlab

import com.dinesh.foldcolorlab.data.ProfileJsonCodec
import com.dinesh.foldcolorlab.data.StarterPresets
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
            assertEquals(original[i].target, list[i].target)
            assertEquals(original[i].params, list[i].params)
        }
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
}
