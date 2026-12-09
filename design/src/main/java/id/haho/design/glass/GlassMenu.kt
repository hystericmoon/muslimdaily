package id.haho.design.glass

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import id.haho.design.motion.lerpFloat
import id.haho.design.theme.HahoTheme
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlinx.coroutines.launch

/*
 * Ported 1:1 from Liquid Glass UI (liquidglass.onemorethink.dev, MIT, github.com/bilalgursen/liquid-glass):
 * glass-menu.tsx (rows, surface, check mark, separator, label), glass-popup.tsx and engine.ts (MENU, LIGHT).
 * Pixel to dp 1:1; CSS seconds to ms; a spring of `period` seconds and `bounce` is omega = 2 pi / period,
 * zeta = 1 - bounce, which Compose takes as stiffness = omega^2 and dampingRatio = zeta.
 */
/** glass-menu.tsx SURFACE: `rounded-3xl p-1.5 min-w-44 text-[15px]`. */
private val PanelRadius = 24.dp
private val PanelPadding = 6.dp
private val PanelMinWidth = 176.dp
private val PanelMaxWidth = 280.dp

/** glass-menu.tsx ROW: `h-10 gap-2.5 rounded-2xl px-3.5 font-medium`, icons `size-4`. */
private val RowHeight = 40.dp

/** The row's touch slot is 48 dp (Adwam's rule); the 40 dp of the library is the pill drawn inside it. */
private val RowSlot = 48.dp
private val RowRadius = 16.dp
private val RowPadding = 14.dp
private val RowGap = 10.dp
private val RowIcon = 16.dp
private const val ROW_HIGHLIGHT = 0.10f // data-[highlighted]:bg-current/10
private const val DISABLED_ALPHA = 0.4f // glass-popup.tsx `--glass-base: .4`

private val ShadowRoom = 12.dp
private val MenuGap = 8.dp // GlassMenuContent sideOffset = 8

/** engine.ts MENU: lead 1.6, follow 1.4, round .34 from .35 until .8, content .4..0.9, closeFade .12 s, contentBlur 6. */
private const val LEAD = 1.6f
private const val FOLLOW = 1.4f
private const val ROUND = 0.34f
private const val ROUND_FROM = 0.35f
private const val ROUND_UNTIL = 0.8f
private const val CONTENT_FROM = 0.4f
private const val CONTENT_TO = 0.9f
private const val CLOSE_FADE_MS = 120 // MENU.closeFade 0.12 s
private const val CONTENT_BLUR = 6f

/**
 * Open in about 0.45 s: omega 2 pi / 0.45 = 13.96, stiffness 195, zeta 0.82. The library's MENU.open
 * (0.94 s, stiffness 44.7) felt slow on the A55 (owner, 9 Dec 2026).
 */
private val OpenSpring = spring<Float>(dampingRatio = 0.82f, stiffness = 195f, visibilityThreshold = 0.0005f)

/** Close in about 0.3 s, shorter than the open: omega 20.94, stiffness 438.6, zeta 0.9 (was MENU.close 0.56 s). */
private val CloseSpring = spring<Float>(dampingRatio = 0.9f, stiffness = 438.6f, visibilityThreshold = 0.0005f)

/** engine.ts LIGHT: strength .3 (dark .16), size .9 of the longer side clamped 36..180, rise .24 s bounce .2, fade .42 s. */
private const val LIGHT_STRENGTH = 0.3f
private const val LIGHT_STRENGTH_DARK = 0.16f
private val LightRiseSpring = spring<Float>(dampingRatio = 0.8f, stiffness = 685f) // omega = 2 pi / 0.24
private const val LIGHT_FADE_MS = 420

/** Where a menu sits: below the anchor (above when it does not fit), start-aligned, kept inside the window. */
internal fun menuPosition(
    anchor: IntRect,
    window: IntSize,
    popup: IntSize,
    offset: IntOffset,
    rtl: Boolean,
    inset: Int,
    margin: Int,
): IntOffset {
    var x = if (!rtl) anchor.left + offset.x else anchor.right - popup.width + 2 * inset - offset.x
    x -= inset
    if (x + popup.width > window.width - margin || x < margin) {
        x = if (!rtl) anchor.right - popup.width + inset else anchor.left - inset
    }
    x = x.coerceIn(margin, (window.width - popup.width - margin).coerceAtLeast(margin))
    val below = anchor.bottom + offset.y - inset
    val above = anchor.top - offset.y - popup.height + inset
    val y = when {
        below + popup.height <= window.height - margin -> below
        above >= margin -> above
        else -> below.coerceIn(margin, (window.height - popup.height - margin).coerceAtLeast(margin))
    }
    return IntOffset(x, y)
}

@Stable
internal class MenuHighlight {
    /** The press light: where it landed (px in the surface), and how lit it is. */
    var lightX by mutableFloatStateOf(0f)
    var lightY by mutableFloatStateOf(0f)
    var pressed by mutableStateOf(false)
    var padPx by mutableFloatStateOf(0f)
    var slackPx by mutableFloatStateOf(0f)
}

internal val LocalMenuHighlight = staticCompositionLocalOf<MenuHighlight?> { null }

/** glass-menu.tsx checkbox indicator: `M5 12.5l4.5 4.5L19 7.5`, 24 box shown at 16, stroke 2.4. */
@Composable
private fun SelectionMark(modifier: Modifier = Modifier) {
    val color = LocalContentColor.current
    Canvas(modifier.size(RowIcon)) {
        val k = size.width / 24f
        val path = Path().apply {
            moveTo(5f * k, 12.5f * k)
            lineTo(9.5f * k, 17f * k)
            lineTo(19f * k, 7.5f * k)
        }
        drawPath(path, color, style = Stroke(2.4f * k, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/**
 * A menu item (glass-menu.tsx ROW): 40 dp tall, 14 dp side padding, 10 dp gap, 16 dp icons, 15 sp
 * medium text in `onSurface`. Hover, focus and press tint it `current/10` with 16 dp corners; a
 * press also lights the menu's surface where it lands. [checked] (not null) draws the selection
 * mark at the end of a selected row, as GlassMenuCheckboxItem does.
 */
@Composable
fun GlassMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    checked: Boolean? = null,
) {
    val highlight = LocalMenuHighlight.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    val hovered by source.collectIsHoveredAsState()
    var top by remember { mutableFloatStateOf(0f) }
    val tint by animateFloatAsState(
        if (enabled && (pressed || focused || hovered)) ROW_HIGHLIGHT else 0f,
        HahoTheme.motion.fade(),
        label = "menuRow",
    )
    val onSurface = MaterialTheme.colorScheme.onSurface
    Row(
        modifier
            .fillMaxWidth()
            .height(RowSlot)
            .onGloballyPositioned { top = it.positionInParent().y }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    if (highlight != null) {
                        highlight.lightX = down.position.x + highlight.padPx
                        highlight.lightY = top + down.position.y + highlight.padPx - highlight.slackPx
                        highlight.pressed = true
                    }
                    waitForUpOrCancellation(PointerEventPass.Initial)
                    highlight?.pressed = false
                }
            }
            .clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick)
            .graphicsLayer { alpha = if (enabled) 1f else DISABLED_ALPHA }
            .padding(vertical = (RowSlot - RowHeight) / 2)
            .background(onSurface.copy(alpha = tint), RoundedCornerShape(RowRadius))
            .padding(horizontal = RowPadding),
        horizontalArrangement = Arrangement.spacedBy(RowGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides onSurface) {
            if (leadingIcon != null) Box(Modifier.size(RowIcon), contentAlignment = Alignment.Center) { leadingIcon() }
            ProvideTextStyle(TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium)) {
                Box(Modifier.weight(1f)) { text() }
            }
            if (trailingIcon != null) trailingIcon()
            if (checked == true) SelectionMark(Modifier.padding(start = 6.dp)) // `ml-auto pl-4` (16 dp) less the row gap
        }
    }
}

/** A hairline between items (glass-menu.tsx `mx-3.5 my-1 h-px bg-current/15`). */
@Composable
fun GlassMenuSeparator(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = RowPadding, vertical = 4.dp)
            .height(1.dp)
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)),
    )
}

/** The quiet heading of a group (glass-menu.tsx `px-3.5 pt-2 pb-1 text-xs font-medium opacity-55`). */
@Composable
fun GlassMenuLabel(text: String, modifier: Modifier = Modifier) {
    androidx.compose.material3.Text(
        text,
        modifier.padding(start = RowPadding, end = RowPadding, top = 8.dp, bottom = 4.dp),
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
    )
}

/** How a menu grows out of its anchor, as the library's `opening: 'grow'` does (all in px of the surface). */
@Stable
internal class MenuGrow(
    /** The anchor's box, in the surface's coordinates. */
    var anchor: Rect,
    /** The spring's progress: 0 = the anchor, 1 = the menu; overshoots a little. */
    val progress: () -> Float,
    /** The content's opacity (the glass is open over it, then it fades with MENU.closeFade). */
    val content: () -> Float,
    val radius: Float,
)

private fun smooth(a: Float, b: Float, v: Float): Float {
    val t = ((v - a) / (b - a)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * glass-popup.tsx `grows`: one shape. The anchor's outline grows into the menu's box, the side the
 * menu lies on ahead of the other (1 - (1-p)^1.6 leads, p^1.4 follows); corners stay round on the way.
 */
internal fun growBox(size: Size, g: MenuGrow, p: Float): RoundRect {
    val a = g.anchor
    val ax = (a.left + a.right) / 2f
    val ay = (a.top + a.bottom) / 2f
    val ahx = a.width / 2f
    val ahy = a.height / 2f
    val chx = size.width / 2f
    val chy = size.height / 2f
    val offX = abs(ax - chx) / max(a.width, 1f)
    val offY = abs(ay - chy) / max(a.height, 1f)
    val apartY = a.bottom <= 0.5f || a.top >= size.height - 0.5f
    val apartX = a.right <= 0.5f || a.left >= size.width - 0.5f
    val alongY = if (apartY == apartX) offY >= offX else apartY
    fun ease(leads: Boolean) = if (p >= 1f) p else if (leads) 1f - (1f - max(p, 0f)).pow(LEAD) else max(p, 0f).pow(FOLLOW)
    val px = ease(!alongY)
    val py = ease(alongY)
    val hx = max(lerpFloat(ahx, chx, px), 0.5f)
    val hy = max(lerpFloat(ahy, chy, py), 0.5f)
    val cx = lerpFloat(ax, chx, px)
    val cy = lerpFloat(ay, chy, py)
    val half = min(hx, hy)
    val far = p.coerceIn(0f, 1f)
    val own = lerpFloat(min(ahx, ahy), min(g.radius, half), far)
    val round = min(half, max(own, 2f * ROUND * half))
    val r = min(half, lerpFloat(own, round, 1f - smooth(ROUND_FROM, max(ROUND_UNTIL, ROUND_FROM + 0.01f), far)))
    return RoundRect(cx - hx, cy - hy, cx + hx, cy + hy, CornerRadius(r))
}

/**
 * The menu surface and its items, without a popup (so screenshots and accessibility checks can
 * draw it inline): `rounded-3xl p-1.5`, opaque `surfaceContainer` with the rim and shadow (popups
 * are windows of their own and cannot sample the app), and the press light of the library.
 */
@Composable
fun GlassMenuPanel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    MenuBody(modifier, null, content)
}

@Composable
internal fun MenuBody(modifier: Modifier, grow: MenuGrow?, content: @Composable () -> Unit) {
    val dark = HahoTheme.isDark
    val reduced = HahoTheme.motion.reduced
    val highlight = remember { MenuHighlight() }
    val density = LocalDensity.current
    highlight.padPx = with(density) { PanelPadding.toPx() }
    highlight.slackPx = with(density) { ((RowSlot - RowHeight) / 2).toPx() }
    val shadowColor = Color.Black.copy(alpha = if (dark) 0.30f else 0.14f)
    val surface = MaterialTheme.colorScheme.surfaceContainer
    val rim = glassRim(dark)
    val radiusPx = with(density) { PanelRadius.toPx() }
    val shadowPx = with(density) { 8.dp.toPx() }
    val borderPx = with(density) { 1.dp.toPx() }
    // The press light rises in LIGHT.rise (0.24 s, a little bounce) and sinks back in LIGHT.fade (0.42 s).
    val light = remember { Animatable(0f) }
    LaunchedEffect(highlight.pressed) {
        if (highlight.pressed) light.animateTo(1f, LightRiseSpring) else light.animateTo(0f, tween(LIGHT_FADE_MS))
    }
    var panelSize by remember { mutableStateOf(Size.Zero) }
    fun outline(size: Size): RoundRect = if (grow == null) {
        RoundRect(0f, 0f, size.width, size.height, CornerRadius(radiusPx))
    } else {
        growBox(size, grow, if (reduced) 1f else grow.progress())
    }
    Box(
        modifier
            .graphicsLayer {
                shadowElevation = shadowPx
                ambientShadowColor = shadowColor
                spotShadowColor = shadowColor
                this.shape = object : androidx.compose.ui.graphics.Shape {
                    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: androidx.compose.ui.unit.Density) =
                        Outline.Rounded(outline(size))
                }
                clip = false
                alpha = if (grow != null && reduced) grow.progress().coerceIn(0f, 1f) else 1f
            }
            .drawBehind {
                val rr = outline(size)
                val path = Path().apply { addRoundRect(rr) }
                drawPath(path, surface)
                drawPath(path, rim, style = Stroke(borderPx))
            },
    ) {
        Box(
            Modifier
                .graphicsLayer {
                    shape = object : androidx.compose.ui.graphics.Shape {
                        override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: androidx.compose.ui.unit.Density) =
                            Outline.Rounded(outline(size))
                    }
                    clip = grow != null
                    if (grow != null && !reduced) {
                        val out = grow.content()
                        alpha = out
                        if (out > 0f && out < 1f && Build.VERSION.SDK_INT >= 31) {
                            val b = CONTENT_BLUR * (1f - out) * density.density
                            renderEffect = BlurEffect(b, b)
                        }
                    }
                }
                .drawBehind {
                    // The light the engine lays on the glass where a press lands, under the content.
                    val v = light.value.coerceAtLeast(0f)
                    if (v > 0.001f) {
                        val r = (0.9f * max(size.width, size.height)).coerceIn(36f * density.density, 180f * density.density)
                        val a = (if (dark) LIGHT_STRENGTH_DARK else LIGHT_STRENGTH) * v
                        val c = Offset(highlight.lightX, highlight.lightY)
                        drawRect(
                            Brush.radialGradient(listOf(Color.White.copy(alpha = a), Color.Transparent), c, r, TileMode.Clamp),
                        )
                    }
                },
        ) {
            Box(
                Modifier
                    .padding(horizontal = PanelPadding, vertical = PanelPadding - (RowSlot - RowHeight) / 2)
                    .widthIn(min = PanelMinWidth, max = PanelMaxWidth)
                    .width(IntrinsicSize.Max)
                    .verticalScroll(rememberScrollState()),
            ) {
                CompositionLocalProvider(LocalMenuHighlight provides highlight) {
                    Column(Modifier.width(IntrinsicSize.Max)) { content() }
                }
            }
        }
    }
}

/**
 * The app's dropdown and overflow menu (the library's GlassMenu, `opening: 'grow'`). The anchor's
 * outline grows into the menu on one spring (0.94 s, bounce 0.18), the side the menu lies on leading,
 * with the content fading in once the glass is open over it; closing runs back on its own spring
 * (0.56 s, bounce 0.1) with the content gone first. With reduced motion the menu only fades.
 */
@Composable
fun GlassMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    content: @Composable () -> Unit,
) {
    val motion = HahoTheme.motion
    val progress = remember { Animatable(0f) }
    val contentCap = remember { Animatable(1f) }
    var shown by remember { mutableStateOf(expanded) }
    LaunchedEffect(expanded, motion.reduced) {
        if (expanded) {
            shown = true
            contentCap.snapTo(1f)
            if (motion.reduced) progress.animateTo(1f, tween(150)) else progress.animateTo(1f, OpenSpring)
        } else if (shown) {
            if (motion.reduced) {
                progress.animateTo(0f, tween(100))
                shown = false
            } else {
                // The content does not wait for the glass: it is gone in MENU.closeFade.
                launch { contentCap.animateTo(0f, tween(CLOSE_FADE_MS, easing = LinearEasing)) }
                progress.animateTo(0f, CloseSpring) {
                    if (value <= 0.012f && abs(velocity) <= 0.15f) shown = false
                }
                shown = false
            }
        }
    }
    if (!shown) return
    val density = LocalDensity.current
    val radius = with(density) { PanelRadius.toPx() }
    val g = remember(radius) { MenuGrow(Rect.Zero, { progress.value }, { min(smooth(CONTENT_FROM, CONTENT_TO, progress.value), contentCap.value) }, radius) }
    val provider = remember(density, offset, g) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset {
                val inset = with(density) { ShadowRoom.roundToPx() }
                val pos = menuPosition(
                    anchorBounds,
                    windowSize,
                    popupContentSize,
                    IntOffset(with(density) { offset.x.roundToPx() }, with(density) { (offset.y + MenuGap).roundToPx() }),
                    layoutDirection == LayoutDirection.Rtl,
                    inset,
                    with(density) { 8.dp.roundToPx() },
                )
                g.anchor = Rect(
                    (anchorBounds.left - pos.x - inset).toFloat(),
                    (anchorBounds.top - pos.y - inset).toFloat(),
                    (anchorBounds.right - pos.x - inset).toFloat(),
                    (anchorBounds.bottom - pos.y - inset).toFloat(),
                )
                return pos
            }
        }
    }
    Popup(popupPositionProvider = provider, onDismissRequest = onDismissRequest, properties = PopupProperties(focusable = true)) {
        Box(Modifier.padding(ShadowRoom)) {
            MenuBody(modifier, g, content)
        }
    }
}
