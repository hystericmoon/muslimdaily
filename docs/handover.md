# Handover

What the next session needs, and nothing else. Read it first; update it before you stop, or
when the conversation is getting long. Keep it under ~6 KB: replace what is done, keep what is
open, facts only (PR numbers, ids, counts, decisions), each with where to check it. Finished
work, release details and hard-won facts go to `docs/history.md` (search it by row id, PR or
tool when a task touches them; don't read it end to end). Repeated procedures live in project
skills (`.claude/skills/`): `content-import`, `audio-recut`, `release`, `session-clear`, `motion`.

Last updated: 12 Dec 2026, ~01:15 WIB (#402, #404, #403, widget #409, Glass lab #410 merged, NOT released: ship as 1.32.0 after the owner's yes; reading-bar PR #408 open, see below).

## In flight

- **Glass is the owner's top priority** ("really obsessed with liquid glass", 8 Dec): match liquidglass.onemorethink.dev as closely as Android allows. Port notes and reference values: `docs/liquid-glass-port.md`.
  - Live values: `design/.../glass/GlassTuning.kt` (owner's numbers since #383). Hidden **Settings > Glass lab** (debug and beta builds only since #410, `GlassLabRoute`) changes them live; nothing saved. To take new numbers: read them off the phone with `adb shell uiautomator dump` and set the defaults.
  - **1.31.0 shipped 9 Dec** (all glass gaps #387-#401; history "Shipped"). Light mode glass is see-through white; shadows stay outside glass (`outerShadow`).
  - **Merged after 1.31.0, NOT released (ship as 1.32.0)**: #402, #404 (history, 9 Dec), #403 full glass cards, #409 widget horizon arc, #410 Glass lab dev/beta only (history, 11-12 Dec). 1.31.0 has an update-check crash (fixed on main): What's New for 1.32.0 should say the update check works again, and 1.31.0 users must install 1.32.0 by hand.
  - **Reading bar PR #408 (`claude/reading-bar-pills`)**: `MarkRow` in `feature/run/RunScreen.kt`; three 52 dp glass pills (side 64 dp, 52 when undo shows). Owner (12 Dec): "Tandai sudah dibaca" wrapped to 2 lines; chose option A (decision page https://claude.ai/artifact/4m5C8e1sHousxB16Pq8zLn): visible label "Tandai dibaca" before, "Sudah dibaca" (EN "Read", new `run_read_done`) after; TalkBack keeps `run_read_undo`. A Sonnet agent was pushing that change when the session was cleared: check the branch log for it; if missing, redo it. Then owner checks on the A55 (CI `apks` zip): counted dua with undo, done/gold, large text column, dark mode. Then merge (merge main first: handover.md conflict, keep main's).
  - **Forbidden strip "clashes with the vertical line behind it"** (Today timeline): not seen yet; only shows in a forbidden time. Check on the A55 after Asr. Rail (RailX 26 dp, `TodayTimeline`) and its red dashed segment sit beside the strip.
  - Still not 1:1, by platform: Android 12 blurs but never bends; Android 8-11 is solid.
  - TalkBack by ear not done (owner or a person).
  - Owner's notes: `notes-1-30-0.md` in the owner's project folder. Audit: `docs/audit-1-30-0.md` (P0/P1 fixed in #382).
  - Working rules: build sideload locally and `adb install` to the owner's A55 (serial RRCX5049JQF; main is versionCode 77 after 1.31.0) instead of waiting for CI; one Gradle at a time; merge origin/main before building for the owner; screenshot PNG conflicts: keep the branch side, CI re-records. Owner's Redmi Note 10 Pro (serial f03d9e46, Android 17) is the second test phone.
  - Owner's Mac overheats: Gradle `--max-workers=2`, one build at a time (wait while `./gradlew --status` shows BUSY; never `pgrep -f GradleDaemon`, it matches its own shell and idle daemons and waits forever), `./gradlew --stop` after.
- **1.25.0 phone check: the owner's feedback has not arrived** (their message held the placeholder `[paste what you see]`). Ask once more. Item list: history, 1.25.0 entry ("Unverified until a phone") and "Shipped" 1.16.0 to 1.24.0.
- **Left out on purpose**: Maulid, Isra Mi'raj and Nisfu Sya'ban in Islamic dates are a firm NO (owner, 4 Dec 2026: not sahih), not an open question; Travel mode is now inside the place chip (owner chose option B, 4 Dec; shipped in 1.29.0), no separate chip; no silencer unit test (needs the Android DND manager).
- Moved to history (12 Dec): tint 0.58 contrast numbers, 9 Dec A55 checks, small follow-ups (promo media on hold, LinkedIn 1.19, prayer-time accuracy closed).
- **Owner housekeeping**: delete the secret `HAHO_DESIGN_DEPLOY_KEY` (now unused) and the stray branches `claude/handover-1-19-0`, `claude/saved-places-dhikr-1-24-0`, `claude/undo-remove-island-haptics-1-24-1`, `claude/notion-promo-batch-1-o2p0c4` (merged), plus ~50 old merged `claude/*` branches (the cloud proxy refuses `git push --delete`).

## Next work

1. Reading bar #408 (above): confirm the label commit and green CI, give the owner the `apks` link, get the phone OK, merge.
2. Check the forbidden strip in a forbidden time (after Asr; ask the owner for a screenshot in the cloud); then propose release 1.32.0 stable (versionCode 78; needs the owner's yes). 1.32.0 = #402, #404, #403, #409, #410, #408. Use the `release` skill.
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
- **Orchestration (owner, 12 Dec)**: the main session only plans, briefs, reviews, merges and reports; Sonnet and Haiku sub-agents execute; Opus steps in only for a bug Sonnet can't solve.
- **Opus (owner, 3 Dec)**: the owner asked to move to Opus for the overhaul. The 16 Nov "no Opus budget" note is lifted for this work; ask before assuming it for other work.
- **CI (#350)**: on same-repo PRs android.yml records the screenshots, commits them as "Record screenshots on CI [skip ci]" and sets a "CI" status on that commit; main, manual and fork runs verify. Robolectric runs offline (pinned android-all jar). screenshots.yml is gone.
- **Screenshots**: CI records the screenshots on same-repo PRs and commits them to the branch; review the PNG diff in the PR. Push nothing to the branch while CI runs (pull first).
- Last session: session_01W2ZFMsFLyhveJYKUstp4CY (cloud, 11-12 Dec night): widget #409 and Glass lab #410 merged, reading bar label (option A) on #408, update crash traced. Older: history, "Sessions (archive)".

## Session setup (cloud)

- No design repo to attach any more. `export ANDROID_HOME=/opt/android-sdk`; if the SDK is missing, `bash tools/cloud_setup.sh` (~2 min, safe to re-run).
- Content tests run from `tools/`: `cd tools && python3 -m unittest discover -s .`. Design tests: `./gradlew :design:testDebugUnitTest`.
- Whisper venv, Gradle and proxy quirks: history, "Cloud setup, details". Rendering a design page: Playwright is installed (`require('playwright')`); write the script to a file and run it from `/tmp`.
