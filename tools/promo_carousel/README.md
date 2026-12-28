# Feature carousel (Instagram in Indonesian, LinkedIn in English)

Eight 1080x1350 slides per language with 3D phones showing the app's real glass screens. The
finished slides live on the canvas "Adwam feature carousel"
(https://claude.ai/artifact/KWTNEsGBh6LTeMgC9z1KN2); their text is editable there. These scripts
are only needed to change a phone or its screen. Run them from the repo root with
`CAROUSEL_DIR` set to a work folder holding `out/`, `out2/`, `up/`, `scr/` and `r3/`
(`mix.py` runs inside that folder).

1. Capture the app into `out2/{id,en}-<screen>.png` with `tools/promo_film/capture/ZzMotion{,En}Test.kt.txt`
   (one frame each, `-Proborazzi.test.record=true`, theme TEAL). The cards are glass only inside `AsInApp`.
   The widget pictures go in `out/{id,en}-w-{arch,cards}.png`, the art in `up/art-*.webp`.
   Slide 7 uses Today in five colours (sand, purple dark, green, blue dark, coral; `out2/*-c-<colour>.png`).
2. `screens.py`: adds the status bar and builds the home screen.
3. `shots.py` (run in the work folder): positions and rotations, `shots.json`.
4. `phone.py` with Blender's Python (`pip install bpy`): `phone.py id-1 ... id-7` renders the bodies
   (about 2 min each on 4 cores, shared by both languages), `phone.py --scr` the screens (about 12 s each).
   `--pre` is a quick half-size preview.
5. `mix.py`: body + screen into `up/{id,en}-p<n>.webp`. Upload them to the canvas, put the urls in `urls.json`.
6. `slides.py`: the slide files (`--local` for a copy that opens from disk).

Alt text for every slide, both languages: `alt-text.md`. Update it when a slide changes.

Copy rules: same terms as the app, no religious text, no claim the app does not back.

## Sets: artwork, memorising, prayer times, Ramadan, dhikr, widgets, qibla, duas

Eight slides each, both languages. Look: a colour for each set (owner's choice, 24 Dec 2026). Artwork
uses each slide's own app colour; memorising is indigo, prayer times blue, Ramadan purple,
dhikr green, qibla sage, duas sand, widgets coral (`sets_shots.py` builds the widget home screens). Use its own `CAROUSEL_DIR`
(`shots.json` is overwritten). `pip install bpy` needs about 1.5 GB of free disk.

1. Capture: copy `ZzCarouselSetsTest.kt.txt` to
   `app/src/test/java/id/haho/muslimdaily/screenshots/ZzCarouselSetsTest.kt`, run
   `./gradlew :app:testDebugUnitTest --tests '*ZzCarouselSets*' -Proborazzi.test.record=true`
   (about 1.5 min, output in `/tmp/carousel-cap`), then delete the copy.
2. `sets_shots.py`: adds the status bar, writes `scr/` and `shots.json`.
3. `phone.py pose-left pose-right pose-two pose-hang pose-end pose-three`: six body renders shared by
   every slide and language (about 2 min each).
4. `phone.py --scr <lang>-<set>-<n>`: the screens of each slide (about 10 s each).
5. `sets.py`: 2160x2700 PNGs in `$CAROUSEL_DIR/sets/`. It checks text contrast and width.
6. `pdf.py <copy of the Drive folder "Adwam Promo"> [set ...]`: one PDF per set from the English PNGs, for a LinkedIn document
   post. The alt text is in the PDF as invisible text, because LinkedIn has no alt text field for documents.

A new screen: add it to the test and its time to `CLOCK` in `sets_shots.py`, so the status bar matches.
On a screen with a glass header, scroll by `drag`, not `scrollTo`: after a jump the header shows sharp text behind it.

Not true of the app, so not in any slide or caption: imsak times, tarawih, itikaf, make-up prayers, an
iqamah countdown or reminder, a daily fasting log, an adhan recording, "official Kemenag times" (it uses the
Kemenag method). Reminders and iqamah are off by default. The start of Ramadan (8 Feb 2027) is an estimate.

All words are in `sets.json`; if the renders still exist, a wording change only needs step 5.
Captions: `captions-sets.md`.
