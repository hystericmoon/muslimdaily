"""home.py [en]: the film's home screen from the recorded widgets (capture/ZzWidgetTest) to rec/home, and the 16 colours and dua tab stills to img/."""
import math, os, sys
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont, ImageOps
en = sys.argv[1:] == ["en"]
here = Path(__file__).parent
rec = Path("/tmp/film-en" if en else "/tmp/film")
img = here / ("img-en" if en else "img")
font = next((here / "../..").resolve().glob("**/res/font/*lus*akarta*.ttf"))
INK = (18, 33, 31)

def bar(im, clock, ink):
    """A plain Android status bar on a 960 px wide screen, as in film.html."""
    k = 4; o = Image.new("RGBA", (960 * k, 96 * k), (0, 0, 0, 0)); d = ImageDraw.Draw(o)
    f = ImageFont.truetype(str(font), 36 * k)
    try: f.set_variation_by_axes([600])
    except Exception: pass
    d.text((56 * k, 54 * k), clock, font=f, fill=ink, anchor="lm")
    x, y = 900, 54
    d.rounded_rectangle([(x - 46) * k, (y - 13) * k, x * k, (y + 13) * k], 7 * k, outline=ink, width=3 * k)
    d.rounded_rectangle([(x - 41) * k, (y - 8) * k, (x - 12) * k, (y + 8) * k], 3 * k, fill=ink)
    d.rectangle([(x + 2) * k, (y - 5) * k, (x + 5) * k, (y + 5) * k], fill=ink)
    x -= 78; r = 26
    d.pieslice([(x - r) * k, (y + 14 - r) * k, (x + r) * k, (y + 14 + r) * k], 225, 315, fill=ink)
    x -= 68
    for i in range(4): d.rounded_rectangle([(x + i * 9) * k, (y + 13 - 7 * (i + 1)) * k, (x + i * 9 + 6) * k, (y + 13) * k], 2 * k, fill=ink)
    o = o.resize((960, 96), Image.LANCZOS); im.paste(o, (0, 0), o)

for p in sorted((rec / "still").glob("*.png")):
    s = Image.open(p).convert("RGB")
    if p.stem.startswith("library"): s.save(img / f"{p.stem}.webp", quality=92); continue
    im = Image.new("RGB", (960, 2160)); im.paste(s.crop((0, 0, 960, 4)).resize((960, 96)), (0, 0)); im.paste(s, (0, 96))
    bar(im, "07:00" if en else "07.00", (240, 245, 245) if sum(s.getpixel((480, 2))) < 380 else INK)
    im.resize((1080, 2430), Image.LANCZOS).crop((0, 0, 1080, 2412)).save(img / f"{p.stem}.webp", quality=90)

# wallpaper, app icon
W, H = 960, 2160
g = Image.new("RGB", (1, H))
for y in range(H): g.putpixel((0, y), tuple(round(a + (b - a) * y / H) for a, b in zip((214, 232, 233), (247, 250, 250))))
back = g.resize((W, H)); a = Image.open(here / "art/art-arch.webp").convert("RGBA"); a = a.resize((1180, round(a.height * 1180 / a.width)), Image.LANCZOS); back.paste(a, ((W - 1180) // 2, 1080), a)
def widget(n, m):
    s = Image.open(rec / "widget" / f"{n}-{m:04d}.png").convert("RGBA"); return s.resize((880, round(s.height * 880 / s.width)), Image.LANCZOS)
wh = widget("arch", 310).height; y1 = 170; y2 = y1 + wh + 36; y3 = y2 + wh + 36
ic = Image.open(here / "../../docs/brand/adwam-app-icon-512.png").convert("RGBA").resize((150, 150), Image.LANCZOS)
q = Image.new("L", (600, 600), 0); ImageDraw.Draw(q).rounded_rectangle([0, 0, 599, 599], 150, fill=255); ic.putalpha(q.resize((150, 150), Image.LANCZOS)); back.paste(ic, (70, y3 + 24), ic)
f = ImageFont.truetype(str(font), 30)
try: f.set_variation_by_axes([600])
except Exception: pass
ImageDraw.Draw(back).text((145, y3 + 204), "Adwam", font=f, fill=INK, anchor="mm")
out = rec / "home"; out.mkdir(exist_ok=True); done = {}
for n in range(340):
    t = 9.4 + n / 60; m = int(310 + 850 * (.5 - math.cos(math.pi * min(1, max(0, (t - 10.6) / 3))) / 2) + .5); p = out / f"{n:03d}.png"
    p.unlink(missing_ok=True)
    if m in done: p.symlink_to(done[m]); continue
    have = sorted((abs(int(x.stem[-4:]) - m), int(x.stem[-4:])) for x in (rec / "widget").glob("arch-*.png"))[0]
    assert have[0] <= 1, m
    im = back.copy()
    for k, y in (("arch", y1), ("cards", y2)): s = widget(k, have[1]); im.paste(s, (40, y), s)
    im.crop((0, 96, W, H)).save(p); done[m] = p.name
