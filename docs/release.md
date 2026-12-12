# Release

## Signing

Create a keystore once (keep it and its passwords outside the repo):

```bash
keytool -genkeypair -v -keystore muslimdaily-release.jks -alias muslimdaily \
  -keyalg RSA -keysize 4096 -validity 10000
```

Add `keystore.properties` in the repo root (ignored by git):

```properties
storeFile=../muslimdaily-release.jks
storePassword=…
keyAlias=muslimdaily
keyPassword=…
```

Without the file, `assembleRelease` produces an unsigned APK. For Google Play, prefer Play App
Signing and upload an AAB: `./gradlew :app:bundleRelease`.

The release workflow builds the Play bundle on every release (artifact `play-bundle` on the run,
not attached to the GitHub Release). It signs it with the upload key when these repository
secrets are set, and leaves it unsigned otherwise:

| Secret | Value |
|---|---|
| `PLAY_UPLOAD_KEYSTORE` | the upload keystore, `base64 -w0 upload.jks` |
| `PLAY_UPLOAD_STORE_PASSWORD` | its store password |
| `PLAY_UPLOAD_KEY_ALIAS` | the key alias |
| `PLAY_UPLOAD_KEY_PASSWORD` | the key password |

With Play App Signing, this is the upload key only; Google holds the app signing key.

Set the address that "Report an error" pre-fills in `gradle.properties`:
`muslimdaily.reportEmail=…`.

## Release gate

* Every entry in `content/*.json` ships (there is no draft state). `ContentAssetsTask` fails
  the build if an entry has placeholder Arabic, no source, a grade without its grader, or
  names an audio file that does not exist, naming each entry and field.
* Before tagging: `python3 tools/build_content.py`, `./gradlew lintDebug testDebugUnitTest
  assembleRelease`, then a TalkBack pass on a device (see accessibility.md, "Known gaps").
* Sources: before a release that touches content, and at least monthly, run
  `python3 -I tools/check_sources.py` (about 5 minutes). IslamHouse's licence asks us to follow
  corrected versions of hisnmuslim.com, its PDFs and HadeethEnc. Each change it lists is reviewed
  against the row (docs/content-guide.md, "Checking imported content") before anything is
  imported; then `--update-baseline` records the reviewed state.

## Store listing notes

* Data safety: no data collected or shared. Location (approximate) is used on-device only, on
  request, and never transmitted. No account. No ads. No analytics SDKs.
* Permissions to explain: approximate location (prayer times), notifications (reminders),
  exact alarms (on-time adhan reminders; the app works without them), foreground media
  playback (background recitation and listen-only memorisation).
* Exact alarms: the app requests `SCHEDULE_EXACT_ALARM` (user-granted), not
  `USE_EXACT_ALARM`, which Play restricts to alarm and calendar apps.

## Sideload builds and the in-app updater

Debug and sideload builds (`SELF_UPDATE = true`) can update themselves from GitHub Releases;
release (store) builds have no updater and no INTERNET permission. GitHub Releases ship the
**sideload** build type: optimised like release (R8, resource shrinking, not debuggable, with the
app's Baseline Profile) but with the debug package (`id.haho.adwam.debug`), the shared key
and the updater, so it installs over earlier sideload and debug builds.

### The move from `id.haho.muslimdaily`

Up to the bridge release the app installed as `id.haho.muslimdaily(.debug)`; it now installs as
`id.haho.adwam(.debug)`, which Android treats as a separate app. The old app's updater installs
the new one like any update (it takes the release's phone APK whatever its name). On first launch
the new app finds the old one and, through the old app's `HandoverProvider` (signature
permission: same key only), copies its backup file, restores it and tells the old app to stand
down: no more reminders, a "moved" widget and screen. An old app from before the bridge can't
hand over; the new app then explains how to move with a backup file. Permissions, placed widgets
and the per-app language are per package, so people set those again. See `data/handover/`.

1. Bump `versionCode` and `versionName` in `app/build.gradle.kts` and push.
2. Once that change is on `main` (merged), `.github/workflows/release.yml` sees a version with no
   release yet, builds the sideload APK (`:app:assembleSideload`),
   and creates the `vX.Y.Z` tag and GitHub release with the APK attached. (Pushing a `vX.Y.Z`
   tag yourself, or running the workflow by hand, does the same.)
3. Phones check once a day on launch (Settings → Pembaruan aplikasi → Periksa otomatis), or on
   demand from that screen, then download and hand the APK to the system installer.

Notes:

* The updater reads `https://api.github.com/repos/<UPDATE_REPO>/releases/latest` without a token,
  so the repository (or a separate public releases repository, set with the Gradle property
  `muslimdaily.updateRepo`) must be **public**.
* All sideload builds are signed with the shared, non-secret `app/debug.keystore` so CI builds
  install over local ones. Android refuses an update signed with any other key.
* After big UI changes, regenerate the Baseline Profile. Default: run the **Baseline profile**
  workflow (Actions, `baseline-profile.yml`, "Run workflow" on the branch). It uses a Gradle
  Managed Device (Pixel 6, API 34) with KVM on the runner, commits nothing, and uploads the
  `baseline-profile` artifact (14 days); copy its files into
  `app/src/sideload/generated/baselineProfiles/` and commit them.
  Fallback on a Mac, on an **emulator**, not a phone someone uses:
  `ANDROID_SERIAL=<emulator> ./gradlew :app:generateSideloadBaselineProfile`, then commit the
  same folder. `gradle.properties` keeps the app installed after the run (Gradle would otherwise
  uninstall it and its data).


## Website

`site/` is the landing page, published to GitHub Pages by `.github/workflows/pages.yml` on every
merge that touches it (Settings → Pages → Source must be "GitHub Actions"). It is plain HTML with
no build step and no third-party requests: the font is subset into `site/fonts/`, the lockup is
inlined from `docs/brand/adwam-lockup-latin.svg`, and the download buttons ask the GitHub API for
the latest release's APK, falling back to the Releases page. After UI changes, refresh its phone
shots from `docs/screenshots` with `python tools/site/build_shots.py`.
