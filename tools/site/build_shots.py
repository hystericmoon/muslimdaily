"""Builds the site's images from real phone screenshots (tools/site/capture_phone.py).

Usage: python tools/site/build_shots.py PHONE_SHOT_DIR [OUT_DIR]

PHONE_SHOT_DIR holds 1080x2340 PNGs named NN-<screen>-<theme>-<light|dark>.png. The status bar
(top 110 px) and the gesture bar (bottom 60 px) are cropped off. Core shots are written at
720 px wide to OUT_DIR/<name>-<light|dark>.webp, the theme gallery at 480 px wide to
OUT_DIR/tema/<today|dzikir>-<theme>-<light|dark>.webp. The PNGs are never committed.

The Today shot stands in for the dzikir shot of any theme whose dzikir screenshot still has a
notification banner after the crop (see BANNER below); the page maps that slot to the Today image.
"""
import pathlib
import sys

from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parents[2]
TOP, BOTTOM = 110, 60  # status bar (icons end near y=75) and gesture bar (pill at y=2305..2325)
MODES = ("light", "dark")

# page name -> screenshot screen name (theme "default" is the monochrome theme)
CORE = {
    "today": "01-today",
    "shalat": "02-shalat",
    "dzikir": "03-dzikir-pagi",
    "hafalan": "04-hafalan",
    "puasa": "05-puasa",
    "dua": "06-dua-sumber",
    "kiblat": "07-kiblat",
    "masjid": "08-masjid",
    "rangkaian": "09-rangkaian-saya",
    "pengaturan": "11-pengaturan",
}
THEMES = ["default", "green", "blue", "purple", "red", "burgundy", "teal", "mocha", "sand",
          "indigo", "sage", "rose", "lavender", "peach", "lilac", "coral"]
GALLERY = {"today": "01-today", "dzikir": "03-dzikir-pagi"}
# Gallery shots whose notification banner survives the crop: not built; the page shows Today there.
BANNER = {("dzikir", "burgundy", "dark")}
# Home screen: only the widget is kept, so no app icons or folders of the phone are published.
WIDGET_BOX = (50, 170, 1030, 712)


def crop(im: Image.Image) -> Image.Image:
    return im.convert("RGB").crop((0, TOP, im.width, im.height - BOTTOM))


def save(im: Image.Image, width: int, path: pathlib.Path, quality: int = 80) -> None:
    im = im.resize((width, round(im.height * width / im.width)), Image.LANCZOS)
    path.parent.mkdir(parents=True, exist_ok=True)
    im.save(path, quality=quality, method=6)
    print(f"{path.relative_to(path.parents[1]) if path.parent.name == 'tema' else path.name}: {im.size} {path.stat().st_size // 1024} KB")


def main() -> None:
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    src = pathlib.Path(sys.argv[1])
    out = pathlib.Path(sys.argv[2]) if len(sys.argv) > 2 else ROOT / "site" / "shots"
    for old in out.rglob("*.webp"):
        old.unlink()
    for mode in MODES:
        for name, screen in CORE.items():
            save(crop(Image.open(src / f"{screen}-default-{mode}.png")), 720, out / f"{name}-{mode}.webp")
        home = Image.open(src / f"12-home-default-{mode}.png").convert("RGB").crop(WIDGET_BOX)
        save(home, 744, out / f"widget-{mode}.webp", quality=85)
        for theme in THEMES:
            for name, screen in GALLERY.items():
                if (name, theme, mode) in BANNER:
                    continue
                save(crop(Image.open(src / f"{screen}-{theme}-{mode}.png")), 480, out / "tema" / f"{name}-{theme}-{mode}.webp")


if __name__ == "__main__":
    main()
