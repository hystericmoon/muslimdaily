"""Tests for the Hisnul Muslim importer helpers (no PDF or network needed)."""
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent / "hisnul_muslim"))
import fetch_audio  # noqa: E402
import fetch_english  # noqa: E402
import import_hisn  # noqa: E402
import weak_appendix  # noqa: E402


class TakhrijTest(unittest.TestCase):
    def test_books_and_numbers(self):
        self.assertEqual(
            import_hisn.split_takhrij("HR. Al-Bukhari 7/162, Muslim 4/2083."),
            [("Al-Bukhari", "7/162"), ("Muslim", "4/2083")],
        )

    def test_number_after_comma_attaches_to_book(self):
        self.assertEqual(import_hisn.split_takhrij("HR. Al-Hakim, 1/562. Al-Albani ..."), [("Al-Hakim", "1/562")])

    def test_grading_remark_is_not_a_source(self):
        self.assertEqual(
            import_hisn.split_takhrij("HR. Abu Dawud 1/303, dinyatakan shahih oleh Al-Albani dalam Shahih Abi Dawud 1/216."),
            [("Abu Dawud", "1/303")],
        )

    def test_variants_without_dot_or_hr(self):
        self.assertEqual(import_hisn.split_takhrij("HR Imam Al-Bukhari 8/237 dan Muslim 1/530."),
                         [("Al-Bukhari", "8/237"), ("Muslim", "1/530")])
        self.assertEqual(import_hisn.split_takhrij("HR. Al-Bukhari dalam Fathul Baari 11/113, Muslim 4/2083."),
                         [("Al-Bukhari", "11/113"), ("Muslim", "4/2083")])
        self.assertEqual(import_hisn.split_takhrij("Al-Muwaththa’ 2/992. Al-Albani berkata ..."), [("Al-Muwaththa’", "2/992")])

    def test_commentary_edition_is_dropped_from_book(self):
        self.assertEqual(import_hisn.split_takhrij("HR. Al-Bukhari 7/71 dengan Fathul Baari dan Muslim 4/2091."),
                         [("Al-Bukhari", "7/71"), ("Muslim", "4/2091")])

    def test_remarks_between_books_are_not_sources(self):
        self.assertEqual(
            import_hisn.split_takhrij("HR. Al-Hakim, menurut pendapatnya, hadits tersebut adalah shahih, Ahmad 1/2 dan Ibnus Sunni."),
            [("Al-Hakim", ""), ("Ahmad", "1/2"), ("Ibnus Sunni", "")],
        )
        self.assertEqual(import_hisn.split_takhrij("HR. Seluruh penyusun kitab Sunan, kecuali An-Nasai, lihat kitab X 7/47."),
                         [("Seluruh penyusun kitab Sunan, kecuali An-Nasai", "")])
        self.assertEqual(import_hisn.split_takhrij("HR. Abu Dawud 4/326, lihatlah kitab Shahih Ibnu Majah 2/305."),
                         [("Abu Dawud", "4/326")])

    def test_no_takhrij(self):
        self.assertEqual(import_hisn.split_takhrij("Lihat Zadul Ma'ad."), [])


class TidyArabicTest(unittest.TestCase):
    # Neutral strings: only the markers under test are real; no dua text is used.
    def test_verse_separator_becomes_ayah_sign(self):
        self.assertEqual(import_hisn.tidy_arabic("ا* ب *ج", None), "ا ۝ ب ۝ ج")

    def test_count_note_dropped_only_when_badge_matches(self):
        self.assertEqual(import_hisn.tidy_arabic("ا (ثَلاَثَ مَرَّاتٍ)", 3), "ا")
        self.assertEqual(import_hisn.tidy_arabic("ا (ثلاث مرات)", None), "ا (ثلاث مرات)")
        self.assertEqual(import_hisn.tidy_arabic("ا (عشر مرات)", 3), "ا (عشر مرات)")

    def test_conditional_note_is_kept(self):
        self.assertEqual(import_hisn.tidy_arabic("ا (ثلاث مرات إذا أصبح)", 3), "ا (ثلاث مرات إذا أصبح)")

    def test_full_stop_after_quran_bracket_dropped(self):
        self.assertEqual(import_hisn.tidy_arabic("﴿ا﴾. ب", None), "﴿ا﴾ ب")


class GradeTest(unittest.TestCase):
    def test_stated_verdicts(self):
        self.assertEqual(import_hisn.albani_grade("dinyatakan hasan oleh Al-Albani"), "hasan")
        self.assertEqual(import_hisn.albani_grade("Al-Albani menshahihkannya dalam Shahih An-Nasai"), "sahih")

    def test_no_verdict_without_albani_or_when_weak(self):
        self.assertEqual(import_hisn.albani_grade("HR. Al-Bukhari 7/162."), "")
        self.assertEqual(import_hisn.albani_grade("didla'ifkan oleh Al-Albani"), "")


class WeakAppendixTest(unittest.TestCase):
    APPENDIX = (
        "HADITS-HADITS LEMAH HISNUL MUSLIM 1. Do'a Ketika Masuk Rumah. "
        "“Dengan menyebut nama Allah kami masuk (ke rumah), dan dengan nama Allah kami keluar” "
        "(HR. Abu Dawud 4/325) Hadits ini didla’ifkan oleh Syaikh Al-Albani. "
        "4. Dzikir-dzikir Ketika Tidur. “Ya Allah! Jauhkanlah aku dari siksaan-Mu pada hari Engkau "
        "membangkitkan hamba-hamba-Mu” (dibaca 3 kali) (HR. Abu Dawud 4/311). Hadits ini dishahihkan oleh Al-Albani."
    )

    def test_matches_within_section_and_keeps_verdict(self):
        items = weak_appendix.items(self.APPENDIX)
        found = weak_appendix.match(
            items,
            {18: "“Dengan nama Allah, kami masuk (ke rumah), dengan nama Allah, kami keluar”",
             104: "“Ya Allah! Jauhkanlah aku dari siksaanMu pada hari Engkau membangkitkan hamba-hambaMu.”",
             5: "“Dengan nama Allah kami masuk”"},
            {18: "BACAAN APABILA MASUK RUMAH", 104: "BACAAN SEBELUM TIDUR", 5: "DOA PAKAIAN"},
        )
        self.assertTrue(found[18]["weak"])
        self.assertFalse(found[104]["weak"])
        self.assertEqual(found[104]["count"], "(dibaca 3 kali)")
        self.assertNotIn(5, found)


class FetchEnglishTest(unittest.TestCase):
    def test_unclosed_chapter_title_is_repaired(self):
        raw = '{\n\t"What to say when you feel frightened: \n\t[\n\t\t{"ID": 245}\n\t]\n}'
        fixed = fetch_english.UNCLOSED_TITLE.sub(r'\1":', raw)
        self.assertIn('"What to say when you feel frightened":', fixed)

    def test_well_formed_titles_are_left_alone(self):
        raw = '{\n\t"Title": \n\t[\n\t]\n}'
        self.assertEqual(fetch_english.UNCLOSED_TITLE.sub(r'\1":', raw), raw)

    def test_pdf_entry_takes_the_english_after_the_arabic(self):
        text = "\n".join([
            "\u0623\u0628\u062a -184", "Other entry.(1)",
            "\u0623\u0628\u062a\u062b \u062c\u062d -185", "\u064e \u064f",
            "\u201cTranslit line\u201d.",
            "First line of the English (a note),", "second line.(1)",
            "75", "Next chapter",
        ])
        self.assertEqual(fetch_english.pdf_entry(text, 185), "First line of the English (a note), second line.")
        self.assertIsNone(fetch_english.pdf_entry(text, 999))


class AudioUrlTest(unittest.TestCase):
    def test_url_kept_and_made_https(self):
        self.assertEqual(fetch_audio.audio_url({"ID": 152, "AUDIO": "http://www.hisnmuslim.com/audio/ar/152.mp3"}),
                         "https://www.hisnmuslim.com/audio/ar/152.mp3")

    def test_missing_number_takes_the_entry_id(self):
        self.assertEqual(fetch_audio.audio_url({"ID": 153, "AUDIO": "http://www.hisnmuslim.com/audio/ar/.mp3"}),
                         "https://www.hisnmuslim.com/audio/ar/153.mp3")

    def test_no_audio(self):
        self.assertIsNone(fetch_audio.audio_url({"ID": 1, "AUDIO": ""}))


if __name__ == "__main__":
    unittest.main()
