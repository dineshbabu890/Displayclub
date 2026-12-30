# FoldColorLab — SM-F971B Device Validation Checklist

This checklist is required before describing any preset as calibrated or declaring the SurfaceFlinger payload path verified on a retail Galaxy Z Fold 8. Source-level tests do not prove Samsung firmware behaviour.

## Before testing

1. Export a JSON backup of all profiles.
2. Open the Samsung settings probe and confirm which display settings are readable.
3. Capture the app's Samsung baseline before changing screen mode, vividness, or white balance in FoldColorLab. The saved baseline means “first readable state observed by the app”; it is not guaranteed to be factory defaults.
4. Keep Samsung screen mode, Eye Comfort Shield, Extra Dim, adaptive colour settings, and manual white balance fixed while comparing matrix presets. Record the chosen settings.

## Matrix and safety checks

1. Start with Stock Bypass and verify that the app clears its SurfaceFlinger 1015 matrix.
2. Apply Pure Reference. Confirm the visible output does not change materially from the bypass baseline.
3. Apply Natural Vivid and Cool Vivid. They should apply without the extreme confirmation dialog under the default clipping thresholds.
4. Apply Vivid Punch. It should require timed confirmation. Cancel it and verify the app clears its matrix. Confirm it and verify the matrix remains active.
5. In Expert Override, try an intentionally extreme matrix. It must still require timed confirmation; override must not silently skip the revert countdown.
6. Try an all-zero or non-finite raw matrix. It must be rejected and the safe fallback should be applied.
7. Test both MAT4 (16 floats) and MAT3X4 (12 floats) only after confirming the supported transaction format on this exact firmware build.

## Samsung settings restore checks

1. Record the current Samsung screen mode, automatic mode, Vividness key/value, custom white-balance enabled state and RGB values, and Extra Dim state/level where readable.
2. Select a profile that recommends a different Vividness step. Confirm that the app changes only the intended Vividness key.
3. Use “Restore Captured Samsung Display Settings”. Verify each captured value individually. The UI reports attempted versus successful writes; unavailable keys are intentionally not guessed.
4. Reopen the app and verify that the same saved baseline is retained.

## Fold and lifecycle checks

1. Enable automatic Cover ↔ Inner switching and fold/unfold repeatedly, including several quick transitions. Verify the final panel always receives its assigned profile and Vividness step.
2. Lock and wake the device; verify the configured active profile is reapplied.
3. Force-stop and relaunch the app; verify startup reapplication and safe bypass behaviour for profiles that require confirmation.
4. Temporarily deny or remove root access, then restore it and use Recheck Root. The current safe profile should be reapplied when validation passes.
5. Confirm the foreground notification's action clears the DisplayClub matrix immediately. This action intentionally does not restore Samsung screen mode or white-balance settings.

## Measurement checks

For calibration claims, measure both the cover and inner panels independently with a colorimeter/spectroradiometer. At minimum record white point, grayscale tracking, gamma/EOTF, primary/secondary chromaticities, gamut coverage, luminance, black level, and panel uniformity at fixed brightness and display mode. Do not infer D65, sRGB/Display-P3 accuracy, HDR accuracy, or peak brightness from matrix values alone.

The app's clipping analyser evaluates the corners of the nominal RGB input cube under its affine 4×4 transform. It is a software guard, not a perceptual gamut-volume measurement or substitute for panel instrumentation.
