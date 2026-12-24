# Handover

What the next session needs, and nothing else. Read it first; update it before you stop, or
when the conversation is getting long. Keep it under ~6 KB: replace what is done, keep what is
open, facts only (PR numbers, ids, counts, decisions), each with where to check it. Finished
work, release details and hard-won facts go to `docs/history.md` (search it by row id, PR or
tool when a task touches them; don't read it end to end). Repeated procedures live in project
skills (`.claude/skills/`): `content-import`, `audio-recut`, `release`, `session-clear`, `motion`.

Last updated: 24 Dec 2026 WIB (motion built, release check started).

## In flight

- **1.40.0 is the latest release** (versionCode 86, #480): update notification, chosen translation in shared images and the routine editor. The first notification users can get is for the version after it. Not yet checked on the owner's phone.
- **Motion "Numbers arrive" (owner chose B, 24 Dec)**: on every tab change and page opening, cards rise in order and times slide in digit by digit; Back shows everything at once. Code: `design/.../glass/Arrival.kt`; rules and preview: the `motion` skill. Merged (#487), not released yet: propose 1.41.0.
- **Release check (owner asked, 24 Dec)**: security, speed, size, stability, before going public. Security: updater, permissions, exported parts, release signing and libraries (OSV; only Guava GHSA-xxph-c9ww-hj94, Java deserialization, unused here) need no change. Size: 39 MB, 31 of it audio. Fixed in the "Stability" PR: a failed reminder stopping the next ones, a damaged settings file (resets to defaults, not simulated in a test), unusable backup values, settings buttons without a fallback. Open: regenerate the baseline profile (older than the motion; "Baseline profile" workflow); the owner turns on secret scanning, push protection and Dependabot alerts (blocked from the cloud).
- **Update notification (owner chose A for all, 23 Dec)**: silent, one tap to the update page; once per version; own switch under "Periksa otomatis", on by default. A background check must not reset the 20 h in-app check. Code: `app/.../update/`, `Notifier.kt`.
- **Promo film, carousel look** (owner approved 23 Dec): 3D phones, arch artwork, real glass; vertical, square and widescreen in Indonesian and English. Replaces every earlier film. **All six done, 24 Dec (WIB)** (#483), stored in `films/` on `promo-assets` (public); the owner has not commented on them yet. Not in git: re-render with `tools/promo_film/README.md`. three.js (MIT) draws the phone; it is not committed. The owner posts with `tools/promo_film/captions.md`; captions keep "Narasi dibuat dengan suara AI".
  - The source line under the Eid takbir (`eid_01`) stays Indonesian in the English film (owner agreed, 23 Dec).
- **Feature carousel**: 8 slides, Indonesian and English, 3D phones, on the canvas https://claude.ai/artifact/KWTNEsGBh6LTeMgC9z1KN2 (23 Dec); the owner posts; the 16 PNGs are in `carousel-features/` on `promo-assets`. Scripts: `tools/promo_carousel/README.md`.
- **Rules that stay**: Ramadan (1 Ramadan is 8 Feb 2027 by the app's calculation; dates are labelled estimates) and the masjid art: history, "Ramadan 1.34.2 to 1.37.0", "Masjid art" and "Moved from handover, 23 Dec". Widgets: "Sekarang" is `TodayStateBuilder`'s `data.current`, never a second rule. minSdk stays 26; do not shrink audio; TalkBack low priority. The assistant checks audio itself. Glass is done (owner); no more tuning unless asked. Next free screenshot number: check `RoutineScreenshotTest`.

## Next work

1. 1.40.0 phone check by the owner: the switch in App updates, a shared dua image in English.
2. Films: the last English "Adwam" sounded like "Adwan" (owner, 24 Dec); fixed with the clearer take from the first line, new English films on `promo-assets`; the owner accepted them as they are (24 Dec), so do not raise the word again. Sound only: `mix.py`, then swap the audio; picture: README.
3. Website screenshots in Indonesian: the owner runs `tools/site/capture_phone.py --package id.haho.adwam.debug` with the phone in Indonesian and sends the zip; then `tools/site/build_shots.py`, Indonesian alt text, burgundy dark dzikir banner (Sonnet).
4. Small: remove `HandoverProvider` after the migration window. Idea: a simple sheet for adding duas (checks stay with Opus).

## Waiting on the owner

- GitHub tidy-up: branches done (main, `promo-assets`, `release-1.10.2` stay). Left for the owner: delete the unused secret `HAHO_DESIGN_DEPLOY_KEY` (Settings, Secrets and variables, Actions).
- 1.25.0 phone check: no feedback yet; ask once more.
- Old promo campaign (34 posts): ended, it shows the old app; media removed from `promo-assets` 24 Dec (owner). The Notion calendar still lists it with dead links: offer to mark those posts "Don't post".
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
- Last session: cloud, 18 to 24 Dec (session_01W2ZFMsFLyhveJYKUstp4CY): releases 1.34.2, 1.37.0, 1.38.0, 1.39.0 and 1.40.0, #449 to #483, the promo film, the masjid art, the widgets. Before: cloud, 18 Dec: #436-#442 and release 1.34.1;  local Mac, 17-18 Dec, #423-#434 and 1.34.0. Older: history, "Sessions (archive)".

## Session setup (cloud)

- No design repo to attach any more. `export ANDROID_HOME=/opt/android-sdk`; if the SDK is missing, `bash tools/cloud_setup.sh` (~2 min, safe to re-run).
- Content tests run from `tools/`: `cd tools && python3 -m unittest discover -s .`. Design tests: `./gradlew :design:testDebugUnitTest`.
- Whisper venv, Gradle and proxy quirks: history, "Cloud setup, details". Rendering a design page: Playwright is installed (`require('playwright')`); write the script to a file and run it from `/tmp`.
