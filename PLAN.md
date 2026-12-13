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
1. Battery/background-restriction testing for alarms and WorkManager.
2. Accessibility, contrast, and narrow-screen audit; split UI state into ViewModels and one reusable component per file (technical debt from Phase 1). **Done:** see `docs/ACCESSIBILITY_AUDIT.md`; UI is now `GamePulseViewModel` plus one component per file, with androidTest coverage.
3. Release signing via GitHub secrets, then a signed release APK.
4. Update README and the known-limitations list.
5. Low priority: wait for a real Clash export fixture before upgrading the parser status from Experimental.
