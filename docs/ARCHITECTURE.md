# Architecture Notes

## Dependency direction

`presentation -> domain <- data`

- Presentation observes UI state and invokes use cases.
- Domain owns game resource rules, ETA math, timer semantics, and repository contracts.
- Data owns Room, provider adapters, and file import parsing.
- Core provides clock abstraction, scheduling, validation, and logging.

## Rules
- No API call from a Composable.
- No persistent timer represented by a decrementing counter.
- Use `finishAt` absolute timestamps and derive remaining time from the current clock.
- Every provider returns normalized domain models, not provider-specific JSON into UI.
- Preserve previous valid records on import or sync failure.
- Represent unknown fields as unknown/null, never fabricated.

## Suggested packages as the project grows

```text
com.gamepulse
├── core
│   ├── time
│   ├── notification
│   ├── validation
│   └── logging
├── data
│   ├── local
│   ├── remote
│   │   ├── hoyolab
│   │   ├── wuwa
│   │   └── coc
│   ├── importer
│   └── repository
├── domain
│   ├── model
│   ├── repository
│   └── usecase
└── ui
    ├── components
    ├── home
    ├── genshin
    ├── wuwa
    ├── clash
    ├── settings
    └── theme
```

Create packages only when implementation reaches the relevant phase; avoid empty speculative modules.

## Local persistence (Phase 3)

- Room database `gamepulse.db` with `ResourceSnapshotEntity` and `UpgradeTimerEntity`.
- `ResourceSnapshotEntity` has a unique index on `(game, resourceType)`; saving replaces the latest row instead of appending duplicates.
- `UpgradeTimerEntity` has a unique index on `(villageType, category, itemName)`; the DAO saves inside a transaction by looking up the existing row first.
- Instants are stored as epoch milliseconds and regeneration intervals as seconds. Remaining time is always derived from the stored absolute timestamps.
- `ResourceSnapshotDao` and `UpgradeTimerDao` expose Flow-based reads; `RoomResourceRepository` and `RoomUpgradeTimerRepository` map entities to domain models and convert platform errors into `DataError` at the repository boundary.
- Rows with unknown enum values or invalid stored data are dropped during mapping instead of crashing the Flow.
- Manual input values are validated by `ManualEntryValidator` before a domain model is constructed; domain constructors keep their own invariants as a second line of defense.
- Database schema JSON is exported to `app/schemas` on the first Gradle build and should be committed once generated.

## Clash import (Phase 6, partial)

- `data/importer/CocExportParser` validates the pasted export structurally and returns sections keyed by JSON path, plus the root export timestamp when present.
- `CocDataCatalog` maps `data` IDs to names and village. It is derived from the MIT-licensed `clash-of-clans-data` package and cross-checked against a second community mapping; attribution is in `docs/THIRD_PARTY_NOTICES.md`.
- `CocTimerMapper` derives village suggestions and timer categories from the confirmed section type, and computes `finishAt` from the export timestamp instead of the paste time.
- The UI pre-fills suggested villages per section and lets the user override them. Unknown sections still require an explicit choice. `CocExportSection.incompatibleCategory` blocks assignments that would break a category/village invariant (such as Pet House in Builder Base) before timer construction.
- The import card accepts pasted JSON or a document chosen through the Storage Access Framework; the file is read locally with a bounded character budget (2,000,000) and never uploaded.
- `replaceBySource("coc-export", timers)` runs delete-and-insert in one Room transaction, so re-import replaces imported rows while manual timers survive, and failures keep the previous snapshot.
- `UpgradeTimer` rejects `PET_HOUSE`, `LABORATORY`, and `BUILDER` outside Home Village, and `MASTER_BUILDER`/`STAR_LABORATORY` outside Builder Base.
- A real sanitized export fixture is still required before claiming official schema support.

## Providers and source freshness (Phase 5)

- `ManualResourceProvider` is the enabled adapter for Genshin Resin and WuWa Waveplate. It centralizes `sourceId = "manual"`, `SyncStatus.MANUAL`, and the clock-based `observedAt` timestamp before calling `ResourceRepository.save`.
- `ProviderStatusCatalog` is the single source of provider classification and availability. The Genshin screen currently shows manual input plus HoYoLAB; the WuWa screen shows manual input only. The Kuro launcher and screenshot OCR entries stay registered but are filtered out of those screens (December 2026).
- `SourceFreshness` derives snapshot age from `observedAt` and relabels only `SYNCED` snapshots as `STALE` after one hour. Manual, offline, and unknown statuses keep their stored meaning. The one-hour window is a display policy, not a data-validity rule.

## HoYoLAB provider (Genshin, user-triggered)

- `data/remote/hoyolab` isolates the unofficial provider: `HoYoLabDs` (Dynamic Secret variants), `HoYoLabDailyNoteParser` (tolerant JSON parsing with typed errors), `HoYoLabHttpTransport` (`HttpURLConnection`, no extra HTTP dependency), `HoYoLabClient` (request headers and one-profile fallback), `HoYoLabCredentialStore`, and `HoYoLabResourceProvider`.
- The cookie is encrypted by `core/security/KeystoreSecretCodec` (AES-GCM with a non-exportable Android Keystore key) and stored in a separate DataStore file (`gamepulse_hoyolab`). It is not part of backup/restore and is never logged.
- `HoYoLabResourceProvider` maps the daily note to a normal Resin `ResourceSnapshot`: `maximumValue` comes from the server's `max_resin`, `observedAt` is the device clock, `sourceId = "hoyolab"`, and `syncStatus = SYNCED`. Any failure returns a typed `HoYoLabError` and leaves the previous snapshot untouched.
- Sync is user-triggered from the Genshin screen. No WorkManager polling is registered, because the documented rate limit is roughly 30 accounts/day per cookie.
- The endpoint is private and the DS profile is unconfirmed; `docs/HOYOLAB_SYNC.md` records sources, open questions, and failure behavior.
- Remote sync, credential storage, and rate-limit/backoff remain unimplemented until a verified endpoint, authentication flow, and sanitized response fixture exist.

## Screenshot OCR (Phase 5, optional)

- `data/ocr/OcrEngine` is the OCR contract (`suspend fun recognize(uri): OcrResult`); `MlKitOcrEngine` is the Android implementation using the bundled ML Kit Latin model. The image URI is read locally and never uploaded or persisted.
- `data/ocr/ScreenshotValueParser` is pure Kotlin: it requires a visible resource label, prefers `current/max`, strips time and percentage tokens, skips ambiguous lines, and rejects values above the configured maximum. It has JVM unit tests and no Android dependency.
- `data/provider/ScreenshotResourceProvider` stores a confirmed value with `sourceId = "screenshot-ocr"` and `SyncStatus.MANUAL`, because the value is user-confirmed rather than provider-synced. The configured maximum is used, not a number read from the image.
- `GamePulseViewModel` still owns the OCR engine and the screenshot provider, but the Compose card in `ui/components/ScreenshotImportCard.kt` is currently not wired into any screen. The card uses the photo picker, shows every candidate with its raw OCR line, and calls the provider only after an explicit **Simpan** tap. No image or OCR text is written to Room or logs.
- Design, privacy, and limitations: `docs/SCREENSHOT_IMPORT.md`.

## Notification engine (Phase 4)

- `domain/reminder/ReminderPlanner` derives resource threshold (80/90/100%) and upgrade completion reminders from absolute timestamps. Request codes come from a `RequestCodeAllocator`; `ReminderRequestCodeStore` allocates them sequentially and persists them in SharedPreferences, so re-planning replaces instead of duplicating alarms without 32-bit hash collisions.
- `core/notification/ReminderScheduler` owns AlarmManager scheduling: exact alarms when the platform permits, `setAndAllowWhileIdle` inexact fallback otherwise. It applies each plan as a diff under a process lock (cancel changed/dropped, schedule new/changed), persists state after scheduling, migrates legacy alarms, and clears delivered notifications for dropped codes.
- `ReminderReceiver` revalidates the reminder against Room at delivery (deleted or rescheduled timers, resources below threshold), posts to the `resource_alerts` / `upgrade_alerts` channels with a deep link to the matching tab, and drops a reminder when notification permission is missing. `BootReceiver` re-plans after boot, time change, timezone change, app update, or exact-alarm permission change from Room data.
- Android 13+ notification permission and Android 12+ exact-alarm permission are surfaced in Settings; denial keeps inexact reminders working.

## UI layer (Phase 1 split)

`ui/GamePulseApp.kt` is now a thin root: it resolves the ViewModel, computes the theme
and accent map, hosts the five-tab `AnimatedContent` shell and the floating navigation.

- `ui/AppViewModel.kt` (`GamePulseViewModel`, `AndroidViewModel`) owns settings,
  resource snapshots and upgrade timers as `StateFlow`s and exposes every persistence
  action (manual value, timer save/delete/correct/import, backup/restore, accent and
  appearance updates). Reminder re-planning moved from a composable `LaunchedEffect`
  into the ViewModel so it survives configuration changes.
- `ui/model/Appearance.kt` holds `ThemeMode`, `GlassMode`, `GameAccent` and defaults.
- `ui/components/` has one reusable component per file (`GlassCard`, `ResourceRing`,
  `MorphingPillNavigation`, `GameSegmentedControl`, `UpgradeTimerCard`,
  `ResourceCard`, `StatusBadge`, `DemoBadge`, `SmallMetric`, `AmbientBackground`,
  `AppHeader`, `ScreenHeader`, `AccentEditor`, `NotificationSettingsCard`,
  `HoYoLabSyncCard`, `WuwaSyncCard`, `ScreenshotImportCard`, `CocImportCard`,
  `TimerCorrectionDialog`).
- `ui/screens/` holds `HomeScreen`, `ResourceDetailScreen`, `ClashScreen` and
  `SettingsScreen`.
- `ui/util/` holds `HexColor`, `Formatting`, `NowTicker`, `Motion` and `TouchTarget`.

Composables stay free of repositories; the accessibility and visual audit is recorded
in `docs/ACCESSIBILITY_AUDIT.md`.
