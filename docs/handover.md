# Handover

What the next session needs, and nothing else. Read it first; update it before you stop, or
when the conversation is getting long. Keep it under ~6 KB: replace what is done, keep what is
open, facts only (PR numbers, ids, counts, decisions), each with where to check it. Finished
work, release details and hard-won facts go to `docs/history.md` (search it by row id, PR or
tool when a task touches them; don't read it end to end). Repeated procedures live in project
skills (`.claude/skills/`): `content-import`, `audio-recut`, `release`, `session-clear`, `motion`.

Last updated: 12 Dec 2026, ~14:00 WIB (1.33.0 shipped: sideload key rotation live).

## In flight

- **1.33.0 shipped 12 Dec ~13:50 WIB** (versionCode 79, PR #421): key rotation #414, #415, #416, #417. Owner decisions from the lean/secure pass (page claude.ai/artifact/R9gjhP9APBFSAT8veg7gYS): minSdk stays 26; do NOT shrink audio; glass on slow phones may fall back; TalkBack low priority.
  - **Sideload key is live.** Key `~/adwam-keys/adwam-sideload.jks` on the owner's Mac (owner backs it up twice; password only in their password manager); 4 `SIDELOAD_*` secrets set 12 Dec. Every release APK is now signed by CN=Adwam for Android 9+. Local A55 builds must be re-signed with `tools/sign_sideload.sh` (owner types the password), else the phone refuses them.
  - Hard-won: the old key needs the "permission" capability or Android refuses the update (`INSTALL_FAILED_DUPLICATE_PERMISSION`); lineage regenerated with it, and `HandoverProvider` now also requires the caller package (details: `docs/release.md`, "Sideload signing key").
  - **1.31.0 users**: the "Check for updates" button crashes there, but the daily automatic check on app start uses a plain dialog, so they should get 1.33.0 by themselves. Not yet seen on a real 1.31.0 phone: the owner's wife's phone is the test (open the app, do not tap the button). 1.31.0 had 8 downloads.
  - Owner asked about notifying users: no server, so no push. Offered: a daily background update check with a phone notification (helps 1.33.0+ only); owner has not decided.
- **Glass is the owner's top priority** ("really obsessed with liquid glass", 8 Dec): match liquidglass.onemorethink.dev as closely as Android allows. Port notes: `docs/liquid-glass-port.md`.
  - Live values: `design/.../glass/GlassTuning.kt`. Hidden **Settings > Glass lab** (debug and beta builds, `GlassLabRoute`) changes them live; nothing saved. New numbers: read off the phone with `adb shell uiautomator dump`.
  - **1.32.0 shipped 12 Dec** (versionCode 78, PR #412). 1.31.0 users must install it by hand. Reading bar #408 checked OK on the owner's phone (12 Dec).
  - **Forbidden strip "clashes with the vertical line behind it"** (Today timeline): only shows in a forbidden time. Check on the A55 after Asr.
  - Working rules: build sideload locally and `adb install` to the owner's A55 (serial RRCX5049JQF); Redmi Note 10 Pro (f03d9e46, Android 17) is the second phone. Owner's Mac overheats: `--max-workers=2`, one build at a time, `./gradlew --stop` after.
- **1.25.0 phone check: the owner's feedback has not arrived** (their message held the placeholder `[paste what you see]`). Ask once more. Item list: history, 1.25.0 entry ("Unverified until a phone") and "Shipped" 1.16.0 to 1.24.0.
- **Owner housekeeping**: delete the secret `HAHO_DESIGN_DEPLOY_KEY` (now unused) and the stray branches `claude/handover-1-19-0`, `claude/saved-places-dhikr-1-24-0`, `claude/undo-remove-island-haptics-1-24-1`, `claude/notion-promo-batch-1-o2p0c4` (merged), plus ~50 old merged `claude/*` branches (the cloud proxy refuses `git push --delete`).

## Next work

1. Owner's wife's phone (1.31.0): confirm the automatic update message appears and 1.33.0 installs with data kept.
2. If the owner wants it: background update check with a notification (Opus for the plan; network and battery rules).
3. Forbidden strip check; next glass tuning (ask the owner). Old phone checks (1.29.0, 1.28.0, 1.27.0, 1.25.0) as the owner brings them.

## Waiting on the owner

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
- **Screenshots**: CI records the screenshots on same-repo PRs and commits them to the branch; review the PNG diff in the PR. Push nothing to the branch while CI runs (pull first).
- Last session: local Mac, 12 Dec midday: sideload key made with the owner, A55 rotation test (found and fixed the permission capability), 1.33.0 shipped. Before: session_01W2ZFMsFLyhveJYKUstp4CY (cloud, 11-12 Dec): 1.32.0 shipped, lean/secure pass (#414-#417). Older: history, "Sessions (archive)".

## Session setup (cloud)

- No design repo to attach any more. `export ANDROID_HOME=/opt/android-sdk`; if the SDK is missing, `bash tools/cloud_setup.sh` (~2 min, safe to re-run).
- Content tests run from `tools/`: `cd tools && python3 -m unittest discover -s .`. Design tests: `./gradlew :design:testDebugUnitTest`.
- Whisper venv, Gradle and proxy quirks: history, "Cloud setup, details". Rendering a design page: Playwright is installed (`require('playwright')`); write the script to a file and run it from `/tmp`.
