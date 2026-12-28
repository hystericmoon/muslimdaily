# Handover

What the next session needs, and nothing else. Read it first; update it before you stop, or
when the conversation is getting long. Keep it under ~6 KB: replace what is done, keep what is
open, facts only (PR numbers, ids, counts, decisions), each with where to check it. Finished
work, release details and hard-won facts go to `docs/history.md` (search it by row id, PR or
tool when a task touches them; don't read it end to end). Repeated procedures live in project
skills (`.claude/skills/`): `content-import`, `audio-recut`, `release`, `session-clear`, `motion`.

Last updated: 28 Dec 2026 WIB (1.44.1 shipped; promo and website with the new address, email and Star compass, #527).

## In flight

- **3D website**: live at https://adwam.hahostudio.id (every merge to `main` updates it), open to search engines. Security headers (`site3d/vercel.json`), `WebSite` data and the new addresses: #525, checked live 28 Dec. `site/` (github.io) only forwards there: keep it, old posts and shared duas link to it. Its old pictures and fonts are unused and can go. How it works: `tools/site3d/README.md`; more in history, "Website domain and headers, 28 Dec".
- **1.44.1 is the latest release** (versionCode 93, 28 Dec 2026: new report email and share link), not tried on a phone yet; nor is 1.44.0 (new duas, 26 Dec). Owner's phone check 25 Dec: Doa, widgets, a reminder and the compasses are all good. Earlier: history, "Shipped".
- **Release check (owner asked, 24 Dec)**: results in history, "Release check, 24 Dec". Open: scrolling and battery on a real phone, a TalkBack pass. Secret scanning and push protection are on (checked 25 Dec); Dependabot alerts on, says the owner (not readable from the cloud). Offered, no answer: Gradle libraries in GitHub's dependency graph (history, 28 Dec).
- **Promo**: six films, **all posted (owner, 25 Dec)**. Since 28 Dec the files (in Drive, next line) show the Star compass and end on `adwam.hahostudio.id` and `mail@hahostudio.id` (the posted copies keep the old ones). Still old, on purpose or small: "Bagikan sebagai gambar" in the films shows github.io in the card's fine print (it forwards), and the carousel review page has the old slide 8. They, their narration and `tools/promo_film/captions.md` still say "300+": leave that; new posts say "250+" (336 recitable entries in 1.44.0). Nine carousels done, slide 8 with the new address and email. Captions keep "Narasi dibuat dengan suara AI"; re-rendering: the READMEs in `tools/promo_film/` and `tools/promo_carousel/`. All downloads, with post dates: https://claude.ai/artifact/2SPoxWxEimhhFD7uJRVgWr (private; `tools/promo_page/README.md`). `/promo` on the website is back behind Google sign-in (28 Dec; the owner first chose a password, then found it hard to remember). The Drive folder stays private. Google client and the four Vercel values are set (28 Dec); setup in `tools/promo_page/README.md`. The privacy policy covers this sign-in. The owner signed in and downloaded a file (28 Dec); nothing open. Updating the page needs the owner's `PROMO_KEY` file, or a new key.
- **Promo files are in Google Drive (28 Dec)**: private folder "Adwam Promo" (find it by name; its link stays out of this public repo), owner only, 180 files. The downloads artifact links there and the owner tried it. The owner deleted the public `promo-assets` branch; its links give 404. GitHub still serves the old commits to anyone with a commit code: only GitHub Support can clear them (told the owner). The Notion calendar's media links are dead: offer to point them to the folder.
- **Rules that stay**: Ramadan (1 Ramadan is 8 Feb 2027 by the app's calculation; dates are labelled estimates) and the masjid art: history, "Ramadan 1.34.2 to 1.37.0", "Masjid art" and "Moved from handover, 23 Dec". Widgets: "Sekarang" is `TodayStateBuilder`'s `data.current`, never a second rule. minSdk stays 26; do not shrink audio; TalkBack low priority. The assistant checks audio itself. Glass is done (owner); no more tuning unless asked. Next free screenshot number: check `RoutineScreenshotTest`.

## Next work

0. (Opus) **AI voice for the 44 duas without a recording** (sunnah_01 to 20, 22 qahtani rows, lastten_01, eid_01). The owner makes the clips by hand in Google AI Studio (chosen 26 Dec: no API key, no separate cloud environment) from the voice kit, https://claude.ai/artifact/QsicEs7pN1g6GywQUDSirA (private; built by `tools/voice_kit/build_kit.py`). Waiting for 3 samples: sunnah_01, qahtani_109, sunnah_06; then the voice is agreed and the other 41 are made. Steps: the `audio-recut` skill. For each clip: speech-model check (settings: history, "AI voice, facts"), vowels by ear, trim, loudness as the other clips, name `<id>.wav` as sent. Ten have no Latin line because the source leaves vowel marks out: extra care, and leave a clip out if the vowels can't be confirmed. Label them as an AI voice on the player and in About. Never for Qur'an. Ships in a later release.
2. (Sonnet) **Carousel sets**: the owner has started posting (28 Dec), then one a week; all approved, duas (11 Feb) and qibla (18 Feb) on 25 Dec. Review page (private): https://claude.ai/artifact/YFAPi7hWE967eHzwABpqMB. Widgets slide 6 redone 26 Dec (widget background 75% instead of 50%). Dates and plan: history, "Moved from handover, 25 Dec".
3. Phone check: main items done (25 Dec). Not reported yet: scrolling, battery over a day, the App updates switch and a shared dua image in English (1.40.0).
4. Small: remove `HandoverProvider` after the migration window. Idea: a simple sheet for adding duas (checks stay with Opus).

## Waiting on the owner

- `mail@hahostudio.id` works (owner, 28 Dec). The 3 voice samples (next work 0). TestMyBuild listing: fix "Web App" and "Free trial". Google Search Console: its HTML tag. App updates: a try of 1.44.1 on the phone (a new Qur'an dua's audio, a shared dua's link).
- Old promo campaign (34 posts): ended, it shows the old app; media deleted (owner). The Notion calendar still lists it with dead links: offer to mark those posts "Don't post".
- IslamHouse licence: reply recorded (`docs/islamhouse-licence-request.md`), credits done.
- Play release on hold (no budget, 1 Nov): "Needs doing" in `docs/play-store.md`. Empty `source_1_no` (5 rows) and widget QA left (5.4c, 5.4 legacy, a third-party launcher): history, "Closed open-work items".

Not to do: the Wear OS app (owner, 31 Oct); an iPhone/iPad version (owner, 22 Dec, after hearing the cost and limits); deleting count notes inside duas (after_salah_01/04, sleep_08, fear_05, news_05).

## Sessions

- Clearing routine: the `session-clear` skill. CI details (#350): history. `115-whats-new-font200` and `115-whats-new-dark` sometimes record blank (9 KB): restore the old one.
- Last session: cloud, 18 to 28 Dec (session_01W2ZFMsFLyhveJYKUstp4CY): releases 1.34.2 to 1.44.0, the promo film, the masjid art, the widgets, the 3D website; the carousels; #449 to #525. Older: history, "Sessions (archive)".

## Session setup (cloud)

- Content tests run from `tools/`: `cd tools && python3 -m unittest discover -s .`. Design tests: `./gradlew :design:testDebugUnitTest`.
- Whisper venv, Gradle and proxy quirks: history, "Cloud setup, details". Rendering a design page: Playwright is installed (`require('playwright')`); write the script to a file and run it from `/tmp`.
