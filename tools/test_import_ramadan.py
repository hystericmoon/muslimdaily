"""The Ramadan guide: whole hadiths from HadeethEnc, nothing cut, written or chosen twice."""
import csv
import json
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent / "hadeethenc"))
from import_ramadan import CSV_PATH, EXCLUDED, ROOT, SELECTED, SNAPSHOT, rows  # noqa: E402

FIELDS = ["id", "category", "event", "order", "kind", "is_quran", "arabic", "translation_id", "translation_en",
          "count", "grade", "grader", "source_1_book", "source_1_no", "source_2_book", "source_2_no", "reference", "notes"]


class ImportRamadanTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.snapshot = json.loads(SNAPSHOT.read_text("utf-8"))
        cls.rows = rows(cls.snapshot, FIELDS)

    def test_every_text_is_the_whole_hadith(self):
        for r in self.rows:
            h = self.snapshot["hadeeths"][r["id"].removeprefix("ramadan_")]
            with self.subTest(r["id"]):
                self.assertEqual(r["arabic"], h["ar"]["hadeeth"].strip())
                self.assertEqual(r["translation_id"], h["id"]["hadeeth"].strip())
                self.assertEqual(r["translation_en"], h["en"]["hadeeth"].strip())
                self.assertIn(r["grade"], {"sahih", "hasan"})
                self.assertEqual((r["kind"], r["count"]), ("hadith", ""))
                self.assertTrue(r["source_1_no"])

    def test_each_hadith_is_chosen_once_and_not_excluded(self):
        ids = [hid for topic in SELECTED.values() for hid, _ in topic]
        self.assertEqual(len(ids), len(set(ids)))
        self.assertFalse(set(ids) & set(EXCLUDED))

    def test_topics_match_the_taxonomy(self):
        taxonomy = json.loads((ROOT / "content/taxonomy.json").read_text("utf-8"))
        ramadan = next(c for c in taxonomy["categories"] if c["id"] == "ramadan")
        self.assertEqual([*SELECTED, "ramadan_shawwal"], [e["id"] for e in ramadan["events"]])

    def test_the_csv_holds_the_imported_rows(self):
        with CSV_PATH.open(encoding="utf-8", newline="") as f:
            shipped = [{k: r[k] for k in FIELDS} for r in csv.DictReader(f) if r["id"].startswith("ramadan_")]
        self.assertEqual(shipped, self.rows)


if __name__ == "__main__":
    unittest.main()
