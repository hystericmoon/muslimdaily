#!/usr/bin/env python3
"""Moves the book's notes out of the dua row (owner, 18 Dec 2026: the row holds only what the
reader says and its meaning). Nothing is deleted: the whole text stays in the *_full fields,
shown under "Lihat teks lengkap di kitab". Words are only cut, never written.

    python3 -I tools/move_notes.py [--dry-run]

1. English glossary notes after a Hisnul Muslim translation, e.g. "(shirk: to associate ...)",
   "(This supplication is ...)": the bracketed note leaves `translation_en`.
2. Saheeh International footnotes in Qur'an rows: the "[1709]" marks and the "[1709] i.e. ..."
   lines leave `translation_en`.
3. after_salah_02: the count note "[ثلاثاً]" leaves `arabic` (it is an instruction, not said).
When a row had no full text yet, the full fields get the row's text as it was.
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import segment_audio as sa  # noqa: E402

NOTE = re.compile(r"^(\(al\)|[\w\-' ]{1,40}:\s|This supplication|Meaning of|There are other views|"
                  r"A saAA|Allah does not create|If you then die)", re.I)
FOOTNOTE_MARK = re.compile(r"\[\d{3,4}\]")
FOOTNOTE_LINE = re.compile(r"\n\s*\[\d{3,4}\][^\n]*")
COUNT_NOTE = {"after_salah_02": "[ثلاثاً]"}


def top_groups(text: str) -> list[tuple[int, int]] | None:
    """(start, end) of each top-level "( ... )" group; None if the brackets do not pair."""
    out, depth, start = [], 0, 0
    for i, ch in enumerate(text):
        if ch == "(":
            if depth == 0:
                start = i
            depth += 1
        elif ch == ")" and depth:
            depth -= 1
            if depth == 0:
                out.append((start, i + 1))
    return None if depth else out


def note_spans(text: str) -> list[tuple[int, int]]:
    groups = top_groups(text) or []
    if len(groups) < 2:
        return []
    return [(a, b) for a, b in groups if NOTE.match(text[a + 1:b - 1].strip())]


def cut(text: str, spans: list[tuple[int, int]]) -> str:
    for a, b in reversed(spans):
        text = text[:a] + text[b:]
    return re.sub(r"\s{2,}", " ", text).strip()


def keep_full(row: dict, arabic: bool = True) -> None:
    """The row's text as it was goes into the full fields, if they are empty. Qur'an rows keep
    no Arabic copy (the build refuses a full text equal to the row): their translator's footnotes
    stay in the data only."""
    if arabic and not row["arabic_full"].strip():
        row["arabic_full"] = row["arabic"].replace(" | ", " ").replace("|", " ")
        row["translation_id_full"] = row["translation_id_full"] or row["translation_id"]
    row["translation_en_full"] = row["translation_en_full"] or row["translation_en"]


def move(row: dict) -> list[str]:
    done = []
    en = row["translation_en"]
    if row.get("kind") != "hadith" and row.get("is_quran", "").lower() not in ("true", "1", "ya", "yes"):
        spans = note_spans(en)
        if spans:
            keep_full(row)
            row["translation_en"] = cut(en, spans)
            done.append(f"{len(spans)} English note(s)")
    en = row["translation_en"]
    if FOOTNOTE_MARK.search(en):
        keep_full(row, arabic=False)
        row["translation_en"] = re.sub(r"\s{2,}", " ", FOOTNOTE_MARK.sub("", FOOTNOTE_LINE.sub("", en))).strip()
        done.append("Qur'an footnotes")
    note = COUNT_NOTE.get(row["id"])
    if note and note in row["arabic"]:
        keep_full(row)
        row["arabic"] = re.sub(r"\s*" + re.escape(note), "", row["arabic"])
        done.append("count note")
    return done


def main() -> int:
    fields, rows, nl = sa.read_csv(sa.DUAS)
    for row in rows:
        done = move(row)
        if done:
            print(row["id"], ", ".join(done))
    if "--dry-run" not in sys.argv:
        sa.write_csv(sa.DUAS, fields, rows, nl)
    return 0


if __name__ == "__main__":
    sys.exit(main())
