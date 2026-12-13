# AGENTS.md — GamePulse

## Project mission
Build **GamePulse**, an Android-native companion app that monitors:
- Genshin Impact Original Resin.
- Wuthering Waves Waveplate and Waveplate Crystal storage.
- Clash of Clans upgrade timers for Home Village and Builder Base.

The app is a monitoring companion only. Do not automate gameplay, modify game memory, intercept protected traffic, bypass anti-cheat, or collect game passwords.

## User-approved UI direction
The user supplied `design-reference/aw.html` (Akasha Terminal) as a selective visual reference, not a template to clone.

### Approved concepts
- ColorOS 17-inspired Living Flow.
- Liquid Glass cards with translucent surfaces, fine luminous edges, restrained gradients, and ambient glow.
- Morphing floating pill bottom navigation, following the reference: inactive tabs are icon-only; the active tab expands to show its label.
- Circular resource rings, progress bars, large readable countdowns, and clear status labels.
- Spring-like transitions and subtle touch feedback.
- Dark and light themes.

### Required user controls
1. Liquid Glass intensity must be selectable at runtime:
   - `Minimal`: mostly solid surfaces, minimal glow, minimal blur/ambient effects.
   - `Balance`: medium translucency, soft glow, gradient edges. This is the default.
   - `Full`: stronger translucency, ambient glow, and richer depth. Keep text legible.
2. Game accent colors are adaptive by default and independent per game:
   - Genshin: warm gold / amber family.
   - Wuthering Waves: cyan / teal with a cool blue secondary.
   - Clash of Clans: green with a warm gold secondary.
3. Each game must allow custom primary and secondary colors. Validate HEX input and provide a reset-to-default action.
4. Bottom navigation follows the morphing pill concept from `aw.html` with five destinations: Home, Genshin, WuWa, Clash, Settings.
5. Settings must expose glass intensity, system/light/dark appearance, and per-game accent customization.

### Excluded reference content
Do not copy unrelated Akasha Terminal modules such as CPU/GPU monitor, battery monitor, networking, speed test, root/performance tweaks, DNS tools, hardware information, or its app-specific pages and branding.

## Technical baseline
- Native Android application.
- Kotlin + Jetpack Compose + Material 3.
- MVVM / repository boundary; keep domain calculations independent from Composables.
- Room for structured local data when data persistence is implemented.
- DataStore for user preferences, including theme and per-game accent overrides.
- Coroutines for asynchronous work.
- WorkManager for deferrable sync; AlarmManager for user-visible timer reminders where exact scheduling is permitted.
- Offline-first. The app must retain locally stored timers and operate without third-party APIs.
- Avoid unnecessary dependencies.

The starter currently targets compileSdk 37, targetSdk 36, minSdk 26, AGP 9.5.0, Gradle 9.6.0, Kotlin/Compose compiler plugin 2.4.10, and Compose BOM 2026.12.00. Verify installed JDK/SDK and current compatibility before changing the baseline.

## Data-source rules
- Never invent API endpoints, authentication rules, response schemas, or game capabilities.
- Label sources as Official, Community, Unofficial, Manual, Experimental, or Unavailable.
- Prefer supported official integrations where they genuinely expose the required fields.
- Treat HoYoLAB/community endpoints as potentially unofficial unless official documentation proves otherwise.
- Do not ask for or store game account passwords.
- Manual entry must remain available for Resin and Waveplate.
- CoC village export is a snapshot, not continuous server streaming. Display the import timestamp and allow re-import/manual correction.
- Do not claim CoC data is real-time server-synced unless an actual source supports it.
- If a provider stops working, preserve the last known local data and show a stale/offline state.

## Timer rules
- Use absolute timestamps as the source of truth; do not decrement counters as the persisted source of truth.
- Derive remaining time from `finishAt - now`.
- Handle process death, device reboot, timezone change, updated imports, timer completion, and duplicate notification prevention.
- Keep game mechanics/configuration separate from UI.
- Unit-test regeneration and completion calculations.

## Clash of Clans domain rules
Track Home Village and Builder Base separately.
- Home Village: builders, Laboratory, Pet House.
- Builder Base: Master Builder, Star Laboratory.
- Pet House belongs to Home Village; do not show it under Builder Base.
- Only parse fields present in a validated export or supplied by a verified provider.
- Do not infer an active upgrade merely from a building level.

## UI implementation rules
- Use reusable Compose components: GlassCard, GradientBackdrop, ResourceProgressRing, UpgradeProgressCard, MorphingPillNavigation, GameSegmentedControl, Demo/SourceStatusBadge.
- Keep all numbers readable at common phone widths; use tabular numerals for countdowns.
- Use adaptive layouts and test narrow screens.
- Avoid applying expensive blur to every component. The native Compose UI should reproduce the visual language with translucent layers, gradients, fine borders, and selectively blurred background orbs; never blur text to imitate CSS backdrop-filter.
- `Minimal`, `Balance`, and `Full` must be real runtime states, not separate hardcoded screens.
- Respect reduced-motion preferences where practical.
- Avoid constant animation when no state changes.
- Keep color contrast accessible in both themes and all intensity modes.
- Keep sample data visibly labeled `DEMO`; never present placeholder values as synchronized/live.

## Kilo Code workflow
1. Inspect the repository and installed JDK / Android SDK before changing build configuration.
2. Read `SPEC.md`, `PLAN.md`, and relevant files in `docs/` before implementation.
3. Work one phase at a time. Do not scaffold every planned feature in a single pass.
4. Before adding dependencies, explain why they are needed and check whether an existing dependency already covers the job.
5. Before API integration, document source, endpoint, authentication, schema, available fields, terms, rate limits, and failure behavior.
6. Keep provider adapters isolated from timer/domain logic and UI.
7. Write unit tests for all calculations and parsers.
8. Run Gradle build and relevant tests after each meaningful phase; report exact failures rather than claiming success.
9. Update documentation whenever architecture, source availability, or behavior changes.
10. Do not overwrite user design decisions without asking. The visual reference is inspiration, not an instruction to clone it.

## Git workflow
- This repository is connected to GitHub via the `origin` remote (`syaniprodev/GamePulse`).
- After finishing each task or meaningful change, commit automatically: stage only the intended files, write a Conventional Commits message (for example `feat: add resin timer card`), and push to `origin main` when the remote is reachable.
- Keep commits small and single-purpose. Never commit secrets, keystores, `local.properties`, or build output (see `.gitignore`).
- If verification fails or the task is incomplete, do not present the commit as a success; report the exact failure instead.
- Never amend history or force-push unless the user explicitly asks.
- Prefer GitHub Actions for any progress that can run there: builds, tests, lint, APK artifacts, and scheduled checks. Add or update workflows under `.github/workflows/` instead of relying on manual local runs.

## Current starter status
The initial Compose shell is a UI prototype with clearly labeled demo values. It is not yet connected to live game APIs, Room, OCR, the CoC export parser, or notification scheduling. Appearance and accent preferences already persist through DataStore. Implement the rest in the roadmap order.
