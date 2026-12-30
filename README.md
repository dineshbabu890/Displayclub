# FoldColorLab

Root-enabled hardware display calibration & dual-screen profile studio for **Samsung Galaxy Z Fold 8 (`SM-F971B`, One UI 9 / Android 17 / API 37)** running temporary RAM-only root (`1Root-v2.0` / `CVE-2026-99491` + OneSU).

## Highlights
- **Single-Pass Atomic SurfaceFlinger `1015` Engine** over `libsu` `RootService` Binder IPC (with `service call` shell fallback toggle).
- **Configurable Payload Mode:** `MAT4_16_COL_MAJOR` (AOSP default) vs `MAT3X4_12_COL_MAJOR` + **1-tap 2-second Format Self-Test**.
- **Precision Calibration:** Tanner Helland D65-normalized Color Temperature (`1000 K – 10000 K`, `2.5×` cool amplification), floating-point RGB gains, full **3×3 cross-channel color mixer**, matrix-native Saturation (**Rec. 709** vs **Equal 1/3**), and Contrast with **`#000000` Black-Floor Lock**.
- **Dual-Screen Fold 8 Profile Switcher:** Dynamic Cover vs Inner classification via physical display dimensions (no hardcoded display IDs), opt-in foreground monitor (`DisplayListener` + `ACTION_SCREEN_ON`), Linked vs Split toggle.
- **Profile Studio & Patterns:** Unlimited CRUD, 11 editable starter presets, versioned JSON import/export, Quick Settings tile, and swipeable full-screen calibration patterns with hold-to-bypass comparison.
- **Safety First:** Anti-blackout luminance floor (`< 0.20`), 10-second auto-revert countdown dialog, instant **Panic Reset** notification action, zero `INTERNET` permission, zero Xposed/`system_server` hooks.
- **Hardware Probe Tab:** Confirmed `SM-F971B` One UI 9 keys (`screen_mode_setting`, `vividness_intensity`, `sec_display_temperature_*`) + read-only `dumpsys`/sysfs/service probe (never auto-fires unverified vendor binder codes).

## Build
```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew assembleRelease
```

### GitHub Actions Signing Secrets (Optional)
Configure `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD` for signed PKCS12 release APKs. If omitted, CI cleanly falls back to debug + unsigned release APKs.

## On-Device Verification (Termux + Fold 8)
```bash
# 1. Confirm SurfaceFlinger 1015 bypass works
su -c 'service call SurfaceFlinger 1015 i32 0'

# 2. Check active panel dimensions
su -c 'dumpsys display | grep -E "DisplayDeviceInfo\{|uniqueId=" | head -n 8'
```
1. Open **Matrix → 1-Tap Matrix Format Self-Test (2s)** and confirm a subtle warm shift followed by auto-revert. If no shift occurs on `MAT4_16_COL_MAJOR`, switch to `MAT3X4_12_COL_MAJOR` and re-test.
2. Open **Studio → Patterns**, view **0–10% Near-Black Clipping** in a dark room, and verify `0%` stays completely off (`#000000`). Hold anywhere to A/B compare with Stock Bypass.
3. Fold/unfold between **Cover** and **Inner** with **Split Cover / Inner** enabled to confirm independent profile switching.
4. Test **Panic Reset** (top-bar power icon, notification action, or QS tile) to verify instant `1015 i32 0` bypass.


## Safety and device verification

- Gamut excursions are evaluated before application: minor excursions are reported, material excursions use the timed confirmation/revert flow, and severe excursions are rejected unless Expert Override is enabled (which still requires timed confirmation).
- Preset migrations preserve existing profile IDs and user edits; only missing starter presets are appended.
- Samsung display restoration only restores values captured by the app. It does not invent factory defaults for unreadable keys.
- See [DEVICE_VALIDATION.md](DEVICE_VALIDATION.md) before claiming hardware calibration or firmware-level payload verification.
- The built-in contrast control distinguishes linear output scaling (black floor locked) from midpoint contrast (black floor unlocked); it does not claim those modes are interchangeable.


## Version

Patched source snapshot: **1.2.1** (`versionCode 5`). See [PATCH_NOTES_1.2.1.md](PATCH_NOTES_1.2.1.md) for implementation changes and validation limits.
