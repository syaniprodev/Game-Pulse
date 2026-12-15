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
Home uses tabular monospace for the two resource countdowns (24sp) and Next finish (16sp medium). The header pairs a 6dp amber dot with `Lokal` in 10sp monospace. The Clash action reads `Buka monitor Clash` in 13sp medium.

- Page heading: 22–26sp, semibold/bold.
- Card title: 14–16sp, semibold.
- Primary countdown: 26–36sp, light/regular, tabular numerals.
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

## Component inventory
- `GlassCard`
- `AmbientBackground`
- `ResourceProgressRing`
- `ResourceSummaryCard`
- `UpgradeProgressCard`
- `MorphingPillNavigation`
- `VillageSegmentedControl`
- `SourceStatusBadge`
- `DemoBadge`
- `GameAccentEditor`

## Motion
Use short spring transitions for tab selection and button feedback. Progress animations should run only on actual value changes. Provide reduced-motion behavior and avoid continuous animation loops on the dashboard.
