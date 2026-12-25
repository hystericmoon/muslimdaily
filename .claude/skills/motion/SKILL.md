---
name: motion
description: Add or change animation in Adwam (Compose screens, sheets, transitions, counters, check marks). Use before touching any animation, transition, spring or haptic. Sonnet is enough.
---

# Motion in Adwam

Motion that feels alive without pulling attention from reading or reciting. Decided with the
owner on 18 Nov 2026 (design page: https://claude.ai/artifact/1tcpHAeEbosZC7pgrSG768, private to
the owner). At most **one signature motion per screen**.

## Speeds and curves

| Name | Duration | Use |
|---|---|---|
| Instant | 90 ms | Touch feedback: press, toggle, row highlight |
| Quick | 160 ms | Things that appear: menus, pills, hints |
| Standard | 260 ms | Cards expanding, sheets, tab changes |
| Slow | 420 ms | Rare one-off moments: a ring filling, first launch |

Curves (Compose `CubicBezierEasing`): arrive `(0.05, 0.7, 0.1, 1.0)`, leave `(0.3, 0.0, 0.8, 0.15)`
(and shorter than the arrival), move across the screen `(0.2, 0.0, 0.0, 1.0)`. Springs only for
physical things (sheet, Qibla compass): `spring(dampingRatio = 0.8f, stiffness =
Spring.StiffnessMediumLow)`. Keep these as shared constants in one file under
`core/designsystem/` (create it with the first motion change); don't repeat numbers per screen.

## Rules

1. Animate `graphicsLayer` transform and alpha only, never layout size. Resizing a window or a long
   list per frame is what made the old island crawl (the island was removed in 1.30.0).
   For overlay windows also set `FLAG_HARDWARE_ACCELERATED`.
2. Use Compose animation APIs (`animate*AsState`, `tween`, `spring`, `AnimatedContent`): they follow
   the system animator scale, so Reduce motion (`ANIMATOR_DURATION_SCALE == 0`) snaps them, which is
   already the rule in `docs/accessibility.md`. State must still change when motion is off; never
   hide information behind an animation. No `Handler` timers or hand-rolled frame loops.
3. No idle or looping animation, except a countdown tick. People read and recite here.
   (The one exception, the island's travelling light, went with the island, removed in 1.30.0.)
4. Arabic text never moves, scales or fades while it is being read. Highlights may glide; text may not.
5. Pair motion with a haptic only for confirmations (mark as read, Qibla aligned), and respect the
   existing `haptics` setting.
6. No confetti, flames, bounce for reward, streak effects: Adwam has no gamification.
7. Touch targets stay 48 dp while animating; don't shrink a target as part of an effect.
8. Check every new motion in a screenshot at 200% font, in light and dark, and with Reduce motion on
   (screenshots show the end state; say what the motion is in the PR).

## Signature moments (the plan, in order; one per release is fine)

1. **Today**: a thin ring or line fills between the previous and next prayer; the "Now" highlight
   slides between prayer rows instead of jumping (one shared highlight, transform only).
2. **Mark as read**: the check draws itself, one soft scale (1.0, 1.08, 1.0), one haptic tap.
3. **Qibla**: the glass compass ("Qibla compass", below); turns gold with one ripple and one haptic when facing, then stays still.
4. **Screens**: a tab change is a 120 ms fade and the page's cards bring the movement ("Numbers arrive", below); other pages keep the short sideways slide.
5. **Empty states, onboarding**: staggered fade-in, 40 ms apart, top to bottom.
6. **Listen and Routine**: the gold phrase highlight glides to the next phrase (scroll already follows).

Status of each: `docs/handover.md`. Related decisions: `docs/archive/roadmap-2026-11.md`.

## Numbers arrive (owner, 24 Dec 2026, option B)

On every tab change, and whenever a page opens, its cards rise 14 dp in order (280 ms, 30 ms apart,
at most 12 steps) and the big times and counts count up from 0 (600 ms, easing out; owner, 24 Dec,
replacing the digits that slid in). About 1 s in all on the longest page. Going back shows everything at once. Decision page:
https://claude.ai/artifact/JbTk3D7Nv17x47YubzSMic (private). Code: `design/.../glass/Arrival.kt`.

- `ArrivalPage(arrival)` wraps each destination (`page<Route>` in `AppNavHost`). `AppRoot` counts tab
  changes; the page plays when the count differs from the one it last played. The focus screens (run,
  session, listen, one dua) use plain `composable`: nothing moves where people recite.
- `Modifier.enterReveal(rise)` on a card or section; the order is the order of composition, no index.
  Put it before the glass surface. `ListGroup` and `SectionHeader` already have it.
  **Anything holding Arabic: `rise = false`** (it only fades); same for `ListGroup` and `SettingsSection`.
- `ArrivingText` for a time or a count, never for Arabic, always with equal-width digits (`tnum`).
  Drawing only: layout and TalkBack get the real number from the first frame.
- Rows composed later than 0.9 s (scrolling) are simply there, and so is everything with Reduce motion
  on, in a sheet, or in a preview or screenshot test.

Preview: `ARRIVAL_STRIP=<dir> ./gradlew :app:testDebugUnitTest --tests '*ArrivalStripPreviewTest' -Proborazzi.test.record=true` (never commit the images). Test: `ArrivalTest`.

## Qibla compass (owner, 25 Dec 2026: all three looks, switcher at the bottom)

Drops, Rings and Star (`QiblaDialStyle`, saved; Star by default) in `feature/qibla/`: `CompassMotion.kt`
(the springs), `CompassGlass.kt` (the AGSL glass, Android 13+), `QiblaDial.kt` (the drawing, with plain
rims and drops on lower glass tiers). Decision page (private): https://claude.ai/artifact/337cbMbs5WkGfBfubsA6d9.

- Springs are read only while drawing: a sensor reading never lays the screen out. Each part follows with
  its own weight through `AdwamMotion.follow`. A turn always goes the short way (`shortWay`; the star's
  panes modulo 45 degrees). No loop: a phone lying still draws nothing.
- Gold, ripple and the Ka'bah in the middle only when facing within 3 degrees **and** the compass is reliable.
- The parts gather once when the page opens or the look changes. "Remove animations": all of it snaps, and
  the light no longer follows the phone's tilt.

Preview: `QIBLA_STRIP=<dir> ./gradlew :app:testDebugUnitTest --tests '*QiblaStripPreviewTest' -Proborazzi.test.record=true` (never commit the images).

## Liquid motion (1.30.0, dinggao feel)

Our own code in `design/.../motion/Liquid.kt` and `Motion` (`theme/Tokens.kt`); feel only from
dinggao.design, never their code. Rule 1 stays: size snaps in layout, the visible change is
`graphicsLayer`. "Springs only for physical things" now includes the glass floating layer (dock lens,
segmented switches, toasts, sheets). Not for app screens: no idle loops, Arabic never moves,
reduced motion snaps (every spec below returns `snap()`).

| Spec / helper | Use |
|---|---|
| `track()` spring(0.85, 380) | A selection or lens follows its target: damped, no visible overshoot |
| `settle()` spring(0.6, 500) | The one soft droplet wobble after a stretch |
| `morph()` spring(0.78, MediumLow) | Pill to card, chip to sheet |
| `press()` spring(0.7, 700) | Soft squash on press (`pressScale`) |
| `rememberLiquidIndicator(targetPx)` + `Modifier.liquidIndicator(state, orientation)` | Dock lens, segmented switch thumb. Offset follows with `track()`, stretches up to 1.28x along travel and thins across (1 - 0.4 x stretch) by speed, settles with `settle()`. Horizontal or vertical. Position is in px. |
| `rememberMorph(expanded)` + `Modifier.morphShape(progress, fromRadius, toRadius)` | Lay out at the final size; progress (0..1) drives scale and corner radius |

Preview locally: `MOTION_STRIP=<out.png> ./gradlew :app:testDebugUnitTest --tests '*MotionLensStripPreviewTest' -Proborazzi.test.record=true` (frame strip of a lens moving across a dock; never commit the image).

**Dock (1.30.0)**: `LiquidDock` in `design/.../glass/Dock.kt`. The lens uses `rememberLiquidIndicator`; stretch reaches its maximum at 2500 px/s (a one-tab hop reads about 15-20%, a three-tab hop is capped). Dragging sets the lens target to the finger and the `track()` spring follows; release selects the nearest tab. The dock hides on focus screens with `rememberMorph` (scale 0.9, fade, 24 dp slide). Preview: `DOCK_PREVIEW=1 ./gradlew :app:testDebugUnitTest --tests '*DockPreviewTest*'` (PNGs and the switch strip; never commit them).
