# Handover

What the next session needs, and nothing else. Read it first; update it before you stop, or
when the conversation is getting long. Keep it under ~6 KB: replace what is done, keep what is
open, facts only (PR numbers, ids, counts, decisions), each with where to check it. Finished
work, release details and hard-won facts go to `docs/history.md` (search it by row id, PR or
tool when a task touches them; don't read it end to end). Repeated procedures live in project
skills (`.claude/skills/`): `content-import`, `audio-recut`, `release`, `session-clear`, `motion`.

Last updated: 9 Dec 2026, ~12:30 WIB (all glass gaps closed and merged, NOT released; owner left with the phone, release 1.31.0 when back).

## In flight

- **1.30.1 shipped 8 Dec** (glass in the owner's Glass lab values; history "Shipped"). 1.30.0 shipped earlier the same day.
- **Glass is the owner's top priority** ("really obsessed with liquid glass", 8 Dec): match liquidglass.onemorethink.dev as closely as Android allows. Port notes and reference values: `docs/liquid-glass-port.md`.
  - Live values: `design/.../glass/GlassTuning.kt` (owner's numbers since #383). Hidden **Settings > Glass lab** (sideload only, `GlassLabRoute`) changes them live; nothing saved. To take new numbers: read them off the phone with `adb shell uiautomator dump` and set the defaults.
  - Tint is 0.58 by the owner's choice (8 Dec), below the old 0.78 text floor; input fields keep 0.78. Watch text contrast on cards (WCAG AA).
  - **Merged after 1.30.1, NOT released (ship as 1.31.0, versionCode 77)**: #387/#388 (pressed lens on slider, switch, checkbox, radio; dialog rim); #390 Today header logo + "Adwam", glass buttons no longer draw a 48 dp strip (`GlassButtonFrame`), Prayer tool row shares the header glass (`headerBelow`); #391 distance card Design A; #392 android-design skill; #393 live dialog glass (`rememberLivePageSnapshot`, redraws when the page redraws) + Glass lab switch "Full glass cards" (off by default, blur cost); #394 timetable today band round at both ends; #395 `GlassAccordion` on Methodology; #396 switch knob no longer stuck big after a flip; #397 fasting calendar redesign (one mark per meaning, Today button, swipe months, details in the card, each fast kind once, notes behind an info button); #398 dock's selected tab white in light mode. All but #395/#396 seen on the A55.
  - **Open PR `claude/light-glass-white`**: light mode floating glass and Tonal/Outlined glass buttons tint white (`glassChromeTint`, `glassButtonTint`), as in Liquid Glass UI; empty glass radio/checkbox lose the grey ring to match the source (owner's choice, 9 Dec; known 3:1 gap noted in `docs/accessibility.md`). Not seen on a phone yet (owner left).
  - Still not 1:1, by platform: Android 12 blurs but never bends; Android 8-11 is solid.
  - TalkBack by ear not done (owner or a person).
  - Owner's notes: `notes-1-30-0.md` in the owner's project folder. Audit: `docs/audit-1-30-0.md` (P0/P1 fixed in #382).
  - Working rules: build sideload locally and `adb install` to the owner's A55 (serial RRCX5049JQF; main is versionCode 76 and the A55 has a 76 sideload, so build at 76 or bump to 77 locally and revert) instead of waiting for CI; one Gradle at a time; merge origin/main before building for the owner; screenshot PNG conflicts: keep the branch side, CI re-records. Owner's Redmi Note 10 Pro (serial f03d9e46, Android 17) is the second test phone.
  - Emulators on the Mac: `qa_api26_widget` (Android 8), `qa_api31_blur` (Android 12, made 8 Dec), `qa_api37_profile` (Android 17, has TalkBack). `Medium_Phone_API_37.0` overloads the Mac (system watchdog restarts, 8 Dec): avoid.
  - Owner's Mac overheats: Gradle `--max-workers=2`, one build at a time (wait while `./gradlew --status` shows BUSY; never `pgrep -f GradleDaemon`, it matches its own shell and idle daemons and waits forever), `./gradlew --stop` after.
- **References (7 Dec)**: dinggao.design/library (paid web gallery; licence forbids using its code, feel only) for motion and the dock; liquidglass.onemorethink.dev (React/WebGL2, ideas only) for how each floating component behaves. Neither runs on Android.
- **1.25.0 phone check: the owner's feedback has not arrived** (their message held the placeholder `[paste what you see]`). Ask once more. Item list: history, 1.25.0 entry ("Unverified until a phone") and "Shipped" 1.16.0 to 1.24.0.
- **Left out on purpose**: Maulid, Isra Mi'raj and Nisfu Sya'ban in Islamic dates are a firm NO (owner, 4 Dec 2026: not sahih), not an open question; Travel mode is now inside the place chip (owner chose option B, 4 Dec; shipped in 1.29.0), no separate chip; no silencer unit test (needs the Android DND manager).
- **Small follow-ups (not done)**: Promo media is stale (pre-Wasl UI in all 34 posts); on hold (owner, 4 Dec 2026). LinkedIn post for 1.19 waits for the owner's device screenshots. Prayer-time accuracy closed: `tools/compare_equran.py` (myQuran v2) found all 7 cities within ±1 min of Kemenag, 1-7 Dec 2026, so no kecamatan picker.
- **Owner housekeeping**: delete the secret `HAHO_DESIGN_DEPLOY_KEY` (now unused) and the stray branches `claude/handover-1-19-0`, `claude/saved-places-dhikr-1-24-0`, `claude/undo-remove-island-haptics-1-24-1`, `claude/notion-promo-batch-1-o2p0c4` (merged), plus ~50 old merged `claude/*` branches (the cloud proxy refuses `git push --delete`).

## Next work

1. When the owner is back with the A55: merge `claude/light-glass-white` if green, install main on the phone for a last look (light mode: white glass; radio/checkbox without ring), then release 1.31.0 (owner said "we deploy" on 9 Dec; still say the version before merging the bump).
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
- Last session: local Mac, 9 Dec: glass gaps closed, PRs #390-#398. Before: local Mac, 8 Dec evening: What's New on #348, audit, Android 12 check. Before: local_e90ddfde-7fb6-4ef0-9920-99d1f20249af (local Mac, 7-8 Dec): 1.30.0 polish, PRs #372-#379. Before: session_01W2ZFMsFLyhveJYKUstp4CY (5 Nov-7 Dec): 1.14.0 to 1.29.0 (PRs #314-#331). Older ids: history, "Sessions (archive)".

## Session setup (cloud)

- No design repo to attach any more. `export ANDROID_HOME=/opt/android-sdk`; if the SDK is missing, `bash tools/cloud_setup.sh` (~2 min, safe to re-run).
- Content tests run from `tools/`: `cd tools && python3 -m unittest discover -s .`. Design tests: `./gradlew :design:testDebugUnitTest`.
- Whisper venv, Gradle and proxy quirks: history, "Cloud setup, details". Rendering a design page: Playwright is installed (`require('playwright')`); write the script to a file and run it from `/tmp`.
