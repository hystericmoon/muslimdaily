# Adwam 1.30.0 UI/UX audit (8 Dec 2026)

Device: Samsung A55 (Android 16, dark theme, 1.0 and 2.0 font scale), build `claude/release-1-30-0` at 3ce141e2. Plus two read-only code scans. Android 12 (BLUR tier) checked separately on an emulator.

## Audit Health Score

| # | Dimension | Score | Key Finding |
|---|-----------|-------|-------------|
| 1 | Accessibility | 3 | Prayer checklist rows and the selected dock tab do not expose state; badge covers the dock at 200% |
| 2 | Performance | 2 | See-through headers re-record the screen every frame; timetable recomposes every row on sideways scroll |
| 3 | Appearance & Theming | 3 | Duas search field drawn under the status bar; few hard-coded colours (badge blue fails 4.5:1) |
| 4 | Platform Conformance | 3 | Custom glass controls carry real semantics; compass letters hard-coded Indonesian |
| 5 | Adaptivity | 2 | No two-pane layout on tablets; Settings search has no IME padding; nav labels capped at 130% |
| **Total** | | **13/20** | **Acceptable** |

## Platform Conformance Verdict

Pass. It reads as a native Android app: predictive back with transitions, edge-to-edge, one icon set, 48 dp targets, Material roles on every custom control. The glass controls replace Material's look but keep its semantics.

## Executive Summary

- Score 13/20 (Acceptable). Issues: P0 1, P1 6, P2 9, P3 4.
- Top issues:
  1. P0 Duas tab: the search field sits under the status bar over the clock; a blank gap is left below the title (regression from #378).
  2. P1 Monthly timetable: Isha column still cut at the right edge on the A55 (owner's note 3).
  3. P1 Prayer checklist rows expose no checked state to TalkBack.
  4. P1 Performance: see-through header and dock record the full screen even at rest; timetable rows recompose per scroll frame.
  5. P1 Dock badge at 200% text covers the Memorize icon and label.
- Next: fix the P0 before anything ships; then the P1s.

## Detailed Findings by Severity

### P0

- **[P0] Duas search field under the status bar**
  - Location: Duas tab top; `feature/duas/library/DuaLibraryScreen.kt:326` (`WaslSearchButton` in a plain `Column` above the list).
  - Category: Theming / Conformance
  - Impact: First thing seen on the Duas tab. The field overlaps the clock, sits behind the see-through header, leaves an empty gap under the title, and stays focusable for TalkBack when hidden.
  - Cause: since #378 the content draws under the header (lists pad with `headerTop()`), but the search field is outside the list and gets no `headerTop()` offset.
  - Fix: move the search field into the list as its first item (or pad it with `headerTop()`).
  - Command: /impeccable layout

### P1

- **[P1] Timetable Isha column cut** — Prayer > Monthly timetable on the A55 (1080 px wide): "7:13" and "Isha" touch and pass the right edge. Today's highlighted row also runs past the table's edges. `feature/timetable/TimetableScreen.kt`. /impeccable layout
- **[P1] Prayer checklist state not exposed** — Prayer tab rows are clickable but not checkable (no `toggleable`/`stateDescription`); the footer promises a checklist that neither sight nor TalkBack can see as one. `feature/today/TodayPrayerList.kt:281`. /impeccable harden
- **[P1] Selected dock tab not marked** — In the accessibility tree the selected tab is neither clickable nor `selected=true` (other tabs are clickable, not selected). Code uses `selectable(role = Tab)` in `design/.../glass/Dock.kt:500`, so something in the TooltipBox or merge drops it. Verify by ear with TalkBack. /impeccable harden
- **[P1] Dock badge at 200% text** — The "1" badge grows unbounded and covers the Memorize icon and label ("1Memorize"); labels are capped at 1.3x but the badge is not. `Dock.kt:379`. /impeccable adapt
- **[P1] See-through header and dock record the screen at rest** — `design/.../component/ExpressiveTopBar.kt:231-258` and `AppRoot.kt:131` record content into layers every frame; measured Settings jank 6.7-9.3% vs 4.7%. Record only while scrolled or the lens moves. /impeccable optimize
- **[P1] Timetable recomposes all rows on sideways scroll** — `TimetableScreen.kt:341,377` reads `scroll.value` in composition; pass the `ScrollState` into the `offset {}` lambda and remember per-row strings. /impeccable optimize

### P2

- **[P2] Compass letters hard-coded Indonesian** — U/T/S/B show on English phones. `feature/qibla/QiblaScreen.kt:265`. /impeccable clarify
- **[P2] Timetable header not sticky** — Column names scroll away; lower rows show bare numbers. /impeccable layout
- **[P2] Memorize sorts on every recomposition** — `feature/memorize/MemorizeHomeScreen.kt:105-109`. Whole lists in one lazy item (`MemorizeHomeScreen.kt:271`, `MemorizePickerScreen.kt:131`, `CategoryScreen.kt:134`). /impeccable optimize
- **[P2] Nav labels capped at 130%/150%** — `Dock.kt:179`, `AppRoot.kt:226`; fails WCAG 1.4.4 for the main navigation. /impeccable adapt
- **[P2] Toast timers ignore the accessibility timeout** — `design/.../glass/GlassToast.kt:77-81`, no `getRecommendedTimeoutMillis`. /impeccable harden
- **[P2] Badge blue fails contrast** — `GlassBadge.kt:49,71` white on #3291FF about 3.2:1, ignores the colour theme. /impeccable colorize
- **[P2] Reduce motion read once** — `design/.../theme/Theme.kt:~75`; `animateItem()` ungated in `SearchScreen.kt:150`, `EventScreen.kt:235`, `MemorizePickerScreen.kt:132`; header fade `ExpressiveTopBar.kt:235`. /impeccable animate
- **[P2] Settings search hidden by the keyboard** — no `imePadding` on `SettingsHomeScreen.kt:217`. /impeccable adapt
- **[P2] No tablet two-pane** — content capped at 640 dp, centred; no `WindowSizeClass`. /impeccable adapt

### P3

- **[P3] Pinned Prayer tool row** shows a hard-edged dark band behind the four round buttons (`SalatScreen.kt:262-275`). /impeccable polish
- **[P3] Arabic preview shows a stray "("** in Memorize ("(اللَّهُمَّ اجْعَلْ…"): the cut preview keeps an opening bracket from the source text. Content is not to be edited; trim only the preview. /impeccable polish
- **[P3] "Send beta feedback"** in Settings on a stable release. /impeccable clarify
- **[P3] Routine "Start" button** reads only "Start" to TalkBack, without the routine name. /impeccable clarify

## Patterns & Systemic Issues

- The #378 see-through change moved the list start under the header: anything placed above a list outside `headerTop()` now slides under the status bar. Check every `AdwamExpressiveScreen` for items outside the list.
- Scaling caps differ by element (labels capped, badges not): one shared rule for the dock.
- Whole lists inside one lazy item in five screens.

## Positive Findings

- Timetable rows read the full date, Hijri date and every time with AM/PM to TalkBack, though the screen drops AM/PM.
- Fasting calendar days, Nearby masjid directions, Prayer tools and Qibla all have full, clear labels.
- Custom glass controls keep Material semantics (Switch, Checkbox, Tab, RadioButton roles; 48 dp targets).
- Large text (200%) reflows well on Today, Prayer and Memorize.
- Dynamic colour is opt-in with a static fallback; feature screens have only one hard-coded colour; contrast has unit tests.
- Baseline profile is generated and wired; predictive back has transitions.

## Recommended Actions

1. **[P0] `/impeccable layout`**: move the Duas search field into the list (and check all Expressive screens for the same).
2. **[P1] `/impeccable layout`**: make the timetable fit 1080 px wide phones and keep today's highlight inside the table.
3. **[P1] `/impeccable harden`**: checklist row state and the selected dock tab for TalkBack.
4. **[P1] `/impeccable adapt`**: cap the dock badge with the labels.
5. **[P1] `/impeccable optimize`**: record header and dock backdrops only while moving; timetable scroll read in the lambda.
6. **[P2] `/impeccable clarify`**: compass letters, beta wording, Start label.
7. **[P2] `/impeccable animate`**: live Reduce motion and gated list animations.
8. **`/impeccable polish`**: final pass.

## Android 12 (BLUR tier) results, emulator qa_api31_blur

- No crash in the whole run (onboarding, all tabs, Settings, Display, About, Backup, calculation, Reduce transparency on/off, light and dark).
- **[P1] Header and dock have no blur on Android 12**: text under the floating bar and the see-through header stays sharp and readable (Prayer Asr row, Duas tiles, Settings > Text). The bottom-sheet scrim does blur, so the blur path works on API 31; the header and dock do not use it.
- **[P0, same as above] Duas search field** sits over the title and status bar; on Android 12 taps on it do nothing, so dua search cannot be opened from the Duas tab.
- **[P1] Settings > Text**: the first section ("Language", "App language") slides under the "Text" title and back button. Likely the same cause as the Duas search field (#378).
- Compass letters U/T/S/B in Indonesian (confirmed again).
- Light theme: no contrast problems seen.
- Screenshots: scratchpad/android12/ (session-only).
