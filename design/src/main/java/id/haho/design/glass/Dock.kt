package id.haho.design.glass

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.lens
import id.haho.design.motion.LiquidIndicatorState
import id.haho.design.motion.rememberLiquidIndicator
import id.haho.design.theme.HahoTheme
import kotlin.math.abs
import kotlin.math.floor

/** One tab of the dock. [label] is the spoken name (the dock shows icons only). */
@Immutable
class DockItem(
    @DrawableRes val icon: Int,
    @DrawableRes val selectedIcon: Int,
    val label: String,
    /** A small count drawn over the icon (0 = none). */
    val badge: Int = 0,
    /** Spoken form of [badge], read after the label. */
    val badgeDescription: String? = null,
)

/**
 * The space the floating dock covers, for scrollable screens to add to their content padding so the
 * last item clears it. On a phone it is the bottom (dock height, gap and the system bar); the tablet
 * dock sits at the start edge and the app shell moves the content over, so it is zero there. Zero
 * when the dock is hidden.
 */
val LocalDockInset = staticCompositionLocalOf { PaddingValues(0.dp) }

/** Content padding for a scrolling list: [extra] below the last item plus whatever the dock covers. */
@Composable
fun dockContentPadding(extra: Dp = 0.dp): PaddingValues =
    PaddingValues(bottom = dockBottom() + extra)

/** [extra] plus the dock's cover as bottom padding, for a scrolling `Column`. */
@Composable
fun Modifier.dockPadding(extra: Dp = 0.dp): Modifier =
    this.padding(bottom = dockBottom() + extra)

/**
 * Lifts a bottom bar above the floating dock. A bar with no content stays zero-height, so a screen
 * with an empty `bottomBar` slot gets no gap.
 */
@Composable
fun Modifier.liftAboveDock(): Modifier {
    val lift = LocalDockInset.current.calculateBottomPadding()
    return this.layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        if (placeable.height == 0) {
            layout(placeable.width, 0) {}
        } else {
            layout(placeable.width, placeable.height + lift.roundToPx()) { placeable.place(0, 0) }
        }
    }
}

object DockDefaults {
    /** One tab: a square target, larger than the 48 dp minimum. */
    val Slot = 64.dp

    /** The glass droplet on the selected tab. */
    val LensSize = 52.dp

    /** The capsule's thickness: the 64 dp slots with 2 dp each side, so the lens has 8 dp above and below. */
    val Thickness = 68.dp

    /** Space between the dock and the screen edge or system bar. */
    val Gap = 16.dp

    /** Inner padding at the two ends of the capsule. */
    val EndPadding = 8.dp

    /** Padding on the other axis. */
    val CrossPadding = 2.dp

    /** How much the lens magnifies the icon under it (LENS tier). */
    const val Magnify = 1.15f

    /** Icon scale on the selected tab on the BLUR tier, where nothing refracts. */
    const val BlurIconScale = 1.12f

    /** What a phone dock covers at the bottom, above the system bar [systemInset]. */
    fun bottomCover(systemInset: Dp): Dp = Thickness + Gap + systemInset

    /** What a tablet dock covers at the start edge: the dock, a gap each side and [systemInset]. */
    fun startCover(systemInset: Dp): Dp = Thickness + Gap * 2 + systemInset
}

private val IconSize = 24.dp
private val HaloSize = 64.dp
private const val RimAlpha = 0.6f

/** Index of the slot whose span holds [position] (px from the first slot's edge), clamped to the dock. */
internal fun dockSlotFor(position: Float, slotPx: Float, count: Int): Int {
    if (count <= 0 || slotPx <= 0f) return 0
    return floor(position / slotPx).toInt().coerceIn(0, count - 1)
}

/** Lens offset (px, its slot's start edge) that centres the lens on a finger at [finger], kept inside the dock. */
internal fun dockLensOffset(finger: Float, slotPx: Float, count: Int): Float =
    (finger - slotPx / 2f).coerceIn(0f, ((count - 1).coerceAtLeast(0)) * slotPx)

/** How much a lens at [lensOffset] covers the slot at [slotOffset]: 1 when centred on it, 0 one slot away. */
internal fun dockCoverage(lensOffset: Float, slotOffset: Float, slotPx: Float): Float =
    if (slotPx <= 0f) 0f else (1f - abs(lensOffset - slotOffset) / slotPx).coerceIn(0f, 1f)

/**
 * The floating tab bar: a glass capsule of icon-only tabs with a round glass lens on the selected
 * one. Horizontal on a phone, [Orientation.Vertical] on a tablet.
 *
 * - Tap a tab: the lens slides there with a stretch and a small wobble ([rememberLiquidIndicator]).
 * - Press and drag along the dock: the lens follows the finger (damped); on release it snaps to the
 *   nearest tab and selects it.
 * - LENS tier: the lens refracts the dock's own icons (magnified 1.15x) and bends their edge. BLUR: a
 *   translucent white droplet under the icon, which grows 1.12x. SOLID: an opaque `secondaryContainer` circle.
 * - One light haptic tick when the lens lands on a different tab, when [haptics] is on.
 *
 * Each tab is a `Role.Tab` with the label as its description and a long-press tooltip.
 * [selectedIndex] below 0 means no tab matches the screen (Settings): the lens hides.
 */
@Composable
fun LiquidDock(
    items: List<DockItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    orientation: Orientation = Orientation.Horizontal,
    haptics: Boolean = true,
    tier: GlassTier = LocalGlassTier.current,
) {
    val horizontal = orientation == Orientation.Horizontal
    val count = items.size
    val motion = HahoTheme.motion
    val slotPx = with(LocalDensity.current) { DockDefaults.Slot.toPx() }

    // The slot the lens rests on. A tap or a drag release sets it at once (the screen follows a
    // moment later); a screen change from elsewhere (a deep link) moves it through [selectedIndex].
    var slot by remember { mutableIntStateOf(selectedIndex.coerceAtLeast(0)) }
    LaunchedEffect(selectedIndex) { if (selectedIndex >= 0) slot = selectedIndex }
    // Finger position along the dock while dragging, px from its first slot's edge.
    var finger by remember { mutableStateOf<Float?>(null) }
    val target = finger?.let { dockLensOffset(it, slotPx, count) } ?: (slot * slotPx)
    val lens = rememberLiquidIndicator(target)
    val lensAlpha by animateFloatAsState(if (selectedIndex >= 0) 1f else 0f, motion.fade(), label = "dockLens")

    val haptic = LocalHapticFeedback.current
    var firstSlot by remember { mutableStateOf(true) }
    LaunchedEffect(slot) {
        if (firstSlot) firstSlot = false else if (haptics) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }

    val select: (Int) -> Unit = { index ->
        slot = index
        onSelect(index)
    }
    val iconBackdrop = rememberLayerBackdrop()
    val lensTier = tier == GlassTier.LENS
    val lensBlock: GraphicsLayerScope.() -> Unit = {
        alpha = lensAlpha
        if (horizontal) translationX = lens.offset else translationY = lens.offset
        scaleX = lens.scaleX(orientation)
        scaleY = lens.scaleY(orientation)
    }
    val span = DockDefaults.Slot * count
    val sized = if (horizontal) Modifier.size(span, DockDefaults.Slot) else Modifier.size(DockDefaults.Slot, span)
    val ends = if (horizontal) Modifier.padding(horizontal = DockDefaults.EndPadding, vertical = DockDefaults.CrossPadding) else Modifier.padding(horizontal = DockDefaults.CrossPadding, vertical = DockDefaults.EndPadding)

    Box(modifier.glassSurface(CircleShape, tier = tier).then(ends)) {
        Box(
            sized.pointerInput(count, slotPx, horizontal) {
                val start: (Offset) -> Unit = { finger = (if (horizontal) it.x else it.y) }
                val end: () -> Unit = {
                    val at = finger
                    finger = null
                    if (at != null) {
                        val landed = dockSlotFor(at, slotPx, count)
                        if (landed != slot) select(landed) else slot = landed
                    }
                }
                if (horizontal) {
                    detectHorizontalDragGestures(start, end, { finger = null }) { change, amount ->
                        change.consume()
                        finger = (finger ?: change.position.x) + amount
                    }
                } else {
                    detectVerticalDragGestures(start, end, { finger = null }) { change, amount ->
                        change.consume()
                        finger = (finger ?: change.position.y) + amount
                    }
                }
            },
        ) {
            if (lensTier) {
                // The lens samples this copy of the icons (selected style), recorded but never drawn.
                DockAxis(horizontal, Modifier.graphicsLayer { alpha = 0f }.layerBackdrop(iconBackdrop).clearAndSetSemantics { }) {
                    items.forEach { item ->
                        Box(Modifier.size(DockDefaults.Slot), Alignment.Center) {
                            Icon(painterResource(item.selectedIcon), null, Modifier.size(IconSize), tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            } else {
                DockLens(tier, lensBlock)
            }
            DockAxis(horizontal, Modifier.selectableGroup()) {
                items.forEachIndexed { index, item ->
                    DockTab(
                        item = item,
                        selected = selectedIndex == index,
                        lensOn = selectedIndex >= 0 && slot == index,
                        tier = tier,
                        fadeUnderLens = if (lensTier) {
                            { 1f - dockCoverage(lens.offset, index * slotPx, slotPx) * lensAlpha }
                        } else {
                            null
                        },
                        onClick = { select(index) },
                    )
                }
            }
            if (lensTier) DockLensGlass(iconBackdrop, lensBlock)
            // The badge stays above the lens.
            DockAxis(horizontal, Modifier.clearAndSetSemantics { }) {
                items.forEach { item ->
                    Box(Modifier.size(DockDefaults.Slot)) {
                        if (item.badge > 0) {
                            Badge(Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 12.dp)) { Text(item.badge.toString()) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockAxis(horizontal: Boolean, modifier: Modifier, content: @Composable () -> Unit) {
    if (horizontal) Row(modifier) { content() } else Column(modifier) { content() }
}

@Composable
private fun DockTab(
    item: DockItem,
    selected: Boolean,
    lensOn: Boolean,
    tier: GlassTier,
    fadeUnderLens: (() -> Float)?,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val motion = HahoTheme.motion
    val tint by animateColorAsState(if (lensOn) colors.onSurface else colors.onSurfaceVariant, motion.fade(), label = "dockTint")
    val scale by animateFloatAsState(
        if (lensOn && tier == GlassTier.BLUR) DockDefaults.BlurIconScale else 1f,
        motion.track(),
        label = "dockIconScale",
    )
    val description = item.badgeDescription?.let { "${item.label}, $it" } ?: item.label
    val tooltip = rememberTooltipState()
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(item.label) } },
        state = tooltip,
    ) {
        Box(
            Modifier
                .size(DockDefaults.Slot)
                // No ripple: it filled the whole square slot and stayed behind while the lens slid away.
                // The lens itself (and the haptic tick) is the press feedback.
                .selectable(selected = selected, interactionSource = null, indication = null, role = Role.Tab, onClick = onClick)
                .semantics { contentDescription = description },
            Alignment.Center,
        ) {
            Icon(
                painterResource(if (lensOn) item.selectedIcon else item.icon),
                contentDescription = null,
                tint = tint,
                modifier = Modifier
                    .size(IconSize)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        alpha = fadeUnderLens?.invoke() ?: 1f
                    },
            )
        }
    }
}

/** The soft halo around the lens, in `primary` at 12%. */
private fun Modifier.dockHalo(primary: Color): Modifier = drawBehind {
    drawCircle(
        Brush.radialGradient(
            0f to primary.copy(alpha = 0.12f),
            0.78f to primary.copy(alpha = 0.12f),
            1f to Color.Transparent,
            center = center,
            radius = size.minDimension / 2f,
        ),
    )
}

private fun rimBrush() = Brush.verticalGradient(listOf(Color.White.copy(alpha = RimAlpha), Color.White.copy(alpha = 0.08f)))

/** BLUR and SOLID tiers: a droplet under the icons, no refraction. */
@Composable
private fun DockLens(tier: GlassTier, lensBlock: GraphicsLayerScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    val fill = when (tier) {
        GlassTier.SOLID -> colors.secondaryContainer
        else -> Color.White.copy(alpha = if (HahoTheme.isDark) 0.12f else 0.45f)
    }
    Box(Modifier.size(DockDefaults.Slot)) {
        Box(Modifier.align(Alignment.Center).size(HaloSize).graphicsLayer(lensBlock).dockHalo(colors.primary))
        Box(
            Modifier
                .align(Alignment.Center)
                .size(DockDefaults.LensSize)
                .graphicsLayer(lensBlock)
                .background(fill, CircleShape)
                .border(1.dp, rimBrush(), CircleShape),
        )
    }
}

/** LENS tier: the droplet drawn over the icons, refracting the hidden copy of them. */
@Composable
private fun DockLensGlass(backdrop: com.kyant.backdrop.backdrops.LayerBackdrop, lensBlock: GraphicsLayerScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.size(DockDefaults.Slot)) {
        Box(Modifier.align(Alignment.Center).size(HaloSize).graphicsLayer(lensBlock).dockHalo(colors.primary))
        Box(
            Modifier
                .align(Alignment.Center)
                .size(DockDefaults.LensSize)
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { CircleShape },
                    effects = {
                        lens(refractionHeight = 9.dp.toPx(), refractionAmount = 9.dp.toPx())
                    },
                    highlight = null,
                    shadow = null,
                    layerBlock = lensBlock,
                    onDrawBackdrop = { draw ->
                        withTransform({ scale(DockDefaults.Magnify, DockDefaults.Magnify, Offset(size.width / 2f, size.height / 2f)) }) { draw() }
                    },
                    onDrawSurface = {
                        // A faint inner highlight, brightest at the top.
                        drawCircle(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.03f))))
                    },
                    onDrawFront = {
                        val width = 1.2.dp.toPx()
                        drawCircle(rimBrush(), radius = size.minDimension / 2f - width / 2f, style = Stroke(width))
                    },
                ),
        )
    }
}

/** What the dock covers at the bottom of the screen (zero when it is hidden or at the side). */
@Composable
fun dockBottom(): Dp = LocalDockInset.current.calculateBottomPadding()
