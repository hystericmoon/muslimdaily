#!/usr/bin/env python3
"""Adds duas from "Ad-Du'a min al-Kitab was-Sunnah" by Sa'id al-Qahtani, who also wrote Hisnul Muslim.

    python3 -I tools/islamhouse/import_dua_book.py --fetch DIR   # cut the texts anew, PDF kept in DIR
    python3 -I tools/islamhouse/import_dua_book.py               # write the rows to duas.csv

Owner's yes: 26 Dec 2026. The Indonesian is cut from the edition IslamHouse publishes (its terms and
its reply allow republishing unchanged with the source credited, docs/islamhouse-licence-request.md);
the edition names no translator. The book has no English edition, so the rows have no English and the
app shows the Indonesian.

The PDF's Arabic text layer is broken, so the Arabic comes from the digital edition of the same book
(ketabonline.com, from al-Maktaba asy-Syamila) and every dua was compared by eye with the page printed
in the Indonesian edition. Where the two differ the printed page wins: SCAN lists those places, and
TANWIN and LAM_ALIF write two spellings the way the page does. Two duas are taken from Sunan
an-Nasa'i instead (FROM_HADITH), because the book misprints a vowel in them.

The grade is the one in the book's footnote for that dua. LEFT_OUT has the duas that were checked
and not imported. The snapshot content/source/import/dua_book.json is the source of truth for the
build. Ids are qahtani_<the book's number>.
"""
from __future__ import annotations

import argparse
import csv
import hashlib
import html
import io
import json
import re
import subprocess
import sys
import urllib.request
from collections import defaultdict
from datetime import date
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools" / "hadeethenc"))
from import_hadeethenc import CSV_PATH, PHRASE_MARK, keep_edits, mark_phrases  # noqa: E402

SNAPSHOT = ROOT / "content/source/import/dua_book.json"
PDF_URL = "https://d1.islamhouse.com/data/id/ih_books/single/risala_id_addua_walilaj.pdf"
TITLE = "Kumpulan Doa serta Pengobatan dan Ruqyah dari Al-Qur`an dan Sunnah, Dr. Sa'id bin Ali bin Wahf Al-Qahthani"
ARABIC_URL = "https://backend.ketabonline.com/api/v2/books/3879/pages/{}"
ARABIC_PAGES = range(1, 70)
DATASET = "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/{}.json"
PRINTED = 2  # the printed page number is the PDF page minus two

ALBANI = "al-Albani"
MUSNAD = "Pentahqiq Musnad Ahmad"
# The book's number: (event, grade, grader, sources). Muslim's hadiths carry no separate grade. A hadith
# number is given where it was found in the collection (the book's own numbering can differ); volume/page
# where the book gives only that; blank where neither could be confirmed.
SELECTED = {
    79: ("sunnah_heart", "sahih", ALBANI, [("At-Tirmidzi", "3235"), ("Ahmad", "5/243")]),
    81: ("sunnah_heart", "hasan", ALBANI, [("Al-Hakim", "1/525")]),
    82: ("sunnah_heart", "hasan", ALBANI, [("At-Tirmidzi", "3502"), ("Al-Hakim", "1/528")]),
    101: ("sunnah_heart", "sahih", ALBANI, [("At-Tirmidzi", "3599"), ("Ibnu Majah", "251")]),
    117: ("sunnah_heart", "sahih", ALBANI, [("Al-Hakim", "1/523")]),
    122: ("sunnah_heart", "sahih", ALBANI, [("Ahmad", "19992"), ("Al-Hakim", "1/510")]),
    130: ("sunnah_heart", "sahih", ALBANI, [("Ahmad", "6/68"), ("Ibnu Hibban", "")]),
    132: ("sunnah_heart", "sahih", ALBANI, [("Ahmad", "17114"), ("At-Tirmidzi", "3407"), ("Ibnu Hibban", "935")]),
    89: ("sunnah_goodness", "hasan", MUSNAD, [("Ahmad", "16599"), ("At-Tirmidzi", "3500")]),
    90: ("sunnah_goodness", "sahih", ALBANI, [("Ath-Thabarani", "")]),
    109: ("sunnah_goodness", "", "", [("Muslim", "476"), ("An-Nasai", "402")]),
    119: ("sunnah_goodness", "sahih", "al-Hakim", [("Ahmad", "6/48"), ("Al-Hakim", "1/255")]),
    125: ("sunnah_goodness", "hasan", ALBANI, [("At-Tirmidzi", ""), ("Al-Bukhari dalam Al-Adabul Mufrad", "650"), ("Al-Hakim", "1/523")]),
    137: ("sunnah_goodness", "sahih", MUSNAD, [("Ahmad", "18056")]),
    138: ("sunnah_goodness", "sahih", ALBANI, [("Ibnu Majah", "3851")]),
    145: ("sunnah_goodness", "", "", [("Muslim", "214")]),
    63: ("sunnah_refuge", "", "", [("Muslim", "2716")]),
    75: ("sunnah_refuge", "sahih", ALBANI, [("Abu Dawud", "1551"), ("At-Tirmidzi", "3492")]),
    94: ("sunnah_refuge", "sahih", ALBANI, [("Abu Dawud", "1544")]),
    97: ("sunnah_refuge", "hasan", ALBANI, [("Ath-Thabarani", "")]),
    111: ("sunnah_refuge", "sahih", ALBANI, [("An-Nasai", "5519")]),
    135: ("sunnah_refuge", "sahih", ALBANI, [("Abu Dawud", "1549")]),
}

# What the digital edition writes -> what the page prints.
SCAN = {
    81: [("ولا تُشْمِتْ", "ولَا تُشْمِتْ"), ("ولا حاسِدًا", "ولَا حَاسِدًا"), ("خَيْر خزائِنُهُ", "خَيْرٍ خَزَائِنُهُ")],
    # The page leaves the last vowel off this word; it is written as in the book's no. 79.
    90: [("أَسْأَلُك ", "أَسْأَلُكَ ")],
    # In the digital edition only, as an addition from another narration.
    94: [("، [وَالْفَاقَةِ] ،", "،")],
    117: [("اَلْأَخْلَاقِ", "الْأَخْلَاقِ")],
}
TANWIN = (re.compile("\u064e?(\u0651?)\u0627\u064b"), "\\1\u064b\u0627")   # the tanwin before its alif, as the page prints it
LAM_ALIF = (re.compile("\u0644\u0627(\u0651?)\u064e"), "\u0644\\1\u064e\u0627")  # the vowel on the lam, not on the alif

# The book misprints a vowel in these ("مِنْ الدَّنَسِ", "مِنَ حَرِّ"): the same words from Sunan an-Nasa'i.
FROM_HADITH = {109: "ara-nasai/402", 111: "ara-nasai/5519"}

# That collection prints no commas: a phrase starts where the book's page has one before these words.
PHRASE_STARTS = {109: ("اللهم نقني", "اللهم طهرني بالثلج"), 111: ("أعوذ بك", "ومن عذاب")}

# Checked and left out (26 Dec 2026).
LEFT_OUT = {
    55: "The Indonesian leaves out the water of 'the water of snow and hail'; sunnah_15 has the rest.",
    56: "The same hadith as HadeethEnc 5914, left out there: close to debt_02.",
    91: "The Indonesian leaves out 'dying' from the last request.",
    93: "The Indonesian names one disease for two different words; sunnah_12 and sunnah_14 have the parts.",
    95: "The Indonesian sentence is broken; no. 97 asks for the same.",
    96: "The Indonesian leaves out 'kepada-Mu'; sunnah_12 has the four things.",
    115: "The book misprints a vowel and no collection has the same words.",
    124: "The Arabic seeks refuge 'with Allah', the Indonesian says 'kepada-Mu'.",
    136: "Graded only 'jayyid', not sahih or hasan.",
    139: "The book misprints a vowel.",
}


def get(url: str) -> bytes:
    req = urllib.request.Request(url, headers={"User-Agent": "adwam-content-import"})
    with urllib.request.urlopen(req, timeout=180) as r:
        return r.read()


def squash(text: str) -> str:
    return " ".join(text.split())


def as_printed(number: int, text: str) -> str:
    """The digital edition's words in the spelling of the printed page."""
    text = squash(text)
    for pattern, to in (TANWIN, LAM_ALIF):
        text = pattern.sub(to, text)
    for wrong, right in SCAN.get(number, ()):
        if text.count(wrong) != 1:
            raise SystemExit(f"no. {number}: '{wrong}' is not in the digital edition once")
        text = text.replace(wrong, right)
    if not re.fullmatch(r"[\u0621-\u0655\u060c\u061b\s.]+", text):
        raise SystemExit(f"no. {number}: something other than Arabic words in the text: {text}")
    return squash(text)


def arabic_book() -> dict[int, str]:
    """The book's duas by number, from the digital edition's pages, without the quotation marks."""
    paragraphs = []
    for page in ARABIC_PAGES:
        content = json.loads(get(ARABIC_URL.format(page)))["content"].split('<div class="g-page-footer')[0]
        content = re.sub(r'<a class="g-footnote-link".*?</a>', "", content, flags=re.S)
        paragraphs.append(html.unescape(re.sub(r"<[^>]+>", " ", content)))
    text = " ".join(paragraphs)
    out = {}
    for m in re.finditer(r"(?<!\d)(\d{1,3}) -\s*\(\((.*?)\)\)", text, re.S):
        out.setdefault(int(m.group(1)), squash(m.group(2)))
    return out


def lines_of(pdf: Path) -> dict[int, list[tuple[int, int, int, str]]]:
    """Per page: (top, left, font size, text) of every piece of text."""
    xml = subprocess.run(["pdftohtml", "-xml", "-i", "-stdout", str(pdf)], capture_output=True, check=True).stdout.decode("utf-8")
    fonts = dict(re.findall(r'<fontspec id="(\d+)" size="(-?\d+)"', xml))
    parts = re.split(r'<page number="(\d+)"[^>]*>', xml)[1:]
    pages = {}
    for number, body in zip(parts[::2], parts[1::2]):
        pages[int(number)] = [
            (int(m[1]), int(m[2]), int(fonts[m[3]]), html.unescape(re.sub(r"<[^>]+>", "", m[4])))
            for m in re.finditer(r'<text top="(-?\d+)" left="(-?\d+)"[^>]*font="(\d+)">(.*?)</text>', body, re.S)]
    return pages


BODY, NOTE, MARKER = 18, 15, 10  # font sizes in the PDF


def joined(text: str) -> str:
    """One line of text; a word broken at a hyphen is closed up, keeping the hyphen ("-Mu")."""
    return re.sub(r"(?<=\w)- (?=\w)", "-", squash(text))


def indonesian_book(pdf: Path) -> tuple[str, dict[tuple[int, str], str]]:
    """The body with footnote markers as ⟦page:marker⟧, and the footnotes by (page, marker)."""
    body, notes = "", {}
    for page, pieces in sorted(lines_of(pdf).items()):
        zone = min((top for top, _, size, _ in pieces if size == NOTE), default=9999)
        marks = sorted((top, text.strip()) for top, left, size, text in pieces
                       if size == MARKER and left <= 80 and text.strip().isdigit() and top >= zone - 6)
        found, current = defaultdict(str), (page, "")
        for top, _, _, text in sorted((p for p in pieces if p[2] == NOTE), key=lambda p: (round(p[0] / 4), p[1])):
            for at, mark in marks:
                if abs(at - top) <= 6 or at < top:
                    current = (page, mark)
            found[current] += text + ("\n" if text.endswith(" ") else "")
        notes.update({k: joined(v) for k, v in found.items()})
        kept = [p for p in pieces if (p[2] == BODY and p[0] <= 670 and p[0] < zone - 4)
                or (p[2] == MARKER and not (p[1] <= 80 and p[0] > zone - 7))]
        for _, _, size, text in sorted(kept, key=lambda p: (round((p[0] - (4 if p[2] == MARKER else 0)) / 6), p[1])):
            body += f"⟦{page}:{text.strip()}⟧" if size == MARKER else text
    return joined(body), notes


def indonesian(number: int, body: str, notes: dict) -> dict:
    """The translation of one dua: what stands in brackets after its Latin, to the footnote marker."""
    m = re.search(rf'(?<!\d){number}\s*-\s*"[^"]+"\s*\(([^⟦]+)\)\.?\s*⟦(\d+):(\d+)⟧', body)
    if not m:
        raise SystemExit(f"no. {number} not found in the PDF")
    page = int(m.group(2))
    note = notes[(page, m.group(3))]
    if (page + 1, "") in notes and not re.search(r'[."”]$', note):  # the footnote goes on overleaf
        note = joined(f"{note} {notes[(page + 1, '')]}")
    return {"text": m.group(1).strip(), "page": page - PRINTED, "note": note}


def phrases(number: int, text: str) -> str:
    for start in PHRASE_STARTS.get(number, ()):
        found = re.findall(r"(?<= )" + "".join(f"{c}[\u064b-\u0655]*" for c in start), text)
        if len(found) != 1:
            raise SystemExit(f"no. {number}: no phrase starts with {start}")
        text = text.replace(f" {found[0]}", f" {PHRASE_MARK} {found[0]}")
    return mark_phrases(text)


def fetch(folder: Path) -> None:
    folder.mkdir(parents=True, exist_ok=True)
    pdf = folder / PDF_URL.rsplit("/", 1)[1]
    if not pdf.exists():
        pdf.write_bytes(get(PDF_URL))
    data = pdf.read_bytes()
    body, notes = indonesian_book(pdf)
    book = arabic_book()
    entries = {}
    for number in SELECTED:
        if number in FROM_HADITH:
            text = json.loads(get(DATASET.format(FROM_HADITH[number])))["hadiths"][0]["text"]
            inner = re.search(r'"\s*([^"]+?)\s*"', re.sub("[\u200e\u200f]", "", text))
            if not inner:
                raise SystemExit(f"no. {number}: no quotation in {FROM_HADITH[number]}")
            ar = {"text": squash(inner.group(1)), "from": DATASET.format(FROM_HADITH[number])}
        else:
            ar = {"text": as_printed(number, book[number]), "from": "https://ketabonline.com/ar/books/3879"}
        entries[str(number)] = {"ar": ar, "id": indonesian(number, body, notes)}
    doc = {"terms": "IslamHouse.com: republished unchanged, source credited (docs/islamhouse-licence-request.md).",
           "fetched": date.today().isoformat(),
           "books": {"dua": {"title": TITLE, "url": PDF_URL, "bytes": len(data), "sha256": hashlib.sha256(data).hexdigest()}},
           "entries": entries}
    SNAPSHOT.write_text(json.dumps(doc, ensure_ascii=False, indent=1) + "\n", "utf-8")
    print(f"{len(entries)} duas saved to {SNAPSHOT.relative_to(ROOT)}")


def rows(snapshot: dict, fields: list[str], order: dict[str, int]) -> list[dict]:
    """The CSV rows; [order] is the last order each event already uses."""
    out, order = [], dict(order)
    for number, (event, grade, grader, sources) in SELECTED.items():
        texts = snapshot["entries"][str(number)]
        order[event] = order.get(event, 0) + 1
        r = {f: "" for f in fields}
        r.update({
            "id": f"qahtani_{number:03d}",
            "category": "sunnah",
            "event": event,
            "order": str(order[event]),
            "arabic": phrases(number, texts["ar"]["text"]),
            "is_quran": "tidak",
            "translation_id": texts["id"]["text"],
            "grade": grade,
            "grader": grader,
            "reference": (f"Terjemah Indonesia dan derajat hadis: {snapshot['books']['dua']['title']}, doa no. {number}, "
                          f"hal. {texts['id']['page']} (IslamHouse.com), dimuat tanpa diubah."),
            "notes": f"Teks Arab: {texts['ar']['from']}, diambil {snapshot['fetched']}, dibandingkan dengan halaman cetak.",
        })
        for n, (book, no) in enumerate(sources, start=1):
            r[f"source_{n}_book"], r[f"source_{n}_no"] = book, no
        out.append(r)
    return out


def write(snapshot: dict) -> None:
    raw = CSV_PATH.read_bytes().decode("utf-8")
    old = list(csv.DictReader(io.StringIO(raw, newline="")))
    fields = list(old[0])
    before = {r["id"]: r for r in old}
    others = [r for r in old if not r["id"].startswith("qahtani_")]
    order: dict[str, int] = {}
    for r in others:
        order[r["event"]] = max(order.get(r["event"], 0), int(r["order"]))
    new = [keep_edits(r, before.get(r["id"])) for r in rows(snapshot, fields, order)]
    out = io.StringIO(newline="")
    w = csv.DictWriter(out, fieldnames=fields, lineterminator="\r\n" if "\r\n" in raw else "\n")
    w.writeheader()
    w.writerows(others + new)
    CSV_PATH.write_bytes(out.getvalue().encode("utf-8"))
    print(f"{len(new)} duas from the book written; {len(others) + len(new)} rows in total")


def main(argv: list[str] | None = None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--fetch", type=Path, metavar="DIR", help="cut the texts anew; the PDF is kept in DIR")
    args = ap.parse_args(argv)
    if args.fetch:
        fetch(args.fetch)
    else:
        write(json.loads(SNAPSHOT.read_text("utf-8")))
    return 0


if __name__ == "__main__":
    sys.exit(main())
