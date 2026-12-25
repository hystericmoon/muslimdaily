package id.haho.design.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import id.haho.design.theme.HahoTheme
import id.haho.design.theme.Motion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * One opening of a page ("Numbers arrive", owner, 24 Dec 2026): its cards rise in one after another
 * and its numbers count up. Only what is composed within [WINDOW_MILLIS] of the first
 * card takes part, so rows scrolled to later are simply there.
 */
@Stable
internal class Arrival(playing: Boolean, private val scope: CoroutineScope, private val onStarted: () -> Unit) {
    /** Whether something composed now still joins in. Not state: it is only read when an element appears. */
    var open = playing
        private set
    private var started = false
    private var count = 0

    /** The place of the card composed last; the numbers inside it wait for it. */
    var lastIndex = 0
        private set

    fun nextIndex(): Int = count++.also { lastIndex = it }

    fun start() {
        if (started || !open) return
        started = true
        onStarted()
        scope.launch {
            delay(WINDOW_MILLIS)
            open = false
        }
    }

    companion object {
        const val WINDOW_MILLIS = 900L
    }
}

private val LocalArrival = staticCompositionLocalOf<Arrival?> { null }

/**
 * Wraps one navigation destination. The arrival plays when the page is new, and again when [arrival]
 * differs from the one it last played, i.e. after a tab change. Going back restores the page with the
 * same [arrival], so everything is there at once, where the reader left it.
 */
@Composable
fun ArrivalPage(arrival: Int, content: @Composable () -> Unit) {
    var played by rememberSaveable { mutableIntStateOf(-1) }
    val scope = rememberCoroutineScope()
    // Read once: the page that is leaving must not start over when the tab changes.
    val state = remember { Arrival(played != arrival, scope) { played = arrival } }
    CompositionLocalProvider(LocalArrival provides state, content = content)
}

@Composable
private fun joinArrival(): Arrival? {
    val arrival = LocalArrival.current
    val still = HahoTheme.motion.reduced || LocalInspectionMode.current
    return remember(arrival) { arrival?.takeIf { it.open && !still } }
}

/** Whether the page is opening right now, for a part with its own way in (the qibla compass). */
@Composable
fun pageArrives(): Boolean = joinArrival() != null

/**
 * Fades and lifts a card in when its page opens (see [ArrivalPage]). Cards follow each other in the
 * order they are composed, 30 ms apart; [joined] shares the place of the card before it. Anything
 * holding Arabic passes [rise] = false: it only fades, Arabic text never moves. No motion outside a page or with "remove animations" on.
 */
@Composable
fun Modifier.enterReveal(rise: Boolean = true, joined: Boolean = false): Modifier {
    val arrival = joinArrival() ?: return this
    val motion = HahoTheme.motion
    val index = remember(arrival) { if (joined) arrival.lastIndex else arrival.nextIndex() }
    val progress = remember(arrival) { Animatable(0f) }
    LaunchedEffect(arrival) {
        arrival.start()
        progress.animateTo(1f, motion.enter(index))
    }
    return graphicsLayer {
        val p = progress.value
        alpha = p
        if (rise) translationY = (1f - p) * 14.dp.toPx()
    }
}

/**
 * A text whose numbers count up from 0 when its page opens; letters and separators stay still. Only
 * the drawing counts: the text is laid out at its final size and read by TalkBack as a plain [Text],
 * always with the real number. For times and counts, never for Arabic.
 */
@Composable
fun ArrivingText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    fontWeight: FontWeight? = null,
) {
    val even = remember(text) { evenDigits(text) }
    val arrival = joinArrival()
    if (arrival == null) {
        Text(even, modifier, color = color, style = style, fontWeight = fontWeight)
        return
    }
    val startAt = remember(arrival) { Motion.enterDelayMillis(arrival.lastIndex) + Motion.COUNT_START_MILLIS }
    val progress = remember(arrival) { Animatable(0f) }
    LaunchedEffect(arrival) {
        arrival.start()
        progress.animateTo(1f, tween(Motion.COUNT_MILLIS, startAt, EaseOutCubic))
    }
    val ink = color.takeOrElse { style.color.takeOrElse { LocalContentColor.current } }
    val measurer = rememberTextMeasurer()
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val glyphs = remember(layout?.layoutInput?.style) {
        layout?.let { l -> ('0'..'9').map { measurer.measure(evenDigits(it.toString()), l.layoutInput.style) } }
    }
    Text(
        even,
        modifier.drawWithContent {
            val p = progress.value
            val result = layout
            if (p >= 1f || result == null || glyphs == null) {
                drawContent()
                return@drawWithContent
            }
            val laidOut = result.layoutInput.text.text
            val digits = laidOut.indices.filter { isDigit(laidOut[it]) }
            val boxes = Path().apply { digits.forEach { addRect(result.getBoundingBox(it)) } }
            clipPath(boxes, ClipOp.Difference) { this@drawWithContent.drawContent() }
            val counted = countedText(laidOut, p)
            digits.forEach { i ->
                if (!isDigit(counted[i])) return@forEach
                val box = result.getBoundingBox(i)
                val glyph = glyphs[counted[i] - '0']
                val top = result.getLineBaseline(result.getLineForOffset(i)) - glyph.firstBaseline
                drawText(glyph, ink, Offset(box.center.x - glyph.size.width / 2f, top))
            }
        },
        color = color,
        style = style,
        fontWeight = fontWeight,
        onTextLayout = { layout = it },
    )
}

private fun isDigit(c: Char) = c in '0'..'9'

private val number = Regex("[0-9]+")
private val tabular = SpanStyle(fontFeatureSettings = "tnum")

/**
 * Digits of one width: they don't touch while counting, and times in a list line up. Only the digits:
 * the font would also widen the spaces and dots, and a sentence would wrap sooner.
 */
internal fun evenDigits(text: String): AnnotatedString =
    AnnotatedString(text, number.findAll(text).map { AnnotatedString.Range(tabular, it.range.first, it.range.last + 1) }.toList())

private val clock = Regex("[0-9]{1,2}[.:][0-9]{2}")

/**
 * [text] with every number at [progress] (0..1) of its value, same length. A clock keeps its zeros
 * ("03.07"); any other number leaves the places it has not reached empty (" 7 dari 40").
 */
internal fun countedText(text: String, progress: Float): String {
    val filler = if (clock.containsMatchIn(text)) '0' else ' '
    return number.replace(text) { match ->
        val value = match.value.toIntOrNull() ?: return@replace match.value
        (value * progress).roundToInt().toString().padStart(match.value.length, if (match.value[0] == '0') '0' else filler)
    }
}
