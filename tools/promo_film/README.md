# Promo film

Source of the 99.5 s Adwam film (Dec 2026): vertical 1080x1920 and widescreen 1920x1080, 60 fps,
Indonesian. The finished MP4s (~55 MB each) are not in git; the owner has them from the session.

Rules the owner set: a real MP4, not a Motion page; every screen is a real capture; no music and
no figures of people; religious text only as the app shows it, whole and with its source; claims
must be true of the released app. On-screen text says "shalat", the narrator says "sholat".

## Files

- `film.html`: the film as one timeline (`#h` widescreen, `#v` vertical), `draw(t)` paints any
  moment. `img/` holds the captures, `capture/*.kt.txt` the throwaway Robolectric tests that made
  them (copy into `app/src/test/.../screenshots/` as `.kt`, run `recordRoborazziDebug --tests`,
  then delete and `git checkout -- docs app`).
- `render.js`: `node render.js stills h 8.5 24` for checks (`contact_sheet.py h` tiles them);
  `node render.js run h 0 4 60` renders every 4th frame from 0 into `fh/`. Run four (0 to 3) at
  once per format and one format at a time (more runs out of memory). About 15 min per format.
- Moving screens (sample, 23 Dec 2026: dzikir, counter, search, light and dark): `capture/ZzMotionTest.kt.txt`
  drives the real app and writes one PNG per film frame to `/tmp/film/<scene>/` (~4 min, 550 MB, not
  in git). Record first, then `ln -s /tmp/film rec` here; `rec(p,name,t0,n)` in `film.html` plays
  them. Stop Gradle (`./gradlew --stop`) before rendering, or a render runs out of memory.
  `RANGES=37.05-45.05,73.1-78 node render.js run v 0 4 60` renders only those seconds.
  Only motion the app has: no lifted or invented parts in these scenes.
- `sfx.py`: taps and whooshes from `snd.json` into `s2.wav`. `encode.sh`: frames to MP4.
- `voice/`: the narrator.

The captures match 1.38.0 (23 Dec 2026): "Jadwal shalat", "Susun", and the masjid art on the Ramadan
card, the month poster and shared duas. The light and dark scene turns on the art behind the cards,
a setting that is off by default.

## Voice

- The film uses the owner's ElevenLabs recording of the whole script (23 Dec 2026):
  `voice/elevenlabs.flac`. `cuts.json` holds where each sentence starts and ends in it, `script.py`
  the sentences with their scene times. `mix.py` places them on the scenes and ducks the effects
  (needs `s2.wav` one folder up); `check.py` transcribes the result (needs `./wh`, Whisper medium).
- New recording: one file, voice only, with a pause between sentences; put it in `cuts.json` with
  its new times (silences, checked with Whisper) and run `mix.py`.
- `narration.opus` is the finished track (voice, taps and whooshes, 99.5 s); `encode.sh` puts it in
  both films. For a new voice the picture need not be rendered again.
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
