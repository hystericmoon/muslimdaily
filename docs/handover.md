# Handover

What the next session needs, and nothing else. Read it first; update it before you stop, or
when the conversation is getting long. Keep it under ~6 KB: replace what is done, keep what is
open, facts only (PR numbers, ids, counts, decisions), each with where to check it. Finished
work, release details and hard-won facts go to `docs/history.md` (search it by row id, PR or
tool when a task touches them; don't read it end to end). Repeated procedures live in project
skills (`.claude/skills/`): `content-import`, `audio-recut`, `release`, `session-clear`, `motion`.

Last updated: 24 Dec 2026 WIB (3D website: phones without cards, scrolling plays the screens, live, #503).

## In flight

- **3D website**: live at https://adwam-haho.vercel.app (Vercel, the owner's account, root directory `site3d`; every merge to `main` updates it), hidden from search with `noindex` until the owner says launch. Ten stops, plus install, what's new, credits and privacy. All five wilder ideas went live on 24 Dec (#501, `site3d/worlds.js`): dive into the phone, beads that count, a sun you can move, the corridor in your colour and masjid shape, the night courtyard. Checked live in the cloud with no errors; smoothness on a real phone is not measured. `site/` (github.io) stays as it is until launch. No 3D on/off button (owner). `adwam.vercel.app` is someone else's app. How it works, scripts, decisions: `tools/site3d/README.md`. History: "3D website, 24 Dec".
- **1.42.1 is the latest release** (versionCode 89, #494): one failing reminder no longer stops the next (#493). 1.42.0: numbers count up (#491). 1.41.0: motion on every page (#487, #488). None since 1.40.0 is checked on the owner's phone yet.
- **Motion "Numbers arrive" (owner chose B, 24 Dec)**: on every tab change and page opening, cards rise in order and numbers count up from 0 (owner, 24 Dec; replaced the sliding digits of 1.41.0); Back shows everything at once. Code: `design/.../glass/Arrival.kt`; rules and preview: the `motion` skill.
- **Release check (owner asked, 24 Dec)**: results in history, "Release check, 24 Dec". Open: scrolling and battery on a real phone, a TalkBack pass; the owner turns on secret scanning, push protection and Dependabot alerts in the repository's security settings (blocked from the cloud).
- **Update notification** (owner chose A, 23 Dec): a background check must not reset the 20 h in-app check. Details: history, "Moved from handover, 24 Dec".
- **Promo**: six films and 16 carousel slides, done and on `promo-assets` (public); the owner posts them. Captions `tools/promo_film/captions.md` (keep "Narasi dibuat dengan suara AI"), alt text `tools/promo_carousel/alt-text.md`, how to re-render: the READMEs there. Details: history, "Moved from handover, 24 Dec".
- **Rules that stay**: Ramadan (1 Ramadan is 8 Feb 2027 by the app's calculation; dates are labelled estimates) and the masjid art: history, "Ramadan 1.34.2 to 1.37.0", "Masjid art" and "Moved from handover, 23 Dec". Widgets: "Sekarang" is `TodayStateBuilder`'s `data.current`, never a second rule. minSdk stays 26; do not shrink audio; TalkBack low priority. The assistant checks audio itself. Glass is done (owner); no more tuning unless asked. Next free screenshot number: check `RoutineScreenshotTest`.

## Next work

0. 3D website (Opus): #503 is live (24 Dec): upright phones have no cards, scrolling plays every screen on phone and desktop, each frame is drawn once instead of twice. The owner tried it on a Samsung A55: "very smooth and it feels lighter". Built, waiting for the owner to try it and say merge: https://github.com/hystericmoon/muslimdaily/pull/505 does not colour what the phone hides (same picture; in the cloud software renderer about 16% less time in the gallery, 5% in the hall, nothing measurable elsewhere). Only if weak phones struggle: bake those places in Blender. Test page: https://claude.ai/artifact/UYrkfx8f74VHEwYEevA9RR. On "launch": drop `noindex` in `index.html` and `privasi.html`, then forward github.io. three.js is on the site only, not in the app.
   Carousel sets (Opus plans, Sonnet can build): eight sets of eight slides, one topic each. Plan with three looks, storyboards for artwork and memorising, outlines for six more and a posting order (Ramadan set 28 Jan): https://claude.ai/artifact/7SVd7Gei2e4qm9NqfrsQkk. Waiting for the owner: the look (recommended: a colour per set) and a yes to build sets 1 and 2 first. Nothing is built. Sets 1 and 2 need new captures in the set's colour, with a real dua on `Hafalan saya` and `Susun` (the plan shows test text there).
1. 1.42.1 phone check by the owner: how the motion and the count-up feel (shorter if a half-counted time gets in the way), scrolling, battery over a day; from 1.40.0 the switch in App updates and a shared dua image in English.
2. Website screenshots in Indonesian: the owner runs `tools/site/capture_phone.py --package id.haho.adwam.debug` with the phone in Indonesian and sends the zip; then `tools/site/build_shots.py`, Indonesian alt text, burgundy dark dzikir banner (Sonnet).
3. Small: remove `HandoverProvider` after the migration window. Idea: a simple sheet for adding duas (checks stay with Opus).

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
- Last session: cloud, 18 to 24 Dec (session_01W2ZFMsFLyhveJYKUstp4CY): releases 1.34.2 to 1.42.1, the promo film, the masjid art, the widgets, the 3D website; #449 to #501. Older: history, "Sessions (archive)".

## Session setup (cloud)

- No design repo to attach any more. `export ANDROID_HOME=/opt/android-sdk`; if the SDK is missing, `bash tools/cloud_setup.sh` (~2 min, safe to re-run).
- Content tests run from `tools/`: `cd tools && python3 -m unittest discover -s .`. Design tests: `./gradlew :design:testDebugUnitTest`.
- Whisper venv, Gradle and proxy quirks: history, "Cloud setup, details". Rendering a design page: Playwright is installed (`require('playwright')`); write the script to a file and run it from `/tmp`.
