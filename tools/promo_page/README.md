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

## On the website, with Google sign-in

https://adwam.hahostudio.id/promo shows the same page to the Google accounts on a list (owner, 28 Dec 2026). `site3d/api/promo.mjs` checks
them on Vercel. This repo is public, so the page and its pictures are committed only encrypted, in `site3d/promo-locked/`.

1. Build the page as above.
2. `node tools/promo_page/lock.mjs <page folder> <key file>` encrypts it. It makes the key file if there is none; never commit it.
3. `node --test tools/promo_page/lock.test.mjs` checks the sign-in.

Google Cloud, Google Auth Platform: audience External, published ("In production"); a client of type Web application with the redirect
address `https://adwam.hahostudio.id/promo/callback`. It asks only for the email address, so Google needs no app review.

Vercel, project `adwam`, Settings, Environment Variables. Changes apply from the next deployment.

| Name | Value |
|---|---|
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | from that client; Google shows the secret once |
| `PROMO_EMAILS` | who may enter, separated by commas |
| `PROMO_KEY` | the key file's content. Lost? Lock again with a new key and have the owner replace it; it signs everyone out |

A new person needs both: their email in `PROMO_EMAILS`, and the Drive folder shared with them. The folder stays private.

## Links

A film or PDF link downloads the file; a picture or folder link opens Drive. They work for whoever the folder is shared with.
Moving or renaming files in Drive keeps the links; deleting a file and uploading it again gives it a new id, so rebuild then,
and after every change in `docs/brand/`.
