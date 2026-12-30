package com.dinesh.foldcolorlab.data

import com.dinesh.foldcolorlab.color.ColorCalibrationParams
import com.dinesh.foldcolorlab.color.LuminanceMode

/**
 * Editable starter presets tailored as honest starting points for Samsung Galaxy Z Fold 8 (SM-F971B).
 * Notes:
 * - These are global 4x4 SurfaceFlinger matrices layered on top of Samsung's active display mode
 *   (not measured ICC profiles or 3D LUTs).
 * - Neutral presets keep RGB gains at 1.00 / 1.00 / 1.00 with Rec. 709 luminance weighting and
 *   contrast at 1.00 unless deliberately tuned.
 * - Single-axis warmth/coolness avoids double-stacking Kelvin shifts with extra RGB cuts.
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

    const val CURRENT_REVISION = 4

    fun createAll(): List<ColorProfile> = listOf(
        ColorProfile(
            id = ID_ULTRA_REALISTIC,
            name = "Pure Reference",
            description = "Mathematically neutral baseline (6500 K, RGB 1.00, Rec. 709, sat 1.00, scale 1.00, Vividness 0). Cleanest starting point on any panel.",
            category = "Reference",
            target = PanelTarget.BOTH,
            isFavorite = true,
            isPreset = true,
            recommendedVividness = 0,
            params = ColorCalibrationParams(
                colorTemperatureK = 6500f,
                redGain = 1.00f,
                greenGain = 1.00f,
                blueGain = 1.00f,
                saturation = 1.00f,
                luminanceMode = LuminanceMode.REC_709,
                contrast = 1.00f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_REAL_VIVID,
            name = "RealVivid",
            description = "Neutral white baseline (6500 K, RGB 1.00, Rec. 709) with slightly restrained matrix saturation (0.98×) paired with Samsung Vividness Step 1.",
            category = "Everyday",
            target = PanelTarget.BOTH,
            isFavorite = true,
            isPreset = true,
            recommendedVividness = 1,
            params = ColorCalibrationParams(
                colorTemperatureK = 6500f,
                redGain = 1.00f,
                greenGain = 1.00f,
                blueGain = 1.00f,
                saturation = 0.98f,
                luminanceMode = LuminanceMode.REC_709,
                contrast = 1.00f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_NATURAL_VIVID,
            name = "Natural Vivid",
            description = "Neutral RGB gains (1.00) with Rec. 709 luminance and a gentle +4% matrix saturation lift, keeping Samsung Vividness at Step 0.",
            category = "Everyday",
            target = PanelTarget.BOTH,
            isFavorite = true,
            isPreset = true,
            recommendedVividness = 0,
            params = ColorCalibrationParams(
                colorTemperatureK = 6500f,
                redGain = 1.00f,
                greenGain = 1.00f,
                blueGain = 1.00f,
                saturation = 1.04f,
                luminanceMode = LuminanceMode.REC_709,
                contrast = 1.00f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_APPLE_REFERENCE,
            name = "Soft Neutral",
            description = "Subtle warm-neutral look (6450 K, RGB 1.00, Rec. 709, sat 0.92×, Vividness 0) for relaxed everyday viewing without heavy saturation.",
            category = "Soft",
            target = PanelTarget.BOTH,
            isFavorite = true,
            isPreset = true,
            recommendedVividness = 0,
            params = ColorCalibrationParams(
                colorTemperatureK = 6450f,
                redGain = 1.00f,
                greenGain = 1.00f,
                blueGain = 1.00f,
                saturation = 0.92f,
                luminanceMode = LuminanceMode.REC_709,
                contrast = 1.00f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_PHOTO_PRO,
            name = "Photo Neutral",
            description = "Restrained saturation (0.88×, Rec. 709) on a neutral 6500 K baseline for calmer photo browsing. Not a measured mastering reference.",
            category = "Reference",
            target = PanelTarget.INNER,
            isFavorite = false,
            isPreset = true,
            recommendedVividness = 0,
            params = ColorCalibrationParams(
                colorTemperatureK = 6500f,
                redGain = 1.00f,
                greenGain = 1.00f,
                blueGain = 1.00f,
                saturation = 0.88f,
                luminanceMode = LuminanceMode.REC_709,
                contrast = 1.00f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_WARM_CINEMA,
            name = "Cinema Natural",
            description = "Gentle single-axis warmth (6150 K, neutral RGB gains, sat 0.94×, Rec. 709) with no stacked RGB cuts or exaggerated amber.",
            category = "Cinema",
            target = PanelTarget.INNER,
            isFavorite = false,
            isPreset = true,
            recommendedVividness = 0,
            params = ColorCalibrationParams(
                colorTemperatureK = 6150f,
                redGain = 1.00f,
                greenGain = 1.00f,
                blueGain = 1.00f,
                saturation = 0.94f,
                luminanceMode = LuminanceMode.REC_709,
                contrast = 1.00f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_PAPER_READER,
            name = "Warm Reader",
            description = "Balanced warm reading look (5400 K, neutral RGB gains, sat 0.82×, Vividness 0) — softer on eyes without turning orange or dim.",
            category = "Reading",
            target = PanelTarget.INNER,
            isFavorite = false,
            isPreset = true,
            recommendedVividness = 0,
            params = ColorCalibrationParams(
                colorTemperatureK = 5400f,
                redGain = 1.00f,
                greenGain = 1.00f,
                blueGain = 1.00f,
                saturation = 0.82f,
                luminanceMode = LuminanceMode.REC_709,
                contrast = 1.00f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_NIGHT_ANTI_BLUE,
            name = "Night Comfort",
            description = "Controlled warm evening profile (4800 K, neutral RGB gains, sat 0.90×, Vividness 0) — reduces blue output without extreme amber.",
            category = "Night",
            target = PanelTarget.BOTH,
            isFavorite = false,
            isPreset = true,
            recommendedVividness = 0,
            params = ColorCalibrationParams(
                colorTemperatureK = 4800f,
                redGain = 1.00f,
                greenGain = 1.00f,
                blueGain = 1.00f,
                saturation = 0.90f,
                luminanceMode = LuminanceMode.REC_709,
                contrast = 1.00f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_SUNLIGHT_OUTDOOR,
            name = "Cool Vivid",
            description = "Cooler white (6800 K, modest 1.25× cool scaling) with Vividness Step 1 and 1.05× saturation. Does not increase hardware peak brightness.",
            category = "Vivid",
            target = PanelTarget.COVER,
            isFavorite = false,
            isPreset = true,
            recommendedVividness = 1,
            params = ColorCalibrationParams(
                colorTemperatureK = 6800f,
                coolAmplification = 1.25f,
                redGain = 1.00f,
                greenGain = 1.00f,
                blueGain = 1.00f,
                saturation = 1.05f,
                luminanceMode = LuminanceMode.REC_709,
                contrast = 1.00f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_VIVID_CLARITY,
            name = "Vivid Punch",
            description = "Optional high-saturation look (6500 K, sat 1.12×, Vividness Step 2) for games and wallpapers. May clip strongly saturated primaries.",
            category = "Vivid",
            target = PanelTarget.COVER,
            isFavorite = false,
            isPreset = true,
            recommendedVividness = 2,
            params = ColorCalibrationParams(
                colorTemperatureK = 6500f,
                redGain = 1.00f,
                greenGain = 1.00f,
                blueGain = 1.00f,
                saturation = 1.12f,
                luminanceMode = LuminanceMode.REC_709,
                contrast = 1.00f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_STOCK_BYPASS,
            name = "Stock Bypass",
            description = "Disables FoldColorLab's SurfaceFlinger 1015 matrix and sets Samsung Vividness to Step 0.",
            category = "Stock",
            target = PanelTarget.BOTH,
            isFavorite = true,
            isPreset = true,
            recommendedVividness = 0,
            params = ColorCalibrationParams(isStockBypass = true)
        )
    )
}
