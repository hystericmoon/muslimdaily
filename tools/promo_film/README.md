# Promo film

Source of the 99.5 s Adwam film (Dec 2026): vertical 1080x1920, widescreen 1920x1080 and square
1080x1080 (`#s`), 60 fps, Indonesian; English is the same timeline with `-en`. The finished MP4s are in `films/` on the `promo-assets` branch (public, never merged).

Rules the owner set: a real MP4, not a Motion page; every screen is a real capture; no music and
no figures of people; religious text only as the app shows it, whole and with its source; claims
must be true of the released app. On-screen text says "shalat", the narrator says "sholat".

## Files

- `film.html`: the film as one timeline (`#h` widescreen, `#v` vertical, `#s` square), `draw(t)` paints any
  moment. `img/` holds the captures, `capture/*.kt.txt` the throwaway Robolectric tests that made
  them (copy into `app/src/test/.../screenshots/` as `.kt`, run `recordRoborazziDebug --tests`,
  then delete and `git checkout -- docs app`).
- `phone3d.js`: the 3D phone, drawn with three.js r188. The library is not in git: put `three.core.js` and
  `three.module.js` from the npm package `three@0.188` (`build/`) in `lib/`. `art/` holds the arches behind it.
- `render_all.sh`: all six films, or `sh render_all.sh h: h:en` for some: frames, blur, MP4. Can be stopped and run again.
- `blur.js` and `blur.py`: motion blur (owner, 23 Dec 2026) on every turn from one phone to the next, and
  only there. After `render.js`, `node blur.js h 0 4` renders every 4th of those frames into `bh/`; run
  four (0 to 3) at once, one format at a time. `encode.sh` puts them over the sharp frames. The app
  screens stay on their own frame, so a scroll never smears text. Changed scene times: delete `bv/`, `bh/`.
- `render.js`: `node render.js stills h 8.5 24` for checks (`contact_sheet.py h` tiles them);
  `node render.js run h 0 4 60` renders every 4th frame from 0 into `fh/`. Run four (0 to 3) at
  once per format and one format at a time (more runs out of memory). About 15 min per format.
- Moving screens: every app screen in the film is a recording of the real app.
  `capture/ZzMotionTest.kt.txt` drives it (scrolls, taps, drags, the player's state) and writes one
  PNG per film frame to `/tmp/film/<scene>/` (about 12 min, 1.2 GB, not in git). Record first, then
  `ln -s /tmp/film rec` here and run `python3 top.py` (the top colour of each frame, for the strip
  behind the status bar). `rec(p,name,t0)` in `film.html` plays a recording from film second t0.
  `FILM_STEP=20` records every 20th frame for a quick look. Stop Gradle (`./gradlew --stop`) before
  rendering, or a render runs out of memory. `RANGES=37.05-45.05,73.1-78 node render.js run v 0 4 60`
  renders only those seconds. `capture/ZzWidgetTest.kt.txt` records the two widgets through one day;
  `python3 home.py` (and `home.py en`) then builds the home screen in `rec/home` and the stills of the
  16 colours and the Doa tab in `img/`. Run it before `top.py`. Roborazzi writes stills only with
  `-Proborazzi.test.record=true`. Other still pictures: the shared duas and the month poster.
- English: `#h-en`, `#v-en`, `#s-en`. `FILM_LANG=en` before `render.js`, `blur.js` or `encode.sh` uses it and
  writes to folders ending in `-en`. Text: the `EN` table in `film.html` (a missing line stops the render).
  Recordings: `capture/ZzMotionEnTest.kt.txt` into `/tmp/film-en`, `ln -s /tmp/film-en rec-en`,
  `python3 top.py rec-en`; stills: `ZzStillsEnTest.kt.txt` into `img-en/`. Scene and frame numbers are
  the same as in Indonesian. To record again add `:app:cleanTestDebugUnitTest --no-build-cache`.
- Changes of scene (owner, 23 Dec 2026): the phone stays in place and turns to its next angle while
  the new screen wipes across; what does not follow another phone fades in and out where it stands.
  Nothing flies up or in from the side. No lifted or invented parts inside a screen. Two layers of
  Arabic are never see-through over each other: fade a group as one.
- `splice.py`: puts newly rendered frames into a finished film and encodes only the stretches around them; the rest and
  the sound are copied. For a changed scene: `RANGES=... render.js run`, then `python3 splice.py old.mp4 fv new.mp4`. Start
  from the films on `promo-assets` (their sound is the final one). A turn inside the stretch also needs `blur.js`.
- `sfx.py`: taps and whooshes from `snd.json` into `s2.wav`. `encode.sh`: frames to MP4.
- `voice/`: the narrator.

The qibla recording matches 1.43.0 (Star compass, 28 Dec 2026); the end card has the website and the email.
The other recordings match 1.38.0 (23 Dec 2026): "Jadwal shalat", "Susun", and the masjid art on the Ramadan
card, the month poster and shared duas. The light and dark scene turns on the art behind the cards,
a setting that is off by default.

## Voice

- The film uses the owner's ElevenLabs recording of the whole script (23 Dec 2026):
  `voice/elevenlabs.flac`. `cuts.json` holds where each sentence starts and ends in it, `script.py`
  the sentences with their scene times. `mix.py` places them on the scenes and ducks the effects
  (needs `s2.wav` one folder up); `check.py` transcribes the result (needs `./wh`, Whisper medium).
- English: the owner's recording of the approved script (23 Dec 2026) is `voice/elevenlabs-en.flac`, with
  `cuts-en.json` and `script_en.py`; `python3 mix.py en` makes the track, finished as `narration-en.opus`.
  Checked with Whisper: all 24 lines are there and fit their scenes. `english-draft.md`
  holds the first draft of the on-screen text; the final text is the `EN` table in `film.html`.
- New recording: one file, voice only, with a pause between sentences; put it in `cuts.json` with
  its new times (silences, checked with Whisper) and run `mix.py`.
- A word that comes out wrong: `patch` in the cuts file lays a clearer take of it from the same recording over it
  (English, last line: "Adwam" ended like "Adwan", so it uses the one from "Check Adwam."). Put the new track in the
  finished films with `-c:v copy`; no rendering.
- `narration.opus` is the finished track (voice, taps and whooshes, 99.5 s); `encode.sh` puts it in
  both films (`ffmpeg -i mix-final.wav -c:a libopus -b:a 256k narration.opus`). For a new voice the
  picture need not be rendered again. When a tap in the film moves: `node render.js stills h 1` writes
  `snd.json`, then `sfx.py`, `mix.py` (needs `librosa`).
- Write "sholat" in the script. "Adwam" is the hard word: check it in every recording.
- Captions must say the voice is AI ("Narasi dibuat dengan suara AI").
- Before that the voice was "Pakde" (VoxCPM2, https://huggingface.co/openbmb/VoxCPM2, on the CPU,
  `voxcpm` 2.0.3 with **torch 2.9**): the owner found its "ya?" in the first line unnatural.
  `record.py` with `pakde.flac` still records it; its takes are in git history (#458).

## Tried and dropped

- Humming background: five options were made; the owner first took a layered hum, then chose a
  voiceover without any hum.
- Aswati (aswati.co): free voice-only tracks with a licence that covers videos and ads, by the
  studio behind Al-Mutawari. His Spotify and YouTube songs are not covered: ask admin@aswati.co.
