# Handover

What the next session needs, and nothing else. Read it first; update it before you stop, or
when the conversation is getting long. Keep it under ~6 KB: replace what is done, keep what is
open, facts only (PR numbers, ids, counts, decisions), each with where to check it. Finished
work, release details and hard-won facts go to `docs/history.md` (search it by row id, PR or
tool when a task touches them; don't read it end to end). Repeated procedures live in project
skills (`.claude/skills/`): `content-import`, `audio-recut`, `release`, `session-clear`, `motion`.

Last updated: 25 Dec 2026 WIB (promo done; content fix released in 1.43.1; checked on the owner's phone, all good). No open PR.

## In flight

- **Qibla compass (1.43.0, #511)**: three glass looks (Drops, Rings, Star), switcher at the bottom. How it works: `motion` skill, "Qibla compass". Owner tried all three on a phone, 25 Dec: all good.
- **Language and copy (1.43.0, #511)**: names, dates, reminders and widgets follow the chosen language; checked on a phone with English system language (owner, 25 Dec: all good). Settled Indonesian terms: history, "Moved from handover, 25 Dec". Sourced text is never reworded.
- **3D website**: live at https://adwam-haho.vercel.app (every merge to `main` updates it), `noindex` until the owner says launch; `site/` (github.io) stays until then. How it works, scripts, decisions: `tools/site3d/README.md`; more in history, "3D website, 24 Dec" and "Moved from handover, 25 Dec".
- **1.43.1 is the latest release** (versionCode 91). Owner's phone check 25 Dec: Doa, widgets, a reminder and the compasses are all good. Earlier: history, "Shipped".
- **Release check (owner asked, 24 Dec)**: results in history, "Release check, 24 Dec". Open: scrolling and battery on a real phone, a TalkBack pass. Secret scanning and push protection are on (checked 25 Dec); Dependabot alerts on, says the owner (not readable from the cloud). GitHub's dependency graph lists only the build actions and one icon package, not the app's Gradle libraries: covering them needs dependency submission from the build (offered, no answer).
- **Promo**: six films, **all posted (owner, 25 Dec)**. They, their narration and `tools/promo_film/captions.md` say "300+": leave them, do not re-render; new posts say "250+" (298 recitable entries after the content fix). Nine carousels done, on `promo-assets` (public). Captions keep "Narasi dibuat dengan suara AI"; re-rendering: the READMEs in `tools/promo_film/` and `tools/promo_carousel/`. All downloads: https://adwam-haho.vercel.app/promo (public, unlinked) and, with post dates, https://claude.ai/artifact/2SPoxWxEimhhFD7uJRVgWr (private); rebuild both after any change on `promo-assets` (`tools/promo_page/README.md`).
- **Rules that stay**: Ramadan (1 Ramadan is 8 Feb 2027 by the app's calculation; dates are labelled estimates) and the masjid art: history, "Ramadan 1.34.2 to 1.37.0", "Masjid art" and "Moved from handover, 23 Dec". Widgets: "Sekarang" is `TodayStateBuilder`'s `data.current`, never a second rule. minSdk stays 26; do not shrink audio; TalkBack low priority. The assistant checks audio itself. Glass is done (owner); no more tuning unless asked. Next free screenshot number: check `RoutineScreenshotTest`.

## Next work

0. Website speed-up: dropped (owner, 25 Dec; no difference on a phone), the live site stays. Only if weak phones struggle: bake the heavy scenes in Blender.
   On "launch": drop `noindex` in `index.html` and `privasi.html`, then forward github.io.
   **Carousel sets**: the owner posts one a week from 31 Dec; all approved, duas (11 Feb) and qibla (18 Feb) on 25 Dec. Review page (private): https://claude.ai/artifact/YFAPi7hWE967eHzwABpqMB. Offered, no answer yet: redo widgets slide 6 at a higher opacity. Dates and plan: history, "Moved from handover, 25 Dec".
1. Phone check: main items done (25 Dec). Not reported yet: scrolling, battery over a day, the App updates switch and a shared dua image in English (1.40.0).
2. Website screenshots in Indonesian: the owner runs `tools/site/capture_phone.py --package id.haho.adwam.debug` with the phone in Indonesian and sends the zip; then `tools/site/build_shots.py`, Indonesian alt text, burgundy dark dzikir banner (Sonnet).
3. Content fix: done (#515, 1.43.1); history, "Content fix, 25 Dec".
4. Small: remove `HandoverProvider` after the migration window. Idea: a simple sheet for adding duas (checks stay with Opus).

## Waiting on the owner

- GitHub tidy-up: done; the owner deleted the unused secret `HAHO_DESIGN_DEPLOY_KEY` (25 Dec). Keep main, `promo-assets` and `release-1.10.2`.
- 1.25.0 phone check: no feedback yet; ask once more.
- Old promo campaign (34 posts): ended, it shows the old app; media removed from `promo-assets` 24 Dec (owner). The Notion calendar still lists it with dead links: offer to mark those posts "Don't post".
- IslamHouse licence: reply recorded (`docs/islamhouse-licence-request.md`), credits done.
- Play release on hold (no budget, 1 Nov): "Needs doing" in `docs/play-store.md`. Empty `source_1_no` (5 rows) and widget QA left (5.4c, 5.4 legacy, a third-party launcher): history, "Closed open-work items".

Not to do: the Wear OS app (owner, 31 Oct); an iPhone/iPad version (owner, 22 Dec, after hearing the cost and limits); deleting count notes inside duas (after_salah_01/04, sleep_08, fear_05, news_05).

## Sessions

- **Owner wants the latest APK with all new fixes, always (16 Nov)**: after each merge offer the release (version first) or the CI `apks` artifact.
- Give every time to the owner in WIB (UTC+7); tool results print UTC.
- Work on Adwam only (owner, 31 Oct). Clearing routine: the `session-clear` skill. CI details (#350): history.
- **Orchestration (owner, 12 Dec)**: the main session only plans, briefs, reviews, merges and reports; Sonnet and Haiku sub-agents execute; Opus steps in only for a bug Sonnet can't solve.
- **Screenshots**: CI records the screenshots on same-repo PRs and commits them to the branch; review the PNG diff in the PR (`115-whats-new-font200` sometimes records blank, 9 KB: restore the old one). Push nothing to the branch while CI runs (pull first).
- Last session: cloud, 18 to 25 Dec (session_01W2ZFMsFLyhveJYKUstp4CY): releases 1.34.2 to 1.43.1, the promo film, the masjid art, the widgets, the 3D website; the carousels; #449 to #515. Older: history, "Sessions (archive)".

## Session setup (cloud)

- No design repo to attach any more. `export ANDROID_HOME=/opt/android-sdk`; if the SDK is missing, `bash tools/cloud_setup.sh` (~2 min, safe to re-run).
- Content tests run from `tools/`: `cd tools && python3 -m unittest discover -s .`. Design tests: `./gradlew :design:testDebugUnitTest`.
- Whisper venv, Gradle and proxy quirks: history, "Cloud setup, details". Rendering a design page: Playwright is installed (`require('playwright')`); write the script to a file and run it from `/tmp`.
