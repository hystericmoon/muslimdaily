package id.haho.muslimdaily.feature.settings

import java.text.Normalizer

/** What the search matches on for one Settings row. */
data class SettingsSearchText(val title: String, val summary: String?, val keywords: String)

private val Marks = Regex("\\p{Mn}+")
private val Apostrophes = Regex("['’‘ʻʾʿ`]")
private val Spaces = Regex("\\s+")

/** Lower-cases, strips diacritics and apostrophes, so "Dzuhur", "dzuhur" and "Jumu’ah" / "jumuah" match. */
internal fun normalizeForSearch(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD).replace(Marks, "").replace(Apostrophes, "").lowercase()

/**
 * The rows that match [query], in their original order. Every word of the query must appear
 * (as a substring) in the row's title, summary or keywords. A blank query matches nothing here:
 * callers show the normal groups instead.
 */
fun <T> filterSettings(rows: List<T>, query: String, text: (T) -> SettingsSearchText): List<T> {
    val words = normalizeForSearch(query).split(Spaces).filter { it.isNotEmpty() }
    if (words.isEmpty()) return emptyList()
    return rows.filter { row ->
        val t = text(row)
        val haystack = normalizeForSearch(listOfNotNull(t.title, t.summary, t.keywords).joinToString(" "))
        words.all { it in haystack }
    }
}
