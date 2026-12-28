# Promo downloads page

A page with every finished promo file: the six films, the carousels as images (one folder per language)
and as LinkedIn PDFs, with their captions and alt text, the 3D scenes and app screens, and the logos from `docs/brand/`.
The files are in the owner's private Google Drive folder "Adwam Promo" (logos on `main`); the page only links to them.

`python3 tools/promo_page/build.py <copy of the Drive folder> <ids.json> <empty folder>` writes `index.html`, with the previews
inside it. It needs `ffmpeg` and Pillow. `ids.json` maps each path in the folder to its Drive id (`"films/x.mp4": "..."`,
subfolders too, `""` is the folder itself): make it from the Drive connector's listing and keep it out of this public repo.
Then update the artifact with that file and everything in `large/`. The page's address is in `docs/handover.md`.

Selecting a picture opens it in a lightbox: arrow keys, swipe or the buttons move within its row, Esc or a tap beside
the picture closes it, and slides carry their alt text. The artifact cannot load
pictures from Drive, so it shows its own copies from `large/` (never committed).

Private only: the public copy at `/promo` on the website was removed on 28 Dec 2026 (owner). Do not bring it back.

A film or PDF link downloads the file; a picture or folder link opens Drive. They work only for an account that can open the folder.
Moving or renaming files in Drive keeps the links; deleting a file and uploading it again gives it a new id, so rebuild then,
and after every change in `docs/brand/`.
