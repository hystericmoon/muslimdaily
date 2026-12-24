# Next two sets: prayer times and Ramadan (started 24 Dec 2026)

Owner asked for both on 24 Dec. Only the outlines and the screen research exist: no words, captures
or slides yet. Delete this file when both sets are done. Outlines come from the approved plan
(private): https://claude.ai/artifact/7SVd7Gei2e4qm9NqfrsQkk. Look A: one colour per set, eight
slides, Indonesian and English. Posting dates: prayer times 14 Jan, Ramadan 28 Jan 2027.

Test classes below are in `app/src/test/java/id/haho/muslimdaily/screenshots/`.

## Prayer times (BLUE, ground `#dbeafb`, plan cover "Jadwal shalat, sebulan penuh")

| # | Slide | Screen to capture |
|---|---|---|
| 1 | Cover | free choice, for example the Shalat tab |
| 2 | Today's times | `SalatScreen`, `RoutineScreenshotTest.salatTab` |
| 3 | Iqamah you can adjust | `IqamahContent` (`feature/settings/PrayerMinutesScreens.kt`), or the prayer sheet: `TodayScreenshotTest.prayerSheet` |
| 4 | The whole month | `TimetableContent`, `TimetableScreenshotTest.month` (shares as PNG or PDF) |
| 5 | Times when prayer is not allowed | red "Waktu terlarang" rows on the Shalat tab, or the Today notice: `TodayScreenshotTest.forbiddenAfterAsr`. English label: "Prohibited times" |
| 6 | Reminder before the adhan | `RemindersContent`, `RemindersScreenshotTest`: "Ingatkan sebelum shalat" / "Remind before prayer", in the group "Layar kunci dan widget"; 10 minutes by default |
| 7 | Offline | free choice. The app has no INTERNET permission |
| 8 | Download | pose `end`, `logo` and `address` true |

## Ramadan and fasting (PURPLE, ground `#e9e1f8`, plan cover "Siap untuk Ramadan")

| # | Slide | Screen to capture |
|---|---|---|
| 1 | Cover | free choice, for example `RoutineScreenshotTest.ramadanPrep` |
| 2 | Countdown to iftar | `TodayScreenshotTest.ramadanAfternoon` (21 Feb 2027, 15.00) |
| 3 | End of sahur | `TodayScreenshotTest.ramadanSuhur` (03.30) |
| 4 | Dua after iftar | button "Doa setelah berbuka" on the Today iftar card; the page it opens is not looked up yet |
| 5 | The last ten nights | `RoutineScreenshotTest.todayLastTenOdd` (27 Feb 2027, 20.30). `todayRamadanLastTenDua` also shows the dua |
| 6 | Fasts to make up | `RoutineScreenshotTest.ramadanPrep`, "Puasa yang perlu diganti": a counter only |
| 7 | Sunnah fasting days | `FastingScreenshotTest.ordinaryMonth`, "Kalender puasa" |
| 8 | Download | pose `end`, `logo` and `address` true |

## Not true of the app, so not in any slide or caption

Imsak times, tarawih, itikaf, make-up prayers, an iqamah countdown or reminder, a daily fasting log,
an adhan recording (the sound is the phone's notification tone), "official Kemenag times" (it uses the
Kemenag method). Reminders and iqamah are off by default. The start of Ramadan (8 Feb 2027) is an
estimate until it is announced. The lock-screen Live Update needs Android 16.

## What the scripts need

- `ZzCarouselSetsTest.kt.txt`: add the shots above, and BLUE and PURPLE art in `backgrounds()`.
- `sets.json`: the two sets. `sets.py` and `sets_shots.py` both loop over `("artwork", "memorising")`: add the new names.
- `sets_shots.py`: the status bar clock is 19.40 for `art*` and 16.10 otherwise. It must match the time on each new screen.
- `$CAROUSEL_DIR` was `/tmp/cs`; if its `r3/b-pose-*.png` are still there, skip the body renders.
- Then: alt text in `alt-text.md`, captions in `captions-sets.md`, images on `promo-assets` with a README line,
  and the review page (private, first two sets): https://claude.ai/artifact/YFAPi7hWE967eHzwABpqMB.
