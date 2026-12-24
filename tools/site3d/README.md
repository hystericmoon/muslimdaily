# 3D website concept

Plan for a one-page 3D site in paper and glass (owner, 24 Dec 2026), to be hosted on Vercel. Page for the
owner: https://claude.ai/artifact/HkTVtsQQf3mENS3BZYjDhj (private); its source is `plan.html`, which needs the
frames beside it as `.webp`. **The owner chose direction A, the paper corridor, on
24 Dec 2026.** Only the opening scene gets built until the owner approves it.

## The opening scene (`site3d/`, built 24 Dec 2026, waiting for the owner's approval)

Test page (private, sign in to claude.ai): https://claude.ai/artifact/UYrkfx8f74VHEwYEevA9RR. Plain HTML, CSS and ES modules, no build step;
serve `site3d/` with any static server. Update the test page with `publish_files` (slug
`df197648-37cf-4dc4-988c-92fa174e1d40`).

- `index.html`, `style.css`, `app.js`: text, languages, the four times, scroll, pointer and touch, live or stills.
- `scene.js`: the three.js scene. Paper sheets show light baked in Blender and cross-fade between the times; glass is
  its own shader that bends the picture behind it. It draws only while something moves, and steps down through three
  quality levels, then to stills, when frames are slow.
- Stills show for reduced motion, no WebGL 2, data saver, 2 GB memory or 2 cores or less, a lost graphics context, and
  when "Gerak 3D" is switched off. The switch and the language are remembered.
- The four stops are Subuh, Siang, Maghrib, Isya. "Siang", not Dzuhur, so it does not read as the five prayers with one missing.
- The page is `noindex` until launch.

Scripts, run from the repo root (`shots.js`, `check.js` and `try.js` need Playwright):

| To do | Run |
| --- | --- |
| Bake the light for one time (`fajr`, `day`, `maghrib`, `isha`) | `python tools/site3d/bake.py <time> <samples> <out folder>/` |
| Pack the bakes into `site3d/light/` | `python tools/site3d/pack.py <bake folder>` |
| Rebuild three.js after `scene.js` uses a new part of it | `sh tools/site3d/vendor_three.sh` |
| Redo the stills, after any change to the look | `node tools/site3d/shots.js stills` |
| Screenshots | `node tools/site3d/shots.js look <folder> p,l,t,w,s,x 0,1,2,3 id` |
| Contrast, targets, keyboard, 200% text | `node tools/site3d/check.js` |
| Behaviour: scroll, touch, switches, fallbacks | `node tools/site3d/try.js` |

## The Blender frames

- `scene.py`: the Blender scenes. `pip install bpy` (5.2 or later, Python 3.13), then
  `mkdir out && SCREENS=<folder> python scene.py <name> <percent of 1600x1000> <samples>`, which writes `out/<name>.png`.
  Names: `tunnel-fajr`, `tunnel-day`, `tunnel-maghrib`, `tunnel-isha` (direction A), `glass` (B), `book` (C),
  `qibla`, `fan`. Try 30 14 for a draft (about 10 s), 95 32 for a final (about 3 min). Run two at once at most.
- It reuses the phone from `tools/promo_carousel/phone.py` and the mark from `docs/brand/`.
- Frames and the app screens they use: `website-concept/` on the `promo-assets` branch.

## Decided in the plan (direction A chosen by the owner; the rest are recommendations)

- Direction A: a corridor of paper arches; scrolling walks through one day, Subuh to Isya, in seven scenes.
- three.js draws it live; light and shadow are baked in Blender for the four times of day; small glass objects,
  not large panes. Three quality levels; reduced motion gets stills. First view under 3 MB.
- Text is HTML at WCAG AA, 48 px targets, keyboard; the camera follows the scroll only. Religious text only inside
  real app screens, whole, with its source. No figures, no music.
- Indonesian first with an English switch. The APK stays on GitHub; the current `site/` stays until approval.
- Order: opening scene live on a test link, then all scenes, then phones and accessibility, then launch.
