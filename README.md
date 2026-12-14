# GamePulse

GamePulse is an offline-first Android monitor for Genshin Impact Resin, Wuthering Waves Waveplate and Clash of Clans upgrades. Start with manual entry on a game tab. Clash also accepts village exports. Re-import after starting or accelerating an upgrade.

## Included
- Native Kotlin + Jetpack Compose app shell.
- Five-page morphing pill navigation.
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
- Use the game tabs to check saved values. Cards labeled `DEMO` contain examples. Room keeps the latest local data when offline or when a refresh fails.
- HoYoLAB sync is implemented but unofficial: it uses the private daily-note endpoint with the user's own cookie, the DS signature profile is unconfirmed, and there is no background sync. See `docs/HOYOLAB_SYNC.md`.
- WuWa launcher sync is implemented but unofficial and currently not exposed in the UI: it uses the undocumented PC launcher widget endpoint with a user-supplied `oauthCode`, UID, and region. Kuro does not document the API. See `docs/WUWA_SYNC.md`.
- Screenshot OCR is implemented but currently not exposed in the UI: it uses the bundled ML Kit Latin model on-device and a conservative parser that requires a visible resource label. The image is never uploaded or saved, and nothing would be stored without confirmation. Exact in-game layouts are unverified. See `docs/SCREENSHOT_IMPORT.md`.
- Clash export import is experimental: it validates confirmed entry fields, maps `data` IDs through a community-derived catalog, and uses the export timestamp for finish times. A sanitized real export now backs the parser tests (`app/src/test/resources/coc/export_2026_12_v1.json`), but the schema is undocumented by Supercell, 72 of the 283 IDs in that fixture are still unnamed (mostly decorations, obstacles, and equipment), and `cnt` semantics rest on community documentation. See `docs/COC_IMPORT_FORMAT.md`.
- Clash of Clans: no OCR or live game API integration; timers come only from the in-game export snapshot and manual entry.
- Notification reminders are scheduled from locally stored timestamps with AlarmManager. Exact timing depends on the exact-alarm permission; without it alarms fall back to inexact delivery and may be delayed by Doze or OEM battery management. See `docs/BATTERY_TESTING.md` for the device checklist; a physical-device pass is still pending.

See [release checks and remaining work](PLAN.md).

## Permissions
| Permission | Why |
|---|---|
| `POST_NOTIFICATIONS` | Resource threshold and upgrade completion reminders (Android 13+; requested at runtime). |
| `SCHEDULE_EXACT_ALARM` | Exact reminder timing on Android 12+. Without it the app uses inexact alarms. |
| `RECEIVE_BOOT_COMPLETED` | Rebuild alarms after reboot; time and timezone changes also trigger rescheduling. |
| `INTERNET` | User-triggered HoYoLAB sync. Manual entry, local timers and imports work offline. |

No game account passwords are collected or stored. A HoYoLAB session cookie can be saved only by the user, is encrypted with a device-bound Android Keystore key, and is excluded from backups.

The screenshot import code (currently hidden from the UI) uses the system photo picker, so it needs no storage permission. OCR runs on-device; only a confirmed integer value would be saved.

## Backup and restore
Settings → Backup & restore writes a versioned JSON file of the Room data and appearance preferences through the Storage Access Framework, and restores one after confirmation. Restore merges by natural key: snapshots match on game/resource type, timers on village/category/item, and appearance settings are replaced. A malformed or oversized file is rejected before anything is written.

Android Auto Backup additionally covers the Room database and DataStore preferences (`app/src/main/res/xml/backup_rules.xml` and `data_extraction_rules.xml`). The HoYoLAB and Kuro launcher credential DataStore files are explicitly excluded because their Keystore keys never leave the device. Alarm bookkeeping is excluded because reminders are rebuilt from stored timestamps on first launch and after reboot.

## Battery and background behavior
The app uses no foreground service or continuous background work; reminders are one-shot AlarmManager alarms. Doze and aggressive OEM battery optimization can delay inexact alarms. Users can grant exact-alarm scheduling in system settings for precise timing, and Settings shows whether battery optimization restricts the app with a link to the system list. Instrumented alarm tests run in CI; real-device Doze/OEM checks follow `docs/BATTERY_TESTING.md`.

## CI and release signing
Open [GitHub Actions](https://github.com/syaniprodev/Game-Pulse/actions) to check the commit, test results and artifacts for a build. For distribution, follow [release signing](docs/RELEASE_SIGNING.md) and verify the certificate on the signed APK. Keep the signing key and passwords outside the repository.

[Build 49218429611](https://github.com/syaniprodev/Game-Pulse/actions/runs/49218429611) at `f03c9e2` passed the debug build, unit tests and emulator tests. The extracted debug APK was 59,060,355 bytes (59.06 MB). Its download ZIP was 34,532,724 bytes. The signed release step was skipped. Measure each release APK directly and compare builds with the same supported ABIs. Installed storage usage varies by device.

## Open in VS Code
1. Open the checkout root in VS Code. Configure JDK 21 for the SDK 36 Robolectric tests and point `ANDROID_HOME` at the Android SDK.
2. Install `platforms;android-37.1`, `build-tools;36.0.0` and `platform-tools` with the Android SDK Manager.
3. Run the checks below from the project root. Use `./gradlew` on Linux or macOS and `.\gradlew.bat` on Windows. For a checkout missing the wrapper scripts or JAR, use an installed Gradle 9.6.0 with `gradle` in place of the wrapper.

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
./gradlew :app:connectedDebugAndroidTest
```

The second command requires a connected Android device or emulator. Look in `app/build/outputs/apk/debug/` for the debug APK. Follow the [device checklist](docs/BATTERY_TESTING.md) to verify reminders under battery restrictions.

## Build configuration baseline
- Android Gradle Plugin: 9.5.0
- Gradle distribution: 9.6.0
- Kotlin / Compose compiler plugin: 2.4.10
- Compose BOM: 2026.12.00
- compileSdk: 37 (minor 1)
- targetSdk: 36
- minSdk: 26
- Java compatibility: 17

## Reference
`design-reference/aw.html` is for design analysis only. Do not embed it into the APK or copy its entire UI. See `docs/UI_DESIGN_SYSTEM.md` for the approved subset.
