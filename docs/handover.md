# Handover

What the next session needs, and nothing else. Read it first; update it before you stop, or
when the conversation is getting long. Keep it under ~6 KB: replace what is done, keep what is
open, facts only (PR numbers, ids, counts, decisions), each with where to check it. Finished
work, release details and hard-won facts go to `docs/history.md` (search it by row id, PR or
tool when a task touches them; don't read it end to end). Repeated procedures live in project
skills (`.claude/skills/`): `content-import`, `audio-recut`, `release`, `session-clear`, `motion`.

Last updated: 7 Dec 2026 (local Mac session: steps 4-8c merged, tab speed fixed, 8d in review).

## In flight

- **1.30.0 nearly done (7 Dec, local Mac session)**: plan in `docs/plan-1.30.0.md`. Merged: steps 1-3 (#334-#336), dock #337, Shalat tab #338, quieter Today #339, floating pieces #340 (shots renumbered 360-369), Expressive 8a Doa #342, 8c Salat tools #343, 8b Hafalan #345, tab speed #344.
  - #346 step 8d (Settings and the rest; deletes `HahoTopBar`, `HahoScreen`, `SettingsGroup`, `AdwamScreen`): local tests pass; CI screenshots were recording at handover. Review the shots (settings, onboarding, what's-new dialog, reading sheet), then merge when green.
  - Then step 9, release 1.30.0 (versionCode 75): needs the owner's yes. Plan's device checks: Android 8 emulator `qa_api26_widget`, an Android 12 emulator (none on the Mac; needs a system image, ask first), the owner's phone, TalkBack on the dock. What's-new lines for 8a-8d are already in the draft strings.
  - Tab speed cause (fixed in #344): the baseline profile was from 28 Oct and its tab taps looked for text the icon dock no longer has. New profile (emulator `qa_api37_profile`, about 20 min): Shalat slowest frame 150 ms to under 40 ms, Doa 85 to 40-57 ms (Redmi, sideload, speed-profile). Measure with the gfxinfo histogram per tab tap (dock y=2196, x=276/452/628/804). A "What's New" dialog appears on a fresh emulator; the generator does not dismiss it yet.
  - Material3 in our BOM is 1.4.0: the Expressive flexible top bars and ButtonGroup are internal or missing. 8a built `ExpressiveTopBar`/`ExpressiveScreen`, `ListGroup`, `ActionButtonGroup` in `design/.../component/` from public parts.
  - Owner's Mac overheats: Gradle `--max-workers=2`, one build at a time (helpers wait on `pgrep -f GradleDaemon`), `./gradlew --stop` after.
- **References (7 Dec)**: dinggao.design/library (paid web gallery; licence forbids using its code, feel only) for motion and the dock; liquidglass.onemorethink.dev (React/WebGL2, ideas only) for how each floating component behaves. Neither runs on Android.
- **Wasl restyle complete**: 1.26.0 to 1.29.0 (#318-#330); details in history.
- **1.25.0 phone check: the owner's feedback has not arrived** (their message held the placeholder `[paste what you see]`). Ask once more. Item list: history, 1.25.0 entry ("Unverified until a phone") and "Shipped" 1.16.0 to 1.24.0.
- **Left out on purpose**: Maulid, Isra Mi'raj and Nisfu Sya'ban in Islamic dates are a firm NO (owner, 4 Dec 2026: not sahih), not an open question; Travel mode is now inside the place chip (owner chose option B, 4 Dec; shipped in 1.29.0), no separate chip; no silencer unit test (needs the Android DND manager).
- **Small follow-ups (not done)**: Promo media is stale (pre-Wasl UI in all 34 posts); on hold (owner, 4 Dec 2026). LinkedIn post for 1.19 waits for the owner's device screenshots. Prayer-time accuracy closed: `tools/compare_equran.py` (myQuran v2) found all 7 cities within ±1 min of Kemenag, 1-7 Dec 2026, so no kecamatan picker.
- **Owner housekeeping**: delete the secret `HAHO_DESIGN_DEPLOY_KEY` (now unused) and the stray branches `claude/handover-1-19-0`, `claude/saved-places-dhikr-1-24-0`, `claude/undo-remove-island-haptics-1-24-1`, `claude/notion-promo-batch-1-o2p0c4` (merged), plus ~50 old merged `claude/*` branches (the cloud proxy refuses `git push --delete`).

## Next work

1. Finish 1.30.0 (see "In flight"): review and merge #346, then the release (needs the owner's yes).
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
- **Screenshots workflow**: start it right after pushing a UI change and push nothing while it runs. CI shows red until the bot's "Record screenshots on CI" commit; the workflow_dispatch Android run on that commit is the real one.
- Last session: session_01W2ZFMsFLyhveJYKUstp4CY (5 Nov-7 Dec): 1.14.0 to 1.29.0 (PRs #314-#331). CI note: the pull_request Android run often fails on Robolectric's Maven download; trust the workflow_dispatch run on the bot's screenshot commit. Older ids: history, "Sessions (archive)".

## Session setup (cloud)

- No design repo to attach any more. `export ANDROID_HOME=/opt/android-sdk`; if the SDK is missing, `bash tools/cloud_setup.sh` (~2 min, safe to re-run).
- Content tests run from `tools/`: `cd tools && python3 -m unittest discover -s .`. Design tests: `./gradlew :design:testDebugUnitTest`.
- Whisper venv, Gradle and proxy quirks: history, "Cloud setup, details". Rendering a design page: Playwright is installed (`require('playwright')`); write the script to a file and run it from `/tmp`.
