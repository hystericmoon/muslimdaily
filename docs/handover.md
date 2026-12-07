# Handover

What the next session needs, and nothing else. Read it first; update it before you stop, or
when the conversation is getting long. Keep it under ~6 KB: replace what is done, keep what is
open, facts only (PR numbers, ids, counts, decisions), each with where to check it. Finished
work, release details and hard-won facts go to `docs/history.md` (search it by row id, PR or
tool when a task touches them; don't read it end to end). Repeated procedures live in project
skills (`.claude/skills/`): `content-import`, `audio-recut`, `release`, `session-clear`, `motion`.

Last updated: 7 Dec 2026 (local Mac session: owner chose tabs B, M3 defaults, glass on the floating layer, dinggao dock; plan for 1.30.0 written).

## In flight

- **1.30.0 in progress (paused 7 Dec, local Mac session)**: plan and decisions in `docs/plan-1.30.0.md` (owner approved, building). Merged: step 1 theme reset (#334), step 2 glass engine with Backdrop (#335, owner OK'd the dependency), step 3 motion (#336), step 5 Shalat tab, Alat removed, Tasbih in Doa (#338). Open PRs, merge in this order:
  - #337 step 4 dock (`claude/dock-1-30-0`): checked on the owner's Redmi (blur, lens centred, dark arc removed). Main is merged in (4 tabs, Shalat icon); post-merge tests not run yet. Run tests, then Screenshots, then merge.
  - Tab speed (`claude/tab-speed-1-30-0`, WIP commit on top of the dock branch, no PR yet): owner says tab switching lags. Redmi, sideload build, 12 dock taps: about 13-15% janky frames, p99 89 ms. Done: fade-through for dock tab switches (90/150 ms, shared axis kept inside a tab): no gain (13.35% to 14.40%). Glass off ("Kurangi transparansi") measured 11.65%, so the glass costs only about 3 points. Main cause from a phone trace: the first frame of Doa and Today spends about 100 ms in measure/layout (each tab composed from scratch). Note `adb install` leaves the app uncompiled (`verify`), which overstates lag. Next: `adb shell cmd package compile -m speed-profile -f id.haho.adwam.debug`, re-measure, make tab first frames cheaper, refresh the baseline profile without the owner's phone (emulator `qa_api26_widget`).
  - #339 step 6 quieter Today (`claude/today-1-30-0`, draft): reviewed, good; main is merged in, tests not re-run. Run tests, `gh pr ready 339`, Screenshots, merge (after #337, merge main again).
  - #340 step 7 floating pieces (`claude/floating-1-30-0`, draft): to do before ready: no 0.96 scale behind sheets over reading screens (Arabic never moves; keep dim + blur), segmented selected pill must stand out (surfaceContainerLowest/Highest + shadow, SemiBold label), merge main, full tests; screenshot shots 350-359 not recorded yet (check the number clash with #338's 350/351).
  - Then step 8a-8d (Expressive pass), step 9 release 1.30.0 (versionCode 75, needs the owner's yes).
  - Owner's Mac overheats: Gradle with `--max-workers=2`, one build at a time, `./gradlew --stop` after.
- **References (7 Dec)**: dinggao.design/library (paid web gallery; licence forbids using its code, feel only) for motion and the dock; liquidglass.onemorethink.dev (React/WebGL2, ideas only) for how each floating component behaves. Neither runs on Android.
- **Wasl restyle complete**: 1.26.0 to 1.29.0 (#318-#330); details in history.
- **1.25.0 phone check: the owner's feedback has not arrived** (their message held the placeholder `[paste what you see]`). Ask once more. Item list: history, 1.25.0 entry ("Unverified until a phone") and "Shipped" 1.16.0 to 1.24.0.
- **Left out on purpose**: Maulid, Isra Mi'raj and Nisfu Sya'ban in Islamic dates are a firm NO (owner, 4 Dec 2026: not sahih), not an open question; Travel mode is now inside the place chip (owner chose option B, 4 Dec; shipped in 1.29.0), no separate chip; no silencer unit test (needs the Android DND manager).
- **Small follow-ups (not done)**: Promo media is stale (pre-Wasl UI in all 34 posts); on hold (owner, 4 Dec 2026). LinkedIn post for 1.19 waits for the owner's device screenshots. Prayer-time accuracy closed: `tools/compare_equran.py` (myQuran v2) found all 7 cities within ±1 min of Kemenag, 1-7 Dec 2026, so no kecamatan picker.
- **Owner housekeeping**: delete the secret `HAHO_DESIGN_DEPLOY_KEY` (now unused) and the stray branches `claude/handover-1-19-0`, `claude/saved-places-dhikr-1-24-0`, `claude/undo-remove-island-haptics-1-24-1`, `claude/notion-promo-batch-1-o2p0c4` (merged), plus ~50 old merged `claude/*` branches (the cloud proxy refuses `git push --delete`).

## Next work

1. Finish 1.30.0 (see "In flight"): merge #337, tab speed, #339, #340, then steps 8a-8d and the release.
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
