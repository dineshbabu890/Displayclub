package com.dinesh.foldcolorlab.data

import com.dinesh.foldcolorlab.color.ColorCalibrationParams
import com.dinesh.foldcolorlab.color.LuminanceMode

/**
 * FoldColorLab V2.0 starter preset suite for Samsung Galaxy Z Fold 8 (SM-F971B).
 *
 * Engineering principles:
 * - Global 4x4 SurfaceFlinger matrices layered on Samsung's active display pipeline
 *   (not measured ICC profiles or 3D LUTs).
 * - Neutral profiles use exact RGB 1.00 / 1.00 / 1.00, Rec. 709 luminance weighting,
 *   output scale 1.00, and locked #000000 black floor.
 * - Single-axis smooth temperature shifts (zero overlapping RGB cuts, zero magenta kink > 6500 K).
 * - Daily presets stay matrix-clip-free (no unnecessary highlight clipping or 10s confirmation popups).
 */
object StarterPresets {

    const val ID_STOCK_BYPASS = "preset-stock-bypass"
    const val ID_ULTRA_REALISTIC = "preset-ultra-realistic"
    const val ID_V2_REFERENCE_NATURAL = "preset-v2-reference-natural"
    const val ID_NATURAL_STEP_0 = "preset-natural-step-0"
    const val ID_NATURAL_STEP_1 = "preset-natural-step-1"
    const val ID_NATURAL_STEP_2 = "preset-natural-step-2"
    const val ID_REAL_VIVID = "preset-real-vivid"
    const val ID_APPLE_NATURAL_PREMIUM = "preset-apple-natural-premium"
    const val ID_APPLE_REFERENCE = "preset-apple-reference"
    const val ID_NATURAL_VIVID = "preset-natural-whites-controlled-vivid"
    const val ID_WARM_CINEMA = "preset-warm-neutral-cinema"
    const val ID_PHOTO_PRO = "preset-photo-pro"
    const val ID_SUNLIGHT_OUTDOOR = "preset-sunlight-outdoor"
    const val ID_PAPER_READER = "preset-paper-reader"
    const val ID_NIGHT_ANTI_BLUE = "preset-night-anti-blue"
    const val ID_VIVID_CLARITY = "preset-vivid-high-clarity"

    const val CURRENT_REVISION = 5

    fun createAll(): List<ColorProfile> = listOf(
        ColorProfile(
            id = ID_ULTRA_REALISTIC,
            name = "Pure Reference",
            description = "Exact neutral identity baseline (6500 K, RGB 1.00, Rec. 709, sat 1.00, scale 1.00, Vividness 0). Zero matrix tint or clipping.",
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
            id = ID_V2_REFERENCE_NATURAL,
            name = "Reference Natural v2",
            description = "Calmer sRGB-style saturation target (6500 K, RGB 1.00, Rec. 709, sat 0.88×, Vividness 0). Restrains wide-gamut OLED pop with zero white shift.",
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
                saturation = 0.88f,
                luminanceMode = LuminanceMode.REC_709,
                contrast = 1.00f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_NATURAL_STEP_0,
            name = "Natural Step 0 (Pure)",
            description = "Switches Samsung to Natural mode (sRGB, ~6446–6517 K) with exact identity matrix (1.00×) and #000000 locked.",
            category = "Natural",
            target = PanelTarget.BOTH,
            isFavorite = true,
            isPreset = true,
            recommendedScreenMode = 3,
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
            id = ID_NATURAL_STEP_1,
            name = "Natural Step 1 (Balanced+)",
            description = "Samsung Natural mode + gentle +2.5% Rec. 709 richness (1.025×, RGB 1.00, #000000 locked). Keeps sRGB restraint with a subtle lift.",
            category = "Natural",
            target = PanelTarget.BOTH,
            isFavorite = true,
            isPreset = true,
            recommendedScreenMode = 3,
            recommendedVividness = 0,
            params = ColorCalibrationParams(
                colorTemperatureK = 6500f,
                redGain = 1.00f,
                greenGain = 1.00f,
                blueGain = 1.00f,
                saturation = 1.025f,
                luminanceMode = LuminanceMode.REC_709,
                contrast = 1.00f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_NATURAL_STEP_2,
            name = "Natural Step 2 (Lively)",
            description = "Samsung Natural mode + +5% Rec. 709 punch (1.05×, RGB 1.00, #000000 locked). Livelier than stock Natural without Vivid's wide gamut.",
            category = "Natural",
            target = PanelTarget.BOTH,
            isFavorite = true,
            isPreset = true,
            recommendedScreenMode = 3,
            recommendedVividness = 0,
            params = ColorCalibrationParams(
                colorTemperatureK = 6500f,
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
            id = ID_REAL_VIVID,
            name = "RealVivid v2",
            description = "Balanced daily flagship look: dead-neutral whites (6500 K, RGB 1.00, Rec. 709) + Vividness Step 1 with gentle −4% matrix pullback (sat 0.96×).",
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
                saturation = 0.96f,
                luminanceMode = LuminanceMode.REC_709,
                contrast = 1.00f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_NATURAL_VIVID,
            name = "Natural Vivid v2",
            description = "Cleanest subtle vivid look: keeps Samsung Vividness at Step 0 with a restrained +3% Rec. 709 matrix lift (clip-safe, neutral whites).",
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
                saturation = 1.03f,
                luminanceMode = LuminanceMode.REC_709,
                contrast = 1.00f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_APPLE_NATURAL_PREMIUM,
            name = "Apple Natural Premium",
            description = "Apple-inspired restrained everyday look: neutral 6500 K, RGB 1.00, Rec. 709, gentle 1.02× saturation, scale 1.00, Vividness 0. Appearance preset, not an Apple calibration or P3 transform.",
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
                saturation = 1.02f,
                luminanceMode = LuminanceMode.REC_709,
                contrast = 1.00f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_APPLE_REFERENCE,
            name = "Soft Neutral v2",
            description = "Calm all-day flagship feel: single-axis whisper-warm white (6350 K, RGB 1.00, Rec. 709, sat 0.93×, Vividness 0).",
            category = "Soft",
            target = PanelTarget.BOTH,
            isFavorite = true,
            isPreset = true,
            recommendedVividness = 0,
            params = ColorCalibrationParams(
                colorTemperatureK = 6350f,
                redGain = 1.00f,
                greenGain = 1.00f,
                blueGain = 1.00f,
                saturation = 0.93f,
                luminanceMode = LuminanceMode.REC_709,
                contrast = 1.00f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_PHOTO_PRO,
            name = "Photo Neutral",
            description = "Restrained saturation (0.85×, Rec. 709) on a neutral 6500 K baseline for calmer photo review & skin-tone inspection. Not a measured mastering reference.",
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
                saturation = 0.85f,
                luminanceMode = LuminanceMode.REC_709,
                contrast = 1.00f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_WARM_CINEMA,
            name = "Cinema Natural",
            description = "Smooth single-axis warmth (6100 K, neutral RGB gains, sat 0.92×, Rec. 709) for movies & YouTube with zero double-warm amber cast.",
            category = "Cinema",
            target = PanelTarget.INNER,
            isFavorite = false,
            isPreset = true,
            recommendedVividness = 0,
            params = ColorCalibrationParams(
                colorTemperatureK = 6100f,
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
            id = ID_PAPER_READER,
            name = "Warm Reader",
            description = "Gentle warm reading balance (5300 K, RGB 1.00, sat 0.80×, Vividness 0) for long sessions on the unfolded 7.6\" display.",
            category = "Reading",
            target = PanelTarget.INNER,
            isFavorite = false,
            isPreset = true,
            recommendedVividness = 0,
            params = ColorCalibrationParams(
                colorTemperatureK = 5300f,
                redGain = 1.00f,
                greenGain = 1.00f,
                blueGain = 1.00f,
                saturation = 0.80f,
                luminanceMode = LuminanceMode.REC_709,
                contrast = 1.00f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_NIGHT_ANTI_BLUE,
            name = "Night Comfort",
            description = "Controlled evening warmth (4600 K, RGB 1.00, sat 0.88×, Vividness 0) — relaxes blue light without turning the screen orange.",
            category = "Night",
            target = PanelTarget.BOTH,
            isFavorite = false,
            isPreset = true,
            recommendedVividness = 0,
            params = ColorCalibrationParams(
                colorTemperatureK = 4600f,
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
            id = ID_SUNLIGHT_OUTDOOR,
            name = "Crisp Cool Daylight",
            description = "Magenta-free smooth cool white (6850 K, 1.20× cool curve, sat 1.04×, Vividness 1). Does not increase hardware peak nits.",
            category = "Vivid",
            target = PanelTarget.COVER,
            isFavorite = false,
            isPreset = true,
            recommendedVividness = 1,
            params = ColorCalibrationParams(
                colorTemperatureK = 6850f,
                coolAmplification = 1.20f,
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
            id = ID_VIVID_CLARITY,
            name = "Vivid Punch",
            description = "Optional high-saturation look (6500 K, sat 1.10×, Vividness Step 2) for games and wallpapers. Protected by safety confirmation.",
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
                saturation = 1.10f,
                luminanceMode = LuminanceMode.REC_709,
                contrast = 1.00f,
                lockBlackFloor = true
            )
        ),
        ColorProfile(
            id = ID_STOCK_BYPASS,
            name = "Stock Bypass",
            description = "Clears FoldColorLab's SurfaceFlinger 1015 matrix (i32 0). Restores captured Samsung Vividness on Panic Reset.",
            category = "Stock",
            target = PanelTarget.BOTH,
            isFavorite = true,
            isPreset = true,
            recommendedVividness = 0,
            params = ColorCalibrationParams(isStockBypass = true)
        )
    )
}
