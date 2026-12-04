package id.haho.muslimdaily.feature.duas.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import java.text.Normalizer

private val MARKS = Regex("\\p{M}+")
private val SPACES = Regex("\\s+")

/** Lower-cased text without diacritics, plus for each char of it the index of the source char it came from. */
private class Folded(val text: String, val origin: IntArray)

private fun fold(s: String): Folded {
    val sb = StringBuilder()
    val origin = ArrayList<Int>()
    s.forEachIndexed { i, c ->
        val f = MARKS.replace(Normalizer.normalize(c.toString(), Normalizer.Form.NFD), "").lowercase()
        f.forEach { sb.append(it); origin.add(i) }
    }
    return Folded(sb.toString(), origin.toIntArray())
}

/**
 * Ranges of [text] to highlight for [query]: each whitespace-separated term of 2 or more characters,
 * matched case- and diacritic-insensitively at the start of a word (the search is a prefix search),
 * covering only the typed part. Overlapping ranges are merged.
 */
fun searchHighlightRanges(text: String, query: String): List<IntRange> {
    if (text.isEmpty()) return emptyList()
    val terms = query.trim().split(SPACES).map { fold(it).text }.filter { it.length >= 2 }.distinct()
    if (terms.isEmpty()) return emptyList()
    val folded = fold(text)
    val found = mutableListOf<IntRange>()
    for (term in terms) {
        var p = folded.text.indexOf(term)
        while (p >= 0) {
            if (p == 0 || !folded.text[p - 1].isLetterOrDigit()) {
                found += folded.origin[p]..folded.origin[p + term.length - 1]
            }
            p = folded.text.indexOf(term, p + 1)
        }
    }
    val merged = mutableListOf<IntRange>()
    for (r in found.sortedBy { it.first }) {
        val last = merged.lastOrNull()
        if (last != null && r.first <= last.last + 1) merged[merged.lastIndex] = last.first..maxOf(last.last, r.last)
        else merged += r
    }
    return merged
}

/**
 * This text with a background [mark] behind every match of [query]. The text colour is untouched unless
 * [matchColor] is given (secondary text, whose colour is too faint over the wash).
 */
fun AnnotatedString.withSearchHighlight(query: String?, mark: Color, matchColor: Color = Color.Unspecified): AnnotatedString {
    if (query.isNullOrBlank()) return this
    val ranges = searchHighlightRanges(text, query)
    if (ranges.isEmpty()) return this
    return buildAnnotatedString {
        append(this@withSearchHighlight)
        ranges.forEach { addStyle(SpanStyle(background = mark, color = matchColor), it.first, it.last + 1) }
    }
}
