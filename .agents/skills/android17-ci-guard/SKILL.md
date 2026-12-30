---
name: android17-ci-guard
description: Build toolchain, AGP 9.3.2, Gradle 9.5.0, built-in Kotlin, API 37, and GitHub Actions APK signing guardrails for FoldColorLab.
---

# Android 17 CI Guard

Use this skill whenever editing Gradle files, `gradle/libs.versions.toml`, `AndroidManifest.xml`, ProGuard/R8 rules, or `.github/workflows/build-apk.yml`.

## Toolchain Invariants
- **Gradle wrapper:** `9.5.0` (`gradle-9.5.0-bin.zip`)
- **AGP:** `9.3.2` (`com.android.application`)
- **SDK levels:** `compileSdk = 37`, `targetSdk = 37`, `minSdk = 34`
- **JDK:** 17+ (`JavaVersion.VERSION_17`)
- **Built-in Kotlin (AGP 9.x):**
  - Do **not** apply `org.jetbrains.kotlin.android` alongside `com.android.application` — AGP 9 enables built-in Kotlin (`kotlin-gradle-plugin` bundled at `2.2.10` in AGP `9.3.2`).
  - Match `org.jetbrains.kotlin.plugin.compose` and `org.jetbrains.kotlin.plugin.serialization` to AGP's bundled Kotlin version (`2.2.10`) so there is no compiler plugin mismatch.
- **Root IPC dependencies:**
  - `com.github.topjohnwu.libsu:core:6.0.0`
  - `com.github.topjohnwu.libsu:service:6.0.0`
  - Ensure `maven { url = uri("https://jitpack.io") }` is declared in `settings.gradle.kts` under `dependencyResolutionManagement`.

## CI Workflow Rules (`.github/workflows/build-apk.yml`)
- Run on `push` (to `main`), `pull_request`, and `workflow_dispatch`.
- Run `./gradlew testDebugUnitTest`, `./gradlew assembleDebug`, and `./gradlew assembleRelease`.
- Support PKCS12 (`.p12` / `.jks`) signing via GitHub Actions secrets:
  - `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`
- If signing secrets are absent, fall back cleanly to unsigned release + debug APK artifacts (never fail CI when secrets are unset).
- Avoid `python3` in any shell steps or helper scripts — use pure POSIX/bash only.

## Verification Checklist
1. `./gradlew testDebugUnitTest --stacktrace` passes.
2. `./gradlew assembleDebug --stacktrace` produces `app/build/outputs/apk/debug/app-debug.apk`.
3. `AndroidManifest.xml` contains **no** `android.permission.INTERNET` and declares foreground service type appropriately for API 37 (`specialUse` with property justification).
