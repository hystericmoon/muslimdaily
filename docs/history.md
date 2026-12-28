# History

The archive behind `docs/handover.md`: finished work, release notes with their reasons, closed
items and facts that took time to find. Moved here verbatim on 3 Nov 2026 to keep the handover
short. Read a section when a task touches it (search by row id, PR number or tool name);
don't read it end to end at session start. Newest first within each section.

## Moved from handover, 28 Dec

- **Promo, what stays old on purpose**: the posted films keep the old address and compass. "Bagikan sebagai gambar" in the films
  shows github.io in the card's fine print (it forwards), and the carousel review page has the old slide 8. Films, narration and
  `tools/promo_film/captions.md` still say "300+" (336 recitable entries in 1.44.0). Re-rendering: the READMEs in
  `tools/promo_film/` and `tools/promo_carousel/`.
- **`/promo` on Vercel, facts**: read bundled files relative to `import.meta.url`, never `process.cwd()`: Vercel starts the function
  above `site3d`, which gave "Internal Server Error" after sign-in (#535; the test now runs from that layout). A 503 page names the
  setting that is missing. The policy page had no side margin on phones: `.doc #paper` (#536).

## Promo with the new address, compass and email, 28 Dec

- Owner asked for the promo to show https://adwam.hahostudio.id, `mail@hahostudio.id` and the new compass. Done: slide 8 of all nine
  carousels in both languages, slide 5 of the features carousel (Star compass), nine LinkedIn PDFs, captions and alt text, the six
  films (compass scene and end card only, spliced with `tools/promo_film/splice.py`), the website's qibla stop, footer and privacy
  policy, `/promo` and the README. Not changed: "300+" in the films and their narration, copies already posted.
- **Public `/promo` page removed (28 Dec, owner)**: finished files move to a private Google Drive folder; the private artifact stays. `build.py --site` is gone with it. The owner then deleted the `promo-assets` branch (28 Dec): older entries below that point at it mean the Drive folder "Adwam Promo".
- **`/promo` back behind Google sign-in (28 Dec, owner; a password came first, never used)**: "remove" had meant "replace". Encrypted files plus a function: `tools/promo_page/README.md`. Vercel's own password feature costs $20 a month.
- **Promo downloads page, lightbox (28 Dec)**: pictures open in a pop-up with next, previous and swipe instead of a new page.
- Splicing: a raw H.264 stream loses the display order of the pictures; use MPEG-TS pieces. Checked by cutting an old film and joining it
  again: same times, picture data and sound.
- Website cards: on a landscape phone (844x390) the Indonesian qibla text can have three lines, no more; one more turned the whole page
  into its large-text layout. `check.js` finds it.

## Website domain and headers, 28 Dec

- Own domain https://adwam.hahostudio.id since 27 Dec; adwam-haho.vercel.app still answers without redirecting, and 1.44.0 shares that link. The site launched on 26 Dec. Its pictures show the app in English; the retake was dropped (owner, 25 Dec), the site has both languages. Google Search Console still needs the owner's account.
- #525: `site3d/vercel.json` (Vercel's root directory is `site3d`) sends nosniff, frame DENY, referrer and permissions policy on every path; `WebSite` JSON-LD in `site3d/index.html`. Right after a deploy one path can answer from the old version for some seconds: check again before looking for a fault. Vercel previews need a sign-in, so headers can only be checked live.
- Left on purpose: carousel alt text keeps github.io while the pictures show it; `marketing/` (old campaign). The owner's old Gmail address remains in the public Git history.
- GitHub's dependency graph lists only the build actions and one icon package, not the app's Gradle libraries: covering them needs dependency submission from the build.

## AI voice, facts (26 Dec 2026)

- Gemini 3.8 Flash TTS reads the text field word for word, lists Standard Arabic, and gives WAV (24 kHz, mono, 16-bit). Style goes in its own field, kept short ("slow, calm, clear"); Google recommends Flash over Flash-Lite for difficult pronunciation. Voice suggested: Schedar ("even"), not heard in Arabic yet; then Charon or a Standard Arabic library voice.
- Google's terms (23 Mar 2026): it claims no ownership of the output; on free AI Studio it may use texts and clips to improve its products.
- The owner declined a separate cloud environment for the key and chose to make the clips by hand rather than save an API key.
- The kit's texts come from `content/duas.json` unchanged; two (qahtani_109, qahtani_111) get line breaks at phrase ends the source prints no punctuation for. No Latin line: sunnah_06, 14 to 20 and qahtani_081, 097.
- Whisper (settings: next section) can miss a wrong vowel. Loudness of the 15 new Qur'an clips: -15.8 to -16.8 LUFS; older clips -16.8 to -18.

## New duas imported, 26 Dec 2026

Owner chose the full set from the options page. 38 new recitable entries (298 to 336), 3 translations filled.

- **Qur'an**: quran_32 to quran_46, with audio. **HadeethEnc**: sunnah_20 (10545); 10905 left out (reason in the importer). **Al-Qahtani's book**: 22 rows `qahtani_NNN` (8 heart, 8 goodness, 6 refuge), 10 left out (reasons in `LEFT_OUT`, `tools/islamhouse/import_dua_book.py`). **Indonesian filled**: salam_04, tasbih_03, tasbih_06 (`islamhouse2026:<no>`).
- Every book dua was compared by eye with the printed page (its Arabic text layer is broken; the digital edition differs in a few vowels: `SCAN`). 109 and 111 use Sunan an-Nasa'i, the book misprints a vowel there.
- **Audio**: the Complex's per-ayah zip is gone (404, site rebuilt). Same recording as whole surahs: `https://download.quranicaudio.com/quran/maher_almu3aiqly/year1440/NNN.mp3` (correlation 0.82 to 0.96 with our clips; everyayah's "MaherAlMuaiqly128kbps" is another recording). That site says "personal use, not commercial"; the recording's own terms are the Complex's (free in apps). Verse timings from quran.com do not fit: the times in `tools/quran_duas/cut_audio.py` come from the Qur'an speech model, and every phrase of 14 clips was heard back as exactly its words. quran_45 repeats words after each breath, so no phrases.
- Whisper on CPU: call `model.generate(..., use_cache=True, num_beams=1)` directly (this model's config has the cache off): about 2 s a clip instead of minutes.
- **Latin rules corrected** (`tools/transliterate.py`): hamza with sukun has no vowel (ta'khudzuhu, was ta'akhudzuhu), a vowelled alif maqsura is a consonant (hasbiyallah, was hasbillah), the verb "tarhamani" is short. 13 existing rows changed: sleep_02, sleep_13, tashahhud_05, morning_01, morning_10, evening_01, evening_10, distress_01, distress_04, quran_08, quran_22, ramadan_4527, eid_02. No Latin for qahtani_081, qahtani_097, sunnah_20: not fully vowelled at the source.
- A reader of English sees "The source has no English translation." above the Indonesian on the dua page (`dua_no_english`).

## Dua sources research, 26 Dec 2026

Owner asked for more sahih duas. Options page (private): https://claude.ai/artifact/5KnWtEUSgLh7f4o5ys8k2h. Imported the same day: section above.

- **Al-Qahtani, "Ad-Du'a min al-Kitab was-Sunnah"** (author of Hisnul Muslim; publisher risala.prh.gov.sa): Indonesian https://islamhouse.com/id/books/2842520, Arabic https://islamhouse.com/ar/books/2842390. 149 numbered duas with source and grade: 71 already in the app, 15 new from the Qur'an, 32 new from the Sunnah, 31 left out. No English edition or audio found. `pdftotext` breaks the Arabic: the same book as clean text for matching only is at `https://backend.ketabonline.com/api/v2/books/3879/pages/<1-69>`.
- New Sunnah items by book number (first check only; the four row checks still to do): 55 56 63 75 79 81 82 89 90 91 93 94 95 96 97 101 109 111 115 117 119 122 124 125 130 132 135 136 137 138 139 145. 89 and 137 are graded by the Musnad editors, not Al-Albani; 119 and 136 "good chain". 55 is the long form of sunnah_15.
- New Qur'an duas: 3:53, 5:83, 7:47, 7:155-156, 9:129, 10:85-86, 11:47, 12:101, 14:35, 23:109, 26:87-89, 28:21, 28:22, 29:30, 60:4.
- Left out: reworded by the author (50-53 57 71 88 98 99 110 113 131 133 134 141 142 143 147), joined (64), weak or disputed (74 87 112), no grade beyond one other grader (72 108 116 118 126 129), Companions' words (121 148), battle prayer (127). The ruqyah part of the same book is treatment advice and passages the app has.
- **HadeethEnc** is used up: all 2,260 hadiths with Indonesian scanned, two left: 10545 (hasbunallah... tawakkalna) and 10905 (ta'awwudh before reciting).
- **New Indonesian Hisnul Muslim** (https://islamhouse.com/id/books/2846946, risala edition) has the Indonesian for tasbih_03, tasbih_06 and salam_04, the last English-only rows.
- Not used: dua data sets on GitHub (no clear origin or grades). dorar.net, sunnah.com: 403.

## Content fix, 25 Dec

- Cause: `split_takhrij()` in `tools/hisnul_muslim/import_hisn.py` split footnotes at every comma and kept three pieces, so remarks ("menurut pendapatnya") were listed as books on the dua page, in Sumber dan derajat and on the shared image. 44 rows, not the 4 first noticed.
- Owner's choice (A): `tools/clean_sources.py` drops remarks and "imam yang lain", joins "kecuali An-Nasai" to its line and cuts comments after a name. `travel_03` and `night_01` got back books named in their own footnotes. The importer uses the same rules. `reference` is untouched.
- Left as is: `salam_02` and `funeral_08` (mu'allaq remarks: cutting them would make the source look stronger); the book's spelling ("Musliim", "At-Timidzi", "peenyusun", "Ibnus Sinni").
- `adhan_05`, `night_04`, `waswas_01`, `waswas_05`, `waswas_06`, `tasbih_11` are now `kind` hadith (reading cards): 298 recitable rows, was 304. They disappear from Hafalan and routines; saved rows stay in the database, but saving an edited routine drops them. `tasbih_12` stays recitable: it gives the words.
- `sleep_12` was already a reading card; the old handover note was wrong.

## Moved from handover, 25 Dec

- **Docs clean-up (owner asked, 25 Dec)**: old plans, audits, port notes, the prototype and the old palettes and widget rules are in `docs/archive/` (its README says what replaced each); `design/DESIGN.md` and `docs/design-tokens.md` now match the code. Branches that stay: main, `promo-assets`, `release-1.10.2`.
- **Qibla compass (1.43.0, #511)**: three glass looks (Drops, Rings, Star), switcher at the bottom. How it works: `motion` skill, "Qibla compass". Owner tried all three on a phone, 25 Dec: all good.
- **Language and copy (1.43.0, #511)**: names, dates, reminders and widgets follow the chosen language; checked on a phone with English system language (owner, 25 Dec: all good). Settled Indonesian terms: history, "Moved from handover, 25 Dec". Sourced text is never reworded.
- Website speed-up: dropped (owner, 25 Dec; no difference on a phone). Only if weak phones struggle: bake the heavy scenes in Blender.

As the handover stood before #513 was merged. Since then: the films are posted and stay at "300+" (owner).

- **Language and copy (1.43.0, #511)**: names, dates, reminders and widgets follow the chosen language (`core/ui/AppLanguage.kt`, `AppLanguageTest`); not checked on a real phone. Settled Indonesian terms: hadis, terjemahan, nonaktif (not mati), rangkaian (not set), potongan, terbit, "Ulang hafalan" ("ulangan" reads as a school test). Sourced text is never reworded.
- **3D website**: live at https://adwam-haho.vercel.app (Vercel, the owner's account, root directory `site3d`; every merge to `main` updates it), hidden from search with `noindex` until the owner says launch; `site/` (github.io) stays until then. No 3D on/off button (owner). The owner finds it "very smooth" on a Samsung A55 (#503). On the cards the progress runs around the pressed button (owner, #507); upright phones keep the gold steps. `adwam.vercel.app` is someone else's app. How it works, scripts, decisions: `tools/site3d/README.md`. History: "3D website, 24 Dec".
- **Promo**: six films and nine carousels, done and on `promo-assets` (public); the owner posts them. Captions `tools/promo_film/captions.md` (keep "Narasi dibuat dengan suara AI"), alt text `tools/promo_carousel/alt-text.md`, how to re-render: the READMEs there. Details: history, "Moved from handover, 24 Dec". All downloads on one page: public, unlinked, https://adwam-haho.vercel.app/promo (`site3d/promo/`), and private with the post dates, https://claude.ai/artifact/2SPoxWxEimhhFD7uJRVgWr; rebuild both after any change on `promo-assets` (`tools/promo_page/README.md`).
- **Carousel sets**: look A (a colour per set); all eight are done, each with alt text, captions and an English PDF for LinkedIn: artwork, memorising, prayer times (post 14 Jan), widgets (21 Jan), Ramadan (28 Jan), dhikr (4 Feb), duas (11 Feb), qibla (18 Feb). Media on `promo-assets` in `carousel-<set>/`; source `tools/promo_carousel/`. The owner looks them over on the review page (private, https://claude.ai/artifact/YFAPi7hWE967eHzwABpqMB) and posts one a week from 31 Dec; duas and qibla wait for the owner's look. The duas set says "250+" because the 304 recitable entries hold 266 different texts, and features slide 4 now says the same (owner, 25 Dec). The films still say "300+ doa dan dzikir" on screen, and so does the text in `tools/promo_film/captions.md`: not changed. Offered, no answer yet: redo widgets slide 6 at a higher opacity. Plan (private): https://claude.ai/artifact/7SVd7Gei2e4qm9NqfrsQkk

## 3D website, 24 Dec

- **3D website (owner chose direction A, the paper corridor, 24 Dec; hosted on Vercel)**: live at https://adwam-haho.vercel.app since 24 Dec (Vercel project in the owner's account, root directory `site3d`; every merge to `main` updates it), still hidden from search with `noindex`. `adwam.vercel.app` is another app with the same name. Built in `site3d/` as a standalone site; private preview https://claude.ai/artifact/UYrkfx8f74VHEwYEevA9RR. The owner liked the opening scene and asked for everything from the github.io page inside it, more to do, a much closer phone and a 3D glide, then (24 Dec) the masjid art at the colour stop, now in all six shapes; ten stops with working controls, then install, what's new, credits and privacy. `site/` stays as it is until launch. Real phone speed is not measured (the cloud has no graphics chip). How it works, scripts, decisions: `tools/site3d/README.md`. Plan page https://claude.ai/artifact/HkTVtsQQf3mENS3BZYjDhj.
- Order: opening scene (#496 on), all of github.io's content inside, masjid art at the colour stop, Vercel connected, the wilder ideas drawn (https://claude.ai/artifact/2wdeyeLi5fPHLpH7BouZQu; stills in `website-concept/ideas.webp` on `promo-assets`), all five chosen and built (#501).
- Cloud cost, software renderer only: the new places take about 1.3 times the corridor, up to 2 times while two show.

## Moved from handover, 24 Dec

- **Update notification** (owner chose A, 23 Dec): a background check must not reset the 20 h in-app check. Details: history, "Moved from handover, 24 Dec".
- **Motion "Numbers arrive" (owner chose B, 24 Dec)**: on every tab change and page opening, cards rise in order and numbers count up from 0 (owner, 24 Dec; replaced the sliding digits of 1.41.0); Back shows everything at once. Code: `design/.../glass/Arrival.kt`; rules and preview: the `motion` skill.
- Oppo user's widget feedback via Diagnostics (1.5.0): no reply recorded.

- **Update notification (owner chose A for all, 23 Dec)**: silent, one tap to the update page; once per version; own switch under "Periksa otomatis", on by default. A background check must not reset the 20 h in-app check. Code: `app/.../update/`, `Notifier.kt`.

- **Promo film, carousel look** (owner approved 23 Dec): 3D phones, arch artwork, real glass; vertical, square and widescreen in Indonesian and English. Replaces every earlier film. **All six done, 24 Dec (WIB)** (#483), stored in `films/` on `promo-assets` (public); the owner has not commented on them yet. Not in git: re-render with `tools/promo_film/README.md`. three.js (MIT) draws the phone; it is not committed. The owner posts with `tools/promo_film/captions.md`; captions keep "Narasi dibuat dengan suara AI".
  - The source line under the Eid takbir (`eid_01`) stays Indonesian in the English film (owner agreed, 23 Dec).
- **Feature carousel**: 8 slides, Indonesian and English, 3D phones, on the canvas https://claude.ai/artifact/KWTNEsGBh6LTeMgC9z1KN2 (23 Dec); the owner posts; the 16 PNGs are in `carousel-features/` on `promo-assets`. Scripts: `tools/promo_carousel/README.md`; alt text to paste per slide: `alt-text.md` there.
- **1.42.1 is the latest release** (versionCode 89): one refused alarm or a damaged silence state no longer stops the reminders after it (#493, `ReminderFailureTest`). 1.42.0 (#492): numbers count up, labels fit 200% text (#491). 1.41.0 (#489): motion on every page (#487), stability fixes and a new startup profile (#488). None since 1.40.0 is checked on the owner's phone yet.
2. Films: the last English "Adwam" sounded like "Adwan" (owner, 24 Dec); fixed with the clearer take from the first line, new English films on `promo-assets`; the owner accepted them as they are (24 Dec), so do not raise the word again. Sound only: `mix.py`, then swap the audio; picture: README.

## Website speed-up, 24 Dec

Dropped 25 Dec: the owner tried it on a phone, both versions ran well and felt the same, so the patch was deleted (it is in git history, last in `c23741f8`, `tools/site3d/speed-up.patch`). Same picture in 25 views (the desktop night courtyard was not compared, the shot timed out); about 16% less drawing time in the gallery, 5% in the hall, nothing measurable elsewhere (cloud software renderer, no real phone). `check.js` and `try.js` pass.

## Moved from handover, 23 Dec

State as of 1.39.0, verbatim; `docs/handover.md` wins where they differ.

- **After 1.38.0 (23 Dec)**: Checked by the owner on the phone: the update kept the data, and Today scrolls smoothly with the masjid art as "Latar belakang" (every card blurs it, so no need to cut back). The dark art is strong enough (owner). Next free screenshot number: 450.
  - Masjid art strength, dark: `DARK_OPACITY`, `DARK_GLOW`, `Tones` in `design/.../art/MasjidArt.kt`, between "Softer" and full. Text over the art: `MasjidArtContrastTest`.
- **Three widgets (23 Dec, owner chose all three; released in 1.39.0)**: separate entries in Android's widget list. Drawings: https://claude.ai/artifact/PtSbw9qvFUhiFN1PykUx6F.
  - **Cakrawala** (the old widget, renamed): setting "Angka besar di Cakrawala" (Jam, the default, or Shalat berikutnya), key `widget_big_number`. "Warna teks" is for this one only.
  - **Lengkung** (#471): `widget/Arch*.kt`, `GateGeometry.kt`. Masjid art under an arch; follows the app theme and art settings.
  - **Dua kartu**: `widget/Cards*.kt`. "Sekarang" is `TodayStateBuilder`'s `data.current`, as on Hari ini: never a second rule.
  - Checked by the owner on the phone (23 Dec): "widget all good". TalkBack not checked. A dark/light system switch shows at the next redraw (about a minute).
  - Glance silently drops a Box's children past the tenth: group them (`CardsLayout.kt`).
- **Ramadan (1 Ramadan is 8 Feb 2027 by the app's calculation)**: rules for any change: dates and countdowns are labelled estimates; ask what the isbat announced, never a personal Eid date; zakat al-fitr is food; no imsak; no reward claims of our own. Plan, grades, what was left out, and the masjid art decisions: history, "Ramadan 1.34.2 to 1.37.0" and "Masjid art".

- **Promo film (22 Dec)**: re-made with the copy the owner approved (opening A, closing A); since 23 Dec with the owner's own ElevenLabs recording instead of Pakde's voice; vertical and widescreen, sent to the owner in the session; replaced, not kept in git. How to re-render: `tools/promo_film/README.md`; captions: `captions.md` there.
  - **Do not post the 22 Dec film.** The 23 Dec film replaces it: every app screen is a recording of 1.38.0 in motion, the phone stays in place between scenes (owner's choice), same voice and copy. Both formats were rendered and sent on 23 Dec (now in `films/earlier-look/` on `promo-assets`; re-render with the README if they are not in the session), then the owner asked to soften the memorise step change (now slides) and the grey flash on dhikr taps (a recorder artefact, removed), and chose motion blur on the phone's turns (`blur.js`). That is **version 3, the final film**; the owner posts it with `captions.md`.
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

## Promo campaign (moved from handover, 14 Nov)

Batches 1 and 2 are done: 34 posts, Mon 9 Nov to Tue 5 Jan, every slot has media, copy and alt text.
The owner posts; nothing has been posted. Details of batch 2: history, "Promo batch 2".
- Plan, results and calendar live in Notion (the Drive Doc and Sheets were trashed 6 Nov, restorable
  from Drive's trash): plan https://app.notion.com/p/40feb9fc21558177b761e849159cd6f3, calendar database
  https://app.notion.com/p/06ba9cf0b4664b45b94264815533ad04. `marketing/calendar.csv` is the source of truth.
  Calendar columns added 6 Nov (Thumbnail 7 Nov): Media link (GitHub raw link on `promo-assets`, folder link for
  Instagram carousels), Copy, Alt text, Extra files (.srt, slide names); filled for all 34 rows from
  `copy.md`/`alt-text.md` verbatim. Update them in Notion if copy changes (property key is `Media link`,
  no `userDefined:` prefix). Links open only while signed in to GitHub (private repo).
- Media: orphan branch `promo-assets` (never merge it; public since the repo is; films and feature carousel added 24 Dec with the owner's yes) and the review page
  https://claude.ai/artifact/MTfXg3ptJcNMLLqRhVSMsj (private; the owner shares it).
- Source: `marketing/` (`README.md` how to render, `brief.md`, `batch2.md`, `copy.md`, `alt-text.md`,
  scenes, engine). Last four slots: imgP1, imgP2, imgT1, imgD1 (26, 28, 31 Dec, 2 Jan; ID only).
- LinkedIn video thumbnails (7 Nov, #185): v1 `images/tV1-en.png`, v2 `images/tV2-en.png` (scene ids
  `tV1`/`tV2` in `stills.html`: covers without swipe line and counter), v3 existing `imgW1-en.png`.
  Linked in the Notion `Thumbnail` column (URL) for weeks 1, 3, 5.
- Decisions (owner, 5 Nov): direction A (parchment, product first); memorization first; light and
  dark both shown; Arabic only as empty hidden-word boxes; silent; any voiceover is a male voice.
- Rules: no IslamHouse/HadeethEnc material, no religious text, no faces, no streaks. Ask the owner
  before pushing to `promo-assets` (the owner said "always allow" on 6 Nov for pushes, review page,
  Notion and Drive updates of this campaign).
- Pitfall: the Screenshots workflow does a plain `git push`: push your own commits after it ends.
- Possible next: a LinkedIn slot after 5 Jan, English versions of the four open-slot stills, a batch 3.

## Shipped

1.44.1 (versionCode 93, 28 Dec 2026, owner: "ok" to the release after the email test): error reports and feedback go to mail@hahostudio.id, shared duas link to adwam.hahostudio.id (both #525), no address in 1.44.0's What's New line.

1.44.0 (versionCode 92, 26 Dec 2026, owner: "yes, merge the new duas and release 1.44.0"): 38 new duas (15 from the Qur'an with audio, 23 from the Sunnah), three filled Indonesian translations, corrected Latin in 13 entries, a note where a source has no English (all #522), and the new website address in shared duas (#520/#521). 22 of the new duas have Indonesian only. Source check before the release: no changes.

1.43.1 (versionCode 91, 25 Dec 2026, release PR #516, owner: "Yes, delete the patch and release 1.43.1"): the source list names books only (44 rows) and six instructions became reading cards (#515, "Content fix, 25 Dec"). Content version 66.

1.43.0 (versionCode 90, 25 Dec 2026, release PR #512, owner: "yes, release 1.43.0 once it's merged"): names, dates, reminders and widgets follow the language chosen in the app (they read the process language, and only the resources were switched); every Indonesian string reviewed with `design:ux-copy`; three qibla compasses (Drops, Rings, Star) with a switcher (all #511). No content change.

1.42.1 (versionCode 89, 24 Dec 2026, release PR #494, owner: "yes, release 1.42.1"): each reminder alarm is set on its own, so one the system refuses, or a damaged silence state, no longer stops the ones after it (#493). No content change.

1.42.0 (versionCode 88, 24 Dec 2026, release PR #492, owner: "yes, release 1.42.0 once it's merged"): numbers count up from 0 when a page opens, with equal-width digits (#491); labels such as Sekarang and 3x grow with large text instead of being cut off at 200% (#491). No content change.

1.41.0 (versionCode 87, 24 Dec 2026, release PR #489, owner: "yes, merge it and release 1.41.0"): motion on every page, cards in order and times digit by digit (#487); one failed reminder or widget redraw no longer stops the next ones, a damaged settings file resets to the defaults instead of crashing every start, a restore leaves out unreadable values, settings buttons have a fallback, startup profile regenerated (#488). No content change.

1.40.0 (versionCode 86, 23 Dec 2026, ~20:16 WIB, release PR #480, owner: "Yes" to the version and What's New text): a silent notification once per new version, with its own switch under "Periksa otomatis" (on by default); shared dua images and the routine editor use the chosen translation (both #478). No content change.

1.39.0 (versionCode 85, 23 Dec 2026, release PR #473, owner: "yes" to "release 1.39.0 to users once that pull request is merged and the release checks pass"): new home screen widgets Lengkung (#471) and Dua kartu (#472); the existing widget is now called Cakrawala, looks the same, and can show the next prayer time as its big number (Pengaturan > Tampilan, default "Jam") (#472). No content change.

1.38.0 (versionCode 84, 23 Dec 2026, release PR #464, owner: "Yes" to "fix the speed button and then release everything as 1.38.0"): masjid art brighter in dark mode, 232 dp above the date on Today, new option "Latar belakang" behind the glass cards, art as the background of a shared dua, "Susun" and "Jadwal shalat" (#463); the player's speed button shows "0,85×" whole, also at 200% text size (#464). No content change.

1.37.0 (versionCode 83, 23 Dec 2026, release PR #461, owner: "yes, release 1.37.0 with the masjid art"): 1.35.0, 1.36.0 and 1.37.0 in one update, as the owner chose. Ramadan countdown, missed fasts and Qur'an plan (#452); Ramadan Today, reminders, guide, widget (#453); last ten nights, Eid, Shawwal (#454, #455), content_version 64; masjid art with settings (#460). One What's New entry covers all of it. Details: "Ramadan 1.34.2 to 1.37.0" below and "Masjid art" in the handover.

1.34.2 (versionCode 82, 22 Dec 2026, release PR #451, owner: "yes, release 1.34.2"): Hijri months follow the isbat answer through `hijri_starts` instead of a shifted calendar, and the day after 29 Ramadan is undecided until answered (#449); update downloads checked against GitHub's SHA-256 (#448); iftar_02 removed as weak, content_version 61 (#450). Source baseline re-recorded without Hisn no. 177.

1.34.1 (versionCode 81, 18 Dec 2026, release PR #442, owner: "yes, release 1.34.1"): no visible change, no What's New entry. README/privacy say the GitHub build only contacts GitHub for the daily update check, can be turned off (#436); screenshot 115 fixed by `LocalFirstSnapshotTimeoutMs` = MAX in test harness, cause assumed to be the 300 ms first-snapshot timeout racing PixelCopy on the virtual clock (#437, stable over 3 PRs); `localeFilters` in/id/en (#438, -0.7 MB); `WidgetLog.drawn()` writes once a minute at most (#439; widget tick is a non-waking RTC alarm, cancelled without widgets; countdown stays exact to the minute, owner); TodayScreen, RunScreen, GlassControls split, pure move (#440); Arabic fonts subset by `tools/fonts/subset_arabic_fonts.py --verify` (407 strings, 0 .notdef, 0 shaping or pixel diffs), Noto Sans Arabic removed (#441). APK 40.2 MB -> ~39.0 MB. `cities.tsv` left as is: all 10 columns used, already imported on first use.

1.34.0 (versionCode 80, 18 Dec 2026, release PR #434, owner: "Yes, release 1.34.0 when main is green"): glass shine (#423), dua text cleanup (#424), dua only + 4 new rows + 54 phrase splits + 3 older cuts fixed (#425, content_version 59, Whisper pass over 1,126 phrases: tools in `tools/sound_check/`), dua marks moved out of rows by `tools/move_notes.py` (#428, 33 duas, no word changed), `logCatching` + `ShareFiles` + HandoverProvider timeouts (#430), MemorizeSessionScreen split into 7 files, pure move (#429), UI font subset 3.9 MB -> 206 KB, wght 400..700 only (#431, `tools/fonts/subset_ui_font.py`), security (#432: release fails on debug-signed APK, actions pinned to SHAs, restore caps 10 MB / 10,000 items / 20,000 chars, settings allowlist `K.knownNames` + guard test, no cloud backup, PlaybackService trusted controllers only). #432 was merged before its checks finished (gh `--merge --auto` merges at once in this repo: auto-merge is off); main lint failed on Media3 `@UnstableApi`, fixed by #433.

A55 scroll test of the shine (18 Dec, owner-signed 1.33.0 build with #423, `tools/measure_scroll.sh`, Settings screen): base 3.32% / 2.67% janky, p95 16-17 ms; shine 2.52%, 8.29% (one-off), 2.26%, 2.61%, p95 16 ms. No slowdown. The A55 now runs that test build (id.haho.adwam.debug 1.33.0 code 79, data kept).

Design module, no release (24 Nov, PR #309, merged on green CI under the standing approval; the owner chose option B on the decision page https://claude.ai/artifact/NqQUUPugBmdymGfFmDEZJd): haho-design v0.2.0 (commit ea9a6c1, also used by Smol) copied into the `:design` module (same package `id.haho.design`, resource prefix `haho_`, sources, tests, font, licence, palette generator `design/tools/color`, rules `design/DESIGN.md`, tokens `design/design-tokens.md`). Removed: `hahoDesign` and the `haho-design` library in `libs.versions.toml`, `mavenLocal` in `settings.gradle.kts`, the `haho-design-key` input and the checkout/publish/cache steps in `android-setup`, `release.yml` and the workflows, the haho step in `tools/cloud_setup.sh`. Added: `material-color-utilities` 4.1.1 declared directly (approved 28 Oct), `android-library` plugin alias, `:design:testDebugUnitTest :design:lintDebug` in the Android workflow and in CLAUDE.md. All 418 screenshots matched on CI, so the copy is exact. `HAHO_DESIGN_DEPLOY_KEY` is now unused; the owner can delete the secret and the deploy key on the haho-design repo. Same day: UX audit `docs/archive/ux-audit-2026-11.md` (8 findings, test plan; heuristic, no usage data).

Dua text cleanup, no release (17 Dec 2026, PR #424, content_version 56): stray marks in dua texts are cleaned at build time by `tools/text_marks.py` (called from `tools/build_content.py`; the build fails if a word changes). 260 duas / 468 texts changed, no words changed, CSV source untouched. Same day: full audit of 329 duas for splits (253 none, 36 split ready, 36 pause points researched, 4 two-in-one entries: children_01, condolence_01, funeral_07, travel_02); none applied in #424; #425 (merged 18 Dec) cut 10 entries to the dua and split 54 long duas, cuts checked with Whisper. Audit files: `~/Documents/Claude/adwam/dua-audit-2026-12/` on the owner's Mac.

Glass shine, PR #423 (merged 17 Dec): edge light and shade on glass buttons and held controls, default 0.6, Glass lab slider; owner tried it on the A55: "looks good".

Owner housekeeping list (moved from handover, 17 Dec): stray merged branches `claude/handover-1-19-0`, `claude/saved-places-dhikr-1-24-0`, `claude/undo-remove-island-haptics-1-24-1`, `claude/notion-promo-batch-1-o2p0c4`, plus ~50 old merged `claude/*` branches.

1.33.0 (versionCode 79, 12 Dec 2026 ~13:50 WIB, release PR #421, owner: "yes"): security update. #414 sideload key rotation (owner key CN=Adwam, lineage with installed-data + permission for the old debug key; A55 refused the first lineage with INSTALL_FAILED_DUPLICATE_PERMISSION, fixed; `HandoverProvider` caller-package check; updater: signer check, GitHub release URLs only, 200 MB cap), #415 content import skip, #416 dead code, #417 baseline profile. A55: rotated APK over 1.32.0 kept data; published APK installed as update. Not checked: update from 1.31.0 on a real phone.

1.32.0 (versionCode 78, 12 Dec 2026 ~05:45 WIB, release PR #412, owner: "Yes, merge it when CI is green"): #402 (update-check crash fix, share link, direct mailto), #404 (Run follows phrase, faster speed menu), #403 (full glass cards), #409 (widget horizon arc), #410 (Glass lab dev/beta only), #408 (reading bar: three 52 dp glass pills, "Tandai dibaca"/"Sudah dibaca"; merged without an A55 check at the owner's choice). What's New item 1 tells 1.31.0 users to install 1.32.0 by hand (the 1.31.0 in-app check crashes). Not run: assembleRelease locally, TalkBack pass.

1.31.0 (versionCode 77, 9 Dec 2026, release PR #400 after #401, owner: "Yes, publish 1.31.0"): glass gaps after 1.30.1 (#387-#399: pressed lens on slider/switch/checkbox/radio, dialog rim, Today header + distance card, `GlassButtonFrame`, live dialog glass, timetable band, `GlassAccordion`, switch knob fix, fasting calendar redesign, white dock tab in light mode) and #401: light-mode glass is see-through white (`glassChromeTint`, `glassButtonLightAlpha`, `glassIconWell` 0.7 white for icon circles), shadows drawn only outside the shape (`Modifier.outerShadow`; a platform shadow shows through translucent glass as a grey box), radio/checkbox rest with a small shadow (`capLift`), `ThemeCache` (no black flash when the language change recreates the screen), and the dock fix. Hard-won: AppRoot's `dockShown` was `remember { derivedStateOf { !immersive || ... } }` with no key, so it kept the first screen's value and the faded dock took taps on focus screens (dua play button, Memorize Build tab); now `remember(immersive)`.

1.30.1 (versionCode 76, 8 Dec 2026 ~16:45 WIB, PR #385 after #383, owner: "Yes, release 1.30.1"): glass tuned by the owner in the new Glass lab on the A55 (`GlassTuning` defaults: saturation 2.16, rainbow rim on, lit edge 2.28 dp at 0.17, bend 20.85/26 dp, blur 9.88 dp, tint 0.58; fields keep 0.78). Lab (Settings > Glass lab, sideload only) uses GlassSlider/GlassSwitch. Hard-won: GlassSlider's thumb drew solid black on the A55 (Samsung): its white-to-grey `Brush.verticalGradient` fill failed there while the same code in GlassSwitch worked; now flat white with a pale lower half. Not the system dark mode (forceDarkAllowed=false changed nothing).

1.30.0 (versionCode 75, 8 Dec 2026 ~15:27 WIB, release PR #348 after #382, owner: "Yes, ship 1.30.0"): the Liquid Glass port (#360-#378: glow background, glass switch/checkbox/slider, buttons and badge, toast/input/search, dialog glass on Android 13+, menu, dock and segmented lens, button group, popover, glass cards and see-through headers) plus the 8 Dec audit fixes (#382: Duas search and Settings Text under the header, timetable fits with a pinned header, Android 12 header and dock blur via our own blur layer, dock badge capped at 1.3x text, compass letters from strings, routine Start labels for TalkBack, "beta" wording gone). What's New: 21 lines. Hard-won: recording the header only while shown left a stale ghost picture behind the Prayer title, reverted (9d74b4d8).

1.29.0 (versionCode 74, 4 Dec 2026 WIB, release PR after #329, owner: yes to 1.29.0 and chose Travel option B): Wasl restyle of every remaining screen (Hafalan session and step bar, Alat tools, Doa search, occasions, reading, routines, all Settings, Onboarding, Today sheets, widgets, share cards), reading-screen button no longer clipped at large text, Travel mode moved into the place chip (filled chip with suitcase icon and "Lokasi · Safar", switch in the place sheet, "Rawatib disembunyikan · safar" line in the schedule; the toggle chip is gone). Shots 330-332.

1.28.0 (versionCode 73, 4 Dec 2026 WIB, PR #328, owner: yes to 1.28.0): Today place sheet (tap the chip) and "GPS, tepat" label, island closes on a 1000 dp/s fling, GuidedSession removed (RECALL/CHECK remain), prayer times checked against Kemenag (eQuran) for 7 cities, all within 1 min (dev tool `tools/compare_equran.py`). Owner decisions 4 Dec: Maulid, Isra Mi'raj and Nisfu Sya'ban firm no; promo media on hold; restyle all non-Wasl screens next.

1.27.0 (versionCode 72, 4 Dec ~10:30 WIB, PR #325 features + release PR, owner: "yes, release 1.27.0"): the Wasl items left out of 1.26.0. Doa "Sekarang" card (`NowEvent`: Fajr-Dhuhr morning, Asr-Isha+60 evening, then sleeping, else eating; clock fallback), category grid and `CategoryRoute` page, "x dari N" and Previous / Next on the dua detail (`EventNeighbours`, replaces the detail via popUpTo). Search "Coba" chips (no Arabic chip: no Arabic outside the sources) and gold match wash (`searchHighlightRanges`, `WASL_MARK_ALPHA` 0.35; grey matched text turns onSurface, `WaslMarkContrastTest`). Hafalan "N doa" count. Today method label beside "Jadwal shalat" (`SectionHeader` trailing slot, footer removed). Settings flat cards with dividers (`SettingsGroup`/`SettingsListCard`) and search (`filterSettings`, `settings_kw_*`). Shots 260-274 (206 and 210-214 were taken).
1.26.0 (versionCode 71, 4 Dec ~05:30 WIB, PRs #318-#324, owner's standing approval of 3 Dec 22:35 WIB): the Wasl overhaul. Palettes from `tools/prototype/palettes.json` `after` via `design/tools/color/palettes_to_kotlin.py` (enum names kept; `HahoTheme.wasl`: gold, goldText, forbidden-time band, `DayPhase` tints; `WaslContrastTest`; seed-reproduction tests dropped; three light accents darkened); four tabs Hari ini / Doa / Hafalan / Alat with Settings behind a gear (`SettingsGearButton`, `ToolsGraph`, `feature/tools/ToolsScreen.kt`); Today hero on the phase tint with the day line, timeline with hatched forbidden times, per-prayer sheet bound to existing settings; Doa, Hafalan, the five tool screens and the settings rows redrawn. No content, database, backup, permission or dependency changes. Built by Sonnet sub-agents from briefs, reviewed on CI screenshots. Hard-won: the pull_request Android run fails on Robolectric's Maven download, trust the dispatch run on the bot's screenshot commit; merging deletes the branch, so the next push can race it (retry).
1.25.0 (versionCode 70, 20 Nov ~12:10 WIB, PR #306, owner: "finish everything first and release the whole thing in one release", yes to merge once CI was green): Undo for Remove in Memorize (`ReviewRepository.remove` returns `RemovedReviews`, `restore` re-inserts them; snackbar `SnackbarDuration.Long` with the action, which follows the accessibility timeout; the dialogs on dua detail and occasion screens stay), island haptics (`IslandOverlay`: `LocalIslandTick` through the overlay's own `View`, `touchDownTick` on the Initial pass, a tick at the 48 dp close line, `CONTEXT_CLICK` on open, `CONFIRM` on close, `haptics` setting passed from the service; no VIBRATE), silence during prayer (`PrayerSilencer`, planner `SILENCE_START/END`, `ACCESS_NOTIFICATION_POLICY`, Reminders row with a length stepper and a Do Not Disturb access card; commit `943a40bc` cherry-picked), last third of the night (`LastThird.of(maghrib, nextFajr)`, a plain row at the bottom of the Today list, before Subuh last night's), Islamic dates (`domain/fasting/IslamicDates.kt`: new year, Asyura, start of Ramadan, both Eids, Arafah; list on the Fasting screen; `ReminderType.ISLAMIC_DATE(25)` the evening before; names only: Maulid, Isra Mi'raj and Nisfu Sya'ban left out), Today header (place and travel chips, then `ShortcutTile` x3 in a `FlowRow` with weights), Island screen (preview pinned above the list on a gradient with a status bar and sized by the mode, `IslandModeDock` in the screen's `bottomBar`, per-mode settings, `IslandSettings.cardOffsetXDp/YDp` and `bigOffsetXDp/YDp` null = follow the pill, `offsetX(mode)`/`offsetY(mode)`, the open card and alert in a `MATCH_PARENT` window through `OpenFrame` with a solid band as tall as `status_bar_height`; the service re-applies the layout on `snapshotFlow { big || expanded }`), Island row text shortened. Icons `notifications_off` and `event` added to `build_icons.py`. Hard-won: a test with `now` at noon found the Dhuhr silence window still open, so the next end alarm is Dhuhr plus the length, not Asr's; the Android run on the pull_request event goes red until the screenshots bot commit (20 tests, all screenshots), and the bot's push needs the dispatch run; the pull_request run on the bot's commit shows `action_required`. Unverified until a phone: the status-bar band, touch blocking beside the open card (the window is full width), the adhan under alarms-only, haptics on an overlay. Not built: silencer unit test, one-tap place switch on Today.
1.24.0 (versionCode 69, 20 Nov, PR #303, owner approved the merge): saved places and the dhikr counter. Places: table `saved_places` (UserDatabase 3 to 4 auto-migration, `app/schemas/.../4.json`), `PlaceRepository` (Home and Work one each, Other many with the user's name; switching writes the place into the current location as MANUAL; the active place is the one whose coordinates match, nothing stored), UI in Settings, Location (`LocationContent` takes `places` with defaults). Backup VERSION 4 (`places`; a v3 file restores and replaces places with none, tested with a hand-built v3 JSON). Counter: `feature/dhikr/`, DataStore `dhikr_count` and `dhikr_target` (in the generic settings backup), Today chip "Penghitung", haptics follow `haptics`. Icons home, work, delete, touch_app added to `build_icons.py`. Hard-won: PlaceRepositoryTest needs `settings.restore(emptyMap())` first (DataStore persists between Robolectric tests); `stringResource` cannot be called inside a semantics lambda; a branch the session did not own was pushed by mistake (`claude/saved-places-dhikr-1-24-0`, the proxy refuses delete, the owner removes it). Not built: one-tap switch on Today.
1.23.0 (versionCode 68, 20 Nov, PR #302, one release by the owner's "ship it in 1 release"): monthly timetable and Ramadan Imsakiyah, and the island rebuilt. Timetable: `domain/prayer/Timetable.kt` (pure: a month, or the Ramadan the date falls in or the next; the schedule comes from `PrayerCalculator`, so it never disagrees with Today), `feature/timetable/` (chip "Jadwal" on Today; `TimetableShare` draws PNG or one-page A4 PDF into the FileProvider `export/` cache). Owner decision 19 Nov: no Imsak column (the Methodology text says Imsak is not shown). Island: tap the pill for the prayer arc card (`ArcCard`: five prayers on a quadratic arc from Subuh to Isya, ticks by time, marker for now; before Subuh the marker rests at the start, after Isya at the end with "besok" on tomorrow's Subuh; five columns become a list when a name or time does not fit); the prayer alert (`AlertCard`, the old big card, renamed by the owner: flank row, filled accent chip, a line over the time since it opened, `bigUntilPrayer` setting); both cards stack their top row under the camera when text does not fit (`rememberFlankFits` with `TextMeasurer`). Measured limits: each side of the camera is 108 dp on a 300 dp card and 124 dp on a 340 dp alert; "10 j 20 mnt" is 103 dp at 20 sp and 144 dp at 28 sp. Tap opens Adwam, swipe closes (`swipeToDismiss`, 48 dp threshold, TalkBack gets activate and a Close custom action), swipe handle on both, no hint text. Glow G3 (`travellingLight`: a sweep gradient rotated per frame in the draw phase, 4 s, a still edge with Reduce motion, Glow switch): the one owner-approved exception to skill `motion` rule 3. Settings: card width, text size, seconds; alert minutes before, width, text size, seconds or until the prayer time; Glow. The island has its own entry (Settings, Island) with the switch and the permission card; Reminders keeps one link row (`PermissionState` lost its `overlay` field). Hard-won: the screenshot test runs with `glow = false` because an endless animation cannot be a still shot; the design page was first published unrendered and had four visible defects (top row in the camera column, stretched cards, wrapped labels, an orphan card): render with Playwright before publishing a page; the Screenshots workflow commit lands after your push and the Android run on your own commit is red until then. Not built: vibration (needs a new permission), fling-velocity close.

1.22.0 (versionCode 67, 18 Nov ~16:02 WIB, PR #300, merged on the owner's "merge"; release run 85): third accent on Today (colours only) and the first motion pieces. `ExtendedColors` gets `accent`, `onAccent`, `accentContainer`, `onAccentContainer` (fixed per palette and mode in `AdwamTheme.kt`; the system tertiary when dynamic colour is on); used for the Next card countdown, the "Now" chip and the next-row countdown in `TodayScreen.kt`, `TodayPrayerList.kt`. Hard-won: the 16 values of the first `docs/accent.md` table passed the planned test (surface, highest container) but the dark accents were 3.1 to 4.2:1 on the dark glass cards (3.5 to 3.8:1 on the Next card over a plain backdrop). `ExtendedColorsContrastTest.accentRolesMeetAa` now also checks the glass (tinted and card over `backdropExtremes()`), and `tools/accent_palette.py` targets the lightest dark glass composite per palette (`DARK_GLASS_WORST`, dumped from haho-design 0.2.0), so the 8 dark accents are lighter (about 10:1 on the surface); light mode unchanged. Flagged to the owner at the merge ask; the owner said merge, so the paler dark accents shipped. Motion: `core/designsystem/AdwamMotion.kt` (the skill's speeds, curves, specs taking `reduced`); `CurrentRowHighlight` in `TodayPrayerList.kt` is one shared band (translate and scale, no layout) that slides between rows (snaps on first show, on expand and with Reduce motion); `core/designsystem/component/MarkCheck.kt` (`rememberMarkMotion`, `markPulse`, `DrawnCheck`) draws the Routine mark check and pulses 1.0, 1.08, 1.0 once, only when a dua flips to done (the haptic was already there). Screenshots re-recorded by the workflow (commit "Record screenshots on CI"); the Android run triggered by the PR event shows `action_required` for bot pushes, the workflow_dispatch run is the real one.
1.21.0 (versionCode 66, 18 Nov, release in PR #299; feature PR #298, merged ~14:11 WIB): Island settings and fixes after the owner's screenshot of the island on a phone (the pill worked; expand was slow; the camera sat off-centre). `FLAG_HARDWARE_ACCELERATED` on the overlay window (it drew in software); `IslandOverlay` takes `IslandSettings` and an `IslandMode` (PILL, CARD, BIG) and switches with `AnimatedContent` using a `snap()` size transform plus fade and scale, so the overlay window is resized once instead of every frame; the pill's two sides get equal width (`IntrinsicSize.Max`, weights) so the gap is centred on the camera. `IslandSettings` in `AppSettings` (keys `island_*`; height 28-52 dp, padding 4-28, text 10-20 sp, gap adjust -24..60 added to the measured cutout gap, X -160..160, Y -8..80, opacity 50-100, right side countdown or time, big card on/off and lead 5-30 min, hide in landscape) with `IslandSettingsScreen.kt` (live preview with a drawn camera and Pill/Card/Big card switch), reached from Reminders, Island (beta). Backups carry the keys through the generic settings export (`BackupRepository` is unchanged). `IslandAlert.shouldAlert(..., lead)`, `IslandGeometry.withAdjust`. Screenshot `198-settings-island`.
1.20.0 (versionCode 65, 18 Nov ~13:10 WIB, release PR #296; feature PR #295; owner asked for a Dynamic Island, then for a big overlay 10 minutes before a prayer): Island (beta), `island/` package. `IslandService` (Hilt, `foregroundServiceType="specialUse"` with the PROPERTY_SPECIAL_USE_FGS_SUBTYPE text, silent minimised notification on channel `island`) adds a `ComposeView` through `WindowManager` (`TYPE_APPLICATION_OVERLAY`, not focusable, `LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS`) at the top centre; the camera gap comes from `displayCutout.boundingRectTop` on API 30+ (`IslandGeometry.gapDp`), none below. `IslandOverlay` draws collapsed pill (36 dp visual, 48 dp touch), expanded card (tap, collapses after 6 s) and the big card (`IslandAlert.shouldAlert`: once per prayer at <= 10 min left; the first refresh after the service starts only alerts at exactly 10, so enabling or rebooting late stays quiet; 60 s or Close, live region for TalkBack). Refresh every 20 s. Setting `nextPrayerIsland` (`rem_next_prayer_island`, default off, in the settings file so backups carry it) under Reminders, with a permission card for `ACTION_MANAGE_OVERLAY_PERMISSION`. `GlanceRefresher` calls `IslandService.sync`, so the island starts and stops with the setting and the permission. Permissions added: `SYSTEM_ALERT_WINDOW`, `FOREGROUND_SERVICE_SPECIAL_USE`. Facts: the Live Update chip already existed (`Notifier.nextPrayerOngoing`); a CI run once failed with 43 `classMethod` errors (Robolectric could not download its Android jar, IOException in `MavenArtifactFetcher`), unrelated to the diff, and went green on the next run.
1.19.0 (versionCode 64, 16 Nov 18:23 WIB, release PR #292; feature PR #291; designs: https://claude.ai/artifact/E7v45m4W2EkABJPW6rR9qP, https://claude.ai/artifact/7F2Go9nFWNdutJSc2bJkwY, https://claude.ai/artifact/NU2jnrD9vZDzgoSyHLFsxh):
glass bar: `core/designsystem/component/GlassBar.kt` (`GlassBarHost` records the content into a `GraphicsLayer`, `GlassBarSurface` blurs it behind a tint, API 31+, skipped in inspection mode so screenshots show the tint only; solid when Glass effect is off; `g.sheet` when a dock is open; `insets = true` where no tab bar is below). Used by Dua Details (`PlayerBar`, snackbar hosted by the screen), Listen only, Memorize `Dock` (handle removed), Routine. Build: `playBuild` plays the picked part (`AbSelection.whole` = cumulative build), `setBuildRepeat` = engine repeat, `BuildProgress` shows "Paused". Routine (`RunScreen.kt`): `RunBar` + `MarkRow` (48/60dp, 6dp gaps, deliberately not the page's 30/38/5 for touch targets), `runMarkHintSeen` setting, `ReadingSheet`, `PhraseLines` layouts; `CountArea` and the gold disc removed; `ic_undo` generated. Auto-scroll: `FollowPhrase.kt` (scrolls on active-phrase change only, so a manual scroll wins until the next phrase; instant under reduce motion) in Listen, Listen only, Routine. Recall: `RecallText` always flows; "Next" label, `memorize_reveal_next_description` for TalkBack; sheet note `display_phrase_layout_recall`. Not built: long-press name on the check. No content, database or backup change.
1.18.0 (versionCode 63, 16 Nov 16:03 WIB, release PR #288; feature PR #287; decisions from the owner's design pages, https://claude.ai/artifact/B8eN3U9j7U4HHwKKBmcKin, https://claude.ai/artifact/QNus1tC1Un4R57QNcCmacE, https://claude.ai/artifact/XJMdJoCcECMNqt3nwVkZaK):
the standard media bar everywhere in Memorize. New setting `showPhraseTrack` (DataStore key `show_phrase_track`, default on; global; switch in the Reading display sheet; not in backups, like `phraseLayout`);
`PlayerControls` takes `showTrack`, `trackSeekable`, skip-button labels; `RepeatToggle` takes a description. `ReadingSheet` opens full height (`skipPartiallyExpanded`) and is opened from a Reading display icon in the Memorize top bar
and in Listen only (`MemorizeUiState.appSettings`, `MemorizeActions.onUpdateReading`); the Listen layout chips are gone. Listen only: bar with repeat (loops the whole queue), previous/next part (jumps between queue clips,
`ListenOnlyViewModel.skip`), play, speed; the track is display-only; "Tap to start" removed. Build: the dock is the bar; repeat = the A-B loop of the chosen range (`stopAb`), previous/next = segment (`skipBuildChunk`, index = chunk * 2 * loops),
the "Repeat phrases" button and `PlayDock`/`SplitStartButton` removed, card follows `phraseLayout` and has no Back/Next while there is audio. Recall: `recallBarDock` (Done | play with gaps | Next word | chevron; stacked from 1.3x),
stage and hint level above the text (`RecallStageLine`), speed moved into the expanded settings, no repeat; `RecallText` takes `layout` and `focusPhrase` (one phrase at a time shows the phrase with the next hidden word, an assumption).
"Done reciting" is "Done" / "Selesai" (`memorize_recited`; TalkBack keeps `memorize_recited_description`); the old `recallDock` is kept for the unreachable `GuidedSession`. All Sonnet; no content, database or backup change.
Untested on a device: Listen only skip, Build repeat toggle and segment skip, Recall layouts and stacked row, the sheet height. Screenshots workflow: the first run raced a handover push and failed to push; run it again after pushing (never push during a run).
1.17.0 (versionCode 62, 16 Nov 12:50 WIB, release PR #285; #282, #283, #284 from the owner's s3 screenshot review, decisions on https://claude.ai/artifact/B8yqj9QF9ZBLMfvMBzizUi):
start sheet offers Advanced or Listen mode (option B: Easy/guided removed from the sheet and the in-session menu; `MemorizeUiState.advanced` is now always true, the stored
per-dua flag and backups are untouched; `GuidedSession` and its tests are unreachable, delete later); list rows have a chevron, no overflow menu, Remove only in the sheet
(confirmation kept; an Undo snackbar was left out because restoring a review schedule touches user data). Advanced docks start collapsed on every step (`dockOpen`, Back closes;
reverses "Advanced dock always open" from 1.16.0), Check ratings at the end of the content (reverses #207's dock), selected Recall chips show a check (`selectedCheck`).
Listen uses the dua player's bar (`PlayerControls` extracted from `PlayerBar`; `Dock` has no chevron there), repeat cycles twice / loop / once (`ListenRepeat`; `MemorizePlan.listen(dua, title, fromPhrase, times)`;
only Listen's loop sets the engine's shared repeat flag, `play()` clears it for every other sequence, `onCleared` clears it), the card follows the global `phraseLayout` with chips (kept for all duas).
Build, Recall and Run keep their own transport. All Sonnet; no content, database or backup change. Untested on a device: repeat modes, phrase stepping, layout chips, docks.
APK `adwam-1.17.0.apk` (39.9 MB) on the GitHub Release, published 12:50 WIB; Release workflow run 80 green. Screenshots workflow: each PR needed one run after push (CI is red on the first commit until the shots are recorded; that is expected).
1.16.0 (versionCode 61, 16 Nov 10:22 WIB, release PR #279; #276, #278): widget Text colour (Light or Dark, `WidgetInk`; Dark is near-black text on a
white glass with a dark olive accent) and glass down to 10% (floor was 85%; below the default AA holds only on the matching wallpaper, GlassContrastTest
checks both looks); Memorize review fixes: dua name as the heading, split Listen button with the speed, start sheet (Easy, Advanced, Listen mode, Remove),
mode-switch menu, Advanced dock always open, "Start" on the top card; B1 (empty pill in Listen mode) was layout: a long dua squeezed the controls, the Arabic now
scrolls; widget 56/76 dp cells at 1.3x/2x font (`OneByOne` sized to the height, `Narrow` from measured font height; `WidgetFitTest` checks every text's height).
All Sonnet (owner: no Opus budget). Fact: `DockToggle` is also used by RunScreen, keep it. No content, database or backup change.
APK `adwam-1.16.0.apk` (39.9 MB) on the GitHub Release, published 10:30 WIB; Release workflow run 79 green; the Screenshots run found nothing new to record for the What's New dialog.

1.15.2 (versionCode 60, 16 Nov 07:58 WIB, release PR #274; #272): audit D10, the "alternating" and "bubbles" phrase fills show in the
light theme (bubble edge on the `outline` token, about 4.1:1; alternate phrases get an `outline` edge). No content, database or backup
change. APK `adwam-1.15.2.apk` (39.9 MB) on the GitHub Release; Release workflow run 78 green, shot 115 unchanged.

1.15.1 (versionCode 59, 16 Nov 01:15 WIB, release PR #270; UX/UI audit fixes #216-#269, page
https://claude.ai/artifact/GXE91xqQ9eAig4qHkDhcse): Blockers B1 (fasting calendar reflows at 200%) and B2 (sources sheet scrolls);
Majors M1 (widget glass floor 85%, `GlassContrastTest` over every step), M2-M11; Minors T2/T3/T6/T7/T8/T10, W2/W4/W5/W7/W9,
S4/S6/S7/S9/S10/S11/S14/S15, R4/R6/R9/R10/R11/R12/R13/R14/R15/R18, D6/D7/D8. New `Destination.LOCATION` (widget tap opens the
location screen), `widget_text_mono_bold` layout, `GlassPainter.pill` and `bar(mark=)`. D7 adds the `duaToggleHintSeen` DataStore
flag (in backups via the generic settings export, no `BackupRepository` change). Not done: W7 "keep the next two prayers at
200%" (from 1.7x font the cards use layouts with no scale, up to 1.5x all five fit: no size reaches it). No content rows changed.
APK `adwam-1.15.1.apk` (39.9 MB) on the GitHub Release; main CI green on the last audit merge d91866c.

1.15.0 (versionCode 58, 15 Nov WIB, release PR #211; #205, #207-#210): Check ratings in one row in the dock (#207, owner chose C
on https://claude.ai/artifact/FSxKFgGjG6SeKML9KGX3Wt; stacks from 1.15x font, suggested rating filled and named in text),
rating card without the Leitner box number and Guided "Belum" subtitle says when the dua comes back (#208), Indonesian
"Kata berikutnya" became "Buka kata" (#205), Qibla predictive-back fix (#209, unverified on a device), Run audio in a
collapsible dock (#210, owner chose B on https://claude.ai/artifact/C2CocS4eNGcNrR5LS1ZX3C). No content rows changed.

1.14.0 (versionCode 57, 15 Nov WIB, release PR #203; features #196-#198, #200, #202): Memorize revamp (owner chose 1A-5A on
https://claude.ai/artifact/3y4w5pvLiG7rvTxnkiDWLK): list with Continue card (#196), bottom nav and dock (#197), A-B phrase
rows (#198), Recall with Meaning link and hint level (#200), Guided mode with an Advanced switch per dua (#202, Opus child
session_01W2ZFMud8U4wDYpiJN2KDT6; `mem_advanced` in the settings DataStore, in backups via the generic settings export).
#205 (14 Nov): Indonesian "Kata berikutnya" became "Buka kata". No content rows changed. Note: the release commit
98dc8d6 overwrote this file with a copy of the handover; restored from aea8b0d on 15 Nov.

1.13.0 (versionCode 56, 11 Nov WIB, release PR #193; features #188, #191, #192): Memorize toggle (occasion card, dua
source row, Undo), compact player bar with previous/next phrase, Isha end countdown, Today timeline rail check, Today
heading without year, Start reading only on morning/evening adhkar (`sequential` flag, ContentDatabase v8). No
content rows changed.

1.12.6 (versionCode 55, 3 Nov 21:23 WIB, #159, content #157): English for eating_01 and waswas_04, funeral_01
audio (hisn_153), Latin for 16 rows, 5 Latin corrections (adhan_02, adhan_04, istiftah_03, news_02,
funeral_03). Unvowelled «رضي الله عنه» left out of the Latin (owner, 3 Nov). content_version 55.

1.12.5 (versionCode 54, 3 Nov 14:28 WIB, #152, https://github.com/hystericmoon/muslimdaily/releases/tag/v1.12.5): About credits IslamHouse
as their reply suggested: "Audio: Hamad ad-Duraihim" and "Teks: Hisnul Muslim" (Mahrus Ali for the
two eating duas), from #150. No content change; content_version stays 54.

1.12.4 (versionCode 53, 3 Nov 13:16 WIB, #147, https://github.com/hystericmoon/muslimdaily/releases/tag/v1.12.4): eating_09 has Indonesian; eating_08/09 from IslamHouse's
Indonesian PDF (Mahrus Ali), translator named in the reference; `tools/check_sources.py`.
content_version 54.

1.12.3 (versionCode 52, 3 Nov 11:51 WIB, #144, https://github.com/hystericmoon/muslimdaily/releases/tag/v1.12.3):
eating_08 has Indonesian from hisnmuslim.com (details under In flight). content_version 53.

1.12.2 (versionCode 51, 3 Nov 09:58 WIB, #142): end-of-clip scan of all 312 recordings (Whisper
on each clip's last 10 s and the 4 s after it, plus the loudness at the cut; decision page
https://claude.ai/artifact/EoRzFgYXsZcgYJLBoLRuXn). No clip plays a word after the dua. Seven
Qur'an clips (quran_08/13/17/18/19/24/26) ended 0.14-0.51 s before the held last vowel died
away: `recut_audio.py` mode `end` moved them into the silence, each re-checked by
`verify_audio.py`. tasbih_01 tried and dropped (the reciter runs on into «في يوم»). 16 other
flags checked, nothing to fix (list on the page; sleep_02/07's source files end on the last
word). content_version 52.

1.12.1 (versionCode 50, 3 Nov, #139): six clips (dress_01/02, grave_03, travel_10,
distress_01, travel_01) no longer open on the reciter's chapter title; travel_01's first two
phrases joined (details under In flight).

1.12.0 (versionCode 49, 2 Nov, #136; owner chose B and C on the decision pages
https://claude.ai/artifact/NJi4iMwytByy5Nj1WVcwNF and https://claude.ai/artifact/8DvtMWsQgHHa7yRJdbrxVf):
the book's ، in the palette's primary (`withPauseCommas`, also on the 7 Qur'anic rows that carry
it; muted inside book notes and muted text); morning_19 / evening_19 left out as weak
(`clean_entries.WEAK`: al-Albani hasan in Sahih al-Jami' 5357, then weak in Silsilah ad-Da'ifah
5788 per islamqa 130213; ad-Da'ifah itself not read from a cloud session). Saved reviews and
routines keep the ids; `ReviewRepository` never counts a missing id as due and routine cards skip
it. `hisn_098.opus` stays unused in `content/audio`. content_version 49.
Note: `clean_entries.py` is not idempotent on main's CSV (it re-touched 45 rows); the two rows were
removed from `duas.csv` directly and the decision kept in `WEAK`.

1.11.0 (versionCode 48, 2 Nov, #133): istiftah_05's lines the recording leaves out are marked.

1.10.3 (versionCode 47, 1 Nov, #131): #129 (two re-timed recordings, travel_12/13 second source).

1.10.2 (versionCode 46, 1 Nov, #128): hadith numbers from islamweb.net, 86 duas re-timed after the Whisper check, tasbih_09 skips its narration, #122 ("Hafal?" below the Arabic).

1.10.1 (versionCode 45, merged 1 Nov, #120): #116, the Android 8–11 widget no longer shows
"Problem loading widget" (no location set, "moved to Adwam" notice).

1.10.0 (versionCode 44, released 31 Oct, https://github.com/hystericmoon/muslimdaily/releases/tag/v1.10.0):
#104 (Darussalam under "Penilaian lain"), #109 (city list during first import), #112 (one widget
entry on Android 8–11, #107), #113 (content cleanup, reading cards, footnotes, timed audio).

1.9.0 (versionCode 43, released 31 Oct, https://github.com/hystericmoon/muslimdaily/releases/tag/v1.9.0):
#94, #96, #97, #98, #99, #102 (details below).

#97 (31 Oct): the PDF's footnote markers (NUL bytes plus stray dots) removed from 7 rows'
Indonesian (morning_04/06/13, evening_04/06/13, distress_05; morning_04/evening_04 and
distress_05 showed them in the main translation). `build_content.strip_markers` does it, used by
`parse_pdf.py`; the build now fails on any control character.

#96 (31 Oct): morning_13 / evening_13 drop the trailing أَوْ, the "or" that
introduced the book's note "(or once, when lazy)"; the clip ends at 11.71 s (the pause after
قَدِيرٌ) instead of 14.07, which ran on into the note. `split_context.py` now drops an
"or" left in front of a dropped note. The owner approved the change; the new clip end comes
from the pauses, not from listening, so it is in the listening review's next round.

In 1.9.0 with #96, #97 above: #94 Memorise Listen/Build in the focus
layout; practising missed words clears the hint level and always shows the reveal button; the
focus layout's Back/Next row no longer breaks at 200% text (it also broke on the dua page in
1.8.0).


1.8.0 (versionCode 42, released 31 Oct, https://github.com/hystericmoon/muslimdaily/releases/tag/v1.8.0): #89 Memorise Cek marks missed
words (suggested rating, practise only those); #90 dua layouts A/B/C (`PhraseLayout`); #91 the
build drops `(( ))` before bracketed notes (8 rows, content_version 30); #92 phrase fills
(`PhraseFill`, hide while playing) and the Aa reading sheet on the dua page (`ReadingSheet`,
shared with Display settings).

1.7.0 (versionCode 41, released 30 Oct, https://github.com/hystericmoon/muslimdaily/releases/tag/v1.7.0):
#82 Today without a location, onboarding city picker and text size, 200% fixes, audio error
message, search ranking (content DB v6); #83 six Hisnul Muslim rows reduced to the recited
words; #84 reading view (one phrase per line, tap to play from a phrase, muted book notes);
#85 ATF checks in `AccessibilityChecksTest` (add new screens to it); #86 this file; #87 release.

### Release check, 24 Dec

Security: updater, permissions, exported parts, backup restore and release signing read, nothing to fix; 217 libraries checked against OSV, only Guava 33.3.1 (GHSA-xxph-c9ww-hj94, Java deserialization, not used here). Size: 39 MB, 31 of it audio, 3.5 code; little to gain without touching audio. Startup profile: union of a CI run and the old one, which also covers Today with a location. Not measured: scrolling, battery and start time on a real phone.

## Finished work, details (was "In flight")

- **12 Dec 2026 (cloud session_01W2ZFMsFLyhveJYKUstp4CY)**: widget horizon arc #409 merged (owner on the A55: "widget's good"; labels render in Google Sans Flex on the A55 via the system font `google-sans-flex`; 4x2 by day drops the Maghrib arc label, chip row still shows it). #410 merged: Glass lab shows only when `BuildConfig.DEBUG` or the versionName contains "beta" (`ShowGlassLab`, SettingsHomeScreen.kt); on the A55 use the debug APK from the CI `apks` zip for it. Update-check crash on the owner's wife's phone = 1.31.0's "Padding must be non-negative" (`GlassActionButton`), already fixed on main; 1.31.0 users must install 1.32.0 by hand (the in-app check is what crashes).
- **Moved from handover 12 Dec**:
  - Tint is 0.58 by the owner's choice (8 Dec). Card text measured AA at 0.58 over the page and glow in all 15 themes, light and dark (9 Dec; lowest: primary 4.65 on RED light, onSurfaceVariant 5.11 MONOCHROME dark). GlassContrastTest does not cover cards yet: a cheap guard to add. Input fields keep 0.78.
  - Checked on the A55 9 Dec: switch knob after flips (#396) and Methodology fold-out (#395) pass.
- **Small follow-ups (not done)**: Promo media is stale (pre-Wasl UI in all 34 posts); on hold (owner, 4 Dec 2026). LinkedIn post for 1.19 waits for the owner's device screenshots. Prayer-time accuracy closed: `tools/compare_equran.py` (myQuran v2) found all 7 cities within ±1 min of Kemenag, 1-7 Dec 2026, so no kecamatan picker.
- **11 Dec 2026, #403 and smoothness (moved from handover)**:
  - **#403 merged 11 Dec** (`claude/full-glass-cards`): full glass cards ON; each `ListGroup` is ONE glass card (rows 8 dp in, 12 dp corners, selected row a 50% wash, 8 dp top/bottom; `LocalInGroupCard`); the reorderable routine list keeps separate rows. Card glass = tint + lit edge only (owner chose the lighter look B: no page/glow repaint). Card shadows are a cached quarter-size picture (`shadowPicture`), not a blurred clipped path per frame. Switch 24 dp tall, track 124:60, knob 72. Last six round cards now squircles. Diagnostics buttons full width (owner, other session). Dark lit edge `CardEdgeDark`.
  - **Smoothness (A55 Settings, 11 Dec)**: RenderThread issue-draw was the bottleneck (blur and bend cost ~0). Shadows 9.1 -> 7.4 ms; no repaint: janky ~10% -> ~6% at 120 Hz (= card glass off). Rest is the page drawn 3 times (screen, dock and top-bar backdrops). Note: scripted `adb input swipe` often leaves the A55 at 60 Hz, so janky % is not comparable across runs; compare framestats stage times (`IssueDrawCommandsStart`->`SwapBuffers`).

### Masjid art (moved from handover, 23 Dec 2026)

- **Masjid art (owner, Dec)**: shipped in 1.37.0 (#460).
  - Owner's choices: fluted glass; six shapes (nested arch, ogee, eight-point star, arcade, Madinah striped arch, Makkah gate); umbrellas dropped; squarish; smooth light-to-dark gradient; dark mode at the calmer "Softer" strength (the first was too strong). Kaaba and Green Dome left out on purpose, out of respect.
  - Settings > Tampilan > Gambar masjid (owner asked for places, all colours and monochrome): shape; places (Today off by default, Ramadan card and shared images on; welcome screen always); colour (follows the app theme, or any of the 16 seeded themes); light gold or same colour.
  - Drawn in code (`design/.../art/`), no image files; hidden at large font scale (Today, Ramadan card, welcome screen); decorative for TalkBack; backed up by the generic settings export (no `BackupRepository` or database change).
  - Mock-up (private to the owner): https://claude.ai/artifact/4k2G8NowsNgQk54ZnH9PCf. New screenshots 392 to 395; next free number 396.
- Facts that cost time: inside a `Canvas` extension, `matrix`, `width` and `height` mean the canvas's own (the ribs landed beside the arch). A new settings key must also go into `K.fixedNames`, or a restore drops it (`SettingsKnownNamesTest`). A local test run overwrites `drawable-nodpi/widget_preview.png` and `docs/screenshots/69-share-*`: `git restore` them before committing.

### Ramadan 1.34.2 to 1.37.0 (moved from handover, 22 Dec 2026)

- **Ramadan plan: owner chose 1B, 2B, Full (22 Dec)**: https://claude.ai/artifact/XHDVg7z9nwfi2U3TWon8gc. Today reshapes in Ramadan plus a Ramadan page; sourced cards at the right moment plus a library; full month scope. Releases: 1.34.2 by 10 Jan (dates), 1.35.0 by 18 Jan (countdown, missed fasts, Qur'an plan), 1.36.0 by 1 Feb (Ramadan Today, reminders, guide, widget), 1.37.0 by 20 Feb (last ten nights, Eid, Shawwal). Still ask before each release, before content ships, and before merging saved-data changes. Not in scope: full-screen alarm, zakat calculator, imsakiyah poster with a mosque name.
  - **Rules for the build**: calculated dates and countdowns are labelled estimates; ask what the isbat announced, never a personal Eid date; no "forbidden" until it is answered; "Dzahabazh zhama'u" is said after breaking the fast; Qur'an plan is optional help, not a sunnah; zakat al-fitr is food; no imsak; no reward claims of our own.
  - **1.35.0, 1.36.0 and 1.37.0 shipped together as 1.37.0 on 23 Dec** (#452 to #455, content_version 64). What each holds, the grades and what was left out: history, "Ramadan 1.34.2 to 1.37.0".
  - If a publisher objects to the English of `eid_02` (Bulugh al-Maram), blank its `translation_en`. The seven newest texts have no audio.
- **Date fix released in 1.34.2 (#449)**: announced month starts are stored in `hijri_starts` (`HijriConfig`, `domain/prayer/HijriDate.kt`) instead of shifting the calendar. The day after 29 Ramadan is "awaited" until answered.
- **Grades checked (al-Albani)**: `iftar_02` (Ibn Majah 1753, daif) removed with the owner's yes, content_version 61, reason in `WEAK`; its audio `hisn_177.opus` stays unused, like `hisn_098.opus`. The other fasting, new-moon and witr duas pass; the added phrase in `witr_05` (ad-Daraqutni) was not checked independently.
- **1.36.0 merged (#453, not released)**: Ramadan Today (`feature/today/TodayRamadan.kt`), sahur and iftar reminders (settings keys `rem_suhur`, `rem_suhur_minutes`, `rem_iftar`, `rem_iftar_minutes`, in backups), widget iftar countdown, Ramadan timetable route, and the guide: 29 whole hadiths in category `ramadan` (`tools/hadeethenc/import_ramadan.py`; left-out ones with reasons in `EXCLUDED`), one moment card on Today (`domain/ramadan/RamadanMoment.kt`). Needs the owner's yes to release.
- **1.37.0 built, not released**: last ten nights (`domain/ramadan/LastNights.kt`), zakat al-fitr row, Eid card (settled dates only), "Setelah Ramadan" (#454). Then the seven texts the owner approved on 22 Dec (https://claude.ai/artifact/DVnRS2Uk8Hu62GaiRLCLRy), content_version 64: `sunnah_17` to `sunnah_19`, `lastten_01`, `eid_01`, `eid_02`, `shawwal_01`. How and from where: `docs/content-guide.md`, "IslamHouse's books".
- Today shows the Laylat al-Qadr dua all night in the last ten (over the suhur hadith) and the Eid takbir from Maghrib to an hour after sunrise (the prayer's time is unknown to the app).
- The seven texts have no audio. Left out, with reasons: `EXCLUDED` in both HadeethEnc importers. Still without a good Indonesian: 4196, 65512, 66270; not found: the weight of a sha'.
- Bulugh al-Maram (one English sentence, `eid_02`) and Di Bawah Naungan Ramadan are marked all rights reserved by their publishers; IslamHouse hosts both and its reply covers the English on its platforms. If anyone objects, blank `translation_en` of `eid_02`.

### 9 Dec 2026: #402 and #404 (merged, not released)

- **Merged after 1.31.0, NOT released (ship as 1.31.1 or 1.32.0)**: #402: note info button without circle (card's colour); Today dhikr card "Lihat daftar" white glass, main glass button mixes 0.22 primary in light mode (`GlassMainButtonPrimaryMix`); travel mode its own card in the places sheet; Run: dua card runs under the glass bar; occasion page (`EventRoute`) is immersive (no dock) with a floating Lg "Mulai baca" glass button in `GlassBarHost`; dua share image has the Adwam mark + github.io link, share text has "Unduh Adwam: <link>" (`share_download`); crash fix "Padding must be non-negative" (`GlassActionButton` spring below 0); report/diagnostics email start the mailto intent directly (chooser showed "No apps can perform this action"). All seen on the A55; the owner confirmed the update crash is fixed.
- **#404 merged (9 Dec)**: Run screen follows the playing phrase (auto-scroll, owner: OK); 1x speed button is glass tonal; speed menu opens faster (`GlassMenu` OpenSpring 195, CloseSpring 438.6; owner: OK); buttons on the page sample the page background (`glassButtonSurface` falls back to `LocalCardBackdrop`), so settings gear and page buttons look like the "Mulai baca" bar button (owner: OK).
- Emulators on the Mac: `qa_api26_widget` (Android 8), `qa_api31_blur` (Android 12, made 8 Dec), `qa_api37_profile` (Android 17, has TalkBack). `Medium_Phone_API_37.0` overloads the Mac (system watchdog restarts, 8 Dec): avoid.
- **References (7 Dec)**: dinggao.design/library (paid web gallery; licence forbids using its code, feel only) for motion and the dock; liquidglass.onemorethink.dev (React/WebGL2, ideas only) for how each floating component behaves. Neither runs on Android.

### Glass port and 1.30.0 details (moved from handover, 8 Dec 2026)

- Merged: #359 details, #360 chrome (one date card, mark top-left, place chip and gear apart, one-row top bar), #361 soft glow and fine grain background, #362 faster CI (PRs build sideload only; test forks only on CI), #363 dock single label, pill lens, subtle current-card border, stronger glow with per-theme contrast cap, #365 GlassSwitch/GlassCheckbox/GlassSlider, #367 Liquid Glass material (AGSL, Android 13+) + GlassDialog + MIT credit in About + `docs/liquid-glass-port.md`, #368 top bar back/action buttons on the 16dp gutter, #370 GlassMenu 1:1.
- Merged: #369 dock/tabs LiquidLens motion (56dp tabs, 64dp capsule). Its lens once stuck swollen on the A55: a snap from appear()/reset() interrupted the open/close driver's animation and the uncaught interruption ended the driver. Fixed: each open/close runs in its own child coroutine, plus a kick counter. Owner has not yet confirmed the fix on device.
- Last to merge: #364 buttons (sizes, press grow, press light, badge, GlassActionButton droplet/pending/success, GlassButtonGroup) now also carries #366 GlassToast 1:1 + partial input/search/accordion, so both land in one merge.
- **1.30.0 contents (7 Dec)**: plan in `docs/archive/plan-1.30.0.md`. All steps merged: 1-3 (#334-#336), dock #337, Shalat tab #338, quieter Today #339, floating pieces #340, Expressive 8a #342, 8c #343, 8b #345, 8d #346, tab speed #344.
- More merged after the plan (7 Dec): Google Sans Flex font #349 (OFL, file unmodified), CI fix #350, island removed #351 (replaced by the separate app Ufuq; old `island_*` keys dropped on write and skipped on restore), Duas #352, Today bento #353, Prayer tab #354, dock grey-square fix #355 (no ripple on dock slots), squircle corners and glass buttons #356, glass on every remaining button incl. dialogs and tips #357.
- Tab speed cause (fixed in #344): the baseline profile was from 28 Oct and its tab taps looked for text the icon dock no longer has. New profile (emulator `qa_api37_profile`, about 20 min): Shalat slowest frame 150 ms to under 40 ms, Doa 85 to 40-57 ms (Redmi, sideload, speed-profile). Measure with the gfxinfo histogram per tab tap (dock y=2196, x=276/452/628/804). A "What's New" dialog appears on a fresh emulator; the generator does not dismiss it yet.
- Material3 in our BOM is 1.4.0: the Expressive flexible top bars and ButtonGroup are internal or missing. 8a built `ExpressiveTopBar`/`ExpressiveScreen`, `ListGroup`, `ActionButtonGroup` in `design/.../component/` from public parts.

- **Memorize polish, 14-15 Nov (Sonnet)**: "Kata berikutnya" is now "Buka kata" (#205). Check ratings docked in one row, option C (#207, owner chose it
  15 Nov; page https://claude.ai/artifact/FSxKFgGjG6SeKML9KGX3Wt): stacks from 1.15x font, suggested rating filled and named in
  text; Guided already docked its ratings. Rating card drops "Kotak N" (box number is internal; "Hafal" stays when memorized);
  Guided "Belum" subtitle now says when the dua comes back, "Latih sekarang" is the result button (#208). Fresh phone check
  of the Check row and Indonesian labels still to do.
- **Run audio and predictive back, 15 Nov (Opus child session_01W2ZFMuXRfZyDLfuS5TnzLY)**: the Q2C54 concepts page was for the
  dua detail bar (A shipped 1.13.0); Run got its own page https://claude.ai/artifact/C2CocS4eNGcNrR5LS1ZX3C and the owner chose B,
  a collapsible dock (#210; `RepeatToggle`, `SpeedButton`, `PhraseTrack` split out of `PlayerBar`; Memorize's `Dock` and
  `DockToggle` internal). #209: predictive pop = fade through in `AppNavHost` (screens are transparent over one
  `GlassBackdrop`, the shared-axis fades overlapped); restored this file after 98dc8d6 replaced it with the handover.
- **Memorize revamp PRs 1-4** (14 Nov; PR 4 Recall #200: cue card replaced by an underlined "Meaning" link in the top-bar subtitle (FlowRow, 48dp, wraps to its own line at large text), dock line "Hints · N% hidden" / "off" / "missed words only", reveal button "Next word"; Check unchanged; owner chose 1A 2A 3A 4A 5A on the decision page
  https://claude.ai/artifact/3y4w5pvLiG7rvTxnkiDWLK): PR 1 list #196 (Continue card, compact rows sorted due > learning >
  not started > memorized, state in words, remove behind a row menu). PR 2 dock #197: bottom NavigationBar, `Dock` with
  collapsed main action + status and expanded secondary controls (tune controls in Build's, speed in Listen's), Listen only
  in a top-bar overflow, Back closes the dock, open dock caps at 60%; Check has no dock (ratings are its content). PR 3
  A-B #198: phrases as >=48dp rows, `AbSelection` tap logic (first tap From, second To either order, third restarts), From/To
  tags, "Whole dua". Helpers in `MemorizeSessionScreen.kt`: `Dock`, `DockToggle`, `PlayDock`, `buildMore`, `recallDock`,
  `recallMore`. Large text: from 1.3x font the start button and the Recall buttons stack, nav labels use `NavLabel`
  (scaled, shared with the app bar). Shots 160-162 (sheets open). Pitfall: the first CI run on a UI push is red until the
  Screenshots workflow commits its shots; trigger it right after pushing and don't push until it ends.
- **Promo batch 2** (6 Nov, Sonnet, #165-#181; routines #174-#175, four open-slot stills `imgP1`, `imgP2`,
  `imgT1`, `imgD1` from screens 41, 100, 10 in #179; calendar and plan moved from Drive to Notion, #178, #181): English-UI shots 150-164 (`PromoEnglishScreenshotTest`,
  `WidgetScreenshotTest`) and routine shots 170-174 (`PromoRoutineScreenshotTest`, light only via
  `captureLight`); `prep_screens.py` builds `-en` screens and handles light-only entries; scenes
  `stills.html` (carousels C, D, E, images, `imgH`) and `v3-widgets.html` read them for `lang=en`.
  Media: orphan branch `promo-assets`; review page updated each step. Pitfalls found: a worktree's
  own FETCH_HEAD is stale (fetch inside it); the Screenshots workflow commits with a plain `git
  push`; `.scrim` is opaque only to 62% of its height and `fade-b` hides the bottom 250 px of
  stills; a stills `phone()` needs `fx,fy` as the screen point that lands at `cx,cy`; `blank` fills
  with the column median (fails when the object fills the region: use `bridge`); render ~15-25 min
  per video, 2-4 in parallel on 4 cores. The gold completion mark on the run summary is blanked in
  promo shots (no reward look).
- **Promo batch 1** (#163, 5-6 Nov, Opus director with Sonnet agents): `marketing/` render engine
  (HTML scenes, Playwright frames at 60 fps blended to 30 fps by ffmpeg `tmix`), 2 videos x 4
  formats, 8 images, 2 carousels, copy, alt text, calendar. Media on orphan branch `promo-assets`.
  Two fresh-eyes QA passes (images, video frames) found no content blockers; craft fixes applied.
  A 28.6 s 1080x1920 render takes ~38 min with three renders sharing 4 cores.
- **1.12.1** (versionCode 50, #139, merged 3 Nov 07:13 WIB; see Shipped): the owner heard the end of
  the chapter title («يقول») at the start of dress_01 and dress_02 (2 Nov). An intro scan of all
  312 recorded rows (Whisper on each clip's first 8 s, words heard before one of the dua's first
  four words; script kept only in the session's scratchpad: re-create from this description)
  found three more: grave_03, travel_10, distress_01, and travel_01 (below). All five re-cut by `recut_audio.py start`
  (rows in `tools/align/start_fixes.csv`), re-checked by `verify_audio.py`: all start on the
  dua (dress_02 phrase 1 "check" is Whisper fusing «أنت كسوتنيه»). Only `audio_range` and the
  first segment changed. The 1 Nov check missed them because a single extra word passed its
  "more than one word" rule. Flags that were not intros: misheard first words (ruku_03,
  morning_10/evening_10, children_02, quran_18/21/23 «وقر» for «وقل») and rows whose text is
  itself the book's instruction (night_03, waswas_01, waswas_06, sleep_12). PR #139; the owner
  approved the merge and the release (2 Nov, Jakarta 3 Nov).
- **travel_01** (owner chose B, 2 Nov, decision page https://claude.ai/artifact/Xo4WGqb1JzSdxZPe2Gm9nH):
  phrase 1 (2.27-6.87) played only the title «دعاء الركوب … أقول»; phrase 2 (6.87-11.97) held
  «بسم الله والحمد لله» with no pause quiet enough to cut between them (noisy track; Whisper's
  whole-file words for hisn_206 miss the opening). New `recut_audio.py` mode `join` (row in
  `start_fixes.csv`): the two phrases are one, playing 6.87-11.97; the clip starts at 6.87. Text
  unchanged (one "|" removed). verify_audio: all 11 phrases ok. In 1.12.1.
- **1.11.0** (versionCode 48, PR #133, owner's choice B on 2 Nov, decision page
  https://claude.ai/artifact/1SzPRAj9bpBXBfP45f3Na4): istiftah_05's recording leaves out two of
  the book's bracketed lines («وَمَا أَنْتَ أَعْلَمُ بِهِ مِنِّي», and the closing «وَلاَ حَوْلَ وَلاَ قُوَّةَ
  إِلاَّ بِاللَّهِ»: the file ends on «أنت»). The text is unchanged; those phrases have segment `-`
  (`null` in duas.json) and show muted with a dotted underline, a note under the Arabic, TalkBack
  "Not in the recording"; never highlighted or played; Memorise chunks and A–B loops skip them.
  Pipeline: `recut_audio.py start`, mode `unheard` (row in `tools/align/start_fixes.csv`).
  App: `Phrase.unheard`, `Dua.isSegmented`. Screenshot 144. Owner kept the display as is (no
  extra label, no lighter grey); note that the book's bracketed lines are already muted by
  `withBookNotes`, so the dotted underline is what tells unheard lines apart.

- **haho-design 0.2.0** (1 Nov, shipped in 1.10.2): pin bumped from 0.1.0. The six
  `OutlinedTextField`s (search, location, routine name/notes, memorize picker, dua note) are now
  the library's `HahoTextField` (16dp corners instead of Material's 4dp), so their screenshots were
  re-recorded. `DockedBar` content now clears side insets (landscape only). New library parts Adwam
  could use later: `HahoOptionChip`, `HahoSegmentTrack`, `CenterZeroSlider`, `HahoTopBar`,
  `GlassOutlinedIconButton`, `HahoTheme.status`, `OpenSourceNoticesDialog` (see haho-design
  README).
- **Content cleanup** (#113, shipped in 1.10.0): every row only what the reader says. Tools:
  `tools/clean_entries.py` (every text decision, with reasons; re-run only on a fresh main CSV,
  it is not idempotent on its own output) and `tools/align_audio.py` (wav2vec2 Arabic forced
  alignment; timings in `tools/align/word_timings.json`; the `timings` step needs a venv with
  torch, see its docstring; ~5 s a row on CPU). Review page (record):
  https://claude.ai/artifact/2Pm8Bu3GsYdhqG4YNWUZd1. It replaced the listening review
  (GzK5…). Left as they were: tasbih_09 (a #83 cut joining two runs, so no clip); 16 rows the
  aligner was unsure of keep their old audio; 87 rows that had phrases keep them.
  Update 1 Nov (PR #128, branch `claude/hadith-numbers-islamweb`): tasbih_09 has two phrases
  and the app skips the narration between them (`Dua.playableParts` in `AudioEngine`).
  **Full Whisper check of all 314 rows** (`tools/verify_audio.py`, results in
  `build/align/verify.csv`, ~2.5 h): 88 rows flagged; about 30 were real mis-cuts from the
  hisnmuslim.com recordings: the clip started on the reciter's chapter title ("دعاء ... يقول"),
  every phrase played one segment late (morning_06/evening_06, fear_06, tilawah_01,
  leave_home_01, night_01, after_salah_01 …), or a count note was read at the end ("ثلاث مرات",
  morning_02/09, evening_02/09, salam_03, witr_04). The rest were Whisper mishearing.
  `tools/recut_audio.py` re-timed **73 rows** from Whisper's word times (stored in
  `tools/align/whisper_words.json`) and the loudness; every one was re-checked by Whisper and
  passes or shows only mishearing inside the right cut. Eight more had only a wrong clip start
(on the title; iftar_01 started after its first word, cutting it off): fixed by
`recut_audio.py start` from `tools/align/start_fixes.csv` and re-checked. After 1.10.2 (branch
`claude/audio-last-three`): waswas_05 re-cut from after its title (mode `full`) and wake_04's
break moved after "وبئس المهاد" (mode `break`), both in `start_fixes.csv`. istiftah_05's cuts are
right (Whisper's segment check drops its repeated lines; the full-file transcript has them all);
but **the recording does not say "وَمَا أَنْتَ أَعْلَمُ بِهِ مِنِّي"** (nothing between "أعلنت" 83.5 s and
"أنت المقدم" 85.5 s): the text shows words the audio lacks. Owner's call; the text is not edited
by hand. Resolved in 1.11.0 (above).
quran_16/18, dress_04, travel_01, sujud_03 are fine
  (Whisper mishearing). Whisper invents text on short or silent clips ("اشتركوا في القناة",
  "ترجمة نانسي قنقر", a word repeated over the silence): read such a flag as a mishearing.
- **1.10.2** (versionCode 46, PR #128, owner approved the merge and release on 1 Nov): #128 and #122.
- **Da'if grades found by #102**: the owner chose B (31 Oct, decision page
  https://claude.ai/artifact/JV9nAhPh1S4QmUJ5AegmLN): the five rows (between_sujud_02,
  leave_home_02, sleep_12, illness_05, illness_06) stay on al-Albani's grade and the Sources
  sheet lists Darussalam's grade per chain under "Penilaian lain". Done by
  `tools/alt_gradings.py` (copies from `tools/hadith_numbers_sunnah.csv`, refuses anything not
  in it), content_version 35, merged in #104, shipped in 1.10.0.
- **Plan B for Play** (open work 1): #118 merged 1 Nov with option A (owner's choice): the 5
  English-only Hisn rows are left out of the Play build. #124 (1 Nov): the release workflow
  builds the AAB (artifact `play-bundle`, unsigned until the `PLAY_UPLOAD_*` secrets exist, see
  `docs/release.md`); screenshot `143-play-hisn-english`; the old What's New Hisn-English items
  can't show in the Play build, so they stay. Checked locally: the AAB's `content/duas.json` is
  byte-identical to `content/play/duas.json`. See `docs/play-store.md`, "Plan B".
- **Play build = GitHub content** (owner chose A, 3 Nov, decision page
  https://claude.ai/artifact/4QQtVz85R8KrGWNZHBU4XM; branch `claude/play-same-content`): Plan B's
  separate copy removed (`content/play/`, `ContentAssetsTask.duasFile`, `src/release` strings,
  screenshot 143, `play_duas`). Play gets the hisnmuslim.com English and the 5 rows back. Nothing
  ships to users (Play on hold); no version bump. `docs/play-store.md`, "Content".
- **1.12.4** (versionCode 53, #147, released 3 Nov 13:16 WIB; owner: "do all the Opus
  work", 3 Nov): IslamHouse's own Indonesian Hisn PDF
  (https://d1.islamhouse.com/data/id/ih_books/single/id_hisn_almuslim.pdf, 156 pp., «Kumpulan Doa
  dalam Alquran & Hadits», terj. Mahrus Ali, koreksi Abdullah Khaidhir, Fir'adi Nasruddin, Erwandi
  Tarmizi; Maktab Dakwah dan Bimbingan Jaliyat Rabwah 1430/2010) is the edition hisnmuslim.com/i/id
  shows, with its title page. Found via web search; the old islamhouse.com/39092 page is 404 and
  dev.islamiccontent.org's IslamHouse API (api3.islamhouse.com/v3) was not called (the auto-mode
  classifier refused a call with the key from IslamHouse's SDK). It gives eating_09 Indonesian
  (entry 179, «Ya Allah! Berilah kami berkah padanya dan tambahkanlah kepada kami (berkah)
  darinya», matches «بارك لنا فيه وزدنا منه») and names eating_08's translator. Source kind renamed
  `hisnmuslim:<no>` → `islamhouse:<no>` (snapshot `content/source/import/islamhouse_hisn_id.json`
  with the PDF's sha256, by `tools/hisnul_muslim/fetch_islamhouse_id.py 69:178 69:179`); the
  reference note now names translator, publisher and edition. tasbih_03 (256), tasbih_06 (259),
  salam_04 (227) give only a Latin reading in it too: still English only. content_version 54.
  Same PR: `tools/check_sources.py` (see open work 0).
- **1.12.3** (versionCode 52, #144, released 3 Nov 11:51 WIB; owner chose A on 3 Nov):
  eating_08's Indonesian «Dengan menyebut nama Allah, pada awalnya dan akhirnya.» cut verbatim
  from hisnmuslim.com/i/id/69 (entry 178). New source kind `translation_id_from = hisnmuslim:<no>`
  (must be the row's own "Hisnul Muslim no. N", cut verbatim from the snapshot
  `content/source/import/hisnmuslim_id.json`, written by `tools/hisnul_muslim/fetch_indonesian.py
  <chapter>`). The build appends "Terjemah doa: hisnmuslim.com (IslamHouse.com), tanpa nama
  penerjemah." to the reference (shown in the Sources sheet) and leaves the row out of the Play
  build like the hisnmuslim.com English. Methodology text (About) names it (screenshot 46
  re-recorded). content_version 53.
- **English-only Hisn rows** (eating_08 until 1.12.3, eating_09 until 1.12.4; left: tasbih_03, tasbih_06, salam_04): the owner
  asked (1 Nov) to find their Indonesian online. Nothing importable: HadeethEnc 5507
  (tasbih_03) has the two phrases in the other order, 4201 (tasbih_06) leaves out "Yang Maha
  Agung", 65997 / 66011 / 65345 (eating_08, eating_09, salam_04; 65345 is a different wording)
  are Arabic only so far. IslamHouse's Indonesian Hisn page (39092) is gone (404). Re-check
  HadeethEnc later, or import another licensed Indonesian edition if the owner supplies one.
- **Mac session** "Sunnah.com hadith lookups" (session_01W2ZFMuts1anPa7PAqpiUjD, on the
  owner's Mac via `claude remote-control`): did #102, the widget pass the evening of 31 Oct
  (results in `docs/archive/device-qa-1.9.0.md`; issues #106, #107) and #116. Stopped 1 Nov. TalkBack was
  skipped at the owner's word (31 Oct). It can message cloud sessions; cloud sessions can't
  message it (the platform refuses cloud-to-Mac messages without a trust grant).
- **Hadith numbers**: 42 of the 58 empty rows filled (#99 dataset, #102 sunnah.com), 10 more on
  1 Nov from the islamweb.net library (`tools/hadith_numbers_islamweb.csv`, URL per row; it
  answers cloud sessions, sunnah.com and dorar.net don't): al-Hakim (morning_10, evening_10,
  night_01, travel_03, funeral_06), an-Nasa'i al-Kubra (wudu_04, manners_04), al-Baihaqi
  (witr_03), Ahmad 19109 (protection_02, plural wording), Abu Dawud 466 (enter_masjid_01, the
  a'udzu sentence). 5 without a first-source number (7 before morning_19/evening_19 left out): ruku_01, sujud_01, tashahhud_13 (no single hadith, #102),
  morning_19/evening_19 (left out in 1.12.0 as weak), travel_12/13 (Ibn as-Sunni not on islamweb; their second source,
  al-Hakim 1883, is filled since 1.10.2 via `slot` 2 in the islamweb CSV). al-Mu'jam al-Kabir's
  section for the companion runs ~7000 pages with no search; a crawl that size was refused. islamweb book ids: Mustadrak 74, Musnad Ahmad 6, Baihaqi al-Kubra 71,
  Nasa'i al-Kubra 406 (its 'Amal al-Yawm is content ids 10054-11232), Tabarani Kabir 84, Awsat
  85, Saghir 86. Pages: `/ar/library/content/<book>/<id>/`; chapter id ranges are the
  `data-idfrom`/`data-idto` attributes of `index.php?page=bookcontents&bk_no=<book>`. The
  auto-mode classifier refused one bulk crawl of ~9000 pages; fetch a chapter at a time.
- This session (3 Nov, after a clear, Opus): session_01W2ZFMu64SGUJb7ZB37ryAj again: 1.12.3
  (#144), #145, Play = GitHub content (#146), 1.12.4 + check_sources (#147). Next: Sonnet.
- Before it: the same session id (1.12.1 released; #140, #141 Opus/Sonnet rule; 1.12.2 = #142;
  eating_08 decision page).
- Before it: session_01W2ZFMtXqwh55Bi2zuR56rM (#138 setup script; 1.12.1 = #139).
- Before that: session_01W2ZFMtK31PRVNJYbAMjRnn (closed #127; #135; 1.12.0 = #136).
- Before that: session_01W2ZFMtjcNVqpoYdcT8Jicx (#132, #133 = 1.11.0). Before it:
  session_01W2ZFMuv8AfZt8voGDUM455 (#128 = 1.10.2, #129 merged). Before it:
  session_01W2ZFMscuG3LNhNF4PPQ8Gn (#124). Before it: session_01W2ZFMtyVHfVpmCd9Vz2uc7 (1.10.1, #118, #122).
- Branch deletes: the cloud git proxy refuses `git push --delete`; the owner can turn on
  "Automatically delete head branches" in the repo settings.

## Closed open-work items

0. **Done (3 Nov, Sonnet, #150, released in 1.12.5): IslamHouse credits.** About's licence list now has "Audio:
   Hamad ad-Duraihim" ("Sumber: IslamHouse.com …") and "Teks: Hisnul Muslim" (Arabic and English
   from hisnmuslim.com, no translator named; Indonesian of the two eating duas: Mahrus Ali; source
   IslamHouse.com). `methodology_*` and content untouched. Screenshot 47 re-recorded by the
   Screenshots workflow. Shipped as 1.12.5 (#152). Also done: `tools/check_sources.py` (1.12.4;
   release gate in `docs/release.md`), Play content (#146). Open follow-up: none.
2. Done in 1.12.0 (accent-coloured ،). Decided
   31 Oct: no ۝ in non-Qur'anic duas (the owner checked: sunnah.com and dorar.net don't use it);
   the text keeps the book's punctuation.
3. Done in 1.10.0 (#113), 1 Nov (#128: tasbih_09; full Whisper check; 83 rows re-timed) and
   1.11.0 (#133: istiftah_05). Nothing left from the audio check.
6. Empty `source_1_no`: 5 rows left (see In flight). Closed 3 Nov: ruku_01, sujud_01,
   tashahhud_13 have no single hadith (#102); travel_12/13 cite Ibn as-Sunni, not reachable from
   cloud sessions. Reopen only if the owner can look them up on the Mac. sunnah.com and dorar.net answer 403 to
   cloud sessions (also through the web-fetch tool); islamweb.net answers.
7. Widget pass for 1.9.0 done (31 Oct, `docs/archive/device-qa-1.9.0.md`). Left: 5.4c (lock-screen
   widget: the Redmi's PixelOS has none, so it needs a real Pixel), 5.4's legacy-widget half, and a third-party
   launcher. All three can run on emulators on the Mac (an Android 16 QPR2+ Pixel image for
   5.4c; install 1.5.0, place the old widget, upgrade, for 5.4; Lawnchair from its GitHub
   releases for a third-party launcher), told to the owner 31 Oct. TalkBack T1–T12: skipped
   by the owner (31 Oct); a later pass belongs on `qa_api37_profile`.
   Filed from it: #106 (fixed by #109) and #107 (fixed by #112: the old receiver is disabled
   below Android 12, owner's choice); both shipped in 1.10.0. #112 verified on Android 8 (one
   picker entry, the placed widget kept working). #116 (found on `qa_api26_widget`) merged
   1 Nov. Cloud sessions can't do it: the container has no /dev/kvm (no emulator) and
   `list_computer_folders` is empty until the owner runs `claude remote-control` in the clone
   on the Mac; then a cloud session can attach it with `request_computer_folder` (checked 1 Nov).
   What the owner's Redmi can still cover (told to the owner 1 Nov): 5.1 on a third-party
   launcher (install Lawnchair). Not 5.4's legacy half (placing the old widget needs an older
   build installed over 1.10.x, i.e. a downgrade that wipes app data: emulator only) and not
   5.4c (no lock-screen widgets on its PixelOS: a Pixel or a Pixel emulator image).
8. Merged branches: `claude/handover-docs-ntkjix` is deleted (owner, 3 Nov), but ~50 other merged
   `claude/*` branches are still on origin (checked 3 Nov), so auto-delete of head branches looks
   off. Earlier note: only `claude/handover-docs-ntkjix` was left. The owner said go ahead
   (31 Oct), but the cloud git proxy refuses `git push --delete`; suggested to the owner:
   turn on "Automatically delete head branches" in the repo settings and delete the leftover
   once by hand.

## Decided earlier

- **Left out on purpose (moved from handover, 12 Dec)**: Maulid, Isra Mi'raj and Nisfu Sya'ban in Islamic dates are a firm NO (owner, 4 Dec 2026: not sahih), not an open question; Travel mode is now inside the place chip (owner chose option B, 4 Dec; shipped in 1.29.0), no separate chip; no silencer unit test (needs the Android DND manager).
- **Lean/secure pass (12 Dec, owner)**: minSdk stays 26; no audio shrink; glass may fall back on slow phones; TalkBack low priority. Glass not 1:1 by platform: Android 12 blurs but never bends; 8-11 solid.

Decided 31 Oct (1.10.0): listening review, virtue hadiths (reading cards), evening wording
(footnote), source errors (fixed from the book's own data; HadeethEnc 5491/6163 were never
imported), microphone in Memorise (no), #107 (disable the old widget).

- **IslamHouse licence**: request sent 23 Oct (`docs/islamhouse-licence-request.md`); answered,
  see "IslamHouse licence reply" above.
  IslamHouse publishes no email address (only the 500-character contact form). Owner's choice
  (31 Oct): plan B, a Play build without the hisnmuslim.com English; see `docs/play-store.md`,
  "Plan B". Merged in #118 (option A, 1 Nov); the rest is open work item 1.
- **Cloud environment**: decided (owner, 3 Nov): stay on Default. Each session attaches
  haho-design (`add_repo`) and runs `tools/cloud_setup.sh` (~2 min). The public docs show no
  Repositories field on any environment.
- **Oppo user's widget feedback** via Diagnostics (shipped in 1.5.0): no reply recorded.


## Facts that cost time to find

- **Cloud disk full (18 Nov)**: `df` showed 100% and tests failed with "No space left on device", then Gradle said "Unknown type of test metadata" (corrupt test results). Fix: `rm -rf /root/.gradle/caches/build-cache-1` (18 GB, regenerable), then `rm -rf app/build/test-results app/build/reports/tests app/build/tmp/test*` and rerun.
- **CI "classMethod FAILED" on every screenshot test (18 Nov)**: `MavenArtifactFetcher` IOException, Robolectric could not download its Android jar on the runner. Not the diff; the next run was green. A first CI run on a PR that adds a screenshot fails on the missing image until the Screenshots workflow commits it.
- **Cloud tools (18 Nov)**: the GitHub MCP tools can disconnect and reconnect mid-session; reload with ToolSearch `select:mcp__github__pull_request_read,...`. A session can hold only 10 webhook watches, so later artifacts are not watched: reply in chat instead of commenting on them. Artifacts are private to the owner and the scratchpad is lost on clear, so decisions go in `docs/`.
- **Island on a real phone (18 Nov)**: overlay windows need `FLAG_HARDWARE_ACCELERATED` or Compose draws in software and stutters; animating a `WRAP_CONTENT` overlay's size resizes the window every frame (use `snap()` and layer transforms); the two sides of the pill must have equal width or the gap is not at the camera.

- Merging many PRs in a row (16 Nov, audit): (1) Main broke once: #253 used `ic_tune`, which R15 had removed after #253 branched;
  green CI on a stale base proves nothing. Merge `origin/main` into each branch and compile (`:app:compileDebugKotlin
  :app:compileDebugUnitTestKotlin`, about 1 min) before pushing; it caught `ic_tune` (S7), a `TextOverflow` import dropped by an
  auto-merge (R11) and two `border =` arguments on the travel chip (R14 + T6). (2) PNG conflicts: take either side, push, and only
  then dispatch Screenshots (a run queued before the push records on the old head). A red pre-record head is screenshot tests only;
  check the failing test names. (3) Main's Android run is cancelled by the next push, so after a burst only the last merge's run
  counts. (4) `update_pull_request_branch` fails on PNG conflicts: merge locally. (5) The widget scale is deliberately the mono
  label; a semibold label (google-sans-flex) is taller and cut the footer by 2 dp (`WidgetFitTest`), hence `widget_text_mono_bold`.
  Card's `fixed` height budget and the scale share `ScaleNameSp`/`ScaleTimeSp`; change them together.
- D10 (16 Nov, #272): (1) `git add -A` after a local `testDebugUnitTest` also stages `app/src/main/res/drawable-nodpi/widget_preview.png`
  (`WidgetScreenshotTest` rewrites it with local fonts); check `git status` and restore it from main before committing. (2) A fixture whose
  active phrase is the one being fixed hides the fix: shot 140 showed no change until the active phrase moved to 0. (3) Surface-scale
  pairs in light are about 1.1:1 on the glass card, so a fill alone never passes 1.4.11; pair it with an `outline` edge.
- Audit fixes, session 2 (15 Nov night): (1) A text clamp that re-measures in `onTextLayout` (state change, second pass) renders
  its first pass on CI: the M10 shots 61/66 showed the framework's mid-word ellipsis while a local run showed the clamp. `ArabicText`
  now measures with a `TextMeasurer` inside `BoxWithConstraints`, so frame one is final. A layout-callback fix needs a CI shot
  check, not just a local one. (2) Two open PRs that both re-record the same shots (M7 and T2: Ramadan and Isbat 200%) conflict on
  the PNGs; merge main into the branch, take either side of the PNGs, re-run the Screenshots workflow. Keep one PR at a time per
  screen group. (3) The clone's local `main` is the 31 Oct state (old CLAUDE.md, no `docs/history.md`): never `git checkout main`;
  use `git checkout -b <branch> origin/main` or `git checkout --detach origin/main`. (4) Loose ends from the audit: the routine
  editor hint still says "drag the handle" (R10 copy pass); `WidgetFitTest` height check on 56/76 dp cells flags names and clock at
  large fonts (outside M6); the Qibla compass tip (`AppGold`, QiblaScreen.kt:267) draws raw gold on the dial, not in the audit.
- Audit fixes (15 Nov): the Screenshots workflow commits the new shots as a bot, then dispatches the Android workflow on that
  commit. The `pull_request` run on the bot's commit shows `action_required` (GitHub holds bot-pushed runs), so the PR reads
  `unstable`; CI is green when the dispatched Android run passes on the final head. Don't push to the branch while the record job
  runs (the bot's push would be rejected). A pre-record head always fails the screenshot comparison; that is expected.
- Widget PNGs (`docs/screenshots/80-widget-*` and the other widget shots) are plain files written by `WidgetScreenshotTest`, not
  Roborazzi: the Screenshots workflow doesn't record them and CI doesn't compare them, so they drift (80-widget-4x3 shows no footer
  although the code draws one). `WidgetFitTest` is the guard; since M6 (#223) it also checks the footer lines fit their view's height.
  The same height check on every text flags 56/76 dp cells at large fonts (prayer names, clock): not fixed.
- Text-layout tests under Robolectric need `@GraphicsMode(NATIVE)`, or text never wraps and every layout looks one line high.
- Promo (5 Nov): CI screenshots use the font-test string "هٰذَا نَصٌّ تَجْرِيبِيٌّ..." (reads "this is test
  text"), not a dua; `marketing/tools/prep_screens.py` turns it into empty boxes. The Google Drive
  connector takes file content inline only, so multi-MB media can't go to Drive from a session.
  Notion: settings show all tools "Always", but only setup/meeting/sidebar tools reached sessions.
- Content (main after 1.7.0): 323 rows; 87 with phrase breaks; 17 without audio
  (sunnah_01–16, funeral_01); 52 with a grade; rows without Latin are mostly the ones whose
  `arabic` still carries unvowelled narration (صلى الله عليه وسلم) or basmalah.
- The English "( 1 )" / "[Soorah …]" are mostly verse numbers and surah headings in the Qur'an
  translations: information, not junk.
- sunnah.com, api.sunnah.com and dorar.net return 403 from cloud sessions (checked 31 Oct);
  hadeethenc.com and cdn.jsdelivr.net (fawazahmed0/hadith-api, Arabic of the six books with
  numbers and Al-Albani grades, public domain) answer 200.
- Screenshots workflow race: it commits to the branch it checked out, so a push to the branch
  while it runs makes its push fail. Push first, then start it (or cancel and restart it).
- Phrase rendering is all in `feature/duas/components/HighlightedArabic.kt` (`PhraseLines`:
  column, flow, focus; fills and the gold active phrase). Reading settings composables are in
  `feature/settings/ReadingSettings.kt`, used by both Display settings and the dua page sheet.
- Connecting the owner's Mac: the desktop-app path "Settings → Claude Code → Remote Control"
  does not exist in the owner's app (31 Oct); `claude remote-control` in a terminal in the
  clone is the way.
- `split_context.py` proposals are often wrong (it only drops the narrator); check every row.
  Values are cut from the source between anchors, never typed: see #83's approach.
- islamweb: Majma' az-Zawa'id is book 87, Fayd al-Qadir 304. Library search: POST
  `https://www.islamweb.net/ar/SearchEngine/explibtab.php` with `bookid=-1&collection=4&txt=…&R1=1&R2=0`
  (capped ranked list: a miss proves nothing). Page of a printed volume:
  `pageno_redirect.php?part=<vol>&bk_no=<book>&pageno=<page>`.
- hisnmuslim.com's API gives entry 153's audio as `audio/ar/.mp3` (no number; 3 Nov); the
  file is at `audio/ar/153.mp3` like every other. Check a missing recording there before
  concluding the site has none.
- hisnmuslim.com has Indonesian as HTML only (`/i/id/<chapter>`); its API has ar and en.
- Empty occasions (entering_home, drinking) are already hidden in the library.
- HadeethEnc (#81, from the fitrahive/dua-dhikr analysis): its grades name no grader, 4 entries
  have no hadith numbers; 8 candidates were left out (e.g. no. 2932 is an instruction).
- Routine recall: a correct recital that is not due leaves the schedule alone, so daily adhkar
  don't climb a box every day (#79).

## Devices

- The owner's phone: Redmi Note 10 Pro on PixelOS 17 (AOSP, not MIUI); runs the 1.9.0 debug
  build with exact alarms allowed (1 Nov). It has no lock-screen widgets (no switch under Lock
  screen, no hub mode under Screen saver, SystemUI's widget editor isn't exported), so 5.4c
  needs a real Pixel. Device QA needs a desktop
  or Remote Control session on the owner's MacBook (cloud sessions can't reach USB adb).
- Xiaomi battery manager / launcher and Samsung font checks need stock phones; Android 8–11
  checks (5.4b) need an emulator.
- Emulators on the Mac: set both `ANDROID_HOME` and `ANDROID_SDK_ROOT` to
  `~/Library/Android/sdk` (the Homebrew SDK has no system images). `qa_api26_widget` is
  Android 8; `adb root`, `settings put global auto_time 0` and `date MMDDhhmmYYYY.ss` set its
  clock to just before a prayer (put `auto_time` back to 1 after). Never clear data or run
  connected tests on the owner's phone.
- On the Mac: `handoff.md` in the local clone is git-excluded, and an older handover is in
  `~/Library/Application Support/Claude/side-session-notes/`; this file supersedes both.

## Sessions (archive)

- Last session: cloud, 18 to 24 Dec (session_01W2ZFMsFLyhveJYKUstp4CY): releases 1.34.2, 1.37.0, 1.38.0, 1.39.0, 1.40.0, 1.41.0, 1.42.0 and 1.42.1, #449 to #495, the promo film, the masjid art, the widgets, the 3D website plan. Before: cloud, 18 Dec: #436-#442 and release 1.34.1;  local Mac, 17-18 Dec, #423-#434 and 1.34.0. Older: history, "Sessions (archive)".

- Local Mac session 17-18 Dec (Opus): #423-#434, 1.34.0. Local folders deleted after; audit CSVs in `docs/dua-audit-2026-12/`.
- Last session: local Mac, 11 Dec afternoon: #403 measured and finished (one-card groups, cached shadows, look B, smaller switch, squircles), merged; reading bar started. Before: local_e90ddfde-7fb6-4ef0-9920-99d1f20249af (local Mac, 10-11 Dec): dark mode edge fix, no-clip card glass (Settings 16 to ~10%). Before: local_e90ddfde-7fb6-4ef0-9920-99d1f20249af (local Mac, 10 Dec): #403 smoothness measured and full glass cards made faster (46% to 9% janky), travel buttons stacked. Before: session_01W2ZFMsFLyhveJYKUstp4CY (cloud, 9 Dec night): #404 merged, #403 owner notes, softer outline. Before: local Mac, 9 Dec evening: A55 glass round #402, full glass cards PR. Before: local Mac, 9 Dec: glass gaps closed, PRs #390-#401, 1.31.0 shipped. Before: local Mac, 8 Dec evening: What's New on #348, audit, Android 12 check. Before: local_e90ddfde-7fb6-4ef0-9920-99d1f20249af (local Mac, 7-8 Dec): 1.30.0 polish, PRs #372-#379. Before: session_01W2ZFMsFLyhveJYKUstp4CY (5 Nov-7 Dec): 1.14.0 to 1.29.0 (PRs #314-#331). Older ids: history, "Sessions (archive)".

- session_01W2ZFMsFLyhveJYKUstp4CY (5 Nov-7 Dec, Sonnet then Opus): 1.14.0 to 1.29.0, the `:design` detach, the UX audit, the Wasl prototype, palettes and overhaul (PRs #314-#331). Overnight run lost ~3 h (01:10-04:30 WIB, 4 Dec) to a usage limit. Ended with the Salat-tab/colour decision and the Material 3 + dinggao-feel idea open (handover).

- session_01W2ZFMsFLyhveJYKUstp4CY (5-24 Nov, Sonnet; last: 1.25.0, then the `:design` detach #309 and the UX audit): Memorize revamp, 1.14.0 to 1.17.0, audit fixes #216-#272, widget text mode #276, Memorize review fixes #278, s3 review #282-#284 (child Opus sessions archived: Guided #202, #209, #210); 1.18.0 to 1.20.0, the island #295-#298; decision pages for prayer-time accuracy, island, free features, motion and the third accent (saved in `docs/archive/roadmap-2026-11.md`, `docs/accent.md`, `.claude/skills/motion/`). session_01W2ZFMu64SGUJb7ZB37ryAj (3-6 Nov): promo batch 1.
  owner says they're clearing: update this file, merge it, then reply "Safe to clear" with the
  next model, a one-line reason and the prompt ("Continue from docs/handover.md." + task).

- Standing instruction from the owner (31 Oct): work on Adwam only. Don't read, archive or
  change sessions, repos or artifacts of other projects; the archiving notes below were
  one-off requests.
- 31 Oct (after #94): the owner asked to archive the other sessions. Archived Inverse
  Construction S3, Whittle S3, Drive Folder Sync S2, Speed Meter S2 and Smol; kept F052 Harbour
  (Crust, working) and OpenRef S3 (a long re-take job). Their open items are in the doc
  https://claude.ai/artifact/TnBH5bNS1iAFZNm1BtQHSP ("Pending across projects").
- 31 Oct: the owner asked for idle sessions in other projects to be archived. Archived the
  ones a later session in the same project had replaced (cRust 1.2, OpenRef S1/S2, Whittle
  S1/S2, Drive Folder Sync S1, Speed Meter S1, Inverse Construction S1/S2) and two stale
  one-offs (skills setup, installed skills list). Kept the latest session of each project.

## Cloud setup, details

- 24 Nov: haho-design is no longer a dependency (`:design` module). Ignore every haho-design step below: no `add_repo`, no `~/.m2` check, no `publishToMavenLocal`. `tools/cloud_setup.sh` now installs only the Android SDK and the Gradle mirror.
- `tools/cloud_setup.sh` is the environment's whole setup script (Android SDK 37, Maven Central
  mirror for Gradle, haho-design at the version `gradle/libs.versions.toml` pins, published to
  `~/.m2`). 2 Nov: it is the Default environment's script plus the pinned haho-design version (Default's
  copy still pins 0.1.0 unless the owner pasted the new one). The **Default environment has no Repositories section**,
  so its script can't clone the private haho-design (its step fails quietly). The public docs
  (code.claude.com/docs/en/cloud-environments) list no Repositories field for any environment. A session's own repo list
  (side panel) is not the environment's: a repo attached with `add_repo` shows there too.
  Check at start: `ls ~/.m2/repository/id/haho/haho-design/`. If the version is missing:
  `add_repo hystericmoon/haho-design`, then `bash tools/cloud_setup.sh` (safe to re-run).
  `create_session` takes one repo and inherits the caller's environment.
- `export ANDROID_HOME=/opt/android-sdk`; the first Gradle build takes several minutes.
- Maven Central and sunnah.com may refuse direct `curl` (429 / 403); Gradle resolves fine.
- Whisper with transformers 5 loads in float16 by default: ~6x slower on CPU (72 s against 12 s
  for a 10 s clip); both tools now pass `dtype=torch.float32`. `recut_audio.py words` ran out of
  memory (16 GB) on quran_13 (30 s, word timestamps); mode `end` reads the loudness from the file
  instead. `recut_audio.py start` re-runs every fix in the file and travel_01's `join` joins
  again on a second run: always `apply --id <new rows>` and check the CSV diff.
- Run the content tests from `tools/` (`cd tools && python3 -m unittest discover -s .`); from the
  repo root `python3 -m unittest tools.test_x` fails to import.
- Whisper venv for `verify_audio.py` / `recut_audio.py` (not in the setup script: ~2 GB):
  `python3 -m venv /tmp/wvenv && /tmp/wvenv/bin/pip install --index-url
  https://download.pytorch.org/whl/cpu torch && /tmp/wvenv/bin/pip install transformers numpy`.
