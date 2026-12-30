package com.dinesh.foldcolorlab.data

import com.dinesh.foldcolorlab.color.ColorCalibrationParams
import com.dinesh.foldcolorlab.color.PayloadMode
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class PanelTarget(val label: String) {
    COVER("Cover"),
    INNER("Inner"),
    BOTH("Both")
}

@Serializable
data class ColorProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val category: String = "Custom",
    val target: PanelTarget = PanelTarget.BOTH,
    val isFavorite: Boolean = false,
    val isPreset: Boolean = false,
    val recommendedVividness: Int? = null,
    val params: ColorCalibrationParams = ColorCalibrationParams(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class AppPreferences(
    val payloadMode: PayloadMode = PayloadMode.MAT4_16_COL_MAJOR,
    val useShellFallback: Boolean = false,
    val linkedPanels: Boolean = true,
    val coverProfileId: String = StarterPresets.ID_STOCK_BYPASS,
    val innerProfileId: String = StarterPresets.ID_STOCK_BYPASS,
    val activeProfileId: String = StarterPresets.ID_STOCK_BYPASS,
    val autoSwitchEnabled: Boolean = false,
    val reassertOnModeChange: Boolean = true,
    val autoApplyVividness: Boolean = true,
    val simpleMode: Boolean = true,
    val expertOverride: Boolean = false,
    val cmdColorDisplayEnabled: Boolean = false,
    val presetsRevision: Int = 1
)

@Serializable
data class ProfileExportBundle(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val app: String = "FoldColorLab",
    val deviceHint: String = "SM-F971B",
    val exportedAtEpochMs: Long = System.currentTimeMillis(),
    val profiles: List<ColorProfile>
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}
