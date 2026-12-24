# 3D website concept

Plan for a one-page 3D site in paper and glass (owner, 24 Dec 2026), to be hosted on Vercel. Page for the
owner: https://claude.ai/artifact/HkTVtsQQf3mENS3BZYjDhj (private); its source is `plan.html`, which needs the
frames beside it as `.webp`. **The owner chose direction A, the paper corridor, on
24 Dec 2026.** Only the opening scene gets built until the owner approves it.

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
