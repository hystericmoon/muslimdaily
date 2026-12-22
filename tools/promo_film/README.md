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
- `sfx.py`: taps and whooshes from `snd.json` into `s2.wav`. `encode.sh`: frames to MP4.
- `voice/`: the narrator.

## Voice

- VoxCPM2 (Apache-2.0, https://huggingface.co/openbmb/VoxCPM2), run on the CPU, `voxcpm` 2.0.3
  with **torch 2.9** (newer torch fails on import). About 7 s of work per second of speech.
- The owner chose "Pakde, take 2": `voice/pakde.flac` is the reference to clone from, never a real
  person. Its transcript is `T` in `record.py`.
- Record whole passages, not single lines: single lines sound like a list. `script.py` has the
  passages with their scene times, `record.py` records and transcribes them (Whisper medium),
  `mix.py` splits them at pauses, places them on the scenes and ducks the effects.
- Write "sholat" in the script. "Adwam" is the hard word: check it in every take.
- Captions must say the voice is AI ("Narasi dibuat dengan suara AI"): the model's authors ask it.

- Two finished readings: `narration-a.opus` (closest to Pakde, every line on its scene; the
  recommended one) and `narration-b.opus` (looser, two lines start late). Both include the taps and
  whooshes and are 99.5 s: put one under a silent render with
  `ffmpeg -i film.mp4 -i narration-a.opus -map 0:v -map 1:a -c:v copy -c:a aac -b:a 192k out.mp4`.
- `pick.json` lists the takes used, `takes/` holds them. To mix again, convert them to 48 kHz WAV
  in `pp/` (`22-0`, the closing line, in `ln/`). The connected takes slurred "Adwam" at the end
  and said "jikir" in most of passage 2, so both readings share take `2a-202` and `22-0`.

## Tried and dropped

- Humming background: five options were made; the owner first took a layered hum, then chose a
  voiceover without any hum.
- Aswati (aswati.co): free voice-only tracks with a licence that covers videos and ads, by the
  studio behind Al-Mutawari. His Spotify and YouTube songs are not covered: ask admin@aswati.co.
