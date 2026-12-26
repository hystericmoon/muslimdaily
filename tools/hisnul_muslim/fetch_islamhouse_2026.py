"""Snapshots three Indonesian translations from IslamHouse's 2026 Hisnul Muslim.

    python3 -I tools/hisnul_muslim/fetch_islamhouse_2026.py DIR    # the PDF is kept in DIR

Hisnul Muslim numbers 227, 256 and 259: our PDF and Mahrus Ali's edition give only the Latin there,
so the rows had no Indonesian. The 2026 edition (PDF below, no translator named) translates them.
Owner's yes: 26 Dec 2026.

Writes content/source/import/islamhouse_hisn_id_2026.json: the PDF's sha256 and, per book number,
the text between two anchors on its page (whitespace collapsed; a word broken at a hyphen closed up
with the hyphen, as "milik-Nya" is written elsewhere in the book). Used by build_content.py for
`translation_id_from = islamhouse2026:<no>`.
"""
import hashlib
import json
import re
import subprocess
import sys
import urllib.request
from datetime import date
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools" / "hadeethenc"))
from import_hadeethenc import span  # noqa: E402

OUT = ROOT / "content/source/import/islamhouse_hisn_id_2026.json"
PDF_URL = "https://d1.islamhouse.com/data/id/ih_books/single/risala_id_hisnul_muslim.pdf"
EDITION = "Hisnul Muslim, Kumpulan Zikir dari Al-Qur`an dan Sunnah, edisi 2026, IslamHouse.com"
PRINTED = 1  # the printed page number is the PDF page minus one
# Hisnul Muslim number: (PDF page, first words, last words)
CUTS = {
    227: (150, "Dan bagi kalian", "juga"),
    256: (164, "Maha Suci Allah, dan segala puji", "Yang Maha Agung."),
    259: (165, "Maha Suci Allah Yang Maha Agung", "milik-Nya."),
}


def page_text(pdf: Path, page: int) -> str:
    out = subprocess.run(["pdftotext", "-layout", "-f", str(page), "-l", str(page), str(pdf), "-"],
                         capture_output=True, text=True, check=True).stdout
    return re.sub(r"(?<=\w)- (?=\w)", "-", " ".join(out.split()))


def main(argv: list[str]) -> int:
    if len(argv) != 1:
        print(__doc__)
        return 2
    folder = Path(argv[0])
    folder.mkdir(parents=True, exist_ok=True)
    pdf = folder / PDF_URL.rsplit("/", 1)[1]
    if not pdf.exists():
        req = urllib.request.Request(PDF_URL, headers={"User-Agent": "adwam-content-import"})
        with urllib.request.urlopen(req, timeout=120) as resp:
            pdf.write_bytes(resp.read())
    doc = {"source": PDF_URL, "edition": EDITION, "sha256": hashlib.sha256(pdf.read_bytes()).hexdigest(),
           "fetched": date.today().isoformat(), "entries": {}}
    for number, (page, first, last) in CUTS.items():
        text = span(page_text(pdf, page), first, last)
        doc["entries"][str(number)] = {"page": page - PRINTED, "text": text}
        print(f"{number}: {text}")
    OUT.write_text(json.dumps(doc, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
