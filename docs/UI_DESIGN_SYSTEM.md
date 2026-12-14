# UI Design System

## Source of inspiration
`../design-reference/aw.html` (Akasha Terminal) is the user's supplied visual reference. It is not a complete UI specification and must not be cloned.

## Design character
ColorOS 17-inspired Living Flow + Liquid Glass + gaming dashboard. Clean data hierarchy first; decorative effects second.

## Design tokens (starter values)

### Geometry
- Main page horizontal inset: 18dp.
- Card corner radius: 24–28dp.
- Pill navigation height: about 54dp including inner padding.
- Main card inner padding: 16–20dp.
- Tap target: at least 48dp where practical.

### Typography
- Page heading: 22–26sp, semibold/bold.
- Card title: 14–16sp, semibold.
- Home countdowns use monospace tabular numerals (`tnum`) at 24sp for resources and 16sp for the next Clash finish.
- Supporting labels: 10–12sp; do not go below readable accessibility sizes.

### Glass modes
- Minimal: near-opaque fill, subtle stroke, low shadow, no decorative animated glow.
- Balance (default): translucent layered fill, gradient edge, gentle glow.
- Full: stronger translucent fill, richer highlights and ambient background orbs.

Do not blur card text. Do not simulate backdrop blur by applying blur to the entire card. Use blur only on decorative background shapes.

### Adaptive accents
- Genshin: warm gold / amber.
- WuWa: cyan / teal + blue.
- Clash: green + warm gold.
- Each game's primary and secondary values are independently editable in Settings.
- Accent colors decorate game-specific cards and progress rings. Global success/warning/error colors remain semantic and consistent.

### Navigation
Five destinations: Home, Genshin, WuWa, Clash, Settings.
Inactive tabs show icon only. Active tab expands to show label. Use a floating dark/light glass pill, subtle active background, and spring width transition. Ensure smaller screens can fit the pill without clipping.

## Home overview
The 6dp amber dot and `Lokal` label identify the local dashboard. Each resource card shows its own source, observation time and effective status, including `STALE` or `OFFLINE` when known.

- Resin and Waveplate rings show the estimated current value against the stored maximum. The countdown can wrap below the ring on narrow screens. TalkBack exposes the value and progress without announcing every tick.
- Empty cards prompt for input and open the matching monitor. A separate Waveplate Crystal observation appears only when saved, with its own value, source, status and timestamp. No Crystal regeneration is assumed.
- Clash counts active timers separately for Home Village and Builder Base. The earliest active finish across both villages shows the item, village, remaining time, finish time, source, update time and any import time. Completed, invalid and unassigned timers are excluded. Builder availability is unknown.
- `Buka monitor Clash` remains available for import and manual entry even when no timer is active.

## Component inventory
- `GlassCard`
- `AmbientBackground`
- `ResourceRing`
- `ResourceCard`
- `SmallMetric`
- `UpgradeProgressCard`
- `MorphingPillNavigation`
- `VillageSegmentedControl`
- `SourceStatusBadge`
- `DemoBadge`
- `GameAccentEditor`

## Motion
Use short spring transitions for tab selection and button feedback. Progress animations should run only on actual value changes. Provide reduced-motion behavior and avoid continuous animation loops on the dashboard.
