# FoldColorLab — Agent Guide

Root-enabled hardware display calibration studio for **Samsung Galaxy Z Fold 8 (`SM-F971B`, One UI 9 / Android 17 / API 37)** running temporary RAM-only root (`1Root-v2.0` / `CVE-2026-99491` + OneSU).

## Folder Map
- `app/src/main/java/com/dinesh/foldcolorlab/`
  - `color/` — Pure Kotlin `ColorMatrix4x4`, `ColorCalibrationParams`, `ColorMatrixEngine`, `AntiBlackoutGuard`, `SurfaceFlingerPayload`
  - `root/` — `libsu` `RootService` (`SurfaceFlingerRootService`), `ColorBackend`, `SurfaceFlingerBinder`, `SamsungSettingsBackend`, `HardwareProbe`
  - `display/` — `FoldPanelClassifier` (Cover vs Inner by physical px), `DisplayProfileMonitorService`, `PanicResetReceiver`, `ProfileTileService`
  - `data/` — `ColorProfile`, `ProfileRepository`, `StarterPresets`, `ProfileJsonCodec` (versioned JSON import/export)
  - `ui/` — Pure `#000000` AMOLED Compose UI (`theme/`, `studio/`, `patterns/`, `profiles/`, `probe/`, `matrixlab/`, `components/`)
- `app/src/test/java/com/dinesh/foldcolorlab/` — JUnit unit tests (matrix math, D65 identity, `#000000` floor, anti-blackout, JSON round-trip)
- `.github/workflows/build-apk.yml` — Gradle CI with optional PKCS12 signing and debug fallback
- `.agents/skills/` — Repo-specific Antigravity skills (`android17-ci-guard`, `surfaceflinger-color-safe`, `amoled-ui-motion`)

## Build & Verify
```bash
./gradlew testDebugUnitTest --stacktrace
./gradlew assembleDebug --stacktrace
./gradlew assembleRelease --stacktrace
```
Toolchain: JDK 17+ (21 recommended), Gradle `9.5.0`, AGP `9.3.2`, `compileSdk = 37`, `targetSdk = 37`, `minSdk = 34`, built-in Kotlin (`android.builtInKotlin` enabled; do NOT apply `org.jetbrains.kotlin.android`).
Shell helpers must be POSIX/bash only (no `python3`).

## Non-Negotiable Safety Rules
1. Never auto-fire unverified vendor binder codes (`1022`, `1023`, etc.) — probe-only.
2. Black-level offsets default locked to `0.0` so `#000000` AMOLED pixels stay off.
3. Clamp/reject degenerate matrices (NaN/Inf, all-zero, channel luminance `< 0.20`) unless Expert Override is enabled.
4. Extreme/raw matrices trigger a 10-second auto-revert countdown sending `1015 i32 0`.
5. Zero `INTERNET` permission, zero analytics, offline-first.
6. Never trigger a full reboot (clears temp root); reference Soft Reboot only.

## Skill Routing
- Build/Gradle/AGP/CI changes → read `.agents/skills/android17-ci-guard/SKILL.md`
- Matrix math, binder IPC, safety clamps → read `.agents/skills/surfaceflinger-color-safe/SKILL.md`
- Compose UI, AMOLED theme, motion, fold layout → read `.agents/skills/amoled-ui-motion/SKILL.md`
