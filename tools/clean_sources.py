#!/usr/bin/env python3
"""Keep remarks out of the source list (owner's decision, 25 Dec 2026).

The Hisnul Muslim importer splits a footnote ("HR. Al-Hakim, menurut pendapatnya, hadits tersebut
adalah shahih ...") at every comma, so remarks used to be listed as books. The rules:

  1. A remark that names no book is dropped, and so is "and other imams".
  2. "kecuali ..." is joined to the name it limits, as the footnote prints it.
  3. A comment after a book's name ("dengan lafazh yang sama") is cut off.

Nothing is respelled: every name is a run of the footnote's own words, and the whole footnote
stays in `reference`. "mauquf muallaq" and "mu'allaq" remarks stay, because without them the
source would look stronger than it is.

    python3 tools/clean_sources.py          # apply to content/source/duas.csv (safe to re-run)
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import segment_audio as sa  # noqa: E402

REMARK = re.compile(
    r"^(?:menurut (?:pendapat|riwayat)nya\b.*|hadits (?:tersebut|di atas) adalah s[ha]+hih"
    r"|lafazh hadits menurut riwayatnya|halaman|hal\.|sanadnya\b.*|lihatlah\b.*|ia menshahihkannya"
    r"|kalimatnya:.*|maksud\b.*|sedangkan kalimat\b.*|Ibnul Atsir berkata:.*|karena beliau\b.*|akhiratmu)$"
)
OTHER_IMAMS = re.compile(r"^(?:begitu juga |beberapa )?(?:imam|ahli) (?:(?:hadits|hadis) )?(?:yang )?lain$", re.I)
COMMENT = re.compile(
    r"\s+(?:dengan lafazh (?:hadits )?yang sama|meriwayatkannya dengan ringkas|meriwayatkannya dalam kitabnya)$"
)

# Books the footnote names that the remarks had pushed past the importer's limit of three.
RESTORED = {
    "travel_03": [("Ibnus Sunni", "no. 524")],
    "night_01": [("An-Nasai dalam ‘Amalul Yaum wal Lailah", ""), ("Ibnus Sunni", "")],
}
SLOTS = ("1", "2", "3")


def clean(sources: list[tuple[str, str]]) -> list[tuple[str, str]]:
    out: list[tuple[str, str]] = []
    for book, no in sources:
        if REMARK.match(book) or OTHER_IMAMS.match(book):
            continue
        if book.startswith("kecuali ") and out:
            out[-1] = (f"{out[-1][0]}, {book}", out[-1][1])
            continue
        out.append((COMMENT.sub("", book), no))
    return out


def apply(duas: Path = sa.DUAS) -> list[str]:
    fields, rows, newline = sa.read_csv(duas)
    changed = []
    for r in rows:
        before = [(r[f"source_{i}_book"], r[f"source_{i}_no"]) for i in SLOTS if r[f"source_{i}_book"]]
        after = clean(before)
        for book, no in RESTORED.get(r["id"], []):
            if book not in r["reference"] or no not in r["reference"]:
                raise ValueError(f"{r['id']}: {book} {no} is not in the footnote")
            if (book, no) not in after:
                after.append((book, no))
        if after == before:
            continue
        if not after or len(after) > len(SLOTS):
            raise ValueError(f"{r['id']}: {len(after)} sources left")
        for i, (book, no) in zip(SLOTS, after + [("", "")] * (len(SLOTS) - len(after))):
            r[f"source_{i}_book"], r[f"source_{i}_no"] = book, no
        changed.append(r["id"])
    if changed:
        sa.write_csv(duas, fields, rows, newline)
    return changed


if __name__ == "__main__":
    ids = apply()
    print(f"{len(ids)} rows: {', '.join(ids)}" if ids else "nothing to change")
