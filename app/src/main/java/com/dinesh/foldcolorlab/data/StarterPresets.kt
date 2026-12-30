package com.dinesh.foldcolorlab.data

import com.dinesh.foldcolorlab.color.ColorCalibrationParams
import com.dinesh.foldcolorlab.color.LuminanceMode

/**
 * Editable starter presets tailored for Samsung Galaxy Z Fold 8 (SM-F971B) OLED panels.
 * Profiles with [ColorProfile.recommendedVividness] == null leave Samsung's vividness step untouched.
 */
object StarterPresets {

    const val ID_STOCK_BYPASS = "preset-stock-bypass"
    const val ID_ULTRA_REALISTIC = "preset-ultra-realistic"
    const val ID_REAL_VIVID = "preset-real-vivid"
    const val ID_APPLE_REFERENCE = "preset-apple-reference"
    const val ID_NATURAL_VIVID = "preset-natural-whites-controlled-vivid"
    const val ID_WARM_CINEMA = "preset-warm-neutral-cinema"
    const val ID_PHOTO_PRO = "preset-photo-pro"
    const val ID_SUNLIGHT_OUTDOOR = "preset-sunlight-outdoor"
    const val ID_PAPER_READER = "preset-paper-reader"
    const val ID_NIGHT_ANTI_BLUE = "preset-night-anti-blue"
    const val ID_VIVID_CLARITY = "preset-vivid-high-clarity"

    const val CURRENT_REVISION = 3

    fun createAll(): List<ColorProfile> = listOf(
        ColorProfile(
            id = ID_ULTRA_REALISTIC,
            name = "UltraRealistic",
            description = "Most true-to-life colors and pure neutral D65 whites (zero pink/green cast). Tames OLED oversaturation while keeping #000000 blacks completely off.",
            category = "Reference",
            target = PanelTarget.BOTH,
            isFavorite = true,
            isPreset = true,
            recommendedVividness = 0,
            params = ColorCalibrationParams(
                colorTemperatureK = 6500f,
                redGain = 1.00f,
                greenGain = 1.00f,
                blueGain = 0.99f,
                saturation = 0.86f,
                luminanceMode = LuminanceMode.REC_709,
                contrast = 1.00f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_REAL_VIVID,
            name = "RealVivid",
            description = "Same dead-neutral realistic whites as UltraRealistic, paired with Samsung Vividness Step 1 for lively yet believable color.",
            category = "Vivid",
            target = PanelTarget.BOTH,
            isFavorite = true,
            isPreset = true,
            recommendedVividness = 1,
            params = ColorCalibrationParams(
                colorTemperatureK = 6500f,
                redGain = 1.00f,
                greenGain = 1.00f,
                blueGain = 0.99f,
                saturation = 0.98f,
                luminanceMode = LuminanceMode.EQUAL,
                contrast = 1.01f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_APPLE_REFERENCE,
            name = "Apple Reference",
            description = "Tuned like flagship iPhone Pro displays: clean neutral-warm whites (6450 K), pure grays, balanced P3-style richness, crisp contrast.",
            category = "Apple",
            target = PanelTarget.BOTH,
            isFavorite = true,
            isPreset = true,
            recommendedVividness = 0,
            params = ColorCalibrationParams(
                colorTemperatureK = 6450f,
                redGain = 1.00f,
                greenGain = 0.995f,
                blueGain = 0.985f,
                saturation = 0.92f,
                luminanceMode = LuminanceMode.REC_709,
                contrast = 1.02f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_NATURAL_VIVID,
            name = "Natural Whites + Controlled Vivid",
            description = "Balanced everyday look: clean neutral whites with zero rose tint, subtle 1.06× pop, Vividness Step 0.",
            category = "Everyday",
            target = PanelTarget.BOTH,
            isFavorite = true,
            isPreset = true,
            recommendedVividness = 0,
            params = ColorCalibrationParams(
                colorTemperatureK = 6500f,
                redGain = 1.00f,
                greenGain = 0.995f,
                blueGain = 0.985f,
                saturation = 1.06f,
                luminanceMode = LuminanceMode.EQUAL,
                contrast = 1.00f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_PHOTO_PRO,
            name = "Photo Pro (Mastering)",
            description = "Studio-neutral D65 calibration with restrained saturation and clean midtone contrast — great for editing photos & accurate skin tones.",
            category = "Reference",
            target = PanelTarget.INNER,
            isFavorite = false,
            isPreset = true,
            recommendedVividness = 0,
            params = ColorCalibrationParams(
                colorTemperatureK = 6500f,
                redGain = 1.00f,
                greenGain = 1.00f,
                blueGain = 0.995f,
                saturation = 0.88f,
                luminanceMode = LuminanceMode.REC_709,
                contrast = 1.03f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_WARM_CINEMA,
            name = "Warm-Neutral Cinema",
            description = "Calms bluish OLED whites for movies and YouTube without making grays look pink or faces look red.",
            category = "Cinema",
            target = PanelTarget.INNER,
            isFavorite = false,
            isPreset = true,
            recommendedVividness = 0,
            params = ColorCalibrationParams(
                colorTemperatureK = 6000f,
                redGain = 1.00f,
                greenGain = 0.99f,
                blueGain = 0.96f,
                saturation = 0.90f,
                luminanceMode = LuminanceMode.REC_709,
                contrast = 1.02f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_SUNLIGHT_OUTDOOR,
            name = "Sunlight Outdoor Punch",
            description = "Extra crisp whites and punchy contrast with Samsung Vividness Step 2 for bright daylight readability on the Cover screen.",
            category = "Outdoor",
            target = PanelTarget.COVER,
            isFavorite = false,
            isPreset = true,
            recommendedVividness = 2,
            params = ColorCalibrationParams(
                colorTemperatureK = 7000f,
                coolAmplification = 2.0f,
                redGain = 0.99f,
                greenGain = 0.99f,
                blueGain = 1.00f,
                saturation = 1.12f,
                luminanceMode = LuminanceMode.EQUAL,
                contrast = 1.06f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_PAPER_READER,
            name = "AMOLED Paper Reader",
            description = "Soft, low-saturation warm tone (4600 K) for comfortable long reading sessions on the unfolded 7.6\" display.",
            category = "Reading",
            target = PanelTarget.INNER,
            isFavorite = false,
            isPreset = true,
            recommendedVividness = 0,
            params = ColorCalibrationParams(
                colorTemperatureK = 4600f,
                redGain = 1.00f,
                greenGain = 0.94f,
                blueGain = 0.84f,
                saturation = 0.65f,
                luminanceMode = LuminanceMode.REC_709,
                contrast = 0.95f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_NIGHT_ANTI_BLUE,
            name = "Night Anti-Blue",
            description = "Warm amber tone that cuts harsh blue light in bed while keeping #000000 OLED pixels off.",
            category = "Night",
            target = PanelTarget.BOTH,
            isFavorite = false,
            isPreset = true,
            recommendedVividness = 0,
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
            description = "Cool, crisp whites and boosted saturation with Vividness Step 2 and zero black lift for punchy wallpapers and games.",
            category = "Vivid",
            target = PanelTarget.COVER,
            isFavorite = false,
            isPreset = true,
            recommendedVividness = 2,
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
        ),
        ColorProfile(
            id = ID_STOCK_BYPASS,
            name = "Stock Bypass",
            description = "Turns FoldColorLab's color matrix off and resets Vividness to Step 0 — pure unmodified Samsung One UI 9 output.",
            category = "Stock",
            target = PanelTarget.BOTH,
            isFavorite = true,
            isPreset = true,
            recommendedVividness = 0,
            params = ColorCalibrationParams(isStockBypass = true)
        )
    )
}
