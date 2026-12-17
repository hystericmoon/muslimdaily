"""Tests for tools/text_marks.py. Neutral test strings only; no religious text."""
import unittest

import text_marks as tm


class TextMarksTest(unittest.TestCase):
    def test_double_brackets(self):
        self.assertEqual("قال: ألف باء.", tm.quote_pairs("قال: ((ألف باء))."))
        self.assertEqual("ألف (باء)", tm.quote_pairs("((ألف (باء)))"))
        self.assertEqual("[ (ألف (باء)) - جيم ]", tm.quote_pairs("[ (ألف (باء)) - ((جيم)) ]"))
        self.assertEqual("ألف", tm.quote_pairs("ألف))"))  # no partner
        self.assertEqual("باء", tm.quote_pairs("((باء", "«", "»"))
        self.assertEqual("«ألف». وباء", tm.clean_arabic_full("((ألف)).وباء"))

    def test_drops_the_pair_around_a_whole_translation(self):
        self.assertEqual(tm.clean_english("(One two (three) four.)"), "One two (three) four.")
        self.assertEqual(tm.clean_indonesian("“Satu dua”."), "Satu dua.")

    def test_keeps_pairs_that_do_not_enclose_everything(self):
        for text in ("(One.) (Two.)", "(One) two", "[One] two", "(One"):
            self.assertEqual(tm.clean_english(text), text)
        self.assertEqual(tm.clean_indonesian("“Satu” dan “dua”"), "“Satu” dan “dua”")

    def test_spaces_and_stops(self):
        self.assertEqual(tm.clean_english("One.Two , three( 4 ) five"), "One. Two, three(4) five")
        self.assertEqual(tm.clean_indonesian("orang- orang kepada- Nya, At- Tir 3/2.."), "orang-orang kepada-Nya, At-Tir 3/2.")

    def test_ellipsis_abbreviation_and_dash_stay(self):
        self.assertEqual(tm.clean_indonesian("Satu .. dan - dua - ..."), "Satu .. dan - dua - ...")
        self.assertEqual(tm.clean_english("one (i.e. two) 3:10"), "one (i.e. two) 3:10")

    def test_arabic_marks(self):
        self.assertEqual(tm.clean_arabic("ألـــف ، باء،تاء | [جيم]"), "ألف، باء، تاء | [جيم]")

    def test_same_words(self):
        self.assertTrue(tm.same_words("(One.) two", "One two"))
        self.assertFalse(tm.same_words("One two", "One too"))


if __name__ == "__main__":
    unittest.main()
