# Promo downloads page

One private page with every finished promo file: the six films, the carousels as images (one ZIP per language)
and as LinkedIn PDFs, with their captions and alt text. The files stay on `promo-assets`; the page only links to them.

`python3 tools/promo_page/build.py <empty folder>` writes `index.html`, with the previews inside it. It needs `ffmpeg` and Pillow.
Then update the artifact with that file. The page's address is in `docs/handover.md`.

Rebuild after every change on `promo-assets`: each ZIP link is GitHub's archive of one folder as it was at build
time, so an old page keeps giving the old images.
