# Handover

What the next session needs, and nothing else. Read it first; update it before you stop, or
when the conversation is getting long. Keep it under ~6 KB: replace what is done, keep what is
open, facts only (PR numbers, ids, counts, decisions), each with where to check it. Finished
work, release details and hard-won facts go to `docs/history.md` (search it by row id, PR or
tool when a task touches them; don't read it end to end). Repeated procedures live in project
skills (`.claude/skills/`): `content-import`, `audio-recut`, `release`, `session-clear`, `motion`.

Last updated: 23 Dec 2026 (update notification merged, square film sent, English stills sent).

## In flight

- **1.39.0 is the latest release** (versionCode 85). Next: **1.40.0** (versionCode 86): the update notification and the chosen translation in shared images and the routine editor, both on main (#478). Version and What's New text were proposed on 23 Dec: **wait for the owner's yes before merging a `versionName` change**.
- **Update notification (owner chose A for all, 23 Dec)**: silent, one tap to the update page; once per version; own switch under "Periksa otomatis", on by default. A background check must not reset the 20 h in-app check. Code: `app/.../update/`, `Notifier.kt`.
- **Promo film**: version 3 (vertical, widescreen, Indonesian) is final and was sent; the owner posts it with `tools/promo_film/captions.md`. Not in git: re-render with the README there. Never post the 22 Dec film. Captions keep "Narasi dibuat dengan suara AI".
  - **Square (1080x1080)**: done and sent, 23 Dec.
  - **English**: recordings, stills, on-screen text and narration are done; check stills in all formats were sent on 23 Dec. **Wait for the owner's yes**, then render with `FILM_LANG=en` (README), one format at a time. The recordings (`/tmp/film-en`) are lost with the container: record again if it is new. Ask the owner to listen for "Adwam" in the first film sent.
  - Seen in the English app: the source line under the Eid takbir (`eid_01`) is Indonesian ("takbir sahabat Ibnu Mas'ud"); asked the owner whether to leave it.
- **Rules that stay**: Ramadan (1 Ramadan is 8 Feb 2027 by the app's calculation; dates are labelled estimates) and the masjid art: history, "Ramadan 1.34.2 to 1.37.0", "Masjid art" and "Moved from handover, 23 Dec". Widgets: "Sekarang" is `TodayStateBuilder`'s `data.current`, never a second rule. minSdk stays 26; do not shrink audio; TalkBack low priority. The assistant checks audio itself. Glass is done (owner); no more tuning unless asked. Next free screenshot number: check `RoutineScreenshotTest`.

## Next work

1. Finish and release 1.40.0, once the owner says yes (Sonnet for the release).
2. English film: the full renders, after the owner approves the stills.
3. Website screenshots in Indonesian: the owner runs `tools/site/capture_phone.py --package id.haho.adwam.debug` with the phone in Indonesian and sends the zip; then `tools/site/build_shots.py`, Indonesian alt text, burgundy dark dzikir banner (Sonnet).
4. Small: remove `HandoverProvider` after the migration window. Idea: a simple sheet for adding duas (checks stay with Opus).

## Waiting on the owner

- GitHub tidy-up: the owner has the commands for 61 merged branches (keep `promo-assets` and `release-1.10.2`) and deletes the unused secret `HAHO_DESIGN_DEPLOY_KEY`.
- 1.25.0 phone check: no feedback yet; ask once more.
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
- Last session: cloud, 18 to 23 Dec (session_01W2ZFMsFLyhveJYKUstp4CY): releases 1.34.2, 1.37.0, 1.38.0 and 1.39.0, #449 to #477 and later, the promo film, the masjid art, the widgets. Before: cloud, 18 Dec: #436-#442 and release 1.34.1;  local Mac, 17-18 Dec, #423-#434 and 1.34.0. Older: history, "Sessions (archive)".

## Session setup (cloud)

- No design repo to attach any more. `export ANDROID_HOME=/opt/android-sdk`; if the SDK is missing, `bash tools/cloud_setup.sh` (~2 min, safe to re-run).
- Content tests run from `tools/`: `cd tools && python3 -m unittest discover -s .`. Design tests: `./gradlew :design:testDebugUnitTest`.
- Whisper venv, Gradle and proxy quirks: history, "Cloud setup, details". Rendering a design page: Playwright is installed (`require('playwright')`); write the script to a file and run it from `/tmp`.
