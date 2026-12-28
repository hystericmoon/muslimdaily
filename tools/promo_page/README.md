# Promo downloads page

A page with every finished promo file: the six films, the carousels as images (one ZIP per language)
and as LinkedIn PDFs, with their captions and alt text, the 3D scenes and app screens, and the logos from `docs/brand/`, plus one
ZIP of the whole branch. The files stay on `promo-assets` (logos on `main`); the page only links to them.

`python3 tools/promo_page/build.py <empty folder>` writes `index.html`, with the previews inside it. It needs `ffmpeg` and Pillow.
Then update the artifact with that file and everything in `large/`. The page's address is in `docs/handover.md`.

Selecting a picture opens it in a lightbox: arrow keys, swipe or the buttons move within its row, Esc or a tap beside
the picture closes it, and slides carry their alt text. The artifact cannot load
pictures from GitHub, so it shows its own copies from `large/` (never committed).

Private only: the public copy at `/promo` on the website was removed on 28 Dec 2026 (owner). Do not bring it back.
The files are moving to the owner's Google Drive (CLAUDE.md, "Assets"). The page's download links still point at
`promo-assets` on GitHub and stop working when that branch is deleted.

Rebuild it after every change on `promo-assets` or in `docs/brand/`: each ZIP link is GitHub's archive of one folder as it was at build
time, so an old page keeps giving the old images.
