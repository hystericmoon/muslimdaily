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
t = tpl.read_text().replace("/*__DATA__*/null", js).replace("<!--__MARK__-->", mark)
out.write_text(t)
print(out, len(t) // 1024, "KB,", len(D), "duas")
