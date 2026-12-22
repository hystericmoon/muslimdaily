#!/usr/bin/env python3
"""Adds the Ramadan and Eid texts HadeethEnc has no Indonesian for (category `ramadan`).

    python3 -I tools/islamhouse/import_books.py --fetch DIR   # cut the texts anew, PDFs kept in DIR
    python3 -I tools/islamhouse/import_books.py               # write the rows to duas.csv

Four texts, approved by the owner on 22 Dec 2026: the dua of Laylat al-Qadr, the takbir of Eid,
the six days of Shawwal and the dates before the Eid prayer. The translations are cut from books
IslamHouse publishes (its terms and its reply allow republishing unchanged with the source
credited, see docs/islamhouse-licence-request.md), the Arabic from the hadith collections. Every value is the
text between two anchors in its source, never typed; an anchor that is not found stops the fetch.

Two texts need a word of explanation:

  * The takbir's Arabic. The book prints it with vowel marks, but its PDF text layer is broken
    and no copy we could extract carries them. So its letters are cut from Fadl ar-Rahim al-Wadud
    (TAKBIR) and each phrase is replaced by the vowelled spelling of the same letters already in
    duas.csv (PHRASES); the result was compared by eye with the page printed in the book (p. 209).
  * The English of Bulugh al-Maram is a scan. SCAN lists what the text layer misreads, each
    checked against the page image (p. 179).

The snapshot content/source/import/ramadan_books.json is the source of truth for the build, so the
import is repeatable offline. Rows are written with the ids in ROWS; the rest of the CSV stays.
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
from datetime import date
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools" / "hadeethenc"))
from import_hadeethenc import CSV_PATH, USER_AGENT, fetch_one, mark_phrases, quote, span  # noqa: E402

SNAPSHOT = ROOT / "content/source/import/ramadan_books.json"
BASE = "https://d1.islamhouse.com/data/"
DATASET = "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/{}.json"

BOOKS = {
    "naungan": ("Di Bawah Naungan Ramadan, Faisal asy-Syaddy, terjemah Tim Ilmiah Markaz Inayah",
                BASE + "id/ih_books/single/id-di-bawah-naungan-ramadan.pdf"),
    "hadis_puasa": ("Hadis-Hadis Puasa, Abdul Malik al-Qasim", BASE + "id/ih_books/single/id-ahadeeth-alsyam-pp.pdf"),
    "fasting_in_islam": ("Fasting in Islam, Saheeh International", BASE + "en/ih_books/single2/en-fasting-in-islam.pdf"),
    "awad": ("Fasting in Ramadan according to the Qur'an and the Authentic Sunnah, Abdul Karim Awad",
             BASE + "en/ih_books/single/en_fasting_in_ramadan_according_to_the_quran_and_the_authentic_sunnah.pdf"),
    "bulugh": ("Bulugh al-Maram, Ibn Hajar al-Asqalani, Dar Al-Manarah 2003", BASE + "en/ih_books/single/en_Bulugh_Al-Maram.pdf"),
}
TAKBIR = "https://shamela.ws/book/261/5907"
# The takbir's phrases, whole, so that a word's case ending comes with its phrase. "wa lillahi" is
# in no row of the app; its vowelled form is taken from Sahih al-Bukhari.
PHRASES = ["والله أكبر", "الله أكبر", "لا إله إلا الله", "ولله", "الحمد"]
WALILLAHI = "ara-bukhari/6602"

# What the scan's text layer misreads -> what the page prints.
SCAN = {"Allah ‘M would": "Allâh ﷺ would", "7dul Fitr": "‘Îdul Fiṭr"}

# language: (book, PDF pages, columns, printed page, first words, last words)
CUTS = {
    "lastten_01": {
        "id": ("naungan", (164,), 1, "162", "Ya Allah, sesungguhnya Engkau Maha Pemaaf", "maafkanlah aku."),
        "en": ("fasting_in_islam", (20,), 1, "20", "O Allah, You are forgiving", "so forgive me"),
    },
    "eid_01": {
        "id": ("naungan", (211,), 1, "209", "Allah Maha Besar, Allah Maha Besar", "segala puji."),
        "en": ("awad", (121,), 1, "109", "Allah is the Greatest, Allah is the Greatest.", "all praise is to Allah."),
    },
    "eid_02": {
        "id": ("hadis_puasa", (42,), 2, "40, no. 90", "Rasulullah -shallallahu ‘alaihi wasallam- tidak berangkat", "butir kurma."),
        "en": ("bulugh", (179,), 1, "179, no. 512", "The messenger of", "some dates."),
    },
    "shawwal_01": {
        "id": ("hadis_puasa", (46,), 2, "44-45, no. 101", "Barangsiapa berpuasa pada bulan Ramadan", "setahun penuh."),
        "en": ("fasting_in_islam", (26,), 1, "26", "Whoever fasts Ramadhān and then", "for all time."),
    },
}

ROWS = {
    "lastten_01": {
        "event": "ramadan_last_ten", "order": "6",
        "source_1_book": "At-Tirmidzi", "source_1_no": "3513", "source_2_book": "Ibnu Majah", "source_2_no": "3850",
        "grade": "sahih", "grader": "al-Albani",
        "reference": "Doa yang diajarkan Nabi ﷺ kepada Aisyah untuk malam Lailatul Qadar. HR. At-Tirmidzi dan Ibnu Majah; "
                     "lafaz Arab dari Sunan Ibnu Majah.",
    },
    "eid_01": {
        "event": "ramadan_eid", "order": "4",
        "source_1_book": "Ibnu Abi Syaibah, takbir sahabat Ibnu Mas‘ud", "source_1_no": "",
        "grade": "sahih", "grader": "al-Albani",
        "reference": "Lafaz takbir sahabat Ibnu Mas‘ud, bukan sabda Nabi ﷺ. Diriwayatkan Ibnu Abi Syaibah dalam al-Mushannaf "
                     "tentang takbir beliau dari Arafah sampai hari Nahar; sanadnya disahihkan al-Albani (Irwa’ al-Ghalil 3/125). "
                     "Buku sumber terjemah memuatnya untuk takbir Idulfitri.",
    },
    "eid_02": {
        "event": "ramadan_eid", "order": "5", "kind": "hadith",
        "source_1_book": "Al-Bukhari", "source_1_no": "953",
        "grade": "sahih", "grader": "Al-Bukhari",
        "reference": "HR. Al-Bukhari, dari Anas bin Malik.",
    },
    "shawwal_01": {
        "event": "ramadan_shawwal", "order": "1", "kind": "hadith",
        "source_1_book": "Muslim", "source_1_no": "1164",
        "grade": "sahih", "grader": "Muslim",
        "reference": "HR. Muslim, dari Abu Ayyub al-Anshari.",
    },
}

MARKS = re.compile("[\u064b-\u0670\u0640\u200e\u200f]")


def bare(text: str) -> str:
    return MARKS.sub("", text)


def arabic_span(text: str, first: str, last: str) -> str:
    """[span] for Arabic: the anchors are given without marks, the text is returned as it stands."""
    text = " ".join(text.replace("\u200f", "").split())
    at = [i for i, c in enumerate(text) if not MARKS.match(c)]
    letters = "".join(text[i] for i in at)
    start = letters.index(first)
    end = at[letters.index(last, start) + len(last) - 1] + 1
    while end < len(text) and MARKS.match(text[end]):
        end += 1
    return text[at[start]:end]


def vowelled(text: str, corpus: list[str]) -> str:
    """[text] with each of PHRASES in the commonest marked spelling of the same letters in [corpus]."""
    def swap(m: re.Match) -> str:
        seen: dict[str, int] = {}
        for entry in corpus:
            at = [i for i, c in enumerate(entry) if not MARKS.match(c)]
            letters = "".join(entry[i] for i in at)
            for f in re.finditer(rf"(?<!\w){m.group()}(?!\w)", letters):
                end = at[f.end() - 1] + 1
                while end < len(entry) and MARKS.match(entry[end]):
                    end += 1
                form = entry[at[f.start()]:end]
                seen[form] = seen.get(form, 0) + 1
        if not seen:
            raise SystemExit(f"no vowelled form of {m.group()}")
        return max(seen, key=lambda w: (seen[w], len(w)))

    letters = bare(text)
    if re.sub("|".join(PHRASES), "", letters).strip(" ،"):
        raise SystemExit("the text holds more than PHRASES")
    return re.sub("|".join(PHRASES), swap, letters)


def get(url: str) -> bytes:
    with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": USER_AGENT}), timeout=300) as r:
        return r.read()


def dataset(ref: str) -> str:
    return json.loads(get(DATASET.format(ref)))["hadiths"][0]["text"]


def page_text(pdf: Path, pages: tuple[int, ...], columns: int) -> str:
    """The pages' text; a two-column page is read column by column, its page number dropped."""
    out = []
    for page in pages:
        for col in range(columns):
            crop = ["-x", str(269 * col), "-y", "0", "-W", "269", "-H", "700"] if columns > 1 else []
            out.append(subprocess.run(["pdftotext", "-f", str(page), "-l", str(page), *crop, str(pdf), "-"],
                                      capture_output=True, text=True, check=True).stdout)
    text = " ".join(" ".join(out).split())
    for wrong, right in SCAN.items():
        text = text.replace(wrong, right)
    return text


def fetch(folder: Path) -> None:
    folder.mkdir(parents=True, exist_ok=True)
    pdfs, books = {}, {}
    for key, (title, url) in BOOKS.items():
        pdfs[key] = folder / url.rsplit("/", 1)[1]
        if not pdfs[key].exists():
            pdfs[key].write_bytes(get(url))
        data = pdfs[key].read_bytes()
        books[key] = {"title": title, "url": url, "bytes": len(data), "sha256": hashlib.sha256(data).hexdigest()}
    with CSV_PATH.open(encoding="utf-8", newline="") as f:
        corpus = [r["arabic"] for r in csv.DictReader(f) if r["id"] not in ROWS] + [dataset(WALILLAHI)]
    shamela = html.unescape(re.sub(r"<[^>]+>", "", get(TAKBIR).decode("utf-8")))
    takbir = arabic_span(shamela, "الله أكبر، الله أكبر، لا إله", "ولله الحمد")
    shawwal = fetch_one("ar", 65523)
    arabic = {
        "lastten_01": (arabic_span(dataset("ara-ibnmajah/3850"), "اللهم إنك", "عني"), DATASET.format("ara-ibnmajah/3850")),
        "eid_01": (vowelled(takbir, corpus), TAKBIR),
        "eid_02": (arabic_span(dataset("ara-bukhari/953"), "كان رسول", "تمرات"), DATASET.format("ara-bukhari/953")),
        "shawwal_01": (quote(shawwal["hadeeth"], 0), "HadeethEnc.com 65523"),
    }
    rows = {}
    for rid, cuts in CUTS.items():
        text, source = arabic[rid]
        rows[rid] = {"ar": {"text": text, "from": source}}
        if rid == "eid_01":
            rows[rid]["ar"]["unvowelled"] = takbir
        for lang, (book, pages, columns, printed, first, last) in cuts.items():
            rows[rid][lang] = {"text": span(page_text(pdfs[book], pages, columns), first, last), "book": book, "page": printed}
    doc = {"terms": "IslamHouse.com: republished unchanged, source credited (docs/islamhouse-licence-request.md).",
           "fetched": date.today().isoformat(), "books": books, "rows": rows}
    SNAPSHOT.write_text(json.dumps(doc, ensure_ascii=False, indent=1) + "\n", "utf-8")
    print(f"{len(rows)} texts saved to {SNAPSHOT.relative_to(ROOT)}")


def rows(snapshot: dict, fields: list[str]) -> list[dict]:
    out = []
    for rid, given in ROWS.items():
        texts = snapshot["rows"][rid]
        credit = [f"{label}: {snapshot['books'][texts[lang]['book']]['title']}, hal. {texts[lang]['page']}"
                  for lang, label in (("id", "Terjemah Indonesia"), ("en", "Terjemah Inggris"))]
        r = {f: "" for f in fields}
        r.update(given)
        r.update({
            "id": rid,
            "category": "ramadan",
            "is_quran": "tidak",
            "arabic": texts["ar"]["text"] if given.get("kind") else mark_phrases(texts["ar"]["text"]),
            "translation_id": texts["id"]["text"],
            "translation_en": texts["en"]["text"],
            "reference": f"{given['reference']} {'. '.join(credit)} (IslamHouse.com), dimuat tanpa diubah.",
            "notes": f"Teks Arab: {texts['ar']['from']}, diambil {snapshot['fetched']}.",
        })
        out.append(r)
    return out


def write(snapshot: dict) -> None:
    raw = CSV_PATH.read_bytes().decode("utf-8")
    old = list(csv.DictReader(io.StringIO(raw, newline="")))
    fields = list(old[0])
    kept = [r for r in old if r["id"] not in ROWS]
    new = rows(snapshot, fields)
    out = io.StringIO(newline="")
    w = csv.DictWriter(out, fieldnames=fields, lineterminator="\r\n" if "\r\n" in raw else "\n")
    w.writeheader()
    w.writerows(kept + new)
    CSV_PATH.write_bytes(out.getvalue().encode("utf-8"))
    print(f"{len(new)} texts from the books written; {len(kept) + len(new)} rows in total")


def main(argv: list[str] | None = None) -> int:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--fetch", type=Path, metavar="DIR", help="cut the texts anew; the PDFs (270 MB) are kept in DIR")
    args = ap.parse_args(argv)
    if args.fetch:
        fetch(args.fetch)
    else:
        write(json.loads(SNAPSHOT.read_text("utf-8")))
    return 0


if __name__ == "__main__":
    sys.exit(main())
