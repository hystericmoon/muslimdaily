# The carousel sets (sets.json): app captures -> scr/*.png with a status bar, and shots.json for phone.py.
# CAROUSEL_DIR=... python tools/promo_carousel/sets_shots.py   (captures: ZzCarouselSetsTest.kt.txt -> /tmp/carousel-cap)
import json, os, sys
from pathlib import Path
from PIL import Image
ROOT = Path(__file__).resolve().parents[2]; sys.path.insert(0, str(ROOT / "tools/site3d"))
from screens import SHAPES, full
B = Path(os.environ["CAROUSEL_DIR"]); CAP = Path("/tmp/carousel-cap"); SITE = ROOT / "site3d/screens"
# x, y, z, width, rotation; one body render per pose, shared by every slide and language that uses it
POSES = {
    "left": [[545, 1080, 0, 560, [-10, -24, 7]]], "right": [[540, 1080, 0, 560, [-12, 24, -8]]],
    "two": [[300, 1000, 0, 450, [-8, 22, -5]], [785, 1070, .6, 450, [-8, -20, 5]]],
    "hang": [[540, 280, 0, 560, [10, -22, -6]]], "end": [[540, 1385, 0, 520, [-12, 22, -7]]],
    "three": [[215, 1140, 0, 390, [-8, 22, -6]], [865, 1140, 0, 390, [-8, -20, 6]], [540, 1060, 1.8, 410, [-10, 12, -3]]],
}
# the status bar shows the time each screen was captured at; anything else was at 16.10
CLOCK = {"art": "19.40", "pr": "11.40", "pr-forbid": "16.30", "ra": "17.40", "ra-suhur": "03.30", "ra-night": "20.30", "ra-prep": "16.10", "ra-fasting": "16.10"}
def clock(n): return next((CLOCK[k] for k in sorted(CLOCK, key=len, reverse=True) if n.startswith(k)), "16.10")
def today(lang, colour, mode, shape):   # the website's capture with another shape put into its art area
    im = Image.open(SITE / lang / f"c-{colour}-{mode}.webp").convert("RGB")
    if shape != "arch":
        s = Image.open(SITE / lang / f"c-{colour}-{mode}-art.webp").convert("RGB"); w, h = s.width // 3, s.height // 2; i = SHAPES.index(shape)
        im.paste(s.crop((i % 3 * w, i // 3 * h, i % 3 * w + w, i // 3 * h + h)).resize((960, 1100), Image.LANCZOS), (0, 96))
    return im
if __name__ == "__main__":
    (B / "scr").mkdir(parents=True, exist_ok=True); (B / "r3").mkdir(exist_ok=True); (B / "up").mkdir(exist_ok=True)
    sets = json.loads((Path(__file__).parent / "sets.json").read_text()); shots = {"pose-" + p: [["id-iftar", *q] for q in v] for p, v in POSES.items()}
    for lang in ("id", "en"):
        S = lambda n, im: im.save(B / "scr" / f"{lang}-{n}.png")
        for p in (CAP / lang).glob("*.png"): S(p.stem, full(p, clock(p.stem), lang))
        S("cover-purple", today(lang, "purple", "light", "star")); S("cover-teal", today(lang, "teal", "light", "arch")); S("cover-coral", today(lang, "coral", "light", "striped"))
        S("today-light", today(lang, "indigo", "light", "ogee")); S("today-dark", today(lang, "indigo", "dark", "ogee")); S("iftar", Image.open(SITE / lang / "iftar.webp").convert("RGB"))
        for name in (k for k in sets if k != "end"):
            for i, s in enumerate(sets[name]["slides"], 1):
                scr = s["screens"] if s["pose"] != "three" else [s["screens"][k] for k in (0, 2, 1)]
                shots[f"{lang}-{name}-{i}"] = [[f"{lang}-{n}", *q] for n, q in zip(scr, POSES[s["pose"]])]
    (B / "shots.json").write_text(json.dumps(shots)); print(len(shots), "shots")
