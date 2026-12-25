# Plan: 1.30.0, Material 3 with liquid glass

*Update: the island was removed in 1.30.0 (replaced by the separate app Ufuq); mentions of it below are history.*

Owner decisions (7 Dec 2026):

- **Tabs: B.** Four tabs: Hari ini · Salat · Doa · Hafalan. No Alat tab.
- **Theme: Material 3 built from one colour, 16 colour themes plus wallpaper colours, default Monochrome.** M3 schemes and the
  default type scale. The colour rule maps onto M3 roles: `primary` only for things you tap,
  `tertiary` only for "now" (current and next prayer, Qibla aligned). Flat surfaces, no
  gradients, no aurora backdrop.
- **Glass: option B, extended (7 Dec 2026).** Glass on the floating layer (dock, sheets, dialogs,
  toasts, menus, search bar, island) AND on every button (action buttons, icon buttons, top-bar
  icons; segmented controls and chips stay as they are). Content (cards, lists) stays opaque M3.
  Buttons without a backdrop behind them are a translucent tint, light rim and top highlight; the
  main action gets a stronger `secondaryContainer` tint. Text on glass is `onSurface` /
  `onSurfaceVariant` (4.5:1), `primary` only for icons (3:1).
- **Squircle corners everywhere (7 Dec 2026).** Cards and containers use continuous corners
  (`SquircleShape`, 60 % smoothing), not plain rounded corners. Pills and circles stay round.
- **Dock: the dinggao "Liquid Glass Floating Dock" look, icons only, no names.** Each icon
  keeps a spoken name for TalkBack.
- **Motion: dinggao's feel everywhere** (damped tracking, liquid stretch, morphs). Our own
  code; never their code (their licence forbids it).
- **Layout: Material 3 Expressive** (in `material3` from our Compose BOM 2026.09.00).
- **Glass engine: Kyant's Backdrop** (`io.github.kyant0:backdrop`, 2.0.2, Apache 2.0,
  minSdk 21). Component behaviour modelled on liquidglass.onemorethink.dev (web, ideas only).

Preview of the target look: branch `claude/m3-glass-preview` (`M3GlassPreviewTest.kt`, not
pushed; images in `../m3-glass-preview/`).

## Glass on each Android version

| Android | Floating layer |
|---|---|
| 13 and later | Full liquid glass: blur, edge bending (lens), highlight |
| 12 | Blur and highlight, no edge bending |
| 8 to 11, Battery Saver, or "Reduce transparency" on | Solid `surfaceContainer` with the light rim and shadow |

Motion runs the same on every version. With system animations off, it snaps to the end.

## Steps (one PR each, in this order)

Each PR re-records screenshots (CI records them) and adds itself to the 1.30.0
what's-new draft. Model per `CLAUDE.md`: cross-module work Opus, specified UI work Sonnet.

1. **Theme reset** (design module, Opus). Default `Typography`. Remove the eight old palettes,
   aurora backdrop and Wasl tints. Map `wasl` and `status` colours to M3 roles. The Arabic
   reading fonts stay. Colour themes (owner, 7 Dec): each is one seed colour run through the
   M3 scheme generator (existing `seedColorScheme`), which gives a light and a dark scheme
   with AA contrast. Sixteen themes, **default Monochrome** (M3 monochrome variant): green,
   blue, monochrome, purple, red, burgundy, teal, mocha, sand gold, night indigo, sage, dusty
   rose, lavender, peach, lilac mauve, coral. Pick exact seed hex values in the PR and show
   all 16 in light and dark in one screenshot for the owner. In Monochrome, "now" can't be a
   colour: show it with a filled dot and bold text instead. Settings: a colour picker with the
   16 swatches plus "Warna wallpaper" (wallpaper colours, Material You), shown only on
   Android 12+; light/dark/system stays; the glass switch becomes "Kurangi transparansi"
   (Reduce transparency). Migrate saved settings: old palettes map to the nearest new theme.
2. **Glass engine** (design module, Opus). Add Backdrop. One `GlassLayer` API with the
   three tiers above, picked once per screen (Android version, Battery Saver, the setting).
   Replace the glass in `Glass.kt` / `GlassComponents.kt`; content cards become opaque.
   Update `GlassContrastTest`: text on every tier passes 4.5:1 in light and dark. This PR
   adds a third-party dependency, so it needs the owner's OK before merging (`CLAUDE.md`).
3. **Motion tokens** (design module, Sonnet from a brief). Add dinggao-style springs to
   `Motion.kt`: damped tracking (follows the finger, no jumps), liquid stretch (a shape
   stretches toward its target, then settles), morph (pill to island). Update the `motion`
   skill. Respect reduced motion.
4. **The dock** (app navigation, Opus). Replace `NavigationBar` with a floating capsule:
   plain icons, a glass lens on the selected tab that slides and stretches to the next tab
   (damped tracking), edge bending on Android 13+. Keep the review-count badge on Hafalan.
   Tablets: the same dock, vertical, instead of `NavigationRail`. Content scrolls under the
   dock; the last item clears it.
5. **Salat tab, Alat removed** (app, Opus). New Salat tab: place chip with the Travel switch,
   full schedule (Imsak to Isya, Dhuha, last third of the night), and tiles for Jadwal
   bulanan, Kiblat, Masjid and Puasa. Tasbih moves into Doa. The Islamic calendar opens from
   the date on Today. Old Alat deep links and widget taps go to the new places.
6. **Quieter Today** (app, Sonnet from a brief). Date, then Hijri date and place as small
   text (no chip). Next-prayer card with the 5-dot timeline. Only the active forbidden-time
   line (a `tertiary` rule, no hatched cards). Dzikir now. A fasting card only when relevant.
7. **Floating pieces** (design + app, Sonnet from a brief). Toast and undo bar, bottom sheets
   and dialogs (the app behind them dims and blurs), menus and popovers, search bar, segmented
   switches, island. All on `GlassLayer`, all with the dinggao motion.
8. **Expressive pass on every other screen** (app, Sonnet from a brief), split in four PRs so
   each screenshot diff stays reviewable. M3 Expressive top bars, button groups and lists,
   opaque, 16 dp grid, same colour rule. No screen is left out:
   - 8a Doa: library, search, category, occasion, dua page (reading view and the Aa sheet),
     guided run, routine editor, Tasbih (moved here in step 5).
   - 8b Hafalan: home, picker, session (Listen/Build/Cek), listen-only.
   - 8c Salat tools: Jadwal bulanan, Kiblat, Masjid, Puasa, place and prayer-calculation
     screens.
   - 8d Settings and the rest: settings home, prayer, offsets, iqamah, location, reminders,
     island, display, audio, methodology, my sets and data, about, diagnostics, updates,
     what's new, onboarding, empty and no-location states.
   The home-screen widget is out of scope: it is drawn by the launcher (Glance), not by
   Compose Material, and keeps its own look.
9. **Release 1.30.0** (`release` skill). Version 1.30.0, versionCode 75, what's-new entry,
   device check on the Android 8 emulator (`qa_api26_widget`), an Android 12 emulator and the
   owner's phone (Android 17), TalkBack on the dock.

## Risks

- Every screenshot changes in steps 1, 2 and 8; expect large screenshot PRs.
- Removing palettes takes away a setting some users chose. The what's-new entry says so.
- Backdrop 2.x is young (first 2.0 release in early 2026). If it breaks on an old phone, the
  solid tier is the fallback; the dock must look right with it.

## Open questions

None. The owner approved wallpaper colours as a 17th choice (7 Dec).
