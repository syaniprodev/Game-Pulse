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
- User-triggered HoYoLAB sync for Genshin Resin. The session cookie is stored encrypted with a device-bound Android Keystore key.
- Kuro launcher sync code for WuWa Waveplate (credential store, client, provider) and optional screenshot OCR code. Both are retained but currently hidden from the UI: the WuWa screen is manual-only, and Genshin offers HoYoLAB sync plus manual entry.
- In-app JSON backup/restore of local data through the system file picker.
- AlarmManager reminders for resource thresholds and Clash upgrade completion, with exact-alarm and battery-optimization status in Settings.
- Selective UI reference notes and the original user-supplied `aw.html` in `design-reference/`.
- Kilo Code instructions and staged roadmap.

## Important current limitations
- Home dashboard numbers are still mock/demo values and are labeled accordingly.
- Manual values saved from the Genshin, WuWa, and Clash screens persist locally in Room.
- HoYoLAB sync is implemented but unofficial: it uses the private daily-note endpoint with the user's own cookie, the DS signature profile is unconfirmed, and there is no background sync. See `docs/HOYOLAB_SYNC.md`.
- WuWa launcher sync is implemented but unofficial and currently not exposed in the UI: it uses the undocumented PC launcher widget endpoint with a user-supplied `oauthCode`, UID, and region. Kuro does not document the API. See `docs/WUWA_SYNC.md`.
- Screenshot OCR is implemented but currently not exposed in the UI: it uses the bundled ML Kit Latin model on-device and a conservative parser that requires a visible resource label. The image is never uploaded or saved, and nothing would be stored without confirmation. Exact in-game layouts are unverified. See `docs/SCREENSHOT_IMPORT.md`.
- Clash export import is experimental: it validates confirmed entry fields, maps `data` IDs through a community-derived catalog, and uses the export timestamp for finish times. A sanitized real export now backs the parser tests (`app/src/test/resources/coc/export_2026_12_v1.json`), but the schema is undocumented by Supercell, 72 of the 283 IDs in that fixture are still unnamed (mostly decorations, obstacles, and equipment), and `cnt` semantics rest on community documentation. See `docs/COC_IMPORT_FORMAT.md`.
- Clash of Clans: no OCR or live game API integration; timers come only from the in-game export snapshot and manual entry.
- Notification reminders are scheduled from locally stored timestamps with AlarmManager. Exact timing depends on the exact-alarm permission; without it alarms fall back to inexact delivery and may be delayed by Doze or OEM battery management. See `docs/BATTERY_TESTING.md` for the device checklist; a physical-device pass is still pending.

Implement the remaining phases in `PLAN.md`.

## Permissions
| Permission | Why |
|---|---|
| `POST_NOTIFICATIONS` | Resource threshold and upgrade completion reminders (Android 13+; requested at runtime). |
| `SCHEDULE_EXACT_ALARM` | Exact reminder timing on Android 12+. Without it the app uses inexact alarms. |
| `RECEIVE_BOOT_COMPLETED` | Rebuild alarms after reboot; time and timezone changes also trigger rescheduling. |
| `INTERNET` | HoYoLAB and Kuro launcher sync (user-triggered). Everything else works offline. |

No game account passwords are collected or stored. A HoYoLAB session cookie can be saved only by the user, is encrypted with a device-bound Android Keystore key, and is excluded from backups.

The screenshot import code (currently hidden from the UI) uses the system photo picker, so it needs no storage permission. OCR runs on-device; only a confirmed integer value would be saved.

## Backup and restore
Settings → Backup & restore writes a versioned JSON file of the Room data and appearance preferences through the Storage Access Framework, and restores one after confirmation. Restore merges by natural key: snapshots match on game/resource type, timers on village/category/item, and appearance settings are replaced. A malformed or oversized file is rejected before anything is written.

Android Auto Backup additionally covers the Room database and DataStore preferences (`app/src/main/res/xml/backup_rules.xml` and `data_extraction_rules.xml`). The HoYoLAB and Kuro launcher credential DataStore files are explicitly excluded because their Keystore keys never leave the device. Alarm bookkeeping is excluded because reminders are rebuilt from stored timestamps on first launch and after reboot.

## Battery and background behavior
The app uses no foreground service or continuous background work; reminders are one-shot AlarmManager alarms. Doze and aggressive OEM battery optimization can delay inexact alarms. Users can grant exact-alarm scheduling in system settings for precise timing, and Settings shows whether battery optimization restricts the app with a link to the system list. Instrumented alarm tests run in CI; real-device Doze/OEM checks follow `docs/BATTERY_TESTING.md`.

## CI and release signing
`.github/workflows/build-apk.yml` builds the debug APK, runs unit tests and instrumentation tests on an emulator, and uploads the debug APK on pushes to `main` and pull requests. `.github/workflows/instrumented-tests.yml` also runs the connected tests and uploads their reports. When a release keystore is configured the build workflow also produces a signed release APK; setup and verification steps are in `docs/RELEASE_SIGNING.md`. The keystore secrets are not configured yet, so only the debug APK is produced today.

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

Building on this machine is blocked until the JDK, Gradle wrapper, SDK Platform 37, and Build Tools 36.0.0 are installed. The SDK manager is available at `%LOCALAPPDATA%\Android\Sdk\cmdline-tools\latest\bin\sdkmanager.bat`. While the local toolchain is incomplete, GitHub Actions is the working build and test path for this repository.

## Suggested first Kilo Code task

> Read AGENTS.md, SPEC.md, PLAN.md, and docs/UI_DESIGN_SYSTEM.md. Inspect the project and my local JDK/Android SDK/Gradle environment. Do not implement game APIs yet. First review the Compose UI shell, fix any build issues, and make Glass modes, per-game color customization, and morphing navigation robust and responsive. Keep all sample values visibly marked DEMO. Report files changed and actual build/test results.

## Reference
`design-reference/aw.html` is for design analysis only. Do not embed it into the APK or copy its entire UI. See `docs/UI_DESIGN_SYSTEM.md` for the approved subset.
