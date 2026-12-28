"""Build the private promo downloads page from a copy of the Drive folder "Adwam Promo". See README.md."""
import base64, html, io, json, re, subprocess, sys, tempfile
from pathlib import Path
from PIL import Image

HERE = Path(__file__).parent; ROOT = HERE.parent.parent
SRC = Path(sys.argv[1]); IDS = json.loads(Path(sys.argv[2]).read_text()); OUT = Path(sys.argv[3])   # IDS: path in the folder -> Drive id, "" is the folder itself
(OUT / "img").mkdir(parents=True, exist_ok=True)
WEB = "https://github.com/hystericmoon/muslimdaily"; DRIVE = "https://drive.google.com/"
save = lambda p: f"{DRIVE}uc?export=download&amp;id={IDS[p]}"; view = lambda p: f"{DRIVE}file/d/{IDS[p]}/view"; folder = lambda p: f"{DRIVE}drive/folders/{IDS[p]}"
LANGS = (("id", "Indonesian"), ("en", "English"))
SETS = (("features", "Features", "The whole app in eight slides", ""), ("prayer", "Prayer times", "Daily times, the month and reminders", "14 January"),
        ("widgets", "Widgets", "Three home screen widgets", "21 January"), ("ramadan", "Ramadan", "Iftar, suhur and the last ten nights", "28 January"),
        ("dhikr", "Dhikr", "Morning and evening adhkar", "4 February"), ("duas", "Duas", "250+ duas with their sources", "11 February"),
        ("qibla", "Qibla and mosques", "The compass and nearby mosques", "18 February"), ("artwork", "Artwork", "Masjid art, shapes and colours", ""),
        ("memorising", "Memorising", "The four steps for learning a dua", ""))
FILMS = (("vertical", "Vertical", "Reels, TikTok, Shorts · 1080 × 1920"), ("square", "Square", "Feed posts · 1080 × 1080"),
         ("widescreen", "Widescreen", "YouTube, LinkedIn · 1920 × 1080"))

SCENES = (("tunnel-fajr", "Corridor at Fajr"), ("tunnel-day", "Corridor at midday"), ("tunnel-maghrib", "Corridor at Maghrib"), ("tunnel-isha", "Corridor at Isha"),
          ("book", "Paper book"), ("fan", "Colour fan"), ("glass", "Glass arches"), ("qibla", "Paper qibla"))
SCREENS = (("id-today", "Today"), ("id-salat", "Prayer times"), ("id-ram-dark", "Ramadan"), ("id-c-coral", "Today in coral"))
LOGOS = (("adwam-lockup.svg", "Logo, light", ""), ("adwam-lockup-dark.svg", "Logo, dark", "dark"), ("adwam-lockup-latin.svg", "Logo without Arabic", ""), ("adwam-mark.svg", "Mark", ""),
         ("adwam-mark-reversed.svg", "Mark on teal", "teal"), ("adwam-mark-mono.svg", "Mark, one colour", ""), ("adwam-app-icon.svg", "App icon, SVG", ""), ("adwam-app-icon-512.png", "App icon, PNG", ""))

def git(*a): return subprocess.run(["git", "-C", str(ROOT), *a], check=True, capture_output=True).stdout
size = {f.relative_to(SRC).as_posix(): f.stat().st_size for f in SRC.rglob("*") if f.is_file()}; show = lambda p: (SRC / p).read_bytes()
mb = lambda n: f"{n / 1e6:.0f} MB"
e = html.escape
alt = (ROOT / "tools/promo_carousel/alt-text.md").read_text(); caps = (ROOT / "tools/promo_carousel/captions-sets.md").read_text()
story = show("captions.md").decode(); film = (ROOT / "tools/promo_film/captions.md").read_text()

def alts(key, lang):
    part = alt.split("\n# ")[0] if key == "features" else alt.split(f"\n# {key.capitalize()} set")[1].split("\n# ")[0]
    got = re.findall(r"^\d\. (.*)$", part.split(f"## {lang}")[1].split("\n## ")[0], re.M); assert len(got) == 8, (key, lang); return got
def caption(key, app, lang):
    if key == "features": return story.split(f"## {app} ({lang})")[1].split("```")[1].strip()
    return caps.split(f"## {key.capitalize()} set")[1].split(f"### {app} ({lang})")[1].split("\n## ")[0].split("\n### ")[0].strip()
def section(text, head): return re.sub(r"(?<!\n)\n(?!\n)", " ", text.split(f"## {head}")[1].split("\n## ")[0].strip())
def big(im, name):   # the artifact cannot load GitHub's images, so it carries its own large ones
    (OUT / "large").mkdir(exist_ok=True); im = im.copy(); im.thumbnail((1600, 1600), Image.LANCZOS); im.save(OUT / "large" / f"{name}.webp", quality=84)
    return f' data-big="large/{name}.webp"'
n = 0
def text(label, body):   # the words stay selectable, so a blocked copy button is not a dead end
    global n; n += 1
    return f'<details><summary>{label}</summary><button type="button" data-copy="t{n}" aria-label="Copy: {label}">Copy</button><pre id="t{n}">{e(body)}</pre></details>'
NEW = ' target="_blank" rel="noopener"'   # Drive does not open inside another page
def get(path, label, bytes_, name, cls=""): return f'<a class="get {cls}" href="{path}"{NEW} aria-label="Download {e(name)}, {mb(bytes_)}, opens Google Drive in a new tab">{label}<small>{mb(bytes_)}</small></a>'
def open_(path, label, bytes_, name): return f'<a class="get" href="{folder(path)}"{NEW} aria-label="Open the folder with {e(name)} in Google Drive, {mb(bytes_)}, new tab">{label}<small>{mb(bytes_)}</small></a>'

films = ""
with tempfile.TemporaryDirectory() as tmp:
    for key, title, use in FILMS:
        links = ""
        for code, lang in LANGS:
            p = f"films/adwam-{key}-{lang.lower()}.mp4"; links += get(save(p), lang, size[p], f"{title} film, {lang}")
        v = Path(tmp) / f"{key}.mp4"; v.write_bytes(show(f"films/adwam-{key}-indonesian.mp4"))
        png = subprocess.run(["ffmpeg", "-v", "error", "-ss", "8", "-i", str(v), "-frames:v", "1", "-f", "image2pipe", "-c:v", "png", "-"], check=True, capture_output=True).stdout
        im = Image.open(io.BytesIO(png)).convert("RGB"); im.thumbnail((720, 720), Image.LANCZOS); im.save(OUT / "img" / f"film-{key}.webp", quality=86)
        films += f'<article class="film {key}"><img src="img/film-{key}.webp" alt="" width="{im.width}" height="{im.height}"><div><h3>{title}</h3><p>{use}</p><div class="gets">{links}</div></div></article>'

out = ""
for key, title, note, date in SETS:
    if date: note += f" · planned for {date}"
    rows = ""
    for code, lang in LANGS:
        d = f"carousel-{key}/{lang.lower()}"; files = [f"{d}/adwam-{'' if key == 'features' else key + '-'}{code}-{i}.png" for i in range(1, 9)]
        a = alts(key, lang); thumbs = ""
        for i, p in enumerate(files):
            w = f"img/{key}-{code}-{i + 1}.webp"; im = Image.open(io.BytesIO(show(p))).convert("RGB"); im.resize((288, 360), Image.LANCZOS).save(OUT / w, quality=84)
            thumbs += f'<a href="{view(p)}" data-view="{title}, {lang}" data-alt="{e(a[i])}" data-lang="{code}"{big(im, f"{key}-{code}-{i + 1}")} aria-label="View {title} slide {i + 1}, {lang}"><img src="{w}" alt="" width="288" height="360" loading="lazy"></a>'
        gets = open_(d, "Images folder", sum(size[p] for p in files), f"the {title} images, {lang}")
        if code == "en": p = f"carousel-{key}/adwam-{key}-linkedin.pdf"; gets += get(save(p), "LinkedIn PDF", size[p], f"{title} LinkedIn PDF, English", "pdf")
        app = "Instagram" if code == "id" else "LinkedIn"
        rows += f'<div class="row"><div class="bar"><h3>{lang}</h3><div class="gets">{gets}</div></div><div class="thumbs">{thumbs}</div><div class="texts">{text(f"{app} caption", caption(key, app, lang))}{text("Alt text, " + lang, chr(10).join(f"{i}. {t}" for i, t in enumerate(a, 1)))}</div></div>'
    out += f'<section class="set band" id="{key}"><header><h2>{title}</h2><p>{note}</p></header>{rows}</section>'

def zip_of(ref, path): return f'{WEB}/archive/{git("rev-parse", f"{ref}:{path}").decode().strip()}.zip'
def tiles(items, path, cls, width):
    got = ""
    for name, label in items:
        im = Image.open(io.BytesIO(show(f"{path}/{name}.png"))).convert("RGB"); large = big(im, name); im.thumbnail((width, 2000), Image.LANCZOS); im.save(OUT / "img" / f"{name}.webp", quality=84)
        got += f'<a href="{view(f"{path}/{name}.png")}" data-view="{label}"{large}><img src="img/{name}.webp" alt="" width="{im.width}" height="{im.height}" loading="lazy">{label}</a>'
    return f'<div class="thumbs named {cls}">{got}</div>'
concept = sum(v for k, v in size.items() if k.startswith("website-concept/"))
out += f'''<section class="set band" id="pictures"><header><h2>Pictures</h2><p>3D scenes and app screens for your own posts and slides</p></header>
<div class="row"><div class="bar"><h3>3D scenes</h3><div class="gets">{open_("website-concept", "Pictures folder", concept, "all pictures")}</div></div>{tiles(SCENES, "website-concept", "wide", 560)}</div>
<div class="row"><div class="bar"><h3>App screens, Indonesian</h3></div>{tiles(SCREENS, "website-concept/screens", "", 288)}</div></section>'''
brand = ""
for name, label, ground in LOGOS:
    (OUT / "img" / name).write_bytes((ROOT / "docs/brand" / name).read_bytes())
    brand += f'<a href="{WEB}/raw/main/docs/brand/{name}" data-view="{label}" data-ground="{ground}"><span class="logo {ground}"><img src="img/{name}" alt="" loading="lazy"></span>{label}</a>'
out += f'''<section class="set band" id="logos"><header><h2>Logos</h2><p>SVG for design tools, PNG for profile pictures and store listings</p></header>
<div class="bar"><h3>Logo files</h3><div class="gets"><a class="get" href="{zip_of("origin/main", "docs/brand")}" aria-label="Download all logos, ZIP">All logos (ZIP)</a></div></div><div class="thumbs named wide">{brand}</div></section>'''

page = (HERE / "page.html").read_text()
for k, v in {"FILMS": films, "FILMTEXT": text("Caption for Reels, TikTok and Shorts", section(film, "Reels, TikTok, Shorts (vertical)")) + text("YouTube title, description and chapters", film.split("## YouTube (widescreen)")[1].split("\n## ")[0].strip().replace(" (YouTube needs at least 10 seconds each)", "")),
             "SETS": out, "LOGO": re.sub(r"<\?xml.*?\?>", "", (ROOT / "docs/brand/adwam-lockup-latin.svg").read_text()),
             "NAV": "".join(f'<a href="#{k}">{t}</a>' for k, t in (("films", "Film"), *((s[0], s[1]) for s in SETS), ("pictures", "Pictures"), ("logos", "Logos"))),
             "ALL": open_("", "Open the Drive folder", sum(size.values()), "all films, carousels and pictures")}.items(): page = page.replace(f"<!--{k}-->", v)
page = re.sub(r'src="(img/[^"]+)"', lambda m: f'src="data:image/{dict(svg="svg+xml").get(m[1].split(".")[-1], m[1].split(".")[-1])};base64,' + base64.b64encode((OUT / m[1]).read_bytes()).decode() + '"', page)   # one file to publish
(OUT / "index.html").write_text(page); print("ok", len(size), "files")
