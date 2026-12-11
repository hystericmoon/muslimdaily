# Handover

What the next session needs, and nothing else. Read it first; update it before you stop, or
when the conversation is getting long. Keep it under ~6 KB: replace what is done, keep what is
open, facts only (PR numbers, ids, counts, decisions), each with where to check it. Finished
work, release details and hard-won facts go to `docs/history.md` (search it by row id, PR or
tool when a task touches them; don't read it end to end). Repeated procedures live in project
skills (`.claude/skills/`): `content-import`, `audio-recut`, `release`, `session-clear`, `motion`.

Last updated: 11 Dec 2026, morning WIB (#402 and #404 merged, NOT released; #403 `claude/full-glass-cards` open with 2 new fixes, held for one more A55 measure and the forbidden-strip screenshot).

## In flight

- **Glass is the owner's top priority** ("really obsessed with liquid glass", 8 Dec): match liquidglass.onemorethink.dev as closely as Android allows. Port notes and reference values: `docs/liquid-glass-port.md`.
  - Live values: `design/.../glass/GlassTuning.kt` (owner's numbers since #383). Hidden **Settings > Glass lab** (sideload only, `GlassLabRoute`) changes them live; nothing saved. To take new numbers: read them off the phone with `adb shell uiautomator dump` and set the defaults.
  - Tint is 0.58 by the owner's choice (8 Dec). Card text measured AA at 0.58 over the page and glow in all 15 themes, light and dark (9 Dec; lowest: primary 4.65 on RED light, onSurfaceVariant 5.11 MONOCHROME dark). GlassContrastTest does not cover cards yet: a cheap guard to add. Input fields keep 0.78.
  - **1.31.0 shipped 9 Dec** (all glass gaps #387-#401; history "Shipped"). Light mode glass is see-through white; shadows stay outside glass (`outerShadow`).
  - **Merged after 1.31.0, NOT released (ship as 1.32.0)**: #402 (A55 glass round) and #404 (follow phrase, glass 1x, faster menu, page buttons sample the page); details: history, "Finished work, details", 9 Dec.
  - **Open PR #403 `claude/full-glass-cards`** (head 40aa7b05 pushed 11 Dec, CI then records screenshots): full glass cards ON by default (`DefaultCardGlass`); forbidden strip is card glass tinted `errorContainer`; "▷ Mulai" 20 dp from the edge (owner: good); outlined glass border `outline` at 0.45 (not yet judged); travel suggestion buttons stacked full width.
  - **Dark mode edge fixed (7ecc6268, 10 Dec)**: owner: "light theme borders applied to the dark theme". The painted lit edge (`paintedPageGlass`) used light alphas 0.7/0.15/0.45 in both themes; dark now `CardEdgeDark` 0.2/0.08/0.12. Checked on the A55 (dark, Today and Settings).
  - **Smoothness (A55, gfxinfo, median of 3 runs; Settings janky %)**: main 3.6; APK k (790c90ce) 16 dark / ~20 light; framestats: UI thread ~4 ms, **RenderThread issue-draw ~8 ms** (120 Hz budget 8.3) = the bottleneck. A child `graphicsLayer` did not help. **Fix 40aa7b05**: no `clipPath` per card; glass drawn as `drawOutline` (page, glows as page-space `RadialGradient` shaders with a local matrix in `CardGlows`, GlowBackground.kt; tint; edge as an inset stroke) = **~10%** (6/10/16, rising with heat); plus skip glows that miss the card: built and installed, **NOT measured** (phone locked, 33 °C, a video window open). Today ~2.5 (main 2.4).
  - **Next measure**: owner unlocks the A55, charging (Developer options > Stay awake is on), closes the video window, lets it cool; `tools/measure_scroll.sh <build> <run>`, 3 runs each, read "Janky frames" in the gfx_*_settings.txt files. If Settings still > ~6%: remaining cost is every card re-drawn each scroll frame (position read in draw); next idea: draw the glow only on cards it reaches and stop reading the position on the others.
  - **Forbidden strip "clashes with the vertical line behind it"** (Today timeline): screenshot still not received. Rail (RailX 26 dp, `TodayTimeline`) and its red dashed segment sit beside the strip, not behind it.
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

1. #403: measure 40aa7b05 on the A55 (steps above); get the forbidden-strip screenshot (Today timeline, "clashes with the vertical line"); then merge #403 and propose release 1.32.0 stable (versionCode 78; needs the owner's yes). Model: Opus (performance, unknown cause left).
2. Ask the owner what to tune next in the glass (compare with liquidglass.onemorethink.dev on the A55). Smoothness with full glass cards on the Redmi (second phone) is unchecked.
3. Owner's phone check of 1.29.0 (the Wasl restyle of all screens, Travel mode in the place chip, reading-screen button at large text); the owner brings screenshots and comments, fixes go in 1.29.1. Then the outstanding 1.28.0, 1.27.0 and 1.25.0 items above.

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
- Last session: local_e90ddfde-7fb6-4ef0-9920-99d1f20249af (local Mac, 10-11 Dec): dark mode edge fix, no-clip card glass (Settings 16 to ~10%). Before: local_e90ddfde-7fb6-4ef0-9920-99d1f20249af (local Mac, 10 Dec): #403 smoothness measured and full glass cards made faster (46% to 9% janky), travel buttons stacked. Before: session_01W2ZFMsFLyhveJYKUstp4CY (cloud, 9 Dec night): #404 merged, #403 owner notes, softer outline. Before: local Mac, 9 Dec evening: A55 glass round #402, full glass cards PR. Before: local Mac, 9 Dec: glass gaps closed, PRs #390-#401, 1.31.0 shipped. Before: local Mac, 8 Dec evening: What's New on #348, audit, Android 12 check. Before: local_e90ddfde-7fb6-4ef0-9920-99d1f20249af (local Mac, 7-8 Dec): 1.30.0 polish, PRs #372-#379. Before: session_01W2ZFMsFLyhveJYKUstp4CY (5 Nov-7 Dec): 1.14.0 to 1.29.0 (PRs #314-#331). Older ids: history, "Sessions (archive)".

## Session setup (cloud)

- No design repo to attach any more. `export ANDROID_HOME=/opt/android-sdk`; if the SDK is missing, `bash tools/cloud_setup.sh` (~2 min, safe to re-run).
- Content tests run from `tools/`: `cd tools && python3 -m unittest discover -s .`. Design tests: `./gradlew :design:testDebugUnitTest`.
- Whisper venv, Gradle and proxy quirks: history, "Cloud setup, details". Rendering a design page: Playwright is installed (`require('playwright')`); write the script to a file and run it from `/tmp`.

## Widget horizon arc (2026-12-11) — PR #409, branch claude/widget-horizon-arc
- Owner approved design: shallow circle arc (Fajr→Isha by day, Maghrib→Fajr at night), real sun/moon rides the arc, big faint (~25%) half sun/moon at top behind the arc, time + countdown inside the arc. Sizes 4x2 / 3x2 / 2x2 / 4x3 (chips row).
- Built: HorizonPainter.kt, HorizonLayout.kt; old Square/Medium/Wide/Card layouts removed. Unit tests + assembleSideload pass. Screenshots recorded locally only.
- Open: (1) owner check on the A55 (APK installed at end of session if adb worked); (2) 4x2 day drops the Maghrib label (no room); (3) widget asks system font "google-sans-flex" — check Samsung shows it, else bundle design/src/main/res/font/haho_google_sans_flex.ttf for the widget; (4) lintDebug not run; (5) then merge #409.
- PR #408 (reading bar pills) still waits for the owner's phone check, then merge. Then propose 1.32.0.
