package id.haho.muslimdaily.feature.duas

import id.haho.muslimdaily.data.settings.TranslationMode
import id.haho.muslimdaily.data.settings.TranslationMode.BOTH
import id.haho.muslimdaily.data.settings.TranslationMode.ENGLISH
import id.haho.muslimdaily.data.settings.TranslationMode.INDONESIAN
import id.haho.muslimdaily.feature.duas.components.ShownTranslations
import id.haho.muslimdaily.feature.duas.components.previewTranslation
import id.haho.muslimdaily.feature.duas.components.shownTranslations
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ShownTranslationsTest {
    private fun shown(id: String, en: String, mode: TranslationMode) = shownTranslations(id, en, mode)

    @Test fun followsTheSetting() {
        assertEquals(ShownTranslations(indonesian = true, english = false), shown("id", "en", INDONESIAN))
        assertEquals(ShownTranslations(indonesian = false, english = true), shown("id", "en", ENGLISH))
        assertEquals(ShownTranslations(indonesian = true, english = true), shown("id", "en", BOTH))
    }

    @Test fun blankLanguageFallsBackToTheOther() {
        TranslationMode.entries.forEach { mode ->
            assertEquals(ShownTranslations(indonesian = false, english = true), shown(" ", "en", mode), "$mode")
            assertEquals(ShownTranslations(indonesian = true, english = false), shown("id", "", mode), "$mode")
            assertEquals(ShownTranslations(indonesian = false, english = false), shown("", "", mode), "$mode")
        }
    }

    @Test fun previewWithBothUsesTheAppLanguage() {
        assertEquals("teks" to "id", previewTranslation("teks", "text", BOTH, englishUi = false))
        assertEquals("text" to "en", previewTranslation("teks", "text", BOTH, englishUi = true))
    }

    @Test fun previewFollowsTheSettingOverTheAppLanguage() {
        assertEquals("teks" to "id", previewTranslation("teks", "text", INDONESIAN, englishUi = true))
        assertEquals("text" to "en", previewTranslation("teks", "text", ENGLISH, englishUi = false))
    }

    @Test fun previewTakesTheAvailableOne() {
        assertEquals("teks" to "id", previewTranslation("teks", "", BOTH, englishUi = true))
        assertEquals("text" to "en", previewTranslation("", "text", BOTH, englishUi = false))
        assertNull(previewTranslation("", "", BOTH, englishUi = true))
    }
}
