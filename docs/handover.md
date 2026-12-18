# Handover

What the next session needs, and nothing else. Read it first; update it before you stop, or
when the conversation is getting long. Keep it under ~6 KB: replace what is done, keep what is
open, facts only (PR numbers, ids, counts, decisions), each with where to check it. Finished
work, release details and hard-won facts go to `docs/history.md` (search it by row id, PR or
tool when a task touches them; don't read it end to end). Repeated procedures live in project
skills (`.claude/skills/`): `content-import`, `audio-recut`, `release`, `session-clear`, `motion`.

Last updated: 18 Dec 2026 (1.34.1 released, PR #442; details: history, "Shipped").

## In flight

- **1.34.1 is the latest release** (patch: smaller APK, privacy wording; 1.34.0 had glass shine, dua changes, security). Not checked on a phone after release. Sideload key is live; local A55 builds must be re-signed by the owner with `tools/sign_sideload.sh` (`docs/release.md`, "Sideload signing key"). Owner decisions: minSdk stays 26; do NOT shrink audio; glass on slow phones may fall back; TalkBack low priority.
  - **Update check NOT done** on the family phone still on 1.31.0 (not the Redmi): confirm the automatic update message appears and the update installs with data kept.
  - Notifying users: no server, so no push. Offered: a background update check with a phone notification (1.34.0+ only); not decided.
- **The local Mac folder is gone (owner, 18 Dec)**. Everything lives on GitHub. Audio-check tools: `tools/sound_check/` (whisper.cpp program `hear.cpp`, needs a build and the model; see its README). Dua audit CSVs: `docs/dua-audit-2026-12/`.
- **Dua content**: #424, #425, #428 merged and released (content_version 59). Kept on purpose in rows: Arabic words in [ ], "(الثَّوْبَ)" in dress_01, "(بِاسْمِهِ)" in funeral_02, translator words in [ ], verse numbers (`docs/content-guide.md`). 8 Quran rows with medium support stay whole (quran_03, 06, 07, 11, 18, 19, 26, 30).
  - The assistant checks audio itself; never ask the owner to listen.
  - Idea pending: a simple sheet, or paste in chat, for adding new duas (owner can paste Arabic, English, Indonesian; checks stay with Opus).
- **Release-ready audit (18 Dec)**: done in 1.34.1 (#436-#441, history). Left: updater SHA-256 check (optional); remove `HandoverProvider` after the migration window (check how many users are still on the old package first).
- **Site refresh** (`claude/site-refresh`, 770ffc69, no PR): new feature grid in `site/index.html`; test-suite shots show placeholder Arabic and no glass. Real shots: owner ran `tools/site/capture_phone.py` (#444; `--package id.haho.adwam.debug`, the A55 test build) on 18 Dec: 82 ok (core 10 screens light/dark, home screen + widget, Today and Dzikir pagi × 15 themes × light/dark), 168 MB PNG on the owner's Mac. Owner will share a Google Drive link (fetch with the Drive connector). Then Sonnet: crop status bar, webp, add a theme gallery, "Pasang Adwam" just before the footer, fix the theme card, render phone + desktop for the owner, open the PR.
- **Glass is the owner's top priority**: match liquidglass.onemorethink.dev as closely as Android allows. Notes: `docs/liquid-glass-port.md`; live values `design/.../glass/GlassTuning.kt`; hidden Settings > Glass lab. Shine scroll test on the A55: no slowdown (history). Forbidden strip vs the Today timeline line: check after Asr.
- **1.25.0 phone check**: feedback has not arrived. Ask once more.
- **Owner housekeeping**: delete the unused secret `HAHO_DESIGN_DEPLOY_KEY` and ~50 old merged `claude/*` branches (list: history; the cloud proxy refuses `git push --delete`).

## Next work

1. Family phone on 1.31.0: update message and update to 1.34.1 with data kept.
2. Site refresh once the owner's screenshots arrive (above).
3. If the owner wants it: background update check with a notification (Opus for the plan).
4. Next glass tuning; old phone checks as the owner brings them.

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
- Last session: cloud, 18 Dec: #436-#442 and release 1.34.1. Before: local Mac, 17-18 Dec, #423-#434 and 1.34.0. Older: history, "Sessions (archive)".

## Session setup (cloud)

- No design repo to attach any more. `export ANDROID_HOME=/opt/android-sdk`; if the SDK is missing, `bash tools/cloud_setup.sh` (~2 min, safe to re-run).
- Content tests run from `tools/`: `cd tools && python3 -m unittest discover -s .`. Design tests: `./gradlew :design:testDebugUnitTest`.
- Whisper venv, Gradle and proxy quirks: history, "Cloud setup, details". Rendering a design page: Playwright is installed (`require('playwright')`); write the script to a file and run it from `/tmp`.
