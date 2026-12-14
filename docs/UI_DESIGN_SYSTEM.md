# UI Design System

## Source of inspiration
`../design-reference/aw.html` (Akasha Terminal) is the user's supplied visual reference. It is not a complete UI specification and must not be cloned.

## Design character
Liquid Glass material rebuilt as a night-shift instrument panel: graphite surfaces, hairline edges, monospace readouts, one amber status lamp. Clean data hierarchy first; decorative effects second. Rich color lives only in the game moments (resource rings, timer progress), never in the chrome.

## Design tokens

### Geometry
- Main page horizontal inset: 20dp.
- Card corner radius: 16dp; badges 4dp.
- Pill navigation height: 56dp including inner padding (48dp items).
- Main card inner padding: 20dp.
- List gap between cards: 12dp.
- Tap target: at least 48dp where practical.

### Typography
Defined once in `GamePulseType` (`ui/theme/Theme.kt`).
- Page title: 20sp medium.
- Card title: 15sp medium.
- Body: 13sp; caption: 12sp; label: 11sp; meta: 10sp.
- Primary countdown: 24sp monospace, tabular numerals.
- Monospace is reserved for readouts, timers and figures.

### Glass modes
Driven only by surface alpha and hairline strength; there is no colored ambient layer.
- Minimal: near-opaque fill (0.97), faint hairline, no backdrop.
- Balance (default): translucent fill (0.88), visible hairline, subtle neutral backdrop.
- Full: stronger translucency (0.76), strongest hairline, deeper neutral backdrop.

Do not blur card text. Do not simulate backdrop blur by applying blur to the entire card. The backdrop is a neutral vertical tone shift, never colored orbs.

### Adaptive accents
- Genshin: warm gold / amber.
- WuWa: cyan / teal + blue.
- Clash: green + warm gold.
- Each game's primary and secondary values are independently editable in Settings.
- Accents appear only inside that game's moment: resource ring, game dot, timer progress. The chrome (navigation, header, badges) stays neutral, plus one amber lamp for local/live status.
- Global success/warning/error colors remain semantic and consistent.

### Navigation
Five destinations: Home, Genshin, WuWa, Clash, Settings.
Inactive tabs show icon only. Active tab expands to show label. Hand-drawn line icons at 18dp, 1.5dp stroke, one size everywhere. Floating pill on the neutral surface with a hairline border; active item is a surface step with a hairline highlight. Width morph uses a 220ms ease, not a bouncy spring.

## Component inventory
- `GlassCard`
- `GradientBackdrop`
- `ResourceRing` (ResourceProgressRing)
- `ResourceCard` (ResourceSummaryCard)
- `UpgradeTimerCard` (UpgradeProgressCard)
- `MorphingPillNavigation`
- `TabIcon`
- `StatusBadge` (SourceStatusBadge)
- `DemoBadge`
- `AccentEditor` (GameAccentEditor)

## Motion
One easing curve (FastOutSlowIn) and short durations. No looping or breathing animations. Progress animations run only on actual value changes. Provide reduced-motion behavior where practical.
