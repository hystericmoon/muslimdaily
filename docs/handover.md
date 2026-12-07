# Handover

What the next session needs, and nothing else. Read it first; update it before you stop, or
when the conversation is getting long. Keep it under ~6 KB: replace what is done, keep what is
open, facts only (PR numbers, ids, counts, decisions), each with where to check it. Finished
work, release details and hard-won facts go to `docs/history.md` (search it by row id, PR or
tool when a task touches them; don't read it end to end). Repeated procedures live in project
skills (`.claude/skills/`): `content-import`, `audio-recut`, `release`, `session-clear`, `motion`.

Last updated: 8 Dec 2026 (Android 8 check, timetable fit #372, glass applied app-wide #373-#375; 1.30.0 still on hold).

## In flight

- **1.30.0 ON HOLD (owner, 7 Dec): do not ship. The owner wants the app perfect first.** Release PR #348 is a draft; ask the owner what to fix next.
- **Glass port, 7 Dec (1.30.0 still ON HOLD; #348 stays draft; never merge #348 without the owner's yes; the owner wants the app "perfect" first)**:
  - Merged: #359 details, #360 chrome (one date card, mark top-left, place chip and gear apart, one-row top bar), #361 soft glow and fine grain background, #362 faster CI (PRs build sideload only; test forks only on CI), #363 dock single label, pill lens, subtle current-card border, stronger glow with per-theme contrast cap, #365 GlassSwitch/GlassCheckbox/GlassSlider, #367 Liquid Glass material (AGSL, Android 13+) + GlassDialog + MIT credit in About + `docs/liquid-glass-port.md`, #368 top bar back/action buttons on the 16dp gutter, #370 GlassMenu 1:1.
  - Merged: #369 dock/tabs LiquidLens motion (56dp tabs, 64dp capsule). Its lens once stuck swollen on the A55: a snap from appear()/reset() interrupted the open/close driver's animation and the uncaught interruption ended the driver. Fixed: each open/close runs in its own child coroutine, plus a kick counter. Owner has not yet confirmed the fix on device.
  - Last to merge: #364 buttons (sizes, press grow, press light, badge, GlassActionButton droplet/pending/success, GlassButtonGroup) now also carries #366 GlassToast 1:1 + partial input/search/accordion, so both land in one merge.
  - Source: liquidglass.onemorethink.dev, github.com/bilalgursen/liquid-glass, MIT. Credit required in About (done in #367).
  - Not 1:1 yet: dialog rim mirror, 0.1px dark outline, alert width, library button looks in dialogs; glass is a still snapshot taken when the dialog opens; light theme of the glass unchecked; switch/slider lens does not refract; menu frosted material and trigger label handover; toast page-lean, blur-away, open-list view; input/search ported in #374 (no metaball neck, no results layers, error pill has no blur); dock label recolour clip and lens width while dragging; button droplet bridge is an approximation; badge (#375) has no refraction/bevel, marquee only when text overflows (main session: accessibility); popover (#375) uses only the cross spring, sits above its anchor; Select/Dropdown not ported (Adwam has none); Accordion ported nowhere: no screen opens and closes sections, ask the owner where (none chosen yet).
  - Device checks: Android 8 emulator done 8 Dec (no crash; fixed in #372: empty Use my location label on the SOLID tier, today's timetable band cut). Still open: Android 12 emulator (BLUR tier), TalkBack on the dock, light theme on all new glass. Owner's A55 not yet re-checked for the dock lens fix.
  - 8 Dec: monthly timetable drops AM/PM on 12-hour phones (owner's choice) so all six columns fit; TalkBack reads full times. Glass applied (#373 button groups straight on GlassButtonGroup, Check for updates as GlassActionButton, menu separator in RunScreen; #374 HahoTextField glass input, WaslSearch glass pill + clear droplet, GlassRadio; field tint kept at 0.78 per owner's text rule; #375 GlassBadge, GlassPopover for the Duas hint). Owner's Redmi Note 10 Pro (serial f03d9e46, Android 17, 12-hour clock) is the second test phone.
  - A helper mis-tapped on the Redmi (8 Dec): Arabic typeface showed Scheherazade New and Latin transliteration ON afterwards; unknown if the owner had set them. Owner was told to check.
  - Owner's notes: `notes-1-30-0.md` in the owner's project folder, items 1-12.
  - Working rules: build sideload locally and `adb install` to the owner's A55 (serial RRCX5049JQF) instead of waiting for CI; one Gradle at a time (wait while `./gradlew --status` shows BUSY, no pgrep, no `--stop` while helpers build); a branch made before a fix can bring old bugs back on device, so merge origin/main before building for the owner; screenshot PNG conflicts: keep the branch side, CI re-records.
  - 8 Dec later: #377 merged (Settings split into Text and Display screens). #378 OPEN (branch claude/glass-cards-headers): owner asked for see-through cards and sticky headers like the dock (reverses "glass only on the floating layer"). Cards sample a new background-only backdrop (`LocalCardBackdrop`), ExpressiveScreen headers sample the content scrolling under them; tint stays 0.78. A55 gfxinfo: Settings janky 18% vs main 4.7% (one blur per row); a helper was moving to one shared blur per group (target under 8%) when the owner left. Next: finish that, re-measure, merge when CI is green, install on the A55, add #372-#378 to What's New on #348.
  - What's New for 1.30.0 updated on #348 (a0970914, 16 lines). Next: add #372-#375 to it, Android 12 and TalkBack checks, the accordion place, then ask the owner before shipping.
- **1.30.0 contents (7 Dec)**: plan in `docs/plan-1.30.0.md`. All steps merged: 1-3 (#334-#336), dock #337, Shalat tab #338, quieter Today #339, floating pieces #340, Expressive 8a #342, 8c #343, 8b #345, 8d #346, tab speed #344.
  - More merged after the plan (7 Dec): Google Sans Flex font #349 (OFL, file unmodified), CI fix #350, island removed #351 (replaced by the separate app Ufuq; old `island_*` keys dropped on write and skipped on restore), Duas #352, Today bento #353, Prayer tab #354, dock grey-square fix #355 (no ripple on dock slots), squircle corners and glass buttons #356, glass on every remaining button incl. dialogs and tips #357.
  - Release PR `claude/release-1-30-0` (#348): versionCode 75, versionName 1.30.0, main merged in, what's-new covers all of the above (14 lines), unused imports removed from `Scaffolding.kt`. Gate passed locally. **Merging publishes the release: needs the owner's yes.** After merge: `docs/history.md` "Shipped" entry.
  - Device checks from the plan, not done yet: Android 8 emulator `qa_api26_widget`, an Android 12 emulator (none on the Mac; needs a system image, ask first), the owner's phone, TalkBack on the dock.
  - Tab speed cause (fixed in #344): the baseline profile was from 28 Oct and its tab taps looked for text the icon dock no longer has. New profile (emulator `qa_api37_profile`, about 20 min): Shalat slowest frame 150 ms to under 40 ms, Doa 85 to 40-57 ms (Redmi, sideload, speed-profile). Measure with the gfxinfo histogram per tab tap (dock y=2196, x=276/452/628/804). A "What's New" dialog appears on a fresh emulator; the generator does not dismiss it yet.
  - Material3 in our BOM is 1.4.0: the Expressive flexible top bars and ButtonGroup are internal or missing. 8a built `ExpressiveTopBar`/`ExpressiveScreen`, `ListGroup`, `ActionButtonGroup` in `design/.../component/` from public parts.
  - Owner's Mac overheats: Gradle `--max-workers=2`, one build at a time (wait while `./gradlew --status` shows BUSY; never `pgrep -f GradleDaemon`, it matches its own shell and idle daemons and waits forever), `./gradlew --stop` after.
- **References (7 Dec)**: dinggao.design/library (paid web gallery; licence forbids using its code, feel only) for motion and the dock; liquidglass.onemorethink.dev (React/WebGL2, ideas only) for how each floating component behaves. Neither runs on Android.
- **Wasl restyle complete**: 1.26.0 to 1.29.0 (#318-#330); details in history.
- **1.25.0 phone check: the owner's feedback has not arrived** (their message held the placeholder `[paste what you see]`). Ask once more. Item list: history, 1.25.0 entry ("Unverified until a phone") and "Shipped" 1.16.0 to 1.24.0.
- **Left out on purpose**: Maulid, Isra Mi'raj and Nisfu Sya'ban in Islamic dates are a firm NO (owner, 4 Dec 2026: not sahih), not an open question; Travel mode is now inside the place chip (owner chose option B, 4 Dec; shipped in 1.29.0), no separate chip; no silencer unit test (needs the Android DND manager).
- **Small follow-ups (not done)**: Promo media is stale (pre-Wasl UI in all 34 posts); on hold (owner, 4 Dec 2026). LinkedIn post for 1.19 waits for the owner's device screenshots. Prayer-time accuracy closed: `tools/compare_equran.py` (myQuran v2) found all 7 cities within ±1 min of Kemenag, 1-7 Dec 2026, so no kecamatan picker.
- **Owner housekeeping**: delete the secret `HAHO_DESIGN_DEPLOY_KEY` (now unused) and the stray branches `claude/handover-1-19-0`, `claude/saved-places-dhikr-1-24-0`, `claude/undo-remove-island-haptics-1-24-1`, `claude/notion-promo-batch-1-o2p0c4` (merged), plus ~50 old merged `claude/*` branches (the cloud proxy refuses `git push --delete`).

## Next work

1. Polish toward a perfect 1.30.0 with the owner (release on hold; see "In flight"). Ship only on the owner's yes.
2. Owner's phone check of 1.29.0 (the Wasl restyle of all screens, Travel mode in the place chip, reading-screen button at large text); the owner brings screenshots and comments, fixes go in 1.29.1. Then the outstanding 1.28.0, 1.27.0 and 1.25.0 items above.

## Promo campaign (6 Nov)

34 posts, 9 Nov to 5 Jan, built; the owner posts. Source `marketing/calendar.csv`; media on orphan branch `promo-assets`
(never merge; ask before pushing). Details: history, "Promo campaign (moved from handover, 14 Nov)".

## Waiting on the owner

- IslamHouse licence: reply recorded (`docs/islamhouse-licence-request.md`), credits done.
- Oppo user's widget feedback via Diagnostics (1.5.0): no reply recorded.
- Play release on hold (no budget, 1 Nov): "Needs doing" in `docs/play-store.md`. Empty `source_1_no` (5 rows) and widget QA left (5.4c, 5.4 legacy, a third-party launcher): history, "Closed open-work items".

Not to do: the Wear OS app (owner, 31 Oct); deleting count notes inside duas (after_salah_01/04, sleep_08, fear_05, news_05).

## Sessions

- **Owner wants the latest APK with all new fixes, always (16 Nov)**: after each merge offer the release (version first) or the CI `apks` artifact.
- Give every time to the owner in WIB (UTC+7); tool results print UTC.
- Work on Adwam only (owner, 31 Oct). Clearing routine: the `session-clear` skill.
- **Opus (owner, 3 Dec)**: the owner asked to move to Opus for the overhaul. The 16 Nov "no Opus budget" note is lifted for this work; ask before assuming it for other work.
- **CI (#350)**: on same-repo PRs android.yml records the screenshots, commits them as "Record screenshots on CI [skip ci]" and sets a "CI" status on that commit; main, manual and fork runs verify. Robolectric runs offline (pinned android-all jar). screenshots.yml is gone.
- **Screenshots**: CI records the screenshots on same-repo PRs and commits them to the branch; review the PNG diff in the PR. Push nothing to the branch while CI runs (pull first).
- Last session: session_01W2ZFMsFLyhveJYKUstp4CY (5 Nov-7 Dec): 1.14.0 to 1.29.0 (PRs #314-#331). Older ids: history, "Sessions (archive)".

## Session setup (cloud)

- No design repo to attach any more. `export ANDROID_HOME=/opt/android-sdk`; if the SDK is missing, `bash tools/cloud_setup.sh` (~2 min, safe to re-run).
- Content tests run from `tools/`: `cd tools && python3 -m unittest discover -s .`. Design tests: `./gradlew :design:testDebugUnitTest`.
- Whisper venv, Gradle and proxy quirks: history, "Cloud setup, details". Rendering a design page: Playwright is installed (`require('playwright')`); write the script to a file and run it from `/tmp`.
