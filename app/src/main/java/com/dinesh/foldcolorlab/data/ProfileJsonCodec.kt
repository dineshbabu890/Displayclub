package com.dinesh.foldcolorlab.data

import kotlinx.serialization.json.Json

/**
 * Versioned JSON codec for portable profile import/export.
 */
object ProfileJsonCodec {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = false
    }

    fun exportProfiles(profiles: List<ColorProfile>, deviceHint: String = "SM-F971B"): String {
        val bundle = ProfileExportBundle(
            schemaVersion = ProfileExportBundle.CURRENT_SCHEMA_VERSION,
            deviceHint = deviceHint,
            profiles = profiles
        )
        return json.encodeToString(ProfileExportBundle.serializer(), bundle)
    }

    fun importProfiles(rawJson: String): Result<List<ColorProfile>> = runCatching {
        val trimmed = rawJson.trim()
        require(trimmed.isNotEmpty()) { "JSON input is empty." }
        val bundle = json.decodeFromString(ProfileExportBundle.serializer(), trimmed)
        require(bundle.schemaVersion in 1..ProfileExportBundle.CURRENT_SCHEMA_VERSION) {
            "Unsupported schema version: ${bundle.schemaVersion}"
        }
        require(bundle.profiles.isNotEmpty()) { "Export bundle contains no profiles." }
        bundle.profiles.map { profile ->
            require(profile.name.isNotBlank()) { "Profile name cannot be blank." }
            profile
        }
    }

    fun encodePreferences(prefs: AppPreferences): String =
        json.encodeToString(AppPreferences.serializer(), prefs)

    fun decodePreferences(rawJson: String): Result<AppPreferences> = runCatching {
        json.decodeFromString(AppPreferences.serializer(), rawJson)
    }

    fun encodeProfileList(profiles: List<ColorProfile>): String =
        exportProfiles(profiles)

    fun decodeProfileList(rawJson: String): Result<List<ColorProfile>> =
        importProfiles(rawJson)
}
