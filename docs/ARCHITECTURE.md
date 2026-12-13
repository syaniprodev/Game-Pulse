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
