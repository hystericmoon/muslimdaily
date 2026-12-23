package id.haho.muslimdaily.feature.duas.components

import id.haho.muslimdaily.data.settings.TranslationMode

/** Which of a dua's two translations the reader sees; where both, Indonesian comes first. */
internal data class ShownTranslations(val indonesian: Boolean, val english: Boolean)

/** The reader's translation setting, with a fallback when the chosen language has no text. */
internal fun shownTranslations(translationId: String, translationEn: String, mode: TranslationMode): ShownTranslations {
    // The few entries with no Indonesian at any source (translation_id_from "none") show the English.
    val english = translationEn.isNotBlank() && (mode != TranslationMode.INDONESIAN || translationId.isBlank())
    // The few entries with no English at the source show the Indonesian rather than the Arabic alone.
    val indonesian = translationId.isNotBlank() && (mode != TranslationMode.ENGLISH || !english)
    return ShownTranslations(indonesian, english)
}

/**
 * For a preview with room for one translation: the one shown, or the app language's where both
 * are. The text and its language tag; null when the dua has no translation.
 */
internal fun previewTranslation(
    translationId: String,
    translationEn: String,
    mode: TranslationMode,
    englishUi: Boolean,
): Pair<String, String>? {
    val shown = shownTranslations(translationId, translationEn, mode)
    return when {
        shown.english && (englishUi || !shown.indonesian) -> translationEn to "en"
        shown.indonesian -> translationId to "id"
        else -> null
    }
}
