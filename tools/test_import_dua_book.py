"""The duas from al-Qahtani's "Ad-Du'a min al-Kitab was-Sunnah": shipped as cut, nothing written."""
import csv
import json
import sys
import unicodedata
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent / "islamhouse"))
from import_dua_book import (CSV_PATH, FROM_HADITH, LEFT_OUT, SELECTED, SNAPSHOT, as_printed, joined,  # noqa: E402
                             phrases, rows)

SHIPPED = ("arabic", "translation_id", "translation_en", "grade", "grader", "event", "reference",
           "source_1_book", "source_1_no", "source_2_book", "source_2_no", "source_3_book", "source_3_no")


class ImportDuaBookTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.snapshot = json.loads(SNAPSHOT.read_text("utf-8"))
        with CSV_PATH.open(encoding="utf-8", newline="") as f:
            cls.shipped = {r["id"]: r for r in csv.DictReader(f) if r["id"].startswith("qahtani_")}

    def test_the_csv_holds_the_cut_texts(self):
        fields = list(next(iter(self.shipped.values())))
        made = {r["id"]: r for r in rows(self.snapshot, fields, {})}
        self.assertEqual(set(self.shipped), set(made))
        for rid, r in self.shipped.items():
            for field in SHIPPED:
                self.assertEqual(r[field], made[rid][field], (rid, field))
            texts = self.snapshot["entries"][str(int(rid[-3:]))]
            self.assertEqual(r["arabic"].replace(" |", ""), texts["ar"]["text"])
            self.assertEqual(r["count"], "")

    def test_the_grade_and_the_collections_are_in_the_books_footnote(self):
        graders = {"al-Albani": "Al-Albani", "Pentahqiq Musnad Ahmad": "Musnad", "al-Hakim": "Al-Hakim"}
        for number, (_, grade, grader, sources) in SELECTED.items():
            note = self.snapshot["entries"][str(number)]["id"]["note"].lower()
            note = unicodedata.normalize("NFKD", note).encode("ascii", "ignore").decode()  # ḥasan, ṣaḥīḥ -> hasan, sahih
            if grade:
                self.assertIn(graders[grader].lower(), note, number)
                self.assertRegex(note, {"sahih": "sahih", "hasan": "hasan"}[grade], number)
            else:
                self.assertEqual(sources[0][0], "Muslim")
                self.assertIn("muslim", note, number)

    def test_left_out_duas_are_not_imported(self):
        self.assertFalse(set(LEFT_OUT) & set(SELECTED))
        self.assertTrue(all(LEFT_OUT.values()))

    def test_the_printed_spelling_changes_no_letter(self):
        self.assertEqual(as_printed(0, "عِلْمًا نَافِعَاً  لاَ"), "عِلْمًا نَافِعًا لَا")
        self.assertRaises(SystemExit, as_printed, 0, "دعاء (1)")
        self.assertRaises(SystemExit, as_printed, 90, "دعاء")  # the place to correct must be there once

    def test_phrases_only_add_marks(self):
        for number in FROM_HADITH:
            text = self.snapshot["entries"][str(number)]["ar"]["text"]
            self.assertGreater(phrases(number, text).count("|"), 1)
            self.assertEqual(phrases(number, text).replace(" |", ""), text)

    def test_a_word_broken_at_a_hyphen_is_closed_up(self):
        self.assertEqual(joined("kepada- Mu   ya Allah"), "kepada-Mu ya Allah")


if __name__ == "__main__":
    unittest.main()
