package com.dinesh.foldcolorlab.data

import com.dinesh.foldcolorlab.color.ColorCalibrationParams
import com.dinesh.foldcolorlab.color.LuminanceMode

/**
 * Editable starter presets tailored for Samsung Galaxy Z Fold 8 (SM-F971B) OLED panels.
 */
object StarterPresets {

    const val ID_STOCK_BYPASS = "preset-stock-bypass"
    const val ID_NATURAL_VIVID = "preset-natural-whites-controlled-vivid"
    const val ID_WARM_CINEMA = "preset-warm-neutral-cinema"
    const val ID_NIGHT_ANTI_BLUE = "preset-night-anti-blue"
    const val ID_VIVID_CLARITY = "preset-vivid-high-clarity"

    fun createAll(): List<ColorProfile> = listOf(
        ColorProfile(
            id = ID_STOCK_BYPASS,
            name = "Stock Bypass",
            description = "Disables SurfaceFlinger 1015 override (i32 0). Pure Samsung One UI 9 output.",
            target = PanelTarget.BOTH,
            isFavorite = true,
            isPreset = true,
            params = ColorCalibrationParams(isStockBypass = true)
        ),
        ColorProfile(
            id = ID_NATURAL_VIVID,
            name = "Natural Whites + Controlled Vivid",
            description = "Tames oversaturated red/green while keeping pure #000000 blacks and ~1.06x saturation.",
            target = PanelTarget.BOTH,
            isFavorite = true,
            isPreset = true,
            params = ColorCalibrationParams(
                colorTemperatureK = 6500f,
                redGain = 0.99f,
                greenGain = 0.96f,
                blueGain = 0.94f,
                rFromG = 0.02f,
                gFromR = -0.02f,
                bFromG = 0.01f,
                saturation = 1.06f,
                luminanceMode = LuminanceMode.EQUAL,
                contrast = 1.0f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_WARM_CINEMA,
            name = "Warm-Neutral Cinema (sRGB-like)",
            description = "Calms bluish OLED whites without red tint using balanced saturation.",
            target = PanelTarget.INNER,
            isFavorite = true,
            isPreset = true,
            params = ColorCalibrationParams(
                colorTemperatureK = 5950f,
                redGain = 1.0f,
                greenGain = 0.97f,
                blueGain = 0.92f,
                rFromG = 0.015f,
                gFromB = 0.015f,
                saturation = 0.88f,
                luminanceMode = LuminanceMode.REC_709,
                contrast = 1.02f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_NIGHT_ANTI_BLUE,
            name = "Night Anti-Blue (Pure Black Floor)",
            description = "Lowers blue emission comfortably for late-night reading while keeping #000000 off.",
            target = PanelTarget.BOTH,
            isFavorite = false,
            isPreset = true,
            params = ColorCalibrationParams(
                colorTemperatureK = 3900f,
                redGain = 1.0f,
                greenGain = 0.90f,
                blueGain = 0.72f,
                saturation = 0.90f,
                luminanceMode = LuminanceMode.REC_709,
                contrast = 0.96f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_VIVID_CLARITY,
            name = "Vivid High-Clarity",
            description = "Clean crisp whites with lifted saturation (Equal 1/3 weights) and zero black lift.",
            target = PanelTarget.COVER,
            isFavorite = false,
            isPreset = true,
            params = ColorCalibrationParams(
                colorTemperatureK = 6850f,
                coolAmplification = 2.5f,
                redGain = 0.98f,
                greenGain = 0.98f,
                blueGain = 1.0f,
                saturation = 1.24f,
                luminanceMode = LuminanceMode.EQUAL,
                contrast = 1.04f,
                lockBlackFloor = true
            )
        )
    )
}
