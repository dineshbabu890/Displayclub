package com.dinesh.foldcolorlab.root

import com.dinesh.foldcolorlab.data.SamsungSettingsSnapshot

/**
 * Secondary backend for Samsung One UI 9 display system keys.
 * Verified on SM-F971B: primary vividness key is `vividness_intensity` (fallback probes
 * `sec_display_vividness` for older One UI builds).
 */
data class SamsungDisplaySettings(
    val screenMode: Int? = null,
    val screenModeAutomatic: Int? = null,
    val vividnessIntensity: Int? = null,
    val vividnessKeyUsed: String = "vividness_intensity",
    val tempCustom: Int? = null,
    val tempRed: Int? = null,
    val tempGreen: Int? = null,
    val tempBlue: Int? = null,
    val extraDimActive: Int? = null,
    val extraDimLevel: Int? = null
)

data class SamsungBaselineRestoreResult(
    val attempted: Int,
    val succeeded: Int
) {
    val failed: Int get() = attempted - succeeded
    val complete: Boolean get() = attempted > 0 && failed == 0
}

class SamsungSettingsBackend(private val rootController: RootController) {

    suspend fun readCurrent(): SamsungDisplaySettings {
        val screenMode = getIntSetting("system", "screen_mode_setting")
        val screenModeAuto = getIntSetting("system", "screen_mode_automatic_setting")
        val primaryVivid = getIntSetting("system", "vividness_intensity")
        val (vivid, vividKey) = if (primaryVivid != null) {
            primaryVivid to "vividness_intensity"
        } else {
            getIntSetting("system", "sec_display_vividness") to "sec_display_vividness"
        }
        return SamsungDisplaySettings(
            screenMode = screenMode,
            screenModeAutomatic = screenModeAuto,
            vividnessIntensity = vivid,
            vividnessKeyUsed = vividKey,
            tempCustom = getIntSetting("system", "sec_display_temperature_custom"),
            tempRed = getIntSetting("system", "sec_display_temperature_red"),
            tempGreen = getIntSetting("system", "sec_display_temperature_green"),
            tempBlue = getIntSetting("system", "sec_display_temperature_blue"),
            extraDimActive = getIntSetting("secure", "reduce_bright_colors_activated"),
            extraDimLevel = getIntSetting("secure", "reduce_bright_colors_level")
        )
    }

    suspend fun captureBaseline(): SamsungSettingsSnapshot {
        val current = readCurrent()
        return SamsungSettingsSnapshot(
            screenMode = current.screenMode,
            screenModeAutomatic = current.screenModeAutomatic,
            vividnessIntensity = current.vividnessIntensity,
            vividnessKeyUsed = current.vividnessKeyUsed,
            tempCustom = current.tempCustom,
            tempRed = current.tempRed,
            tempGreen = current.tempGreen,
            tempBlue = current.tempBlue,
            extraDimActive = current.extraDimActive,
            extraDimLevel = current.extraDimLevel
        )
    }

    /** Restore only values that were actually readable when the baseline was captured. */
    suspend fun restoreBaseline(snapshot: SamsungSettingsSnapshot): SamsungBaselineRestoreResult {
        val results = mutableListOf<Boolean>()
        snapshot.screenMode?.let { results += putSetting("system", "screen_mode_setting", it.toString()) }
        snapshot.screenModeAutomatic?.let { results += putSetting("system", "screen_mode_automatic_setting", it.toString()) }
        snapshot.vividnessIntensity?.let { results += setVividness(it, snapshot.vividnessKeyUsed) }

        // Restore channel values first, then restore whether Samsung's custom WB mode
        // was enabled. Applying the mode flag last avoids leaving it enabled just
        // because the app wrote channel values during restoration.
        snapshot.tempRed?.let { results += putSetting("system", "sec_display_temperature_red", it.toString()) }
        snapshot.tempGreen?.let { results += putSetting("system", "sec_display_temperature_green", it.toString()) }
        snapshot.tempBlue?.let { results += putSetting("system", "sec_display_temperature_blue", it.toString()) }
        snapshot.tempCustom?.let { results += putSetting("system", "sec_display_temperature_custom", it.toString()) }
        snapshot.extraDimActive?.let { results += putSetting("secure", "reduce_bright_colors_activated", it.toString()) }
        snapshot.extraDimLevel?.let { results += putSetting("secure", "reduce_bright_colors_level", it.toString()) }
        return SamsungBaselineRestoreResult(
            attempted = results.size,
            succeeded = results.count { it }
        )
    }

    suspend fun setScreenMode(mode: Int): Boolean {
        val clamped = mode.coerceIn(0, 4)
        return putSetting("system", "screen_mode_setting", clamped.toString())
    }

    suspend fun setVividness(value: Int, keyName: String = "vividness_intensity"): Boolean {
        // The key may be restored from a persisted baseline; only permit Samsung
        // keys explicitly probed by this backend before interpolating into a root cmd.
        val safeKey = when (keyName) {
            "vividness_intensity", "sec_display_vividness" -> keyName
            else -> return false
        }
        val clamped = value.coerceIn(0, 2)
        return putSetting("system", safeKey, clamped.toString())
    }

    suspend fun setWhiteBalanceRgb(red: Int, green: Int, blue: Int): Boolean {
        val okCustom = putSetting("system", "sec_display_temperature_custom", "1")
        val okR = putSetting("system", "sec_display_temperature_red", red.coerceIn(-12, 12).toString())
        val okG = putSetting("system", "sec_display_temperature_green", green.coerceIn(-12, 12).toString())
        val okB = putSetting("system", "sec_display_temperature_blue", blue.coerceIn(-12, 12).toString())
        return okCustom && okR && okG && okB
    }

    /** Optional cmd color_display saturation helper (off by default — conflicts with 1015 watchdog).
     * AOSP ColorDisplayShellCommand documents a 0-100 range. */
    suspend fun setCmdColorDisplaySaturation(percent: Int): Boolean {
        val clamped = percent.coerceIn(0, 100)
        return rootController.runRootCommand("cmd color_display set-saturation $clamped").isSuccess
    }

    /**
     * Verified on SM-F971B via `cmd color_display help`:
     *   set-layer-saturation LEVEL CALLER_PACKAGE TARGET_PACKAGE (0-100 inclusive)
     * Level 100 resets saturation back to normal for that app.
     */
    suspend fun setLayerSaturation(
        targetPackage: String,
        level: Int,
        callerPackage: String = "com.dinesh.foldcolorlab"
    ): Boolean {
        if (!isValidPackageName(targetPackage) || !isValidPackageName(callerPackage)) return false
        val clamped = level.coerceIn(0, 100)
        return rootController.runRootCommand(
            "cmd color_display set-layer-saturation $clamped $callerPackage $targetPackage"
        ).isSuccess
    }

    /** Strictly read-only inspection of safe Samsung panel identification nodes.
     * Never reads or writes factory flash/DDIC calibration nodes (write_mtp, gamma_flash, set_elvss). */
    suspend fun readSafePanelDetails(): Map<String, String> {
        val safeNodes = listOf("panel_name", "lcd_type", "vrr", "irc_mode", "screen_mode")
        val out = linkedMapOf<String, String>()
        for (node in safeNodes) {
            val res = rootController.runRootCommand("cat /sys/class/lcd/panel/$node 2>/dev/null")
            if (res.isSuccess && res.out.isNotBlank()) {
                out[node] = res.out.trim()
            }
        }
        return out
    }

    companion object {
        private val PACKAGE_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+$")

        fun isValidPackageName(pkg: String): Boolean = PACKAGE_REGEX.matches(pkg.trim())

        val SCREEN_MODES = listOf(
            0 to "Cinema",
            1 to "Photo",
            2 to "Basic",
            3 to "Natural",
            4 to "Vivid"
        )
    }

    private suspend fun getIntSetting(namespace: String, key: String): Int? {
        val res = rootController.runRootCommand("settings get $namespace $key")
        if (!res.isSuccess) return null
        val text = res.out.trim()
        if (text.isEmpty() || text.equals("null", ignoreCase = true)) return null
        return text.toIntOrNull()
    }

    private suspend fun putSetting(namespace: String, key: String, value: String): Boolean {
        return rootController.runRootCommand("settings put $namespace $key $value").isSuccess
    }
}
