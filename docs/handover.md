# Handover

What the next session needs, and nothing else. Read it first; update it before you stop, or
when the conversation is getting long. Keep it under ~6 KB: replace what is done, keep what is
open, facts only (PR numbers, ids, counts, decisions), each with where to check it. Finished
work, release details and hard-won facts go to `docs/history.md` (search it by row id, PR or
tool when a task touches them; don't read it end to end). Repeated procedures live in project
skills (`.claude/skills/`): `content-import`, `audio-recut`, `release`, `session-clear`, `motion`.

Last updated: 4 Dec 2026, 05:00 WIB (release 1.26.0, the Wasl overhaul, PRs #318-#324; APK https://github.com/hystericmoon/muslimdaily/releases/download/v1.26.0/adwam-1.26.0.apk).

## In flight

- **Wasl overhaul shipped in 1.26.0 (overnight 3-4 Dec, owner's standing approval)**: (a) palettes #318 (`design/tools/color/palettes_to_kotlin.py` from `tools/prototype/palettes.json` `after`; `HahoTheme.wasl` gold, forbidden-time band, `DayPhase` tints; three light accents darkened for 4.5:1, `docs/accent.md`), (b) four tabs + Alat + gear #319, (c) Today #320, (d) Doa #321, (e) Hafalan #322, (f)+(g) Alat tools and Settings #323 (one PR to beat the 05:00 cutoff), release #324. Decided on the owner's behalf: English palette names (Sogan Indigo, Emerald, Stone, Violet, Terracotta); no tab highlighted while Settings is open; Today's tool tiles and hero Kiblat/Masjid buttons removed (now in Alat); the per-prayer sheet uses the existing Suara/Senyap/Mati labels. **Not built (needs data or navigation)**: Now card and category screen in Doa, prev/next on dua detail, search highlight, Coba chips, the "N doa" count in Hafalan, settings search, flat `.list` cards in Settings (still GlassCard, no row dividers), calc-method label beside the schedule header. Owner to check on the phone: everything above, 200% text and TalkBack on the new screens.
- **1.25.0 phone check: the owner's feedback has not arrived** (their message held the placeholder `[paste what you see]`). Ask once more. Items: solid band over the status bar, the full-width card window blocking touches beside the card, haptics on the overlay, adhan under alarms-only, Today tiles at 200% text, Islamic date reminder once, island swipe and tap from other apps, TalkBack Close, the arc at night and after Isya, glow heat and battery, timetable share as PNG and PDF, the 3 to 4 database update keeping data (1.24.0), the 1.22.0 dark accents (`docs/accent.md`), Qibla back overlap (#209), older items in history, "Shipped" 1.16.0 to 1.20.0. Fixes go in one patch (1.25.1) unless a feature is added.
- **Left out on purpose, ask the owner**: Maulid, Isra Mi'raj and Nisfu Sya'ban in Islamic dates (not sahih-only occasions); Travel mode stays a toggle chip on Today; no silencer unit test (needs the Android DND manager).
- **Small follow-ups (not done)**: island close on fling velocity; delete the unreachable `GuidedSession.kt`, `GuidedStep`, tests and screenshots 163-168 (keep `advancedDuas`); one-tap place switch on Today (may fold into the revamp); Promo media is stale (history). Prayer-time accuracy: show "GPS, exact" on Today plus a dev-only eQuran comparison script (roadmap file). LinkedIn post for 1.19 waits for the owner's device screenshots.
- **Owner housekeeping**: delete the secret `HAHO_DESIGN_DEPLOY_KEY` (now unused) and the stray branches `claude/handover-1-19-0`, `claude/saved-places-dhikr-1-24-0`, `claude/undo-remove-island-haptics-1-24-1`, `claude/notion-promo-batch-1-o2p0c4` (merged), plus ~50 old merged `claude/*` branches (the cloud proxy refuses `git push --delete`).

## Next work

1. Owner's phone check of 1.26.0 (Wasl) and the outstanding 1.25.0 items; fixes in 1.26.1.
2. The "Not built" Wasl items above, if the owner wants them (Opus for anything touching navigation across modules).
3. Delete the unreachable `GuidedSession.kt` path (restyled in #322 but still unreachable) with its tests and shots 163-168.

## Promo campaign (6 Nov)

34 posts, 9 Nov to 5 Jan, built; the owner posts. Source `marketing/calendar.csv`; media on orphan branch `promo-assets`
(never merge; ask before pushing). Details: history, "Promo campaign (moved from handover, 14 Nov)".

## Waiting on the owner

- IslamHouse licence: reply recorded (`docs/islamhouse-licence-request.md`), credits done.
- Oppo user's widget feedback via Diagnostics (1.5.0): no reply recorded.
- Play release on hold (no budget, 1 Nov): "Needs doing" in `docs/play-store.md`. Empty `source_1_no` (5 rows) and widget QA left (5.4c, 5.4 legacy, a third-party launcher): history, "Closed open-work items".

Not to do: the Wear OS app (owner, 31 Oct); deleting count notes inside duas (after_salah_01/04, sleep_08, fear_05, news_05).

## Sessions

- **Owner wants the latest APK with all new fixes, always (16 Nov)**: after each merge offer the release (version first) or the CI `apks` artifact.
- Give every time to the owner in WIB (UTC+7); tool results print UTC.
- Work on Adwam only (owner, 31 Oct). Clearing routine: the `session-clear` skill.
- **Opus (owner, 3 Dec)**: the owner asked to move to Opus for the overhaul. The 16 Nov "no Opus budget" note is lifted for this work; ask before assuming it for other work.
- **Screenshots workflow**: start it right after pushing a UI change and push nothing while it runs. CI shows red until the bot's "Record screenshots on CI" commit; the workflow_dispatch Android run on that commit is the real one.
- Last session: session_01W2ZFMsFLyhveJYKUstp4CY (5 Nov-4 Dec, Sonnet then Opus): 1.14.0 to 1.26.0, the `:design` detach, the UX audit, the Wasl prototype, palettes and overhaul (PRs #314-#324). Overnight run lost ~3 h (01:10-04:30 WIB) to a usage limit. CI note: the pull_request Android run often fails on Robolectric's Maven download (MavenArtifactFetcher IOException); the workflow_dispatch run on the bot's screenshot commit is the one to trust. Older ids: history, "Sessions (archive)".

## Session setup (cloud)

- No design repo to attach any more. `export ANDROID_HOME=/opt/android-sdk`; if the SDK is missing, `bash tools/cloud_setup.sh` (~2 min, safe to re-run).
- Content tests run from `tools/`: `cd tools && python3 -m unittest discover -s .`. Design tests: `./gradlew :design:testDebugUnitTest`.
- Whisper venv, Gradle and proxy quirks: history, "Cloud setup, details". Rendering a design page: Playwright is installed (`require('playwright')`); write the script to a file and run it from `/tmp`.
