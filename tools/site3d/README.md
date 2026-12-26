# 3D website

One-page 3D site in paper and glass (owner, 24 Dec 2026), live at https://adwam-haho.vercel.app and
launched on 26 Dec 2026 (open to search engines). Every merge to `main` updates it. Plan page for the
owner: https://claude.ai/artifact/HkTVtsQQf3mENS3BZYjDhj (private); its source is `plan.html`, which needs the
frames beside it as `.webp`. **The owner chose direction A, the paper corridor, on
24 Dec 2026**, liked the opening scene, and asked for a standalone site: no link to the github.io page, everything on
it shown here, more to do, the phone much closer at each feature, and a 3D glide between them.

## The site (`site3d/`, built 24 Dec 2026)

Test page (private, sign in to claude.ai): https://claude.ai/artifact/UYrkfx8f74VHEwYEevA9RR. Plain HTML, CSS and ES modules, no build step;
serve `site3d/` with any static server. Update the test page with `publish_files` (slug
`df197648-37cf-4dc4-988c-92fa174e1d40`; at most 256 files a call, so the two languages go separately).

Ten stops in one day: opening, prayer times, dhikr (tap the phone to count), qibla (drag to turn), widgets (slide
through the hours), memorising, Ramadan and fasting, 16 colours with the masjid art in six shapes, duas and sources, install. Then plain paper: install
steps, what's new, the rest of the features, credits, and the privacy policy on its own page.

- `index.html`, `style.css`, `app.js`: text, languages, what each stop can show, scroll, pointer and touch, live or stills.
  A stop's buttons carry the screen (`data-key`), the part to look at (`data-y`, 0 top to 1 bottom) and how close (`data-z`).
- Scrolling plays every stop (owner, 24 Dec 2026): `acts` in `app.js` lists what a stop shows, and `drive` presses its
  buttons and moves its sliders as the page scrolls, so all screens are seen without a tap. A stop is as tall as its
  acts (`--n`). A tap goes to that act; a slider or bead the visitor moves is left alone until they leave the stop; a
  colour, shape or mode they choose stays for good. What scrolling changes is not read out (`aria-live` off). On cards, a gold
  ring runs around the pressed button as its screen plays (`.ring`, owner, 25 Dec 2026).
- Upright phones have no cards (`.open`): each stop starts with the whole phone and the title, then the camera moves in
  and a caption with gold steps stays, over a shade in the scene's own dark colour. The other controls are still there
  for keyboard and screen reader, and show on focus; the full texts are repeated in `#each` on the plain page. With very large text the cards
  return (`.tall`) and nothing plays by scrolling. Desktop keeps its cards.
- `phone.js` paints the app's screens for the live phone and the flat one; `screens/screens.js` says where the moving
  part of each sequence sits.
- `scene.js`: the three.js scene. Paper sheets show light baked in Blender and cross-fade between the times; glass is
  its own shader that bends the picture behind it. At a stop the phone is placed in the part of the window the text
  leaves free (`pose`); between stops it steps back, turns and banks while the next screen wipes across. It draws only
  while something moves, and steps down through three quality levels, then to stills, when frames are slow twice in a row (loading is not counted).
  Every frame is drawn once into a picture, with its depth; the glass is then drawn on top and looks through that
  same picture. The phone itself is only 3,900 triangles: the cost is pixels, not the model, so a Blender phone would
  not make it lighter.
- `worlds.js` (owner chose all five ideas, 24 Dec), fetched after the first view: the masjid of ribbed glass inside the
  phone (opening to stop 1, the screen shows the same view you land in), the ring of 33 beads (dhikr), the gallery where
  the slider moves the sun (widgets; scrolling carries it from Subuh to Isya), the corridor that parts and closes in the chosen
  colour and masjid shape (colours), the courtyard at night (install). `route` in `scene.js` decides which place is behind
  the phone; between places an arch opens at the far door. If the file fails to load, the paper corridor carries on alone.
  Fewer arches and no floor reflection at level 0. No reward at 33 beads: the ring is a plain count.
- Stills show for reduced motion, no WebGL 2, data saver, 2 GB memory or 2 cores or less, or a lost graphics context. There is no
  switch (owner, 24 Dec); nothing moves by itself, only on scroll, touch or a tap. Then a flat phone stands in the still corridor and every control still works. The
  language is remembered.
- Phones: the text is anchored with `dvh`, so it follows the address bar (`try.js` imitates one); the scene shows above it.
- The four times are Subuh, Siang, Maghrib, Isya. "Siang", not Dzuhur, so it does not read as the five prayers with one missing.
- Kept from the owner's notes on the film: nothing covers the Arabic, no parts lifted out of a screen, the phone turns
  while the screen wipes. The gold dot keeps to the phone's edge.
- Search and sharing: `robots.txt`, `sitemap.xml`, canonical links and the share picture `og.jpg` (1200×630, the still opening). `/promo` stays `noindex`. The old github.io page (`site/`) forwards here.

Scripts, run from the repo root (`shots.js`, `check.js` and `try.js` need Playwright):

| To do | Run |
| --- | --- |
| Bake the light for one time (`fajr`, `day`, `maghrib`, `isha`) | `python tools/site3d/bake.py <time> <samples> <out folder>/` |
| Pack the bakes into `site3d/light/` | `python tools/site3d/pack.py <bake folder>` |
| Rebuild three.js after `scene.js` or `worlds.js` uses a new part of it | `sh tools/site3d/vendor_three.sh` |
| Cut the app screens into `site3d/screens/` (needs the film's recordings and the 16 colours) | `python3 tools/site3d/screens.py` |
| Capture the 16 colours with the six masjid shapes (384 shots, about 0.5 GB in `/tmp/site3d-cap`; a full disk breaks it) | copy `ZzSiteThemesTest.kt.txt` to `app/src/test/java/id/haho/muslimdaily/screenshots/ZzSiteThemesTest.kt`, record it, delete the copy |
| Refresh what's new and the privacy page (every release) | `python3 tools/site3d/build_pages.py` |
| Redo the stills, after any change to the look | `node tools/site3d/shots.js stills` |
| Screenshots | `node tools/site3d/shots.js look <folder> p,l,t,w,s,x 0,1,1.5,2 id` (1.5 is halfway to stop 2, 2@.8 is far into stop 2; size `a` is the owner's A55); `TAP`, `F`, `SUN` press a button, stop a colour change halfway, move the sun |
| Contrast, targets, keyboard, 200% text | `node tools/site3d/check.js` |
| Behaviour: scroll, touch, switches, fallbacks | `node tools/site3d/try.js` |
| The live site after a merge: errors, links, screenshots | `node tools/site3d/live.js [output folder]` |

## The Blender frames

- `scene.py`: the Blender scenes. `pip install bpy` (5.2 or later, Python 3.13), then
  `mkdir out && SCREENS=<folder> python scene.py <name> <percent of 1600x1000> <samples>`, which writes `out/<name>.png`.
  Names: `tunnel-fajr`, `tunnel-day`, `tunnel-maghrib`, `tunnel-isha` (direction A), `glass` (B), `book` (C),
  `qibla`, `fan`. Try 30 14 for a draft (about 10 s), 95 32 for a final (about 3 min). Run two at once at most.
- It reuses the phone from `tools/promo_carousel/phone.py` and the mark from `docs/brand/`.
- Frames and the app screens they use: `website-concept/` on the `promo-assets` branch.

## Decided in the plan (direction A chosen by the owner; the rest are recommendations)

- Direction A: a corridor of paper arches; scrolling walks through one day, Subuh to Isya, in ten stops.
- three.js draws it live; light and shadow are baked in Blender for the four times of day; small glass objects,
  not large panes. Three quality levels; reduced motion gets stills. First view under 3 MB.
- Text is HTML at WCAG AA, 48 px targets, keyboard; the camera follows the scroll only. Religious text only inside
  real app screens, whole, with its source. No figures, no music.
- Indonesian first with an English switch. The APK stays on GitHub; `site/` forwards here since launch.
- Order: opening scene live on a test link, then all scenes (both done), the five worlds and Vercel, launch (all done).
