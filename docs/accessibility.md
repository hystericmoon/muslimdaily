# Accessibility (WCAG 2.2 AA)

How Adwam meets each requirement. "Verified" means checked by a test, lint or the screenshot
set; "Implemented" means built to the rule but needs a device pass with TalkBack.

| Requirement | How it is met | Status |
|---|---|---|
| Text contrast ≥ 4.5:1 | Every text role is tested in every seeded colour theme, light and dark (tests: `docs/design-tokens.md`) | Verified |
| Non-text ≥ 3:1 | Outlines, the active-phrase underline and the check on gold are tested at 3:1 in every theme. Known gap, owner's choice (9 Dec 2026): an empty glass radio or checkbox has no ring, as in Liquid Glass UI (only a 5-6% well under the cap), so it is below 3:1; its row label and checked state still say it | Verified, one known gap |
| Gold never as text on light | Gold only as fills; in light mode the underline is `primary` because raw gold is 2.28:1 on parchment | Verified |
| State not by colour alone | Grading chip has a text label; active phrase = fill + underline; completion = gold disc + check + "Selesai"; current prayer = "Sekarang" badge; prohibited = icon + text | Verified (screenshots) |
| Touch targets ≥ 48dp | Rows ≥ 64dp; player main button 72dp; run card is the whole card; checklist rows are whole-row toggles | Verified (screenshots) |
| 200% font, no clipping | Arabic leading 1.9× with `LineHeightStyle.Trim.None`; steppers stack and segmented choices become radio lists at ≥ 150%; button labels wrap; nav labels capped at 1.5× and step down to fit; the sources sheet scrolls; the Quran reference chip wraps and its toggles stack at ≥ 130%; the Run card footer shrinks to one line at ≥ 150%; fasting calendar cells grow with the text and weekdays shrink to one letter at ≥ 150% | Partly verified (`*-font200.png`). Run recall answers are pinned below the card's scroll at ≥ 150%. Open from the 15 Nov audit: Today next-prayer time (T3). Remove each from this list as its fix lands |
| In-app text size | Arabic and translation scales (80–180%) applied on top of the system scale | Implemented |
| TalkBack labels | Icon buttons have descriptions; decorative icons are null; settings rows merge label + value and read as buttons, not unselected toggles; segmented choices read "title: option" once; checklist rows say "Sudah/Belum dikerjakan"; steppers name their effect ("Tambah Subuh") | Device pass 2026-10-25 (emulator) |
| Headings | Section headers, screen titles, sheet titles marked as headings | Implemented |
| Live regions | Run-mode count ("2 dari 3 kali"), memorize turn prompts and Guided step ("Langkah 2 dari 4, Tirukan"), stepper values. Not the next-prayer countdown: it is read with the card when focused, so it doesn't interrupt every minute | Verified for run mode (UI test) |
| Arabic voice | Every Arabic string carries an Arabic `LocaleList` span (exported as `LocaleSpan`); English translations an English one | Implemented |
| Bidi isolation | City names inside Indonesian sentences wrapped in FSI…PDI | Implemented |
| Timing adjustable (2.2.1) | Auto-advance toggle (run mode menu and settings); memorize pauses auto or manual; no timeouts | Implemented |
| Reduced motion | `ANIMATOR_DURATION_SCALE == 0` → all springs snap; only count tap and card advance animate. The Today highlight slide and the mark-as-read check and pulse (1.22.0) also snap: `AdwamMotion` specs take `HahoTheme.motion.reduced`, and the state (the highlight, the check) is correct with motion off | Implemented |
| Third accent text | The accent carries text only where its contrast was checked: 4.5:1 on the page and on the glass cards, `onAccent` on the accent 4.5:1, `onAccentContainer` on its container 7:1, in every seeded theme, light and dark (`ExtendedColorsContrastTest`). The countdown also says "dalam …" in words and the current prayer also has the "Sekarang" label, so colour is never the only cue | Verified (unit test) |
| Recall without vision | Hidden words are blank boxes of the word's width (never faint text); TalkBack hears one description and uses "Putar dengan jeda" (hidden phrases muted) | Implemented |
| Drag alternatives (2.5.7) | Routine editor rows have a visible ⋮ menu with "Pindah ke atas / bawah" for everyone (tap, switch access, tremor); TalkBack gets the same as custom actions | Implemented (`RoutineEditUiTest`) |
| Dock (icons; the selected tab also shows its label) | Each tab is a `Role.Tab` with its label as the description ("Hari ini, tab, dipilih"), the review count read after the label, 56 dp targets (56 dp tall, 64 dp capsule), long-press tooltip with the name, ATF checks in `AccessibilityChecksTest`. Dragging the lens has the same result as tapping a tab, which every user can do | Verified (unit and ATF); TalkBack device pass open |
| Keyboard / switch access | All actions are standard clickable/toggleable/selectable nodes | Implemented |

## Known gaps for the device pass

* TalkBack reading order on the Today screen with a long timeline expanded.
* Media notification controls with TalkBack on the lock screen (Media3 defaults).
* Arabic TTS quality depends on the user's installed TTS voice; there is no in-app fallback.
* Run-mode haptics on devices without `SegmentTick`/`Confirm` effects fall back to the system
  default.
