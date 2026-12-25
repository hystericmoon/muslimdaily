# Handover

What the next session needs, and nothing else. Read it first; update it before you stop, or
when the conversation is getting long. Keep it under ~6 KB: replace what is done, keep what is
open, facts only (PR numbers, ids, counts, decisions), each with where to check it. Finished
work, release details and hard-won facts go to `docs/history.md` (search it by row id, PR or
tool when a task touches them; don't read it end to end). Repeated procedures live in project
skills (`.claude/skills/`): `content-import`, `audio-recut`, `release`, `session-clear`, `motion`.

Last updated: 25 Dec 2026 WIB (3D website: phone version live, #503; progress ring, #507; speed-up waits for the owner; six carousel sets and their LinkedIn PDFs done; downloads page on the website).

## In flight

- **Qibla compass (owner, 25 Dec)**: three glass looks (Drops, Rings, Star) with a switcher at the bottom, built; not in a release yet: propose 1.43.0. How it works: `motion` skill, "Qibla compass". Smoothness and the light on tilt are not checked on a real phone (`docs/device-qa.md`, section 4). The qibla carousel set should show it.
- **Language bug (owner, 25 Dec)**: with Indonesian chosen on an English phone, category and moment names, dates, reminders and widgets stayed English, because they read the process language and only the resources were switched. Fixed in `core/ui/AppLanguage.kt` (sets the process language on every Android version, re-pins a choice the system lost, tells settings, channels and widgets); `AppLanguageTest` guards it. All Indonesian strings were reviewed with `design:ux-copy` in the same PR; settled terms: hadis, terjemahan, nonaktif (not mati), rangkaian (not set), potongan, terbit, "Ulang hafalan" ("ulangan" reads as a school test). Sourced text untouched. Ships with 1.43.0.
- **3D website**: live at https://adwam-haho.vercel.app (Vercel, the owner's account, root directory `site3d`; every merge to `main` updates it), hidden from search with `noindex` until the owner says launch; `site/` (github.io) stays until then. No 3D on/off button (owner). The owner finds it "very smooth" on a Samsung A55 (#503). On the cards the progress runs around the pressed button (owner, #507); upright phones keep the gold steps. `adwam.vercel.app` is someone else's app. How it works, scripts, decisions: `tools/site3d/README.md`. History: "3D website, 24 Dec".
- **1.42.1 is the latest release** (versionCode 89, #494): one failing reminder no longer stops the next (#493). 1.42.0: numbers count up (#491). 1.41.0: motion on every page (#487, #488). None since 1.40.0 is checked on the owner's phone yet.
- **Release check (owner asked, 24 Dec)**: results in history, "Release check, 24 Dec". Open: scrolling and battery on a real phone, a TalkBack pass; the owner turns on secret scanning, push protection and Dependabot alerts in the repository's security settings (blocked from the cloud).
- **Promo**: six films and seven carousels, done and on `promo-assets` (public); the owner posts them. Captions `tools/promo_film/captions.md` (keep "Narasi dibuat dengan suara AI"), alt text `tools/promo_carousel/alt-text.md`, how to re-render: the READMEs there. Details: history, "Moved from handover, 24 Dec". All downloads on one page: public, unlinked, https://adwam-haho.vercel.app/promo (`site3d/promo/`), and private with the post dates, https://claude.ai/artifact/2SPoxWxEimhhFD7uJRVgWr; rebuild both after any change on `promo-assets` (`tools/promo_page/README.md`).
- **Rules that stay**: Ramadan (1 Ramadan is 8 Feb 2027 by the app's calculation; dates are labelled estimates) and the masjid art: history, "Ramadan 1.34.2 to 1.37.0", "Masjid art" and "Moved from handover, 23 Dec". Widgets: "Sekarang" is `TodayStateBuilder`'s `data.current`, never a second rule. minSdk stays 26; do not shrink audio; TalkBack low priority. The assistant checks audio itself. Glass is done (owner); no more tuning unless asked. Next free screenshot number: check `RoutineScreenshotTest`.

## Next work

0. Website speed-up (Opus): built and tested, NOT live; the owner answered "Not tried yet" (24 Dec). It is `tools/site3d/speed-up.patch` (scene.js does not colour what the phone hides). Same picture in 25 views (the desktop night courtyard was not compared, the shot timed out); about 16% less drawing time in the gallery, 5% in the hall, nothing measurable elsewhere (cloud software renderer, no real phone). `check.js` and `try.js` pass. The owner tries it on the test page, which already has it (but not the #507 ring): https://claude.ai/artifact/UYrkfx8f74VHEwYEevA9RR. On a yes: `git apply tools/site3d/speed-up.patch`, delete the patch, run both checks, PR, merge (merging updates the live site). On a no: delete the patch. Later, only if weak phones struggle: bake those places in Blender.
   On "launch": drop `noindex` in `index.html` and `privasi.html`, then forward github.io.
   **Carousel sets**: look A (a colour per set) chosen. Six are done, each with alt text, captions and an English PDF for LinkedIn: artwork, memorising, prayer times (post 14 Jan), Ramadan (post 28 Jan), widgets (post 21 Jan), dhikr (post 4 Feb). Media on `promo-assets` in `carousel-<set>/`; source and how to render in `tools/promo_carousel/`. The owner looks them over on the review page (private, https://claude.ai/artifact/YFAPi7hWE967eHzwABpqMB) and posts one a week from 31 Dec. Two sets remain, not started: qibla and mosques, duas. Plan (private): https://claude.ai/artifact/7SVd7Gei2e4qm9NqfrsQkk
1. 1.42.1 phone check by the owner: how the motion and the count-up feel (shorter if a half-counted time gets in the way), scrolling, battery over a day; from 1.40.0 the switch in App updates and a shared dua image in English.
2. Website screenshots in Indonesian: the owner runs `tools/site/capture_phone.py --package id.haho.adwam.debug` with the phone in Indonesian and sends the zip; then `tools/site/build_shots.py`, Indonesian alt text, burgundy dark dzikir banner (Sonnet).
3. Content (Opus): `sleep_12` (`content/source/duas.csv`) is an instruction ("he recites ..."), not a dua the reader says, yet Hafalan accepts it; check whether its kind should change.
4. Small: remove `HandoverProvider` after the migration window. Idea: a simple sheet for adding duas (checks stay with Opus).

## Waiting on the owner

- GitHub tidy-up: branches done (main, `promo-assets`, `release-1.10.2` stay). Left for the owner: delete the unused secret `HAHO_DESIGN_DEPLOY_KEY` (Settings, Secrets and variables, Actions).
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
- Last session: cloud, 18 to 25 Dec (session_01W2ZFMsFLyhveJYKUstp4CY): releases 1.34.2 to 1.42.1, the promo film, the masjid art, the widgets, the 3D website; #449 to #509. Older: history, "Sessions (archive)".

## Session setup (cloud)

- No design repo to attach any more. `export ANDROID_HOME=/opt/android-sdk`; if the SDK is missing, `bash tools/cloud_setup.sh` (~2 min, safe to re-run).
- Content tests run from `tools/`: `cd tools && python3 -m unittest discover -s .`. Design tests: `./gradlew :design:testDebugUnitTest`.
- Whisper venv, Gradle and proxy quirks: history, "Cloud setup, details". Rendering a design page: Playwright is installed (`require('playwright')`); write the script to a file and run it from `/tmp`.
