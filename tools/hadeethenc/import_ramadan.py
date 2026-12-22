#!/usr/bin/env python3
"""The Ramadan guide (category `ramadan`): hadiths to read, taken whole from HadeethEnc.com.

    python3 -I tools/hadeethenc/import_ramadan.py --fetch   # download the snapshot
    python3 -I tools/hadeethenc/import_ramadan.py           # write the rows to duas.csv

Every row is `kind=hadith`: a reading card, with no counter, memorisation or routine. Arabic,
Indonesian and English are the whole hadith exactly as HadeethEnc publishes them (its terms:
no modification, addition or deletion, publisher and source credited). Nothing is cut or typed.

The guide adds no ruling and no reward of its own: a topic is only a heading over hadiths. Every
selected hadith was checked: graded sahih or hasan, not already in the app, its Indonesian and
English translating the same Arabic completely, and its text free of misprints in all three. A
hadith failing any check is left out with the reason in EXCLUDED, never corrected.

Rows are written as `ramadan_<HadeethEnc number>`; existing ramadan_ rows are replaced and
everything else in the CSV is left as it is. Book numbers come from HadeethEnc's takhrij, or
from the hadith dataset used by tools/hadith_numbers.py where the takhrij gives none.
"""
from __future__ import annotations

import argparse
import csv
import io
import json
import sys
from datetime import date
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from import_hadeethenc import CSV_PATH, GRADER, GRADES, LANG_FIELDS, ROOT, fetch_one  # noqa: E402

SNAPSHOT = ROOT / "content/source/import/hadeethenc_ramadan.json"

# topic (event id): [(HadeethEnc number, [(book, number), ...]), ...] in reading order
SELECTED: dict[str, list[tuple[int, list[tuple[str, str]]]]] = {
    "ramadan_start": [
        (4549, [("Al-Bukhari", "1900"), ("Muslim", "1080")]),
        (4508, [("Al-Bukhari", "1914"), ("Muslim", "1082")]),
    ],
    "ramadan_virtue": [
        (10107, [("Al-Bukhari", "1899"), ("Muslim", "1079")]),
        (3546, [("Al-Bukhari", "1904"), ("Muslim", "1151")]),
        (3738, [("Al-Bukhari", "1896"), ("Muslim", "1152")]),
        (3591, [("Muslim", "233")]),
    ],
    "ramadan_suhur": [
        (4498, [("Al-Bukhari", "1923"), ("Muslim", "1095")]),
        (6105, [("Muslim", "1096")]),
        (4457, [("Al-Bukhari", "1921"), ("Muslim", "1097")]),
        (3015, [("Al-Bukhari", "617"), ("Muslim", "1092")]),
    ],
    "ramadan_iftar": [
        (4438, [("Al-Bukhari", "1957"), ("Muslim", "1098")]),
        (6271, [("At-Tirmidzi", "807"), ("Ibnu Majah", "1746")]),
    ],
    "ramadan_excused": [
        (4525, [("Al-Bukhari", "1933"), ("Muslim", "1155")]),
        (4503, [("Al-Bukhari", "1946"), ("Muslim", "1115")]),
        (3449, [("Al-Bukhari", "321"), ("Muslim", "335")]),
    ],
    "ramadan_night": [
        (6179, [("Al-Bukhari", "6"), ("Muslim", "2308")]),
        (11278, [("Muslim", "755")]),
    ],
    "ramadan_last_ten": [
        (4540, [("Al-Bukhari", "2017"), ("Muslim", "1169")]),
        (4202, [("Al-Bukhari", "35"), ("Muslim", "760")]),
        (4944, [("Al-Bukhari", "2024"), ("Muslim", "1174")]),
        (3755, [("Muslim", "1175")]),
        (4545, [("Al-Bukhari", "2015"), ("Muslim", "1165")]),
    ],
    "ramadan_itikaf": [
        (4495, [("Al-Bukhari", "2026"), ("Muslim", "1172")]),
        (2754, [("Al-Bukhari", "2044")]),
    ],
    "ramadan_zakat": [
        (4520, [("Al-Bukhari", "1503"), ("Muslim", "986")]),
        (4454, [("Al-Bukhari", "1508"), ("Muslim", "985")]),
    ],
    "ramadan_eid": [
        (4527, [("Al-Bukhari", "1990"), ("Muslim", "1137")]),
        (5322, [("Al-Bukhari", "963"), ("Muslim", "888")]),
        (7200, [("Al-Bukhari", "974"), ("Muslim", "890")]),
    ],
}

EXCLUDED = {
    4196: "The Indonesian leaves out the word Ramadan ('whoever fasts out of faith').",
    4546: "The Arabic has two words run together (a misprint at the source).",
    6185: "The English says 'three' fresh dates; the Arabic gives no number.",
    4522: "The Arabic has a wrong vowel mark (a misprint at the source).",
    4505: "The Arabic has a misplaced vowel mark (a misprint at the source).",
    4507: "The Indonesian has a misprint in the question that changes its sense.",
    4439: "The Indonesian has a stray Arabic letter in it.",
    4459: "The Indonesian puts the narrator's words about the rain inside the Prophet's.",
    11259: "Both translations give the last sentence to the Prophet; the Arabic has Ibn Umar saying it.",
    11264: "Graded hasan, but its narrator 'Isa ibn Jariyah is criticised and the number of rak'ahs is disputed.",
    4530: "Whether it covers Ramadan or only vowed fasts is disputed; the guide gives no ruling.",
    4531: "Whether it covers Ramadan or only vowed fasts is disputed; the guide gives no ruling.",
    4548: "About a vow, not Ramadan; the English also misses a word.",
    4523: "Mostly about clothing and prayer times; 4527 says the Eid part.",
    65512: "No Indonesian or English at the source (praying the nights of Ramadan).",
    66270: "No Indonesian or English at the source (leaving false speech).",
    65504: "No Indonesian or English at the source (making up fasts in Sha'ban).",
    65523: "No Indonesian or English at the source; imported with other translations by tools/islamhouse/import_books.py.",
    65602: "No Indonesian or English at the source (zakat al-fitr before the prayer).",
    65481: "No Indonesian or English at the source; imported from Al-Bukhari by tools/islamhouse/import_books.py.",
}


def fetch() -> None:
    ids = [hid for topic in SELECTED.values() for hid, _ in topic]
    snapshot = {
        "source": "HadeethEnc.com (Encyclopedia of Translated Prophetic Hadiths), https://hadeethenc.com",
        "terms": "Republished without modification, addition or deletion, with the publisher and source credited.",
        "fetched": date.today().isoformat(),
        "hadeeths": {str(hid): {lang: fetch_one(lang, hid) for lang in LANG_FIELDS} for hid in sorted(ids)},
    }
    SNAPSHOT.write_text(json.dumps(snapshot, ensure_ascii=False, indent=1) + "\n", "utf-8")
    print(f"{len(ids)} hadiths saved to {SNAPSHOT.relative_to(ROOT)}")


def rows(snapshot: dict, fields: list[str]) -> list[dict]:
    out = []
    for topic, hadeeths in SELECTED.items():
        for order, (hid, sources) in enumerate(hadeeths, start=1):
            h = snapshot["hadeeths"][str(hid)]
            ar, idn, en = h["ar"], h["id"], h["en"]
            grade = GRADES.get(ar["grade"].strip())
            if not grade:
                raise SystemExit(f"{hid}: graded '{ar['grade']}', only sahih or hasan may ship")
            if not all(t["hadeeth"].strip() for t in (ar, idn, en)):
                raise SystemExit(f"{hid}: a text is missing")
            r = {f: "" for f in fields}
            r.update({
                "id": f"ramadan_{hid}",
                "category": "ramadan",
                "event": topic,
                "order": str(order),
                "kind": "hadith",
                "is_quran": "tidak",
                "arabic": ar["hadeeth"].strip(),
                "translation_id": idn["hadeeth"].strip(),
                "translation_en": en["hadeeth"].strip(),
                "grade": grade,
                "grader": GRADER,
                "reference": (f"{idn['attribution'].strip()}. Derajat: {idn['grade'].strip()} (HadeethEnc). "
                              f"Teks dan terjemah: HadeethEnc.com, hadis no. {hid}, diambil {snapshot['fetched']}, "
                              "dimuat tanpa diubah."),
                "notes": f"HadeethEnc {hid}. Hadis utuh (syarat lisensi: tanpa diubah, ditambah, atau dikurangi).",
            })
            for n, (book, no) in enumerate(sources, start=1):
                r[f"source_{n}_book"], r[f"source_{n}_no"] = book, no
            out.append(r)
    return out


def write(snapshot: dict) -> None:
    raw = CSV_PATH.read_bytes().decode("utf-8")
    old = list(csv.DictReader(io.StringIO(raw, newline="")))
    fields = list(old[0])
    kept = [r for r in old if not r["id"].startswith("ramadan_")]
    new = rows(snapshot, fields)
    out = io.StringIO(newline="")
    w = csv.DictWriter(out, fieldnames=fields, lineterminator="\r\n" if "\r\n" in raw else "\n")
    w.writeheader()
    w.writerows(kept + new)
    CSV_PATH.write_bytes(out.getvalue().encode("utf-8"))
    print(f"{len(new)} Ramadan hadiths written; {len(kept) + len(new)} rows in total")


def main(argv: list[str] | None = None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--fetch", action="store_true", help="download the snapshot from HadeethEnc.com")
    if ap.parse_args(argv).fetch:
        fetch()
    else:
        write(json.loads(SNAPSHOT.read_text("utf-8")))
    return 0


if __name__ == "__main__":
    sys.exit(main())
