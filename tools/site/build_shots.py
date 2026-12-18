"""Crops the site's app screenshots (CI, Indonesian, dark; docs/screenshots) to the page's images."""
import pathlib
import sys

from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parents[2]
SRC = ROOT / "docs" / "screenshots"
OUT = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else ROOT / "site" / "shots"

# Phone shots: top 1700 px of an 800 px wide screenshot, scaled to 560 wide.
PHONE = {
    "today": "269-today-schedule-method-dark.png",
    "prayers": "350-salat-tab-dark.png",
    "run": "31-run-counting-dark.png",
    "recall": "230-memorize-wasl-home-dark.png",
    "fasting": "96-fasting-month-dark.png",
    "dua": "64-real-sources-graded-dark.png",
}
# Feature cards: top 1200 px, scaled to 400 wide.
CARD = {
    "qibla": "291-qibla-wasl-aligned-dark.png",
    "masjid": "290-mosque-wasl-dark.png",
    "timetable": "293-timetable-wasl-month-dark.png",
    "counter": "295-dhikr-wasl-midway-dark.png",
    "routines": "301-wasl-library-routines-dark.png",
    "themes": "251-settings-color-theme-dark.png",
}
WIDGET = "300-horizon-4x2-day-dark.png"


def main() -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    for name, file in PHONE.items():
        im = Image.open(SRC / file).convert("RGB").crop((0, 0, 800, 1700)).resize((560, 1190), Image.LANCZOS)
        im.save(OUT / f"{name}.webp", quality=80, method=6)
    for name, file in CARD.items():
        im = Image.open(SRC / file).convert("RGB").crop((0, 0, 800, 1200)).resize((400, 600), Image.LANCZOS)
        im.save(OUT / f"{name}.webp", quality=80, method=6)
    Image.open(SRC / WIDGET).convert("RGB").resize((744, 372), Image.LANCZOS).save(OUT / "widget.webp", quality=88, method=6)


if __name__ == "__main__":
    main()
