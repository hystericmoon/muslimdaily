package id.haho.design.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.sp
import id.haho.design.R
import id.haho.design.theme.SquircleShape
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import id.haho.design.motion.lerpFloat
import id.haho.design.theme.HahoTheme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs

/** How long a toast stays: Liquid Glass UI's default five seconds, ten seconds, or until dismissed. */
enum class ToastDuration(internal val millis: kotlin.Long) {
    Short(5_000L),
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

/** Most toasts shown at once; older ones wait out of sight (Liquid Glass UI's pile: the newest and two behind it). */
const val MAX_VISIBLE_TOASTS = 3

/** Where a toast sits in the deck: [depth] 0 is the front (the newest). */
data class DeckSlot(val id: Long, val depth: Int)

/** The visible slots for [ids] (oldest first): the newest [maxVisible], newest at depth 0. */
fun deckSlots(ids: List<Long>, maxVisible: Int = MAX_VISIBLE_TOASTS): List<DeckSlot> =
    ids.takeLast(maxVisible).asReversed().mapIndexed { depth, id -> DeckSlot(id, depth) }

/** Liquid Glass UI PLACE: `scale: calc(1 - index * 0.05)`, so 1 in front, 0.95 behind it, 0.90 behind that. */
fun deckScale(depth: Int): Float = 1f - 0.05f * depth.coerceAtLeast(0)

/**
 * Liquid Glass UI FROM_BOTTOM: a pile stands on its place, the toast behind shows [DECK_PEEK_DP] (10)
 * under the one before it, so the newest is lifted by every toast under it:
 * `--y = -(after * 10px)` with `after = count - 1 - index`. [count] is how many toasts the pile shows.
 */
fun deckLiftDp(depth: Int, count: Int): Float = (count - 1 - depth).coerceAtLeast(0) * DECK_PEEK_DP

/** How far each toast behind the newest shows past the one before it (library: 10 px = 10 dp). */
const val DECK_PEEK_DP = 10f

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
// The deck and its cards (Liquid Glass UI glass-toast.tsx, px = dp, CSS seconds = ms)
// ---------------------------------------------------------------------------------------------

/** Library `rounded-[22px]`. */
private val ToastShape = SquircleShape(22.dp)

/** CSS `ease-out` (opacity .2s, leave .15s). */
private val CssEaseOut = CubicBezierEasing(0f, 0f, 0.58f, 1f)

/** The stack's own move (translate, scale, height: `.45s cubic-bezier(.22,1,.36,1)`). */
private val StackEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private const val STACK_MILLIS = 450

/** A toast swiped away carries on `.3s cubic-bezier(.32,.72,0,1)` to 110% of its width (the drawer curve). */
private val SwipeEasing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)
private const val SWIPE_OUT_MILLIS = 300
private const val SWIPE_OUT_FRACTION = 1.1f

/**
 * ARRIVE: it grows from 0.8 of its size on a spring, mass 1, stiffness 256, damping 19.2
 * (omega 16, zeta 0.6): Compose `spring(dampingRatio = 19.2 / (2 * sqrt(256 * 1)) = 0.6, stiffness = 256)`.
 * It fades up over .2s ease-out. (The library waits for the page to lean in; Adwam's page does not.)
 */
private const val ENTER_FROM_SCALE = 0.8f
private const val ENTER_DAMPING = 0.6f
private const val ENTER_STIFFNESS = 256f
private const val ENTER_FADE_MILLIS = 200

/** LEAVE: within .15s it fades as it grows to 1.03 of its size, wherever it goes from. */
private const val LEAVE_MILLIS = 150
private const val LEAVE_SCALE = 1.03f

/** A toast behind the newest says nothing: its words fade `.2s` after `.3s`, once the newer one stands over it. */
private const val BEHIND_FADE_MILLIS = 200
private const val BEHIND_FADE_DELAY = 300

/** The action pill (BUTTON): h-8, px-3.5, 13px semibold, `bg-current/10`, press `scale .97` over .15s. */
private val ActionHeight = 32.dp
private val ActionPadding = 14.dp
private const val ACTION_PRESS_SCALE = 0.97f
private const val ACTION_PRESS_MILLIS = 150

/** The corner close button: `size-5.5` (22), `-top-1.5 -left-1.5`, white, glyph `size-2.5` stroke 2.75. */
private val CornerSize = 22.dp
private val CornerOffset = (-6).dp
private val CornerGlyph = 10.dp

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
    // Library PLACE: every toast behind the newest is as tall as the newest while the pile is shut.
    var frontHeightPx by remember { mutableStateOf(0) }
    Box(
        modifier
            .then(if (lift) Modifier.liftAboveDock() else Modifier)
            .fillMaxWidth()
            .padding(start = gutter, end = gutter, top = ((MAX_VISIBLE_TOASTS - 1) * DECK_PEEK_DP).dp, bottom = 16.dp + bottomOffset),
        contentAlignment = Alignment.BottomCenter,
    ) {
        shown.forEach { toast ->
            key(toast.id) {
                ToastCard(
                    toast,
                    depth = depthById[toast.id],
                    count = slots.size,
                    frontHeightPx = frontHeightPx,
                    onFrontHeight = { frontHeightPx = it },
                    onGone = { remove(toast) },
                )
            }
        }
    }
}

@Composable
private fun ToastCard(
    toast: ToastData,
    depth: Int?,
    count: Int,
    frontHeightPx: Int,
    onFrontHeight: (Int) -> Unit,
    onGone: () -> Unit,
) {
    val motion = HahoTheme.motion
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    // Remember the last place so a toast that is leaving keeps it while it goes.
    var lastDepth by remember { mutableStateOf(depth ?: 0) }
    var lastCount by remember { mutableStateOf(count) }
    if (depth != null) {
        lastDepth = depth
        lastCount = count
    }
    val stackSpec: androidx.compose.animation.core.AnimationSpec<Float> =
        if (motion.reduced) snap() else tween(STACK_MILLIS, easing = StackEasing)
    val deckScale by animateFloatAsState(deckScale(lastDepth), stackSpec, label = "deckScale")
    val deckLift by animateFloatAsState(deckLiftDp(lastDepth, lastCount), stackSpec, label = "deckLift")
    val words by animateFloatAsState(
        if (lastDepth > 0) 0f else 1f,
        if (motion.reduced) snap() else tween(BEHIND_FADE_MILLIS, delayMillis = if (lastDepth > 0) BEHIND_FADE_DELAY else 0),
        label = "deckWords",
    )

    // Arrival: from 0.8 on a spring while it fades up. Reduced motion: the pane only fades.
    val arriveScale = remember { Animatable(if (motion.reduced) 1f else ENTER_FROM_SCALE) }
    val arriveAlpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { arriveAlpha.animateTo(1f, tween(ENTER_FADE_MILLIS, easing = CssEaseOut)) }
        if (!motion.reduced) arriveScale.animateTo(1f, spring(dampingRatio = ENTER_DAMPING, stiffness = ENTER_STIFFNESS))
    }

    // The swipe moves the toast with no transition; leaving fades and grows it.
    val dragX = remember { Animatable(0f) }
    val dragY = remember { Animatable(0f) }
    val exit = remember { Animatable(0f) }
    var widthPx by remember { mutableStateOf(1f) }
    var heightPx by remember { mutableStateOf(1f) }
    val thresholdPx = with(density) { 80.dp.toPx() }
    val settleBack = tween<Float>(STACK_MILLIS, easing = StackEasing)

    LaunchedEffect(toast.leaving) {
        if (toast.leaving) {
            exit.animateTo(1f, tween(LEAVE_MILLIS, easing = CssEaseOut))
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

    val front = lastDepth == 0
    Box(
        Modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .graphicsLayer {
                val s = arriveScale.value * deckScale * (if (motion.reduced) 1f else lerpFloat(1f, LEAVE_SCALE, exit.value))
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(0.5f, 1f)
                translationX = dragX.value
                translationY = dragY.value - deckLift.dp.toPx()
                alpha = arriveAlpha.value * (1f - exit.value)
            }
            .pointerInput(toast.id) {
                detectDragGestures(
                    onDragEnd = {
                        val x = dragX.value
                        val y = dragY.value
                        scope.launch {
                            val past = abs(x) > thresholdPx || y > thresholdPx
                            if (past) {
                                // Carries on at the finger's speed (drawer curve) while it fades.
                                val out = tween<Float>(SWIPE_OUT_MILLIS, easing = SwipeEasing)
                                if (abs(x) >= y) launch { dragX.animateTo(if (x < 0) -widthPx * SWIPE_OUT_FRACTION else widthPx * SWIPE_OUT_FRACTION, out) }
                                else launch { dragY.animateTo(heightPx, out) }
                                toast.dismiss()
                            } else {
                                launch { dragX.animateTo(0f, settleBack) }
                                launch { dragY.animateTo(0f, settleBack) }
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch { dragX.animateTo(0f, settleBack) }
                        scope.launch { dragY.animateTo(0f, settleBack) }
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
                if (!front) {
                    invisibleToUser()
                } else {
                    liveRegion = LiveRegionMode.Polite
                    dismiss { toast.dismiss(); true }
                }
            }
            .onSizeChanged {
                widthPx = it.width.toFloat()
                heightPx = it.height.toFloat()
                if (front) onFrontHeight(it.height)
            },
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                // Library: `0 10px 30px rgb(0 0 0 / .1)` under the glass.
                .shadow(15.dp, ToastShape, ambientColor = Color.Black.copy(alpha = 0.1f), spotColor = Color.Black.copy(alpha = 0.1f))
                .glassSurface(ToastShape)
                .then(if (!front && frontHeightPx > 0) Modifier.height(with(density) { frontHeightPx.toDp() }) else Modifier)
                .heightIn(min = HahoTheme.dimens.minTouchTarget)
                // py-3 pr-3 pl-4, gap-3
                .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // A toast behind the front one is only an edge of glass; its words fade out once the newer toast stands over it.
            if (front || words > 0.01f) {
                Text(
                    toast.message,
                    // text-sm (14), leading-snug (1.375), semibold title
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 19.25.sp, fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 4,
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer { alpha = words },
                )
                if (toast.actionLabel != null) {
                    ToastAction(toast.actionLabel, enabled = front, modifier = Modifier.graphicsLayer { alpha = words }) { toast.performAction() }
                }
            }
        }
        if (front && !toast.leaving) {
            ToastCorner(
                label = stringResource(R.string.haho_action_close),
                modifier = Modifier.align(Alignment.TopStart),
                onClick = { toast.dismiss() },
            )
        }
    }
}

/** The action: a soft pill in the toast's own tone (`bg-current/10`), 32 dp tall inside a 48 dp target. */
@Composable
private fun ToastAction(label: String, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val motion = HahoTheme.motion
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val press by animateFloatAsState(
        if (pressed && !motion.reduced) ACTION_PRESS_SCALE else 1f,
        tween(ACTION_PRESS_MILLIS),
        label = "actionPress",
    )
    val tone = MaterialTheme.colorScheme.onSurface
    Box(
        modifier
            .minimumInteractiveComponentSize()
            .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .graphicsLayer {
                    scaleX = press
                    scaleY = press
                }
                .height(ActionHeight)
                .clip(CircleShape)
                .background(tone.copy(alpha = 0.10f))
                .padding(horizontal = ActionPadding),
            contentAlignment = Alignment.Center,
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = tone, maxLines = 1)
        }
    }
}

/** The close button in the toast's corner (a touch screen has no hover, so the library shows it always). */
@Composable
private fun ToastCorner(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val motion = HahoTheme.motion
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed && !motion.reduced) 0.92f else 1f, tween(ACTION_PRESS_MILLIS), label = "cornerPress")
    // The 48 dp target is centred on the 22 dp circle, whose top-left sits 6 dp outside the toast's corner.
    val target = HahoTheme.dimens.minTouchTarget
    val shift = CornerOffset + (CornerSize - target) / 2
    Box(
        modifier
            .offset(x = shift, y = shift)
            .size(target)
            .semantics { contentDescription = label }
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            Modifier
                .size(CornerSize)
                .graphicsLayer {
                    scaleX = press
                    scaleY = press
                }
                .shadow(3.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.12f), spotColor = Color.Black.copy(alpha = 0.12f))
                .clip(CircleShape)
                .background(Color.White),
        ) {
            val g = CornerGlyph.toPx()
            val a = (size.width - g) / 2f
            val b = a + g
            // M6 6l12 12M18 6L6 18 in a 24 box drawn at 10 dp.
            val stroke = 2.75f / 24f * g
            val tone = Color(0xFF525252)
            drawLine(tone, Offset(a + g * 0.25f, a + g * 0.25f), Offset(b - g * 0.25f, b - g * 0.25f), stroke, StrokeCap.Round)
            drawLine(tone, Offset(b - g * 0.25f, a + g * 0.25f), Offset(a + g * 0.25f, b - g * 0.25f), stroke, StrokeCap.Round)
        }
    }
}
