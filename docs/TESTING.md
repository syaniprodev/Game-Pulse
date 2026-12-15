# Testing Strategy

## Build checks

Use the checked-in Gradle 9.6.0 wrapper with JDK 21 and Android SDK platform 37.1. Robolectric requires Java 21 for SDK 36. On Windows use `.\gradlew.bat` in place of `./gradlew`.

```bash
./gradlew :app:assembleDebug :app:assembleRelease
./gradlew :app:testDebugUnitTest :app:lintDebug --continue
```

`Build APK` uploads unit test and lint reports even on failure. Compare the APK byte counts in the job summary across runs for the same variant and signing state. The artifact download size includes ZIP compression. See [Release Signing](RELEASE_SIGNING.md) for the signing conditions.

## Unit tests
- Resin ETA / threshold ETA / cap handling.
- Waveplate ETA / threshold ETA.
- Crystal storage rules after verified mechanics are configured.
- Timer remaining-time calculation from absolute timestamps.
- Completed timer transition.
- Invalid / past / missing timestamps.
- Duplicate notification-key generation.
- Accent HEX parsing and validation.
- Manual entry validation (blank, non-numeric, out-of-range resource values, timer minutes, item names).
- Duration formatting for countdowns.
- Entity / domain mapping round trips and corrupt-row dropping.
- Check parser changes against the sanitized village export in `app/src/test/resources/coc/export_2026_12_v1.json` and synthetic cases for invalid fields and unsupported formats.
- Backup codec round trip, version/format rejection, duplicate-key rejection, invalid accent HEX, unknown enum values, and category/village mismatch.
- Clash structural parser: section grouping, export timestamp, timer mapping, catalog names, section-based village/category, duplicate data-ID naming, malformed JSON, missing `data`, invalid field types, empty/inactive entries, and unknown entry fields.
- Upgrade timer village/category invariants, including Pet House only in Home Village.
- HoYoLAB adapter: DS formulas (gen1/gen2 sorted query), daily-note parsing (string/number recovery time, login rejection, malformed payloads, resin above cap), credential validation, client URL/header construction with a fake transport, profile fallback on login rejection, and snapshot mapping (server maximum, absolute timestamp, SYNCED status, previous data kept on failure).
- Screenshot OCR parser: label requirement, `current/max` and lone-number extraction, excluded Resin variants, recovery-timer and percentage stripping, ambiguous lines, configured-maximum validation, screen/local maximum mismatch, crystal separation, deduplication, and negative numbers.
- Screenshot snapshot provider: confirmed value saved with the `screenshot-ocr` source id, `MANUAL` status, absolute timestamp, and configured maximum.
- Notification engine under Robolectric (JVM, no emulator): `ReminderSchedulerTest` (alarm diff, changed/dropped alarms, persisted state, delivered codes, legacy migration), `ReminderReceiverTest` (invalid code, permission denial, fallback content, Room revalidation after timer deletion), and `BootReceiverTest` (irrelevant actions ignored, boot re-plan from Room).

## Integration tests
- Room insert/update/delete and migration (requires an Android device or emulator).
- Unique-index upsert behavior for resource snapshots and upgrade timers.
- DataStore appearance and accent persistence.
- HoYoLAB credential store round trip with the Android Keystore codec (requires a device or emulator; the codec cannot run on the JVM).
- Alarm scheduling/cancellation, diff replacement, and persisted state: `ReminderSchedulerTest` (androidTest against the real `AlarmManager` on the CI emulator). Reboot restoration, Doze, battery saver, and OEM restrictions remain manual; see `docs/BATTERY_TESTING.md`.
- Import transaction rollback on malformed data.

## UI tests
- Five-tab morphing navigation.
- Glass intensity selection.
- Dark/light/system theme.
- Per-game accent editing and reset.
- Home Village / Builder Base switching.
- Accessibility and narrow screen layouts.
- Screenshot import: photo picker, ML Kit OCR, candidate selection, and confirmation before saving (requires a device or emulator; there is no automated test yet).

## Truthfulness
All demo values must display a DEMO or Preview marker. Tests must not use actual user credentials or live game account sessions.

## Instrumentation (androidTest)

Data layer (runs against a real Android runtime):
- `RoomIntegrationTest`: natural-key upserts for snapshots and timers, Flow emission,
  source-scoped replacement, and null-village lookup.
- `SettingsDataStoreIntegrationTest`: appearance and accent persistence through the
  production DataStore, plus restore semantics.
- `BackupRoundTripIntegrationTest`: export then restore, merge that keeps other keys,
  and malformed backups leaving local data unchanged.

Compose UI:
- `MorphingPillNavigationTest`: all five destinations expose an accessible name, only
  the active one is selected, and a click reports the destination.
- `GameSegmentedControlTest`: radio role, selected state, 48 dp minimum touch target,
  and click reporting - also with no preselection.
- `ResourceRingTest`: value content description and `ProgressBarRangeInfo`, including
  out-of-range progress clamping.
- `UpgradeTimerCardTest`: category, item name and remaining time render; correction and
  delete actions are reachable and at least 48 dp tall.

Run with `./gradlew :app:connectedDebugAndroidTest` on a device or emulator. Only
`Instrumented Tests` runs the API 34 emulator in CI and uploads the available HTML
and XML results as `connected-test-reports`, including on failure.

## Manual battery/background checks (physical device)

CI checks alarm scheduling. Test Doze and vendor battery restrictions on a phone
when notification or timer behavior changes. See [Battery testing](BATTERY_TESTING.md).
- Set battery usage for GamePulse to "Restricted" (or enable an OEM "deep sleep" mode), schedule a reminder, lock the phone, and confirm it still arrives (it may be late).
- Toggle exact-alarm permission off and confirm Settings explains the inexact fallback and reminders still schedule.
- Reboot with a pending reminder and confirm it is rescheduled.
- Change the date, time, or timezone and confirm reminders are replanned.
- Force-stop the app and confirm reminders resume after reopening it.
