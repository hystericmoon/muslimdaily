# Handover

What the next session needs, and nothing else. Read it first; update it before you stop, or
when the conversation is getting long. Keep it under ~6 KB: replace what is done, keep what is
open, facts only (PR numbers, ids, counts, decisions), each with where to check it. Finished
work, release details and hard-won facts go to `docs/history.md` (search it by row id, PR or
tool when a task touches them; don't read it end to end). Repeated procedures live in project
skills (`.claude/skills/`): `content-import`, `audio-recut`, `release`, `session-clear`, `motion`.

Last updated: 7 Dec 2026 (owner moving to a local session to browse dinggao.design; decisions still open).

## In flight

- **Open owner decision (4 Dec, owner paused to think)**: decision page https://claude.ai/artifact/7eJGr85zy1NpDkGvaewFfx (owner's account). The owner found Today has too many clashing colours and wants the prayer schedule in its own tab, with the place chip off Today. Options: A five tabs Hari ini · Salat · Doa · Hafalan · Alat (owner's idea); **B (recommended)** four tabs Hari ini · Salat · Doa · Hafalan, no Alat (Puasa to Salat, Tasbih to Doa, calendar from tapping the date); C keep the tabs, slim Today, schedule as a sub-screen. Both A and B: Today = date (place as small text), next-prayer card with 5-dot timeline, only the active forbidden-time line, Dzikir now, fasting card when relevant; Salat tab = place chip with the Travel switch (option B, moved), full schedule, Jadwal bulanan, Kiblat, Masjid. Colour rule proposed: teal only for tappable, gold only for "now", neutral flat ground (no gradient), no blue fills on hero/Dhuha/last-third rows, warnings as one line with a gold rule instead of hatched cards; option to keep the phase tint on the hero only. Wait for the owner's A/B/C and colour OK, then plan PRs (cross-module: Opus).
- **New direction under discussion (7 Dec): stock Material 3 as base + the look and feel of https://dinggao.design/library, our own code.** Owner's idea; nothing decided. Facts: the app already runs on Compose M3 (`MaterialTheme`, `Surface`, chips, segmented buttons, dialogs) with our Wasl colours and a glass layer on top (`design/.../glass/Glass.kt`, `GlassComponents.kt`: translucent cards over an aurora backdrop, rim, sheen, `GlassContrastTest` at 4.5:1, an app setting turns glass off). dinggao.design is a paid web gallery (WebGL2/HTML, 126 items: Liquid Glass, Spring UI, Morphing, Refraction, Floating Dock, Segmented Capsule, Dynamic Island morph, Modal Sheet, Undo Bar, Toast Deck...) by "Vane"; no tokens, colours or Android; licence "no resale or redistribution", so copy the feel only, never code (owner agrees). minSdk 26: blur needs Android 12+, refraction (AGSL `RuntimeShader`) Android 13+, so each effect needs a fallback. **Proposed (not yet agreed)**: M3 components and layout (NavigationBar, TopAppBar, ListItem, cards, 16 dp grid) as the first build step; colour rule maps to M3 roles (teal = primary, gold "now" = tertiary, flat surfaces); glass only on the floating layer (tab bar, sheets, island, menus, toasts), content opaque (WCAG AA, calmer Today); dinggao-style springs/morphs via the `motion` skill. **Next**: the local session browses dinggao.design, the owner names 3-5 items they like, then add a third question to the decision page: Today + Salat drawn as stock M3 / M3 + glass on floating layer only (recommended) / glass everywhere, marking the Android 8-12 fallback for each.
- **Wasl restyle complete**: 1.26.0 to 1.29.0 (#318-#330); details in history.
- **1.25.0 phone check: the owner's feedback has not arrived** (their message held the placeholder `[paste what you see]`). Ask once more. Item list: history, 1.25.0 entry ("Unverified until a phone") and "Shipped" 1.16.0 to 1.24.0.
- **Left out on purpose**: Maulid, Isra Mi'raj and Nisfu Sya'ban in Islamic dates are a firm NO (owner, 4 Dec 2026: not sahih), not an open question; Travel mode is now inside the place chip (owner chose option B, 4 Dec; shipped in 1.29.0), no separate chip; no silencer unit test (needs the Android DND manager).
- **Small follow-ups (not done)**: Promo media is stale (pre-Wasl UI in all 34 posts); on hold (owner, 4 Dec 2026). LinkedIn post for 1.19 waits for the owner's device screenshots. Prayer-time accuracy closed: `tools/compare_equran.py` (myQuran v2) found all 7 cities within ±1 min of Kemenag, 1-7 Dec 2026, so no kecamatan picker.
- **Owner housekeeping**: delete the secret `HAHO_DESIGN_DEPLOY_KEY` (now unused) and the stray branches `claude/handover-1-19-0`, `claude/saved-places-dhikr-1-24-0`, `claude/undo-remove-island-haptics-1-24-1`, `claude/notion-promo-batch-1-o2p0c4` (merged), plus ~50 old merged `claude/*` branches (the cloud proxy refuses `git push --delete`).

## Next work

1. Owner's A/B/C, colour and Material/glass decisions (In flight, first two items), then build it (Opus, cross-module), one PR per step, release as 1.30.0.
2. Owner's phone check of 1.29.0 (the Wasl restyle of all screens, Travel mode in the place chip, reading-screen button at large text); the owner brings screenshots and comments, fixes go in 1.29.1. Then the outstanding 1.28.0, 1.27.0 and 1.25.0 items above.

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
- Last session: session_01W2ZFMsFLyhveJYKUstp4CY (5 Nov-7 Dec): 1.14.0 to 1.29.0 (PRs #314-#331). CI note: the pull_request Android run often fails on Robolectric's Maven download; trust the workflow_dispatch run on the bot's screenshot commit. Older ids: history, "Sessions (archive)".

## Session setup (cloud)

- No design repo to attach any more. `export ANDROID_HOME=/opt/android-sdk`; if the SDK is missing, `bash tools/cloud_setup.sh` (~2 min, safe to re-run).
- Content tests run from `tools/`: `cd tools && python3 -m unittest discover -s .`. Design tests: `./gradlew :design:testDebugUnitTest`.
- Whisper venv, Gradle and proxy quirks: history, "Cloud setup, details". Rendering a design page: Playwright is installed (`require('playwright')`); write the script to a file and run it from `/tmp`.
