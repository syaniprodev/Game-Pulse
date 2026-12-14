# GamePulse — Product & Technical Specification

**Status:** Product requirements and implementation notes
**App type:** Android-native companion application  
**Package:** `com.gamepulse`

## 1. Product goal

Provide one place to see game resource regeneration and construction/research timers, with notifications near completion. The product is offline-first and supports automatic data sources when verifiably available, plus manual correction.

## 2. Supported games

### Genshin Impact
- Current Original Resin and configured maximum.
- Regeneration rate and estimated time to threshold/full.
- Source status and last successful sync time.
- User-defined notification thresholds.
- Input paths: verified HoYoLAB integration where possible, verified community provider where appropriate, manual input, optional user-selected screenshot OCR with confirmation.

Initial known mechanics for configuration/testing: cap 200, regeneration 1 Resin per 8 minutes. Keep mechanics configurable and revalidate before release.

### Wuthering Waves
- Current Waveplate and configured maximum.
- Waveplate Crystal storage tracked separately.
- Estimated time to threshold/full and storage milestone.
- Source status and last successful sync time.
- User-defined notification thresholds.
- Input paths: manual input first, optional screenshot OCR with confirmation, and provider adapters only after verification.

Initial known mechanics for configuration/testing: Waveplate cap 240, regeneration 1 per 6 minutes. Crystal behavior/cap must be independently verified and configurable; never assume a provider exposes it.

### Clash of Clans

#### Home Village
- Active builders and their upgrade timers.
- Laboratory research timer.
- Pet House upgrade timer.

#### Builder Base
- Master Builder upgrade timer.
- Star Laboratory research timer.

Data input:
- Import a user-initiated village export or structured data file when available.
- Validate before applying.
- Preserve previous data if parsing fails.
- Record importedAt and data source.
- Allow manual start/finish correction and re-import.

CoC export is treated as a snapshot. Countdown is computed locally from timestamps. Re-import after potion use, speedups, or starting a new upgrade.

## 3. User experience & navigation

Five destinations using a floating morphing pill navigation:
1. Home
2. Genshin
3. WuWa
4. Clash
5. Settings

Navigation behavior:
- Inactive destination: icon only.
- Active destination: icon + label, animated width/indicator.
- Must remain usable on narrow mobile screens and with accessibility font scaling.

### Home
- Overview cards for Genshin, WuWa, and CoC.
- Next completion / next resource milestone.
- Source freshness and status.
- Every placeholder value must show a Demo label until real data is connected.

### Genshin and WuWa pages
- Main resource ring.
- Current / maximum value.
- Time until configured thresholds and full.
- Regeneration explanation.
- Data source and last sync.
- Notification configuration.
- Manual adjust / sync actions when implemented.

### Clash page
- Segmented selector: Home Village / Builder Base.
- Active progress cards with category, item, level transition when known, completion timestamp, remaining time, and source freshness.
- Import / refresh / manual correction.
- Separate available/idle builders from active upgrades when reliable data exists.

### Settings
- Liquid Glass intensity selector: Minimal / Balance / Full.
- Appearance: System / Light / Dark.
- Per-game adaptive accents with custom primary and secondary HEX values.
- Reset each game to its default accent palette.
- Notification categories and quiet hours when notification engine exists.
- Provider / account management only when a verified provider is implemented.

## 4. Approved visual system

Reference file: `design-reference/aw.html`.

Take selected visual ideas only:
- Liquid Glass cards, fine luminous borders, subtle inner highlights.
- Gradient mesh / ambient background glow.
- Floating morphing pill navigation.
- Large timer typography, progress rings, progress bars.
- Soft spring transitions and press feedback.
- Dark/light appearance and custom accent colors.

Do not copy reference branding, source code wholesale, hardware monitor pages, root tweaks, battery/network pages, speed tests, or unrelated interactions.

### Glass intensity behavior

| Mode | Surface | Edge / glow | Motion |
|---|---|---|---|
| Minimal | Nearly solid, low transparency | Fine border, almost no glow | Short and restrained |
| Balance | Medium translucency | Soft gradient edge and ambient glow | Gentle spring |
| Full | More transparent layered surfaces | Stronger edge highlight and ambient lighting | Richer but not continuous |

Default: Balance.

Native Compose does not provide CSS `backdrop-filter` as a direct one-line equivalent. Recreate the intended look with translucent surfaces, layered gradients, subtle shadows, and selectively blurred background decoration. Keep all text sharp.

### Game accent defaults

- Genshin: gold / amber.
- WuWa: cyan / teal + cool blue.
- Clash: green + warm gold.

Users can override each game's primary and secondary accent independently. Accent choices must not change global semantic status colors (success, warning, error).

## 5. Architecture

- Presentation: Compose screens, reusable components, ViewModels/UI state.
- Domain: models, use cases, regeneration calculations, timer calculations, notification rules.
- Data: Room, DataStore, provider adapters, import parsers, repositories.
- Core: time abstraction, notification scheduling, logging, validation.

Keep modules/provider implementations isolated. Do not let Composables calculate or own persistent timer state.

## 6. Data model requirements

### ResourceSnapshot
- id
- game
- resourceType
- currentValue
- maximumValue
- regeneratedAt / observedAt
- regenerationIntervalSeconds
- sourceId
- syncStatus

### UpgradeTimer
- id
- accountId (optional local profile reference)
- villageType
- category
- itemName
- levelBefore / levelTarget (nullable)
- startedAt (nullable if unavailable)
- finishAt
- importedAt / updatedAt
- sourceId
- confidence/status

Persist absolute timestamps. Remaining time is derived at render/schedule time.

### GameAccentPreference
- gameId
- primaryHex
- secondaryHex
- updatedAt

### AppAppearancePreference
- glassMode: MINIMAL | BALANCE | FULL
- themeMode: SYSTEM | LIGHT | DARK

## 7. Notifications

- Resin and Waveplate configurable thresholds.
- Crystal storage milestones when supported.
- CoC builder, Laboratory, Pet House, Master Builder, and Star Laboratory completion reminders.
- Unique IDs per game/account/resource/timer/threshold.
- Cancel and reschedule after data changes.
- Recreate eligible alarms after reboot and timezone changes.
- Ask runtime permission on Android 13+.
- Prefer exact scheduling only when permission/platform rules allow; provide an inexact fallback and explain possible delay.
- WorkManager is for deferrable sync, not precise countdown alarms.

## 8. Privacy and safety

- Local-first storage.
- Never collect game passwords.
- Never silently upload export files or screenshots.
- Explain what data is sent before any remote sync.
- Encrypt sensitive provider tokens if a verified integration ever requires them.
- No gameplay automation, memory modification, packet interception, or anti-cheat bypass.

## 9. Implementation status

Room persists resource snapshots and upgrade timers. DataStore persists appearance preferences. Backup and restore use the system file picker. AlarmManager schedules reminders from absolute timestamps. Physical-device delivery under battery restrictions still needs verification.

The Genshin tab supports manual input and user-triggered unofficial HoYoLAB sync. WuWa uses manual input. Screenshot OCR and Kuro sync are hidden. Clash supports manual timers and experimental export snapshots. See [current limitations](README.md#important-current-limitations) for source availability and [the roadmap](PLAN.md) for outstanding checks.
