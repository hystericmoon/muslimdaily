# Handover

What the next session needs, and nothing else. Read it first; update it before you stop, or
when the conversation is getting long. Keep it under ~6 KB: replace what is done, keep what is
open, facts only (PR numbers, ids, counts, decisions), each with where to check it. Finished
work, release details and hard-won facts go to `docs/history.md` (search it by row id, PR or
tool when a task touches them; don't read it end to end). Repeated procedures live in project
skills (`.claude/skills/`): `content-import`, `audio-recut`, `release`, `session-clear`, `motion`.

Last updated: 11 Dec 2026, afternoon WIB (#402, #404 and #403 merged, NOT released: ship as 1.32.0 after the owner's yes; reading-bar PR `claude/reading-bar-pills` open, see below).

## In flight

- **Glass is the owner's top priority** ("really obsessed with liquid glass", 8 Dec): match liquidglass.onemorethink.dev as closely as Android allows. Port notes and reference values: `docs/liquid-glass-port.md`.
  - Live values: `design/.../glass/GlassTuning.kt` (owner's numbers since #383). Hidden **Settings > Glass lab** (sideload only, `GlassLabRoute`) changes them live; nothing saved. To take new numbers: read them off the phone with `adb shell uiautomator dump` and set the defaults.
  - Tint is 0.58 by the owner's choice (8 Dec). Card text measured AA at 0.58 over the page and glow in all 15 themes, light and dark (9 Dec; lowest: primary 4.65 on RED light, onSurfaceVariant 5.11 MONOCHROME dark). GlassContrastTest does not cover cards yet: a cheap guard to add. Input fields keep 0.78.
  - **1.31.0 shipped 9 Dec** (all glass gaps #387-#401; history "Shipped"). Light mode glass is see-through white; shadows stay outside glass (`outerShadow`).
  - **Merged after 1.31.0, NOT released (ship as 1.32.0)**: #402 (A55 glass round) and #404 (follow phrase, glass 1x, faster menu, page buttons sample the page); details: history, "Finished work, details", 9 Dec.
  - **#403 merged 11 Dec** (`claude/full-glass-cards`): full glass cards ON; each `ListGroup` is ONE glass card (rows 8 dp in, 12 dp corners, selected row a 50% wash, 8 dp top/bottom; `LocalInGroupCard`); the reorderable routine list keeps separate rows. Card glass = tint + lit edge only (owner chose the lighter look B: no page/glow repaint). Card shadows are a cached quarter-size picture (`shadowPicture`), not a blurred clipped path per frame. Switch 24 dp tall, track 124:60, knob 72. Last six round cards now squircles. Diagnostics buttons full width (owner, other session). Dark lit edge `CardEdgeDark`.
  - **Smoothness (A55 Settings, 11 Dec)**: RenderThread issue-draw was the bottleneck (blur and bend cost ~0). Shadows 9.1 -> 7.4 ms; no repaint: janky ~10% -> ~6% at 120 Hz (= card glass off). Rest is the page drawn 3 times (screen, dock and top-bar backdrops). Note: scripted `adb input swipe` often leaves the A55 at 60 Hz, so janky % is not comparable across runs; compare framestats stage times (`IssueDrawCommandsStart`->`SwapBuffers`).
  - **Reading bar redesign (branch `claude/reading-bar-pills`, PR open, owner approved the drawing 11 Dec)**: `MarkRow` in `feature/run/RunScreen.kt`. All three controls 52 dp tall (`MARK_MAIN`; was a 64 dp pill between 48 dp outlined circles); side controls are glass pills (`RoundControl` now takes `width`, `glassButtonSurface(CircleShape, Tonal)`), 64 dp wide, 52 dp when the undo pill is shown (`MARK_SIDE_NARROW`) so the main pill keeps room; main pill keeps primary / gold `completeFill` at 0.88 alpha over `glassButtonSurface(Filled)`. Seen on the A55 in light mode, read-once dua (11 Dec). To do: check the rest on the A55 (, counted dua with undo, done/gold, large text column layout, light mode), get the owner's OK, merge; fold into 1.32.0.
  - **Forbidden strip "clashes with the vertical line behind it"** (Today timeline): not seen yet; only shows in a forbidden time. Check on the A55 after Asr. Rail (RailX 26 dp, `TodayTimeline`) and its red dashed segment sit beside the strip.
  - Checked on the A55 9 Dec: switch knob after flips (#396) and Methodology fold-out (#395) pass.
  - Still not 1:1, by platform: Android 12 blurs but never bends; Android 8-11 is solid.
  - TalkBack by ear not done (owner or a person).
  - Owner's notes: `notes-1-30-0.md` in the owner's project folder. Audit: `docs/audit-1-30-0.md` (P0/P1 fixed in #382).
  - Working rules: build sideload locally and `adb install` to the owner's A55 (serial RRCX5049JQF; main is versionCode 77 after 1.31.0) instead of waiting for CI; one Gradle at a time; merge origin/main before building for the owner; screenshot PNG conflicts: keep the branch side, CI re-records. Owner's Redmi Note 10 Pro (serial f03d9e46, Android 17) is the second test phone.
  - Owner's Mac overheats: Gradle `--max-workers=2`, one build at a time (wait while `./gradlew --status` shows BUSY; never `pgrep -f GradleDaemon`, it matches its own shell and idle daemons and waits forever), `./gradlew --stop` after.
- **1.25.0 phone check: the owner's feedback has not arrived** (their message held the placeholder `[paste what you see]`). Ask once more. Item list: history, 1.25.0 entry ("Unverified until a phone") and "Shipped" 1.16.0 to 1.24.0.
- **Left out on purpose**: Maulid, Isra Mi'raj and Nisfu Sya'ban in Islamic dates are a firm NO (owner, 4 Dec 2026: not sahih), not an open question; Travel mode is now inside the place chip (owner chose option B, 4 Dec; shipped in 1.29.0), no separate chip; no silencer unit test (needs the Android DND manager).
- **Small follow-ups (not done)**: Promo media is stale (pre-Wasl UI in all 34 posts); on hold (owner, 4 Dec 2026). LinkedIn post for 1.19 waits for the owner's device screenshots. Prayer-time accuracy closed: `tools/compare_equran.py` (myQuran v2) found all 7 cities within ±1 min of Kemenag, 1-7 Dec 2026, so no kecamatan picker.
- **Owner housekeeping**: delete the secret `HAHO_DESIGN_DEPLOY_KEY` (now unused) and the stray branches `claude/handover-1-19-0`, `claude/saved-places-dhikr-1-24-0`, `claude/undo-remove-island-haptics-1-24-1`, `claude/notion-promo-batch-1-o2p0c4` (merged), plus ~50 old merged `claude/*` branches (the cloud proxy refuses `git push --delete`).

## Next work

1. Reading bar PR (above): owner checks it (cloud: give the CI `apks` artifact; local: sideload to the A55), fix, merge.
2. Check the forbidden strip in a forbidden time (after Asr; ask the owner for a screenshot in the cloud); then propose release 1.32.0 stable (versionCode 78; needs the owner's yes). 1.32.0 = #402, #404, #403, reading bar.
3. Ask the owner what to tune next in the glass (compare with liquidglass.onemorethink.dev on the A55). Smoothness with full glass cards on the Redmi (second phone) is unchecked.
4. Owner's phone check of 1.29.0 (the Wasl restyle of all screens, Travel mode in the place chip, reading-screen button at large text); the owner brings screenshots and comments, fixes go in 1.29.1. Then the outstanding 1.28.0, 1.27.0 and 1.25.0 items above.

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
- Last session: local Mac, 11 Dec afternoon: #403 measured and finished (one-card groups, cached shadows, look B, smaller switch, squircles), merged; reading bar started. Before: local_e90ddfde-7fb6-4ef0-9920-99d1f20249af (local Mac, 10-11 Dec): dark mode edge fix, no-clip card glass (Settings 16 to ~10%). Before: local_e90ddfde-7fb6-4ef0-9920-99d1f20249af (local Mac, 10 Dec): #403 smoothness measured and full glass cards made faster (46% to 9% janky), travel buttons stacked. Before: session_01W2ZFMsFLyhveJYKUstp4CY (cloud, 9 Dec night): #404 merged, #403 owner notes, softer outline. Before: local Mac, 9 Dec evening: A55 glass round #402, full glass cards PR. Before: local Mac, 9 Dec: glass gaps closed, PRs #390-#401, 1.31.0 shipped. Before: local Mac, 8 Dec evening: What's New on #348, audit, Android 12 check. Before: local_e90ddfde-7fb6-4ef0-9920-99d1f20249af (local Mac, 7-8 Dec): 1.30.0 polish, PRs #372-#379. Before: session_01W2ZFMsFLyhveJYKUstp4CY (5 Nov-7 Dec): 1.14.0 to 1.29.0 (PRs #314-#331). Older ids: history, "Sessions (archive)".

## Session setup (cloud)

- No design repo to attach any more. `export ANDROID_HOME=/opt/android-sdk`; if the SDK is missing, `bash tools/cloud_setup.sh` (~2 min, safe to re-run).
- Content tests run from `tools/`: `cd tools && python3 -m unittest discover -s .`. Design tests: `./gradlew :design:testDebugUnitTest`.
- Whisper venv, Gradle and proxy quirks: history, "Cloud setup, details". Rendering a design page: Playwright is installed (`require('playwright')`); write the script to a file and run it from `/tmp`.

## Widget horizon arc (2026-12-11) — PR #409, branch claude/widget-horizon-arc
- Owner approved design: shallow circle arc (Fajr→Isha by day, Maghrib→Fajr at night), real sun/moon rides the arc, big faint (~25%) half sun/moon at top behind the arc, time + countdown inside the arc. Sizes 4x2 / 3x2 / 2x2 / 4x3 (chips row).
- Built: HorizonPainter.kt, HorizonLayout.kt; old Square/Medium/Wide/Card layouts removed. Unit tests + assembleSideload pass. Screenshots recorded locally only.
- Open: (1) owner check on the A55 (APK installed at end of session if adb worked); (2) 4x2 day drops the Maghrib label (no room); (3) widget asks system font "google-sans-flex" — check Samsung shows it, else bundle design/src/main/res/font/haho_google_sans_flex.ttf for the widget; (4) lintDebug not run; (5) then merge #409.
- PR #408 (reading bar pills) still waits for the owner's phone check, then merge. Then propose 1.32.0.
