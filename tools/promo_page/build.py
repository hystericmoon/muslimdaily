"""Build the promo downloads page from the files on origin/promo-assets. See README.md."""
import base64, html, io, re, subprocess, sys, tempfile
from pathlib import Path
from PIL import Image

HERE = Path(__file__).parent; ROOT = HERE.parent.parent; SITE = "--site" in sys.argv   # --site: the public page at /promo on the website
OUT = ROOT / "site3d/promo" if SITE else Path(sys.argv[1]); (OUT / "img").mkdir(parents=True, exist_ok=True)
REF = "origin/promo-assets"; WEB = "https://github.com/hystericmoon/muslimdaily"; RAW = WEB + "/raw/promo-assets/"
LANGS = (("id", "Indonesian"), ("en", "English"))
SETS = (("features", "Features", "The whole app in eight slides", ""), ("prayer", "Prayer times", "Daily times, the month and reminders", "14 January"),
        ("widgets", "Widgets", "Three home screen widgets", "21 January"), ("ramadan", "Ramadan", "Iftar, suhur and the last ten nights", "28 January"),
        ("dhikr", "Dhikr", "Morning and evening adhkar", "4 February"), ("duas", "Duas", "250+ duas with their sources", "11 February"),
        ("qibla", "Qibla and mosques", "The compass and nearby mosques", "18 February"), ("artwork", "Artwork", "Masjid art, shapes and colours", ""),
        ("memorising", "Memorising", "The four steps for learning a dua", ""))
FILMS = (("vertical", "Vertical", "Reels, TikTok, Shorts · 1080 × 1920"), ("square", "Square", "Feed posts · 1080 × 1080"),
         ("widescreen", "Widescreen", "YouTube, LinkedIn · 1920 × 1080"))

def git(*a): return subprocess.run(["git", "-C", str(ROOT), *a], check=True, capture_output=True).stdout
size = {p: int(s) for s, p in (re.match(r"\S+ \S+ \S+ +(\d+)\t(.*)", l).groups() for l in git("ls-tree", "-r", "-l", REF).decode().splitlines())}
mb = lambda n: f"{n / 1e6:.0f} MB"
e = html.escape
alt = (ROOT / "tools/promo_carousel/alt-text.md").read_text(); caps = (ROOT / "tools/promo_carousel/captions-sets.md").read_text()
story = git("show", f"{REF}:captions.md").decode(); film = (ROOT / "tools/promo_film/captions.md").read_text()

def alts(key, lang):
    part = alt.split("\n# ")[0] if key == "features" else alt.split(f"\n# {key.capitalize()} set")[1].split("\n# ")[0]
    got = re.findall(r"^\d\. (.*)$", part.split(f"## {lang}")[1].split("\n## ")[0], re.M); assert len(got) == 8, (key, lang); return got
def caption(key, app, lang):
    if key == "features": return story.split(f"## {app} ({lang})")[1].split("```")[1].strip()
    return caps.split(f"## {key.capitalize()} set")[1].split(f"### {app} ({lang})")[1].split("\n## ")[0].split("\n### ")[0].strip()
def section(text, head): return re.sub(r"(?<!\n)\n(?!\n)", " ", text.split(f"## {head}")[1].split("\n## ")[0].strip())
n = 0
def text(label, body):   # the words stay selectable, so a blocked copy button is not a dead end
    global n; n += 1
    return f'<details><summary>{label}</summary><button type="button" data-copy="t{n}" aria-label="Copy: {label}">Copy</button><pre id="t{n}">{e(body)}</pre></details>'
def get(path, label, bytes_, name, cls=""): return f'<a class="get {cls}" href="{path}" aria-label="Download {e(name)}, {mb(bytes_)}">{label}<small>{mb(bytes_)}</small></a>'

films = ""
with tempfile.TemporaryDirectory() as tmp:
    for key, title, use in FILMS:
        links = ""
        for code, lang in LANGS:
            p = f"films/adwam-{key}-{lang.lower()}.mp4"; links += get(RAW + p, lang, size[p], f"{title} film, {lang}")
        v = Path(tmp) / f"{key}.mp4"; v.write_bytes(git("show", f"{REF}:films/adwam-{key}-indonesian.mp4"))
        png = subprocess.run(["ffmpeg", "-v", "error", "-ss", "8", "-i", str(v), "-frames:v", "1", "-f", "image2pipe", "-c:v", "png", "-"], check=True, capture_output=True).stdout
        im = Image.open(io.BytesIO(png)).convert("RGB"); im.thumbnail((720, 720), Image.LANCZOS); im.save(OUT / "img" / f"film-{key}.webp", quality=86)
        films += f'<article class="film {key}"><img src="img/film-{key}.webp" alt="" width="{im.width}" height="{im.height}"><div><h3>{title}</h3><p>{use}</p><div class="gets">{links}</div></div></article>'

out = ""
for key, title, note, date in SETS:
    if date and not SITE: note += f" · planned for {date}"   # the posting plan stays off the public page
    rows = ""
    for code, lang in LANGS:
        d = f"carousel-{key}/{lang.lower()}"; files = [f"{d}/adwam-{'' if key == 'features' else key + '-'}{code}-{i}.png" for i in range(1, 9)]
        tree = git("rev-parse", f"{REF}:{d}").decode().strip(); a = alts(key, lang); thumbs = ""
        for i, p in enumerate(files):
            w = f"img/{key}-{code}-{i + 1}.webp"; Image.open(io.BytesIO(git("show", f"{REF}:{p}"))).convert("RGB").resize((288, 360), Image.LANCZOS).save(OUT / w, quality=84)
            thumbs += f'<a href="{RAW + p}" aria-label="Open {title} slide {i + 1}, {lang}, full size"><img src="{w}" alt="" width="288" height="360" loading="lazy"></a>'
        gets = get(f"{WEB}/archive/{tree}.zip", "Images (ZIP)", sum(size[p] for p in files), f"{title} images, {lang}, ZIP")
        if code == "en": p = f"carousel-{key}/adwam-{key}-linkedin.pdf"; gets += get(RAW + p, "LinkedIn PDF", size[p], f"{title} LinkedIn PDF, English", "pdf")
        app = "Instagram" if code == "id" else "LinkedIn"
        rows += f'<div class="row"><div class="bar"><h3>{lang}</h3><div class="gets">{gets}</div></div><div class="thumbs">{thumbs}</div><div class="texts">{text(f"{app} caption", caption(key, app, lang))}{text("Alt text, " + lang, chr(10).join(f"{i}. {t}" for i, t in enumerate(a, 1)))}</div></div>'
    out += f'<section class="set band" id="{key}"><header><h2>{title}</h2><p>{note}</p></header>{rows}</section>'

page = (HERE / "page.html").read_text()
for k, v in {"FILMS": films, "FILMTEXT": text("Caption for Reels, TikTok and Shorts", section(film, "Reels, TikTok, Shorts (vertical)")) + text("YouTube title, description and chapters", film.split("## YouTube (widescreen)")[1].split("\n## ")[0].strip().replace(" (YouTube needs at least 10 seconds each)", "")),
             "SETS": out, "LOGO": re.sub(r"<\?xml.*?\?>", "", (ROOT / "docs/brand/adwam-lockup-latin.svg").read_text()),
             "NAV": "".join(f'<a href="#{k}">{t}</a>' for k, t in (("films", "Film"), *((s[0], s[1]) for s in SETS)))}.items(): page = page.replace(f"<!--{k}-->", v)
if SITE:   # its own files instead of inlined ones; absolute, because the host serves /promo without a trailing slash
    page = page.replace('src="img/', 'src="/promo/img/')
    page = re.sub(r'<meta name="claude:search".*?>', '<meta name="robots" content="noindex">\n<link rel="icon" href="/mark.svg" type="image/svg+xml">', page)
    page = re.sub(r'<link rel="stylesheet" href="https://fonts.*?>', '<style>@font-face{font-family:"Plus Jakarta Sans";src:url(/fonts/plus-jakarta-sans.woff2) format("woff2");font-weight:200 800;font-display:swap}</style>', page)
    page = re.sub(r"(<svg.*?</svg>)", r'<a class="home" href="/" aria-label="Adwam website">\1</a>', page, count=1, flags=re.S)
else: page = re.sub(r'src="(img/[^"]+)"', lambda m: 'src="data:image/webp;base64,' + base64.b64encode((OUT / m[1]).read_bytes()).decode() + '"', page)   # one file to publish
(OUT / "index.html").write_text(page); print("ok", len(size), "files on", REF)
