package com.dinesh.foldcolorlab.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Offline-first JSON repository stored inside app-private filesDir.
 */
class ProfileRepository(context: Context) {

    private val profilesFile = File(context.filesDir, "profiles_v1.json")
    private val prefsFile = File(context.filesDir, "preferences_v1.json")

    suspend fun loadProfiles(): List<ColorProfile> = withContext(Dispatchers.IO) {
        val seeded = StarterPresets.createAll()
        val seededById = seeded.associateBy { it.id }
        val prefs = loadPreferences()
        if (!profilesFile.exists()) {
            saveProfilesSync(seeded)
            savePreferencesBlocking(prefs.copy(presetsRevision = StarterPresets.CURRENT_REVISION))
            return@withContext seeded
        }
        val raw = runCatching { profilesFile.readText() }.getOrNull().orEmpty()
        val existing = ProfileJsonCodec.decodeProfileList(raw).getOrElse {
            saveProfilesSync(seeded)
            savePreferencesBlocking(prefs.copy(presetsRevision = StarterPresets.CURRENT_REVISION))
            return@withContext seeded
        }

        val needsRevisionRefresh = prefs.presetsRevision < StarterPresets.CURRENT_REVISION
        val existingIds = existing.map { it.id }.toSet()
        val newPresets = seeded.filterNot { it.id in existingIds }

        val updatedExisting = if (needsRevisionRefresh) {
            existing.map { current ->
                val fresh = seededById[current.id]
                if (fresh != null && current.isPreset) {
                    fresh.copy(isFavorite = current.isFavorite, target = current.target)
                } else {
                    current
                }
            }
        } else {
            existing
        }

        if (needsRevisionRefresh || newPresets.isNotEmpty()) {
            val merged = newPresets + updatedExisting
            saveProfilesSync(merged)
            if (needsRevisionRefresh) {
                savePreferencesBlocking(prefs.copy(presetsRevision = StarterPresets.CURRENT_REVISION))
            }
            merged
        } else {
            existing
        }
    }

    suspend fun saveProfiles(profiles: List<ColorProfile>) = withContext(Dispatchers.IO) {
        saveProfilesSync(profiles)
    }

    private fun saveProfilesSync(profiles: List<ColorProfile>) {
        val tmp = File(profilesFile.parentFile, "${profilesFile.name}.tmp")
        tmp.writeText(ProfileJsonCodec.encodeProfileList(profiles))
        if (!tmp.renameTo(profilesFile)) {
            profilesFile.writeText(tmp.readText())
            tmp.delete()
        }
    }

    suspend fun loadPreferences(): AppPreferences = withContext(Dispatchers.IO) {
        if (!prefsFile.exists()) return@withContext AppPreferences()
        val raw = runCatching { prefsFile.readText() }.getOrNull().orEmpty()
        ProfileJsonCodec.decodePreferences(raw).getOrDefault(AppPreferences())
    }

    suspend fun savePreferences(prefs: AppPreferences) = withContext(Dispatchers.IO) {
        val tmp = File(prefsFile.parentFile, "${prefsFile.name}.tmp")
        tmp.writeText(ProfileJsonCodec.encodePreferences(prefs))
        if (!tmp.renameTo(prefsFile)) {
            prefsFile.writeText(tmp.readText())
            tmp.delete()
        }
    }

    fun loadProfilesBlocking(): List<ColorProfile> {
        if (!profilesFile.exists()) return StarterPresets.createAll()
        val raw = runCatching { profilesFile.readText() }.getOrNull().orEmpty()
        return ProfileJsonCodec.decodeProfileList(raw).getOrDefault(StarterPresets.createAll())
    }

    fun loadPreferencesBlocking(): AppPreferences {
        if (!prefsFile.exists()) return AppPreferences()
        val raw = runCatching { prefsFile.readText() }.getOrNull().orEmpty()
        return ProfileJsonCodec.decodePreferences(raw).getOrDefault(AppPreferences())
    }

    fun savePreferencesBlocking(prefs: AppPreferences) {
        prefsFile.writeText(ProfileJsonCodec.encodePreferences(prefs))
    }
}
