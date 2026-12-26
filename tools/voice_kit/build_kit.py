#!/usr/bin/env python3
"""Build the page the owner works from when making AI voice clips in Google AI Studio.

Lists every recitable dua without audio, copied from content/duas.json (never typed here).
Qur'an is never listed: an AI voice does not recite it.

    python3 tools/voice_kit/build_kit.py OUT.html
"""
import csv
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SAMPLES = ["sunnah_01", "qahtani_109", "sunnah_06"]  # short; long with pauses; few vowel marks


def lines(d):
    """The dua, with a line break at each phrase end the source prints no punctuation for."""
    a, out, at = d["arabic"], [], 0
    for b in d["phrase_breaks"]:
        if a[:b].rstrip()[-1] not in "،؛.,:؟!":
            out.append(a[at:b].strip())
            at = b
    text = "\n".join(out + [a[at:].strip()])
    assert text.split() == a.split(), d["id"]
    return text


def rows():
    with open(ROOT / "content/source/duas.csv", encoding="utf-8") as f:
        reading = {r["id"] for r in csv.DictReader(f) if r["kind"] == "hadith"}  # not recited
    out = []
    for d in json.loads((ROOT / "content/duas.json").read_text(encoding="utf-8"))["duas"]:
        if d["is_quran"] or d["audio"]["file"] or d["id"] in reading:
            continue
        a = d["arabic"]
        marks = len(re.findall("[\u064b-\u0652\u0670]", a)) / len(re.findall("[\u0621-\u064a]", a))
        out.append({"id": d["id"], "ar": lines(d), "la": d["transliteration"] or "",
                    "tr": d["translations"]["en"] or d["translations"]["id"],
                    "lang": "en" if d["translations"]["en"] else "id", "few": marks < 0.5 or not d["transliteration"]})
    return out


def main():
    data = rows()
    ids = {r["id"] for r in data}
    assert set(SAMPLES) <= ids, "a sample already has audio"
    data.sort(key=lambda r: SAMPLES.index(r["id"]) if r["id"] in SAMPLES else 9 + len(r["ar"]))
    page = (Path(__file__).parent / "kit.html").read_text(encoding="utf-8")
    blob = json.dumps(data, ensure_ascii=False).replace("<", "\\u003c")
    page = page.replace("/*DATA*/[]", blob).replace("{{N}}", str(len(data)))
    Path(sys.argv[1]).write_text(page, encoding="utf-8")
    print(len(data), "duas")


if __name__ == "__main__":
    main()
