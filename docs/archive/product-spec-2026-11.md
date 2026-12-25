# Adwam: product specification (visual-free)

Source basis: PRODUCT.md, docs/architecture.md, docs/accessibility.md, docs/roadmap-2026-11.md, docs/ux-audit-2026-11.md, navigation/Routes.kt, navigation/AppNavHost.kt, navigation/AppRoot.kt, and res/values-en/strings.xml. Screen states and actions are taken from the English strings and the route graph. Where a state is not named in a string, it is marked "not specified". No screenshots, drawables or design tokens were read, so nothing here describes the current look.

Note on names: the app is Adwam (أدوم, "the most constant"), formerly Muslim Daily. The Kotlin package is still `id.haho.muslimdaily`.

---

## 1) Who the user is and top jobs

**Users.** Indonesian Muslims who follow the manhaj salaf and want a calm daily guide on the phone. Most read it in Indonesian (the default, also on English phones). English is available. They check prayer times many times a day, often in a glance between other tasks.

**Product purpose.** Prayer times, sunnah rawatib, morning and evening adhkar, and authentic duas from waking to sleeping, with Arabic, translation, audio and a memorisation mode. Success is a user who keeps small deeds constant.

**Top jobs to be done (ranked by the owner's and audit's priority):**
1. "When is the next prayer, and how long until it?" (the widget and Today's Next card; "a glance is enough").
2. "What do I do now?" Morning/evening adhkar, sunnah rawatib, prohibited times, Dhuha, last third of the night.
3. Find and read a specific dua for an occasion (entering the mosque, before sleep, travel, eating), and start reading it.
4. Listen to a dua and repeat it aloud.
5. Memorise a dua over time (spaced review).
6. Find the qibla, the nearest mosque, the fasting days, the monthly or Ramadan timetable.
7. Keep a personal set of duas (routines) and a private note.
8. Set reminders, silence during prayer, configure calculation.
9. Back up data to a new phone, or send feedback and check why a reminder did not ring.

**Principles (from PRODUCT.md):** a glance is enough; calm over busy; truthful and sourced; offline and private.

---

## 2) Complete screen inventory

Navigation: a four-tab shell (bottom bar on phones; side rail at 600 dp width and up). Tabs, in order, with Indonesian default names in parentheses where the English string is given:
- **Today** (nav_today)
- **Duas** (nav_duas)
- **Memorize** (nav_memorize). Shows a count badge for duas due for review ("%d dua due for review").
- **Settings** (nav_settings)

Focus modes (Run, Memorize session, Listen only) hide the navigation bar. Screen transitions are shared-axis horizontal, or fade-through when going back by predictive back. Notifications can deep-link to Today, the morning run, the evening run, the sleeping event, Memorize, Mosques, Fasting, or Location.

Below, "states" are listed as: empty / loading / error / permission / offline. Adwam is fully offline, so "offline" is the default and is not a state shown to the user, except where a feature has offline data gaps (Mosques) or needs a location.

### 2.1 Today tab (root: TodayRoute)

**Today (TodayRoute).** Purpose: the answer to "what time, which prayer next, how long left".
- Data: current date (Gregorian and Hijri, "%1$d %2$s %3$d AH"), location chip ("Location: %s"), Travel mode chip, the Next prayer card (prayer name, time, countdown "in %s", "Now" badge for the current prayer, "tomorrow" after Isya), Iqamah time per prayer ("Iqamah %s"), a timeline "Prayer times" with each prayer's row and a check per row, Prohibited times (window and cause note), Dhuha, Witr, evening adhkar window, last third of the night ("Last third of the night"), Isha end markers ("Until a third of the night %s", "Until the middle of the night %s", "Until Fajr %s", "Ended %s"), rawatib expanders ("show sunnah rawatib" / "hide sunnah rawatib"), Daily adhkar card (morning and evening; progress "%1$d of %2$d"; "Read today"; "View list"), My routines section ("My routines"), and a private daily checklist ("This checklist is private, stored only on this device, and resets every day.").
- Actions: change location (chip), toggle Travel mode, open Prayer settings, open Fasting, Timetable, Counter (Dhikr), Qibla, Nearby masjid, start the morning or evening run, mark a prayer or rawatib as done, expand or collapse rawatib, open a routine, dismiss the travel suggestion, dismiss the widget alarm note or "Allow" exact alarms.
- Travel suggestion (dialog-like card): "Your device is about %1$d km from %2$s. Update the location or turn on travel mode?" with Update location, Travel mode, Dismiss.
- States: **no location** ("Location not set", "Set a location to show prayer times. The location is stored only on this device.", buttons "Use my location" and "Choose city"; routines and adhkar still show without a location). **Permission** (location denied: "Location permission not granted. You can still choose a city manually."; exact-alarm note: "The prayer-times widget can take up to 10 minutes to move to the next prayer. Allow exact alarms so it always changes on time."). **Error** (location: "Couldn't get your location. Try again or choose a city."). Loading and empty states for the timeline are not specified.

**Fasting calendar (FastingRoute).** See feature 3.3.
**Dhikr counter (DhikrRoute).** See feature 3.7.
**Timetable (TimetableRoute).** See feature 3.4.
**Qibla (QiblaRoute).** See feature 3.2.
**Nearby mosques (NearbyMosqueRoute, "Nearby masjid").** See feature 3.3a under 3.2 below.
**Location (TodayLocationRoute, LocationRoute).** See 2.4.
**Prayer settings from Today (TodayPrayerSettingsRoute).** Same content as 2.4 "Prayer settings", opened from Today so the bottom bar stays on Today. It links to minute adjustments and iqamah.

### 2.2 Duas tab (root: DuaLibraryRoute)

**Dua library (DuaLibraryRoute).** Two tabs: "My routines" and "All duas".
- Data (My routines): routine cards showing the first three duas, "%d dua(s)", "+%d more dua(s)". Empty: "Make your own routine" with the explanation "Tap the bookmark on any dua to save it to a routine, then read them one after another like the morning and evening adhkar."
- Data (All duas): categories ("open category" / "close category") containing occasions ("%d occasion(s)"), each occasion showing its duas ("%d dua(s)"). "See all duas" link. Occasion read action "Start reading (%1$d duas)".
- Actions: search (opens Search), open an occasion (Event), open a dua (Dua detail), start reading a whole occasion, create a routine, add a dua to a routine.
- States: **empty** for My routines (above) and "No duas yet" with "There are no duas for this section yet." for an occasion. Error and permission: not specified (the library is bundled).

**Search (SearchRoute, "Search duas").** Searches Arabic, Indonesian and English; diacritics need not be typed; finds source book names (for example Bukhari). Results count "%d result(s)". Empty: "No results", "Try other words or a different spelling." Supporting text: "Words in Arabic, Indonesian or English. No need to type diacritics." The name and transliteration of an occasion rank first.

**Occasion / Event (EventRoute).** A section of duas for one occasion (for example morning, evening, sleeping). Lists its duas with position ("%1$d of %2$d"), a reading-card label for virtue items ("%1$d of %2$d · Virtue"), and a variant hint for duas with several sahih forms ("Several sahih forms. Choose the one you read.", "Form %d"). Actions: open dua, start reading the occasion, new routine from the occasion ("Add to routine"), memorise toggle per dua.
- States: empty ("No duas yet"). Other states not specified.

**Dua detail (DuaDetailRoute).** One dua: Arabic first, then translation (Indonesian, English, or both), then Latin transliteration if on, then the source row, then the personal note last.
- Data: Arabic text (phrase layout per user choice), translation, transliteration, virtue text, count where the Sunnah gives one ("%d×"), source chip ("Source and grading: %s. Tap for details."), repeat chip, audio player, a note ("My note"), bookmark state ("in a routine" / "not in a routine"), memorise state ("in Memorize" / "not in Memorize").
- Actions: play audio, pause, repeat, previous or next phrase, play from this phrase, set speed ("Speed %s"), open the reading display sheet ("Aa"), show the full book entry ("See the full text in the book" / "Hide the full text"), open source and grading sheet, save to routine (add or change), add to Memorize (with Undo: "Added to Memorize", "Undo"), share the dua (as image, footer "Adwam"), write or delete note, report an error (email, subject "Error report: %s").
- States: **no audio** ("Audio for this dua is not available yet."); **audio failure** ("The audio couldn't be played. Try again; if it keeps failing, report it from the dua's page."); **virtue/reading card** (no counter, memorisation or routine: "This hadith explains a virtue or how something is done; it is not words to recite."); **unheard phrases** ("Not in the recording" shown with a dotted underline, with "The recording leaves out the parts with a dotted underline. The text stays as the book gives it."). Empty note: "Tap to write a private note: what it means to you, when you read it, or who taught it to you."

**Source and grading sheet (sheet).** Title "Source and grading". Sections: References, Grading ("Grading"), Other gradings ("Other gradings"), Takhrij ("Takhrij"), footnote ("Note in the book"), and the grading policy line. Scrollable at large text.

**Routine editor (RoutineEditRoute).** Create or edit a routine.
- Fields: Routine name (hint "For example: Before leaving for work"), duas list in order, "Add duas" (opens a picker), "Reorder" (drag handle or ⋮ menu with "Move up" / "Move down").
- Actions: save, delete routine (confirmation: "Delete %1$s?", "The duas stay in the library; only this routine is deleted."), remove a dua from the routine.
- Validation: "Give the routine a name.", "Add at least one dua."
- Duplicate defaults: the first routine is called "First routine". "New routine" from the library. "Choose duas" picker with a count "%d selected" and button "Add %d dua(s)".

**Run / reading mode (RunRoute, "Reading mode").** Immersive; no navigation bar. Reads a list of duas one at a time (morning run, evening run, or an occasion, or a routine).
- Data: position ("Dua %1$d of %2$d"), counter ("%1$d of %2$d times" for duas with a count), read state ("Not read yet" / "Read, tap to undo"), summary of the run ("Summary", "%1$d of %2$d read", "%s complete", "Not all read yet").
- Actions: Count (tap to add one; "Undo count"), Mark as read (check, tap again to undo), previous and next dua, auto-advance (switch), menu, "Start reading", "Show the text to listen", "Recite from memory" (for a memorised dua: "Did you know it without the text?", "Show the text", "Add to My memorization" / "In My memorization"), Restart, "Go to unread duas" (from summary), Done.
- Counts are not kept after the session: "Counts are only used to resume today's session. No history or statistics."
- Haptics: a light vibration on each count and a different one when complete (see Settings: Vibration).
- States: **not read yet**; **complete** ("%s complete"); **partial** ("Not all read yet"); **from memory** (text hidden until shown).

### 2.3 Memorize tab

**Memorize home (MemorizeHomeRoute, "Memorize").**
- Data: a Continue card for the last dua ("Continue", "Start"), Today's review ("Today's review", "%d dua(s) due for review", "Nothing to review today."), "My memorization" list. Each row shows state: "Learning · next review %1$s", "Memorized · next review %1$s", "Not started", and a "Due for review" badge. Row arrow opens the dua.
- Actions: Start review, continue, open a dua (opens its session or start sheet), Remove from My memorization, Memorize a dua (picker), Listen only.
- States: **empty** "Nothing memorized yet" with "Choose a dua to memorize. After you rate it, the dua joins the review schedule." **Nothing due** "Nothing to review today." Loading and error not specified.
- Caption: "Reviews after 1, 3, 7, 14 and 30 days. No streaks or scores."

**Picker (MemorizePickerRoute, "Choose a dua to memorize").** Lists duas to add. Picking one starts its session.

**Memorize session (MemorizeSessionRoute, "Memorize").** Immersive. Guided mode is the default for every dua; Advanced controls are a per-dua switch ("Advanced": "All four steps as tabs, with A–B, speed and hint levels. Remembered for this dua.").
- Steps (Guided): **Listen** ("Listen to the full dua twice while reading the text."), **Build** ("Repeat after it" / "Read with gaps" / the segment grows by one phrase each time), **Recall** ("Recite from memory, show the next word if you get stuck, then tap Done."), **Check** ("Reveal the full text and rate your memorization honestly."). Steps are shown as "Step %1$d of %2$d · %3$s" and "Stage %1$d of %2$d".
- Advanced tabs: Listen, Build, Recall, Check, with A–B range ("Part to play", "Tap the first phrase, then the last. Tap again to start over.", "Whole dua"), speed ("Speed %1$s"), hint level ("Hints · %1$d%% hidden" / "Hints · missed words only" / "Hints · off"), repeat mode ("Plays twice" / "Loops" / "Plays once"), pause mode ("Automatic" with about 1.2× segment length, or "Manual"; pause length in seconds).
- Recall hides words: "Hide first", "Random", "From the end"; "Show first letters"; "Next" ("Next word") reveals one word. A hidden word is a blank box of the word's width.
- Check: "Reveal the text" then "How did it go?" with three ratings: **Knew it**, **With help**, **Not yet**. The app suggests a rating from the words the user marked missed ("Words you missed", "Tap the words you missed or got wrong while reciting. Tap again to undo."). Result: "Review on %s", "Comes back in %d day(s)", "Suggested: %s".
- Practice missed words: "Practice this word" / "Practice these %d words"; "Only the words you marked are hidden."; "You remembered all the words you missed."; "%d words still needed revealing. Try once more."
- Attempt feedback: "More words are hidden now.", "Try once more with the same hints.", "Some hints are back for the next try."
- States: **not segmented** ("The audio for this dua isn't split into phrases yet, so practice uses the whole dua."); **paused**; **listen only** ("You can turn off the screen. Controls are available on the lock screen and headset buttons."); **Recall with TalkBack** ("TalkBack is on: hidden phrases are muted during playback. Fill the gaps from memory.").

**Listen only (ListenOnlyRoute).** Hands-free audio for one dua; screen can be off. "Listen mode": "Hands-free audio. The screen can be off." Done button.

**Memorize menu (sheet, "Memorize menu" / "Options" / "Close options").** Switch to Listen mode, Advanced on or off, Remove from My memorization (no confirmation: removes at once; Undo brings it back with its schedule, "Removed from My memorization").

**Remove confirmation.** "Remove from My memorization?" with "Its review schedule is removed too. The dua stays in the library, and you can memorize it again any time." Actions: Remove, Cancel.

### 2.4 Settings tab

**Settings home (SettingsHomeRoute).** Group headers as named in strings: Prayer, Reading, Data, App, Sources and help. Which row sits under which header is inferred from the string names, not confirmed from the layout code (not read). Rows shown: Prayer time calculation, Location, Reminders, Display and text, Audio and memorization, Backup, App updates, Methodology, Report a content error, About the app, and "Send feedback or check reminders" (opens Diagnostics). Island (beta) is also reachable from here, via Reminders. Each row shows a one-line summary under its label. Footer: "No ads, no account, no tracking. All data is stored on this device."

Rows and summaries (EN):
- Prayer time calculation: calculation method, Fajr angle, Isha angle, Asr time, minute adjustments, times and iqamah, sunnah rawatib, travel mode, Hijri calendar, prohibited times and Dhuha.
- Reminders: "Adhan, morning and evening adhkar, before sleep, Jumu'ah".
- Display and text: "Translation, transliteration, text size, theme".
- Audio and memorization: "Speed, repetition, pauses".
- Backup: "Back up and restore all your data".
- Methodology: "Sources and hadith grading policy".
- Report a content error: "Email the content maintainer".
- About the app: "Version, licenses, attribution".
- Send feedback or check reminders (opens Diagnostics).
- App updates: "Check for and install the latest version".

**Prayer settings (PrayerSettingsRoute).** Details in section 4.1.
**Minute adjustments (PrayerOffsetsRoute).** Summary "All 0 min" or "%d time(s) adjusted"; each prayer has steppers "Decrease %s" / "Increase %s"; shows "+%d min" or "%d min".
**Iqamah delay (IqamahRoute).** Summary "%d prayer(s) set" or "Off"; note "Minutes after the adhan. Match your mosque."
**Location (LocationRoute).** Details in 3.1.
**Audio and memorization (AudioSettingsRoute).** Section 4.6.
**Reminders (RemindersRoute).** Section 4.4.
**Island settings.** Removed in 1.30.0; replaced by the separate app Ufuq.
**Display and text (DisplaySettingsRoute).** Section 4.3.
**Methodology (MethodologyRoute).** Read-only: Scope, Sources, Grading policy, Recitation counts, Audio, Content sources, Prayer times, Version (content version, app version). Text: "Only the Qur'an and the Sunnah that is sahih or hasan, upon the manhaj of the salaf. No duas or practices without evidence." Counts: "Counts are shown only when stated in the Sunnah. No artificial targets, streaks, badges or worship statistics."
**About (AboutRoute).** Short description, "Licenses and attribution" (includes city data credit "City data: GeoNames (CC BY 4.0)", mosque data credit "OpenStreetMap contributors (ODbL)", reciter credits, Hisn al-Muslim credits, Qur'an recitation credits).
**Backup (MySetsDataRoute, "Full backup").** Section 3.11.
**Diagnostics (DiagnosticsRoute, "Feedback and diagnostics").** Section 3.12.
**App updates (UpdatesRoute, "App updates").** Section 3.13.

Also reachable from Settings: **What's new** (sheet/screen per version, section 3.14), **Report a content error** (email, section 3.15).

### 2.5 Sheets, dialogs and one-off flows

| Name (EN string) | Purpose and actions | States |
|---|---|---|
| Onboarding ("Assalamu'alaikum") | Welcome, then location, text size, reminders, exact alarms; everything skippable, "Start" | See 3.10 |
| Legacy import ("Move your data from the old app?") | One-time move from the old app | Moved, failed, manual backup, done (see 3.10) |
| What's new ("What's new in %1$s") | Changes for the version; "Earlier, %1$s"; "OK" | Shown once after each update |
| Hijri start check ("Start of %1$s") | Asks what was announced at the sidang isbat: "Tomorrow is 1 %1$s", "Today is 1 %1$s", "%1$s completes 30 days", or "Keep the calculated date" | Shown only around month start |
| Crash prompt ("The app stopped unexpectedly") | Send report (the email content is shown before sending) or Later | Shown when a crash report was saved |
| Restore confirmation ("Restore backup?") | Replaces settings, my sets, memorization and checklist with backup contents | Success ("Backup restored: %1$d sets, %2$d memorized duas."); failure ("This file isn't an Adwam backup.") |
| Routine delete confirmation | Delete only the routine | |
| Memorize remove confirmation | Remove from My memorization | |
| Widget alarm note (Today card) | Explains exact alarms, Allow, dismiss | Dismissed note points to Settings → Reminders |
| Source and grading sheet | See 2.2 | Scrollable |
| Reading display sheet ("Aa") | Layout, phrase colour, translation, sizes; opens at full height | |
| Memorize options sheet | See 2.3 | "Collapsed" / "Expanded" |
| Bookmark change sheet | Choose which routine a dua goes to ("Change") | |
| Duas picker (for routines) | Choose duas, "%d selected" | |

### 2.6 Nearby mosques, Qibla, Fasting, Timetable, Counter (Today tools)

See sections 3.2 to 3.7.

### 2.7 Home-screen widget and lock screen (not an app screen)

One Glance widget, resizable 1×1 to 5×3, on any launcher; can sit on the lock screen where the phone allows. Its states are section 3.9. Quick Settings tile "Next prayer" (subtitle "%1$s left · %2$s"; "Set location in the app" when none).

### 2.8 Notifications (not app screens, listed for completeness)

Channels: Prayer times (with sound), Prayer times (silent), Reminders (no sound), Before prayer, Next prayer on lock screen (silent). The Island channel was removed in 1.30.0. See 3.8.

---

## 3) Features in detail

### 3.1 Location (shared by prayer times, qibla, mosques, timetable)

- Sources: GPS (one-shot, coarse, stored locally) or a city chosen from a bundled offline city list (GeoNames, Indonesian cities first; search by name; "Cities in Indonesia" popular list; "Search results").
- Saved places (new, 1.24): Home, Work, Other ("Name this place"). Each saved place can be switched with one tap; "In use" marks the active one; "Save %1$s as:", "Use %1$s", "Remove place %1$s". "Use my location" still follows GPS. Empty: "Save home or work to switch prayer times with one tap."
- Privacy copy: "Your location is taken only once when you ask, and is not sent anywhere."
- States: locating ("Finding location…", "Preparing the city list…"), no results ("City not found. Try another spelling."), permission denied ("Location permission not granted. You can still choose a city manually."), unavailable ("Couldn't get your location. Try again or choose a city."), current source ("From GPS" / "Chosen manually").
- Prayer times are then recalculated: "Prayer times are now for %s".

### 3.2 Prayer times (Today; calculation in Settings)

- Calculation on the phone. Default method Kemenag RI ("Fajr 20°, Isha 18°, with ihtiyat. Default for Indonesia.") with its elevation correction for sunrise and Maghrib. Stated accuracy: "Tested against Kemenag's official schedule for 16 cities across WIB, WITA and WIT: at most 1 minute apart. Imsak time is not shown."
- Methods: Kemenag RI; Muslim World League (Fajr 18°, Isha 17°); Umm al-Qura (Fajr 18.5°, Isha 90 minutes after Maghrib); Custom (set Fajr and Isha angles).
- Asr: Standard (shadow 1×) or Hanafi (shadow 2×).
- Minute adjustments: each prayer ±minutes (steppers).
- Iqamah: each prayer's delay in minutes after the adhan, or Off ("Match your mosque").
- Friday: Dhuhr is shown as Jumu'ah in Today, the Dhuhr reminder, the widget, and the reminder text.
- Sunnah rawatib (per prayer): Before and After; grades "Mu'akkadah" / "Ghayr mu'akkadah"; rak'ah counts ("%d rak'ah" / "%d rak'ahs", "%1$s or %2$s"); "Evidence" line ("Evidence not yet listed."); variant groups (at home / at the mosque). Before Dhuhr has two narrations, both sahih; the user chooses which they practise.
- Travel mode: hides rawatib except the Fajr sunnah; Witr still shown. Offered as a chip on Today and a suggestion when the device is far from the saved location.
- Forbidden (prohibited) times and Dhuha: prohibited after Fajr, zawal (duration before Dhuhr, settable), after Asr; "The sun has risen after sunrise" duration; Dhuha "The best time is when the heat of the sun begins to be felt." Scholar note: "Scholars differ on prayers that have a reason, such as tahiyyat al-masjid."
- Window: evening adhkar window ("Evening adhkar time"), Witr time, and "Some scholars allow a wider time range."
- Last third of the night (1.25): calculated from Maghrib to Fajr; "Last third of the night" shown on Today with its times.
- Isha: shows the end of Isha's time ("Until a third of the night", "Until the middle of the night", "Until Fajr", "Ended").
- Hijri calendar: calculated (Umm al-Qura); "Date adjustment" shifts by one day to follow local moon sighting. Note: "may differ by one day from the local isbat."
- Ramadan: "Ramadan day %d", "Suhur ends", "Suhur ends in %s", "Iftar", "Iftar in %s", "Dua for iftar". Ramadan timetable (Imsakiyah) also in the Timetable (1.23).
- Known gap (audit, open item): prayer-time accuracy label, and a question whether the Today next-prayer time clips at 200% text ("T3" open in accessibility audit).

### 3.3 Fasting calendar (Today tool "Fasting"; reminders)

- Month view with "Previous month" / "Next month". Legend: "Sunnah fast" (shape-marked, not colour alone), "Monday and Thursday", "Fasting prohibited". Consecutive days share a row. Cells grow with text size; weekdays shrink to one letter at 150% and up.
- "Today", "Tomorrow", "No special fast" ("No special sunnah fast or prohibition today."), "Upcoming fasting days".
- Fast types: Ramadan (obligatory, Qur'an 2:183–185), Arafah, Tasu'a, 'Ashura, Ayyam al-Bid (13–15), six days of Shawwal, Monday, Thursday. Prohibited: Eid al-Fitr, Eid al-Adha, Days of Tashriq. Each has a source line (for example "Muslim no. 1162", "at-Tirmidhi no. 761, graded hasan by al-Albani"). Friday-only fasting note: "Singling out Friday alone for fasting is prohibited (al-Bukhari no. 1985, Muslim no. 1144)."
- Islamic dates (1.25): Islamic New Year, Day of 'Ashura, Start of Ramadan, Eid al-Fitr, Day of Arafah, Eid al-Adha, with "%d day(s) to go".

### 3.3a Nearby mosques (Today tool "Nearby masjid")

- Uses the phone's location once to find mosques; "It is not stored or sent anywhere." Offline mosque data from OpenStreetMap, incomplete.
- Data: list of mosques within a radius with distance ("%1$s · %2$s"), walking time ("±%d minutes walk"), and a precise or approximate origin note ("From your current location (accuracy ±%d m).", "Approximate location: distances may be off by several kilometers.", "From saved location, %s. Distances are approximate.").
- Actions: allow location, use precise location, use current location, use saved location (%s), directions (opens the chosen maps app: "Directions to %s"), search in a maps app ("mosque").
- States: **permission** ("Find mosques near you", "Allow location", "Open app settings", blocked: "Turn it on in Settings → Permissions → Location."); **locating** ("Finding your location…"); **location unavailable** ("Turn on location on your device, then try again."); **no data** ("No mosque data within 5 km", "Offline data comes from OpenStreetMap and is incomplete. Try searching in a maps app.").
- Unnamed entries: "Mosque or musalla (unnamed)".

### 3.4 Qibla (Today tool "Qibla")

- Direction from the saved location, shown as degrees from true north ("Qibla %1$d° from true north, from %2$s").
- Compass guidance: "Facing the qibla", "Turn %d° right", "Turn %d° left".
- Three looks of the glass compass, switched at the bottom and remembered: Drops, Rings, Star (default).
- Warnings: low compass accuracy ("Move the phone in a figure 8 a few times."); no compass ("This phone has no compass. Use the angle below with another compass."); note: "Hold the phone flat, away from metal, magnets and electronic devices."
- States: no location ("Set a location to calculate the qibla direction.").

### 3.5 Timetable (Today tool "Timetable")

- Monthly prayer timetable for the location, with the Hijri date per day; "today" marker; move to previous or next month.
- Ramadan timetable (Imsakiyah): "Ramadan timetable %d AH", every day of Ramadan, first to last.
- Columns: Date, Hijri, the prayers. Note line shows which method and Asr basis apply ("%1$s · %2$s").
- Share: "Share timetable" with "Image (PNG)" or "PDF". Failure: "The timetable could not be shared."
- State: no location ("Set a location to show the monthly timetable.").

### 3.6 Dhikr counter (Today tool "Counter", 1.24)

- A plain tally: "Tap to add one" (with light vibration); "%1$d of %2$d" with an optional target ("Set a target"; "Target %1$d"; "Number (empty: no target)").
- Actions: add one, take one back ("Take one back"), start from zero ("Start from zero").
- States: "Target reached" when the target is met. No built-in wording, no log or achievements.

### 3.7 Duas library, reading and the audio player

- **Library:** categories, occasions, All duas, My routines (see 2.2).
- **Sources:** Hisn al-Muslim (Sa'id al-Qahtani) as the base. Additional duas from the Qur'an (whole ayahs; Tanzil text; Kemenag translation; Saheeh International in English via QuranEnc) and from the Sunnah (HadeethEnc, sahih or hasan only). Each dua shows book and hadith number, or surah and ayah, through its source chip. Grading policy: narrations graded weak by al-Albani are not included.
- **Dua layout (reading display, Settings and the Aa sheet):** "One phrase per line" (each line break is a pause), "Flowing text" (as in the book, with a pause mark between phrases), "One phrase at a time" (Back and Next buttons).
- **Phrase colour:** None, Alternating, Bubbles; "Hide while playing" (only the phrase being recited stays coloured).
- **Translation:** Indonesian, English, Both.
- **Latin transliteration:** off by default; generated from the Arabic by fixed rules (Kemenag–Kemendikbud 1987 standard), shown as a reading aid, not a replacement for the Arabic. Left blank where the rules are unsure.
- **Text size:** Arabic text and Translation scales, 80–180%, on top of the system scale ("Separate from the system font size; the two are combined.").
- **Arabic typeface:** Noto Naskh Arabic (default: "The clearest on phone screens."), Scheherazade ("Large, well-spaced vowel marks, easy to read slowly."), Amiri ("Classical book style. Qur'anic verses use Amiri Quran.").
- **Show progress line:** one segment per phrase above the player controls.
- **Audio player:** Play, Pause, Repeat (plays twice, loops, or plays once), previous and next phrase, previous and next part, speed; the active phrase is highlighted; the text can scroll to the phrase playing. Failure and missing-audio states as in 2.2. Reciters: Hamad ad-Duraihim (Hisn al-Muslim) and Maher al-Muaiqly (Qur'an duas, ayah by ayah). Only clear recitation, no music.
- **Counts:** "%d×" only where the Sunnah gives one. Virtue and instruction items are "reading cards" without counter, memorisation or routine.
- **Notes:** "My note" is private, on the device and in backups.
- **Share:** dua share image with the Adwam footer (also for timetables).
- **Report:** "Report a content error" from a dua, email subject "Error report: %s", body with dua ID, app version, content version, device. Email is sent only by the user through their own email app ("No email app found." if none).

### 3.8 Memorisation (spaced review)

- Reviews after 1, 3, 7, 14 and 30 days after each rating (a Leitner-style schedule). Rating words: Knew it, With help, Not yet. "Suggested" rating from missed words.
- Guided mode (default): Listen, Build, Recall, Check. Advanced mode: four tabs with A–B range, speed, loops per segment (count), pause (Automatic ~1.2× segment, or Manual with pause length in seconds), repeat style, hint level (% hidden, missed words only, off), hide order (first / random / from end), show first letters.
- Practise missed words: a separate pass over words the user marked, with its own hint level.
- Listen only mode: audio-only playback that continues with the screen off, lock-screen and headset controls.
- Add or remove: from Dua detail, from the Memorize picker, from a routine's run ("Add to My memorization"), from the library bookmark toggle; Undo offered on add and remove.
- Review badge on the Memorize tab; "Due for review" badge on rows; Today's review card; optional review reminder (Reminders).
- No streaks, scores or badges.

### 3.9 Widget, lock screen and Quick Settings tile

- Home-screen widget "Prayer times" (one widget, 1×1 to 5×3). Its job: "what time is it, which prayer is next, and how long until it?"
- Content by size: large figure = current time (system clock); countdown line "%1$s until %2$s" (e.g. "2 hr 47 min until Maghrib 17.51"), split into "until %s" on a second line if needed; short forms "%dh %dm", "%dh", "%dm". Day scale with prayer names and times; Hijri date (hidden on narrow widgets); "Jumu'ah" on Fridays; "Dhuha until %s", "Prohibited until %s", "Fajr ends %s"; Tomorrow fasting line "Tomorrow: %s"; Ramadan lines.
- Opacity: background can be made transparent down to 10%; text colour Light or Dark. At 85% or more text stays readable on any wallpaper; below that readability depends on the wallpaper.
- Accessibility descriptions: "Next: %1$s at %2$s, in %3$s"; "Next prayer %1$s at %2$s, %3$s".
- States: no location ("Set a location in the app to see prayer times." with "Set location" button opening Location); moved notice ("Adwam has moved. Tap to open the new app."); clock always correct; countdown and next prayer updated by the app at each prayer time, with a 30-minute update period. Exact-alarm note appears when updates are late.
- Lock screen: the widget can sit on the lock screen where the launcher allows. "Next prayer on lock screen": a silent notification with countdown, shown as a Live Update on Android 16.
- Quick Settings tile "Next prayer": "%1$s left · %2$s"; "Set location in the app" when no location.

### 3.10 Onboarding and migration

- Onboarding: "Assalamu'alaikum" with one short page: "A few quick steps so the times and reminders fit you. Everything can be skipped and changed any time in Settings." Steps: Location ("Use my location" or "You can also set it later on the Today screen." or choose city; denied state), text size for Arabic and translation (applies "Set the size of the Arabic and the translation so they are comfortable to read."), Reminders (prayer times; morning and evening adhkar; "Adwam only sends the notifications you turn on."), exact alarms ("Allow exact alarms"), a "More" fold holding text size and reminders, Start.
- Notifications denied state: "Notifications aren't allowed yet, so reminders can't appear. Allow them in Settings → Reminders."
- Language: first install opens in Indonesian even when the phone is English. App language setting: Indonesian or English.
- Legacy move from the old app (Muslim Daily): "Move my data" / "Start fresh"; states "Your data couldn't be moved yet. Try again, or use a backup..."; done ("Your data is here"); manual route if the old version cannot move data ("Move with a backup": Create backup in the old app, Restore from backup here); "Remove the old app".
- Handover screen when moved: "Adwam has moved", "Open the new Adwam", "Remove this app" (opens App info, Uninstall).

### 3.11 Backup and restore

- "Full backup": one file with settings, my sets (routines), memorisation (with its schedule), checklist and notes. "Save it to Drive or send it to a new phone, then restore it there."
- Actions: Create backup ("Backup saved."), Restore from backup ("Choose file", confirmation, success with counts, failure message).
- Restore replaces current data on the phone (confirmation text says so).
- Backups keep working across versions (old backups stay restorable).

### 3.12 Feedback and diagnostics ("Feedback and diagnostics")

- Intro: "The data on this screen stays on the device. Nothing is sent unless you tap Send feedback and send the email yourself."
- Sections: Permissions and battery (Notifications: Allowed / Not allowed; Exact alarms; Battery optimisation: "Not restricted" or "Restricted: Android may delay reminders"; "Open settings"; channels turned off), "Phones of this brand often stop apps in the background" with "Open the guide".
- Next reminders list ("No reminders are on"), Recently rang ("No reminder has rung yet"; "Due %1$s · %2$s"; "on time" / "%1$d min late").
- Crash reports: "The app hasn't crashed" / "%1$d reports saved", latest, "Delete reports".
- Prayer-times widget: last updated, "Never", "Update at prayer time", "Minute update delayed" (span "%1$s to %2$s").
- Send feedback (email composed with a template: "What happened? / What did you expect? / Steps before it happened").
- Beta feedback is also the path for beta users (see updates).

### 3.13 App updates

- Check for updates (manual; automatic once a day, toggle "Check automatically"; "Notify me" also checks in the background and notifies once per new version).
- States: never checked, checking, up to date ("The app is up to date."), available ("Version %1$s available"), downloading (percent), ready ("Version %1$s is ready to install."), failed ("Failed. Check your internet connection and try again.").
- Install always asks for confirmation. Privacy copy: "Checking only fetches release info from GitHub. No personal data is sent."
- Beta toggle: "Join the beta": "Get beta versions early to try them. They may still have bugs; report them through Feedback and diagnostics."

### 3.14 What's new

- Shown once after each update; also from Settings ("What's new", "Changes in this version"). Per-version bulleted lists; earlier versions under "Earlier, %1$s". OK to dismiss.

### 3.15 Report a content error

- Settings row ("Report a content error", "Email the content maintainer") and from each dua; opens the email app with a prepared subject and body.

### 3.16 Island (beta): floating overlay at the camera cutout

**Removed in 1.30.0.** The island was replaced by the separate app Ufuq. The text below describes the old behaviour and no longer applies.

- Off by default. Turn on in Settings → Reminders → Island (beta), or its own Island settings. Requires "Display over other apps" permission.
- Three parts: **Pill** (next prayer and countdown at the camera), **Card** (tap the pill to expand; shows the five prayers from Subuh to Isya with a marker for now and the next prayer underlined), **Alert** (before each prayer, default 10 minutes, selectable 5 to 30 minutes; a filled countdown and a line over time since opened; a light travels round the edge, can be turned off).
- Behaviour: tap the card to open Adwam; swipe to close; closes by itself after a set number of seconds, or "Stay until the prayer time" option. Small vibration on touch, on swipe-to-close threshold, on open and close (follows the Vibration switch).
- Persistent notification: "Island is on" / "Tap to open Adwam. Turn it off in Settings, Reminders." (silent channel).
- Hidden in landscape if chosen. Ideas not built: Listen controls, after-salah shortcut, build position, travel prompt.
- Permission states: "The island cannot show until you allow 'Display over other apps' for Adwam."

### 3.17 Notifications and reminders (list of what can ring)

- **Prayer times** (sound on, or silent): when each prayer begins. Friday Dhuhr reads Jumu'ah. Sound uses the device notification tone.
- **Before prayer** (1.x): "%d minutes before the adhan, with nearby mosques"; text "Begins at %s. Tap to see nearby mosques."
- **Adhkar**: morning and evening, after a set delay after Fajr or Asr ("%d minutes after Fajr", "%d minutes after Asr"); "Morning adhkar time has begun." / "Evening adhkar time has begun."
- **Before sleep**: "Dhikr and duas before sleep."
- **Friday**: "Reading Surah al-Kahf and sending abundant salawat."
- **Memorization review**: only when duas are due.
- **Islamic dates**: the evening before the date ("Tomorrow: %1$s, %2$s.").
- **Sunnah fasting**: the evening before ("Tomorrow: %s." or with Suhur time "Suhur before Fajr, at %2$s"), optional Monday and Thursday.
- **Silence during prayer (1.25)**: starts at each prayer's time, for a set length (minutes), Do Not Disturb with alarms only, then restored. Needs Do Not Disturb access granted once in system settings. Off by default.
- **Next prayer on lock screen**: silent ongoing notification with countdown.
- Reminder time settings: prayer reminders on/off per prayer with delay; "Other" group.
- Default: all reminders off. Permissions: notifications; exact alarms (without them reminders may be a few minutes late); Do Not Disturb access (for silencing).
- Reminder delivery is reconciled after reboot, time or time-zone change, package update, exact-alarm grant and changed settings.

### 3.18 Content and grading policy (shown in Methodology)

- Scope: sahih or hasan only, upon the manhaj of the salaf.
- Counts: shown only where the Sunnah states one. No artificial targets.
- Audio: clear recitation only; no music or effects.
- Each dua: source chip; grading shown when stated in the source's takhrij, with who graded it.

---

## 4) All settings with their options

### 4.1 Prayer time calculation

| Setting | Options / values |
|---|---|
| Calculation method | Kemenag RI (default) · Muslim World League · Umm al-Qura · Custom |
| Fajr angle (Custom only) | Degrees, set by the user |
| Isha angle (Custom only) | Degrees, set by the user |
| Asr time | Standard (shadow length 1×) · Hanafi (shadow length 2×) |
| Minute adjustments | Per prayer, ±minutes (steppers "Decrease %s" / "Increase %s"); summary "All 0 min" or count adjusted |
| Iqamah delay | Per prayer, minutes after adhan, or Off |
| Sunnah rawatib | Show or hide per prayer (group); "Before Dhuhr" narration choice (both sahih) |
| Travel mode | On / off (hide rawatib except Fajr sunnah; Witr still shown) |
| Keep checklist history | On / off (off: cleared every day; never shared) |
| Hijri calendar: date adjustment | Shift by one day or none |
| Prohibited times and Dhuha | Sun-risen delay after sunrise; zawal duration before Dhuhr (defaults, adjustable) |

### 4.2 Location

| Setting | Options |
|---|---|
| Source | Use GPS (one-shot) · Choose a city (offline list) |
| Saved places | Home · Work · Other (named); switch in one tap; remove |

### 4.3 Display and text

| Setting | Options |
|---|---|
| Language | App language: Indonesian (default) · English |
| Dua layout | One phrase per line · Flowing text · One phrase at a time |
| Phrase colour | None · Alternating · Bubbles; Hide while playing (on / off) |
| Translation | Indonesian · English · Both |
| Latin transliteration | On / off (off by default) |
| Text size (Arabic and translation) | 80%–180% each, on top of system font scale |
| Show progress line | On / off |
| Arabic typeface | Noto Naskh Arabic (default) · Scheherazade · Amiri |
| Theme mode | System · Light · Dark |
| Dynamic color | On / off (Android 12+; off by default) |
| Color (palette, when dynamic color is off) | Teal · Navy · Forest · Slate · Olive · Rose · Lavender · Peach |
| Glass effect | On / off |
| Home screen widgets: background opacity | 10% up to 100% (readable at 85% or more) |
| Home screen widgets: text colour | Light · Dark |

### 4.4 Reminders

| Setting | Options |
|---|---|
| Notifications permission | Allow (system) |
| Exact alarms | Allow (system) |
| Adhan | Per prayer: Sound · Silent; delay per prayer |
| Remind before prayer | Off · N minutes before adhan (with nearby mosques) |
| Adhkar | Morning and evening: on / off; delay after Fajr or Asr |
| Before sleep | On / off; time |
| Friday | On / off |
| Memorization review | On / off (only when duas are due) |
| Islamic dates | On / off (evening before; New Year, 'Ashura, Ramadan start, both Eids, Arafah) |
| Sunnah fasting reminders | On / off; include Monday and Thursday; evening before, with Fajr time |
| Silence the phone during prayer | On / off; length (minutes); Allow access (Do Not Disturb) |
| Next prayer on lock screen | On / off (silent ongoing; Live Update on Android 16) |
| Other reminder time | Time-of-day picker |

Defaults: all reminders off.

### 4.5 Island (beta) settings

**Removed in 1.30.0** (replaced by the separate app Ufuq). The table below is the old screen.

| Setting | Options |
|---|---|
| Island on / off | Switch; permission "Display over other apps" |
| Height | Slider |
| Inner padding | Slider |
| Text size | Slider |
| Camera gap | Slider (adds or removes space around the camera) |
| Horizontal offset | Slider |
| Vertical offset | Slider |
| Same place as the pill (for card and alert) | On / off |
| Opacity | Slider |
| Right side shows | Countdown · Time |
| Prayer alert (big card) | On / off; Minutes before 5–30; Stay until the prayer time (on / off) |
| Light round the card | On / off |
| Hide in landscape | On / off |
| Closes by itself after | Seconds (for the card) |
| Preview | Pill · Card · Alert |
| Reset to default | Button |

### 4.6 Audio and memorization

| Setting | Options |
|---|---|
| Default speed | Playback speed |
| Reciter | Hamad ad-Duraihim (Hisn al-Muslim) and Maher al-Muaiqly (Qur'an duas), as credited; shown as text |
| Reading mode: auto-advance | On / off ("Move to the next dua when the count is complete.") |
| Vibration | On / off (light vibration on each count; different on complete) |
| Memorization speed | Playback speed |
| Loops per segment | Count |
| Pause to repeat | Automatic (about 1.2×) · Manual |
| Pause length (manual) | Seconds |
| Repeat style | Plays twice · Loops · Plays once |
| Hide order | First · Random · From the end |
| Show first letters | On / off |
| Hint level | Hidden % · missed words only · off |
| Advanced controls | Per dua (remembered) |

### 4.7 Backup

| Action | Notes |
|---|---|
| Create backup | Saves one file (Drive or any share target) |
| Restore from backup | Choose file; replaces data after confirmation |

### 4.8 Updates

| Setting | Options |
|---|---|
| Check automatically | On / off (once a day) |
| Notify me | On / off (once for each new version) |
| Join the beta | On / off |
| Check for updates | Button |

### 4.9 Other settings rows

- Methodology (read-only), About (version, licenses, attribution), Report a content error (email), Feedback and diagnostics (Send feedback), What's new.

---

## 5) Hard constraints (non-negotiable)

- **Offline.** Nothing leaves the device. Docs say the app does not request INTERNET, yet the update screen says it checks GitHub for release info once a day. These two statements conflict in the sources read; resolve before writing the privacy copy. A future opt-in content pack would need INTERNET (not built). Mosque, city and prayer data are bundled.
- **No accounts, no ads, no analytics, no tracking, no sharing of worship statistics.**
- **No gamification:** no streaks, points, badges, leaderboards, scores, achievements or targets the app sets itself. A dhikr target is set only by the user.
- **Accessibility, WCAG 2.2 AA.** Text contrast 4.5:1 minimum; non-text 3:1; state never by colour alone (text labels, icons and shapes); touch targets 48 dp minimum (rows 64 dp; the player's main button 72 dp); TalkBack labels on all icon buttons; headings on section and screen titles; 200% system font without clipping (steppers stack and segmented choices become radio lists at 150%+; labels wrap; navigation labels capped at 1.5× then step down); reduced motion honoured (system animation scale 0 snaps everything; no idle animation); timing adjustable (no timeouts; auto-advance can be turned off); all actions reachable by keyboard and switch access; drag alternatives (menu with Move up / Move down).
- **Languages.** Indonesian is the default and every string exists in Indonesian and English. Arabic text carries an Arabic language tag for speech; English translations an English tag; city names inside Indonesian sentences are bidi-isolated.
- **Religious content only from sources.** Arabic, translations, virtues and sources come only from the sourced content files. Latin transliteration is derived from the sourced Arabic by fixed rules, never written by hand.
- **Sahih or hasan narrations only.** Narrations graded weak by al-Albani are excluded. Duas from the Sunnah only when graded sahih or hasan by the cited source.
- **Counts only where the Sunnah gives one.** No artificial targets.
- **Friday:** Dhuhr shown as Jumu'ah.
- **Prayer times** computed on the device, within 1 minute of Kemenag's official schedule in tested cities.
- **Privacy:** location coarse, one-shot, stored locally; worship counts per day and pruned; checklist pruned daily unless history is on.
- **Brand voice:** calm, plain, never hype.
- **Content rules for design text:** any new copy about religious rulings needs a cited source.
- **Owner-approved dependency and permission list:** Do Not Disturb access (silencing), exact alarms, notifications, location; no other permissions.

---

## 6) Data model in plain words

What the user can create or change:
- **Settings** (all preferences in section 4), stored on the device.
- **Saved places:** named locations (Home, Work, or your own name), with one active.
- **Routines:** a named, ordered list of duas. The default is "First routine". Duas can be added from anywhere, reordered and removed. Deleting a routine keeps its duas in the library.
- **My memorization:** duas the user has added, each with its state (Not started, Learning, Memorized), its review date, and its rating history. Removing a dua also removes its schedule; Undo restores it.
- **Notes:** one private note per dua.
- **Daily checklist:** one tick per prayer or rawatib per day; cleared every day unless history is kept.
- **Run counts:** tallies for today's reading session, used only to resume the day's session. Pruned.
- **Dhikr counter:** a tally and an optional user target. No history.
- **Prayer adjustments:** minute offsets, iqamah delays, custom calculation angles, Hijri date adjustment.
- **Widget appearance** (opacity, text colour).
- **Backups:** a single file holding settings, routines, memorization, checklist and notes; restore replaces the phone's data.
- **Feedback and crash reports:** stored on the device; sent only when the user chooses to send by email.
- **Built-in content (not user-created):** duas, occasions and categories, sources and gradings, translations, Arabic text, audio, city list, mosque data, prayer methods. Read-only; updated only by app releases.
- **Reminder history:** the last reminders that rang, for diagnostics.

Identity: duas and occasions have stable IDs; user data refers to content by those IDs. Occasion IDs include "morning", "evening" and "sleeping".

Planned, not yet built (roadmap, 18 Nov 2026): zakat calculator (needs a cited source for nisab and rate; prices typed by user); missed-prayers log (a user-created count that counts down, never up); premium adhan voices (out of scope until licensed); full Qur'an reader (out of scope); anything requiring internet (out of scope).

---

## 7) Known pain points (from the audit, 24 Nov 2026, and the accessibility audit)

Heuristic findings, not measurements. The app has no analytics, so every item is a hypothesis to test on a phone.

1. **Today is crowded.** About eleven tappable things sit above the prayer list (place chip, Travel mode chip, Puasa/fasting, Jadwal/timetable, Penghitung/counter, Kiblat/qibla, Masjid terdekat, forbidden-time info, dzikir card and its two buttons). They look alike, so nothing says "do this first". The user's one question shares weight with rarely used tools. Direction: make the Next prayer the single dominant element; move tools to one quieter row or a "Tools" sheet.
2. **Wrong grouping on Today.** Qibla and Mosques sit inside the Next prayer card. Direction: group tools apart from the countdown.
3. **Status and action compete.** "Waktu terlarang" (a passive state) and "Dzikir pagi" (an action) are equal-weight stacked cards. Direction: a slim banner for the state; keep the card for the action.
4. **Discoverability.** Qibla, Mosques, Fasting, Timetable and the Counter are reachable only from Today. Search, Routines and Memorize sub-flows sit one level down. Direction: decide per feature (tab, Today row, or search); test "find the timetable".
5. **Vocabulary overlap in Duas.** "Rangkaian saya" (my sets), "Rutinitas" (routines), "momen" (occasions) and "Hafalan" (memorised) name one idea several ways, and the library shows "Rutinitas harian, 6 momen" next to a tab called "Rangkaian saya". Direction: one glossary before the redesign.
6. **Dua detail actions are icon-only.** A repeat chip, a source chip and two icon-only buttons (listen or memorise; add to set) sit under the Arabic. Icon-only actions force recall. Direction: label the actions or move them to a labelled bar.
7. **Same icon, two jobs in Settings.** Reminders and Island (beta, removed in 1.30.0) shared a bell icon. "Send feedback or check reminders" joins two unrelated jobs in one row. Direction: distinct icons; split the row.
8. **Affordance of surfaces.** Translucent, low-contrast outlined surfaces make buttons hard to tell from containers. WCAG 1.4.11 (3:1 non-text contrast) must be re-tested on any new surface. Direction: test a solid-surface variant on one screen before committing.
9. **Not yet reviewed:** counting (run) screens, Qibla and Mosques screens, the Timetable, the island overlay, widgets and all 200% text renders.

Open accessibility items:
- TalkBack reading order on Today with a long timeline expanded (device pass needed).
- Media notification controls with TalkBack on the lock screen (Media3 defaults).
- Arabic speech quality depends on the user's installed TTS voice; no in-app fallback.
- Run-mode haptics on devices without the richer haptic effects fall back to the system default.
- Today next-prayer time at 200% text (open item T3).

Test plan from the audit (3 to 5 people, unaided): (1) find when Isya starts and whether it is time for dzikir now; (2) open the timetable for the month; (3) find the dua for entering the mosque and start repeating it; (4) turn off the adhan sound for Subuh only; (5) find where the app asks for feedback.

Prayer-time accuracy: an open owner question about where "province based" was seen. Recommendation on file: show "GPS, exact" on Today; manual kecamatan picker only if a comparison shows manual picks more than 2 minutes off.

Keep from the audit: four tabs with plain names; a one-page onboarding with a skip path; a Memorize home with one "Lanjutkan"-style continue action and written-out states; a grouped Settings with summaries under each row; Dua detail puts the Arabic first and the personal note last.
