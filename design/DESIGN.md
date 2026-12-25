# haho design system

The visual language of haho apps, first built for Adwam and extracted so other apps (Smol next)
share it. This file is the rulebook for **app screens**. Home-screen widgets have their own rules
in each app.

Code lives in `design/src/main/java/id/haho/design/`. Token values here are the source of truth
for designers; the Kotlin files are the source of truth for code. Colours and their
contrast tests: `docs/design-tokens.md`. The glass itself: `docs/archive/liquid-glass-port.md`.

## Principles

1. **Calm glass.** Content sits on translucent surfaces over a flat background with a soft, static glow. Depth
   comes from translucency and a top-lit rim, never from shadows.
2. **Colour is a role, not a decoration.** Every colour comes from a Material 3 role or a glass
   role. No hex values in screens.
3. **Readable first.** Every text pairing meets WCAG 2.2 AA (4.5:1) against the worst point of
   the backdrop, in every seeded theme, light and dark, glass on and off. A test enforces it.
4. **Quiet motion.** Short, springy, no bounce except one deliberate tap. Everything snaps when
   the system "remove animations" setting is on.
5. **One accent.** The colour theme's seed sets the accent; everything else follows from
   it. Surfaces stay near-neutral.
6. **Glass is optional.** "Reduce transparency", Battery Saver and Android 8 to 11 give opaque surfaces. Screens must
   look complete both ways.

## Theme entry point

```kotlin
HahoTheme(
    colorTheme = ColorTheme.MONOCHROME, // 16 seeds, or WALLPAPER
    themeMode = ThemeMode.SYSTEM,       // SYSTEM, LIGHT, DARK
    glass = true,                       // false: "Reduce transparency", the solid tier
    readingScale = 1f,                  // in-app reading size (HahoTheme.reading)
) { GlassBackdrop { /* screens */ } }
```

`GlassBackdrop` replaces the root `Surface`: put it once at the root (or per screen) and keep
everything above it transparent.

## Colour roles

All Material 3 roles exist. How a theme is built from its seed: `docs/design-tokens.md`.

Use roles by meaning:

| Role | Use |
|---|---|
| `onSurface` | Body text, titles |
| `onSurfaceVariant` | Secondary text, icons in rows, captions |
| `primary` | Section headers, text buttons, links, outlined-button text, selected indicators |
| `onPrimary` on `primary` | Filled (primary glass) buttons. Near-black on the dark-theme accent, white in light. Never hard-code white. |
| `secondaryContainer` / `onSecondaryContainer` | Tinted hero cards, selected segments, tonal buttons |
| `tertiaryContainer` / `onTertiaryContainer` | Secondary badges and notes |
| `errorContainer` / `onErrorContainer` | Warnings and alerts (always with an icon or words) |
| `outline` | Component boundaries (3:1 against the surface) |
| `outlineVariant` | Dividers only |
| `HahoTheme.status.success` / `.warning` | Success and warning text and icons (no Material role); danger is `error`. Always with words or an icon |

### Themes

16 seeds plus Wallpaper, in the picker order of `ColorTheme`; Monochrome is the default. Seeds live in
`ColorSchemes.kt` only.

## Glass

Three tiers, picked once per theme (`GlassTier.kt`): **LENS** (Android 13+: blur, edge bending, tint),
**BLUR** (Android 12) and **SOLID** (Android 8 to 11, Battery Saver, "Reduce transparency").

`Glass.colors` holds the opaque base roles, all from the scheme; the translucent look (tint, rim,
shine) comes from the material (`GlassSurface.kt`, `LiquidGlassMaterial.kt`, numbers in
`GlassTuning.kt`).

| Role | From | Use |
|---|---|---|
| `base` | `surface` | Background |
| `chrome` | `surfaceContainer` | Bars |
| `sheet` | `surfaceContainerLow` | Bottom sheets, dialogs |
| `tinted` / `onTinted` | `secondaryContainer` pair | One hero card per screen, selected segments |
| `rimTop` → `rimBottom` | white 50% → 10% light, 14% dark | 1dp rim |

Rules:

- The backdrop is **static**. It never animates, scrolls with content or reacts to touch.
- Glass only ever sits on the backdrop or on another glass card. Never put glass over photos or
  busy content; use `sheet` (nearly opaque) for anything that floats over arbitrary content.
- Sheets and dialogs frost (blur 18dp) what is behind them on Android 12+
  (`Modifier.frostWhenOverlayOpen()` on the root content); older versions rely on the scrim.
- At most one `tinted` hero card per screen.
- New glass alphas must pass `GlassContrastTest` in every theme before they ship.

## Typography

Google Sans Flex (variable, weights 400–700 used, SIL OFL 1.1; the app lists the licence in
Settings → About). The M3 type scale keeps its default sizes, line heights and weights.

| Style | Size / line | Weight | Use |
|---|---|---|---|
| displayLarge / Medium / Small | 57/64, 45/52, 36/44 | Regular | Big numbers, hero values |
| headlineLarge / Medium / Small | 32/40, 28/36, 24/32 | SemiBold | Screen heroes |
| titleLarge | 22/28 | SemiBold | Top bar title, empty-state title |
| titleMedium / Small | 16/24, 14/20 | SemiBold | Card titles; section headers (titleSmall in `primary`) |
| bodyLarge / Medium / Small | 16/24, 14/20, 12/16 | Regular | Row titles; summaries; notes |
| labelLarge / Medium / Small | 14/20, 12/16, 11/16 | SemiBold | Buttons; badges and chips; captions |

- `HahoTheme.reading` is the same scale multiplied by `readingScale`, for long-form text the user
  can resize in-app. UI chrome keeps the base scale.
- Pass `typography = hahoTypography(MyFamily)` to swap the face but keep the scale.
- Use tabular figures (`fontFeatureSettings = "tnum"`) for counts, sizes and timers.

## Spacing and sizes

`HahoTheme.spacing`: `xxs 2`, `xs 4`, `sm 8`, `md 12`, `lg 16`, `xl 24`, `xxl 32`, `xxxl 48` (dp).

`HahoTheme.dimens`: `screenGutter 16`, `cardPadding 20`, `minTouchTarget 48`,
`largeTouchTarget 64`, `icon 24`, `smallIcon 18`, `divider 1`, `maxContentWidth 640`.

- Screen content has a 16dp side gutter; cards pad 20dp inside.
- Lists: section header 24dp above, 8dp below; rows 56dp (one line) / 72dp (two lines) minimum.
- On tablets content is centred and capped at 640dp (`ExpressiveScreen` does this).

## Shapes

Every card and container uses continuous (Apple-style, Figma 60 % smoothing) corners: `SquircleShape(radius, smoothing = 0.6f)`, and `MaterialTheme.shapes` are squircles. Per-corner radii work (ListGroup 16 dp outer / 4 dp inner); a radius over half the short side is clamped. Pills and circles stay fully round.

| Token | Radius | Use |
|---|---|---|
| extraSmall | 4dp | Small indicators |
| small | 8dp | Chips, badges |
| medium | 16dp | Inputs, small tiles |
| large | 24dp | Inner cards |
| extraLarge | 28dp | Cards, sheets (default for `GlassCard`) |
| pill (CircleShape) | full | All buttons (glass) |
| FAB | 20dp | Extended FAB |

## Motion

`HahoTheme.motion` (snaps everything when animations are off):

| Spec | Value | Use |
|---|---|---|
| `press()` | spring, damping 0.6 | Press scale (97% buttons, 98.5% cards) |
| `fade()` | 220ms, fast-out-slow-in | Colour and opacity |
| `layout()` | spring, no bounce, medium-low | Size changes, list placement, chevrons |
| `enter(i)` | 280ms ease-out-cubic, 30ms stagger (max 12) | A page opening: fade + 14dp lift, card by card |
| `cardAdvance()` | spring, no bounce | Moving to the next card/page |
| `countTap()` | spring, medium bounce | The one deliberate bounce (a counter step) |

Modifiers: `pressScale`, `enterReveal(rise)` (inside an `ArrivalPage`), `popOn(trigger)`, `chevronRotation(expanded)`.

## Components

| Component | What it is |
|---|---|
| `GlassBackdrop` | Root background (flat `surface`); sets the default content colour |
| `GlassCard` | Large rounded glass card; pass `onClick` for a tappable card with press scale |
| `GlassButton` / `GlassTonalButton` / `GlassOutlinedButton` | Glass pill buttons, 48dp min height: primary (`secondaryContainer` tint, stronger), secondary, low emphasis (outline). Text is `onSurface`. Over opaque content: translucent tint, light rim, top highlight; with a backdrop: blur/lens; SOLID tier: opaque tint |
| `GlassIconButton` / `GlassTonalIconButton` | Round glass buttons (size via modifier, ≥ 48dp) |
| `GlassTopBarIconButton` | Glass circle (40dp in a 48dp target) for top-bar back, close, settings. `ExpressiveTopBar` is one row (back, title, actions); put a `GlassTopBarIconButton` in each action slot, never a bare `IconButton` |
| `GlassOutlinedIconButton` | Round low-emphasis icon button, 48dp, clear glass with an outline |
| `GlassExtendedFab` | Primary FAB whose label collapses while scrolling |
| `GlassBottomSheet`, `GlassAlertDialog` | Frosted overlays; the screen behind blurs |
| `DockedBar` | Full-width chrome bar for a screen's persistent actions; content clears side insets; optional `above` line |
| `glassSegmentedColors()` | Segmented buttons on glass (clear unselected, tinted selected) |
| `ExpressiveScreen` | Scaffold: medium collapsing top bar (compact option), back button, toasts, width cap |
| `ExpressiveTopBar` | The same bar without the Scaffold, for screens with their own layout |
| `SectionHeader` | titleSmall in `onSurfaceVariant` (`primary` is for things you tap), a TalkBack heading |
| `EmptyState` | Centred icon, title (heading), body and optional action |
| `ListGroup` / `ListGroupItem` | Expressive grouped list: opaque `surfaceContainer` items, 16 dp outer and 4 dp inner corners |
| `ListRow` | Generic row: leading, headline, supporting, trailing; slots stay centred |
| `NavigationRow`, `InfoRow`, `SwitchRow`, `RadioGroup`, `StepperRow`, `SegmentedRow` | Settings rows; whole row is the target |
| `CheckRow` | Whole-row checkbox with named states |
| `HahoFilterChip`, `HahoAssistChip` | Outlined chips (8dp); selected shows a check mark |
| `HahoOptionChip` | Single-choice chip or two-line card: radio role, 48dp, check mark, optional long-press |
| `HahoSegmentTrack` / `HahoSegment` | Compact outlined segmented control (tab role, check mark); works off glass, e.g. photo screens |
| `HahoTextField` | Outlined text field in the medium (16dp) shape |
| `OpenSourceNoticesDialog` | An app's own open-source notices in a glass dialog |
| `Badge`, `InfoNote` | Text-labelled pill; quiet note with icon |
| `HahoPreviews`, `HahoPreviewSurface` | Light, dark and 200% font previews |

## Accessibility (WCAG 2.2 AA, non-negotiable)

- Text 4.5:1 and non-text 3:1 against the worst point of the backdrop. Tests check every
  seeded theme, light and dark, on every glass tier (`docs/design-tokens.md`).
- Touch targets at least 48dp; whole rows are the target for toggles, radios and checkboxes.
- State never by colour alone: selection adds a check or radio, warnings add an icon or words,
  badges are always text.
- Layouts hold at 200% font scale. At 150% and above (`isLargeFontScale()`), steppers stack and
  segmented choices become a radio list. Button and chip labels wrap; never truncate them.
- TalkBack: icon-only buttons have descriptions, decorative icons have none, headers are
  headings, live values (steppers, counters, progress) are polite live regions, segments read
  "title: option" once, checkbox rows name both states.
- Every drag has a non-drag alternative (buttons or accessibility actions).
- Reduced motion: all specs snap when the system animation scale is 0.

## Do and don't

| Do | Don't |
|---|---|
| Put `GlassBackdrop` at the root and keep scaffolds transparent | Paint opaque `Surface`s over the backdrop |
| Use `Glass.colors` and `MaterialTheme.colorScheme` roles | Hard-code hex colours or white text on the accent |
| Use one tinted hero card per screen | Tint every card |
| Use surface steps and translucency for depth | Use shadows or elevation |
| Pair success/warning/error colour with an icon or words | Signal state by colour alone |
| Check new glass alphas with `GlassContrastTest` | Raise translucency "because it looks nicer" without the test |
| Keep the backdrop still | Animate the glow or parallax it |
| Let labels wrap at large font scales | Set `maxLines = 1` on buttons or chips |
| Keep motion under ~250ms for micro-interactions | Add bounces beyond the one deliberate tap |
