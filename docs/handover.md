# Handover

What the next session needs, and nothing else. Read it first; update it before you stop, or
when the conversation is getting long. Keep it under ~6 KB: replace what is done, keep what is
open, facts only (PR numbers, ids, counts, decisions), each with where to check it. Finished
work, release details and hard-won facts go to `docs/history.md` (search it by row id, PR or
tool when a task touches them; don't read it end to end). Repeated procedures live in project
skills (`.claude/skills/`): `content-import`, `audio-recut`, `release`, `session-clear`, `motion`.

Last updated: 12 Dec 2026, ~10:20 WIB (#414 merged with main, CI green; key not yet made; owner moving to the local Mac session).

## In flight

- **Lean and secure pass (owner, 12 Dec; decision page claude.ai/artifact/R9gjhP9APBFSAT8veg7gYS)**. Merged, unreleased: #415 (content import skipped when the build already imported it), #416 (5 dead symbols + `CenterZeroSlider`, list `contentType`/keys; dead code was small, the app was already lean). Owner decisions: minSdk stays 26 (no Android 7); do NOT shrink audio; glass on slow phones may fall back to default; no Android 8 users in practice; TalkBack low priority, not a blocker.
  - **#417 merged**: manual workflow `baseline-profile.yml` (managed device `pixel6Api34`) regenerates the profile; download artifact `baseline-profile` and commit it into `app/src/sideload/generated/baselineProfiles/` (12 Dec: union of the CI run and the 7 Dec device profile).
  - **#414 key rotation: HOLD, key not made yet.** Release APK is signed with the public `app/debug.keystore`; #414 adds APK v3 rotation to a secret key (`tools/make_sideload_key.sh`, `tools/sign_sideload.sh`, CI signing steps) and updater checks (GitHub release URLs only, 200 MB cap, signer + package check before install). 12 Dec: main merged into the branch (`fa5208d6`), CI green, mergeable. Checked on the Mac 12 Dec: `~/adwam-keys` does not exist and no clone has the script, so **no key exists and the 4 SIDELOAD_* secrets the owner added are placeholders: replace all 4** after making the key. Do it in the local Mac session (the key must never be made in a cloud container): on the branch, `tools/make_sideload_key.sh ~/adwam-keys` (needs keytool: Android Studio's `Contents/jbr/Contents/Home/bin` on PATH; apksigner from `~/Library/Android/sdk`); the owner types the password (12+ chars), backs up the .jks twice, sets SIDELOAD_KEYSTORE (`base64 < ~/adwam-keys/adwam-sideload.jks | pbcopy`), SIDELOAD_STORE_PASSWORD = SIDELOAD_KEY_PASSWORD, SIDELOAD_KEY_ALIAS=adwam. The script writes `app/signing/sideload-lineage.bin` in that clone: commit it to the branch (not secret; never commit the .jks or password). Then check CI's `apks` sideload APK is signed by the new key (`apksigner verify --print-certs`), A55 test: in-app update 1.32.0 → rotated build keeps data. Only then merge and release. Steps: `docs/release.md` "Sideload signing key".
- **Glass is the owner's top priority** ("really obsessed with liquid glass", 8 Dec): match liquidglass.onemorethink.dev as closely as Android allows. Port notes: `docs/liquid-glass-port.md`.
  - Live values: `design/.../glass/GlassTuning.kt`. Hidden **Settings > Glass lab** (debug and beta builds, `GlassLabRoute`) changes them live; nothing saved. New numbers: read off the phone with `adb shell uiautomator dump`.
  - **1.32.0 shipped 12 Dec** (versionCode 78, PR #412). 1.31.0 users must install it by hand. Reading bar #408 checked OK on the owner's phone (12 Dec).
  - **Forbidden strip "clashes with the vertical line behind it"** (Today timeline): only shows in a forbidden time. Check on the A55 after Asr.
  - Working rules: build sideload locally and `adb install` to the owner's A55 (serial RRCX5049JQF); Redmi Note 10 Pro (f03d9e46, Android 17) is the second phone. Owner's Mac overheats: `--max-workers=2`, one build at a time, `./gradlew --stop` after.
- **1.25.0 phone check: the owner's feedback has not arrived** (their message held the placeholder `[paste what you see]`). Ask once more. Item list: history, 1.25.0 entry ("Unverified until a phone") and "Shipped" 1.16.0 to 1.24.0.
- **Owner housekeeping**: delete the secret `HAHO_DESIGN_DEPLOY_KEY` (now unused) and the stray branches `claude/handover-1-19-0`, `claude/saved-places-dhikr-1-24-0`, `claude/undo-remove-island-haptics-1-24-1`, `claude/notion-promo-batch-1-o2p0c4` (merged), plus ~50 old merged `claude/*` branches (the cloud proxy refuses `git push --delete`).

## Next work

1. Propose 1.33.0 stable (#415, #416, #417; What's New: faster start, smoother lists) with the `release` skill; owner's yes needed. (Sonnet)
2. #414 (local Mac session): make the key with the owner, replace the 4 secrets, commit the lineage, owner's A55 update test, merge, release 1.33.x/1.34.0 with "security" in What's New. (Opus: update path can lose users' installs)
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
- Last session: session_01W2ZFMsFLyhveJYKUstp4CY (cloud, 11-12 Dec): 1.32.0 shipped, lean/secure pass (#414-#417), #414 brought up to date; owner moved to the local Mac session for the key. Older: history, "Sessions (archive)".

## Session setup (cloud)

- No design repo to attach any more. `export ANDROID_HOME=/opt/android-sdk`; if the SDK is missing, `bash tools/cloud_setup.sh` (~2 min, safe to re-run).
- Content tests run from `tools/`: `cd tools && python3 -m unittest discover -s .`. Design tests: `./gradlew :design:testDebugUnitTest`.
- Whisper venv, Gradle and proxy quirks: history, "Cloud setup, details". Rendering a design page: Playwright is installed (`require('playwright')`); write the script to a file and run it from `/tmp`.
