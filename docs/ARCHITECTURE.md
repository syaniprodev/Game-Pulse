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
