# Handover

What the next session needs, and nothing else. Read it first; update it before you stop, or
when the conversation is getting long. Keep it under ~6 KB: replace what is done, keep what is
open, facts only (PR numbers, ids, counts, decisions), each with where to check it. Finished
work, release details and hard-won facts go to `docs/history.md` (search it by row id, PR or
tool when a task touches them; don't read it end to end). Repeated procedures live in project
skills (`.claude/skills/`): `content-import`, `audio-recut`, `release`, `session-clear`, `motion`.

Last updated: 22 Dec 2026 (1.35.0 and 1.36.0 merged, not released; 1.37.0 screens built, seven new texts wait for the owner).

## In flight

- **Ramadan plan: owner chose 1B, 2B, Full (22 Dec)**: https://claude.ai/artifact/XHDVg7z9nwfi2U3TWon8gc. Today reshapes in Ramadan plus a Ramadan page; sourced cards at the right moment plus a library; full month scope. Releases: 1.34.2 by 10 Jan (dates), 1.35.0 by 18 Jan (countdown, missed fasts, Qur'an plan), 1.36.0 by 1 Feb (Ramadan Today, reminders, guide, widget), 1.37.0 by 20 Feb (last ten nights, Eid, Shawwal). Still ask before each release, before content ships, and before merging saved-data changes. Not in scope: full-screen alarm, zakat calculator, imsakiyah poster with a mosque name.
  - **Rules for the build**: calculated dates and countdowns are labelled estimates; ask what the isbat announced, never a personal Eid date; no "forbidden" until it is answered; "Dzahabazh zhama'u" is said after breaking the fast; Qur'an plan is optional help, not a sunnah; zakat al-fitr is food; no imsak; no reward claims of our own.
  - **Date fix released in 1.34.2 (#449)**: announced month starts are stored in `hijri_starts` (`HijriConfig`, `domain/prayer/HijriDate.kt`) instead of shifting the calendar. The day after 29 Ramadan is "awaited" until answered.
  - **Grades checked (al-Albani)**: `iftar_02` (Ibn Majah 1753, daif) removed with the owner's yes, content_version 61, reason in `WEAK`; its audio `hisn_177.opus` stays unused, like `hisn_098.opus`. The other fasting, new-moon and witr duas pass; the added phrase in `witr_05` (ad-Daraqutni) was not checked independently.
  - **1.36.0 merged (#453, not released)**: Ramadan Today (`feature/today/TodayRamadan.kt`), sahur and iftar reminders (settings keys `rem_suhur`, `rem_suhur_minutes`, `rem_iftar`, `rem_iftar_minutes`, in backups), widget iftar countdown, Ramadan timetable route, and the guide: 29 whole hadiths in category `ramadan` (`tools/hadeethenc/import_ramadan.py`; left-out ones with reasons in `EXCLUDED`), one moment card on Today (`domain/ramadan/RamadanMoment.kt`). Needs the owner's yes to release.
  - **1.37.0 screens built**: last ten nights (`domain/ramadan/LastNights.kt`, `feature/today/TodayLastNights.kt`), zakat al-fitr row from day 28 to sunrise on Eid, Eid card (settled dates only), "Setelah Ramadan" (`domain/ramadan/Shawwal.kt`). No saved data, no religious text. Shots 383-388.
  - **Seven new texts proposed, not in the app**: https://claude.ai/artifact/DVnRS2Uk8Hu62GaiRLCLRy (text, source, grade, reasons for the six left out). Add only those the owner approves. Sources, all on IslamHouse unless noted:
    - Laylat al-Qadr dua (Tirmidhi 3513, Ibn Majah 3850): Arabic Ibn Majah; Indonesian "Di Bawah Naungan Ramadan" p. 162 (`ih_books/single/id-di-bawah-naungan-ramadan.pdf`); English Saheeh International "Fasting in Islam" p. 20 (`en-fasting-in-islam.pdf`). Zubair Ali Zai grades it weak; at-Tirmidhi, al-Albani, Shakir, al-Arna'ut accept it.
    - Eid takbir: Ibn Mas'ud's practice, not a hadith of the Prophet (Ibn Abi Shaybah 5633, 5652; sahih: Irwa' 3/125, Fadl ar-Rahim al-Wadud 12/273); Indonesian and vowelled Arabic same book p. 209; English Awad, "Fasting in Ramadan" p. 109. The narration is about Eid al-Adha; the book gives it for Eid al-Fitr from the Permanent Committee.
    - HadeethEnc 5541 (illness), 6102 (someone setting out, hasan), 6113 (wound).
    - Six days of Shawwal (Muslim 1164): Indonesian al-Qasim "Hadis-Hadis Puasa" no. 101 (`id-ahadeeth-alsyam-pp.pdf`), Arabic HadeethEnc 65523, English "Fasting in Islam". Dates before Eid (Bukhari 953): Indonesian same book no. 90, English Bulugh al-Maram no. 512. al-Qasim's English edition has misplaced commas: do not use.
    - Still not found: the weight of a sha' as a hadith text. Still without a good Indonesian: 4196, 65512, 66270.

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

0. Ramadan: release 1.35.0 and 1.36.0 (together or apart, owner's choice; 1.35.0 is wanted by 18 Jan), then 1.37.0 by 20 Feb: import the approved new texts, put the Laylat al-Qadr dua and the takbir on Today.
1. Family phone on 1.31.0: update message and update to 1.34.2 with data kept.
2. If the owner wants it: background update check with a notification (Opus for the plan).
3. Next glass tuning; old phone checks as the owner brings them.

## Waiting on the owner

- **Promo video**: three storyboard directions (A one day of fasting, B question and answer, C one line): https://claude.ai/artifact/KUUXgnNXonp86BE1S5nqtu. Render nothing before the owner picks. No music, only released features; build it with the Motion artifact type.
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
- **Screenshots**: CI records the screenshots on same-repo PRs and commits them to the branch; review the PNG diff in the PR (`115-whats-new-font200` sometimes records blank, 9 KB: restore the old one). Push nothing to the branch while CI runs (pull first).
- Last session: cloud, 18 Dec: #436-#442 and release 1.34.1. Before: local Mac, 17-18 Dec, #423-#434 and 1.34.0. Older: history, "Sessions (archive)".

## Session setup (cloud)

- No design repo to attach any more. `export ANDROID_HOME=/opt/android-sdk`; if the SDK is missing, `bash tools/cloud_setup.sh` (~2 min, safe to re-run).
- Content tests run from `tools/`: `cd tools && python3 -m unittest discover -s .`. Design tests: `./gradlew :design:testDebugUnitTest`.
- Whisper venv, Gradle and proxy quirks: history, "Cloud setup, details". Rendering a design page: Playwright is installed (`require('playwright')`); write the script to a file and run it from `/tmp`.
