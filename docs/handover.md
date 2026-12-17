# Handover

What the next session needs, and nothing else. Read it first; update it before you stop, or
when the conversation is getting long. Keep it under ~6 KB: replace what is done, keep what is
open, facts only (PR numbers, ids, counts, decisions), each with where to check it. Finished
work, release details and hard-won facts go to `docs/history.md` (search it by row id, PR or
tool when a task touches them; don't read it end to end). Repeated procedures live in project
skills (`.claude/skills/`): `content-import`, `audio-recut`, `release`, `session-clear`, `motion`.

Last updated: 17 Dec 2026 (1.33.0 is the latest release; nothing released since).

## In flight

- **Version stays 1.33.0** (shipped 12 Dec, PR #421; details: history, "Shipped"). Sideload key is live; local A55 builds must be re-signed with `tools/sign_sideload.sh` (`docs/release.md`, "Sideload signing key"). Owner decisions from the lean/secure pass: minSdk stays 26; do NOT shrink audio; glass on slow phones may fall back; TalkBack low priority.
  - **Update check of 1.33.0 NOT done** on the second phone (the family phone on 1.31.0, not the Redmi): the phone was not available. Code reading only: the automatic update message does not use the button that crashed in 1.31.0; it checks on a cold start and at least 20 hours after the last check. Still open.
  - Owner asked about notifying users: no server, so no push. Offered: a background update check with a phone notification (helps 1.33.0+ only); not decided.
- **PR #423 (glass shine, merged)**: edge light and shade on glass buttons and held controls, default 0.6, slider in Glass lab, notes in `docs/liquid-glass-port.md`. Owner tried it on the A55: "looks good". Not measured: scrolling speed on the A55. Needs an APK signed by the owner (`tools/sign_sideload.sh`); do this before the next release.
- **Dua texts and splits**:
  - PR #424 (merged): stray marks in dua texts are cleaned at build time (`tools/text_marks.py`, called from `tools/build_content.py`; the build fails if a word changes). 260 duas / 468 texts changed, no words changed, CSV source untouched, content_version 56.
  - **PR #425 "Dua only" (open, branch `claude/dua-only`, worktree dua-wt; content: merge only after the owner's yes)**: (a) 10 entries hold only the dua, 329 -> 333 rows (witr_05, children_03, funeral_09, condolence_02 new; adhan_01 stays a reading card); (b) 54 long duas in shorter phrases, no word changed; morning_01/evening_01 skip the chapter name the reciter says. 162 tool tests pass. Whisper check: the 14 entries of (a) hold the right words, (b) was checked before the splits were placed. Not seen on a phone.
  - **Last sound check of every dua** runs apart from any session: result in `dua-audit-2026-12/sound-check/all.txt` (last line "N flagged"; if it is missing, run `python3 all.py` there, ~15 min). Look at lines marked NEW first. Whisper mishears very short clips and invents text over silence: a flag is a cut error only when neighbouring words are inside the cut. Fix wrong cuts in `content/source/duas.csv`, build, test, push, then ask the owner one question: add #425?
  - The assistant checks the audio itself; never ask the owner to listen.
  - Audit of 329 duas: data in `~/Documents/Claude/adwam/dua-audit-2026-12/`. 8 Quran rows with medium support (quran_03, 06, 07, 11, 18, 19, 26, 30) stay whole.
  - Audit files (owner's Mac, outside the repo): `~/Documents/Claude/adwam/dua-audit-2026-12/`.
  - Also pending the owner's choice: Arabic [ ] marks (15), notes inside the Arabic (12), English comments in brackets (40), moving the count note in after_salah_02 to a note below (not deleting it, see "Not to do").
  - Idea pending: a simple sheet, or paste in chat, for adding new duas.
- **Glass is the owner's top priority** ("really obsessed with liquid glass", 8 Dec): match liquidglass.onemorethink.dev as closely as Android allows. Port notes: `docs/liquid-glass-port.md`.
  - Live values: `design/.../glass/GlassTuning.kt`. Hidden **Settings > Glass lab** (debug and beta builds, `GlassLabRoute`) changes them live; nothing saved. New numbers: read off the phone with `adb shell uiautomator dump`.
  - **Forbidden strip "clashes with the vertical line behind it"** (Today timeline): only shows in a forbidden time. Check on the A55 after Asr.
  - Working rules: build sideload locally and `adb install` to the owner's A55 (serial RRCX5049JQF); Redmi Note 10 Pro (f03d9e46, Android 17) is the second phone. Owner's Mac overheats: `--max-workers=2`, one build at a time, `./gradlew --stop` after.
- **1.25.0 phone check**: feedback has not arrived (placeholder `[paste what you see]`). Ask once more. Items: history, 1.25.0 entry.
- **Owner housekeeping**: delete the unused secret `HAHO_DESIGN_DEPLOY_KEY` and ~50 old merged `claude/*` branches (list: history, "Closed open-work items"; the cloud proxy refuses `git push --delete`).

## Next work

1. Family phone on 1.31.0: confirm the automatic update message appears and 1.33.0 installs with data kept.
2. Measure A55 scrolling of the new shine with an owner-signed APK (`tools/sign_sideload.sh`) before the next release.
3. PR #425: read the sound check, fix, then get the owner's yes. Other mark choices (above) are still open.
4. If the owner wants it: background update check with a notification (Opus for the plan).
5. Forbidden strip check; next glass tuning. Old phone checks (1.29.0, 1.28.0, 1.27.0, 1.25.0) as the owner brings them.

## Waiting on the owner

- Promo campaign (34 posts to 5 Jan, owner posts; media on orphan branch `promo-assets`, never merge): history, "Promo campaign".
- IslamHouse licence: reply recorded (`docs/islamhouse-licence-request.md`), credits done.
- Oppo user's widget feedback via Diagnostics (1.5.0): no reply recorded.
- Play release on hold (no budget, 1 Nov): "Needs doing" in `docs/play-store.md`. Empty `source_1_no` (5 rows) and widget QA left (5.4c, 5.4 legacy, a third-party launcher): history, "Closed open-work items".

Not to do: the Wear OS app (owner, 31 Oct); deleting count notes inside duas (after_salah_01/04, sleep_08, fear_05, news_05).

## Sessions

- **Owner wants the latest APK with all new fixes, always (16 Nov)**: after each merge offer the release (version first) or the CI `apks` artifact.
- Give every time to the owner in WIB (UTC+7); tool results print UTC.
- Work on Adwam only (owner, 31 Oct). Clearing routine: the `session-clear` skill. CI details (#350): history.
- **Orchestration (owner, 12 Dec)**: the main session only plans, briefs, reviews, merges and reports; Sonnet and Haiku sub-agents execute; Opus steps in only for a bug Sonnet can't solve.
- **Screenshots**: CI records the screenshots on same-repo PRs and commits them to the branch; review the PNG diff in the PR. Push nothing to the branch while CI runs (pull first).
- Last session: 17 Dec, glass shine (#423) and dua cleanup (#424) merged; PR #425 (dua only) open; 54 splits are in it, last sound check running. Older: history, "Sessions (archive)".

## Session setup (cloud)

- No design repo to attach any more. `export ANDROID_HOME=/opt/android-sdk`; if the SDK is missing, `bash tools/cloud_setup.sh` (~2 min, safe to re-run).
- Content tests run from `tools/`: `cd tools && python3 -m unittest discover -s .`. Design tests: `./gradlew :design:testDebugUnitTest`.
- Whisper venv, Gradle and proxy quirks: history, "Cloud setup, details". Rendering a design page: Playwright is installed (`require('playwright')`); write the script to a file and run it from `/tmp`.
