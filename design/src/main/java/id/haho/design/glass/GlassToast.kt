package id.haho.design.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.haho.design.motion.MAX_STRETCH
import id.haho.design.motion.lerpFloat
import id.haho.design.motion.rememberEnterMorph
import id.haho.design.motion.stretchAlong
import id.haho.design.motion.thinAcross
import id.haho.design.theme.HahoTheme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.math.sqrt

/** How long a toast stays, the same three values as Material's snackbar (4 s, 10 s, until dismissed). */
enum class ToastDuration(internal val millis: kotlin.Long) {
    Short(4_000L),
    Long(10_000L),
    Indefinite(kotlin.Long.MAX_VALUE),
}

/** What happened to a toast: it went away, or the person used its action (Undo, Ubah). */
enum class ToastResult { Dismissed, ActionPerformed }

/** One toast: the message, an optional action, and whether it is on its way out. */
@Stable
class ToastData internal constructor(
    internal val id: Long,
    val message: String,
    val actionLabel: String?,
    val duration: ToastDuration,
) {
    internal val result = CompletableDeferred<ToastResult>()

    /** True once dismissed; the host plays the exit and then removes it. */
    var leaving by mutableStateOf(false)
        private set
    internal var leftAt = 0L

    fun performAction() = finish(ToastResult.ActionPerformed)

    fun dismiss() = finish(ToastResult.Dismissed)

    private fun finish(r: ToastResult) {
        if (leaving) return
        leaving = true
        leftAt = System.nanoTime()
        result.complete(r)
    }
}

/**
 * The toast queue of a screen. [show] suspends until the toast is dismissed (timeout, action, swipe,
 * [dismissAll]) and returns what happened, like Material's `SnackbarHostState.showSnackbar`; unlike it,
 * toasts shown together stack as a deck instead of waiting in line.
 */
@Stable
class GlassToastState {
    private val list = mutableStateListOf<ToastData>()

    /** Oldest first. Includes toasts that are leaving until their host removes them. */
    val toasts: List<ToastData> get() = list

    suspend fun show(
        message: String,
        actionLabel: String? = null,
        duration: ToastDuration = ToastDuration.Short,
    ): ToastResult {
        // A host removes a leaving toast after its exit; with no host, do it here so nothing piles up.
        val now = System.nanoTime()
        list.removeAll { it.leaving && now - it.leftAt > STALE_NANOS }
        val toast = ToastData(nextId.incrementAndGet(), message, actionLabel, duration)
        list.add(toast)
        try {
            return toast.result.await()
        } finally {
            toast.dismiss()
        }
    }

    /** Dismisses every toast now (a new message replaces the old: the undo bar's rule). */
    fun dismissAll() = list.toList().forEach { it.dismiss() }

    internal fun remove(toast: ToastData) {
        list.remove(toast)
    }

    private companion object {
        val nextId = AtomicLong(0)
        const val STALE_NANOS = 2_000_000_000L
    }
}

@Composable
fun rememberGlassToastState(): GlassToastState = remember { GlassToastState() }

// ---------------------------------------------------------------------------------------------
// Deck maths (pure, tested)
// ---------------------------------------------------------------------------------------------

/** Most toasts shown at once; older ones wait out of sight. */
const val MAX_VISIBLE_TOASTS = 2

/** Where a toast sits in the deck: [depth] 0 is the front (the newest). */
data class DeckSlot(val id: Long, val depth: Int)

/** The visible slots for [ids] (oldest first): the newest [maxVisible], newest at depth 0. */
fun deckSlots(ids: List<Long>, maxVisible: Int = MAX_VISIBLE_TOASTS): List<DeckSlot> =
    ids.takeLast(maxVisible).asReversed().mapIndexed { depth, id -> DeckSlot(id, depth) }

/** Scale of a toast at [depth]: 1 in front, 0.94 behind it. */
fun deckScale(depth: Int): Float = if (depth <= 0) 1f else 0.94f

/** How far above the front toast a toast at [depth] sits, dp (8 behind it). */
fun deckLiftDp(depth: Int): Float = if (depth <= 0) 0f else 8f

// ---------------------------------------------------------------------------------------------
// Presenter: toasts drawn above the app so they can sample it
// ---------------------------------------------------------------------------------------------

internal class ToastHostEntry(val state: GlassToastState, val bottomOffset: Dp, val lift: Boolean)

/**
 * Where the app draws every screen's toasts. Screens call [GlassToastHost] with their own
 * [GlassToastState]; with a presenter provided (the app shell does) the host registers the state here
 * and [GlassToastLayer], drawn as a sibling above the screens, shows it, so the glass can sample the
 * screen behind. Without one the host draws its own toasts in place (previews, tests).
 */
@Stable
class GlassToastPresenter {
    internal val hosts = mutableStateListOf<ToastHostEntry>()
}

val LocalGlassToastPresenter = staticCompositionLocalOf<GlassToastPresenter?> { null }

/**
 * A screen's toast host. Put it where a SnackbarHost went. [bottomOffset] raises the toasts over a
 * bar the screen draws itself (a player bar); [liftAboveDock] false when a bottom bar already sits
 * above the dock.
 */
@Composable
fun GlassToastHost(
    state: GlassToastState,
    modifier: Modifier = Modifier,
    bottomOffset: Dp = 0.dp,
    liftAboveDock: Boolean = true,
) {
    val presenter = LocalGlassToastPresenter.current
    if (presenter == null) {
        ToastDeck(state.toasts, remove = state::remove, bottomOffset = bottomOffset, lift = liftAboveDock, modifier = modifier)
        return
    }
    DisposableEffect(presenter, state, bottomOffset, liftAboveDock) {
        val entry = ToastHostEntry(state, bottomOffset, liftAboveDock)
        presenter.hosts.add(entry)
        onDispose { presenter.hosts.remove(entry) }
    }
}

/** Draws the toasts of every registered host; place it above the content, aligned to the bottom. */
@Composable
fun GlassToastLayer(presenter: GlassToastPresenter, modifier: Modifier = Modifier) {
    val entries = presenter.hosts
    if (entries.isEmpty()) return
    val all = entries.flatMap { it.state.toasts }.sortedBy { it.id }
    val top = entries.last()
    ToastDeck(
        toasts = all,
        remove = { t -> entries.forEach { it.state.remove(t) } },
        bottomOffset = top.bottomOffset,
        lift = top.lift,
        modifier = modifier,
    )
}

// ---------------------------------------------------------------------------------------------
// The deck and its cards
// ---------------------------------------------------------------------------------------------

private val EnterRise = 16.dp
private val ExitDrop = 24.dp
private val ToastShape = RoundedCornerShape(20.dp)
private val LeaveEasing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
private const val ENTER_FROM_SCALE = 0.85f
private const val EXIT_MILLIS = 140

@Composable
private fun ToastDeck(
    toasts: List<ToastData>,
    remove: (ToastData) -> Unit,
    bottomOffset: Dp,
    lift: Boolean,
    modifier: Modifier,
) {
    if (toasts.isEmpty()) return
    val live = toasts.filter { !it.leaving }
    val slots = deckSlots(live.map { it.id })
    val depthById = slots.associate { it.id to it.depth }
    val shown = toasts.filter { it.leaving || it.id in depthById }
    val gutter = HahoTheme.dimens.screenGutter
    Box(
        modifier
            .then(if (lift) Modifier.liftAboveDock() else Modifier)
            .fillMaxWidth()
            .padding(start = gutter, end = gutter, top = deckLiftDp(1).dp, bottom = 12.dp + bottomOffset),
        contentAlignment = Alignment.BottomCenter,
    ) {
        shown.forEach { toast ->
            key(toast.id) {
                ToastCard(toast, depth = depthById[toast.id], onGone = { remove(toast) })
            }
        }
    }
}

@Composable
private fun ToastCard(toast: ToastData, depth: Int?, onGone: () -> Unit) {
    val motion = HahoTheme.motion
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val enter = rememberEnterMorph()
    // Remember the last depth so a toast that is leaving keeps its place while it fades.
    var lastDepth by remember { mutableStateOf(depth ?: 0) }
    if (depth != null) lastDepth = depth
    val deckScale by animateFloatAsState(deckScale(lastDepth), motion.track(), label = "deckScale")
    val deckLift by animateFloatAsState(deckLiftDp(lastDepth), motion.track(), label = "deckLift")
    val dim by animateFloatAsState(if (lastDepth > 0) 0.9f else 1f, motion.fade(), label = "deckDim")

    // Drag (sideways or down) with liquid stretch along it; the exit slides down and fades.
    val dragX = remember { Animatable(0f) }
    val dragY = remember { Animatable(0f) }
    val exit = remember { Animatable(0f) }
    var widthPx by remember { mutableStateOf(1f) }
    val thresholdPx = with(density) { 80.dp.toPx() }
    val stretchRangePx = with(density) { 160.dp.toPx() }

    LaunchedEffect(toast.leaving) {
        if (toast.leaving) {
            if (motion.reduced) exit.snapTo(1f) else exit.animateTo(1f, tween(EXIT_MILLIS, easing = LeaveEasing))
            onGone()
        }
    }
    if (depth == 0 && !toast.leaving && toast.duration != ToastDuration.Indefinite) {
        val manager = LocalAccessibilityManager.current
        LaunchedEffect(toast.id) {
            val wanted = manager?.calculateRecommendedTimeoutMillis(
                toast.duration.millis,
                containsIcons = false,
                containsText = true,
                containsControls = toast.actionLabel != null,
            ) ?: toast.duration.millis
            delay(wanted)
            toast.dismiss()
        }
    }

    Row(
        Modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .graphicsLayer {
                val e = enter.progress.coerceIn(0f, 1f)
                val s = lerpFloat(ENTER_FROM_SCALE, 1f, enter.progress) * deckScale
                val pull = sqrt(dragX.value * dragX.value + dragY.value * dragY.value)
                val amount = (pull / stretchRangePx).coerceIn(0f, 1f) * MAX_STRETCH * 0.5f
                val horizontal = abs(dragX.value) >= dragY.value.coerceAtLeast(0f)
                val along = stretchAlong(amount)
                val across = thinAcross(amount)
                scaleX = s * (if (horizontal) along else across)
                scaleY = s * (if (horizontal) across else along)
                transformOrigin = TransformOrigin(0.5f, 1f)
                translationX = dragX.value
                translationY = (1f - e) * EnterRise.toPx() + dragY.value + exit.value * ExitDrop.toPx() -
                    deckLift.dp.toPx()
                alpha = e * (1f - exit.value) * dim * (1f - (abs(dragX.value) / (widthPx * 1.5f)).coerceIn(0f, 0.8f))
            }
            .glassSurface(ToastShape)
            .pointerInput(toast.id) {
                detectDragGestures(
                    onDragEnd = {
                        val x = dragX.value
                        val y = dragY.value
                        scope.launch {
                            val past = abs(x) > thresholdPx || y > thresholdPx
                            if (past) {
                                // Carry on in the drag's direction while it leaves.
                                if (abs(x) >= y) dragX.animateTo(if (x < 0) -widthPx else widthPx, tween(EXIT_MILLIS))
                                toast.dismiss()
                            } else {
                                // Released early: a soft droplet back to rest.
                                launch { dragX.animateTo(0f, motion.settle()) }
                                launch { dragY.animateTo(0f, motion.settle()) }
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch { dragX.animateTo(0f, motion.settle()) }
                        scope.launch { dragY.animateTo(0f, motion.settle()) }
                    },
                ) { change, amount ->
                    change.consume()
                    scope.launch {
                        dragX.snapTo(dragX.value + amount.x)
                        // Down follows the finger; up is held back so the toast never leaves its place upward.
                        dragY.snapTo((dragY.value + amount.y).coerceAtLeast(0f))
                    }
                }
            }
            .semantics {
                if (lastDepth > 0) {
                    invisibleToUser()
                } else {
                    liveRegion = LiveRegionMode.Polite
                    dismiss { toast.dismiss(); true }
                }
            }
            .onSizeWidth { widthPx = it.toFloat() }
            .heightIn(min = HahoTheme.dimens.minTouchTarget)
            .padding(start = HahoTheme.spacing.lg, end = if (toast.actionLabel != null) HahoTheme.spacing.sm else HahoTheme.spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HahoTheme.spacing.sm),
    ) {
        // A toast behind the front one is only an edge of glass: its text would show through the front toast.
        if (lastDepth > 0) {
            androidx.compose.foundation.layout.Spacer(Modifier.height(HahoTheme.dimens.minTouchTarget))
        } else {
            Text(
                toast.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 4,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = HahoTheme.spacing.md),
            )
            if (toast.actionLabel != null) {
                TextButton(
                    onClick = { toast.performAction() },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                ) {
                    Text(toast.actionLabel, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun Modifier.onSizeWidth(onWidth: (Int) -> Unit): Modifier = this.onSizeChanged { onWidth(it.width) }
