package com.dinesh.foldcolorlab.root

import android.content.Context
import android.os.Build
import com.dinesh.foldcolorlab.color.ColorCalibrationParams
import com.dinesh.foldcolorlab.display.FoldPanelClassifier

/**
 * Pure read-only capability & pipeline state models for DisplayClub 3.0.
 * Explicitly separates available / applied / unknown states — never hardcodes
 * unverified hardware calibration claims.
 */
data class CapabilityItem(
    val label: String,
    val value: String,
    val status: String
)

data class PipelineLayer(
    val layer: String,
    val state: String,
    val isWarning: Boolean = false
)

data class ConflictWarning(
    val title: String,
    val detail: String
)

object HardwarePassport {

    fun buildItems(
        context: Context,
        panel: FoldPanelClassifier.PanelInfo,
        rootState: RootState,
        samsung: SamsungDisplaySettings,
        params: ColorCalibrationParams,
        cmdColorDisplayEnabled: Boolean,
        drmNodesSummary: String = "Not probed yet",
        panelDetails: Map<String, String> = emptyMap(),
        perAppRuleCount: Int = 0
    ): List<CapabilityItem> {
        val vectorStatus = detectOptionalVector(context)
        val rootStatus = when (rootState) {
            RootState.ACTIVE_BINDER -> "Service connected"
            RootState.ACTIVE_SHELL_ONLY -> "Shell available"
            RootState.CHECKING -> "Checking"
            RootState.INACTIVE -> "Unavailable"
        }
        val sfStatus = when {
            rootState == RootState.INACTIVE || rootState == RootState.CHECKING -> "Unknown (no root)"
            params.isStockBypass -> "Cleared (bypass)"
            else -> "Applied (unverified readback)"
        }
        val modeName = SamsungSettingsBackend.SCREEN_MODES.firstOrNull { it.first == samsung.screenMode }?.second
            ?: "Unknown"
        val panelName = panelDetails["panel_name"]
        val lcdType = panelDetails["lcd_type"]
        val vrr = panelDetails["vrr"]

        return listOf(
            CapabilityItem(
                label = "Device & SoC",
                value = "${Build.MANUFACTURER} ${Build.MODEL} · ${Build.SOC_MODEL.ifBlank { Build.HARDWARE }}",
                status = "Detected"
            ),
            CapabilityItem(
                label = "Android Build",
                value = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) · ${Build.DISPLAY}",
                status = "Detected"
            ),
            CapabilityItem(
                label = "Active Panel",
                value = "${panel.panelType.label} · ${panel.physicalWidth}×${panel.physicalHeight} px",
                status = "Detected"
            ),
            CapabilityItem(
                label = "OLED Panel ID",
                value = if (panelName != null) "$panelName (${lcdType ?: "?"}) · VRR ${vrr ?: "?"}" else "Read in Lab → System",
                status = if (panelName != null) "Readable" else "Not read"
            ),
            CapabilityItem(
                label = "Root Access",
                value = rootStatus,
                status = if (rootState == RootState.ACTIVE_BINDER) "Healthy" else rootStatus
            ),
            CapabilityItem(
                label = "SurfaceFlinger 1015",
                value = "mat4 (16-float col-major)",
                status = sfStatus
            ),
            CapabilityItem(
                label = "Samsung Display Mode",
                value = "$modeName · Vividness ${samsung.vividnessIntensity ?: "Unknown"}",
                status = if (samsung.screenMode != null) "Readable" else "Unknown"
            ),
            CapabilityItem(
                label = "Per-App Saturation",
                value = "set-layer-saturation (0–100) · $perAppRuleCount active rule(s)",
                status = if (perAppRuleCount > 0) "Active" else "Supported"
            ),
            CapabilityItem(
                label = "Legacy mDNIe sysfs",
                value = "/sys/class/mdnie absent · binder dumpsys empty on user build",
                status = "Skipped"
            ),
            CapabilityItem(
                label = "Optional Vector Bridge",
                value = vectorStatus,
                status = "Optional"
            ),
            CapabilityItem(
                label = "DRM / KMS LUTs",
                value = "$drmNodesSummary (HWC owns DRM master; read-only)",
                status = "Read-only"
            )
        )
    }

    fun buildPipelineLayers(
        panel: FoldPanelClassifier.PanelInfo,
        rootState: RootState,
        samsung: SamsungDisplaySettings,
        params: ColorCalibrationParams,
        cmdColorDisplayEnabled: Boolean
    ): List<PipelineLayer> {
        val modeName = SamsungSettingsBackend.SCREEN_MODES.firstOrNull { it.first == samsung.screenMode }?.second
            ?: "Unknown"
        val customWb = (samsung.tempRed ?: 0) != 0 || (samsung.tempGreen ?: 0) != 0 || (samsung.tempBlue ?: 0) != 0
        val sfLabel = when {
            rootState == RootState.INACTIVE || rootState == RootState.CHECKING -> "Unknown (root inactive)"
            params.isStockBypass -> "Cleared (i32 0)"
            params.useRawMatrix -> "Custom raw 4×4 (no readback)"
            else -> "Composed matrix (no readback)"
        }
        return listOf(
            PipelineLayer(
                layer = "Active Panel",
                state = "${panel.panelType.label} (${panel.physicalWidth}×${panel.physicalHeight})"
            ),
            PipelineLayer(
                layer = "Samsung Screen Mode",
                state = "$modeName · Vividness ${samsung.vividnessIntensity ?: "Unknown"}",
                isWarning = samsung.screenMode != null && samsung.screenMode != 4
            ),
            PipelineLayer(
                layer = "Samsung White Balance",
                state = if (samsung.tempRed == null && samsung.tempGreen == null && samsung.tempBlue == null) {
                    "Unknown"
                } else {
                    "R ${samsung.tempRed ?: 0} / G ${samsung.tempGreen ?: 0} / B ${samsung.tempBlue ?: 0}"
                },
                isWarning = customWb
            ),
            PipelineLayer(
                layer = "Extra Dim",
                state = when (samsung.extraDimActive) {
                    1 -> "On (level ${samsung.extraDimLevel ?: "?"})"
                    0 -> "Off"
                    else -> "Unknown"
                },
                isWarning = samsung.extraDimActive == 1
            ),
            PipelineLayer(
                layer = "Android ColorDisplayService",
                state = if (cmdColorDisplayEnabled) "Enabled (competes with 1015)" else "State not overridden",
                isWarning = cmdColorDisplayEnabled
            ),
            PipelineLayer(
                layer = "SurfaceFlinger 1015",
                state = sfLabel
            ),
            PipelineLayer(
                layer = "Vendor Hardware LUT",
                state = "Not exposed / unverified (read-only)"
            )
        )
    }

    fun detectConflicts(
        samsung: SamsungDisplaySettings,
        params: ColorCalibrationParams,
        cmdColorDisplayEnabled: Boolean
    ): List<ConflictWarning> {
        val list = mutableListOf<ConflictWarning>()
        if (cmdColorDisplayEnabled && !params.isStockBypass) {
            list += ConflictWarning(
                title = "ColorDisplayService overlaps SurfaceFlinger 1015",
                detail = "cmd color_display registers a competing saturation transform. Disable it for predictable results."
            )
        }
        val hasCustomWb = (samsung.tempRed ?: 0) != 0 || (samsung.tempGreen ?: 0) != 0 || (samsung.tempBlue ?: 0) != 0
        if (hasCustomWb && !params.isStockBypass) {
            list += ConflictWarning(
                title = "Samsung custom RGB white balance is non-zero",
                detail = "R=${samsung.tempRed ?: 0}, G=${samsung.tempGreen ?: 0}, B=${samsung.tempBlue ?: 0} stacks underneath your FoldColorLab look."
            )
        }
        if (samsung.screenMode != null && samsung.screenMode != 4 && (samsung.vividnessIntensity ?: 0) > 0) {
            list += ConflictWarning(
                title = "Vividness requires Samsung Vivid mode",
                detail = "Current screen_mode_setting is ${samsung.screenMode}. Samsung Vividness steps only take effect in Vivid mode (4)."
            )
        }
        if (samsung.extraDimActive == 1) {
            list += ConflictWarning(
                title = "Extra Dim is active",
                detail = "Extra Dim (level ${samsung.extraDimLevel ?: "?"}) compresses highlight brightness and can alter near-black shadow checks."
            )
        }
        return list
    }

    private fun detectOptionalVector(context: Context): String {
        val candidates = listOf("org.lsposed.manager", "org.matrix.vector.manager")
        val found = candidates.firstOrNull { pkg ->
            runCatching {
                context.packageManager.getPackageInfo(pkg, 0)
            }.isSuccess
        }
        return if (found != null) "Detected ($found) — unused" else "Not detected (not required)"
    }
}
