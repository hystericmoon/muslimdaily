# Handover

What the next session needs, and nothing else. Read it first; update it before you stop, or
when the conversation is getting long. Keep it under ~6 KB: replace what is done, keep what is
open, facts only (PR numbers, ids, counts, decisions), each with where to check it. Finished
work, release details and hard-won facts go to `docs/history.md` (search it by row id, PR or
tool when a task touches them; don't read it end to end). Repeated procedures live in project
skills (`.claude/skills/`): `content-import`, `audio-recut`, `release`, `session-clear`, `motion`.

Last updated: 22 Dec 2026 (masjid art; promo film; 1.35.0 to 1.37.0 on main, not released).

## In flight

- **Masjid art (owner, Dec)**: built and merged with this handover. Not released; which version it ships in needs the owner's yes.
  - Owner's choices: fluted glass; six shapes (nested arch, ogee, eight-point star, arcade, Madinah striped arch, Makkah gate); umbrellas dropped; squarish; smooth light-to-dark gradient; dark mode at the calmer "Softer" strength (the first was too strong). Kaaba and Green Dome left out on purpose, out of respect.
  - Settings > Tampilan > Gambar masjid (owner asked for places, all colours and monochrome): shape; places (Today off by default, Ramadan card and shared images on; welcome screen always); colour (follows the app theme, or any of the 16 seeded themes); light gold or same colour.
  - Drawn in code (`design/.../art/`), no image files; hidden at large font scale (Today, Ramadan card, welcome screen); decorative for TalkBack; backed up by the generic settings export (no `BackupRepository` or database change).
  - Mock-up (private to the owner): https://claude.ai/artifact/4k2G8NowsNgQk54ZnH9PCf. New screenshots 392 to 395; next free number 396.
- **Ramadan plan: owner chose 1B, 2B, Full (22 Dec)**: https://claude.ai/artifact/XHDVg7z9nwfi2U3TWon8gc. Today reshapes in Ramadan plus a Ramadan page; sourced cards at the right moment plus a library; full month scope. Releases: 1.34.2 by 10 Jan (dates), 1.35.0 by 18 Jan (countdown, missed fasts, Qur'an plan), 1.36.0 by 1 Feb (Ramadan Today, reminders, guide, widget), 1.37.0 by 20 Feb (last ten nights, Eid, Shawwal). Still ask before each release, before content ships, and before merging saved-data changes. Not in scope: full-screen alarm, zakat calculator, imsakiyah poster with a mosque name.
  - **Rules for the build**: calculated dates and countdowns are labelled estimates; ask what the isbat announced, never a personal Eid date; no "forbidden" until it is answered; "Dzahabazh zhama'u" is said after breaking the fast; Qur'an plan is optional help, not a sunnah; zakat al-fitr is food; no imsak; no reward claims of our own.
  - **1.35.0, 1.36.0 and 1.37.0 are merged, not released** (#452 to #455, content_version 64). What each holds, the grades and what was left out: history, "Ramadan 1.34.2 to 1.37.0".
  - If a publisher objects to the English of `eid_02` (Bulugh al-Maram), blank its `translation_en`. The seven newest texts have no audio.

- **Promo film (22 Dec)**: re-made with the copy the owner approved (opening A, closing A); since 23 Dec with the owner's own ElevenLabs recording instead of Pakde's voice; vertical and widescreen, sent to the owner in the session; not in git. How to re-render: `tools/promo_film/README.md`; captions: `captions.md` there.
  - Not to be posted before 1.37.0 is released (it shows its Ramadan screens). Offered: English version, square cut.
  - Copy style the owner approved: `alvinindra/bahasa-skills` (MIT), read but not installed; the owner decides. It also turned up in the app: "Bangun" for "build" in the memorise steps (`memorize_step_build`, `memorize_build_start`; "Ulangi" or "Susun" reads better) and "Jadwal salat" on the month poster where the app writes "shalat". Not fixed yet.

- **1.34.2 is the latest release** (date fix, updater check, iftar_02 removed). Not checked on a phone after release. Sideload key is live; local A55 builds must be re-signed by the owner with `tools/sign_sideload.sh` (`docs/release.md`, "Sideload signing key"). Owner decisions: minSdk stays 26; do NOT shrink audio; glass on slow phones may fall back; TalkBack low priority.
  - **Update check NOT done** on the family phone still on 1.31.0 (not the Redmi): confirm the automatic update message appears and the update installs with data kept.
  - Notifying users: no server, so no push. Offered: a background update check with a phone notification (1.34.0+ only); not decided.
- **The local Mac folder is gone (owner, 18 Dec)**. Everything lives on GitHub. Audio-check tools: `tools/sound_check/` (whisper.cpp program `hear.cpp`, needs a build and the model; see its README). Dua audit CSVs: `docs/dua-audit-2026-12/`.
- **Dua content**: #424, #425, #428 merged and released (content_version 59). Kept on purpose in rows: Arabic words in [ ], "(الثَّوْبَ)" in dress_01, "(بِاسْمِهِ)" in funeral_02, translator words in [ ], verse numbers (`docs/content-guide.md`). 8 Quran rows with medium support stay whole (quran_03, 06, 07, 11, 18, 19, 26, 30).
  - The assistant checks audio itself; never ask the owner to listen.
  - Idea pending: a simple sheet, or paste in chat, for adding new duas (owner can paste Arabic, English, Indonesian; checks stay with Opus).
- **Release-ready audit (18 Dec)**: done in 1.34.1 (#436-#441, history). Updater SHA-256 check done in 1.34.2 (GitHub's asset `digest`). Left: remove `HandoverProvider` after the migration window (check how many users are still on the old package first).
- **Site refreshed and live (#446, 18 Dec)**: real A55 shots via `tools/site/capture_phone.py` (#444) and `tools/site/build_shots.py <png dir>`; Themes section (16 swatches, light/dark). Open: shots are in English (re-run capture with the phone in Indonesian for ID shots); burgundy-dark dzikir shows the Today shot (notification banner; re-shoot `--only dzikir-pagi --themes burgundy`).
- **Glass is the owner's top priority**: match liquidglass.onemorethink.dev as closely as Android allows. Notes: `docs/liquid-glass-port.md`; live values `design/.../glass/GlassTuning.kt`; hidden Settings > Glass lab. Shine scroll test on the A55: no slowdown (history). Forbidden strip vs the Today timeline line: check after Asr.
- **1.25.0 phone check**: feedback has not arrived. Ask once more.
- **Owner housekeeping**: delete the unused secret `HAHO_DESIGN_DEPLOY_KEY` and ~50 old merged `claude/*` branches (list: history; the cloud proxy refuses `git push --delete`).

## Next work

0. Ramadan: release 1.35.0, 1.36.0 and 1.37.0, proposed together as 1.37.0 before 18 Jan. Needs the owner's yes.
1. Family phone on 1.31.0: update message and update to 1.34.2 with data kept.
2. If the owner wants it: background update check with a notification (Opus for the plan).
3. Next glass tuning; old phone checks as the owner brings them.

## Waiting on the owner

- **Release 1.37.0**: asked several times on 22 Dec, not answered yet.
- Masjid art: which version it ships in.
- Promo campaign (34 posts to 5 Jan, owner posts; media on orphan branch `promo-assets`, never merge): history, "Promo campaign".
- IslamHouse licence: reply recorded (`docs/islamhouse-licence-request.md`), credits done.
- Oppo user's widget feedback via Diagnostics (1.5.0): no reply recorded.
- Play release on hold (no budget, 1 Nov): "Needs doing" in `docs/play-store.md`. Empty `source_1_no` (5 rows) and widget QA left (5.4c, 5.4 legacy, a third-party launcher): history, "Closed open-work items".

Not to do: the Wear OS app (owner, 31 Oct); an iPhone/iPad version (owner, 22 Dec, after hearing the cost and limits); deleting count notes inside duas (after_salah_01/04, sleep_08, fear_05, news_05).

## Sessions

- **Owner wants the latest APK with all new fixes, always (16 Nov)**: after each merge offer the release (version first) or the CI `apks` artifact.
- Give every time to the owner in WIB (UTC+7); tool results print UTC.
- Work on Adwam only (owner, 31 Oct). Clearing routine: the `session-clear` skill. CI details (#350): history.
- **Orchestration (owner, 12 Dec)**: the main session only plans, briefs, reviews, merges and reports; Sonnet and Haiku sub-agents execute; Opus steps in only for a bug Sonnet can't solve.
- **Screenshots**: CI records the screenshots on same-repo PRs and commits them to the branch; review the PNG diff in the PR (`115-whats-new-font200` sometimes records blank, 9 KB: restore the old one). Push nothing to the branch while CI runs (pull first).
- Last session: cloud, 18 to 22 Dec (session_01W2ZFMsFLyhveJYKUstp4CY): release 1.34.2, #449 to #458, the promo film. Before: cloud, 18 Dec: #436-#442 and release 1.34.1;  local Mac, 17-18 Dec, #423-#434 and 1.34.0. Older: history, "Sessions (archive)".

## Session setup (cloud)

- No design repo to attach any more. `export ANDROID_HOME=/opt/android-sdk`; if the SDK is missing, `bash tools/cloud_setup.sh` (~2 min, safe to re-run).
- Content tests run from `tools/`: `cd tools && python3 -m unittest discover -s .`. Design tests: `./gradlew :design:testDebugUnitTest`.
- Whisper venv, Gradle and proxy quirks: history, "Cloud setup, details". Rendering a design page: Playwright is installed (`require('playwright')`); write the script to a file and run it from `/tmp`.
