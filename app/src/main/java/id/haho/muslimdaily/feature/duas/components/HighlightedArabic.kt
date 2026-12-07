package id.haho.muslimdaily.feature.duas.components

import androidx.compose.foundation.clickable
import androidx.compose.material3.ButtonDefaults
import id.haho.design.glass.GlassOutlinedButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import id.haho.muslimdaily.R
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import id.haho.muslimdaily.data.settings.PhraseFill
import id.haho.muslimdaily.data.settings.PhraseLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.withStyle
import id.haho.muslimdaily.core.designsystem.component.ArabicText
import id.haho.muslimdaily.core.designsystem.component.arabicAnnotated
import androidx.compose.ui.graphics.PathEffect
import id.haho.design.theme.HahoTheme
import id.haho.muslimdaily.core.designsystem.theme.AdwamTheme
import id.haho.muslimdaily.core.designsystem.theme.AdwamDimens
import id.haho.muslimdaily.core.model.Phrase
import kotlin.math.max
import kotlin.math.min

/**
 * Arabic text with the phrase being recited marked by a gold fill behind it plus an underline in
 * the indicator colour, so the state never depends on colour alone. Text on the fill switches to
 * the on-fill colour to keep 4.5:1 contrast.
 */
@Composable
fun HighlightedArabic(
    text: String,
    phrases: List<Phrase>,
    activePhrase: Int,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = androidx.compose.material3.LocalContentColor.current,
) {
    val colors = AdwamTheme.colors
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val active = phrases.getOrNull(activePhrase)
    val unheard = phrases.filter { it.unheard }.map { it.range }
    val annotated = remember(text, active, colors, unheard, muted) {
        buildAnnotatedString {
            withStyle(SpanStyle(localeList = LocaleList("ar"))) {
                append(text)
                unheard.forEach { addStyle(SpanStyle(color = muted), it.first, it.last + 1) }
                if (active != null) addStyle(SpanStyle(color = colors.onHighlightFill), active.range.first, active.range.last + 1)
            }
        }
    }
    HighlightedText(annotated, active?.range, style, modifier, color, dashed = unheard)
}

/** A neutral background behind one phrase of a flowing text, with an optional outline. */
private data class PhraseBackground(val range: IntRange, val fill: Color, val border: Color? = null, val bubble: Boolean = false)

/**
 * [annotated] with [backgrounds] drawn behind their phrases, then the gold fill and underline
 * behind [range], line by line, so a phrase that wraps keeps its shape on each line.
 */
@Composable
private fun HighlightedText(
    annotated: AnnotatedString,
    range: IntRange?,
    style: TextStyle,
    modifier: Modifier,
    color: Color,
    backgrounds: List<PhraseBackground> = emptyList(),
    dashed: List<IntRange> = emptyList(),
    follow: FollowPhrase? = null,
) {
    val colors = AdwamTheme.colors
    val dashColor = MaterialTheme.colorScheme.onSurfaceVariant
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    // The lines the active range covers, in the window, for the scrolling parent.
    fun reportRange() {
        val l = layout ?: return
        val c = coordinates ?: return
        if (follow == null || range == null || range.isEmpty() || !c.isAttached) return
        val top = c.positionInRoot().y
        follow.report(Rect(0f, top + l.getLineTop(l.getLineForOffset(range.first)), c.size.width.toFloat(), top + l.getLineBottom(l.getLineForOffset(range.last))))
    }
    val density = LocalDensity.current
    val underline = with(density) { AdwamDimens.highlightUnderline.toPx() }
    val radius = with(density) { HahoTheme.spacing.xs.toPx() }
    val bubbleRadius = with(density) { HahoTheme.spacing.md.toPx() }
    val stroke = with(density) { HahoTheme.dimens.divider.toPx() }
    val padX = with(density) { HahoTheme.spacing.xs.toPx() }

    ArabicText(
        text = annotated,
        style = style,
        color = color,
        onTextLayout = { layout = it; reportRange() },
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coordinates = it; reportRange() }
            .drawBehind {
                val l = layout ?: return@drawBehind
                backgrounds.forEach { bg ->
                    val r = if (bg.bubble) bubbleRadius else radius
                    l.forEachLineBox(bg.range, padX) { left, top, right, bottom ->
                        val corner = CornerRadius(r, r)
                        drawRoundRect(bg.fill, Offset(left, top), Size(right - left, bottom - top), corner)
                        bg.border?.let { drawRoundRect(it, Offset(left, top), Size(right - left, bottom - top), corner, style = Stroke(stroke)) }
                    }
                }
                // A phrase the recording leaves out: a dotted line under it, so the state is not
                // carried by its muted colour alone.
                val dash = PathEffect.dashPathEffect(floatArrayOf(underline, underline))
                dashed.forEach { r ->
                    l.forEachLineBox(r, 0f) { left, _, right, bottom ->
                        val y = bottom - underline
                        drawLine(dashColor, Offset(left, y), Offset(right, y), strokeWidth = underline / 2, pathEffect = dash)
                    }
                }
                if (range == null || range.isEmpty()) return@drawBehind
                l.forEachLineBox(range, padX) { left, top, right, bottom ->
                    drawRoundRect(
                        color = colors.highlightFill,
                        topLeft = Offset(left, top),
                        size = Size(right - left, bottom - top),
                        cornerRadius = CornerRadius(radius, radius),
                    )
                    drawRect(
                        color = colors.highlightIndicator,
                        topLeft = Offset(left, bottom - underline),
                        size = Size(right - left, underline),
                    )
                }
            },
    )
}

/** Calls [box] with the left, top, right and bottom of [range] on each line it covers. */
private inline fun TextLayoutResult.forEachLineBox(range: IntRange, padX: Float, box: (Float, Float, Float, Float) -> Unit) {
    if (range.isEmpty()) return
    for (line in getLineForOffset(range.first)..getLineForOffset(range.last)) {
        val lineStart = max(range.first, getLineStart(line))
        val lineEnd = min(range.last + 1, getLineEnd(line, visibleEnd = true))
        if (lineEnd <= lineStart) continue
        val x1 = getHorizontalPosition(lineStart, usePrimaryDirection = true)
        val x2 = getHorizontalPosition(lineEnd, usePrimaryDirection = true)
        box(min(x1, x2) - padX, getLineTop(line), max(x1, x2) + padX, getLineBottom(line))
    }
}

/**
 * The dua's phrases with the book's stop/continue cues, in the reader's [layout]: one phrase per
 * line, flowing text with a pause mark between phrases, or one phrase at a time. The phrase being
 * recited gets the gold fill and underline; with [onPlayFrom], a phrase that has its own audio
 * segment plays from there when tapped. Falls back to [HighlightedArabic] when the dua is a
 * single phrase.
 */
@Composable
fun PhraseLines(
    text: String,
    phrases: List<Phrase>,
    activePhrase: Int,
    style: TextStyle,
    modifier: Modifier = Modifier,
    layout: PhraseLayout = PhraseLayout.LINES,
    fill: PhraseFill = PhraseFill.NONE,
    onPlayFrom: ((Int) -> Unit)? = null,
    /** False when the player bar below has the phrase track and previous/next: focus mode shows the phrase alone. */
    focusNav: Boolean = true,
    /** Told where the active phrase is, so a scrolling parent can keep it in view. */
    follow: FollowPhrase? = null,
) {
    when {
        phrases.size < 2 -> HighlightedArabic(text, phrases, activePhrase, style, modifier)
        layout == PhraseLayout.INLINE -> PhraseFlow(phrases, activePhrase, style, modifier, fill, onPlayFrom, follow)
        // One phrase on screen has nothing to tell apart, so focus mode draws no fill.
        layout == PhraseLayout.FOCUS -> PhraseFocus(phrases, activePhrase, style, modifier, onPlayFrom, focusNav)
        else -> PhraseColumn(phrases, activePhrase, style, modifier, fill, onPlayFrom, follow)
    }
}

/** Background and outline for phrase [index] under [fill]; null when it has none. */
@Composable
private fun phraseBackground(fill: PhraseFill, index: Int): Pair<Color, Color?>? {
    val scheme = MaterialTheme.colorScheme
    return when (fill) {
        PhraseFill.NONE -> null
        // Two neutral tones a few percent apart (onSurface stays well above 4.5:1 on both). The tones alone are
        // about 1.1:1 in light, so every second phrase also gets an `outline` edge (1.4.11).
        PhraseFill.ALTERNATING -> if (index % 2 == 0) scheme.surfaceContainer to null else scheme.surfaceContainerHighest to scheme.outline
        // The `outline` token (about 4:1) so the bubble edge is visible in light as well as dark (1.4.11).
        PhraseFill.BUBBLES -> scheme.surfaceContainerHigh to scheme.outline
    }
}

/** Layout A: one phrase per line; the line break is the pause. */
@Composable
private fun PhraseColumn(
    phrases: List<Phrase>,
    activePhrase: Int,
    style: TextStyle,
    modifier: Modifier,
    fill: PhraseFill,
    onPlayFrom: ((Int) -> Unit)?,
    follow: FollowPhrase? = null,
) {
    val gap = if (fill == PhraseFill.BUBBLES) HahoTheme.spacing.sm else HahoTheme.spacing.xs
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap)) {
        phrases.forEach { phrase ->
            PhraseRow(
                phrase, phrase.index == activePhrase, style, onPlayFrom,
                modifier = if (follow != null && phrase.index == activePhrase) Modifier.onGloballyPositioned { follow.report(it.boundsInRoot()) } else Modifier,
                background = phraseBackground(fill, phrase.index), bubble = fill == PhraseFill.BUBBLES,
            )
        }
    }
}

/** One phrase as its own row: a 48dp target that plays from the phrase when it has a segment. */
@Composable
private fun PhraseRow(
    phrase: Phrase,
    active: Boolean,
    style: TextStyle,
    onPlayFrom: ((Int) -> Unit)?,
    modifier: Modifier = Modifier,
    background: Pair<Color, Color?>? = null,
    bubble: Boolean = false,
) {
    val shape = RoundedCornerShape(if (bubble) HahoTheme.spacing.md else HahoTheme.spacing.xs)
    val colors = AdwamTheme.colors
    val density = LocalDensity.current
    val underline = with(density) { AdwamDimens.highlightUnderline.toPx() }
    val playLabel = stringResource(R.string.dua_play_from_phrase)
    val nowState = stringResource(R.string.dua_phrase_reciting)
    val unheardState = stringResource(R.string.dua_phrase_unheard)
    val playable = onPlayFrom != null && phrase.segment != null
    Box(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .then(
                when {
                    active || background == null -> Modifier
                    background.second != null -> Modifier.background(background.first, shape).border(HahoTheme.dimens.divider, background.second!!, shape)
                    else -> Modifier.background(background.first, shape)
                },
            )
            .drawBehind {
                if (!active) return@drawBehind
                drawRect(colors.highlightFill)
                drawRect(colors.highlightIndicator, topLeft = Offset(0f, size.height - underline), size = Size(size.width, underline))
            }
            .then(
                if (playable) {
                    Modifier.clickable(onClickLabel = playLabel, role = Role.Button) { onPlayFrom?.invoke(phrase.index) }
                } else {
                    Modifier
                },
            )
            .then(
                when {
                    active -> Modifier.semantics { stateDescription = nowState }
                    phrase.unheard -> Modifier.semantics { stateDescription = unheardState }
                    else -> Modifier
                },
            )
            .heightIn(min = HahoTheme.dimens.minTouchTarget)
            .padding(horizontal = HahoTheme.spacing.xs),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (phrase.unheard) {
            val annotated = remember(phrase.text) { arabicAnnotated(phrase.text) }
            HighlightedText(annotated, null, style, Modifier, MaterialTheme.colorScheme.onSurfaceVariant, dashed = listOf(0 until phrase.text.length))
        } else {
            ArabicText(
                phrase.text,
                style = style,
                color = if (active) colors.onHighlightFill else androidx.compose.material3.LocalContentColor.current,
            )
        }
    }
}

/**
 * Layout B: the text flows as in the book, with a pause mark between phrases. The mark is the
 * app's (a vertical four-dot ⁞, never a Qur'anic waqf sign, which carries its own meaning) and is
 * hidden from TalkBack, which reads each phrase as its own link when it can play.
 */
@Composable
private fun PhraseFlow(
    phrases: List<Phrase>,
    activePhrase: Int,
    style: TextStyle,
    modifier: Modifier,
    fill: PhraseFill,
    onPlayFrom: ((Int) -> Unit)?,
    follow: FollowPhrase? = null,
) {
    val colors = AdwamTheme.colors
    val markColor = MaterialTheme.colorScheme.primary
    val tones = phrases.map { phraseBackground(fill, it.index) }
    val backgrounds = mutableListOf<PhraseBackground>()
    val dashed = mutableListOf<IntRange>()
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    var activeRange: IntRange? = null
    val annotated = buildAnnotatedString {
        withStyle(SpanStyle(localeList = LocaleList("ar"))) {
            phrases.forEachIndexed { i, phrase ->
                if (i > 0) {
                    append(" ")
                    withStyle(SpanStyle(color = markColor, fontSize = style.fontSize * PAUSE_MARK_SCALE)) { append(PAUSE_MARK) }
                    append(" ")
                }
                val start = length
                val active = phrase.index == activePhrase
                val span = SpanStyle(
                    color = when {
                        active -> colors.onHighlightFill
                        phrase.unheard -> muted
                        else -> Color.Unspecified
                    },
                )
                if (onPlayFrom != null && phrase.segment != null) {
                    withLink(
                        LinkAnnotation.Clickable(
                            tag = "phrase-${phrase.index}",
                            styles = TextLinkStyles(style = span),
                            linkInteractionListener = { onPlayFrom(phrase.index) },
                        ),
                    ) { append(phrase.text) }
                } else {
                    withStyle(span) { append(phrase.text) }
                }
                if (phrase.unheard) dashed += start until length
                if (active) activeRange = start until length
                else tones[i]?.let { (bg, border) -> backgrounds += PhraseBackground(start until length, bg, border, bubble = fill == PhraseFill.BUBBLES) }
            }
        }
    }
    HighlightedText(annotated, activeRange, style, modifier, androidx.compose.material3.LocalContentColor.current, backgrounds, dashed, follow)
}

/**
 * Layout C: one phrase at a time with Back and Next, for slow reading and memorising. While the
 * audio plays, the phrase shown follows the recitation; the position is announced politely.
 */
@Composable
private fun PhraseFocus(
    phrases: List<Phrase>,
    activePhrase: Int,
    style: TextStyle,
    modifier: Modifier,
    onPlayFrom: ((Int) -> Unit)?,
    nav: Boolean = true,
) {
    var shown by rememberSaveable(phrases.size) { mutableIntStateOf(0) }
    LaunchedEffect(activePhrase) { if (activePhrase in phrases.indices) shown = activePhrase }
    val phrase = phrases[shown.coerceIn(phrases.indices)]
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm)) {
        PhraseRow(phrase, phrase.index == activePhrase, style, onPlayFrom, Modifier.heightIn(min = HahoTheme.dimens.minTouchTarget * 2))
        // The player bar's phrase track steps through the phrases and shows the position.
        if (!nav) return@Column
        // Not a weighted Row: at 200% text the buttons left the counter no width, so it wrapped
        // digit by digit. Each item keeps its own width; when they don't fit on one line, Next
        // moves to a second line at the end, so Back stays left and Next stays right.
        BackCounterNext(Modifier.fillMaxWidth()) {
            GlassOutlinedButton(contentPadding = ButtonDefaults.TextButtonContentPadding, onClick = { shown -= 1 }, enabled = shown > 0) {
                Icon(painterResource(R.drawable.ic_chevron_left), null, Modifier.size(HahoTheme.dimens.smallIcon))
                Text(stringResource(R.string.dua_phrase_back), Modifier.padding(start = HahoTheme.spacing.xs))
            }
            // TalkBack hears "Frasa 2 dari 6".
            val position = stringResource(R.string.dua_phrase_position, shown + 1, phrases.size)
            Text(
                "${shown + 1} / ${phrases.size}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.semantics {
                    contentDescription = position
                    liveRegion = LiveRegionMode.Polite
                },
            )
            GlassOutlinedButton(contentPadding = ButtonDefaults.TextButtonContentPadding, onClick = { shown += 1 }, enabled = shown < phrases.lastIndex) {
                Text(stringResource(R.string.dua_phrase_next), Modifier.padding(end = HahoTheme.spacing.xs))
                Icon(painterResource(R.drawable.ic_chevron_right), null, Modifier.size(HahoTheme.dimens.smallIcon))
            }
        }
    }
}

/**
 * Back, the position and Next. On one line when they fit (the position centred between the
 * buttons); otherwise Back and the position on the first line and Next at the end of a second
 * line. Placement keeps TalkBack's order: Back, position, Next.
 */
@Composable
private fun BackCounterNext(modifier: Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val (back, counter, next) = measurables.map { it.measure(loose) }
        val width = constraints.maxWidth
        if (back.width + counter.width + next.width <= width) {
            val height = maxOf(back.height, counter.height, next.height)
            // Centred, but never over a button.
            val counterX = ((width - counter.width) / 2).coerceIn(back.width, width - next.width - counter.width)
            layout(width, height) {
                back.placeRelative(0, (height - back.height) / 2)
                counter.placeRelative(counterX, (height - counter.height) / 2)
                next.placeRelative(width - next.width, (height - next.height) / 2)
            }
        } else {
            val first = maxOf(back.height, counter.height)
            layout(width, first + next.height) {
                back.placeRelative(0, (first - back.height) / 2)
                counter.placeRelative((width - counter.width).coerceAtLeast(0), (first - counter.height) / 2)
                next.placeRelative(width - next.width, first)
            }
        }
    }
}

private const val PAUSE_MARK = "\u205E"
private const val PAUSE_MARK_SCALE = 0.8f
