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
PALS = json.loads(pal_path.read_text())["palettes"]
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

def card(p):
    rows = []
    for th, label in (("light", "Light"), ("dark", "Dark")):
        t = p[th]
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
        rows.append(f'<div class="pv"><div class="pvh">{label} {verdict}</div>{mini}<div class="sws">{sw}</div><div class="sws pt">{phs}</div></div>')
    refs = "".join(f'<li><a href="{esc(r["url"])}" target="_blank" rel="noopener">{esc(r["t"])}</a>{(" · " + esc(r["n"])) if r.get("n") else ""}</li>' for r in p.get("refs", []))
    tag = '<span class="rec">Recommended</span>' if p.get("default") else ('<span class="cur">Current</span>' if p.get("current") else "")
    return (f'<article class="pcard{" isrec" if p.get("default") else ""}"><header><h3>{esc(p["name"])}</h3>{tag}</header>'
            f'<p>{esc(p.get("idea", ""))}</p><div class="pvs">{"".join(rows)}</div>'
            f'{f"<details open><summary>References</summary><ul>{refs}</ul></details>" if refs else ""}'
            f'<button type="button" class="pick" data-pick="{esc(p["id"])}" aria-pressed="false">Show on the phones</button></article>')

intro = ""
if len(PALS) > 1:
    intro = ('<section class="pals" aria-labelledby="palh"><div class="intro"><span class="eyebrow">Colour palettes · for your approval</span>'
             '<h2 id="palh" class="ph2">New palettes for Wasl</h2>'
             f'<p>{esc(json.loads(pal_path.read_text()).get("intro", ""))}</p></div>'
             f'<div class="pgrid">{"".join(card(p) for p in PALS)}</div></section>')
t = tpl.read_text()
if intro:
    t = t.replace("<title>Adwam Wasl Prototype</title>", "<title>Wasl Colour Palettes</title>", 1).replace("/*__DATA__*/null", js).replace("<!--__MARK__-->", mark).replace("/*__PALETTE_CSS__*/", "\n".join(css)).replace("/*__PALETTES__*/[]", json.dumps([{"id": p["id"], "name": p["name"], "default": p.get("default", False)} for p in PALS], ensure_ascii=False)).replace("<!--__PALETTE_INTRO__-->", intro)
out.write_text(t)
print(out, len(t) // 1024, "KB,", len(D), "duas")
