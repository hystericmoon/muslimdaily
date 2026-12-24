package id.haho.design.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.haho.design.theme.HahoTheme
import id.haho.design.theme.Motion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * One opening of a page ("Numbers arrive", owner, 24 Dec 2026): its cards rise in one after another
 * and its times slide in digit by digit. Only what is composed within [WINDOW_MILLIS] of the first
 * card takes part, so rows scrolled to later are simply there.
 */
@Stable
internal class Arrival(playing: Boolean, private val scope: CoroutineScope, private val onStarted: () -> Unit) {
    /** Whether something composed now still joins in. Not state: it is only read when an element appears. */
    var open = playing
        private set
    private var started = false
    private var count = 0

    /** The place of the card composed last; the digits inside it wait for it. */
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

/**
 * Fades and lifts a card in when its page opens (see [ArrivalPage]). Cards follow each other in the
 * order they are composed, 30 ms apart; [joined] shares the place of the card before it. Anything holding Arabic passes [rise] = false: it only fades,
 * Arabic text never moves. No motion outside a page or with "remove animations" on.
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
 * A text whose digits slide up into place one by one when its page opens; letters and separators stay
 * still. Only the drawing moves: the text is laid out and read by TalkBack as a plain [Text], always
 * with the right digits. For times and counts, never for Arabic.
 */
@Composable
fun ArrivingText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    fontWeight: FontWeight? = null,
) {
    val arrival = joinArrival()
    if (arrival == null) {
        Text(text, modifier, color = color, style = style, fontWeight = fontWeight)
        return
    }
    val startAt = remember(arrival) { Motion.enterDelayMillis(arrival.lastIndex) + Motion.DIGIT_START_MILLIS }
    val total = remember(arrival) { startAt + text.count(::isDigit) * Motion.DIGIT_STAGGER_MILLIS + Motion.DIGIT_MILLIS }
    val elapsed = remember(arrival) { Animatable(0f) }
    LaunchedEffect(arrival) {
        arrival.start()
        elapsed.animateTo(total.toFloat(), tween(total, easing = LinearEasing))
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        text,
        modifier.drawWithContent {
            val now = elapsed.value
            val result = layout
            if (now >= total || result == null) {
                drawContent()
                return@drawWithContent
            }
            val laidOut = result.layoutInput.text.text
            val boxes = laidOut.indices.filter { isDigit(laidOut[it]) }.map(result::getBoundingBox)
            val digits = Path().apply { boxes.forEach(::addRect) }
            clipPath(digits, ClipOp.Difference) { this@drawWithContent.drawContent() }
            boxes.forEachIndexed { i, box ->
                val p = digitProgress(now, startAt, i)
                // The box is the window (it stays put) and the digit moves up behind it.
                window(box) { translate(top = (1f - p) * box.height) { window(box) { this@drawWithContent.drawContent() } } }
            }
        },
        color = color,
        style = style,
        fontWeight = fontWeight,
        onTextLayout = { layout = it },
    )
}

private inline fun androidx.compose.ui.graphics.drawscope.DrawScope.window(
    box: Rect,
    block: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit,
) = clipRect(box.left, box.top, box.right, box.bottom, block = block)

private fun isDigit(c: Char) = c in '0'..'9'

/** How far the [index]th digit has come, 0 (below its window) to 1 (in place), [elapsed] ms in. */
internal fun digitProgress(elapsed: Float, startAt: Int, index: Int): Float =
    EaseOutCubic.transform(((elapsed - startAt - index * Motion.DIGIT_STAGGER_MILLIS) / Motion.DIGIT_MILLIS).coerceIn(0f, 1f))
