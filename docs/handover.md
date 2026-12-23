# Handover

What the next session needs, and nothing else. Read it first; update it before you stop, or
when the conversation is getting long. Keep it under ~6 KB: replace what is done, keep what is
open, facts only (PR numbers, ids, counts, decisions), each with where to check it. Finished
work, release details and hard-won facts go to `docs/history.md` (search it by row id, PR or
tool when a task touches them; don't read it end to end). Repeated procedures live in project
skills (`.claude/skills/`): `content-import`, `audio-recut`, `release`, `session-clear`, `motion`.

Last updated: 23 Dec 2026 (1.39.0: two new widgets, next prayer on Cakrawala).

## In flight

- **After 1.38.0 (23 Dec)**: Checked by the owner on the phone: the update kept the data, and Today scrolls smoothly with the masjid art as "Latar belakang" (every card blurs it, so no need to cut back). The dark art is strong enough (owner). Next free screenshot number: 450.
  - Masjid art strength, dark: `DARK_OPACITY`, `DARK_GLOW`, `Tones` in `design/.../art/MasjidArt.kt`, between "Softer" and full. Text over the art: `MasjidArtContrastTest`.
- **Three widgets (23 Dec, owner chose all three; released in 1.39.0)**: separate entries in Android's widget list. Drawings: https://claude.ai/artifact/PtSbw9qvFUhiFN1PykUx6F.
  - **Cakrawala** (the old widget, renamed): setting "Angka besar di Cakrawala" (Jam, the default, or Shalat berikutnya), key `widget_big_number`. "Warna teks" is for this one only.
  - **Lengkung** (#471): `widget/Arch*.kt`, `GateGeometry.kt`. Masjid art under an arch; follows the app theme and art settings.
  - **Dua kartu**: `widget/Cards*.kt`. "Sekarang" is `TodayStateBuilder`'s `data.current`, as on Hari ini: never a second rule.
  - Checked by the owner on the phone (23 Dec): "widget all good". TalkBack not checked. A dark/light system switch shows at the next redraw (about a minute).
  - Glance silently drops a Box's children past the tenth: group them (`CardsLayout.kt`).
- **Ramadan (1 Ramadan is 8 Feb 2027 by the app's calculation)**: rules for any change: dates and countdowns are labelled estimates; ask what the isbat announced, never a personal Eid date; zakat al-fitr is food; no imsak; no reward claims of our own. Plan, grades, what was left out, and the masjid art decisions: history, "Ramadan 1.34.2 to 1.37.0" and "Masjid art".

- **Promo film (22 Dec)**: re-made with the copy the owner approved (opening A, closing A); since 23 Dec with the owner's own ElevenLabs recording instead of Pakde's voice; vertical and widescreen, sent to the owner in the session; not in git. How to re-render: `tools/promo_film/README.md`; captions: `captions.md` there.
  - **Do not post the 22 Dec film.** The 23 Dec film replaces it: every app screen is a recording of 1.38.0 in motion, the phone stays in place between scenes (owner's choice), same voice and copy. Both formats were rendered and sent on 23 Dec (not in git; re-render with the README if they are not in the session), then the owner asked to soften the memorise step change (now slides) and the grey flash on dhikr taps (a recorder artefact, removed), and chose motion blur on the phone's turns (`blur.js`). That is **version 3, the final film**; the owner posts it with `captions.md`.
  - The caption keeps "Narasi dibuat dengan suara AI". Square cut (`#s`, 1080x1080): layout done 23 Dec. English version (owner wants it): narration sent for approval, the owner records it; needs English app recordings, and the app must first show `translationEn` in `DuaShareCard.kt` and `RoutineEditScreen.kt` (both always use `translationId`; fix not approved yet).
  - Copy style the owner approved: `alvinindra/bahasa-skills` (MIT), read but not installed; the owner decides.

- **1.39.0 is the latest release** (versionCode 85). Checked on the owner's phone: "widget all good" (23 Dec). Sideload key is live; local A55 builds must be re-signed by the owner with `tools/sign_sideload.sh` (`docs/release.md`, "Sideload signing key"). Owner decisions: minSdk stays 26; do NOT shrink audio; glass on slow phones may fall back; TalkBack low priority.
  - Update check on the family phone (1.31.0): dropped by the owner (23 Dec).
  - Notifying users: no server, so no push. Owner wants a background update check with a phone notification (23 Dec). Options, A recommended for all three, not chosen yet: https://claude.ai/artifact/RDvNeTUyJtgMhQG6avtuwg
- **The local Mac folder is gone (owner, 18 Dec)**. Everything lives on GitHub. Audio-check tools: `tools/sound_check/` (whisper.cpp program `hear.cpp`, needs a build and the model; see its README). Dua audit CSVs: `docs/dua-audit-2026-12/`.
- **Dua content**: #424, #425, #428 merged and released (content_version 59). Kept on purpose in rows: Arabic words in [ ], "(الثَّوْبَ)" in dress_01, "(بِاسْمِهِ)" in funeral_02, translator words in [ ], verse numbers (`docs/content-guide.md`). 8 Quran rows with medium support stay whole (quran_03, 06, 07, 11, 18, 19, 26, 30).
  - The assistant checks audio itself; never ask the owner to listen.
  - Idea pending: a simple sheet, or paste in chat, for adding new duas (owner can paste Arabic, English, Indonesian; checks stay with Opus).
- **Release-ready audit (18 Dec)**: done in 1.34.1 (#436-#441, history). Updater SHA-256 check done in 1.34.2 (GitHub's asset `digest`). Left: remove `HandoverProvider` after the migration window (check how many users are still on the old package first).
- **Site refreshed and live (#446, 18 Dec)**: real A55 shots via `tools/site/capture_phone.py` (#444) and `tools/site/build_shots.py <png dir>`; Themes section (16 swatches, light/dark). Open: shots are in English (re-run capture with the phone in Indonesian for ID shots); burgundy-dark dzikir shows the Today shot (notification banner; re-shoot `--only dzikir-pagi --themes burgundy`).
- **Glass is done (owner, 23 Dec: "good already")**; no more tuning unless asked. It should match liquidglass.onemorethink.dev as closely as Android allows. Notes: `docs/liquid-glass-port.md`; live values `design/.../glass/GlassTuning.kt`; hidden Settings > Glass lab. Shine scroll test on the A55: no slowdown (history). Forbidden strip vs the Today timeline line: check after Asr.
- **1.25.0 phone check**: feedback has not arrived. Ask once more.
- **Owner housekeeping**: the owner has the command for 61 merged branches (keep `promo-assets`; `release-1.10.2` was closed unmerged) and deletes the unused secret `HAHO_DESIGN_DEPLOY_KEY`.

## Next work

1. Update notification, once the owner picks (Opus for the plan).
2. Website screenshots in Indonesian: the owner runs `capture_phone.py --package id.haho.adwam.debug` and sends the zip; then `build_shots.py`, alt text and the site.
3. English film, once the owner approves the narration.

## Waiting on the owner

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
- Last session: cloud, 18 to 23 Dec (session_01W2ZFMsFLyhveJYKUstp4CY): releases 1.34.2, 1.37.0, 1.38.0 and 1.39.0, #449 to #475, the promo film, the masjid art, the widgets. Before: cloud, 18 Dec: #436-#442 and release 1.34.1;  local Mac, 17-18 Dec, #423-#434 and 1.34.0. Older: history, "Sessions (archive)".

## Session setup (cloud)

- No design repo to attach any more. `export ANDROID_HOME=/opt/android-sdk`; if the SDK is missing, `bash tools/cloud_setup.sh` (~2 min, safe to re-run).
- Content tests run from `tools/`: `cd tools && python3 -m unittest discover -s .`. Design tests: `./gradlew :design:testDebugUnitTest`.
- Whisper venv, Gradle and proxy quirks: history, "Cloud setup, details". Rendering a design page: Playwright is installed (`require('playwright')`); write the script to a file and run it from `/tmp`.
