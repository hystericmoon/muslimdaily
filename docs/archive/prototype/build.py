#!/usr/bin/env python3
"""Builds the Adwam overhaul prototype. All religious text (Arabic, translations,
transliteration, sources, gradings, counts, rawatib, fasting evidence) is read from the
repo's content files and strings.xml here; the template never contains any.
    python3 build.py <repo> <template.html> <out.html>
"""
import json, re, sys, html
from pathlib import Path
import xml.etree.ElementTree as ET

repo, tpl, out = Path(sys.argv[1]), Path(sys.argv[2]), Path(sys.argv[3])
pal_path = Path(sys.argv[4]) if len(sys.argv) > 4 else Path(__file__).with_name("palettes.json")
sys.path.insert(0, str(Path(__file__).parent))
from check_palettes import check  # noqa: E402
duas = json.loads((repo / "content/duas.json").read_text())["duas"]
tax = json.loads((repo / "content/taxonomy.json").read_text())["categories"]
raw = json.loads((repo / "content/rawatib.json").read_text())

def strings(p):
    root = ET.parse(p).getroot(); s = {}
    for e in root:
        if e.tag == "string":
            s[e.get("name")] = "".join(e.itertext()).replace("\\'", "'").replace('\\"', '"')
        elif e.tag == "string-array":
            s[e.get("name")] = ["".join(i.itertext()).replace("\\'", "'") for i in e]
        elif e.tag == "plurals":
            s[e.get("name")] = {i.get("quantity"): "".join(i.itertext()).replace("\\'", "'") for i in e}
    return s

D = []
for d in duas:
    a = d.get("audio") or {}
    D.append({
        "id": d["id"], "c": d["category"], "e": d["event"], "o": d["order"],
        "ar": d["arabic"], "q": d["is_quran"], "k": d.get("kind"),
        "tr": d["translations"], "tl": d.get("transliteration"), "n": d.get("count"),
        "src": d.get("sources") or [], "ref": d.get("reference"), "gr": d.get("grading"),
        "alt": d.get("alt_gradings") or [], "vg": d.get("variant_group"),
        "pb": d.get("phrase_breaks") or [],
        "seg": [round(s[1] - s[0], 2) if s else 3 for s in (a.get("segments") or [])],
        "au": bool(a),
    })
data = {
    "duas": D,
    "tax": [{"id": c["id"], "l": c["label"], "le": c.get("label_en"),
             "ev": [{"id": e["id"], "l": e["label"], "le": e.get("label_en")} for e in c["events"]]} for c in tax],
    "raw": raw,
    "S": strings(repo / "app/src/main/res/values/strings.xml"),
    "content_version": json.loads((repo / "content/duas.json").read_text())["content_version"],
}
js = json.dumps(data, ensure_ascii=False, separators=(",", ":")).replace("</", "<\\/")
mark = (repo / "docs/brand/adwam-mark.svg").read_text()
mark = re.sub(r'<\?xml[^>]*>', '', mark).replace('#1F5F5B','currentColor').replace('#C9A227','var(--gold)')
mark = re.sub(r' width="[^"]*" height="[^"]*"', ' class="mk" aria-hidden="true"', mark, count=1)
PDATA = json.loads(pal_path.read_text())
SLOTS = PDATA.get("slots", [])
# One CSS class per palette: flat files give "<id>", slot files give "<slot>-now" and "<slot>-new".
PALS = list(PDATA.get("palettes", []))
for sl in SLOTS:
    k = sl["slot"].lower()
    PALS.append({"id": f"{k}-now", "name": sl["name"], "slot": k, "ver": "now", "light": sl["before"]["light"], "dark": sl["before"]["dark"]})
    PALS.append({"id": f"{k}-new", "name": sl["name"], "slot": k, "ver": "new", "new_name": sl["new_name"],
                 "light": sl["after"]["light"], "dark": sl["after"]["dark"], "default": k == "teal"})
FIXED = {"light": "--scrim:rgba(18,22,21,.42);--shadow:0 1px 2px rgba(40,34,20,.06),0 4px 14px -6px rgba(40,34,20,.14);color-scheme:light",
         "dark": "--scrim:rgba(0,0,0,.6);--shadow:0 0 0 1px rgba(255,255,255,.03);color-scheme:dark"}
css = []
for p in PALS:
    for th in ("light", "dark"):
        sel = f".pal-{p['id']}.t-{th}"
        v = ";".join(f"--{k}:{c}" for k, c in p[th].items() if k != "phase")
        css.append(f"{sel}{{{v};{FIXED[th]}}}")
        for ph, c in p[th]["phase"].items():
            css.append(f"{sel} .ph-{ph}{{--phase:linear-gradient(165deg,{c} 0%,color-mix(in srgb,{c} 45%,var(--bg)) 78%)}}")


def esc(x):
    return html.escape(str(x), quote=True)


def preview(t, label):
    res = check(t)
    weakest = min(res, key=lambda r: r[0] / r[1])
    fails = [r for r in res if r[0] < r[1]]
    sw = "".join(f'<i style="background:{t[k]}" title="{k} {t[k]}"></i>' for k in ("bg", "s1", "s3", "pr", "prc", "gold", "tert", "warnc"))
    phs = "".join(f'<i style="background:{c}" title="{n} {c}"></i>' for n, c in t["phase"].items())
    mini = (f'<div class="mini" style="background:{t["bg"]};color:{t["ink"]}">'
            f'<div class="mh" style="background:linear-gradient(165deg,{t["phase"]["noon"]},{t["bg"]})">'
            f'<span style="font-size:11px;color:{t["ink2"]}">Berikutnya</span><b style="font-size:13px">Dzuhur</b>'
            f'<b style="font-size:30px;letter-spacing:-.04em;line-height:1">11.44</b><span style="font-size:11px;font-weight:600;color:{t["pr"]}">dalam 2 jam 3 menit</span></div>'
            f'<div class="mb"><span class="mbtn" style="background:{t["pr"]};color:{t["onpr"]}">Baca</span>'
            f'<span class="mbtn" style="background:{t["prc"]};color:{t["onprc"]}">Hafal</span>'
            f'<span class="mdot" style="background:{t["gold"]}"></span></div></div>')
    verdict = (f'<span class="ok">Passes AA · weakest {weakest[0]:.1f}:1</span>' if not fails
               else f'<span class="bad">{len(fails)} pairs fail · {esc(", ".join(f"{n} {r:.2f}" for r, _, n in fails))}</span>')
    return f'<div class="pv"><div class="pvh">{label} {verdict}</div>{mini}<div class="sws">{sw}</div><div class="sws pt">{phs}</div></div>'


def refs_html(refs):
    li = "".join(f'<li><a href="{esc(r["url"])}" target="_blank" rel="noopener">{esc(r["t"])}</a>{(" · " + esc(r["n"])) if r.get("n") else ""}</li>' for r in refs)
    return f"<details open><summary>References</summary><ul>{li}</ul></details>" if li else ""


def slot_card(sl):
    k = sl["slot"].lower()
    return (f'<article class="pcard"><header><h3>{esc(sl["name"])}</h3><span class="cur">now: seed {esc(sl["seed"])}</span>'
            f'<span class="rec">new: {esc(sl["new_name"])}</span></header><p>{esc(sl["idea"])}</p>'
            f'<div class="vlabel">Current</div><div class="pvs">{preview(sl["before"]["light"], "Light")}{preview(sl["before"]["dark"], "Dark")}</div>'
            f'<div class="vlabel new">Updated</div><div class="pvs">{preview(sl["after"]["light"], "Light")}{preview(sl["after"]["dark"], "Dark")}</div>'
            f'{refs_html(sl.get("refs", []))}'
            f'<div class="picks"><button type="button" class="pick" data-pick="{k}-now" aria-pressed="false">Current on phones</button>'
            f'<button type="button" class="pick" data-pick="{k}-new" aria-pressed="false">Updated on phones</button></div></article>')


intro = ""
if SLOTS:
    intro = ('<section class="pals" aria-labelledby="palh"><div class="intro"><span class="eyebrow">Colour palettes · for your approval</span>'
             '<h2 id="palh" class="ph2">The eight palettes, refreshed</h2>'
             f'<p>{esc(PDATA.get("intro", ""))}</p></div>'
             f'<div class="pgrid">{"".join(slot_card(sl) for sl in SLOTS)}</div></section>')
PAL_JS = [{"id": p["id"], "name": p["name"], "slot": p.get("slot"), "ver": p.get("ver"), "new_name": p.get("new_name"),
           "sw": [p["light"]["pr"], p["light"]["prc"]], "default": p.get("default", False)} for p in PALS]
t = tpl.read_text()
if intro:
    t = t.replace("<title>Adwam Wasl Prototype</title>", "<title>Wasl Colour Palettes</title>", 1)
t = (t.replace("/*__DATA__*/null", js).replace("<!--__MARK__-->", mark)
     .replace("/*__PALETTE_CSS__*/", "\n".join(css))
     .replace("/*__PALETTES__*/[]", json.dumps(PAL_JS, ensure_ascii=False))
     .replace("<!--__PALETTE_INTRO__-->", intro))
out.write_text(t)
print(out, len(t) // 1024, "KB,", len(D), "duas,", len(PALS), "palettes")
