# GamePulse — Implementation Roadmap

## Phase 0 — Environment & source research
- Inspect installed JDK, Android SDK, Gradle, and available devices/emulators.
- Verify current build compatibility and SDK availability.
- Research each proposed game data source; maintain a source matrix with official/community/unofficial/manual status.
- Confirm exact export format and fields before writing a CoC parser.

**Exit criteria:** documented environment, verified source matrix, no invented endpoints.

## Phase 1 — UI shell & design system
- Finish Compose navigation shell and screen layouts.
- Implement Minimal / Balance / Full intensity modes.
- Implement System / Light / Dark appearance.
- Implement per-game primary/secondary HEX customization and reset.
- Persist appearance and accents using DataStore.
- Check accessibility, contrast, and narrow-screen layouts.

**Exit criteria:** all five destinations navigate; visual modes visibly differ; game accents are independently customizable and persist after restart.

## Phase 2 — Domain timer engine
- Add resource-regeneration domain models and configuration.
- Add absolute timestamp-based countdown calculations.
- Add upgrade timer engine and completion state.
- Add clock abstraction for deterministic tests.

**Exit criteria:** unit tests cover regeneration, threshold ETA, completion, time drift, and invalid values.

## Phase 3 — Local persistence & manual input
- Add Room entities/DAOs for resource snapshots and upgrade timers.
- Add repositories and manual edit flows.
- Add backup/export later, after schema stabilizes.

**Exit criteria:** app relaunch retains data; updates do not duplicate records; invalid inputs are rejected with clear messages. Verified by instrumented tests on an emulator (GitHub Actions, `Instrumented Tests` workflow).

## Phase 4 — Notification engine
- Implement notification channels and runtime permission flow.
- Implement scheduling, cancellation, de-duplication, and reboot recovery.
- Handle exact-alarm permission limitations and inexact fallback.

**Exit criteria:** tests/manual verification cover threshold and completion reminders, rescheduling, reboot, and permission denial.

## Phase 5 — Genshin / WuWa provider adapters
- Implement manual entry first.
- Evaluate official/HoYoLAB/community source availability and terms.
- Implement each adapter only after documenting endpoint/schema/auth/failure behavior.
- Add stale-data display and rate-limit/backoff handling.
- Optional screenshot import must require user-selected image and confirmation before saving parsed values.

**Exit criteria:** manual mode always works; provider status is transparent; tests use fixtures, not live accounts.

## Phase 6 — Clash import and tracking
- Obtain sanitized sample exports from user or documented source.
- Define versioned parser and field mapping.
- Validate before database update; keep prior data on parse failure.
- Track Home Village and Builder Base separately.
- Keep Pet House under Home Village.
- Implement re-import and manual timer correction.

**Exit criteria:** parser fixtures for supported export versions; malformed/unknown formats never corrupt local data.

## Phase 7 — Polish & release readiness
- Battery/background restrictions testing.
- UI performance and accessibility review.
- Offline behavior and backup/restore.
- GitHub Actions CI: build the APK on push/PR and upload it as a workflow artifact (`.github/workflows/build-apk.yml`).
- Release signing via GitHub secrets (keystore) and a signed release APK once a keystore exists.
- Update README and known limitations.

**Exit criteria:** stable build, tests pass, CI produces a downloadable APK artifact, permissions explained, no placeholder source presented as live.

## Remaining work order (user priority, recorded 2026-12-13)
Keep this order unless the user changes it:
1. Battery/background-restriction testing for alarms. **Partial:** `ReminderSchedulerTest` covers scheduling on the emulator. Record the device, OS, target and delivery times, and duplicate count in [the physical-device checklist](docs/BATTERY_TESTING.md). WorkManager testing applies only if periodic sync is added.
2. Release signing via GitHub secrets, then a signed release APK. **Blocked:** workflow and Gradle signing config are ready, but the keystore and secrets must come from the repository owner; see `docs/RELEASE_SIGNING.md`.
3. Check [known limitations](README.md#important-current-limitations) against the signed candidate. Record its commit, supported ABIs, APK size and test results. Verify an offline restart, backup and restore, and an update signed with the same key where a previous build exists.
4. Low priority: confirm the remaining Clash catalog IDs and `cnt` semantics against the real export fixture before upgrading the parser status from Experimental. **Partial:** `cnt` semantics are documented (idle copies; a timed row is one instance) and four IDs were cross-confirmed; 72 mostly cosmetic IDs stay unnamed and the parser remains Experimental.
