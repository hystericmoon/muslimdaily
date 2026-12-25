package id.haho.design.glass

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import id.haho.design.theme.HahoTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.min

/*
 * Ported from Liquid Glass UI (liquidglass.onemorethink.dev, MIT, github.com/bilalgursen/liquid-glass):
 * glass-popover.tsx (layout) and glass-popup.tsx + engine.ts (opening `morph`, from `bottom`).
 * Pixel to dp 1:1; CSS seconds to ms; a spring of angular speed w and damping ratio z is Compose
 * `spring(dampingRatio = z, stiffness = w * w)`. See docs/archive/liquid-glass-port.md.
 */

/** glass-popover.tsx content: `w-72` (288), `max-w calc(100vw - 1rem)`, `rounded-[26px] p-4`. */
private val PopoverWidth = 288.dp
private val PopoverScreenMargin = 16.dp
private val PopoverRadius = 26.dp
private val PopoverPadding = 16.dp

/** Title `px-1`, description `px-1 -mt-2` (gap-3 = 12 less 8 = 4), the close button 12 under it. */
private val TextInset = 4.dp
private val TitleGap = 4.dp
private val ButtonGap = 12.dp

/** The close button: `h-10 px-5`, 14 px semibold, pill; its touch slot is 48 dp (Adwam's rule). */
private val CloseHeight = 40.dp
private val CloseSlot = 48.dp
private val ClosePadding = 20.dp

private val PopoverShadowRoom = 12.dp
private val PopoverShadow = 8.dp

/** MORPH cross: w16 z0.58 -> stiffness 256, the glass growing out of its control. */
private val MorphSpring = spring<Float>(dampingRatio = 0.58f, stiffness = 256f, visibilityThreshold = 0.0005f)

/** MORPH close: one spring, w14 z1 -> stiffness 196, no bounce. */
private val MorphCloseSpring = spring<Float>(dampingRatio = 1f, stiffness = 196f, visibilityThreshold = 0.0005f)

/** MORPH: openDelay 0.1 s; contentFade 0.75 (the content is whole when the glass is 75% grown); contentBlur 5.5; closeFade 0.12 s. */
private const val OPEN_DELAY_MS = 100
private const val CONTENT_FADE = 0.75f
private const val CONTENT_BLUR = 5.5f
private const val CLOSE_FADE_MS = 120
private const val SNAPSHOT_TIMEOUT_MS = 300L
private const val CLOSE_PRESSED = 0.15f // hover/press `current/15`
private const val CLOSE_REST = 0.10f // quiet `current/10`

/**
 * Where a popover sits: centred over the anchor, above it (below when it does not fit), kept
 * inside the window by [margin].
 */
internal fun popoverPosition(anchor: IntRect, window: IntSize, popup: IntSize, gap: Int, inset: Int, margin: Int): IntOffset {
    val x = (anchor.center.x - popup.width / 2).coerceIn(margin, (window.width - popup.width - margin).coerceAtLeast(margin))
    val above = anchor.top - gap - popup.height + inset
    val below = anchor.bottom + gap - inset
    val y = when {
        above >= margin -> above
        below + popup.height <= window.height - margin -> below
        else -> above.coerceIn(margin, (window.height - popup.height - margin).coerceAtLeast(margin))
    }
    return IntOffset(x, y)
}

/**
 * The popover content and its glass, without a popup window (so screenshots can draw it inline).
 * Card-look glass, 288 dp wide (at most the screen less 16 dp), 26 dp corners, 16 dp padding, a
 * title (16 sp semibold) and a description (14 sp, 70% opacity), and an optional close button.
 */
@Composable
fun GlassPopoverPanel(
    description: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    closeLabel: String? = null,
    onClose: () -> Unit = {},
) {
    PopoverBody(modifier, null, null, title, description, closeLabel, onClose)
}

/**
 * Liquid Glass UI's GlassPopover. While [expanded] it shows over the box this call sits in: the
 * control's outline grows into the glass on a spring (`morph`, from the bottom), and the title,
 * description and button fade in as the glass grows. Closing runs back on one spring with the
 * content gone first. Reduced motion: it only fades. A tap outside or Back calls
 * [onDismissRequest]. TalkBack reads it as it opens (live region).
 *
 * Glass by tier: LENS (Android 13+) the clear card glass over a still picture of the screen; BLUR
 * and SOLID (Android 8-12, Battery Saver, Reduce transparency) the opaque sheet with the rim.
 */
@Composable
fun GlassPopover(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    closeLabel: String? = null,
) {
    val motion = HahoTheme.motion
    val lens = LocalGlassTier.current == GlassTier.LENS && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    val host = LocalView.current
    val progress = remember { Animatable(0f) }
    val contentCap = remember { Animatable(1f) }
    var snapshot by remember { mutableStateOf<PageSnapshot?>(null) }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(expanded, motion.reduced, lens) {
        if (expanded) {
            // The glass pictures the page as it is, so take the picture before the popover is up.
            if (lens && snapshot == null) snapshot = withTimeoutOrNull(SNAPSHOT_TIMEOUT_MS) { capturePage(host) }
            shown = true
            contentCap.snapTo(1f)
            if (motion.reduced) {
                progress.animateTo(1f, tween(150))
            } else {
                delay(OPEN_DELAY_MS.toLong())
                progress.animateTo(1f, MorphSpring)
            }
        } else if (shown) {
            if (motion.reduced) {
                progress.animateTo(0f, tween(100))
            } else {
                launch { contentCap.animateTo(0f, tween(CLOSE_FADE_MS, easing = LinearEasing)) }
                progress.animateTo(0f, MorphCloseSpring) {
                    if (value <= 0.012f && abs(velocity) <= 0.15f) shown = false
                }
            }
            shown = false
            snapshot = null
        }
    }
    if (!shown) return
    val density = LocalDensity.current
    val radius = with(density) { PopoverRadius.toPx() }
    val g = remember(radius) {
        MenuGrow(
            Rect.Zero,
            { progress.value },
            { min(popoverSmooth(0f, CONTENT_FADE, progress.value), contentCap.value) },
            radius,
        )
    }
    val provider = remember(density) {
        object : PopupPositionProvider {
            override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
                val inset = with(density) { PopoverShadowRoom.roundToPx() }
                val pos = popoverPosition(anchorBounds, windowSize, popupContentSize, with(density) { 8.dp.roundToPx() }, inset, with(density) { 8.dp.roundToPx() })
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
        Box(Modifier.padding(PopoverShadowRoom)) {
            PopoverBody(modifier, g, snapshot, title, description, closeLabel, onDismissRequest)
        }
    }
}

private fun popoverSmooth(a: Float, b: Float, v: Float): Float {
    val t = ((v - a) / (b - a)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

@Composable
private fun PopoverBody(
    modifier: Modifier,
    grow: MenuGrow?,
    snapshot: PageSnapshot?,
    title: String?,
    description: String,
    closeLabel: String?,
    onClose: () -> Unit,
) {
    val dark = HahoTheme.isDark
    val reduced = HahoTheme.motion.reduced
    val density = LocalDensity.current
    val colors = Glass.colors
    val onSurface = MaterialTheme.colorScheme.onSurface
    val radiusPx = with(density) { PopoverRadius.toPx() }
    val borderPx = with(density) { 1.dp.toPx() }
    val shadowColor = Color.Black.copy(alpha = if (dark) 0.34f else 0.14f)
    val painter = remember(snapshot) {
        val s = snapshot
        if (s != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) runCatching { LiquidGlassPainter(s) }.onFailure { android.util.Log.w("LiquidGlass", "glass shader failed, opaque pane instead", it) }.getOrNull() else null
    }
    var onScreen by remember { mutableStateOf(Offset.Zero) }
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    fun outline(size: Size): RoundRect = if (grow == null) {
        RoundRect(0f, 0f, size.width, size.height, CornerRadius(radiusPx))
    } else {
        growBox(size, grow, if (reduced) 1f else grow.progress())
    }
    val shape = remember(grow, radiusPx, reduced) {
        object : Shape {
            override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) = Outline.Rounded(outline(size))
        }
    }
    Box(
        modifier
            .width(minOf(PopoverWidth, screenWidth - PopoverScreenMargin))
            .onGloballyPositioned { onScreen = it.positionOnScreen() }
            .graphicsLayer {
                shadowElevation = PopoverShadow.toPx()
                ambientShadowColor = shadowColor
                spotShadowColor = shadowColor
                this.shape = shape
                clip = false
                alpha = if (grow != null && reduced) grow.progress().coerceIn(0f, 1f) else 1f
            },
    ) {
        // The glass, clipped to the outline as it grows.
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    this.shape = shape
                    clip = true
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawBehind {
                    val rr = outline(size)
                    if (painter != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        with(painter) { drawGlass(LiquidGlassMaterial.Card, dark, radiusPx, onScreen, 1f) }
                    } else {
                        drawRect(colors.sheet)
                    }
                    val path = Path().apply { addRoundRect(rr) }
                    drawPath(path, colors.rim, style = Stroke(borderPx))
                },
        )
        Column(
            Modifier
                .graphicsLayer {
                    if (grow != null && !reduced) {
                        val out = grow.content()
                        alpha = out
                        if (out > 0f && out < 1f && Build.VERSION.SDK_INT >= 31) {
                            val b = CONTENT_BLUR * (1f - out) * density.density
                            renderEffect = BlurEffect(b, b)
                        }
                    }
                }
                .semantics { liveRegion = LiveRegionMode.Polite }
                .padding(
                    start = PopoverPadding,
                    end = PopoverPadding,
                    top = PopoverPadding,
                    bottom = if (closeLabel != null) PopoverPadding - (CloseSlot - CloseHeight) / 2 else PopoverPadding,
                ),
        ) {
            if (title != null) {
                Text(
                    title,
                    Modifier.padding(horizontal = TextInset).semantics { heading() },
                    color = onSurface,
                    style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.4).sp, lineHeight = 22.sp),
                )
                Spacer(Modifier.height(TitleGap))
            }
            Text(
                description,
                Modifier.padding(horizontal = TextInset),
                color = onSurface.copy(alpha = 0.70f),
                style = TextStyle(fontSize = 14.sp, lineHeight = 22.75.sp),
            )
            if (closeLabel != null) {
                Spacer(Modifier.height(ButtonGap - (CloseSlot - CloseHeight) / 2))
                PopoverClose(closeLabel, onClose)
            }
        }
    }
}

/** glass-popover.tsx close: `h-10 px-5` pill, 14 px semibold, quiet `bg-current/10`, hover `current/15`. */
@Composable
private fun PopoverClose(label: String, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val onSurface = MaterialTheme.colorScheme.onSurface
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = CloseSlot)
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .height(CloseHeight)
                .fillMaxWidth()
                .background(onSurface.copy(alpha = if (pressed) CLOSE_PRESSED else CLOSE_REST), CircleShape)
                .padding(horizontal = ClosePadding),
            contentAlignment = Alignment.Center,
        ) {
            Text(label, color = onSurface, style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold))
        }
    }
}
