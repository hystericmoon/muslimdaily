import unittest

import move_notes as mn


def row(**kw):
    base = {"id": "x", "arabic": "a", "arabic_full": "", "translation_id": "i", "translation_id_full": "",
            "translation_en": "", "translation_en_full": "", "kind": "", "is_quran": "false"}
    base.update(kw)
    return base


class MoveNotesTest(unittest.TestCase):
    def test_glossary_note_moves_to_full(self):
        r = row(translation_en="(O Allah, save me from shirk.)(shirk: to associate others with Allah.)")
        self.assertEqual(mn.move(r), ["1 English note(s)"])
        self.assertEqual(r["translation_en"], "(O Allah, save me from shirk.)")
        self.assertIn("shirk: to associate", r["translation_en_full"])
        self.assertEqual(r["arabic_full"], "a")

    def test_meaning_alone_is_kept(self):
        r = row(translation_en="(O Allah, forgive me.)")
        self.assertEqual(mn.move(r), [])

    def test_quran_footnote_leaves_row_without_arabic_copy(self):
        r = row(is_quran="true", translation_en='Perhaps[1709] your Lord.\n[1709] i.e., promised.')
        self.assertEqual(mn.move(r), ["Qur'an footnotes"])
        self.assertEqual(r["translation_en"], "Perhaps your Lord.")
        self.assertEqual(r["arabic_full"], "")
        self.assertIn("[1709] i.e.", r["translation_en_full"])


if __name__ == "__main__":
    unittest.main()
