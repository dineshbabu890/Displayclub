---
name: surfaceflinger-color-safe
description: Color matrix math, SurfaceFlinger transaction 1015 payload modes (MAT4 vs MAT3X4), zero-offset AMOLED black preservation, and anti-blackout safety invariants.
---

# SurfaceFlinger Color Safe

Use this skill whenever editing `color/`, `root/`, `display/`, or raw matrix / shell command logic.

## Binder Transaction 1015 Rules
- **Interface token:** `android.ui.ISurfaceComposer`
- **Transaction code:** `1015` (bypass = `i32 0`, enable = `i32 1` + float array)
- **Payload Modes (configurable on-device):**
  - `MAT4_16_COL_MAJOR` (default, AOSP `SurfaceFlinger.cpp`): `i32 1` followed by 16 floats in column-major order (`m[col * 4 + row]`).
  - `MAT3X4_12_COL_MAJOR` (community Android 12–14 compat): `i32 1` followed by 12 floats (`3` rows × `4` cols in column-major order: columns 0..2 have 3 components, column 3 is `[tx, ty, tz]`).
- **Never** auto-fire unverified vendor binder codes (`1022`, `1023`, etc.). Keep them strictly read-only / probe-labeled.
- **Matrix Format Self-Test:** Gentle 10% warm shift (`R=1.0, G=0.95, B=0.90`) for 2 seconds, then auto-revert to prior state or `i32 0`.

## Single-Pass Atomic Matrix Composition
Compose transforms as column-vector multiplication (`v_out = M * v_in`):
$$M_{\text{final}} = M_{\text{offset}} \cdot M_{\text{contrast}} \cdot M_{\text{sat}} \cdot M_{\text{mixer}} \cdot M_{\text{rgbGain}} \cdot M_{\text{temp}}$$
1. **Color Temperature (`1000 K – 10000 K`):** Tanner Helland blackbody approximation normalized so `6500 K` (D65) is the exact identity matrix (`1.0, 1.0, 1.0`). Amplify cool-side (`T > 6500 K`) deviation by `~2.5×` so cool whites remain crisp blue without muddying.
2. **RGB Channel Gains:** Continuous float multipliers (`0.20 .. 2.00`, default `1.0`).
3. **3×3 Cross-Channel Mixer:** Off-diagonal crosstalk terms (`rFromG`, `rFromB`, `gFromR`, `gFromB`, `bFromR`, `bFromG`).
4. **Saturation (`0.0 – 2.0`):** Selectable luminance weights:
   - `REC_709`: `(0.2126, 0.7152, 0.0722)`
   - `EQUAL`: `(1/3, 1/3, 1/3)` (avoids green casts on native wide-gamut OLED modes)
5. **Contrast & Black-Floor Offset:**
   - Contrast pivots around midpoint `0.5` only when `contrast != 1.0`; **however**, when black-floor lock is ON, contrast uses pure gain (`s * x`, pivot `0.0`) or clamps offset to `0.0` so `#000000` maps strictly to `#000000`!
   - Offsets (`tx, ty, tz`) default locked to `0.0`.

## Anti-Blackout Safety Clamps
- Reject/clamp any matrix containing `NaN` or `Infinity`.
- Reject all-zero matrices.
- Check channel output luminance for white `(1, 1, 1)`: each channel row sum (and total Rec. 709 luminance) must be `>= 0.20` unless Expert Override is explicitly enabled.
- Any extreme matrix (e.g. luminance `< 0.45`, large mixer crosstalk, unlocked black offset, or Raw Matrix Lab apply) triggers a **10-second auto-revert countdown** that calls `1015 i32 0` if not confirmed.

## Samsung One UI 9 Key Reality (SM-F971B)
- Confirmed keys on Fold 8: `screen_mode_setting` (`4` Vivid), `vividness_intensity` (primary; fallback probe `sec_display_vividness`), `sec_display_temperature_red/green/blue`, `sec_display_temperature_custom`, `reduce_bright_colors_activated/level`.
- Gracefully handle `null` or read-only keys; never crash.
