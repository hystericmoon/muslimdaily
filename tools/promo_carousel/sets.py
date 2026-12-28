# The finished slides of the carousel sets: phones + words -> sets/<set>/<language>/*.png (2160x2700)
# CAROUSEL_DIR=... python tools/promo_carousel/sets.py [--pre] [artwork-3 ...]   (after sets_shots.py and phone.py)
import base64, io, json, os, subprocess, sys, tempfile
from pathlib import Path
import numpy as np
from PIL import Image
ROOT = Path(__file__).resolve().parents[2]; B = Path(os.environ["CAROUSEL_DIR"]); PRE = "pre-" if "--pre" in sys.argv else ""; only = [a for a in sys.argv[1:] if a[0] != "-"]
SETS = json.loads((Path(__file__).parent / "sets.json").read_text()); LANG = {"id": "indonesian", "en": "english"}
INK, SUB = "#12211f", "#2f3a38"

def lum(h): c = [int(h[i:i + 2], 16) / 255 for i in (1, 3, 5)]; c = [v / 12.92 if v <= .04045 else ((v + .055) / 1.055) ** 2.4 for v in c]; return .2126 * c[0] + .7152 * c[1] + .0722 * c[2]
def contrast(a, b): x, y = sorted((lum(a), lum(b)), reverse=True); return (x + .05) / (y + .05)
def uri(im, size=None):
    b = io.BytesIO(); im.save(b, "WEBP", quality=92, method=2); return "data:image/webp;base64," + base64.b64encode(b.getvalue()).decode()
def phones(name, pose):   # the body render with the screens laid over it
    s = np.asarray(Image.open(B / f"r3/scr-{name}.png").convert("RGBA")).astype("float32") / 255; h, w = s.shape[:2]
    b = np.asarray(Image.open(B / f"r3/{PRE}b-pose-{pose}.png").convert("RGBA").resize((w, h), Image.LANCZOS)).astype("float32") / 255
    sa = s[..., 3:]; col = b[..., :3] * b[..., 3:] * (1 - sa * .9) + s[..., :3] * sa; a = np.maximum(np.clip((b[..., 3:] - .05) / .95, 0, 1), sa)
    return Image.fromarray((np.dstack([np.clip(col / np.maximum(a, 1e-4), 0, 1), a]) * 255).round().astype("uint8"))
def face(p): return "data:font/woff2;base64," + base64.b64encode((ROOT / p).read_bytes()).decode()
def slide(name, n, s, lang):
    dark = s.get("dark"); ink, sub = ("#ffffff", "#dfe2ff") if dark else (INK, SUB); hang = s["pose"] == "hang"
    for c in (ink, sub): assert contrast(c, s["ground"]) >= 4.5, (name, n, c)
    art = uri(Image.open(f"/tmp/carousel-cap/art/{s['art']}.png")); ph = uri(phones(f"{lang}-{name}-{n}", s["pose"])); dy = s.get("dy", 0)
    top, size = {"end": (760, 1000), "hang": (-330, 1130), "three": (560, 1060)}.get(s["pose"], (430 + dy, 1130)); top = s.get("art_top", top); end = SETS["end"]
    logo = f'<img src="data:image/svg+xml;base64,{base64.b64encode((ROOT / "docs/brand/adwam-lockup-latin.svg").read_bytes()).decode()}" style="width:232px;margin-bottom:12px">' if s.get("logo") else ""
    chips = '<div class="chips">' + "".join(f"<b>{c}</b>" for c in s["chips"]) + "</div>" if s.get("chips") else ""
    last = f'<p class="end">{end[lang]}</p><p class="end url">{end["address"]}</p><p class="end url mail">{end["email"]}</p>' if s.get("address") else ""
    h1, p = s[lang]
    return f"""<section style="background:{s['ground']};color:{ink}"><img class="art" src="{art}" style="top:{top}px;width:{size}px;margin-left:{-size // 2}px;opacity:{.8 if dark else .62}">
<img class="ph" src="{ph}" style="top:{dy}px;transform:scale({s.get('zoom', 1)})"><div class="t" style="{'top:970px' if hang else 'top:80px'}">{logo}<h1 style="font-size:{s.get('h1_' + lang) or (108 if s.get('logo') else 100)}px">{h1}</h1><p style="color:{sub}">{p}</p>{chips}{last}</div></section>"""
CSS = f"""@font-face{{font-family:P;src:url({face('site3d/fonts/plus-jakarta-sans.woff2')});font-weight:200 800}}*{{margin:0;box-sizing:border-box}}body{{font-family:P}}
section{{position:relative;width:1080px;height:1350px;overflow:hidden}}.art{{position:absolute;left:50%}}.ph{{position:absolute;left:0;width:1080px;height:1350px;transform-origin:50% 100%}}
.t{{position:absolute;left:80px;width:920px;display:flex;flex-direction:column;align-items:flex-start;gap:22px}}h1{{line-height:1.05;letter-spacing:-.035em;word-spacing:.05em;font-weight:800;text-wrap:balance}}
p{{font-size:48px;line-height:1.28;font-weight:500;text-wrap:balance;letter-spacing:-.01em}}.chips{{display:flex;gap:18px}}.chips b{{min-width:112px;height:112px;border-radius:56px;background:{INK};color:#fff;font-size:52px;font-weight:700;display:grid;place-items:center}}
.end{{font-weight:700}}.url{{margin-top:-18px;font-weight:700}}.mail{{font-weight:500}}"""
SHOT = """const{chromium}=require('playwright'),fs=require('fs');(async()=>{const j=JSON.parse(fs.readFileSync(process.argv[2]));const b=await chromium.launch();
await Promise.all([0,1].map(async k=>{const p=await b.newPage({viewport:{width:1080,height:1350},deviceScaleFactor:j.scale});for(let i=k;i<j.pages.length;i+=2){await p.goto('file://'+j.pages[i][0]);await p.evaluate(()=>document.fonts.ready.then(()=>Promise.all([...document.images].map(i=>i.decode()))));
const bad=await p.evaluate(()=>{const t=document.querySelector('.t');const r=[];for(const e of t.children)if(e.scrollWidth>t.clientWidth+1||e.getBoundingClientRect().right>1010)r.push(e.textContent);return r});if(bad.length)console.log('TOO WIDE',j.pages[i][1],bad);
await p.screenshot({path:j.pages[i][1]})}}));await b.close()})()"""
if __name__ == "__main__":
    with tempfile.TemporaryDirectory() as t:
        pages = []
        for name in (k for k in SETS if k != "end"):
            for n, s in enumerate(SETS[name]["slides"], 1):
                if only and f"{name}-{n}" not in only: continue
                for lang in LANG:
                    if not (B / f"r3/scr-{lang}-{name}-{n}.png").exists(): print("not rendered:", lang, name, n); continue
                    f = Path(t) / f"{name}-{n}-{lang}.html"; f.write_text(f'<!doctype html><html lang="{lang}"><meta charset=utf-8><style>{CSS}</style>{slide(name, n, s, lang)}')
                    o = B / "sets" / f"{PRE}carousel-{name}" / LANG[lang]; o.mkdir(parents=True, exist_ok=True); pages.append([str(f), str(o / f"adwam-{name}-{lang}-{n}.png")])
        (Path(t) / "j.json").write_text(json.dumps({"scale": 1 if PRE else 2, "pages": pages})); (Path(t) / "s.js").write_text(SHOT)
        subprocess.run(["node", t + "/s.js", t + "/j.json"], check=True); print(len(pages), "slides")
