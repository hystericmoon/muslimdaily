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
