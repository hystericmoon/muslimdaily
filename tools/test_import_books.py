"""The Ramadan texts cut from IslamHouse's books: shipped as cut, nothing written."""
import csv
import json
import sys
import unittest
from pathlib import Path

import check_sources

sys.path.insert(0, str(Path(__file__).resolve().parent / "islamhouse"))
from import_books import CSV_PATH, CUTS, ROWS, SNAPSHOT, arabic_span, bare, rows, vowelled  # noqa: E402


class ImportBooksTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.snapshot = json.loads(SNAPSHOT.read_text("utf-8"))
        with CSV_PATH.open(encoding="utf-8", newline="") as f:
            cls.shipped = [r for r in csv.DictReader(f) if r["id"] in ROWS]

    def test_the_csv_holds_the_cut_texts(self):
        self.assertEqual(self.shipped, rows(self.snapshot, list(self.shipped[0])))
        self.assertEqual(set(self.snapshot["rows"]), set(CUTS))
        for r in self.shipped:
            texts = self.snapshot["rows"][r["id"]]
            self.assertEqual(r["arabic"].replace(" |", ""), texts["ar"]["text"])
            self.assertEqual((r["translation_id"], r["translation_en"]), (texts["id"]["text"], texts["en"]["text"]))
            self.assertEqual((r["grade"], r["count"]), ("sahih", ""))

    def test_the_takbir_has_the_letters_of_its_source_and_names_the_companion(self):
        takbir = self.snapshot["rows"]["eid_01"]["ar"]
        self.assertEqual(bare(takbir["text"]), bare(takbir["unvowelled"]))
        row = next(r for r in self.shipped if r["id"] == "eid_01")
        self.assertIn("sahabat Ibnu Mas‘ud", row["source_1_book"])

    def test_helpers_keep_the_text(self):
        self.assertEqual(arabic_span("قَالَ اللَّهُمَّ إِنَّكَ عَفُوٌّ ثُمَّ", "اللهم", "عفو"), "اللَّهُمَّ إِنَّكَ عَفُوٌّ")
        self.assertEqual(vowelled("الله أكبر", ["قَالَ: اللَّهُ أَكْبَرُ"]), "اللَّهُ أَكْبَرُ")
        with self.assertRaises(SystemExit):
            vowelled("الله أكبر كبيرا", ["اللَّهُ أَكْبَرُ"])

    def test_a_book_of_another_size_is_reported(self):
        sizes = {b["url"]: b["bytes"] for b in self.snapshot["books"].values()}
        dua_book = json.loads(check_sources.DUA_BOOK.read_text("utf-8"))["books"]["dua"]
        sizes[dua_book["url"]] = dua_book["bytes"]
        self.assertEqual(check_sources.check_books(sizes.get), [])
        self.assertEqual(len(check_sources.check_books(lambda url: 1)), len(sizes))


if __name__ == "__main__":
    unittest.main()
