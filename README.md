# Adwam promo media

Finished files only; the source is on `main`. This orphan branch is never merged, so `main` stays small.

- `films/`: `adwam-{vertical,square,widescreen}-{indonesian,english}.mp4`, 99.5 s, 60 fps, H.264, narrated.
  1080x1920, 1080x1080 and 1920x1080. Captions: `tools/promo_film/captions.md`; keep the line that says the
  narration was made with an AI voice. Source: `tools/promo_film/`.
- `carousel-features/`: 8 slides in Indonesian and 8 in English, 2160x2700 PNG. Source: `tools/promo_carousel/`.
- `carousel-artwork/`, `carousel-memorising/`, `carousel-prayer/`, `carousel-ramadan/`, `carousel-dhikr/`, `carousel-widgets/`, `carousel-qibla/` and `carousel-duas/`: 8 slides each in Indonesian and in English, 2160x2700 PNG. On `main`:
  source `tools/promo_carousel/`, captions `captions-sets.md` and alt text `alt-text.md` in the same folder.
- `carousel-*/adwam-<set>-linkedin.pdf`: the English slides as one PDF per set, for a LinkedIn document post. Source:
  `tools/promo_carousel/pdf.py`.
- `captions.md`: the story post for LinkedIn (English) and Instagram (Indonesian), with the lines to swap for the film.
- `website-concept/`: Blender frames for the 3D website (24 Dec 2026, drafts; the `tunnel-*` look was chosen) and, in
  `screens/`, the app screens they use. Source: `tools/site3d/`.
  `ideas.webp`: the five wilder ideas as first sketched; all are built and live, source `site3d/worlds.js` on `main`.
- `films/stills/`: contact sheets of the six films.

The Oct and Nov 2026 set (`images/`, `videos/`, `carousels/`) was removed on 24 Dec 2026 because it showed the old
app design. It is still in this branch's history, in commit `e8a6596e`.
Earlier versions of the film (`films/earlier-look/`, `films/launch-film-41s/`) and the unused `films/sound-options/`
were removed the same day; they are in commit `87a94ccd`.
