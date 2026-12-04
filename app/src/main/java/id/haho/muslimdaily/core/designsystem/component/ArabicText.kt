package id.haho.muslimdaily.core.designsystem.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.em
import id.haho.muslimdaily.core.designsystem.theme.AmiriQuran
import id.haho.muslimdaily.core.designsystem.theme.AdwamTheme

private val ArabicLocale = LocaleList("ar")

/**
 * The only way Arabic is rendered in the app. Always RTL, always tagged with the Arabic locale so
 * TalkBack switches to an Arabic voice (the locale is carried to accessibility as a LocaleSpan),
 * regardless of the surrounding LTR layout.
 */
@Composable
fun ArabicText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = AdwamTheme.arabic.arabicBody,
    color: Color = LocalContentColor.current,
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
    clampToWords: Boolean = false,
    noteColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    commaColor: Color = MaterialTheme.colorScheme.primary,
) {
    val annotated = remember(text) { arabicAnnotated(text) }
    ArabicText(annotated, modifier, style, color, textAlign, maxLines = maxLines, clampToWords = clampToWords, noteColor = noteColor, commaColor = commaColor)
}

@Composable
fun ArabicText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    style: TextStyle = AdwamTheme.arabic.arabicBody,
    color: Color = LocalContentColor.current,
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
    clampToWords: Boolean = false,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    /** Book notes and pause commas, for text on a tinted container where the defaults would not reach 4.5:1. */
    noteColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    commaColor: Color = MaterialTheme.colorScheme.primary,
) {
    val shown = remember(text, noteColor, commaColor, color) {
        val marked = withBookNotes(withQuranOrnaments(text), noteColor)
        // Text drawn muted as a whole (a footnote, a preview line) keeps its commas muted too.
        if (color == noteColor) marked else withPauseCommas(marked, commaColor, noteColor)
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        if (clampToWords && maxLines in 1 until Int.MAX_VALUE) {
            // A preview that is cut at the line limit ends at a whole word, never in the middle of
            // one (audit M10). The cut is measured here, in composition, so the first frame already
            // shows the final text (no second pass after a layout callback).
            val measurer = rememberTextMeasurer()
            val density = LocalDensity.current
            val resolved = LocalTextStyle.current.merge(style).copy(textAlign = textAlign)
            BoxWithConstraints(modifier.fillMaxWidth()) {
                val width = constraints.maxWidth
                val displayed = remember(shown, maxLines, width, resolved, density) {
                    clampedPreview(measurer, shown, resolved, maxLines, width, density)
                }
                Text(
                    text = displayed,
                    modifier = Modifier.fillMaxWidth(),
                    style = style,
                    color = color,
                    textAlign = textAlign,
                    maxLines = maxLines,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = onTextLayout,
                )
            }
        } else {
            Text(
                text = shown,
                modifier = modifier.fillMaxWidth(),
                style = style,
                color = color,
                textAlign = textAlign,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = onTextLayout,
            )
        }
    }
}

private fun TextLayoutResult.cutAt(maxLines: Int) =
    lineCount >= maxLines && (hasVisualOverflow || isLineEllipsized(maxLines - 1))

/**
 * [text] as it fits in [maxLines] lines of [width] px: unchanged if it fits, otherwise the longest
 * run of whole words plus "…". Falls back to [text] (the framework's own ellipsis) if not even the
 * first word fits.
 */
internal fun clampedPreview(
    measurer: TextMeasurer,
    text: AnnotatedString,
    style: TextStyle,
    maxLines: Int,
    width: Int,
    density: Density,
    layoutDirection: LayoutDirection = LayoutDirection.Rtl,
): AnnotatedString {
    if (width <= 0 || width == Constraints.Infinity) return text
    fun measure(t: AnnotatedString) = measurer.measure(
        t, style, overflow = TextOverflow.Ellipsis, maxLines = maxLines,
        constraints = Constraints(maxWidth = width), layoutDirection = layoutDirection, density = density,
    )
    val first = measure(text)
    if (!first.cutAt(maxLines)) return text
    var end = wordBoundaryBefore(text.text, first.getLineEnd(maxLines - 1, visibleEnd = true))
    while (end != null) {
        val candidate = buildAnnotatedString { append(text.subSequence(0, end!!)); append(ELLIPSIS) }
        if (!measure(candidate).cutAt(maxLines)) return candidate
        end = wordBoundaryBefore(text.text, end!! - 1)
    }
    return text
}

private const val ELLIPSIS = "…"

/** The end of the last whole word that fits in the first [limit] characters, or null if there is none. */
internal fun wordBoundaryBefore(text: String, limit: Int): Int? {
    var i = limit.coerceIn(0, text.length)
    // Inside a word: step back to the space before it.
    if (i < text.length && !text[i].isWhitespace()) {
        while (i > 0 && !text[i - 1].isWhitespace()) i--
    }
    while (i > 0 && text[i - 1].isWhitespace()) i--
    return i.takeIf { it > 0 }
}

/**
 * The verse-end sign (۝) and the ornate Qur'anic brackets (﴾ ﴿) are drawn with Amiri Quran in
 * every typeface: Naskh-style UI faces draw them as a plain circle and brace-like brackets, which
 * read as stray punctuation inside a dua.
 */
internal val ORNAMENTS = setOf('\u06DD', '\uFD3E', '\uFD3F')

private fun withQuranOrnaments(text: AnnotatedString): AnnotatedString {
    if (text.none { it in ORNAMENTS }) return text
    return buildAnnotatedString {
        append(text)
        text.forEachIndexed { i, c ->
            if (c in ORNAMENTS) addStyle(SpanStyle(fontFamily = AmiriQuran), i, i + 1)
        }
    }
}

/**
 * The book's notes inside an entry, in single brackets: "[وإذا أمسى قال …]", "(ثلاثاً)". They are
 * not recited, so they are drawn smaller and in the secondary text colour (onSurfaceVariant keeps
 * them above 4.5:1; the size is the cue that doesn't rely on colour). "((" … "))" marks the quoted
 * dua itself and is left alone.
 */
fun withBookNotes(text: AnnotatedString, color: Color): AnnotatedString {
    val ranges = bookNoteRanges(text.text)
    if (ranges.isEmpty()) return text
    // Text that already has its own colour (the phrase on the gold fill) keeps it.
    val coloured = text.spanStyles.filter { it.item.color != Color.Unspecified }
    return buildAnnotatedString {
        append(text)
        ranges.forEach { r ->
            addStyle(SpanStyle(fontSize = NOTE_SIZE), r.first, r.last + 1)
            if (coloured.none { it.start <= r.last && it.end > r.first }) addStyle(SpanStyle(color = color), r.first, r.last + 1)
        }
    }
}

/**
 * The book's comma (،) marks where the reader pauses. It is drawn in [color] (the palette's
 * primary: 4.5:1 or more on the surface and on the gold fill of the playing phrase, in both
 * themes) so the pause is easy to find in a flowing line; the glyph itself stays, so colour is
 * not the only cue. Commas inside a book note or a phrase drawn in [muted] (not in the
 * recording) keep that colour. Owner's choice B, 2 Nov 2026.
 */
fun withPauseCommas(text: AnnotatedString, color: Color, muted: Color): AnnotatedString {
    if (PAUSE_COMMA !in text.text) return text
    val notes = bookNoteRanges(text.text)
    val mutedSpans = text.spanStyles.filter { it.item.color == muted }
    return buildAnnotatedString {
        append(text)
        text.text.forEachIndexed { i, c ->
            if (c != PAUSE_COMMA) return@forEachIndexed
            if (notes.any { i in it } || mutedSpans.any { i >= it.start && i < it.end }) return@forEachIndexed
            addStyle(SpanStyle(color = color), i, i + 1)
        }
    }
}

private const val PAUSE_COMMA = '\u060C'

/** A plain-text [withBookNotes], for translations: "(yang berhak disembah)", "( 127 )". */
fun bookNotesMuted(text: String, color: Color): AnnotatedString =
    withBookNotes(AnnotatedString(text), color)

private val NOTE_SIZE = 0.85.em

/** Index ranges of single-bracket groups, outermost only; "((" and "))" are not groups. */
internal fun bookNoteRanges(text: String): List<IntRange> {
    val out = mutableListOf<IntRange>()
    var i = 0
    while (i < text.length) {
        val c = text[i]
        val doubled = c == '(' && (text.getOrNull(i + 1) == '(' || text.getOrNull(i - 1) == '(')
        if ((c == '[' || c == '(') && !doubled) {
            val close = if (c == '[') ']' else ')'
            var depth = 0
            var j = i
            while (j < text.length) {
                if (text[j] == c) depth++
                if (text[j] == close && --depth == 0) break
                j++
            }
            if (j < text.length) {
                out += i..j
                i = j + 1
                continue
            }
        }
        i++
    }
    return out
}

/** Wraps Arabic in an AnnotatedString whose single span carries the Arabic locale. */
fun arabicAnnotated(text: String): AnnotatedString = buildAnnotatedString {
    withStyle(SpanStyle(localeList = ArabicLocale)) { append(text) }
}

/**
 * Isolates a run of opposite-direction text (e.g. an Arabic word inside an Indonesian sentence) with
 * Unicode FSI/PDI so neighbouring punctuation and numbers keep their order.
 */
fun bidiIsolate(text: String): String = FSI + text + PDI

private const val FSI = "\u2068"
private const val PDI = "\u2069"
