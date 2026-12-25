"""The source list names books only, in the footnote's own words."""
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import clean_sources as cs  # noqa: E402
import segment_audio as sa  # noqa: E402


class CleanSourcesTest(unittest.TestCase):
    def test_drops_remarks_and_other_imams(self):
        self.assertEqual([("Al-Hakim", "2044")], cs.clean(
            [("Al-Hakim", "2044"), ("menurut pendapatnya", ""), ("hadits tersebut adalah shahih", "")]))
        self.assertEqual([("Ahmad", "1")], cs.clean([("Ahmad", "1"), ("imam yang lain", "4/403")]))

    def test_joins_an_exception_and_cuts_a_comment(self):
        self.assertEqual([("Ashhabus Sunan, kecuali An-Nasai", "(Abu Dawud 1)")], cs.clean(
            [("Ashhabus Sunan", "(Abu Dawud 1)"), ("kecuali An-Nasai", "")]))
        self.assertEqual([("Muslim", "4/2071")], cs.clean([("Muslim dengan lafazh yang sama", "4/2071")]))

    def test_keeps_a_remark_about_a_weaker_chain(self):
        kept = [("Al-Bukhari", "1/82"), ("dari hadits ‘Amar z secara mauquf muallaq", "")]
        self.assertEqual(kept, cs.clean(kept))

    def test_shipped_rows_are_clean(self):
        _, rows, _ = sa.read_csv(sa.DUAS)
        for r in rows:
            sources = [(r[f"source_{i}_book"], r[f"source_{i}_no"]) for i in cs.SLOTS if r[f"source_{i}_book"]]
            with self.subTest(r["id"]):
                self.assertTrue(sources)
                self.assertEqual(sources, cs.clean(sources))


if __name__ == "__main__":
    unittest.main()
