# The carousel sets (sets.json): app captures -> scr/*.png with a status bar, and shots.json for phone.py.
# CAROUSEL_DIR=... python tools/promo_carousel/sets_shots.py   (captures: ZzCarouselSetsTest.kt.txt -> /tmp/carousel-cap)
import json, os, sys
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFont
ROOT = Path(__file__).resolve().parents[2]; sys.path.insert(0, str(ROOT / "tools/site3d"))
from screens import FONT, INK, PALE, SHAPES, bar, full
B = Path(os.environ["CAROUSEL_DIR"]); CAP = Path("/tmp/carousel-cap"); SITE = ROOT / "site3d/screens"
# x, y, z, width, rotation; one body render per pose, shared by every slide and language that uses it
POSES = {
    "left": [[545, 1080, 0, 560, [-10, -24, 7]]], "right": [[540, 1080, 0, 560, [-12, 24, -8]]],
    "two": [[300, 1000, 0, 450, [-8, 22, -5]], [785, 1070, .6, 450, [-8, -20, 5]]],
    "hang": [[540, 280, 0, 560, [10, -22, -6]]], "whole": [[540, 882, 0, 410, [-8, -16, 4]]], "end": [[540, 1385, 0, 520, [-12, 22, -7]]],
    "three": [[215, 1140, 0, 390, [-8, 22, -6]], [865, 1140, 0, 390, [-8, -20, 6]], [540, 1060, 1.8, 410, [-10, 12, -3]]],
}
# the status bar shows the time each screen was captured at; anything else was at 16.10
CLOCK = {"art": "19.40", "pr": "11.40", "pr-forbid": "16.30", "ra": "17.40", "ra-suhur": "03.30", "ra-night": "20.30", "ra-prep": "16.10", "ra-fasting": "16.10",
         "dh": "05.10", "dh-evening": "16.10", "dh-only": "20.30", "qi": "11.40", "qi-star-dark": "18.40", "du": "16.10", "du-read-dark": "18.40"}
def clock(n): return next((CLOCK[k] for k in sorted(CLOCK, key=len, reverse=True) if n.startswith(k)), "16.10")
def today(lang, colour, mode, shape):   # the website's capture with another shape put into its art area
    im = Image.open(SITE / lang / f"c-{colour}-{mode}.webp").convert("RGB")
    if shape != "arch":
        s = Image.open(SITE / lang / f"c-{colour}-{mode}-art.webp").convert("RGB"); w, h = s.width // 3, s.height // 2; i = SHAPES.index(shape)
        im.paste(s.crop((i % 3 * w, i // 3 * h, i % 3 * w + w, i // 3 * h + h)).resize((960, 1100), Image.LANCZOS), (0, 96))
    return im
# A plain home screen with the real widgets on it: name, clock, wallpaper art, its two colours, [(widget, top)], where the app icon sits
HOMES = [
    ("wi-home", "08.30", "coral-arch", ("#fbd9cb", "#fff3ee"), [("arch", 190), ("cards", 660)], 1130),
    ("wi-arch", "16.10", "coral-ogee", ("#fbd9cb", "#fff3ee"), [("arch-tall", 260)], 960),
    ("wi-cards", "16.10", "coral-star", ("#fbd9cb", "#fff3ee"), [("cards-tall", 260)], 960),
    ("wi-horizon", "16.10", "coral-gate", ("#fbd9cb", "#fff3ee"), [("horizon-tall", 260)], 960),
    ("wi-clock", "16.10", "coral-arch", ("#fbd9cb", "#fff3ee"), [("horizon", 260)], 740), ("wi-next", "16.10", "coral-arch", ("#fbd9cb", "#fff3ee"), [("horizon-next", 260)], 740),
    ("wi-clear", "20.30", "coral-arch-dark", ("#2a1210", "#5a2a22"), [("clear-horizon", 1020), ("clear-cards", 1490)], 700),
    ("wi-green", "08.30", "green-arch", ("#d5ebd9", "#f3faf4"), [("arch-green", 260), ("cards-green", 730)], 1200),
    ("wi-purple", "08.30", "purple-arch", ("#e4d9f5", "#f8f4fd"), [("arch-purple", 260), ("cards-purple", 730)], 1200),
    ("wi-sand", "08.30", "sand-arcade", ("#f1e4c4", "#fcf7ea"), [("arch-sand", 260), ("cards-sand", 730)], 1200),
    ("wi-dark", "20.30", "coral-arch-dark", ("#2a1210", "#4a221c"), [("arch-dark", 190), ("cards-dark", 660)], 1130),
]
def home(lang, time, art, colours, widgets, icon_y):
    a, b = (np.array([int(c[i:i + 2], 16) for i in (1, 3, 5)], float) for c in colours); t = np.linspace(0, 1, 2160)[:, None, None]
    im = Image.fromarray(np.broadcast_to(a + (b - a) * t, (2160, 960, 3)).round().astype("uint8")).convert("RGB")
    w = Image.open(CAP / "art" / f"{art}.png").convert("RGBA"); w = w.resize((1240, round(w.height * 1240 / w.width)), Image.LANCZOS); 
    clear = widgets[0][0].startswith("clear")   # there the art is dimmed, so the text over it stays readable; elsewhere it starts under the icon
    if clear: w.putalpha(w.getchannel("A").point(lambda v: round(v * .6)))
    im.paste(w, (-140, 900 if clear else icon_y + 215), w)
    for n, y in widgets:
        s = Image.open(CAP / "widget" / f"{lang}-{n}.png").convert("RGBA"); s = s.resize((872, round(s.height * 872 / s.width)), Image.LANCZOS); im.paste(s, (44, y), s)
    ic = Image.open(ROOT / "docs/brand/adwam-app-icon-512.png").convert("RGBA").resize((140, 140), Image.LANCZOS); m = Image.new("L", (560, 560), 0); ImageDraw.Draw(m).rounded_rectangle([0, 0, 559, 559], 140, fill=255)
    ink = PALE if sum(a) < 380 else INK; im.paste(ic, (80, icon_y), m.resize((140, 140), Image.LANCZOS)); f = ImageFont.truetype(FONT, 30); f.set_variation_by_axes([600]); ImageDraw.Draw(im).text((150, icon_y + 170), "Adwam", font=f, fill=ink, anchor="mm")
    bar(im, time if lang == "id" else time.replace(".", ":"), ink); return im
if __name__ == "__main__":
    (B / "scr").mkdir(parents=True, exist_ok=True); (B / "r3").mkdir(exist_ok=True); (B / "up").mkdir(exist_ok=True)
    sets = json.loads((Path(__file__).parent / "sets.json").read_text()); shots = {"pose-" + p: [["id-iftar", *q] for q in v] for p, v in POSES.items()}
    for lang in ("id", "en"):
        S = lambda n, im: im.save(B / "scr" / f"{lang}-{n}.png")
        for p in (CAP / lang).glob("*.png"): S(p.stem, full(p, clock(p.stem), lang))
        for n, *h in HOMES: S(n, home(lang, *h))
        S("cover-purple", today(lang, "purple", "light", "star")); S("cover-teal", today(lang, "teal", "light", "arch")); S("cover-coral", today(lang, "coral", "light", "striped"))
        S("today-light", today(lang, "indigo", "light", "ogee")); S("today-dark", today(lang, "indigo", "dark", "ogee")); S("iftar", Image.open(SITE / lang / "iftar.webp").convert("RGB"))
        for name in (k for k in sets if k != "end"):
            for i, s in enumerate(sets[name]["slides"], 1):
                scr = s["screens"] if s["pose"] != "three" else [s["screens"][k] for k in (0, 2, 1)]
                shots[f"{lang}-{name}-{i}"] = [[f"{lang}-{n}", *q] for n, q in zip(scr, POSES[s["pose"]])]
    (B / "shots.json").write_text(json.dumps(shots)); print(len(shots), "shots")
