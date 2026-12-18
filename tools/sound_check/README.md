# Sound check (Dec 2026)

Checks that each audio cut says its phrase. Whisper (speech-to-text) hears every clip; the
text is compared with the phrase by `verify_audio.judge`. Used for PR #425: 1,126 phrases,
1,040 clips, 24 flagged, all mishearings (result: `all.txt`).

- `hear.cpp`: tiny whisper.cpp program. Build it against whisper.cpp
  (`g++ -O2 hear.cpp -lwhisper -o hear`), put `hear` here. stdin `key<TAB>file.f32`,
  stdout `key<TAB>text`. Model: `ggml-large-v3-turbo-q8_0.bin`, path in `WHISPER_MODEL`.
- `check.py`: cuts clips with ffmpeg and runs `hear`. `all.py`: every phrase of every dua
  (needs `before-splits.json`, a copy of `content/duas.json` before a change, to mark new rows).
- `new14.py`, `splits.py`, `apply.py`: one-off scripts for #425. `loud.py`: loudness of a range.
- Whisper mishears short clips and invents words over silence; judge a flag by ear-free
  checks (neighbour words, timing), never by asking the owner to listen.
