# FoldColorLab 1.2.1 — Source Patch Notes

This source update implements the high-priority fixes identified in the DisplayClub / FoldColorLab review.

## Changes

### Matrix safety
- Gamut clipping is now part of `AntiBlackoutGuard.evaluate()`, not only a diagnostic report.
- Material clipping (5% or greater excursion) always enters the timed confirmation/revert flow, including when Expert Override is enabled.
- Severe clipping (15% or greater excursion) is rejected without Expert Override; with Expert Override it still requires timed confirmation.
- The analyzer evaluates all eight RGB-cube vertices, including black, so offsets that illuminate AMOLED black are detected.
- Low-luminance fallback matrices are checked for finite values, channel floors, clipping, and black-level shift; identity bypass is used if the candidate fails validation.
- Copying a SurfaceFlinger command now produces a bypass command while confirmation is pending or after validation/root-application failure.
- Confirmation cannot be accepted after an application failure; the app returns to the bypass path instead.

### Samsung settings baseline
- The app captures readable Samsung display settings before its first managed change.
- Restoration writes only values that were actually captured; unavailable values are never guessed.
- Custom RGB white-balance values are restored before the saved custom-mode enable flag.
- Vividness keys are restricted to the two supported Samsung key names used by the backend.
- Panic reset clears the DisplayClub matrix first, then applies the Stock Bypass profile's Vividness recommendation when automatic Vividness control is enabled.

### Profiles and startup
- Preset revision migration no longer overwrites existing profile IDs, including starter profiles edited by the user.
- Missing starter presets are appended without duplicating IDs.
- Corrupt profile JSON is backed up before a recovery seed file is written; if backup fails, the original file is left untouched.
- Startup repairs stale profile references to a valid Stock Bypass profile (or the first available profile if Stock Bypass is absent) so the UI and background monitor do not disagree.
- Deleting a profile reassigns active Cover / Inner references to a fallback profile.
- Automatic Cover / Inner switching serializes writes and drops superseded panel events.
- Automatic switching does not silently apply profiles that require interactive safety confirmation.

### Documentation and verification
- README now lists 11 starter profiles and describes the safety / restoration behaviour.
- `DEVICE_VALIDATION.md` contains a Fold 8 hardware verification checklist.
- Added regression tests for clipping thresholds, Expert Override confirmation, black-corner offset detection, safe fallback validation, and profile migration preservation.
- Version bumped to `1.2.1` (`versionCode 5`).

## Verification performed in this environment

- 25 pure Kotlin unit tests for the matrix engine and anti-blackout guard passed using a local Kotlin/JUnit-compatible harness.
- Preset migration preservation test passed (11 starter profiles plus one retained custom profile; no duplicate IDs).
- Kotlin parser check found no syntax diagnostics in the edited Android-dependent files.

## Not verified here

- The full Android Gradle build and Gradle-managed test task could not run because Gradle 9.5.0 was not present locally and this environment could not resolve `services.gradle.org` to download it.
- No physical `SM-F971B` / One UI 9 device was available. SurfaceFlinger transaction payload mode, Samsung settings writes/restoration, actual panel white point, gamut, clipping, brightness, and fold-transition behaviour must still be verified on the device using `DEVICE_VALIDATION.md`.

This is a patched source snapshot, not a signed or device-certified APK.
