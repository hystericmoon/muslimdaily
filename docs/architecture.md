# Architecture

Two modules (`:app`, `:design`), single activity, MVVM with unidirectional data flow. ViewModels expose one
`StateFlow` of immutable UI state; screens are stateless composables (`…Content` /
`…Screen`) wrapped by a `…Route` that wires the ViewModel. That split is what the previews and
screenshot tests render.

```
id.haho.muslimdaily   (Kotlin package; the app installs as id.haho.adwam)
├── core
│   ├── designsystem   AdwamTheme over the :design module: Arabic type scale, gold roles, Adwam-only sizes
│   ├── model          Prayer, Dua, Phrase, Rawatib …
│   ├── arabic         ArabicNormalizer (search)
│   └── ui             previews, formatting, report-an-error
├── data
│   ├── content        JSON schema, ContentSource, importer, validator, repository
│   ├── db             ContentDatabase (rebuildable) and UserDatabase (backed up)
│   ├── settings       DataStore-backed AppSettings
│   ├── location       one-shot GPS, offline city search
│   ├── myset, run, review, checklist
├── domain             pure, unit-tested rules
│   ├── prayer         PrayerCalculator (Kemenag preset), PrayerWindows, HijriCalendar
│   ├── rawatib        RawatibPlanner (Friday, travel, variant groups)
│   ├── myset          ActiveSet (canonical order, variants, rotation)
│   └── memorize       Leitner, MemorizePlan (audio sequences), Recall (word fade)
├── audio              AudioEngine (shared ExoPlayer), PlaybackService (MediaSession)
├── notifications      ReminderPlanner, ReminderScheduler, receivers, Notifier
├── feature            today, duas (library/event/detail/search), routines, run, memorize, settings
└── navigation         type-safe routes, 4-tab shell, notification deep links
```

## Design system: the `:design` module

Colour themes, glass, Google Sans Flex, spacing, motion and the generic components (`ExpressiveScreen`,
`GlassCard`, settings rows, `CheckRow` …) live in the `:design` module of this repo (package
`id.haho.design`). It was the shared library haho-design (v0.2.0, also used by Smol) until 24 Nov
2026, when it was copied in so Adwam's design can change freely; it is no longer published and
takes nothing from that repo. Module docs: `design/README.md`, rules `design/DESIGN.md`, colours
`docs/design-tokens.md`. `AdwamTheme` wraps `HahoTheme` and
adds what only Adwam has: `ArabicTypography` and the Arabic fonts, `ExtendedColors` (gold
highlight and count-complete fills), `TierBadge`, `AdwamDimens`, and `AdwamExpressiveScreen` /
`AdwamCheckRow`, which pass Adwam's own (Indonesian-default) strings to the module.

- Tests: `./gradlew :design:testDebugUnitTest` (contrast of every colour theme, glass and status colour).
- Owner-approved dependency (2026-10-28): `com.materialkolor:material-color-utilities` 4.1.1,
  used by `:design` for seed-colour schemes.

Masjid art (`art/`): `MasjidArt.render` draws the fluted-glass shapes in code from one colour
(no image files); it is slow, so screens use `MasjidArtImage`, which renders off the main thread.
The app wraps it as `AdwamMasjidArt`, driven by `MasjidArtSettings` in DataStore. It is
decoration only, so TalkBack skips it.

## Content pipeline

```
content/source/*.csv ──tools/build_content.py──▶ content/*.json ──ContentAssetsTask──▶ APK assets
                         validate, version bump        (in git)     build fails on incomplete
                                                                    entries
APK assets ──ContentImporter (checksum)──▶ Room content.db (+ FTS4) ──ContentRepository──▶ UI
```

* Three gates: the Python validator (authoring), the Gradle `ContentAssetsTask` (release
  build), and `ContentValidator` at import (defence in depth).
* Re-import happens when the files' checksum changes (content version bump or new build).
* `content.db` is disposable and excluded from backup; `user.db` (routines, form choices, sessions, checklist,
  review boxes) and settings are backed up. User data references content by stable ids.

### Content packs (future)

`ContentSource` is the seam. A signed pack would add `PackContentSource`:

1. Download only on explicit user action (this needs the `INTERNET` permission, which the app
   does not request today).
2. Pack = zip of `duas.json`, `rawatib.json`, `taxonomy.json`, `audio/*` plus `manifest.json`
   (content version, file SHA-256s) and an Ed25519 signature over the manifest.
3. Verify the signature with a public key compiled into the app, then every file hash, before
   returning bytes. Reject packs whose version is not newer.
4. The importer is unchanged; malformed entries are still rejected.

## Audio

`AudioEngine` owns one ExoPlayer (speech attributes, audio focus, becoming-noisy handling,
wake lock). Playback is a list of `SequenceItem`s: `Clip` (a dua file clipped to segment
timestamps) or `Pause` (a clipped silent asset), so memorisation runs as one continuous
queue that keeps playing with the screen off. `PlaybackService` exposes the player through a
`MediaSession` (notification, lock screen, headphone buttons). The active phrase is derived
from the playback position and the dua's segments.

## Reminders

`ReminderPlanner` (pure) computes the next time for each enabled reminder from settings and
prayer times. `ReminderScheduler` keeps one alarm per type (exact when allowed, otherwise
inexact) and is re-run after each delivery, on boot / time / time-zone / package-replaced /
exact-alarm-permission broadcasts, whenever relevant settings change (`ReminderSync`), and
by a 12-hour WorkManager safety net.

## Privacy and trust rules in code

* No `INTERNET` permission. Location is coarse, one-shot, stored locally.
* Worship counts (`run_sessions`) are per day and pruned; memorisation loops live only in
  `MemorizePlan`. Memorize opens Guided (one step per screen) unless the learner switched
  that dua to Advanced controls; the switch is the `mem_advanced` string set in the settings
  DataStore, so backups carry it with the other settings (no `UserDatabase` change). The checklist is pruned daily unless the user enables history.
* No streaks, badges, leaderboards or sharing of worship statistics anywhere.
