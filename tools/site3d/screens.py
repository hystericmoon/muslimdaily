# The app screens on the website's phone: site3d/screens/<lang>/*.webp and site3d/screens/screens.js.
# python tools/site3d/screens.py   (needs the film's recordings in /tmp/film and /tmp/film-en, see
# tools/promo_film/README.md, and the 16 colours in /tmp/site3d-cap, see ZzSiteThemesTest.kt.txt)
# Every picture is a capture of the real app; only the phone's status bar is drawn here.
import json, math, sys
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path
from PIL import Image, ImageChops, ImageDraw, ImageFont
ROOT = Path(__file__).resolve().parents[2]; OUT = ROOT / "site3d/screens"
FONT = str(next(ROOT.glob("**/res/font/*lus*akarta*.ttf"))); INK = (18, 33, 31); PALE = (240, 245, 245)
REC = {"id": Path("/tmp/film"), "en": Path("/tmp/film-en")}; CAP = Path("/tmp/site3d-cap")

def io(x): return 8 * x ** 4 if x < .5 else 1 - (-2 * x + 2) ** 4 / 2          # the film's easing
def qibla(deg):                                                                    # frame that shows "turn <deg>"
    lo, hi = 0., 1.
    for _ in range(40):
        m = (lo + hi) / 2; lo, hi = (m, hi) if 74 * (1 - io(m)) > deg else (lo, m)
    return min(215, round((22.4 + 1.95 * lo - 21.4) * 60) + (3 if deg == 0 else 0))
def home(minute): return min(range(340), key=lambda n: abs(310 + 850 * (.5 - math.cos(math.pi * min(1, max(0, (9.4 + n / 60 - 10.6) / 3))) / 2) - minute))

# key: (recording, first frame, clock); a list of frames makes a sequence that the page steps through
ONE = {
    "salat": ("salat", 0, "11.40"), "month": ("timetable", 251, "11.40"), "remind": ("salat", 280, "11.40"),
    "run": ("run", 308, "05.02"), "mosque": ("mosque", 0, "11.51"), "check": ("mem", 300, "16.12"), "hear": ("mem", 60, "16.10"),
    "iftar": ("ram-dark", 0, "17.40"), "nights": ("ram-lastten", 0, "20.30"), "fasting": ("fasting", 0, "18.05"), "dates": ("islamic", 0, "18.06"),
    "library": ("library", 0, "20.05"), "search": ("search", 230, "20.06"), "routine": ("routine-edit", 0, "20.08"),
}
SEQ = {
    "count": ("dhikr", [60, 80, 100, 118, 136, 156, 200], "05.10"),
    "listen": ("detail", [0, 100, 150, 200, 300], "05.04"),
    "qibla": ("qibla", [qibla(d) for d in range(74, -1, -2)], "11.52"),
    "home": ("home", [home(m) for m in range(310, 1161, 34)], None),
    "recall": ("mem", [130, 199, 240], "16.11"),
}
COLOURS = "monochrome green blue purple red burgundy teal mocha sand indigo sage rose lavender peach lilac coral".split()

SHAPES = "arch ogee star arcade striped gate".split()
ART = {"id": [0, 96, 960, 1100], "en": [0, 96, 960, 1100]}                    # where the art shows: x, y, width, height

def bar(im, clock, ink):
    k = 4; o = Image.new("RGBA", (960 * k, 96 * k), (0, 0, 0, 0)); d = ImageDraw.Draw(o); f = ImageFont.truetype(FONT, 36 * k)
    try: f.set_variation_by_axes([600])
    except Exception: pass
    d.text((56 * k, 54 * k), clock, font=f, fill=ink, anchor="lm"); x, y = 900, 54
    d.rounded_rectangle([(x - 46) * k, (y - 13) * k, x * k, (y + 13) * k], 7 * k, outline=ink, width=3 * k)
    d.rounded_rectangle([(x - 41) * k, (y - 8) * k, (x - 12) * k, (y + 8) * k], 3 * k, fill=ink); d.rectangle([(x + 2) * k, (y - 5) * k, (x + 5) * k, (y + 5) * k], fill=ink)
    x -= 78; d.pieslice([(x - 26) * k, (y - 12) * k, (x + 26) * k, (y + 40) * k], 225, 315, fill=ink); x -= 68
    for i in range(4): d.rounded_rectangle([(x + i * 9) * k, (y + 13 - 7 * (i + 1)) * k, (x + i * 9 + 6) * k, (y + 13) * k], 2 * k, fill=ink)
    o = o.resize((960, 96), Image.LANCZOS); im.paste(o, (0, 0), o)
def full(path, clock, lang):
    s = Image.open(path).convert("RGB"); im = Image.new("RGB", (960, 2160))
    im.paste(s.crop((0, 0, 960, 14)).resize((960, 1), Image.BOX).resize((40, 1), Image.BOX).resize((960, 96), Image.BICUBIC), (0, 0)); im.paste(s, (0, 96))
    if clock: bar(im, clock if lang == "id" else clock.replace(".", ":"), PALE if sum(s.getpixel((480, 2))) < 380 else INK)
    return im
def clock_at(m, lang): return f"{m // 60:02d}{'.' if lang == 'id' else ':'}{m % 60:02d}"

def one(job):
    lang, key = job; d = OUT / lang; d.mkdir(parents=True, exist_ok=True)
    if key in ONE: rec, n, c = ONE[key]; full(REC[lang] / rec / f"{n:03d}.png", c, lang).save(d / f"{key}.webp", quality=76, method=6); return key, None
    if key.startswith("c-"):   # the screen with the first shape, and the part the masjid art shines through in all six, 3 x 2
        ims = [full(CAP / lang / f"{key[2:]}-{s}.png", "19.40", lang) for s in SHAPES]; ims[0].save(d / f"{key}.webp", quality=72, method=6)
        x, y, w, h = ART[lang]; k = 720 / 960; w2, h2 = round(w * k), round(h * k); sheet = Image.new("RGB", (w2 * 3, h2 * 2))
        for i, im in enumerate(ims):
            sheet.paste(im.crop((x, y, x + w, y + h)).resize((w2, h2), Image.LANCZOS), (i % 3 * w2, i // 3 * h2))
            out = ImageChops.difference(ims[0], im).convert("L").point(lambda v: 255 * (v > 10)); out.paste(0, (x, y, x + w, y + h))
            assert not out.getbbox(), (lang, key, i, out.getbbox())
        sheet.save(d / f"{key}-art.webp", quality=74, method=6); return key, None
    rec, frames, c = SEQ[key]
    ims = [full(REC[lang] / rec / f"{n:03d}.png", c, lang) for n in frames]
    if key == "home":
        for i, im in enumerate(ims): im.paste((214, 232, 233), (0, 0, 960, 96)); bar(im, clock_at(310 + 34 * i, lang), INK)
    a = ims[0]; box = None
    for b in ims[1:]:
        x = ImageChops.difference(a, b).convert("L").point(lambda v: 255 * (v > 8)).getbbox()
        box = x if box is None else (min(box[0], x[0]), min(box[1], x[1]), max(box[2], x[2]), max(box[3], x[3]))
    box = (box[0] // 8 * 8, box[1] // 8 * 8, min(960, -(-box[2] // 8) * 8), min(2160, -(-box[3] // 8) * 8))
    a.save(d / f"{key}.webp", quality=76, method=6)
    for i, b in enumerate(ims): b.crop(box).save(d / f"{key}-{i}.webp", quality=66 if len(ims) > 10 else 74, method=6)
    return key, {"box": [box[0], box[1], box[2] - box[0], box[3] - box[1]], "n": len(ims)}

if __name__ == "__main__":
    keys = sys.argv[1:] or [*ONE, *SEQ, *(f"c-{c}-{m}" for c in COLOURS for m in ("light", "dark"))]
    seq = {"id": {}, "en": {}}
    with ProcessPoolExecutor(4) as pool:
        jobs = [(l, k) for l in ("id", "en") for k in keys]
        for (l, _), (k, s) in zip(jobs, pool.map(one, jobs)):
            if s: seq[l][k] = s
    if not sys.argv[1:]: (OUT / "screens.js").write_text("// Written by tools/site3d/screens.py: where the moving part of each sequence sits on its 960 x 2160 screen.\nexport const SEQ = " + json.dumps(seq) + ";\n// Where the masjid art shows on the colour screens.\nexport const ART = " + json.dumps(ART) + ";\n")
