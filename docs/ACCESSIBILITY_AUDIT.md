# Accessibility, contrast, narrow-screen and reduced-motion audit

Scope: the Compose UI under `app/src/main/java/com/gamepulse/ui` after the
`GamePulseApp.kt` split (Phase 1 technical debt). Findings are grouped by area with the
fix that was applied and anything still open.

## Accessibility (TalkBack / semantics)

| Finding | Status |
| --- | --- |
| Bottom navigation items exposed only as generic clickables | Fixed: `selectable(role = Role.Tab)` inside `selectableGroup()`, `contentDescription` per destination, child glyph/label semantics cleared. |
| Village, category, server and theme chips had no announced role or selected state | Fixed: shared `GameSegmentedControl` uses `selectable(role = Role.RadioButton)` in a `selectableGroup()`. |
| HoYoLAB server chips were plain `clickable` boxes with a 40 dp height | Fixed: radio semantics and 48 dp minimum height. |
| Resource ring showed text but no progress semantics | Fixed: `contentDescription` (`"100 / 200"`) plus `progressBarRangeInfo`; inner texts are cleared so TalkBack reads one node. |
| Decorative header glyph was announced | Fixed: `clearAndSetSemantics`. |
| Compact text buttons (Koreksi, Hapus, Reset, Apply, Simpan, file pickers, dialogs) were 40 dp tall | Fixed: `Modifier.minTouchTarget()` raises the interactive ones to 48 dp. |
| Countdown text updates every second | Open by design: not a live region, so TalkBack does not announce every tick. Users can re-focus the card to hear the current value. |

## Contrast (WCAG 2.1 relative-luminance formula)

| Pair | Ratio | Verdict |
| --- | --- | --- |
| Dark text `#F4F7FF` on `#080D18` | ~17.9:1 | Pass AAA |
| Dark secondary `#9EABC2` on `#080D18` | ~8.4:1 | Pass AAA |
| Light text `#111B2C` on `#F0F4FB` | ~15.8:1 | Pass AAA |
| Light secondary before: `#5F6C82` on `#F0F4FB` | ~4.8:1 | Passed AA but too tight for 9-10 sp metadata |
| Light secondary after: `#4C5A70` on `#F0F4FB` | ~6.3:1 | Fixed, passes AA with margin |
| Ring suffix / small metric label (text at 62-65% alpha) | ~4.7:1 worst case | Fixed: alpha raised to 78% |
| Inactive nav label light `#5B6880` on pill | ~5.4:1 | Pass AA |
| DEMO badge `#FFC46B` on dark card | >10:1 | Pass |

Other fixes: 9 sp labels were raised to 10 sp (badges, timer metadata, section notes).
Residual gap: 10 sp remains below the 12 sp body recommendation for secondary metadata;
it is kept only for non-essential labels that also have a 6:1+ contrast ratio.

## Narrow screens and font scaling

- The navigation pill now computes its widths from `BoxWithConstraints` instead of a
  fixed 104 dp active item. Inactive items are 44 dp, the active item takes the
  remaining space clamped to 64-120 dp, so the pill fits widths down to ~260 dp.
- The active label ellipsizes at large font scales; the full name stays available to
  TalkBack through `contentDescription`.
- Chips use `weight(1f)` with single-line ellipsis, so 3-4 options fit on a 320 dp phone.
- The resource ring is capped at 150 dp and centered; card padding plus ring stay below
  320 dp. Long countdowns keep tabular-like single-line layout but can still overflow at
  extreme font scales: open.
- Minimum supported width is documented as ~260 dp; below that the pill row can clip.

## Reduced motion

- `rememberReducedMotion()` reads `ValueAnimator.areAnimatorsEnabled()` (the platform
  animator duration scale). When disabled, the tab transition, nav width morph, resource
  ring and upgrade progress animations use `snap()`.
- Ambient background orbs and blur are static, never animated.
- The one-second countdown ticker keeps running because it conveys time, not decoration.
- Compose's animation clock already honors the system scale; the explicit snap makes the
  behavior visible in code and independent of coroutine-context details.
- Limitation: the value is read during composition; changing the developer setting while
  the app is in the foreground is picked up on the next recomposition/config change.
