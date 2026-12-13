# GamePulse

Android-native game resource and upgrade monitor. This repository is a **starter project** for VS Code + Kilo Code.

## Included
- Native Kotlin + Jetpack Compose app shell.
- Five-page morphing pill navigation.
- Demo dashboard cards for Genshin, WuWa, and Clash of Clans.
- Runtime Liquid Glass modes: Minimal / Balance / Full (Balance default).
- Dark/light theme switch.
- Independent adaptive primary/secondary accent customization for each game.
- Appearance, glass intensity, and per-game accents persisted via DataStore.
- Room persistence for resource snapshots and Clash upgrade timers.
- Manual input flows with validation for Resin, Waveplate, and Clash timers.
- Selective UI reference notes and the original user-supplied `aw.html` in `design-reference/`.
- Kilo Code instructions and staged roadmap.

## Important current limitations
The Home dashboard numbers are still mock/demo values and are labeled accordingly. Manual values saved from the Genshin, WuWa, and Clash screens persist locally. The Genshin and WuWa screens show provider classification, availability, and data age, but no remote provider is connected: HoYoLAB and the Kuro launcher require credentials and undocumented APIs. Clash export import is experimental: it validates confirmed entry fields, maps `data` IDs through a community-derived catalog, and uses the export timestamp for finish times. A real sanitized export fixture is still missing, so the schema is not officially verified. This starter does **not** yet include live game API integration or OCR. Notification reminders for resource thresholds and upgrade completion are scheduled from locally stored timestamps. Implement the remaining phases in `PLAN.md`.

## Open in VS Code
1. Extract the ZIP.
2. Open the extracted `GamePulse` folder in VS Code.
3. Open Kilo Code and ask it to read `AGENTS.md`, `SPEC.md`, `PLAN.md`, and `docs/` before editing.
4. Ensure JDK 17+ and Android SDK Platform 37 / Build Tools are installed.
5. The project is configured for AGP 9.5.0 + Gradle 9.6.0. To create the Gradle wrapper scripts/JAR on your machine, run `gradle wrapper --gradle-version 9.6.0 --distribution-type bin` from this folder if a compatible Gradle installation is available. Then use `gradlew.bat :app:assembleDebug` on Windows.

A helper script is provided at `tools/bootstrap-wrapper.ps1` for Windows. It requires a local `gradle` command.

## Build configuration baseline
- Android Gradle Plugin: 9.5.0
- Gradle distribution: 9.6.0
- Kotlin / Compose compiler plugin: 2.4.10
- Compose BOM: 2026.12.00
- compileSdk: 37 (minor 1)
- targetSdk: 36
- minSdk: 26
- Java compatibility: 17

Check the installed Android Studio / SDK toolchain before changing versions. The starter intentionally does not bundle the Android SDK or Gradle distribution.

## Local environment status (Phase 0 inspection)

Verified against the AGP 9.5 release notes: AGP 9.5 requires Gradle 9.6.0 (minimum and default), JDK 17, SDK Build Tools 36.0.0, and supports at most API level 37. The project baseline above matches those requirements.

Inspected machine (Windows, December 2026):

| Item | Found | Needed for this project |
|---|---|---|
| JDK | Not installed (`java` absent, `JAVA_HOME` empty) | JDK 17+ |
| Gradle | Not installed; no `gradlew`/wrapper JAR in the project | Gradle 9.6.0 (wrapper recommended) |
| Android SDK | `%LOCALAPPDATA%\Android\Sdk` | — |
| SDK Platform | `android-34` only | `android-37` (compileSdk 37) |
| Build Tools | `30.0.3`, `34.0.0` | `36.0.0` |
| platform-tools (adb) | Present; no devices attached | optional device/emulator |
| emulator | Not installed | optional |

Building on this machine is blocked until the JDK, Gradle wrapper, SDK Platform 37, and Build Tools 36.0.0 are installed. The SDK manager is available at `%LOCALAPPDATA%\Android\Sdk\cmdline-tools\latest\bin\sdkmanager.bat`.

## Suggested first Kilo Code task

> Read AGENTS.md, SPEC.md, PLAN.md, and docs/UI_DESIGN_SYSTEM.md. Inspect the project and my local JDK/Android SDK/Gradle environment. Do not implement game APIs yet. First review the Compose UI shell, fix any build issues, and make Glass modes, per-game color customization, and morphing navigation robust and responsive. Keep all sample values visibly marked DEMO. Report files changed and actual build/test results.

## Reference
`design-reference/aw.html` is for design analysis only. Do not embed it into the APK or copy its entire UI. See `docs/UI_DESIGN_SYSTEM.md` for the approved subset.
