# Promo downloads page

A page with every finished promo file: the six films, the carousels as images (one ZIP per language)
and as LinkedIn PDFs, with their captions and alt text, the 3D scenes and app screens, and the logos from `docs/brand/`, plus one
ZIP of the whole branch. The files stay on `promo-assets` (logos on `main`); the page only links to them.

`python3 tools/promo_page/build.py <empty folder>` writes `index.html`, with the previews inside it. It needs `ffmpeg` and Pillow.
Then update the artifact with that file and everything in `large/`. The page's address is in `docs/handover.md`.

Selecting a picture opens it in a lightbox: arrow keys, swipe or the buttons move within its row, Esc or a tap beside
the picture closes it, and slides carry their alt text. The website loads the original from GitHub; the artifact cannot, so it shows
its own copies from `large/` (never committed).

`python3 tools/promo_page/build.py --site` writes the public copy to `site3d/promo/`: https://adwam.hahostudio.id/promo,
live once it is merged to `main`. It leaves out the planned post dates, is hidden from search engines (`noindex`) and
the website does not link to it, but anyone with the address can open it. Its paths are absolute because Vercel serves
`/promo` without a trailing slash.

Rebuild both after every change on `promo-assets` or in `docs/brand/`: each ZIP link is GitHub's archive of one folder as it was at build
time, so an old page keeps giving the old images.
